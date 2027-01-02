package io.github.azimamdan.lilytv

import android.content.ComponentName
import android.content.Context
import android.content.Intent

private const val ALLOWED_FLAGS = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP

class AndroidOpener(private val context: Context, private val apps: InstalledApps) : Opener {
    override fun app(app: String): Boolean = apps.startIntent(app)?.let {
        start(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED))
    } ?: false

    override fun title(title: Title): Boolean = launchCommand(title)?.let(::start) ?: false

    /**
     * The launch command of [title], or null if it does not open a screen of the app that wrote it. Each app can
     * write to "Watch Next", so nothing of the command is trusted.
     */
    fun launchCommand(title: Title): Intent? = try {
        val intent = Intent.parseUri(title.start, Intent.URI_INTENT_SCHEME)
        intent.selector = null
        intent.clipData = null
        intent.flags = intent.flags and ALLOWED_FLAGS or Intent.FLAG_ACTIVITY_NEW_TASK
        intent.setPackage(title.app)
        val target = context.packageManager.resolveActivity(intent, 0)?.activityInfo
        if (target?.packageName == title.app && target.exported) {
            intent.setComponent(ComponentName(target.packageName, target.name))
        } else {
            null
        }
    } catch (_: Exception) {
        null
    }

    private fun start(intent: Intent): Boolean = runCatching { context.startActivity(intent) }.isSuccess
}
