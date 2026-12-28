package com.qan.app.system

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Process
import android.provider.Settings
import java.util.Calendar

data class InstalledAppInfo(
    val packageName: String,
    val label: String
)

object UsageStatsHelper {
    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun openUsageAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    /** Loads all launchable apps installed on the user's device via PackageManager. */
    fun getInstalledApps(context: Context): List<InstalledAppInfo> {
        val pm: PackageManager = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        return pm.queryIntentActivities(mainIntent, 0)
            .mapNotNull { resolveInfo ->
                val pkg = resolveInfo.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = resolveInfo.loadLabel(pm).toString().ifBlank { pkg }
                InstalledAppInfo(packageName = pkg, label = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    /**
     * Returns daily total usage minutes for any set of Starred Apps over the last [days] days.
     */
    fun getStarredAppsHeatmapMinutes(
        context: Context,
        starredPackages: Set<String>,
        days: Int = 140
    ): List<Int> {
        if (!hasUsageAccess(context) || starredPackages.isEmpty()) return List(days) { 0 }
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val cal = Calendar.getInstance()
        val end = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, -days)
        val start = cal.timeInMillis

        val dailyStats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
            .filter { it.packageName in starredPackages }

        val buckets = MutableList(days) { 0 }
        val todayMs = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
        }.timeInMillis

        for (stat in dailyStats) {
            val diffDays = ((todayMs - stat.lastTimeUsed) / 86_400_000L).toInt()
            val idx = days - 1 - diffDays
            if (idx in 0 until days) {
                buckets[idx] += (stat.totalTimeInForeground / 60_000L).toInt()
            }
        }
        return buckets
    }

    /** Returns today's foreground minutes per selected package. */
    fun getTodayAppUsageMinutes(context: Context, packages: Set<String>): Map<String, Int> {
        if (!hasUsageAccess(context) || packages.isEmpty()) return emptyMap()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return queryForegroundMinutes(usm, cal.timeInMillis, System.currentTimeMillis(), packages)
    }

    /** Returns last 24 hours' foreground minutes per selected package (useful right after midnight). */
    fun getLast24HoursAppUsageMinutes(context: Context, packages: Set<String>): Map<String, Int> {
        if (!hasUsageAccess(context) || packages.isEmpty()) return emptyMap()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val end = System.currentTimeMillis()
        val start = end - 86_400_000L
        return queryForegroundMinutes(usm, start, end, packages)
    }

    private fun queryForegroundMinutes(
        usm: UsageStatsManager,
        startMs: Long,
        endMs: Long,
        packages: Set<String>
    ): Map<String, Int> {
        val aggregated = usm.queryAndAggregateUsageStats(startMs, endMs)
        return packages.associateWith { pkg ->
            val ms = aggregated[pkg]?.totalTimeInForeground ?: 0L
            (ms / 60_000L).toInt()
        }.filterValues { it > 0 }
    }
}
