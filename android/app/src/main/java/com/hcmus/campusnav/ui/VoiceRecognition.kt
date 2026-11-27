package com.hcmus.campusnav.ui

import android.speech.SpeechRecognizer
import com.hcmus.campusnav.navigation.PoiSummary

/**
 * Outcome of matching recognized speech against the campus POI list.
 *
 * Keeping this matching outside the composable makes the important distinction
 * between "nothing was heard", "something was heard but no POI matched", and a
 * genuine successful match explicit and testable.
 */
sealed interface VoiceMatchResult {
    data class Matched(val poi: PoiSummary) : VoiceMatchResult
    data class ConflictsWithOtherEndpoint(val poi: PoiSummary) : VoiceMatchResult
    data object EmptySpeech : VoiceMatchResult
    data object NoMatchingPoi : VoiceMatchResult
    data object Ambiguous : VoiceMatchResult
}

/**
 * Tracks the lifetime of a single SpeechRecognizer attempt. Callbacks carry
 * the attempt ID they were created with and must be ignored once that attempt
 * is no longer active. This prevents canceled or superseded results from
 * changing the recognized POI or starting navigation.
 */
class VoiceRecognitionAttemptTracker {
    private var activeAttemptId: Long = 0L

    fun beginAttempt(): Long {
        activeAttemptId += 1
        return activeAttemptId
    }

    fun invalidate() {
        activeAttemptId += 1
    }

    fun isActive(attemptId: Long): Boolean = attemptId == activeAttemptId
}

object VoiceRecognitionMatcher {

    fun match(
        spokenText: String,
        pois: List<PoiSummary>,
        excludedPoiId: String? = null,
    ): VoiceMatchResult {
        // VietnameseTextMatcher treats a token-less query as a match-all search
        // query. Speech input containing only punctuation must never become a
        // false positive here.
        if (spokenText.isBlank() || spokenText.none { it.isLetterOrDigit() }) {
            return VoiceMatchResult.EmptySpeech
        }

        // Tier 1: exact canonical name or ID match takes precedence over
        // cross-field or alias overlap (for example "Lối vào Tòa C" -> N12
        // rather than colliding with N11 "Lối vào Tòa I gần Tòa C").
        val exactMatches = pois.filter { VietnameseTextMatcher.matchesExactNameOrId(spokenText, it) }
        if (exactMatches.size == 1) {
            val hit = exactMatches.single()
            return if (hit.id == excludedPoiId) {
                VoiceMatchResult.ConflictsWithOtherEndpoint(hit)
            } else {
                VoiceMatchResult.Matched(hit)
            }
        }

        // Tier 2: single-field match avoids mixing tokens from unrelated fields
        // (such as "sảnh tòa i" + zone/name "Tòa C" on N11 matching "sảnh tòa c").
        val singleFieldMatches = pois.filter { VietnameseTextMatcher.matchesSingleField(spokenText, it) }
        val candidates = singleFieldMatches.ifEmpty {
            pois.filter { VietnameseTextMatcher.matches(spokenText, it) }
        }

        return when (candidates.size) {
            0 -> VoiceMatchResult.NoMatchingPoi
            1 -> {
                val hit = candidates.single()
                if (hit.id == excludedPoiId) {
                    VoiceMatchResult.ConflictsWithOtherEndpoint(hit)
                } else {
                    VoiceMatchResult.Matched(hit)
                }
            }
            else -> {
                val conflicting = excludedPoiId?.let { id ->
                    candidates.firstOrNull { it.id == id }
                }
                if (conflicting != null) {
                    VoiceMatchResult.ConflictsWithOtherEndpoint(conflicting)
                } else {
                    VoiceMatchResult.Ambiguous
                }
            }
        }
    }
}

/**
 * User-facing speech recognition failure categories. Each category gets a
 * distinct Vietnamese status message in the voice input screen.
 */
enum class VoiceFailure {
    PERMISSION_DENIED,
    RECOGNITION_UNAVAILABLE,
    NO_SPEECH,
    TIMEOUT,
    NETWORK,
    SERVICE,
    UNRECOGNIZED_SPEECH,
    NO_MATCHING_LOCATION,
    AMBIGUOUS_LOCATION,
}

/**
 * Maps Android SpeechRecognizer error codes to the feedback categories that
 * are shown to the user. Unknown service-specific errors are treated as a
 * generic recognition-service failure rather than as a successful result.
 */
fun voiceFailureForSpeechError(errorCode: Int): VoiceFailure = when (errorCode) {
    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> VoiceFailure.PERMISSION_DENIED
    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> VoiceFailure.NO_SPEECH
    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> VoiceFailure.TIMEOUT
    SpeechRecognizer.ERROR_NETWORK -> VoiceFailure.NETWORK
    SpeechRecognizer.ERROR_NO_MATCH -> VoiceFailure.UNRECOGNIZED_SPEECH
    else -> VoiceFailure.SERVICE
}
