package io.github.azimamdan.lilytv

import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.database.MatrixCursor
import android.media.tv.TvContract.WatchNextPrograms as Columns
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class TitlesTest {
    private val episode = mapOf(
        Columns.COLUMN_PACKAGE_NAME to FILMS,
        Columns.COLUMN_WATCH_NEXT_TYPE to Columns.WATCH_NEXT_TYPE_CONTINUE,
        Columns.COLUMN_TYPE to Columns.TYPE_TV_EPISODE,
        Columns.COLUMN_TITLE to "Reef Keepers",
        Columns.COLUMN_SEASON_DISPLAY_NUMBER to "4",
        Columns.COLUMN_EPISODE_DISPLAY_NUMBER to "10",
        Columns.COLUMN_POSTER_ART_URI to "https://example.org/reef.jpg",
        Columns.COLUMN_LAST_PLAYBACK_POSITION_MILLIS to 300_000L,
        Columns.COLUMN_DURATION_MILLIS to 1_200_000L,
        Columns.COLUMN_LAST_ENGAGEMENT_TIME_UTC_MILLIS to 77L,
        Columns.COLUMN_INTENT_URI to "intent:#Intent;end",
    )

    private fun read(vararg rows: Map<String, Any?>) = WatchNext(
        { columns -> MatrixCursor(columns).apply { rows.forEach { row -> addRow(columns.map(row::get)) } } },
        { app -> "Films".takeIf { app == FILMS } },
    ).read()

    @Test
    fun `an item has the title, the episode, the picture and the progress`() {
        assertEquals(
            listOf(
                Title(
                    FILMS, "Films", "Reef Keepers", Episode(4, 10), film = false, "https://example.org/reef.jpg",
                    progress = 0.25f, watchedAt = 77, start = "intent:#Intent;end",
                ),
            ),
            read(episode),
        )
    }

    @Test
    fun `an item without progress or episode numbers is complete`() {
        val film = mapOf(
            Columns.COLUMN_PACKAGE_NAME to FILMS,
            Columns.COLUMN_TYPE to Columns.TYPE_MOVIE,
            Columns.COLUMN_TITLE to " Nine\n Winters ",
        )
        assertEquals(listOf(Title(FILMS, "Films", "Nine Winters", film = true)), read(film))
    }

    @Test
    fun `items that LilyTV cannot show do not stop the others`() {
        val titles = read(
            episode - Columns.COLUMN_TITLE,
            episode + (Columns.COLUMN_PACKAGE_NAME to "test.gone"),
            episode + (Columns.COLUMN_WATCH_NEXT_TYPE to Columns.WATCH_NEXT_TYPE_WATCHLIST),
            episode,
        )
        assertEquals(listOf("Reef Keepers"), titles?.map { it.name })
    }

    @Test
    fun `a failed read is not an empty list`() {
        assertNull(WatchNext({ throw SecurityException() }, { it }).read())
        assertNull(WatchNext({ null }, { it }).read())
        assertEquals(emptyList<Title>(), read())
    }

    @Test
    fun `the row has the last watched titles first, one item for each, and 10 at most`() {
        val titles = List(14) { Title(FILMS, "Films", "Title ${it % 12}", Episode(1, it), watchedAt = it.toLong()) }
        val row = continueWatching(titles, emptyList())
        assertEquals(listOf(13, 12, 11, 10, 9, 8, 7, 6, 5, 4), row.map { it.episode?.number })
    }
}

/** Each app can write to "Watch Next", so a launch command can be an attack. */
@RunWith(RobolectricTestRunner::class)
class LaunchCommandTest {
    private val context = RuntimeEnvironment.getApplication()
    private val packages = shadowOf(context.packageManager)
    private val opener = AndroidOpener(context, InstalledApps(context))

    private fun install(app: String, exported: Boolean = true): ComponentName {
        val activity = ComponentName(app, "$app.Player")
        val info = ApplicationInfo().apply { packageName = app }
        packages.installPackage(PackageInfo().apply {
            packageName = app
            applicationInfo = info
            activities = arrayOf(ActivityInfo().apply {
                packageName = app
                name = activity.className
                this.exported = exported
                applicationInfo = info
            })
        })
        return activity
    }

    private fun command(intent: String) = opener.launchCommand(Title(FILMS, "Films", "Nine Winters", start = intent))

    @Test
    fun `the command opens the screen of the app with its data`() {
        val player = install(FILMS)
        val intent = command("intent:#Intent;launchFlags=0x14000000;component=$FILMS/.Player;i.episode=3;end")
        assertEquals(player, intent?.component)
        assertEquals(3, intent?.getIntExtra("episode", 0))
        assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP, intent?.flags)
    }

    @Test
    fun `permission flags and a selector are removed`() {
        install(FILMS)
        val intent = command("intent:#Intent;launchFlags=0x3;component=$FILMS/.Player;SEL;package=other;end")
        assertEquals(Intent.FLAG_ACTIVITY_NEW_TASK, intent?.flags)
        assertNull(intent?.selector)
    }

    @Test
    fun `a screen of another app does not open`() {
        install(FILMS)
        install("test.other")
        assertNull(command("intent:#Intent;component=test.other/.Player;end"))
    }

    @Test
    fun `a private screen or a command without sense does not open`() {
        install(FILMS, exported = false)
        assertNull(command("intent:#Intent;component=$FILMS/.Player;end"))
        assertNull(command(""))
        assertNull(command("intent:#Intent;what"))
    }
}
