package com.vezir.namazvakti.domain.calc;

import com.vezir.namazvakti.domain.model.LocationCoord;
import com.vezir.namazvakti.domain.model.PrayerTimes;

/**
 * Saf Java astronomik namaz vakti hesaplayici.
 * Yontem: MWL (Musluman Dunya Birligi) -> Fecir/Imsak: 18 deg, Yatsi: 17 deg.
 * Ikindi: Standart / Diyanet Ezanina Uyumlu (1x golge).
 */
public class AstronomicalCalculator {

    private static final double FAJR_ANGLE = 18.0;
    private static final double ISHA_ANGLE = 17.0;
    private static final double SUNRISE_SUNSET_ANGLE = 0.833;
    private static final double ASR_SHADOW_FACTOR = 1.0;

    public PrayerTimes calculate(int year, int month, int day, LocationCoord coord) {
        double jd = julianDate(year, month, day) - coord.getLongitude() / (15.0 * 24.0);
        double lat = coord.getLatitude();
        double lon = coord.getLongitude();
        double tz = coord.getTimezoneHours();

        // Ilk tahminler (saat cinsinden, gunun orani olarak)
        double imsakH = computeSunAngleTime(jd + 5.0 / 24.0, lat, -FAJR_ANGLE, true, tz, lon);
        double gunesH = computeSunAngleTime(jd + 6.0 / 24.0, lat, -SUNRISE_SUNSET_ANGLE, true, tz, lon);
        double ogleH = computeMidDay(jd + 12.0 / 24.0, tz, lon);
        double ikindiH = computeAsrTime(jd + 15.0 / 24.0, lat, ASR_SHADOW_FACTOR, tz, lon);
        double aksamH = computeSunAngleTime(jd + 18.0 / 24.0, lat, -SUNRISE_SUNSET_ANGLE, false, tz, lon);
        double yatsiH = computeSunAngleTime(jd + 19.0 / 24.0, lat, -ISHA_ANGLE, false, tz, lon);

        // Yuksek enlemlerde (kutba yakin yerlerde) gunes 18/17 dereceye inmezse gece orani yontemi
        double nightHours = (gunesH + 24.0) - aksamH;
        if (Double.isNaN(imsakH)) {
            imsakH = gunesH - (FAJR_ANGLE / 60.0) * nightHours;
        }
        if (Double.isNaN(yatsiH)) {
            yatsiH = aksamH + (ISHA_ANGLE / 60.0) * nightHours;
        }
        if (Double.isNaN(gunesH)) {
            gunesH = ogleH - 6.0;
        }
        if (Double.isNaN(aksamH)) {
            aksamH = ogleH + 6.0;
        }
        if (Double.isNaN(ikindiH)) {
            ikindiH = (ogleH + aksamH) / 2.0;
        }

        return new PrayerTimes(
                year, month, day,
                toMinutes(imsakH),
                toMinutes(gunesH),
                toMinutes(ogleH),
                toMinutes(ikindiH),
                toMinutes(aksamH),
                toMinutes(yatsiH),
                PrayerTimes.Source.MATHEMATICAL
        );
    }

    private int toMinutes(double hours) {
        return (int) Math.round(hours * 60.0);
    }

    private double computeMidDay(double jd, double tz, double lon) {
        double eqt = equationOfTime(jd);
        return 12.0 + tz - (lon / 15.0) - eqt;
    }

    private double computeSunAngleTime(double jd, double lat, double altitudeDeg,
                                       boolean isMorning, double tz, double lon) {
        double decl = sunDeclination(jd);
        double noon = computeMidDay(jd, tz, lon);
        double cosH = (sinDeg(altitudeDeg) - sinDeg(lat) * sinDeg(decl))
                / (cosDeg(lat) * cosDeg(decl));
        if (cosH < -1.0 || cosH > 1.0) {
            return Double.NaN;
        }
        double t = acosDeg(cosH) / 15.0;
        return isMorning ? (noon - t) : (noon + t);
    }

    private double computeAsrTime(double jd, double lat, double factor, double tz, double lon) {
        double decl = sunDeclination(jd);
        double cotAltitude = factor + tanDeg(Math.abs(lat - decl));
        double altitudeDeg = atanDeg(1.0 / cotAltitude);
        return computeSunAngleTime(jd, lat, altitudeDeg, false, tz, lon);
    }

    private double julianDate(int year, int month, int day) {
        int y = year;
        int m = month;
        if (m <= 2) {
            y -= 1;
            m += 12;
        }
        int a = y / 100;
        int b = 2 - a + (a / 4);
        return Math.floor(365.25 * (y + 4716))
                + Math.floor(30.6001 * (m + 1))
                + day + b - 1524.5;
    }

    private double sunDeclination(double jd) {
        double d = jd - 2451545.0;
        double g = fixAngle(357.529 + 0.98560028 * d);
        double q = fixAngle(280.459 + 0.98564736 * d);
        double l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2.0 * g));
        double e = 23.439 - 0.00000036 * d;
        return asinDeg(sinDeg(e) * sinDeg(l));
    }

    private double equationOfTime(double jd) {
        double d = jd - 2451545.0;
        double g = fixAngle(357.529 + 0.98560028 * d);
        double q = fixAngle(280.459 + 0.98564736 * d);
        double l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2.0 * g));
        double e = 23.439 - 0.00000036 * d;
        double ra = atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0;
        ra = fixHour(ra);
        double eqt = q / 15.0 - ra;
        if (eqt > 12.0) {
            eqt -= 24.0;
        } else if (eqt < -12.0) {
            eqt += 24.0;
        }
        return eqt;
    }

    private double fixAngle(double a) {
        double res = a % 360.0;
        return res < 0 ? res + 360.0 : res;
    }

    private double fixHour(double h) {
        double res = h % 24.0;
        return res < 0 ? res + 24.0 : res;
    }

    private double sinDeg(double d) { return Math.sin(Math.toRadians(d)); }
    private double cosDeg(double d) { return Math.cos(Math.toRadians(d)); }
    private double tanDeg(double d) { return Math.tan(Math.toRadians(d)); }
    private double asinDeg(double x) { return Math.toDegrees(Math.asin(x)); }
    private double acosDeg(double x) { return Math.toDegrees(Math.acos(x)); }
    private double atanDeg(double x) { return Math.toDegrees(Math.atan(x)); }
    private double atan2Deg(double y, double x) { return Math.toDegrees(Math.atan2(y, x)); }
}
