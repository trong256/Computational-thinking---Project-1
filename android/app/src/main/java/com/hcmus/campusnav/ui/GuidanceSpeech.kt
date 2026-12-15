package com.hcmus.campusnav.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

internal const val STEP_SPEECH_DEBOUNCE_MS = 100L
internal const val STEP_REPLAY_CLEAR_MS = 100L

/**
 * Formats the Step Guidance screen's pane title by combining the destination
 * header with the active step instruction so TalkBack speaks both cleanly on
 * entry without falling back to the Activity label ("Voice Navigator").
 */
internal fun formatGuidancePaneTitle(
    headerTitle: String,
    stepText: String,
): String = buildString {
    val cleanHeader = headerTitle.trim()
    val cleanStep = stepText.trim()
    if (cleanHeader.isNotEmpty()) {
        append(cleanHeader)
        if (!cleanHeader.endsWith('.') && !cleanHeader.endsWith('!') && !cleanHeader.endsWith('?')) {
            append('.')
        }
    }
    if (cleanStep.isNotEmpty()) {
        if (isNotEmpty()) append(' ')
        append(cleanStep)
    }
}

/**
 * Coordinates TalkBack live-region announcements for [StepGuidanceScreen] using
 * TalkBack as the single speech engine (no separate app-owned TTS engine):
 *
 * - On initial entry (or returning from a dialog / background pause), returns
 *   "" so [paneTitle] speaks the destination and current step once without
 *   duplicating or interrupting the initial focused-button hint.
 * - On subsequent step or status changes, optionally debounces rapid taps and
 *   publishes the new step text to the assertive live region.
 * - On explicit replay (or when repeating identical text), clears to "" first
 *   so TalkBack receives a distinct text-change event every time.
 */
@Composable
internal fun rememberStepLiveAnnouncement(
    text: String,
    step: Int,
    replay: Int,
    active: Boolean,
    debounceMillis: Long = STEP_SPEECH_DEBOUNCE_MS,
    replayClearMillis: Long = STEP_REPLAY_CLEAR_MS,
): String {
    var published by remember { mutableStateOf("") }
    var hasEntered by remember { mutableStateOf(false) }
    var lastAnnouncedStep by remember { mutableIntStateOf(step) }
    var lastAnnouncedText by remember { mutableStateOf(text) }
    var lastReplay by remember { mutableIntStateOf(replay) }

    LaunchedEffect(active, step, text, replay) {
        if (!active) {
            published = ""
            hasEntered = false
            lastAnnouncedStep = step
            lastAnnouncedText = text
            lastReplay = replay
            return@LaunchedEffect
        }
        if (!hasEntered) {
            hasEntered = true
            lastAnnouncedStep = step
            lastAnnouncedText = text
            lastReplay = replay
            published = ""
            return@LaunchedEffect
        }

        val isReplay = replay != lastReplay
        val changed = step != lastAnnouncedStep || text != lastAnnouncedText
        if (!isReplay && !changed) return@LaunchedEffect

        if (isReplay || published == text) {
            published = ""
            delay(replayClearMillis.coerceAtLeast(1L))
            published = text
        } else {
            if (debounceMillis > 0L) {
                delay(debounceMillis)
            }
            published = text
        }

        lastAnnouncedStep = step
        lastAnnouncedText = text
        lastReplay = replay
    }

    return published
}
