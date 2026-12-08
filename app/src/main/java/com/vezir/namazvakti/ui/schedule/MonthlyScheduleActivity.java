package com.vezir.namazvakti.ui.schedule;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.HorizontalScrollView;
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
import com.vezir.namazvakti.domain.calc.ExtraTimesCalculator;
import com.vezir.namazvakti.domain.calc.PrayerSourceResolver;
import com.vezir.namazvakti.domain.model.ExtraTimes;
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
 * Istege bagli olarak ek vakit sutunlarini yatay kaydirilabilir tabloda gosterir.
 */
public class MonthlyScheduleActivity extends Activity {

    private ThemeHelper.Palette pal;
    private AppPrefs prefs;
    private LocationCoord coord;
    private PrayerRepositoryImpl repo;
    private ExtraTimesCalculator extraCalc;
    private LinearLayout tableContainer;
    private boolean showExtras = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyActivityTheme(this);
        super.onCreate(savedInstanceState);
        setTitle("Aylık İmsakiye (30 Gün)");

        pal = ThemeHelper.getPalette(this);
        prefs = new AppPrefs(this);
        extraCalc = new ExtraTimesCalculator();

        CoarseLocationProvider locProvider = new CoarseLocationProvider(this);
        double tz = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 3600000.0;
        coord = locProvider.getLastKnownCoarseLocation();
        if (coord == null) {
            coord = prefs.getSavedLocation(tz);
        } else {
            LocationCoord saved = prefs.getSavedLocation(tz);
            coord = new LocationCoord(
                    coord.getLatitude(), coord.getLongitude(), tz,
                    saved.getCityName(), saved.getDistrictName()
            );
        }

        repo = new PrayerRepositoryImpl(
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
        info.setPadding(0, 0, 0, 8);
        root.addView(info);

        CheckBox extraCb = new CheckBox(this);
        extraCb.setText("Ek vakitleri de göster (İşrak, Duha, Zeval, İsfirar, Gece, Teheccüd)");
        ThemeHelper.styleCheckBox(extraCb, pal);
        extraCb.setChecked(false);
        extraCb.setPadding(0, 0, 0, 12);
        extraCb.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                showExtras = isChecked;
                renderTable();
            }
        });
        root.addView(extraCb);

        HorizontalScrollView hScroll = new HorizontalScrollView(this);
        hScroll.setFillViewport(true);
        tableContainer = new LinearLayout(this);
        tableContainer.setOrientation(LinearLayout.VERTICAL);
        hScroll.addView(tableContainer);
        root.addView(hScroll);

        scroll.addView(root);
        setContentView(scroll);

        renderTable();
    }

    private void renderTable() {
        tableContainer.removeAllViews();

        String[] headers = showExtras
                ? new String[]{"Tarih", "Teheccüd", "İmsak", "Güneş", "İşrak", "Duha", "Zeval", "Öğle", "İkindi", "İsfirar", "Akşam", "Yatsı", "Gece Y."}
                : new String[]{"Tarih", "İmsak", "Güneş", "Öğle", "İkindi", "Akşam", "Yatsı"};
        boolean[] isExtraCol = showExtras
                ? new boolean[]{false, true, false, false, true, true, true, false, false, true, false, false, true}
                : new boolean[]{false, false, false, false, false, false, false};

        LinearLayout headerRow = createRow(pal.headerBg);
        int colWidthDp = showExtras ? 58 : 0;
        for (int i = 0; i < headers.length; i++) {
            float w = (i == 0) ? 1.35f : 1f;
            int widthPx = (i == 0 && showExtras) ? dp(82) : dp(colWidthDp);
            int color = isExtraCol[i] ? pal.textSecondary : pal.textPrimary;
            headerRow.addView(createCell(headers[i], w, widthPx,
                    i == 0 ? Gravity.START : Gravity.CENTER_HORIZONTAL, true, color));
        }
        tableContainer.addView(headerRow);

        ViewMode mode = prefs.getViewMode();
        PrimarySource primary = prefs.getPrimarySource();
        int zevalMin = prefs.getZevalOffsetMinutes();
        ExtraTimesCalculator.TeheccudMethod tMethod = prefs.getTeheccudMethod();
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

            String dateStr = (day < 10 ? "0" : "") + day + "." + (m < 10 ? "0" : "") + m
                    + " " + shortDay(cal.get(Calendar.DAY_OF_WEEK));
            int dateWidthPx = showExtras ? dp(82) : 0;
            row.addView(createCell(dateStr, 1.35f, dateWidthPx, Gravity.START, true, fg));

            if (showExtras) {
                ExtraTimes ex = extraCalc.calculate(pt, zevalMin, tMethod);
                int[] allTimes = {
                        ex.getTeheccud(), pt.getImsak(), pt.getGunes(),
                        ex.getIsrak(), ex.getDuha(), ex.getZeval(),
                        pt.getOgle(), pt.getIkindi(), ex.getIsfirar(),
                        pt.getAksam(), pt.getYatsi(), ex.getGeceYarisi()
                };
                for (int idx = 0; idx < allTimes.length; idx++) {
                    int colColor = isExtraCol[idx + 1] ? pal.textSecondary : fg;
                    row.addView(createCell(PrayerTimes.formatMinutes(allTimes[idx]), 1f, dp(colWidthDp),
                            Gravity.CENTER_HORIZONTAL, false, colColor));
                }
            } else {
                int[] times = {pt.getImsak(), pt.getGunes(), pt.getOgle(), pt.getIkindi(), pt.getAksam(), pt.getYatsi()};
                for (int t : times) {
                    row.addView(createCell(PrayerTimes.formatMinutes(t), 1f, dp(colWidthDp),
                            Gravity.CENTER_HORIZONTAL, false, fg));
                }
            }

            tableContainer.addView(row);
            cal.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    private LinearLayout createRow(int bgColor) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBackgroundColor(bgColor);
        row.setPadding(12, 14, 12, 14);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.setMargins(0, 0, 0, 4);
        row.setLayoutParams(lp);
        return row;
    }

    private TextView createCell(String text, float weight, int fixedWidthPx, int gravity, boolean bold, int color) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(12);
        tv.setGravity(gravity);
        tv.setTextColor(color);
        if (bold) {
            tv.setTypeface(null, Typeface.BOLD);
        }
        if (fixedWidthPx > 0) {
            tv.setLayoutParams(new LinearLayout.LayoutParams(fixedWidthPx, LinearLayout.LayoutParams.WRAP_CONTENT));
        } else {
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight));
        }
        return tv;
    }

    private int dp(int dpVal) {
        if (dpVal <= 0) {
            return 0;
        }
        return Math.round(dpVal * getResources().getDisplayMetrics().density);
    }

    private static String shortDay(int dow) {
        switch (dow) {
            case Calendar.MONDAY: return "Pzt";
            case Calendar.TUESDAY: return "Sal";
            case Calendar.WEDNESDAY: return "Çar";
            case Calendar.THURSDAY: return "Per";
            case Calendar.FRIDAY: return "Cum";
            case Calendar.SATURDAY: return "Cmt";
            case Calendar.SUNDAY: return "Paz";
            default: return "";
        }
    }
}
