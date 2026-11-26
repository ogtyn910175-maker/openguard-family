package org.openguard.family.usage

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import android.provider.Settings
import org.openguard.domain.model.AppTimeLimit
import java.util.Calendar

/** Reads on-device daily app screen time totals using official Android UsageStatsManager. */
object UsageStatsReader {

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        @Suppress("DEPRECATION")
        val mode = appOps.checkOpNoThrow(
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

    fun readTodayTopApps(context: Context, maxCount: Int = 8): List<AppTimeLimit> {
        if (!hasUsageStatsPermission(context)) return emptyList()
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return emptyList()

        val startOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val now = System.currentTimeMillis()

        val stats = manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startOfDay, now)
            .orEmpty()
            .filter { it.totalTimeInForeground >= 60_000L }
            .sortedByDescending { it.totalTimeInForeground }
            .take(maxCount)

        val pm = context.packageManager
        return stats.map { item ->
            val label = runCatching {
                val appInfo = pm.getApplicationInfo(item.packageName, 0)
                pm.getApplicationLabel(appInfo).toString()
            }.getOrDefault(item.packageName.substringAfterLast('.'))

            AppTimeLimit(
                packageName = item.packageName,
                appLabel = label,
                dailyLimitMinutes = 60,
                usedMinutesToday = (item.totalTimeInForeground / 60_000L).toInt()
            )
        }
    }
}
