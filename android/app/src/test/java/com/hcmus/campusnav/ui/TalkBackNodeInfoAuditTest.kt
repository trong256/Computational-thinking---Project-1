package com.hcmus.campusnav.ui

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeProvider
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.core.view.ViewCompat
import com.hcmus.campusnav.R
import com.hcmus.campusnav.navigation.PoiSummary
import com.hcmus.campusnav.navigation.RouteStepDto
import com.hcmus.campusnav.state.EngineStatus
import com.hcmus.campusnav.state.RouteReadiness
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Verifies the real Android AccessibilityNodeInfo hierarchy exported to TalkBack
 * across all active navigation screens, including Compose's traversalBefore /
 * traversalAfter linked list, checkable/role flags, pane titles, and CollectionInfo.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w393dp-h873dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TalkBackNodeInfoAuditTest {

    companion object {
        private const val EXTRA_TRAVERSAL_BEFORE =
            "android.view.accessibility.extra.EXTRA_DATA_TEST_TRAVERSALBEFORE_VAL"
        private const val EXTRA_TRAVERSAL_AFTER =
            "android.view.accessibility.extra.EXTRA_DATA_TEST_TRAVERSALAFTER_VAL"
    }

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val samplePois = listOf(
        PoiSummary("N01", "Cổng phụ trái", listOf("cổng phụ trái"), "Khu vực cổng phụ", true, null),
        PoiSummary("N02", "Cổng phụ phải", listOf("cổng phụ phải"), "Khu vực cổng phụ", true, null),
        PoiSummary("N10", "Tòa B", listOf("tòa b"), "Khu vực Tòa B", true, null),
    )

    private val sampleSteps = listOf(
        RouteStepDto(1, "Bạn đang đứng tại Cổng phụ trái.", "orientation", 0.0, null, "N01", "N01", emptyList(), true, false, emptyList()),
        RouteStepDto(2, "Men theo bồn cây bên trái.", "go_straight", 0.0, "E01", "N01", "N10", listOf("bồn cây bên trái"), false, false, emptyList()),
        RouteStepDto(3, "Bạn đã đến Tòa B.", "arrival", 0.0, null, "N10", "N10", emptyList(), false, true, emptyList()),
    )

    @Before
    fun enableTalkBack() {
        val manager = RuntimeEnvironment.getApplication()
            .getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val shadow = shadowOf(manager)
        shadow.setEnabledAccessibilityServiceList(
            listOf(
                AccessibilityServiceInfo().apply {
                    feedbackType = AccessibilityServiceInfo.FEEDBACK_SPOKEN
                },
            ),
        )
        shadow.setEnabled(true)
        shadow.setTouchExplorationEnabled(true)
    }

    @After
    fun disableTalkBack() {
        val manager = RuntimeEnvironment.getApplication()
            .getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val shadow = shadowOf(manager)
        shadow.setEnabledAccessibilityServiceList(emptyList())
        shadow.setEnabled(false)
        shadow.setTouchExplorationEnabled(false)
    }

    private fun findComposeView(view: View): View? {
        if (view.javaClass.name.contains("AndroidComposeView")) return view
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                findComposeView(view.getChildAt(i))?.let { return it }
            }
        }
        return null
    }

    private data class ExportedNode(
        val virtualId: Int,
        val ownLabel: String,
        val mergedLabel: String,
        val className: String,
        val isCheckable: Boolean,
        val isEnabled: Boolean,
        val paneTitle: String?,
        val collectionRowCount: Int?,
        val collectionColumnCount: Int?,
        val traversalBeforeId: Int?,
        val traversalAfterId: Int?,
    )

    private fun dumpExportedNodes(): List<ExportedNode> {
        composeRule.waitForIdle()
        val rootView = composeRule.activity.window.decorView
        val composeView = findComposeView(rootView)
        assertNotNull("Expected AndroidComposeView in activity hierarchy", composeView)
        val provider = ViewCompat.getAccessibilityNodeProvider(composeView!!)?.provider as? AccessibilityNodeProvider
        assertNotNull("Expected Compose AccessibilityNodeProvider", provider)

        val infoMap = linkedMapOf<Int, AccessibilityNodeInfo>()
        val childrenMap = mutableMapOf<Int, List<Int>>()

        fun collectRaw(virtualId: Int) {
            if (virtualId in infoMap) return
            val info = provider!!.createAccessibilityNodeInfo(virtualId) ?: return
            provider.addExtraDataToAccessibilityNodeInfo(virtualId, info, EXTRA_TRAVERSAL_BEFORE, Bundle())
            provider.addExtraDataToAccessibilityNodeInfo(virtualId, info, EXTRA_TRAVERSAL_AFTER, Bundle())
            infoMap[virtualId] = info
            val childIds = buildList {
                for (i in 0 until info.childCount) {
                    extractVirtualChildId(info, i)?.let { add(it) }
                }
            }
            childrenMap[virtualId] = childIds
            for (childId in childIds) {
                collectRaw(childId)
            }
        }

        collectRaw(AccessibilityNodeProvider.HOST_VIEW_ID)

        fun ownText(info: AccessibilityNodeInfo): String = listOfNotNull(
            info.contentDescription?.toString()?.takeIf { it.isNotBlank() },
            info.text?.toString()?.takeIf { it.isNotBlank() },
        ).joinToString(" ")

        fun subtreeText(virtualId: Int): String {
            val info = infoMap[virtualId] ?: return ""
            val own = ownText(info)
            if (own.isNotBlank()) return own
            return childrenMap[virtualId].orEmpty()
                .map { subtreeText(it) }
                .filter { it.isNotBlank() }
                .joinToString(" ")
        }

        return infoMap.map { (virtualId, info) ->
            val extras = info.extras
            val beforeId = if (extras.containsKey(EXTRA_TRAVERSAL_BEFORE)) extras.getInt(EXTRA_TRAVERSAL_BEFORE) else null
            val afterId = if (extras.containsKey(EXTRA_TRAVERSAL_AFTER)) extras.getInt(EXTRA_TRAVERSAL_AFTER) else null
            ExportedNode(
                virtualId = virtualId,
                ownLabel = ownText(info),
                mergedLabel = subtreeText(virtualId),
                className = info.className?.toString().orEmpty(),
                isCheckable = info.isCheckable,
                isEnabled = info.isEnabled,
                paneTitle = info.paneTitle?.toString(),
                collectionRowCount = info.collectionInfo?.rowCount,
                collectionColumnCount = info.collectionInfo?.columnCount,
                traversalBeforeId = beforeId,
                traversalAfterId = afterId,
            )
        }
    }

    /**
     * Follows Compose's exported traversalBefore/traversalAfter doubly linked chain
     * of screen-reader focusable nodes in exact TalkBack swipe order.
     */
    private fun extractTalkBackChain(nodes: List<ExportedNode>): List<ExportedNode> {
        val byId = nodes.associateBy { it.virtualId }
        val chainNodes = nodes.filter { it.traversalBeforeId != null || it.traversalAfterId != null }
        if (chainNodes.isEmpty()) return nodes.filter { it.ownLabel.isNotBlank() }

        val heads = chainNodes.filter { it.traversalAfterId == null }
        val ordered = mutableListOf<ExportedNode>()
        val seen = mutableSetOf<Int>()
        for (head in heads) {
            var current: ExportedNode? = head
            while (current != null && seen.add(current.virtualId)) {
                ordered.add(current)
                current = current.traversalBeforeId?.let { byId[it] }
            }
        }
        return ordered
    }

    private fun extractVirtualChildId(parent: AccessibilityNodeInfo, index: Int): Int? {
        val method = AccessibilityNodeInfo::class.java.getMethod("getChildId", Int::class.javaPrimitiveType)
        val rawId = method.invoke(parent, index) as Long
        return (rawId ushr 32).toInt()
    }

    @Test
    fun `origin voice screen exports two-line paneTitle and puts mic as first TalkBack stop`() {
        val app = RuntimeEnvironment.getApplication()
        composeRule.setContent {
            VoiceNavigatorTheme {
                VoiceLocationInputScreen(
                    target = VoiceInputTarget.ORIGIN,
                    pois = samplePois,
                    currentSelectedPoi = null,
                    otherEndpointPoi = null,
                    engineStatus = EngineStatus.READY,
                    onLocationConfirmed = {},
                    onOpenListPicker = {},
                )
            }
        }

        val nodes = dumpExportedNodes()
        val paneTitles = nodes.mapNotNull { it.paneTitle }
        assertTrue(
            "Expected combined two-line paneTitle, got $paneTitles",
            paneTitles.contains("${app.getString(R.string.where_are_you)} ${app.getString(R.string.tap_to_speak_origin)}"),
        )
        val chain = extractTalkBackChain(nodes).filter { it.mergedLabel.isNotBlank() }
        assertEquals(
            "Mic must be the very first TalkBack stop, got: ${chain.map { it.mergedLabel }}",
            app.getString(R.string.mic_button_desc),
            chain.first().mergedLabel,
        )
    }

    @Test
    fun `destination voice screen puts mic first and back button last in TalkBack chain`() {
        val app = RuntimeEnvironment.getApplication()
        composeRule.setContent {
            VoiceNavigatorTheme {
                VoiceLocationInputScreen(
                    target = VoiceInputTarget.DESTINATION,
                    pois = samplePois,
                    currentSelectedPoi = null,
                    otherEndpointPoi = samplePois[0],
                    engineStatus = EngineStatus.READY,
                    onLocationConfirmed = {},
                    onOpenListPicker = {},
                )
            }
        }

        val nodes = dumpExportedNodes()
        val paneTitles = nodes.mapNotNull { it.paneTitle }
        assertTrue(
            paneTitles.contains("${app.getString(R.string.where_do_you_want_to_go)} ${app.getString(R.string.tap_to_speak_dest)}"),
        )
        val chain = extractTalkBackChain(nodes).filter { it.mergedLabel.isNotBlank() }
        assertEquals(app.getString(R.string.mic_button_desc), chain.first().mergedLabel)
        assertTrue(
            "Back button must be the last TalkBack stop, got: ${chain.map { it.mergedLabel }}",
            chain.last().mergedLabel.contains(app.getString(R.string.navigate_back)),
        )
    }

    @Test
    fun `location picker exports non-checkable non-radio rows, empty collectionInfo, back last, and zone-free confirmation`() {
        val app = RuntimeEnvironment.getApplication()
        composeRule.setContent {
            VoiceNavigatorTheme {
                LocationPickerScreen(
                    target = VoiceInputTarget.ORIGIN,
                    pois = samplePois,
                    selectedId = "N01",
                    otherEndpointId = null,
                    onSelect = {},
                )
            }
        }

        val nodes = dumpExportedNodes()
        val poiNodes = nodes.filter { node ->
            samplePois.any { node.ownLabel.startsWith(it.nameVi) }
        }
        assertEquals("Expected all 3 POI nodes exported", 3, poiNodes.size)
        for (poiNode in poiNodes) {
            assertFalse("POI '${poiNode.ownLabel}' must not be checkable", poiNode.isCheckable)
            assertFalse(
                "POI '${poiNode.ownLabel}' must not have RadioButton className, got ${poiNode.className}",
                poiNode.className.contains("RadioButton", ignoreCase = true),
            )
        }

        val collectionNodes = nodes.filter { it.collectionRowCount != null || it.collectionColumnCount != null }
        for (col in collectionNodes) {
            assertEquals("Collection rowCount must be 0 to suppress count announcement", 0, col.collectionRowCount)
            assertEquals("Collection columnCount must be 0 to suppress count announcement", 0, col.collectionColumnCount)
        }

        val chain = extractTalkBackChain(nodes).filter { it.mergedLabel.isNotBlank() }
        assertTrue(
            "Back button must be the last TalkBack stop, got ${chain.map { it.mergedLabel }}",
            chain.last().mergedLabel.contains(app.getString(R.string.navigate_back)),
        )

        // Tap Tòa B -> confirmation focuses confirm action with place name only (no zone).
        composeRule.onNodeWithContentDescription("Tòa B").performClick()
        composeRule.waitForIdle()

        val confirmChain = extractTalkBackChain(dumpExportedNodes()).filter { it.mergedLabel.isNotBlank() }
        assertTrue(
            "Confirmation must start with place-only confirm button, got ${confirmChain.map { it.mergedLabel }}",
            confirmChain.first().mergedLabel.contains("Dùng địa điểm Tòa B"),
        )
        assertTrue(
            "Confirmation must not mention zone, got ${confirmChain.map { it.mergedLabel }}",
            confirmChain.none { it.mergedLabel.contains("Khu vực Tòa B") },
        )
    }

    @Test
    fun `route confirmation exports concise paneTitle and puts start button first`() {
        val app = RuntimeEnvironment.getApplication()
        composeRule.setContent {
            VoiceNavigatorTheme {
                RouteConfirmationScreen(
                    originPoi = samplePois[0],
                    destinationPoi = samplePois[2],
                    routeReadiness = RouteReadiness.READY,
                    errorMessage = null,
                    onStartGuidance = {},
                    onChooseAgain = {},
                )
            }
        }

        val nodes = dumpExportedNodes()
        val paneTitles = nodes.mapNotNull { it.paneTitle }
        assertEquals(listOf(app.getString(R.string.route_confirmation_title)), paneTitles)

        val chain = extractTalkBackChain(nodes).filter { it.mergedLabel.isNotBlank() }
        assertTrue(
            "Start button must be the first TalkBack stop on RouteConfirmationScreen, got: ${chain.map { it.mergedLabel }}",
            chain.first().mergedLabel.contains(
                app.getString(R.string.start_navigation_description, "Cổng phụ trái", "Tòa B"),
            ),
        )
    }

    @Test
    fun `step guidance exports Next first, disabled Previous second, and Reset last in TalkBack chain`() {
        composeRule.setContent {
            VoiceNavigatorTheme {
                StepGuidanceScreen(
                    destinationPoi = samplePois[2],
                    steps = sampleSteps,
                    currentStepIndex = 0,
                    onPreviousStep = {},
                    onNextStep = {},
                    onCompleteJourney = {},
                    onResetRoute = {},
                    onBack = {},
                )
            }
        }

        val chain = extractTalkBackChain(dumpExportedNodes()).filter { it.mergedLabel.isNotBlank() }
        val labels = chain.map { it.mergedLabel }
        assertEquals(
            "Bước tiếp theo must be the very first TalkBack stop on Step 1, got: $labels",
            "Bước tiếp theo",
            labels.first(),
        )
        assertEquals(
            "Bước trước must immediately follow Bước tiếp theo in TalkBack chain, got: $labels",
            "Bước trước",
            labels[1],
        )
        assertFalse("Bước trước must be disabled on Step 1", chain[1].isEnabled)
        assertEquals(
            "Đặt lại hành trình must be the very last TalkBack stop, got: $labels",
            "Đặt lại hành trình",
            labels.last(),
        )
    }

    @Test
    fun `journey complete exports single completion paneTitle and puts action first without repetition`() {
        val app = RuntimeEnvironment.getApplication()
        composeRule.setContent {
            VoiceNavigatorTheme {
                JourneyCompleteScreen(
                    destinationPoi = samplePois[2],
                    totalSteps = 3,
                    onStartNewJourney = {},
                    onBack = {},
                )
            }
        }

        val nodes = dumpExportedNodes()
        val paneTitles = nodes.mapNotNull { it.paneTitle }
        assertEquals(
            listOf(app.getString(R.string.journey_completed_pane_title, "Tòa B")),
            paneTitles,
        )
        val chain = extractTalkBackChain(nodes).filter { it.mergedLabel.isNotBlank() }
        assertEquals(
            "Start another journey must be the first TalkBack stop without repeating completion text, got: ${chain.map { it.mergedLabel }}",
            app.getString(R.string.start_another_journey_action),
            chain.first().mergedLabel,
        )
        assertTrue(
            "Displayed completion heading must not be repeated in traversal chain, got: ${chain.map { it.mergedLabel }}",
            chain.none { it.mergedLabel.contains("Bạn đã hoàn thành lộ trình") },
        )
    }
}
