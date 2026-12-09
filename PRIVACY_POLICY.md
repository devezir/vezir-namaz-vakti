# Gizlilik Politikası — Vezir Namaz Vakti

**Son Güncelleme:** 09.12.2026  
**Geliştirici:** Vezir (`devezir`)  
**İletişim / Destek:** devezir88@gmail.com | https://github.com/devezir/vezir-namaz-vakti/issues

Bu gizlilik politikası, **Vezir Namaz Vakti** Android uygulamasının hangi verilere eriştiğini ve bunları nasıl işlediğini açıklar.

## 1. Toplanan veya İşlenen Veriler
Vezir Namaz Vakti **kullanıcı hesabı istemez, reklam göstermez, analitik/izleme SDK'sı içermez** ve kişisel verilerinizi geliştirici sunucularında saklamaz.

* **Yaklaşık Konum (`ACCESS_COARSE_LOCATION` — İsteğe Bağlı):**
  * Öncelikle cihaz üzerinde astronomik namaz vakitlerini hesaplamak ve Diyanet il/ilçe kodunu eşleştirmek için kullanılır (GPS / hassas konum istenmez).
  * Otomatik ilçe tespiti açıkken, yaklaşık koordinat yalnızca adres/ilçe çözümlemesi amacıyla **Android `Geocoder` / Google Play Hizmetleri** tarafından geçici olarak işlenebilir; geliştirici sunucularına gönderilmez, saklanmaz ve reklam veya analitik amacıyla kullanılmaz.
  * İzin verilmezse uygulama manuel il/ilçe seçimiyle tam olarak çalışmaya devam eder.
* **Yerel Ayarlar ve Kurallar:**
  * Seçtiğiniz il/ilçe, görünüm modu, tema tercihi, bildirim/alarm kuralları ve önbelleğe alınan Diyanet vakitleri yalnızca kendi cihazınızda (`SharedPreferences` ve yerel `SQLite`) saklanır.

## 2. Üçüncü Taraf Ağ İstekleri
* **Diyanet Vakitleri (`ezanvakti.emushaf.net`):** Yalnızca seçtiğiniz ilçe koduna ait günlük/aylık namaz vakitlerini indirmek için HTTPS isteği yapılır; hesap bilgisi veya reklam/cihaz kimliği gönderilmez (sunucu tarafında standart HTTP ağ günlükleri geçici olarak oluşabilir).
* **İl/İlçe Adı Çözümleme (`Android Geocoder`):** Otomatik konum modunda yaklaşık koordinatın il/ilçe adını bulmak için Android'in yerleşik konum çözücüsü kullanılır.

## 3. İzinlerin Kullanım Amacı
* `ACCESS_COARSE_LOCATION`: Bulunduğunuz şehre göre vakit hesaplamak ve ilçeyi otomatik seçmek.
* `POST_NOTIFICATIONS`: Kurduğunuz namaz vakti bildirimlerini ve alarmları göstermek.
* `SCHEDULE_EXACT_ALARM`: Kurduğunuz vakit hatırlatıcılarının ve çalar saat alarmlarının tam dakikasında çalışmasını sağlamak.
* `USE_FULL_SCREEN_INTENT`: Yalnızca kullanıcı tarafından etkinleştirilen *Çalar Saat Alarmı* kurallarında kilit ekranı üzerinde alarm ekranını göstermek.
* `RECEIVE_BOOT_COMPLETED`: Telefon yeniden başlatıldığında kurduğunuz alarmları yeniden zamanlamak.
* `INTERNET` / `ACCESS_NETWORK_STATE`: Diyanet vakitlerini güncellemek.

## 4. Çocukların Gizliliği
Uygulama hesap oluşturmaz ve çocuklardan bilerek kişisel veri toplamaz. Konum izni isteğe bağlıdır; izin verilmezse manuel il/ilçe seçimiyle çalışır.

## 5. Bağımsızlık Beyanı
Vezir Namaz Vakti **bağımsız bir uygulamadır**; Diyanet İşleri Başkanlığı ile resmî bir bağlantısı veya ortaklığı yoktur. Uygulamadaki vakitler bilgilendirme amaçlıdır.

## 6. Değişiklikler
Bu politika güncellendiğinde en güncel sürüm bu sayfada yayınlanır.

---

# Privacy Policy — Vezir Namaz Vakti

**Last Updated:** 2026-12-09  
**Developer:** Vezir (`devezir`)  
**Contact / Support:** devezir88@gmail.com | https://github.com/devezir/vezir-namaz-vakti/issues

This privacy policy explains what information **Vezir Namaz Vakti** accesses and how it is handled.

## 1. Data Collection and Processing
Vezir Namaz Vakti **does not require an account, displays no ads, contains no analytics or tracking SDKs**, and does not store your personal data on developer servers.

* **Approximate Location (`ACCESS_COARSE_LOCATION` — Optional):**
  * Primarily used on your device to calculate astronomical prayer times and match your city/district for Diyanet schedules (precise GPS location is never requested).
  * When automatic district detection is enabled, approximate coordinates may be temporarily processed by **Android `Geocoder` / Google Play Services** solely for city/district resolution; they are never sent to developer servers, never stored remotely, and never used for advertising or analytics.
  * If permission is denied, the app continues to work fully using manual city/district selection.
* **Local Preferences and Schedules:**
  * Selected city/district, display mode, theme preference, notification/alarm rules, and cached prayer times are stored locally on your device (`SharedPreferences` and local `SQLite`).

## 2. Network Requests
* **Prayer Time Schedules (`ezanvakti.emushaf.net`):** HTTPS requests are made solely to fetch prayer times for the selected district ID; no account data or advertising/device identifiers are sent (standard HTTP network logs may occur transiently on the server).
* **Geocoding (`Android Geocoder`):** When automatic district detection is enabled, Android's built-in geocoder resolves approximate coordinates into city/district names.

## 3. Permissions Used
* `ACCESS_COARSE_LOCATION`: Calculate local prayer times and detect your city/district automatically.
* `POST_NOTIFICATIONS`: Display user-configured prayer notifications and alarms.
* `SCHEDULE_EXACT_ALARM`: Trigger user-configured prayer reminders and alarm-clock alerts on time.
* `USE_FULL_SCREEN_INTENT`: Display the full-screen alarm UI over the lock screen strictly for user-configured *Alarm Clock* rules.
* `RECEIVE_BOOT_COMPLETED`: Reschedule user-configured alarms after device reboot.
* `INTERNET` / `ACCESS_NETWORK_STATE`: Fetch and update Diyanet prayer schedules.

## 4. Children's Privacy
The app does not require user accounts and does not knowingly collect personal information from children. Location access is optional; the app works fully with manual city/district selection if denied.

## 5. Independence Disclaimer
Vezir Namaz Vakti is an **independent application** and is not affiliated with or endorsed by the Presidency of Religious Affairs (Diyanet İşleri Başkanlığı). Prayer times are provided for informational purposes.

## 6. Changes
Any updates to this policy will be published on this page.
