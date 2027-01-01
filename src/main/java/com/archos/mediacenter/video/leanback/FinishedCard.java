package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * What is asked when a film has ended (ARR_SPACE_NIGHT.md, `ideas-v1/tv/02`): How was it? (#368) and Done with it?
 * (#365), each only where there is something to ask. It sees to its own keys, so whatever is behind it keeps still.
 */
public final class FinishedCard extends LinearLayout
{
    public static final int WIDTH_PX = 868;
    private static final int RATINGS = 10;
    private static final int USUAL = 8;
    private static final String[] WORDS = {
        "Dreadful", "Terrible", "Bad", "Poor", "So-so", "Fair", "Good", "Great", "Superb", "Perfect",
    };
    /** An OK meant for the film, pressed as the card came, answers nothing. */
    private static final long SETTLES_MS = 700;

    /** What the answers do. */
    public interface Answers
    {
        void rated(int rating);

        void remove();

        void keep();

        void askInAWeek();

        /** Nothing is left to ask, or Back was pressed. */
        void done();
    }

    private final Answers answers;
    private final List<TextView> dots = new ArrayList<>();
    private final List<TextView> choices = new ArrayList<>();
    private final long came = SystemClock.uptimeMillis();
    private TextView words;
    private int rating = USUAL;
    private boolean sent;

    /**
     * @param heading "You've finished"
     * @param rates whether How was it? is asked
     * @param space "It takes 31 GB on Seedbox."; null where Done with it? isn't asked
     */
    public FinishedCard(Context context, String heading, String title, boolean rates, String space, Answers answers)
    {
        super(context);
        this.answers = answers;
        setOrientation(VERTICAL);
        setTag("finished.card");
        setPadding(px(28), px(24), px(28), px(24));
        setBackground(SupernovaStyle.glass(context));
        addView(text(heading, 24, SupernovaStyle.TEXT_SECONDARY));
        TextView name = text(title, 44, Color.WHITE);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setTag("finished.title");
        addView(name, below(6));
        if (rates)
        {
            rating();
        }
        if (space != null)
        {
            space(space, rates);
        }
    }

    public int widthPx()
    {
        return px(WIDTH_PX);
    }

    private void rating()
    {
        addView(heading("star", "How was it?", "sent to Trakt"), below(32));
        LinearLayout line = new LinearLayout(getContext());
        for (int i = 1; i <= RATINGS; i++)
        {
            TextView dot = text(String.valueOf(i), 26, Color.WHITE);
            dot.setGravity(Gravity.CENTER);
            dot.setFocusable(true);
            dot.setFocusableInTouchMode(true);
            dot.setTag("finished.rate." + i);
            dot.setContentDescription(i + ", " + WORDS[i - 1]);
            int mine = i;
            dot.setOnClickListener(v -> rate(mine));
            dot.setOnFocusChangeListener((v, focused) -> {
                rating = focused ? mine : rating;
                paint();
            });
            LayoutParams size = new LayoutParams(px(58), px(58));
            size.leftMargin = i == 1 ? 0 : px(8);
            line.addView(dot, size);
            dots.add(dot);
        }
        addView(line, below(18));
        words = text("", 23, SupernovaStyle.TEXT_SECONDARY);
        words.setTag("finished.rate.words");
        addView(words, below(12));
        paint();
    }

    private void space(String space, boolean under)
    {
        LinearLayout part = new LinearLayout(getContext());
        part.setOrientation(VERTICAL);
        if (under)
        {
            View line = new View(getContext());
            line.setBackgroundColor(0x40FFFFFF);
            part.addView(line, new LayoutParams(-1, Math.max(1, px(1))));
        }
        part.addView(heading("hard drive", "Done with it?", null), below(under ? 24 : 0));
        TextView about = text(space, 23, SupernovaStyle.TEXT_SECONDARY);
        about.setSingleLine(false);
        about.setTag("finished.space");
        part.addView(about, below(8));
        LinearLayout buttons = new LinearLayout(getContext());
        choice(buttons, "Remove it", "delete", answers::remove);
        choice(buttons, "Keep it", "check", answers::keep);
        choice(buttons, "Ask in a week", "clock", answers::askInAWeek);
        part.addView(buttons, below(18));
        addView(part, below(under ? 24 : 32));
    }

    private void choice(LinearLayout line, String label, String icon, Runnable run)
    {
        TextView button = text(label, 27, Color.WHITE);
        button.setTypeface(SupernovaStyle.LABEL);
        button.setGravity(Gravity.CENTER);
        button.setFocusable(true);
        button.setFocusableInTouchMode(true);
        button.setTag("finished." + label);
        PreviewIcon.apply(button, icon, 14);
        SupernovaStyle.applyArtworkButton(button);
        button.setPadding(px(22), 0, px(22), 0);
        button.setOnClickListener(v -> {
            run.run();
            answers.done();
        });
        LayoutParams size = new LayoutParams(-2, px(66));
        size.leftMargin = choices.isEmpty() ? 0 : px(16);
        line.addView(button, size);
        choices.add(button);
    }

    private void rate(int given)
    {
        answers.rated(given);
        if (choices.isEmpty())
        {
            answers.done();
            return;
        }
        // Answered: what is left is the other question
        sent = true;
        dots.forEach(dot -> dot.setFocusable(false));
        keep().requestFocus();
        paint();
    }

    /** Nothing goes for an OK too many. */
    private TextView keep()
    {
        return choices.get(1);
    }

    /** The remote comes to it. */
    public void take()
    {
        (dots.isEmpty() || !dots.get(0).isFocusable() ? keep() : dots.get(rating - 1)).requestFocus();
    }

    private void paint()
    {
        boolean here = dots.stream().anyMatch(View::isFocused);
        for (int i = 0; i < dots.size(); i++)
        {
            boolean full = i < rating;
            GradientDrawable round = new GradientDrawable();
            round.setShape(GradientDrawable.OVAL);
            round.setColor(!full ? Color.TRANSPARENT : here && i == rating - 1 ? SupernovaStyle.FOCUS_FILL : 0xFFDCDCDC);
            if (!full)
            {
                round.setStroke(Math.max(1, px(1)), 0xB3FFFFFF);
            }
            dots.get(i).setBackground(round);
            dots.get(i).setTextColor(full ? SupernovaStyle.FOCUS_TEXT : Color.WHITE);
        }
        String given = rating + " · " + WORDS[rating - 1];
        words.setText(sent ? "Sent to Trakt: " + given
                           : given + ". Left and Right to change, OK to send. Back skips it.");
    }

    /** All the keys are the card's while it has the remote. */
    public boolean handleKey(KeyEvent event)
    {
        int key = event.getKeyCode();
        boolean ok = key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER;
        boolean back = key == KeyEvent.KEYCODE_BACK;
        boolean arrow = key >= KeyEvent.KEYCODE_DPAD_UP && key <= KeyEvent.KEYCODE_DPAD_RIGHT;
        if (!ok && !back && !arrow)
        {
            return false;
        }
        if (event.getAction() != KeyEvent.ACTION_DOWN)
        {
            return true;
        }
        if (back)
        {
            answers.done();
        }
        else if (ok)
        {
            View focus = findFocus();
            if (focus != null && event.getRepeatCount() == 0 && SystemClock.uptimeMillis() - came > SETTLES_MS)
            {
                focus.performClick();
            }
        }
        else
        {
            move(key);
        }
        return true;
    }

    private void move(int key)
    {
        boolean rates = dots.contains(findFocus());
        if (key == KeyEvent.KEYCODE_DPAD_DOWN && rates && !choices.isEmpty())
        {
            keep().requestFocus();
        }
        else if (key == KeyEvent.KEYCODE_DPAD_UP && !rates && !dots.isEmpty() && dots.get(0).isFocusable())
        {
            dots.get(rating - 1).requestFocus();
        }
        else if (key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT)
        {
            List<TextView> line = rates ? dots : choices;
            int to = line.indexOf(findFocus()) + (key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1);
            if (to >= 0 && to < line.size())
            {
                line.get(to).requestFocus();
            }
        }
    }

    private LinearLayout heading(String icon, String title, String quieter)
    {
        LinearLayout line = new LinearLayout(getContext());
        line.setGravity(Gravity.CENTER_VERTICAL);
        TextView name = text(title, 29, Color.WHITE);
        name.setTypeface(SupernovaStyle.LABEL);
        PreviewIcon.apply(name, icon, 15);
        name.setCompoundDrawablePadding(px(12));
        line.addView(name);
        if (quieter != null)
        {
            TextView beside = text("· " + quieter, 24, SupernovaStyle.TEXT_SECONDARY);
            LayoutParams after = new LayoutParams(-2, -2);
            after.leftMargin = px(12);
            line.addView(beside, after);
        }
        return line;
    }

    private LayoutParams below(int px)
    {
        LayoutParams size = new LayoutParams(-1, -2);
        size.topMargin = px(px);
        return size;
    }

    private TextView text(String words, int px, int colour)
    {
        TextView text = new TextView(getContext());
        text.setText(words);
        text.setTextSize(px / 2f);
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
