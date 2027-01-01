// Copyright 2017 Archos SA
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//      http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package com.archos.mediacenter.video.player;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import com.archos.mediacenter.video.R;
import android.widget.RelativeLayout;

/** Arranges playback controls in top-and-bottom or side-by-side layouts. */
public class PlayerControlsRelativeLayout extends RelativeLayout {
    int mState;
    int mPos;
    LayoutInflater mInflater;

    public PlayerControlsRelativeLayout(Context context) {
        super(context);
        mPos = 0;
        mState = 0;
        mInflater = LayoutInflater.from(context);
    }

    public PlayerControlsRelativeLayout(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        mInflater = LayoutInflater.from(context);
    }

    public PlayerControlsRelativeLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
        mInflater = LayoutInflater.from(context);
    }

    @Override
    public void onDraw(Canvas c) {
        super.onDraw(c);
    }

    /** P22: the shade's colours from the screen's foot upwards (eased, so it has no visible top edge). */
    static final int[] SHADE_COLOURS = {0xC0000000, 0x9C000000, 0x5C000000, 0x24000000, 0x08000000, 0x00000000};
    static final float[] SHADE_STOPS = {0f, 0.2f, 0.45f, 0.7f, 0.88f, 1f};
    /** P22: how far above the controls the shade keeps fading, in dp. */
    static final int SHADE_ABOVE_DP = 160;
    private final android.graphics.Paint shadePaint = new android.graphics.Paint();

    /**
     * P22 (owner, 27 Nov): the shade behind the controls ended in a hard line across the picture (a short gradient
     * painted on the control bar, which sits above the screen's foot). One long gradient now runs from the foot of
     * the screen to well above the controls and fades with them.
     */
    @Override
    protected void dispatchDraw(Canvas canvas) {
        View bar = findViewById(R.id.control_bar);
        int top = shadeTop(bar);
        if (top >= 0 && top < getHeight()) {
            shadePaint.setShader(new android.graphics.LinearGradient(0, getHeight(), 0, top, SHADE_COLOURS,
                                                                     SHADE_STOPS,
                                                                     android.graphics.Shader.TileMode.CLAMP));
            shadePaint.setAlpha(Math.round(255 * Math.max(0f, Math.min(1f, bar.getAlpha()))));
            canvas.drawRect(0, top, getWidth(), getHeight(), shadePaint);
        }
        // P93: the title block's corner shade, with the title block.
        View title = findViewById(R.id.preview_playback_title);
        if (title != null && title.getVisibility() == VISIBLE)
            titleShade.draw(canvas, getWidth(), titleShadeBottom(), title.getAlpha());
        clockShade.draw(canvas, getWidth(), findViewById(R.id.clock));
        super.dispatchDraw(canvas);
    }

    private final TitleShade titleShade = new TitleShade();
    private final ClockShade clockShade = new ClockShade();

    /** P93: where the corner shade has faded out: a little below the lowest line of the title block. */
    int titleShadeBottom() {
        int bottom = 0;
        for (int id : new int[] {R.id.preview_playback_title, R.id.preview_playback_episode,
                                 R.id.preview_playback_facts}) {
            View line = findViewById(id);
            if (line != null && line.getVisibility() == VISIBLE)
                bottom = Math.max(bottom, line.getBottom());
        }
        return bottom + Math.round(48 * getResources().getDisplayMetrics().density);
    }

    /** Where the shade starts fading in (local y), or -1 when the controls are hidden. */
    int shadeTop(View bar) {
        if (bar == null || bar.getVisibility() != VISIBLE || bar.getHeight() == 0)
            return -1;
        float y = bar.getTranslationY();
        View node = bar;
        while (node != this) {
            y += node.getTop();
            if (!(node.getParent() instanceof View))
                return -1;
            node = (View) node.getParent();
            if (node != this)
                y += node.getTranslationY();
        }
        float density = getResources().getDisplayMetrics().density;
        return Math.max(0, Math.round(y - SHADE_ABOVE_DP * density));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        // Keep the middle-left title block clear of a two-line chapter bubble on
        // constrained / enlarged-text viewports. All coordinates are local; HUD
        // hide/show translation must not change the safe composition.
        View title = findViewById(R.id.preview_playback_title), episode = findViewById(R.id.preview_playback_episode),
             bubble = findViewById(R.id.preview_scrub_time), bar = findViewById(R.id.control_bar);
        if (title != null && bubble != null && bar != null && title.getVisibility() == VISIBLE
            && bar.getVisibility() == VISIBLE && bubble.getHeight() > 0) {
            int bubbleTop = Math.round(bubble.getTranslationY());
            View node = bubble;
            while (node != this) {
                bubbleTop += node.getTop();
                if (!(node.getParent() instanceof View)) {
                    node = null;
                    break;
                }
                node = (View) node.getParent();
            }
            if (node == this) {
                float density = getResources().getDisplayMetrics().density;
                int gap = Math.round(4 * density),
                    metadata = episode != null && episode.getVisibility() == VISIBLE ? episode.getHeight() + gap : 0;
                int safeTop = Math.max(Math.round(24 * density),
                    Math.min(title.getTop(), bubbleTop - Math.round(12 * density) - title.getHeight() - metadata));
                title.layout(title.getLeft(), safeTop, title.getRight(), safeTop + title.getHeight());
                if (metadata > 0)
                    episode.layout(episode.getLeft(), title.getBottom() + gap, episode.getRight(),
                        title.getBottom() + gap + episode.getHeight());
                // The facts line (PLAYER.md title block) stays under whatever is above it.
                View facts = findViewById(R.id.preview_playback_facts);
                View above = metadata > 0 ? episode : title;
                if (facts != null && facts.getVisibility() == VISIBLE)
                    facts.layout(facts.getLeft(), above.getBottom() + gap / 2, facts.getRight(),
                        above.getBottom() + gap / 2 + facts.getHeight());
            }
        }
        if (mState == 1)
            setSideBySide(true, mPos);
        else if (mState == 2)
            setTopBottom(true, mPos);
        else
            setTopBottom(false, mPos);
    }

    public void setTopBottom(boolean side, int pos) {
        mPos = pos;
        mState = 0;
        setX(0);
        this.setScaleX(1);
        this.setScaleY(1);
        setY(0);
        if (side) {
            mState = 2;
            //this.setPivotScaleX(0);

            if (pos == 1)
                setY(-getHeight() / 4);
            else
                setY(getHeight() / 4);
            this.setScaleY((float) 0.5);
        }
    }

    public void setSideBySide(boolean side, int pos) {
        mPos = pos;
        mState = 0;
        setY(0);
        this.setScaleY(1);
        this.setScaleX(1);
        setX(0);
        if (side) {
            mState = 1;
            //this.setPivotScaleX(0);
            this.setScaleX((float) 0.5);
            if (pos == 1)
                setX(-getWidth() / 4);
            else
                setX(getWidth() / 4);
        }
    }
}