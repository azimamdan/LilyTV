package io.github.azimamdan.lilytv

import android.content.pm.PackageManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

class FailedStartsTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun starts(install: String = "first") = FailedStarts(folder.root.resolve("starts"), install)

    @Test
    fun `after three failed starts the home screen does not open`() {
        assertEquals(listOf(true, true, true, false, false), List(5) { starts().begin() })
    }

    @Test
    fun `a good start removes the failed starts before it`() {
        repeat(2) { assertTrue(starts().begin()) }
        starts().clear()
        assertEquals(listOf(true, true, true, false), List(4) { starts().begin() })
    }

    @Test
    fun `try again permits one more start`() {
        repeat(3) { assertTrue(starts().begin()) }
        starts().allowOneMore()
        assertEquals(listOf(true, false), List(2) { starts().begin() })
    }

    @Test
    fun `a new install removes the failed starts`() {
        repeat(3) { assertTrue(starts().begin()) }
        assertEquals(listOf(true, true, true, false), List(4) { starts("second").begin() })
    }

    @Test
    fun `a damaged file does not stop the start`() {
        folder.root.resolve("starts").writeText("what")
        assertTrue(starts().begin())
    }
}

@RunWith(RobolectricTestRunner::class)
class EntryPointTest {
    private val application = RuntimeEnvironment.getApplication()
    private val loader = javaClass.classLoader!!

    /** What Android does for a new process. */
    private fun newProcess() = EntryPoint().apply {
        EntryPoint::class.java.getDeclaredField("application").apply { isAccessible = true }.set(this, application)
    }

    private fun EntryPoint.open(name: String) = instantiateActivity(loader, "io.github.azimamdan.lilytv.$name", null)

    @Before
    fun clear() = FailedStarts(application).clear()

    @Test
    fun `the safe screen opens in place of the home screen after three processes that failed`() {
        repeat(3) { assertTrue(newProcess().open("HomeActivity") is HomeActivity) }
        assertTrue(newProcess().open("HomeActivity") is OpenSafeScreen)
        assertTrue(newProcess().open("SafeActivity") is SafeActivity)
    }

    /** The app ID is not the package of the code, so Android cannot complete a short name. */
    @Test
    fun `android finds the entry point`() {
        assertEquals(EntryPoint::class.java.name, application.applicationInfo.appComponentFactory)
    }

    @Test
    fun `no library code runs before the entry point`() {
        val info = application.packageManager.getPackageInfo(application.packageName, PackageManager.GET_PROVIDERS)
        assertEquals(emptyList<String>(), info.providers.orEmpty().map { it.name })
    }

    @Test
    fun `a screen that opens again in the same process is not a new start`() {
        val process = newProcess()
        repeat(5) { assertTrue(process.open("HomeActivity") is HomeActivity) }
    }

    @Test
    fun `try again operates while the process of the home screen still runs`() {
        repeat(3) { assertTrue(newProcess().open("HomeActivity") is HomeActivity) }
        val process = newProcess()
        assertTrue(process.open("HomeActivity") is OpenSafeScreen)
        FailedStarts(application).allowOneMore()
        assertTrue(process.open("HomeActivity") is HomeActivity)
    }

    @Test
    fun `another app that takes the screen ends a start well`() {
        repeat(3) { assertTrue(FailedStarts(application).begin()) }
        Robolectric.buildActivity(HomeActivity::class.java).setup().pause().stop()
        assertTrue(FailedStarts(application).begin())
    }

    @Test
    fun `the redirect starts the safe screen and closes itself`() {
        val redirect = Robolectric.buildActivity(OpenSafeScreen::class.java).create().get()
        assertEquals(SafeActivity::class.java.name, shadowOf(redirect).nextStartedActivity.component?.className)
        assertTrue(redirect.isFinishing)
    }
}
