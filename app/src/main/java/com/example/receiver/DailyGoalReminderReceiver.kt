package com.example.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity

class DailyGoalReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val goalTitle = intent.getStringExtra("GOAL_TITLE") ?: "Goal Reminder"
        val goalId = intent.getIntExtra("GOAL_ID", 1)
        
        val quotes = listOf(
            "Protect your morning momentum. Clean off your chart!",
            "Great things are built with small, daily steps. Go do it!",
            "Don't break the magic streak chain! You have the strength today.",
            "Continuous effort is the key to unlocking your full potential.",
            "Self-discipline is self-love. Take action right now!",
            "Action beats passive planning. Check off this task from your list!"
        )
        val motivation = quotes.random()

        showNotification(
            context = context,
            notificationId = goalId,
            title = "Daily Goal: $goalTitle",
            content = motivation
        )
    }

    private fun showNotification(context: Context, notificationId: Int, title: String, content: String) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "daily_goals_channel"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Daily Goal Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Sends high-motivation reminder alerts for your daily goals"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val mainIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(notificationId, notification)
    }
}
