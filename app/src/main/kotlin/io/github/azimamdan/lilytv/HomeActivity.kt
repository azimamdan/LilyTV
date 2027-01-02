package io.github.azimamdan.lilytv

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

private const val GOOD_START = 60_000L

class HomeActivity : ComponentActivity() {
    private var now by mutableStateOf<LocalDateTime?>(null)
    private var is24Hour by mutableStateOf(true)

    private val lily by lazy { Lily.of(this) }
    private val control by lazy { HomeControl({ lily.home }, lily::run) }
    private val startIsGood = Runnable { FailedStarts(this).clear() }
    private val handler = Handler(Looper.getMainLooper())

    private val clockChanges = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = readClock()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HomeScreen(now, is24Hour, control, lily.pictures, onReady = ::reportFullyDrawn) }
    }

    override fun onStart() {
        super.onStart()
        lily.refresh()
        readClock()
        registerReceiver(
            clockChanges,
            IntentFilter(Intent.ACTION_TIME_TICK).apply {
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            },
        )
        handler.postDelayed(startIsGood, GOOD_START)
    }

    /** The Home button, or the start icon while LilyTV runs. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        control.toStart()
    }

    override fun onStop() {
        handler.removeCallbacks(startIsGood)
        unregisterReceiver(clockChanges)
        // A crash does not come here. Another app or standby took the screen normally.
        startIsGood.run()
        super.onStop()
    }

    private fun readClock() {
        now = clockOf(Instant.now(), Instant.ofEpochSecond(BuildConfig.BUILT_AT), ZoneId.systemDefault())
        is24Hour = DateFormat.is24HourFormat(this)
    }
}
