package com.vezir.namazvakti.ui.main;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import com.vezir.namazvakti.data.PrayerRepositoryImpl;
import com.vezir.namazvakti.data.local.AppPrefs;
import com.vezir.namazvakti.data.local.PrayerDbHelper;
import com.vezir.namazvakti.data.location.CoarseLocationProvider;
import com.vezir.namazvakti.data.remote.DiyanetHttpClient;
import com.vezir.namazvakti.data.remote.DiyanetJsonParser;
import com.vezir.namazvakti.domain.calc.AstronomicalCalculator;
import com.vezir.namazvakti.domain.calc.ExtraTimesCalculator;
import com.vezir.namazvakti.domain.model.ExtraTimes;
import com.vezir.namazvakti.domain.model.LocationCoord;
import com.vezir.namazvakti.domain.model.PrayerComparison;
import com.vezir.namazvakti.domain.model.PrayerTimes;
import com.vezir.namazvakti.domain.model.ViewMode;
import com.vezir.namazvakti.platform.receiver.BootCompletedReceiver;
import com.vezir.namazvakti.ui.health.HealthActivity;
import com.vezir.namazvakti.ui.settings.SettingsActivity;
import java.util.Calendar;
import java.util.TimeZone;

/**
 * Ana ekran: Namaz vakitleri, 3'lu gorunum modu, ek vakitler ve Diyanet senkronizasyonu.
 */
public class MainActivity extends Activity {

    private static final int REQ_COARSE_LOC = 101;

    private AppPrefs prefs;
    private CoarseLocationProvider locationProvider;
    private PrayerRepositoryImpl repository;
    private ExtraTimesCalculator extraCalculator;

    private TextView headerText;
    private LinearLayout timesContainer;
    private LinearLayout extraContainer;
    private Button syncButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = new AppPrefs(this);
        locationProvider = new CoarseLocationProvider(this);
        repository = new PrayerRepositoryImpl(
                new AstronomicalCalculator(),
                new PrayerDbHelper(this),
                new DiyanetHttpClient(new DiyanetJsonParser()),
                prefs
        );
        extraCalculator = new ExtraTimesCalculator();

        buildLayout();
        requestCoarseLocationIfNeeded();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshTimes();
        BootCompletedReceiver.scheduleNextPrayerAlarm(this);
    }

    private void buildLayout() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.parseColor("#F5F6F8"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 32);

        headerText = new TextView(this);
        headerText.setTextSize(18);
        headerText.setTypeface(null, Typeface.BOLD);
        headerText.setTextColor(Color.parseColor("#1B263B"));
        headerText.setPadding(0, 0, 0, 24);
        root.addView(headerText);

        timesContainer = new LinearLayout(this);
        timesContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(timesContainer);

        extraContainer = new LinearLayout(this);
        extraContainer.setOrientation(LinearLayout.VERTICAL);
        extraContainer.setPadding(0, 24, 0, 0);
        root.addView(extraContainer);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.VERTICAL);
        actions.setPadding(0, 32, 0, 0);

        syncButton = new Button(this);
        syncButton.setText("Diyanet Vakitlerini Cek / Guncelle");
        syncButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                syncDiyanet();
            }
        });
        actions.addView(syncButton);

        Button settingsBtn = new Button(this);
        settingsBtn.setText("Ayarlar (Gorunum Modu, Ek Vakitler, Ilce)");
        settingsBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
        actions.addView(settingsBtn);

        Button healthBtn = new Button(this);
        healthBtn.setText("Uygulama Sagligi (Pil & Bildirim Ayarlari)");
        healthBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, HealthActivity.class));
            }
        });
        actions.addView(healthBtn);

        root.addView(actions);
        scroll.addView(root);
        setContentView(scroll);
    }

    private void requestCoarseLocationIfNeeded() {
        if (Build.VERSION.SDK_INT >= 23 && !locationProvider.hasCoarseLocationPermission()) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_COARSE_LOC);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_COARSE_LOC) {
            refreshTimes();
        }
    }

    private LocationCoord resolveLocation() {
        double tz = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 3600000.0;
        LocationCoord coarse = locationProvider.getLastKnownCoarseLocation();
        if (coarse != null) {
            prefs.saveLocation(coarse.getLatitude(), coarse.getLongitude());
            LocationCoord saved = prefs.getSavedLocation(tz);
            return new LocationCoord(
                    coarse.getLatitude(),
                    coarse.getLongitude(),
                    tz,
                    saved.getCityName(),
                    saved.getDistrictName()
            );
        }
        return prefs.getSavedLocation(tz);
    }

    private void refreshTimes() {
        Calendar now = Calendar.getInstance();
        int year = now.get(Calendar.YEAR);
        int month = now.get(Calendar.MONTH) + 1;
        int day = now.get(Calendar.DAY_OF_MONTH);

        LocationCoord coord = resolveLocation();
        PrayerComparison cmp = repository.getPrayerTimes(
                year, month, day, coord, prefs.getSelectedDistrictId()
        );
        ViewMode mode = prefs.getViewMode();

        String dateStr = (day < 10 ? "0" : "") + day + "." + (month < 10 ? "0" : "") + month + "." + year;
        String locLabel = coord.getCityName().isEmpty()
                ? "Konum"
                : coord.getCityName() + " / " + coord.getDistrictName();
        headerText.setText(locLabel + " — " + dateStr + "\nMod: " + formatModeLabel(mode));

        timesContainer.removeAllViews();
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
            addPrayerRow(labels[i], types[i], cmp, mode);
        }

        extraContainer.removeAllViews();
        if (prefs.isShowExtraTimes()) {
            PrayerTimes base = (mode == ViewMode.DIYANET_ONLY && cmp.getDiyanet() != null)
                    ? cmp.getDiyanet()
                    : cmp.getMathematical();
            ExtraTimes extra = extraCalculator.calculate(base);

            TextView title = new TextView(this);
            title.setText("Ek Vakitler & Takvim");
            title.setTypeface(null, Typeface.BOLD);
            title.setTextSize(16);
            title.setPadding(0, 0, 0, 12);
            extraContainer.addView(title);

            addSimpleRow(extraContainer, "Hicri Tarih", extra.getHicriTarih());
            addSimpleRow(extraContainer, "Israk", PrayerTimes.formatMinutes(extra.getIsrak()));
            addSimpleRow(extraContainer, "Duha (Kusluk)", PrayerTimes.formatMinutes(extra.getDuha()));
            addSimpleRow(extraContainer, "Zeval (Ogle Kerahati)", PrayerTimes.formatMinutes(extra.getZeval()));
            addSimpleRow(extraContainer, "Isfirar-i Sems (Aksam Kerahati)", PrayerTimes.formatMinutes(extra.getIsfirar()));
            addSimpleRow(extraContainer, "Gece Yarisi", PrayerTimes.formatMinutes(extra.getGeceYarisi()));
            addSimpleRow(extraContainer, "Teheccud (Seher)", PrayerTimes.formatMinutes(extra.getTeheccud()));
            addSimpleRow(extraContainer, "Gunduz / Gece Suresi",
                    (extra.getGunduzSuresiDk() / 60) + "s " + (extra.getGunduzSuresiDk() % 60) + "dk / "
                            + (extra.getGeceSuresiDk() / 60) + "s " + (extra.getGeceSuresiDk() % 60) + "dk");
        }
    }

    private void addPrayerRow(String label, PrayerTimes.PrayerType type,
                              PrayerComparison cmp, ViewMode mode) {
        String value;
        String mathStr = PrayerTimes.formatMinutes(cmp.getMathematical().getTime(type));
        String diyStr = cmp.getDiyanet() != null
                ? PrayerTimes.formatMinutes(cmp.getDiyanet().getTime(type))
                : "--:--";

        if (mode == ViewMode.MATHEMATICAL_ONLY) {
            value = mathStr;
        } else if (mode == ViewMode.DIYANET_ONLY) {
            value = diyStr;
        } else {
            String diff = cmp.hasBoth() ? " (" + cmp.formatDifference(type) + ")" : " (Diyanet verisi yok)";
            value = "Mat: " + mathStr + "  |  Diy: " + diyStr + diff;
        }
        addSimpleRow(timesContainer, label, value);
    }

    private void addSimpleRow(LinearLayout target, String label, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBackgroundColor(Color.WHITE);
        row.setPadding(24, 20, 24, 20);

        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowLp.setMargins(0, 0, 0, 8);
        row.setLayoutParams(rowLp);

        TextView left = new TextView(this);
        left.setText(label);
        left.setTypeface(null, Typeface.BOLD);
        left.setTextSize(15);
        left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView right = new TextView(this);
        right.setText(value);
        right.setTextSize(15);

        row.addView(left);
        row.addView(right);
        target.addView(row);
    }

    private String formatModeLabel(ViewMode mode) {
        switch (mode) {
            case MATHEMATICAL_ONLY:
                return "Sadece Matematiksel (MWL)";
            case DIYANET_ONLY:
                return "Sadece Diyanet";
            case COMPARISON:
            default:
                return "Karsilastirma (Mat + Diyanet)";
        }
    }

    private void syncDiyanet() {
        syncButton.setEnabled(false);
        syncButton.setText("Diyanet verileri cekiliyor...");
        final String districtId = prefs.getSelectedDistrictId();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final boolean ok = repository.syncDiyanetTimes(districtId);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        syncButton.setEnabled(true);
                        syncButton.setText("Diyanet Vakitlerini Cek / Guncelle");
                        Toast.makeText(
                                MainActivity.this,
                                ok ? "Diyanet vakitleri guncellendi." : "Diyanet verisi alinamadi.",
                                Toast.LENGTH_SHORT
                        ).show();
                        refreshTimes();
                    }
                });
            }
        }).start();
    }
}
