package com.newtube.mobile.ui.common;

import android.app.UiModeManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.Configuration;

/**
 * NEWTUBE(android-tv): tells whether the app is running on a TV (Android TV / Google TV boxes,
 * sticks and TVs), where there is no touchscreen and everything is done with a remote's D-pad.
 *
 * <p>Every TV-only behaviour (the focus ring, the wider grid, the player's remote keys) checks
 * this, so phones, tablets and the car screen keep working exactly as before.
 */
public final class TvMode {
    private static Boolean sIsTv;

    private TvMode() {
    }

    /** True on a TV. The answer never changes while the app runs, so it is worked out once. */
    public static boolean isTv(Context context) {
        Boolean cached = sIsTv;
        if (cached != null) {
            return cached;
        }
        boolean tv = false;
        Context app = context.getApplicationContext() != null ? context.getApplicationContext() : context;
        UiModeManager uiMode = (UiModeManager) app.getSystemService(Context.UI_MODE_SERVICE);
        if (uiMode != null && uiMode.getCurrentModeType() == Configuration.UI_MODE_TYPE_TELEVISION) {
            tv = true;
        } else {
            // Some boxes report a normal UI mode; a leanback device with no touchscreen is a TV too.
            PackageManager pm = app.getPackageManager();
            tv = pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
                    && !pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN);
        }
        sIsTv = tv;
        return tv;
    }

    /**
     * The last answer of {@link #isTv(Context)}, for code that has no Context at hand (a
     * configuration callback). False until some screen has asked once, which every screen does
     * in its onCreate.
     */
    public static boolean isTvCached() {
        Boolean cached = sIsTv;
        return cached != null && cached;
    }
}
