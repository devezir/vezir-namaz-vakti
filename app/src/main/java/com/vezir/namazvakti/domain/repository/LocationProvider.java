package com.vezir.namazvakti.domain.repository;

import com.vezir.namazvakti.domain.model.LocationCoord;

/**
 * Kaba konum saglayici sozlesmesi.
 */
public interface LocationProvider {
    LocationCoord getLastKnownCoarseLocation();
    boolean hasCoarseLocationPermission();
}
