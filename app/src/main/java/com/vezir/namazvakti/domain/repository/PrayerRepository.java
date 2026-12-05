package com.vezir.namazvakti.domain.repository;

import com.vezir.namazvakti.domain.model.LocationCoord;
import com.vezir.namazvakti.domain.model.PrayerComparison;
import com.vezir.namazvakti.domain.model.PrayerTimes;

/**
 * Vakit verilerine erisim sozlesmesi.
 */
public interface PrayerRepository {
    PrayerComparison getPrayerTimes(int year, int month, int day, LocationCoord coord, String districtId);
    int getCachedDiyanetDaysCount();
    boolean syncDiyanetTimes(String districtId);
}
