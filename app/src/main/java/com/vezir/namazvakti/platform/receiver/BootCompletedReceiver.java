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
import com.vezir.namazvakti.domain.calc.PrayerSourceResolver;
import com.vezir.namazvakti.domain.model.LocationCoord;
import com.vezir.namazvakti.domain.model.PrayerComparison;
import com.vezir.namazvakti.domain.model.PrayerTimes;
import com.vezir.namazvakti.platform.compat.AlarmCompat;
import com.vezir.namazvakti.platform.widget.WidgetUpdater;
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
        LocationCoord coord = null;
        if (prefs.isAutoLocation()) {
            coord = locProvider.getLastKnownCoarseLocation();
        }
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

        PrayerTimes active = PrayerSourceResolver.resolveActiveTimes(
                cmp,
                prefs.getViewMode(),
                prefs.getPrimarySource()
        );

        PrayerTimes.PrayerType[] types = {
                PrayerTimes.PrayerType.IMSAK,
                PrayerTimes.PrayerType.GUNES,
                PrayerTimes.PrayerType.OGLE,
                PrayerTimes.PrayerType.IKINDI,
                PrayerTimes.PrayerType.AKSAM,
                PrayerTimes.PrayerType.YATSI
        };
        String[] labels = {"İmsak", "Güneş", "Öğle", "İkindi", "Akşam", "Yatsı"};

        boolean scheduled = false;
        for (int i = 0; i < types.length; i++) {
            int pMin = active.getTime(types[i]);
            if (pMin > nowMin) {
                scheduleAlarmAt(context, now, labels[i], pMin, 2000 + i);
                scheduled = true;
                break;
            }
        }
        if (!scheduled) {
            Calendar tomorrow = (Calendar) now.clone();
            tomorrow.add(Calendar.DAY_OF_MONTH, 1);
            PrayerComparison nextCmp = repo.getPrayerTimes(
                    tomorrow.get(Calendar.YEAR),
                    tomorrow.get(Calendar.MONTH) + 1,
                    tomorrow.get(Calendar.DAY_OF_MONTH),
                    coord,
                    prefs.getSelectedDistrictId()
            );
            PrayerTimes nextActive = PrayerSourceResolver.resolveActiveTimes(
                    nextCmp,
                    prefs.getViewMode(),
                    prefs.getPrimarySource()
            );
            scheduleAlarmAt(context, tomorrow, labels[0], nextActive.getTime(PrayerTimes.PrayerType.IMSAK), 2000);
        }
        WidgetUpdater.updateAllWidgets(context);
    }

    private static void scheduleAlarmAt(Context context, Calendar dayCal, String label, int pMin, int reqCode) {
        Calendar target = (Calendar) dayCal.clone();
        target.set(Calendar.HOUR_OF_DAY, pMin / 60);
        target.set(Calendar.MINUTE, pMin % 60);
        target.set(Calendar.SECOND, 0);
        target.set(Calendar.MILLISECOND, 0);

        Intent alarmIntent = new Intent(context, AlarmReceiver.class);
        alarmIntent.putExtra(AlarmReceiver.EXTRA_PRAYER_NAME, label);
        alarmIntent.putExtra(AlarmReceiver.EXTRA_PRAYER_TIME, PrayerTimes.formatMinutes(pMin));
        alarmIntent.putExtra(AlarmReceiver.EXTRA_NOTIFICATION_ID, reqCode);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent pi = PendingIntent.getBroadcast(context, reqCode, alarmIntent, flags);
        AlarmCompat.scheduleExact(context, target.getTimeInMillis(), pi);
    }
}
