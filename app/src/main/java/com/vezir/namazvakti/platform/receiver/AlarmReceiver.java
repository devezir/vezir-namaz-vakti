package com.vezir.namazvakti.platform.receiver;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import com.vezir.namazvakti.domain.model.NotificationRule;
import com.vezir.namazvakti.platform.compat.NotificationCompat;
import com.vezir.namazvakti.ui.alarm.AlarmRingActivity;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Namaz vakti bildirim / alarm kurali tetiklendiginde calisan alici.
 */
public class AlarmReceiver extends BroadcastReceiver {

    public static final String EXTRA_PRAYER_NAME = "prayer_name";
    public static final String EXTRA_PRAYER_TIME = "prayer_time";
    public static final String EXTRA_NOTIFICATION_ID = "notification_id";
    public static final String EXTRA_ALERT_TYPE = "alert_type";
    public static final String EXTRA_IS_SNOOZE = "is_snooze";
    public static final String EXTRA_BATCH_RULES = "batch_rules";

    @Override
    public void onReceive(Context context, Intent intent) {
        boolean isSnooze = intent.getBooleanExtra(EXTRA_IS_SNOOZE, false);
        String batchRaw = intent.getStringExtra(EXTRA_BATCH_RULES);

        if (batchRaw != null && !batchRaw.isEmpty()) {
            try {
                JSONArray arr = new JSONArray(batchRaw);
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.getJSONObject(i);
                    dispatchSingleAlert(
                            context,
                            o.optString("name", "Namaz Vakti"),
                            o.optString("detail", ""),
                            o.optString("alertType", "SOUND_NOTIFICATION"),
                            o.optInt("id", 3001 + i)
                    );
                }
            } catch (Exception e) {
                dispatchSingleAlert(
                        context,
                        intent.getStringExtra(EXTRA_PRAYER_NAME),
                        intent.getStringExtra(EXTRA_PRAYER_TIME),
                        intent.getStringExtra(EXTRA_ALERT_TYPE),
                        intent.getIntExtra(EXTRA_NOTIFICATION_ID, 3001)
                );
            }
        } else {
            dispatchSingleAlert(
                    context,
                    intent.getStringExtra(EXTRA_PRAYER_NAME),
                    intent.getStringExtra(EXTRA_PRAYER_TIME),
                    intent.getStringExtra(EXTRA_ALERT_TYPE),
                    intent.getIntExtra(EXTRA_NOTIFICATION_ID, 3001)
            );
        }

        if (!isSnooze) {
            final Context appCtx = context.getApplicationContext();
            final PendingResult pendingResult = goAsync();
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        BootCompletedReceiver.scheduleNextPrayerAlarm(appCtx);
                    } catch (Exception e) {
                        android.util.Log.e("AlarmReceiver", "scheduleNextPrayerAlarm failed", e);
                    } finally {
                        pendingResult.finish();
                    }
                }
            }).start();
        }
    }

    private void dispatchSingleAlert(Context context, String name, String detail,
                                     String alertRaw, int id) {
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
            ringIntent.putExtra(AlarmRingActivity.EXTRA_NOTIFICATION_ID, id);
            ringIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

            int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) {
                piFlags |= PendingIntent.FLAG_IMMUTABLE;
            }
            PendingIntent fullScreenPi = PendingIntent.getActivity(context, id, ringIntent, piFlags);
            NotificationCompat.showPrayerNotification(context, name, msg, id, false, fullScreenPi);
            if (NotificationCompat.canUseFullScreenIntent(context)) {
                try {
                    context.startActivity(ringIntent);
                } catch (Exception ignored) {
                }
            }
        } else {
            boolean silent = (alertType == NotificationRule.AlertType.SILENT_NOTIFICATION);
            NotificationCompat.showPrayerNotification(context, "Vezir Namaz Vakti • " + name, msg, id, silent, null);
        }
    }
}
