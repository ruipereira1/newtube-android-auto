package com.newtube.mobile.ui.common;

import android.animation.TimeInterpolator;
import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.animation.PathInterpolator;

/**
 * NEWTUBE(android-tv): the TV look of the browse screens, after the "NewTube TV - Premium" frame in
 * the design file: a dark aurora backdrop (teal light top-left, violet top-right) instead of flat
 * black, and the focused card lifted a little towards the viewer, as TV home screens do.
 *
 * <p>The phone layouts paint their own opaque dark backgrounds on the root, the bars and the
 * lists, which would hide the backdrop. Rather than fork every layout, the opaque dark colour fills
 * are cleared after each layout pass (new list rows arrive on layout). Only plain colour fills that
 * are dark are touched: images, chips, ripples and anything light keep their look.</p>
 *
 * <p>Only on a TV ({@link TvMode}); never on the player, whose video needs its black.</p>
 */
public final class TvPremium {
    private static final float LIFT = 1.05f;
    private static final long LIFT_MS = 160;
    /** A focused view smaller than this (dp) is a button or a chip: it gets the ring, not the lift. */
    private static final int MIN_LIFT_W_DP = 160;
    private static final int MIN_LIFT_H_DP = 110;
    private static final TimeInterpolator EASE = new PathInterpolator(0.2f, 0f, 0f, 1f);

    private TvPremium() {
    }

    public static void install(Activity activity) {
        if (!TvMode.isTv(activity)) {
            return;
        }
        final View decor = activity.getWindow().getDecorView();
        final float density = decor.getResources().getDisplayMetrics().density;
        activity.getWindow().setBackgroundDrawable(aurora(decor.getWidth(), density));
        final View content = activity.findViewById(android.R.id.content);
        ViewTreeObserver observer = decor.getViewTreeObserver();
        observer.addOnGlobalLayoutListener(() -> clearDarkFills(content));
        observer.addOnGlobalFocusChangeListener((oldFocus, newFocus) -> {
            lift(oldFocus, false, density, decor);
            lift(newFocus, true, density, decor);
        });
    }

    private static Drawable aurora(int width, float density) {
        GradientDrawable base = new GradientDrawable();
        base.setColor(0xFF04050A);
        GradientDrawable teal = radial(0x660D8C96, 0.18f, 0f, 760 * density);
        GradientDrawable violet = radial(0x606B38D8, 0.85f, 0f, 820 * density);
        GradientDrawable fade = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x00000000, 0x00000000, 0xC004050A});
        return new LayerDrawable(new Drawable[]{base, teal, violet, fade});
    }

    private static GradientDrawable radial(int color, float cx, float cy, float radius) {
        GradientDrawable g = new GradientDrawable();
        g.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        g.setColors(new int[]{color, color & 0x00FFFFFF});
        g.setGradientCenter(cx, cy);
        g.setGradientRadius(radius);
        return g;
    }

    private static void clearDarkFills(View view) {
        if (view == null || !view.isShown()) {
            return;
        }
        Drawable bg = view.getBackground();
        if (bg instanceof ColorDrawable) {
            int c = ((ColorDrawable) bg).getColor();
            if (Color.alpha(c) > 200 && isDark(c)) {
                view.setBackground(null);
            }
        } else if (bg instanceof com.google.android.material.shape.MaterialShapeDrawable) {
            // The tab bar (BottomNavigationView) paints itself with a Material shape, not a colour.
            android.content.res.ColorStateList fill =
                    ((com.google.android.material.shape.MaterialShapeDrawable) bg).getFillColor();
            int c = fill != null ? fill.getDefaultColor() : 0;
            if (Color.alpha(c) > 200 && isDark(c)) {
                view.setBackground(null);
                view.setBackgroundTintList(null);
                view.setElevation(0f);
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                clearDarkFills(group.getChildAt(i));
            }
        }
    }

    private static boolean isDark(int c) {
        return Color.red(c) < 48 && Color.green(c) < 48 && Color.blue(c) < 48;
    }

    private static void lift(View view, boolean up, float density, View decor) {
        if (view == null) {
            return;
        }
        if (up && (view.getWidth() < MIN_LIFT_W_DP * density || view.getHeight() < MIN_LIFT_H_DP * density
                || view.getWidth() > decor.getWidth() * 0.6f)) {
            return; // tabs, chips, buttons and full-width rows stay put
        }
        float target = up ? LIFT : 1f;
        if (view.getScaleX() == target) {
            return;
        }
        view.setPivotX(view.getWidth() / 2f);
        view.setPivotY(view.getHeight() / 2f);
        view.setTranslationZ(up ? 8 * density : 0f);
        view.animate().scaleX(target).scaleY(target).setDuration(LIFT_MS).setInterpolator(EASE).start();
    }
}
