package com.zjx.gamebox.core

import android.os.Handler
import android.os.Looper
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Touch/gesture injection engine via root (`su`), fully non-blocking.
 * Root detection runs on a background thread so the grant dialog never
 * freezes the UI (the "stuck at logo" fix).
 */
object Injector {

    @Volatile
    var rootAvailable: Boolean = false
        private set

    private val mainHandler = Handler(Looper.getMainLooper())

    fun hasRoot(): Boolean = try {
        val p = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
        val out = BufferedReader(InputStreamReader(p.inputStream)).use { it.readLine() }
        p.waitFor()
        out != null && out.contains("uid=0")
    } catch (t: Throwable) { false }

    /** Background root check; the callback is delivered on the main thread. */
    fun checkRoot(onResult: ((Boolean) -> Unit)? = null) {
        Thread {
            val r = hasRoot()
            rootAvailable = r
            onResult?.let { cb -> mainHandler.post { cb(r) } }
        }.start()
    }

    fun refresh() = checkRoot()
    fun isActive(): Boolean = rootAvailable

    /** Run a shell command as root (async); callback receives output or an error string. */
    fun exec(cmd: String, cb: ((String?) -> Unit)? = null) {
        Thread {
            try {
                if (!rootAvailable) rootAvailable = hasRoot()
                if (!rootAvailable) { cb?.invoke("root required"); return@Thread }
                val p = Runtime.getRuntime().exec(arrayOf("su", "-c", cmd))
                val out = try {
                    BufferedReader(InputStreamReader(p.inputStream)).use { it.readText() }
                } catch (t: Throwable) { "" }
                p.waitFor()
                cb?.invoke(out)
            } catch (t: Throwable) {
                cb?.invoke(t.message)
            }
        }.start()
    }

    fun tap(x: Int, y: Int, cb: ((String?) -> Unit)? = null) = exec("input tap $x $y", cb)
    fun swipe(x1: Int, y1: Int, x2: Int, y2: Int, ms: Int = 160) =
        exec("input swipe $x1 $y1 $x2 $y2 $ms")
    fun keyEvent(code: Int) = exec("input keyevent $code")
}
