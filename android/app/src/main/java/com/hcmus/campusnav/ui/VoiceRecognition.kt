package com.hcmus.campusnav.ui

import android.speech.SpeechRecognizer
import com.hcmus.campusnav.navigation.PoiSummary
import java.util.Locale

private const val MAX_BIASING_STRINGS = 100

/**
 * Outcome of matching recognized speech against the campus POI list.
 *
 * Keeping this matching outside the composable makes the important distinction
 * between "nothing was heard", "something was heard but no POI matched",
 * disambiguation across multiple candidate places, and a genuine single match
 * explicit and testable.
 */
sealed interface VoiceMatchResult {
    data class Matched(val poi: PoiSummary) : VoiceMatchResult
    data class Ambiguous(val candidates: List<PoiSummary>) : VoiceMatchResult
    data class ConflictsWithOtherEndpoint(val poi: PoiSummary) : VoiceMatchResult
    data object EmptySpeech : VoiceMatchResult
    data object NoMatchingPoi : VoiceMatchResult
}

/**
 * Collects selectable POI names and aliases for Android 13+ speech biasing
 * (`RecognizerIntent.EXTRA_BIASING_STRINGS`).
 */
internal fun buildVoiceBiasingStrings(
    pois: List<PoiSummary>,
    excludedPoiId: String? = null,
): List<String> {
    val selectable = if (excludedPoiId == null) {
        pois
    } else {
        pois.filter { it.id != excludedPoiId }
    }
    val seen = LinkedHashSet<String>()
    val result = mutableListOf<String>()

    fun addCandidate(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return
        val key = trimmed.lowercase(Locale.ROOT)
        if (seen.add(key) && result.size < MAX_BIASING_STRINGS) {
            result.add(trimmed)
        }
    }

    for (poi in selectable) {
        addCandidate(poi.nameVi)
        for (alias in poi.aliases) {
            addCandidate(alias)
        }
    }
    return result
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
    ): VoiceMatchResult = matchCandidates(
        spokenCandidates = listOf(spokenText),
        pois = pois,
        excludedPoiId = excludedPoiId,
    )

    fun matchCandidates(
        spokenCandidates: List<String>,
        pois: List<PoiSummary>,
        excludedPoiId: String? = null,
    ): VoiceMatchResult {
        // VietnameseTextMatcher treats a token-less query as a match-all search
        // query. Speech input containing only whitespace or punctuation must
        // never become a false positive here.
        val nonEmptyCandidates = spokenCandidates
            .map { it.trim() }
            .filter { candidate -> candidate.isNotEmpty() && candidate.any { it.isLetterOrDigit() } }
        if (nonEmptyCandidates.isEmpty()) {
            return VoiceMatchResult.EmptySpeech
        }

        val specificMatches = LinkedHashMap<String, PoiSummary>()
        val ambiguousMatches = LinkedHashMap<String, PoiSummary>()
        var conflictingExcludedPoi: PoiSummary? = null

        for (utterance in nonEmptyCandidates) {
            val allHits = matchSingleUtterance(utterance, pois)
            when (allHits.size) {
                0 -> Unit
                1 -> {
                    val hit = allHits.single()
                    if (hit.id == excludedPoiId) {
                        if (conflictingExcludedPoi == null) {
                            conflictingExcludedPoi = hit
                        }
                    } else {
                        specificMatches.putIfAbsent(hit.id, hit)
                    }
                }
                else -> {
                    val selectableHits = if (excludedPoiId == null) {
                        allHits
                    } else {
                        allHits.filter { it.id != excludedPoiId }
                    }
                    for (hit in selectableHits) {
                        ambiguousMatches.putIfAbsent(hit.id, hit)
                    }
                }
            }
        }

        return when {
            specificMatches.size == 1 -> VoiceMatchResult.Matched(specificMatches.values.single())
            specificMatches.size > 1 -> VoiceMatchResult.Ambiguous(specificMatches.values.toList())
            conflictingExcludedPoi != null -> VoiceMatchResult.ConflictsWithOtherEndpoint(conflictingExcludedPoi)
            ambiguousMatches.size == 1 -> VoiceMatchResult.Matched(ambiguousMatches.values.single())
            ambiguousMatches.size > 1 -> VoiceMatchResult.Ambiguous(ambiguousMatches.values.toList())
            else -> VoiceMatchResult.NoMatchingPoi
        }
    }

    private fun matchSingleUtterance(
        utterance: String,
        pois: List<PoiSummary>,
    ): List<PoiSummary> {
        val direct = matchDirectQuery(utterance, pois)
        if (direct.isNotEmpty()) return direct

        val stripped = VietnameseTextMatcher.stripNaturalSpeechWrappers(utterance)
        if (stripped.isNotEmpty() && stripped != VietnameseTextMatcher.normalize(utterance)) {
            val strippedMatches = matchDirectQuery(stripped, pois)
            if (strippedMatches.isNotEmpty()) return strippedMatches
        }

        return VietnameseTextMatcher.findContainedPoiPhrases(utterance, pois)
    }

    private fun matchDirectQuery(
        query: String,
        pois: List<PoiSummary>,
    ): List<PoiSummary> {
        // Tier 1: exact canonical name or ID match takes precedence over
        // cross-field or alias overlap (for example "Lối vào Tòa C" -> N12
        // rather than colliding with N11 "Lối vào Tòa I gần Tòa C").
        val exactMatches = pois.filter { VietnameseTextMatcher.matchesExactNameOrId(query, it) }
        if (exactMatches.isNotEmpty()) {
            return exactMatches
        }

        // Tier 2: single-field match avoids mixing tokens from unrelated fields
        // (such as "sảnh tòa i" + zone/name "Tòa C" on N11 matching "sảnh tòa c").
        val singleFieldMatches = pois.filter { VietnameseTextMatcher.matchesSingleField(query, it) }
        if (singleFieldMatches.isNotEmpty()) {
            return singleFieldMatches
        }

        return pois.filter { VietnameseTextMatcher.matches(query, it) }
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
