package com.vezir.namazvakti.domain.calc;

import com.vezir.namazvakti.domain.model.ExtraTimes;
import com.vezir.namazvakti.domain.model.PrayerTimes;

/**
 * 5 ana vakte ek olarak Israk, Duha, Zeval, Isfirar, Gece Yarisi, Teheccud
 * ve Hicri tarih hesaplamalarini yapar.
 */
public class ExtraTimesCalculator {

    public enum TeheccudMethod {
        LAST_THIRD("Son 1/3 (Cumhur)"),
        SECOND_HALF("Son 1/2 (Gece Yarısı → İmsak)"),
        LAST_SIXTH("Son 1/6 (Davudî)");

        public final String label;

        TeheccudMethod(String label) {
            this.label = label;
        }
    }

    private static final String[] HIJRI_MONTHS_TR = {
            "Muharrem", "Safer", "Rebiulevvel", "Rebiulahir",
            "Cemaziyelevvel", "Cemaziyelahir", "Recep", "Saban",
            "Ramazan", "Sevval", "Zilkade", "Zilhicce"
    };

    public ExtraTimes calculate(PrayerTimes today) {
        return calculate(today, 45, TeheccudMethod.LAST_THIRD);
    }

    public ExtraTimes calculate(PrayerTimes today, int zevalOffsetMin, TeheccudMethod teheccudMethod) {
        int gunes = today.getGunes();
        int ogle = today.getOgle();
        int aksam = today.getAksam();
        int imsak = today.getImsak();

        int israk = normalize(gunes + 45);
        int duha = normalize(gunes + ((ogle - gunes) / 3));
        int zeval = normalize(ogle - zevalOffsetMin);
        int isfirar = normalize(aksam - 45);

        int gunduzSuresi = aksam - gunes;
        if (gunduzSuresi < 0) {
            gunduzSuresi += 1440;
        }

        // Ser'i gece: Aksamdan Imsak'a kadar olan sure
        int geceSuresi = (imsak + 1440) - aksam;
        if (geceSuresi >= 1440) {
            geceSuresi -= 1440;
        }

        int geceYarisi = normalize(aksam + (geceSuresi / 2));
        int teheccud;
        if (teheccudMethod == TeheccudMethod.SECOND_HALF) {
            teheccud = geceYarisi;
        } else if (teheccudMethod == TeheccudMethod.LAST_SIXTH) {
            teheccud = normalize(aksam + ((geceSuresi * 5) / 6));
        } else {
            teheccud = normalize(aksam + ((geceSuresi * 2) / 3));
        }
        String hicri = toHijriDate(today.getYear(), today.getMonth(), today.getDay());

        return new ExtraTimes(
                israk, duha, zeval, isfirar,
                geceYarisi, teheccud,
                gunduzSuresi, geceSuresi,
                hicri
        );
    }

    /**
     * Kuveyt / Tabuler Hicri takvim donusumu (harici kutuphanesiz).
     */
    public String toHijriDate(int year, int month, int day) {
        int m = month;
        int y = year;
        if (m < 3) {
            y -= 1;
            m += 12;
        }
        int a = y / 100;
        int b = 2 - a + (a / 4);
        if (y < 1583) {
            b = 0;
        }
        if (y == 1582) {
            if (m > 10 || (m == 10 && day > 4)) {
                b = -10;
            }
        }

        int jd = (int) Math.floor(365.25 * (y + 4716))
                + (int) Math.floor(30.6001 * (m + 1))
                + day + b - 1524;

        int iYear = 10631;
        double epochAstro = 1948084.0;
        double shift1 = 8.01 / 60.0;

        double z = jd - epochAstro;
        int cyc = (int) Math.floor(z / iYear);
        z = z - iYear * cyc;
        int j = (int) Math.floor((z - shift1) / (iYear / 30.0));
        int hYear = 30 * cyc + j;
        z = z - Math.floor(j * (iYear / 30.0) + shift1);
        int hMonth = (int) Math.floor((z + 28.5001) / 29.5);
        if (hMonth == 13) {
            hMonth = 12;
        }
        int hDay = (int) (z - Math.floor(29.5001 * hMonth - 29));

        if (hMonth < 1) {
            hMonth = 1;
        } else if (hMonth > 12) {
            hMonth = 12;
        }
        return hDay + " " + HIJRI_MONTHS_TR[hMonth - 1] + " " + hYear;
    }

    private int normalize(int minutes) {
        int m = minutes % 1440;
        return m < 0 ? m + 1440 : m;
    }
}
