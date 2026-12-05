package com.vezir.namazvakti.data.remote;

import com.vezir.namazvakti.domain.model.PrayerTimes;
import java.util.List;

/**
 * Diyanet yanitlarini gunluk PrayerTimes listesine donusturen soyutlama.
 */
public interface DiyanetParser {
    List<PrayerTimes> parse(String rawPayload) throws Exception;
}
