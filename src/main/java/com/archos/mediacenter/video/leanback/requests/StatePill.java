package com.archos.mediacenter.video.leanback.requests;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;

import androidx.appcompat.widget.AppCompatTextView;

import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.ProgressBadge;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.requests.TitleState;

/** #364: the one state pill (DISCOVER_REQUEST.md): an icon and a word or two in a thin round outline. */
public final class StatePill extends AppCompatTextView
{
    public static final int HEIGHT_PX = 46;
    private static final int SIDE_PX = 18;
    private static final int ICON_PX = 20;
    private static final int WORDS_PX = 22;
    private static final int GAP_PX = 10;

    private String icon;
    private boolean filled;
    private boolean picture;
    private int ink = Color.WHITE;
    private int wide;

    public StatePill(Context context)
    {
        super(context);
        setTextSize(WORDS_PX / 2f);
        setIncludeFontPadding(false);
        setSingleLine(true);
        setGravity(Gravity.CENTER);
        setMinHeight(px(HEIGHT_PX));
        setPadding(px(SIDE_PX), 0, px(SIDE_PX), 0);
        setFocusable(false);
    }

    /** In a column every pill is this wide, its icon and words in the middle. */
    public void wide(int px)
    {
        wide = px;
        setWidth(px);
        setPadding(0, 0, 0, 0);
    }

    public StatePill show(TitleState state)
    {
        return show(icon(state.kind), state.words());
    }

    /** {@code mark}: "" for words alone. */
    public StatePill show(String mark, String words)
    {
        icon = mark;
        setText(words);
        paint();
        return this;
    }

    /** Under a focused card: filled white, as what has the remote. */
    public void fill(boolean on)
    {
        filled = on;
        paint();
    }

    /** On a card's picture: dark behind its words, whatever the picture. */
    void onPicture()
    {
        picture = true;
        paint();
    }

    /** On a row that is white while it has the remote. */
    public void ink(int colour)
    {
        ink = colour;
        paint();
    }

    private void paint()
    {
        if (icon == null)
        {
            return;
        }
        int words = filled ? SupernovaStyle.FOCUS_TEXT : ink;
        setTextColor(words);
        if (!icon.isEmpty())
        {
            PreviewIcon.apply(this, icon, ICON_PX / 2);
            setCompoundDrawablePadding(px(GAP_PX));
        }
        if (wide > 0)
        {
            int content = (icon.isEmpty() ? 0 : px(ICON_PX + GAP_PX)) + (int) Math.ceil(getPaint().measureText(getText().toString()));
            int side = Math.max(0, (wide - content) / 2);
            setPadding(side, 0, side, 0);
        }
        SupernovaStyle.inkIcons(this, words);
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(px(HEIGHT_PX) / 2f);
        if (filled)
        {
            shape.setColor(SupernovaStyle.FOCUS_FILL);
        }
        else
        {
            shape.setColor(picture ? 0xD916181C : Color.TRANSPARENT);
            shape.setStroke(Math.max(1, px(1)), ink == Color.WHITE ? 0xB3FFFFFF : ink);
        }
        setBackground(shape);
    }

    public static String icon(TitleState.Kind kind)
    {
        switch (kind)
        {
            case REQUESTED:
                return "clock";
            case WAITING:
                return "stopwatch";
            case DOWNLOADING:
                return "download";
            case ARRIVED:
                return "tray";
            case IN_LIBRARY:
                return "check";
            case OUT:
                return "date";
            default:
                return "plus";
        }
    }

    private int px(int px1080)
    {
        return ProgressBadge.px(getContext(), px1080);
    }
}
