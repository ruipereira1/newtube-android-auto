package com.newtube.mobile.car;

import android.app.Presentation;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Rect;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.view.Gravity;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.media3.ui.AspectRatioFrameLayout;

/**
 * Fills the car screen with the video without stretching it.
 *
 * <p>The host gives a raw {@link Surface} the size of the whole car screen. Handing it straight to
 * the decoder stretches a 16:9 video to the screen's shape (2:1 on the desktop head unit, wider on
 * many cars). Instead, the host surface backs a private {@link VirtualDisplay}; a
 * {@link Presentation} on that display holds an {@link AspectRatioFrameLayout} in zoom mode with
 * a {@link SurfaceView} inside. The player renders into that SurfaceView, so the picture keeps
 * its shape and covers the whole screen; whatever does not fit (a little at the top and bottom of
 * a 16:9 video on a wide screen) is cropped. When filling would crop more than about 10% (a very
 * wide screen, the narrow split-screen column, a vertical Short), the whole picture is shown
 * with black bars instead. Never distorted.</p>
 */
final class CarLetterbox {
    /** Fill the screen only if that crops at most about 10% of the picture. */
    private static final float MAX_FILL_CROP = 1.12f;

    interface Listener {
        /** The video surface is ready: give it to the player. */
        void onVideoSurfaceReady(@NonNull Surface surface);

        /** The video surface is going away: take it from the player now. */
        void onVideoSurfaceGone(@NonNull Surface surface);
    }

    private final VirtualDisplay mDisplay;
    private final Presentation mPresentation;
    private final FrameLayout mVisibleBox;
    private final AspectRatioFrameLayout mFrame;
    @Nullable
    private Surface mVideoSurface;
    private float mAspectRatio;
    /** The part of the car screen the video gets, in pixels (the whole surface until told). */
    private int mBoxWidth;
    private final int mBoxHeight;
    private final int mSurfaceWidth;

    /** @throws RuntimeException if the virtual display or its window cannot be created. */
    CarLetterbox(@NonNull Context context, @NonNull Surface hostSurface, int width, int height,
            int dpi, @NonNull Listener listener) {
        mBoxWidth = width;
        mBoxHeight = height;
        mSurfaceWidth = width;
        DisplayManager displayManager = context.getSystemService(DisplayManager.class);
        mDisplay = displayManager.createVirtualDisplay("NewTubeCar", width, height,
                Math.max(dpi, 1), hostSurface, 0);
        if (mDisplay == null) {
            throw new IllegalStateException("No virtual display for the car surface");
        }

        try {
            mPresentation = new Presentation(context, mDisplay.getDisplay());

            FrameLayout root = new FrameLayout(mPresentation.getContext());
            root.setBackgroundColor(Color.BLACK);

            // The columns of the screen the host leaves to the app (split screen gives it only
            // part of the width). The video fills that part, at full height.
            mVisibleBox = new FrameLayout(mPresentation.getContext());

            mFrame = new AspectRatioFrameLayout(mPresentation.getContext());
            mFrame.setResizeMode(AspectRatioFrameLayout.RESIZE_MODE_ZOOM);
            mFrame.setAspectRatio(16f / 9f);

            SurfaceView videoView = new SurfaceView(mPresentation.getContext());
            videoView.getHolder().addCallback(new SurfaceHolder.Callback() {
                @Override
                public void surfaceCreated(@NonNull SurfaceHolder holder) {
                    mVideoSurface = holder.getSurface();
                    listener.onVideoSurfaceReady(mVideoSurface);
                }

                @Override
                public void surfaceChanged(@NonNull SurfaceHolder holder, int format, int w, int h) {
                }

                @Override
                public void surfaceDestroyed(@NonNull SurfaceHolder holder) {
                    Surface surface = mVideoSurface;
                    mVideoSurface = null;
                    if (surface != null) {
                        listener.onVideoSurfaceGone(surface);
                    }
                }
            });

            mFrame.addView(videoView, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            mVisibleBox.addView(mFrame, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT,
                    Gravity.CENTER));
            root.addView(mVisibleBox, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

            updateResizeMode();
            mPresentation.setContentView(root);
            mPresentation.show();
        } catch (RuntimeException e) {
            mDisplay.release();
            throw e;
        }
    }

    /** Width / height of the picture as it should be shown (pixel aspect ratio included). */
    void setVideoAspectRatio(float aspectRatio) {
        if (aspectRatio <= 0 || Float.isNaN(aspectRatio) || aspectRatio == mAspectRatio) {
            return;
        }
        mAspectRatio = aspectRatio;
        mFrame.setAspectRatio(aspectRatio);
        updateResizeMode();
    }

    /**
     * Fill the space only when that crops very little; otherwise show the whole picture with
     * black bars. Car screens vary a lot (wide 2.5:1 screens, the split screen with a narrow
     * column), and filling them cut off much of the picture: heads, subtitles, scores.
     */
    private void updateResizeMode() {
        float video = mAspectRatio > 0 ? mAspectRatio : 16f / 9f;
        float box = mBoxHeight > 0 ? mBoxWidth / (float) mBoxHeight : video;
        float ratio = box > video ? box / video : video / box;
        mFrame.setResizeMode(ratio <= MAX_FILL_CROP
                ? AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                : AspectRatioFrameLayout.RESIZE_MODE_FIT);
    }

    /**
     * Fills this part of the surface (host coordinates); null = whole surface. Only the width is
     * used: the host's buttons float over the video and hide themselves, so the video keeps the
     * full height instead of shrinking to make room for them.
     */
    void setVisibleArea(@Nullable Rect area) {
        FrameLayout.LayoutParams params;
        if (area == null || area.isEmpty()) {
            params = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
            mBoxWidth = mSurfaceWidth;
        } else {
            mBoxWidth = area.width();
            params = new FrameLayout.LayoutParams(area.width(),
                    FrameLayout.LayoutParams.MATCH_PARENT, Gravity.TOP | Gravity.START);
            params.leftMargin = area.left;
        }
        mVisibleBox.setLayoutParams(params);
        updateResizeMode();
    }

    /** Tears down the window and the virtual display (the video surface is reported gone first). */
    void release() {
        try {
            mPresentation.dismiss();
        } catch (RuntimeException e) {
            // The display may already be gone with the host surface.
        }
        mDisplay.release();
    }
}
