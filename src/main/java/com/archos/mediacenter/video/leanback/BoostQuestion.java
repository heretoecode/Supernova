package com.archos.mediacenter.video.leanback;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.archos.mediacenter.video.transfers.Transfers;

/**
 * Play pressed while boosted copies run flat out (TRANSFERS.md, `transfers-v6/tv/06`): slow them for as long as this
 * is watched (focused), or keep the boost. Either way it plays; Back plays nothing.
 */
public final class BoostQuestion
{
    private static final int WIDTH_DP = 490;

    private BoostQuestion()
    {
    }

    /** Asks and plays; false when nothing is boosted and there is nothing to ask. */
    public static boolean asked(Context context, Runnable play)
    {
        Transfers copies = Transfers.of(context);
        if (!copies.asksBeforePlaying())
        {
            return false;
        }
        show(context, slow -> {
            copies.slowForThisWatch(slow);
            play.run();
        });
        return true;
    }

    static Dialog show(Context context, java.util.function.Consumer<Boolean> slow)
    {
        Dialog dialog = PreviewDialog.create(context, "dialog");
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel = new LinearLayout(context);
        panel.setTag("boost.question");
        panel.setOrientation(LinearLayout.VERTICAL);
        int side = SupernovaStyle.dp(context, 20);
        panel.setPadding(side, side, side, SupernovaStyle.dp(context, 14));
        panel.setBackground(SupernovaStyle.glass(context));
        TextView heading = text(context, "Boost is on", 18, Color.WHITE);
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        panel.addView(heading);
        panel.addView(text(context, "Copies are running at full speed, so playback may stutter.", 13.5f, Color.WHITE),
                      under(context, 10));
        panel.addView(text(context, "Boost picks up again when you stop watching.", 11.5f,
                           SupernovaStyle.TEXT_SECONDARY), under(context, 3));
        LinearLayout buttons = new LinearLayout(context);
        TextView gentle = button(context, "Slow copies while I watch", "gauge", () -> {
            dialog.dismiss();
            slow.accept(true);
        });
        gentle.setTag("boost.slow");
        TextView keep = button(context, "Keep boost", "bolt", () -> {
            dialog.dismiss();
            slow.accept(false);
        });
        keep.setTag("boost.keep");
        buttons.addView(gentle);
        LinearLayout.LayoutParams beside = new LinearLayout.LayoutParams(-2, -2);
        beside.leftMargin = SupernovaStyle.dp(context, 7);
        buttons.addView(keep, beside);
        LinearLayout.LayoutParams at = under(context, 13);
        // The first button's box starts a little outside the words, as drawn, and is not cut off there.
        at.leftMargin = -SupernovaStyle.dp(context, 7);
        panel.setClipToPadding(false);
        panel.addView(buttons, at);
        dialog.setContentView(panel);
        Window window = dialog.getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.setGravity(Gravity.CENTER);
        window.setLayout(SupernovaStyle.dp(context, WIDTH_DP), -2);
        dialog.show();
        gentle.requestFocus();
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
        button.setGravity(Gravity.CENTER);
        button.setSingleLine(true);
        SupernovaStyle.applyButton(button, SupernovaStyle.Surface.PANEL);
        // Plain at rest: the only box is where the remote is (RULES §3).
        SupernovaStyle.applyPlainButton(button);
        int side = SupernovaStyle.dp(context, SupernovaStyle.SMALL_BOX_SIDE_DP);
        button.setPadding(side, 0, side, 0);
        button.setHeight(SupernovaStyle.dp(context, SupernovaStyle.SMALL_BOX_HEIGHT_DP));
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
