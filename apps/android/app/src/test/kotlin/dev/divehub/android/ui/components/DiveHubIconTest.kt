package dev.divehub.android.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import dev.divehub.android.R
import dev.divehub.android.ui.DiveHubTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** The Lucide icon set and [DiveHubIcon] (K2): the drawables are stroke 2.0, round caps and joins, no fill. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class DiveHubIconTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a decorative icon fills its 24 dp box and is hidden from TalkBack`() {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                CompositionLocalProvider(LocalContentColor provides Color(0xFF123456)) {
                    Box {
                        DiveHubIcon(R.drawable.ic_house, modifier = Modifier.testTag("icon"))
                    }
                }
            }
        }

        val bounds = compose.onNodeWithTag("icon").getBoundsInRoot()
        assertEquals(24f, bounds.right.value - bounds.left.value, 0.5f)
        assertEquals(24f, bounds.bottom.value - bounds.top.value, 0.5f)
        compose.onNodeWithTag("icon")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
    }

    @Test
    fun `a meaningful icon carries a content description`() {
        compose.setContent {
            DiveHubTheme(darkTheme = false) {
                DiveHubIcon(R.drawable.ic_backpack, contentDescription = "Gear")
            }
        }

        compose.onNodeWithContentDescription("Gear").assertIsDisplayed()
    }

    @Test
    fun `every mapped Lucide icon is a stroke-2 round-cap vector drawable on the 24 dp grid`() {
        val drawables = File(mainDir(), "res/drawable")
        for (name in LUCIDE_ICONS) {
            val file = File(drawables, "$name.xml")
            assertTrue("missing Lucide drawable ${file.name}", file.isFile)
            val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
            val vector = document.documentElement
            assertEquals("${file.name} width", "24dp", vector.getAttribute("android:width"))
            assertEquals("${file.name} height", "24dp", vector.getAttribute("android:height"))
            assertEquals("${file.name} viewportWidth", "24", vector.getAttribute("android:viewportWidth"))
            assertEquals("${file.name} viewportHeight", "24", vector.getAttribute("android:viewportHeight"))
            val paths = document.getElementsByTagName("path")
            assertTrue("${file.name} has no path", paths.length > 0)
            for (i in 0 until paths.length) {
                val path = paths.item(i)
                assertEquals("${file.name} strokeWidth", "2", path.attributes.getNamedItem("android:strokeWidth").nodeValue)
                assertEquals("${file.name} strokeLineCap", "round", path.attributes.getNamedItem("android:strokeLineCap").nodeValue)
                assertEquals("${file.name} strokeLineJoin", "round", path.attributes.getNamedItem("android:strokeLineJoin").nodeValue)
                assertEquals("${file.name} fillColor", "#00000000", path.attributes.getNamedItem("android:fillColor").nodeValue)
                assertFalse("${file.name} has empty pathData", path.attributes.getNamedItem("android:pathData").nodeValue.isBlank())
            }
        }
    }

    @Test
    fun `the Material icon drawables are gone`() {
        val drawables = File(mainDir(), "res/drawable")
        for (name in MATERIAL_DRAWABLES) {
            assertFalse("Material drawable $name.xml must be removed", File(drawables, "$name.xml").exists())
        }
    }

    @Test
    fun `no Material icon set remains in the app sources`() {
        val sources = File(mainDir(), "kotlin").walkTopDown().filter { it.isFile && it.extension == "kt" }
        for (file in sources) {
            val text = file.readText()
            assertFalse("${file.name} imports Material icons", text.contains("androidx.compose.material.icons"))
            assertFalse("${file.name} uses Material icons", text.contains("Icons.Filled.") || text.contains("Icons.AutoMirrored."))
        }
    }

    private fun mainDir(): File {
        val candidates = listOf("src/main", "app/src/main", "apps/android/app/src/main")
        val dirs = generateSequence(File("").absoluteFile) { it.parentFile }.flatMap { dir ->
            candidates.asSequence().map { File(dir, it) }
        }
        return dirs.firstOrNull { File(it, "res/drawable").isDirectory }
            ?: error("cannot find apps/android/app/src/main from ${File("").absoluteFile}")
    }

    private companion object {
        val LUCIDE_ICONS = listOf(
            "ic_house", "ic_book", "ic_wrench", "ic_backpack", "ic_settings", "ic_chevron_left",
            "ic_ellipsis_vertical", "ic_chevron_right", "ic_arrow_down_to_line", "ic_clock", "ic_thermometer",
            "ic_user", "ic_bell", "ic_ruler", "ic_shield_check", "ic_download", "ic_moon", "ic_globe",
            "ic_triangle_alert", "ic_plus", "ic_map_pin", "ic_info", "ic_circle_check", "ic_octagon_alert",
            "ic_waves_horizontal", "ic_funnel", "ic_camera", "ic_image", "ic_flashlight", "ic_flashlight_off",
            "ic_pencil", "ic_check", "ic_x", "ic_chevron_down", "ic_log_out", "ic_search",
            "ic_eye", "ic_eye_off", "ic_circle_alert", "ic_qr_code", "ic_file_text", "ic_bug",
            "ic_gauge", "ic_clipboard_list", "ic_weight", "ic_activity", "ic_trash", "ic_external_link",
            "ic_arrow_right", "ic_list_checks", "ic_bell_off", "ic_flag", "ic_share_2",
        )
        val MATERIAL_DRAWABLES = listOf(
            "ic_arrow_back", "ic_bottom_bar_logbook", "ic_bottom_bar_tools", "ic_bottom_bar_settings",
            "ic_filter", "ic_torch_on", "ic_torch_off",
        )
    }
}
