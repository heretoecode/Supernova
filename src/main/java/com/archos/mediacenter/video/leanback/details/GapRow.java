package com.archos.mediacenter.video.leanback.details;

import android.content.Context;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.ProgressBadge;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.leanback.requests.StatePill;
import com.archos.mediacenter.video.requests.TitleState;

/** #364: under a season that isn't all here: "Request the rest of Season 2", what that is, and the state pill. */
final class GapRow extends LinearLayout
{
    private static final int HEIGHT_PX = 128;
    private final ImageView mark;
    private final TextView title;
    private final TextView line;
    private final StatePill pill;
    SeasonGap gap;

    GapRow(Context context)
    {
        super(context);
        setGravity(Gravity.CENTER_VERTICAL);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        setPadding(px(30), 0, px(30), 0);
        setBackground(SupernovaStyle.focusFill(context, 12));
        mark = new ImageView(context);
        addView(mark, new LayoutParams(px(30), px(30)));
        LinearLayout words = new LinearLayout(context);
        words.setOrientation(VERTICAL);
        LayoutParams wide = new LayoutParams(0, -2, 1);
        wide.leftMargin = px(30);
        addView(words, wide);
        title = text(34);
        words.addView(title);
        line = text(26);
        LayoutParams below = new LayoutParams(-1, -2);
        below.topMargin = px(6);
        words.addView(line, below);
        pill = new StatePill(context);
        pill.wide(px(236));
        LayoutParams beside = new LayoutParams(-2, px(StatePill.HEIGHT_PX));
        beside.leftMargin = px(30);
        // The pill's column, as in every list of titles (DISCOVER_REQUEST.md, `tv/06`, `tv/12`).
        beside.rightMargin = px(438);
        addView(pill, beside);
        setOnFocusChangeListener((v, focused) -> paint(focused));
    }

    static int height(Context context)
    {
        return ProgressBadge.px(context, HEIGHT_PX);
    }

    private TextView text(int px)
    {
        TextView text = new TextView(getContext());
        text.setTextSize(px / 2f);
        text.setSingleLine(true);
        text.setIncludeFontPadding(false);
        text.setEllipsize(TextUtils.TruncateAt.END);
        return text;
    }

    void show(SeasonGap shown)
    {
        gap = shown;
        setTag("gap:" + shown.season);
        boolean asked = !shown.state.isEmpty();
        title.setText(asked ? "Season " + shown.season : shown.title());
        line.setText(shown.line());
        if (asked)
        {
            TitleState.Kind kind = shown.state.startsWith("Down") ? TitleState.Kind.DOWNLOADING
                : shown.state.startsWith("Wait") ? TitleState.Kind.WAITING : TitleState.Kind.REQUESTED;
            pill.show(StatePill.icon(kind), shown.state);
            mark.setImageDrawable(PreviewIcon.of(StatePill.icon(kind)));
        }
        else
        {
            pill.show("plus", "Request");
            mark.setImageDrawable(PreviewIcon.of("plus"));
        }
        setContentDescription(title.getText() + ", " + line.getText() + ", " + pill.getText());
        paint(isFocused());
    }

    private void paint(boolean focused)
    {
        int ink = focused ? SupernovaStyle.FOCUS_TEXT : SupernovaStyle.TEXT;
        title.setTextColor(ink);
        SupernovaStyle.secondLine(line, focused);
        mark.setColorFilter(ink);
        pill.ink(focused ? ink : android.graphics.Color.WHITE);
    }

    @Override
    public View focusSearch(View focused, int direction)
    {
        return direction == FOCUS_LEFT || direction == FOCUS_RIGHT ? this : super.focusSearch(focused, direction);
    }

    private int px(int px1080)
    {
        return ProgressBadge.px(getContext(), px1080);
    }
}
