package dev.divehub.android.ui.scan

import androidx.camera.core.CameraControl
import androidx.camera.core.CameraInfoUnavailableException
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraUnavailableException
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.InitializationException
import androidx.camera.core.Preview
import androidx.camera.core.TorchState as CameraTorchState
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.LiveData
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.divehub.android.R
import dev.divehub.android.ui.CameraChrome
import dev.divehub.android.ui.DiveHubText
import dev.divehub.android.ui.Spacing
import dev.divehub.android.ui.components.DiveHubIcon
import dev.divehub.android.ui.components.PressFocusStyle
import dev.divehub.android.ui.components.rememberPressFocus
import dev.divehub.android.ui.components.Radius
import dev.divehub.android.ui.findActivity
import androidx.compose.ui.unit.sp
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import kotlinx.coroutines.launch

/** Why the live scanner could not open. The screen turns each into its own sentence (client contract, scanning). */
enum class CameraFailure { Missing, Blocked, Busy }

/** The live preview's torch: only a camera with a flash offers it, and a camera without one never lights it. */
internal data class TorchState(val available: Boolean, val on: Boolean) {
    fun toggled(): TorchState = if (available) copy(on = !on) else this
}

internal fun torchState(hasFlashUnit: Boolean): TorchState = TorchState(available = hasFlashUnit, on = false)

/** A contained target beside the close glyph; the guide's white stroke and the dark under-stroke that keeps it visible. */
private val CloseTarget = 48.dp
private val CameraIconSize = 24.dp
private val TorchStateRadius = 8.dp
private val GuideStroke = 3.dp
private val GuideUnderStroke = 7.dp

/** The guide's cap, so it stays a square rather than swallowing a tablet's preview. */
private val GuideMaxSide = 360.dp

private val CameraHintStyle: TextStyle = DiveHubText.body.copy(fontSize = 15.sp, lineHeight = 21.sp)

/**
 * The live scanner: CameraX's preview with frames analysed on the device and the first code's text handed on
 * unchanged. Reading a code stops analysis at once and closes the scanner; the analyser and the bound use cases are
 * torn down with the composition, so no camera work outlives the preview (client contract, scanning; ADR 0043).
 */
@Composable
fun CameraScanner(
    onCode: (String) -> Unit,
    onFailure: (CameraFailure) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val scope = rememberCoroutineScope()
    val previewView = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    var torch by remember { mutableStateOf(torchState(hasFlashUnit = false)) }
    var cameraControl by remember { mutableStateOf<CameraControl?>(null) }

    // The preview is dark and full-bleed; keep the system bars readable over it, then restore the theme's choice.
    val view = LocalView.current
    val activity = context.findActivity()
    DisposableEffect(activity, view) {
        val controller = activity?.window?.let { WindowInsetsControllerCompat(it, view) }
        val lightStatusBars = controller?.isAppearanceLightStatusBars
        val lightNavigationBars = controller?.isAppearanceLightNavigationBars
        if (controller != null) {
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
        onDispose {
            if (controller != null) {
                if (lightStatusBars != null) controller.isAppearanceLightStatusBars = lightStatusBars
                if (lightNavigationBars != null) controller.isAppearanceLightNavigationBars = lightNavigationBars
            }
        }
    }

    DisposableEffect(previewView, lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val analysisExecutor = Executors.newSingleThreadExecutor()
        val gate = QrFrameGate()
        var provider: ProcessCameraProvider? = null
        var analysis: ImageAnalysis? = null
        var torchLiveData: LiveData<Int>? = null
        var torchObserver: Observer<Int>? = null
        var disposed = false

        providerFuture.addListener({
            // The provider future can land after the preview closed; binding then would keep the camera open unseen.
            if (disposed) return@addListener
            try {
                val cameraProvider = providerFuture.get()
                provider = cameraProvider

                val preview = Preview.Builder().build().apply {
                    surfaceProvider = previewView.surfaceProvider
                }
                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis = imageAnalysis
                imageAnalysis.setAnalyzer(analysisExecutor) { image ->
                    // Decode off the main thread, throttle to the gate's interval, and close every frame.
                    val text = try {
                        if (gate.due()) runCatching { QrImageDecoder.decode(image.toBitmap()) }.getOrNull() else null
                    } finally {
                        image.close()
                    }
                    val code = gate.firstText(text)
                    if (code != null) {
                        // Stop the pipeline here, on the analysis thread, before the recomposition unbinds it.
                        imageAnalysis.clearAnalyzer()
                        scope.launch { onCode(code) }
                    }
                }

                val selector = if (cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                    CameraSelector.DEFAULT_BACK_CAMERA
                } else {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                }
                val boundCamera = cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, imageAnalysis)
                cameraControl = boundCamera.cameraControl
                torch = torchState(boundCamera.cameraInfo.hasFlashUnit())
                // CameraX turns the torch off with the camera and can refuse a request: follow its state instead of
                // trusting the last tap, so the icon never says "on" when the torch is off.
                val liveData = boundCamera.cameraInfo.torchState
                val observer = Observer<Int> { state -> torch = torch.copy(on = state == CameraTorchState.ON) }
                torchLiveData = liveData
                torchObserver = observer
                liveData.observe(lifecycleOwner, observer)
            } catch (error: Exception) {
                runCatching { analysis?.clearAnalyzer() }
                runCatching { provider?.unbindAll() }
                val failure = cameraFailure(error)
                scope.launch { onFailure(failure) }
            }
        }, mainExecutor)

        onDispose {
            disposed = true
            val liveData = torchLiveData
            val observer = torchObserver
            if (liveData != null && observer != null) {
                runCatching { liveData.removeObserver(observer) }
            }
            runCatching { analysis?.clearAnalyzer() }
            runCatching { provider?.unbindAll() }
            analysisExecutor.shutdownNow()
        }
    }

    fun toggleTorch() {
        val control = cameraControl ?: return
        val next = torch.toggled()
        torch = next
        val request = control.enableTorch(next.on)
        request.addListener(
            { runCatching { request.get() }.onFailure { torch = torch.copy(on = !next.on) } },
            mainExecutor,
        )
    }

    CameraScannerFrame(
        onClose = onClose,
        modifier = modifier,
        torch = torch,
        onToggleTorch = ::toggleTorch,
        preview = {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize(),
            )
        },
    )
}

/**
 * Which sentence a CameraX failure earns. A permission revoked while the preview is open is [CameraFailure.Blocked],
 * not "busy"; a camera that cannot be opened or resolved is missing; anything else is held elsewhere.
 */
internal fun cameraFailure(error: Throwable): CameraFailure = when (val cause = (error as? ExecutionException)?.cause ?: error) {
    is SecurityException -> CameraFailure.Blocked
    is CameraInfoUnavailableException,
    is InitializationException,
    is IllegalArgumentException,
    -> CameraFailure.Missing
    is CameraUnavailableException -> CameraFailure.Busy
    else -> CameraFailure.Busy
}

/**
 * The live scanner's frame and controls. [preview] is the camera surface on a device and a stand-in in the screenshot
 * tests, so the goldens review the guide frame, the hint and the way out without a real camera image. The guide is
 * composed between the close row and the hint, so a short screen pushes them apart rather than letting them collide.
 */
@Composable
internal fun CameraScannerFrame(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    torch: TorchState = TorchState(available = false, on = false),
    onToggleTorch: () -> Unit = {},
    preview: @Composable () -> Unit,
) {
    val closeFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { closeFocus.requestFocus() }

    Box(
        modifier
            .fillMaxSize()
            .background(CameraChrome.Scene),
    ) {
        preview()

        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = Spacing.s4, end = Spacing.s4, top = Spacing.s3),
            ) {
                if (torch.available) {
                    val torchStateText = stringResource(
                        if (torch.on) R.string.scan_live_torch_on else R.string.scan_live_torch_off,
                    )
                    CameraCircleButton(
                        icon = if (torch.on) R.drawable.ic_flashlight else R.drawable.ic_flashlight_off,
                        label = stringResource(R.string.scan_live_torch),
                        onClick = onToggleTorch,
                        stateText = torchStateText,
                    )
                }
                Spacer(Modifier.weight(1f))
                CameraCircleButton(
                    icon = R.drawable.ic_x,
                    label = stringResource(R.string.scan_live_close),
                    onClick = onClose,
                    modifier = Modifier.focusRequester(closeFocus),
                )
            }

            if (torch.on) {
                Text(
                    text = stringResource(
                        R.string.scan_live_torch_state,
                        stringResource(R.string.scan_live_torch),
                        stringResource(R.string.scan_live_torch_on),
                    ),
                    modifier = Modifier
                        .padding(start = Spacing.s4, top = Spacing.s3)
                        .clip(RoundedCornerShape(TorchStateRadius))
                        .background(CameraChrome.HintScrim)
                        .padding(horizontal = Spacing.s2, vertical = Spacing.s1)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    style = DiveHubText.metaStrong,
                    color = CameraChrome.Ink,
                )
            }

            // The guide takes the space the close row and the hint leave, so it never sits under the hint.
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = Spacing.s4),
                contentAlignment = Alignment.Center,
            ) {
                BoxWithConstraints {
                    val side = minOf(maxWidth * 0.8f, maxHeight * 0.8f, GuideMaxSide)
                    Box(
                        Modifier
                            .size(side)
                            .drawBehind {
                                val corner = CornerRadius(Radius.control.toPx())
                                drawRoundRect(
                                    color = CameraChrome.GuideUnder,
                                    cornerRadius = corner,
                                    style = Stroke(GuideUnderStroke.toPx()),
                                )
                                drawRoundRect(
                                    color = CameraChrome.Guide,
                                    cornerRadius = corner,
                                    style = Stroke(GuideStroke.toPx()),
                                )
                            },
                    )
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = Spacing.s4, vertical = Spacing.s5)
                    .clip(RoundedCornerShape(Radius.control))
                    .background(CameraChrome.HintScrim),
            ) {
                Text(
                    text = stringResource(R.string.scan_live_hint),
                    modifier = Modifier
                        .padding(horizontal = Spacing.s4, vertical = Spacing.s3)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    style = CameraHintStyle,
                    color = CameraChrome.Ink,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** One camera control: a 48 dp target on a 50 % black circle, with press overlay, focus ring and a named action. */
@Composable
private fun CameraCircleButton(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    stateText: String? = null,
) {
    val interactions = remember { MutableInteractionSource() }
    val pressFocus = rememberPressFocus(interactions, style = PressFocusStyle.Circle)
    Box(
        modifier
            .size(CloseTarget)
            .then(pressFocus.focus)
            .clickable(
                interactionSource = interactions,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics {
                contentDescription = label
                if (stateText != null) stateDescription = stateText
            }
            .drawBehind {
                drawCircle(color = CameraChrome.CloseScrim, radius = size.minDimension / 2f)
            }
            .then(pressFocus.draw)
            .clip(CircleShape)
            .indication(interactions, ripple()),
        contentAlignment = Alignment.Center,
    ) {
        DiveHubIcon(
            icon = icon,
            contentDescription = null,
            tint = CameraChrome.Ink,
            modifier = Modifier.size(CameraIconSize),
        )
    }
}
