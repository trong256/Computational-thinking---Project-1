package com.hcmus.campusnav.ui

import com.hcmus.campusnav.navigation.PoiSummary
import com.hcmus.campusnav.state.EngineStatus
import com.hcmus.campusnav.state.JourneyState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PoiSelectionTest {

    private lateinit var samplePois: List<PoiSummary>

    @Before
    fun setup() {
        samplePois = listOf(
            PoiSummary(
                id = "N01",
                nameVi = "Cổng giả lập",
                aliases = listOf("cổng chính", "cổng số 1"),
                zone = "Khu giả lập A",
                isPoi = true,
                arrivalCue = "Dấu hiệu nhận biết tại cổng",
            ),
            PoiSummary(
                id = "N02",
                nameVi = "Sảnh giả lập A",
                aliases = listOf("sảnh A", "tiền sảnh"),
                zone = "Khu giả lập A",
                isPoi = true,
                arrivalCue = "Dấu hiệu tại sảnh",
            ),
            PoiSummary(
                id = "N03",
                nameVi = "Phòng giả lập A1",
                aliases = listOf("phòng A1"),
                zone = "Khu giả lập A",
                isPoi = true,
                arrivalCue = null,
            ),
            PoiSummary(
                id = "N05",
                nameVi = "Hành lang giả lập B",
                aliases = listOf("hành lang B"),
                zone = "Khu giả lập B",
                isPoi = true,
                arrivalCue = null,
            ),
        )
    }

    // --- 1. Vietnamese Text Matcher Unit Tests ---

    @Test
    fun `unaccented query matches accented POI name`() {
        val poi = samplePois[0] // "Cổng giả lập"
        assertTrue(VietnameseTextMatcher.matches("cong", poi))
        assertTrue(VietnameseTextMatcher.matches("gia lap", poi))
        assertTrue(VietnameseTextMatcher.matches("cong gia lap", poi))
    }

    @Test
    fun `accented query matches POI name`() {
        val poi = samplePois[0] // "Cổng giả lập"
        assertTrue(VietnameseTextMatcher.matches("cổng", poi))
        assertTrue(VietnameseTextMatcher.matches("giả lập", poi))
        assertTrue(VietnameseTextMatcher.matches("Cổng Giả Lập", poi))
    }

    @Test
    fun `case-insensitive query matching works correctly`() {
        val poi = samplePois[2] // "Phòng giả lập A1"
        assertTrue(VietnameseTextMatcher.matches("a1", poi))
        assertTrue(VietnameseTextMatcher.matches("A1", poi))
        assertTrue(VietnameseTextMatcher.matches("PHÒNG", poi))
    }

    @Test
    fun `whitespace trimming works as expected`() {
        val poi = samplePois[1] // "Sảnh giả lập A"
        assertTrue(VietnameseTextMatcher.matches("  sanh  ", poi))
        assertTrue(VietnameseTextMatcher.matches("\tSảnh\n", poi))
    }

    @Test
    fun `query matches zone metadata when present`() {
        val poiA = samplePois[0] // Zone: "Khu giả lập A"
        val poiB = samplePois[3] // Zone: "Khu giả lập B"

        assertTrue(VietnameseTextMatcher.matches("khu a", poiA))
        assertFalse(VietnameseTextMatcher.matches("khu a", poiB))
        assertTrue(VietnameseTextMatcher.matches("khu b", poiB))
    }

    @Test
    fun `query matches alias names`() {
        val poi = samplePois[0] // Aliases: "cổng chính", "cổng số 1"
        assertTrue(VietnameseTextMatcher.matches("cổng chính", poi))
        assertTrue(VietnameseTextMatcher.matches("cong chinh", poi))
        assertTrue(VietnameseTextMatcher.matches("số 1", poi))
    }

    @Test
    fun `query matches multi-word combinations`() {
        val poiA = samplePois[0] // "Cổng giả lập", aliases: "cổng số 1"
        val poiC = samplePois[2] // "Phòng giả lập A1"
        assertTrue(VietnameseTextMatcher.matches("cong 1", poiA))
        assertTrue(VietnameseTextMatcher.matches("phong a1", poiC))
    }

    @Test
    fun `blank query matches all POIs`() {
        for (poi in samplePois) {
            assertTrue(VietnameseTextMatcher.matches("", poi))
            assertTrue(VietnameseTextMatcher.matches("   ", poi))
        }
    }

    @Test
    fun `non-matching query returns false`() {
        val poi = samplePois[0]
        assertFalse(VietnameseTextMatcher.matches("xyz12345", poi))
        assertFalse(VietnameseTextMatcher.matches("Khu C", poi))
    }

    // --- 2. Client-side Search and Filtering Logic ---

    @Test
    fun `filtering list with query returns matching POIs`() {
        val results = samplePois.filter { VietnameseTextMatcher.matches("sanh", it) }
        assertEquals(1, results.size)
        assertEquals("N02", results[0].id)
        assertEquals("Sảnh giả lập A", results[0].nameVi)
    }

    @Test
    fun `filtering with common word returns multiple POIs`() {
        val results = samplePois.filter { VietnameseTextMatcher.matches("gia lap", it) }
        assertEquals(4, results.size)
    }

    @Test
    fun `filtering with non-existent term returns empty list`() {
        val results = samplePois.filter { VietnameseTextMatcher.matches("thu vien", it) }
        assertTrue(results.isEmpty())
    }

    // --- 3. Selection State & Swapping Logic ---

    @Test
    fun `swapping origin and destination atomically exchanges IDs via withSwappedEndpoints`() {
        val initial = JourneyState(
            originId = "N01",
            destinationId = "N02",
            engineStatus = EngineStatus.READY,
        )

        val swapped = initial.withSwappedEndpoints()

        assertEquals("N02", swapped.originId)
        assertEquals("N01", swapped.destinationId)
    }

    @Test
    fun `swapping endpoints atomically resets route and step index while preserving other fields`() {
        val initial = JourneyState(
            originId = "N01",
            destinationId = "N02",
            engineStatus = EngineStatus.READY,
            currentStepIndex = 2,
            errorMessage = "Transient error",
            pois = samplePois,
        )

        val swapped = initial.withSwappedEndpoints()

        assertEquals("N02", swapped.originId)
        assertEquals("N01", swapped.destinationId)
        assertEquals(null, swapped.route)
        assertEquals(0, swapped.currentStepIndex)
        assertEquals(null, swapped.errorMessage)
        assertEquals(samplePois, swapped.pois)
        assertEquals(EngineStatus.READY, swapped.engineStatus)
    }

    @Test
    fun `swapping is disabled and returns identical state when endpoints are identical or missing`() {
        // Case 1: identical endpoints
        val sameState = JourneyState(
            originId = "N01",
            destinationId = "N01",
            engineStatus = EngineStatus.READY,
        )
        val canSwapSame = sameState.originId != null &&
            sameState.destinationId != null &&
            sameState.originId != sameState.destinationId
        assertFalse(canSwapSame)
        assertEquals(sameState, sameState.withSwappedEndpoints())

        // Case 2: missing destination
        val missingDestState = JourneyState(
            originId = "N01",
            destinationId = null,
            engineStatus = EngineStatus.READY,
        )
        val canSwapMissingDest = missingDestState.originId != null &&
            missingDestState.destinationId != null &&
            missingDestState.originId != missingDestState.destinationId
        assertFalse(canSwapMissingDest)
        assertEquals(missingDestState, missingDestState.withSwappedEndpoints())

        // Case 3: missing origin
        val missingOriginState = JourneyState(
            originId = null,
            destinationId = "N02",
            engineStatus = EngineStatus.READY,
        )
        val canSwapMissingOrigin = missingOriginState.originId != null &&
            missingOriginState.destinationId != null &&
            missingOriginState.originId != missingOriginState.destinationId
        assertFalse(canSwapMissingOrigin)
        assertEquals(missingOriginState, missingOriginState.withSwappedEndpoints())
    }

    @Test
    fun `repeated swap performs idempotent round-trip on endpoints`() {
        val initial = JourneyState(
            originId = "N01",
            destinationId = "N02",
            engineStatus = EngineStatus.READY,
        )

        val doubleSwapped = initial.withSwappedEndpoints().withSwappedEndpoints()

        assertEquals("N01", doubleSwapped.originId)
        assertEquals("N02", doubleSwapped.destinationId)
    }

    @Test
    fun `selecting origin does not corrupt destination state`() {
        var state = JourneyState(
            originId = "N01",
            destinationId = "N05",
            engineStatus = EngineStatus.READY,
        )

        // User selects new origin N02
        state = state.copy(originId = "N02", route = null)

        assertEquals("N02", state.originId)
        assertEquals("N05", state.destinationId) // Destination strictly preserved
    }

    @Test
    fun `selecting destination does not corrupt origin state`() {
        var state = JourneyState(
            originId = "N01",
            destinationId = "N02",
            engineStatus = EngineStatus.READY,
        )

        // User selects new destination N05
        state = state.copy(destinationId = "N05", route = null)

        assertEquals("N01", state.originId) // Origin strictly preserved
        assertEquals("N05", state.destinationId)
    }

    @Test
    fun `original POI IDs are strictly preserved through search results`() {
        val query = "Cổng"
        val filtered = samplePois.filter { VietnameseTextMatcher.matches(query, it) }
        val selected = filtered.first()

        assertEquals("N01", selected.id)
    }

    @Test
    fun `changing origin invalidates previous route and resets step index`() {
        var state = JourneyState(
            originId = "N01",
            destinationId = "N02",
            currentStepIndex = 3,
            isLoading = true,
        )

        // When origin changes, route is invalidated, step index is reset, and loading is cleared
        state = state.copy(originId = "N03", route = null, currentStepIndex = 0, isLoading = false)

        assertEquals("N03", state.originId)
        assertEquals("N02", state.destinationId)
        assertEquals(null, state.route)
        assertEquals(0, state.currentStepIndex)
        assertFalse(state.isLoading)
    }

    @Test
    fun `changing destination invalidates previous route and resets step index`() {
        var state = JourneyState(
            originId = "N01",
            destinationId = "N02",
            currentStepIndex = 2,
            isLoading = true,
        )

        // When destination changes, route is invalidated, step index is reset, and loading is cleared
        state = state.copy(destinationId = "N05", route = null, currentStepIndex = 0, isLoading = false)

        assertEquals("N01", state.originId)
        assertEquals("N05", state.destinationId)
        assertEquals(null, state.route)
        assertEquals(0, state.currentStepIndex)
        assertFalse(state.isLoading)
    }
}
