package io.github.azimamdan.lilytv

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Looper
import androidx.compose.runtime.snapshots.Snapshot
import java.util.concurrent.ConcurrentLinkedQueue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class LilyTest {
    private val context: Context = RuntimeEnvironment.getApplication()

    /** On the TV, changes from a background thread got lost in one of two starts, and no row came. */
    @Test
    fun `only the main thread changes what the screen shows`() {
        val app = ComponentName("com.example.films", "com.example.films.Start")
        shadowOf(context.packageManager).run {
            val _ = addActivityIfNotPresent(app)
            addIntentFilterForActivity(
                app,
                IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER) },
            )
        }
        val threads = ConcurrentLinkedQueue<Thread>()
        val observer = Snapshot.registerGlobalWriteObserver { val _ = threads.add(Thread.currentThread()) }
        // Not the one of the process: another test can have made it, with an Android that is gone.
        val lily = Lily(context)
        lily.refresh()
        waitUntil { lily.home?.apps?.singleOrNull()?.let { lily.pictures[it.icon].isAbsent } == true }
        observer.dispose()

        assertEquals(setOf(Looper.getMainLooper().thread), threads.toSet())
    }

    private fun waitUntil(condition: () -> Boolean) {
        repeat(500) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(10)
        }
        assertTrue("It did not come", condition())
    }
}
