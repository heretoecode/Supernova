package com.archos.mediacenter.video.leanback.details;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;
import android.widget.LinearLayout;

/** The Details tabs with the row's one line under them. */
final class ConnectedDetailsPanel extends LinearLayout {
    private View selected;
    private final com.archos.mediacenter.video.leanback.LiftedPenLine pen =
        new com.archos.mediacenter.video.leanback.LiftedPenLine();

    ConnectedDetailsPanel(Context context) {
        super(context);
        setOrientation(VERTICAL);
        setClipChildren(false);
        setClipToPadding(false);
        setWillNotDraw(false);
        setTag("details.connected.frame");
    }

    private int edgeInset;

    /** DT3: the panel spans the screen; its line keeps to the page margins. */
    void setEdgeInset(int inset) {
        if (edgeInset == inset)
            return;
        edgeInset = inset;
        invalidate();
    }

    void selected(View tab) {
        selected = tab;
        invalidate();
    }

    /**
     * The tab row's line is the library toolbar line (owner, 21 Nov; DETAILS.md): white 35%, about 2 px, fading out at
     * both ends.
     */
    @Override
    protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        if (selected == null || !(selected.getParent() instanceof View))
            return;
        View row = (View) selected.getParent();
        float line = row.getBottom();
        // R180: the one lifted-pen line.
        int pen = com.archos.mediacenter.video.leanback.LiftedPenLine.height(getContext());
        this.pen.setBounds(edgeInset, Math.round(line - pen), getWidth() - edgeInset, Math.round(line));
        this.pen.draw(canvas);
    }
}
