package com.vezir.namazvakti.domain.model;

/**
 * Bir gunun 6 temel namaz vaktini (gece yarisindan itibaren dakika olarak) tutar.
 */
public class PrayerTimes {

    public enum Source {
        MATHEMATICAL,
        DIYANET
    }

    public enum PrayerType {
        IMSAK,
        GUNES,
        OGLE,
        IKINDI,
        AKSAM,
        YATSI
    }

    private final int year;
    private final int month;
    private final int day;
    private final int imsak;
    private final int gunes;
    private final int ogle;
    private final int ikindi;
    private final int aksam;
    private final int yatsi;
    private final Source source;

    public PrayerTimes(int year, int month, int day,
                       int imsak, int gunes, int ogle,
                       int ikindi, int aksam, int yatsi,
                       Source source) {
        this.year = year;
        this.month = month;
        this.day = day;
        this.imsak = normalizeMinutes(imsak);
        this.gunes = normalizeMinutes(gunes);
        this.ogle = normalizeMinutes(ogle);
        this.ikindi = normalizeMinutes(ikindi);
        this.aksam = normalizeMinutes(aksam);
        this.yatsi = normalizeMinutes(yatsi);
        this.source = source;
    }

    private static int normalizeMinutes(int minutes) {
        int m = minutes % 1440;
        return m < 0 ? m + 1440 : m;
    }

    public static String formatMinutes(int minutes) {
        int m = normalizeMinutes(minutes);
        int h = m / 60;
        int min = m % 60;
        return (h < 10 ? "0" : "") + h + ":" + (min < 10 ? "0" : "") + min;
    }

    public int getTime(PrayerType type) {
        switch (type) {
            case IMSAK:
                return imsak;
            case GUNES:
                return gunes;
            case OGLE:
                return ogle;
            case IKINDI:
                return ikindi;
            case AKSAM:
                return aksam;
            case YATSI:
                return yatsi;
            default:
                throw new IllegalArgumentException("Bilinmeyen vakit: " + type);
        }
    }

    public int getYear() { return year; }
    public int getMonth() { return month; }
    public int getDay() { return day; }
    public int getImsak() { return imsak; }
    public int getGunes() { return gunes; }
    public int getOgle() { return ogle; }
    public int getIkindi() { return ikindi; }
    public int getAksam() { return aksam; }
    public int getYatsi() { return yatsi; }
    public Source getSource() { return source; }
}
