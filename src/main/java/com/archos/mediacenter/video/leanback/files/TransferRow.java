package com.archos.mediacenter.video.leanback.files;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.PaintDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.ArtworkEdge;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.StandardSwitchDrawable;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.squareup.picasso.Picasso;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * One row of Files › Transfers (`transfers-v6/tv/03`–`05`): a picture or an icon, two lines, a pill in its column,
 * and on the right what OK does: the row's own buttons while it is focused, a stepped value, a switch, or a place that
 * opens the folder picker. Focus stays on the row; Left and Right move along its buttons (RULES §7). Its words change
 * in place, so nothing moves and focus is never lost while a copy goes on.
 */
final class TransferRow extends LinearLayout
{
    /** 128 px at 1080p (frame 03). */
    static final int HEIGHT_DP = 64;
    private static final int PAD_DP = 14;
    private static final int ICON_DP = 30;
    private static final int PICTURE_WIDTH_DP = 64;
    private static final int PICTURE_HEIGHT_DP = 36;
    /** #327: name and second line end where This Device's do, so every tab's pills share one column, focused or not. */
    private static final int WORDS_DP = FileRows.SIDE_DP + FileRows.ICON_DP + FileRows.WORDS_DP - 2 * PAD_DP
        - PICTURE_WIDTH_DP;
    private static final int BAR_WIDTH_DP = 260;
    private static final int THOUSANDTHS = 1000;

    /** What a row says now. */
    static final class Look
    {
        String name = "";
        String second = "";
        /** The second line while focused; null keeps it. */
        String shortSecond;
        String pill;
        /** 0 to 1000 shows the bar; -1 has none. */
        int progress = -1;
        final List<FileRows.Action> actions = new ArrayList<>();
    }

    private final String key;
    private final TextView name;
    private final TextView second;
    private final TextView pill;
    private final TextView icon;
    private final LinearLayout words;
    private final Bar bar;
    private final LinearLayout right;
    private final View gap;
    private final List<TextView> buttons = new ArrayList<>();
    /** The buttons' actions: the two first and More, or all when there are no more than two. */
    private List<FileRows.Action> shown = new ArrayList<>();
    private Look look = new Look();
    private int chosen;
    private TextView value;
    private ImageView toggle;
    private boolean on;
    private TextView[] arrows = {};
    private IntConsumer step;

    /** {@code picture} is a title's; {@code null} draws the icon in the settings rows' narrower column. */
    TransferRow(Context context, String key, String iconName, String picture)
    {
        super(context);
        this.key = key;
        setGravity(Gravity.CENTER_VERTICAL);
        setFocusable(true);
        setFocusableInTouchMode(true);
        setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        setPadding(dp(PAD_DP), 0, dp(PAD_DP), 0);
        icon = new TextView(context);
        icon.setTextColor(Color.WHITE);
        PreviewIcon.apply(icon, iconName, 16);
        if (picture == null)
        {
            addView(icon, new LayoutParams(dp(ICON_DP), -2));
        }
        else
        {
            LayoutParams size = new LayoutParams(dp(PICTURE_WIDTH_DP), dp(PICTURE_HEIGHT_DP));
            size.rightMargin = dp(PAD_DP);
            addView(picture(picture), size);
        }
        words = new LinearLayout(context);
        words.setOrientation(VERTICAL);
        FileRows rows = new FileRows(context);
        name = rows.text("", 18, Color.WHITE);
        second = rows.text("", 13.5f, FilesPage.SECOND_LINE);
        second.setFontFeatureSettings("tnum");
        words.addView(name);
        words.addView(second);
        bar = new Bar(context);
        bar.setVisibility(GONE);
        LayoutParams barSize = new LayoutParams(dp(BAR_WIDTH_DP), dp(3));
        barSize.topMargin = dp(4);
        words.addView(bar, barSize);
        addView(words, new LayoutParams(0, -2, 1));
        pill = rows.text("", 13.5f, Color.WHITE);
        pill.setTag("transfer.pill");
        pill.setGravity(Gravity.CENTER);
        pill.setVisibility(GONE);
        LayoutParams pillSize = new LayoutParams(dp(FileRows.PILL_DP), dp(24));
        pillSize.leftMargin = dp(16);
        addView(pill, pillSize);
        gap = new View(context);
        addView(gap, new LayoutParams(0, 1, 1));
        right = new LinearLayout(context);
        right.setGravity(Gravity.CENTER_VERTICAL);
        addView(right, new LayoutParams(-2, -2));
        setOnClickListener(pressed -> press());
        setOnLongClickListener(held -> {
            if (look.actions.isEmpty())
            {
                return false;
            }
            menu();
            return true;
        });
    }

    /** The title's picture in the small-artwork edge; a plain tile with the icon when it has none. */
    private View picture(String address)
    {
        FrameLayout frame = new FrameLayout(getContext());
        PaintDrawable tile = new PaintDrawable(0xFF1C1F26);
        tile.setCornerRadius(dp(4));
        frame.setBackground(tile);
        frame.setClipToOutline(true);
        icon.setCompoundDrawablePadding(0);
        frame.addView(icon, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        ImageView picture = new ImageView(getContext());
        picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
        frame.addView(picture, new FrameLayout.LayoutParams(-1, -1));
        frame.setForeground(new ArtworkEdge(getContext(), 4, false));
        if (!address.isEmpty())
        {
            Picasso.get().load(Uri.parse(address)).resize(dp(PICTURE_WIDTH_DP), dp(PICTURE_HEIGHT_DP)).centerCrop()
                .into(picture);
        }
        return frame;
    }

    /** What the row stands for, so focus finds it again when the list is drawn anew. */
    String key()
    {
        return key;
    }

    /** The button that OK presses, or null for a row without any. */
    String button()
    {
        return chosen < shown.size() ? shown.get(chosen).label : null;
    }

    /** The focused row goes on with this button, if it still has it. */
    void goOnWith(String button)
    {
        chosen = Math.max(0, labels(shown).indexOf(button));
        paint();
    }

    void show(Look latest)
    {
        boolean same = labels(latest.actions).equals(labels(look.actions)) && !buttons.isEmpty();
        String held = button();
        look = latest;
        shown = FileRows.withMore(latest.actions, this::menu);
        if (!same)
        {
            // A button that is still there keeps the choice; else the first one has it.
            chosen = Math.max(0, labels(shown).indexOf(held));
            buttons();
        }
        paint();
    }

    private static List<String> labels(List<FileRows.Action> actions)
    {
        List<String> labels = new ArrayList<>();
        for (FileRows.Action action : actions)
        {
            labels.add(action.label);
        }
        return labels;
    }

    private void buttons()
    {
        for (TextView button : buttons)
        {
            right.removeView(button);
        }
        buttons.clear();
        for (FileRows.Action action : shown)
        {
            TextView button = new FileRows(getContext()).text(action.label, 13, Color.WHITE);
            button.setGravity(Gravity.CENTER);
            button.setPadding(dp(SupernovaStyle.SMALL_BOX_SIDE_DP), 0, dp(SupernovaStyle.SMALL_BOX_SIDE_DP), 0);
            PreviewIcon.apply(button, action.icon, 14);
            LayoutParams size = new LayoutParams(-2, dp(SupernovaStyle.SMALL_BOX_HEIGHT_DP));
            size.leftMargin = dp(4);
            right.addView(button, size);
            button.setTag(action.label);
            buttons.add(button);
        }
    }

    /** On a page of Files' ordinary rows: their height, their side and their column of names. */
    void asFileRow()
    {
        setPadding(dp(FileRows.SIDE_DP), 0, dp(PAD_DP), 0);
        icon.setLayoutParams(new LayoutParams(dp(FileRows.ICON_DP), -2));
        setLayoutParams(new LayoutParams(-1, dp(FileRows.ROW_HEIGHT_DP)));
    }

    /** ‹ value › stepped with Left and Right; OK goes to the next one (RULES §8). */
    void stepped(IntConsumer change)
    {
        step = change;
        FileRows rows = new FileRows(getContext());
        TextView left = rows.text("‹", 14, Color.WHITE);
        TextView after = rows.text("›", 14, Color.WHITE);
        value = rows.text("", 14, Color.WHITE);
        value.setTypeface(SupernovaStyle.LABEL);
        value.setFontFeatureSettings("tnum");
        value.setPadding(dp(5), 0, dp(5), 0);
        left.setPadding(dp(4), 0, dp(2), 0);
        after.setPadding(dp(2), 0, dp(2), 0);
        arrows = new TextView[] {left, after};
        right.addView(left);
        right.addView(value);
        right.addView(after);
    }

    /** A place on the right, and › because OK opens the folder picker. */
    void opens(Runnable open)
    {
        FileRows rows = new FileRows(getContext());
        value = rows.text("", 14, Color.WHITE);
        value.setTypeface(SupernovaStyle.LABEL);
        value.setMaxWidth(dp(300));
        value.setEllipsize(android.text.TextUtils.TruncateAt.START);
        TextView chevron = rows.text("›", 20, Color.WHITE);
        chevron.setPadding(dp(10), 0, 0, 0);
        arrows = new TextView[] {chevron};
        right.addView(value);
        right.addView(chevron);
        setOnClickListener(pressed -> open.run());
    }

    void switches(Runnable change)
    {
        toggle = new ImageView(getContext());
        LayoutParams size = new LayoutParams(StandardSwitchDrawable.widthForHeight(dp(19)), dp(19));
        right.addView(toggle, size);
        setOnClickListener(pressed -> change.run());
    }

    void value(String words)
    {
        value.setText(words);
        describe();
    }

    void on(boolean checked)
    {
        on = checked;
        paint();
    }

    String shownValue()
    {
        return toggle != null ? (on ? "On" : "Off") : value == null ? null : value.getText().toString();
    }

    private void press()
    {
        if (step != null)
        {
            step.accept(1);
        }
        else if (chosen < shown.size())
        {
            shown.get(chosen).run.run();
        }
    }

    @Override protected void onFocusChanged(boolean focused, int direction, android.graphics.Rect previous)
    {
        super.onFocusChanged(focused, direction, previous);
        if (focused)
        {
            chosen = 0;
        }
        paint();
    }

    @Override public boolean onKeyDown(int code, KeyEvent event)
    {
        int move = code == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : code == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 0;
        if (move != 0 && step != null)
        {
            step.accept(move);
            Diagnostics.pressUsed();
            return true;
        }
        if (move != 0 && !buttons.isEmpty())
        {
            int next = FolderBrowser.buttonMove(code, chosen, buttons.size());
            if (next != chosen)
            {
                chosen = next;
                paint();
                Diagnostics.pressUsed();
            }
            return true;
        }
        if (code == KeyEvent.KEYCODE_MENU && !look.actions.isEmpty())
        {
            return true;
        }
        return super.onKeyDown(code, event);
    }

    @Override public boolean onKeyUp(int code, KeyEvent event)
    {
        if (code == KeyEvent.KEYCODE_MENU && !look.actions.isEmpty())
        {
            menu();
            return true;
        }
        return super.onKeyUp(code, event);
    }

    /** The remote's Menu button opens the same actions as a menu (RULES §7). */
    private void menu()
    {
        View more = shown == look.actions ? this : buttons.get(buttons.size() - 1);
        FileRows.menu(more, look.name, new ArrayList<>(look.actions));
    }

    private void paint()
    {
        boolean focused = isFocused();
        int ink = focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE;
        int soft = focused ? SupernovaStyle.FOCUS_TEXT : FilesPage.SECOND_LINE;
        name.setText(look.name);
        name.setTextColor(ink);
        second.setText(focused && look.shortSecond != null ? look.shortSecond : look.second);
        second.setTextColor(soft);
        LayoutParams room = (LayoutParams) words.getLayoutParams();
        room.width = look.pill == null ? 0 : dp(WORDS_DP);
        room.weight = look.pill == null ? 1 : 0;
        words.setLayoutParams(room);
        gap.setVisibility(look.pill == null ? GONE : VISIBLE);
        pill.setText(look.pill);
        pill.setVisibility(look.pill == null ? GONE : VISIBLE);
        pill.setTextColor(ink);
        pill.setBackground(new FileRows(getContext()).outline(ink));
        bar.setVisibility(look.progress < 0 ? GONE : VISIBLE);
        bar.show(look.progress, focused);
        if (indexOfChild(icon) >= 0)
        {
            icon.setTextColor(ink);
            SupernovaStyle.inkIcons(icon, ink);
        }
        for (int index = 0; index < buttons.size(); index++)
        {
            TextView button = buttons.get(index);
            boolean here = index == chosen;
            int buttonInk = here ? Color.WHITE : SupernovaStyle.FOCUS_TEXT;
            button.setVisibility(focused ? VISIBLE : GONE);
            button.setTextColor(buttonInk);
            button.setBackground(box(here ? SupernovaStyle.FOCUS_TEXT : 0x1F000000));
            SupernovaStyle.inkIcons(button, buttonInk);
        }
        if (value != null)
        {
            value.setTextColor(ink);
        }
        for (TextView arrow : arrows)
        {
            arrow.setTextColor(ink);
            arrow.setAlpha(focused || step == null ? 1f : .45f);
        }
        if (toggle != null)
        {
            toggle.setImageDrawable(StandardSwitchDrawable.snapshot(getContext(), on, focused));
        }
        setBackground(focused ? box(SupernovaStyle.FOCUS_FILL) : null);
        describe();
    }

    private void describe()
    {
        String says = shownValue() != null ? shownValue() : look.pill;
        setContentDescription(says == null ? look.name : look.name + ", " + says);
    }

    private GradientDrawable box(int colour)
    {
        return new FileRows(getContext()).box(colour);
    }

    private int dp(float size)
    {
        return SupernovaStyle.dp(getContext(), size);
    }

    /** Known progress is a bar (RULES §21): 520 × 6 px at 1080p. */
    static final class Bar extends View
    {
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private int progress;
        private boolean focused;

        Bar(Context context)
        {
            super(context);
        }

        void show(int thousandths, boolean onFocusedRow)
        {
            progress = Math.max(0, Math.min(THOUSANDTHS, thousandths));
            focused = onFocusedRow;
            invalidate();
        }

        void onRow(boolean focusedRow)
        {
            focused = focusedRow;
            invalidate();
        }

        @Override protected void onDraw(android.graphics.Canvas canvas)
        {
            float round = getHeight() / 2f;
            paint.setColor(focused ? SupernovaStyle.BAR_EMPTY_ON_FOCUS : 0x33FFFFFF);
            canvas.drawRoundRect(0, 0, getWidth(), getHeight(), round, round, paint);
            paint.setColor(focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE);
            canvas.drawRoundRect(0, 0, getWidth() * progress / (float) THOUSANDTHS, getHeight(), round, round, paint);
        }
    }

    Bar bar()
    {
        return bar;
    }
}
