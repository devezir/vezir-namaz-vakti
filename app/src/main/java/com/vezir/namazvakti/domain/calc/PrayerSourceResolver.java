package com.vezir.namazvakti.domain.calc;

import com.vezir.namazvakti.domain.model.PrayerComparison;
import com.vezir.namazvakti.domain.model.PrayerTimes;
import com.vezir.namazvakti.domain.model.PrimarySource;
import com.vezir.namazvakti.domain.model.ViewMode;

/**
 * Gorunum modu ve esas alinan kaynaga gore geri sayim, ek vakit ve alarmlarda
 * kullanilacak aktif PrayerTimes nesnesini tek bir kurala gore belirler.
 */
public final class PrayerSourceResolver {

    private PrayerSourceResolver() {
    }

    public static PrayerTimes resolveActiveTimes(PrayerComparison cmp,
                                                 ViewMode mode,
                                                 PrimarySource primary) {
        if (cmp == null) {
            return null;
        }
        if (mode == ViewMode.MATHEMATICAL_ONLY) {
            return cmp.getMathematical();
        }
        if (mode == ViewMode.DIYANET_ONLY) {
            return cmp.getDiyanet() != null ? cmp.getDiyanet() : cmp.getMathematical();
        }
        if (primary == PrimarySource.DIYANET && cmp.getDiyanet() != null) {
            return cmp.getDiyanet();
        }
        return cmp.getMathematical();
    }

    public static boolean isUsingDiyanet(PrayerComparison cmp,
                                         ViewMode mode,
                                         PrimarySource primary) {
        if (cmp == null || cmp.getDiyanet() == null) {
            return false;
        }
        if (mode == ViewMode.DIYANET_ONLY) {
            return true;
        }
        return mode == ViewMode.COMPARISON && primary == PrimarySource.DIYANET;
    }
}
