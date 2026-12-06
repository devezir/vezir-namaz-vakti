package com.vezir.namazvakti.platform.widget;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import com.vezir.namazvakti.R;

/**
 * 4x2 gunluk namaz vakti karti ana ekran araci (widget).
 */
public class PrayerCardWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        WidgetUpdater.updateWidgets(context, appWidgetManager, appWidgetIds,
                R.layout.widget_prayer_card, true);
    }
}
