package com.archos.mediacenter.video.leanback;

import android.app.Dialog;
import com.archos.mediacenter.video.R;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * One side panel for pages that change live behind it (RULES §10, §11; Customise page, Customise Home): it floats on
 * the right with rounded corners and a gap from the edges, sized to its content, charcoal at 95% with the faint edge
 * over a page, no title (the button named it), no Save: changes apply as they are made and Back closes.
 *
 * <p>Rows (RULES §7, §8): one setting a row on its centre line. Up to five choices are chips on the row (Left / Right
 * moves the choice, live; the chosen chip light grey at rest, black with white text on the focused row). A row that
 * opens a list shows its value and ›. The focused row is the white box with black text and icon.
 */
public final class FloatingPanel
{
    /** Panel width as a share of the screen (mock-up `library-pages/32`). */
    static final float WIDTH_SHARE = 0.45f;
    static final int ROW_DP = 31;
    static final int CHIP_REST = 0x38FFFFFF;
    /** The room between the rows and the panel's edge: 26 px at 1080p. */
    static final int EDGE_DP = 13;
    /** R250: ‹ › on a stepped value at rest, soft; in the row's ink while it is focused. */
    static final int ARROW_REST = 0x73FFFFFF;
    /** R247, R262: the room kept between a panel and the button that opened it (24 px at 1080p). */
    static final int BUTTON_GAP_DP = 12;
    /** R247: narrower than this, the panel opens under its button instead of beside it. */
    static final int BESIDE_MIN_DP = 320;

    private final Context context;
    final Dialog dialog;
    public final LinearLayout body;
    private final ScrollView scroll;
    private Runnable closed = () -> {
    };

    public FloatingPanel(Context context, String name)
    {
        this.context = context;
        dialog = PreviewDialog.create(context, "panel");
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        body = new LinearLayout(context);
        body.setOrientation(LinearLayout.VERTICAL);
        // R255: the same 26 px under the last row as at the rows' sides.
        body.setPadding(dp(EDGE_DP), dp(6), dp(EDGE_DP), dp(EDGE_DP));
        body.setClipChildren(false);
        body.setClipToPadding(false);
        body.setContentDescription(name);
        body.setTag("floating.panel");
        scroll = new FadeBands.List(context); // P53: the fade band where a panel scrolls
        scroll.setBackground(SupernovaStyle.glass(context));
        scroll.setClipToPadding(false);
        scroll.addView(body);
        dialog.setContentView(scroll);
        dialog.setOnDismissListener(d -> closed.run());
        // The move gesture (RULES §16): while a row is picked up, Up / Down move it and OK or Back puts it down;
        // the dialog sees the keys before the rows, so the row's own keys wait meanwhile.
        dialog.setOnKeyListener((d, key, event) -> moving != null && carry(key, event));
    }

    /** The rows alone, scrolling, for a window that sets two columns of them side by side (Add a Trakt list). */
    ScrollView embedded()
    {
        ((android.view.ViewGroup) scroll.getParent()).removeView(scroll);
        scroll.setBackground(null);
        return scroll;
    }

    public void onClosed(Runnable action)
    {
        closed = action;
    }

    public int dp(float value)
    {
        return SupernovaStyle.dp(context, value);
    }

    /** A group heading centred on a thin line, in Title Case (RULES §10). */
    public void heading(String title)
    {
        View heading = SupernovaStyle.groupHeading(context, title, 12);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, dp(28));
        size.topMargin = body.getChildCount() == 0 ? 0 : dp(10);
        body.addView(heading, size);
    }

    /** The plain line that sets the foot action apart, no heading (RULES §10). */
    public void line()
    {
        View line = new View(context);
        line.setBackgroundColor(SupernovaStyle.HEADING_LINE);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1) / 2));
        size.topMargin = dp(10);
        size.bottomMargin = dp(4);
        body.addView(line, size);
    }

    /**
     * R223 (owner, 18 Dec): a language row shows the language's flag, as the player's track lists do (a globe only
     * when the language is unknown).
     */
    public static void flag(TextView value, String code)
    {
        View row = (View) value.getParent();
        View mark = row == null ? null : row.findViewWithTag("icon");
        if (mark instanceof ImageView)
            ((ImageView) mark).setImageDrawable(new PreviewLanguageIcon(value.getContext(),
                                                                        PreviewLanguageIcon.providerCode(code)));
    }

    private LinearLayout row(String tag, String icon, String label)
    {
        return row(tag, icon, label, null);
    }

    /** A row with an optional soft second line under its name (e.g. "Unfinished movies and next episodes"). */
    private LinearLayout row(String tag, String icon, String label, String second)
    {
        LinearLayout row = new LinearLayout(context);
        row.setTag(tag);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(10), 0, dp(10), 0);
        row.setFocusable(true);
        row.setFocusableInTouchMode(true);
        row.setClickable(true);
        row.setDescendantFocusability(LinearLayout.FOCUS_BLOCK_DESCENDANTS);
        ImageView mark = new ImageView(context);
        mark.setImageDrawable(PreviewIcon.of(icon));
        mark.setTag("icon");
        row.addView(mark, new LinearLayout.LayoutParams(dp(16), dp(16)));
        TextView name = new TextView(context);
        name.setText(label);
        name.setTag("label");
        name.setTextSize(14);
        name.setTextColor(Color.WHITE);
        name.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setIncludeFontPadding(false);
        LinearLayout words = new LinearLayout(context);
        words.setOrientation(LinearLayout.VERTICAL);
        words.addView(name, new LinearLayout.LayoutParams(-2, -2));
        if (second != null && !second.isEmpty())
        {
            TextView soft = new TextView(context);
            soft.setText(second);
            soft.setTag("second");
            soft.setTextSize(11);
            soft.setSingleLine(true);
            soft.setEllipsize(TextUtils.TruncateAt.END);
            soft.setIncludeFontPadding(false);
            LinearLayout.LayoutParams softSize = new LinearLayout.LayoutParams(-2, -2);
            softSize.topMargin = dp(3);
            words.addView(soft, softSize);
        }
        LinearLayout.LayoutParams wordsSize = new LinearLayout.LayoutParams(0, -2, 1);
        wordsSize.leftMargin = dp(10);
        row.addView(words, wordsSize);
        row.setContentDescription(second == null ? label : label + ", " + second);
        body.addView(row, new LinearLayout.LayoutParams(-1, dp(second == null ? ROW_DP : ROW_DP + 10)));
        return row;
    }

    /** Focus look for a row and its children: the white box with black ink, or plain (RULES §3). */
    private void paint(LinearLayout row, boolean focused, int chosen)
    {
        GradientDrawable box = new GradientDrawable();
        box.setCornerRadius(dp(8));
        box.setColor(focused ? SupernovaStyle.FOCUS_FILL : Color.TRANSPARENT);
        row.setBackground(box);
        int ink = focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE;
        for (int i = 0; i < row.getChildCount(); i++)
        {
            View child = row.getChildAt(i);
            if (child instanceof ImageView && ((ImageView) child).getDrawable() != null
                && !PreviewDialog.keepsColour(child))
            {
                ((ImageView) child).getDrawable().setColorFilter(
                    new android.graphics.PorterDuffColorFilter(ink, android.graphics.PorterDuff.Mode.SRC_IN));
            }
            if (child instanceof TextView)
            {
                Object tag = child.getTag();
                boolean value = "value".equals(tag) || "chevron".equals(tag);
                ((TextView) child).setTextColor(value && !focused ? SupernovaStyle.TEXT_SECONDARY : ink);
            }
            if (child instanceof LinearLayout && "buttons".equals(child.getTag()))
            {
                paintButtons((LinearLayout) child, focused, ink);
                continue;
            }
            if (child instanceof LinearLayout && !"chips".equals(child.getTag()))
            {
                LinearLayout words = (LinearLayout) child;
                for (int n = 0; n < words.getChildCount(); n++)
                {
                    TextView text = (TextView) words.getChildAt(n);
                    boolean soft = "second".equals(text.getTag());
                    text.setTextColor(soft ? (focused ? SupernovaStyle.TEXT_SECONDARY_ON_FOCUS
                                                      : SupernovaStyle.TEXT_SECONDARY) : ink);
                }
            }
            if (child instanceof ImageView && ((ImageView) child).getDrawable() instanceof SwitchMark)
            {
                SwitchMark mark = (SwitchMark) ((ImageView) child).getDrawable();
                mark.focused = focused;
                mark.setColorFilter(null);
                mark.invalidateSelf();
            }
            if (child instanceof LinearLayout && "chips".equals(child.getTag()) && stepped((LinearLayout) child))
            {
                paintStepper((LinearLayout) child, focused, chosen, ink);
                continue;
            }
            if (child instanceof LinearLayout && "chips".equals(child.getTag()))
            {
                LinearLayout chips = (LinearLayout) child;
                for (int n = 0; n < chips.getChildCount(); n++)
                {
                    TextView chip = (TextView) chips.getChildAt(n);
                    boolean on = n == chosen;
                    GradientDrawable fill = new GradientDrawable();
                    fill.setCornerRadius(dp(7));
                    fill.setColor(on ? (focused ? SupernovaStyle.FOCUS_TEXT : CHIP_REST) : Color.TRANSPARENT);
                    chip.setBackground(fill);
                    chip.setTextColor(on && focused ? Color.WHITE : ink);
                }
            }
        }
    }

    /** RULES §8 (owner, 21 Nov): more than two choices are one value stepped with Left / Right, not chips. */
    static boolean stepped(LinearLayout chips)
    {
        return chips.getChildCount() > 2;
    }

    /**
     * The stepper look: only the current value, plain white, with ‹ › beside it always (R250, RULES §8): soft at rest,
     * in the row's ink while it is focused.
     */
    private void paintStepper(LinearLayout chips, boolean focused, int chosen, int ink)
    {
        for (int n = 0; n < chips.getChildCount(); n++)
        {
            TextView chip = (TextView) chips.getChildAt(n);
            boolean on = n == chosen;
            chip.setVisibility(on ? View.VISIBLE : View.GONE);
            chip.setBackground(null);
            if (!on)
            {
                continue;
            }
            String option = String.valueOf(chip.getContentDescription());
            android.text.SpannableString text = new android.text.SpannableString("‹  " + option + "  ›");
            int arrows = focused ? ink : ARROW_REST;
            text.setSpan(new android.text.style.ForegroundColorSpan(arrows), 0, 1, 0);
            text.setSpan(new android.text.style.ForegroundColorSpan(arrows), text.length() - 1, text.length(), 0);
            chip.setText(text);
            chip.setTextColor(ink);
        }
    }

    /**
     * A row of up to five chips (RULES §8). Left / Right moves the choice, applied at once; OK moves on too.
     * Returns a way to change the chosen chip from outside (e.g. Order's words follow Sort by).
     */
    public ChipRow chips(String tag, String icon, String label, String[] options, int chosen, IntConsumer changed)
    {
        return chips(tag, icon, label, null, options, chosen, changed);
    }

    /** The same with a soft second line under the label ("Garden Shows", "8 titles"). */
    public ChipRow chips(String tag, String icon, String label, String second, String[] options, int chosen,
                         IntConsumer changed)
    {
        LinearLayout row = row(tag, icon, label, second);
        LinearLayout chips = new LinearLayout(context);
        chips.setTag("chips");
        chips.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(chips, new LinearLayout.LayoutParams(-2, -1));
        ChipRow result = new ChipRow(row, chips, chosen, changed);
        result.setOptions(options);
        row.setOnFocusChangeListener((v, has) -> paint(row, has, result.chosen));
        row.setOnKeyListener((v, key, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN)
            {
                return false;
            }
            if (key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT)
            {
                int next = result.chosen + (key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1);
                if (next >= 0 && next < result.count())
                {
                    result.choose(next, true);
                }
                return true;
            }
            return false;
        });
        row.setOnClickListener(v -> result.choose((result.chosen + 1) % Math.max(1, result.count()), true));
        paint(row, false, chosen);
        return result;
    }

    /** A chip row's state. */
    public final class ChipRow
    {
        final LinearLayout row;
        private final LinearLayout chips;
        private final IntConsumer changed;
        int chosen;

        ChipRow(LinearLayout row, LinearLayout chips, int chosen, IntConsumer changed)
        {
            this.row = row;
            this.chips = chips;
            this.chosen = chosen;
            this.changed = changed;
        }

        int count()
        {
            return chips.getChildCount();
        }

        public void setOptions(String[] options)
        {
            chips.removeAllViews();
            for (String option : options)
            {
                TextView chip = new TextView(context);
                chip.setText(option);
                chip.setContentDescription(option);
                chip.setTextSize(13);
                chip.setSingleLine(true);
                chip.setIncludeFontPadding(false);
                chip.setGravity(Gravity.CENTER);
                chip.setPadding(dp(9), 0, dp(9), 0);
                LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-2, dp(23));
                size.leftMargin = dp(4);
                chips.addView(chip, size);
            }
            chosen = Math.max(0, Math.min(chosen, options.length - 1));
            row.setContentDescription(((TextView) row.findViewWithTag("label")).getText() + ", " + options[chosen]);
            paint(row, row.isFocused(), chosen);
        }

        public void choose(int index, boolean notify)
        {
            chosen = index;
            CharSequence label = ((TextView) row.findViewWithTag("label")).getText();
            row.setContentDescription(label + ", " + chips.getChildAt(index).getContentDescription());
            paint(row, row.isFocused(), chosen);
            if (notify)
            {
                changed.accept(index);
            }
        }
    }

    /** A row that opens a list or keyboard: "value ›" on the right (RULES §8). Returns the value view. */
    public TextView opener(String tag, String icon, String label, String value, Runnable open)
    {
        LinearLayout row = row(tag, icon, label);
        TextView shown = new TextView(context);
        shown.setTag("value");
        shown.setText(value);
        shown.setTextSize(13);
        shown.setSingleLine(true);
        shown.setEllipsize(TextUtils.TruncateAt.END);
        shown.setIncludeFontPadding(false);
        shown.setMaxWidth(dp(190));
        row.addView(shown, new LinearLayout.LayoutParams(-2, -2));
        TextView chevron = new TextView(context);
        chevron.setTag("chevron");
        chevron.setText("›");
        chevron.setTextSize(16);
        chevron.setIncludeFontPadding(false);
        LinearLayout.LayoutParams chevronSize = new LinearLayout.LayoutParams(-2, -2);
        chevronSize.leftMargin = dp(8);
        row.addView(chevron, chevronSize);
        row.setOnFocusChangeListener((v, has) -> paint(row, has, -1));
        row.setOnClickListener(v -> open.run());
        row.setContentDescription(label + ", " + value);
        paint(row, false, -1);
        return shown;
    }

    /** An opener with a soft second line; the value sits beside both ("Default user", "Supernova opens as …", Me). */
    public TextView opener(String tag, String icon, String label, String second, String value, Runnable open)
    {
        int at = body.getChildCount();
        TextView shown = opener(tag, icon, label, value, open);
        View row = body.getChildAt(at);
        TextView soft = new TextView(context);
        soft.setText(second);
        soft.setTag("second");
        soft.setTextSize(11);
        soft.setMaxLines(2);
        soft.setEllipsize(TextUtils.TruncateAt.END);
        soft.setIncludeFontPadding(false);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-2, -2);
        size.topMargin = dp(3);
        ((LinearLayout) row.findViewWithTag("label").getParent()).addView(soft, size);
        row.setMinimumHeight(dp(ROW_DP + 10));
        row.getLayoutParams().height = LinearLayout.LayoutParams.WRAP_CONTENT;
        row.setPadding(row.getPaddingLeft(), dp(5), row.getPaddingRight(), dp(5));
        row.setContentDescription(label + ", " + second + ", " + value);
        paint((LinearLayout) row, false, -1);
        return shown;
    }

    /** Whose or what the panel is about: its icon in a ring, its name and a soft line (USERS_TAGS.md `03`). */
    public static final class Head
    {
        public final ImageView icon;
        public final TextView name;
        public final TextView line;

        Head(ImageView icon, TextView name, TextView line)
        {
            this.icon = icon;
            this.name = name;
            this.line = line;
        }

        public void icon(String mark)
        {
            icon.setImageDrawable(PreviewIcon.of(mark));
            icon.setColorFilter(Color.WHITE);
        }
    }

    /** A line of words among the rows, lined up with their icons. */
    public TextView words(String tag, String words, float size, int colour, int above)
    {
        TextView text = new TextView(context);
        text.setTag(tag);
        text.setText(words);
        text.setTextSize(size);
        text.setTextColor(colour);
        text.setIncludeFontPadding(false);
        if (size > 14)
        {
            text.setTypeface(SupernovaStyle.LABEL);
        }
        LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(-1, -2);
        at.topMargin = dp(above);
        at.leftMargin = dp(10);
        at.rightMargin = dp(10);
        body.addView(text, at);
        return text;
    }

    public Head head(String icon, String name, String line)
    {
        LinearLayout head = new LinearLayout(context);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(10), dp(8), dp(10), dp(9));
        head.setTag("panel.head");
        ImageView mark = new ImageView(context);
        GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setStroke(Math.max(1, dp(.75f)), 0xB3FFFFFF);
        mark.setBackground(ring);
        mark.setPadding(dp(8.5f), dp(8.5f), dp(8.5f), dp(8.5f));
        head.addView(mark, new LinearLayout.LayoutParams(dp(36), dp(36)));
        LinearLayout words = new LinearLayout(context);
        words.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(context);
        title.setTag("panel.head.name");
        title.setText(name);
        title.setTextSize(18);
        title.setTextColor(Color.WHITE);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setIncludeFontPadding(false);
        words.addView(title);
        TextView soft = new TextView(context);
        soft.setTag("panel.head.line");
        soft.setText(line);
        soft.setTextSize(11);
        soft.setTextColor(SupernovaStyle.TEXT_SECONDARY);
        soft.setSingleLine(true);
        soft.setEllipsize(TextUtils.TruncateAt.END);
        soft.setIncludeFontPadding(false);
        LinearLayout.LayoutParams under = new LinearLayout.LayoutParams(-2, -2);
        under.topMargin = dp(4);
        words.addView(soft, under);
        LinearLayout.LayoutParams beside = new LinearLayout.LayoutParams(0, -2, 1);
        beside.leftMargin = dp(11);
        head.addView(words, beside);
        body.addView(head, new LinearLayout.LayoutParams(-1, -2));
        Head made = new Head(mark, title, soft);
        made.icon(icon);
        return made;
    }

    /** A line of explanation above or among the rows. */
    public TextView note(String words)
    {
        TextView note = new TextView(context);
        note.setTag("panel.note");
        note.setText(words);
        note.setTextSize(12);
        note.setTextColor(SupernovaStyle.TEXT_SECONDARY);
        note.setPadding(dp(10), dp(6), dp(10), dp(5));
        body.addView(note, new LinearLayout.LayoutParams(-1, -2));
        return note;
    }

    /** A row that is here to say something can't be done (Guest among a group's members): quiet, passed by. */
    public static void quiet(View row)
    {
        still(row);
        row.setAlpha(.45f);
    }

    /** An on/off setting: a switch (RULES §8); OK flips it, applied at once. */
    public View toggle(String tag, String icon, String label, String second, boolean on,
                java.util.function.Consumer<Boolean> changed)
    {
        LinearLayout row = row(tag, icon, label, second);
        SwitchMark mark = new SwitchMark(on);
        ImageView knob = new ImageView(context);
        knob.setTag("switch");
        knob.setImageDrawable(mark);
        row.addView(knob, new LinearLayout.LayoutParams(dp(StandardSwitchDrawable.WIDTH_DP),
                                                         dp(StandardSwitchDrawable.HEIGHT_DP)));
        row.setOnFocusChangeListener((v, has) -> paint(row, has, -1));
        row.setOnClickListener(v -> {
            mark.on = !mark.on;
            mark.invalidateSelf();
            changed.accept(mark.on);
        });
        paint(row, false, -1);
        return row;
    }

    /**
     * A row that opens its own settings (›) and also carries a switch: OK opens, Left / Right turns it on or off
     * (Your Rows in Customise Home).
     */
    View openerWithSwitch(String tag, String icon, String label, String second, boolean on, Runnable open,
                          java.util.function.Consumer<Boolean> changed)
    {
        LinearLayout row = row(tag, icon, label, second);
        TextView chevron = new TextView(context);
        chevron.setTag("chevron");
        chevron.setText("›");
        chevron.setTextSize(16);
        LinearLayout.LayoutParams chevronSize = new LinearLayout.LayoutParams(-2, -2);
        chevronSize.rightMargin = dp(12);
        row.addView(chevron, chevronSize);
        SwitchMark mark = new SwitchMark(on);
        ImageView knob = new ImageView(context);
        knob.setTag("switch");
        knob.setImageDrawable(mark);
        row.addView(knob, new LinearLayout.LayoutParams(dp(StandardSwitchDrawable.WIDTH_DP),
                                                         dp(StandardSwitchDrawable.HEIGHT_DP)));
        row.setOnFocusChangeListener((v, has) -> paint(row, has, -1));
        row.setOnClickListener(v -> open.run());
        row.setOnKeyListener((v, key, event) -> {
            if (event.getAction() == KeyEvent.ACTION_DOWN
                && (key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT))
            {
                boolean next = key == KeyEvent.KEYCODE_DPAD_RIGHT;
                if (next != mark.on)
                {
                    mark.on = next;
                    mark.invalidateSelf();
                    changed.accept(next);
                }
                return true;
            }
            return false;
        });
        paint(row, false, -1);
        return row;
    }

    /**
     * The switch (RULES §3): at rest on = white track, dark knob; off = dark track, white knob. On a focused row
     * on = dark track, white knob; off = light grey track, dark knob.
     */
    static final class SwitchMark extends android.graphics.drawable.Drawable
    {
        boolean on;
        boolean focused;
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        SwitchMark(boolean on)
        {
            this.on = on;
        }

        @Override
        public void draw(android.graphics.Canvas canvas)
        {
            Rect b = getBounds();
            float r = b.height() / 2f;
            // R128: the one switch's colours.
            int track = StandardSwitchDrawable.track(on, focused);
            int knob = StandardSwitchDrawable.knob(on, focused);
            paint.setColor(track);
            canvas.drawRoundRect(new android.graphics.RectF(b), r, r, paint);
            paint.setColor(knob);
            float inset = r * .22f;
            float cx = on ? b.right - r : b.left + r;
            canvas.drawCircle(cx, b.exactCenterY(), r - inset, paint);
        }

        @Override
        public void setAlpha(int alpha)
        {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter filter)
        {
            paint.setColorFilter(filter);
        }

        @Override
        public int getOpacity()
        {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }
    }

    /** Moves a picked-up row one place; returns false when it can go no further that way. */
    interface Mover
    {
        boolean step(View row, int direction);
    }

    private View moving;
    private Mover mover;

    /**
     * The row can be picked up with a long press of OK (it lifts, with ⌃⌄), moved with Up / Down, the page behind
     * following live, and put down with OK or Back (RULES §16; Customise Home "order with the move gesture").
     */
    void movable(View row, Mover how)
    {
        row.setOnLongClickListener(v -> {
            pickUp(row, how);
            return true;
        });
    }

    boolean moving()
    {
        return moving != null;
    }

    void pickUp(View row, Mover how)
    {
        moving = row;
        mover = how;
        // R78: only the arrows appear, in their kept room; the row keeps its size and place.
        View arrows = row.findViewWithTag("move-arrows");
        if (arrows != null)
        {
            arrows.setVisibility(View.VISIBLE);
        }
    }

    private void putDown()
    {
        View row = moving;
        moving = null;
        mover = null;
        View arrows = row.findViewWithTag("move-arrows");
        if (arrows != null)
        {
            arrows.setVisibility(View.INVISIBLE);
        }
        row.requestFocus();
    }

    private boolean carry(int key, KeyEvent event)
    {
        if (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN)
        {
            if (event.getAction() != KeyEvent.ACTION_DOWN)
            {
                return true;
            }
            int direction = key == KeyEvent.KEYCODE_DPAD_UP ? -1 : 1;
            int at = body.indexOfChild(moving);
            int to = at + direction;
            if (to >= 0 && to < body.getChildCount() && body.getChildAt(to).isFocusable()
                && mover.step(moving, direction))
            {
                body.removeViewAt(at);
                body.addView(moving, to);
                moving.requestFocus();
            }
            return true;
        }
        if (key == KeyEvent.KEYCODE_BACK || key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER)
        {
            if (event.getAction() == KeyEvent.ACTION_UP)
            {
                putDown();
            }
            return true;
        }
        return true;
    }

    /**
     * A row whose buttons show only while it is focused (Customise Home, owner 21 Nov: "Move · Hide · Edit" on the
     * focused row; a hidden row shows "Show"). Left / Right picks a button, OK presses it; Up / Down move between
     * rows as usual. Returns the row.
     */
    public View buttons(String tag, String icon, String label, String second, String[] names, IntConsumer pressed)
    {
        LinearLayout row = row(tag, icon, label, second);
        // R78 (owner, 11 Dec; `customise-home-0158-25/tv/01`): the ⌃⌄ of a picked-up row, icon-sized (28 px at
        // 1080p), between the words and the buttons, in room kept for them so nothing moves when Move is pressed.
        ImageView arrows = new ImageView(context);
        arrows.setImageDrawable(new PreviewIcon("chevrons"));
        arrows.setTag("move-arrows");
        arrows.setVisibility(View.INVISIBLE);
        LinearLayout.LayoutParams arrowsSize = new LinearLayout.LayoutParams(dp(14), dp(14));
        arrowsSize.leftMargin = dp(8);
        arrowsSize.rightMargin = dp(4);
        row.addView(arrows, arrowsSize);
        LinearLayout buttons = new LinearLayout(context);
        buttons.setTag("buttons");
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        for (String name : names)
        {
            TextView button = new TextView(context);
            button.setText(name);
            button.setTag("button:" + name);
            button.setTextSize(13);
            button.setSingleLine(true);
            button.setIncludeFontPadding(false);
            button.setGravity(Gravity.CENTER);
            button.setPadding(dp(10), 0, dp(10), 0);
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-2, dp(23));
            size.leftMargin = dp(4);
            buttons.addView(button, size);
        }
        buttons.setVisibility(View.INVISIBLE);
        row.addView(buttons, new LinearLayout.LayoutParams(-2, -1));
        int[] picked = {0};
        buttons.setTag(R.id.panel_button_picked, picked);
        row.setOnFocusChangeListener((v, has) -> {
            if (!has)
            {
                picked[0] = 0;
            }
            paint(row, has, -1);
        });
        row.setOnKeyListener((v, key, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN)
            {
                return false;
            }
            if (key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT)
            {
                int next = picked[0] + (key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1);
                if (next >= 0 && next < names.length)
                {
                    picked[0] = next;
                    paint(row, true, -1);
                }
                return true;
            }
            return false;
        });
        row.setOnClickListener(v -> pressed.accept(picked[0]));
        paint(row, false, -1);
        return row;
    }

    /** Which button a buttons row has picked (for tests). */
    static int picked(View row)
    {
        LinearLayout buttons = row.findViewWithTag("buttons");
        return buttons == null ? -1 : ((int[]) buttons.getTag(R.id.panel_button_picked))[0];
    }

    /** The buttons show on the focused row only: the picked one black with white words, the others plain. */
    private void paintButtons(LinearLayout buttons, boolean focused, int ink)
    {
        buttons.setVisibility(focused ? View.VISIBLE : View.INVISIBLE);
        Object state = buttons.getTag(R.id.panel_button_picked);
        int picked = state instanceof int[] ? ((int[]) state)[0] : 0;
        for (int n = 0; n < buttons.getChildCount(); n++)
        {
            TextView button = (TextView) buttons.getChildAt(n);
            GradientDrawable fill = new GradientDrawable();
            fill.setCornerRadius(dp(7));
            fill.setColor(n == picked ? SupernovaStyle.FOCUS_TEXT : Color.TRANSPARENT);
            button.setBackground(fill);
            button.setTextColor(n == picked ? Color.WHITE : ink);
        }
    }

    /** A plain action row (e.g. Delete page at the foot). */
    public View action(String tag, String icon, String label, Runnable run)
    {
        LinearLayout row = row(tag, icon, label);
        row.setOnFocusChangeListener((v, has) -> paint(row, has, -1));
        row.setOnClickListener(v -> run.run());
        paint(row, false, -1);
        return row;
    }

    /** A row that opens something (›), with a soft line saying what it is for: "Add a row", "From your library". */
    public View door(String tag, String icon, String label, String second, Runnable run)
    {
        LinearLayout row = row(tag, icon, label, second);
        TextView chevron = new TextView(context);
        chevron.setTag("chevron");
        chevron.setText("›");
        chevron.setTextSize(16);
        chevron.setIncludeFontPadding(false);
        row.addView(chevron, new LinearLayout.LayoutParams(-2, -2));
        row.setOnFocusChangeListener((v, has) -> paint(row, has, -1));
        row.setOnClickListener(v -> run.run());
        paint(row, false, -1);
        return row;
    }

    /** One of a list of choices: a tick on the right marks the chosen one (RULES §10); {@link #tick} moves it. */
    public View choice(String tag, String icon, String label, String second, boolean chosen, Runnable run)
    {
        LinearLayout row = row(tag, icon, label, second);
        ImageView tick = new ImageView(context);
        tick.setTag("tick");
        tick.setImageDrawable(new PreviewIcon("check"));
        row.addView(tick, new LinearLayout.LayoutParams(dp(14), dp(14)));
        row.setOnFocusChangeListener((v, has) -> paint(row, has, -1));
        row.setOnClickListener(v -> run.run());
        paint(row, false, -1);
        tick(row, chosen);
        return row;
    }

    public static void tick(View row, boolean chosen)
    {
        row.findViewWithTag("tick").setVisibility(chosen ? View.VISIBLE : View.INVISIBLE);
        row.setSelected(chosen);
    }

    /** A line of information among the rows: never focused. Returns the value, at the right. */
    public TextView fact(String tag, String icon, String label, String second, String value)
    {
        LinearLayout row = row(tag, icon, label, second);
        TextView shown = new TextView(context);
        shown.setTag("fact");
        shown.setText(value);
        shown.setTextSize(13);
        shown.setSingleLine(true);
        shown.setIncludeFontPadding(false);
        row.addView(shown, new LinearLayout.LayoutParams(-2, -2));
        still(row);
        paint(row, false, -1);
        row.setContentDescription(label + ", " + value);
        return shown;
    }

    /** A row the remote passes by. */
    public static void still(View row)
    {
        row.setFocusable(false);
        row.setFocusableInTouchMode(false);
        row.setClickable(false);
    }

    /**
     * R255 (owner, 19 Dec; LIBRARY.md): deleting is one line. The note beside it shows only while the row is focused,
     * on the right; OK deletes (the page offers Undo). No second line and no pill.
     */
    View delete(String tag, String label, String note, Runnable run)
    {
        LinearLayout row = row(tag, "delete", label);
        TextView soft = new TextView(context);
        soft.setTag("note");
        soft.setText(note);
        soft.setTextSize(12);
        soft.setSingleLine(true);
        soft.setIncludeFontPadding(false);
        soft.setVisibility(View.INVISIBLE);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-2, -2);
        size.leftMargin = dp(12);
        row.addView(soft, size);
        row.setContentDescription(label + ", " + note);
        row.setOnFocusChangeListener((v, has) -> {
            paint(row, has, -1);
            soft.setTextColor(SupernovaStyle.TEXT_SECONDARY_ON_FOCUS);
            soft.setVisibility(has ? View.VISIBLE : View.INVISIBLE);
        });
        row.setOnClickListener(v -> run.run());
        paint(row, false, -1);
        return row;
    }

    /** R75: the room added to the content's own width, so the panel is comfortable, not tight (about 32 px). */
    static final int SPARE_DP = 16;
    /** The least of a list under its row that must show; one that is longer scrolls. */
    static final int LIST_LEAST_DP = 200;
    /** R75: the narrowest panel, about 560 px at 1080p. */
    static final int MIN_WIDTH_DP = 280;
    private int shownWidth = -1;
    private int shownTop = -1;
    private Rect button;

    /** R251: a panel that keeps one width whatever it holds. */
    public void fixedWidth(float width)
    {
        shownWidth = dp(width);
    }

    /** The page behind goes dark while the panel is open (USERS_TAGS.md), instead of staying live. */
    public void dimPage()
    {
        dims = true;
    }

    /** A list that belongs to a row of the panel under it: just below that row, at the panel's own width. */
    public void under(View row)
    {
        View panel = row.getRootView();
        int[] panelAt = new int[2];
        panel.getLocationOnScreen(panelAt);
        int[] rowAt = new int[2];
        row.getLocationOnScreen(rowAt);
        shownWidth = panel.getWidth();
        lowTop = rowAt[1] + row.getHeight() + dp(6);
    }

    private boolean dims;
    /** A menu somewhere of its own: under the top bar's left end, or on top of another menu. */
    private Rect spot;
    /** Where {@link #under} puts it; a list that wouldn't fit there starts higher. */
    private int lowTop = -1;

    /** Rows came or went while it was open: as tall as they are now. */
    public void refit()
    {
        Window window = dialog.getWindow();
        if (window == null || shownTop < 0)
        {
            return;
        }
        int height = context.getResources().getDisplayMetrics().heightPixels;
        body.measure(View.MeasureSpec.makeMeasureSpec(width(), View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        WindowManager.LayoutParams at = window.getAttributes();
        at.height = Math.min(body.getMeasuredHeight(), height - shownTop - dp(16));
        window.setAttributes(at);
    }

    /** The panel's closing choice, side by side in the 66 px shape ("Keep Alex", "Delete Alex"). Returns the first. */
    public View foot(String tag, String[] names, String[] icons, IntConsumer pressed)
    {
        LinearLayout foot = new LinearLayout(context);
        foot.setTag(tag);
        foot.setPadding(dp(3), 0, dp(3), dp(1));
        for (int n = 0; n < names.length; n++)
        {
            int which = n;
            TextView button = new TextView(context);
            button.setTag(tag + "." + n);
            button.setText(names[n]);
            button.setTextSize(14);
            button.setSingleLine(true);
            button.setGravity(Gravity.CENTER);
            button.setFocusable(true);
            button.setFocusableInTouchMode(true);
            SupernovaStyle.applyButton(button, SupernovaStyle.Surface.PANEL);
            SupernovaStyle.applyPlainButton(button);
            int side = dp(SupernovaStyle.SMALL_BOX_SIDE_DP);
            button.setPadding(side, 0, side, 0);
            if (icons[n] != null)
            {
                PreviewIcon.apply(button, icons[n], 14);
            }
            button.setOnClickListener(view -> pressed.accept(which));
            LinearLayout.LayoutParams size =
                new LinearLayout.LayoutParams(-2, dp(SupernovaStyle.SMALL_BOX_HEIGHT_DP));
            size.leftMargin = n == 0 ? 0 : dp(9);
            foot.addView(button, size);
        }
        LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(-1, -2);
        at.topMargin = dp(8);
        body.addView(foot, at);
        return foot.getChildAt(0);
    }

    /** Where a button is on the screen, for {@link #clearOf}; null when it isn't shown. */
    public static Rect onScreen(View view)
    {
        if (view == null || !view.isAttachedToWindow() || view.getWidth() == 0)
        {
            return null;
        }
        int[] at = new int[2];
        view.getLocationOnScreen(at);
        return new Rect(at[0], at[1], at[0] + view.getWidth(), at[1] + view.getHeight());
    }

    /**
     * R247, R262 (owner, 18 and 19 Dec): the panel never covers the button that opened it, which stays in view with
     * its outline (RULES §2). The panel ends 24 px short of it when it can stay wide enough, else it opens under it.
     */
    public void clearOf(Rect opener)
    {
        button = opener;
    }

    /** {left, top} of a panel {@code width} wide that keeps clear of {@code button} (pure). */
    static int[] clear(Rect button, int width, int right, int top, int gap, int least)
    {
        int left = right - width;
        boolean across = button != null && button.right + gap > left && button.left - gap < right;
        if (!across || button.bottom + gap <= top)
        {
            return new int[] {left, top};
        }
        if (right - (button.right + gap) >= least)
        {
            return new int[] {button.right + gap, top};
        }
        return new int[] {left, button.bottom + gap};
    }

    /**
     * Shows the panel floating on the right; the page behind stays in view, not dimmed (RULES §10). R75 (owner, 11
     * Dec): as wide as its longest row (with the buttons a focused row shows) plus standard padding, never the old
     * fixed 45%. R84: it starts below the top bar, so the bar's words are never half covered.
     */
    public void show(View focus)
    {
        dialog.show();
        Window window = dialog.getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        if (dims)
        {
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(.45f);
        }
        else
        {
            window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
        int height = context.getResources().getDisplayMetrics().heightPixels;
        int right = context.getResources().getDisplayMetrics().widthPixels - TvLayout.sideMargin(context);
        int[] clear = clear(button, width(), right, TvLayout.heroTop(context), dp(BUTTON_GAP_DP), dp(BESIDE_MIN_DP));
        int top = clear[1];
        int width = right - clear[0];
        shownTop = top;
        shownWidth = width;
        body.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        WindowManager.LayoutParams at = window.getAttributes();
        at.gravity = Gravity.TOP | Gravity.RIGHT;
        at.x = TvLayout.sideMargin(context);
        at.y = top;
        at.width = width;
        if (lowTop >= 0)
        {
            // As low as its row, unless that would leave less than half the list showing.
            int least = Math.min(body.getMeasuredHeight(), dp(LIST_LEAST_DP));
            top = Math.max(top, Math.min(lowTop, height - dp(16) - least));
            at.y = top;
            shownTop = top;
        }
        if (spot != null)
        {
            at.gravity = Gravity.TOP | Gravity.START;
            top = spot.top;
            shownTop = top;
            shownWidth = spot.width();
            at.x = spot.left;
            at.y = top;
            at.width = spot.width();
            body.measure(View.MeasureSpec.makeMeasureSpec(spot.width(), View.MeasureSpec.EXACTLY),
                         View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        }
        at.height = Math.min(body.getMeasuredHeight(), height - top - dp(16));
        window.setAttributes(at);
        (focus != null ? focus : first()).requestFocus();
    }

    /** A menu that drops from the left end of the top bar (the user switcher), in place of a panel at the right. */
    public void drop(int widthDp)
    {
        int left = TvLayout.sideMargin(context);
        spot = new Rect(left, TopNavigation.barHeight(context), left + dp(widthDp), 0);
    }

    /** On top of the menu that opened it, over the same spot (R257); null leaves it where panels are. */
    public void over(Rect menu)
    {
        spot = menu;
    }

    /** Wider from now on, for the keyboard inside it; it stays on the screen. */
    public void widen(int widthDp)
    {
        int width = Math.max(dp(widthDp), shownWidth);
        int right = context.getResources().getDisplayMetrics().widthPixels - TvLayout.sideMargin(context);
        int left = Math.max(0, Math.min(spot == null ? right - width : spot.left, right - width));
        spot = new Rect(left, shownTop, left + width, 0);
        WindowManager.LayoutParams at = dialog.getWindow().getAttributes();
        at.gravity = Gravity.TOP | Gravity.START;
        at.x = left;
        at.width = width;
        dialog.getWindow().setAttributes(at);
        shownWidth = width;
        refit();
    }

    /** R75: the content's natural width (buttons, arrows and second lines included) plus spare, within limits. */
    int width()
    {
        if (shownWidth > 0)
        {
            return shownWidth;
        }
        int screen = context.getResources().getDisplayMetrics().widthPixels;
        body.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                     View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        shownWidth = fitted(body.getMeasuredWidth(), dp(SPARE_DP), dp(MIN_WIDTH_DP), Math.round(screen * WIDTH_SHARE));
        return shownWidth;
    }

    /** R75: content plus spare, no narrower than the minimum, no wider than the old 45% of the screen. */
    static int fitted(int content, int spare, int min, int max)
    {
        return Math.max(min, Math.min(max, content + spare));
    }

    /** R214/R257: where the panel sits on the screen, for a list that opens on top of it in the same spot. */
    public Rect place()
    {
        int screen = context.getResources().getDisplayMetrics().widthPixels;
        int right = screen - TvLayout.sideMargin(context);
        int top = shownTop >= 0 ? shownTop : TvLayout.heroTop(context);
        int height = dialog.getWindow() == null ? 0 : dialog.getWindow().getAttributes().height;
        return new Rect(right - width(), top, right, top + Math.max(0, height));
    }

    /** The panel's left edge on the screen, for the keyboard beside it (RULES §15). */
    int leftEdge()
    {
        int width = context.getResources().getDisplayMetrics().widthPixels;
        return width - TvLayout.sideMargin(context) - width();
    }

    public View first()
    {
        for (int i = 0; i < body.getChildCount(); i++)
        {
            if (body.getChildAt(i).isFocusable() && body.getChildAt(i).getVisibility() == View.VISIBLE)
            {
                return body.getChildAt(i);
            }
        }
        return body;
    }

    public void dismiss()
    {
        dialog.dismiss();
    }
}
