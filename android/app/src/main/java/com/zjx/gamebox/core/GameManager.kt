package com.zjx.gamebox.core

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable

/** A launchable installed app/game. */
data class InstalledGame(
    val label: String,
    val packageName: String,
    val icon: Drawable?,
    val launchIntent: Intent?,
)

/** Queries installed launcher games and launches them. */
object GameManager {

    private val categoryHints = listOf("game", "pubg", "freefire", "callofduty", "bgmi", "minecraft")

    fun loadGames(context: Context): List<InstalledGame> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val list: List<ResolveInfo> = try {
            pm.queryIntentActivities(intent, 0)
        } catch (t: Throwable) { emptyList() }
        return list
            .asSequence()
            .mapNotNull { ri ->
                val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                val label = ri.loadLabel(pm)?.toString() ?: return@mapNotNull null
                val icon = try { ri.loadIcon(pm) } catch (t: Throwable) { null }
                val launch = pm.getLaunchIntentForPackage(pkg)
                InstalledGame(label, pkg, icon, launch)
            }
            .filter { g ->
                val score = categoryHints.count { g.label.lowercase().contains(it) || g.packageName.lowercase().contains(it) }
                score > 0
            }
            .sortedByDescending { g ->
                categoryHints.indexOfFirst { h -> g.label.lowercase().contains(h) || g.packageName.lowercase().contains(h) }.let { if (it < 0) 0 else 10 - it }
            }
            .toList()
    }

    /** All launcher apps, games first then everything else. */
    fun loadAllApps(context: Context): List<InstalledGame> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val list: List<ResolveInfo> = try {
            pm.queryIntentActivities(intent, 0)
        } catch (t: Throwable) { emptyList() }
        val mapped = list.mapNotNull { ri ->
            val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
            val label = try { ri.loadLabel(pm)?.toString() } catch (t: Throwable) { pkg } ?: pkg
            val icon = try { ri.loadIcon(pm) } catch (t: Throwable) { null }
            InstalledGame(label, pkg, icon, pm.getLaunchIntentForPackage(pkg))
        }
        val games = mapped.filter { g -> categoryHints.any { g.label.lowercase().contains(it) || g.packageName.lowercase().contains(it) } }
        val rest = mapped.filter { it !in games }
        return games + rest
    }

    fun launch(context: Context, game: InstalledGame) {
        val intent = game.launchIntent ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { context.startActivity(intent) } catch (t: Throwable) { /* ignored */ }
    }
}
