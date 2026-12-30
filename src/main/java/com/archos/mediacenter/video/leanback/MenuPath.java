package com.archos.mediacenter.video.leanback;

import android.graphics.Paint;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.List;

/** A menu's heading that says where you are ("Backup drive › Films"): the menu makes room for it (#332). */
final class MenuPath
{
    private static final String STEP = " › ";
    /** Beside the words: the row inset, the gap and a stub of line on both sides, at least. */
    private static final int BESIDE_DP = 2 * (10 + 10);

    private MenuPath()
    {
    }

    static boolean is(String heading)
    {
        return heading.contains(STEP);
    }

    private static TextView words(ViewGroup heading)
    {
        return (TextView) heading.getChildAt(1);
    }

    /** The widest of these headings, with the room beside its words. */
    static int wanted(List<ViewGroup> paths)
    {
        int widest = 0;
        for (ViewGroup heading : paths)
        {
            TextView words = words(heading);
            int beside = SupernovaStyle.dp(heading.getContext(), BESIDE_DP);
            widest = Math.max(widest, beside + (int) Math.ceil(words.getPaint().measureText(words.getText().toString())));
        }
        return widest;
    }

    /** What still doesn't fit loses its beginning, never the folder you are in: "… › NVIDIA_SHIELD". */
    static void fit(List<ViewGroup> paths, int rowWidth)
    {
        for (ViewGroup heading : paths)
        {
            TextView words = words(heading);
            int room = rowWidth - SupernovaStyle.dp(heading.getContext(), BESIDE_DP);
            words.setText(shorten(words.getText().toString(), words.getPaint(), room));
            words.setEllipsize(android.text.TextUtils.TruncateAt.START);
            words.setMaxWidth(room);
        }
    }

    static String shorten(String path, Paint paint, int room)
    {
        String shorter = path;
        while (paint.measureText(shorter) > room)
        {
            String rest = shorter.startsWith("…" + STEP) ? shorter.substring(1 + STEP.length()) : shorter;
            int step = rest.indexOf(STEP);
            if (step < 0)
            {
                return shorter;
            }
            shorter = "…" + STEP + rest.substring(step + STEP.length());
        }
        return shorter;
    }
}
