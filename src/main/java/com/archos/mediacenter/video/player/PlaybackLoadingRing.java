package com.archos.mediacenter.video.player;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.RelativeLayout;
import com.archos.mediacenter.video.foundation.DoubleRingDrawable;

/** The player's one loading ring, in the centre of the screen while playback waits (RULES §19 and §21; R352). */
@SuppressLint("ViewConstructor")
final class PlaybackLoadingRing extends ProgressBar
{
    private static final int SIZE_DP = 32;

    /** Goes in just under {@code above}, so that Preparing playback, the controls and the panels all cover it. */
    PlaybackLoadingRing(Context context, View above)
    {
        super(context, null, android.R.attr.progressBarStyleSmall);
        setIndeterminateDrawable(new DoubleRingDrawable());
        shown(false);
        int size = Math.round(SIZE_DP * getResources().getDisplayMetrics().density);
        RelativeLayout.LayoutParams place = new RelativeLayout.LayoutParams(size, size);
        place.addRule(RelativeLayout.CENTER_IN_PARENT);
        ViewGroup screen = (ViewGroup)above.getParent();
        screen.addView(this, screen.indexOfChild(above), place);
    }

    void shown(boolean waiting)
    {
        setVisibility(waiting ? VISIBLE : GONE);
    }
}
