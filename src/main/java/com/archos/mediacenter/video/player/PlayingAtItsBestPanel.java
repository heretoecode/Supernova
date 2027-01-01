package com.archos.mediacenter.video.player;

import android.content.Context;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.FloatingPanel;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.SupernovaStyle;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** The panel of {@link PlayingAtItsBest}: the verdict first, then the figures; it looks again every two seconds. */
final class PlayingAtItsBestPanel
{
    static final String TAG = "best";
    /** The soft red of something worth a look (RULES §6). */
    private static final int WRONG = 0xFFFF9A8A;
    private static final long LOOK_AGAIN_MS = 2000;

    private final Context context;
    private final Supplier<PlayingAtItsBest.Now> film;
    private final Runnable fix;
    private final Runnable closed;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private FloatingPanel panel;
    private String shown = "";
    private final List<TextView> values = new ArrayList<>();

    private PlayingAtItsBestPanel(Context context, Supplier<PlayingAtItsBest.Now> film, Runnable fix, Runnable closed)
    {
        this.context = context;
        this.film = film;
        this.fix = fix;
        this.closed = closed;
    }

    static PlayingAtItsBestPanel show(Context context, Supplier<PlayingAtItsBest.Now> film, Runnable fix,
                                      Runnable closed)
    {
        PlayingAtItsBestPanel made = new PlayingAtItsBestPanel(context, film, fix, closed);
        made.panel = new FloatingPanel(context, "Playing at its best?");
        made.panel.fixedWidth(390);
        View first = made.draw();
        made.panel.onClosed(() -> {
            made.handler.removeCallbacksAndMessages(null);
            closed.run();
        });
        made.panel.show(first);
        made.handler.postDelayed(made::lookAgain, LOOK_AGAIN_MS);
        return made;
    }

    private void lookAgain()
    {
        if (!panel.isShowing())
        {
            return;
        }
        View first = draw();
        if (first != null)
        {
            panel.refit();
            first.requestFocus();
        }
        handler.postDelayed(this::lookAgain, LOOK_AGAIN_MS);
    }

    /**
     * New figures go into their lines; only another verdict or other lines draw it afresh, and then what the remote
     * should be on is returned. Null otherwise.
     */
    private View draw()
    {
        PlayingAtItsBest.Now now = film.get();
        PlayingAtItsBest best = PlayingAtItsBest.of(now);
        StringBuilder reads = new StringBuilder(best.verdict()).append(best.words(now)).append(best.button);
        for (PlayingAtItsBest.Line line : best.lines)
        {
            reads.append('\n').append(line.label).append(line.fault);
        }
        if (reads.toString().equals(shown))
        {
            for (int i = 0; i < values.size(); i++)
            {
                PlayingAtItsBest.Line line = best.lines.get(i);
                values.get(i).setText(line.value);
                ((View) values.get(i).getParent()).setContentDescription(line.label + ", " + line.value);
            }
            return null;
        }
        shown = reads.toString();
        panel.body.removeAllViews();
        values.clear();
        View verdict = verdict(best, best.words(now));
        View button = best.button == null ? null
            : panel.foot(TAG + ".fix", new String[] {best.button}, new String[] {"settings"}, which -> fixIt());
        String heading = "";
        for (PlayingAtItsBest.Line line : best.lines)
        {
            if (!line.heading.equals(heading))
            {
                heading = line.heading;
                panel.heading(heading);
            }
            TextView value = panel.fact(TAG + "." + line.tag, line.icon, line.label, null, line.value);
            value.setTypeface(SupernovaStyle.LABEL);
            value.setTextColor(line.fault ? WRONG : Color.WHITE);
            values.add(value);
        }
        return button != null ? button : verdict;
    }

    private void fixIt()
    {
        fix.run();
        // The TV needs a moment, and is black while it changes: looked at again once it can be read.
        handler.removeCallbacksAndMessages(null);
        handler.postDelayed(this::lookAgain, LOOK_AGAIN_MS);
    }

    /** It takes the remote only when there is no button, so that Back has something to leave; nothing shows it. */
    private View verdict(PlayingAtItsBest best, String words)
    {
        LinearLayout row = new LinearLayout(context);
        row.setTag(TAG + ".verdict");
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(panel.dp(10), panel.dp(8), panel.dp(10), panel.dp(3));
        ImageView mark = new ImageView(context);
        mark.setTag(TAG + ".mark");
        mark.setImageDrawable(PreviewIcon.of(best.allGood() ? "ringed-tick" : "warning"));
        mark.setColorFilter(best.allGood() ? Color.WHITE : WRONG);
        row.addView(mark, new LinearLayout.LayoutParams(panel.dp(20), panel.dp(20)));
        LinearLayout both = new LinearLayout(context);
        both.setOrientation(LinearLayout.VERTICAL);
        TextView name = new TextView(context);
        name.setTag(TAG + ".says");
        name.setText(best.verdict());
        name.setTextSize(16);
        name.setTextColor(Color.WHITE);
        name.setTypeface(SupernovaStyle.LABEL);
        name.setIncludeFontPadding(false);
        both.addView(name);
        TextView why = new TextView(context);
        why.setTag(TAG + ".why");
        why.setText(words);
        why.setTextSize(11);
        why.setTextColor(SupernovaStyle.TEXT_SECONDARY);
        LinearLayout.LayoutParams under = new LinearLayout.LayoutParams(-1, -2);
        under.topMargin = panel.dp(3);
        both.addView(why, under);
        LinearLayout.LayoutParams beside = new LinearLayout.LayoutParams(0, -2, 1);
        beside.leftMargin = panel.dp(9);
        row.addView(both, beside);
        row.setContentDescription(best.verdict() + ". " + words);
        row.setFocusable(best.button == null);
        row.setFocusableInTouchMode(best.button == null);
        panel.body.addView(row, new LinearLayout.LayoutParams(-1, -2));
        return row;
    }

    FloatingPanel panel()
    {
        return panel;
    }
}
