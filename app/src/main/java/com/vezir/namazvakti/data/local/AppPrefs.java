package com.vezir.namazvakti.data.local;

import android.content.Context;
import android.content.SharedPreferences;
import com.vezir.namazvakti.domain.calc.ExtraTimesCalculator;
import com.vezir.namazvakti.domain.model.LocationCoord;
import com.vezir.namazvakti.domain.model.PrimarySource;
import com.vezir.namazvakti.domain.model.ViewMode;

/**
 * SharedPreferences tabanli hafif ayar deposu.
 */
public class AppPrefs {
    private static final String PREF_NAME = "vezir_namaz_vakti_prefs";
    private static final String KEY_VIEW_MODE = "view_mode";
    private static final String KEY_PRIMARY_SOURCE = "primary_source";
    private static final String KEY_AUTO_LOCATION = "auto_location";
    private static final String KEY_SHOW_EXTRA_TIMES = "show_extra_times";
    private static final String KEY_EXTRA_PREFIX = "extra_item_";
    private static final String KEY_EXTRA_INLINE_PREFIX = "extra_inline_";
    private static final String KEY_NOTIF_ASKED = "notif_perm_asked";
    private static final String KEY_LOC_PROMPT_HANDLED = "loc_prompt_handled";
    private static final String KEY_LAST_LOC_CHECK_MS = "last_loc_check_ms";
    private static final String KEY_THEME_MODE = "theme_mode";
    private static final String KEY_WIDGET_THEME = "widget_theme";
    private static final String KEY_ZEVAL_MINUTES = "zeval_minutes";
    private static final String KEY_TEHECCUD_METHOD = "teheccud_method";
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

    public PrimarySource getPrimarySource() {
        String raw = prefs.getString(KEY_PRIMARY_SOURCE, PrimarySource.DIYANET.name());
        try {
            return PrimarySource.valueOf(raw);
        } catch (IllegalArgumentException e) {
            return PrimarySource.DIYANET;
        }
    }

    public void setPrimarySource(PrimarySource source) {
        prefs.edit().putString(KEY_PRIMARY_SOURCE, source.name()).commit();
    }

    public boolean isAutoLocation() {
        return prefs.getBoolean(KEY_AUTO_LOCATION, true);
    }

    public void setAutoLocation(boolean autoLocation) {
        prefs.edit().putBoolean(KEY_AUTO_LOCATION, autoLocation).commit();
    }

    public boolean isShowExtraTimes() {
        return prefs.getBoolean(KEY_SHOW_EXTRA_TIMES, false);
    }

    public void setShowExtraTimes(boolean show) {
        prefs.edit().putBoolean(KEY_SHOW_EXTRA_TIMES, show).commit();
    }

    public enum ExtraItem {
        HIJRI("Hicri Tarih", false),
        ISRAK("İşrak (Kerahat Sonu)", true),
        DUHA("Duha (Kuşluk)", true),
        ZEVAL("Zeval (Öğle Kerahati)", true),
        ISFIRAR("İsfirar-ı Şems (Akşam Kerahati)", true),
        MIDNIGHT("Gece Yarısı", true),
        TEHECCUD("Teheccüd (Seher)", true),
        DURATION("Gündüz / Gece Süresi", false);

        public final String label;
        public final boolean timeBased;

        ExtraItem(String label, boolean timeBased) {
            this.label = label;
            this.timeBased = timeBased;
        }
    }

    public boolean isExtraItemEnabled(ExtraItem item) {
        return prefs.getBoolean(KEY_EXTRA_PREFIX + item.name(), true);
    }

    public void setExtraItemEnabled(ExtraItem item, boolean enabled) {
        prefs.edit().putBoolean(KEY_EXTRA_PREFIX + item.name(), enabled).commit();
    }

    public boolean isExtraItemInline(ExtraItem item) {
        return item.timeBased && prefs.getBoolean(KEY_EXTRA_INLINE_PREFIX + item.name(), false);
    }

    public void setExtraItemInline(ExtraItem item, boolean inline) {
        prefs.edit().putBoolean(KEY_EXTRA_INLINE_PREFIX + item.name(), inline).commit();
    }

    public boolean wasNotificationPermissionAsked() {
        return prefs.getBoolean(KEY_NOTIF_ASKED, false);
    }

    public void setNotificationPermissionAsked(boolean asked) {
        prefs.edit().putBoolean(KEY_NOTIF_ASKED, asked).commit();
    }

    public boolean wasLocationPromptHandled() {
        return prefs.getBoolean(KEY_LOC_PROMPT_HANDLED, false);
    }

    public void setLocationPromptHandled(boolean handled) {
        prefs.edit().putBoolean(KEY_LOC_PROMPT_HANDLED, handled).commit();
    }

    public long getLastLocationCheckMs() {
        return prefs.getLong(KEY_LAST_LOC_CHECK_MS, 0L);
    }

    public void setLastLocationCheckMs(long ts) {
        prefs.edit().putLong(KEY_LAST_LOC_CHECK_MS, ts).commit();
    }

    public enum ThemeMode {
        SYSTEM("Sistem Teması"),
        LIGHT("Açık Tema"),
        DARK("Koyu Tema");

        public final String label;

        ThemeMode(String label) {
            this.label = label;
        }
    }

    public enum WidgetTheme {
        LIGHT("Açık"),
        DARK("Koyu"),
        TRANSPARENT("Yarı Şeffaf");

        public final String label;

        WidgetTheme(String label) {
            this.label = label;
        }
    }

    public ThemeMode getThemeMode() {
        String raw = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name());
        try {
            return ThemeMode.valueOf(raw);
        } catch (IllegalArgumentException e) {
            return ThemeMode.SYSTEM;
        }
    }

    public void setThemeMode(ThemeMode mode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name()).commit();
    }

    public WidgetTheme getWidgetTheme() {
        String raw = prefs.getString(KEY_WIDGET_THEME, WidgetTheme.LIGHT.name());
        try {
            return WidgetTheme.valueOf(raw);
        } catch (IllegalArgumentException e) {
            return WidgetTheme.LIGHT;
        }
    }

    public void setWidgetTheme(WidgetTheme theme) {
        prefs.edit().putString(KEY_WIDGET_THEME, theme.name()).commit();
    }

    public int getZevalOffsetMinutes() {
        return prefs.getInt(KEY_ZEVAL_MINUTES, 45);
    }

    public void setZevalOffsetMinutes(int minutes) {
        prefs.edit().putInt(KEY_ZEVAL_MINUTES, minutes).commit();
    }

    public ExtraTimesCalculator.TeheccudMethod getTeheccudMethod() {
        String raw = prefs.getString(KEY_TEHECCUD_METHOD,
                ExtraTimesCalculator.TeheccudMethod.LAST_THIRD.name());
        try {
            return ExtraTimesCalculator.TeheccudMethod.valueOf(raw);
        } catch (IllegalArgumentException e) {
            return ExtraTimesCalculator.TeheccudMethod.LAST_THIRD;
        }
    }

    public void setTeheccudMethod(ExtraTimesCalculator.TeheccudMethod method) {
        prefs.edit().putString(KEY_TEHECCUD_METHOD, method.name()).commit();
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
        String city = prefs.getString(KEY_CITY_NAME, "İstanbul");
        String district = prefs.getString(KEY_DISTRICT_NAME, "Merkez");
        return new LocationCoord(lat, lon, defaultTimezoneHours, city, district);
    }
}
