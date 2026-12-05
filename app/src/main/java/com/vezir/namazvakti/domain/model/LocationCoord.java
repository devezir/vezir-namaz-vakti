package com.vezir.namazvakti.domain.model;

/**
 * Kaba konum koordinati ve zaman dilimi bilgisi.
 */
public class LocationCoord {
    private final double latitude;
    private final double longitude;
    private final double timezoneHours;
    private final String cityName;
    private final String districtName;

    public LocationCoord(double latitude, double longitude, double timezoneHours,
                         String cityName, String districtName) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.timezoneHours = timezoneHours;
        this.cityName = cityName;
        this.districtName = districtName;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public double getTimezoneHours() {
        return timezoneHours;
    }

    public String getCityName() {
        return cityName;
    }

    public String getDistrictName() {
        return districtName;
    }
}
