package com.vezir.namazvakti.platform.compat;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import com.vezir.namazvakti.R;
import com.vezir.namazvakti.ui.main.MainActivity;

/**
 * Android 2.2 - 17 arasi bildirim uyumluluk katmani (sifir kutuphane).
 */
public class NotificationCompat {

    public static final String CHANNEL_ID = "vezir_vakit_bildirim";
    public static final String CHANNEL_SILENT_ID = "vezir_vakit_sessiz";
    public static final String CHANNEL_ALARM_ID = "vezir_vakit_alarm_v2";
    private static final String CHANNEL_NAME = "Namaz Vakti Bildirimleri";
    private static final String CHANNEL_SILENT_NAME = "Sessiz Vakit Bildirimleri";
    private static final String CHANNEL_ALARM_NAME = "Namaz Vakti Alarmları";

    public static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager)
                    context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) {
                return;
            }
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                NotificationChannel channel = new NotificationChannel(
                        CHANNEL_ID,
                        CHANNEL_NAME,
                        NotificationManager.IMPORTANCE_HIGH
                );
                channel.setDescription("Namaz vakti girdiğinde gösterilen sesli bildirimler");
                nm.createNotificationChannel(channel);
            }
            if (nm.getNotificationChannel(CHANNEL_SILENT_ID) == null) {
                NotificationChannel silent = new NotificationChannel(
                        CHANNEL_SILENT_ID,
                        CHANNEL_SILENT_NAME,
                        NotificationManager.IMPORTANCE_LOW
                );
                silent.setSound(null, null);
                silent.enableVibration(false);
                silent.setDescription("Sessiz namaz vakti hatırlatmaları");
                nm.createNotificationChannel(silent);
            }
            if (nm.getNotificationChannel("vezir_vakit_alarm") != null) {
                nm.deleteNotificationChannel("vezir_vakit_alarm");
            }
            if (nm.getNotificationChannel(CHANNEL_ALARM_ID) == null) {
                NotificationChannel alarm = new NotificationChannel(
                        CHANNEL_ALARM_ID,
                        CHANNEL_ALARM_NAME,
                        NotificationManager.IMPORTANCE_HIGH
                );
                Uri alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
                if (alarmSound == null) {
                    alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
                }
                if (alarmSound != null) {
                    AudioAttributes attrs = new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build();
                    alarm.setSound(alarmSound, attrs);
                }
                alarm.setDescription("Tam ekran çalar saat alarmı");
                nm.createNotificationChannel(alarm);
            }
        }
    }

    public static boolean areNotificationsAllowed(Context context) {
        if (Build.VERSION.SDK_INT >= 33) {
            if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                return false;
            }
        }
        if (Build.VERSION.SDK_INT >= 24) {
            NotificationManager nm = (NotificationManager)
                    context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                return nm.areNotificationsEnabled();
            }
        }
        return true;
    }

    public static boolean isDoNotDisturbActive(Context context) {
        if (Build.VERSION.SDK_INT >= 23) {
            NotificationManager nm = (NotificationManager)
                    context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                int filter = nm.getCurrentInterruptionFilter();
                return filter != NotificationManager.INTERRUPTION_FILTER_ALL
                        && filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN;
            }
        }
        return false;
    }

    public static boolean canUseFullScreenIntent(Context context) {
        if (Build.VERSION.SDK_INT >= 34) {
            NotificationManager nm = (NotificationManager)
                    context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                return nm.canUseFullScreenIntent();
            }
        }
        return true;
    }

    public static void openNotificationSettings(Context context) {
        Intent intent = new Intent();
        if (Build.VERSION.SDK_INT >= 26) {
            intent.setAction(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            intent.putExtra(Settings.EXTRA_APP_PACKAGE, context.getPackageName());
        } else {
            intent.setAction(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(android.net.Uri.parse("package:" + context.getPackageName()));
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    public static void openFullScreenIntentSettings(Context context) {
        if (Build.VERSION.SDK_INT >= 34) {
            try {
                Intent intent = new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT);
                intent.setData(android.net.Uri.parse("package:" + context.getPackageName()));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(intent);
                return;
            } catch (Exception ignored) {
            }
        }
        openNotificationSettings(context);
    }

    public static void showPrayerNotification(Context context, String title, String message, int id) {
        showPrayerNotification(context, title, message, id, false, null);
    }

    @SuppressWarnings("deprecation")
    public static void showPrayerNotification(Context context, String title, String message,
                                              int id, boolean silent, PendingIntent fullScreenIntent) {
        if (!areNotificationsAllowed(context)) {
            return;
        }
        ensureChannel(context);

        PendingIntent contentIntent;
        if (fullScreenIntent != null) {
            contentIntent = fullScreenIntent;
        } else {
            Intent openApp = new Intent(context, MainActivity.class);
            int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) {
                piFlags |= PendingIntent.FLAG_IMMUTABLE;
            }
            contentIntent = PendingIntent.getActivity(context, 0, openApp, piFlags);
        }

        String chId = fullScreenIntent != null
                ? CHANNEL_ALARM_ID
                : (silent ? CHANNEL_SILENT_ID : CHANNEL_ID);

        Notification.Builder builder = (Build.VERSION.SDK_INT >= 26)
                ? new Notification.Builder(context, chId)
                : new Notification.Builder(context);

        builder.setSmallIcon(R.drawable.ic_stat_prayer)
                .setContentTitle(title)
                .setContentText(message)
                .setContentIntent(contentIntent)
                .setAutoCancel(true);

        if (silent && Build.VERSION.SDK_INT < 26) {
            builder.setSound(null);
            builder.setPriority(Notification.PRIORITY_LOW);
        }
        if (fullScreenIntent != null) {
            builder.setFullScreenIntent(fullScreenIntent, true);
            builder.setCategory(Notification.CATEGORY_ALARM);
            if (Build.VERSION.SDK_INT < 26) {
                builder.setPriority(Notification.PRIORITY_MAX);
            }
        }

        NotificationManager nm = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(id, builder.build());
        }
    }
}
