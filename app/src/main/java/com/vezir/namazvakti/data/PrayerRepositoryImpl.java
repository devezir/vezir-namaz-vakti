package com.vezir.namazvakti.data;

import com.vezir.namazvakti.data.local.AppPrefs;
import com.vezir.namazvakti.data.local.PrayerDbHelper;
import com.vezir.namazvakti.data.remote.DiyanetHttpClient;
import com.vezir.namazvakti.domain.calc.AstronomicalCalculator;
import com.vezir.namazvakti.domain.model.LocationCoord;
import com.vezir.namazvakti.domain.model.PrayerComparison;
import com.vezir.namazvakti.domain.model.PrayerTimes;
import com.vezir.namazvakti.domain.repository.PrayerRepository;
import java.util.Calendar;
import java.util.List;

/**
 * Matematiksel hesaplama ve Diyanet SQLite onbellegini birlestiren Repository.
 */
public class PrayerRepositoryImpl implements PrayerRepository {

    private static final String DEFAULT_ENDPOINT_TEMPLATE =
            "https://ezanvakti.emushaf.net/vakitler/%s";

    private final AstronomicalCalculator calculator;
    private final PrayerDbHelper dbHelper;
    private final DiyanetHttpClient httpClient;
    private final AppPrefs prefs;

    public PrayerRepositoryImpl(AstronomicalCalculator calculator,
                                PrayerDbHelper dbHelper,
                                DiyanetHttpClient httpClient,
                                AppPrefs prefs) {
        this.calculator = calculator;
        this.dbHelper = dbHelper;
        this.httpClient = httpClient;
        this.prefs = prefs;
    }

    @Override
    public PrayerComparison getPrayerTimes(int year, int month, int day,
                                           LocationCoord coord, String districtId) {
        PrayerTimes math = calculator.calculate(year, month, day, coord);
        PrayerTimes diyanet = dbHelper.getTimes(districtId, year, month, day);
        return new PrayerComparison(math, diyanet);
    }

    @Override
    public int getCachedDiyanetDaysCount() {
        Calendar cal = Calendar.getInstance();
        String todayKey = PrayerDbHelper.formatDateKey(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
        );
        return dbHelper.getCachedDaysFromDate(prefs.getSelectedDistrictId(), todayKey);
    }

    @Override
    public boolean syncDiyanetTimes(String districtId) {
        try {
            String url = String.format(DEFAULT_ENDPOINT_TEMPLATE, districtId);
            List<PrayerTimes> fetched = httpClient.fetchTimes(url);
            if (fetched != null && !fetched.isEmpty()) {
                dbHelper.saveTimes(districtId, fetched);
                return true;
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }
}
