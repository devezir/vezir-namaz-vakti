package com.vezir.namazvakti.ui.common;

import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;

/**
 * Android 15+ (targetSdk 35) edge-to-edge modunda icerigin durum cubugu,
 * ActionBar ve navigasyon cubugu altinda kalmamasi icin WindowInsets uygular.
 */
public final class UiInsetsHelper {

    private UiInsetsHelper() {
    }

    public static void applySystemBarInsets(final ViewGroup target) {
        if (target == null) {
            return;
        }
        target.setClipToPadding(false);
        final int baseLeft = target.getPaddingLeft();
        final int baseTop = target.getPaddingTop();
        final int baseRight = target.getPaddingRight();
        final int baseBottom = target.getPaddingBottom();

        if (Build.VERSION.SDK_INT >= 20) {
            target.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override
                public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                    int left;
                    int top;
                    int right;
                    int bottom;
                    if (Build.VERSION.SDK_INT >= 30) {
                        android.graphics.Insets sys = insets.getInsets(
                                WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout()
                        );
                        left = sys.left;
                        top = sys.top;
                        right = sys.right;
                        bottom = sys.bottom;
                    } else {
                        left = insets.getSystemWindowInsetLeft();
                        top = insets.getSystemWindowInsetTop();
                        right = insets.getSystemWindowInsetRight();
                        bottom = insets.getSystemWindowInsetBottom();
                    }
                    v.setPadding(
                            baseLeft + left,
                            baseTop + top,
                            baseRight + right,
                            baseBottom + bottom
                    );
                    return insets;
                }
            });
            target.requestApplyInsets();
        }
    }
}
