package io.github.azimamdan.lilytv

import androidx.activity.ComponentActivity
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.github.takahirom.roborazzi.captureRoboImage
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class HomeScreenTest {
    @get:Rule
    val screen = createAndroidComposeRule<ComponentActivity>()

    private fun open(titles: List<Title> = sampleTitles) = screen.setContent {
        HomeScreen(
            LocalDateTime.of(2026, 12, 31, 20, 47),
            is24Hour = true,
            titles,
            sampleApps,
            Pictures(screen.activity.resources, Dispatchers.Unconfined),
        )
    }

    private fun press(key: Key, times: Int = 1) = repeat(times) {
        screen.onRoot().performKeyInput { pressKey(key) }
        screen.waitForIdle()
    }

    private fun back() {
        screen.runOnUiThread { screen.activity.onBackPressedDispatcher.onBackPressed() }
        screen.waitForIdle()
    }

    private fun title(index: Int) = screen.onNode(hasText(sampleTitles[index].name))
    private fun app(index: Int) = screen.onNode(hasContentDescription(sampleApps[index].name))

    private fun SemanticsNodeInteraction.assertInsideSafeArea() {
        val bounds = fetchSemanticsNode().boundsInRoot
        assertTrue("$bounds", bounds.left >= 96f && bounds.right <= 1824f)
    }

    @Test
    fun `first title has the focus at the start`() {
        open()
        title(0).assertIsFocused()
        screen.onRoot().captureRoboImage("home-titles.png")
    }

    @Test
    fun `right and left move one title for each press and stop at the ends`() {
        open()
        press(Key.DirectionLeft)
        title(0).assertIsFocused()
        for (index in 1..sampleTitles.lastIndex) {
            press(Key.DirectionRight)
            title(index).assertIsFocused().assertInsideSafeArea()
        }
        press(Key.DirectionRight)
        title(sampleTitles.lastIndex).assertIsFocused()
        screen.onRoot().captureRoboImage("home-titles-end.png")
        for (index in sampleTitles.lastIndex - 1 downTo 0) {
            press(Key.DirectionLeft)
            title(index).assertIsFocused().assertInsideSafeArea()
        }
    }

    @Test
    fun `right and left move one app for each press and stop at the ends`() {
        open()
        press(Key.DirectionDown)
        press(Key.DirectionLeft)
        app(0).assertIsFocused()
        for (index in 1..sampleApps.lastIndex) {
            press(Key.DirectionRight)
            app(index).assertIsFocused().assertInsideSafeArea()
        }
        press(Key.DirectionRight)
        app(sampleApps.lastIndex).assertIsFocused()
    }

    @Test
    fun `up and down change the row, and each row keeps its position`() {
        open()
        press(Key.DirectionUp)
        title(0).assertIsFocused()
        press(Key.DirectionRight, 7)
        press(Key.DirectionDown)
        app(0).assertIsFocused()
        press(Key.DirectionRight, 3)
        press(Key.DirectionDown)
        app(3).assertIsFocused()
        screen.onRoot().captureRoboImage("home-apps.png")
        press(Key.DirectionUp)
        title(7).assertIsFocused().assertInsideSafeArea()
        press(Key.DirectionDown)
        app(3).assertIsFocused()
    }

    @Test
    fun `back goes to the start position and does not close the screen`() {
        open()
        press(Key.DirectionRight, 9)
        press(Key.DirectionDown)
        press(Key.DirectionRight, 2)
        back()
        title(0).assertIsFocused().assertInsideSafeArea()
        press(Key.DirectionDown)
        app(0).assertIsFocused()
        back()
        back()
        title(0).assertIsFocused()
        assertEquals(false, screen.activity.isFinishing)
    }

    @Test
    fun `without titles the apps are the only row`() {
        open(titles = emptyList())
        app(0).assertIsFocused()
        press(Key.DirectionUp)
        press(Key.DirectionDown)
        app(0).assertIsFocused()
        screen.onRoot().captureRoboImage("home-no-titles.png")
    }

    @Test
    fun `one title is a complete row`() {
        open(titles = sampleTitles.take(1))
        press(Key.DirectionRight)
        press(Key.DirectionLeft)
        title(0).assertIsFocused()
        press(Key.DirectionDown)
        app(0).assertIsFocused()
    }

    @Test
    fun `fast presses always leave one item in focus`() {
        open()
        screen.onRoot().performKeyInput {
            repeat(6) {
                pressKey(Key.DirectionRight)
                pressKey(Key.DirectionDown)
                pressKey(Key.DirectionRight)
                pressKey(Key.DirectionUp)
            }
        }
        screen.waitForIdle()
        screen.onNode(isFocused()).assertExists()
        title(6).assertIsFocused().assertInsideSafeArea()
    }
}
