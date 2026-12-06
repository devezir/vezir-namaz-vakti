package com.vezir.namazvakti.ui.schedule;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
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
import com.vezir.namazvakti.ui.common.ThemeHelper;
import com.vezir.namazvakti.ui.common.UiInsetsHelper;
import java.util.Calendar;
import java.util.TimeZone;

/**
 * Bugunden itibaren 30 gunluk namaz vakti (imsakiye) tablosu.
 */
public class MonthlyScheduleActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle("Aylık İmsakiye (30 Gün)");

        ThemeHelper.Palette pal = ThemeHelper.getPalette(this);
        AppPrefs prefs = new AppPrefs(this);
        CoarseLocationProvider locProvider = new CoarseLocationProvider(this);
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
                new PrayerDbHelper(this),
                new DiyanetHttpClient(new DiyanetJsonParser()),
                prefs
        );

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(pal.pageBg);
        UiInsetsHelper.applySystemBarInsets(scroll);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 24, 24, 24);

        String locLabel = coord.getCityName().isEmpty()
                ? "Konum"
                : coord.getCityName() + (coord.getDistrictName().isEmpty() ? "" : " / " + coord.getDistrictName());

        TextView info = new TextView(this);
        info.setText(locLabel + " — 30 Günlük Vakit Tablosu");
        info.setTextSize(15);
        info.setTypeface(null, Typeface.BOLD);
        info.setTextColor(pal.textPrimary);
        info.setPadding(0, 0, 0, 14);
        root.addView(info);

        LinearLayout headerRow = createRow(pal.headerBg);
        String[] headers = {"Tarih", "İmsak", "Güneş", "Öğle", "İkindi", "Akşam", "Yatsı"};
        float[] weights = {1.15f, 1f, 1f, 1f, 1f, 1f, 1f};
        for (int i = 0; i < headers.length; i++) {
            headerRow.addView(createCell(headers[i], weights[i], i == 0 ? Gravity.START : Gravity.CENTER_HORIZONTAL,
                    true, pal.textPrimary, 12));
        }
        root.addView(headerRow);

        ViewMode mode = prefs.getViewMode();
        PrimarySource primary = prefs.getPrimarySource();
        Calendar cal = Calendar.getInstance();

        for (int d = 0; d < 30; d++) {
            int y = cal.get(Calendar.YEAR);
            int m = cal.get(Calendar.MONTH) + 1;
            int day = cal.get(Calendar.DAY_OF_MONTH);

            PrayerComparison cmp = repo.getPrayerTimes(y, m, day, coord, prefs.getSelectedDistrictId());
            PrayerTimes pt = PrayerSourceResolver.resolveActiveTimes(cmp, mode, primary);

            int bg = (d == 0) ? pal.nextRowBg : (d % 2 == 0 ? pal.cardBg : pal.cardAltBg);
            int fg = (d == 0) ? pal.textAccent : pal.textPrimary;
            LinearLayout row = createRow(bg);

            String dateStr = (day < 10 ? "0" : "") + day + "." + (m < 10 ? "0" : "") + m;
            row.addView(createCell(dateStr, weights[0], Gravity.START, true, fg, 12));
            row.addView(createCell(PrayerTimes.formatMinutes(pt.getImsak()), weights[1], Gravity.CENTER_HORIZONTAL, false, fg, 12));
            row.addView(createCell(PrayerTimes.formatMinutes(pt.getGunes()), weights[2], Gravity.CENTER_HORIZONTAL, false, fg, 12));
            row.addView(createCell(PrayerTimes.formatMinutes(pt.getOgle()), weights[3], Gravity.CENTER_HORIZONTAL, false, fg, 12));
            row.addView(createCell(PrayerTimes.formatMinutes(pt.getIkindi()), weights[4], Gravity.CENTER_HORIZONTAL, false, fg, 12));
            row.addView(createCell(PrayerTimes.formatMinutes(pt.getAksam()), weights[5], Gravity.CENTER_HORIZONTAL, false, fg, 12));
            row.addView(createCell(PrayerTimes.formatMinutes(pt.getYatsi()), weights[6], Gravity.CENTER_HORIZONTAL, false, fg, 12));
            root.addView(row);

            cal.add(Calendar.DAY_OF_MONTH, 1);
        }

        scroll.addView(root);
        setContentView(scroll);
    }

    private LinearLayout createRow(int bgColor) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBackgroundColor(bgColor);
        row.setPadding(14, 14, 14, 14);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.setMargins(0, 0, 0, 4);
        row.setLayoutParams(lp);
        return row;
    }

    private TextView createCell(String text, float weight, int gravity, boolean bold, int color, int sp) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(sp);
        tv.setGravity(gravity);
        tv.setTextColor(color);
        if (bold) {
            tv.setTypeface(null, Typeface.BOLD);
        }
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight));
        return tv;
    }
}
