package com.newtube.mobile.ui.common;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewTreeObserver;

/**
 * NEWTUBE(android-tv): a clear white ring around whatever has focus, so you can see from the sofa
 * where the remote's arrows are.
 *
 * <p>The touch screens were built for fingers: their focused state is the faint grey of a ripple,
 * which on a TV is almost invisible. Instead of restyling every layout, one rounded outline is
 * drawn on the window's overlay (above all content) and moved to the focused view on every frame
 * where it moved - after a key press, a scroll or a layout change. Views that fill most of the
 * window (the video surface, a full-screen list) get no ring: framing the whole screen says
 * nothing.
 *
 * <p>Only installed on a TV ({@link TvMode}); phones never see it.
 */
public final class TvFocusRing {
    private static final float STROKE_DP = 3f;
    private static final float CORNER_DP = 16f;
    private static final float PADDING_DP = 3f;
    /** A soft white halo outside the ring, as in the premium design. */
    private static final float HALO_DP = 7f;
    /** A focused view wider and taller than this share of the window gets no ring. */
    private static final float MAX_SHARE = 0.9f;

    private final View mDecor;
    private final GradientDrawable mRing;
    private final GradientDrawable mHalo;
    private final int mHaloPad;
    private final int mPadding;
    private final Rect mBounds = new Rect();
    private final Rect mEmpty = new Rect();
    private final int[] mViewLocation = new int[2];
    private final int[] mDecorLocation = new int[2];

    private TvFocusRing(View decor) {
        mDecor = decor;
        float density = decor.getResources().getDisplayMetrics().density;
        mPadding = Math.round(PADDING_DP * density);
        mRing = new GradientDrawable();
        mRing.setShape(GradientDrawable.RECTANGLE);
        mRing.setCornerRadius(CORNER_DP * density);
        mRing.setStroke(Math.round(STROKE_DP * density), Color.WHITE);
        mRing.setColor(Color.TRANSPARENT); // no wash: the picture under the ring stays clean
        mRing.setBounds(mEmpty);
        mHaloPad = Math.round(HALO_DP * density);
        mHalo = new GradientDrawable();
        mHalo.setShape(GradientDrawable.RECTANGLE);
        mHalo.setCornerRadius((CORNER_DP + HALO_DP) * density);
        mHalo.setStroke(mHaloPad, 0x30FFFFFF);
        mHalo.setColor(Color.TRANSPARENT);
        mHalo.setBounds(mEmpty);
    }

    /** Draws the ring on this screen if the app runs on a TV; does nothing elsewhere. */
    public static void install(Activity activity) {
        if (!TvMode.isTv(activity)) {
            return;
        }
        View decor = activity.getWindow().getDecorView();
        TvFocusRing ring = new TvFocusRing(decor);
        decor.getOverlay().add(ring.mHalo);
        decor.getOverlay().add(ring.mRing);
        ViewTreeObserver observer = decor.getViewTreeObserver();
        observer.addOnGlobalFocusChangeListener((oldFocus, newFocus) -> ring.update());
        observer.addOnPreDrawListener(() -> {
            ring.update();
            return true;
        });
    }

    private void update() {
        View focused = mDecor.findFocus();
        if (focused == null || !focused.isShown() || focused.getWidth() == 0 || focused.getHeight() == 0
                || (focused.getWidth() > mDecor.getWidth() * MAX_SHARE
                && focused.getHeight() > mDecor.getHeight() * MAX_SHARE)) {
            setBounds(mEmpty);
            return;
        }
        focused.getLocationInWindow(mViewLocation);
        mDecor.getLocationInWindow(mDecorLocation);
        int left = mViewLocation[0] - mDecorLocation[0];
        int top = mViewLocation[1] - mDecorLocation[1];
        // A view scaled up on focus (some buttons animate) is framed at its drawn size.
        int width = Math.round(focused.getWidth() * focused.getScaleX());
        int height = Math.round(focused.getHeight() * focused.getScaleY());
        mBounds.set(left - mPadding, top - mPadding, left + width + mPadding, top + height + mPadding);
        setBounds(mBounds);
    }

    private void setBounds(Rect bounds) {
        if (!bounds.equals(mRing.getBounds())) {
            mRing.setBounds(bounds);
            if (bounds.isEmpty()) {
                mHalo.setBounds(mEmpty);
            } else {
                mHalo.setBounds(bounds.left - mHaloPad, bounds.top - mHaloPad,
                        bounds.right + mHaloPad, bounds.bottom + mHaloPad);
            }
            mDecor.invalidate();
        }
    }
}
