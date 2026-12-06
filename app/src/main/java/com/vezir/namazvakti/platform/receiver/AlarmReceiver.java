package com.vezir.namazvakti.platform.receiver;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import com.vezir.namazvakti.domain.model.NotificationRule;
import com.vezir.namazvakti.platform.compat.NotificationCompat;
import com.vezir.namazvakti.ui.alarm.AlarmRingActivity;

/**
 * Namaz vakti bildirim / alarm kurali tetiklendiginde calisan alici.
 */
public class AlarmReceiver extends BroadcastReceiver {

    public static final String EXTRA_PRAYER_NAME = "prayer_name";
    public static final String EXTRA_PRAYER_TIME = "prayer_time";
    public static final String EXTRA_NOTIFICATION_ID = "notification_id";
    public static final String EXTRA_ALERT_TYPE = "alert_type";
    public static final String EXTRA_IS_SNOOZE = "is_snooze";

    @Override
    public void onReceive(Context context, Intent intent) {
        String name = intent.getStringExtra(EXTRA_PRAYER_NAME);
        String detail = intent.getStringExtra(EXTRA_PRAYER_TIME);
        String alertRaw = intent.getStringExtra(EXTRA_ALERT_TYPE);
        int id = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 3001);
        boolean isSnooze = intent.getBooleanExtra(EXTRA_IS_SNOOZE, false);

        if (name == null || name.isEmpty()) {
            name = "Namaz Vakti";
        }
        String msg = (detail != null && !detail.isEmpty()) ? detail : (name + " hatırlatması");

        NotificationRule.AlertType alertType = NotificationRule.AlertType.SOUND_NOTIFICATION;
        if (alertRaw != null && !alertRaw.isEmpty()) {
            try {
                alertType = NotificationRule.AlertType.valueOf(alertRaw);
            } catch (IllegalArgumentException ignored) {
            }
        }

        if (alertType == NotificationRule.AlertType.ALARM_CLOCK) {
            Intent ringIntent = new Intent(context, AlarmRingActivity.class);
            ringIntent.putExtra(AlarmRingActivity.EXTRA_TITLE, name);
            ringIntent.putExtra(AlarmRingActivity.EXTRA_MESSAGE, msg);
            ringIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

            int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) {
                piFlags |= PendingIntent.FLAG_IMMUTABLE;
            }
            PendingIntent fullScreenPi = PendingIntent.getActivity(context, id, ringIntent, piFlags);
            NotificationCompat.showPrayerNotification(context, name, msg, id, false, fullScreenPi);
            try {
                context.startActivity(ringIntent);
            } catch (Exception ignored) {
            }
        } else {
            boolean silent = (alertType == NotificationRule.AlertType.SILENT_NOTIFICATION);
            NotificationCompat.showPrayerNotification(context, "Vezir Namaz Vakti • " + name, msg, id, silent, null);
        }

        if (!isSnooze) {
            BootCompletedReceiver.scheduleNextPrayerAlarm(context);
        }
    }
}
