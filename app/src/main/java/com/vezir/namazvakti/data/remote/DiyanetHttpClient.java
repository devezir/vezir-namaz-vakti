package com.vezir.namazvakti.data.remote;

import android.os.Build;
import com.vezir.namazvakti.domain.model.PrayerTimes;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Collections;
import java.util.List;

/**
 * HttpURLConnection tabanli Diyanet veri istemcisi.
 * API < 16 cihazlarda TLS 1.2 bulunmadigi icin ag cagrisi yapmadan bos liste doner (zarif gerileme).
 */
public class DiyanetHttpClient {

    private static final int TIMEOUT_MS = 12000;
    private final DiyanetParser parser;

    public DiyanetHttpClient(DiyanetParser parser) {
        this.parser = parser;
    }

    public static boolean isTlsSupported() {
        return Build.VERSION.SDK_INT >= 16;
    }

    public List<PrayerTimes> fetchTimes(String endpointUrl) throws Exception {
        if (!isTlsSupported()) {
            return Collections.emptyList();
        }
        HttpURLConnection conn = null;
        BufferedReader reader = null;
        try {
            URL url = new URL(endpointUrl);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setRequestProperty("Accept", "application/json");

            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new IllegalStateException("Sunucu hatasi: HTTP " + code);
            }

            reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            return parser.parse(sb.toString());
        } finally {
            if (reader != null) {
                try { reader.close(); } catch (Exception ignored) {}
            }
            if (conn != null) {
                conn.disconnect();
            }
        }
    }
}
