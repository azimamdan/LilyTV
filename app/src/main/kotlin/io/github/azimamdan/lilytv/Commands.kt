package io.github.azimamdan.lilytv

/** All that a person can do. Each change of the state is a command. */
sealed interface Command {
    data class OpenApp(val app: String) : Command
    data class OpenTitle(val app: String, val name: String) : Command
    data class AddToHome(val app: String) : Command
    data class RemoveFromHome(val app: String) : Command

    /** Puts [app] directly before the app [before], or at the end. */
    data class MoveOnHome(val app: String, val before: String?) : Command
    data class HideTitle(val app: String, val name: String) : Command

    /** The home row of a person who did not select apps. */
    data object TakeDefaultApps : Command
    data object ForgetUninstalledApps : Command
}

enum class Result { Done, NotInstalled, DidNotOpen, NotOnHome, HomeRowFull, TitleGone, StateIsNewer }

/** Starts other apps. Each function returns false if nothing opened. */
interface Opener {
    fun app(app: String): Boolean
    fun title(title: Title): Boolean
}

const val HOME_ROW_MAXIMUM = 12
private const val HIDDEN_MAXIMUM = 200

class Commands(
    private val store: StateStore,
    private val apps: Apps,
    private val opener: Opener,
    private val titles: () -> List<Title>,
) {
    /** [seen] is the change number that the caller saw. The command is refused if the state is newer. */
    @Synchronized
    fun run(command: Command, seen: Long? = null): Result {
        if (seen != null && seen != store.state.change) return Result.StateIsNewer
        return when (command) {
            is Command.OpenApp -> openApp(command.app)
            is Command.OpenTitle -> withTitle(command.app, command.name, ::openTitle)
            is Command.AddToHome -> add(command.app)
            is Command.RemoveFromHome -> changeHome(command.app) { it - command.app }
            is Command.MoveOnHome -> move(command.app, command.before)
            is Command.HideTitle -> withTitle(command.app, command.name, ::hide)
            Command.TakeDefaultApps -> takeDefaultApps()
            Command.ForgetUninstalledApps -> forgetUninstalledApps()
        }
    }

    private fun openApp(app: String) = when {
        opener.app(app) -> Result.Done
        apps.isInstalled(app) -> Result.DidNotOpen
        else -> Result.NotInstalled
    }

    private fun openTitle(title: Title): Result {
        if (opener.title(title)) return Result.Done
        val result = openApp(title.app)
        if (result == Result.NotInstalled) hide(title)
        return result
    }

    private fun withTitle(app: String, name: String, action: (Title) -> Result): Result =
        titles().find { it.app == app && it.name == name }?.let(action) ?: Result.TitleGone

    private fun hide(title: Title): Result {
        store.change { state ->
            val others = state.hidden.filterNot { it.app == title.app && it.name == title.name }
            val hidden = HiddenTitle(title.app, title.name, title.episode, title.watchedAt)
            state.copy(hidden = (others + hidden).takeLast(HIDDEN_MAXIMUM))
        }
        return Result.Done
    }

    private fun add(app: String): Result {
        val row = store.state.homeRow.orEmpty()
        if (app in row) return Result.Done
        if (apps.find(app) == null) return Result.NotInstalled
        if (row.size >= HOME_ROW_MAXIMUM) return Result.HomeRowFull
        store.change { it.copy(homeRow = row + app) }
        return Result.Done
    }

    private fun move(app: String, before: String?): Result {
        if (before == app) return Result.Done
        if (before != null && before !in store.state.homeRow.orEmpty()) return Result.NotOnHome
        return changeHome(app) { row ->
            val others = row - app
            val position = if (before == null) others.size else others.indexOf(before)
            others.take(position) + app + others.drop(position)
        }
    }

    private fun changeHome(app: String, step: (List<String>) -> List<String>): Result {
        val row = store.state.homeRow.orEmpty()
        if (app !in row) return Result.NotOnHome
        store.change { it.copy(homeRow = step(row)) }
        return Result.Done
    }

    private fun takeDefaultApps(): Result {
        if (store.state.homeRow == null) {
            val row = defaultHomeRow(apps.all())
            store.change { it.copy(homeRow = row) }
        }
        return Result.Done
    }

    private fun forgetUninstalledApps(): Result {
        store.change { state -> state.copy(homeRow = state.homeRow?.filter(apps::isInstalled)) }
        return Result.Done
    }
}
