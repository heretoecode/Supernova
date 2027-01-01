package com.archos.mediacenter.video.leanback.requests;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.archos.mediacenter.video.diagnostics.ArtworkRequest;
import com.archos.mediacenter.video.leanback.ArtworkEdge;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.ProgressBadge;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.requests.SeerrTitle;
import com.archos.mediacenter.video.requests.TitleState;
import com.squareup.picasso.Picasso;

/**
 * #364: a title in a list (`tv/08`'s All Titles, `tv/12`'s Your Requests): picture, name, a line, the state pill in its
 * fixed column and, where there is something to do beside opening its page, a button Right of it.
 */
public final class TitleRow extends LinearLayout
{
    public static final int HEIGHT_PX = 128;
    static final int PILL_PX = 236;
    /** From the pill's right side to the row's. */
    static final int AFTER_PILL_PX = 468;
    private static final int SIDE_PX = 28;

    private final ImageView picture;
    private final TextView name;
    private final TextView line;
    private final ProgressLine bar;
    private final StatePill pill;
    private final FrameLayout end;
    private final android.graphics.Paint divider = new android.graphics.Paint();
    private TextView button;
    private boolean above;

    public TitleRow(Context context)
    {
        super(context);
        setGravity(Gravity.CENTER_VERTICAL);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setPadding(px(SIDE_PX), 0, px(SIDE_PX), 0);
        setMinimumHeight(px(HEIGHT_PX));
        FrameLayout thumb = new FrameLayout(context);
        GradientDrawable frame = new GradientDrawable();
        frame.setColor(0xFF22262D);
        frame.setCornerRadius(px(8));
        thumb.setBackground(frame);
        thumb.setClipToOutline(true);
        thumb.setForeground(new ArtworkEdge(context, 4, false));
        picture = new ImageView(context);
        picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
        thumb.addView(picture, new FrameLayout.LayoutParams(-1, -1));
        addView(thumb, new LayoutParams(px(128), px(72)));
        LinearLayout words = new LinearLayout(context);
        words.setOrientation(VERTICAL);
        LayoutParams wide = new LayoutParams(0, -2, 1);
        wide.leftMargin = px(SIDE_PX);
        wide.rightMargin = px(SIDE_PX);
        addView(words, wide);
        name = text(36);
        words.addView(name);
        line = text(26);
        LayoutParams below = new LayoutParams(-1, -2);
        below.topMargin = px(4);
        words.addView(line, below);
        bar = new ProgressLine(context);
        LayoutParams run = new LayoutParams(px(520), px(6));
        run.topMargin = px(10);
        words.addView(bar, run);
        bar.setVisibility(GONE);
        pill = new StatePill(context);
        pill.wide(px(PILL_PX));
        addView(pill, new LayoutParams(-2, px(StatePill.HEIGHT_PX)));
        end = new FrameLayout(context);
        addView(end, new LayoutParams(px(AFTER_PILL_PX - SIDE_PX), -1));
        setOnFocusChangeListener((v, focused) -> paint());
    }

    /** A line above, between it and the row before. */
    public void line(boolean shown)
    {
        above = shown;
        invalidate();
    }

    @Override
    protected void dispatchDraw(android.graphics.Canvas canvas)
    {
        if (above && !hasFocus())
        {
            divider.setColor(0x1FFFFFFF);
            canvas.drawRect(px(SIDE_PX), 0, getWidth() - px(SIDE_PX), Math.max(1, px(1)), divider);
        }
        super.dispatchDraw(canvas);
    }

    public void show(SeerrTitle title, TitleState state, String about, Runnable open)
    {
        setTag("title.row:" + title.key());
        name.setText(title.name);
        line.setText(about);
        pill.show(StatePill.icon(state.kind), state.words().replace(" · ", " "));
        bar.setVisibility(state.kind == TitleState.Kind.DOWNLOADING ? VISIBLE : GONE);
        bar.percent = state.percent;
        setContentDescription(title.name + ", " + about + ", " + pill.getText());
        String art = title.artwork(300);
        ArtworkRequest.cancel(picture);
        picture.setImageDrawable(null);
        if (!art.isEmpty())
        {
            Uri uri = Uri.parse(art);
            ArtworkRequest.load(picture, uri, title.id, "requests.row", "backdrop",
                                Picasso.get().load(uri).resize(px(128), px(72)).centerCrop().noFade());
        }
        setOnClickListener(v -> open.run());
        paint();
    }

    /** Right from the row, while the remote is on it. */
    public void button(String words, String icon, Runnable pressed)
    {
        button = text(28);
        button.setText(words);
        button.setTag("title.row.button");
        button.setGravity(Gravity.CENTER);
        button.setFocusable(true);
        button.setFocusableInTouchMode(true);
        button.setPadding(px(22), 0, px(22), 0);
        PreviewIcon.apply(button, icon, 14);
        button.setContentDescription(words + ", " + name.getText());
        button.setOnClickListener(v -> pressed.run());
        button.setOnFocusChangeListener((v, focused) -> paint());
        end.addView(button, new FrameLayout.LayoutParams(-2, px(66), Gravity.END | Gravity.CENTER_VERTICAL));
        paint();
    }

    private void paint()
    {
        boolean inside = hasFocus();
        int ink = inside ? SupernovaStyle.FOCUS_TEXT : SupernovaStyle.TEXT;
        setBackground(inside ? filled(SupernovaStyle.FOCUS_FILL, 24) : null);
        name.setTextColor(ink);
        SupernovaStyle.secondLine(line, inside);
        pill.ink(inside ? ink : Color.WHITE);
        bar.ink = ink;
        bar.invalidate();
        if (button != null)
        {
            boolean pressed = button.isFocused();
            int words = pressed ? Color.WHITE : ink;
            // Not hidden by its visibility: that would take the remote off it on the way there.
            button.setAlpha(inside ? 1 : 0);
            button.setTextColor(words);
            SupernovaStyle.inkIcons(button, words);
            button.setBackground(filled(pressed ? SupernovaStyle.FOCUS_TEXT : 0x1F000000, 20));
        }
    }

    private GradientDrawable filled(int colour, int corner)
    {
        GradientDrawable box = new GradientDrawable();
        box.setColor(colour);
        box.setCornerRadius(px(corner));
        return box;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event)
    {
        boolean right = event.getKeyCode() == KeyEvent.KEYCODE_DPAD_RIGHT;
        if (!right && event.getKeyCode() != KeyEvent.KEYCODE_DPAD_LEFT)
        {
            return super.dispatchKeyEvent(event);
        }
        if (event.getAction() == KeyEvent.ACTION_DOWN)
        {
            if (right && button != null)
            {
                button.requestFocus();
            }
            else if (!right)
            {
                requestFocus();
            }
        }
        return true;
    }

    /** Up and Down go from the row itself, wherever in it the remote is. */
    @Override
    public View focusSearch(View focused, int direction)
    {
        return super.focusSearch(direction == FOCUS_UP || direction == FOCUS_DOWN ? this : focused, direction);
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

    private int px(int px1080)
    {
        return ProgressBadge.px(getContext(), px1080);
    }

    /** How much of it has come. */
    private static final class ProgressLine extends View
    {
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private int ink = Color.WHITE;
        private int percent;

        ProgressLine(Context context)
        {
            super(context);
        }

        @Override
        protected void onDraw(android.graphics.Canvas canvas)
        {
            float corner = getHeight() / 2f;
            paint.setColor(ink);
            paint.setAlpha(50);
            canvas.drawRoundRect(0, 0, getWidth(), getHeight(), corner, corner, paint);
            paint.setAlpha(255);
            canvas.drawRoundRect(0, 0, getWidth() * percent / 100f, getHeight(), corner, corner, paint);
        }
    }
}
