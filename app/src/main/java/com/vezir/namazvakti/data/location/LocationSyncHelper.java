package com.vezir.namazvakti.data.location;

import android.content.Context;
import com.vezir.namazvakti.data.PrayerRepositoryImpl;
import com.vezir.namazvakti.data.local.AppPrefs;
import com.vezir.namazvakti.data.local.PrayerDbHelper;
import com.vezir.namazvakti.data.remote.DiyanetHttpClient;
import com.vezir.namazvakti.data.remote.DiyanetJsonParser;
import com.vezir.namazvakti.domain.calc.AstronomicalCalculator;
import com.vezir.namazvakti.domain.model.LocationCoord;
import com.vezir.namazvakti.platform.receiver.BootCompletedReceiver;
import java.util.TimeZone;

/**
 * Arka plan konum izni (ACCESS_BACKGROUND_LOCATION) istemeden, sistemin son bilinen
 * kaba konumunu okuyarak seyahat sirasindaki sehir degisimlerini (>15 km) yakalar.
 */
public final class LocationSyncHelper {

    private static final double CITY_CHANGE_THRESHOLD_KM = 15.0;
    private static final long CHECK_INTERVAL_MS = 30L * 60L * 1000L;

    private LocationSyncHelper() {
    }

    public static void checkAndRefreshIfMovedAsync(final Context context) {
        final Context app = context.getApplicationContext();
        final AppPrefs prefs = new AppPrefs(app);
        if (!prefs.isAutoLocation()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - prefs.getLastLocationCheckMs() < CHECK_INTERVAL_MS) {
            return;
        }
        prefs.setLastLocationCheckMs(now);

        CoarseLocationProvider provider = new CoarseLocationProvider(app);
        if (!provider.hasCoarseLocationPermission()) {
            return;
        }
        final LocationCoord latest = provider.getLastKnownCoarseLocation();
        if (latest == null) {
            return;
        }
        double tz = TimeZone.getDefault().getOffset(now) / 3600000.0;
        LocationCoord saved = prefs.getSavedLocation(tz);
        double distKm = distanceKm(saved.getLatitude(), saved.getLongitude(),
                latest.getLatitude(), latest.getLongitude());
        if (distKm < CITY_CHANGE_THRESHOLD_KM) {
            return;
        }

        prefs.saveLocation(latest.getLatitude(), latest.getLongitude());
        new Thread(new Runnable() {
            @Override
            public void run() {
                DiyanetLocationResolver resolver = new DiyanetLocationResolver(app);
                DiyanetLocationResolver.ResolvedLocation res =
                        resolver.resolveFromCoordinates(latest.getLatitude(), latest.getLongitude());
                if (res != null && res.cityName != null && !res.cityName.isEmpty()) {
                    String newId = (res.districtId != null && !res.districtId.isEmpty())
                            ? res.districtId
                            : prefs.getSelectedDistrictId();
                    prefs.setSelectedDistrict(newId, res.cityName, res.districtName);
                    PrayerRepositoryImpl repo = new PrayerRepositoryImpl(
                            new AstronomicalCalculator(),
                            new PrayerDbHelper(app),
                            new DiyanetHttpClient(new DiyanetJsonParser()),
                            prefs
                    );
                    repo.syncDiyanetTimes(newId);
                    BootCompletedReceiver.scheduleNextPrayerAlarm(app);
                }
            }
        }).start();
    }

    public static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double r = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2.0) * Math.sin(dLat / 2.0)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2.0) * Math.sin(dLon / 2.0);
        double c = 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(1.0 - a));
        return r * c;
    }
}
