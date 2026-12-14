package com.newtube.mobile.ui.common;

import android.animation.TimeInterpolator;
import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.ViewTreeObserver;
import android.view.animation.PathInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.Nullable;

import java.util.WeakHashMap;

/**
 * NEWTUBE(android-tv): the TV look of the browse screens, after the "NewTube TV - Premium v2" frame
 * in the design file: a dark aurora backdrop (teal light top-left, violet top-right), the Outfit
 * typeface, glass surfaces (the tab capsule, the topic chips, the continue-watching card) and the
 * focused card lifted a little towards the viewer.
 *
 * <p>The phone layouts paint their own opaque dark backgrounds on the root, the bars and the
 * lists, which would hide the backdrop. Rather than fork every layout, the opaque dark colour fills
 * are cleared after each layout pass (new list rows arrive on layout), and new text views get the
 * typeface on the same pass. Only plain dark fills are touched: images, chips, ripples and anything
 * light keep their look.</p>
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
    private static final int INK = 0xFF0A0B12;

    private static final WeakHashMap<TextView, Boolean> sStyled = new WeakHashMap<>();
    @Nullable
    private static Typeface[] sOutfit; // 300, 400, 500, 600

    private TvPremium() {
    }

    public static void install(Activity activity) {
        if (!TvMode.isTv(activity)) {
            return;
        }
        final View decor = activity.getWindow().getDecorView();
        final float density = decor.getResources().getDisplayMetrics().density;
        activity.getWindow().setBackgroundDrawable(aurora(density));
        loadOutfit(activity);
        final View content = activity.findViewById(android.R.id.content);
        ViewTreeObserver observer = decor.getViewTreeObserver();
        observer.addOnGlobalLayoutListener(() -> restyle(content));
        observer.addOnGlobalFocusChangeListener((oldFocus, newFocus) -> {
            lift(oldFocus, false, density, decor);
            lift(newFocus, true, density, decor);
        });
    }

    // ------------------------------------------------------------------ surfaces

    /** Frosted glass: a faint white fill with a fainter white rim. */
    public static GradientDrawable glass(Context context, float radiusDp, int fillAlpha, int rimAlpha) {
        float d = context.getResources().getDisplayMetrics().density;
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(radiusDp * d);
        g.setColor(Color.argb(fillAlpha, 255, 255, 255));
        if (rimAlpha > 0) {
            g.setStroke(Math.max(1, Math.round(1.5f * d)), Color.argb(rimAlpha, 255, 255, 255));
        }
        return g;
    }

    /** A solid white pill (the selected tab or chip). */
    public static GradientDrawable whitePill(Context context, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(radiusDp * context.getResources().getDisplayMetrics().density);
        g.setColor(Color.WHITE);
        return g;
    }

    /** A topic chip: white when selected, glass otherwise. */
    public static Drawable chip(Context context, boolean selected) {
        return selected ? whitePill(context, 22) : glass(context, 22, 14, 34);
    }

    public static int chipText(boolean selected) {
        return selected ? INK : 0xD9FFFFFF;
    }

    /**
     * The section tabs as a glass capsule of text pills: the selected one white with dark text, the
     * others plain light text, no icons (as in the design).
     */
    public static void styleTabs(com.google.android.material.bottomnavigation.BottomNavigationView nav) {
        Context c = nav.getContext();
        float d = c.getResources().getDisplayMetrics().density;
        nav.setBackground(glass(c, 30, 18, 36));
        nav.setElevation(0f);
        nav.setItemIconSize(0);
        nav.setItemActiveIndicatorEnabled(false);
        nav.setLabelVisibilityMode(com.google.android.material.navigation.NavigationBarView.LABEL_VISIBILITY_LABELED);
        int inset = Math.round(6 * d);
        StateListDrawable item = new StateListDrawable();
        item.addState(new int[]{android.R.attr.state_checked},
                new InsetDrawable(whitePill(c, 24), inset));
        item.addState(new int[]{android.R.attr.state_focused},
                new InsetDrawable(glass(c, 24, 30, 0), inset));
        item.addState(new int[]{}, new ColorDrawable(Color.TRANSPARENT));
        nav.setItemBackground(item);
        nav.setItemTextColor(new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{INK, 0xC0FFFFFF}));
        nav.setItemRippleColor(null);
        nav.setItemPaddingTop(Math.round(13 * d)); // the empty icon slot sits above the label
        nav.setItemPaddingBottom(0);
        nav.setMinimumHeight(Math.round(60 * d));
    }

    /** The red play mark before the app's name, as in the design. */
    public static void styleTitle(@Nullable TextView title) {
        if (title == null) {
            return;
        }
        float d = title.getResources().getDisplayMetrics().density;
        title.setCompoundDrawablesRelativeWithIntrinsicBounds(
                com.liskovsoft.smartyoutubetv2.tv.R.drawable.tv_logo, 0, 0, 0);
        title.setCompoundDrawablePadding(Math.round(12 * d));
    }

    /** The continue-watching card as a glass panel with a rounded picture and a quiet caption. */
    public static void styleResumeCard(View card, @Nullable ImageView thumb, @Nullable TextView caption) {
        if (card == null) {
            return;
        }
        Context c = card.getContext();
        card.setBackground(glass(c, 26, 13, 30));
        if (thumb != null) {
            round(thumb, 16);
        }
        if (caption != null) {
            caption.setAllCaps(true);
            caption.setLetterSpacing(0.16f);
            caption.setTextColor(0x8CFFFFFF);
        }
    }

    public static void round(View view, float radiusDp) {
        final float r = radiusDp * view.getResources().getDisplayMetrics().density;
        view.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline outline) {
                outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), r);
            }
        });
        view.setClipToOutline(true);
    }

    private static Drawable aurora(float density) {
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

    // ------------------------------------------------------------------ typeface

    private static void loadOutfit(Context context) {
        if (sOutfit != null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        try {
            int[] weights = {300, 400, 500, 600};
            Typeface[] faces = new Typeface[weights.length];
            for (int i = 0; i < weights.length; i++) {
                faces[i] = new Typeface.Builder(context.getAssets(), "fonts/Outfit.ttf")
                        .setFontVariationSettings("'wght' " + weights[i])
                        .build();
            }
            sOutfit = faces;
        } catch (RuntimeException e) {
            sOutfit = null; // keep the system font
        }
    }

    private static void applyFont(TextView text) {
        if (sOutfit == null || sStyled.containsKey(text)) {
            return;
        }
        sStyled.put(text, Boolean.TRUE);
        Typeface current = text.getTypeface();
        int weight = 400;
        if (current != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                weight = current.getWeight();
            }
            if (current.isBold()) {
                weight = Math.max(weight, 600);
            }
        }
        // Outfit runs heavier than Roboto at the same weight: one step lighter reads alike.
        Typeface face = weight >= 600 ? sOutfit[3] : weight >= 500 ? sOutfit[2] : sOutfit[1];
        text.setTypeface(face);
    }

    // ------------------------------------------------------------------ passes

    private static void restyle(View view) {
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
            ColorStateList fill =
                    ((com.google.android.material.shape.MaterialShapeDrawable) bg).getFillColor();
            int c = fill != null ? fill.getDefaultColor() : 0;
            if (Color.alpha(c) > 200 && isDark(c)) {
                view.setBackground(null);
                view.setBackgroundTintList(null);
                view.setElevation(0f);
            }
        }
        if (view instanceof TextView) {
            applyFont((TextView) view);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                restyle(group.getChildAt(i));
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
        if (up) {
            // The touch layouts paint a grey slab behind a focused card; the ring is the focus here.
            view.setBackground(null);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                view.setForeground(null);
            }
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
