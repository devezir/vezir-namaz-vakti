package com.vezir.namazvakti.platform.update;

import android.content.Context;

/**
 * Google Play dagitimi icin bos surum kontrolcusu (self-update kodu icermez).
 */
public final class UpdateChecker {

    public static final class UpdateResult {
        public final boolean updateAvailable = false;
        public final String latestTag = "";
        public final String downloadUrl = "";
        public final String message = "";
    }

    public interface DownloadCallback {
        void onProgress(int percent);
        void onCompleted(boolean success, String message);
    }

    private UpdateChecker() {
    }

    public static boolean isSelfUpdateEnabled() {
        return false;
    }

    public static UpdateResult checkLatest() {
        return new UpdateResult();
    }

    public static void downloadAndInstall(Context context, String apkUrl, DownloadCallback callback) {
    }
}
