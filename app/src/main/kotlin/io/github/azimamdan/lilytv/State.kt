package io.github.azimamdan.lilytv

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

/** A season can be absent. */
data class Episode(val season: Int?, val number: Int)

/** A title that a person hid. It comes back with a different [episode], or when a person watches it again. */
data class HiddenTitle(val app: String, val name: String, val episode: Episode?, val watchedAt: Long)

/**
 * The data that a person controls. [change] increases at each change. [homeRow] has the package names,
 * or null when no person and no default selected them yet.
 */
data class LilyState(
    val change: Long = 0,
    val homeRow: List<String>? = null,
    val hidden: List<HiddenTitle> = emptyList(),
)

/** Keeps the state in [folder]. [version] is the version of LilyTV, and [background] does the writes in order. */
class StateStore(private val folder: File, private val version: Int, private val background: (() -> Unit) -> Unit) {
    private val file = File(folder, "state.json")
    private val settingsCopy = File(folder, "state-copy.json")

    var state by mutableStateOf(load())
        private set

    /** Changes the state one step. A [step] that returns the same data is not a change. */
    @Synchronized
    fun change(step: (LilyState) -> LilyState) {
        val old = state
        val new = step(old)
        if (new == old) return
        val saved = new.copy(change = old.change + 1)
        state = saved
        background { val _ = runCatching { save(saved) } }
    }

    private fun load(): LilyState {
        val current = read(file)
        if (current != null) {
            if (current.first != version) {
                val _ = runCatching { file.copyTo(settingsCopy, overwrite = true) }
            }
            return current.second
        }
        return read(settingsCopy)?.second ?: LilyState()
    }

    private fun read(source: File): Pair<Int, LilyState>? = runCatching {
        val json = JSONObject(source.readText())
        json.getInt("version") to json.toState()
    }.getOrNull()

    /** A cut of the power leaves the old file or the new file, and not a half one. */
    private fun save(state: LilyState) {
        folder.mkdirs()
        val new = File(folder, "state.new")
        new.outputStream().use {
            it.write(state.toJson().put("version", version).toString().toByteArray())
            it.fd.sync()
        }
        new.renameTo(file)
    }
}

private fun LilyState.toJson() = JSONObject()
    .put("change", change)
    .put("homeRow", homeRow?.let(::JSONArray))
    .put("hidden", JSONArray(hidden.map {
        JSONObject()
            .put("app", it.app)
            .put("name", it.name)
            .put("season", it.episode?.season)
            .put("episode", it.episode?.number)
            .put("watchedAt", it.watchedAt)
    }))

private fun JSONObject.toState() = LilyState(
    change = getLong("change"),
    homeRow = optJSONArray("homeRow")?.let { list -> List(list.length()) { list.getString(it) } },
    hidden = getJSONArray("hidden").let { list ->
        List(list.length()) {
            val title = list.getJSONObject(it)
            HiddenTitle(
                title.getString("app"),
                title.getString("name"),
                if (title.has("episode")) {
                    Episode(if (title.has("season")) title.getInt("season") else null, title.getInt("episode"))
                } else {
                    null
                },
                title.getLong("watchedAt"),
            )
        }
    },
)
