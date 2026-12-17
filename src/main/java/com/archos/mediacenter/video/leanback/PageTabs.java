package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * The one tab row for pages with tabs (Files first, then Details; RULES §3–4): plain words with icons; the focused
 * tab is the white box; the open tab has a bright underline while the remote is in its content and a dull one
 * otherwise.
 * Moving along the tabs switches the page at once; Down goes to the open tab's content.
 */
public final class PageTabs extends LinearLayout
{
    public enum Underline
    {
        NONE,
        DULL,
        BRIGHT
    }

    static final int BRIGHT_LINE = 0xFFFFFFFF;
    static final int DULL_LINE = 0x59FFFFFF;

    /**
     * R27 (owner, 10 Dec 2026): one tab row for Files, Settings, Details and Search. Files' words and icons (18 sp,
     * capitals about 22 px at 1080p), the small focus box (52 px, 20 px corners), the row's box centred about 130 px
     * down (straight under the 104 px top bar), a line under the row.
     */
    /** R127 (RULES §4, measured from settings-0158-25/tv/03): words 28 px, icons 26 px, 12 px before the word. */
    public static final float TEXT_SP = 14f;
    public static final int ICON = 13;
    public static final int ICON_GAP_DP = 6;
    public static final float BOX_DP = SupernovaStyle.SMALL_BOX_HEIGHT_DP;
    public static final float CORNER_DP = SupernovaStyle.SMALL_BOX_RADIUS_DP;
    public static final float UNDERLINE_DP = 1.5f;
    /** R180 + R181: boxes in a tab row or toolbar are 16 px apart at 1080p. */
    public static final float BOX_GAP_DP = 8f;
    /** R179: the line sits 12 px under the boxes at 1080p. */
    public static final float LINE_GAP_DP = 6f;
    /**
     * R208 (owner, 17 Dec; Files 23:14:30): the open tab's underline sat 26 px under its word, at the foot of the box.
     * It now starts 52 px below the box's top at 1080p, 12 px under the letters (which end about 40 px down), on
     * every tab row: Files, Settings, Details and the player. The line under the whole row stays where it is.
     */
    public static final float UNDERLINE_TOP_DP = 26f;

    /** R208: the underline's top, measured from the top of the tab's box. */
    public static int underlineTop(Context context)
    {
        return SupernovaStyle.dp(context, UNDERLINE_TOP_DP);
    }

    /** A tab's word as on every tab row: Files' size, regular weight, its icon. */
    public static void styleWord(TextView label, String icon)
    {
        label.setTextSize(TEXT_SP);
        label.setSingleLine(true);
        label.setIncludeFontPadding(false);
        label.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        PreviewIcon.apply(label, icon, ICON);
        label.setCompoundDrawablePadding(SupernovaStyle.dp(label.getContext(), ICON_GAP_DP));
    }

    public static int boxHeight(Context context)
    {
        return SupernovaStyle.dp(context, BOX_DP);
    }

    public static int underlineHeight(Context context)
    {
        return Math.max(2, SupernovaStyle.dp(context, UNDERLINE_DP));
    }

    /** The line under the whole row, for a page that builds its own row of tabs: the one lifted-pen line (R180). */
    public static View rowLine(Context context)
    {
        return LiftedPenLine.view(context, "tabs.row-line");
    }

    /** The space between boxes in a row (R180: 16 px at 1080p). */
    public static int boxGap(Context context)
    {
        return SupernovaStyle.dp(context, BOX_GAP_DP);
    }

    /** A tab box's side padding, the same on every tab row (R127). */
    /** R127: 22 px sides at 1080p, as every small box (RULES §3). */
    public static int boxSide(Context context)
    {
        return SupernovaStyle.dp(context, 11);
    }

    /** R179: the 12 px from the bottom of the boxes to the line, at 1080p. */
    public static int lineGapUnderBoxes(Context context)
    {
        return SupernovaStyle.dp(context, LINE_GAP_DP);
    }

    /**
     * R179: what to leave between a tab row's bottom and its line so the line sits 12 px under the boxes; the
     * underline already sits right under each box and takes part of the gap.
     */
    public static int lineGap(Context context)
    {
        return Math.max(0, SupernovaStyle.dp(context, LINE_GAP_DP) - underlineHeight(context));
    }

    /**
     * A tab drawn on one TextView (Settings): the focus box in the top {@link #BOX_DP}, the open tab's underline
     * right under it, exactly where {@link PageTabs} puts its own.
     */
    public static final class Face extends android.graphics.drawable.Drawable
    {
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final int box;
        private final int line;
        private final int underlineTop;
        private final float corner;
        private final boolean focused;
        private final Underline underline;

        public Face(Context context, boolean focused, Underline underline)
        {
            box = boxHeight(context);
            line = underlineHeight(context);
            underlineTop = underlineTop(context);
            corner = SupernovaStyle.dp(context, CORNER_DP);
            this.focused = focused;
            this.underline = underline;
        }

        public boolean focused()
        {
            return focused;
        }

        public Underline underline()
        {
            return underline;
        }

        @Override
        public void draw(android.graphics.Canvas canvas)
        {
            android.graphics.Rect b = getBounds();
            if (focused)
            {
                paint.setColor(SupernovaStyle.FOCUS_FILL);
                canvas.drawRoundRect(new android.graphics.RectF(b.left, b.top, b.right, b.top + box), corner, corner,
                                     paint);
            }
            if (underline != Underline.NONE)
            {
                paint.setColor(underline == Underline.BRIGHT ? BRIGHT_LINE : DULL_LINE);
                int top = b.top + Math.min(underlineTop, box);
                canvas.drawRect(b.left, top, b.right, top + line, paint);
            }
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

    private final List<LinearLayout> tabs = new ArrayList<>();
    private final List<TextView> labels = new ArrayList<>();
    private final List<View> lines = new ArrayList<>();
    private final List<TextView> badges = new ArrayList<>();
    private final IntConsumer opened;
    private Runnable down;
    private IntConsumer reselected = index -> { };
    private int open;

    public PageTabs(Context context, String[] names, String[] icons, IntConsumer opened)
    {
        super(context);
        this.opened = opened;
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setClipChildren(false);
        setClipToPadding(false);
        for (int index = 0; index < names.length; index++)
        {
            addTab(context, index, names[index], icons[index]);
        }
        refresh();
    }

    /** Which underline a tab shows (RULES §3): only the open tab has one, bright while the remote is below it. */
    public static Underline underline(boolean isOpen, boolean focused, boolean focusInContent)
    {
        if (!isOpen || focused)
        {
            return Underline.NONE;
        }
        return focusInContent ? Underline.BRIGHT : Underline.DULL;
    }

    private void addTab(Context context, int index, String name, String icon)
    {
        LinearLayout tab = new LinearLayout(context);
        tab.setOrientation(VERTICAL);
        tab.setGravity(Gravity.CENTER_HORIZONTAL);
        tab.setFocusable(true);
        tab.setFocusableInTouchMode(true);
        tab.setTag("semantic:tabs." + index);
        tab.setContentDescription(name);
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int pad = boxSide(context);
        // R27: the small box, 52 px at 1080p (was 66 px: 6 dp above and below the word's own line).
        row.setPadding(pad, 0, pad, 0);
        row.setTag("tabs.box");
        TextView label = new TextView(context);
        label.setText(name);
        styleWord(label, icon);
        row.addView(label);
        TextView badge = new TextView(context);
        badge.setTextSize(11);
        badge.setGravity(Gravity.CENTER);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setVisibility(GONE);
        LayoutParams badgeSize = new LayoutParams(SupernovaStyle.dp(context, 18), SupernovaStyle.dp(context, 18));
        badgeSize.leftMargin = SupernovaStyle.dp(context, 6);
        row.addView(badge, badgeSize);
        tab.addView(row, new LayoutParams(-2, boxHeight(context)));
        View line = new TabLine(context);
        tab.addView(line, new LayoutParams(-1, underlineHeight(context)));
        // R208: drawn 12 px under the word, inside the box's foot; its place in the layout (and the row's line) stays.
        line.setTranslationY(Math.min(0, underlineTop(context) - boxHeight(context)));
        tab.setOnFocusChangeListener((view, hasFocus) -> {
            if (hasFocus && open != index)
            {
                select(index);
            }
            refresh();
        });
        // OK on the open tab takes it back to its start (F12); OK on another tab opens it.
        tab.setOnClickListener(view -> {
            if (open == index)
            {
                reselected.accept(index);
            }
            else
            {
                select(index);
            }
        });
        tab.setOnKeyListener((view, key, event) -> {
            if (event.getAction() == KeyEvent.ACTION_DOWN && key == KeyEvent.KEYCODE_DPAD_DOWN && down != null)
            {
                down.run();
                return true;
            }
            return false;
        });
        LayoutParams size = new LayoutParams(-2, -2);
        size.rightMargin = boxGap(context);
        addView(tab, size);
        tabs.add(tab);
        labels.add(label);
        lines.add(line);
        badges.add(badge);
    }

    /**
     * The underline under a tab. A plain full-width View would take all the width on offer inside the tab's
     * wrap-content column and push the other tabs off the row (0.157 Shield review #19); this one only takes the
     * width its tab finally gives it.
     */
    static final class TabLine extends View
    {
        TabLine(Context context)
        {
            super(context);
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec)
        {
            boolean exact = MeasureSpec.getMode(widthSpec) == MeasureSpec.EXACTLY;
            int width = exact ? MeasureSpec.getSize(widthSpec) : 0;
            setMeasuredDimension(width, getDefaultSize(getSuggestedMinimumHeight(), heightSpec));
        }
    }

    /** What OK on the tab that is already open does: return it to its start (F12). */
    public void setReselected(IntConsumer action)
    {
        reselected = action;
    }

    /**
     * Up into the tab row lands on the open tab, never the tab above the focus (F17, RULES §4): from outside the
     * row only the open tab is offered to the focus search; inside the row every tab is.
     */
    @Override
    public void addFocusables(java.util.ArrayList<View> views, int direction, int focusableMode)
    {
        View focus = getRootView() == null ? null : getRootView().findFocus();
        boolean fromOutside = focus != null && !isAncestor(this, focus);
        if (fromOutside && direction == View.FOCUS_UP && open >= 0 && open < tabs.size())
        {
            views.add(tabs.get(open));
            return;
        }
        super.addFocusables(views, direction, focusableMode);
    }

    /** Where Down goes from a tab: the open tab's first row. */
    public void setDown(Runnable action)
    {
        down = action;
    }

    public int openTab()
    {
        return open;
    }

    public void select(int index)
    {
        if (index < 0 || index >= tabs.size())
        {
            return;
        }
        open = index;
        refresh();
        opened.accept(index);
    }

    /** A count on a tab when something there needs a look; 0 hides it. */
    public void setBadge(int index, int count)
    {
        TextView badge = badges.get(index);
        badge.setText(count > 99 ? "99+" : String.valueOf(count));
        badge.setVisibility(count > 0 ? VISIBLE : GONE);
        refresh();
    }

    public View tab(int index)
    {
        return tabs.get(index);
    }

    /** Call when focus moves anywhere on the page, so the underline follows the remote. */
    public void refresh()
    {
        View focus = getRootView() == null ? null : getRootView().findFocus();
        boolean inRow = focus != null && isAncestor(this, focus);
        boolean inContent = focus != null && !inRow;
        for (int index = 0; index < tabs.size(); index++)
        {
            boolean focused = tabs.get(index).hasFocus();
            Underline style = underline(index == open, focused, inContent);
            lines.get(index).setBackgroundColor(style == Underline.BRIGHT ? BRIGHT_LINE
                : style == Underline.DULL ? DULL_LINE : Color.TRANSPARENT);
            int ink = focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE;
            labels.get(index).setTextColor(ink);
            SupernovaStyle.inkIcons(labels.get(index), ink);
            TextView badge = badges.get(index);
            badge.setTextColor(focused ? Color.WHITE : SupernovaStyle.FOCUS_TEXT);
            badge.setBackground(circle(focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE));
            View box = (View) labels.get(index).getParent();
            box.setBackground(focused ? rounded(SupernovaStyle.FOCUS_FILL) : null);
        }
    }

    private static boolean isAncestor(View parent, View child)
    {
        for (View view = child; view != null; view = view.getParent() instanceof View ? (View) view.getParent() : null)
        {
            if (view == parent)
            {
                return true;
            }
        }
        return false;
    }

    private GradientDrawable rounded(int colour)
    {
        GradientDrawable box = new GradientDrawable();
        box.setColor(colour);
        box.setCornerRadius(SupernovaStyle.dp(getContext(), CORNER_DP));
        return box;
    }

    private static GradientDrawable circle(int colour)
    {
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(colour);
        return dot;
    }
}
