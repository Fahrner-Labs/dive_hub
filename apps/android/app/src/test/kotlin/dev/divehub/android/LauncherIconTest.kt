package dev.divehub.android

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.ColorDrawable
import android.view.View
import android.widget.ImageView
import androidx.core.content.ContextCompat
import com.github.takahirom.roborazzi.captureRoboImage
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The launcher icon is the Waypoint mark (FAH-305) from the brand palette in `docs/spec/design-system.md`: the white
 * tile with the diagonal stripe knocked out and the bead at its centre. Release keeps it on the dive-flag red; debug
 * installs as its own package on Abyss with a DEV badge (FAH-853). Robolectric renders the adaptive icon's layers into
 * a picture, so a changed drawing or a manifest that stops naming the icon shows up here.
 *
 * Unit tests run the debug variant, so the manifest icon is the debug one and the release layers are rendered from
 * their colours and drawable directly, keeping `launcher_icon.png` as the release golden.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "en-rUS-w108dp-h108dp-xxhdpi")
class LauncherIconTest {
    private val context = RuntimeEnvironment.getApplication()
    private val density = context.resources.displayMetrics.density

    @Test
    fun `the manifest names the debug icon and the round icon exists`() {
        assertEquals("com.fahrnerlabs.divehub.debug", context.packageName)
        val info = context.packageManager.getApplicationInfo(context.packageName, 0)
        assertEquals("com.fahrnerlabs.divehub.debug:mipmap/ic_launcher", context.resources.getResourceName(info.icon))
        requireNotNull(context.getDrawable(R.mipmap.ic_launcher_round))
    }

    @Test
    fun `the debug build is named Dive Hub Debug`() {
        assertEquals("Dive Hub Debug", context.getString(R.string.app_name))
    }

    @Test
    @Config(qualifiers = "de-rDE-w108dp-h108dp-xxhdpi")
    fun `the debug app name stays Dive Hub Debug in German`() {
        assertEquals("Dive Hub Debug", context.getString(R.string.app_name))
    }

    @Test
    fun `the debug launcher icon is the Waypoint mark on Abyss with a DEV badge`() {
        val bitmap = render(requireNotNull(context.getDrawable(R.mipmap.ic_launcher)))

        assertChannelNear(Color.parseColor("#0E1A23"), bitmap.getPixel(dp(5f), dp(5f)))
        assertChannelNear(Color.WHITE, bitmap.getPixel(dp(54f), dp(54f)))
        assertChannelNear(Color.parseColor("#0E1A23"), bitmap.getPixel(dp(33f), dp(33f)))
        var badgeDark = 0
        var badgeWhite = 0
        for (y in dp(73f)..dp(90f)) {
            for (x in dp(24f)..dp(62f)) {
                val pixel = bitmap.getPixel(x, y)
                if (isNear(pixel, Color.parseColor("#0E1A23"))) badgeDark++
                if (isNear(pixel, Color.WHITE)) badgeWhite++
            }
        }
        assertTrue("the DEV badge pill should be Abyss, had $badgeDark pixels", badgeDark > 500)
        assertTrue("the DEV badge should have white letters, had $badgeWhite pixels", badgeWhite > 100)
        bitmap.captureRoboImage("src/test/screenshots/launcher_icon_debug.png")
    }

    @Test
    fun `the release launcher icon layers are unchanged`() {
        val background = ColorDrawable(ContextCompat.getColor(context, R.color.ic_launcher_background))
        val foreground = requireNotNull(context.getDrawable(R.drawable.ic_launcher_foreground))
        val bitmap = render(AdaptiveIconDrawable(background, foreground))

        assertChannelNear(Color.parseColor("#C8102E"), bitmap.getPixel(dp(5f), dp(5f)))
        bitmap.captureRoboImage("src/test/screenshots/launcher_icon.png")
    }

    private fun render(drawable: android.graphics.drawable.Drawable): Bitmap {
        val size = dp(108f)
        val view = ImageView(context).apply {
            setImageDrawable(drawable)
            setBackgroundColor(Color.TRANSPARENT)
        }
        view.measure(
            View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, size, size)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        return bitmap
    }

    private fun dp(value: Float): Int = (value * density).toInt()

    private fun isNear(actual: Int, expected: Int): Boolean {
        val tolerance = 12
        return abs(Color.red(actual) - Color.red(expected)) <= tolerance &&
            abs(Color.green(actual) - Color.green(expected)) <= tolerance &&
            abs(Color.blue(actual) - Color.blue(expected)) <= tolerance
    }

    private fun assertChannelNear(expected: Int, actual: Int) {
        val tolerance = 8
        assertTrue(
            "expected #${Integer.toHexString(expected)}, was #${Integer.toHexString(actual)}",
            abs(Color.red(expected) - Color.red(actual)) <= tolerance &&
                abs(Color.green(expected) - Color.green(actual)) <= tolerance &&
                abs(Color.blue(expected) - Color.blue(actual)) <= tolerance,
        )
    }
}
