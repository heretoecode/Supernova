package com.archos.mediacenter.video.leanback.people;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PickerIcons;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.people.Viewer;

import java.util.Arrays;
import java.util.List;

/**
 * What Guest can't do says so (USERS_TAGS.md, `users-tags-v8/tv/13`): a notice at the foot, information only. It takes
 * no focus, has no buttons and goes by itself.
 */
public final class GuestNotice
{
    static final String TAG = "guest.notice";
    static final long SHOWN_MS = 4000;
    private static final int WIDTH_DP = 400;
    private static final int FOOT_DP = 40;

    private GuestNotice()
    {
    }

    /** Files or Settings: true (and the notice shown) when the person watching is Guest. */
    public static boolean refuses(Context context)
    {
        return refuses(context, "Files and Settings aren’t available to Guest.");
    }

    /** Anything that changes the library or the app: deleting, tags, fixing a match, editing a page. */
    public static boolean locks(Context context)
    {
        return refuses(context, "Guest " + PeopleWords.GUEST.toLowerCase(java.util.Locale.ROOT) + ".");
    }

    /** The same action, for everyone but Guest; null stays null, so its row stays out. */
    public static Runnable guard(Context context, Runnable action)
    {
        return action == null ? null : () -> {
            if (!locks(context))
            {
                action.run();
            }
        };
    }

    /** The same for a menu's rows by name. */
    public static void lock(Context context, List<String> labels, List<Runnable> commands, String... names)
    {
        List<String> locked = Arrays.asList(names);
        for (int i = 0; i < labels.size(); i++)
        {
            if (locked.contains(labels.get(i)))
            {
                commands.set(i, guard(context, commands.get(i)));
            }
        }
    }

    private static boolean refuses(Context context, String why)
    {
        if (!Viewer.guest(context))
        {
            return false;
        }
        Diagnostics.event("guest_notice_shown");
        Activity page = page(context);
        if (page != null)
        {
            show(page, why);
        }
        return true;
    }

    private static Activity page(Context context)
    {
        Context at = context;
        while (at instanceof ContextWrapper && !(at instanceof Activity))
        {
            at = ((ContextWrapper) at).getBaseContext();
        }
        return at instanceof Activity ? (Activity) at : null;
    }

    private static void show(Activity page, String why)
    {
        FrameLayout screen = page.findViewById(android.R.id.content);
        View old = screen.findViewWithTag(TAG);
        if (old != null)
        {
            screen.removeView(old);
        }
        LinearLayout box = new LinearLayout(page);
        box.setTag(TAG);
        box.setOrientation(LinearLayout.VERTICAL);
        int side = SupernovaStyle.dp(page, 14);
        box.setPadding(side, SupernovaStyle.dp(page, 11), side, SupernovaStyle.dp(page, 7));
        box.setBackground(SupernovaStyle.glass(page));
        LinearLayout line = new LinearLayout(page);
        line.setGravity(Gravity.CENTER_VERTICAL);
        ImageView lock = new ImageView(page);
        lock.setImageDrawable(PreviewIcon.of(PickerIcons.MARK + "Lock"));
        int size = SupernovaStyle.dp(page, 17);
        line.addView(lock, new LinearLayout.LayoutParams(size, size));
        LinearLayout words = new LinearLayout(page);
        words.setOrientation(LinearLayout.VERTICAL);
        TextView title = words(page, "You’re watching as Guest", 14, Color.WHITE);
        title.setTypeface(SupernovaStyle.LABEL);
        words.addView(title);
        TextView more = words(page, why, 11, SupernovaStyle.TEXT_SECONDARY);
        more.setTag(TAG + ".why");
        words.addView(more);
        LinearLayout.LayoutParams beside = new LinearLayout.LayoutParams(0, -2, 1);
        beside.leftMargin = side;
        line.addView(words, beside);
        box.addView(line);
        View left = new View(page);
        left.setBackgroundColor(Color.WHITE);
        LinearLayout.LayoutParams foot = new LinearLayout.LayoutParams(-1, SupernovaStyle.dp(page, 1.5f));
        foot.topMargin = SupernovaStyle.dp(page, 8);
        box.addView(left, foot);
        FrameLayout.LayoutParams at = new FrameLayout.LayoutParams(SupernovaStyle.dp(page, WIDTH_DP), -2,
                                                                   Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        at.bottomMargin = SupernovaStyle.dp(page, FOOT_DP);
        box.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        screen.addView(box, at);
        box.setContentDescription("You’re watching as Guest. " + why);
        left.setPivotX(0);
        left.animate().scaleX(0).setDuration(SHOWN_MS).setInterpolator(new LinearInterpolator());
        box.postDelayed(() -> screen.removeView(box), SHOWN_MS);
    }

    private static TextView words(Context context, String text, int size, int colour)
    {
        TextView words = new TextView(context);
        words.setText(text);
        words.setTextColor(colour);
        words.setTextSize(size);
        words.setSingleLine(true);
        return words;
    }
}
