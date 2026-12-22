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
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The icon picker for a Home row (page sheet HOME.md). R81 (owner, 11 Dec; `customise-home-0158-25/tv/01`): about the
 * Add a row panel's size, opening over it just under its Row name row, four icons across, about three and a half rows
 * showing (the half row says "more below"), scrolling as focus moves, with the long lists' fade and chevron (§9). Each
 * icon with its name, a tick on the current one, the white box on the focused tile. Automatic first (the first genre
 * chosen gives its icon). OK chooses and returns; Back closes.
 */
final class HomeIconPicker
{
    static final int COLUMNS = 4;
    static final String AUTOMATIC = "Automatic";
    /** R81: a tile, about 150 × 120 px at 1080p. */
    static final int TILE_WIDTH_DP = 75;
    static final int TILE_HEIGHT_DP = 60;
    /** R81: rows showing at once; the half row says there is more below. */
    static final float ROWS_SHOWN = 3.5f;
    static final int PAD_DP = 10;
    /** R81: where it opens, from the Add a row panel's top right (just under its Row name row). */
    static final int INSET_RIGHT_DP = 21;
    static final int INSET_TOP_DP = 39;

    private HomeIconPicker()
    {
    }

    static Dialog show(Context context, String current, Consumer<String> chosen)
    {
        return show(context, current, PreviewDialog.panelBehind(context), chosen);
    }

    /** {@code panel}: the panel, or the column of one, that the picker lies on top of. */
    static Dialog show(Context context, String current, android.graphics.Rect panel, Consumer<String> chosen)
    {
        Dialog dialog = PreviewDialog.create(context, "picker");
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout grid = new LinearLayout(context);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setTag("home.icon.picker");
        int pad = SupernovaStyle.dp(context, PAD_DP);
        grid.setPadding(pad, pad, pad, pad);
        grid.setClipChildren(false);
        grid.setClipToPadding(false);
        android.widget.ScrollView scroll = new FadeBands.List(context);
        scroll.setTag("home.icon.picker.scroll");
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setBackground(SupernovaStyle.glass(context));
        scroll.setClipToPadding(false);
        grid.setGravity(Gravity.CENTER_HORIZONTAL);
        scroll.addView(grid);
        List<String> names = new ArrayList<>();
        names.add(AUTOMATIC);
        for (String genre : PreviewGenres.NAMES)
        {
            names.add(genre);
        }
        String selected = current == null || current.isEmpty() ? AUTOMATIC : current;
        View focus = null;
        LinearLayout line = null;
        for (int i = 0; i < names.size(); i++)
        {
            if (i % COLUMNS == 0)
            {
                line = new LinearLayout(context);
                grid.addView(line, new LinearLayout.LayoutParams(-2, -2));
            }
            String name = names.get(i);
            View tile = tile(context, name, name.equals(selected), () -> {
                dialog.dismiss();
                chosen.accept(AUTOMATIC.equals(name) ? "" : name);
            });
            line.addView(tile, new LinearLayout.LayoutParams(SupernovaStyle.dp(context, TILE_WIDTH_DP),
                                                             SupernovaStyle.dp(context, TILE_HEIGHT_DP)));
            if (name.equals(selected))
            {
                focus = tile;
            }
        }
        // R257: opened from a row's settings, the picker lies on top of that panel, over the same spot.
        dialog.setContentView(scroll);
        dialog.show();
        Window window = dialog.getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setDimAmount(.35f);
        WindowManager.LayoutParams at = window.getAttributes();
        at.gravity = Gravity.TOP | Gravity.RIGHT;
        at.x = TvLayout.sideMargin(context) + SupernovaStyle.dp(context, INSET_RIGHT_DP);
        at.y = TvLayout.heroTop(context) + SupernovaStyle.dp(context, INSET_TOP_DP);
        at.width = width(context);
        at.height = height(context);
        if (panel != null)
        {
            at.width = Math.max(at.width, panel.width());
            at.x = context.getResources().getDisplayMetrics().widthPixels - panel.right;
            at.y = panel.top;
        }
        window.setAttributes(at);
        if (focus != null)
        {
            focus.requestFocus();
        }
        return dialog;
    }

    /** R81: four tiles across and the padding either side. */
    static int width(Context context)
    {
        return SupernovaStyle.dp(context, COLUMNS * TILE_WIDTH_DP + 2 * PAD_DP);
    }

    /** R81: three and a half rows and the top padding. */
    static int height(Context context)
    {
        return SupernovaStyle.dp(context, ROWS_SHOWN * TILE_HEIGHT_DP + PAD_DP);
    }

    private static View tile(Context context, String name, boolean current, Runnable choose)
    {
        FrameLayout tile = new FrameLayout(context);
        tile.setTag("home.icon:" + name);
        tile.setFocusable(true);
        tile.setFocusableInTouchMode(true);
        tile.setClickable(true);
        tile.setContentDescription(name + (current ? ", chosen" : ""));
        LinearLayout stack = new LinearLayout(context);
        stack.setOrientation(LinearLayout.VERTICAL);
        stack.setGravity(Gravity.CENTER);
        ImageView mark = new ImageView(context);
        Drawable icon = PreviewGenres.known(name) ? new PreviewGenres.Icon(name) : new PreviewIcon("recommendation");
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
