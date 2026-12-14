package com.newtube.mobile.ui.common;

import android.app.Activity;
import android.view.FocusFinder;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewParent;

import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

/**
 * NEWTUBE(android-tv): keeps the remote's left/right arrows inside a video grid.
 *
 * <p>Android's focus search looks at the whole window, so right on the last card of a row jumped to
 * whatever sat nearest beyond the grid (the search button at the top of Home), and you lost your
 * place. On a TV, left/right at the edge of a grid now simply stay put, like the TV apps; up and
 * down still leave it (to the chips above, for example).
 */
public final class TvGridEdges {
    private TvGridEdges() {
    }

    /** @return true if the key would have left a grid sideways and was swallowed */
    public static boolean consume(Activity activity, KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_DOWN) {
            return false;
        }
        int direction;
        switch (event.getKeyCode()) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                direction = View.FOCUS_LEFT;
                break;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                direction = View.FOCUS_RIGHT;
                break;
            default:
                return false;
        }
        View focused = activity.getCurrentFocus();
        RecyclerView grid = focused != null ? gridAround(focused) : null;
        if (grid == null) {
            return false;
        }
        return FocusFinder.getInstance().findNextFocus(grid, focused, direction) == null;
    }

    /** The multi-column grid the view is in, or null. A one-column list or a row of chips is not one. */
    private static RecyclerView gridAround(View view) {
        ViewParent parent = view.getParent();
        while (parent instanceof View) {
            if (parent instanceof RecyclerView) {
                RecyclerView.LayoutManager layout = ((RecyclerView) parent).getLayoutManager();
                if (layout instanceof GridLayoutManager && ((GridLayoutManager) layout).getSpanCount() > 1) {
                    return (RecyclerView) parent;
                }
                return null;
            }
            parent = parent.getParent();
        }
        return null;
    }
}
