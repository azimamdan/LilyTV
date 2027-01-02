package io.github.azimamdan.lilytv

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDateTime

class HomeActivity : ComponentActivity() {
    private var now by mutableStateOf(LocalDateTime.now())
    private var is24Hour by mutableStateOf(true)

    private val clockChanges = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = readClock()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pictures = Pictures(resources)
        // Only for the early check: "--ez grey false" shows the pictures without the filter.
        val grey = intent.getBooleanExtra("grey", true)
        setContent {
            HomeScreen(now, is24Hour, sampleTitles, sampleApps, pictures, grey, onReady = ::reportFullyDrawn)
        }
    }

    override fun onStart() {
        super.onStart()
        readClock()
        registerReceiver(
            clockChanges,
            IntentFilter(Intent.ACTION_TIME_TICK).apply {
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            },
        )
    }

    override fun onStop() {
        unregisterReceiver(clockChanges)
        super.onStop()
    }

    private fun readClock() {
        now = LocalDateTime.now()
        is24Hour = DateFormat.is24HourFormat(this)
    }
}
