package io.github.azimamdan.lilytv

import android.content.Context
import android.content.pm.LauncherApps
import android.database.ContentObserver
import android.media.tv.TvContract
import android.os.UserHandle
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What the rows of the home screen show. */
data class Home(val titles: List<Title>, val apps: List<App>)

/**
 * All parts of LilyTV without a screen. There is one for the process. Background threads only read, and the main
 * thread changes what the screen shows. A change from another thread can arrive during a draw and get lost.
 */
class Lily internal constructor(context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val screen = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val saves = Dispatchers.IO.limitedParallelism(1)
    private val pictureReads = Dispatchers.IO.limitedParallelism(2)
    private val apps = InstalledApps(context)
    private val watchNext = WatchNext(context, apps)
    private val store = StateStore(File(context.filesDir, "state"), BuildConfig.VERSION_CODE) { save ->
        scope.launch(saves) { save() }
    }
    private val loader = PictureLoader(context, apps)
    val pictures = Pictures(screen) { withContext(pictureReads) { loader.load(it) } }

    private var titles: List<Title>? = null
    private var homeApps: List<App>? = null
    private val commands = Commands(store, apps, AndroidOpener(context, apps)) { titles.orEmpty() }

    /** Null until the first read of the apps and the titles. */
    var home by mutableStateOf<Home?>(null)
        private set

    private val readTitles = repeated {
        val new = watchNext.read()
        val shown = withContext(Dispatchers.Main) {
            titles = new ?: titles.orEmpty()
            show()
        }
        if (new != null && shown != null) loader.deleteOthers(shown.titles)
    }
    private val readApps = repeated {
        commands.run(Command.TakeDefaultApps)
        commands.run(Command.ForgetUninstalledApps)
        val new = store.state.homeRow.orEmpty().mapNotNull(apps::find)
        withContext(Dispatchers.Main) {
            homeApps = new
            show()
        }
    }

    init {
        watchTitles(context)
        watchApps(context)
        screen.launch {
            // A slow "Watch Next" list must not stop the apps. Its titles come later.
            delay(TITLES_WAIT)
            if (titles == null) {
                titles = emptyList()
                show()
            }
        }
    }

    /** Call it on the main thread. */
    fun run(command: Command): Result = commands.run(command).also {
        show()
        if (command is Command.AddToHome) readApps.trySend(Unit)
    }

    /** Reads all again. The old rows stay until the new data is here. */
    fun refresh() {
        readTitles.trySend(Unit)
        readApps.trySend(Unit)
    }

    private fun show(): Home? {
        val titles = titles ?: return null
        val apps = homeApps?.associateBy { it.id } ?: return null
        val state = store.state
        return Home(continueWatching(titles, state.hidden), state.homeRow.orEmpty().mapNotNull(apps::get)).also {
            home = it
            pictures.keep(it.titles.mapNotNull { title -> title.wide } + it.apps.map { app -> app.icon })
        }
    }

    /** One read at a time. Requests during a read give one more read. */
    private fun repeated(read: suspend () -> Unit): Channel<Unit> = Channel<Unit>(Channel.CONFLATED).also { requests ->
        scope.launch { for (request in requests) read() }
    }

    private fun watchTitles(context: Context) {
        var pause: Job? = null
        val observer = object : ContentObserver(null) {
            override fun onChange(selfChange: Boolean) {
                Log.i("LilyTV", "Watch Next changed")
                // Nuvio deletes the full list and writes it again. Wait for the end, so that the row does not blink.
                pause?.cancel()
                pause = scope.launch {
                    delay(CHANGE_WAIT)
                    readTitles.send(Unit)
                }
            }
        }
        val _ = runCatching {
            context.contentResolver.registerContentObserver(TvContract.WatchNextPrograms.CONTENT_URI, true, observer)
        }
    }

    private fun watchApps(context: Context) {
        val changes = object : LauncherApps.Callback() {
            override fun onPackageAdded(app: String, user: UserHandle) = changed()
            override fun onPackageChanged(app: String, user: UserHandle) = changed()
            override fun onPackageRemoved(app: String, user: UserHandle) = changed()
            override fun onPackagesAvailable(apps: Array<String>, user: UserHandle, replacing: Boolean) = changed()
            override fun onPackagesUnavailable(apps: Array<String>, user: UserHandle, replacing: Boolean) = changed()
            private fun changed() = refresh()
        }
        context.getSystemService(LauncherApps::class.java).registerCallback(changes)
    }

    companion object {
        private const val TITLES_WAIT = 500L
        private const val CHANGE_WAIT = 300L
        private var instance: Lily? = null

        /** Call it on the main thread. */
        fun of(context: Context): Lily =
            instance ?: Lily(context.applicationContext).also { instance = it }
    }
}
