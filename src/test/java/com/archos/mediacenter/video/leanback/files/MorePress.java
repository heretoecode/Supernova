package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertNotNull;

import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;

import com.archos.mediacenter.video.leanback.PreviewDialog;

import org.robolectric.Shadows;

/** What a Files row has under its More button (#331), pressed as the remote would. */
public final class MorePress
{
    private MorePress()
    {
    }

    /** Presses this More button (or the row that has it chosen), then the menu's item. */
    public static void choose(View more, String item)
    {
        assertNotNull("More", more);
        more.performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        chooseOpen(more, item);
    }

    public static void chooseOpen(View from, String item)
    {
        View chosen = item(from, item);
        assertNotNull(item, chosen);
        chosen.performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    /** The open menu's item, or null. */
    public static View item(View from, String words)
    {
        return find(PreviewDialog.top(from.getContext()).getWindow().getDecorView(), words);
    }

    private static View find(View view, String words)
    {
        if (view.isFocusable() && String.valueOf(view.getContentDescription()).startsWith(words))
        {
            return view;
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            View found = find(((ViewGroup) view).getChildAt(i), words);
            if (found != null)
            {
                return found;
            }
        }
        return null;
    }
}
