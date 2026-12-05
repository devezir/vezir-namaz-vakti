package com.vezir.namazvakti.data.location;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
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
}
