package com.vezir.namazvakti.domain.model;

/**
 * Matematiksel ve Diyanet vakitlerinin karsilastirma modeli.
 */
public class PrayerComparison {
    private final PrayerTimes mathematical;
    private final PrayerTimes diyanet;

    public PrayerComparison(PrayerTimes mathematical, PrayerTimes diyanet) {
        this.mathematical = mathematical;
        this.diyanet = diyanet;
    }

    public PrayerTimes getMathematical() {
        return mathematical;
    }

    public PrayerTimes getDiyanet() {
        return diyanet;
    }

    public boolean hasBoth() {
        return mathematical != null && diyanet != null;
    }

    /**
     * Diyanet - Matematiksel dakika farkini dondurur (or. +3 veya -5).
     * Her iki kaynak yoksa 0 doner.
     */
    public int getDifferenceMinutes(PrayerTimes.PrayerType type) {
        if (!hasBoth()) {
            return 0;
        }
        int diff = diyanet.getTime(type) - mathematical.getTime(type);
        if (diff > 720) {
            diff -= 1440;
        } else if (diff < -720) {
            diff += 1440;
        }
        return diff;
    }

    public String formatDifference(PrayerTimes.PrayerType type) {
        if (!hasBoth()) {
            return "";
        }
        int diff = getDifferenceMinutes(type);
        if (diff == 0) {
            return "0 dk";
        }
        return (diff > 0 ? "+" : "") + diff + " dk";
    }
}
