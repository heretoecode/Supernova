package com.archos.mediacenter.video.leanback.details;

import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.widget.LinearLayout;

/** One compound perimeter and fill, with an open join beneath the selected tab. */
final class ConnectedDetailsPanel extends LinearLayout {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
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

    private boolean focusInContent;

    /** Whether the remote is in the open tab's content (bright underline) or not (dull underline). */
    void focusInContent(boolean value) {
        focusInContent = value;
    }

    /**
     * The tab row's line is the library toolbar line (owner, 21 Nov; DETAILS.md): white 35%, about 2 px, fading out at
     * both ends. The open tab keeps a white underline on it, bright while the remote is in its content, dull while the
     * remote is on the row (RULES §3); none under the focused tab's own box.
     */
    @Override
    protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);
        if (selected == null || !(selected.getParent() instanceof View))
            return;
        View row = (View) selected.getParent();
        float line = row.getBottom();
        // R180: the one lifted-pen line; the open tab's underline (the shared tab row's) sits on it.
        int pen = com.archos.mediacenter.video.leanback.LiftedPenLine.height(getContext());
        float thickness = com.archos.mediacenter.video.leanback.PageTabs.underlineHeight(getContext()) / 2f;
        paint.setStyle(Paint.Style.FILL);
        this.pen.setBounds(edgeInset, Math.round(line - pen), getWidth() - edgeInset, Math.round(line));
        this.pen.draw(canvas);
        if (selected.isFocused())
            return;
        int[] at = new int[2];
        int[] mine = new int[2];
        selected.getLocationInWindow(at);
        getLocationInWindow(mine);
        float left = at[0] - mine[0] + selected.getPaddingLeft();
        float right = at[0] - mine[0] + selected.getWidth() - selected.getPaddingRight();
        paint.setColor(focusInContent ? 0xFFFFFFFF : 0x59FFFFFF);
        // R208: 12 px under the tab's word (the shared place from the box's top), not on the row's line.
        float top = at[1] - mine[1] + com.archos.mediacenter.video.leanback.PageTabs.underlineTop(getContext());
        top = Math.min(top, line - 2 * thickness);
        canvas.drawRect(left, top, right, top + 2 * thickness, paint);
    }
}
