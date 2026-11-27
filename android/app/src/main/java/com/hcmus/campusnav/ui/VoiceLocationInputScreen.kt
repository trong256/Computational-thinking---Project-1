package com.hcmus.campusnav.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.hcmus.campusnav.R
import com.hcmus.campusnav.navigation.PoiSummary
import com.hcmus.campusnav.state.EngineStatus

enum class VoiceInputTarget {
    ORIGIN,
    DESTINATION,
}

enum class MicState {
    IDLE,
    LISTENING,
    PROCESSING,
    RECOGNIZED,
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
    datasetSummary: String? = null,
) {
    val context = LocalContext.current
    val palette = MaterialTheme.voicePalette

    var micState by remember { mutableStateOf(MicState.IDLE) }
    var recognizedPoi by remember { mutableStateOf<PoiSummary?>(null) }
    var statusMessage by remember { mutableStateOf("") }
    // Stable holder for SpeechRecognizer lifecycle to prevent leaks
    val recognizerHolder = remember { mutableStateOf<SpeechRecognizer?>(null) }
    val attemptTracker = remember { VoiceRecognitionAttemptTracker() }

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

    val paneTitleText = if (target == VoiceInputTarget.ORIGIN) {
        stringResource(R.string.select_origin_title)
    } else {
        stringResource(R.string.select_destination_title)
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

    fun showFailure(failure: VoiceFailure) {
        attemptTracker.invalidate()
        recognizedPoi = null
        micState = MicState.ERROR
        statusMessage = context.getString(failure.messageRes())
    }

    // Process recognized spoken text without ever claiming a match unless
    // exactly one valid campus POI was found.
    fun processSpokenText(spokenText: String) {
        when (val result = VoiceRecognitionMatcher.match(spokenText, pois, otherEndpointPoi?.id)) {
            is VoiceMatchResult.Matched -> {
                recognizedPoi = result.poi
                micState = MicState.RECOGNIZED
                statusMessage = recognizedPlaceStatusMessage(context, result.poi)
            }
            is VoiceMatchResult.ConflictsWithOtherEndpoint -> {
                recognizedPoi = null
                micState = MicState.ERROR
                statusMessage = context.getString(
                    if (target == VoiceInputTarget.DESTINATION) {
                        R.string.origin_dest_same_warning
                    } else {
                        R.string.voice_origin_dest_conflict
                    },
                )
            }
            VoiceMatchResult.EmptySpeech -> showFailure(VoiceFailure.NO_SPEECH)
            VoiceMatchResult.NoMatchingPoi -> showFailure(VoiceFailure.NO_MATCHING_LOCATION)
            VoiceMatchResult.Ambiguous -> showFailure(VoiceFailure.AMBIGUOUS_LOCATION)
        }
    }

    // Speech recognition launcher
    fun startListening() {
        // Prevent duplicate recognition requests while one is active.
        if (micState == MicState.LISTENING || micState == MicState.PROCESSING) {
            return
        }

        val attemptId = attemptTracker.beginAttempt()

        // Retry feedback must be immediate; do not wait for onReadyForSpeech().
        recognizedPoi = null
        micState = MicState.LISTENING
        statusMessage = context.getString(R.string.listening_status)

        // Check if any speech recognition service is available
        val isStandardAvailable = SpeechRecognizer.isRecognitionAvailable(context)
        val isOnDeviceAvailable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        } else {
            false
        }

        if (!isStandardAvailable && !isOnDeviceAvailable) {
            showFailure(VoiceFailure.RECOGNITION_UNAVAILABLE)
            return
        }

        try {
            recognizerHolder.value?.destroy()
            recognizerHolder.value = null

            // On Android 12+ (API 31+), prefer on-device recognition engine if supported
            val recognizer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && isOnDeviceAvailable) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            } else {
                SpeechRecognizer.createSpeechRecognizer(context)
            }
            recognizerHolder.value = recognizer

            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    if (!attemptTracker.isActive(attemptId)) return
                    micState = MicState.LISTENING
                    statusMessage = context.getString(R.string.listening_status)
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    if (!attemptTracker.isActive(attemptId)) return
                    if (micState == MicState.LISTENING) {
                        micState = MicState.PROCESSING
                        statusMessage = context.getString(R.string.voice_processing_status)
                    }
                }

                override fun onError(error: Int) {
                    if (!attemptTracker.isActive(attemptId)) return
                    showFailure(voiceFailureForSpeechError(error))
                }

                override fun onResults(results: Bundle?) {
                    if (!attemptTracker.isActive(attemptId)) return
                    attemptTracker.invalidate()
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spoken = matches?.firstOrNull { it.isNotBlank() }.orEmpty()
                    processSpokenText(spoken)
                }

                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                // Request offline / on-device processing where supported by the recognition service
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
            recognizer.startListening(intent)
        } catch (_: Exception) {
            showFailure(VoiceFailure.SERVICE)
        }
    }

    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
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
        recognizerHolder.value?.cancel()
        recognizedPoi = null
        micState = MicState.IDLE
        statusMessage = context.getString(R.string.voice_recognition_cancelled)
    }

    fun handleMicClick() {
        if (micState == MicState.LISTENING) {
            cancelRecognition()
            return
        }
        if (micState == MicState.PROCESSING) {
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

    DisposableEffect(Unit) {
        onDispose {
            attemptTracker.invalidate()
            recognizerHolder.value?.destroy()
            recognizerHolder.value = null
        }
    }

    // Dynamic only. The static onboarding paragraph is rendered separately and
    // must never be part of this live region, or it will be announced again
    // every time the recognition state returns to idle.
    val dynamicStatus = when (micState) {
        MicState.LISTENING -> stringResource(R.string.listening_status)
        MicState.PROCESSING -> stringResource(R.string.voice_processing_status)
        MicState.RECOGNIZED,
        MicState.ERROR -> statusMessage
        MicState.IDLE -> statusMessage.ifBlank { dataStatusMessage.orEmpty() }
    }

    val showLoadingSpinner =
        (engineStatus == EngineStatus.STARTING && micState == MicState.IDLE) ||
            micState == MicState.PROCESSING

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.Background)
            .semantics { paneTitle = paneTitleText },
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
                if (target == VoiceInputTarget.ORIGIN && showMainInput && micState != MicState.RECOGNIZED) {
                    Text(
                        text = stringResource(R.string.rehearsal_purpose_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = palette.Muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                }

                // Single Hero Question Heading (no duplicate top-bar question).
                Text(
                    text = screenTitle,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 28.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = palette.Text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .semantics { heading() },
                )

                if (showMainInput && micState != MicState.RECOGNIZED) {
                    Spacer(Modifier.height(8.dp))
                    // Static explanatory content: accessible through normal
                    // traversal, never a live region.
                    Text(
                        text = guideHint,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = palette.Muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    )
                    if (!datasetSummary.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = datasetSummary,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                            color = palette.Muted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                        )
                    }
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
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }

                // Campus-data failure or empty state: a clear retry action and no
                // misleading mic/list fallback.
                if (isDataError || isCampusDataEmpty) {
                    Spacer(Modifier.height(16.dp))
                    VoiceNavButton(
                        text = stringResource(R.string.retry),
                        onClick = onRetryEngine,
                        isPrimary = false,
                    )
                }

                if (showMainInput) {
                    Spacer(Modifier.height(24.dp))

                    // Large Microphone Button
                    VoiceMicButton(
                        isListening = micState == MicState.LISTENING,
                        enabled = micState != MicState.PROCESSING,
                        isProcessing = micState == MicState.PROCESSING,
                        onClick = { handleMicClick() },
                    )

                    Spacer(Modifier.height(24.dp))

                    // Recognized Success Card
                    AnimatedVisibility(
                        visible = micState == MicState.RECOGNIZED && recognizedPoi != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        recognizedPoi?.let { poi ->
                            RecognizedPlaceConfirmation(
                                poi = poi,
                                onConfirm = { onLocationConfirmed(poi.id) },
                            )
                        }
                    }
                }
            }

            // Bottom Action: list fallback only when usable POIs are available.
            if (showMainInput) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    VoiceNavButton(
                        text = stringResource(R.string.choose_from_list),
                        onClick = onOpenListPicker,
                        isPrimary = false,
                        contentDescription = stringResource(R.string.choose_from_list_description),
                    )
                    Spacer(Modifier.height(8.dp))
                }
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
@Composable
internal fun RecognizedPlaceConfirmation(
    poi: PoiSummary,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.voicePalette

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth(),
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.Raised,
            border = BorderStroke(2.dp, palette.Accent),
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
                    )
                    if (poi.zone.isNotBlank()) {
                        Text(
                            text = poi.zone,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.Muted,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        VoiceNavButton(
            text = stringResource(R.string.confirm_point_action),
            onClick = onConfirm,
            isPrimary = true,
            contentDescription = stringResource(R.string.confirm_point_description, poi.nameVi),
        )
    }
}

internal fun recognizedPlaceStatusMessage(context: Context, poi: PoiSummary): String {
    return if (poi.zone.isNotBlank()) {
        context.getString(R.string.voice_match_confirmed_zone_action, poi.nameVi, poi.zone)
    } else {
        context.getString(R.string.voice_match_confirmed_action, poi.nameVi)
    }
}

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
