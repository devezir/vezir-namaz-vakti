package com.vezir.namazvakti.platform.compat;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import com.vezir.namazvakti.ui.main.MainActivity;

/**
 * Farkli Android surumlerinde tam zamanli alarm yonetimi.
 */
public class AlarmCompat {

    public static boolean canScheduleExactAlarms(Context context) {
        if (Build.VERSION.SDK_INT >= 31) {
            AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
            return am != null && am.canScheduleExactAlarms();
        }
        return true;
    }

    public static void openExactAlarmSettings(Context context) {
        if (Build.VERSION.SDK_INT >= 31) {
            Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
            intent.setData(Uri.parse("package:" + context.getPackageName()));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try {
                context.startActivity(intent);
            } catch (Exception ignored) {
            }
        }
    }

    public static void scheduleAlarmClock(Context context, long triggerAtMillis, PendingIntent operation) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= 21) {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation);
                return;
            }
            Intent showIntent = new Intent(context, MainActivity.class);
            int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) {
                piFlags |= PendingIntent.FLAG_IMMUTABLE;
            }
            PendingIntent showPi = PendingIntent.getActivity(context, 0, showIntent, piFlags);
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(triggerAtMillis, showPi), operation);
        } else {
            scheduleExact(context, triggerAtMillis, operation);
        }
    }

    public static void scheduleExact(Context context, long triggerAtMillis, PendingIntent operation) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
            // Tam zamanli alarm izni yoksa en yakin guvenli alarmi kur
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation);
            return;
        }
        if (Build.VERSION.SDK_INT >= 23) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation);
        } else if (Build.VERSION.SDK_INT >= 19) {
            am.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation);
        } else {
            am.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, operation);
        }
    }
}
