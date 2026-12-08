package com.vezir.namazvakti.domain.model;

import com.vezir.namazvakti.domain.calc.ExtraTimesCalculator;
import java.util.Calendar;

/**
 * Kullanici tanimli namaz vakti bildirim / alarm kurali (Saf Java).
 */
public class NotificationRule {

    public enum RuleTarget {
        IMSAK("İmsak", false),
        GUNES("Güneş", false),
        OGLE("Öğle", false),
        IKINDI("İkindi", false),
        AKSAM("Akşam", false),
        YATSI("Yatsı", false),
        ISRAK("İşrak", true),
        DUHA("Duha", true),
        ZEVAL("Zeval", true),
        ISFIRAR("İsfirar-ı Şems", true),
        MIDNIGHT("Gece Yarısı", true),
        TEHECCUD("Teheccüd Başlangıcı", true),
        TEHECCUD_MID("Teheccüd Ortası", true);

        public final String label;
        public final boolean isExtra;

        RuleTarget(String label, boolean isExtra) {
            this.label = label;
            this.isExtra = isExtra;
        }
    }

    public enum TimingDirection {
        EXACT("Tam vaktinde"),
        BEFORE("Önce"),
        AFTER("Sonra");

        public final String label;

        TimingDirection(String label) {
            this.label = label;
        }
    }

    public enum AlertType {
        SILENT_NOTIFICATION("Sessiz Bildirim"),
        SOUND_NOTIFICATION("Sesli Bildirim"),
        ALARM_CLOCK("Çalar Saat Alarmı");

        public final String label;

        AlertType(String label) {
            this.label = label;
        }
    }

    public enum DayFilter {
        EVERY_DAY("Her Gün"),
        FRIDAY_ONLY("Sadece Cuma"),
        WEEKDAYS("Hafta İçi"),
        WEEKEND("Hafta Sonu");

        public final String label;

        DayFilter(String label) {
            this.label = label;
        }
    }

    private final String id;
    private final RuleTarget target;
    private final TimingDirection timing;
    private final int offsetMinutes;
    private final AlertType alertType;
    private final DayFilter dayFilter;
    private boolean enabled;

    public NotificationRule(String id,
                            RuleTarget target,
                            TimingDirection timing,
                            int offsetMinutes,
                            AlertType alertType,
                            DayFilter dayFilter,
                            boolean enabled) {
        this.id = id;
        this.target = target;
        this.timing = timing;
        this.offsetMinutes = timing == TimingDirection.EXACT ? 0 : Math.max(1, Math.min(180, offsetMinutes));
        this.alertType = alertType;
        this.dayFilter = dayFilter;
        this.enabled = enabled;
    }

    public String getId() {
        return id;
    }

    public RuleTarget getTarget() {
        return target;
    }

    public TimingDirection getTiming() {
        return timing;
    }

    public int getOffsetMinutes() {
        return offsetMinutes;
    }

    public AlertType getAlertType() {
        return alertType;
    }

    public DayFilter getDayFilter() {
        return dayFilter;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean matchesDayOfWeek(int calendarDayOfWeek) {
        switch (dayFilter) {
            case FRIDAY_ONLY:
                return calendarDayOfWeek == Calendar.FRIDAY;
            case WEEKDAYS:
                return calendarDayOfWeek >= Calendar.MONDAY && calendarDayOfWeek <= Calendar.FRIDAY;
            case WEEKEND:
                return calendarDayOfWeek == Calendar.SATURDAY || calendarDayOfWeek == Calendar.SUNDAY;
            case EVERY_DAY:
            default:
                return true;
        }
    }

    public int resolveBaseMinute(PrayerTimes times, ExtraTimesCalculator extraCalc) {
        return resolveBaseMinute(times, extraCalc, 45, ExtraTimesCalculator.TeheccudMethod.LAST_THIRD);
    }

    public int resolveBaseMinute(PrayerTimes times, ExtraTimesCalculator extraCalc,
                                 int zevalOffsetMin, ExtraTimesCalculator.TeheccudMethod teheccudMethod) {
        if (!target.isExtra) {
            switch (target) {
                case IMSAK: return times.getImsak();
                case GUNES: return times.getGunes();
                case OGLE: return times.getOgle();
                case IKINDI: return times.getIkindi();
                case AKSAM: return times.getAksam();
                case YATSI: return times.getYatsi();
            }
        }
        ExtraTimes extra = extraCalc.calculate(times, zevalOffsetMin, teheccudMethod);
        switch (target) {
            case ISRAK: return extra.getIsrak();
            case DUHA: return extra.getDuha();
            case ZEVAL: return extra.getZeval();
            case ISFIRAR: return extra.getIsfirar();
            case MIDNIGHT: return extra.getGeceYarisi();
            case TEHECCUD: return extra.getTeheccud();
            case TEHECCUD_MID: {
                int start = extra.getTeheccud();
                int end = times.getImsak();
                int dur = end - start;
                if (dur < 0) {
                    dur += 1440;
                }
                return (start + dur / 2) % 1440;
            }
            default: return times.getImsak();
        }
    }

    public int computeOffsetDelta() {
        if (timing == TimingDirection.BEFORE) {
            return -offsetMinutes;
        }
        if (timing == TimingDirection.AFTER) {
            return offsetMinutes;
        }
        return 0;
    }

    public String formatSummary() {
        String timeDesc;
        if (timing == TimingDirection.EXACT) {
            timeDesc = "Tam vaktinde";
        } else if (timing == TimingDirection.BEFORE) {
            timeDesc = offsetMinutes + " dk önce";
        } else {
            timeDesc = offsetMinutes + " dk sonra";
        }
        return target.label + " • " + timeDesc + " • " + alertType.label;
    }
}
