package io.github.azimamdan.lilytv

import androidx.annotation.StringRes
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class Press { Left, Right, Up, Down, Ok, HoldOk }

/** The rows of the home screen, from top to bottom. */
enum class RowKind { Titles, Apps }

class Option(@StringRes val text: Int, val argument: String = "", val choose: () -> Unit)

/** A new object for each message, so that the same text can show again. */
class Message(@StringRes val text: Int, val argument: String)

/**
 * Where the person is on the home screen, and what each button does there. The position is the item and not its
 * number, so it stays correct when the rows change.
 */
@Stable
class HomeControl(private val home: () -> Home?, private val send: (Command) -> Result) {
    private data class Place(val key: String, val index: Int)

    private val places = mutableStateMapOf<RowKind, Place>()
    private var row by mutableStateOf<RowKind?>(null)
    private var movedFrom: List<App> = emptyList()

    /** The order of the apps while a person moves one of them. */
    private var moving by mutableStateOf<List<App>?>(null)
    private var menuOf by mutableStateOf<String?>(null)

    var option by mutableIntStateOf(0)
        private set
    var message by mutableStateOf<Message?>(null)

    val isReady get() = home() != null
    val isMoving get() = moving != null
    val titles get() = home()?.titles.orEmpty()
    val apps get() = moving ?: home()?.apps.orEmpty()
    val rows get() = RowKind.entries.filter { keys(it).isNotEmpty() }

    /** The row on the screen. At the start position, this is the first row that has an item. */
    val shown: RowKind? get() = rows.let { rows -> row?.takeIf { it in rows } ?: rows.firstOrNull() }

    /** The options of the open menu. The menu closes if its item disappears. */
    val menu: List<Option>?
        get() = if (menuOf != null && menuOf == current) options() else null

    private var lastScroll = 0f

    /** How far the titles are to the left, in dp. It depends on the last position, because a row scrolls only if it must. */
    val titleScroll: Float by derivedStateOf {
        val viewport = SCREEN_WIDTH - SAFE_SIDE * 2
        scrollToShow(index(RowKind.Titles), lastScroll, TILE_WIDTH.value, TILE_DISTANCE.value, viewport.value)
            .also { lastScroll = it }
    }

    private val current: String? get() = shown?.let { keys(it)[index(it)] }

    private fun keys(kind: RowKind) = when (kind) {
        RowKind.Titles -> titles.map { it.key }
        RowKind.Apps -> apps.map { it.id }
    }

    /** The position in one row, or the nearest one if that item disappeared. */
    fun index(kind: RowKind): Int {
        val keys = keys(kind)
        val place = places[kind] ?: return 0
        return keys.indexOf(place.key).takeIf { it >= 0 } ?: place.index.coerceIn(0, maxOf(keys.lastIndex, 0))
    }

    fun press(press: Press) {
        val shown = shown ?: return
        val menu = menu
        when {
            menu != null -> pressInMenu(press, menu)
            isMoving -> pressInMove(press)
            else -> {
                go(shown, index(shown))
                when (press) {
                    Press.Left -> go(shown, index(shown) - 1)
                    Press.Right -> go(shown, index(shown) + 1)
                    Press.Up -> row = rows.getOrNull(rows.indexOf(shown) - 1) ?: shown
                    Press.Down -> row = rows.getOrNull(rows.indexOf(shown) + 1) ?: shown
                    Press.Ok -> options().first().choose()
                    Press.HoldOk -> {
                        option = 0
                        menuOf = current
                    }
                }
            }
        }
    }

    fun back() {
        when {
            menu != null -> menuOf = null
            isMoving -> moving = null
            else -> toStart()
        }
    }

    fun toStart() {
        menuOf = null
        moving = null
        places.clear()
        row = null
    }

    private fun go(kind: RowKind, index: Int) {
        row = kind
        keys(kind).getOrNull(index)?.let { places[kind] = Place(it, index) }
    }

    private fun pressInMenu(press: Press, menu: List<Option>) {
        when (press) {
            Press.Up -> option = (option - 1).coerceAtLeast(0)
            Press.Down -> option = (option + 1).coerceAtMost(menu.lastIndex)
            Press.Ok -> {
                menuOf = null
                menu[option].choose()
            }
            else -> Unit
        }
    }

    private fun pressInMove(press: Press) {
        val apps = moving ?: return
        val from = index(RowKind.Apps)
        when (press) {
            Press.Left, Press.Right -> {
                val to = if (press == Press.Left) from - 1 else from + 1
                if (to !in apps.indices) return
                moving = apps.toMutableList().apply { add(to, removeAt(from)) }
                go(RowKind.Apps, to)
            }
            Press.Ok -> {
                if (apps != movedFrom) change(Command.MoveOnHome(apps[from].id, before = apps.getOrNull(from + 1)?.id))
                moving = null
            }
            else -> Unit
        }
    }

    private fun options(): List<Option> = when (val kind = shown) {
        null -> emptyList()
        RowKind.Titles -> titles[index(kind)].let { title ->
            listOf(
                Option(R.string.menu_continue) { open(Command.OpenTitle(title.app, title.name), title.appName) },
                Option(R.string.menu_hide) { change(Command.HideTitle(title.app, title.name)) },
                Option(R.string.menu_open_app, title.appName) { open(Command.OpenApp(title.app), title.appName) },
            )
        }
        RowKind.Apps -> apps[index(kind)].let { app ->
            listOf(
                Option(R.string.menu_open) { open(Command.OpenApp(app.id), app.name) },
                Option(R.string.menu_move) {
                    movedFrom = apps
                    moving = apps
                },
                Option(R.string.menu_remove) { change(Command.RemoveFromHome(app.id)) },
            )
        }
    }

    /** These commands can fail only if the item disappeared, and then the screen already shows that. */
    private fun change(command: Command) {
        val _ = send(command)
    }

    private fun open(command: Command, name: String) {
        when (send(command)) {
            Result.Done -> Unit
            Result.NotInstalled -> message = Message(R.string.not_installed, name)
            else -> message = Message(R.string.did_not_open, name)
        }
    }
}

val Title.key get() = "$app $name"
