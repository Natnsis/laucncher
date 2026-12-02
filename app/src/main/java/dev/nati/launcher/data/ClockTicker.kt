package dev.nati.launcher.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/** Minute ticks from ACTION_TIME_TICK (no per-second loop), plus manual time / zone changes. */
class ClockTicker(context: Context, @Suppress("unused") scope: CoroutineScope) {
    private val _now = MutableStateFlow(current())
    val now: StateFlow<LocalDateTime> = _now.asStateFlow()

    init {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) = refresh()
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    /** Called on resume too: TIME_TICK is not delivered while the device sleeps. */
    fun refresh() { _now.value = current() }

    private fun current() = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)
}
