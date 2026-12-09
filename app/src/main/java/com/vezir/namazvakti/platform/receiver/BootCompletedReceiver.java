package com.vezir.namazvakti.platform.receiver;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import com.vezir.namazvakti.data.PrayerRepositoryImpl;
import com.vezir.namazvakti.data.local.AppPrefs;
import com.vezir.namazvakti.data.local.NotificationRuleStore;
import com.vezir.namazvakti.data.local.PrayerDbHelper;
import com.vezir.namazvakti.data.location.CoarseLocationProvider;
import com.vezir.namazvakti.data.location.LocationSyncHelper;
import com.vezir.namazvakti.data.remote.DiyanetHttpClient;
import com.vezir.namazvakti.data.remote.DiyanetJsonParser;
import com.vezir.namazvakti.domain.calc.AstronomicalCalculator;
import com.vezir.namazvakti.domain.calc.ExtraTimesCalculator;
import com.vezir.namazvakti.domain.calc.PrayerSourceResolver;
import com.vezir.namazvakti.domain.model.LocationCoord;
import com.vezir.namazvakti.domain.model.NotificationRule;
import com.vezir.namazvakti.domain.model.PrayerComparison;
import com.vezir.namazvakti.domain.model.PrayerTimes;
import com.vezir.namazvakti.platform.compat.AlarmCompat;
import com.vezir.namazvakti.platform.widget.WidgetUpdater;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Cihaz yeniden baslatildiginda, saat dilimi degistiginde veya kurallar guncellendiginde
 * kullanicinin tanimladigi en yakin bildirim/alarm kuralini kurar ve widget'lari yeniler.
 */
public class BootCompletedReceiver extends BroadcastReceiver {

    private static final int RULE_ALARM_REQ_CODE = 3001;

    @Override
    public void onReceive(Context context, Intent intent) {
        final Context appCtx = context.getApplicationContext();
        final PendingResult pendingResult = goAsync();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    scheduleNextPrayerAlarm(appCtx);
                } catch (Exception e) {
                    android.util.Log.e("BootCompletedReceiver", "scheduleNextPrayerAlarm failed", e);
                } finally {
                    pendingResult.finish();
                }
            }
        }).start();
    }

    public static void scheduleNextPrayerAlarm(Context context) {
        Context app = context.getApplicationContext();
        LocationSyncHelper.checkAndRefreshIfMovedAsync(app);
        WidgetUpdater.updateAllWidgets(app);

        NotificationRuleStore ruleStore = new NotificationRuleStore(app);
        List<NotificationRule> rules = ruleStore.getRules();

        boolean hasEnabled = false;
        for (NotificationRule r : rules) {
            if (r.isEnabled()) {
                hasEnabled = true;
                break;
            }
        }
        if (!hasEnabled) {
            cancelScheduledRuleAlarm(app);
            return;
        }

        AppPrefs prefs = new AppPrefs(app);
        CoarseLocationProvider locProvider = new CoarseLocationProvider(app);
        double tz = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 3600000.0;
        LocationCoord coord = locProvider.getLastKnownCoarseLocation();
        if (coord == null) {
            coord = prefs.getSavedLocation(tz);
        }

        PrayerRepositoryImpl repo = new PrayerRepositoryImpl(
                new AstronomicalCalculator(),
                new PrayerDbHelper(app),
                new DiyanetHttpClient(new DiyanetJsonParser()),
                prefs
        );
        ExtraTimesCalculator extraCalc = new ExtraTimesCalculator();

        long nowMillis = System.currentTimeMillis();
        long earliestMillis = Long.MAX_VALUE;
        List<NotificationRule> batchRules = new ArrayList<NotificationRule>();
        String earliestTimeStr = "";

        Calendar baseDay = Calendar.getInstance();
        baseDay.set(Calendar.HOUR_OF_DAY, 0);
        baseDay.set(Calendar.MINUTE, 0);
        baseDay.set(Calendar.SECOND, 0);
        baseDay.set(Calendar.MILLISECOND, 0);

        for (int dayOffset = 0; dayOffset <= 7; dayOffset++) {
            Calendar dayCal = (Calendar) baseDay.clone();
            dayCal.add(Calendar.DAY_OF_MONTH, dayOffset);

            PrayerComparison cmp = repo.getPrayerTimes(
                    dayCal.get(Calendar.YEAR),
                    dayCal.get(Calendar.MONTH) + 1,
                    dayCal.get(Calendar.DAY_OF_MONTH),
                    coord,
                    prefs.getSelectedDistrictId()
            );
            PrayerTimes active = PrayerSourceResolver.resolveActiveTimes(
                    cmp,
                    prefs.getViewMode(),
                    prefs.getPrimarySource()
            );
            int dow = dayCal.get(Calendar.DAY_OF_WEEK);

            for (NotificationRule r : rules) {
                if (!r.isEnabled() || !r.matchesDayOfWeek(dow)) {
                    continue;
                }
                int baseMin = r.resolveBaseMinute(active, extraCalc,
                        prefs.getZevalOffsetMinutes(), prefs.getTeheccudMethod());
                int triggerMin = baseMin + r.computeOffsetDelta();

                Calendar triggerCal = (Calendar) dayCal.clone();
                triggerCal.add(Calendar.MINUTE, triggerMin);
                long triggerMillis = triggerCal.getTimeInMillis();

                if (triggerMillis <= nowMillis + 1000L) {
                    continue;
                }
                if (triggerMillis < earliestMillis - 30000L) {
                    earliestMillis = triggerMillis;
                    batchRules.clear();
                    batchRules.add(r);
                    int h = triggerCal.get(Calendar.HOUR_OF_DAY);
                    int m = triggerCal.get(Calendar.MINUTE);
                    earliestTimeStr = (h < 10 ? "0" : "") + h + ":" + (m < 10 ? "0" : "") + m;
                } else if (Math.abs(triggerMillis - earliestMillis) <= 30000L) {
                    batchRules.add(r);
                }
            }
            if (!batchRules.isEmpty()) {
                break;
            }
        }

        if (!batchRules.isEmpty()) {
            NotificationRule first = batchRules.get(0);
            boolean hasAlarmClock = false;
            JSONArray batchJson = new JSONArray();
            try {
                for (NotificationRule r : batchRules) {
                    if (r.getAlertType() == NotificationRule.AlertType.ALARM_CLOCK) {
                        hasAlarmClock = true;
                    }
                    JSONObject o = new JSONObject();
                    o.put("name", r.getTarget().label);
                    o.put("detail", r.formatSummary() + " (" + earliestTimeStr + ")");
                    o.put("alertType", r.getAlertType().name());
                    o.put("id", 3000 + Math.abs(r.getId().hashCode() % 5000));
                    batchJson.put(o);
                }
            } catch (Exception ignored) {
            }

            Intent alarmIntent = new Intent(app, AlarmReceiver.class);
            alarmIntent.putExtra(AlarmReceiver.EXTRA_PRAYER_NAME, first.getTarget().label);
            alarmIntent.putExtra(AlarmReceiver.EXTRA_PRAYER_TIME,
                    first.formatSummary() + " (" + earliestTimeStr + ")");
            alarmIntent.putExtra(AlarmReceiver.EXTRA_ALERT_TYPE, first.getAlertType().name());
            alarmIntent.putExtra(AlarmReceiver.EXTRA_NOTIFICATION_ID,
                    3000 + Math.abs(first.getId().hashCode() % 5000));
            alarmIntent.putExtra(AlarmReceiver.EXTRA_BATCH_RULES, batchJson.toString());
            alarmIntent.putExtra(AlarmReceiver.EXTRA_IS_SNOOZE, false);

            PendingIntent pi = buildRulePendingIntent(app, alarmIntent);
            if (hasAlarmClock) {
                AlarmCompat.scheduleAlarmClock(app, earliestMillis, pi);
            } else {
                AlarmCompat.scheduleExact(app, earliestMillis, pi);
            }
        } else {
            cancelScheduledRuleAlarm(app);
        }
    }

    private static PendingIntent buildRulePendingIntent(Context context, Intent alarmIntent) {
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.getBroadcast(context, RULE_ALARM_REQ_CODE, alarmIntent, flags);
    }

    private static void cancelScheduledRuleAlarm(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) {
            return;
        }
        Intent intent = new Intent(context, AlarmReceiver.class);
        PendingIntent pi = buildRulePendingIntent(context, intent);
        am.cancel(pi);
    }
}
