package com.vezir.namazvakti.ui.health;

import android.Manifest;
import android.app.Activity;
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
import com.vezir.namazvakti.domain.model.HealthStatus;
import com.vezir.namazvakti.platform.compat.AlarmCompat;
import com.vezir.namazvakti.platform.compat.BatteryCompat;
import com.vezir.namazvakti.platform.compat.NotificationCompat;
import com.vezir.namazvakti.platform.health.HealthChecker;
import com.vezir.namazvakti.ui.common.ThemeHelper;
import com.vezir.namazvakti.ui.common.UiInsetsHelper;

/**
 * Uygulama Sağlığı ekranı: Pil, alarm, bildirim, konum ve çevrimdışı veri kontrolleri.
 * Her madde için "Neden gerekli?" açıklaması sunar.
 */
public class HealthActivity extends Activity {

    private static final int REQ_LOCATION = 201;
    private static final int REQ_NOTIFICATIONS = 202;

    private AppPrefs prefs;
    private PrayerRepositoryImpl repo;
    private HealthChecker checker;
    private LinearLayout container;

    private ScrollView scroll;
    private ThemeHelper.Palette palette;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyActivityTheme(this);
        super.onCreate(savedInstanceState);
        setTitle("Uygulama Sağlığı");

        prefs = new AppPrefs(this);
        CoarseLocationProvider loc = new CoarseLocationProvider(this);
        repo = new PrayerRepositoryImpl(
                new AstronomicalCalculator(),
                new PrayerDbHelper(this),
                new DiyanetHttpClient(new DiyanetJsonParser()),
                prefs
        );
        checker = new HealthChecker(this, loc, repo);

        scroll = new ScrollView(this);
        UiInsetsHelper.applySystemBarInsets(scroll);
        container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(32, 32, 32, 32);
        scroll.addView(container);
        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        palette = ThemeHelper.getPalette(this);
        scroll.setBackgroundColor(palette.pageBg);
        renderHealth();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        renderHealth();
    }

    private void renderHealth() {
        container.removeAllViews();
        HealthStatus s = checker.check();

        addCard(
                "1. Pil Optimizasyonu (Arka Plan Kısıtlaması)",
                s.isBatteryOptimizationIgnored(),
                "Android sistemi pil tasarrufu için uygulamaları uyutabilir (Doze Mode). "
                        + "Kısıtlama kaldırılmazsa vakit bildirimleri 10-15 dakika gecikebilir veya hiç çalmayabilir.",
                s.isBatteryOptimizationIgnored() ? null : "Kısıtlamayı Kaldır",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        BatteryCompat.requestIgnoreBatteryOptimizations(HealthActivity.this);
                    }
                }
        );

        addCard(
                "2. Tam Zamanlı Alarm İzni",
                s.isExactAlarmAllowed(),
                "Namaz vakti girdiği anda saniyesi saniyesine uyarı verebilmek için "
                        + "sistemin tam zamanlı alarm iznine ihtiyaç vardır.",
                s.isExactAlarmAllowed() ? null : "Alarm İznini Aç",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        AlarmCompat.openExactAlarmSettings(HealthActivity.this);
                    }
                }
        );

        addCard(
                "3. Bildirim İzni",
                s.isNotificationsAllowed(),
                "Vakit geldiğinde ekranda uyarı gösterebilmek için bildirim izni açık olmalıdır.",
                s.isNotificationsAllowed() ? null : "Bildirim İzni Ver",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (Build.VERSION.SDK_INT >= 33) {
                            boolean shouldAsk = !prefs.wasNotificationPermissionAsked()
                                    || shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS);
                            if (shouldAsk && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                prefs.setNotificationPermissionAsked(true);
                                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFICATIONS);
                                return;
                            }
                        }
                        NotificationCompat.openNotificationSettings(HealthActivity.this);
                    }
                }
        );

        if (Build.VERSION.SDK_INT >= 34) {
            boolean fullScreenAllowed = NotificationCompat.canUseFullScreenIntent(this);
            addCard(
                    "Tam Ekran Alarm İzni (Android 14+)",
                    fullScreenAllowed,
                    "Çalar saat türünde kurulan alarmların kilit ekranında otomatik tam ekran açılabilmesi için gereklidir. "
                            + "Kapalıysa alarm yine çalar; bildirime dokunarak kapatma ekranını açabilirsiniz.",
                    fullScreenAllowed ? null : "Tam Ekran İznini Aç",
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            NotificationCompat.openFullScreenIntentSettings(HealthActivity.this);
                        }
                    }
            );
        }

        if (!prefs.isAutoLocation()) {
            addCard(
                    "4. Konum Modu: Manuel (İzin gerekmiyor)",
                    true,
                    "Ayarlar'da Manuel Konum seçili olduğu için yaklaşık konum iznine ihtiyaç yoktur. "
                            + "Vakitler seçtiğiniz il koordinatına göre hesaplanır.",
                    null,
                    null
            );
        } else {
            addCard(
                    "4. Yaklaşık Konum İzni",
                    s.isCoarseLocationGranted(),
                    "Bulunduğunuz bölgeye göre matematiksel vakit hesaplamak için yalnızca kaba konum kullanılır. "
                            + "GPS (tam konum) istenmez; izin vermezseniz Ayarlar'dan manuel şehir seçebilirsiniz.",
                    s.isCoarseLocationGranted() ? null : "Konum İzni Ver",
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            if (Build.VERSION.SDK_INT >= 23) {
                                requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
                            }
                        }
                    }
            );
        }

        String lastDate = repo.getLastCachedDiyanetDateFormatted();
        String diyanetWhy = "Çekilen Diyanet vakitleri cihazda saklanır (kalan veri 7 günün altına indiğinde otomatik yenilenir).";
        if (lastDate != null) {
            diyanetWhy += "\nSon geçerlilik tarihi: " + lastDate;
        }
        addCard(
                "5. Çevrimdışı Diyanet Verisi (" + s.getCachedDiyanetDays() + " gün hazır)",
                s.getCachedDiyanetDays() > 0,
                diyanetWhy,
                "Şimdi Güncelle",
                new View.OnClickListener() {
                    @Override
                    public void onClick(final View v) {
                        v.setEnabled(false);
                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                final boolean ok = repo.syncDiyanetTimes(prefs.getSelectedDistrictId());
                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        v.setEnabled(true);
                                        String toastMsg;
                                        if (ok) {
                                            String newLast = repo.getLastCachedDiyanetDateFormatted();
                                            int newDays = repo.getCachedDiyanetDaysCount();
                                            toastMsg = newLast != null
                                                    ? "Güncellendi — " + newLast + " tarihine kadar " + newDays + " gün hazır."
                                                    : "Diyanet vakitleri güncellendi.";
                                        } else {
                                            toastMsg = "Diyanet verisi alınamadı.";
                                        }
                                        Toast.makeText(
                                                HealthActivity.this,
                                                toastMsg,
                                                Toast.LENGTH_LONG
                                        ).show();
                                        renderHealth();
                                    }
                                });
                            }
                        }).start();
                    }
                }
        );

        if (NotificationCompat.isDoNotDisturbActive(this)) {
            addGuideCard(
                    "Rahatsız Etme (DND) Modu Açık",
                    "Cihazınız şu an Rahatsız Etme modunda: Sesli bildirimler susabilir. "
                            + "Kesin uyanmak istediğiniz kurallarda uyarı türünü 'Çalar Saat Alarmı' seçin.",
                    "Bildirim Ayarlarını Aç",
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            NotificationCompat.openNotificationSettings(HealthActivity.this);
                        }
                    }
            );
        }

        if (s.isLegacyTlsUnsupported()) {
            addCard(
                    "6. Eski Android Sürümü (TLS 1.2 Uyarısı)",
                    false,
                    "Cihazınızın Android sürümü modern güvenlik protokolünü (TLS 1.2+) desteklemediği için "
                            + "Diyanet sunucusuna bağlanılamıyor. Matematiksel hesaplama tamamen çevrimdışı çalışmaya devam eder.",
                    null,
                    null
            );
        }

        addGuideCard(
                "Cihazınıza Özel Pil Rehberi (" + s.getDeviceManufacturer() + ")",
                BatteryCompat.getManufacturerAdvice(s.getDeviceManufacturer()),
                "Otomatik Başlatma / Uygulama Ayarını Aç",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        BatteryCompat.openAutostartOrAppSettings(HealthActivity.this);
                    }
                }
        );
    }

    private void addCard(String title, boolean ok, String why,
                         String actionLabel, View.OnClickListener action) {
        addStyledCard(
                (ok ? "[UYGUN] " : "[DİKKAT] ") + title,
                ok ? palette.statusOk : palette.statusError,
                "Neden gerekli? " + why,
                actionLabel,
                action
        );
    }

    private void addGuideCard(String title, String body,
                              String actionLabel, View.OnClickListener action) {
        addStyledCard(
                "[REHBER] " + title,
                palette.statusGuide,
                body,
                actionLabel,
                action
        );
    }

    private void addStyledCard(String fullTitle, int titleColor, String bodyText,
                               String actionLabel, View.OnClickListener action) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundColor(palette.cardBg);
        card.setPadding(24, 24, 24, 24);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.setMargins(0, 0, 0, 20);
        card.setLayoutParams(lp);

        TextView titleView = new TextView(this);
        titleView.setText(fullTitle);
        titleView.setTypeface(null, Typeface.BOLD);
        titleView.setTextSize(15);
        titleView.setTextColor(titleColor);
        card.addView(titleView);

        TextView whyView = new TextView(this);
        whyView.setText(bodyText);
        whyView.setTextSize(13);
        whyView.setTextColor(palette.textSecondary);
        whyView.setPadding(0, 8, 0, 12);
        card.addView(whyView);

        if (actionLabel != null && action != null) {
            Button btn = new Button(this);
            btn.setText(actionLabel);
            ThemeHelper.styleButton(btn, palette);
            btn.setOnClickListener(action);
            card.addView(btn);
        }

        container.addView(card);
    }
}
