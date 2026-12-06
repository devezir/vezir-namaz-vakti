package com.vezir.namazvakti.platform.update;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import com.vezir.namazvakti.BuildConfig;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * GitHub dagitimi icin hafif surum kontrolcusu.
 * Play Store paketinde (ENABLE_SELF_UPDATE = false) hicbir ag cagrisi yapmaz.
 */
public final class UpdateChecker {

    private static final String RELEASES_API =
            "https://api.github.com/repos/devezir/vezir-namaz-vakti/releases?per_page=1";
    private static final int TIMEOUT_MS = 8000;

    public static final class UpdateResult {
        public final boolean updateAvailable;
        public final String latestTag;
        public final String downloadUrl;
        public final String message;

        public UpdateResult(boolean updateAvailable, String latestTag, String downloadUrl, String message) {
            this.updateAvailable = updateAvailable;
            this.latestTag = latestTag;
            this.downloadUrl = downloadUrl;
            this.message = message;
        }
    }

    private UpdateChecker() {
    }

    public static boolean isSelfUpdateEnabled() {
        return BuildConfig.ENABLE_SELF_UPDATE;
    }

    public static UpdateResult checkLatest() {
        if (!BuildConfig.ENABLE_SELF_UPDATE) {
            return new UpdateResult(false, BuildConfig.VERSION_NAME, "",
                    "Bu sürüm Google Play Store üzerinden güncellenir.");
        }
        HttpURLConnection conn = null;
        BufferedReader reader = null;
        try {
            URL url = new URL(RELEASES_API);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setRequestProperty("Accept", "application/vnd.github+json");

            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                return new UpdateResult(false, "", "",
                        "Güncelleme sunucusuna ulaşılamadı (HTTP " + code + ").");
            }

            reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }

            JSONArray arr = new JSONArray(sb.toString());
            if (arr.length() == 0) {
                return new UpdateResult(false, BuildConfig.VERSION_NAME, "", "Yayınlanmış sürüm bulunamadı.");
            }
            JSONObject rel = arr.getJSONObject(0);
            String tag = rel.optString("tag_name", "");
            String htmlUrl = rel.optString("html_url", "");
            String apkUrl = htmlUrl;

            JSONArray assets = rel.optJSONArray("assets");
            if (assets != null) {
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject asset = assets.getJSONObject(i);
                    String name = asset.optString("name", "");
                    if (name.endsWith(".apk")) {
                        apkUrl = asset.optString("browser_download_url", htmlUrl);
                        break;
                    }
                }
            }

            String currentNorm = normalizeTag(BuildConfig.VERSION_NAME);
            String latestNorm = normalizeTag(tag);
            boolean hasNew = !latestNorm.isEmpty() && !latestNorm.equals(currentNorm);
            String msg = hasNew
                    ? "Yeni sürüm mevcut: " + tag + " (Mevcut: v" + BuildConfig.VERSION_NAME + ")"
                    : "Uygulamanız güncel (v" + BuildConfig.VERSION_NAME + ").";
            return new UpdateResult(hasNew, tag, apkUrl, msg);
        } catch (Exception e) {
            return new UpdateResult(false, "", "", "Güncelleme kontrolü başarısız oldu.");
        } finally {
            if (reader != null) {
                try { reader.close(); } catch (Exception ignored) {}
            }
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    public static void openUrl(Context context, String url) {
        if (url == null || url.isEmpty()) {
            return;
        }
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    private static String normalizeTag(String raw) {
        if (raw == null) {
            return "";
        }
        String s = raw.trim();
        if (s.startsWith("v") || s.startsWith("V")) {
            s = s.substring(1);
        }
        return s;
    }
}
