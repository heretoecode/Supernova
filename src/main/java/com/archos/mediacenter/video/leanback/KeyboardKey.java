package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.graphics.Canvas;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.EditText;
import androidx.appcompat.widget.AppCompatTextView;

/**
 * A key of the one keyboard (RULES §15). No Phone key (owner, 25 Nov 2026): while a key holds the remote's focus it
 * tells Android that the text box is being typed into and hands over the box's own input connection, so the phone
 * app's typing box (and paste) lands in the box with no button to press. Android's on-screen keyboard stays hidden.
 */
final class KeyboardKey extends AppCompatTextView
{
    private final EditText target;
    private PreviewIcon centreIcon;

    KeyboardKey(Context context, EditText target)
    {
        super(context);
        this.target = target;
        setShowSoftInputOnFocus(false);
    }

    /** R147: an icon alone, centred on the key, in the key's text colour (black on the white focus box). */
    void setCentreIcon(String kind, int sizeDp)
    {
        centreIcon = new PreviewIcon(kind);
        int size = Math.round(sizeDp * getResources().getDisplayMetrics().density);
        centreIcon.setBounds(0, 0, size, size);
        setText("");
        invalidate();
    }

    boolean hasCentreIcon()
    {
        return centreIcon != null;
    }

    @Override
    protected void onDraw(Canvas canvas)
    {
        super.onDraw(canvas);
        if (centreIcon == null)
            return;
        android.graphics.Rect bounds = centreIcon.getBounds();
        float left = (getWidth() - bounds.width()) / 2f;
        float top = (getHeight() - bounds.height()) / 2f;
        centreIcon.setColorFilter(new android.graphics.PorterDuffColorFilter(getCurrentTextColor(),
            android.graphics.PorterDuff.Mode.SRC_IN));
        int saved = canvas.save();
        canvas.translate(getScrollX() + left, getScrollY() + top);
        centreIcon.draw(canvas);
        canvas.restoreToCount(saved);
    }

    @Override
    public boolean onCheckIsTextEditor()
    {
        return target != null && target.isEnabled();
    }

    @Override
    public InputConnection onCreateInputConnection(EditorInfo out)
    {
        if (target == null)
            return null;
        InputConnection connection = target.onCreateInputConnection(out);
        // Android's own keyboard never opens over Supernova's: only the connection is offered.
        out.imeOptions |= EditorInfo.IME_FLAG_NO_FULLSCREEN | EditorInfo.IME_FLAG_NO_EXTRACT_UI;
        return connection;
    }
}
