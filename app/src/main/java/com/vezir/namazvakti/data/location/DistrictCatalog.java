package com.vezir.namazvakti.data.location;

import android.content.Context;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * assets/tr_districts.json icinden Turkiye'nin 81 il ve tum ilcelerini
 * tamamen cevrimdisi olarak yukler.
 */
public final class DistrictCatalog {

    public static final class DistrictEntry {
        public final String id;
        public final String name;

        public DistrictEntry(String id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    public static final class CityEntry {
        public final String id;
        public final String name;
        public final List<DistrictEntry> districts;

        public CityEntry(String id, String name, List<DistrictEntry> districts) {
            this.id = id;
            this.name = name;
            this.districts = districts;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private static List<CityEntry> cachedCities;

    private DistrictCatalog() {
    }

    public static synchronized List<CityEntry> getCities(Context context) {
        if (cachedCities != null) {
            return cachedCities;
        }
        List<CityEntry> list = new ArrayList<CityEntry>();
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new InputStreamReader(
                    context.getApplicationContext().getAssets().open("tr_districts.json"), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            JSONArray arr = new JSONArray(sb.toString());
            for (int i = 0; i < arr.length(); i++) {
                JSONObject cObj = arr.getJSONObject(i);
                String cId = cObj.optString("id", "");
                String cName = cObj.optString("name", "");
                JSONArray dArr = cObj.optJSONArray("d");
                List<DistrictEntry> dList = new ArrayList<DistrictEntry>();
                if (dArr != null) {
                    for (int j = 0; j < dArr.length(); j++) {
                        JSONObject dObj = dArr.getJSONObject(j);
                        dList.add(new DistrictEntry(
                                dObj.optString("id", ""),
                                dObj.optString("name", "")
                        ));
                    }
                }
                list.add(new CityEntry(cId, cName, Collections.unmodifiableList(dList)));
            }
        } catch (Exception ignored) {
        } finally {
            if (reader != null) {
                try { reader.close(); } catch (Exception ignored) {}
            }
        }
        cachedCities = Collections.unmodifiableList(list);
        return cachedCities;
    }

    public static String findDistrictIdOffline(Context context, String cityName, String districtName) {
        String targetCity = TurkishCities.normalize(cityName);
        String targetDist = TurkishCities.normalize(districtName);
        if (targetCity.isEmpty()) {
            return null;
        }
        for (CityEntry c : getCities(context)) {
            String cn = TurkishCities.normalize(c.name);
            if (cn.equals(targetCity) || targetCity.contains(cn) || cn.contains(targetCity)) {
                String fallback = null;
                for (DistrictEntry d : c.districts) {
                    if (fallback == null && !d.id.isEmpty()) {
                        fallback = d.id;
                    }
                    String dn = TurkishCities.normalize(d.name);
                    if (dn.equals(TurkishCities.normalize(c.name))
                            && (targetDist.isEmpty() || targetDist.equals(cn))) {
                        return d.id;
                    }
                    if (!targetDist.isEmpty() && (dn.equals(targetDist)
                            || targetDist.contains(dn) || dn.contains(targetDist))) {
                        return d.id;
                    }
                }
                return fallback;
            }
        }
        return null;
    }
}
