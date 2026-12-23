package com.archos.mediacenter.video.leanback.onboarding;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.archos.mediacenter.video.foundation.DoubleRingDrawable;
import com.archos.mediacenter.video.leanback.FadeBands;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.PreviewLanguageIcon;
import com.archos.mediacenter.video.leanback.StandardSwitchDrawable;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.leanback.TvButton;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Onboarding's words, rows and buttons ({@code onboarding-v5/render.js}, in dp: half its pixels at 1080p). One centred
 * column, 500 dp wide; rows of 64 dp with a line between two that aren't focused; buttons plain until focused.
 */
final class OnboardingViews
{
    /** A row's right-hand end. */
    static final int OPENS = 0;
    static final int TICK = 1;
    static final int SWITCH = 2;

    private static final int COLUMN = 500;
    private static final int ROW = 64;
    private static final int LINE = 0x1AFFFFFF;
    /** The rows never reach the buttons, which stay on the screen: four rows, then the list scrolls. */
    private static final int MOST_ROWS = 4;

    private final Context context;
    /** The top bar's height: the drawings measure from the top of the screen, the page starts under the bar. */
    private final int above;
    private FrameLayout stage;
    private LinearLayout column;
    private LinearLayout rows;
    private FadeBands.List list;
    private LinearLayout buttons;
    private LinearLayout numbered;
    private TextView said;
    private TextView intro;
    private TextView figure;
    private View bar;
    private final List<View> takesFocus = new ArrayList<>();

    OnboardingViews(Context context, int above)
    {
        this.context = context;
        this.above = above;
    }

    void begin()
    {
        stage = new FrameLayout(context);
        stage.setClipChildren(false);
        stage.setClipToPadding(false);
        column = null;
        rows = null;
        list = null;
        buttons = null;
        said = null;
        intro = null;
        figure = null;
        bar = null;
        numbered = null;
        takesFocus.clear();
    }

    View whole()
    {
        return stage;
    }

    View first()
    {
        return takesFocus.isEmpty() ? null : takesFocus.get(0);
    }

    // ---- words ----

    /** The two-ring mark: still on Welcome, turning while videos are being found. */
    void mark(float top, float size, boolean turning)
    {
        ImageView mark = new ImageView(context);
        DoubleRingDrawable ring = new DoubleRingDrawable();
        mark.setImageDrawable(ring);
        if (turning)
        {
            ring.start();
        }
        mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        FrameLayout.LayoutParams place = new FrameLayout.LayoutParams(dp(size), dp(size));
        place.gravity = Gravity.CENTER_HORIZONTAL;
        place.topMargin = fromScreenTop(top);
        stage.addView(mark, place);
    }

    void centred(String words, float top, float size, boolean heading)
    {
        TextView view = text(words, size, heading ? Color.WHITE : SupernovaStyle.TEXT_SECONDARY);
        view.setGravity(Gravity.CENTER);
        if (heading)
        {
            view.setTypeface(SupernovaStyle.LABEL);
        }
        FrameLayout.LayoutParams place = new FrameLayout.LayoutParams(-1, -2);
        place.topMargin = fromScreenTop(top);
        stage.addView(view, place);
    }

    /** "Step 2 of 3", the step's name and one or two lines on it. */
    void step(String label, String heading, CharSequence words)
    {
        TextView step = text(label, 12, SupernovaStyle.TEXT_SECONDARY);
        step.setTag("onboarding.step");
        at(step, 100);
        TextView name = text(heading, 24, Color.WHITE);
        name.setTypeface(SupernovaStyle.LABEL);
        name.setTag("onboarding.heading");
        at(name, 118);
        intro = text(words, 13.5f, SupernovaStyle.TEXT_SECONDARY);
        intro.setLineSpacing(dp(3), 1f);
        intro.setTag("onboarding.intro");
        at(intro, 153);
    }

    void stepsFrom(float top)
    {
        numbered = new LinearLayout(context);
        numbered.setOrientation(LinearLayout.VERTICAL);
        numbered.setTag("onboarding.how");
        at(numbered, top);
    }

    /** The next numbered line of how to do it: its number in a thin circle, then the words. */
    void oneStep(CharSequence words)
    {
        LinearLayout line = new LinearLayout(context);
        line.setGravity(Gravity.CENTER_VERTICAL);
        TextView number = text(String.valueOf(numbered.getChildCount() + 1), 12, Color.WHITE);
        number.setTypeface(SupernovaStyle.LABEL);
        number.setGravity(Gravity.CENTER);
        number.setIncludeFontPadding(false);
        GradientDrawable ring = box(Color.TRANSPARENT, 11.5f);
        ring.setStroke(Math.max(1, Math.round(1.5f * context.getResources().getDisplayMetrics().widthPixels / 1920f)),
                       0xBFFFFFFF);
        number.setBackground(ring);
        line.addView(number, new LinearLayout.LayoutParams(dp(23), dp(23)));
        TextView what = text(words, 15, Color.WHITE);
        what.setIncludeFontPadding(false);
        what.setPadding(dp(11), 0, 0, 0);
        line.addView(what);
        numbered.addView(line, new LinearLayout.LayoutParams(-1, dp(32)));
    }

    private void at(View view, float top)
    {
        FrameLayout.LayoutParams place = new FrameLayout.LayoutParams(dp(COLUMN), -2);
        place.gravity = Gravity.CENTER_HORIZONTAL;
        place.topMargin = fromScreenTop(top);
        stage.addView(view, place);
    }

    /** "Found in <b>Download › Supernova › Backups</b> on this device." */
    static CharSequence bold(String before, String bright, String after)
    {
        SpannableStringBuilder words = new SpannableStringBuilder(before + bright + after);
        words.setSpan(new ForegroundColorSpan(Color.WHITE), before.length(), before.length() + bright.length(),
                      Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        words.setSpan(new android.text.style.TypefaceSpan("sans-serif-medium"), before.length(),
                      before.length() + bright.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return words;
    }

    // ---- rows ----

    void rowsFrom(float top)
    {
        rowsFrom(top, MOST_ROWS);
    }

    void rowsFrom(float top, int most)
    {
        startColumn(top);
        list = new FadeBands.List(context)
        {
            @Override
            protected void onMeasure(int widthSpec, int heightSpec)
            {
                super.onMeasure(widthSpec, View.MeasureSpec.makeMeasureSpec(dp(ROW * most),
                                                                            View.MeasureSpec.AT_MOST));
            }
        };
        list.setTag("onboarding.rows");
        list.setFocusable(false);
        rows = new LinearLayout(context);
        rows.setOrientation(LinearLayout.VERTICAL);
        list.addView(rows, new ViewGroup.LayoutParams(-1, -2));
        column.addView(list, new LinearLayout.LayoutParams(-1, -2));
    }

    private void startColumn(float top)
    {
        column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setClipChildren(false);
        at(column, top);
    }

    /** One choice: what it is, a soft line on it, its value with a flag, and a chevron or a tick. */
    View row(String tag, String icon, String name, String line, View value, int end, Runnable press)
    {
        LinearLayout row = new LinearLayout(context);
        row.setTag(tag);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(15), 0, dp(15), 0);
        row.setFocusable(true);
        row.setFocusableInTouchMode(true);
        row.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        ImageView mark = new ImageView(context);
        mark.setImageDrawable(PreviewIcon.of(icon));
        row.addView(mark, new LinearLayout.LayoutParams(dp(17), dp(17)));
        LinearLayout words = new LinearLayout(context);
        words.setOrientation(LinearLayout.VERTICAL);
        TextView title = text(name, 18, Color.WHITE);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        TextView second = text(line, 13.5f, SupernovaStyle.TEXT_SECONDARY);
        second.setSingleLine(true);
        second.setEllipsize(TextUtils.TruncateAt.END);
        words.addView(title);
        words.addView(second);
        LinearLayout.LayoutParams wordsSize = new LinearLayout.LayoutParams(0, -2, 1);
        wordsSize.leftMargin = dp(14);
        wordsSize.rightMargin = dp(14);
        row.addView(words, wordsSize);
        if (value != null)
        {
            LinearLayout.LayoutParams valueSize = new LinearLayout.LayoutParams(-2, -2);
            valueSize.rightMargin = dp(14);
            row.addView(value, valueSize);
        }
        if (end == SWITCH)
        {
            ImageView toggle = new ImageView(context);
            toggle.setTag("onboarding.switch");
            row.addView(toggle, new LinearLayout.LayoutParams(dp(42), dp(23)));
        }
        else if (end == TICK)
        {
            ImageView tick = new ImageView(context);
            tick.setTag("onboarding.tick");
            tick.setImageDrawable(new PreviewIcon("check"));
            row.addView(tick, new LinearLayout.LayoutParams(dp(16), dp(16)));
        }
        else
        {
            ImageView opens = new ImageView(context);
            opens.setImageDrawable(new PreviewIcon("chevron"));
            row.addView(opens, new LinearLayout.LayoutParams(dp(15), dp(15)));
        }
        row.setContentDescription(name + ". " + line + (end == TICK ? ". Done" : ""));
        row.setOnClickListener(pressed -> press.run());
        row.setOnFocusChangeListener((focused, has) -> paint(row, has));
        paint(row, false);
        if (rows.getChildCount() > 0)
        {
            View between = new View(context);
            between.setBackgroundColor(LINE);
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, Math.max(1, dp(.5f)));
            size.leftMargin = dp(15);
            size.rightMargin = dp(15);
            size.topMargin = -size.height;
            rows.addView(between, size);
        }
        rows.addView(row, new LinearLayout.LayoutParams(-1, dp(ROW)));
        takesFocus.add(row);
        return row;
    }

    /** A row with a switch, changed at once by OK. */
    void toggle(String tag, String icon, String name, String line, boolean on, Consumer<Boolean> changed)
    {
        boolean[] now = {on};
        LinearLayout[] row = {null};
        row[0] = (LinearLayout) row(tag, icon, name, line, null, SWITCH, () -> {
            now[0] = !now[0];
            changed.accept(now[0]);
            switched(row[0], name, line, now[0]);
        });
        switched(row[0], name, line, on);
    }

    private void switched(LinearLayout row, String name, String line, boolean on)
    {
        ImageView mark = row.findViewWithTag("onboarding.switch");
        mark.setSelected(on);
        row.setContentDescription(name + ". " + line + (on ? ". On" : ". Off"));
        paint(row, row.isFocused());
    }

    /** A value on a row's right: the flag, then its name. */
    View value(String flag, String name)
    {
        LinearLayout value = new LinearLayout(context);
        value.setGravity(Gravity.CENTER_VERTICAL);
        ImageView picture = new ImageView(context);
        picture.setTag("onboarding.flag");
        picture.setImageDrawable(new PreviewLanguageIcon(context, flag));
        value.addView(picture, new LinearLayout.LayoutParams(dp(22), dp(22)));
        TextView words = text(name, 15, Color.WHITE);
        words.setTypeface(SupernovaStyle.LABEL);
        words.setSingleLine(true);
        words.setPadding(dp(7), 0, 0, 0);
        value.addView(words);
        return value;
    }

    /** White box with black words and icons while the remote is here; the lines beside it step back. */
    private void paint(LinearLayout row, boolean focused)
    {
        row.setBackground(focused ? box(SupernovaStyle.FOCUS_FILL, 10) : null);
        ink(row, focused, focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE);
        int at = rows.indexOfChild(row);
        for (int beside : new int[] {at - 1, at + 1})
        {
            if (at >= 0 && beside >= 0 && beside < rows.getChildCount())
            {
                rows.getChildAt(beside).setVisibility(focused ? View.INVISIBLE : View.VISIBLE);
            }
        }
    }

    private static void ink(ViewGroup group, boolean focused, int ink)
    {
        for (int i = 0; i < group.getChildCount(); i++)
        {
            View child = group.getChildAt(i);
            if (child instanceof ViewGroup)
            {
                ink((ViewGroup) child, focused, ink);
            }
            else if (child instanceof TextView)
            {
                boolean soft = i > 0 && group.getChildAt(0) instanceof TextView;
                ((TextView) child).setTextColor(!soft ? ink : focused ? SupernovaStyle.TEXT_SECONDARY_ON_FOCUS
                                                                      : SupernovaStyle.TEXT_SECONDARY);
            }
            else if ("onboarding.switch".equals(child.getTag()))
            {
                ((ImageView) child).setImageDrawable(
                    StandardSwitchDrawable.snapshot(child.getContext(), child.isSelected(), focused));
            }
            else if (child instanceof ImageView && !"onboarding.flag".equals(child.getTag()))
            {
                ((ImageView) child).setColorFilter(ink);
            }
        }
    }

    // ---- 07: what a backup holds ----

    void factsFrom(float top)
    {
        startColumn(top);
        rows = new LinearLayout(context);
        rows.setOrientation(LinearLayout.VERTICAL);
        column.addView(rows, new LinearLayout.LayoutParams(-1, -2));
    }

    /** Plain facts have no lines between them (RULES: lines only between rows you can select). */
    void fact(String name, String value)
    {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(15), 0, dp(15), 0);
        row.addView(text(name, 14, SupernovaStyle.TEXT_SECONDARY), new LinearLayout.LayoutParams(0, -2, 1));
        TextView amount = text(value, 14, Color.WHITE);
        amount.setTypeface(SupernovaStyle.LABEL);
        row.addView(amount);
        rows.addView(row, new LinearLayout.LayoutParams(-1, dp(32)));
    }

    // ---- under the rows ----

    /** A soft line with the info icon, under the rows. */
    void note(String words, float gap)
    {
        LinearLayout note = new LinearLayout(context);
        ImageView icon = new ImageView(context);
        icon.setImageDrawable(new PreviewIcon("info"));
        icon.setColorFilter(SupernovaStyle.TEXT_SECONDARY);
        LinearLayout.LayoutParams iconSize = new LinearLayout.LayoutParams(dp(14), dp(14));
        iconSize.topMargin = dp(2);
        note.addView(icon, iconSize);
        TextView line = text(words, 12.5f, SupernovaStyle.TEXT_SECONDARY);
        line.setLineSpacing(dp(3), 1f);
        line.setPadding(dp(9), 0, 0, 0);
        note.addView(line);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, -2);
        size.topMargin = dp(gap);
        column.addView(note, size);
    }

    /** A soft line under the buttons. */
    void soft(String words, float gap)
    {
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, -2);
        size.topMargin = dp(gap);
        column.addView(text(words, 13, SupernovaStyle.TEXT_SECONDARY), size);
    }

    void below(String words, float gap)
    {
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, -2);
        size.topMargin = dp(gap);
        column.addView(text(words, 12.5f, SupernovaStyle.TEXT_SECONDARY), size);
    }

    /** What went wrong, or what the person should know, in words under the buttons; empty takes it away. */
    void say(String words)
    {
        if (said == null)
        {
            if (column == null || words.isEmpty())
            {
                return;
            }
            said = text("", 12.5f, Color.WHITE);
            said.setTag("onboarding.said");
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, -2);
            size.topMargin = dp(14);
            column.addView(said, size);
        }
        said.setText(words);
        said.setVisibility(words.isEmpty() ? View.GONE : View.VISIBLE);
    }

    // ---- buttons ----

    void buttonsFrom(float top)
    {
        startColumn(top);
        buttonsBelowRows(0);
    }

    void buttonsBelowRows(float gap)
    {
        buttons = new LinearLayout(context);
        buttons.setClipChildren(false);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-2, -2);
        size.topMargin = dp(gap);
        column.addView(buttons, size);
    }

    void button(String tag, String icon, String words, Runnable press)
    {
        TextView button = TvButton.create(context, words, press, false);
        SupernovaStyle.smallBox(button);
        button.setTextSize(13.5f);
        PreviewIcon.apply(button, icon, 14);
        button.setCompoundDrawablePadding(dp(6));
        SupernovaStyle.tintIcons(button);
        button.setTag(tag);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-2, -2);
        size.leftMargin = buttons.getChildCount() == 0 ? 0 : dp(8);
        buttons.addView(button, size);
        takesFocus.add(button);
    }

    // ---- 08: the bar ----

    void bar(float top)
    {
        startColumn(top);
        FrameLayout track = new FrameLayout(context);
        track.setBackground(box(0x2EFFFFFF, 2));
        bar = new View(context);
        bar.setBackground(box(Color.WHITE, 2));
        track.addView(bar, new FrameLayout.LayoutParams(0, -1));
        column.addView(track, new LinearLayout.LayoutParams(-1, dp(4)));
        figure = text("", 13, SupernovaStyle.TEXT_SECONDARY);
        figure.setFontFeatureSettings("tnum");
        figure.setPadding(0, dp(8), 0, 0);
        figure.setTag("onboarding.percent");
        column.addView(figure);
    }

    void progress(int percent, String words)
    {
        if (bar == null)
        {
            return;
        }
        ViewGroup.LayoutParams size = bar.getLayoutParams();
        size.width = dp(COLUMN) * Math.max(0, Math.min(100, percent)) / 100;
        bar.setLayoutParams(size);
        String share = percent + "%";
        figure.setText(share);
        intro.setText(words);
    }

    // ---- small things ----

    private TextView text(CharSequence words, float size, int colour)
    {
        TextView view = new TextView(context);
        view.setText(words);
        view.setTextSize(size);
        view.setTextColor(colour);
        view.setTypeface(Typeface.SANS_SERIF);
        return view;
    }

    private GradientDrawable box(int colour, float radius)
    {
        GradientDrawable box = new GradientDrawable();
        box.setColor(colour);
        box.setCornerRadius(dp(radius));
        return box;
    }

    private int fromScreenTop(float top)
    {
        return Math.max(0, dp(top) - above);
    }

    private int dp(float value)
    {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
