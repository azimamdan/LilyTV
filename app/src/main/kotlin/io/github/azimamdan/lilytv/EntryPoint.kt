package io.github.azimamdan.lilytv

import android.app.Activity
import android.app.AppComponentFactory
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import java.io.File

/**
 * Android asks this class for each screen, before the code of the screen loads. A fault here stops the home screen
 * and the safe screen, so it does only one thing: it counts the start, or it opens the safe screen.
 */
class EntryPoint : AppComponentFactory() {
    private lateinit var application: Application
    private var counted = false

    override fun instantiateApplication(loader: ClassLoader, name: String): Application =
        super.instantiateApplication(loader, name).also { application = it }

    override fun instantiateActivity(loader: ClassLoader, name: String, intent: Intent?): Activity {
        if (name == HOME_SCREEN && !counted) {
            counted = FailedStarts(application).begin()
            if (!counted) return OpenSafeScreen()
        }
        return super.instantiateActivity(loader, name, intent)
    }

    private companion object {
        // A string, so that the class of the home screen does not load here.
        const val HOME_SCREEN = "io.github.azimamdan.lilytv.HomeActivity"
    }
}

/** Takes the place of the home screen, because the safe screen must run in its own process. */
class OpenSafeScreen : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(Intent(this, SafeActivity::class.java))
        finish()
    }
}

/** The number of starts in a row that did not end well. [installed] is different after each install. */
class FailedStarts(private val file: File, private val installed: String) {
    constructor(context: Context) : this(File(context.filesDir, "starts"), context.packageCodePath)

    /** Counts a start. After three failed starts it counts nothing and returns false. */
    fun begin(): Boolean {
        val count = read()
        if (count >= LIMIT) return false
        write(count + 1)
        return true
    }

    fun clear() = write(0)

    fun allowOneMore() = write(LIMIT - 1)

    private fun read(): Int = try {
        val (count, source) = file.readText().split('\n')
        if (source == installed) count.toInt() else 0
    } catch (_: Exception) {
        0
    }

    private fun write(count: Int) {
        // With a full storage the home screen must still open.
        val _ = runCatching { file.writeText("$count\n$installed") }
    }

    private companion object {
        const val LIMIT = 3
    }
}
