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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.hcmus.campusnav.R
import com.hcmus.campusnav.navigation.PoiSummary

enum class VoiceInputTarget {
    ORIGIN,
    DESTINATION,
}

enum class MicState {
    IDLE,
    LISTENING,
    RECOGNIZED,
    UNRECOGNIZED,
}

/**
 * SCREEN 2 & SCREEN 3 — Voice-First Location Input Screen
 *
 * Implements:
 * - Large central microphone button with 4 distinct states
 * - Speech-to-text recognition via Android SpeechRecognizer
 * - Automatic matching with VietnameseTextMatcher against available POIs
 * - Fallback to list selector if unrecognized or error occurs
 * - Persistent "Chọn bằng danh sách" bottom button
 */
@Composable
fun VoiceLocationInputScreen(
    target: VoiceInputTarget,
    pois: List<PoiSummary>,
    currentSelectedPoi: PoiSummary?,
    otherEndpointPoi: PoiSummary?,
    onLocationConfirmed: (String) -> Unit,
    onOpenListPicker: () -> Unit,
    onBack: (() -> Unit)? = null,
    onOpenDeveloperZone: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val palette = MaterialTheme.voicePalette

    var micState by remember { mutableStateOf(MicState.IDLE) }
    var recognizedPoi by remember { mutableStateOf<PoiSummary?>(null) }
    var statusMessage by remember { mutableStateOf("") }
    // Stable holder for SpeechRecognizer lifecycle to prevent leaks
    val recognizerHolder = remember { mutableStateOf<SpeechRecognizer?>(null) }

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

    // Process recognized spoken text
    fun processSpokenText(spokenText: String) {
        if (spokenText.isBlank()) {
            micState = MicState.UNRECOGNIZED
            statusMessage = context.getString(R.string.unrecognized_location_message)
            return
        }

        // Match against POIs using VietnameseTextMatcher
        val candidates = pois.filter { poi ->
            // Prevent picking the same endpoint
            if (otherEndpointPoi != null && poi.id == otherEndpointPoi.id) {
                false
            } else {
                VietnameseTextMatcher.matches(spokenText, poi)
            }
        }

        if (candidates.size == 1) {
            recognizedPoi = candidates.first()
            micState = MicState.RECOGNIZED
            statusMessage = context.getString(R.string.voice_match_confirmed, candidates.first().nameVi)
        } else {
            // Ambiguous or not found -> fallback to list
            micState = MicState.UNRECOGNIZED
            statusMessage = context.getString(R.string.unrecognized_location_message)
        }
    }

    // Speech recognition launcher
    fun startListening() {
        // Prevent duplicate recognition requests if already active
        if (micState == MicState.LISTENING) {
            return
        }

        // Check if any speech recognition service is available
        val isStandardAvailable = SpeechRecognizer.isRecognitionAvailable(context)
        val isOnDeviceAvailable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        } else {
            false
        }

        if (!isStandardAvailable && !isOnDeviceAvailable) {
            // Speech recognition not supported on device -> fallback directly to list
            micState = MicState.UNRECOGNIZED
            statusMessage = context.getString(R.string.unrecognized_location_message)
            onOpenListPicker()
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
                    micState = MicState.LISTENING
                    statusMessage = context.getString(R.string.listening_status)
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    statusMessage = "Đang xử lý giọng nói…"
                }

                override fun onError(error: Int) {
                    recognizer.cancel()
                    micState = MicState.UNRECOGNIZED
                    statusMessage = context.getString(R.string.unrecognized_location_message)
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spoken = matches?.firstOrNull().orEmpty()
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
            micState = MicState.UNRECOGNIZED
            statusMessage = context.getString(R.string.unrecognized_location_message)
        }
    }

    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        if (isGranted) {
            startListening()
        } else {
            micState = MicState.UNRECOGNIZED
            statusMessage = context.getString(R.string.unrecognized_location_message)
            onOpenListPicker()
        }
    }

    fun handleMicClick() {
        if (micState == MicState.LISTENING) {
            recognizerHolder.value?.stopListening()
            micState = MicState.IDLE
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
            recognizerHolder.value?.destroy()
            recognizerHolder.value = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.Background)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top Header
        Column(modifier = Modifier.fillMaxWidth()) {
            VoiceNavHeader(
                title = screenTitle,
                onBack = onBack,
                trailingContent = if (onOpenDeveloperZone != null) {
                    {
                        IconButton(
                            onClick = onOpenDeveloperZone,
                            modifier = Modifier
                                .size(48.dp)
                                .semantics {
                                    role = Role.Button
                                    contentDescription = "Chuyển sang chế độ chẩn đoán kỹ thuật"
                                },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_brand_symbol_dark),
                                contentDescription = null,
                                tint = palette.Muted,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                } else null,
            )

            // In destination mode: Display existing selected origin
            if (target == VoiceInputTarget.DESTINATION && otherEndpointPoi != null) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.Surface,
                    border = BorderStroke(1.dp, palette.BorderDivider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_origin_marker),
                            contentDescription = null,
                            tint = palette.Accent,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Điểm xuất phát: ${otherEndpointPoi.nameVi}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.Muted,
                        )
                    }
                }
            }
        }

        // Center Area: Large Microphone Button & Guidance States
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.weight(1f),
        ) {
            // Hero Title
            Text(
                text = screenTitle,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = palette.Text,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )

            Spacer(Modifier.height(16.dp))

            // State hint text
            Text(
                text = when (micState) {
                    MicState.LISTENING -> stringResource(R.string.listening_status)
                    MicState.RECOGNIZED -> statusMessage
                    MicState.UNRECOGNIZED -> statusMessage
                    else -> guideHint
                },
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    fontWeight = if (micState == MicState.LISTENING) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = when (micState) {
                    MicState.LISTENING -> palette.Accent
                    MicState.RECOGNIZED -> palette.Accent
                    MicState.UNRECOGNIZED -> palette.Muted
                    else -> palette.Muted
                },
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            Spacer(Modifier.height(36.dp))

            // Large Microphone Button
            VoiceMicButton(
                isListening = micState == MicState.LISTENING,
                onClick = { handleMicClick() },
            )

            Spacer(Modifier.height(28.dp))

            // Recognized Success Card (State 3)
            AnimatedVisibility(
                visible = micState == MicState.RECOGNIZED && recognizedPoi != null,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                recognizedPoi?.let { poi ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.Raised,
                            border = BorderStroke(2.dp, palette.Accent),
                            modifier = Modifier.fillMaxWidth(),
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
                            onClick = { onLocationConfirmed(poi.id) },
                            isPrimary = true,
                        )
                    }
                }
            }

            // Unrecognized Notice with Action (State 4)
            AnimatedVisibility(
                visible = micState == MicState.UNRECOGNIZED,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.Surface,
                    border = BorderStroke(1.dp, palette.BorderDivider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.unrecognized_location_message),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.Text,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(12.dp))
                        VoiceNavButton(
                            text = stringResource(R.string.choose_from_list),
                            onClick = onOpenListPicker,
                            isPrimary = true,
                            height = 48.dp,
                        )
                    }
                }
            }
        }

        // Bottom Action: Always accessible "Chọn bằng danh sách" button
        Column(modifier = Modifier.fillMaxWidth()) {
            VoiceNavButton(
                text = stringResource(R.string.choose_from_list),
                onClick = onOpenListPicker,
                isPrimary = false,
                contentDescription = "Chọn địa điểm từ danh sách",
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}
