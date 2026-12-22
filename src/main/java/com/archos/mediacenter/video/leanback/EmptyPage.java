package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.archos.mediacenter.video.foundation.DoubleRingDrawable;

/**
 * Approved empty page (0.156 #43, mock-up suggestions/07): one calm line, why the page is empty and one useful
 * button. Rows and pages are never silently blank.
 */
final class EmptyPage
{
    final String reason;
    final String button;
    final String icon;
    final Runnable action;
    /** A quiet line under the button ("More options for your library are in Files and Settings."). */
    String note = "";

    EmptyPage(String reason, String button, String icon, Runnable action)
    {
        this.reason = reason;
        this.button = button;
        this.icon = icon;
        this.action = action;
    }

    @Override
    public String toString()
    {
        return reason + "|" + button + "|" + note;
    }

    /** Fills an empty box with the page: its icon or ring, {@code title}, the reason, the button and the note. */
    void draw(LinearLayout box, String title)
    {
        Context context = box.getContext();
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(0, dp(context, 48), 0, dp(context, 48));
        box.setTag("library.empty");
        ImageView picture = new ImageView(context);
        if ("ring".equals(icon))
        {
            // The loading ring (RULES §21): the first scan is running and nothing is found yet.
            DoubleRingDrawable ring = new DoubleRingDrawable();
            picture.setImageDrawable(ring);
            ring.start();
        }
        else
        {
            picture.setImageDrawable(new PreviewIcon(button == null ? "empty" : icon));
        }
        box.addView(picture, new LinearLayout.LayoutParams(dp(context, 26), dp(context, 26)));
        words(box, title, 21, SupernovaStyle.TEXT, 12, 6);
        if (reason.isEmpty())
        {
            box.addView(new View(context), new LinearLayout.LayoutParams(1, dp(context, 8)));
        }
        else
        {
            words(box, reason, 13, SupernovaStyle.TEXT_SECONDARY, 0, 14);
        }
        if (button == null)
        {
            return;
        }
        TextView press = TvButton.create(context, button, action, false);
        PreviewIcon.apply(press, icon, 14);
        press.setTag("library.empty.action");
        box.addView(press, new LinearLayout.LayoutParams(-2, -2));
        if (!note.isEmpty())
        {
            words(box, note, 12, SupernovaStyle.TEXT_SECONDARY, 14, 0);
        }
    }

    private static void words(LinearLayout box, String words, int size, int colour, int above, int below)
    {
        TextView view = new TextView(box.getContext());
        view.setText(words);
        view.setTextSize(size);
        view.setTextColor(colour);
        view.setGravity(Gravity.CENTER);
        view.setPadding(0, dp(box.getContext(), above), 0, dp(box.getContext(), below));
        box.addView(view);
    }

    private static int dp(Context context, int size)
    {
        return SupernovaStyle.dp(context, size);
    }
}
