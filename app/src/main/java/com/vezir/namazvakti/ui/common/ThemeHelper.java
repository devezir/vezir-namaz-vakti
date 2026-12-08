package com.vezir.namazvakti.ui.common;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.RadioButton;
import android.widget.TextView;
import com.vezir.namazvakti.data.local.AppPrefs;
import java.util.List;

/**
 * Sistem / Acik / Koyu tema tercihine gore semantik renk token'lari ve
 * tum UI bilesenleri icin tutarli stiller saglar (WCAG AA kontrast uyumlu).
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
        public final int statusOk;
        public final int statusError;
        public final int statusGuide;
        public final int warnBg;
        public final int warnText;
        public final int buttonBg;
        public final int buttonText;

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
                this.statusOk = Color.parseColor("#4ADE80");
                this.statusError = Color.parseColor("#F87171");
                this.statusGuide = Color.parseColor("#93C5FD");
                this.warnBg = Color.parseColor("#422006");
                this.warnText = Color.parseColor("#FDE68A");
                this.buttonBg = Color.parseColor("#334155");
                this.buttonText = Color.parseColor("#F1F5F9");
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
                this.statusOk = Color.parseColor("#1B5E20");
                this.statusError = Color.parseColor("#B71C1C");
                this.statusGuide = Color.parseColor("#1E3A8A");
                this.warnBg = Color.parseColor("#FFF3CD");
                this.warnText = Color.parseColor("#856404");
                this.buttonBg = Color.parseColor("#E2E8F0");
                this.buttonText = Color.parseColor("#111827");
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

    public static void applyActivityTheme(Activity activity) {
        if (isDark(activity)) {
            activity.setTheme(android.R.style.Theme_DeviceDefault);
        } else {
            activity.setTheme(android.R.style.Theme_DeviceDefault_Light_DarkActionBar);
        }
    }

    public static Palette getPalette(Context context) {
        return new Palette(isDark(context));
    }

    public static void styleCheckBox(CheckBox cb, Palette pal) {
        cb.setTextColor(pal.textPrimary);
    }

    public static void styleRadioButton(RadioButton rb, Palette pal) {
        rb.setTextColor(pal.textPrimary);
    }

    public static void styleButton(Button btn, Palette pal) {
        if (Build.VERSION.SDK_INT >= 21) {
            btn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(pal.buttonBg));
        } else {
            btn.setBackgroundColor(pal.buttonBg);
        }
        btn.setTextColor(pal.buttonText);
    }

    public static <T> ArrayAdapter<T> makeSpinnerAdapter(Context context, List<T> items, final Palette pal) {
        ArrayAdapter<T> adapter = new ArrayAdapter<T>(context, android.R.layout.simple_spinner_item, items) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View v = super.getView(position, convertView, parent);
                if (v instanceof TextView) {
                    ((TextView) v).setTextColor(pal.textPrimary);
                }
                return v;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                View v = super.getDropDownView(position, convertView, parent);
                v.setBackgroundColor(pal.cardBg);
                if (v instanceof TextView) {
                    ((TextView) v).setTextColor(pal.textPrimary);
                }
                return v;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return adapter;
    }
}
