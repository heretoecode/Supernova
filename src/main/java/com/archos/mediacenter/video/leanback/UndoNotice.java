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
        line.addView(mark, new LinearLayout.LayoutParams(SupernovaStyle.dp(context, 16), SupernovaStyle.dp(context, 16)));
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
        Window window = dialog.getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        WindowManager.LayoutParams at = window.getAttributes();
        at.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        at.y = SupernovaStyle.dp(context, 28);
        at.width = WindowManager.LayoutParams.WRAP_CONTENT;
        at.height = WindowManager.LayoutParams.WRAP_CONTENT;
        window.setAttributes(at);
        button.requestFocus();
        line.postDelayed(() -> {
            if (dialog.isShowing())
            {
                dialog.dismiss();
            }
        }, SHOWN_MS);
        return dialog;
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
