package io.github.azimamdan.lilytv

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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

    private var now by mutableStateOf<LocalDateTime?>(LocalDateTime.of(2026, 12, 31, 20, 47))
    private var home by mutableStateOf<Home?>(null)
    private val sent = mutableListOf<Command>()
    private var result = Result.Done
    private val control = HomeControl({ home }) { command ->
        sent += command
        if (command is Command.MoveOnHome) home = home?.moved(command)
        result
    }

    private fun Home.moved(command: Command.MoveOnHome): Home {
        val app = apps.first { it.id == command.app }
        val others = apps - app
        val position = others.indexOfFirst { it.id == command.before }.takeIf { it >= 0 } ?: others.size
        return copy(apps = others.take(position) + app + others.drop(position))
    }

    private fun open(titles: List<Title> = sampleTitles, apps: List<App> = sampleApps) {
        home = Home(titles, apps)
        val pictures = samplePictures()
        pictures.keep(titles.mapNotNull { it.wide } + apps.map { it.icon })
        screen.setContent { HomeScreen(now, is24Hour = true, control, pictures) }
    }

    private fun press(key: Key, times: Int = 1) = repeat(times) {
        screen.onRoot().performKeyInput { pressKey(key) }
        screen.waitForIdle()
    }

    private fun hold(key: Key) {
        screen.onRoot().performKeyInput { pressKey(key, pressDurationMillis = 1500) }
        screen.waitForIdle()
    }

    private fun change(action: () -> Unit) {
        screen.runOnUiThread(action)
        screen.waitForIdle()
    }

    private fun back() = change { screen.activity.onBackPressedDispatcher.onBackPressed() }

    private fun title(index: Int) = screen.onNode(hasContentDescription(sampleTitles[index].name, substring = true))
    private fun app(index: Int) = screen.onNode(hasContentDescription(sampleApps[index].name))
    private fun option(text: String) = screen.onNode(hasText(text))
    private fun picture(name: String) = screen.onRoot().captureRoboImage("$name.png")

    private fun SemanticsNodeInteraction.assertInsideSafeArea() {
        val bounds = fetchSemanticsNode().boundsInRoot
        assertTrue("$bounds", bounds.left >= 96f && bounds.right <= 1824f)
    }

    @Test
    fun `first title has the focus at the start`() {
        open()
        title(0).assertIsFocused()
        picture("home-titles")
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
        picture("home-titles-end")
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
        picture("home-apps")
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
        picture("home-no-titles")
    }

    @Test
    fun `one item in a row is a complete row`() {
        open(titles = sampleTitles.take(1), apps = sampleApps.take(1))
        press(Key.DirectionRight)
        press(Key.DirectionLeft)
        title(0).assertIsFocused()
        press(Key.DirectionDown)
        app(0).assertIsFocused()
    }

    @Test
    fun `an empty home screen takes each button, and the first app gets the focus`() {
        open(titles = emptyList(), apps = emptyList())
        back()
        change { home = Home(emptyList(), sampleApps.take(2)) }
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

    @Test
    fun `ok opens the item in focus`() {
        open()
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        press(Key.DirectionDown)
        press(Key.Enter)
        assertEquals(
            listOf(Command.OpenTitle(FILMS, sampleTitles[1].name), Command.OpenApp(sampleApps[0].id)),
            sent,
        )
    }

    @Test
    fun `hold on a title opens its menu, and the release of the button chooses nothing`() {
        open()
        hold(Key.DirectionCenter)
        option("Continue").assertIsFocused()
        assertEquals(emptyList<Command>(), sent)
        picture("menu-title")
        press(Key.DirectionUp)
        press(Key.DirectionRight)
        option("Continue").assertIsFocused()
        press(Key.DirectionDown, 3)
        option("Open Films").assertIsFocused()
        press(Key.DirectionUp)
        press(Key.DirectionCenter)
        assertEquals(listOf(Command.HideTitle(FILMS, sampleTitles[0].name)), sent)
        title(0).assertIsFocused()
    }

    @Test
    fun `back closes the menu and keeps the item`() {
        open()
        press(Key.DirectionRight, 9)
        hold(Key.DirectionCenter)
        option("Continue").assertIsFocused().assertInsideSafeArea()
        picture("menu-title-end")
        back()
        title(9).assertIsFocused()
        assertEquals(emptyList<Command>(), sent)
    }

    @Test
    fun `the menu of an app opens, moves and removes it`() {
        open()
        press(Key.DirectionDown)
        press(Key.DirectionRight)
        hold(Key.DirectionCenter)
        option("Open").assertIsFocused()
        picture("menu-app")
        press(Key.DirectionDown, 2)
        option("Remove from home").assertIsFocused()
        press(Key.DirectionCenter)
        assertEquals(listOf(Command.RemoveFromHome(sampleApps[1].id)), sent)
    }

    private fun startMove() {
        press(Key.DirectionDown)
        press(Key.DirectionRight, 2)
        hold(Key.DirectionCenter)
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
    }

    @Test
    fun `move takes the app with left and right, and ok ends it`() {
        open()
        startMove()
        press(Key.DirectionRight, 3)
        press(Key.DirectionLeft)
        press(Key.DirectionUp)
        app(2).assertIsFocused()
        picture("move-app")
        press(Key.DirectionCenter)
        assertEquals(listOf(Command.MoveOnHome(sampleApps[2].id, before = sampleApps[5].id)), sent)
        app(2).assertIsFocused()
        press(Key.DirectionRight)
        app(5).assertIsFocused()
    }

    @Test
    fun `back cancels a move`() {
        open()
        startMove()
        press(Key.DirectionRight, 20)
        back()
        app(2).assertIsFocused()
        assertEquals(emptyList<Command>(), sent)
        press(Key.DirectionRight)
        app(3).assertIsFocused()
    }

    @Test
    fun `the focus stays on its item when the row changes, and goes to the nearest one when it disappears`() {
        open()
        press(Key.DirectionRight, 3)
        change { home = Home(listOf(sampleTitles[3]) + sampleTitles.minus(sampleTitles[3]), sampleApps) }
        title(3).assertIsFocused().assertInsideSafeArea()
        press(Key.DirectionRight)
        title(0).assertIsFocused()
        change { home = Home(sampleTitles.drop(1), sampleApps) }
        title(2).assertIsFocused()
        change { home = Home(emptyList(), sampleApps) }
        app(0).assertIsFocused()
    }

    @Test
    fun `titles that come late get the focus only if no person pressed a button`() {
        open(titles = emptyList())
        change { home = Home(sampleTitles, sampleApps) }
        title(0).assertIsFocused()
        change { home = Home(emptyList(), sampleApps) }
        press(Key.DirectionRight)
        change { home = Home(sampleTitles, sampleApps) }
        app(1).assertIsFocused()
    }

    @Test
    fun `a menu closes if its item disappears`() {
        open()
        hold(Key.DirectionCenter)
        change { home = Home(sampleTitles.drop(1), sampleApps) }
        title(1).assertIsFocused()
    }

    @Test
    fun `an app that is not there gives one message for a short time`() {
        open()
        result = Result.NotInstalled
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        option("Films is not on this TV").assertExists()
        picture("message")
        screen.mainClock.advanceTimeBy(4_000)
        option("Films is not on this TV").assertDoesNotExist()
    }

    @Test
    fun `a wrong time shows no greeting, clock or date`() {
        open()
        option("Good evening").assertExists()
        change { now = null }
        option("Good evening").assertDoesNotExist()
        screen.onNode(hasContentDescription("20:47")).assertDoesNotExist()
        title(0).assertIsFocused()
        picture("home-wrong-time")
    }

    @Test
    fun `long names, other scripts, two sources and an app without an icon`() {
        val other = Title("test.series", "Series", "長い夜の灯台", Episode(null, 12))
        val titles = listOf(
            sampleTitles[0].copy(name = "The Remarkable and Very Long Journey of the Last Lighthouse Keeper"),
            other,
            other.copy(name = "ليل هادئ على النهر", episode = Episode(12, 104)),
            other.copy(name = "சிறிய படகு", episode = null, film = true),
            other.copy(name = "Тихий сад"),
        )
        open(titles, listOf(App("x.1", "Ångström"), App("x.2", "映画"), App("x.3", "7 Days"), sampleApps[0]))
        picture("home-names")
        press(Key.DirectionDown)
        picture("home-letters")
    }
}
