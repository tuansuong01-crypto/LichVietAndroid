package com.lichviet.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class LockScreenCalendarReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            LockScreenCalendarHelper.ACTION_PREV_DAY -> LockScreenCalendarHelper.shiftDay(context, -1)
            LockScreenCalendarHelper.ACTION_TODAY -> LockScreenCalendarHelper.resetToToday(context)
            LockScreenCalendarHelper.ACTION_NEXT_DAY -> LockScreenCalendarHelper.shiftDay(context, 1)
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_BOOT_COMPLETED -> {
                LockScreenCalendarHelper.update(context, resetToToday = true)
            }
        }
    }
}
