# Vezir Namaz Vakti

Sıfır harici kütüphane (`%100 Saf Java + Android SDK`) ile geliştirilen, düşük boyutlu, çevrimdışı çalışabilen ve **Matematiksel (MWL) vs. Diyanet** vakit karşılaştırması sunan Android namaz vakti uygulaması.

## Temel Özellikler
- **Sıfır Kütüphane:** `androidx`, `appcompat`, `gson`, `retrofit` vb. hiçbir üçüncü parti bağımlılık içermez.
- **Yaklaşık Konum:** Yalnızca `ACCESS_COARSE_LOCATION` kullanır; konum izni olmadan manuel İl/İlçe seçimi ile de çalışır.
- **Üçlü Görünüm Modu:**
  1. Sadece Matematiksel Vakitler (MWL: Fecir 18°, Yatsı 17°, Standart `1x` İkindi)
  2. Sadece Diyanet Vakitleri (SQLite önbellekli)
  3. Karşılaştırma Modu (İki vakti ve aradaki dakika farkını yan yana gösterim)
- **Ek Vakitler:** Ayarlardan açılıp kapatılabilen İşrak, Duha, Zeval, İsfirar-ı Şems, Gece Yarısı, Teheccüd ve Hicri Tarih bilgileri.
- **Uygulama Sağlığı:** Pil optimizasyonu, tam zamanlı alarm, bildirim izni kontrolleri ve *"Neden gerekli?"* açıklamaları.

## Mimari
- `domain/` — Saf Java çekirdek (Android bağımlılığı yoktur)
- `data/` — Diyanet ağ/JSON istemcisi, SQLite önbellek ve kaba konum sağlayıcı
- `platform/` — API uyumluluk (`Compat`) katmanı ve sistem alıcıları (`Receiver`)
- `ui/` — Hafif `Activity` tabanlı kullanıcı arayüzü

Detaylı proje kararları için [PROJE_KARARLARI_VE_PLAN.md](PROJE_KARARLARI_VE_PLAN.md) dosyasına bakınız.
