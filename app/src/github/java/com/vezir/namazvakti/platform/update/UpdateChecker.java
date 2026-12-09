package com.vezir.namazvakti.platform.update;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import com.vezir.namazvakti.BuildConfig;
import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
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
            "https://api.github.com/repos/devezir/vezir-namaz-vakti/releases?per_page=10";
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
            conn.setUseCaches(false);
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            conn.setRequestProperty("Cache-Control", "no-cache");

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
            String bestTag = rel.optString("tag_name", "");
            for (int i = 1; i < arr.length(); i++) {
                JSONObject cand = arr.getJSONObject(i);
                String candTag = cand.optString("tag_name", "");
                if (compareVersionTags(candTag, bestTag) > 0) {
                    rel = cand;
                    bestTag = candTag;
                }
            }
            String tag = bestTag;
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
            boolean hasNew = !latestNorm.isEmpty() && compareVersionTags(latestNorm, currentNorm) > 0;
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

    public interface DownloadCallback {
        void onProgress(int percent);
        void onCompleted(boolean success, String message);
    }

    public static void downloadAndInstall(Context context, String apkUrl, DownloadCallback callback) {
        if (!BuildConfig.ENABLE_SELF_UPDATE) {
            callback.onCompleted(false, "Bu sürüm Google Play Store üzerinden güncellenir.");
            return;
        }
        if (apkUrl == null || !apkUrl.endsWith(".apk")) {
            openUrl(context, apkUrl);
            callback.onCompleted(true, "Tarayıcı açıldı.");
            return;
        }
        if (Build.VERSION.SDK_INT >= 26 && !context.getPackageManager().canRequestPackageInstalls()) {
            Intent permIntent = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES);
            permIntent.setData(Uri.parse("package:" + context.getPackageName()));
            permIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try {
                context.startActivity(permIntent);
            } catch (Exception ignored) {
            }
            callback.onCompleted(false, "Lütfen 'Bu kaynaktan yüklemeye izin ver' ayarını açıp tekrar deneyin.");
            return;
        }

        HttpURLConnection conn = null;
        InputStream in = null;
        FileOutputStream out = null;
        try {
            String currentUrl = apkUrl;
            int redirects = 0;
            while (redirects < 5) {
                URL url = new URL(currentUrl);
                conn = (HttpURLConnection) url.openConnection();
                conn.setInstanceFollowRedirects(true);
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(30000);
                int code = conn.getResponseCode();
                if (code == HttpURLConnection.HTTP_MOVED_TEMP
                        || code == HttpURLConnection.HTTP_MOVED_PERM
                        || code == 307 || code == 308) {
                    String loc = conn.getHeaderField("Location");
                    conn.disconnect();
                    if (loc == null || loc.isEmpty()) {
                        break;
                    }
                    currentUrl = loc;
                    redirects++;
                    continue;
                }
                break;
            }

            if (conn == null || conn.getResponseCode() < 200 || conn.getResponseCode() >= 300) {
                callback.onCompleted(false, "APK indirilemedi.");
                return;
            }

            File dir = new File(context.getCacheDir(), "updates");
            if (!dir.exists()) {
                dir.mkdirs();
            }
            File outFile = new File(dir, "update.apk");
            if (outFile.exists()) {
                outFile.delete();
            }

            int total = conn.getContentLength();
            in = new BufferedInputStream(conn.getInputStream());
            out = new FileOutputStream(outFile);
            byte[] buf = new byte[8192];
            long downloaded = 0;
            int lastPct = -1;
            int len;
            while ((len = in.read(buf)) != -1) {
                out.write(buf, 0, len);
                downloaded += len;
                if (total > 0) {
                    int pct = (int) ((downloaded * 100L) / total);
                    if (pct != lastPct) {
                        lastPct = pct;
                        callback.onProgress(pct);
                    }
                }
            }
            out.flush();
            out.close();
            out = null;

            Uri contentUri = Uri.parse("content://" + context.getPackageName() + ".apkprovider/update.apk");
            Intent installIntent = new Intent(Intent.ACTION_VIEW);
            installIntent.setDataAndType(contentUri, "application/vnd.android.package-archive");
            installIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            context.startActivity(installIntent);
            callback.onCompleted(true, "Kurulum ekranı açıldı.");
        } catch (Exception e) {
            callback.onCompleted(false, "İndirme hatası: " + e.getMessage());
        } finally {
            if (in != null) {
                try { in.close(); } catch (Exception ignored) {}
            }
            if (out != null) {
                try { out.close(); } catch (Exception ignored) {}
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

    private static int compareVersionTags(String a, String b) {
        String na = normalizeTag(a);
        String nb = normalizeTag(b);
        String[] pa = na.split("[.-]");
        String[] pb = nb.split("[.-]");
        int len = Math.max(pa.length, pb.length);
        for (int i = 0; i < len; i++) {
            String sa = i < pa.length ? pa[i] : "0";
            String sb = i < pb.length ? pb[i] : "0";
            try {
                int ia = Integer.parseInt(sa);
                int ib = Integer.parseInt(sb);
                if (ia != ib) {
                    return Integer.compare(ia, ib);
                }
            } catch (NumberFormatException e) {
                int cmp = sa.compareToIgnoreCase(sb);
                if (cmp != 0) {
                    return cmp;
                }
            }
        }
        return 0;
    }
}
