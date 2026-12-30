package com.archos.mediacenter.video.leanback;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * A question asked as play is pressed (`transfers-v6/tv/06`, `users-tags-v8/tv/14`): what is so, a quieter line, and
 * the answers side by side with the gentle one focused, in the middle of the dimmed page. Back plays nothing.
 */
public final class PlayQuestion
{
    /** The space between two answers on the mock-ups. */
    private static final int BESIDE_DP = 7;
    private final Context context;
    private final Dialog dialog;
    private final LinearLayout panel;
    private final LinearLayout buttons;
    private int focused;

    public PlayQuestion(Context context, String tag, String heading, String line, String second)
    {
        this.context = context;
        dialog = PreviewDialog.create(context, "dialog");
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        panel = new LinearLayout(context);
        panel.setTag(tag);
        panel.setOrientation(LinearLayout.VERTICAL);
        int side = SupernovaStyle.dp(context, 20);
        panel.setPadding(side, side, side, side);
        panel.setBackground(SupernovaStyle.glass(context));
        TextView title = text(context, heading, 18, Color.WHITE);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        // #307: as much room over the heading's capitals as under the buttons' boxes; the line's own space above the
        // capitals counts.
        android.graphics.Rect capital = new android.graphics.Rect();
        title.getPaint().getTextBounds("H", 0, 1, capital);
        title.setIncludeFontPadding(false);
        int above = Math.round(-title.getPaint().getFontMetrics().ascent) + capital.top;
        panel.setPadding(side, side - above, side, side);
        panel.addView(title);
        panel.addView(text(context, line, 13.5f, Color.WHITE), under(context, 10));
        panel.addView(text(context, second, 11.5f, SupernovaStyle.TEXT_SECONDARY), under(context, 3));
        buttons = new LinearLayout(context);
    }

    /** One answer; the first one given has the focus, unless {@link #focusOn} says otherwise. */
    public PlayQuestion answer(String tag, String label, String icon, Runnable run)
    {
        TextView button = button(context, label, icon, () -> {
            dialog.dismiss();
            run.run();
        });
        button.setTag(tag);
        LinearLayout.LayoutParams beside = new LinearLayout.LayoutParams(-2, -2);
        beside.leftMargin = buttons.getChildCount() == 0 ? 0 : SupernovaStyle.dp(context, BESIDE_DP);
        buttons.addView(button, beside);
        return this;
    }

    /** The answer that has the focus, where the gentle one isn't the first. */
    public PlayQuestion focusOn(int answer)
    {
        focused = answer;
        return this;
    }

    public Dialog show(int widthDp)
    {
        LinearLayout.LayoutParams at = under(context, 13);
        // The first button's box starts a little outside the words, as drawn, and is not cut off there.
        at.leftMargin = -SupernovaStyle.dp(context, BESIDE_DP);
        panel.setClipToPadding(false);
        panel.addView(buttons, at);
        dialog.setContentView(panel);
        Window window = dialog.getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.setGravity(Gravity.CENTER);
        buttons.measure(0, 0);
        int needed = buttons.getMeasuredWidth() + panel.getPaddingLeft() + panel.getPaddingRight();
        window.setLayout(Math.max(SupernovaStyle.dp(context, widthDp), needed), -2);
        dialog.show();
        buttons.getChildAt(focused).requestFocus();
        return dialog;
    }

    private static TextView text(Context context, String words, float size, int colour)
    {
        TextView text = new TextView(context);
        text.setText(words);
        text.setTextSize(size);
        text.setTextColor(colour);
        return text;
    }

    private static TextView button(Context context, String label, String icon, Runnable run)
    {
        TextView button = text(context, label, 13, Color.WHITE);
        button.setFocusable(true);
        button.setFocusableInTouchMode(true);
        button.setSingleLine(true);
        SupernovaStyle.applyButton(button, SupernovaStyle.Surface.PANEL);
        // Plain at rest: the only box is where the remote is (RULES §3).
        SupernovaStyle.applyPlainButton(button);
        SupernovaStyle.smallBox(button);
        PreviewIcon.apply(button, icon, 14);
        button.setOnClickListener(pressed -> run.run());
        return button;
    }

    private static LinearLayout.LayoutParams under(Context context, int dp)
    {
        LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(-2, -2);
        at.topMargin = SupernovaStyle.dp(context, dp);
        return at;
    }
}
