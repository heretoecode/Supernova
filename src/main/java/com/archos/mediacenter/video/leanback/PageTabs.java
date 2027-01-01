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
 * tab is the white box; the open tab wears the top bar's soft grey box while the remote is elsewhere.
 * Moving along the tabs switches the page at once; Down goes to the open tab's content.
 */
public final class PageTabs extends LinearLayout
{
    /** The open tab's (and the open page's) soft grey box while the remote is elsewhere: white at 16%. */
    public static final int OPEN_BOX = 0x29FFFFFF;
    /** The faded word in it: white at 72%. */
    public static final int OPEN_INK = 0xB8FFFFFF;
    /** The other tabs' words. */
    public static final int CLOSED_INK = 0xFF9AA4B6;

    /**
     * R27 (owner, 10 Dec 2026): one tab row for Files, Settings, Details and Search. Files' words and icons (18 sp,
     * capitals about 22 px at 1080p), the small focus box (52 px, 20 px corners), its place (TOP_DP) and a line
     * under the row.
     */
    /** R127 (RULES §4, measured from settings-0158-25/tv/03): words 28 px, icons 26 px, 12 px before the word. */
    public static final float TEXT_SP = 14f;
    public static final int ICON = 13;
    public static final int ICON_GAP_DP = 6;
    public static final float BOX_DP = SupernovaStyle.SMALL_BOX_HEIGHT_DP;
    public static final float CORNER_DP = SupernovaStyle.SMALL_BOX_RADIUS_DP;
    /** R180 + R181: boxes in a tab row or toolbar are 16 px apart at 1080p. */
    public static final float BOX_GAP_DP = 8f;
    /** #382 (owner, 1 Jan 2027): on Files and Settings the boxes start at 116 px at 1080p, 12 px under the top bar. */
    public static final float TOP_DP = 6f;
    /** R179: the line sits 12 px under the boxes at 1080p. */
    public static final float LINE_GAP_DP = 6f;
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

    public static int top(Context context)
    {
        return SupernovaStyle.dp(context, TOP_DP);
    }

    public static int boxHeight(Context context)
    {
        return SupernovaStyle.dp(context, BOX_DP);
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
    public static int lineGap(Context context)
    {
        return SupernovaStyle.dp(context, LINE_GAP_DP);
    }

    /**
     * #321 (owner, 27 Dec 2026; mock-up tab-grey-box/02; RULES §3): the one look of a tab, on every tab row and in the
     * top bar. White where the remote is, soft grey for the open one while the remote is elsewhere, above it or below;
     * null for the rest. Never an underline.
     */
    public static GradientDrawable box(Context context, boolean focused, boolean isOpen)
    {
        if (!focused && !isOpen)
        {
            return null;
        }
        GradientDrawable box = new GradientDrawable();
        box.setColor(focused ? SupernovaStyle.FOCUS_FILL : OPEN_BOX);
        box.setCornerRadius(SupernovaStyle.dp(context, CORNER_DP));
        return box;
    }

    /** A tab's word and icon: ink in the white box, faded in the grey one, soft grey-blue otherwise (RULES §4). */
    public static int ink(boolean focused, boolean isOpen)
    {
        return focused ? SupernovaStyle.FOCUS_TEXT : isOpen ? OPEN_INK : CLOSED_INK;
    }

    private final List<LinearLayout> tabs = new ArrayList<>();
    private final List<TextView> labels = new ArrayList<>();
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
        badges.add(badge);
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

    /** Call when focus moves anywhere on the page, so the boxes follow the remote. */
    public void refresh()
    {
        for (int index = 0; index < tabs.size(); index++)
        {
            boolean focused = tabs.get(index).hasFocus();
            int ink = ink(focused, index == open);
            labels.get(index).setTextColor(ink);
            SupernovaStyle.inkIcons(labels.get(index), ink);
            TextView badge = badges.get(index);
            badge.setTextColor(focused ? Color.WHITE : SupernovaStyle.FOCUS_TEXT);
            badge.setBackground(circle(focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE));
            View box = (View) labels.get(index).getParent();
            box.setBackground(box(getContext(), focused, index == open));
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

    private static GradientDrawable circle(int colour)
    {
        GradientDrawable dot = new GradientDrawable();
        dot.setShape(GradientDrawable.OVAL);
        dot.setColor(colour);
        return dot;
    }
}
