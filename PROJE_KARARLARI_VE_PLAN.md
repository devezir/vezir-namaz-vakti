# Vezir Namaz Vakti — Proje Kararları, Mimari ve Yol Haritası

Bu doküman, **Vezir Namaz Vakti** Android uygulaması için analiz ve planlama aşamasında alınan tüm teknik, işlevsel ve dağıtım kararlarını içerir.

---

## 1. Proje Kimliği ve Temel Kısıtlar

* **Uygulama Adı:** Vezir Namaz Vakti
* **Teknoloji Yığını:** %100 Saf Java + Android SDK (**Sıfır Harici Kütüphane**).
  * `androidx`, `appcompat`, `retrofit`, `okhttp`, `gson`, `room`, `workmanager` veya `kotlin-stdlib` gibi hiçbir üçüncü parti bağımlılık eklenmeyecektir.
  * JSON ayrıştırma için yerleşik `org.json`, veritabanı için `SQLiteOpenHelper`, ağ istekleri için `HttpURLConnection` kullanılacaktır.
* **Kapsam Dışı Tutulanlar (Bloat Önleme):**
  * Kıble pusulası (ayrı bir paket/uygulama olarak geliştirilecek, bu projeyle karıştırılmayacak).
  * Ayet, hadis, Kuran vb. içerik eklentileri (APK boyutunu düşük ve uygulamayı odaklı tutmak için eklenmeyecek).

---

## 2. Platform, Uyumluluk ve Dağıtım Stratejisi (Seçenek 1)

* **Hedef:** Google Play Store üzerinden dağıtım + maksimum cihaz uyumluluğu.
* **Play Store + Saf Çekirdek Yaklaşımı:**
  * **Play Store Ana Paketi (`.aab`):** Güncel `targetSdk` (Google Play zorunluluklarına uygun Android 14/15/16+) ve modern Android Gradle Plugin'in desteklediği en düşük `minSdk` (API 19 / Android 4.4 veya API 21 / Android 5.0) ile derlenecektir.
  * **Legacy (Android 2.2 – 4.4) Desteği:** İş mantığı ve astronomik hesaplama motoru (`domain/` katmanı) Android'den tamamen bağımsız Saf Java olarak yazılacağı için, istenirse aynı çekirdek üzerinden Android 2.2 (API 8) uyumlu ayrı bir *Legacy APK* derlenebilir.
* **Eski Cihazlarda HTTPS / TLS Çözümü (Sunucusuz):**
  * **Android 4.1 – 4.4 (API 16 – 19):** Kod içinde `SSLSocketFactory` sarmalayıcısı ile sistemdeki TLS 1.2 desteği aktifleştirilir.
  * **Android 2.2 – 4.0 (API 8 – 15):** İşletim sisteminde TLS 1.2 fiziksel olarak bulunmadığından **Graceful Degradation (Zarif Gerileme)** uygulanır; uygulama çökmez, otomatik olarak çevrimdışı **Matematiksel Hesaplama** modunda çalışır ve kullanıcıya cihaz sürümü nedeniyle Diyanet sunucusuna bağlanılamadığı bilgisi verilir.

---

## 3. Konum ve Veri Kaynakları

### A. Konum İzni (Kaba Konum)
* Yalnızca `ACCESS_COARSE_LOCATION` (Yaklaşık Konum) izni istenir; GPS (`ACCESS_FINE_LOCATION`) istenmez.
* Konum izni verilmezse veya kapalıysa **manuel İl / İlçe seçimi** ile tam işlevsellik sağlanır.

### B. Diyanet Veri Çekimi ve Önbellek
* Konuma göre (veya seçilen İl/İlçe üzerinden) Türkiye Diyanet vakitleri çekilir.
* Tek seferde çekilebilecek **maksimum zaman aralığı** (aylık / yıllık) çekilerek yerel **SQLite** veritabanına kaydedilir; böylece internet bağlantısı olmadan uzun süre çalışabilir.
* Diyanet kaynak yapısının değişme ihtimaline karşı ağ ve ayrıştırma katmanı soyut (`DiyanetParser` arayüzü) tutulur.

---

## 4. Matematiksel Hesaplama ve Karşılaştırma Modu

* **Hesaplama Yöntemi:** Yalnızca **MWL (Müslüman Dünya Birliği)** yöntemi (**Fecir: 18°, Yatsı: 17°**) kullanılacaktır.
  * Diyanet'in temel astronomik açıları da 18° / 17° olduğu için Türkiye vakitleriyle en uyumlu baz sonucu verir; aradaki farklar Diyanet'in resmi temkin sürelerinden kaynaklanır.
  * Caferi / Şii ve diğer uluslararası yöntemler kapsam dışıdır.
* **İkindi Vakti:** İlk sürümde Türkiye'deki ezan vaktiyle birebir uyumlu olan **Standart / Diyanet Uyumlu (`1x` gölge)** hesabı sabit olarak kullanılacaktır.
* **Üçlü Görünüm Modu:** Kullanıcı ana ekranda/ayarlarda şu üç moddan birini seçebilir:
  1. **Sadece Matematiksel Vakitler**
  2. **Sadece Diyanet Vakitleri**
  3. **İkisi Birden (Karşılaştırma Modu):** Her vaktin yanında hem matematiksel hem Diyanet saati ve aradaki dakika farkı (örn. `+3 dk`, `-5 dk`) gösterilir.

---

## 5. Ek Vakitler Özelliği

* Ayarlarda tek bir **"Ek Vakitleri Göster (Evet / Hayır)"** seçeneği bulunacaktır.
* **Kapalıyken (Varsayılan veya sade görünüm):** İmsak, Güneş, Öğle, İkindi, Akşam, Yatsı.
* **Açıkken Gösterilecek Ek Bilgiler:**
  * **İşrak (Kerahat Sonu):** Güneş doğuşundan ~45 dk sonrası.
  * **Duha (Kuşluk) Vakti:** İşrak ile Zeval arası.
  * **Zeval (Öğle Kerahati):** Öğleden ~45 dk öncesi.
  * **İsfirar-ı Şems (Akşam Kerahati):** Güneş batımına ~45 dk kala.
  * **Gece Yarısı & Teheccüd (Seher):** Akşam–İmsak arasının ortası ve son 1/3 başlangıcı.
  * **Hicri Tarih & Gündüz/Gece Süresi.**

---

## 6. Uygulama Sağlığı (App Health) Modülü

Kullanıcının vakit bildirimlerini ve alarmlarını sorunsuz alabilmesi için özel bir **Uygulama Sağlığı** ekranı yer alacaktır:
* **Pil Optimizasyonu (Doze Mode - API 23+):** Muafiyet durumu kontrolü ve tek dokunuşla ayar yönlendirmesi.
* **Tam Zamanlı Alarm İzni (`SCHEDULE_EXACT_ALARM` - API 31+):** Vakit alarmlarının gecikmemesi için kontrol.
* **Bildirim İzni (`POST_NOTIFICATIONS` - API 33+):** İzin durumu kontrolü.
* **Üreticiye Özel Pil Rehberi:** `Build.MANUFACTURER` tespit edilerek Xiaomi, Samsung, Huawei vb. cihazlarda arka plan/otomatik başlatma adımlarının gösterilmesi.
* **Çevrimdışı Veri Sağlığı:** Diyanet önbelleğinde kaç günlük veri kaldığının gösterimi.
* **Eğitici Açıklamalar:** Her maddenin altında *"Neden gerekli?"* başlığıyla sade, anlaşılır açıklamalar.

---

## 7. Endüstri Standardında Katmanlı Mimari

Sıfır kütüphane kuralı korunarak **Clean Architecture / Katmanlı Mimari** uygulanacaktır:

```text
com.vezir.namazvakti/
├── domain/                  # Saf Java (Android bağımlılığı YOK - %100 birim test edilebilir)
│   ├── model/               # PrayerTimes, PrayerComparison, ExtraTimes, LocationCoord, HealthStatus
│   ├── calc/                # AstronomicalCalculator (MWL 18°/17°), ExtraTimesCalculator
│   └── repository/          # PrayerRepository, LocationProvider (Interface'ler)
├── data/                    # Veri kaynakları ve yerel önbellek
│   ├── remote/              # DiyanetHttpClient (HttpURLConnection + TLS1.2 Compat), DiyanetParser (org.json)
│   ├── local/               # PrayerDbHelper (SQLiteOpenHelper), AppPrefs (SharedPreferences)
│   └── location/            # CoarseLocationProvider (LocationManager - NETWORK/PASSIVE)
├── platform/                # Android sürüm uyumluluğu ve sistem servisleri
│   ├── compat/              # AlarmCompat, NotificationCompat, BatteryCompat, TlsCompat
│   └── receiver/            # AlarmReceiver, BootCompletedReceiver, TimezoneChangedReceiver
└── ui/                      # Hafif Activity tabanlı sunum katmanı
    ├── main/                # MainActivity (Vakitler, Mod seçici, Geri sayım)
    ├── settings/            # SettingsActivity (Görünüm modu, Ek vakitler, İl/İlçe seçimi)
    └── health/              # HealthActivity (Uygulama Sağlığı ve Pil Rehberi)
```

---

## 8. GitHub Repository Açma ve Yönetim Planı

Projenin açık/düzenli kaynak yönetimi ve sürüm takibi için GitHub planı:

1. **Repo Adı ve Görünürlük:**
   * Repo adı: `vezir-namaz-vakti`
   * Görünürlük: Başlangıçta `Private` (Play Store yayını öncesi veya açık kaynak istenirse `Public`).
2. **Temel Dosyalar:**
   * `.gitignore`: Standart Android/Gradle/IDE kalıpları (`.gradle/`, `build/`, `local.properties`, `*.keystore`, `*.jks`, `.idea/`). *İmza anahtarları (keystore) kesinlikle repoya eklenmeyecek.*
   * `README.md`: Projenin amacı, sıfır kütüphane mimarisi, derleme adımları.
   * `LICENSE`: Proje açık kaynak olacaksa MIT/GPL-3.0, kapalı kalacaksa lisansız/özel.
3. **Dal (Branch) Stratejisi:**
   * `main`: Sadece Play Store'a çıkmaya hazır, test edilmiş kararlı sürümler (Semantic Versioning etiketleri: `v1.0.0`, `v1.1.0`).
   * `develop`: Aktif geliştirme ve entegrasyon dalı.
   * `feature/<ozellik-adi>`: Her modül için izole geliştirme dalları (ör. `feature/astronomical-calc`, `feature/diyanet-sync`, `feature/app-health`).
4. **Sürümleme ve CI (Opsiyonel):**
   * İlerleyen aşamada GitHub Actions ile her `push` veya `PR` sonrası `domain/` birim testlerini ve Gradle release derlemesini otomatik doğrulayan hafif bir workflow eklenebilir.

---

## 9. Düşünülenler / İleri Sürüm Listesi (Backlog)

Şimdilik uygulamaya eklenmeyecek, ancak ileride değerlendirilmek üzere kenarda tutulan özellikler:

* **İkindi Vakti Mezhep Seçeneği (Standart `1x` vs Hanefi `2x`):**
  * *Not:* Eklendiği takdirde kullanıcıların kafasını karıştırmamak için ayar ekranında mutlaka **çok detaylı, sade ve örnekli bir açıklama** (Türkiye'de Diyanet ezanının `1x` / Şafii vaktine göre okunduğu, Hanefi `2x` vaktinin neden ~30-50 dk daha geç olduğu ve ne zaman tercih edildiği) ile birlikte sunulacaktır.
* **Namaz Vaktinde Otomatik Sessize Alma (Ters Yön DND):**
  * Kullanıcının seçtiği vakitlerde telefonu otomatik olarak belirlenen süre boyunca (ör. 20 dk) sessize / Rahatsız Etme moduna alıp süre bitince geri açma özelliği (`ACCESS_NOTIFICATION_POLICY` izni gerektirir).

---

## 10. Uygulama Yol Haritası (Fazlar)

1. **Faz 1 — Repo & İskelet:** GitHub reposunun açılması, sıfır kütüphaneli Android Gradle projesinin ve paket yapısının (`domain`, `data`, `platform`, `ui`) kurulması.
2. **Faz 2 — Saf Java Çekirdeği (`domain/`):** MWL (18°/17°) astronomik hesaplama motoru, ek vakit hesaplayıcı ve fark hesaplama mantığının yazılması + saf Java birim testleri.
3. **Faz 3 — Veri Katmanı (`data/`):** `CoarseLocationProvider`, `PrayerDbHelper` (SQLite) ve Diyanet veri çekme/ayrıştırma modülünün kurulması.
4. **Faz 4 — Platform & Sağlık (`platform/`):** API uyumluluk (`Compat`) sınıfları, alarmlar, bildirimler ve **Uygulama Sağlığı** kontrolleri.
5. **Faz 5 — Arayüz & Play Store Hazırlığı (`ui/`):** Hafif, sade arayüz ekranları, AAB imzalama ve Play Store testleri.
