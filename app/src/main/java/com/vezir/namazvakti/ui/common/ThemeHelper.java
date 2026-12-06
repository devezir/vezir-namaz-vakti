package com.vezir.namazvakti.ui.common;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import com.vezir.namazvakti.data.local.AppPrefs;

/**
 * Sistem / Acik / Koyu tema tercihine gore ortak renk paleti saglar.
 */
public final class ThemeHelper {

    public static final class Palette {
        public final boolean dark;
        public final int pageBg;
        public final int cardBg;
        public final int cardAltBg;
        public final int headerBg;
        public final int nextRowBg;
        public final int textPrimary;
        public final int textSecondary;
        public final int textAccent;
        public final int countdownBg;

        private Palette(boolean dark) {
            this.dark = dark;
            if (dark) {
                this.pageBg = Color.parseColor("#0F172A");
                this.cardBg = Color.parseColor("#1E293B");
                this.cardAltBg = Color.parseColor("#162032");
                this.headerBg = Color.parseColor("#334155");
                this.nextRowBg = Color.parseColor("#1E3A5F");
                this.textPrimary = Color.parseColor("#F1F5F9");
                this.textSecondary = Color.parseColor("#94A3B8");
                this.textAccent = Color.parseColor("#93C5FD");
                this.countdownBg = Color.parseColor("#172554");
            } else {
                this.pageBg = Color.parseColor("#F5F6F8");
                this.cardBg = Color.WHITE;
                this.cardAltBg = Color.parseColor("#F8FAFC");
                this.headerBg = Color.parseColor("#E2E8F0");
                this.nextRowBg = Color.parseColor("#EEF6FF");
                this.textPrimary = Color.parseColor("#111827");
                this.textSecondary = Color.parseColor("#64748B");
                this.textAccent = Color.parseColor("#0F4C81");
                this.countdownBg = Color.parseColor("#E8F1FA");
            }
        }
    }

    private ThemeHelper() {
    }

    public static boolean isDark(Context context) {
        AppPrefs.ThemeMode mode = new AppPrefs(context).getThemeMode();
        if (mode == AppPrefs.ThemeMode.DARK) {
            return true;
        }
        if (mode == AppPrefs.ThemeMode.LIGHT) {
            return false;
        }
        int nightFlags = context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return nightFlags == Configuration.UI_MODE_NIGHT_YES;
    }

    public static Palette getPalette(Context context) {
        return new Palette(isDark(context));
    }
}
