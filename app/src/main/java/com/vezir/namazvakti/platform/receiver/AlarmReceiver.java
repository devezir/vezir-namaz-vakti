package com.vezir.namazvakti.platform.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import com.vezir.namazvakti.platform.compat.NotificationCompat;

/**
 * Namaz vakti geldiginde tetiklenen alarm alicisi.
 */
public class AlarmReceiver extends BroadcastReceiver {

    public static final String EXTRA_PRAYER_NAME = "prayer_name";
    public static final String EXTRA_PRAYER_TIME = "prayer_time";
    public static final String EXTRA_NOTIFICATION_ID = "notification_id";

    @Override
    public void onReceive(Context context, Intent intent) {
        String name = intent.getStringExtra(EXTRA_PRAYER_NAME);
        String time = intent.getStringExtra(EXTRA_PRAYER_TIME);
        int id = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 1001);

        if (name == null) {
            name = "Namaz Vakti";
        }
        String msg = (time != null && !time.isEmpty())
                ? name + " vakti girdi (" + time + ")"
                : name + " vakti girdi.";

        NotificationCompat.showPrayerNotification(context, "Vezir Namaz Vakti", msg, id);
        BootCompletedReceiver.scheduleNextPrayerAlarm(context);
    }
}
