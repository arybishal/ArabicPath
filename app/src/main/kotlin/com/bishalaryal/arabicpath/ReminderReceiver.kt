package com.bishalaryal.arabicpath

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.app.Notification

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel(
                "daily", "Daily Arabic reminder", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val open = PendingIntent.getActivity(context, 78,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val planStore = try { org.json.JSONObject(
            java.io.File(context.filesDir, "store.json").takeIf { it.exists() }?.readText() ?: "{}") }
            catch (e: Exception) { org.json.JSONObject() }
        val planMin = planStore.optInt("planMinutes", 5).let { if (it in listOf(5,10,20)) it else 5 }
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(context, "daily")
            else @Suppress("DEPRECATION") Notification.Builder(context)
        val notif = builder
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Arabic Path · $planMin minutes")
            .setContentText("Namaste Bishal — one letter, one word, one conversation line today.")
            .setContentIntent(open).setAutoCancel(true).build()
        try { nm.notify(501, notif) } catch (e: Exception) {}
        // Reschedule tomorrow at the saved plan time if reminder still enabled
        try {
            val store = org.json.JSONObject(
                java.io.File(context.filesDir, "store.json").takeIf { it.exists() }?.readText() ?: "{}")
            if (store.optBoolean("reminder", false)) {
                val pi = PendingIntent.getBroadcast(context, 77,
                    Intent(context, ReminderReceiver::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                val cal = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, store.optInt("planHour", 19).coerceIn(0,23)); set(java.util.Calendar.MINUTE, store.optInt("planMinute", 0).coerceIn(0,59))
                    set(java.util.Calendar.SECOND, 0); add(java.util.Calendar.DAY_OF_YEAR, 1) }
                val am = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
                am.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            }
        } catch (e: Exception) {}
    }
}
