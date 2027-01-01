package com.archos.mediacenter.video.player;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

/** All the text inside a view, one line per TextView, for strip assertions. */
final class PlayerPartsStripTestText
{
    static String of(View view)
    {
        if (view instanceof TextView)
            return ((TextView)view).getText() + "\n";
        StringBuilder all = new StringBuilder();
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup)view).getChildCount(); i++)
                all.append(of(((ViewGroup)view).getChildAt(i)));
        return all.toString();
    }

    /** The colour of the line that starts with these words; 0 when there is none. */
    static int colour(View view, String start)
    {
        if (view instanceof TextView)
        {
            TextView line = (TextView)view;
            return line.getText().toString().startsWith(start) ? line.getCurrentTextColor() : 0;
        }
        int found = 0;
        for (int i = 0; view instanceof ViewGroup && found == 0 && i < ((ViewGroup)view).getChildCount(); i++)
        {
            found = colour(((ViewGroup)view).getChildAt(i), start);
        }
        return found;
    }

    private PlayerPartsStripTestText()
    {
    }
}
