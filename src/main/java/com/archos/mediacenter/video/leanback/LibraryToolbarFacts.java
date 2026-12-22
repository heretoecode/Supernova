package com.archos.mediacenter.video.leanback;

import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** "214 titles · 12 hidden by Me" at the right of a library page's toolbar (USERS_TAGS.md, `users-tags-v8/tv/09`). */
final class LibraryToolbarFacts
{
    private LibraryToolbarFacts()
    {
    }

    /** The controls in a row of their own, free to scroll. */
    static View alone(PreviewToolbar controls)
    {
        LinearLayout row = new LinearLayout(controls.getContext());
        row.setClipChildren(false);
        row.setClipToPadding(false);
        row.addView(PreviewToolbar.viewport(controls), new LinearLayout.LayoutParams(0, -2, 1));
        return row;
    }

    /** The row with the words added at {@code at}, level with its buttons; the row as it was when there are none. */
    static View beside(View toolbar, int at, String words)
    {
        if (words.isEmpty() || !(toolbar instanceof LinearLayout))
        {
            return toolbar;
        }
        LinearLayout row = (LinearLayout) toolbar;
        TextView facts = new TextView(row.getContext());
        facts.setTag("library.toolbar.facts");
        facts.setText(words);
        facts.setTextSize(13);
        facts.setTextColor(SupernovaStyle.TEXT_SECONDARY);
        facts.setSingleLine(true);
        facts.setEllipsize(TextUtils.TruncateAt.END);
        facts.setGravity(Gravity.CENTER_VERTICAL);
        facts.setPadding(PreviewDialog.dp(row.getContext(), 12), 0, 0, 0);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(
            -2, PreviewDialog.dp(row.getContext(), Math.round(SupernovaStyle.SMALL_BOX_HEIGHT_DP)));
        size.topMargin = PreviewDialog.dp(row.getContext(), 3);
        row.addView(facts, at, size);
        return row;
    }
}
