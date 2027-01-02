package io.github.azimamdan.lilytv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CommandsTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val tv = FakeTv()
    private var titles = sampleTitles

    private fun store(version: Int = 1) = StateStore(folder.root, version) { it() }
    private var store: StateStore? = null
    private val current get() = store ?: store().also { store = it }
    private fun run(command: Command, seen: Long? = null) = Commands(current, tv, tv, { titles }).run(command, seen)

    private fun homeRow(vararg apps: String) {
        tv.installed = apps.map { App(it, it) }
        for (app in apps) assertEquals(Result.Done, run(Command.AddToHome(app)))
    }

    @Test
    fun `the default home row is Nuvio, then the apps of the person, then the apps of the system`() {
        tv.installed = listOf(
            App("system.b", "Beta", system = true),
            App("system.a", "alpha", system = true),
            App("own.z", "Zebra"),
            App("own.e", "Éclair"),
            App("own.f", "fern"),
            App("phone", "Aardvark", forTv = false),
            App("launcher", "Aloe", launcher = true),
            App("settings", "Acorn", system = true, settings = true),
            App(NUVIO, "Nuvio"),
            App("system.c", "Cedar", system = true),
        )
        assertEquals(Result.Done, run(Command.TakeDefaultApps))
        assertEquals(listOf(NUVIO, "own.e", "own.f", "own.z", "system.a", "system.b"), current.state.homeRow)
    }

    @Test
    fun `the default does not replace a row that a person made empty`() {
        homeRow("a")
        assertEquals(Result.Done, run(Command.RemoveFromHome("a")))
        assertEquals(Result.Done, run(Command.TakeDefaultApps))
        assertEquals(emptyList<String>(), current.state.homeRow)
    }

    @Test
    fun `an app is added at the end, one time, and 12 is the maximum`() {
        homeRow(*Array(12) { "app$it" })
        tv.installed += App("more", "More")
        assertEquals(Result.HomeRowFull, run(Command.AddToHome("more")))
        assertEquals(Result.Done, run(Command.AddToHome("app3")))
        assertEquals(List(12) { "app$it" }, current.state.homeRow)
        assertEquals(Result.NotInstalled, run(Command.AddToHome("unknown")))
    }

    @Test
    fun `move puts an app before another app or at the end`() {
        homeRow("a", "b", "c", "d")
        assertEquals(Result.Done, run(Command.MoveOnHome("d", before = "b")))
        assertEquals(listOf("a", "d", "b", "c"), current.state.homeRow)
        assertEquals(Result.Done, run(Command.MoveOnHome("a", before = null)))
        assertEquals(listOf("d", "b", "c", "a"), current.state.homeRow)
        assertEquals(Result.NotOnHome, run(Command.MoveOnHome("x", before = "b")))
        assertEquals(Result.NotOnHome, run(Command.MoveOnHome("a", before = "x")))
    }

    @Test
    fun `an uninstalled app leaves the row, and an app that is turned off keeps its place`() {
        homeRow("a", "b", "c")
        tv.turnedOff = setOf("b")
        tv.installed = tv.installed.filter { it.id == "c" }
        assertEquals(Result.Done, run(Command.ForgetUninstalledApps))
        assertEquals(listOf("b", "c"), current.state.homeRow)
    }

    @Test
    fun `the change number increases only when something changes`() {
        homeRow("a", "b")
        val before = current.state.change
        assertEquals(Result.Done, run(Command.MoveOnHome("a", before = "b")))
        assertEquals(Result.Done, run(Command.ForgetUninstalledApps))
        assertEquals(before, current.state.change)
        assertEquals(Result.Done, run(Command.MoveOnHome("b", before = "a")))
        assertEquals(before + 1, current.state.change)
    }

    @Test
    fun `a command from an old state is refused`() {
        homeRow("a", "b")
        val seen = current.state.change
        assertEquals(Result.Done, run(Command.RemoveFromHome("a"), seen))
        assertEquals(Result.StateIsNewer, run(Command.RemoveFromHome("b"), seen))
        assertEquals(listOf("b"), current.state.homeRow)
    }

    @Test
    fun `a hidden title comes back with a new episode or when a person watches it again`() {
        titles = listOf(sampleTitles[0].copy(watchedAt = 100), sampleTitles[2])
        assertEquals(Result.Done, run(Command.HideTitle(FILMS, titles[0].name)))
        fun row(title: Title) = continueWatching(listOf(title, titles[1]), current.state.hidden).map { it.name }
        val both = titles.map { it.name }
        assertEquals(both.drop(1), row(titles[0]))
        assertEquals(both, row(titles[0].copy(episode = Episode(2, 5))))
        assertEquals(both, row(titles[0].copy(watchedAt = 101)))
        assertEquals(Result.TitleGone, run(Command.HideTitle(FILMS, "Unknown")))
    }

    @Test
    fun `a title opens, or else its app opens`() {
        val title = titles[0]
        tv.installed = listOf(App(FILMS, "Films"))
        assertEquals(Result.Done, run(Command.OpenTitle(FILMS, title.name)))
        tv.titlesOpen = false
        assertEquals(Result.Done, run(Command.OpenTitle(FILMS, title.name)))
        assertEquals(listOf(title.name, FILMS), tv.opened)
        assertEquals(emptyList<HiddenTitle>(), current.state.hidden)
    }

    @Test
    fun `a title without its app leaves the row`() {
        tv.titlesOpen = false
        assertEquals(Result.NotInstalled, run(Command.OpenTitle(FILMS, titles[0].name)))
        assertEquals(titles.drop(1), continueWatching(titles, current.state.hidden))
        tv.turnedOff = setOf(FILMS)
        assertEquals(Result.DidNotOpen, run(Command.OpenTitle(FILMS, titles[1].name)))
    }

    @Test
    fun `the state is the same after a restart`() {
        homeRow("a", "b")
        assertEquals(Result.Done, run(Command.HideTitle(FILMS, titles[0].name)))
        assertEquals(Result.Done, run(Command.HideTitle(FILMS, titles[2].name)))
        assertEquals(current.state, store().state)
    }

    @Test
    fun `a damaged state gives the settings copy from before the update`() {
        homeRow("a")
        val old = current.state
        store = store(version = 2)
        homeRow("a", "b")
        folder.root.resolve("state.json").writeText("{")
        assertEquals(old, store(version = 2).state)
        folder.root.resolve("state-copy.json").delete()
        assertNull(store(version = 2).state.homeRow)
    }
}

private class FakeTv : Apps, Opener {
    var installed = emptyList<App>()
    var turnedOff = emptySet<String>()
    var titlesOpen = true
    val opened = mutableListOf<String>()

    override fun all() = installed
    override fun find(app: String) = installed.find { it.id == app && app !in turnedOff }
    override fun isInstalled(app: String) = installed.any { it.id == app } || app in turnedOff
    override fun app(app: String) = (find(app) != null).also { if (it) opened += app }
    override fun title(title: Title) = titlesOpen.also { if (it) opened += title.name }
}
