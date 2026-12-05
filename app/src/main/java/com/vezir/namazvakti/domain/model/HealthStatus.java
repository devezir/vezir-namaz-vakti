package com.vezir.namazvakti.domain.model;

/**
 * Uygulama Sagligi (App Health) durum ozeti.
 */
public class HealthStatus {
    private final boolean batteryOptimizationIgnored;
    private final boolean exactAlarmAllowed;
    private final boolean notificationsAllowed;
    private final boolean coarseLocationGranted;
    private final int cachedDiyanetDays;
    private final boolean legacyTlsUnsupported;
    private final String deviceManufacturer;

    public HealthStatus(boolean batteryOptimizationIgnored,
                        boolean exactAlarmAllowed,
                        boolean notificationsAllowed,
                        boolean coarseLocationGranted,
                        int cachedDiyanetDays,
                        boolean legacyTlsUnsupported,
                        String deviceManufacturer) {
        this.batteryOptimizationIgnored = batteryOptimizationIgnored;
        this.exactAlarmAllowed = exactAlarmAllowed;
        this.notificationsAllowed = notificationsAllowed;
        this.coarseLocationGranted = coarseLocationGranted;
        this.cachedDiyanetDays = cachedDiyanetDays;
        this.legacyTlsUnsupported = legacyTlsUnsupported;
        this.deviceManufacturer = deviceManufacturer;
    }

    public boolean isBatteryOptimizationIgnored() { return batteryOptimizationIgnored; }
    public boolean isExactAlarmAllowed() { return exactAlarmAllowed; }
    public boolean isNotificationsAllowed() { return notificationsAllowed; }
    public boolean isCoarseLocationGranted() { return coarseLocationGranted; }
    public int getCachedDiyanetDays() { return cachedDiyanetDays; }
    public boolean isLegacyTlsUnsupported() { return legacyTlsUnsupported; }
    public String getDeviceManufacturer() { return deviceManufacturer; }
}
