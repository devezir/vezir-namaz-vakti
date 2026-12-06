package com.vezir.namazvakti.data.location;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Manuel sehir seciminde konum izni olmadan matematiksel hesaplama yapabilmek icin
 * Turkiye'nin 81 il merkez koordinatlari.
 */
public final class TurkishCities {

    public static final class LatLon {
        public final double lat;
        public final double lon;

        public LatLon(double lat, double lon) {
            this.lat = lat;
            this.lon = lon;
        }
    }

    private static final Map<String, LatLon> CITIES = new HashMap<String, LatLon>();

    static {
        put("adana", 37.0000, 35.3213);
        put("adiyaman", 37.7648, 38.2786);
        put("afyonkarahisar", 38.7507, 30.5567);
        put("afyon", 38.7507, 30.5567);
        put("agri", 39.7191, 43.0503);
        put("aksaray", 38.3687, 34.0370);
        put("amasya", 40.6499, 35.8353);
        put("ankara", 39.9334, 32.8597);
        put("antalya", 36.8969, 30.7133);
        put("ardahan", 41.1105, 42.7022);
        put("artvin", 41.1828, 41.8183);
        put("aydin", 37.8560, 27.8416);
        put("balikesir", 39.6484, 27.8826);
        put("bartin", 41.6344, 32.3375);
        put("batman", 37.8812, 41.1351);
        put("bayburt", 40.2552, 40.2249);
        put("bilecik", 40.1451, 29.9799);
        put("bingol", 38.8855, 40.4966);
        put("bitlis", 38.4006, 42.1095);
        put("bolu", 40.7392, 31.6089);
        put("burdur", 37.7203, 30.2908);
        put("bursa", 40.1885, 29.0610);
        put("canakkale", 40.1553, 26.4142);
        put("cankiri", 40.6013, 33.6134);
        put("corum", 40.5506, 34.9556);
        put("denizli", 37.7765, 29.0864);
        put("diyarbakir", 37.9144, 40.2306);
        put("duzce", 40.8438, 31.1565);
        put("edirne", 41.6771, 26.5557);
        put("elazig", 38.6810, 39.2264);
        put("erzincan", 39.7500, 39.5000);
        put("erzurum", 39.9043, 41.2679);
        put("eskisehir", 39.7767, 30.5206);
        put("gaziantep", 37.0662, 37.3833);
        put("giresun", 40.9128, 38.3895);
        put("gumushane", 40.4603, 39.4814);
        put("hakkari", 37.5833, 43.7333);
        put("hatay", 36.4018, 36.3498);
        put("antakya", 36.2021, 36.1621);
        put("igdir", 39.9167, 44.0333);
        put("isparta", 37.7648, 30.5566);
        put("istanbul", 41.0082, 28.9784);
        put("izmir", 38.4237, 27.1428);
        put("kahramanmaras", 37.5858, 36.9371);
        put("karabuk", 41.2061, 32.6204);
        put("karaman", 37.1759, 33.2287);
        put("kars", 40.6167, 43.1000);
        put("kastamonu", 41.3887, 33.7827);
        put("kayseri", 38.7312, 35.4787);
        put("kilis", 36.7184, 37.1212);
        put("kirikkale", 39.8468, 33.5153);
        put("kirklareli", 41.7333, 27.2167);
        put("kirsehir", 39.1425, 34.1709);
        put("kocaeli", 40.8533, 29.8815);
        put("izmit", 40.7654, 29.9408);
        put("konya", 37.8746, 32.4932);
        put("kutahya", 39.4167, 29.9833);
        put("malatya", 38.3552, 38.3095);
        put("manisa", 38.6191, 27.4289);
        put("mardin", 37.3212, 40.7245);
        put("mersin", 36.8121, 34.6415);
        put("mugla", 37.2153, 28.3636);
        put("mus", 38.9462, 41.7539);
        put("nevsehir", 38.6244, 34.7239);
        put("nigde", 37.9667, 34.6833);
        put("ordu", 40.9839, 37.8764);
        put("osmaniye", 37.0742, 36.2478);
        put("rize", 41.0201, 40.5234);
        put("sakarya", 40.7569, 30.3783);
        put("adapazari", 40.7731, 30.3948);
        put("samsun", 41.2867, 36.3300);
        put("sanliurfa", 37.1591, 38.7969);
        put("siirt", 37.9333, 41.9500);
        put("sinop", 42.0231, 35.1531);
        put("sirnak", 37.5164, 42.4611);
        put("sivas", 39.7477, 37.0179);
        put("tekirdag", 40.9833, 27.5167);
        put("tokat", 40.3167, 36.5500);
        put("trabzon", 41.0015, 39.7178);
        put("tunceli", 39.1079, 39.5401);
        put("usak", 38.6823, 29.4082);
        put("van", 38.4891, 43.4089);
        put("yalova", 40.6500, 29.2667);
        put("yozgat", 39.8181, 34.8147);
        put("zonguldak", 41.4564, 31.7987);
    }

    private TurkishCities() {
    }

    private static void put(String key, double lat, double lon) {
        CITIES.put(key, new LatLon(lat, lon));
    }

    public static LatLon findCoord(String cityName) {
        if (cityName == null || cityName.trim().isEmpty()) {
            return null;
        }
        return CITIES.get(normalize(cityName));
    }

    public static String normalize(String input) {
        if (input == null) {
            return "";
        }
        String s = input.trim().toLowerCase(new Locale("tr", "TR"));
        s = s.replace('ı', 'i')
                .replace('İ', 'i')
                .replace('ğ', 'g')
                .replace('ü', 'u')
                .replace('ş', 's')
                .replace('ö', 'o')
                .replace('ç', 'c');
        return s.replaceAll("\\s+", " ");
    }
}
