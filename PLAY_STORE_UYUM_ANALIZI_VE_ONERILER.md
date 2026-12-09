# Vezir Namaz Vakti — Google Play Uyum Analizi ve Öneriler

**Analiz tarihi:** 9 Aralık 2026  
**Proje:** `D:\godlama\Vezir Namaz Vakti`  
**Referans playbook:** [mjmirza/app-store-compliance](https://github.com/mjmirza/app-store-compliance) — kural paketi `v2.5.7` (kaynakların en yenisi 4 Aralık 2026)  
**İnceleme yöntemi:** Playbook'un `agent-os/hooks/app-store-compliance-guard.sh` taraması + `docs/GOOGLE-PLAY.md`, `docs/PRE-SUBMISSION-CHECKLIST.md`, `data/rejection-patterns.json` ve proje kaynak kodunun manuel karşılaştırması.

> **Not:** Bu analiz mevcut proje dosyalarını değiştirmez. Yalnızca bu rapor dosyası eklenmiştir. Rapordaki öneriler hukuki danışmanlık değildir; özellikle KVKK/GDPR ve ticari statü konularında uzman görüşü alınmalıdır.

---

## 0. Yönetici Özeti

Uygulamanın teknik temeli güçlü:

- **Sıfır üçüncü taraf kütüphane** (yalnızca Android SDK), reklam yok, analitik/izleme SDK'sı yok.
- **Minimum izin seti**: yalnızca kaba konum, bildirim, tam zamanlı alarm, tam ekran bildirim, önyükleme ve internet.
- **HTTPS** kullanımı, çevrimdışı SQLite önbelleği, 81 il/ilçe varlığı.
- **Gizlilik politikası** yayında ve herkese açık: `https://github.com/devezir/vezir-namaz-vakti/blob/main/PRIVACY_POLICY.md`
- Play dışı self-update ve `REQUEST_INSTALL_PACKAGES` yalnızca `github` flavour'ında; Play manifestinde **yok** (doğrulandı).

Ancak **9 Aralık 2026 itibarıyla uygulama yayına hazır değil.** Playbook taraması `BLOCKED` verdi. Gerçek kritik engeller:

| # | Gerçek kritik engel | Durum |
|---|---|---|
| **K1** | `targetSdk 35` — Play'in yeni uygulamalar için zorunlu tuttuğu **API 36** altında. Otomatik reddedilir. | ❌ |
| **K2** | Release imzalama yapılandırılmamış; mevcut `.aab` imzasız. Play'e yüklenemez. | ❌ |
| **K3** | Data Safety + gizlilik politikası ile gerçek çalışma uyuşmuyor: `Geocoder` kaba konumu cihaz dışına (Google'a) gönderebilir; planda "paylaşılmıyor" deniyor. Ayrıca uygulama içinde gizlilik politikası bağlantısı yok. | ❌ |

> **Playbook guard sonucu:** `critical=2, high=4, medium=3`. Ancak 2 kritikten **biri yanlış pozitif**: `GOOGLE-PERM-BACKGROUND-LOCATION`, `LocationSyncHelper.java:15` yorumundaki `ACCESS_BACKGROUND_LOCATION` kelimesinden tetiklenmiş; manifestte bu izin **yok**. Gerçek kritik olan `GOOGLE-TARGET-API`.

**Tahmini efor:** Teknik düzeltmeler 1–2 gün, mağaza görselleri ve formlar 1 gün, yeni bireysel hesap için **14 günlük kapalı test** ayrıca planlanmalı.

---

## 1. İncelenen Proje ve Mevcut Durum

### 1.1 Teknik künye

| Alan | Değer | Dosya |
|---|---|---|
| Paket adı | `com.vezir.namazvakti` | `app/build.gradle:10` |
| `compileSdk` | 35 | `app/build.gradle:7` |
| `minSdk` | 21 | `app/build.gradle:11` |
| `targetSdk` | **35** | `app/build.gradle:12` |
| `versionCode` | 16 | `app/build.gradle:13` |
| `versionName` | `1.0.0-alpha.16` | `app/build.gradle:14` |
| AGP | 8.5.2 | `build.gradle:2` |
| Gradle | 8.9 | `gradle/wrapper/gradle-wrapper.properties:3` |
| R8 / küçültme | `minifyEnabled true`, `shrinkResources true` | `app/build.gradle:35-37` |
| Üçüncü taraf bağımlılık | Yok | `app/build.gradle:50-52` |
| Play AAB | `app/build/outputs/bundle/playRelease/app-play-release.aab` | mevcut |

### 1.2 Flavour ayrımı — doğru yapılmış

`play` flavour'ında `ENABLE_SELF_UPDATE=false`; `github` flavour'ında `true` (`app/build.gradle:22-31`).

- Play birleşik manifestinde `REQUEST_INSTALL_PACKAGES`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` ve `ApkFileProvider` **bulunmuyor** (doğrulandı: `app/build/intermediates/bundle_manifest/playRelease/.../AndroidManifest.xml`).
- `SettingsActivity` güncelleme butonunu yalnızca `UpdateChecker.isSelfUpdateEnabled()` true ise gösteriyor (`SettingsActivity.java:432`).
- Bu, Play'in "hostile downloader / self-update" politikası açısından **doğru** yaklaşım.

> **Öneri (opsiyonel sağlamlaştırma):** `UpdateChecker` sınıfı hâlâ `main` kaynak setinde. Play build'inde ölü kod olarak duruyor. Statik tarayıcıların ve incelemecilerin kafasını karıştırmamak için `UpdateChecker`'ı `src/github/java` altına taşıyıp Play tarafında hiç bulunmamasını sağlayabilirsiniz. Zorunlu değil; mevcut hâli policy ihlali değil.

---

## 2. Kritik Engeller — Yayından Önce Mutlaka Çözülmeli

### K1. `targetSdk 35` → en az 36 (otomatik red riski)

**Kanıt:**

- `app/build.gradle:7` → `compileSdk 35`
- `app/build.gradle:12` → `targetSdk 35`
- Birleşik Play manifesti: `android:targetSdkVersion="35"`

**Neden kritik:**

Playbook'un `GOOGLE-TARGET-API` kuralı (critical):

> "From 31 August 2026 that is API 36 or higher. Submissions below the threshold are rejected automatically."

31 Ağustos 2026 tarihli zorunluluk, 1 Kasım 2026'ya kadar uzatıldı. Bugün **9 Aralık 2026** olduğu için `targetSdk 35` ile yeni uygulama veya güncelleme gönderilemez.

**Düzeltme:**

1. `compileSdk 36` ve `targetSdk 36` yapın.
2. AGP'yi API 36'yı destekleyen sürüme yükseltin (en az **AGP 8.9.1+**; uyumlu Gradle, ör. **8.11.1+**). Güncel kararlı sürümleri tercih edin.
3. `minSdk 21` kalabilir.
4. Android 16 davranış değişikliklerini test edin:
   - edge-to-edge (API 35+ zorunlu) — `UiInsetsHelper` mevcut, yine de tüm ekranlarda doğrulayın,
   - predictive back,
   - büyük ekranlarda orientation/resizability davranışı,
   - bildirim ve tam ekran intent davranışı.
5. `.\gradlew.bat clean bundlePlayRelease` ile yeniden üretin ve birleşik manifestte `targetSdkVersion="36"` olduğunu doğrulayın.

**Doğrulama:**

```powershell
.\gradlew.bat clean bundlePlayRelease
Select-String -Path "app\build\intermediates\bundle_manifest\playRelease\processApplicationManifestPlayReleaseForBundle\AndroidManifest.xml" -Pattern "targetSdkVersion"
```

---

### K2. Release imzalama yapılandırılmamış — mevcut AAB imzasız

**Kanıt:**

- `app/build.gradle` içinde `signingConfigs` **yok**.
- `keystore.properties` **yok**.
- Mevcut `app-play-release.aab` içinde `META-INF/` imza girdisi **yok** (imzasız).

**Neden kritik:**

Play Console, yüklenen `.aab`'nin upload key ile imzalanmış olmasını ister. İmzasız paket yüklenemez. `PLAY_STORE_YAYIN_PLANI.md` Bölüm 1-B bu adımı doğru tarif ediyor; ancak **henüz uygulanmamış**.

**Düzeltme:**

1. Upload keystore oluşturun (plan dosyasındaki komut):
   ```powershell
   keytool -genkey -v -keystore vezir-upload.jks -keyalg RSA -keysize 2048 -validity 10000 -alias vezir
   ```
2. `keystore.properties` oluşturun (git'e **asla** eklemeyin; `.gitignore` zaten koruyor):
   ```properties
   storeFile=../vezir-upload.jks
   storePassword=...
   keyAlias=vezir
   keyPassword=...
   ```
3. `app/build.gradle` içine `signingConfigs.release` ekleyin ve `buildTypes.release` içinde `signingConfig signingConfigs.release` kullanın.
4. İlk yüklemede **Play App Signing**'i etkinleştirin; upload key ile app signing key'i ayrı tutun.
5. Keystore + şifrelerin yedeğini güvenli bir kasada saklayın. Upload key kaybı çözülebilir; app signing key kaybı ciddi sorundur.

**Doğrulama:**

```powershell
jarsigner -verify -verbose -certs app\build\outputs\bundle\playRelease\app-play-release.aab
```

> `jarsigner` yerine Play Console'un kendi doğrulaması da kullanılabilir; ancak yerelde imza olduğunu görmek için bu komut yeterlidir.

---

### K3. Data Safety + gizlilik politikası ile gerçek çalışma uyuşmuyor

Bu, playbook'un **"en sık Play red nedeni"** dediği `GOOGLE-DATASAFETY-MISMATCH` kuralıdır.

**Gerçek çalışma:**

1. `MainActivity` açılışta kaba konum ister (`MainActivity.java:332-337`).
2. `CoarseLocationProvider` son bilinen kaba konumu okur (`CoarseLocationProvider.java:49-57`).
3. `DiyanetLocationResolver`, koordinatı **Android `Geocoder`** ile il/ilçe adına çevirir (`DiyanetLocationResolver.java:44-49`).
4. Android `Geocoder`, Google Play Hizmetleri olan cihazlarda **ağ tabanlı** çalışabilir; yani yaklaşık koordinat cihaz dışına çıkabilir.
5. Diyanet API'sine yalnızca ilçe kodu gider (`ezanvakti.emushaf.net`), koordinat gitmez.

**Plan/Privacy Policy'deki çelişki:**

- `PLAY_STORE_YAYIN_PLANI.md:51` → "**Paylaşılıyor mu? Hayır** (üçüncü taraflarla paylaşılmaz)."
- `PRIVACY_POLICY.md:14` → "Konum bilginiz ... **üçüncü taraflarla paylaşılmaz**."
- `PRIVACY_POLICY.md:21` → Geocoder kullanıldığı yazıyor, ancak **Google'a iletilebileceği** açıkça yazmıyor.

`Geocoder` ağ tabanlıysa "paylaşılmıyor" beyanı yanlış olur. Bu, Data Safety formu ile runtime davranışının uyuşmaması demektir.

**İki çözüm seçeneği:**

#### Seçenek A — Geocoder'ı koru, beyanı düzelt (önerilen, daha az iş)

- Data Safety'de **Yaklaşık Konum** için:
  - **Toplanıyor:** Evet (cihaz dışına çıkıyor).
  - **Paylaşılıyor:** Evet — Google (Geocoder/Play Hizmetleri) ile, yalnızca adres çözümleme amacıyla.
  - **Amaç:** Uygulama işlevselliği.
  - **İsteğe bağlı:** Evet (manuel il/ilçe seçimi var).
  - **Geçici işleme (ephemeral):** Evet (uygulama konumu kendi sunucusunda saklamıyorsa).
  - **Aktarımda şifreleme:** Evet (HTTPS).
- `PRIVACY_POLICY.md`'yi güncelleyin:
  - "Yaklaşık konum, otomatik il/ilçe tespiti için Android `Geocoder`/Google Play Hizmetleri tarafından işlenebilir; bu amaç dışında kullanılmaz ve uygulama sunucusunda saklanmaz."
  - Üçüncü taraf listesine Google'ı ekleyin.
- Uygulama içine gizlilik politikası bağlantısı ekleyin (Ayarlar veya Sağlık ekranı).

#### Seçenek B — Geocoder'ı kaldır, tamamen cihaz içi kal

- `DiyanetLocationResolver` içindeki `Geocoder` çağrısını kaldırın.
- Otomatik konumda yalnızca koordinattan astronomik vakit hesaplayın; Diyanet ilçe eşleştirmesini kullanıcıya bırakın veya 81 il merkezi koordinatı içeren küçük bir çevrimdışı tablo ekleyin.
- Bu durumda Data Safety'de "konum toplanmıyor" demek savunulabilir hâle gelir (izin yine kullanılır; Data Safety "izin" değil "veri toplama" sorar).
- Privacy Policy'deki "paylaşılmıyor" ifadesi doğru olur.

> **Önerim:** Kısa vadede **Seçenek A**; uzun vadede "sıfır veri" konumlandırmasını güçlendirmek istiyorsanız **Seçenek B**. Hangi seçeneği seçerseniz seçin, Data Safety formu, gizlilik politikası ve gerçek kod **birebir aynı** olmalı.

**İlgili playbook kuralları:**

- `GOOGLE-DATASAFETY-MISMATCH` (critical)
- `GOOGLE-MISSING-PRIVACY-POLICY` (critical) — uygulama içi bağlantı eksik
- `ANDROID-USER-DATA-DISCLOSURE` (critical) — konum izni öncesi açıklama/onay akışı zayıf

---

## 3. Yüksek Öncelikli Bulgular

### H1. Yeni bireysel hesap için 12 tester / 14 gün kuralı

Playbook kuralı: `GOOGLE-12-TESTER-RULE`.

- 13 Kasım 2023 sonrası açılan **bireysel** hesaplar, production'a geçmeden önce **en az 12 tester** ile **14 kesintisiz gün** kapalı test yapmalı.
- Internal testing bu şartı **karşılamaz**; closed testing gerekir.
- Tester'ların 14 gün boyunca opt-in kalması gerekir; sayı düşerse süre etkilenir.
- Organizasyon hesabı bu kuraldan muaftır.

`PLAY_STORE_YAYIN_PLANI.md:107-109` "Closed Testing" diyor ancak **12 tester / 14 gün** detayı yok. Hesap türü de belirtilmemiş.

**Aksiyon:**

- [ ] Play Console hesabınızın **bireysel mi organizasyon mu** olduğunu netleştirin.
- [ ] Bireysel ise 12+ tester listesini şimdiden oluşturun ve 14 günlük pencereyi planlayın.
- [ ] Closed test'i internal test'ten ayrı yürütün.

---

### H2. `USE_FULL_SCREEN_INTENT` — beyan + "alarm uygulaması" çekirdek kullanım riski

**Mevcut durum:**

- İzin manifestte var (`app/src/main/AndroidManifest.xml:15`).
- Bildirimde `setFullScreenIntent(...)` + `CATEGORY_ALARM` kullanılıyor (`NotificationCompat.java:147-149`).
- Plan dosyasında Türkçe/İngilizce beyan metni hazır (`PLAY_STORE_YAYIN_PLANI.md:62-67`).

**Risk:**

Android 14+ itibarıyla Play, `USE_FULL_SCREEN_INTENT` iznini yalnızca **çekirdek işlevi çalar saat veya arama olan** uygulamalara tanıyor. Namaz vakti uygulaması, "çalar saat" özelliğini yeterince merkezî sunmazsa beyan reddedilebilir ve izin Android 14+ cihazlarda çalışmayabilir.

**Güçlendirme önerileri:**

- [ ] Play Console'da **App content → Full-screen intent** beyanını doldurun; plan dosyasındaki metni kullanın.
- [ ] Kısa bir **ekran kaydı** hazırlayın: kullanıcı "Çalar Saat Alarmı" kuralı oluşturuyor → kilit ekranında `AlarmRingActivity` açılıyor → "Kapat" / "5 dk Ertele" çalışıyor.
- [ ] Çalar saat kuralları için `AlarmManager.setExactAndAllowWhileIdle` yerine **`setAlarmClock()`** kullanmayı değerlendirin. `setAlarmClock`, sistem tarafından gerçek alarm olarak tanınır; tam zamanlı alarm için daha güçlü bir gerekçe sağlar ve durum çubuğunda alarm simgesi gösterir.
- [ ] Listeleme ve mağaza metninde "Çalar Saat / Alarm" özelliğini görünür bir çekirdek özellik olarak konumlandırın.
- [ ] İzin verilmezse uygulamanın çökmemesi ve normal bildirime düşmesi (mevcut davranış) korunmalı.

**İlgili kod:** `AlarmCompat.java:36-52` şu anda `setExactAndAllowWhileIdle` kullanıyor. `setAlarmClock` alternatifi ayrıca değerlendirilmeli.

---

### H3. IARC içerik derecelendirmesi ve hedef kitle

Playbook: `GOOGLE-UNRATED-APP-BANNED` (26 Ağustos 2026'dan itibaren derecelendirmesiz uygulama yayınlanamaz).

`PLAY_STORE_YAYIN_PLANI.md` içinde IARC anketi, hedef kitle, reklam beyanı ve "App access" bölümleri yok.

**Aksiyon:**

- [ ] Play Console → **App content → Content rating** IARC anketini doldurun.
  - Şiddet/cinsellik/uyuşturucu/kumar: yok.
  - Kullanıcı etkileşimi/UGC: yok.
  - Konum paylaşımı: Geocoder seçeneğine göre dürüst cevap verin.
  - Dijital satın alma: yok.
  - Reklam: yok.
- [ ] **Target audience**: Uygulama çocuklara yönelik değilse **13+** seçin. 13 yaş altı seçilirse Families/COPPA yükümlülükleri devreye girer; reklam olmadığı için risk düşük olsa da ek beyanlar gerekir.
- [ ] **Ads**: "Uygulama reklam içeriyor mu?" → **Hayır**.
- [ ] **App access**: "Tüm işlevler özel erişim olmadan kullanılabilir" → **Evet** (hesap yok).
- [ ] **Government apps**: **Hayır** (aşağıdaki Diyanet uyarısına dikkat).
- [ ] **News apps**: **Hayır**.

---

### H4. Mağaza listesi görselleri repoda yok

`PLAY_STORE_YAYIN_PLANI.md:98-101` gerekli görselleri listeliyor; ancak projede `512×512` ikon, `1024×500` feature graphic ve ekran görüntüleri **yok**.

**Aksiyon:**

- [ ] `512 × 512 px` PNG uygulama simgesi (şeffaflık desteklenir; Play kurallarına uygun).
- [ ] `1024 × 500 px` feature graphic (PNG/JPG).
- [ ] En az 2, ideal olarak 4–8 telefon ekran görüntüsü:
  - Ana ekran / karşılaştırma modu
  - Aylık İmsakiye
  - Bildirim & Alarm Merkezi
  - Ayarlar / Uygulama Sağlığı
  - Açık ve koyu tema
- [ ] Görseller **bu build'den** alınmalı; splash/login ekranı değil, gerçek uygulama ekranı olmalı.
- [ ] Cihaz çerçevesi, fiyat, "en iyi", "resmî" gibi iddialar kullanılmamalı.

---

### H5. `allowBackup="true"` — yedekleme filtresi yok

Playbook: `ANDROID-INSECURE-BACKUP` (high).

`app/src/main/AndroidManifest.xml:19` → `android:allowBackup="true"`.

Uygulama hassas kimlik bilgisi saklamıyor; ancak `SharedPreferences` içinde son konum (lat/lon) ve seçili il/ilçe, `SQLite` içinde vakit önbelleği var. Android otomatik yedeği bunları Google Drive'a taşıyabilir.

**Aksiyon (birini seçin):**

- En basit: `android:allowBackup="false"`.
- Veya `android:dataExtractionRules` / `android:fullBackupContent` ile yalnızca gerekli olmayan verileri hariç tutun.
- Gizlilik politikasında yedekleme davranışını belirtin.

> Not: `BOTH-SECURE-STORAGE` bulgusu `ThemeHelper.java:19` yorumundan tetiklenen bir **yanlış pozitif**; tema tercihi kimlik bilgisi değil. Yine de konumun düz `SharedPreferences`'ta tutulduğunu bilerek karar verin.

---

### H6. "Diyanet" adı, resmî izlenim ve API kaynağı

Uygulama adı ve açıklamasında "Diyanet" geçiyor; veri `ezanvakti.emushaf.net` üzerinden çekiliyor. Bu resmî bir Diyanet İşleri Başkanlığı servisi değilse:

- Play **Impersonation / Intellectual Property** politikası açısından "resmî uygulama" izlenimi doğurmamalı.
- Kullanıcı nezdinde yanıltıcı olmamalı.
- API'nin kullanım şartları ve telif durumu ayrıca kontrol edilmeli.

**Aksiyon:**

- [ ] Mağaza açıklamasına ve gizlilik politikasına şu tür bir feragat ekleyin:

  > "Vezir Namaz Vakti bağımsız bir uygulamadır. Diyanet İşleri Başkanlığı ile resmî bir bağlantısı yoktur. Vakitler bilgilendirme amaçlıdır; resmî vakitler için Diyanet kaynaklarına başvurun."

- [ ] Diyanet logosu/wordmark'ı kullanmayın.
- [ ] Review notes'a veri kaynağını ve bağımsızlığı yazın.
- [ ] "Diyanet ile birebir aynı", "en doğru", "kesin" gibi iddialardan kaçının.

---

### H7. Uygulama içinde gizlilik politikası bağlantısı yok

Playbook: `GOOGLE-MISSING-PRIVACY-POLICY` ve `BOTH-UNREACHABLE-METADATA-URL`.

- Play Console'a URL girilmiş olsa bile playbook, politikaya **uygulama içinden** erişilebilmesini istiyor.
- Kodda `privacy`/`gizlilik` bağlantısı yok (tarama doğruladı).

**Aksiyon:**

- [ ] `SettingsActivity` veya `HealthActivity` içine "Gizlilik Politikası" satırı ekleyin.
- [ ] `Intent.ACTION_VIEW` ile `https://github.com/devezir/vezir-namaz-vakti/blob/main/PRIVACY_POLICY.md` açın.
- [ ] URL'nin herkese açık ve erişilebilir olduğunu yayın boyunca doğrulayın (şu an erişilebilir).

---

### H8. Android developer verification / paket adı kaydı

Playbook, 30 Eylül 2026'dan itibaren her Play paket adının Play Console'da kayıtlı olmasını; Ocak 2027'den itibaren ise **Play dışı dağıtımların** da doğrulama kapsamına gireceğini söylüyor.

Sizin durumunuzda iki dağıtım var:

- Play `.aab` → Play Console kaydı.
- GitHub `.apk` (self-update) → Play dışı dağıtım; 2027'den itibaren Android developer verification kapsamına girebilir.

**Aksiyon:**

- [ ] Play Console'da `com.vezir.namazvakti` paketinin kayıtlı olduğunu doğrulayın.
- [ ] GitHub APK dağıtımı için developer verification / limited distribution gereksinimlerini takip edin.
- [ ] GitHub release sayfasında APK'nın imza parmak izini (SHA-256) yayınlayın; kullanıcılar doğrulayabilsin.

---

### H9. EEA/UK trader status beyanı (1 Şubat 2027)

Playbook: `GOOGLE-... trader status` (critical, 1 Şubat 2027).

Google Play varsayılan olarak birçok ülkeye dağıtım yapar. EEA/UK'ye dağıtım varsa:

- [ ] Play Console → **Manage account → Account details → About you** altında trader/non-trader beyanı verin.
- [ ] Trader iseniz her uygulama için self-certification, iletişim ve şartlar bağlantısı ekleyin.
- [ ] Beyanı güncel tutun; eksik beyan güncellemeleri bloke edebilir.

Dağıtımı yalnızca Türkiye ile sınırlandıracaksanız bile Play Console'daki ülke seçimini bilinçli yapın.

---

### H10. Konum izni ilk açılışta gerekçesiz isteniyor

`MainActivity.java:332-337` uygulama açılır açılmaz konum izni istiyor. Kullanıcı reddederse sonraki açılışta tekrar soruluyor.

Playbook/Google pre-review kontrolleri (27 Ekim 2026) konum izni akışlarını işaretleyebilir. Ayrıca kullanıcı deneyimi açısından kötü.

**Aksiyon:**

- [ ] İlk açılışta izin istemeyin.
- [ ] Kullanıcı "Konumumu kullan" veya "Otomatik konum" seçeneğine bastığında, önce kısa bir açıklama gösterin:
  - ne için kullanılacak,
  - cihazda mı işlenecek,
  - izin verilmezse manuel seçimle çalışacağı,
  - "Devam" / "Manuel seç" butonları.
- [ ] "Devam" sonrası sistem izin diyaloğunu açın.
- [ ] Reddedilirse bir daha otomatik sormayın; Health/Settings ekranından yönlendirin.

---

## 4. Orta / Düşük Öncelikli Bulgular

### O1. Erişilebilirlik — sabit renkler ve dokunma hedefleri

Guard bulguları:

- `ANDROID-ACCESSIBILITY-HIGHCONTRAST` — `widget_prayer_card.xml:30` çevresinde sabit hex renkler.
- `ANDROID-ACCESSIBILITY-SCANNER` — `AlarmRingActivity.java:103` çevresinde sabit boyutlar.

**Aksiyon:**

- [ ] Widget ve alarm ekranındaki renkleri `ThemeHelper` paletine / renk kaynaklarına bağlayın.
- [ ] Dokunma hedeflerinin en az `48dp × 48dp` olduğunu doğrulayın.
- [ ] TalkBack ile ana akışları test edin: vakit listesi, mod seçici, bildirim kuralı ekleme, alarm ekranı.
- [ ] Metin boyutlarının `sp` olduğundan emin olun (programatik `setTextSize` varsayılan olarak `sp` kullanır; yine de doğrulayın).

### O2. Android 16 / büyük ekran / katlanabilir uyumu

Nisan 2027'den itibaren Play, foldable'lar için Adaptive Tier 3 ve 3 foldable ekran görüntüsü istiyor. Uygulamada orientation lock veya `resizeableActivity=false` yok; bu iyi.

**Aksiyon:**

- [ ] Telefon, tablet ve foldable emülatörlerinde döndürme, katlama ve çoklu pencere testleri yapın.
- [ ] Döndürmede state kaybı olup olmadığını kontrol edin.
- [ ] Nisan 2027 için 1:1 iç ekran, 4:3 iç ekran ve 10:16 dış ekran görüntüleri planlayın.

### O3. Predictive back ve edge-to-edge

`targetSdk 36` ile birlikte predictive back ve edge-to-edge davranışları daha görünür olur.

**Aksiyon:**

- [ ] `UiInsetsHelper`'ın tüm Activity'lerde uygulandığını doğrulayın.
- [ ] Geri tuşu / gesture ile çıkışta beklenmeyen davranış olmadığını test edin.
- [ ] `AlarmRingActivity` tam ekran davranışını Android 14/15/16'da test edin.

### O4. Bildirim küçük ikonu

`NotificationCompat.java:137` sistem drawable'ı `android.R.drawable.ic_lock_idle_alarm` kullanıyor.

**Aksiyon:**

- [ ] Kendi tek renkli vector drawable küçük ikonunuzu kullanın. Sistem drawable'ları OEM'lere göre değişebilir ve Android'in bildirim tasarım rehberine uymayabilir.

### O5. `versionName` içinde `alpha`

`1.0.0-alpha.16` ilk production sürümü için uygun değil.

**Aksiyon:**

- [ ] Production için `versionName "1.0.0"`, uygun `versionCode` kullanın.
- [ ] `alpha` etiketini yalnızca test kanallarında bırakın.

### O6. TLS / cleartext

`minSdk 21` olduğu için TLS 1.2 varsayılan olarak kullanılabilir. `DiyanetHttpClient` HTTPS kullanıyor; cleartext trafik için özel bir izin/ayar yok (targetSdk 28+ varsayılanı cleartext kapalı).

**Aksiyon:**

- [ ] `android:usesCleartextTraffic="false"` açıkça belirtmek isterseniz ekleyin (zorunlu değil).
- [ ] Kritik uç noktalar için certificate pinning düşünüyorsanız, Diyanet uç noktasının sertifika rotasyonunu hesaba katın. Bu bir Play zorunluluğu değil, güvenlik sertleştirmesidir.

### O7. Playbook guard'ın yanlış pozitifleri

| Bulgu | Dosya | Neden yanlış pozitif | Öneri |
|---|---|---|---|
| `GOOGLE-PERM-BACKGROUND-LOCATION` (critical) | `LocationSyncHelper.java:15` | Yorumda `ACCESS_BACKGROUND_LOCATION` kelimesi geçiyor; yorum "istemeden" diyor. Manifestte izin yok. | Yorumu `arka plan konum izni kullanmadan` olarak yeniden yazın; guard tekrar çalıştırıldığında temiz görünür. |
| `BOTH-SECURE-STORAGE` (high) | `ThemeHelper.java:19` | Tema tercihi için `SharedPreferences`; kimlik bilgisi değil. | Yorumu sadeleştirin veya bulguyu bilinçli kabul edin. |
| `ANDROID-RUNTIME-PERMISSIONS` (high) | `CoarseLocationProvider.java:32` | Kodda izin kontrolü var; eksik olan ilk açılış gerekçesi. | H10'daki rationale akışını ekleyin. |

> Guard'ın "BLOCKED" demesi sizi yanıltmasın: gerçek kritik **targetSdk 35**. Diğer kritik, yorum kaynaklı yanlış pozitif.

---

## 5. Playbook Kontrol Listesi — Proje Durumu

| Playbook maddesi | Durum | Not |
|---|---|---|
| Data Safety formu runtime ile uyuşuyor | ❌ | Geocoder/konum paylaşımı düzeltilmeli (K3) |
| Her hassas izin için çekirdek kullanım + beyan | ⚠️ | Full-screen intent + exact alarm beyanları hazırlanmalı (H2) |
| Arka plan konum / all files / SMS / call log / accessibility yok | ✅ | Manifest temiz; guard'daki background location yanlış pozitif |
| Güncel target API | ❌ | 35 → 36 (K1) |
| 12 tester / 14 gün kapalı test | ❓ | Hesap türüne bağlı (H1) |
| Play Billing (varsa dijital ürün) | ✅ | Dijital satın alma yok |
| IARC içerik derecelendirmesi | ❌ | Yapılmalı (H3) |
| Mağaza metni uygulamayla uyuşuyor | ⚠️ | Diyanet/resmî izlenim feragati eklenmeli (H6) |
| Çocuklara yönelikse Families politikası | ✅/❓ | 13+ seçilirse N/A |
| Gizlilik politikası yayında + uygulama içinde | ⚠️ | Yayında; uygulama içi bağlantı yok (H7) |
| İzin gerekçesi / reddedilince çalışma | ⚠️ | Konum için iyileştirilmeli (H10) |
| Hesap silme akışı | ✅ | Hesap yok, N/A |
| Demo hesap | ✅ | Giriş yok, N/A |
| Mağaza görselleri | ❌ | Repoda yok (H4) |
| Play Console pre-review kontrolleri | ❓ | Yüklemeden önce çalıştırılmalı |
| Developer verification / paket kaydı | ❓ | Kontrol edilmeli (H8) |
| Trader status beyanı | ❓ | 1 Şubat 2027 (H9) |
| R8 / teknik kalite | ✅ | `minifyEnabled true` mevcut |
| Adaptive Tier 3 / foldable | ⏳ | Nisan 2027 için hazırlık |
| API 37 hazırlığı | ⏳ | 2027 için plan |

---

## 6. Data Safety Formu — Önerilen Cevaplar

Aşağıdaki tablo, **Geocoder'ı koruma (Seçenek A)** varsayımıyla hazırlanmıştır. Seçenek B'yi uygularsanız konum satırını "toplanmıyor" olarak değiştirin.

| Veri türü | Toplanıyor mu? | Paylaşılıyor mu? | Amaç | Not |
|---|---|---|---|---|
| Yaklaşık konum | **Evet** | **Evet — Google (Geocoder)** | Uygulama işlevselliği | İsteğe bağlı; manuel seçim var; geçici işlenir |
| Hassas konum | Hayır | Hayır | — | `ACCESS_FINE_LOCATION` yok |
| Kişisel bilgiler (ad, e-posta, telefon) | Hayır | Hayır | — | Hesap yok |
| Finansal bilgiler | Hayır | Hayır | — | — |
| Sağlık bilgileri | Hayır | Hayır | — | `HealthActivity` uygulama sağlığı; tıbbi veri değil |
| Mesajlar | Hayır | Hayır | — | — |
| Fotoğraf/video | Hayır | Hayır | — | — |
| Ses | Hayır | Hayır | — | Sistem zili çalınır; kayıt yok |
| Dosyalar ve belgeler | Hayır | Hayır | — | — |
| Takvim | Hayır | Hayır | — | — |
| Kişiler | Hayır | Hayır | — | — |
| Uygulama etkinliği | Hayır | Hayır | — | Analitik yok |
| Web gezintisi | Hayır | Hayır | — | — |
| Uygulama bilgisi ve performans | Hayır | Hayır | — | Crash/analitik SDK yok |
| Cihaz veya diğer kimlikler | Hayır | Hayır | — | Reklam kimliği/cihaz kimliği yok |
| Reklam kimliği | Hayır | Hayır | — | Reklam yok |

**Diğer sorular:**

- **Veriler aktarımda şifreleniyor mu?** Evet (HTTPS).
- **Kullanıcı verilerinin silinmesini isteyebilir mi?** Sunucuda veri yok; cihaz verisi uygulama verileri temizlenince/uninstall ile silinir. Formda "Hesap/sunucu kaydı yok" şeklinde açıklayın.
- **Veri toplama isteğe bağlı mı?** Konum için evet.
- **Çocuklara yönelik mi?** 13+ seçerseniz hayır.

> **Kritik:** Data Safety formu, `PRIVACY_POLICY.md` ve gerçek kod aynı hikâyeyi anlatmalı. Özellikle "üçüncü taraflarla paylaşılmaz" cümlesi Geocoder kullanılıyorsa düzeltilmeli.

---

## 7. İzin Beyanları — Tek Tek

| İzin | Tür | Play'de beyan gerekli mi? | Not |
|---|---|---|---|
| `INTERNET` | Normal | Hayır | Diyanet API |
| `ACCESS_NETWORK_STATE` | Normal | Hayır | Ağ durumu |
| `ACCESS_COARSE_LOCATION` | Runtime | Özel form yok; gerekçe/UX önemli | İsteğe bağlı; manuel seçim var |
| `RECEIVE_BOOT_COMPLETED` | Normal | Hayır | Alarmları yeniden kurar |
| `SCHEDULE_EXACT_ALARM` | Özel uygulama erişimi | Play beyan formu yok; çekirdek işlev gerekçesi | Alarm/hatırlatıcı çekirdek özellik |
| `POST_NOTIFICATIONS` | Runtime | Hayır | Health ekranından bağlamsal istek |
| `USE_FULL_SCREEN_INTENT` | Kısıtlı | **Evet — Play Console beyanı** | Alarm/arama çekirdek işlevi; video hazırlayın |
| `VIBRATE` | Normal | Hayır | Alarm titreşimi |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Kısıtlı | **Play build'inde yok** | Yalnızca GitHub flavour |
| `REQUEST_INSTALL_PACKAGES` | Kısıtlı | **Play build'inde yok** | Yalnızca GitHub flavour |

> Play birleşik manifestinde son iki izin yok; bu doğru. Yine de ileride flavour yapılandırması bozulursa Play'e sızabilir. CI'da bir kontrol ekleyin:
>
> ```powershell
> $m = Get-Content "app\build\intermediates\bundle_manifest\playRelease\processApplicationManifestPlayReleaseForBundle\AndroidManifest.xml" -Raw
> if ($m -match "REQUEST_INSTALL_PACKAGES|REQUEST_IGNORE_BATTERY_OPTIMIZATIONS") { throw "Play manifestinde GitHub izni var!" }
> ```

---

## 8. Mağaza Listesi (Store Listing) Kontrol Listesi

| Alan | Durum | Öneri |
|---|---|---|
| Uygulama adı | ✅ | "Vezir Namaz Vakti" (30 karakter sınırının altında) |
| Kısa açıklama (≤80) | ⚠️ | "sıfır kütüphaneli" geliştirici jargonu; kullanıcı faydasına odaklanın |
| Tam açıklama | ⚠️ | Diyanet/resmî feragati ekleyin; "en doğru/kesin" iddialarından kaçının |
| Uygulama simgesi 512×512 | ❌ | Repoda yok |
| Feature graphic 1024×500 | ❌ | Repoda yok |
| Telefon ekran görüntüleri | ❌ | Repoda yok; en az 2, ideal 4–8 |
| Kategori | ❓ | "Lifestyle" veya "Tools" |
| Etiketler | ❓ | Namaz, vakit, ezan, Diyanet; keyword stuffing yapmayın |
| İletişim e-postası | ❓ | Play Console zorunlu; GitHub issues tek başına yeterli değil |
| Gizlilik politikası URL | ✅ | Canlı ve erişilebilir |
| Uygulama içi gizlilik bağlantısı | ❌ | Ekleyin (H7) |
| Reklam beyanı | ✅ | Reklam yok |
| App access | ✅ | Hesap yok |
| İçerik derecelendirmesi | ❌ | IARC anketi |
| Hedef kitle | ❓ | 13+ önerilir |

**Kısa açıklama alternatifi:**

> "Reklamsız; Diyanet ve astronomik namaz vakitlerini yan yana karşılaştırın."

**Tam açıklama için önerilen ek metin:**

> "Vezir Namaz Vakti bağımsız bir uygulamadır. Diyanet İşleri Başkanlığı ile resmî bir bağlantısı yoktur. Vakitler bilgilendirme amaçlıdır; resmî vakitler için Diyanet kaynaklarına başvurun."

---

## 9. Bu Proje İçin Önemli Tarihler (Aralık 2026 itibarıyla)

Playbook'un deadline listesinden bu projeyi gerçekten ilgilendirenler:

| Tarih | Konu | Aksiyon |
|---|---|---|
| **31 Ağustos 2026 (uzatma 1 Kasım 2026)** | Play target API 36 zorunluluğu | `targetSdk 36`'ya geçin (K1) — **gecikmiş durumda** |
| **30 Eylül 2026** | Play paket adı kaydı / developer verification | `com.vezir.namazvakti` kaydını doğrulayın (H8) |
| **27 Ekim 2026** | Play Console pre-review kontrolleri | Yüklemeden önce çalıştırın |
| **1 Ocak 2027** | Android developer verification global rollout | GitHub APK dağıtımı için doğrulama/ kayıt (H8) |
| **27 Ocak 2027** | API 37 izin değişiklikleri (location button, contacts, FGS) | Gelecek sürüm planı; şimdilik izleme |
| **1 Şubat 2027** | EEA/UK trader status beyanı | Beyan verin (H9) |
| **1 Şubat 2027** | Play teknik kalite: R8 / memory / DEX eşikleri | R8 zaten açık; izleme |
| **1 Mart 2027** | EEA/UK trader bilgi gösterimi | Beyanı ve iletişim bilgilerini hazır tutun |
| **Nisan 2027** | Adaptive Tier 3 + 3 foldable ekran görüntüsü | Foldable testleri ve görseller (O2) |
| **Ağustos 2027** | API 37 hedefi (kesin gün yayınlanmadı) | 2027 planı |

> Bölgesel notlar: Avustralya'ya dağıtım yapacaksanız 10 Aralık 2026 APP 1.7–1.9 gizlilik politikası gereksinimlerini; AB'ye dağıtım yapacaksanız ürün sorumluluğu ve tüketici hukuku yükümlülüklerini ayrıca kontrol edin. Bu rapor hukuki danışmanlık değildir.

---

## 10. Uygulama Planı — Sıralı

### Faz 0 — Kararlar (yarım gün)

- [ ] Play hesabı: **bireysel** mi **organizasyon** mu? (12 tester kuralı buna bağlı)
- [ ] Hedef kitle: **13+** mı, yoksa 13 altı mı? (Families/COPPA yükü)
- [ ] Konum politikası: **Seçenek A (Geocoder + beyan)** mı, **Seçenek B (tamamen cihaz içi)** mi?
- [ ] Dağıtım ülkeleri: yalnızca Türkiye mi, EEA/UK/Avustralya dahil mi? (trader/APP yükleri)
- [ ] Diyanet API kullanım hakkı ve feragat metni.

### Faz 1 — Teknik engeller (1–2 gün)

- [ ] AGP/Gradle yükselt, `compileSdk 36` + `targetSdk 36`.
- [ ] Release `signingConfigs` + `keystore.properties`; imzalı AAB üret.
- [ ] `allowBackup` politikası.
- [ ] Uygulama içi gizlilik politikası bağlantısı.
- [ ] Konum izni rationale akışı.
- [ ] `USE_FULL_SCREEN_INTENT` için `setAlarmClock` değerlendirmesi ve alarm akışı testi.
- [ ] Android 16 / edge-to-edge / predictive back / foldable testleri.
- [ ] Play manifestinde GitHub izinleri olmadığını doğrula.

### Faz 2 — Play Console formları (yarım gün)

- [ ] Data Safety (Bölüm 6).
- [ ] Full-screen intent beyanı + video.
- [ ] IARC içerik derecelendirmesi.
- [ ] Target audience, ads, app access, government, news.
- [ ] Privacy policy URL + iletişim e-postası.
- [ ] Trader/non-trader beyanı (gerekiyorsa).
- [ ] Pre-review kontrolleri.

### Faz 3 — Mağaza görselleri (yarım–1 gün)

- [ ] 512×512 ikon.
- [ ] 1024×500 feature graphic.
- [ ] 4–8 telefon ekran görüntüsü (açık/koyu).
- [ ] Açıklama metinleri + feragat.

### Faz 4 — Test ve yayın

- [ ] Internal testing: imzalı AAB, kendi cihazında Play'den indirme testi.
- [ ] Closed testing: yeni bireysel hesap ise **12+ tester / 14 gün**.
- [ ] Production: `v1.0.0` etiketi, Play incelemesine gönderim.
- [ ] GitHub release: imzalı APK, SHA-256, sürüm notları.

---

## 11. Doğrulama Komutları

```powershell
# 1. Temiz release AAB
.\gradlew.bat clean bundlePlayRelease

# 2. targetSdk kontrolü
Select-String -Path "app\build\intermediates\bundle_manifest\playRelease\processApplicationManifestPlayReleaseForBundle\AndroidManifest.xml" -Pattern "targetSdkVersion"

# 3. Play manifestinde GitHub izinleri var mı?
$m = Get-Content "app\build\intermediates\bundle_manifest\playRelease\processApplicationManifestPlayReleaseForBundle\AndroidManifest.xml" -Raw
if ($m -match "REQUEST_INSTALL_PACKAGES|REQUEST_IGNORE_BATTERY_OPTIMIZATIONS") { throw "Play manifestinde GitHub izni var!" } else { "Play manifesti temiz." }

# 4. AAB imzası
jarsigner -verify -verbose -certs app\build\outputs\bundle\playRelease\app-play-release.aab

# 5. Lint
.\gradlew.bat lint

# 6. Playbook guard (Git Bash gerekir)
bash /c/Users/Vezir/AppData/Local/Temp/opencode/app-store-compliance/agent-os/hooks/app-store-compliance-guard.sh "/d/godlama/Vezir Namaz Vakti"
```

> Guard'ı çalıştırırken `python3` bulunamazsa Git Bash'te `python`'a yönlendiren bir shim kullanın veya Python'u `python3` komutuyla erişilebilir yapın. Windows'ta playbook, Git Bash öneriyor.

---

## 12. Sonuç

Vezir Namaz Vakti, "sıfır kütüphane + reklamsız + çevrimdışı" konumlandırmasıyla Play'de ayrışabilecek bir uygulama. Teknik borç az, gizlilik hikâyesi güçlü. Ancak **mevcut hâliyle gönderilirse `targetSdk 35` nedeniyle otomatik reddedilir**; ayrıca imzasız AAB ve Data Safety/gizlilik uyuşmazlığı yayını durdurur.

Öncelik sırası net:

1. **targetSdk 36 + AGP/Gradle yükseltmesi** (K1)
2. **Release imzalama** (K2)
3. **Data Safety + gizlilik politikası + uygulama içi bağlantı** (K3/H7)
4. **Full-screen intent beyanı + alarm akışı** (H2)
5. **12 tester / 14 gün + mağaza görselleri + IARC** (H1/H3/H4)
6. **Diyanet feragati + trader/verification + erişilebilirlik** (H6/H8/H9/O1)

Bu sırayla ilerlerseniz, Playbook'un "en sık red nedenleri" listesindeki ana kalemlerin tamamı kapatılmış olur.

---

## Ek A — Playbook Guard Çıktısı (Özet)

**Komut:** `agent-os/hooks/app-store-compliance-guard.sh "/d/godlama/Vezir Namaz Vakti"`  
**Kural paketi:** v2.5.7  
**Sonuç:** `BLOCKED` — `critical=2, high=4, medium=3`

| Önem | Kural | Dosya | Gerçek mi? |
|---|---|---|---|
| CRITICAL | `GOOGLE-PERM-BACKGROUND-LOCATION` | `LocationSyncHelper.java:15` | ❌ Yanlış pozitif (yorum) |
| CRITICAL | `GOOGLE-TARGET-API` | `app/build.gradle:12` | ✅ Gerçek |
| HIGH | `GOOGLE-MISSING-PRIVACY-POLICY` | — | ✅ Gerçek (uygulama içi bağlantı yok) |
| HIGH | `BOTH-SECURE-STORAGE` | `ThemeHelper.java:19` | ❌ Yanlış pozitif (tema tercihi) |
| HIGH | `ANDROID-INSECURE-BACKUP` | `AndroidManifest.xml:19` | ✅ Gerçek |
| HIGH | `ANDROID-RUNTIME-PERMISSIONS` | `CoarseLocationProvider.java:32` | ⚠️ Kısmen (izin kontrolü var, rationale eksik) |
| MEDIUM | `ANDROID-ACCESSIBILITY-HIGHCONTRAST` | `widget_prayer_card.xml:30` | ✅ Gerçek |
| MEDIUM | `ANDROID-ACCESSIBILITY-SCANNER` | `AlarmRingActivity.java:103` | ✅ Gerçek |
| MEDIUM | `GOOGLE-12-TESTER-RULE` | — | ❓ Hesap türüne bağlı |

**Guard'ın göremediği manuel kontroller:** gerçek Data Safety–runtime uyuşması, tam ekran intent beyanı, IARC, mağaza görselleri, trader status, hesap türü. Bu raporun geri kalanı bu boşluğu dolduruyor.

---

## Ek B — Kaynaklar

- Playbook ana sayfa: https://github.com/mjmirza/app-store-compliance
- Google Play red haritası: https://github.com/mjmirza/app-store-compliance/blob/main/docs/GOOGLE-PLAY.md
- Yayın öncesi kontrol listesi: https://github.com/mjmirza/app-store-compliance/blob/main/docs/PRE-SUBMISSION-CHECKLIST.md
- Red kalıpları verisi: https://github.com/mjmirza/app-store-compliance/blob/main/data/rejection-patterns.json
- Google Play target API: https://developer.android.com/google/play/requirements/target-sdk
- Google Play Data Safety: https://support.google.com/googleplay/android-developer/answer/10787469
- Google Play full-screen intent: https://support.google.com/googleplay/android-developer/answer/13392821
- Google Play izinler ve API'ler: https://support.google.com/googleplay/android-developer/answer/9888170
- Google Play 12 tester kuralı: https://support.google.com/googleplay/android-developer/answer/14151465
- Google Play trader status: https://support.google.com/googleplay/android-developer/answer/17594752
- Android developer verification: https://developer.android.com/developer-verification
- Proje gizlilik politikası: https://github.com/devezir/vezir-namaz-vakti/blob/main/PRIVACY_POLICY.md
