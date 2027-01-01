package com.archos.mediacenter.video.player;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.leanback.HideSpoilers;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.ProgressBadge;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.squareup.picasso.NetworkPolicy;
import com.squareup.picasso.Picasso;

/** #367, F5 (`finer-settings-v1/tv/09`): the next episode, offered as the credits roll. */
final class UpNextCard extends LinearLayout
{
    static final int WIDTH_PX = 800;
    static final int RIGHT_PX = 52;
    static final int TOP_PX = 620;
    private static final int STILL_WIDTH_PX = 320;
    private static final int STILL_HEIGHT_PX = 180;
    private static final long MINUTE_MS = 60_000;

    private final TextView heading;
    private final TextView now;
    private final TextView later;

    UpNextCard(Context context, Episode next, Runnable playNow, Runnable keepWatching)
    {
        super(context);
        setTag("playback.up_next");
        setPadding(px(22), px(22), px(22), px(22));
        setBackground(SupernovaStyle.glass(context));
        addView(still(next), new LayoutParams(px(STILL_WIDTH_PX), px(STILL_HEIGHT_PX)));
        LinearLayout words = new LinearLayout(context);
        words.setOrientation(VERTICAL);
        heading = text("Up Next", 22, SupernovaStyle.TEXT_SECONDARY);
        heading.setTag("playback.up_next.heading");
        words.addView(heading);
        String name = next.getEpisodeName();
        String number = "S" + next.getSeasonNumber() + " E" + next.getEpisodeNumber();
        TextView title = text(TextUtils.isEmpty(name) ? number : number + " · " + name, 30, Color.WHITE);
        title.setTag("playback.up_next.title");
        title.setTypeface(SupernovaStyle.LABEL);
        words.addView(title, below(6));
        long minutes = Math.round(next.getDurationMs() / (double) MINUTE_MS);
        TextView length = text(minutes > 0 ? minutes + " min" : "Unknown length", 22, SupernovaStyle.TEXT_SECONDARY);
        words.addView(length, below(6));
        LinearLayout buttons = new LinearLayout(context);
        now = button("Play now", "play", playNow);
        later = button("Keep watching", null, keepWatching);
        buttons.addView(now, new LayoutParams(-2, px(62)));
        LayoutParams beside = new LayoutParams(-2, px(62));
        beside.leftMargin = px(14);
        buttons.addView(later, beside);
        words.addView(buttons, below(20));
        LayoutParams rest = new LayoutParams(0, -2, 1);
        rest.leftMargin = px(24);
        addView(words, rest);
    }

    private ImageView still(Episode next)
    {
        ImageView still = new ImageView(getContext());
        still.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable empty = new GradientDrawable();
        empty.setColor(0xFF23262D);
        empty.setCornerRadius(px(14));
        still.setBackground(empty);
        still.setClipToOutline(true);
        GradientDrawable edge = new GradientDrawable();
        edge.setCornerRadius(px(14));
        edge.setStroke(Math.max(1, px(1)), Color.WHITE);
        still.setForeground(edge);
        if (next.getPictureUri() != null)
        {
            HideSpoilers.guard(Picasso.get().load(next.getPictureUri())
                                   .resize(px(STILL_WIDTH_PX), px(STILL_HEIGHT_PX)).centerCrop(),
                               HideSpoilers.hides(getContext(), next))
                .networkPolicy(NetworkPolicy.OFFLINE)
                .noFade()
                .into(still);
        }
        return still;
    }

    /** "Up Next · in 30 s", "Up Next · in 3 min"; only "Up Next" when it waits to be asked ({@code leftMs} < 0). */
    static String heading(long leftMs)
    {
        if (leftMs < 0)
        {
            return "Up Next";
        }
        if (leftMs < MINUTE_MS)
        {
            return "Up Next · in " + Math.max(1, (leftMs + 999) / 1000) + " s";
        }
        return "Up Next · in " + (leftMs + MINUTE_MS - 1) / MINUTE_MS + " min";
    }

    void comesIn(long leftMs)
    {
        String words = heading(leftMs);
        if (!TextUtils.equals(words, heading.getText()))
        {
            heading.setText(words);
        }
    }

    void take()
    {
        now.requestFocus();
    }

    void beside(boolean right)
    {
        (right ? later : now).requestFocus();
    }

    private LayoutParams below(int px1080)
    {
        LayoutParams size = new LayoutParams(-1, -2);
        size.topMargin = px(px1080);
        return size;
    }

    private TextView button(String label, String icon, Runnable run)
    {
        TextView button = text(label, 26, Color.WHITE);
        button.setTypeface(SupernovaStyle.LABEL);
        button.setGravity(android.view.Gravity.CENTER);
        button.setFocusable(true);
        button.setFocusableInTouchMode(true);
        button.setTag("playback.up_next." + label);
        if (icon != null)
        {
            PreviewIcon.apply(button, icon, 13);
        }
        SupernovaStyle.applyArtworkButton(button);
        button.setPadding(px(22), 0, px(22), 0);
        button.setOnClickListener((View v) -> run.run());
        return button;
    }

    private TextView text(String words, int px1080, int colour)
    {
        TextView text = new TextView(getContext());
        text.setText(words);
        text.setTextSize(px1080 / 2f);
        text.setTextColor(colour);
        text.setSingleLine(true);
        text.setIncludeFontPadding(false);
        text.setEllipsize(TextUtils.TruncateAt.END);
        return text;
    }

    private int px(int px1080)
    {
        return ProgressBadge.px(getContext(), px1080);
    }
}
