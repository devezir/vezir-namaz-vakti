package com.vezir.namazvakti.data.remote;

import com.vezir.namazvakti.domain.model.PrayerTimes;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Android yerlesik org.json paketi ile Diyanet JSON verisini ayristirir (sifir kutuphane).
 */
public class DiyanetJsonParser implements DiyanetParser {

    @Override
    public List<PrayerTimes> parse(String rawPayload) throws Exception {
        List<PrayerTimes> result = new ArrayList<PrayerTimes>();
        JSONArray array = new JSONArray(rawPayload);
        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.getJSONObject(i);
            String dateStr = obj.optString("MiladiTarihKisa", obj.optString("date", ""));
            int[] ymd = parseDate(dateStr);
            if (ymd == null) {
                continue;
            }
            int imsak = parseHhMm(obj.optString("Imsak", obj.optString("imsak", "00:00")));
            int gunes = parseHhMm(obj.optString("Gunes", obj.optString("gunes", "00:00")));
            int ogle = parseHhMm(obj.optString("Ogle", obj.optString("ogle", "00:00")));
            int ikindi = parseHhMm(obj.optString("Ikindi", obj.optString("ikindi", "00:00")));
            int aksam = parseHhMm(obj.optString("Aksam", obj.optString("aksam", "00:00")));
            int yatsi = parseHhMm(obj.optString("Yatsi", obj.optString("yatsi", "00:00")));

            result.add(new PrayerTimes(
                    ymd[0], ymd[1], ymd[2],
                    imsak, gunes, ogle, ikindi, aksam, yatsi,
                    PrayerTimes.Source.DIYANET
            ));
        }
        return result;
    }

    private int[] parseDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return null;
        }
        // Desteklenen formatlar: dd.MM.yyyy veya yyyy-MM-dd
        if (dateStr.contains(".")) {
            String[] p = dateStr.split("\\.");
            if (p.length == 3) {
                return new int[]{
                        Integer.parseInt(p[2].trim()),
                        Integer.parseInt(p[1].trim()),
                        Integer.parseInt(p[0].trim())
                };
            }
        } else if (dateStr.contains("-")) {
            String[] p = dateStr.split("-");
            if (p.length == 3) {
                return new int[]{
                        Integer.parseInt(p[0].trim()),
                        Integer.parseInt(p[1].trim()),
                        Integer.parseInt(p[2].trim())
                };
            }
        }
        return null;
    }

    private int parseHhMm(String hhmm) {
        String[] parts = hhmm.trim().split(":");
        int h = Integer.parseInt(parts[0]);
        int m = Integer.parseInt(parts[1]);
        return h * 60 + m;
    }
}
