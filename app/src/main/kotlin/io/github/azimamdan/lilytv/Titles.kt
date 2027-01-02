package io.github.azimamdan.lilytv

import android.content.Context
import android.database.Cursor
import android.media.tv.TvContract.WatchNextPrograms as Columns

/** One item of "Continue watching". [progress] is from 0 to 1. [start] is the launch command of the app. */
data class Title(
    val app: String,
    val appName: String,
    val name: String,
    val episode: Episode? = null,
    val film: Boolean = false,
    val picture: String? = null,
    val progress: Float? = null,
    val watchedAt: Long = 0,
    val start: String = "",
)

private const val TITLES_MAXIMUM = 10

/** The row: the last watched title first, one item for each title of an app, without the hidden ones. */
fun continueWatching(titles: List<Title>, hidden: List<HiddenTitle>): List<Title> = titles
    .sortedByDescending { it.watchedAt }
    .distinctBy { it.app to it.name }
    .filterNot { title -> hidden.any { it.hides(title) } }
    .take(TITLES_MAXIMUM)

private fun HiddenTitle.hides(title: Title) =
    app == title.app && name == title.name && episode == title.episode && title.watchedAt <= watchedAt

/** Reads the "Watch Next" list. [query] gets the columns, and [appName] is null for an app that cannot open. */
class WatchNext(private val query: (Array<String>) -> Cursor?, private val appName: (String) -> String?) {
    constructor(context: Context, apps: Apps) : this(
        { context.contentResolver.query(Columns.CONTENT_URI, it, null, null, null) },
        { apps.find(it)?.name },
    )

    /** Null if the read failed. Without the permission, Android gives an empty list. */
    fun read(): List<Title>? = try {
        val names = mutableMapOf<String, String?>()
        query(columns)?.use { row ->
            buildList {
                while (row.moveToNext()) {
                    // An item that LilyTV cannot read does not stop the others.
                    runCatching { titleOf(row) { names.getOrPut(it) { appName(it) } } }.getOrNull()?.let(::add)
                }
            }
        }
    } catch (_: Exception) {
        null
    }

    private fun titleOf(row: Cursor, appName: (String) -> String?): Title? {
        if (row.number(Columns.COLUMN_WATCH_NEXT_TYPE) == Columns.WATCH_NEXT_TYPE_WATCHLIST.toLong()) return null
        val app = row.text(Columns.COLUMN_PACKAGE_NAME) ?: return null
        val name = row.text(Columns.COLUMN_TITLE)?.oneLine()?.ifEmpty { null } ?: return null
        val position = row.number(Columns.COLUMN_LAST_PLAYBACK_POSITION_MILLIS) ?: 0
        val duration = row.number(Columns.COLUMN_DURATION_MILLIS) ?: 0
        return Title(
            app,
            appName(app) ?: return null,
            name,
            row.text(Columns.COLUMN_EPISODE_DISPLAY_NUMBER)?.toIntOrNull()?.let {
                Episode(row.text(Columns.COLUMN_SEASON_DISPLAY_NUMBER)?.toIntOrNull(), it)
            },
            film = row.number(Columns.COLUMN_TYPE) == Columns.TYPE_MOVIE.toLong(),
            picture = row.text(Columns.COLUMN_POSTER_ART_URI) ?: row.text(Columns.COLUMN_THUMBNAIL_URI),
            progress = if (position > 0 && duration > 0) (position.toFloat() / duration).coerceAtMost(1f) else null,
            watchedAt = row.number(Columns.COLUMN_LAST_ENGAGEMENT_TIME_UTC_MILLIS) ?: 0,
            start = row.text(Columns.COLUMN_INTENT_URI).orEmpty(),
        )
    }

    private fun Cursor.text(column: String): String? = getString(getColumnIndexOrThrow(column))

    private fun Cursor.number(column: String): Long? =
        getColumnIndexOrThrow(column).let { if (isNull(it)) null else getLong(it) }

    private companion object {
        val columns = arrayOf(
            Columns.COLUMN_PACKAGE_NAME,
            Columns.COLUMN_WATCH_NEXT_TYPE,
            Columns.COLUMN_TYPE,
            Columns.COLUMN_TITLE,
            Columns.COLUMN_SEASON_DISPLAY_NUMBER,
            Columns.COLUMN_EPISODE_DISPLAY_NUMBER,
            Columns.COLUMN_POSTER_ART_URI,
            Columns.COLUMN_THUMBNAIL_URI,
            Columns.COLUMN_LAST_PLAYBACK_POSITION_MILLIS,
            Columns.COLUMN_DURATION_MILLIS,
            Columns.COLUMN_LAST_ENGAGEMENT_TIME_UTC_MILLIS,
            Columns.COLUMN_INTENT_URI,
        )
    }
}
