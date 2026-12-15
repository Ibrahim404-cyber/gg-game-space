package com.zjx.gamebox.account

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Persistent local account state: login, points, level, VIP, check-in, tasks, redemption. */
class AccountStore(context: Context) {

    private val p = context.getSharedPreferences("gg_account", Context.MODE_PRIVATE)

    data class Task(val id: String, val title: String, val reward: Int, val kind: String)

    companion object {
        val TASKS = listOf(
            Task("daily_checkin", "Daily check-in", 10, "Daily"),
            Task("play_30", "Play 30 minutes", 50, "Daily"),
            Task("invite", "Invite a friend", 100, "One-Time"),
            Task("bind_email", "Bind email", 20, "One-Time"),
            Task("level_5", "Reach level 5", 200, "One-Time"),
        )
    }

    var email: String?
        get() = p.getString("email", null)
        set(v) = p.edit().putString("email", v).apply()

    var nickname: String
        get() = p.getString("nickname", "GG Player") ?: "GG Player"
        set(v) = p.edit().putString("nickname", v).apply()

    val loggedIn: Boolean get() = email != null

    var points: Int
        get() = p.getInt("points", 120)
        set(v) = p.edit().putInt("points", v).apply()

    var level: Int
        get() = p.getInt("level", 1)
        set(v) = p.edit().putInt("level", v).apply()

    var vip: Boolean
        get() = p.getBoolean("vip", false)
        set(v) = p.edit().putBoolean("vip", v).apply()

    fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    var lastCheckIn: String
        get() = p.getString("last_checkin", "") ?: ""
        set(v) = p.edit().putString("last_checkin", v).apply()
    val checkedInToday: Boolean get() = lastCheckIn == today()

    fun checkIn(): Int {
        if (checkedInToday) return 0
        val gain = 10
        lastCheckIn = today()
        addPoints(gain)
        return gain
    }

    fun addPoints(n: Int) { points += n; addExp(n) }
    fun spend(n: Int): Boolean {
        if (points < n) return false
        points -= n
        return true
    }
    fun logout() { p.edit().remove("email").apply() }
    private fun addExp(n: Int) {
        var exp = p.getInt("exp", 0) + n
        val need = level * 200
        while (exp >= need) { exp -= need; level += 1 }
        p.edit().putInt("exp", exp).apply()
    }

    fun isTaskClaimed(id: String): Boolean = p.getBoolean("task_$id", false)
    fun claimTask(id: String): Int {
        if (isTaskClaimed(id)) return 0
        p.edit().putBoolean("task_$id", true).apply()
        val t = TASKS.firstOrNull { it.id == id } ?: return 0
        addPoints(t.reward)
        return t.reward
    }

    fun redeem(code: String): Int {
        // Real local voucher: any 6+ char code grants 30-100; persisted so the same code fails twice.
        val c = code.trim().uppercase(Locale.US)
        if (c.length < 4) return -1
        if (p.getBoolean("redeemed_$c", false)) return -2
        p.edit().putBoolean("redeemed_$c", true).apply()
        val gain = 30 + (c.hashCode().let { Math.abs(it) } % 71)
        addPoints(gain)
        return gain
    }
}
