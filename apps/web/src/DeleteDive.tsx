import { useMutation, useQueries, useQuery, useQueryClient } from '@tanstack/react-query';
import { Fragment, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { allButDive, api, ApiError, diveProvidersQuery, diveQuery, keys, unwrap, type DiveView } from './api.ts';
import { announce } from './lib/announce.ts';
import {
  deleteChoice, deleteResultNotice, sharedDeleteChoice, updateDeletion, type CopiesSummary, type CopyAt, type DeleteChoice, type DeleteOutcome,
} from './lib/deletion.ts';
import { useErrorText } from './lib/display.ts';
import { useJoinNames, useProviderOf, useProviderText, type ProviderRef } from './lib/providers.ts';
import { Button, Dialog, Notice, RowsSkeleton, useSkeletonPhase } from './ui/index.ts';

/** What the dialog says about one copy: delete it there too, or it stays there (in the Provider's words where it has them). */
function CopySentence({ provider: p, copy, how }: { provider: ProviderRef; copy: CopyAt; how: 'ask' | 'cannot' | 'itself' }) {
  const pt = useProviderText(p);
  const key = { ask: 'deleteAsk', cannot: 'deleteCannot', itself: 'deletesItself' } as const;
  return <p>{pt(key[how], { number: copy.remoteNumber ?? '' })}</p>;
}

/**
 * Deletes the Dive after saying what happens (ADR 0026): it leaves the logbook and can be restored. When it is at
 * Providers (ADR 0027), the same dialog asks whether to delete it there too. Afterwards the logbook shows it with
 * "Undo"; if deleting at a Provider fails, nothing is deleted and the dialog says why.
 */
export function DeleteDiveDialog({ dive: d, name, onClose }: { dive: Pick<DiveView, 'id' | 'version'>; name: string; onClose: () => void }) {
  const { t } = useTranslation();
  const errorText = useErrorText();
  const joinNames = useJoinNames();
  const queryClient = useQueryClient();
  const providerOf = useProviderOf();
  const statuses = useQuery(diveProvidersQuery(d.id));
  // Without the state at the Providers the server still knows: a copy then stays there, with the reminder. The single
  // Dive keeps today's behaviour (FAH-563): only the bulk dialog names a Dive whose state could not be read.
  const resolved = deleteChoice(statuses.data) ?? (statuses.error ? { ask: [], cannot: [], itself: [] } : undefined);
  const choice = useSkeletonPhase(!resolved) ? undefined : resolved;
  const remove = useMutation({
    mutationFn: async (alsoThere: boolean) => unwrap(await api.DELETE('/api/dives/{id}', {
      params: { path: { id: d.id } }, body: { version: d.version, alsoAt: alsoThere ? choice!.ask.map((c) => c.provider) : [] },
    })),
    onSuccess: async (result) => {
      const numberAt = (id: string) => [...(choice?.ask ?? []), ...(choice?.cannot ?? [])].find((c) => c.provider === id)?.remoteNumber ?? null;
      updateDeletion({
        justDeleted: [{
          id: d.id, name, byThemselves: (choice?.itself ?? []).map((c) => c.provider),
          copies: result.providers.map((r) => ({ provider: r.provider, name: providerOf(r.provider).name, copy: r.copy, remoteNumber: numberAt(r.provider) })),
        }],
      });
      location.hash = '#/';
      // Every list and count changes; the deleted Dive itself would only answer "not found" now.
      await queryClient.invalidateQueries(allButDive(d.id));
      queryClient.removeQueries({ queryKey: keys.dive(d.id) });
    },
  });
  const asking = (choice?.ask.length ?? 0) > 0;
  const only = choice && choice.cannot.length > 0 ? t('dive.deleteHereOnly') : t('dive.deleteConfirm');

  return (
    <Dialog title={t('dive.deleteTitle', { name })} isOpen onOpenChange={(open) => !open && !remove.isPending && onClose()}>
      <p>{t('dive.deleteBody')}</p>
      {choice?.ask.map((c) => <CopySentence key={c.provider} provider={providerOf(c.provider)} copy={c} how="ask" />)}
      {choice?.cannot.map((c) => <CopySentence key={c.provider} provider={providerOf(c.provider)} copy={c} how="cannot" />)}
      {choice?.itself.map((c) => <CopySentence key={c.provider} provider={providerOf(c.provider)} copy={c} how="itself" />)}
      {!choice && <RowsSkeleton rows={2} />}
      {remove.error && (
        <Notice tone="danger">
          {errorText(remove.error)}{remove.error instanceof ApiError && ` ${t('dive.deleteNothingDeleted')}`}
        </Notice>
      )}
      {/* The button pressed is pending, the others wait (page rules); `variables` says which: there too or not. */}
      <div className="form-actions">
        {asking && (
          <Button variant="danger" icon="delete" isPending={remove.isPending && remove.variables} isDisabled={remove.isPending && !remove.variables} onPress={() => remove.mutate(true)}>
            {t('dive.deleteBoth', { name: joinNames(choice!.ask.map((c) => providerOf(c.provider).name)) })}
          </Button>
        )}
        {choice && (
          <Button variant={asking ? 'secondary' : 'danger'} icon="delete" isPending={remove.isPending && !remove.variables} isDisabled={remove.isPending && remove.variables} onPress={() => remove.mutate(false)}>
            {asking ? t('dive.deleteHereOnly') : only}
          </Button>
        )}
        {/* Closing while it deletes would hide the outcome; the button pressed shows it's busy. */}
        <Button isDisabled={remove.isPending} onPress={onClose}>{t('common.cancel')}</Button>
      </div>
    </Dialog>
  );
}

/** What happened to the copies at each Provider of the just-deleted Dives (FAH-563): deleted, kept or deleting itself. */
export function ProviderCopyLines({ summary }: { summary: CopiesSummary }) {
  const { t } = useTranslation();
  return (
    <>
      {summary.providers.map((p) => (
        <Fragment key={p.provider}>
          {p.deleted > 0 && <p>{t('deleted.copiesDeleted', { count: p.deleted, provider: p.name })}</p>}
          {p.kept > 0 && <p>{t('deleted.copiesKept', { count: p.kept, provider: p.name })}</p>}
          {p.itself > 0 && <p>{t('deleted.copiesItself', { count: p.itself, provider: p.name })}</p>}
        </Fragment>
      ))}
      {summary.copiesUnknown > 0 && <p>{t('deleted.copiesUnknown', { count: summary.copiesUnknown })}</p>}
    </>
  );
}

export interface DeleteTarget {
  id: string;
  /** "Dive 9", or its time when it has no number. */
  name: string;
}

/** A selected Dive with the two reads the dialog waits for: its current version and its state at the Providers. */
interface PreparedDive extends DeleteTarget {
  version: number | undefined;
  versionError: unknown;
  choice: DeleteChoice | 'unknown' | undefined;
}

/**
 * Deletes one prepared Dive with the existing per-Dive endpoint; its failure is that Dive's alone, not the run's. A
 * `version` read that failed is its reason before any request. The Provider's names come in for the copies' lines.
 */
async function deletePrepared(dive: PreparedDive, alsoThere: boolean, providerName: (id: string) => string): Promise<DeleteOutcome> {
  const choice: DeleteChoice = dive.choice === 'unknown' || dive.choice === undefined
    ? { ask: [], cannot: [], itself: [] }
    : dive.choice;
  if (dive.version === undefined) {
    return { status: 'failed', id: dive.id, name: dive.name, error: dive.versionError ?? new Error('missing version') };
  }
  try {
    const answer = unwrap(await api.DELETE('/api/dives/{id}', {
      params: { path: { id: dive.id } },
      body: { version: dive.version, alsoAt: alsoThere ? choice.ask.map((c) => c.provider) : [] },
    }));
    return {
      status: 'deleted',
      dive: {
        id: dive.id, name: dive.name, byThemselves: choice.itself.map((c) => c.provider),
        ...(dive.choice === 'unknown' ? { unknown: true } : {}),
        copies: answer.providers.map((r) => ({
          provider: r.provider, name: providerName(r.provider), copy: r.copy,
          remoteNumber: [...choice.ask, ...choice.cannot].find((c) => c.provider === r.provider)?.remoteNumber ?? null,
        })),
      },
    };
  } catch (error) {
    return { status: 'failed', id: dive.id, name: dive.name, error };
  }
}

/**
 * Deletes several Dives (FAH-563): one shared question about their Provider copies, then the existing delete per Dive,
 * one after another, with progress. A failed Dive does not stop the others and is listed with its reason; the dialog
 * cannot be closed while it runs. Afterwards the logbook's notice offers one "Undo" for all deleted Dives.
 */
export function DeleteDivesDialog({ dives, onClose, onDeleted }: {
  dives: readonly DeleteTarget[];
  onClose: () => void;
  /** The Dives the server deleted: the logbook drops them from the selection. */
  onDeleted: (succeeded: readonly string[]) => void;
}) {
  const { t } = useTranslation();
  const errorText = useErrorText();
  const joinNames = useJoinNames();
  const providerOf = useProviderOf();
  const queryClient = useQueryClient();
  // The logbook rows carry neither: each Dive's current version and its state at the Providers, as the single dialog asks.
  // No retry: one failed read must not keep the whole dialog on the skeleton for several rounds.
  const versions = useQueries({ queries: dives.map((d) => ({ ...diveQuery(d.id), staleTime: 0, retry: false })) });
  const statuses = useQueries({ queries: dives.map((d) => ({ ...diveProvidersQuery(d.id), retry: false })) });
  const prepared = dives.map((d, index) => {
    const status = statuses[index]!;
    // A failed read leaves the state unknown, not "no copies": the dialog says so and the result warns that a copy may stay.
    const choice: DeleteChoice | 'unknown' | undefined = status.data
      ? deleteChoice(status.data)
      : status.error ? 'unknown' : undefined;
    return { ...d, version: versions[index]!.data?.version, versionError: versions[index]!.error, choice };
  });
  const shared = sharedDeleteChoice(prepared.map((p) => p.choice));
  const loading = versions.some((q) => q.isPending) || statuses.some((q) => q.isPending);
  const ready = !useSkeletonPhase(loading || shared === undefined);
  const asking = (shared?.ask.length ?? 0) > 0;
  const unknownNames = prepared.filter((p) => p.choice === 'unknown').map((p) => p.name);
  const [running, setRunning] = useState(false);
  // Which delete was pressed: the run keeps that button pending so focus stays on it, not on an inert close.
  const [alsoThereChosen, setAlsoThereChosen] = useState(false);
  const [done, setDone] = useState(0);
  const [result, setResult] = useState<ReturnType<typeof deleteResultNotice>>();

  const removeAll = async (alsoThere: boolean) => {
    if (running) return;
    setAlsoThereChosen(alsoThere);
    setRunning(true);
    setDone(0);
    const outcomes: DeleteOutcome[] = [];
    // One after another, not in parallel: the progress is true and the Providers are not flooded.
    for (const [index, dive] of prepared.entries()) {
      setDone(index + 1);
      outcomes.push(await deletePrepared(dive, alsoThere, (id) => providerOf(id).name));
    }
    const notice = deleteResultNotice(outcomes);
    setResult(notice);
    setRunning(false);
    const succeeded = outcomes.flatMap((outcome) => (outcome.status === 'deleted' ? [outcome.dive] : []));
    if (succeeded.length > 0) {
      updateDeletion({ justDeleted: succeeded });
      // Every list and count changes; the deleted Dives themselves would only answer "not found" now.
      await queryClient.invalidateQueries(allButDive(...succeeded.map((d) => d.id)));
      for (const dive of succeeded) queryClient.removeQueries({ queryKey: keys.dive(dive.id) });
    }
    onDeleted(succeeded.map((d) => d.id));
    announce(notice.failed.length === 0
      ? t('deleted.resultAll', { count: notice.deleted })
      : t('deleted.resultSome', { deleted: notice.deleted, total: notice.total }));
  };

  // Before the run the dialog asks; afterwards its heading is the outcome, so the reader hears what happened.
  const title = result
    ? t(result.key, { count: result.deleted, deleted: result.deleted, total: result.total })
    : t('deleted.bulkTitle', { count: dives.length });

  return (
    <Dialog
      title={title} isOpen isDismissable={!running} showClose={!running}
      onOpenChange={(open) => { if (!open && !running) onClose(); }}
    >
      {result ? (
        <>
          <ProviderCopyLines summary={result} />
          {result.failed.length > 0 && (
            <Notice tone="danger">
              <p>{t('deleted.resultFailed', { count: result.failed.length })}</p>
              <ul className="plain-list">
                {result.failed.map((f) => <li key={f.id}>{t('deleted.resultFailedDive', { name: f.name, reason: errorText(f.error) })}</li>)}
              </ul>
            </Notice>
          )}
          <div className="form-actions">
            <Button onPress={onClose}>{t('common.close')}</Button>
          </div>
        </>
      ) : (
        <>
          {running ? (
            <p role="status">{t('deleted.progress', { done, total: dives.length })}</p>
          ) : (
            <>
              <p>{t('deleted.bulkBody')}</p>
              {!ready && <RowsSkeleton rows={2} />}
              {ready && shared?.providers.filter((p) => p.asked > 0).map((p) => (
                <p key={`ask-${p.provider}`}>{t('deleted.bulkAlsoAt', { count: p.asked, provider: providerOf(p.provider).name })}</p>
              ))}
              {ready && shared?.providers.filter((p) => p.stays > 0).map((p) => (
                <p key={`stay-${p.provider}`}>{t('deleted.bulkStays', { count: p.stays, provider: providerOf(p.provider).name })}</p>
              ))}
              {ready && shared?.providers.filter((p) => p.itself > 0).map((p) => (
                <p key={`itself-${p.provider}`}>{t('deleted.bulkItself', { count: p.itself, provider: providerOf(p.provider).name })}</p>
              ))}
              {ready && (shared?.unknown ?? 0) > 0 && (
                <p>{t('deleted.bulkUnknown', { count: shared!.unknown, names: joinNames(unknownNames) })}</p>
              )}
            </>
          )}
          {/* The pressed action stays mounted (focus and busy state) while the run goes; the others and Cancel wait. */}
          <div className="form-actions">
            {ready && asking && (
              <Button variant="danger" icon="delete" isPending={running && alsoThereChosen} isDisabled={running && !alsoThereChosen} onPress={() => removeAll(true)}>
                {t('dive.deleteBoth', { name: joinNames(shared!.ask.map((id) => providerOf(id).name)) })}
              </Button>
            )}
            {ready && (
              <Button variant={asking ? 'secondary' : 'danger'} icon="delete" isPending={running && !alsoThereChosen} isDisabled={running && alsoThereChosen} onPress={() => removeAll(false)}>
                {asking ? t('dive.deleteHereOnly') : t('deleted.bulkConfirm')}
              </Button>
            )}
            <Button isDisabled={running} onPress={onClose}>{t('common.cancel')}</Button>
          </div>
        </>
      )}
    </Dialog>
  );
}
