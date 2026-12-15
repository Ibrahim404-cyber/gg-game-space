package com.zjx.gamebox.core

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import java.io.BufferedReader
import java.io.FileReader

/** Real system telemetry (CPU / RAM / battery / network speed) read from /proc + BatteryManager. */
class DeviceInfo(private val context: Context) {

    data class Snapshot(
        val cpuPercent: Int,
        val usedRamMb: Long,
        val totalRamMb: Long,
        val batteryPercent: Int,
        val temperatureC: Float,
        val downKbps: Long,
        val upKbps: Long,
    )

    private var lastCpuTotal = 0L
    private var lastCpuIdle = 0L
    private var lastRx = 0L
    private var lastTx = 0L
    private var lastSample = 0L

    fun snapshot(): Snapshot {
        val now = System.currentTimeMillis()
        val dtMs = (now - lastSample).coerceAtLeast(1)

        // CPU
        val (total, idle) = readCpu()
        val cpu = if (lastCpuTotal > 0) {
            val dTotal = total - lastCpuTotal
            val dIdle = idle - lastCpuIdle
            if (dTotal > 0) ((dTotal - dIdle) * 100 / dTotal).toInt() else 0
        } else 0
        lastCpuTotal = total; lastCpuIdle = idle

        // RAM
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val totalRam = mi.totalMem / (1024 * 1024)
        val availRam = mi.availMem / (1024 * 1024)
        val usedRam = totalRam - availRam

        // Battery
        val bat = readBattery()

        // Network (bytes/sec -> KB/s)
        val (rx, tx) = readNet()
        val down = if (lastRx > 0) ((rx - lastRx) * 1000 / dtMs / 1024).coerceAtLeast(0L) else 0L
        val up = if (lastTx > 0) ((tx - lastTx) * 1000 / dtMs / 1024).coerceAtLeast(0L) else 0L
        lastRx = rx; lastTx = tx; lastSample = now

        return Snapshot(cpu, usedRam, totalRam, bat.first, bat.second, down, up)
    }

    private fun readCpu(): Pair<Long, Long> {
        try {
            val line = BufferedReader(FileReader("/proc/stat")).use { it.readLine() }
            val parts = line.substringAfter("cpu  ").trim().split(Regex("\\s+")).map { it.toLongOrNull() ?: 0L }
            var total = 0L
            parts.forEach { total += it }
            val idle = (parts.getOrNull(3) ?: 0L) + (parts.getOrNull(4) ?: 0L)
            return total to idle
        } catch (t: Throwable) { return 0L to 0L }
    }

    private fun readBattery(): Pair<Int, Float> {
        return try {
            val i = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            val pct = if (scale > 0) (level * 100 / scale) else -1
            val temp = (i?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
            pct to temp
        } catch (t: Throwable) { -1 to 0f }
    }

    private fun readNet(): Pair<Long, Long> {
        try {
            var rx = 0L; var tx = 0L
            BufferedReader(FileReader("/proc/net/dev")).use { r ->
                r.forEachLine { line ->
                    if (line.contains(':')) {
                        val body = line.substringAfter(':')
                        val f = body.trim().split(Regex("\\s+"))
                        if (f.size > 9) { rx += f[0].toLongOrNull() ?: 0; tx += f[8].toLongOrNull() ?: 0 }
                    }
                }
            }
            return rx to tx
        } catch (t: Throwable) { return 0L to 0L }
    }
}
