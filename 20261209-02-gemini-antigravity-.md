# Vezir Namaz Vakti — Uyum ve Teknik Düzeltme Özeti (2. Tur Sonrası)

**Tarih:** 9 Aralık 2026  
**Önceki Rapor:** `20261209-01-deepseek-v4.1-flash-free-.md`  
**Önceki Commit:** `8218117` (`v1.0.0-beta.1` / `versionCode 17`)  
**Durum:** DeepSeek raporundaki kod ve dokümantasyon bulguları çalışma kopyasında uygulandı (henüz yeni commit/release oluşturulmadı).

---

## 1. İnceleme Raporuna (`20261209-01-deepseek-v4.1-flash-free-.md`) Yanıt ve Düzeltilen Bulgular

### 1.1 Uygulanan Kod ve Dokümantasyon Düzeltmeleri

| Madde | Dosya | Yapılan Değişiklik | Durum |
|---|---|---|---|
| **K3.1 (Alarm Kanalı Sesi)** | `app/src/main/java/com/vezir/namazvakti/platform/compat/NotificationCompat.java` | `CHANNEL_ALARM_ID` kimliği `"vezir_vakit_alarm_v2"` olarak güncellendi; `setSound(null, null)` yerine `RingtoneManager.TYPE_ALARM` (boşsa `TYPE_NOTIFICATION`) ve `AudioAttributes.USAGE_ALARM` ile varsayılan fallback ses tanımlandı. Böylece Android 14+ cihazlarda tam ekran intent izni verilmezse bildirim sessiz kalmaz. | ✅ Uygulandı |
| **K3.1 (`canUseFullScreenIntent`)** | `NotificationCompat.java` & `app/src/main/java/com/vezir/namazvakti/platform/receiver/AlarmReceiver.java` | `NotificationCompat.canUseFullScreenIntent(Context)` (API 34+ `NotificationManager.canUseFullScreenIntent()`) eklendi; `AlarmReceiver` içinde `context.startActivity(ringIntent)` yalnızca bu kontrol geçtiğinde çağrılıyor. | ✅ Uygulandı |
| **K3.1 (`FLAG_KEEP_SCREEN_ON` & Snooze)** | `app/src/main/java/com/vezir/namazvakti/ui/alarm/AlarmRingActivity.java` | API 27+ dalına `getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)` eklendi. `scheduleSnooze()` içinde `AlarmCompat.scheduleExact(...)` yerine `AlarmCompat.scheduleAlarmClock(...)` kullanıldı. | ✅ Uygulandı |
| **H7 (API 21–23 `Consumer` Riski)** | `app/src/main/java/com/vezir/namazvakti/data/location/CoarseLocationProvider.java` | Üst düzey `import java.util.function.Consumer;` kaldırıldı. API 30+ `LocationManager.getCurrentLocation` çağrısı ayrı `Api30Impl` iç sınıfına izole edildi. | ✅ Uygulandı |
| **H8 (İzin Sonrası Konum Yenileme)** | `app/src/main/java/com/vezir/namazvakti/ui/main/MainActivity.java` | `pendingManualLocationRefresh` bayrağı eklendi. `refreshLocationManually()` izin isterken bayrağı `true` yapıyor; `onRequestPermissionsResult()` içinde `ACCESS_COARSE_LOCATION` onaylandıysa `refreshLocationManually()` otomatik devam ediyor. | ✅ Uygulandı |
| **H9 (`onResume` Ana Thread Yükü)** | `app/src/main/java/com/vezir/namazvakti/ui/main/MainActivity.java` | `onResume()` içindeki `BootCompletedReceiver.scheduleNextPrayerAlarm(...)` çağrısı `new Thread(...)` ile arka plan thread'ine taşındı. | ✅ Uygulandı |
| **K4 (Gizlilik Politikası Tutarlılığı)** | `PRIVACY_POLICY.md` | Türkçe ve İngilizce Bölümler 1, 2 ve 4'teki *"yalnızca cihaz üzerinde"* ve *"hiçbir kişisel veri toplamadığı için"* ifadeleri, `Android Geocoder` / Google Play Hizmetleri geçici işlemesi ve `ezanvakti.emushaf.net` standart HTTP günlükleri ile çelişmeyecek şekilde yeniden yazıldı (Strateji A: Geocoder korunuyor ve Data Safety ile birebir uyumlu beyan ediliyor). | ✅ Uygulandı |
| **K4, H2, H11 (Yayın Planı)** | `PLAY_STORE_YAYIN_PLANI.md` | Data Safety giriş metni yumuşatıldı; kısa açıklama 80 karakter sınırından `Reklamsız; Diyanet ve astronomik vakitleri yan yana karşılaştırın.` (64 karakter) metnine güncellendi; manifest doğrulama yolu `app\build\intermediates\packaged_manifests\playRelease\processPlayReleaseManifestForPackage\AndroidManifest.xml` olarak düzeltildi. | ✅ Uygulandı |

### 1.2 Rapordaki Küçük Düzeltme Notu
* **H15 (`"Build JDK 25 ile başarılı oldu"`):** Sistemin varsayılan JDK 25'i Gradle 8.x ile uyumsuzdur; hem `v1.0.0-beta.1` hem bu turdaki derlemeler **JDK 21 LTS** (`C:\Users\Vezir\tools\jdk-21`) ile alınmıştır.
* **Play Build Görevi:** Play paketi için çalıştırılan Gradle görevi `:app:bundlePlayRelease`'tir (`.aab`).

---

## 2. Doğrulama Sonuçları (Son Değişiklikler Sonrası)

1. **Gradle Derlemesi (JDK 21):**
   ```powershell
   $env:JAVA_HOME = "C:\Users\Vezir\tools\jdk-21"
   $env:Path = "$env:JAVA_HOME\bin;$env:Path"
   .\gradlew.bat bundlePlayRelease assembleGithubDebug
   ```
   * Sonuç: `BUILD SUCCESSFUL in 17s` (`lintVitalPlayRelease` ve R8 dahil).

2. **Play Birleşik Manifest Kontrolü (`app\build\intermediates\packaged_manifests\playRelease\processPlayReleaseManifestForPackage\AndroidManifest.xml`):**
   * `android:targetSdkVersion="36"` → `True`
   * `REQUEST_INSTALL_PACKAGES` / `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` → `False` (yok)

---

## 3. Bilinçli Olarak Yayın Aşamasına Bırakılanlar (Play Console Öncesi)

* **K1 (Release İmzalama):** `signingConfigs.release` ve `vezir-upload.jks` / `keystore.properties` (geliştirici kendi upload keystore'unu oluşturduğunda eklenecek).
* **K2 (Mağaza Görselleri):** `512×512` PNG simge, `1024×500` feature graphic ve telefon ekran görüntüleri.
* **K3 (Play Console Formları & İletişim E-postası — H3):** IARC, Data Safety, Tam Ekran Intent video/beyanı, 12 tester / 14 gün kapalı test süreci ve `PRIVACY_POLICY.md` için geçerli iletişim e-postası.
* **H1 (`versionName`):** Production çıkışı öncesi `"1.0.0"` yapılması ve `versionCode` artırımı.
* **H6 (`widget_prayer_card.xml` / `WidgetUpdater.java`):** İstenirse widget sabit hex renklerinin `colors.xml` / `values-night` kaynaklarına taşınması.
