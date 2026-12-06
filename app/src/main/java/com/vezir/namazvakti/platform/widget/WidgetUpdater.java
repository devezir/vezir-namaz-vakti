package com.vezir.namazvakti.platform.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.SystemClock;
import android.view.View;
import android.widget.RemoteViews;
import com.vezir.namazvakti.R;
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
import com.vezir.namazvakti.domain.model.PrimarySource;
import com.vezir.namazvakti.domain.model.ViewMode;
import com.vezir.namazvakti.ui.main.MainActivity;
import java.util.Calendar;
import java.util.TimeZone;

/**
 * 4x1 serit ve 4x2 gunluk kart ana ekran araclarini (widget) ortak mantikla gunceller.
 */
public final class WidgetUpdater {

    private static final PrayerTimes.PrayerType[] ORDER = {
            PrayerTimes.PrayerType.IMSAK,
            PrayerTimes.PrayerType.GUNES,
            PrayerTimes.PrayerType.OGLE,
            PrayerTimes.PrayerType.IKINDI,
            PrayerTimes.PrayerType.AKSAM,
            PrayerTimes.PrayerType.YATSI
    };
    private static final String[] NAMES = {"İmsak", "Güneş", "Öğle", "İkindi", "Akşam", "Yatsı"};

    private static final int[] LABEL_IDS = {
            R.id.lbl_imsak, R.id.lbl_gunes, R.id.lbl_ogle,
            R.id.lbl_ikindi, R.id.lbl_aksam, R.id.lbl_yatsi
    };
    private static final int[] VALUE_IDS = {
            R.id.val_imsak, R.id.val_gunes, R.id.val_ogle,
            R.id.val_ikindi, R.id.val_aksam, R.id.val_yatsi
    };

    private WidgetUpdater() {
    }

    public static void updateAllWidgets(Context context) {
        Context app = context.getApplicationContext();
        AppWidgetManager mgr = AppWidgetManager.getInstance(app);
        if (mgr == null) {
            return;
        }
        int[] stripIds = mgr.getAppWidgetIds(new ComponentName(app, PrayerStripWidgetProvider.class));
        if (stripIds != null && stripIds.length > 0) {
            updateWidgets(app, mgr, stripIds, R.layout.widget_prayer_strip, false);
        }
        int[] cardIds = mgr.getAppWidgetIds(new ComponentName(app, PrayerCardWidgetProvider.class));
        if (cardIds != null && cardIds.length > 0) {
            updateWidgets(app, mgr, cardIds, R.layout.widget_prayer_card, true);
        }
    }

    public static void updateWidgets(Context context, AppWidgetManager mgr,
                                     int[] appWidgetIds, int layoutResId, boolean hasSubtitle) {
        AppPrefs prefs = new AppPrefs(context);
        CoarseLocationProvider locProvider = new CoarseLocationProvider(context);
        double tz = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 3600000.0;
        LocationCoord coord = null;
        if (prefs.isAutoLocation()) {
            coord = locProvider.getLastKnownCoarseLocation();
        }
        if (coord == null) {
            coord = prefs.getSavedLocation(tz);
        } else {
            LocationCoord saved = prefs.getSavedLocation(tz);
            coord = new LocationCoord(
                    coord.getLatitude(), coord.getLongitude(), tz,
                    saved.getCityName(), saved.getDistrictName()
            );
        }

        PrayerRepositoryImpl repo = new PrayerRepositoryImpl(
                new AstronomicalCalculator(),
                new PrayerDbHelper(context),
                new DiyanetHttpClient(new DiyanetJsonParser()),
                prefs
        );

        Calendar now = Calendar.getInstance();
        int year = now.get(Calendar.YEAR);
        int month = now.get(Calendar.MONTH) + 1;
        int day = now.get(Calendar.DAY_OF_MONTH);

        PrayerComparison cmp = repo.getPrayerTimes(year, month, day, coord, prefs.getSelectedDistrictId());
        ViewMode mode = prefs.getViewMode();
        PrimarySource primary = prefs.getPrimarySource();
        PrayerTimes active = PrayerSourceResolver.resolveActiveTimes(cmp, mode, primary);

        int nowSec = now.get(Calendar.HOUR_OF_DAY) * 3600
                + now.get(Calendar.MINUTE) * 60
                + now.get(Calendar.SECOND);

        int nextIdx = -1;
        for (int i = 0; i < ORDER.length; i++) {
            if (active.getTime(ORDER[i]) * 60 > nowSec) {
                nextIdx = i;
                break;
            }
        }

        int diffSec;
        String nextLabel;
        if (nextIdx >= 0) {
            nextLabel = (hasSubtitle ? "Sıradaki: " : "") + NAMES[nextIdx]
                    + " (" + PrayerTimes.formatMinutes(active.getTime(ORDER[nextIdx])) + ")";
            diffSec = active.getTime(ORDER[nextIdx]) * 60 - nowSec;
        } else {
            nextIdx = 0;
            nextLabel = (hasSubtitle ? "Sıradaki: " : "") + "İmsak"
                    + " (" + PrayerTimes.formatMinutes(active.getTime(ORDER[0])) + ")";
            diffSec = (24 * 3600 - nowSec) + active.getTime(ORDER[0]) * 60;
        }

        String locStr = coord.getCityName().isEmpty()
                ? "Konum"
                : coord.getCityName() + (coord.getDistrictName().isEmpty() ? "" : " / " + coord.getDistrictName());
        String dateStr = (day < 10 ? "0" : "") + day + "." + (month < 10 ? "0" : "") + month + "." + year;
        String srcStr = PrayerSourceResolver.isUsingDiyanet(cmp, mode, primary) ? "Diyanet" : "Matematik";

        AppPrefs.WidgetTheme widgetTheme = prefs.getWidgetTheme();
        int bgRes = R.drawable.widget_bg;
        int primaryColor = Color.parseColor("#111827");
        int secondaryColor = Color.parseColor("#64748B");
        int accentColor = Color.parseColor("#0F4C81");
        int locColor = Color.parseColor("#0F3D3E");
        if (widgetTheme == AppPrefs.WidgetTheme.DARK) {
            bgRes = R.drawable.widget_bg_dark;
            primaryColor = Color.parseColor("#F1F5F9");
            secondaryColor = Color.parseColor("#94A3B8");
            accentColor = Color.parseColor("#93C5FD");
            locColor = Color.parseColor("#F4D06F");
        } else if (widgetTheme == AppPrefs.WidgetTheme.TRANSPARENT) {
            bgRes = R.drawable.widget_bg_transparent;
            primaryColor = Color.WHITE;
            secondaryColor = Color.parseColor("#CBD5E1");
            accentColor = Color.parseColor("#F4D06F");
            locColor = Color.parseColor("#F4D06F");
        }

        Intent openIntent = new Intent(context, MainActivity.class);
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) {
            piFlags |= PendingIntent.FLAG_IMMUTABLE;
        }
        PendingIntent openPi = PendingIntent.getActivity(context, 0, openIntent, piFlags);

        for (int appWidgetId : appWidgetIds) {
            RemoteViews rv = new RemoteViews(context.getPackageName(), layoutResId);
            rv.setInt(R.id.widget_root, "setBackgroundResource", bgRes);
            rv.setOnClickPendingIntent(R.id.widget_root, openPi);
            rv.setTextViewText(R.id.widget_location, locStr);
            rv.setTextColor(R.id.widget_location, locColor);
            rv.setTextViewText(R.id.widget_next_label, nextLabel);
            rv.setTextColor(R.id.widget_next_label, accentColor);
            rv.setTextColor(R.id.widget_chrono, accentColor);
            rv.setTextColor(R.id.widget_countdown_fallback, accentColor);
            if (hasSubtitle) {
                rv.setTextViewText(R.id.widget_subtitle, dateStr + " • " + srcStr);
                rv.setTextColor(R.id.widget_subtitle, secondaryColor);
            }

            if (Build.VERSION.SDK_INT >= 24) {
                rv.setViewVisibility(R.id.widget_chrono, View.VISIBLE);
                rv.setViewVisibility(R.id.widget_countdown_fallback, View.GONE);
                rv.setChronometerCountDown(R.id.widget_chrono, true);
                rv.setChronometer(R.id.widget_chrono,
                        SystemClock.elapsedRealtime() + diffSec * 1000L, null, true);
            } else {
                rv.setViewVisibility(R.id.widget_chrono, View.GONE);
                rv.setViewVisibility(R.id.widget_countdown_fallback, View.VISIBLE);
                int h = diffSec / 3600;
                int m = (diffSec % 3600) / 60;
                rv.setTextViewText(R.id.widget_countdown_fallback, h + "s " + m + "dk");
            }

            for (int i = 0; i < ORDER.length; i++) {
                rv.setTextViewText(VALUE_IDS[i], PrayerTimes.formatMinutes(active.getTime(ORDER[i])));
                boolean isNext = (i == nextIdx);
                rv.setTextColor(LABEL_IDS[i], isNext ? accentColor : secondaryColor);
                rv.setTextColor(VALUE_IDS[i], isNext ? accentColor : primaryColor);
            }

            mgr.updateAppWidget(appWidgetId, rv);
        }
    }
}
