package com.vezir.namazvakti.domain.calc;

import com.vezir.namazvakti.domain.model.ExtraTimes;
import com.vezir.namazvakti.domain.model.LocationCoord;
import com.vezir.namazvakti.domain.model.PrayerComparison;
import com.vezir.namazvakti.domain.model.PrayerTimes;

/**
 * Harici test kutuphanesi (JUnit vb.) olmadan saf Java ile domain katmanini dogrular.
 */
public class DomainSelfTest {

    public static void main(String[] args) {
        AstronomicalCalculator calc = new AstronomicalCalculator();
        ExtraTimesCalculator extraCalc = new ExtraTimesCalculator();

        // Istanbul koordinatlari (41.0082 N, 28.9784 E, UTC+3)
        LocationCoord istanbul = new LocationCoord(41.0082, 28.9784, 3.0, "Istanbul", "Fatih");
        PrayerTimes times = calc.calculate(2026, 6, 21, istanbul);

        assertTrue(times.getImsak() < times.getGunes(), "Imsak gunesten once olmali");
        assertTrue(times.getGunes() < times.getOgle(), "Gunes ogleden once olmali");
        assertTrue(times.getOgle() < times.getIkindi(), "Ogle ikindiden once olmali");
        assertTrue(times.getIkindi() < times.getAksam(), "Ikindi aksamdan once olmali");
        assertTrue(times.getAksam() < times.getYatsi(), "Aksam yatsidan once olmali");

        ExtraTimes extra = extraCalc.calculate(times);
        assertTrue(extra.getGunduzSuresiDk() > 800, "21 Haziran gunduz suresi uzun olmali");
        assertTrue(extra.getHicriTarih() != null && !extra.getHicriTarih().isEmpty(), "Hicri tarih bos olmamali");

        PrayerComparison cmp = new PrayerComparison(times, times);
        assertTrue(cmp.getDifferenceMinutes(PrayerTimes.PrayerType.OGLE) == 0, "Ayni vakit farki 0 olmali");

        System.out.println("DomainSelfTest BASARILI: "
                + "Imsak=" + PrayerTimes.formatMinutes(times.getImsak())
                + ", Gunes=" + PrayerTimes.formatMinutes(times.getGunes())
                + ", Ogle=" + PrayerTimes.formatMinutes(times.getOgle())
                + ", Ikindi=" + PrayerTimes.formatMinutes(times.getIkindi())
                + ", Aksam=" + PrayerTimes.formatMinutes(times.getAksam())
                + ", Yatsi=" + PrayerTimes.formatMinutes(times.getYatsi())
                + ", Hicri=" + extra.getHicriTarih());
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError("Test hatasi: " + msg);
        }
    }
}
