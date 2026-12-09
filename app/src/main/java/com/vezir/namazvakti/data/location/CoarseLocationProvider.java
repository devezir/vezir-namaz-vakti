package com.vezir.namazvakti.data.location;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Looper;
import com.vezir.namazvakti.domain.model.LocationCoord;
import com.vezir.namazvakti.domain.repository.LocationProvider;
import java.util.TimeZone;

/**
 * Yalnizca kaba konum (ACCESS_COARSE_LOCATION) kullanan konum saglayici.
 * GPS / FINE_LOCATION kullanmaz.
 */
public class CoarseLocationProvider implements LocationProvider {

    private final Context context;

    public CoarseLocationProvider(Context context) {
        this.context = context.getApplicationContext();
    }

    @Override
    public boolean hasCoarseLocationPermission() {
        if (Build.VERSION.SDK_INT >= 23) {
            return context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return context.getPackageManager().checkPermission(
                Manifest.permission.ACCESS_COARSE_LOCATION,
                context.getPackageName()) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public LocationCoord getLastKnownCoarseLocation() {
        if (!hasCoarseLocationPermission()) {
            return null;
        }
        LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) {
            return null;
        }
        try {
            Location loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            if (loc == null) {
                loc = lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER);
            }
            if (loc == null) {
                return null;
            }
            double tzHours = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 3600000.0;
            return new LocationCoord(loc.getLatitude(), loc.getLongitude(), tzHours, "", "");
        } catch (SecurityException e) {
            return null;
        }
    }

    public interface SingleLocationCallback {
        void onLocationResult(LocationCoord coord);
    }

    @SuppressWarnings("deprecation")
    public void requestSingleCoarseUpdate(final SingleLocationCallback callback) {
        LocationCoord cached = getLastKnownCoarseLocation();
        if (cached != null) {
            callback.onLocationResult(cached);
            return;
        }
        if (!hasCoarseLocationPermission()) {
            callback.onLocationResult(null);
            return;
        }
        LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) {
            callback.onLocationResult(null);
            return;
        }
        try {
            String provider = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
                    ? LocationManager.NETWORK_PROVIDER
                    : LocationManager.PASSIVE_PROVIDER;
            if (Build.VERSION.SDK_INT >= 30) {
                Api30Impl.requestCurrentLocation(lm, provider, context, this, callback);
            } else {
                lm.requestSingleUpdate(provider, new LocationListener() {
                    @Override
                    public void onLocationChanged(Location location) {
                        callback.onLocationResult(toCoord(location));
                    }
                    @Override public void onStatusChanged(String p, int s, Bundle b) {}
                    @Override public void onProviderEnabled(String p) {}
                    @Override public void onProviderDisabled(String p) {}
                }, Looper.getMainLooper());
            }
        } catch (Exception e) {
            callback.onLocationResult(null);
        }
    }

    private LocationCoord toCoord(Location loc) {
        if (loc == null) {
            return null;
        }
        double tzHours = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 3600000.0;
        return new LocationCoord(loc.getLatitude(), loc.getLongitude(), tzHours, "", "");
    }

    /**
     * API 30+ getCurrentLocation cagrisini java.util.function.Consumer'dan izole eder
     * (API 21-23 sinif dogrulama hatasini onlemek icin).
     */
    private static final class Api30Impl {
        static void requestCurrentLocation(
                LocationManager lm,
                String provider,
                Context context,
                final CoarseLocationProvider owner,
                final SingleLocationCallback callback) {
            if (Build.VERSION.SDK_INT >= 30) {
                lm.getCurrentLocation(provider, null, context.getMainExecutor(), new java.util.function.Consumer<Location>() {
                    @Override
                    public void accept(Location loc) {
                        callback.onLocationResult(owner.toCoord(loc));
                    }
                });
            }
        }
    }
}
