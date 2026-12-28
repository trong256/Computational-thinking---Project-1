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

        assertTrue(result is VoiceMatchResult.Ambiguous)
        assertEquals(
            listOf("N02", "N03"),
            (result as VoiceMatchResult.Ambiguous).candidates.map { it.id },
        )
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

    @Test
    fun `finalized nine surveyed POIs resolve cleanly without N11-N12 collision`() {
        val surveyedPois = listOf(
            PoiSummary("N01", "Cổng phụ trái", listOf("cổng phụ trái", "cổng phụ 1", "cổng bên trái"), "Khu vực cổng phụ", true, null),
            PoiSummary("N02", "Cổng phụ phải", listOf("cổng phụ phải", "cổng phụ 2", "cổng bên phải"), "Khu vực cổng phụ", true, null),
            PoiSummary("N10", "Bồn cây trước Tòa B", listOf("bồn cây trước tòa b", "lối vào tòa b"), "Khu vực Tòa B", true, null),
            PoiSummary("N11", "Lối vào Tòa I gần Tòa C", listOf("lối vào tòa i gần tòa c", "sảnh tòa i", "tòa i"), "Khu vực Tòa I", true, null),
            PoiSummary("N12", "Lối vào Tòa C", listOf("lối vào tòa c", "sảnh tòa c", "tòa c"), "Khu vực Tòa C", true, null),
            PoiSummary("N13", "Lối vào hành lang Tòa A", listOf("lối vào tòa a", "hành lang tòa a", "sảnh tòa a", "tòa a"), "Khu vực Tòa A", true, null),
            PoiSummary("N14", "Giao Tòa B và Tòa F", listOf("giao tòa b và f", "ngã ba b f", "điểm nối b f"), "Khu vực Tòa B-F", true, null),
            PoiSummary("N16", "Giao Tòa C và Tòa F", listOf("giao tòa c và f", "ngã ba c f", "điểm nối c f"), "Khu vực Tòa C-F", true, null),
            PoiSummary("N18", "Lối vào Giảng đường 1", listOf("lối vào giảng đường 1", "cửa giảng đường 1", "gd1"), "Khu vực Giảng đường 1", true, null),
        )

        for (poi in surveyedPois) {
            val byName = VoiceRecognitionMatcher.match(poi.nameVi, surveyedPois)
            assertTrue("Expected Matched for ${poi.id} name", byName is VoiceMatchResult.Matched)
            assertEquals(poi.id, (byName as VoiceMatchResult.Matched).poi.id)

            val byId = VoiceRecognitionMatcher.match(poi.id, surveyedPois)
            assertTrue("Expected Matched for ${poi.id} id", byId is VoiceMatchResult.Matched)
            assertEquals(poi.id, (byId as VoiceMatchResult.Matched).poi.id)
        }

        val n11ToN12ByName = VoiceRecognitionMatcher.match("Lối vào Tòa C", surveyedPois, excludedPoiId = "N11")
        assertTrue(n11ToN12ByName is VoiceMatchResult.Matched)
        assertEquals("N12", (n11ToN12ByName as VoiceMatchResult.Matched).poi.id)

        val n11ToN12ByAlias = VoiceRecognitionMatcher.match("sanh toa c", surveyedPois, excludedPoiId = "N11")
        assertTrue(n11ToN12ByAlias is VoiceMatchResult.Matched)
        assertEquals("N12", (n11ToN12ByAlias as VoiceMatchResult.Matched).poi.id)

        val gd1 = VoiceRecognitionMatcher.match("gd1", surveyedPois, excludedPoiId = "N02")
        assertTrue(gd1 is VoiceMatchResult.Matched)
        assertEquals("N18", (gd1 as VoiceMatchResult.Matched).poi.id)

        val congPhu = VoiceRecognitionMatcher.match("cổng phụ", surveyedPois)
        assertTrue(congPhu is VoiceMatchResult.Ambiguous)
        assertEquals(listOf("N01", "N02"), (congPhu as VoiceMatchResult.Ambiguous).candidates.map { it.id })

        val toaC = VoiceRecognitionMatcher.match("tòa c", surveyedPois)
        assertTrue(toaC is VoiceMatchResult.Ambiguous)
        assertEquals(listOf("N11", "N12", "N16"), (toaC as VoiceMatchResult.Ambiguous).candidates.map { it.id })
        assertSame(VoiceMatchResult.NoMatchingPoi, VoiceRecognitionMatcher.match("N17", surveyedPois))
    }

    private val currentSurveyedPois = listOf(
        PoiSummary("N01", "Cổng phụ trái", listOf("cổng phụ trái", "cổng phụ 1", "cổng bên trái"), "Khu vực cổng phụ", true, null),
        PoiSummary("N02", "Cổng phụ phải", listOf("cổng phụ phải", "cổng phụ 2", "cổng bên phải"), "Khu vực cổng phụ", true, null),
        PoiSummary("N10", "Tòa B", listOf("bồn cây trước tòa b", "lối vào tòa b"), "Khu vực Tòa B", true, null),
        PoiSummary("N11", "Tòa I", listOf("lối vào tòa i gần tòa c", "sảnh tòa i", "tòa i"), "Khu vực Tòa I", true, null),
        PoiSummary("N12", "Tòa C", listOf("lối vào tòa c", "sảnh tòa c", "tòa c"), "Khu vực Tòa C", true, null),
        PoiSummary("N13", "Tòa A", listOf("lối vào tòa a", "hành lang tòa a", "sảnh tòa a", "tòa a"), "Khu vực Tòa A", true, null),
        PoiSummary("N18", "Giảng đường 1", listOf("giảng đường một", "lối vào giảng đường 1", "gd1"), "Khu vực Giảng đường 1", true, null),
    )

    @Test
    fun `second recognition result matches when first result is phonetically distorted`() {
        val result = VoiceRecognitionMatcher.matchCandidates(
            spokenCandidates = listOf("tòa bê", "Tòa B"),
            pois = currentSurveyedPois,
        )

        assertTrue("Expected Matched(N10), got $result", result is VoiceMatchResult.Matched)
        assertEquals("N10", (result as VoiceMatchResult.Matched).poi.id)
    }

    @Test
    fun `single result matching still works when recognizer returns only one candidate`() {
        val result = VoiceRecognitionMatcher.matchCandidates(
            spokenCandidates = listOf("tòa b"),
            pois = currentSurveyedPois,
        )

        assertTrue(result is VoiceMatchResult.Matched)
        assertEquals("N10", (result as VoiceMatchResult.Matched).poi.id)
    }

    @Test
    fun `natural Vietnamese phrasing matches exact place with or without diacritics`() {
        val accented = VoiceRecognitionMatcher.matchCandidates(
            spokenCandidates = listOf("cho tôi đến Tòa B"),
            pois = currentSurveyedPois,
        )
        assertTrue("Expected Matched(N10), got $accented", accented is VoiceMatchResult.Matched)
        assertEquals("N10", (accented as VoiceMatchResult.Matched).poi.id)

        val unaccented = VoiceRecognitionMatcher.matchCandidates(
            spokenCandidates = listOf("cho toi den toa a"),
            pois = currentSurveyedPois,
        )
        assertTrue("Expected Matched(N13), got $unaccented", unaccented is VoiceMatchResult.Matched)
        assertEquals("N13", (unaccented as VoiceMatchResult.Matched).poi.id)

        val polite = VoiceRecognitionMatcher.matchCandidates(
            spokenCandidates = listOf("tôi đang ở Tòa A ạ"),
            pois = currentSurveyedPois,
        )
        assertTrue("Expected Matched(N13), got $polite", polite is VoiceMatchResult.Matched)
        assertEquals("N13", (polite as VoiceMatchResult.Matched).poi.id)

        val aliasNatural = VoiceRecognitionMatcher.matchCandidates(
            spokenCandidates = listOf("dẫn tôi tới giảng đường một nhé"),
            pois = currentSurveyedPois,
        )
        assertTrue("Expected Matched(N18), got $aliasNatural", aliasNatural is VoiceMatchResult.Matched)
        assertEquals("N18", (aliasNatural as VoiceMatchResult.Matched).poi.id)
    }

    @Test
    fun `carrier phrase without any place name returns NoMatchingPoi`() {
        val result = VoiceRecognitionMatcher.matchCandidates(
            spokenCandidates = listOf("cho tôi đến"),
            pois = currentSurveyedPois,
        )

        assertSame(VoiceMatchResult.NoMatchingPoi, result)
    }

    @Test
    fun `phonetically unmatched phrase toa be alone does not falsely match all buildings`() {
        val result = VoiceRecognitionMatcher.matchCandidates(
            spokenCandidates = listOf("tòa bê"),
            pois = currentSurveyedPois,
        )

        assertSame(VoiceMatchResult.NoMatchingPoi, result)
    }

    @Test
    fun `generic cong phu returns both side gates for disambiguation menu`() {
        val direct = VoiceRecognitionMatcher.matchCandidates(
            spokenCandidates = listOf("cổng phụ"),
            pois = currentSurveyedPois,
        )
        assertTrue("Expected Ambiguous, got $direct", direct is VoiceMatchResult.Ambiguous)
        assertEquals(
            listOf("N01", "N02"),
            (direct as VoiceMatchResult.Ambiguous).candidates.map { it.id },
        )

        val natural = VoiceRecognitionMatcher.matchCandidates(
            spokenCandidates = listOf("cho tôi đến cổng phụ"),
            pois = currentSurveyedPois,
        )
        assertTrue("Expected Ambiguous, got $natural", natural is VoiceMatchResult.Ambiguous)
        assertEquals(
            listOf("N01", "N02"),
            (natural as VoiceMatchResult.Ambiguous).candidates.map { it.id },
        )
    }

    @Test
    fun `generic building group toa returns all selectable buildings and excludes origin on destination step`() {
        val originResult = VoiceRecognitionMatcher.matchCandidates(
            spokenCandidates = listOf("tòa"),
            pois = currentSurveyedPois,
        )
        assertTrue("Expected Ambiguous, got $originResult", originResult is VoiceMatchResult.Ambiguous)
        assertEquals(
            listOf("N10", "N11", "N12", "N13"),
            (originResult as VoiceMatchResult.Ambiguous).candidates.map { it.id },
        )

        val destinationResult = VoiceRecognitionMatcher.matchCandidates(
            spokenCandidates = listOf("tòa"),
            pois = currentSurveyedPois,
            excludedPoiId = "N10",
        )
        assertTrue("Expected Ambiguous, got $destinationResult", destinationResult is VoiceMatchResult.Ambiguous)
        assertEquals(
            listOf("N11", "N12", "N13"),
            (destinationResult as VoiceMatchResult.Ambiguous).candidates.map { it.id },
        )
    }

    @Test
    fun `multiple valid recognition hypotheses pointing to different POIs return Ambiguous menu candidates`() {
        val result = VoiceRecognitionMatcher.matchCandidates(
            spokenCandidates = listOf("tòa bê", "Tòa B", "Tòa C"),
            pois = currentSurveyedPois,
        )

        assertTrue("Expected Ambiguous, got $result", result is VoiceMatchResult.Ambiguous)
        assertEquals(
            listOf("N10", "N12"),
            (result as VoiceMatchResult.Ambiguous).candidates.map { it.id },
        )
    }

    @Test
    fun `specific match is preserved when a lower-ranked hypothesis is only a vague fallback`() {
        val result = VoiceRecognitionMatcher.matchCandidates(
            spokenCandidates = listOf("Tòa B", "tòa"),
            pois = currentSurveyedPois,
        )

        assertTrue("Expected Matched(N10), got $result", result is VoiceMatchResult.Matched)
        assertEquals("N10", (result as VoiceMatchResult.Matched).poi.id)
    }

    @Test
    fun `destination speech matching only the already chosen origin reports endpoint conflict`() {
        val result = VoiceRecognitionMatcher.matchCandidates(
            spokenCandidates = listOf("Cổng phụ trái", "cổng phụ"),
            pois = currentSurveyedPois,
            excludedPoiId = "N01",
        )

        assertTrue("Expected ConflictsWithOtherEndpoint, got $result", result is VoiceMatchResult.ConflictsWithOtherEndpoint)
        assertEquals("N01", (result as VoiceMatchResult.ConflictsWithOtherEndpoint).poi.id)
    }

    @Test
    fun `biasing strings include selectable names and aliases and exclude the other endpoint`() {
        val originBiasing = buildVoiceBiasingStrings(currentSurveyedPois, excludedPoiId = null)
        assertTrue(originBiasing.contains("Cổng phụ trái"))
        assertTrue(originBiasing.contains("cổng bên trái"))
        assertTrue(originBiasing.contains("Tòa B"))
        assertTrue(originBiasing.contains("giảng đường một"))

        val destinationBiasing = buildVoiceBiasingStrings(currentSurveyedPois, excludedPoiId = "N01")
        assertFalse(destinationBiasing.contains("Cổng phụ trái"))
        assertFalse(destinationBiasing.contains("cổng bên trái"))
        assertTrue(destinationBiasing.contains("Cổng phụ phải"))
        assertTrue(destinationBiasing.contains("Tòa B"))
    }
}
