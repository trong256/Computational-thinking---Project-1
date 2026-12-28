package com.hcmus.campusnav.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.NodeList
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class SplashMotionResourceTest {

    private companion object {
        const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
        const val AAPT_NS = "http://schemas.android.com/aapt"
    }

    private data class KeyframeSpec(
        val fraction: Float,
        val value: Float,
    )

    private data class AnimatorSpec(
        val durationMs: Int,
        val repeatCount: String,
        val repeatMode: String,
        val interpolator: String,
        val propertyName: String,
        val valueType: String,
        val keyframes: List<KeyframeSpec>,
    )

    private fun resolveResFile(relativePath: String): File {
        val candidates = listOf(
            File("src/main/res", relativePath),
            File("app/src/main/res", relativePath),
            File("android/app/src/main/res", relativePath),
        )
        val resolved = candidates.firstOrNull { it.exists() }
            ?: File("src/main/res", relativePath)

        assertTrue(
            "Resource file $relativePath must exist for verification. Checked working directory: ${File(".").absolutePath}",
            resolved.exists(),
        )
        return resolved
    }

    private fun parseXml(file: File): Document {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
        }
        return factory.newDocumentBuilder().parse(file).apply {
            documentElement.normalize()
        }
    }

    private fun NodeList.elements(): List<Element> {
        val result = ArrayList<Element>(length)
        for (i in 0 until length) {
            val node = item(i)
            if (node is Element) {
                result.add(node)
            }
        }
        return result
    }

    private fun Element.androidAttr(name: String): String =
        getAttributeNS(ANDROID_NS, name)

    private fun parseAnimator(relativePath: String): AnimatorSpec {
        val doc = parseXml(resolveResFile(relativePath))
        val root = doc.documentElement
        assertEquals("objectAnimator", root.localName)

        val durationMs = root.androidAttr("duration").toIntOrNull()
        assertTrue("$relativePath must define integer android:duration", durationMs != null)

        val holders = root.getElementsByTagNameNS("*", "propertyValuesHolder").elements()
        assertEquals(
            "$relativePath must define exactly one propertyValuesHolder",
            1,
            holders.size,
        )
        val holder = holders.single()
        val keyframes = holder.getElementsByTagNameNS("*", "keyframe").elements().map { kf ->
            KeyframeSpec(
                fraction = kf.androidAttr("fraction").toFloat(),
                value = kf.androidAttr("value").toFloat(),
            )
        }
        assertTrue("$relativePath must define keyframes", keyframes.size >= 3)

        return AnimatorSpec(
            durationMs = durationMs!!,
            repeatCount = root.androidAttr("repeatCount"),
            repeatMode = root.androidAttr("repeatMode"),
            interpolator = root.androidAttr("interpolator"),
            propertyName = holder.androidAttr("propertyName"),
            valueType = holder.androidAttr("valueType"),
            keyframes = keyframes,
        )
    }

    @Test
    fun `splash_voice_waves embeds launcher vector with visible frame-0 waves and targets only wave paths`() {
        val splashDoc = parseXml(resolveResFile("drawable/splash_voice_waves.xml"))
        val root = splashDoc.documentElement
        assertEquals("animated-vector", root.localName)
        assertTrue(
            "animated-vector must embed inline aapt:attr drawable instead of android:drawable attribute",
            root.androidAttr("drawable").isEmpty(),
        )

        val aaptAttrs = root.getElementsByTagNameNS(AAPT_NS, "attr").elements()
        assertEquals(1, aaptAttrs.size)
        assertEquals("android:drawable", aaptAttrs.single().getAttribute("name"))

        val vectors = aaptAttrs.single().getElementsByTagNameNS("*", "vector").elements()
        assertEquals(1, vectors.size)
        val vector = vectors.single()
        assertEquals("108dp", vector.androidAttr("width"))
        assertEquals("108dp", vector.androidAttr("height"))
        assertEquals("192", vector.androidAttr("viewportWidth"))
        assertEquals("192", vector.androidAttr("viewportHeight"))

        val groups = vector.getElementsByTagNameNS("*", "group").elements()
        assertEquals(1, groups.size)
        val group = groups.single()
        assertEquals("36.1163", group.androidAttr("translateX"))
        assertEquals("29.1798", group.androidAttr("translateY"))
        assertEquals("0.5988372", group.androidAttr("scaleX"))
        assertEquals("0.6011236", group.androidAttr("scaleY"))
        assertTrue(
            "No rotation/pivot/scale animation group naming allowed",
            group.androidAttr("name").isEmpty(),
        )

        val paths = vector.getElementsByTagNameNS("*", "path").elements()
        assertEquals(
            "Splash vector must contain exact 5 paths (pin, ear contour, ear dot, innerWave, outerWave) with no extra ring",
            5,
            paths.size,
        )

        val innerWave = paths.single { it.androidAttr("name") == "innerWave" }
        val outerWave = paths.single { it.androidAttr("name") == "outerWave" }
        assertEquals("M142.2,43.7A72,72 0 0,1 142.2,128.3", innerWave.androidAttr("pathData"))
        assertEquals("M156.8,33.1A90,90 0 0,1 156.8,138.9", outerWave.androidAttr("pathData"))

        val innerAlpha = innerWave.androidAttr("strokeAlpha").toFloat()
        val outerAlpha = outerWave.androidAttr("strokeAlpha").toFloat()
        assertTrue("innerWave Frame-0 strokeAlpha must be >= 0.30f", innerAlpha >= 0.30f)
        assertTrue("outerWave Frame-0 strokeAlpha must be >= 0.30f", outerAlpha >= 0.30f)
        assertEquals(0.46f, innerAlpha, 0.001f)
        assertEquals(0.34f, outerAlpha, 0.001f)

        val targets = root.getElementsByTagNameNS("*", "target").elements()
            .associate { it.androidAttr("name") to it.androidAttr("animation") }
        assertEquals(
            mapOf(
                "innerWave" to "@animator/splash_inner",
                "outerWave" to "@animator/splash_outer",
            ),
            targets,
        )

        // Launcher foreground icon remains untouched with full contrast.
        val launcherDoc = parseXml(resolveResFile("drawable/ic_launcher_foreground.xml"))
        val launcherPaths = launcherDoc.documentElement.getElementsByTagNameNS("*", "path").elements()
        assertEquals(5, launcherPaths.size)
        launcherPaths.forEach { path ->
            assertTrue(
                "ic_launcher_foreground.xml must remain full contrast without lowered strokeAlpha",
                path.androidAttr("strokeAlpha").isEmpty(),
            )
        }
    }

    @Test
    fun `splash wave animators are phase-locked 900ms infinite restart pulses with inner peaking earlier and brighter`() {
        val inner = parseAnimator("animator/splash_inner.xml")
        val outer = parseAnimator("animator/splash_outer.xml")

        listOf(inner, outer).forEach { spec ->
            assertTrue(
                "Animator duration ${spec.durationMs}ms must be within 800..1000ms",
                spec.durationMs in 800..1000,
            )
            assertEquals(900, spec.durationMs)
            assertEquals("infinite", spec.repeatCount)
            assertEquals("restart", spec.repeatMode)
            assertEquals("@android:interpolator/fast_out_slow_in", spec.interpolator)
            assertEquals("strokeAlpha", spec.propertyName)
            assertEquals("floatType", spec.valueType)

            val fractions = spec.keyframes.map { it.fraction }
            assertEquals(0.0f, fractions.first(), 0.0001f)
            assertEquals(1.0f, fractions.last(), 0.0001f)
            assertEquals(fractions.sorted(), fractions)
            assertEquals(
                "Start and end alphas must match for seamless infinite restart",
                spec.keyframes.first().value,
                spec.keyframes.last().value,
                0.0001f,
            )
        }

        assertEquals(inner.durationMs, outer.durationMs)

        // Inner peaks earlier and brighter than outer.
        val innerPeak = inner.keyframes.maxBy { it.value }
        val outerPeak = outer.keyframes.maxBy { it.value }
        assertTrue(
            "Inner wave must peak brighter than outer wave",
            innerPeak.value > outerPeak.value,
        )
        assertTrue(
            "Inner wave must peak earlier than outer wave",
            innerPeak.fraction < outerPeak.fraction,
        )
        assertEquals(0.46f, inner.keyframes.first().value, 0.0001f)
        assertEquals(1.0f, innerPeak.value, 0.0001f)
        assertEquals(0.24f, innerPeak.fraction, 0.0001f)

        assertEquals(0.34f, outer.keyframes.first().value, 0.0001f)
        assertEquals(0.76f, outerPeak.value, 0.0001f)
        assertEquals(0.42f, outerPeak.fraction, 0.0001f)

        // Verify no rotation or scale animators exist in splash animator files.
        listOf("animator/splash_inner.xml", "animator/splash_outer.xml").forEach { path ->
            val raw = resolveResFile(path).readText()
            assertFalse(raw.contains("rotation", ignoreCase = true))
            assertFalse(raw.contains("scaleX", ignoreCase = true))
            assertFalse(raw.contains("scaleY", ignoreCase = true))
        }
    }

    @Test
    fun `values-v31 theme wires splash_voice_waves with 900ms animation duration`() {
        val doc = parseXml(resolveResFile("values-v31/themes.xml"))
        val styles = doc.documentElement.getElementsByTagName("style").elements()
        val theme = styles.single { it.getAttribute("name") == "Theme.CampusNav" }
        assertEquals("Theme.CampusNav.Base", theme.getAttribute("parent"))

        val items = theme.getElementsByTagName("item").elements()
            .associate { it.getAttribute("name") to it.textContent.trim() }

        assertEquals(
            "@color/brand_splash_background",
            items["android:windowSplashScreenBackground"],
        )
        assertEquals(
            "@drawable/splash_voice_waves",
            items["android:windowSplashScreenAnimatedIcon"],
        )
        assertEquals(
            "@color/brand_splash_background",
            items["android:windowSplashScreenIconBackgroundColor"],
        )
        assertEquals(
            "900",
            items["android:windowSplashScreenAnimationDuration"],
        )
    }
}
