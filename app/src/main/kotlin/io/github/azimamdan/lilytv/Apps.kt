package io.github.azimamdan.lilytv

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.provider.Settings
import java.text.Collator

/** An app with a start icon. [id] is its package name, and [updated] changes at each update. */
data class App(
    val id: String,
    val name: String,
    val updated: Long = 0,
    val forTv: Boolean = true,
    val system: Boolean = false,
    val launcher: Boolean = false,
    val settings: Boolean = false,
)

/** Reads the apps of the TV. */
interface Apps {
    fun all(): List<App>

    /** Null if the app is not installed, is turned off, or has no start icon. */
    fun find(app: String): App?

    /** Also true for an app that is turned off. */
    fun isInstalled(app: String): Boolean
}

const val NUVIO = "com.nuvio.tv"
private const val DEFAULT_COUNT = 6
private val startCategories = listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)

/** Nuvio, then the TV apps that a person installed, then the TV apps of the system, each from A to Z. */
fun defaultHomeRow(apps: List<App>): List<String> {
    val alphabet = Collator.getInstance()
    return apps
        .filter { it.forTv && !it.launcher && !it.settings }
        .sortedWith(
            compareBy<App> { it.id != NUVIO }
                .thenBy { it.system }
                .thenComparing({ it.name }, alphabet::compare),
        )
        .take(DEFAULT_COUNT)
        .map { it.id }
}

class InstalledApps(private val context: Context) : Apps {
    private val packages: PackageManager = context.packageManager

    override fun all(): List<App> {
        val launchers = owners(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME))
        val settings = owners(Intent(Settings.ACTION_SETTINGS))
        return startCategories.flatMap { query(it) }
            .distinctBy { it.activityInfo.packageName }
            .filter { it.activityInfo.packageName != context.packageName }
            .mapNotNull { entry ->
                read(entry)?.let { it.copy(launcher = it.id in launchers, settings = it.id in settings) }
            }
    }

    override fun find(app: String): App? = startIcon(app)?.let(::read)

    override fun isInstalled(app: String): Boolean = try {
        packages.getPackageInfo(app, PackageManager.MATCH_DISABLED_COMPONENTS)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    /** The start icon of an app, first the one for TVs. */
    fun startIcon(app: String): ResolveInfo? = startCategories.firstNotNullOfOrNull { query(it, app).firstOrNull() }

    fun startIntent(app: String): Intent? = startCategories.firstNotNullOfOrNull { category ->
        query(category, app).firstOrNull()?.activityInfo?.let {
            Intent(Intent.ACTION_MAIN).addCategory(category).setComponent(ComponentName(it.packageName, it.name))
        }
    }

    private fun read(entry: ResolveInfo): App? = try {
        val id = entry.activityInfo.packageName
        App(
            id,
            entry.loadLabel(packages).toString().oneLine(),
            packages.getPackageInfo(id, 0).lastUpdateTime,
            forTv = query(Intent.CATEGORY_LEANBACK_LAUNCHER, id).isNotEmpty(),
            system = entry.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0,
        )
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    private fun query(category: String, app: String? = null): List<ResolveInfo> =
        packages.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(category).setPackage(app), 0)

    private fun owners(intent: Intent): Set<String> =
        packages.queryIntentActivities(intent, 0).mapTo(mutableSetOf()) { it.activityInfo.packageName }
}

private val breaks = Regex("""[\s\p{Cntrl}]+""")

/** Text from other apps, for one line on the screen. */
fun String.oneLine(): String = replace(breaks, " ").trim().take(200)
