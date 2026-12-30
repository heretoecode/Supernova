package com.archos.mediacenter.video.leanback;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.function.Consumer;

/**
 * An instant action's notice with Undo (RULES §7b, `rows-captions/tv/21`), instead of "are you sure?": at the foot of
 * the screen, the icon of what it was, what happened to it and, where there is more to say, a quieter line under it.
 * <b>Understood</b> has the remote, so an accidental OK never undoes anything; then Undo. A thin line along the foot
 * runs down while the notice is shown. Back closes it too, and the remote returns to the page.
 */
public final class UndoNotice
{
    static final long SHOWN_MS = 6000;
    /** The widest a notice may be: 90% of the screen, centred, so it stays inside the TV's safe area. */
    static final float MAX_SHARE = 0.9f;
    /** A page that closed is followed by the page behind it at once, or not at all. */
    private static final long BEHIND_MS = 3000;

    /** What a page that closed has to tell on the page behind it, and since when. */
    private static Consumer<Activity> waiting;
    private static long waitingSince;

    private final Context context;
    private final Dialog dialog;
    private final LinearLayout buttons;
    private boolean undone;

    private UndoNotice(Context context)
    {
        this.context = context;
        dialog = PreviewDialog.create(context, "notice");
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        buttons = new LinearLayout(context);
    }

    /** "Greenwood removed from your library". */
    public static Dialog show(Context context, String icon, String message, Runnable undo)
    {
        return started(context, icon, message, null, undo, null);
    }

    /** With a line on what follows from it, or where to follow it: "Follow it in Files › Transfers". */
    public static Dialog started(Context context, String icon, String message, String more, Runnable undo)
    {
        return started(context, icon, message, more, undo, null);
    }

    /** {@code stays}: run once the notice has gone and Undo wasn't pressed; null when there is nothing left to do. */
    public static Dialog started(Context context, String icon, String message, String more, Runnable undo,
                                 Runnable stays)
    {
        return new UndoNotice(context).show(icon, message, more, undo, stays);
    }

    /** With something else worth doing after Undo (P9: "Reset watch status"). */
    public static Dialog offering(Context context, String icon, String message, Runnable undo, String label,
                                  String labelIcon, Runnable run)
    {
        UndoNotice notice = new UndoNotice(context);
        notice.button("undo.notice.second", label, labelIcon, () -> {
            notice.dialog.dismiss();
            run.run();
        });
        return notice.show(icon, message, null, undo, null);
    }

    /**
     * For a page that closes with the action: its own notice would close with it, so the page it was opened from shows
     * it as it comes back.
     */
    public static void onThePageBehind(Consumer<Activity> notice)
    {
        waiting = notice;
        waitingSince = SystemClock.elapsedRealtime();
    }

    /** From {@link PageInFront}. */
    static void arrived(Activity page)
    {
        Consumer<Activity> notice = waiting;
        waiting = null;
        if (notice == null || SystemClock.elapsedRealtime() - waitingSince > BEHIND_MS)
        {
            return;
        }
        page.getWindow().getDecorView().post(() -> {
            if (!page.isFinishing() && !page.isDestroyed())
            {
                notice.accept(page);
            }
        });
    }

    private Dialog show(String icon, String message, String more, Runnable undo, Runnable stays)
    {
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
        View back = button("undo.notice.undo", "Undo", "restart", () -> {
            undone = true;
            dialog.dismiss();
            undo.run();
        });
        View understood = button("undo.notice.understood", "Understood", null, dialog::dismiss);
        dialog.setOnDismissListener(gone -> {
            if (!undone && stays != null)
            {
                stays.run();
            }
        });
        int free = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        buttons.measure(free, free);
        int most = Math.round(context.getResources().getDisplayMetrics().widthPixels * MAX_SHARE);
        LinearLayout.LayoutParams between = new LinearLayout.LayoutParams(-2, -2);
        between.leftMargin = pad;
        between.rightMargin = pad * 3;
        line.addView(words(message, more, most - size - pad * 6 - buttons.getMeasuredWidth()), between);
        line.addView(buttons);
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
        box.measure(free, free);
        atTheFoot(dialog, context, box.getMeasuredWidth());
        understood.requestFocus();
        left.setPivotX(0);
        left.animate().scaleX(0).setDuration(SHOWN_MS).setInterpolator(new LinearInterpolator());
        box.postDelayed(() -> {
            if (dialog.isShowing())
            {
                dialog.dismiss();
            }
        }, SHOWN_MS);
        return dialog;
    }

    /** What happened, a long title shortened in it with "…" and its ending always whole (R25); under it, more. */
    private View words(String message, String more, int room)
    {
        LinearLayout words = new LinearLayout(context);
        words.setOrientation(LinearLayout.VERTICAL);
        String[] parts = split(message);
        TextView title = text("undo.notice.title", parts[0], 14, Color.WHITE);
        title.setTypeface(SupernovaStyle.LABEL);
        TextView ending = text("undo.notice.ending", parts[1], 14, Color.WHITE);
        ending.setTypeface(SupernovaStyle.LABEL);
        ending.setMaxWidth(room);
        int free = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        ending.measure(free, free);
        title.setMaxWidth(room - ending.getMeasuredWidth());
        LinearLayout first = new LinearLayout(context);
        first.addView(title);
        first.addView(ending);
        words.addView(first);
        if (more != null)
        {
            TextView second = text("undo.notice.more", more, 11, SupernovaStyle.TEXT_SECONDARY);
            second.setMaxWidth(room);
            words.addView(second);
        }
        return words;
    }

    private TextView text(String tag, String words, int size, int colour)
    {
        TextView text = new TextView(context);
        text.setTag(tag);
        text.setText(words);
        text.setTextColor(colour);
        text.setTextSize(size);
        text.setSingleLine(true);
        text.setEllipsize(TextUtils.TruncateAt.END);
        return text;
    }

    /** A button in the 66 px shape (RULES §3), before those already there. */
    private View button(String tag, String label, String icon, Runnable run)
    {
        TextView button = text(tag, label, 13, Color.WHITE);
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
        LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(-2, -2);
        if (buttons.getChildCount() > 0)
        {
            place.rightMargin = SupernovaStyle.dp(context, 10);
        }
        buttons.addView(button, 0, place);
        return button;
    }

    /**
     * As wide as its words and buttons, measured. Left to itself, a window first tries Android's own dialog width, and
     * what is last in the line shrinks to fit it: "U…" for Undo, and a white box with no word (#330).
     */
    private static void atTheFoot(Dialog dialog, Context context, int width)
    {
        Window window = dialog.getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        WindowManager.LayoutParams at = window.getAttributes();
        at.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        at.y = SupernovaStyle.dp(context, 28);
        at.width = width;
        at.height = WindowManager.LayoutParams.WRAP_CONTENT;
        window.setAttributes(at);
    }

    /** Words that follow the title and always stay whole (R25: "removed from Continue Watching"). */
    private static final String[] KEPT_ENDINGS = {
        " removed",
        " excluded",
        " included",
        " deleted",
        " will be copied to ",
        " won't be copied",
        " stay where they are",
        " to this device",
        " is off",
        " is on again",
    };

    /** Splits a notice into the title, which may be shortened, and the ending that always stays whole. */
    static String[] split(String message)
    {
        int cut = -1;
        for (String ending : KEPT_ENDINGS)
        {
            // The last one: a title may hold such words itself.
            int at = message.lastIndexOf(ending);
            if (at > 0 && (cut < 0 || at < cut))
            {
                cut = at;
            }
        }
        return cut < 0 ? new String[] {message, ""}
                       : new String[] {message.substring(0, cut), message.substring(cut)};
    }
}
