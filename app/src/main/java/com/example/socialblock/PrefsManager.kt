package com.example.socialblock

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Single source of truth for:
 *  - the list of apps + daily limits the user configured
 *  - how many seconds each app has been used today
 *  - the last day usage was reset, so we can roll over at midnight
 */
object PrefsManager {

    private const val PREFS = "social_block_prefs"
    private const val KEY_LIMITS = "limits"
    private const val KEY_USAGE = "usage"          // package -> seconds used today
    private const val KEY_LAST_RESET_DAY = "last_reset_day"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    fun getLimits(ctx: Context): List<AppLimit> {
        val raw = prefs(ctx).getString(KEY_LIMITS, "[]") ?: "[]"
        val arr = JSONArray(raw)
        val list = mutableListOf<AppLimit>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                AppLimit(
                    packageName = o.getString("packageName"),
                    appName = o.getString("appName"),
                    limitMinutes = o.getInt("limitMinutes")
                )
            )
        }
        return list
    }

    fun saveLimits(ctx: Context, limits: List<AppLimit>) {
        val arr = JSONArray()
        for (l in limits) {
            val o = JSONObject()
            o.put("packageName", l.packageName)
            o.put("appName", l.appName)
            o.put("limitMinutes", l.limitMinutes)
            arr.put(o)
        }
        prefs(ctx).edit().putString(KEY_LIMITS, arr.toString()).apply()
    }

    fun addOrUpdateLimit(ctx: Context, limit: AppLimit) {
        val current = getLimits(ctx).toMutableList()
        val idx = current.indexOfFirst { it.packageName == limit.packageName }
        if (idx >= 0) current[idx] = limit else current.add(limit)
        saveLimits(ctx, current)
    }

    fun removeLimit(ctx: Context, packageName: String) {
        val current = getLimits(ctx).filterNot { it.packageName == packageName }
        saveLimits(ctx, current)
    }

    /** Rolls usage counters over to a fresh day if needed. Call before reading/writing usage. */
    private fun rolloverIfNeeded(ctx: Context) {
        val p = prefs(ctx)
        val lastDay = p.getString(KEY_LAST_RESET_DAY, null)
        val today = todayKey()
        if (lastDay != today) {
            p.edit()
                .putString(KEY_USAGE, "{}")
                .putString(KEY_LAST_RESET_DAY, today)
                .apply()
        }
    }

    fun getUsageSeconds(ctx: Context, packageName: String): Int {
        rolloverIfNeeded(ctx)
        val raw = prefs(ctx).getString(KEY_USAGE, "{}") ?: "{}"
        val o = JSONObject(raw)
        return o.optInt(packageName, 0)
    }

    fun addUsageSeconds(ctx: Context, packageName: String, seconds: Int) {
        rolloverIfNeeded(ctx)
        val p = prefs(ctx)
        val raw = p.getString(KEY_USAGE, "{}") ?: "{}"
        val o = JSONObject(raw)
        val current = o.optInt(packageName, 0)
        o.put(packageName, current + seconds)
        p.edit().putString(KEY_USAGE, o.toString()).apply()
    }

    fun isOverLimit(ctx: Context, packageName: String): Boolean {
        val limit = getLimits(ctx).find { it.packageName == packageName } ?: return false
        val usedSeconds = getUsageSeconds(ctx, packageName)
        return usedSeconds >= limit.limitMinutes * 60
    }
}
