package com.archos.mediacenter.video.leanback;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * An instant action's notice with Undo (RULES §7: "Undo notice instead of are you sure?"): one line at the foot of
 * the screen, the Undo button focused, gone by itself after a few seconds; Back closes it and focus returns to the
 * item you pressed.
 */
public final class UndoNotice
{
    static final long SHOWN_MS = 6000;

    private UndoNotice()
    {
    }

    public static Dialog show(Context context, String message, Runnable undo)
    {
        return show(context, message, undo, null, null, null);
    }

    /**
     * The notice with a second button after Undo (P9: "Undo · Reset watch status"); with a null label it is the plain
     * notice. The second button also closes the notice.
     */
    public static Dialog show(Context context, String message, Runnable undo, String secondLabel, String secondIcon,
                              Runnable second)
    {
        Dialog dialog = PreviewDialog.create(context, "notice");
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout line = new LinearLayout(context);
        line.setTag("undo.notice");
        line.setGravity(Gravity.CENTER_VERTICAL);
        int pad = SupernovaStyle.dp(context, 10);
        line.setPadding(pad + pad / 2, pad / 2, pad / 2, pad / 2);
        line.setBackground(SupernovaStyle.glass(context));
        ImageView mark = new ImageView(context);
        mark.setImageDrawable(new PreviewIcon("check"));
        int markSize = SupernovaStyle.dp(context, 16);
        line.addView(mark, new LinearLayout.LayoutParams(markSize, markSize));
        String[] parts = split(message);
        TextView words = new TextView(context);
        words.setTag("undo.notice.title");
        words.setText(parts[0]);
        words.setTextColor(Color.WHITE);
        words.setTextSize(14);
        words.setSingleLine(true);
        words.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams wordsSize = new LinearLayout.LayoutParams(-2, -2);
        wordsSize.leftMargin = pad;
        line.addView(words, wordsSize);
        TextView rest = new TextView(context);
        rest.setTag("undo.notice.rest");
        rest.setText(parts[1]);
        rest.setTextColor(Color.WHITE);
        rest.setTextSize(14);
        rest.setSingleLine(true);
        LinearLayout.LayoutParams restSize = new LinearLayout.LayoutParams(-2, -2);
        restSize.rightMargin = pad * 2;
        line.addView(rest, restSize);
        TextView button = TvButton.create(context, "Undo", () -> {
            dialog.dismiss();
            undo.run();
        }, false);
        PreviewIcon.apply(button, "history", 14);
        button.setTag("undo.notice.undo");
        line.addView(button, new LinearLayout.LayoutParams(-2, -2));
        if (secondLabel != null && second != null)
        {
            TextView other = TvButton.create(context, secondLabel, () -> {
                dialog.dismiss();
                second.run();
            }, false);
            PreviewIcon.apply(other, secondIcon, 14);
            other.setTag("undo.notice.second");
            LinearLayout.LayoutParams otherSize = new LinearLayout.LayoutParams(-2, -2);
            otherSize.leftMargin = pad;
            line.addView(other, otherSize);
        }
        fitTitle(context, line, words);
        dialog.setContentView(line);
        dialog.show();
        atTheFoot(dialog, context);
        button.requestFocus();
        line.postDelayed(() -> {
            if (dialog.isShowing())
            {
                dialog.dismiss();
            }
        }, SHOWN_MS);
        return dialog;
    }

    /**
     * RULES §7b's notice (`transfers-v6/tv/02`) for something that goes on by itself: its icon, what happens, a
     * quieter line on where to follow it; <b>Understood</b> has focus, so an accidental OK never undoes it; Undo; and
     * a thin line along the foot that runs down while it is shown.
     */
    public static Dialog started(Context context, String icon, String title, String second, Runnable undo)
    {
        return started(context, icon, title, second, undo, null);
    }

    /** {@code stays}: run once the notice has gone and Undo wasn't pressed; null when there is nothing left to do. */
    public static Dialog started(Context context, String icon, String title, String second, Runnable undo,
                                 Runnable stays)
    {
        boolean[] undone = {false};
        Dialog dialog = PreviewDialog.create(context, "notice");
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(context);
        box.setTag("undo.notice");
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = SupernovaStyle.dp(context, 13);
        box.setPadding(pad, SupernovaStyle.dp(context, 11), pad, SupernovaStyle.dp(context, 6));
        box.setBackground(SupernovaStyle.glass(context));
        LinearLayout line = new LinearLayout(context);
        line.setGravity(Gravity.CENTER_VERTICAL);
        ImageView mark = new ImageView(context);
        mark.setImageDrawable(PreviewIcon.of(icon));
        int size = SupernovaStyle.dp(context, 16);
        line.addView(mark, new LinearLayout.LayoutParams(size, size));
        LinearLayout words = new LinearLayout(context);
        words.setOrientation(LinearLayout.VERTICAL);
        TextView name = words(context, title, 14, Color.WHITE);
        name.setTag("undo.notice.title");
        name.setTypeface(SupernovaStyle.LABEL);
        words.addView(name);
        TextView more = words(context, second, 11, SupernovaStyle.TEXT_SECONDARY);
        more.setTag("undo.notice.rest");
        words.addView(more);
        LinearLayout.LayoutParams between = new LinearLayout.LayoutParams(-2, -2);
        between.leftMargin = pad;
        between.rightMargin = pad * 3;
        line.addView(words, between);
        TextView understood = action(context, "Understood", null, dialog::dismiss);
        understood.setTag("undo.notice.understood");
        TextView back = action(context, "Undo", "restart", () -> {
            undone[0] = true;
            dialog.dismiss();
            undo.run();
        });
        back.setTag("undo.notice.undo");
        dialog.setOnDismissListener(gone -> {
            if (!undone[0] && stays != null)
            {
                stays.run();
            }
        });
        line.addView(understood);
        LinearLayout.LayoutParams beside = new LinearLayout.LayoutParams(-2, -2);
        beside.leftMargin = SupernovaStyle.dp(context, 10);
        line.addView(back, beside);
        int free = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        understood.measure(free, free);
        back.measure(free, free);
        int taken = size + pad * 7 + understood.getMeasuredWidth() + back.getMeasuredWidth();
        int room = Math.round(context.getResources().getDisplayMetrics().widthPixels * MAX_SHARE) - taken;
        name.setMaxWidth(room);
        more.setMaxWidth(room);
        // As wide as its words and buttons: the line that runs down must not stretch it across the screen.
        box.addView(line, new LinearLayout.LayoutParams(-2, -2));
        View left = new View(context);
        left.setTag("undo.notice.time");
        left.setBackgroundColor(Color.WHITE);
        LinearLayout.LayoutParams foot = new LinearLayout.LayoutParams(-1, SupernovaStyle.dp(context, 1.5f));
        foot.topMargin = SupernovaStyle.dp(context, 8);
        box.addView(left, foot);
        dialog.setContentView(box);
        dialog.show();
        atTheFoot(dialog, context);
        understood.requestFocus();
        left.setPivotX(0);
        left.animate().scaleX(0).setDuration(SHOWN_MS).setInterpolator(new android.view.animation.LinearInterpolator());
        box.postDelayed(() -> {
            if (dialog.isShowing())
            {
                dialog.dismiss();
            }
        }, SHOWN_MS);
        return dialog;
    }

    private static TextView words(Context context, String text, int size, int colour)
    {
        TextView words = new TextView(context);
        words.setText(text);
        words.setTextColor(colour);
        words.setTextSize(size);
        words.setSingleLine(true);
        words.setEllipsize(TextUtils.TruncateAt.END);
        return words;
    }

    /** A button in the 66 px shape (RULES §3). */
    private static TextView action(Context context, String label, String icon, Runnable run)
    {
        TextView button = words(context, label, 13, Color.WHITE);
        button.setFocusable(true);
        button.setFocusableInTouchMode(true);
        button.setGravity(Gravity.CENTER);
        SupernovaStyle.applyButton(button, SupernovaStyle.Surface.PANEL);
        // Plain at rest: the only box is where the remote is (RULES §3).
        SupernovaStyle.applyPlainButton(button);
        int side = SupernovaStyle.dp(context, SupernovaStyle.SMALL_BOX_SIDE_DP);
        button.setPadding(side, 0, side, 0);
        button.setHeight(SupernovaStyle.dp(context, SupernovaStyle.SMALL_BOX_HEIGHT_DP));
        if (icon != null)
        {
            PreviewIcon.apply(button, icon, 14);
        }
        button.setOnClickListener(pressed -> run.run());
        return button;
    }

    private static void atTheFoot(Dialog dialog, Context context)
    {
        Window window = dialog.getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        WindowManager.LayoutParams at = window.getAttributes();
        at.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        at.y = SupernovaStyle.dp(context, 28);
        at.width = WindowManager.LayoutParams.WRAP_CONTENT;
        at.height = WindowManager.LayoutParams.WRAP_CONTENT;
        window.setAttributes(at);
    }

    /** Words that follow the title and always stay whole (R25: "removed from Continue Watching"). */
    static final String[] KEPT_ENDINGS = {
        " removed from ",
        " excluded from ",
        " added to ",
        " marked as ",
        " hidden from ",
        " moved to ",
    };

    /** The widest a notice may be: 90% of the screen, centred, so it stays inside the TV's safe area. */
    static final float MAX_SHARE = 0.9f;

    /** Splits a notice into the title, which may be shortened, and the ending that always stays whole. */
    static String[] split(String message)
    {
        String text = message == null ? "" : message;
        int cut = -1;
        for (String ending : KEPT_ENDINGS)
        {
            int at = text.indexOf(ending);
            if (at > 0 && (cut < 0 || at < cut))
            {
                cut = at;
            }
        }
        if (cut < 0)
        {
            return new String[] {text, ""};
        }
        return new String[] {text.substring(0, cut), text.substring(cut)};
    }

    /**
     * R25: the buttons and the kept ending are measured first and never shrink; the title gets what is left of 90% of
     * the screen width and is shortened with "…" when it does not fit.
     */
    static void fitTitle(Context context, LinearLayout line, TextView title)
    {
        int screen = context.getResources().getDisplayMetrics().widthPixels;
        int limit = Math.round(screen * MAX_SHARE);
        int free = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        int others = line.getPaddingLeft() + line.getPaddingRight();
        for (int i = 0; i < line.getChildCount(); i++)
        {
            View child = line.getChildAt(i);
            LinearLayout.LayoutParams size = (LinearLayout.LayoutParams)child.getLayoutParams();
            others += size.leftMargin + size.rightMargin;
            if (child == title)
            {
                continue;
            }
            // R25: a piece with a fixed size (the tick) counts at that size, not its drawable's.
            int across = size.width > 0 ? View.MeasureSpec.makeMeasureSpec(size.width, View.MeasureSpec.EXACTLY)
                                        : free;
            child.measure(across, free);
            int width = child.getMeasuredWidth();
            child.setMinimumWidth(width);
            if (child instanceof TextView)
            {
                ((TextView)child).setMinWidth(width);
            }
            others += width;
        }
        title.setMaxWidth(Math.max(0, limit - others));
    }
}
