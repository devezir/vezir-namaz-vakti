# Vezir Namaz Vakti — Google Play Store İlk Yayın Planı

Bu doküman, **Vezir Namaz Vakti** (`play` flavour) uygulamasının Google Play Store'a ilk kez yüklenmesi için gereken tüm teknik adımları, Play Console formlarına doğrudan kopyalanabilecek beyan metinlerini ve kontrol listesini içerir.

---

## 1. Yayın Öncesi Teknik Hazırlık

### A. Gizlilik Politikası (Tamamlandı)
* [PRIVACY_POLICY.md](PRIVACY_POLICY.md) dosyası repoda hazır.
* **Play Console'a girilecek canlı URL:**  
  `https://github.com/devezir/vezir-namaz-vakti/blob/main/PRIVACY_POLICY.md`  
  *(Not: Repo `Public` olduğu için bu bağlantı herkese açıktır ve Play Store botları tarafından doğrudan okunabilir.)*

### B. Release İmzalama Anahtarı (Keystore) Oluşturma
> **Kritik Uyarı:** `.keystore` / `.jks` ve `keystore.properties` dosyaları `.gitignore` ile korunmaktadır; **asla GitHub'a yüklenmemelidir.** Anahtar yedeğini güvenli bir yerde (şifre yöneticisi / bulut kasa) saklayın.

1. Tek seferlik `upload-keystore.jks` oluşturma komutu:
   ```powershell
   keytool -genkey -v -keystore vezir-upload.jks -keyalg RSA -keysize 2048 -validity 10000 -alias vezir
   ```
2. `app/build.gradle` içine `signingConfigs.release` (değerleri `keystore.properties` dosyasından okuyacak şekilde) eklenir.
3. İlk Play Store yüklemesinde **Play App Signing** otomatik aktif olur.

### C. Release Derleme & R8 (`minifyEnabled true`) Doğrulaması
1. **Play Store paketi (`.aab`):**
   ```powershell
   .\gradlew.bat bundlePlayRelease
   ```
   Çıktı: `app/build/outputs/bundle/playRelease/app-play-release.aab`
2. **GitHub paketi (imzalı `.apk`):**
   ```powershell
   .\gradlew.bat assembleGithubRelease
   ```
   Çıktı: `app/build/outputs/apk/github/release/app-github-release.apk`
3. **Release testi kontrol listesi:**
   * Açılışta çökme yok, ana ekran vakitleri doğru görünüyor.
   * Diyanet senkronizasyonu (`ezanvakti.emushaf.net`) R8 sonrası `org.json` alan adlarıyla sorunsuz çalışıyor.
   * Bildirim & Alarm Merkezi kural ekleme/düzenleme ve `AlarmRingActivity` çalar saat alarmı çalışıyor.
   * 4x1 ve 4x2 widget'lar ana ekrana eklenip güncelleniyor.

---

## 2. Play Console — Data Safety (Veri Güvenliği) Formu

Aşağıdaki Data Safety beyanları uygulamanın gerçek çalışma şekli ve [PRIVACY_POLICY.md](PRIVACY_POLICY.md) ile birebir uyumlu olacak şekilde hazırlanmıştır:

* **Uygulamanız gerekli kullanıcı verilerinden herhangi birini topluyor veya paylaşıyor mu?**
  * **Yaklaşık Konum (Approximate Location):**
    * **Toplanıyor mu?** **Evet** (otomatik ilçe eşleştirme sırasında cihaz dışına Android `Geocoder` / Google Play Hizmetleri'ne geçici olarak iletilebilir).
    * **Paylaşılıyor mu?** **Evet — Google (Android `Geocoder` / Google Play Hizmetleri)** ile yalnızca adres/ilçe çözümleme amacıyla.
    * **Kullanım amacı:** Uygulama işlevselliği (konuma göre namaz vakti hesaplama ve ilçe tespiti).
    * **Geçici işleme (Ephemeral):** **Evet** (geliştirici sunucusunda saklanmaz).
    * **İsteğe bağlı mı?** **Evet** (kullanıcı izin vermeden manuel il/ilçe seçerek kullanabilir).
  * **Diğer tüm kategoriler** (Kişisel bilgiler, Finans, Sağlık, Fotoğraf, Kişiler, Reklam Kimliği, Cihaz/Uygulama etkinliği vb.): **Hayır (Toplanmaz / Paylaşılmaz)**.
* **Veriler şifreli olarak mı aktarılıyor?** **Evet** (HTTPS).
* **Kullanıcılar verilerinin silinmesini isteyebilir mi?** Hesap/sunucu kaydı olmadığı için uygulanmaz (uygulama verileri cihazdan silindiğinde tüm yerel ayarlar silinir).

---

## 3. Play Console — Hassas İzin Beyanları (Kopyala-Yapıştır Metinler)

### A. `USE_FULL_SCREEN_INTENT` (Tam Ekran Bildirim İzni)
**Türkçe:**
> Uygulama, kullanıcının kendi isteğiyle "Bildirim & Alarm Merkezi" üzerinden kurduğu "Çalar Saat Alarmı" kuralları için (ör. İmsak/Sabah namazına uyanma alarmı) kilit ekranı üzerinde çalar saat ekranını (`AlarmRingActivity`) göstermek amacıyla bu izni kullanır. Varsayılan olarak hiçbir alarm kurulu değildir; yalnızca kullanıcı çalar saat türünü seçtiğinde tetiklenir.

**English (Play Console):**
> This app uses `USE_FULL_SCREEN_INTENT` solely to display a full-screen alarm clock interface (`AlarmRingActivity`) over the lock screen for user-configured "Alarm Clock" prayer reminders (e.g., Fajr wake-up alarm). No alarms are enabled by default; the full-screen intent is triggered only when the user explicitly creates an Alarm Clock rule.

### B. `SCHEDULE_EXACT_ALARM` (Tam Zamanlı Alarm İzni)
**Türkçe:**
> Uygulama, kullanıcının namaz vakitleri için tanımladığı hatırlatıcı ve çalar saat alarmlarını tam dakikasında tetiklemek için bu izni kullanır. İzin verilmezse uygulama çökmez, sistemin izin verdiği yaklaşık zamanlamaya geçer.

**English (Play Console):**
> Used to trigger user-configured prayer time reminders and alarm-clock alerts at the exact scheduled minute. If permission is not granted, the app gracefully degrades to inexact alarms without crashing.

### C. `ACCESS_COARSE_LOCATION` (Yaklaşık Konum)
*(Hassas konum `ACCESS_FINE_LOCATION` ve arka plan konumu `ACCESS_BACKGROUND_LOCATION` kullanılmamaktadır.)*
**Türkçe:**
> Yalnızca kullanıcının bulunduğu şehre göre astronomik namaz vakitlerini hesaplamak ve Diyanet ilçe kodunu otomatik eşleştirmek için kullanılır. İzin verilmezse kullanıcı Ayarlar'dan 81 il/ilçe listesinden manuel seçim yapabilir.

**English (Play Console):**
> Used solely to calculate local astronomical prayer times and automatically match the user's city/district. If denied, the user can manually choose any city and district offline from the settings screen.

---

## 4. Mağaza Sayfası (Store Listing) Kontrol Listesi

* **Uygulama Adı:** Vezir Namaz Vakti
* **İletişim E-postası (Play Console):** `devezir88@gmail.com`
* **Kısa Açıklama (max 80 karakter):**  
  `Reklamsız; Diyanet ve astronomik vakitleri yan yana karşılaştırın.`
* **Bağımsızlık Feragati (Açıklamaya Mutlaka Ekleyin):**  
  `Vezir Namaz Vakti bağımsız bir uygulamadır. Diyanet İşleri Başkanlığı ile resmî bir bağlantısı yoktur. Vakitler bilgilendirme amaçlıdır.`
* **IARC & Konsol Beyanları:**
  * **İçerik Derecelendirmesi (IARC):** Şiddet/cinsellik/kumar/UGC/reklam/satın alma yok.
  * **Hedef Kitle:** `13+` (çocuklara yönelik değil).
  * **Reklamlar:** Hayır. **App Access:** Tüm işlevler giriş/hesap olmadan kullanılabilir (Evet).
  * **Government / News Apps:** Hayır.
* **Tam Açıklama Özeti:**
  * Matematiksel (MWL 18°/17°) ve Diyanet vakitlerini yan yana karşılaştırma
  * Çevrimdışı 81 il/ilçe seçimi ve 30 günlük Diyanet önbelleği + Aylık İmsakiye
  * Kural tabanlı Bildirim & Alarm Merkezi (önce/sonra dk, sessiz/sesli/çalar saat, gün filtresi)
  * İşrak, Duha, Zeval, İsfirar-ı Şems, Şer'î Gece Yarısı, Teheccüd ve açıklamaları
  * 4x1 Şerit ve 4x2 Günlük Kart Ana Ekran Araçları (Widget) + Açık/Koyu tema
  * Reklamsız, izleyici SDK'sız, düşük boyutlu saf Java mimarisi
* **Gerekli Görseller (Play Console):**
  1. Uygulama Simgesi: `512 × 512 px` PNG
  2. Özellik Grafiği (Feature Graphic): `1024 × 500 px` PNG/JPG
  3. Telefon Ekran Görüntüleri: En az 2–4 adet (Ana Ekran, Aylık İmsakiye, Bildirim Merkezi, Ayarlar — hem açık hem koyu moddan)

---

## 5. Yayın Kanalları Sırası (Endüstri Standardı)

1. **Internal Testing (Dahili Test):** `.aab` yüklenir, kendi cihazında Play Store indirmesi test edilir.
2. **Closed Testing (Kapalı Test — Yeni Bireysel Hesaplar İçin):** 13 Kasım 2023 sonrası açılan bireysel hesaplarda Production öncesi **en az 12 test kullanıcısı** ile **14 kesintisiz gün** kapalı test zorunludur (Internal testing sayılmaz; organizasyon hesapları muaftır).
3. **Production (Üretim):** `versionName "1.0.0"` ile sürüm etiketi (`v1.0.0`) GitHub'da yayınlanır ve Play Console'da incelemeye gönderilir.
4. **Play Manifest Güvenlik Kontrolü:**
   ```powershell
   $m = Get-Content "app\build\intermediates\packaged_manifests\playRelease\processPlayReleaseManifestForPackage\AndroidManifest.xml" -Raw
   if ($m -match "REQUEST_INSTALL_PACKAGES|REQUEST_IGNORE_BATTERY_OPTIMIZATIONS") { throw "Play manifestinde GitHub izni var!" }
   ```
