package dev.divehub.shared.push

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The platform half of one [PushEffect] (ADR 0085): fetch the config, initialize or reset the service, get the token,
 * register or unregister the row, ask for the permission, persist or clear [state], cancel notifications, record a
 * diagnostic. [state] is the model the transition produced; it feeds the payload-less effects that can only act on the
 * stored model — [PushEffect.SaveState] (persist it), [PushEffect.FetchConfig] (its instance URL) and
 * [PushEffect.InitService] (its config). Every other effect uses its own fields. The shell returns the effect's result
 * as the event the reducer expects, or `null` for an effect that has no answer (saving state, recording, cancelling). A
 * failure is a result event too (`ConfigFailed`, `TokenFailed`, …), never a thrown exception: only a cancelled
 * coroutine may throw through [run].
 *
 * A runner must never call [PushEventLoop.handle] on the loop it serves: the single consumer is busy running this
 * effect, so that call would wait forever.
 */
fun interface PushEffectRunner {
    suspend fun run(effect: PushEffect, state: PushModel): PushEvent?
}

/**
 * The serial push event loop (ADR 0073, ADR 0085). It holds the reducer's state, applies one event at a time, runs each
 * effect the reducer asks for through the [runner], and posts the effect's result back as the next event. This is what
 * makes a K2 race impossible from the shell's side: only this loop changes [status], so a register result that lands
 * after sign-out is reduced against the signed-out state and cannot turn back into `Registered`.
 *
 * Events are never applied concurrently. Effects of one event run in the reducer's order; their result events queue
 * behind anything already waiting, so a later external event may still arrive before a result. [handle] waits for an
 * event and the whole tree of effects and follow-up events it starts (session end, configure-before-sync, the token
 * worker); [post] is fire-and-forget for everything else.
 */
class PushEventLoop(
    private val runner: PushEffectRunner,
    scope: CoroutineScope,
    initial: PushModel = PushModel(),
) {
    private val _status = MutableStateFlow(initial.status)

    /** What Settings → Debug shows; only this loop writes it. */
    val status: StateFlow<PushStatus> = _status.asStateFlow()

    private val _permissionRequest = MutableStateFlow(false)

    /** The shell asks for POST_NOTIFICATIONS while this is true; the loop raises it on [PushEffect.AskPermission]. */
    val permissionRequest: StateFlow<Boolean> = _permissionRequest.asStateFlow()

    private val inbox = Channel<Envelope>(Channel.UNLIMITED)
    private var model = initial

    init {
        scope.launch { consume() }.invokeOnCompletion {
            // The loop is stopping (even if it never started): nothing queued will be processed, so fail its waiters
            // instead of hanging them. This also runs when the scope was already cancelled before the body dispatched.
            inbox.close()
            while (true) {
                val envelope = inbox.tryReceive().getOrNull() ?: break
                envelope.ticket.done.cancel()
            }
        }
    }

    /** Apply [event] and wait until it, every effect it triggers and every follow-up event they start are done. */
    suspend fun handle(event: PushEvent) {
        val ticket = Ticket()
        inbox.send(Envelope(event, ticket))
        ticket.done.await()
    }

    /** Queue [event] and return at once; the loop applies it (and its effects) in turn. */
    fun post(event: PushEvent) {
        inbox.trySend(Envelope(event, Ticket()))
    }

    private suspend fun consume() {
        for (envelope in inbox) process(envelope)
    }

    private suspend fun process(envelope: Envelope) {
        try {
            val transition = PushReducer.reduce(model, envelope.event)
            model = transition.state
            _status.value = transition.state.status
            if (envelope.event is PushEvent.PermissionResult || envelope.event is PushEvent.SignedOut) {
                _permissionRequest.value = false
            }
            for (effect in transition.effects) {
                if (effect is PushEffect.AskPermission) _permissionRequest.value = true
                val result = runner.run(effect, model) ?: continue
                // The result event is part of this event's tree: the parent cannot finish before it and its follow-ups.
                envelope.ticket.pending++
                inbox.send(Envelope(result, envelope.ticket))
            }
        } catch (cancellation: CancellationException) {
            // The loop was cancelled mid-event (or the runner cancelled); wake handle() instead of leaving it waiting.
            envelope.ticket.done.cancel(cancellation)
            throw cancellation
        } catch (error: Throwable) {
            envelope.ticket.done.completeExceptionally(error)
            throw error
        }
        envelope.ticket.finishOne()
    }

    private class Envelope(val event: PushEvent, val ticket: Ticket)

    /** Counts the events of one [handle] tree still to process; held by the single consumer, so no atomics are needed. */
    private class Ticket {
        var pending = 1
        val done = CompletableDeferred<Unit>()

        fun finishOne() {
            if (--pending == 0) done.complete(Unit)
        }
    }
}
