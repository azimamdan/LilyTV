package io.github.azimamdan.lilytv

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.provider.Settings
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
class SafeScreenTest {
    private val application = RuntimeEnvironment.getApplication()
    private val screen by lazy { Robolectric.buildActivity(SafeActivity::class.java).setup().get() }
    private val buttons get() = all(screen.window.decorView).filterIsInstance<Button>()

    private fun all(view: View): List<View> =
        listOf(view) + if (view is ViewGroup) List(view.childCount) { all(view.getChildAt(it)) }.flatten() else emptyList()

    private fun press(key: Int) {
        val taken = screen.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, key))
        // Android moves the focus outside the activity, where Robolectric does not send the key.
        val direction = mapOf(KeyEvent.KEYCODE_DPAD_UP to View.FOCUS_UP, KeyEvent.KEYCODE_DPAD_DOWN to View.FOCUS_DOWN)[key]
        if (!taken && direction != null) focus?.focusSearch(direction)?.requestFocus()
        screen.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, key))
        ShadowLooper.idleMainLooper()
    }

    private fun installLauncher() {
        val launcher = ComponentName("test.launcher", "test.launcher.Home")
        val packages = shadowOf(application.packageManager)
        packages.addActivityIfNotPresent(launcher)
        packages.addIntentFilterForActivity(
            launcher,
            IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) },
        )
    }

    private val focus: View? get() = screen.window.decorView.findFocus()
    private val inFocus get() = (focus as Button).text.toString()
    private val opened get() = shadowOf(application).nextStartedActivity ?: shadowOf(screen).nextStartedActivity

    @Test
    fun `each button is inside the safe area, and the first one has the focus`() {
        installLauncher()
        assertEquals(
            listOf("Try again", "Open Android settings", "Open another launcher", "Reset LilyTV"),
            buttons.map { it.text.toString() },
        )
        assertEquals("Try again", inFocus)
        screen.window.decorView.captureRoboImage("safe.png")
        for (button in buttons) {
            val place = IntArray(2).also(button::getLocationInWindow)
            assertTrue(place[0] >= 96 && place[1] >= 54 && place[1] + button.height <= 1026)
        }
    }

    @Test
    fun `without another launcher its button does not show`() {
        assertEquals(listOf("Try again", "Open Android settings", "Reset LilyTV"), buttons.map { it.text.toString() })
    }

    @Test
    fun `up and down move the focus, and back stays on the safe screen`() {
        press(KeyEvent.KEYCODE_DPAD_UP)
        assertEquals("Try again", inFocus)
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        assertEquals("Open Android settings", inFocus)
        press(KeyEvent.KEYCODE_BACK)
        assertFalse(screen.isFinishing)
        assertEquals("Try again", inFocus)
    }

    @Test
    fun `try again permits one start and opens the home screen`() {
        repeat(3) { assertTrue(FailedStarts(application).begin()) }
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertEquals(HomeActivity::class.java.name, opened?.component?.className)
        assertTrue(FailedStarts(application).begin())
        assertFalse(FailedStarts(application).begin())
    }

    @Test
    fun `android settings open`() {
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertEquals(Settings.ACTION_SETTINGS, opened?.action)
    }

    @Test
    fun `another launcher opens by name`() {
        installLauncher()
        repeat(2) { press(KeyEvent.KEYCODE_DPAD_DOWN) }
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertEquals(1, buttons.size)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertEquals("test.launcher", opened?.component?.packageName)
    }

    @Test
    fun `reset asks first, and keeps everything with the first answer`() {
        val data = application.filesDir.resolve("state/state.json").apply { parentFile?.mkdirs() }
        data.writeText("{}")
        fun askReset() {
            repeat(2) { press(KeyEvent.KEYCODE_DPAD_DOWN) }
            press(KeyEvent.KEYCODE_DPAD_CENTER)
        }
        askReset()
        assertEquals("Keep everything", inFocus)
        screen.window.decorView.captureRoboImage("safe-reset.png")
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertTrue(data.exists())
        askReset()
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertFalse(data.exists())
        assertEquals(HomeActivity::class.java.name, opened?.component?.className)
    }
}
