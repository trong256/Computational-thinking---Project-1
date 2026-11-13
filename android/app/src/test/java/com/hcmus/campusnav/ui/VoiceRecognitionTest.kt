package com.hcmus.campusnav.ui

import android.speech.SpeechRecognizer
import com.hcmus.campusnav.navigation.PoiSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class VoiceRecognitionTest {

    private lateinit var samplePois: List<PoiSummary>

    @Before
    fun setup() {
        samplePois = listOf(
            PoiSummary(
                id = "N01",
                nameVi = "Cổng chính",
                aliases = listOf("cổng số 1", "cổng trường"),
                zone = "Khu A",
                isPoi = true,
                arrivalCue = "Cổng chính khuôn viên trường",
            ),
            PoiSummary(
                id = "N02",
                nameVi = "Thư viện trung tâm",
                aliases = listOf("thư viện"),
                zone = "Khu học tập",
                isPoi = true,
                arrivalCue = "Cửa chính thư viện",
            ),
            PoiSummary(
                id = "N03",
                nameVi = "Thư viện chi nhánh",
                aliases = emptyList(),
                zone = "Khu B",
                isPoi = true,
                arrivalCue = null,
            ),
            PoiSummary(
                id = "N04",
                nameVi = "Nhà học A",
                aliases = listOf("giảng đường A"),
                zone = "Khu A",
                isPoi = true,
                arrivalCue = null,
            ),
        )
    }

    @Test
    fun `single matching POI is recognized`() {
        val result = VoiceRecognitionMatcher.match("thư viện trung tâm", samplePois)

        assertTrue(result is VoiceMatchResult.Matched)
        assertEquals("N02", (result as VoiceMatchResult.Matched).poi.id)
    }

    @Test
    fun `unaccented speech still matches exactly one POI`() {
        val result = VoiceRecognitionMatcher.match("thu vien trung tam", samplePois)

        assertTrue(result is VoiceMatchResult.Matched)
        assertEquals("N02", (result as VoiceMatchResult.Matched).poi.id)
    }

    @Test
    fun `ambiguous speech does not claim a recognized location`() {
        val result = VoiceRecognitionMatcher.match("thư viện", samplePois)

        assertSame(VoiceMatchResult.Ambiguous, result)
    }

    @Test
    fun `spoken text with no campus POI produces no match`() {
        val result = VoiceRecognitionMatcher.match("sân vận động quốc tế", samplePois)

        assertSame(VoiceMatchResult.NoMatchingPoi, result)
    }

    @Test
    fun `blank speech is reported as empty rather than a successful match`() {
        assertSame(VoiceMatchResult.EmptySpeech, VoiceRecognitionMatcher.match("", samplePois))
        assertSame(VoiceMatchResult.EmptySpeech, VoiceRecognitionMatcher.match("   ", samplePois))
    }

    @Test
    fun `punctuation-only speech cannot match a POI through blank-query behavior`() {
        assertSame(VoiceMatchResult.EmptySpeech, VoiceRecognitionMatcher.match("!!!", samplePois))
        assertSame(VoiceMatchResult.EmptySpeech, VoiceRecognitionMatcher.match("...", samplePois))
    }

    @Test
    fun `matching the other endpoint returns an explicit conflict`() {
        val result = VoiceRecognitionMatcher.match(
            spokenText = "cổng chính",
            pois = samplePois,
            excludedPoiId = "N01",
        )

        assertTrue(result is VoiceMatchResult.ConflictsWithOtherEndpoint)
        assertEquals("N01", (result as VoiceMatchResult.ConflictsWithOtherEndpoint).poi.id)
    }

    @Test
    fun `conflicting endpoint is reported instead of a generic no-match`() {
        val result = VoiceRecognitionMatcher.match(
            spokenText = "thu vien trung tam",
            pois = samplePois,
            excludedPoiId = "N02",
        )

        assertTrue(result is VoiceMatchResult.ConflictsWithOtherEndpoint)
        assertEquals("N02", (result as VoiceMatchResult.ConflictsWithOtherEndpoint).poi.id)
    }

    @Test
    fun `canceled recognition attempts are invalidated before late callbacks`() {
        val tracker = VoiceRecognitionAttemptTracker()
        val firstAttempt = tracker.beginAttempt()

        assertTrue(tracker.isActive(firstAttempt))
        tracker.invalidate()
        assertFalse(tracker.isActive(firstAttempt))

        val secondAttempt = tracker.beginAttempt()
        assertTrue(tracker.isActive(secondAttempt))
        assertFalse(tracker.isActive(firstAttempt))
    }

    @Test
    fun `starting a new attempt makes the previous attempt stale`() {
        val tracker = VoiceRecognitionAttemptTracker()
        val firstAttempt = tracker.beginAttempt()
        val secondAttempt = tracker.beginAttempt()

        assertTrue(tracker.isActive(secondAttempt))
        assertFalse(tracker.isActive(firstAttempt))
    }

    @Test
    fun `speech errors are mapped to distinct user-facing failures`() {
        assertEquals(
            VoiceFailure.PERMISSION_DENIED,
            voiceFailureForSpeechError(SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS),
        )
        assertEquals(
            VoiceFailure.NO_SPEECH,
            voiceFailureForSpeechError(SpeechRecognizer.ERROR_SPEECH_TIMEOUT),
        )
        assertEquals(
            VoiceFailure.TIMEOUT,
            voiceFailureForSpeechError(SpeechRecognizer.ERROR_NETWORK_TIMEOUT),
        )
        assertEquals(
            VoiceFailure.NETWORK,
            voiceFailureForSpeechError(SpeechRecognizer.ERROR_NETWORK),
        )
        assertEquals(
            VoiceFailure.UNRECOGNIZED_SPEECH,
            voiceFailureForSpeechError(SpeechRecognizer.ERROR_NO_MATCH),
        )
        assertEquals(
            VoiceFailure.SERVICE,
            voiceFailureForSpeechError(SpeechRecognizer.ERROR_SERVER),
        )
        assertEquals(
            VoiceFailure.SERVICE,
            voiceFailureForSpeechError(SpeechRecognizer.ERROR_CLIENT),
        )
        assertEquals(
            VoiceFailure.SERVICE,
            voiceFailureForSpeechError(-1),
        )
    }
}
