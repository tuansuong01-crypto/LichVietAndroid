package com.lichviet.app

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.lichviet.app.notification.DailyNotificationWorker
import com.lichviet.app.notification.NotificationHelper
import java.util.concurrent.TimeUnit

class LichVietApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        val work = PeriodicWorkRequestBuilder<DailyNotificationWorker>(12, TimeUnit.HOURS).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "lich_viet_daily_check",
            ExistingPeriodicWorkPolicy.KEEP,
            work
        )
    }
}
