package com.zjx.gamebox.core

import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Touch/gesture injection engine via root (`su`).
 * This is the keymapper core: `input tap/swipe` injected as shell (uid 0).
 */
object Injector {

    var rootAvailable: Boolean = false
        private set

    fun hasRoot(): Boolean = try {
        val p = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
        val out = BufferedReader(InputStreamReader(p.inputStream)).use { it.readLine() }
        p.waitFor()
        out != null && out.contains("uid=0")
    } catch (t: Throwable) { false }

    fun refresh() { rootAvailable = hasRoot() }
    fun isActive(): Boolean = rootAvailable

    /** Run a shell command as root (async); callback receives the captured output or an error string. */
    fun exec(cmd: String, cb: ((String?) -> Unit)? = null) {
        Thread {
            try {
                if (!rootAvailable) refresh()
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
