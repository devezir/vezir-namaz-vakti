package com.vezir.namazvakti.platform.health;

import android.content.Context;
import android.os.Build;
import com.vezir.namazvakti.data.remote.DiyanetHttpClient;
import com.vezir.namazvakti.domain.model.HealthStatus;
import com.vezir.namazvakti.domain.repository.LocationProvider;
import com.vezir.namazvakti.domain.repository.PrayerRepository;
import com.vezir.namazvakti.platform.compat.AlarmCompat;
import com.vezir.namazvakti.platform.compat.BatteryCompat;
import com.vezir.namazvakti.platform.compat.NotificationCompat;

/**
 * Uygulamanin arka plan, izin ve cevrimdisi veri sagligini tek noktadan denetler.
 */
public class HealthChecker {

    private final Context context;
    private final LocationProvider locationProvider;
    private final PrayerRepository prayerRepository;

    public HealthChecker(Context context,
                         LocationProvider locationProvider,
                         PrayerRepository prayerRepository) {
        this.context = context.getApplicationContext();
        this.locationProvider = locationProvider;
        this.prayerRepository = prayerRepository;
    }

    public HealthStatus check() {
        return new HealthStatus(
                BatteryCompat.isIgnoringBatteryOptimizations(context),
                AlarmCompat.canScheduleExactAlarms(context),
                NotificationCompat.areNotificationsAllowed(context),
                locationProvider.hasCoarseLocationPermission(),
                prayerRepository.getCachedDiyanetDaysCount(),
                !DiyanetHttpClient.isTlsSupported(),
                Build.MANUFACTURER
        );
    }
}
