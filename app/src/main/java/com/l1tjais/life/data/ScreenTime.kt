package com.l1tjais.life.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.provider.Settings
import java.time.LocalDate
import java.time.ZoneId

/** What the phone says about your screen time. Read on the phone, never sent anywhere. */
data class ScreenInfo(
    val access: Boolean = false,
    val todayMinutes: Int = 0,
    /** Days in a row within your screen time goal, today included while you're still under. */
    val streak: Int = 0,
    /** Today's most used apps: name to minutes. */
    val topApps: List<Pair<String, Int>> = emptyList(),
)

object ScreenTime {
    fun hasAccess(context: Context): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= 29) {
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** Opens the Android page where you allow "Usage access" for this app. */
    fun openAccessSettings(context: Context) {
        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun read(context: Context, limitMinutes: Int): ScreenInfo {
        if (!hasAccess(context)) return ScreenInfo(access = false)
        val today = LocalDate.now()
        val todayByApp = perApp(context, today)
        val todayTotal = todayByApp.values.sum()
        var streak = if (todayTotal <= limitMinutes) 1 else 0
        if (streak == 1) {
            var day = today.minusDays(1)
            repeat(60) {
                val mins = perApp(context, day).values.sum()
                // No data at all usually means Android no longer keeps that day.
                if (mins == 0 || mins > limitMinutes) return@repeat
                streak++
                day = day.minusDays(1)
            }
        }
        val pm = context.packageManager
        val top = todayByApp.entries.sortedByDescending { it.value }.take(3).map { (pkg, mins) ->
            val label = runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault(pkg)
            label to mins
        }
        return ScreenInfo(true, todayTotal, streak, top)
    }

    /** Minutes each app was on screen during one day, counted from open and close events. */
    private fun perApp(context: Context, day: LocalDate): Map<String, Int> {
        val usm = context.getSystemService(UsageStatsManager::class.java) ?: return emptyMap()
        val zone = ZoneId.systemDefault()
        val start = day.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = minOf(day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(), System.currentTimeMillis())
        val events = usm.queryEvents(start, end)
        val openSince = HashMap<String, Long>()
        val totals = HashMap<String, Long>()
        val e = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            when (e.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> openSince[e.packageName] = e.timeStamp
                UsageEvents.Event.ACTIVITY_PAUSED -> openSince.remove(e.packageName)?.let { s ->
                    totals[e.packageName] = (totals[e.packageName] ?: 0L) + (e.timeStamp - s)
                }
            }
        }
        openSince.forEach { (pkg, s) -> totals[pkg] = (totals[pkg] ?: 0L) + (end - s) }
        val launcher = context.packageManager
            .resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)?.activityInfo?.packageName
        return totals.filterKeys { it != launcher }.mapValues { (it.value / 60_000L).toInt() }.filterValues { it > 0 }
    }
}
