package com.hcmus.campusnav.ui

import android.view.accessibility.AccessibilityManager
import androidx.compose.material3.TextButton
import androidx.activity.compose.BackHandler
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.hcmus.campusnav.R
import com.hcmus.campusnav.navigation.DestinationAvailability
import com.hcmus.campusnav.navigation.PoiSummary
import com.hcmus.campusnav.state.EngineStatus

internal const val VOICE_MAX_RESULTS = 5
private const val MIC_READY_VIBRATION_MS = 45L

interface VoiceSpeechSession {
    fun startListening(
        biasingStrings: List<String> = emptyList(),
        onReady: () -> Unit,
        onEndOfSpeech: () -> Unit,
        onResults: (List<String>) -> Unit,
        onError: (Int) -> Unit,
    )

    fun cancel()

    fun destroy()
}

@SuppressLint("InlinedApi")
internal fun buildSpeechRecognizerIntent(
    biasingStrings: List<String>,
    sdkInt: Int = Build.VERSION.SDK_INT,
): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
    // Request offline / on-device processing where supported by the recognition service
    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, VOICE_MAX_RESULTS)
    if (sdkInt >= Build.VERSION_CODES.TIRAMISU && biasingStrings.isNotEmpty()) {
        putStringArrayListExtra(
            RecognizerIntent.EXTRA_BIASING_STRINGS,
            ArrayList(biasingStrings),
        )
    }
}

internal fun extractSpokenCandidates(results: Bundle?): List<String> =
    results
        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        ?.asSequence()
        ?.map { it.trim() }
        ?.filter { it.isNotEmpty() }
        ?.take(VOICE_MAX_RESULTS)
        ?.toList()
        .orEmpty()

private class AndroidVoiceSpeechSession(
    private val recognizer: SpeechRecognizer,
) : VoiceSpeechSession {
    override fun startListening(
        biasingStrings: List<String>,
        onReady: () -> Unit,
        onEndOfSpeech: () -> Unit,
        onResults: (List<String>) -> Unit,
        onError: (Int) -> Unit,
    ) {
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = onReady()
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() = onEndOfSpeech()
            override fun onError(error: Int) = onError(error)
            override fun onResults(results: Bundle?) {
                onResults(extractSpokenCandidates(results))
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        recognizer.startListening(buildSpeechRecognizerIntent(biasingStrings))
    }

    override fun cancel() {
        recognizer.cancel()
    }

    override fun destroy() {
        recognizer.destroy()
    }
}

enum class VoiceInputTarget {
    ORIGIN,
    DESTINATION,
}

enum class MicState {
    IDLE,
    LISTENING,
    PROCESSING,
    RECOGNIZED,
    AMBIGUOUS,
    ERROR,
}

/**
 * SCREEN 2 & SCREEN 3 — Voice-First Location Input Screen
 *
 * Implements:
 * - Large central microphone button with idle, listening, processing,
 *   recognized, and error states.
 * - Speech-to-text recognition via Android SpeechRecognizer.
 * - Automatic matching with VietnameseTextMatcher against available POIs.
 * - Exactly one list-picker fallback action, always reachable at the bottom.
 * - One polite live-region status node for listening, processing, success,
 *   and every distinct recognition failure.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun VoiceLocationInputScreen(
    target: VoiceInputTarget,
    pois: List<PoiSummary>,
    currentSelectedPoi: PoiSummary?,
    otherEndpointPoi: PoiSummary?,
    engineStatus: EngineStatus = EngineStatus.READY,
    engineErrorMessage: String? = null,
    onLocationConfirmed: (String) -> Unit,
    onOpenListPicker: () -> Unit,
    onRetryEngine: () -> Unit = {},
    modifier: Modifier = Modifier,
    destinationStatuses: Map<String, DestinationAvailability> = emptyMap(),
    isActive: Boolean = true,
    speechRecognizerFactory: ((Context) -> VoiceSpeechSession)? = null,
) {
    val context = LocalContext.current
    val accessibilityManager = remember(context) {
        context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    }
    var isTalkBackEnabled by remember(accessibilityManager) {
        mutableStateOf(accessibilityManager.isTalkBackActive())
    }
    DisposableEffect(accessibilityManager) {
        isTalkBackEnabled = accessibilityManager.isTalkBackActive()
        val touchExplorationListener = AccessibilityManager.TouchExplorationStateChangeListener { enabled ->
            isTalkBackEnabled = enabled ||
                (accessibilityManager?.isEnabled == true && accessibilityManager.hasSpokenAccessibilityService())
        }
        val accessibilityStateListener = AccessibilityManager.AccessibilityStateChangeListener { enabled ->
            isTalkBackEnabled = accessibilityManager?.isTouchExplorationEnabled == true ||
                (enabled && accessibilityManager.hasSpokenAccessibilityService())
        }
        accessibilityManager?.addTouchExplorationStateChangeListener(touchExplorationListener)
        accessibilityManager?.addAccessibilityStateChangeListener(accessibilityStateListener)
        onDispose {
            accessibilityManager?.removeTouchExplorationStateChangeListener(touchExplorationListener)
            accessibilityManager?.removeAccessibilityStateChangeListener(accessibilityStateListener)
        }
    }
    var devMode by remember { mutableStateOf(false) }
    var devCandidates by remember { mutableStateOf<List<String>>(emptyList()) }
    val currentDevMode by rememberUpdatedState(devMode && !isTalkBackEnabled)
    val palette = MaterialTheme.voicePalette
    val reduceMotion = rememberShouldReduceMotion()

    var micState by remember(target, otherEndpointPoi?.id) { mutableStateOf(MicState.IDLE) }
    var recognizedPoi by remember(target, otherEndpointPoi?.id) { mutableStateOf<PoiSummary?>(null) }
    var ambiguousCandidates by remember(target, otherEndpointPoi?.id) {
        mutableStateOf<List<PoiSummary>>(emptyList())
    }
    var feedbackMessageRes by remember(target, otherEndpointPoi?.id) { mutableStateOf<Int?>(null) }
    var hasConfirmedCurrentMatch by remember(target, otherEndpointPoi?.id) { mutableStateOf(false) }
    // Stable holder for speech session lifecycle to prevent leaks and late updates.
    val sessionHolder = remember(target, otherEndpointPoi?.id) { mutableStateOf<VoiceSpeechSession?>(null) }
    val attemptTracker = remember(target, otherEndpointPoi?.id) { VoiceRecognitionAttemptTracker() }

    val currentTarget by rememberUpdatedState(target)
    val currentPois by rememberUpdatedState(pois)
    val currentOtherEndpointPoi by rememberUpdatedState(otherEndpointPoi)
    val currentDestinationStatuses by rememberUpdatedState(destinationStatuses)
    val currentIsActive by rememberUpdatedState(isActive)
    val currentOnLocationConfirmed by rememberUpdatedState(onLocationConfirmed)
    val currentOnOpenListPicker by rememberUpdatedState(onOpenListPicker)
    val currentOnRetryEngine by rememberUpdatedState(onRetryEngine)
    val currentSpeechFactory by rememberUpdatedState(speechRecognizerFactory)

    val screenTitle = if (target == VoiceInputTarget.ORIGIN) {
        stringResource(R.string.where_are_you)
    } else {
        stringResource(R.string.where_do_you_want_to_go)
    }

    val guideHint = if (target == VoiceInputTarget.ORIGIN) {
        stringResource(R.string.tap_to_speak_origin)
    } else {
        stringResource(R.string.tap_to_speak_dest)
    }

    val scrollState = rememberScrollState()

    // Startup data loading or failure is surfaced here rather than being
    // hidden behind an indefinite splash. The origin remains in state for
    // route calculation and endpoint-conflict detection, but is not repeated
    // as extra visible content on the destination screen.
    val dataStatusMessage = when {
        engineStatus == EngineStatus.STARTING -> stringResource(R.string.voice_engine_loading)
        engineStatus == EngineStatus.ERROR || engineStatus == EngineStatus.UNAVAILABLE ->
            engineErrorMessage?.takeIf { it.isNotBlank() }
                ?: stringResource(R.string.voice_engine_unavailable)
        pois.isEmpty() -> stringResource(R.string.no_pois)
        else -> null
    }
    val isDataError = engineStatus == EngineStatus.ERROR ||
        engineStatus == EngineStatus.UNAVAILABLE
    val isCampusDataEmpty = engineStatus == EngineStatus.READY && pois.isEmpty()
    val hasUsablePois = pois.isNotEmpty()
    val showMainInput = engineStatus == EngineStatus.READY && hasUsablePois
    val paneTitleText = if (showMainInput && !devMode) {
        "$screenTitle $guideHint"
    } else if (target == VoiceInputTarget.ORIGIN) {
        stringResource(R.string.select_origin_title)
    } else {
        stringResource(R.string.select_destination_title)
    }

    val recognizedAvailability = if (target == VoiceInputTarget.DESTINATION) {
        recognizedPoi?.let { destinationStatuses[it.id] }
    } else {
        null
    }
    val isRecognizedPoiUnavailable = recognizedAvailability != null && !recognizedAvailability.reachable

    fun showFailure(failure: VoiceFailure) {
        attemptTracker.invalidate()
        recognizedPoi = null
        ambiguousCandidates = emptyList()
        hasConfirmedCurrentMatch = false
        micState = MicState.ERROR
        feedbackMessageRes = failure.messageRes()
    }

    // Process recognized speech hypotheses without ever updating origin or
    // destination until the user explicitly confirms a single place or picks
    // one from the disambiguation menu.
    fun processSpokenCandidates(spokenCandidates: List<String>) {
        if (currentDevMode) {
            devCandidates = spokenCandidates.toList()
            micState = MicState.IDLE
            return
        }
        when (
            val result = VoiceRecognitionMatcher.matchCandidates(
                spokenCandidates = spokenCandidates,
                pois = currentPois,
                excludedPoiId = currentOtherEndpointPoi?.id,
            )
        ) {
            is VoiceMatchResult.Matched -> {
                recognizedPoi = result.poi
                ambiguousCandidates = emptyList()
                hasConfirmedCurrentMatch = false
                feedbackMessageRes = null
                micState = MicState.RECOGNIZED
            }
            is VoiceMatchResult.Ambiguous -> {
                recognizedPoi = null
                ambiguousCandidates = result.candidates
                hasConfirmedCurrentMatch = false
                feedbackMessageRes = null
                micState = MicState.AMBIGUOUS
            }
            is VoiceMatchResult.ConflictsWithOtherEndpoint -> {
                recognizedPoi = null
                ambiguousCandidates = emptyList()
                hasConfirmedCurrentMatch = false
                micState = MicState.ERROR
                feedbackMessageRes = if (currentTarget == VoiceInputTarget.DESTINATION) {
                    R.string.origin_dest_same_warning
                } else {
                    R.string.voice_origin_dest_conflict
                }
            }
            VoiceMatchResult.EmptySpeech -> showFailure(VoiceFailure.NO_SPEECH)
            VoiceMatchResult.NoMatchingPoi -> showFailure(VoiceFailure.NO_MATCHING_LOCATION)
        }
    }

    // Speech recognition launcher
    fun startListening() {
        // Prevent duplicate recognition requests while one is active or screen is exiting.
        if (!currentIsActive || micState == MicState.LISTENING || micState == MicState.PROCESSING) {
            return
        }

        val attemptId = attemptTracker.beginAttempt()
        var readyHapticFired = false

        // Retry feedback must be immediate; do not wait for onReadyForSpeech().
        recognizedPoi = null
        ambiguousCandidates = emptyList()
        hasConfirmedCurrentMatch = false
        micState = MicState.LISTENING
        feedbackMessageRes = null

        val customFactory = currentSpeechFactory
        val isStandardAvailable: Boolean
        val isOnDeviceAvailable: Boolean
        if (customFactory == null) {
            isStandardAvailable = SpeechRecognizer.isRecognitionAvailable(context)
            isOnDeviceAvailable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
            } else {
                false
            }
            if (!isStandardAvailable && !isOnDeviceAvailable) {
                showFailure(VoiceFailure.RECOGNITION_UNAVAILABLE)
                return
            }
        } else {
            isStandardAvailable = true
            isOnDeviceAvailable = false
        }

        try {
            sessionHolder.value?.destroy()
            sessionHolder.value = null

            val session = if (customFactory != null) {
                customFactory(context)
            } else {
                // On Android 12+ (API 31+), prefer on-device recognition engine if supported
                val recognizer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && isOnDeviceAvailable) {
                    SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
                } else {
                    SpeechRecognizer.createSpeechRecognizer(context)
                }
                AndroidVoiceSpeechSession(recognizer)
            }
            sessionHolder.value = session

            val biasingStrings = buildVoiceBiasingStrings(
                pois = currentPois,
                excludedPoiId = currentOtherEndpointPoi?.id,
            )

            session.startListening(
                biasingStrings = biasingStrings,
                onReady = {
                    if (!currentIsActive || !attemptTracker.isActive(attemptId)) return@startListening
                    micState = MicState.LISTENING
                    if (!readyHapticFired) {
                        readyHapticFired = true
                        vibrateMicReady(context)
                    }
                },
                onEndOfSpeech = {
                    if (!currentIsActive || !attemptTracker.isActive(attemptId)) return@startListening
                    if (micState == MicState.LISTENING) {
                        micState = MicState.PROCESSING
                    }
                },
                onResults = { spokenCandidates ->
                    if (!currentIsActive || !attemptTracker.isActive(attemptId)) return@startListening
                    attemptTracker.invalidate()
                    processSpokenCandidates(spokenCandidates)
                },
                onError = { error ->
                    if (!currentIsActive || !attemptTracker.isActive(attemptId)) return@startListening
                    showFailure(voiceFailureForSpeechError(error))
                },
            )
        } catch (_: Exception) {
            showFailure(VoiceFailure.SERVICE)
        }
    }

    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        if (!currentIsActive) return@rememberLauncherForActivityResult
        if (isGranted) {
            startListening()
        } else {
            showFailure(VoiceFailure.PERMISSION_DENIED)
        }
    }

    fun cancelRecognition() {
        // Invalidate first so any late onError/onResults callback from this
        // attempt is ignored, then discard the service-side result.
        attemptTracker.invalidate()
        sessionHolder.value?.cancel()
        recognizedPoi = null
        ambiguousCandidates = emptyList()
        hasConfirmedCurrentMatch = false
        micState = MicState.IDLE
        feedbackMessageRes = R.string.voice_recognition_cancelled
    }

    fun handleMicClick() {
        if (!currentIsActive) return
        if (micState == MicState.LISTENING) {
            cancelRecognition()
            return
        }
        if (micState == MicState.PROCESSING) {
            return
        }

        if (currentSpeechFactory != null) {
            startListening()
            return
        }

        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            startListening()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun startRecordAgain() {
        if (!currentIsActive) return
        ambiguousCandidates = emptyList()
        if (micState == MicState.AMBIGUOUS) {
            micState = MicState.IDLE
        }
        handleMicClick()
    }

    fun closeDevMode() {
        cancelRecognition()
        devMode = false
        devCandidates = emptyList()
        recognizedPoi = null
        ambiguousCandidates = emptyList()
        micState = MicState.IDLE
    }
    LaunchedEffect(isTalkBackEnabled) {
        if (isTalkBackEnabled && devMode) closeDevMode()
    }
    BackHandler(enabled = devMode) { closeDevMode() }

    LaunchedEffect(isActive) {
        if (!isActive) {
            attemptTracker.invalidate()
            sessionHolder.value?.cancel()
            ambiguousCandidates = emptyList()
            if (micState == MicState.LISTENING ||
                micState == MicState.PROCESSING ||
                micState == MicState.AMBIGUOUS
            ) {
                micState = MicState.IDLE
            }
        }
    }

    DisposableEffect(target, otherEndpointPoi?.id) {
        onDispose {
            attemptTracker.invalidate()
            sessionHolder.value?.destroy()
            sessionHolder.value = null
        }
    }

    // Dynamic only. The static onboarding paragraph is rendered separately and
    // must never be part of this live region, or it will be announced again
    // every time the recognition state returns to idle.
    val feedbackMessage = feedbackMessageRes?.let { stringResource(it) }.orEmpty()
    val dynamicStatus = when (micState) {
        MicState.LISTENING -> stringResource(R.string.listening_status)
        MicState.PROCESSING -> stringResource(R.string.voice_processing_status)
        MicState.RECOGNIZED -> recognizedPoi?.let { poi ->
            if (isRecognizedPoiUnavailable) {
                stringResource(R.string.voice_destination_unavailable, poi.nameVi)
            } else {
                recognizedPlaceStatusMessage(context, poi)
            }
        }.orEmpty()
        MicState.AMBIGUOUS -> ""
        MicState.ERROR -> feedbackMessage
        MicState.IDLE -> feedbackMessage.ifBlank { dataStatusMessage.orEmpty() }
    }

    val showLoadingSpinner =
        (engineStatus == EngineStatus.STARTING && micState == MicState.IDLE) ||
            micState == MicState.PROCESSING

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.Background)
            .then(if (isActive) Modifier.semantics { paneTitle = paneTitleText } else Modifier),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = rememberResponsiveMaxWidth())
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Center Area: Hero Question, Microphone Button & Guidance States.
            // Vertically scrollable so 200% font scaling and landscape viewports
            // never clip the microphone or recognition confirmation action.
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
            ) {
                if (devMode) {
                    VoiceRecognitionDiagnostics(devCandidates, pois)
                }
                // Single Hero Question Heading (announced with guide hint via paneTitle
                // when the main voice input is ready so initial TalkBack focus lands
                // directly on the microphone button).
                Text(
                    text = if (devMode) "Devmode" else screenTitle,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 28.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.Bold,
                        lineBreak = LineBreak.Heading,
                    ),
                    color = palette.Text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (showMainInput && !devMode) {
                                Modifier.clearAndSetSemantics { }
                            } else {
                                Modifier.semantics { heading() }
                            },
                        ),
                )

                if (showMainInput && micState != MicState.RECOGNIZED) {
                    Spacer(Modifier.height(8.dp))
                    // Visual guidance text; announced with the hero prompt via paneTitle
                    // so TalkBack enters directly on the microphone button.
                    Text(
                        text = guideHint,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp),
                        color = palette.Muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (!devMode) {
                                    Modifier.clearAndSetSemantics { }
                                } else {
                                    Modifier
                                },
                            ),
                    )

                }

                Spacer(Modifier.height(12.dp))

                // Dynamic status and error area. Only this stable node is a live
                // region, and it never contains the static onboarding paragraph.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (dynamicStatus.isBlank()) 0.dp else 56.dp)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showLoadingSpinner) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = palette.Accent,
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(
                        text = dynamicStatus,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 16.sp,
                            fontWeight = when {
                                micState == MicState.LISTENING ||
                                    micState == MicState.PROCESSING ||
                                    micState == MicState.ERROR -> FontWeight.SemiBold
                                micState == MicState.IDLE && dataStatusMessage != null && isDataError -> FontWeight.SemiBold
                                else -> FontWeight.Normal
                            },
                        ),
                        color = when {
                            micState == MicState.ERROR -> palette.Text
                            micState == MicState.IDLE && isDataError -> palette.Text
                            micState == MicState.LISTENING ||
                                micState == MicState.PROCESSING ||
                                micState == MicState.RECOGNIZED -> palette.Accent
                            micState == MicState.IDLE && dataStatusMessage != null -> palette.Accent
                            else -> palette.Muted
                        },
                        textAlign = TextAlign.Center,
                        modifier = if (micState == MicState.LISTENING || micState == MicState.AMBIGUOUS) {
                            // Keep TalkBack silent while the microphone is listening (the short
                            // haptic pulse on onReadyForSpeech signals start-of-speech) and avoid
                            // competing announcements while the disambiguation dialog owns focus.
                            Modifier.clearAndSetSemantics { }
                        } else {
                            Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        },
                    )
                }

                // Campus-data failure or empty state: a clear retry action and no
                // misleading mic/list fallback.
                if (isDataError || isCampusDataEmpty) {
                    Spacer(Modifier.height(16.dp))
                    VoiceNavButton(
                        text = stringResource(R.string.retry),
                        onClick = {
                            if (currentIsActive) currentOnRetryEngine()
                        },
                        isPrimary = false,
                    )
                }

                if (showMainInput) {
                    Spacer(Modifier.height(24.dp))

                    // Large Microphone Button
                    VoiceMicButton(
                        isListening = micState == MicState.LISTENING,
                        enabled = isActive && micState != MicState.PROCESSING,
                        isProcessing = micState == MicState.PROCESSING,
                        onClick = { handleMicClick() },
                    )

                    if (micState == MicState.IDLE) {
                        Text(
                            text = stringResource(R.string.mic_idle_label),
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.Text,
                            modifier = Modifier.clearAndSetSemantics { },
                        )
                    }
                    Spacer(Modifier.height(24.dp))

                    // Recognized Success Card
                    AnimatedVisibility(
                        visible = !devMode && micState == MicState.RECOGNIZED && recognizedPoi != null,
                        enter = if (reduceMotion) {
                            EnterTransition.None
                        } else {
                            fadeIn(tween(190, easing = MorphDecelerateEasing)) +
                                scaleIn(
                                    initialScale = 0.95f,
                                    animationSpec = tween(250, easing = MorphDecelerateEasing),
                                )
                        },
                        exit = if (reduceMotion) {
                            ExitTransition.None
                        } else {
                            fadeOut(tween(130)) +
                                scaleOut(
                                    targetScale = 0.97f,
                                    animationSpec = tween(130),
                                )
                        },
                    ) {
                        recognizedPoi?.let { poi ->
                            val poiUnavailable = currentTarget == VoiceInputTarget.DESTINATION &&
                                currentDestinationStatuses[poi.id]?.reachable == false
                            RecognizedPlaceConfirmation(
                                poi = poi,
                                target = target,
                                onConfirm = {
                                    if (!currentIsActive || hasConfirmedCurrentMatch || poiUnavailable) {
                                        return@RecognizedPlaceConfirmation
                                    }
                                    hasConfirmedCurrentMatch = true
                                    attemptTracker.invalidate()
                                    sessionHolder.value?.cancel()
                                    currentOnLocationConfirmed(poi.id)
                                },
                                canConfirm = isActive && !poiUnavailable && !hasConfirmedCurrentMatch,
                            )
                        }
                    }
                }
            }

            // Bottom Actions: always-visible list fallback, Ghi âm lại on error,
            // and Back anchored at the bottom of the destination screen.
            if ((showMainInput && !devMode) || target == VoiceInputTarget.DESTINATION) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (showMainInput && !devMode) {
                        if (micState == MicState.ERROR) {
                            VoiceNavButton(
                                text = stringResource(R.string.record_again_action),
                                onClick = { startRecordAgain() },
                                isPrimary = true,
                            )
                        }
                        VoiceNavButton(
                            text = stringResource(R.string.choose_from_list),
                            onClick = {
                                if (!currentIsActive) return@VoiceNavButton
                                attemptTracker.invalidate()
                                sessionHolder.value?.cancel()
                                ambiguousCandidates = emptyList()
                                if (micState == MicState.LISTENING ||
                                    micState == MicState.PROCESSING ||
                                    micState == MicState.AMBIGUOUS
                                ) {
                                    micState = MicState.IDLE
                                }
                                currentOnOpenListPicker()
                            },
                            isPrimary = false,
                            contentDescription = stringResource(R.string.choose_from_list_description),
                            leadingIcon = R.drawable.ic_list,
                        )
                    }
                    if (target == VoiceInputTarget.DESTINATION) {
                        VoiceNavBackButton(enabled = isActive)
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }

            if (target == VoiceInputTarget.ORIGIN && !isTalkBackEnabled) {
                TextButton(
                    onClick = {
                        if (devMode) closeDevMode() else {
                            cancelRecognition()
                            recognizedPoi = null
                            ambiguousCandidates = emptyList()
                            devCandidates = emptyList()
                            devMode = true
                            micState = MicState.IDLE
                        }
                    },
                    enabled = isActive,
                    modifier = Modifier.align(Alignment.TopEnd),
                ) { Text(if (devMode) "Đóng Devmode" else "Devmode") }
            }

        if (isActive && showMainInput && micState == MicState.AMBIGUOUS && ambiguousCandidates.size >= 2) {
            AmbiguousLocationMenuDialog(
                candidates = ambiguousCandidates,
                target = target,
                destinationStatuses = destinationStatuses,
                onSelectCandidate = { poi ->
                    val poiUnavailable = currentTarget == VoiceInputTarget.DESTINATION &&
                        currentDestinationStatuses[poi.id]?.reachable == false
                    if (!currentIsActive || hasConfirmedCurrentMatch || poiUnavailable) {
                        return@AmbiguousLocationMenuDialog
                    }
                    hasConfirmedCurrentMatch = true
                    ambiguousCandidates = emptyList()
                    attemptTracker.invalidate()
                    sessionHolder.value?.cancel()
                    currentOnLocationConfirmed(poi.id)
                },
                onRecordAgain = { startRecordAgain() },
                onDismiss = {
                    ambiguousCandidates = emptyList()
                    micState = MicState.IDLE
                },
            )
        }
    }
}

/**
 * Modal disambiguation menu opened immediately when voice input matches
 * multiple selectable campus places (such as "cổng phụ" or "tòa") or when
 * valid speech hypotheses point to different places.
 *
 * Uses a native Compose Dialog window so TalkBack moves accessibility focus
 * directly into the menu and announces the count-specific prompt once via
 * [paneTitle] without duplicating it inside a live region.
 */
@Composable
private fun AmbiguousLocationMenuDialog(
    candidates: List<PoiSummary>,
    target: VoiceInputTarget,
    destinationStatuses: Map<String, DestinationAvailability>,
    onSelectCandidate: (PoiSummary) -> Unit,
    onRecordAgain: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = MaterialTheme.voicePalette
    val promptText = stringResource(
        R.string.voice_ambiguous_menu_prompt,
        vietnameseCardinal(candidates.size),
    )
    val scrollState = rememberScrollState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = palette.Surface,
            border = BorderStroke(1.dp, palette.ControlOutline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = rememberResponsiveMaxWidth())
                .semantics { paneTitle = promptText },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Visual prompt; paneTitle already announces this exact text once
                // when the dialog opens, avoiding duplicate TalkBack reading.
                Text(
                    text = promptText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = palette.Text,
                    modifier = Modifier.clearAndSetSemantics { },
                )

                candidates.forEach { poi ->
                    val isUnavailable = target == VoiceInputTarget.DESTINATION &&
                        destinationStatuses[poi.id]?.reachable == false
                    val unavailableDescription = if (isUnavailable) {
                        "${poi.nameVi}, ${stringResource(R.string.destination_unavailable_badge)}"
                    } else {
                        null
                    }
                    VoiceNavButton(
                        text = if (isUnavailable) {
                            "${poi.nameVi} (${stringResource(R.string.destination_unavailable_badge)})"
                        } else {
                            poi.nameVi
                        },
                        onClick = { onSelectCandidate(poi) },
                        enabled = !isUnavailable,
                        isPrimary = false,
                        contentDescription = unavailableDescription,
                    )
                }

                HorizontalDivider(color = palette.BorderDivider)

                VoiceNavButton(
                    text = stringResource(R.string.record_again_action),
                    onClick = onRecordAgain,
                    isPrimary = false,
                )
            }
        }
    }
}

/**
 * Visual confirmation panel for a matched place.
 *
 * The panel itself is deliberately decorative for accessibility: the stable
 * status live region carries the recognized place and the confirm button is a
 * separate accessible action. This avoids announcing the same result twice
 * when AnimatedVisibility inserts the card.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun RecognizedPlaceConfirmation(
    poi: PoiSummary,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    canConfirm: Boolean = true,
    target: VoiceInputTarget = VoiceInputTarget.ORIGIN,
) {
    val palette = MaterialTheme.voicePalette
    val reduceMotion = rememberShouldReduceMotion()
    val navSharedScope = LocalNavSharedTransitionScope.current
    val navAnimatedScope = LocalNavAnimatedVisibilityScope.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth(),
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = palette.Raised,
            border = BorderStroke(1.dp, palette.ControlOutline),
            modifier = Modifier
                .fillMaxWidth()
                .clearAndSetSemantics { },
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = palette.Accent,
                    modifier = Modifier.size(24.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = poi.nameVi,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = palette.Text,
                        modifier = if (target == VoiceInputTarget.DESTINATION) {
                            Modifier.sharedPoiNameBounds(
                                sharedScope = navSharedScope,
                                animatedScope = navAnimatedScope,
                                key = RoutePoiMorphKey(VoiceInputTarget.DESTINATION, poi.id),
                                reduceMotion = reduceMotion,
                            )
                        } else {
                            Modifier
                        },
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        VoiceNavButton(
            text = stringResource(R.string.confirm_point_action),
            onClick = onConfirm,
            enabled = canConfirm,
            isPrimary = true,
            contentDescription = stringResource(R.string.confirm_point_description, poi.nameVi),
        )
    }
}

internal fun recognizedPlaceStatusMessage(context: Context, poi: PoiSummary): String =
    context.getString(R.string.voice_match_confirmed_action, poi.nameVi)

private fun VoiceFailure.messageRes(): Int = when (this) {
    VoiceFailure.PERMISSION_DENIED -> R.string.voice_permission_denied
    VoiceFailure.RECOGNITION_UNAVAILABLE -> R.string.voice_recognition_unavailable
    VoiceFailure.NO_SPEECH -> R.string.voice_no_speech_detected
    VoiceFailure.TIMEOUT -> R.string.voice_recognition_timeout
    VoiceFailure.NETWORK -> R.string.voice_network_error
    VoiceFailure.SERVICE -> R.string.voice_service_error
    VoiceFailure.UNRECOGNIZED_SPEECH -> R.string.voice_unrecognized_speech
    VoiceFailure.NO_MATCHING_LOCATION -> R.string.unrecognized_location_message
    VoiceFailure.AMBIGUOUS_LOCATION -> R.string.voice_ambiguous_location
}

private fun vibrateMicReady(context: Context) {
    try {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(
                        MIC_READY_VIBRATION_MS,
                        VibrationEffect.DEFAULT_AMPLITUDE,
                    ),
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(MIC_READY_VIBRATION_MS)
            }
        }
    } catch (_: Exception) {
        // Haptics are optional; never block voice capture if unavailable.
    }
}
