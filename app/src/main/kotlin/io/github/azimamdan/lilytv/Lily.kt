package io.github.azimamdan.lilytv

import android.content.Context
import android.content.pm.LauncherApps
import android.database.ContentObserver
import android.media.tv.TvContract
import android.os.UserHandle
import android.util.Log
import androidx.compose.runtime.derivedStateOf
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

/** What the rows of the home screen show. */
data class Home(val titles: List<Title>, val apps: List<App>)

/** All parts of LilyTV without a screen. There is one for the process. */
class Lily private constructor(context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val saves = Dispatchers.IO.limitedParallelism(1)
    private val apps = InstalledApps(context)
    private val watchNext = WatchNext(context, apps)
    private val store = StateStore(File(context.filesDir, "state"), BuildConfig.VERSION_CODE) { save ->
        scope.launch(saves) { save() }
    }
    private val loader = PictureLoader(context, apps)
    val pictures = Pictures(CoroutineScope(scope.coroutineContext + Dispatchers.IO.limitedParallelism(2)), loader::load)

    private var titles by mutableStateOf<List<Title>?>(null)
    private var homeApps by mutableStateOf<List<App>?>(null)
    private val commands = Commands(store, apps, AndroidOpener(context, apps)) { titles.orEmpty() }

    /** Null until the first read of the apps and the titles. */
    val home: Home? by derivedStateOf {
        val titles = titles ?: return@derivedStateOf null
        val apps = homeApps?.associateBy { it.id } ?: return@derivedStateOf null
        Home(continueWatching(titles, store.state.hidden), store.state.homeRow.orEmpty().mapNotNull(apps::get))
    }

    private val readTitles = repeated {
        val new = watchNext.read()
        titles = new ?: titles.orEmpty()
        keepPictures()
        if (new != null) home?.let { loader.deleteOthers(it.titles) }
    }
    private val readApps = repeated {
        commands.run(Command.TakeDefaultApps)
        commands.run(Command.ForgetUninstalledApps)
        homeApps = store.state.homeRow.orEmpty().mapNotNull(apps::find)
        keepPictures()
    }

    init {
        watchTitles(context)
        watchApps(context)
        scope.launch {
            // A slow "Watch Next" list must not stop the apps. Its titles come later.
            delay(TITLES_WAIT)
            if (titles == null) titles = emptyList()
        }
    }

    fun run(command: Command): Result = commands.run(command).also {
        if (command is Command.AddToHome) readApps.trySend(Unit)
        if (command is Command.HideTitle) scope.launch { keepPictures() }
    }

    /** Reads all again. The old rows stay until the new data is here. */
    fun refresh() {
        readTitles.trySend(Unit)
        readApps.trySend(Unit)
    }

    private fun keepPictures() {
        val home = home ?: return
        pictures.keep(home.titles.mapNotNull { it.wide } + home.apps.map { it.icon })
    }

    /** One read at a time. Requests during a read give one more read. */
    private fun repeated(read: () -> Unit): Channel<Unit> = Channel<Unit>(Channel.CONFLATED).also { requests ->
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
