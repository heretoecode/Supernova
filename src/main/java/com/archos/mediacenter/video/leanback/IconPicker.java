package com.archos.mediacenter.video.leanback;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;
import java.util.function.Consumer;

/**
 * The one icon picker (USERS_TAGS.md, `users-tags-v8/tv/17`): people, occasions and the genres under their headings,
 * five across, opening just under the row it was opened from, at the panel's width, so that row stays in view. Each
 * icon with its name, a tick on the current one, the white box on the focused tile; it scrolls with the long lists'
 * fade (§9). Automatic is first, and only for a Home row (the first genre chosen gives its icon). OK chooses and
 * returns; Back closes.
 */
public final class IconPicker
{
    static final int COLUMNS = 5;
    static final String AUTOMATIC = "Automatic";
    static final int TILE_HEIGHT_DP = 59;
    static final int PAD_DP = 7;
    /** Narrower than this, five names side by side can't be read. */
    static final int MIN_WIDTH_DP = 330;
    /** At least about three rows show, however low the row that opened it. */
    static final int MIN_HEIGHT_DP = 200;
    private static final int GAP_DP = 6;

    private IconPicker()
    {
    }

    /** From a Home row's panel: Automatic is offered ({@code ""}). {@code panel}: one column of a wider window. */
    static Dialog forRow(Context context, String current, View row, android.graphics.Rect panel,
                         Consumer<String> chosen)
    {
        return show(context, current == null || current.isEmpty() ? AUTOMATIC : current, true, row, panel,
                    name -> chosen.accept(AUTOMATIC.equals(name) ? "" : name));
    }

    /** From a user's or a tag's panel. */
    public static Dialog show(Context context, String current, View row, Consumer<String> chosen)
    {
        return show(context, current, false, row, null, chosen);
    }

    private static Dialog show(Context context, String current, boolean automatic, View row,
                               android.graphics.Rect panel, Consumer<String> chosen)
    {
        // The panel's own place, from its window; a column of a wider window is given as it stands on the screen.
        android.graphics.Rect behind = panel != null ? null : PreviewDialog.panelBehind(context);
        android.graphics.Rect over = panel != null ? panel
            : behind != null ? behind : FloatingPanel.onScreen(row.getRootView());
        int foot = foot(row, behind);
        Dialog dialog = PreviewDialog.create(context, "picker");
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        int width = Math.max(over.width(), SupernovaStyle.dp(context, MIN_WIDTH_DP));
        LinearLayout grid = new LinearLayout(context);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setTag("icon.picker");
        int pad = SupernovaStyle.dp(context, PAD_DP);
        grid.setPadding(pad, pad, pad, pad);
        grid.setClipChildren(false);
        grid.setClipToPadding(false);
        android.widget.ScrollView scroll = new FadeBands.List(context);
        scroll.setTag("icon.picker.scroll");
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setBackground(SupernovaStyle.glass(context));
        scroll.setClipToPadding(false);
        scroll.addView(grid);
        View[] focus = {null};
        int tileWidth = (width - 2 * pad) / COLUMNS;
        Consumer<String> pick = name -> {
            dialog.dismiss();
            chosen.accept(name);
        };
        if (automatic)
        {
            tiles(context, grid, List.of(AUTOMATIC), current, tileWidth, focus, pick);
        }
        for (java.util.Map.Entry<String, List<String>> group : PickerIcons.groups().entrySet())
        {
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, SupernovaStyle.dp(context, 28));
            size.topMargin = grid.getChildCount() == 0 ? 0 : SupernovaStyle.dp(context, 8);
            grid.addView(SupernovaStyle.groupHeading(context, group.getKey(), 12), size);
            tiles(context, grid, group.getValue(), current, tileWidth, focus, pick);
        }
        dialog.setContentView(scroll);
        dialog.show();
        place(context, dialog, grid, foot > 0 ? foot : over.top, over, width);
        (focus[0] != null ? focus[0] : grid.getFocusables(View.FOCUS_DOWN).get(0)).requestFocus();
        return dialog;
    }

    private static void tiles(Context context, LinearLayout grid, List<String> names, String current, int width,
                              View[] focus, Consumer<String> pick)
    {
        LinearLayout line = null;
        for (int i = 0; i < names.size(); i++)
        {
            if (i % COLUMNS == 0)
            {
                line = new LinearLayout(context);
                grid.addView(line, new LinearLayout.LayoutParams(-1, -2));
            }
            String name = names.get(i);
            View tile = tile(context, name, name.equals(current), () -> pick.accept(name));
            line.addView(tile, new LinearLayout.LayoutParams(width, SupernovaStyle.dp(context, TILE_HEIGHT_DP)));
            if (name.equals(current))
            {
                focus[0] = tile;
            }
        }
    }

    /** How far down the screen the row ends; 0 when it isn't on it. */
    private static int foot(View row, android.graphics.Rect behind)
    {
        if (behind != null)
        {
            int[] at = new int[2];
            row.getLocationInWindow(at);
            return behind.top + at[1] + row.getHeight();
        }
        android.graphics.Rect from = FloatingPanel.onScreen(row);
        return from == null ? 0 : from.bottom;
    }

    private static void place(Context context, Dialog dialog, View grid, int foot, android.graphics.Rect over,
                              int width)
    {
        Window window = dialog.getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        int screenHeight = context.getResources().getDisplayMetrics().heightPixels;
        int margin = SupernovaStyle.dp(context, 16);
        int under = foot + SupernovaStyle.dp(context, GAP_DP);
        grid.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        WindowManager.LayoutParams at = window.getAttributes();
        at.gravity = Gravity.TOP | Gravity.START;
        at.width = width;
        at.x = over.right - width;
        at.y = Math.min(under, screenHeight - margin - SupernovaStyle.dp(context, MIN_HEIGHT_DP));
        at.height = Math.min(grid.getMeasuredHeight(), screenHeight - margin - at.y);
        window.setAttributes(at);
    }

    private static View tile(Context context, String name, boolean current, Runnable choose)
    {
        FrameLayout tile = new FrameLayout(context);
        tile.setTag("icon:" + name);
        tile.setFocusable(true);
        tile.setFocusableInTouchMode(true);
        tile.setClickable(true);
        tile.setContentDescription(name + (current ? ", chosen" : ""));
        LinearLayout stack = new LinearLayout(context);
        stack.setOrientation(LinearLayout.VERTICAL);
        stack.setGravity(Gravity.CENTER);
        ImageView mark = new ImageView(context);
        Drawable icon = name.equals(AUTOMATIC) ? new PreviewIcon("recommendation") : PickerIcons.drawable(name);
        mark.setImageDrawable(icon);
        stack.addView(mark, new LinearLayout.LayoutParams(SupernovaStyle.dp(context, 20),
                                                          SupernovaStyle.dp(context, 20)));
        TextView label = new TextView(context);
        label.setText(name);
        label.setTextSize(11);
        label.setMaxLines(2);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        label.setGravity(Gravity.CENTER);
        label.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams labelSize = new LinearLayout.LayoutParams(-2, -2);
        label.setIncludeFontPadding(false);
        labelSize.topMargin = SupernovaStyle.dp(context, 6);
        stack.addView(label, labelSize);
        tile.addView(stack, new FrameLayout.LayoutParams(-1, -1));
        ImageView tick = new ImageView(context);
        tick.setImageDrawable(new PreviewIcon("check"));
        tick.setVisibility(current ? View.VISIBLE : View.GONE);
        int tickSize = SupernovaStyle.dp(context, 12);
        FrameLayout.LayoutParams tickAt = new FrameLayout.LayoutParams(tickSize, tickSize, Gravity.TOP | Gravity.END);
        tickAt.setMargins(0, SupernovaStyle.dp(context, 6), SupernovaStyle.dp(context, 6), 0);
        tile.addView(tick, tickAt);
        tile.setOnFocusChangeListener((v, focused) -> {
            GradientDrawable box = new GradientDrawable();
            box.setCornerRadius(SupernovaStyle.dp(context, 10));
            box.setColor(focused ? SupernovaStyle.FOCUS_FILL : Color.TRANSPARENT);
            tile.setBackground(box);
            int ink = focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE;
            label.setTextColor(ink);
            android.graphics.PorterDuffColorFilter tint =
                new android.graphics.PorterDuffColorFilter(ink, android.graphics.PorterDuff.Mode.SRC_IN);
            mark.getDrawable().setColorFilter(tint);
            tick.getDrawable().setColorFilter(tint);
        });
        tile.setOnClickListener(v -> choose.run());
        return tile;
    }
}
