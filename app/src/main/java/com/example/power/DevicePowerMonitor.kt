package com.example.power

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DevicePowerState(
    val onExternalPower: Boolean = true,
    val batteryPct: Int = 100,
    val powerSourceLabel: String = "AC / Grid Power",
    val temperatureC: Float = 28f,
    val lastChangeTimestampMs: Long = System.currentTimeMillis(),
    val recentDisconnectDetected: Boolean = false,
)

class DevicePowerMonitor(private val context: Context) {
    private val _state = MutableStateFlow(DevicePowerState())
    val state: StateFlow<DevicePowerState> = _state.asStateFlow()

    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_POWER_DISCONNECTED -> {
                    _state.value = readCurrentState(disconnectedFlag = true)
                }
                Intent.ACTION_POWER_CONNECTED, Intent.ACTION_BATTERY_CHANGED -> {
                    val wasDisconnected = _state.value.recentDisconnectDetected
                    _state.value = readFromIntent(
                        statusIntent = intent,
                        disconnectedFlag = wasDisconnected && !isPlugged(intent),
                    )
                }
            }
        }
    }

    fun start() {
        if (registered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        val sticky = context.applicationContext.registerReceiver(receiver, filter)
        registered = true
        if (sticky != null) {
            _state.value = readFromIntent(sticky, disconnectedFlag = false)
        }
    }

    fun stop() {
        if (!registered) return
        try {
            context.applicationContext.unregisterReceiver(receiver)
        } catch (_: IllegalArgumentException) {
            // Receiver already removed
        }
        registered = false
    }

    fun refresh() {
        _state.value = readCurrentState(disconnectedFlag = _state.value.recentDisconnectDetected)
    }

    fun clearDisconnectFlag() {
        _state.value = _state.value.copy(recentDisconnectDetected = false)
    }

    private fun isPlugged(intent: Intent?): Boolean {
        val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1) ?: -1
        return plugged == BatteryManager.BATTERY_PLUGGED_AC ||
            plugged == BatteryManager.BATTERY_PLUGGED_USB ||
            plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS
    }

    private fun readCurrentState(disconnectedFlag: Boolean = false): DevicePowerState {
        val statusIntent = context.applicationContext.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
        )
        return readFromIntent(statusIntent, disconnectedFlag)
    }

    private fun readFromIntent(
        statusIntent: Intent?,
        disconnectedFlag: Boolean = false,
    ): DevicePowerState {
        val level = statusIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = statusIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100
        val plugged = statusIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val onExternal = plugged != 0
        val sourceLabel = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC / Mains Power"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB / Solar Port"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless Charger"
            else -> "Battery Backup Only"
        }
        val tempTenths = statusIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 280) ?: 280
        return DevicePowerState(
            onExternalPower = onExternal,
            batteryPct = pct,
            powerSourceLabel = sourceLabel,
            temperatureC = tempTenths / 10f,
            lastChangeTimestampMs = System.currentTimeMillis(),
            recentDisconnectDetected = disconnectedFlag || !onExternal,
        )
    }
}
