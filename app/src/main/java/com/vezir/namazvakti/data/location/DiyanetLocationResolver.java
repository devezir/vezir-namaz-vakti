package com.vezir.namazvakti.data.location;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Yaklasik koordinatlardan Android yerlesik Geocoder ile Il/Ilce adini cozer
 * ve Diyanet ilce kodunu (IlceID) ezanvakti.emushaf.net uzerinden eslestirir.
 */
public class DiyanetLocationResolver {

    private static final String CITIES_URL = "https://ezanvakti.emushaf.net/sehirler/2";
    private static final String DISTRICTS_URL = "https://ezanvakti.emushaf.net/ilceler/%s";
    private static final int TIMEOUT_MS = 10000;

    public static final class ResolvedLocation {
        public final String cityName;
        public final String districtName;
        public final String districtId;

        public ResolvedLocation(String cityName, String districtName, String districtId) {
            this.cityName = cityName;
            this.districtName = districtName;
            this.districtId = districtId;
        }
    }

    private final Context context;

    public DiyanetLocationResolver(Context context) {
        this.context = context.getApplicationContext();
    }

    public ResolvedLocation resolveFromCoordinates(double lat, double lon) {
        if (!Geocoder.isPresent()) {
            return null;
        }
        try {
            Geocoder geocoder = new Geocoder(context, new Locale("tr", "TR"));
            List<Address> list = geocoder.getFromLocation(lat, lon, 1);
            if (list == null || list.isEmpty()) {
                return null;
            }
            Address addr = list.get(0);
            String city = firstNonEmpty(addr.getAdminArea(), addr.getLocality());
            String district = firstNonEmpty(addr.getSubAdminArea(), addr.getSubLocality(), city);
            if (city == null || city.isEmpty()) {
                return null;
            }
            String districtId = findDiyanetDistrictId(city, district);
            return new ResolvedLocation(city, district, districtId);
        } catch (Exception e) {
            return null;
        }
    }

    public String findDiyanetDistrictId(String cityName, String districtName) {
        String offline = DistrictCatalog.findDistrictIdOffline(context, cityName, districtName);
        if (offline != null && !offline.isEmpty()) {
            return offline;
        }
        try {
            String citiesJson = fetchString(CITIES_URL);
            JSONArray cities = new JSONArray(citiesJson);
            String targetCity = TurkishCities.normalize(cityName);
            String cityId = null;

            for (int i = 0; i < cities.length(); i++) {
                JSONObject obj = cities.getJSONObject(i);
                String name = obj.optString("SehirAdi", "");
                String norm = TurkishCities.normalize(name);
                if (norm.equals(targetCity) || targetCity.contains(norm) || norm.contains(targetCity)) {
                    cityId = obj.optString("SehirID", "");
                    break;
                }
            }
            if (cityId == null || cityId.isEmpty()) {
                return null;
            }

            String distJson = fetchString(String.format(DISTRICTS_URL, cityId));
            JSONArray districts = new JSONArray(distJson);
            String targetDist = TurkishCities.normalize(districtName);
            String fallbackId = null;

            for (int i = 0; i < districts.length(); i++) {
                JSONObject obj = districts.getJSONObject(i);
                String id = obj.optString("IlceID", "");
                String name = obj.optString("IlceAdi", "");
                String norm = TurkishCities.normalize(name);
                if (fallbackId == null && !id.isEmpty()) {
                    fallbackId = id;
                }
                if (norm.equals("merkez") && (targetDist.isEmpty() || targetDist.equals(targetCity))) {
                    return id;
                }
                if (!targetDist.isEmpty() && (norm.equals(targetDist)
                        || targetDist.contains(norm) || norm.contains(targetDist))) {
                    return id;
                }
            }
            return fallbackId;
        } catch (Exception e) {
            return null;
        }
    }

    private String fetchString(String urlStr) throws Exception {
        HttpURLConnection conn = null;
        BufferedReader reader = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setRequestProperty("Accept", "application/json");
            if (conn.getResponseCode() < 200 || conn.getResponseCode() >= 300) {
                throw new IllegalStateException("HTTP " + conn.getResponseCode());
            }
            reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        } finally {
            if (reader != null) {
                try { reader.close(); } catch (Exception ignored) {}
            }
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static String firstNonEmpty(String... values) {
        if (values == null) {
            return "";
        }
        for (String v : values) {
            if (v != null && !v.trim().isEmpty()) {
                return v.trim();
            }
        }
        return "";
    }
}
