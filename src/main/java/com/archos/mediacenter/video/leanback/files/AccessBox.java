package com.archos.mediacenter.video.leanback.files;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.leanback.onboarding.FileAccess;

import java.util.function.Consumer;

/**
 * Android keeps this device's videos from Supernova (R464, #393): one box that says so and leads to where it is
 * allowed, closed with Back like any other, and a row on Files' This Device while it stays so.
 */
public final class AccessBox
{
    public static final String WORDS = "Supernova isn't allowed to see the videos on this device";
    /** Short enough for a row, whose names end "…". */
    static final String ROW = "No access to this device's videos";
    static final String ROW_LINE = "Press OK to allow it in Android's settings";
    private static final int WIDTH_DP = 431;
    private static final int PAD_DP = 18;

    private final Context context;

    private AccessBox(Context context)
    {
        this.context = context;
    }

    /** {@code gone} hears true when the box goes by Allow access, false by Not now or Back. */
    public static Dialog show(Activity activity, Consumer<Boolean> gone)
    {
        return new AccessBox(activity).build(activity, gone);
    }

    /**
     * Opens something on this device, or asks for the access it needs first (ONBOARDING.md `02`, Not now), whether
     * Android's question was answered No, never came, or the access was taken away since.
     */
    static void before(Context context, Runnable open)
    {
        Activity activity = activity(context);
        if (activity == null || FileAccess.canSeeVideos(context))
        {
            open.run();
            return;
        }
        show(activity, allowing -> { });
    }

    /** The sentence at the top of This Device; true when it is there. */
    static boolean row(LinearLayout column, FileRows rows)
    {
        Context context = column.getContext();
        if (!FileAccess.refused(context))
        {
            return false;
        }
        rows.row(column, "shield", ROW, ROW_LINE, null, () -> {
            Activity activity = activity(context);
            if (activity != null)
            {
                FileAccess.allow(activity);
            }
        }, true);
        return true;
    }

    private Dialog build(Activity activity, Consumer<Boolean> gone)
    {
        Dialog dialog = PreviewDialog.create(context, "dialog");
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setTag("access.box");
        panel.setPadding(dp(PAD_DP), dp(PAD_DP), dp(PAD_DP), dp(16));
        panel.setBackground(SupernovaStyle.glass(context));
        TextView heading = text(WORDS, 16, Color.WHITE);
        heading.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        panel.addView(heading);
        TextView how = text(FileAccess.how(context), 12, SupernovaStyle.TEXT_SECONDARY);
        how.setLineSpacing(dp(4), 1f);
        panel.addView(how, under(7));
        boolean[] allowing = {false};
        LinearLayout buttons = new LinearLayout(context);
        TextView allow = button("Allow access", "shield", () -> {
            allowing[0] = true;
            dialog.dismiss();
            FileAccess.allow(activity);
        });
        allow.setTag("access.allow");
        buttons.addView(allow);
        TextView later = button("Not now", "skip", dialog::dismiss);
        later.setTag("access.later");
        LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(-2, -2);
        gap.leftMargin = dp(5);
        buttons.addView(later, gap);
        panel.addView(buttons, under(PAD_DP));
        dialog.setContentView(panel);
        dialog.setOnDismissListener(closed -> gone.accept(allowing[0]));
        Window window = dialog.getWindow();
        if (window != null)
        {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setGravity(Gravity.CENTER);
            window.setLayout(dp(WIDTH_DP), -2);
        }
        dialog.show();
        allow.requestFocus();
        return dialog;
    }

    private TextView button(String label, String icon, Runnable run)
    {
        TextView button = text(label, 12, Color.WHITE);
        button.setFocusable(true);
        button.setFocusableInTouchMode(true);
        button.setGravity(Gravity.CENTER);
        button.setMinimumHeight(dp(26));
        button.setPadding(dp(12), 0, dp(12), 0);
        button.setCompoundDrawablePadding(dp(6));
        SupernovaStyle.applyButton(button, SupernovaStyle.Surface.PANEL);
        PreviewIcon.apply(button, icon, 12);
        button.setOnClickListener(view -> run.run());
        return button;
    }

    private TextView text(CharSequence words, int size, int colour)
    {
        TextView text = new TextView(context);
        text.setText(words);
        text.setTextSize(size);
        text.setTextColor(colour);
        text.setIncludeFontPadding(false);
        return text;
    }

    private LinearLayout.LayoutParams under(int topDp)
    {
        LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(-1, -2);
        at.topMargin = dp(topDp);
        return at;
    }

    private int dp(float value)
    {
        return SupernovaStyle.dp(context, value);
    }

    private static Activity activity(Context context)
    {
        Context at = context;
        while (at instanceof ContextWrapper && !(at instanceof Activity))
        {
            at = ((ContextWrapper) at).getBaseContext();
        }
        return at instanceof Activity ? (Activity) at : null;
    }
}
