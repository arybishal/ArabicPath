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
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(context, "daily")
            else @Suppress("DEPRECATION") Notification.Builder(context)
        val notif = builder
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Arabic Path · 5 minutes")
            .setContentText("Namaste Bishal — one letter, one word, one conversation line today.")
            .setContentIntent(open).setAutoCancel(true).build()
        try { nm.notify(501, notif) } catch (e: Exception) {}
        // Reschedule tomorrow 19:00 if reminder still enabled
        try {
            val store = org.json.JSONObject(
                java.io.File(context.filesDir, "store.json").takeIf { it.exists() }?.readText() ?: "{}")
            if (store.optBoolean("reminder", false)) {
                val pi = PendingIntent.getBroadcast(context, 77,
                    Intent(context, ReminderReceiver::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                val cal = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, 19); set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0); add(java.util.Calendar.DAY_OF_YEAR, 1) }
                val am = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
                am.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            }
        } catch (e: Exception) {}
    }
}
