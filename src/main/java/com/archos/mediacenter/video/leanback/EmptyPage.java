package com.archos.mediacenter.video.leanback;

import android.annotation.SuppressLint;
import android.content.Context;
import android.text.Layout;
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
    /** The icon above the words where it isn't the button's. */
    private String picture;
    /** Nothing else is on the page, so the words stand in its middle (`library-pages/34`). */
    private boolean whole;

    EmptyPage(String reason, String button, String icon, Runnable action)
    {
        this.reason = reason;
        this.button = button;
        this.icon = icon;
        this.action = action;
    }

    /** A page that holds nothing but this, with {@code above} as its icon. */
    EmptyPage whole(String above)
    {
        picture = above;
        whole = true;
        return this;
    }

    boolean whole()
    {
        return whole;
    }

    /** What an empty library page is called while the first scan looks, and when nothing was added yet. */
    static String title(String kind, boolean scanning)
    {
        return scanning ? "Finding your " + kind : "No " + kind + " yet";
    }

    /** That page (LIBRARY.md › Empty pages); {@code kind} is "movies" or "TV shows". */
    static EmptyPage nothingYet(String kind, boolean scanning, Runnable addVideos)
    {
        if (scanning)
        {
            return new EmptyPage("The first ones will appear here in a moment.", null, "ring", null).whole("ring");
        }
        return new EmptyPage("Add a folder, a drive or a network share and your " + kind + " will appear here.",
                             "Add your videos", "plus", addVideos).whole("movies".equals(kind) ? "film" : "tv");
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
        box.setGravity(whole ? Gravity.CENTER : Gravity.CENTER_HORIZONTAL);
        box.setPadding(0, whole ? 0 : dp(context, 48), 0, dp(context, whole ? 32 : 48));
        box.setTag("library.empty");
        ImageView above = new ImageView(context);
        if ("ring".equals(icon))
        {
            // The loading ring (RULES §21): the first scan is running and nothing is found yet.
            DoubleRingDrawable ring = new DoubleRingDrawable();
            above.setImageDrawable(ring);
            ring.start();
        }
        else
        {
            above.setImageDrawable(new PreviewIcon(picture == null ? icon : picture));
        }
        box.addView(above, new LinearLayout.LayoutParams(dp(context, 26), dp(context, 26)));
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

    @SuppressLint("WrongConstant") // Layout's own name for it, there on every Android; lint asks for a newer one
    private static void words(LinearLayout box, String words, int size, int colour, int above, int below)
    {
        TextView view = new TextView(box.getContext());
        view.setText(words);
        view.setTextSize(size);
        view.setTextColor(colour);
        view.setGravity(Gravity.CENTER);
        view.setMaxWidth(dp(box.getContext(), 460));
        view.setBreakStrategy(Layout.BREAK_STRATEGY_BALANCED);
        view.setPadding(0, dp(box.getContext(), above), 0, dp(box.getContext(), below));
        box.addView(view);
    }

    private static int dp(Context context, int size)
    {
        return SupernovaStyle.dp(context, size);
    }
}
