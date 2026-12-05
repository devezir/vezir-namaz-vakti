package com.vezir.namazvakti.platform.receiver;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import com.vezir.namazvakti.data.PrayerRepositoryImpl;
import com.vezir.namazvakti.data.local.AppPrefs;
import com.vezir.namazvakti.data.local.PrayerDbHelper;
import com.vezir.namazvakti.data.location.CoarseLocationProvider;
import com.vezir.namazvakti.data.remote.DiyanetHttpClient;
import com.vezir.namazvakti.data.remote.DiyanetJsonParser;
import com.vezir.namazvakti.domain.calc.AstronomicalCalculator;
import com.vezir.namazvakti.domain.model.LocationCoord;
import com.vezir.namazvakti.domain.model.PrayerComparison;
import com.vezir.namazvakti.domain.model.PrayerTimes;
import com.vezir.namazvakti.domain.model.ViewMode;
import com.vezir.namazvakti.platform.compat.AlarmCompat;
import java.util.Calendar;
import java.util.TimeZone;

/**
 * Cihaz yeniden baslatildiginda veya saat dilimi degistiginde bir sonraki vakit alarmini kurar.
 */
public class BootCompletedReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        scheduleNextPrayerAlarm(context);
    }

    public static void scheduleNextPrayerAlarm(Context context) {
        AppPrefs prefs = new AppPrefs(context);
        CoarseLocationProvider locProvider = new CoarseLocationProvider(context);
        double tz = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 3600000.0;
        LocationCoord coord = locProvider.getLastKnownCoarseLocation();
        if (coord == null) {
            coord = prefs.getSavedLocation(tz);
        }

        PrayerRepositoryImpl repo = new PrayerRepositoryImpl(
                new AstronomicalCalculator(),
                new PrayerDbHelper(context),
                new DiyanetHttpClient(new DiyanetJsonParser()),
                prefs
        );

        Calendar now = Calendar.getInstance();
        int nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        PrayerComparison cmp = repo.getPrayerTimes(
                now.get(Calendar.YEAR),
                now.get(Calendar.MONTH) + 1,
                now.get(Calendar.DAY_OF_MONTH),
                coord,
                prefs.getSelectedDistrictId()
        );

        PrayerTimes active = (prefs.getViewMode() == ViewMode.DIYANET_ONLY && cmp.getDiyanet() != null)
                ? cmp.getDiyanet()
                : cmp.getMathematical();

        PrayerTimes.PrayerType[] types = {
                PrayerTimes.PrayerType.IMSAK,
                PrayerTimes.PrayerType.GUNES,
                PrayerTimes.PrayerType.OGLE,
                PrayerTimes.PrayerType.IKINDI,
                PrayerTimes.PrayerType.AKSAM,
                PrayerTimes.PrayerType.YATSI
        };
        String[] labels = {"Imsak", "Gunes", "Ogle", "Ikindi", "Aksam", "Yatsi"};

        for (int i = 0; i < types.length; i++) {
            int pMin = active.getTime(types[i]);
            if (pMin > nowMin) {
                Calendar target = (Calendar) now.clone();
                target.set(Calendar.HOUR_OF_DAY, pMin / 60);
                target.set(Calendar.MINUTE, pMin % 60);
                target.set(Calendar.SECOND, 0);
                target.set(Calendar.MILLISECOND, 0);

                Intent alarmIntent = new Intent(context, AlarmReceiver.class);
                alarmIntent.putExtra(AlarmReceiver.EXTRA_PRAYER_NAME, labels[i]);
                alarmIntent.putExtra(AlarmReceiver.EXTRA_PRAYER_TIME, PrayerTimes.formatMinutes(pMin));
                alarmIntent.putExtra(AlarmReceiver.EXTRA_NOTIFICATION_ID, 2000 + i);

                int flags = PendingIntent.FLAG_UPDATE_CURRENT;
                if (Build.VERSION.SDK_INT >= 23) {
                    flags |= PendingIntent.FLAG_IMMUTABLE;
                }
                PendingIntent pi = PendingIntent.getBroadcast(context, 2000 + i, alarmIntent, flags);
                AlarmCompat.scheduleExact(context, target.getTimeInMillis(), pi);
                break;
            }
        }
    }
}
