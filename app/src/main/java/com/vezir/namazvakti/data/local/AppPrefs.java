package com.vezir.namazvakti.data.local;

import android.content.Context;
import android.content.SharedPreferences;
import com.vezir.namazvakti.domain.model.LocationCoord;
import com.vezir.namazvakti.domain.model.ViewMode;

/**
 * SharedPreferences tabanli hafif ayar deposu.
 */
public class AppPrefs {
    private static final String PREF_NAME = "vezir_namaz_vakti_prefs";
    private static final String KEY_VIEW_MODE = "view_mode";
    private static final String KEY_SHOW_EXTRA_TIMES = "show_extra_times";
    private static final String KEY_DISTRICT_ID = "district_id";
    private static final String KEY_CITY_NAME = "city_name";
    private static final String KEY_DISTRICT_NAME = "district_name";
    private static final String KEY_LAT = "lat";
    private static final String KEY_LON = "lon";

    private final SharedPreferences prefs;

    public AppPrefs(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public ViewMode getViewMode() {
        String raw = prefs.getString(KEY_VIEW_MODE, ViewMode.COMPARISON.name());
        try {
            return ViewMode.valueOf(raw);
        } catch (IllegalArgumentException e) {
            return ViewMode.COMPARISON;
        }
    }

    public void setViewMode(ViewMode mode) {
        prefs.edit().putString(KEY_VIEW_MODE, mode.name()).commit();
    }

    public boolean isShowExtraTimes() {
        return prefs.getBoolean(KEY_SHOW_EXTRA_TIMES, false);
    }

    public void setShowExtraTimes(boolean show) {
        prefs.edit().putBoolean(KEY_SHOW_EXTRA_TIMES, show).commit();
    }

    public String getSelectedDistrictId() {
        return prefs.getString(KEY_DISTRICT_ID, "9541"); // Varsayilan: Istanbul/Fatih ornek ID
    }

    public void setSelectedDistrict(String districtId, String cityName, String districtName) {
        prefs.edit()
                .putString(KEY_DISTRICT_ID, districtId)
                .putString(KEY_CITY_NAME, cityName)
                .putString(KEY_DISTRICT_NAME, districtName)
                .commit();
    }

    public void saveLocation(double lat, double lon) {
        prefs.edit()
                .putString(KEY_LAT, Double.toString(lat))
                .putString(KEY_LON, Double.toString(lon))
                .commit();
    }

    public LocationCoord getSavedLocation(double defaultTimezoneHours) {
        double lat = Double.parseDouble(prefs.getString(KEY_LAT, "41.0082"));
        double lon = Double.parseDouble(prefs.getString(KEY_LON, "28.9784"));
        String city = prefs.getString(KEY_CITY_NAME, "Istanbul");
        String district = prefs.getString(KEY_DISTRICT_NAME, "Merkez");
        return new LocationCoord(lat, lon, defaultTimezoneHours, city, district);
    }
}
