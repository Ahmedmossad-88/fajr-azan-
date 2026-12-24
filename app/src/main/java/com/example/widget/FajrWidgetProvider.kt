package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.fajr.DailyDawnTimes
import com.example.fajr.FajrCalcMethod
import com.example.fajr.FajrCalculator
import com.example.quran.DailyQuranRepository
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Lightweight, battery-friendly Android Home Screen Widget displaying:
 * - Next Prayer name & time
 * - Today's Fajr time & City
 * - Next scheduled alarm
 * - Today's Quran Verse snippet
 */
class FajrWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (widgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        private const val PREFS_NAME = "fajr_widget_cache"
        private const val KEY_CITY = "city"
        private const val KEY_NEXT_PRAYER_NAME = "next_prayer_name"
        private const val KEY_NEXT_PRAYER_TIME = "next_prayer_time"
        private const val KEY_FAJR_TIME = "fajr_time"
        private const val KEY_NEXT_ALARM = "next_alarm"

        fun updateCacheAndRefresh(
            context: Context,
            cityName: String,
            dawnTimes: DailyDawnTimes,
            nextAlarmMillis: Long?
        ) {
            val now = System.currentTimeMillis()
            val slots = listOf(
                context.getString(R.string.prayer_fajr) to Triple(dawnTimes.fajrHour, dawnTimes.fajrMinute, dawnTimes.fajrTimeMillis),
                context.getString(R.string.prayer_dhuhr) to Triple(dawnTimes.dhuhrHour, dawnTimes.dhuhrMinute, dawnTimes.dhuhrTimeMillis),
                context.getString(R.string.prayer_asr) to Triple(dawnTimes.asrHour, dawnTimes.asrMinute, dawnTimes.asrTimeMillis),
                context.getString(R.string.prayer_maghrib) to Triple(dawnTimes.maghribHour, dawnTimes.maghribMinute, dawnTimes.maghribTimeMillis),
                context.getString(R.string.prayer_isha) to Triple(dawnTimes.ishaHour, dawnTimes.ishaMinute, dawnTimes.ishaTimeMillis)
            )
            val nextSlot = slots.firstOrNull { it.second.third > now } ?: slots.first()
            val nextPrayerTime = String.format(Locale.US, "%02d:%02d", nextSlot.second.first, nextSlot.second.second)
            val fajrTime = String.format(Locale.US, "%02d:%02d", dawnTimes.fajrHour, dawnTimes.fajrMinute)
            val alarmFmt = SimpleDateFormat("hh:mm a", Locale.getDefault())
            val nextAlarmText = if (nextAlarmMillis != null) {
                "${context.getString(R.string.next_alarm_label)}: ${alarmFmt.format(Date(nextAlarmMillis))}"
            } else {
                context.getString(R.string.no_active_alarm)
            }

            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CITY, cityName)
                .putString(KEY_NEXT_PRAYER_NAME, nextSlot.first)
                .putString(KEY_NEXT_PRAYER_TIME, nextPrayerTime)
                .putString(KEY_FAJR_TIME, fajrTime)
                .putString(KEY_NEXT_ALARM, nextAlarmText)
                .apply()

            refreshAllWidgets(context.applicationContext)
        }

        fun refreshAllWidgets(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, FajrWidgetProvider::class.java))
                if (ids.isNotEmpty()) {
                    for (id in ids) {
                        updateWidget(context, manager, id)
                    }
                }
            } catch (_: Exception) {
                // Widget manager unavailable on headless environments
            }
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val fallbackTimes = FajrCalculator.calculateForDate(
                Calendar.getInstance(),
                30.0444,
                31.2357,
                FajrCalcMethod.EGYPT
            )
            val city = sp.getString(KEY_CITY, null) ?: "Cairo, Egypt"
            val nextPrayerName = sp.getString(KEY_NEXT_PRAYER_NAME, null)
                ?: context.getString(R.string.prayer_fajr)
            val nextPrayerTime = sp.getString(KEY_NEXT_PRAYER_TIME, null)
                ?: String.format(Locale.US, "%02d:%02d", fallbackTimes.fajrHour, fallbackTimes.fajrMinute)
            val fajrTime = sp.getString(KEY_FAJR_TIME, null)
                ?: String.format(Locale.US, "%02d:%02d", fallbackTimes.fajrHour, fallbackTimes.fajrMinute)
            val nextAlarm = sp.getString(KEY_NEXT_ALARM, null)
                ?: context.getString(R.string.no_active_alarm)

            val todayVerse = DailyQuranRepository.verseAt(DailyQuranRepository.indexForToday())
            val verseSnippet = "﴿ ${todayVerse.arabicText} ﴾"

            val views = RemoteViews(context.packageName, R.layout.widget_fajr_prayer)
            views.setTextViewText(R.id.widget_city, city)
            views.setTextViewText(
                R.id.widget_next_prayer_label,
                "${context.getString(R.string.next_prayer_label)} • $nextPrayerName"
            )
            views.setTextViewText(R.id.widget_next_prayer_time, nextPrayerTime)
            views.setTextViewText(
                R.id.widget_fajr_pill,
                "${context.getString(R.string.prayer_fajr)} $fajrTime"
            )
            views.setTextViewText(R.id.widget_next_alarm, nextAlarm)
            views.setTextViewText(R.id.widget_daily_verse, verseSnippet)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
