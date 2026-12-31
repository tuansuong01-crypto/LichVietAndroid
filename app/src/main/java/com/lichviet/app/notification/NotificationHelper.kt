package com.lichviet.app.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.lichviet.app.MainActivity
import com.lichviet.app.R

object NotificationHelper {
    const val CHANNEL_NORMAL = "lich_viet_events_channel"
    const val CHANNEL_ALARM = "lich_viet_important_alarm_channel"
    const val CHANNEL_LOCKSCREEN = "lich_viet_lockscreen_calendar_v2"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val normalChannel = NotificationChannel(
            CHANNEL_NORMAL,
            "Thông báo Lễ, Tết & Nhắc nhở",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Nhắc nhở sự kiện lễ, Tết và lịch cá nhân Dương/Âm"
        }

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val alarmChannel = NotificationChannel(
            CHANNEL_ALARM,
            "Báo thức nhắc nhở quan trọng",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Chuông báo thức riêng và rung mạnh cho sự kiện quan trọng"
            setSound(alarmSound, alarmAttrs)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 600, 300, 600, 300, 800)
        }

        // Delete old IMPORTANCE_LOW channel that OxygenOS/Android 14+ hides on lock screen
        runCatching { manager.deleteNotificationChannel("lich_viet_lockscreen_calendar_channel") }

        val lockScreenChannel = NotificationChannel(
            CHANNEL_LOCKSCREEN,
            "Tờ lịch ngày trên màn hình khóa",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Hiển thị tờ lịch Dương/Âm, Tiết khí và thời tiết trên màn hình khóa (không phát tiếng)"
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }

        manager.createNotificationChannel(normalChannel)
        manager.createNotificationChannel(alarmChannel)
        manager.createNotificationChannel(lockScreenChannel)
    }

    fun showNotification(
        context: Context,
        id: Int,
        title: String,
        message: String,
        isAlarm: Boolean = false
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        ensureChannels(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context, id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(
            context,
            if (isAlarm) CHANNEL_ALARM else CHANNEL_NORMAL
        )
            .setSmallIcon(R.drawable.ic_launcher_calendar)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(if (isAlarm) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_EVENT)
            .setAutoCancel(true)
            .setContentIntent(pi)

        NotificationManagerCompat.from(context).notify(id, builder.build())
    }
}
