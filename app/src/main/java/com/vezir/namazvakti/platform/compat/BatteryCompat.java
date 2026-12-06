package com.vezir.namazvakti.platform.compat;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import com.vezir.namazvakti.BuildConfig;
import java.util.Locale;

/**
 * Pil optimizasyonu (Doze Mode) ve ureticiye ozel arka plan kisitlamasi rehberi.
 */
public class BatteryCompat {

    public static boolean isIgnoringBatteryOptimizations(Context context) {
        if (Build.VERSION.SDK_INT >= 23) {
            PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            return pm != null && pm.isIgnoringBatteryOptimizations(context.getPackageName());
        }
        return true;
    }

    public static void requestIgnoreBatteryOptimizations(Context context) {
        if (Build.VERSION.SDK_INT >= 23) {
            if (BuildConfig.ENABLE_SELF_UPDATE) {
                Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                intent.setData(Uri.parse("package:" + context.getPackageName()));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    context.startActivity(intent);
                    return;
                } catch (Exception ignored) {
                }
            }
            Intent fallback = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
            fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try {
                context.startActivity(fallback);
            } catch (Exception ignored) {
            }
        }
    }

    public static void openAutostartOrAppSettings(Context context) {
        String pkg = context.getPackageName();
        String m = Build.MANUFACTURER != null ? Build.MANUFACTURER.toLowerCase(Locale.US) : "";
        if (m.contains("xiaomi") || m.contains("redmi") || m.contains("poco")) {
            Intent[] candidates = new Intent[]{
                    new Intent("miui.intent.action.OP_AUTO_START")
                            .addCategory(Intent.CATEGORY_DEFAULT)
                            .putExtra("packageName", pkg),
                    new Intent().setComponent(new ComponentName(
                            "com.miui.securitycenter",
                            "com.miui.permcenter.autostart.AutoStartManagementActivity"
                    )),
                    new Intent().setComponent(new ComponentName(
                            "com.miui.securitycenter",
                            "com.miui.appmanager.ApplicationsDetailsActivity"
                    )).putExtra("package_name", pkg)
            };
            for (Intent candidate : candidates) {
                candidate.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    context.startActivity(candidate);
                    return;
                } catch (Exception ignored) {
                }
            }
        }
        try {
            Intent details = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            details.setData(Uri.parse("package:" + pkg));
            details.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(details);
        } catch (Exception ignored) {
        }
    }

    public static String getManufacturerAdvice(String manufacturer) {
        if (manufacturer == null) {
            manufacturer = "";
        }
        String m = manufacturer.toLowerCase(Locale.US);
        if (m.contains("xiaomi") || m.contains("redmi") || m.contains("poco")) {
            return "Xiaomi / Redmi / Poco cihazlarda:\n"
                    + "1) Ayarlar > Uygulamalar > Vezir Namaz Vakti > Otomatik Başlatma'yı açın.\n"
                    + "2) Pil Tasarrufu bölümünden 'Kısıtlama Yok' seçeneğini seçin.";
        }
        if (m.contains("samsung")) {
            return "Samsung cihazlarda:\n"
                    + "1) Ayarlar > Pil > Arka Plan Kullanım Sınırları bölümüne girin.\n"
                    + "2) Vezir Namaz Vakti'ni 'Asla Uyutulmayan Uygulamalar' listesine ekleyin.";
        }
        if (m.contains("huawei") || m.contains("honor")) {
            return "Huawei / Honor cihazlarda:\n"
                    + "1) Ayarlar > Pil > Uygulama Başlatma'ya girin.\n"
                    + "2) Otomatik yönetimi kapatıp 'Arka planda çalış' seçeneğini aktif edin.";
        }
        if (m.contains("oppo") || m.contains("realme") || m.contains("oneplus")) {
            return "Oppo / Realme / OnePlus cihazlarda:\n"
                    + "1) Uygulama Bilgisi > Pil Kullanımı'na girin.\n"
                    + "2) 'Arka plan etkinliğine izin ver' ve 'Otomatik başlat' seçeneklerini açın.";
        }
        return "Cihazınızın Ayarlar > Uygulamalar > Vezir Namaz Vakti > Pil bölümünden "
                + "'Kısıtlanmamış / Sınırsız' seçeneğini seçmeniz vakit bildirimlerinin gecikmesini önler.";
    }
}
