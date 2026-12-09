package com.vezir.namazvakti.ui.main;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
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
import com.vezir.namazvakti.data.location.DiyanetLocationResolver;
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
import com.vezir.namazvakti.platform.compat.AlarmCompat;
import com.vezir.namazvakti.platform.receiver.BootCompletedReceiver;
import com.vezir.namazvakti.ui.common.ThemeHelper;
import com.vezir.namazvakti.ui.common.UiInsetsHelper;
import com.vezir.namazvakti.ui.health.HealthActivity;
import com.vezir.namazvakti.ui.notifications.NotificationCenterActivity;
import com.vezir.namazvakti.ui.schedule.MonthlyScheduleActivity;
import com.vezir.namazvakti.ui.settings.SettingsActivity;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TimeZone;

/**
 * Ana ekran: Namaz vakitleri, 3'lu gorunum modu, ek vakitler ve Diyanet senkronizasyonu.
 */
public class MainActivity extends Activity {

    private static final int REQ_COARSE_LOC = 101;

    private AppPrefs prefs;
    private CoarseLocationProvider locationProvider;
    private DiyanetLocationResolver diyanetLocationResolver;
    private PrayerRepositoryImpl repository;
    private ExtraTimesCalculator extraCalculator;

    private ScrollView rootScroll;
    private ThemeHelper.Palette palette;
    private TextView headerText;
    private LinearLayout locationPromptCard;
    private TextView countdownText;
    private TextView statusBannerText;
    private TextView alarmWarningText;
    private LinearLayout timesContainer;
    private LinearLayout extraContainer;
    private Button syncButton;

    private final Handler countdownHandler = new Handler(Looper.getMainLooper());
    private final Set<String> expandedExtraKeys = new HashSet<String>();
    private boolean appliedDarkTheme = false;
    private PrayerComparison lastComparison;
    private ExtraTimes lastActiveExtra;
    private ViewMode lastMode = ViewMode.COMPARISON;
    private PrimarySource lastPrimary = PrimarySource.DIYANET;
    private int dayOffset = 0;
    private boolean autoLocationResolvedThisSession = false;
    private boolean autoDiyanetRefreshedThisSession = false;
    private boolean pendingManualLocationRefresh = false;

    private final Runnable countdownTick = new Runnable() {
        @Override
        public void run() {
            updateCountdownText();
            countdownHandler.postDelayed(this, 1000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyActivityTheme(this);
        appliedDarkTheme = ThemeHelper.isDark(this);
        super.onCreate(savedInstanceState);

        prefs = new AppPrefs(this);
        locationProvider = new CoarseLocationProvider(this);
        diyanetLocationResolver = new DiyanetLocationResolver(this);
        repository = new PrayerRepositoryImpl(
                new AstronomicalCalculator(),
                new PrayerDbHelper(this),
                new DiyanetHttpClient(new DiyanetJsonParser()),
                prefs
        );
        extraCalculator = new ExtraTimesCalculator();

        buildLayout();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (ThemeHelper.isDark(this) != appliedDarkTheme) {
            recreate();
            return;
        }
        palette = ThemeHelper.getPalette(this);
        if (rootScroll != null) {
            rootScroll.setBackgroundColor(palette.pageBg);
        }
        refreshTimes();
        autoRefreshDiyanetIfLow();
        final android.content.Context appCtx = getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                BootCompletedReceiver.scheduleNextPrayerAlarm(appCtx);
            }
        }).start();
        countdownHandler.removeCallbacks(countdownTick);
        countdownHandler.post(countdownTick);
    }

    @Override
    protected void onPause() {
        super.onPause();
        countdownHandler.removeCallbacks(countdownTick);
    }

    private void buildLayout() {
        palette = ThemeHelper.getPalette(this);
        rootScroll = new ScrollView(this);
        rootScroll.setBackgroundColor(palette.pageBg);
        UiInsetsHelper.applySystemBarInsets(rootScroll);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 32);

        headerText = new TextView(this);
        headerText.setTextSize(17);
        headerText.setTypeface(null, Typeface.BOLD);
        headerText.setTextColor(palette.textPrimary);
        headerText.setPadding(0, 0, 0, 10);
        root.addView(headerText);

        locationPromptCard = buildLocationPromptCard();
        root.addView(locationPromptCard);
        updateLocationPromptVisibility();

        LinearLayout navRow = new LinearLayout(this);
        navRow.setOrientation(LinearLayout.HORIZONTAL);
        navRow.setPadding(0, 0, 0, 12);

        Button prevDayBtn = new Button(this);
        prevDayBtn.setText("< Önceki");
        ThemeHelper.styleButton(prevDayBtn, palette);
        prevDayBtn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        prevDayBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dayOffset--;
                refreshTimes();
            }
        });
        navRow.addView(prevDayBtn);

        Button todayBtn = new Button(this);
        todayBtn.setText("Bugün");
        ThemeHelper.styleButton(todayBtn, palette);
        todayBtn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        todayBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dayOffset = 0;
                refreshTimes();
            }
        });
        navRow.addView(todayBtn);

        Button nextDayBtn = new Button(this);
        nextDayBtn.setText("Sonraki >");
        ThemeHelper.styleButton(nextDayBtn, palette);
        nextDayBtn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        nextDayBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dayOffset++;
                refreshTimes();
            }
        });
        navRow.addView(nextDayBtn);
        root.addView(navRow);

        countdownText = new TextView(this);
        countdownText.setTextSize(15);
        countdownText.setTypeface(null, Typeface.BOLD);
        countdownText.setTextColor(palette.textAccent);
        countdownText.setBackgroundColor(palette.countdownBg);
        countdownText.setPadding(24, 16, 24, 16);
        LinearLayout.LayoutParams cdLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cdLp.setMargins(0, 0, 0, 10);
        countdownText.setLayoutParams(cdLp);
        root.addView(countdownText);

        statusBannerText = new TextView(this);
        statusBannerText.setTextSize(13);
        statusBannerText.setTypeface(null, Typeface.BOLD);
        statusBannerText.setPadding(24, 14, 24, 14);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        stLp.setMargins(0, 0, 0, 12);
        statusBannerText.setLayoutParams(stLp);
        statusBannerText.setVisibility(View.GONE);
        root.addView(statusBannerText);

        alarmWarningText = new TextView(this);
        alarmWarningText.setText("Tam zamanlı alarm izni kapalı — Vakit bildirimleri gecikebilir (Açmak için dokunun)");
        alarmWarningText.setTextSize(13);
        alarmWarningText.setTypeface(null, Typeface.BOLD);
        alarmWarningText.setTextColor(palette.warnText);
        alarmWarningText.setBackgroundColor(palette.warnBg);
        alarmWarningText.setPadding(24, 14, 24, 14);
        LinearLayout.LayoutParams warnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        warnLp.setMargins(0, 0, 0, 16);
        alarmWarningText.setLayoutParams(warnLp);
        alarmWarningText.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, HealthActivity.class));
            }
        });
        root.addView(alarmWarningText);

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
        syncButton.setText("Diyanet Vakitlerini Çek / Güncelle");
        ThemeHelper.styleButton(syncButton, palette);
        syncButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                syncDiyanet();
            }
        });
        actions.addView(syncButton);

        Button refreshLocBtn = new Button(this);
        refreshLocBtn.setText("Konumu Yenile");
        ThemeHelper.styleButton(refreshLocBtn, palette);
        refreshLocBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                refreshLocationManually();
            }
        });
        actions.addView(refreshLocBtn);

        Button notifyBtn = new Button(this);
        notifyBtn.setText("Bildirim & Alarm Merkezi");
        ThemeHelper.styleButton(notifyBtn, palette);
        notifyBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, NotificationCenterActivity.class));
            }
        });
        actions.addView(notifyBtn);

        Button settingsBtn = new Button(this);
        settingsBtn.setText("Ayarlar (Görünüm Modu, Ek Vakitler, İlçe)");
        ThemeHelper.styleButton(settingsBtn, palette);
        settingsBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
        actions.addView(settingsBtn);

        Button healthBtn = new Button(this);
        healthBtn.setText("Uygulama Sağlığı (Pil & Bildirim Ayarları)");
        ThemeHelper.styleButton(healthBtn, palette);
        healthBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, HealthActivity.class));
            }
        });
        actions.addView(healthBtn);

        Button scheduleBtn = new Button(this);
        scheduleBtn.setText("Aylık İmsakiye (30 Gün)");
        ThemeHelper.styleButton(scheduleBtn, palette);
        scheduleBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, MonthlyScheduleActivity.class));
            }
        });
        actions.addView(scheduleBtn);

        root.addView(actions);
        rootScroll.addView(root);
        setContentView(rootScroll);
    }

    private LinearLayout buildLocationPromptCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundColor(palette.cardBg);
        card.setPadding(24, 20, 24, 20);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.setMargins(0, 0, 0, 14);
        card.setLayoutParams(lp);

        TextView msg = new TextView(this);
        msg.setText("Konum İzni Bilgilendirmesi:\n"
                + "Bulunduğunuz bölgeye göre vakit hesaplamak ve otomatik ilçe eşleştirmek (Android Geocoder) için "
                + "yalnızca yaklaşık konum kullanılır. İzin vermezseniz Ayarlar'dan 81 il/ilçe seçerek kullanabilirsiniz.");
        msg.setTextSize(13);
        msg.setTextColor(palette.textPrimary);
        msg.setPadding(0, 0, 0, 12);
        card.addView(msg);

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);

        Button allowBtn = new Button(this);
        allowBtn.setText("İzin Ver");
        ThemeHelper.styleButton(allowBtn, palette);
        allowBtn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        allowBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.setLocationPromptHandled(true);
                updateLocationPromptVisibility();
                if (Build.VERSION.SDK_INT >= 23 && !locationProvider.hasCoarseLocationPermission()) {
                    pendingManualLocationRefresh = true;
                    requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_COARSE_LOC);
                }
            }
        });
        btns.addView(allowBtn);

        Button manualBtn = new Button(this);
        manualBtn.setText("Manuel Devam Et");
        ThemeHelper.styleButton(manualBtn, palette);
        manualBtn.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        manualBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.setLocationPromptHandled(true);
                updateLocationPromptVisibility();
            }
        });
        btns.addView(manualBtn);

        card.addView(btns);
        return card;
    }

    private void updateLocationPromptVisibility() {
        if (locationPromptCard == null) {
            return;
        }
        boolean show = Build.VERSION.SDK_INT >= 23
                && !locationProvider.hasCoarseLocationPermission()
                && !prefs.wasLocationPromptHandled();
        locationPromptCard.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_COARSE_LOC) {
            prefs.setLocationPromptHandled(true);
            updateLocationPromptVisibility();
            boolean granted = grantResults != null
                    && grantResults.length > 0
                    && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED;
            if (pendingManualLocationRefresh) {
                pendingManualLocationRefresh = false;
                if (granted) {
                    refreshLocationManually();
                    return;
                }
            }
            refreshTimes();
        }
    }

    private LocationCoord resolveLocation() {
        double tz = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 3600000.0;
        final LocationCoord coarse = locationProvider.getLastKnownCoarseLocation();
        if (coarse != null) {
            prefs.saveLocation(coarse.getLatitude(), coarse.getLongitude());
            if (prefs.isAutoLocation()) {
                resolveAutoCityAndDistrictIfNeeded(coarse.getLatitude(), coarse.getLongitude());
            }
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

    private void resolveAutoCityAndDistrictIfNeeded(final double lat, final double lon) {
        if (autoLocationResolvedThisSession) {
            return;
        }
        autoLocationResolvedThisSession = true;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final DiyanetLocationResolver.ResolvedLocation res =
                        diyanetLocationResolver.resolveFromCoordinates(lat, lon);
                if (res != null && res.cityName != null && !res.cityName.isEmpty()) {
                    String newId = (res.districtId != null && !res.districtId.isEmpty())
                            ? res.districtId
                            : prefs.getSelectedDistrictId();
                    final boolean districtChanged = !newId.equals(prefs.getSelectedDistrictId());
                    prefs.setSelectedDistrict(newId, res.cityName, res.districtName);
                    if (districtChanged) {
                        repository.syncDiyanetTimes(newId);
                    }
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            refreshTimes();
                            BootCompletedReceiver.scheduleNextPrayerAlarm(MainActivity.this);
                        }
                    });
                }
            }
        }).start();
    }

    private void refreshTimes() {
        Calendar now = Calendar.getInstance();
        Calendar targetDay = (Calendar) now.clone();
        targetDay.add(Calendar.DAY_OF_MONTH, dayOffset);
        int year = targetDay.get(Calendar.YEAR);
        int month = targetDay.get(Calendar.MONTH) + 1;
        int day = targetDay.get(Calendar.DAY_OF_MONTH);

        LocationCoord coord = resolveLocation();
        PrayerComparison cmp = repository.getPrayerTimes(
                year, month, day, coord, prefs.getSelectedDistrictId()
        );
        ViewMode mode = prefs.getViewMode();
        PrimarySource primary = prefs.getPrimarySource();
        if (dayOffset == 0) {
            lastComparison = cmp;
        }
        lastMode = mode;
        lastPrimary = primary;

        headerText.setTextColor(palette.textPrimary);
        countdownText.setTextColor(palette.textAccent);
        countdownText.setBackgroundColor(palette.countdownBg);

        String dateStr = (day < 10 ? "0" : "") + day + "." + (month < 10 ? "0" : "") + month + "." + year
                + " " + formatDayOfWeekFull(targetDay.get(Calendar.DAY_OF_WEEK));
        String locLabel = coord.getCityName().isEmpty()
                ? "Konum"
                : coord.getCityName() + " / " + coord.getDistrictName();
        String locModeStr = prefs.isAutoLocation() ? "Oto" : "Manuel";
        String primaryStr = PrayerSourceResolver.isUsingDiyanet(cmp, mode, primary) ? "Diyanet" : "Matematik";
        String dayTag = dayOffset == 0 ? "" : (dayOffset > 0 ? " (+" + dayOffset + " gün)" : " (" + dayOffset + " gün)");
        headerText.setText(locLabel + " (" + locModeStr + ") — " + dateStr + dayTag
                + "\nMod: " + formatModeLabel(mode) + "  |  Esas: " + primaryStr);
        updateCountdownText();
        if (alarmWarningText != null) {
            alarmWarningText.setVisibility(AlarmCompat.canScheduleExactAlarms(this) ? View.GONE : View.VISIBLE);
        }

        timesContainer.removeAllViews();
        addTableHeader(mode);

        PrayerTimes.PrayerType[] types = {
                PrayerTimes.PrayerType.IMSAK,
                PrayerTimes.PrayerType.GUNES,
                PrayerTimes.PrayerType.OGLE,
                PrayerTimes.PrayerType.IKINDI,
                PrayerTimes.PrayerType.AKSAM,
                PrayerTimes.PrayerType.YATSI
        };
        boolean isFriday = targetDay.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY;
        String[] labels = {"İmsak", "Güneş", isFriday ? "Öğle (Cuma)" : "Öğle", "İkindi", "Akşam", "Yatsı"};

        PrayerTimes activeTimes = PrayerSourceResolver.resolveActiveTimes(cmp, mode, primary);
        PrayerTimes.PrayerType nextType = (dayOffset == 0) ? findNextPrayerType(cmp, mode, now) : null;

        int zevalMin = prefs.getZevalOffsetMinutes();
        ExtraTimesCalculator.TeheccudMethod teheccudMethod = prefs.getTeheccudMethod();
        ExtraTimes mathExtra = extraCalculator.calculate(cmp.getMathematical(), zevalMin, teheccudMethod);
        ExtraTimes diyExtra = cmp.getDiyanet() != null
                ? extraCalculator.calculate(cmp.getDiyanet(), zevalMin, teheccudMethod)
                : null;
        ExtraTimes activeExtra = PrayerSourceResolver.isUsingDiyanet(cmp, mode, primary) && diyExtra != null
                ? diyExtra
                : mathExtra;
        if (dayOffset == 0) {
            lastActiveExtra = activeExtra;
            updateStatusBanner();
        } else if (statusBannerText != null) {
            statusBannerText.setVisibility(View.GONE);
        }

        List<TimelineRow> timeline = new ArrayList<TimelineRow>();
        for (int i = 0; i < types.length; i++) {
            int mathMin = cmp.getMathematical().getTime(types[i]);
            int diyMin = cmp.getDiyanet() != null ? cmp.getDiyanet().getTime(types[i]) : -1;
            int sortMin = activeTimes.getTime(types[i]);
            timeline.add(new TimelineRow(null, labels[i], mathMin, diyMin, sortMin, false, types[i] == nextType));
        }

        if (prefs.isShowExtraTimes()) {
            addInlineExtraIfEnabled(timeline, AppPrefs.ExtraItem.TEHECCUD, "Teheccüd",
                    mathExtra.getTeheccud(), diyExtra != null ? diyExtra.getTeheccud() : -1, activeExtra.getTeheccud());
            addInlineExtraIfEnabled(timeline, AppPrefs.ExtraItem.ISRAK, "İşrak",
                    mathExtra.getIsrak(), diyExtra != null ? diyExtra.getIsrak() : -1, activeExtra.getIsrak());
            addInlineExtraIfEnabled(timeline, AppPrefs.ExtraItem.DUHA, "Duha",
                    mathExtra.getDuha(), diyExtra != null ? diyExtra.getDuha() : -1, activeExtra.getDuha());
            addInlineExtraIfEnabled(timeline, AppPrefs.ExtraItem.ZEVAL, "Zeval",
                    mathExtra.getZeval(), diyExtra != null ? diyExtra.getZeval() : -1, activeExtra.getZeval());
            addInlineExtraIfEnabled(timeline, AppPrefs.ExtraItem.ISFIRAR, "İsfirar",
                    mathExtra.getIsfirar(), diyExtra != null ? diyExtra.getIsfirar() : -1, activeExtra.getIsfirar());
            addInlineExtraIfEnabled(timeline, AppPrefs.ExtraItem.MIDNIGHT, "Gece Yarısı",
                    mathExtra.getGeceYarisi(), diyExtra != null ? diyExtra.getGeceYarisi() : -1, activeExtra.getGeceYarisi());
        }

        Collections.sort(timeline, new Comparator<TimelineRow>() {
            @Override
            public int compare(TimelineRow a, TimelineRow b) {
                return Integer.compare(a.sortMinutes, b.sortMinutes);
            }
        });

        for (TimelineRow row : timeline) {
            addTimelineRow(row, mode);
        }

        extraContainer.removeAllViews();
        if (prefs.isShowExtraTimes()) {
            List<SeparateExtraRow> separateRows = new ArrayList<SeparateExtraRow>();
            if (isSeparateExtra(AppPrefs.ExtraItem.HIJRI)) {
                separateRows.add(new SeparateExtraRow(AppPrefs.ExtraItem.HIJRI, "Hicri Tarih", activeExtra.getHicriTarih()));
            }
            if (isSeparateExtra(AppPrefs.ExtraItem.ISRAK)) {
                separateRows.add(new SeparateExtraRow(AppPrefs.ExtraItem.ISRAK, "İşrak", PrayerTimes.formatMinutes(activeExtra.getIsrak())));
            }
            if (isSeparateExtra(AppPrefs.ExtraItem.DUHA)) {
                String duhaRange = PrayerTimes.formatMinutes(activeExtra.getIsrak())
                        + " – " + PrayerTimes.formatMinutes(activeExtra.getZeval())
                        + " (Efdal: " + PrayerTimes.formatMinutes(activeExtra.getDuha()) + ")";
                separateRows.add(new SeparateExtraRow(AppPrefs.ExtraItem.DUHA, "Duha (Kuşluk)", duhaRange));
            }
            if (isSeparateExtra(AppPrefs.ExtraItem.ZEVAL)) {
                separateRows.add(new SeparateExtraRow(AppPrefs.ExtraItem.ZEVAL, "Zeval (Öğle Kerahati)", PrayerTimes.formatMinutes(activeExtra.getZeval())));
            }
            if (isSeparateExtra(AppPrefs.ExtraItem.ISFIRAR)) {
                separateRows.add(new SeparateExtraRow(AppPrefs.ExtraItem.ISFIRAR, "İsfirar-ı Şems (Akşam Kerahati)", PrayerTimes.formatMinutes(activeExtra.getIsfirar())));
            }
            if (isSeparateExtra(AppPrefs.ExtraItem.MIDNIGHT)) {
                separateRows.add(new SeparateExtraRow(AppPrefs.ExtraItem.MIDNIGHT, "Gece Yarısı", PrayerTimes.formatMinutes(activeExtra.getGeceYarisi())));
            }
            if (isSeparateExtra(AppPrefs.ExtraItem.TEHECCUD)) {
                int tStart = activeExtra.getTeheccud();
                int tEnd = activeTimes.getImsak();
                int tDur = tEnd - tStart;
                if (tDur < 0) {
                    tDur += 1440;
                }
                String tRange = PrayerTimes.formatMinutes(tStart) + " – " + PrayerTimes.formatMinutes(tEnd)
                        + " (" + (tDur / 60) + "s " + (tDur % 60) + "dk)";
                separateRows.add(new SeparateExtraRow(AppPrefs.ExtraItem.TEHECCUD, "Teheccüd (Seher)", tRange));
            }
            if (isSeparateExtra(AppPrefs.ExtraItem.DURATION)) {
                separateRows.add(new SeparateExtraRow(
                        AppPrefs.ExtraItem.DURATION,
                        "Gündüz / Gece Süresi",
                        (activeExtra.getGunduzSuresiDk() / 60) + "s " + (activeExtra.getGunduzSuresiDk() % 60) + "dk / "
                                + (activeExtra.getGeceSuresiDk() / 60) + "s " + (activeExtra.getGeceSuresiDk() % 60) + "dk"
                ));
            }

            if (!separateRows.isEmpty()) {
                TextView title = new TextView(this);
                title.setText("Ek Vakitler & Takvim");
                title.setTypeface(null, Typeface.BOLD);
                title.setTextSize(16);
                title.setTextColor(palette.textPrimary);
                title.setPadding(0, 0, 0, 12);
                extraContainer.addView(title);
                for (SeparateExtraRow se : separateRows) {
                    addExtraRowWithAccordion(extraContainer, se.item, se.label, se.value);
                }
            }
        }
    }

    private static final class SeparateExtraRow {
        final AppPrefs.ExtraItem item;
        final String label;
        final String value;

        SeparateExtraRow(AppPrefs.ExtraItem item, String label, String value) {
            this.item = item;
            this.label = label;
            this.value = value;
        }
    }

    private boolean isSeparateExtra(AppPrefs.ExtraItem item) {
        return prefs.isExtraItemEnabled(item) && !prefs.isExtraItemInline(item);
    }

    private void addInlineExtraIfEnabled(List<TimelineRow> list, AppPrefs.ExtraItem item,
                                         String label, int mathMin, int diyMin, int sortMin) {
        if (prefs.isExtraItemEnabled(item) && prefs.isExtraItemInline(item)) {
            list.add(new TimelineRow(item, "· " + label + " (?)", mathMin, diyMin, sortMin, true, false));
        }
    }

    private static final class TimelineRow {
        final AppPrefs.ExtraItem extraItem;
        final String label;
        final int mathMinutes;
        final int diyMinutes;
        final int sortMinutes;
        final boolean isExtra;
        final boolean isNext;

        TimelineRow(AppPrefs.ExtraItem extraItem, String label, int mathMinutes, int diyMinutes,
                    int sortMinutes, boolean isExtra, boolean isNext) {
            this.extraItem = extraItem;
            this.label = label;
            this.mathMinutes = mathMinutes;
            this.diyMinutes = diyMinutes;
            this.sortMinutes = sortMinutes;
            this.isExtra = isExtra;
            this.isNext = isNext;
        }
    }

    private void addTimelineRow(TimelineRow item, ViewMode mode) {
        int bgColor;
        int textColor;
        if (item.isExtra) {
            bgColor = palette.cardAltBg;
            textColor = palette.textSecondary;
        } else if (item.isNext) {
            bgColor = palette.nextRowBg;
            textColor = palette.textAccent;
        } else {
            bgColor = palette.cardBg;
            textColor = palette.textPrimary;
        }
        LinearLayout row = createRowContainer(bgColor);

        String mathStr = PrayerTimes.formatMinutes(item.mathMinutes);
        String diyStr = item.diyMinutes >= 0 ? PrayerTimes.formatMinutes(item.diyMinutes) : "--:--";
        boolean boldLabel = !item.isExtra;
        boolean boldTime = !item.isExtra && item.isNext;

        if (mode == ViewMode.COMPARISON) {
            String diffStr = "-";
            if (item.diyMinutes >= 0) {
                int diff = item.diyMinutes - item.mathMinutes;
                if (diff == 0) {
                    diffStr = "0 dk";
                } else {
                    diffStr = (diff > 0 ? "+" : "") + diff + " dk";
                }
            }
            row.addView(createCell(item.label, 1.2f, Gravity.START, boldLabel, textColor));
            row.addView(createCell(mathStr, 1.0f, Gravity.CENTER_HORIZONTAL, boldTime, textColor));
            row.addView(createCell(diyStr, 1.0f, Gravity.CENTER_HORIZONTAL, boldTime, textColor));
            row.addView(createCell(diffStr, 0.9f, Gravity.END, boldTime, palette.textSecondary));
        } else if (mode == ViewMode.MATHEMATICAL_ONLY) {
            row.addView(createCell(item.label, 1.0f, Gravity.START, boldLabel, textColor));
            row.addView(createCell(mathStr, 1.0f, Gravity.END, boldTime, textColor));
        } else {
            row.addView(createCell(item.label, 1.0f, Gravity.START, boldLabel, textColor));
            row.addView(createCell(diyStr, 1.0f, Gravity.END, boldTime, textColor));
        }
        timesContainer.addView(row);
        if (item.isExtra && item.extraItem != null) {
            attachExtraAccordion(timesContainer, row, "inline_" + item.extraItem.name(), item.extraItem);
        }
    }

    private void addExtraRowWithAccordion(LinearLayout target, AppPrefs.ExtraItem item,
                                          String label, String value) {
        LinearLayout row = createRowContainer(palette.cardBg);
        TextView left = new TextView(this);
        left.setText(label + " (?)");
        left.setTypeface(null, Typeface.BOLD);
        left.setTextSize(15);
        left.setTextColor(palette.textPrimary);
        left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView right = new TextView(this);
        right.setText(value);
        right.setTextSize(15);
        right.setTextColor(palette.textPrimary);

        row.addView(left);
        row.addView(right);
        target.addView(row);
        attachExtraAccordion(target, row, "sep_" + item.name(), item);
    }

    private void attachExtraAccordion(LinearLayout target, View rowView,
                                      final String key, AppPrefs.ExtraItem item) {
        final TextView infoView = new TextView(this);
        infoView.setText(getExtraExplanation(item));
        infoView.setTextSize(13);
        infoView.setTextColor(palette.textSecondary);
        infoView.setBackgroundColor(palette.cardAltBg);
        infoView.setPadding(28, 14, 28, 16);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.setMargins(0, 0, 0, 8);
        infoView.setLayoutParams(lp);
        infoView.setVisibility(expandedExtraKeys.contains(key) ? View.VISIBLE : View.GONE);
        target.addView(infoView);

        rowView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (expandedExtraKeys.contains(key)) {
                    expandedExtraKeys.remove(key);
                    infoView.setVisibility(View.GONE);
                } else {
                    expandedExtraKeys.add(key);
                    infoView.setVisibility(View.VISIBLE);
                }
            }
        });
    }

    private String getExtraExplanation(AppPrefs.ExtraItem item) {
        switch (item) {
            case HIJRI:
                return "Kameri aylara dayalı Hicri takvim tarihidir.";
            case ISRAK:
                return "Güneş doğduktan ~45 dk sonra sabah kerahatinin bitip İşrak (ve nafile/kaza) vaktinin başladığı andır.";
            case DUHA:
                return "İşrak vaktinden Zeval'e kadar süren Kuşluk namazı vaktidir. Efdal vakit gündüzün dörtte biri geçtikten sonradır.";
            case ZEVAL:
                return "Öğle namazı öncesi güneşin tam tepe noktasına ulaştığı kerahat vaktidir (Ayarlar'dan 45 dk ihtiyatlı veya 10 dk Diyanet seçilebilir). Bu sürede namaz kılınmaz.";
            case ISFIRAR:
                return "Güneş batmadan ~45 dk önce ışığının sarardığı akşam kerahati başlangıcıdır. Kaza ve nafile kılınmaz; o günün ikindisi henüz kılınmadıysa güneş batmadan kılınır.";
            case MIDNIGHT:
                return "Akşam ile İmsak arasındaki Şer'î gecenin tam orta noktasıdır (00:00 değildir). Yatsı'nın tercih edilen son sınırı kabul edilir.";
            case TEHECCUD:
                return "Şer'î gecenin son dilimi (varsayılan son 1/3) ile İmsak arasındaki seher/teheccüd vaktidir.";
            case DURATION:
                return "Güneş–Akşam arası gündüz süresi ile Akşam–İmsak arası Şer'î gece süresini gösterir.";
            default:
                return "";
        }
    }

    private void updateStatusBanner() {
        if (statusBannerText == null || lastComparison == null || lastActiveExtra == null || dayOffset != 0) {
            return;
        }
        Calendar now = Calendar.getInstance();
        int nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        PrayerTimes active = resolveActiveTimes(lastComparison, lastMode);

        int gunes = active.getGunes();
        int israk = lastActiveExtra.getIsrak();
        int zeval = lastActiveExtra.getZeval();
        int ogle = active.getOgle();
        int ikindi = active.getIkindi();
        int isfirar = lastActiveExtra.getIsfirar();
        int aksam = active.getAksam();
        int yatsi = active.getYatsi();
        int geceYarisi = lastActiveExtra.getGeceYarisi();
        int teheccud = lastActiveExtra.getTeheccud();
        int imsak = active.getImsak();

        if (isWithinCircular(nowMin, gunes, israk)) {
            showAmberBanner("⚠ Kerahat Vakti (Sabah) — İşrak'a " + formatRemainingMin(nowMin, israk) + " • Nafile/kaza kılınmaz");
        } else if (isWithinCircular(nowMin, zeval, ogle)) {
            showAmberBanner("⚠ Kerahat Vakti (Zeval) — Öğle'ye " + formatRemainingMin(nowMin, ogle) + " • Namaz kılınmaz");
        } else if (isWithinCircular(nowMin, isfirar, aksam)) {
            showAmberBanner("⚠ Kerahat Vakti (İsfirar) — Akşam'a " + formatRemainingMin(nowMin, aksam) + " • Nafile/kaza kılınmaz");
        } else if (isWithinCircular(nowMin, ikindi, isfirar)) {
            showInfoBanner("İkindi kerahate (İsfirar) kalan: " + formatRemainingMin(nowMin, isfirar));
        } else if (isWithinCircular(nowMin, teheccud, imsak)) {
            showInfoBanner("Teheccüd / Seher vakti — İmsak'a " + formatRemainingMin(nowMin, imsak));
        } else if (isWithinCircular(nowMin, yatsi, geceYarisi)) {
            showInfoBanner("Şer'î Gece Yarısına kalan: " + formatRemainingMin(nowMin, geceYarisi));
        } else {
            statusBannerText.setVisibility(View.GONE);
        }
    }

    private boolean isWithinCircular(int nowMin, int startMin, int endMin) {
        if (startMin == endMin) {
            return false;
        }
        if (startMin < endMin) {
            return nowMin >= startMin && nowMin < endMin;
        }
        return nowMin >= startMin || nowMin < endMin;
    }

    private String formatRemainingMin(int nowMin, int targetMin) {
        int diff = targetMin - nowMin;
        if (diff < 0) {
            diff += 1440;
        }
        int h = diff / 60;
        int m = diff % 60;
        if (h > 0) {
            return h + " sa " + m + " dk";
        }
        return m + " dk";
    }

    private void showAmberBanner(String msg) {
        statusBannerText.setText(msg);
        statusBannerText.setTextColor(palette.warnText);
        statusBannerText.setBackgroundColor(palette.warnBg);
        statusBannerText.setVisibility(View.VISIBLE);
    }

    private static String formatDayOfWeekFull(int dow) {
        switch (dow) {
            case Calendar.MONDAY: return "Pazartesi";
            case Calendar.TUESDAY: return "Salı";
            case Calendar.WEDNESDAY: return "Çarşamba";
            case Calendar.THURSDAY: return "Perşembe";
            case Calendar.FRIDAY: return "Cuma";
            case Calendar.SATURDAY: return "Cumartesi";
            case Calendar.SUNDAY: return "Pazar";
            default: return "";
        }
    }

    private void showInfoBanner(String msg) {
        statusBannerText.setText(msg);
        statusBannerText.setTextColor(palette.textAccent);
        statusBannerText.setBackgroundColor(palette.nextRowBg);
        statusBannerText.setVisibility(View.VISIBLE);
    }

    private PrayerTimes resolveActiveTimes(PrayerComparison cmp, ViewMode mode) {
        return PrayerSourceResolver.resolveActiveTimes(cmp, mode, lastPrimary);
    }

    private PrayerTimes.PrayerType findNextPrayerType(PrayerComparison cmp, ViewMode mode, Calendar now) {
        if (cmp == null) {
            return null;
        }
        PrayerTimes active = resolveActiveTimes(cmp, mode);
        int nowMin = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        PrayerTimes.PrayerType[] order = {
                PrayerTimes.PrayerType.IMSAK,
                PrayerTimes.PrayerType.GUNES,
                PrayerTimes.PrayerType.OGLE,
                PrayerTimes.PrayerType.IKINDI,
                PrayerTimes.PrayerType.AKSAM,
                PrayerTimes.PrayerType.YATSI
        };
        for (PrayerTimes.PrayerType t : order) {
            if (active.getTime(t) > nowMin) {
                return t;
            }
        }
        return PrayerTimes.PrayerType.IMSAK;
    }

    private void updateCountdownText() {
        if (lastComparison == null) {
            return;
        }
        Calendar now = Calendar.getInstance();
        int nowSec = now.get(Calendar.HOUR_OF_DAY) * 3600
                + now.get(Calendar.MINUTE) * 60
                + now.get(Calendar.SECOND);
        PrayerTimes active = resolveActiveTimes(lastComparison, lastMode);

        PrayerTimes.PrayerType[] order = {
                PrayerTimes.PrayerType.IMSAK,
                PrayerTimes.PrayerType.GUNES,
                PrayerTimes.PrayerType.OGLE,
                PrayerTimes.PrayerType.IKINDI,
                PrayerTimes.PrayerType.AKSAM,
                PrayerTimes.PrayerType.YATSI
        };
        String[] names = {"İmsak", "Güneş", "Öğle", "İkindi", "Akşam", "Yatsı"};

        int targetIdx = -1;
        for (int i = 0; i < order.length; i++) {
            if (active.getTime(order[i]) * 60 > nowSec) {
                targetIdx = i;
                break;
            }
        }

        int diffSec;
        String targetName;
        String targetTimeStr;
        if (targetIdx >= 0) {
            targetName = names[targetIdx];
            int targetMin = active.getTime(order[targetIdx]);
            targetTimeStr = PrayerTimes.formatMinutes(targetMin);
            diffSec = targetMin * 60 - nowSec;
        } else {
            targetName = "İmsak (yarın)";
            int imsakMin = active.getTime(PrayerTimes.PrayerType.IMSAK);
            targetTimeStr = PrayerTimes.formatMinutes(imsakMin);
            diffSec = (24 * 3600 - nowSec) + imsakMin * 60;
        }

        int h = diffSec / 3600;
        int m = (diffSec % 3600) / 60;
        int s = diffSec % 60;
        String rem = String.format("%02d:%02d:%02d", h, m, s);
        countdownText.setText("Sıradaki: " + targetName + " (" + targetTimeStr + ") — Kalan: " + rem);
    }

    private void addTableHeader(ViewMode mode) {
        LinearLayout row = createRowContainer(palette.headerBg);
        if (mode == ViewMode.COMPARISON) {
            row.addView(createCell("Vakit", 1.2f, Gravity.START, true, palette.textPrimary));
            row.addView(createCell("Mat", 1.0f, Gravity.CENTER_HORIZONTAL, true, palette.textPrimary));
            row.addView(createCell("Diy", 1.0f, Gravity.CENTER_HORIZONTAL, true, palette.textPrimary));
            row.addView(createCell("Fark", 0.9f, Gravity.END, true, palette.textPrimary));
        } else if (mode == ViewMode.MATHEMATICAL_ONLY) {
            row.addView(createCell("Vakit", 1.0f, Gravity.START, true, palette.textPrimary));
            row.addView(createCell("Mat", 1.0f, Gravity.END, true, palette.textPrimary));
        } else {
            row.addView(createCell("Vakit", 1.0f, Gravity.START, true, palette.textPrimary));
            row.addView(createCell("Diy", 1.0f, Gravity.END, true, palette.textPrimary));
        }
        timesContainer.addView(row);
    }

    private LinearLayout createRowContainer(int bgColor) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBackgroundColor(bgColor);
        row.setPadding(24, 20, 24, 20);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowLp.setMargins(0, 0, 0, 8);
        row.setLayoutParams(rowLp);
        return row;
    }

    private TextView createCell(String text, float weight, int gravity, boolean bold, int color) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(15);
        tv.setGravity(gravity);
        tv.setTextColor(color);
        if (bold) {
            tv.setTypeface(null, Typeface.BOLD);
        }
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight));
        return tv;
    }

    private void addSimpleRow(LinearLayout target, String label, String value) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBackgroundColor(palette.cardBg);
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
        left.setTextColor(palette.textPrimary);
        left.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView right = new TextView(this);
        right.setText(value);
        right.setTextSize(15);
        right.setTextColor(palette.textPrimary);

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
                return "Karşılaştırma";
        }
    }

    private void autoRefreshDiyanetIfLow() {
        if (autoDiyanetRefreshedThisSession) {
            return;
        }
        autoDiyanetRefreshedThisSession = true;
        if (repository.getCachedDiyanetDaysCount() >= 7) {
            return;
        }
        final String districtId = prefs.getSelectedDistrictId();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final boolean ok = repository.syncDiyanetTimes(districtId);
                if (ok) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            refreshTimes();
                            BootCompletedReceiver.scheduleNextPrayerAlarm(MainActivity.this);
                        }
                    });
                }
            }
        }).start();
    }

    private void refreshLocationManually() {
        if (Build.VERSION.SDK_INT >= 23 && !locationProvider.hasCoarseLocationPermission()) {
            pendingManualLocationRefresh = true;
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_COARSE_LOC);
            return;
        }
        pendingManualLocationRefresh = false;
        Toast.makeText(this, "Konum ve vakitler yenileniyor...", Toast.LENGTH_SHORT).show();
        locationProvider.requestSingleCoarseUpdate(new CoarseLocationProvider.SingleLocationCallback() {
            @Override
            public void onLocationResult(LocationCoord coarse) {
                if (coarse == null) {
                    Toast.makeText(MainActivity.this,
                            "Cihazdan konum alınamadı. Konum servisinin açık olduğundan emin olun.",
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                prefs.saveLocation(coarse.getLatitude(), coarse.getLongitude());
                autoLocationResolvedThisSession = false;
                refreshTimes();
            }
        });
    }

    private void syncDiyanet() {
        syncButton.setEnabled(false);
        syncButton.setText("Diyanet verileri çekiliyor...");
        final String districtId = prefs.getSelectedDistrictId();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final boolean ok = repository.syncDiyanetTimes(districtId);
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        syncButton.setEnabled(true);
                        syncButton.setText("Diyanet Vakitlerini Çek / Güncelle");
                        Toast.makeText(
                                MainActivity.this,
                                ok ? "Diyanet vakitleri güncellendi." : "Diyanet verisi alınamadı.",
                                Toast.LENGTH_SHORT
                        ).show();
                        refreshTimes();
                    }
                });
            }
        }).start();
    }
}
