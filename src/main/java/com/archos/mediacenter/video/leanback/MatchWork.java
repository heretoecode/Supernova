package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

/**
 * A match being saved, on its own row on the Fix match page (#305, owner, 25 Dec 2026; FILES.md): the button reads
 * "Refreshing 3 of 12…" over a thin progress line. The row is the focused white one, so both are black on it.
 */
final class MatchWork extends LinearLayout
{
    static final String TAG = "semantic:match.work";
    private static final int TRACK = 0x33000000;
    private static final int LINE_DP = 3;

    private final TextView words;
    private final ProgressBar line;
    private String verb = "";

    MatchWork(Context context)
    {
        super(context);
        setTag(TAG);
        setOrientation(VERTICAL);
        setPadding(0, dp(8), 0, 0);
        setVisibility(GONE);
        words = new TextView(context);
        words.setTextSize(14);
        words.setSingleLine(true);
        words.setTextColor(Color.WHITE);
        words.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        words.setPadding(dp(14), dp(6), dp(14), dp(6));
        words.setBackground(SupernovaStyle.rounded(context, SupernovaStyle.FOCUS_TEXT, 8));
        addView(words, new LayoutParams(-2, -2));
        line = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        line.setIndeterminate(false);
        line.setProgressDrawable(bar());
        LayoutParams size = new LayoutParams(-1, dp(LINE_DP));
        size.topMargin = dp(8);
        addView(line, size);
    }

    private int dp(int value)
    {
        return PreviewDialog.dp(getContext(), value);
    }

    private Drawable bar()
    {
        Drawable track = SupernovaStyle.rounded(getContext(), TRACK, LINE_DP);
        Drawable done = SupernovaStyle.rounded(getContext(), SupernovaStyle.FOCUS_TEXT, LINE_DP);
        LayerDrawable both = new LayerDrawable(
            new Drawable[] {track, new ClipDrawable(done, Gravity.START, ClipDrawable.HORIZONTAL)});
        both.setId(0, android.R.id.background);
        both.setId(1, android.R.id.progress);
        return both;
    }

    /** "Refreshing…" or "Matching…", before the first episode is done and for a film. */
    void start(String what)
    {
        verb = what;
        words.setText(what + "…");
        line.setProgress(0);
        setVisibility(VISIBLE);
    }

    void show(int done, int total)
    {
        words.setText(String.format(java.util.Locale.UK, "%s %,d of %,d…", verb, done, total));
        line.setMax(total);
        line.setProgress(done);
    }
}
