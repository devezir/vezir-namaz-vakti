package com.vezir.namazvakti.platform.widget;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import com.vezir.namazvakti.R;

/**
 * 4x1 kompakt namaz vakti serit araci (widget).
 */
public class PrayerStripWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        WidgetUpdater.updateWidgets(context, appWidgetManager, appWidgetIds,
                R.layout.widget_prayer_strip, false);
    }
}
