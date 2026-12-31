package com.archos.mediacenter.video.diagnostics;

import android.graphics.Rect;
import android.text.Layout;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Step 4 items 11 and 13 (owner, 6 Dec 2026): looks measured as the app runs, each with a screen outline (the boxes on
 * screen, their places and words, no picture), so whoever reads the report sees what the owner would have seen. Measured: text ending
 * in "…", text clipped by its box, and a picture still blank half a second after its page was drawn. Taste (colours,
 * gaps, icons) still needs the owner's eyes; Mark this moment covers that.
 */
public final class DiagnosticLooks
{
    /** A page is measured this long after it is drawn, so a picture still blank then is a blank picture. */
    static final long SETTLE_MS = 600;
    /** The same look on the same screen is logged once in this long. */
    static final long REPEAT_GAP_MS = 10L * 60 * 1000;
    static final int OUTLINE_MAX = 60;
    static final int WORDS_MAX = 40;
    private static final Map<String, Long> SEEN = new HashMap<>();

    private DiagnosticLooks()
    {
    }

    /** One look out of place: what kind, and which item. */
    static final class Issue
    {
        final String kind;
        final String item;
        final View view;

        Issue(String kind, View view)
        {
            this.kind = kind;
            this.item = name(view);
            this.view = view;
        }
    }

    /** Measures the page half a second after it was drawn. */
    static void checkLater(View page, String screen)
    {
        if (page == null)
            return;
        page.postDelayed(() -> check(page, screen), SETTLE_MS);
    }

    static void check(View page, String screen)
    {
        if (!page.isShown())
            return;
        // R52: a check for a page that has since been left (Movies, then Home) measured Home under Movies' name.
        if (screen != null && !screen.equals(Diagnostics.openPage()))
            return;
        List<Issue> issues = issues(page);
        if (issues.isEmpty())
            return;
        String outline = null;
        long now = android.os.SystemClock.uptimeMillis();
        for (Issue issue : issues)
        {
            String words = issue.view instanceof TextView ? words((TextView) issue.view) : "";
            String key = screen + "|" + issue.kind + "|" + issue.item + "|" + words;
            Long last = SEEN.get(key);
            if (last != null && now - last < REPEAT_GAP_MS)
                continue;
            SEEN.put(key, now);
            if (outline == null)
                outline = outline(page);
            Diagnostics.event("look_issue", "screen", screen, "kind", issue.kind, "item", issue.item, "words", words,
                              "role", role(issue.view), "row", row(issue.view, page), "position",
                              position(issue.view), "outline", outline);
        }
    }

    /** What a view is there for, as whoever reads the report would say it. Pure. */
    static String role(View view)
    {
        String name = name(view).toLowerCase(java.util.Locale.ROOT);
        if (name.contains("heading"))
            return "a heading";
        if (name.contains("title") || name.contains("name"))
            return "a title";
        if (name.contains("synopsis"))
            return "a synopsis";
        if (view.isFocusable() && view instanceof TextView)
            return "a button";
        for (Object at = view.getParent(); at instanceof View; at = ((View) at).getParent())
        {
            if (!((View) at).isFocusable())
                continue;
            boolean picture = view instanceof ImageView;
            return ((View) at).getHeight() > ((View) at).getWidth() / 8 ? picture ? "a card's picture" : "a card's words"
                                                                        : picture ? "a row's picture" : "a row's words";
        }
        return view instanceof ImageView ? "a picture" : "text";
    }

    /** The heading above it on the page, or "". */
    static String row(View view, View page)
    {
        int[] at = new int[2];
        view.getLocationInWindow(at);
        TextView[] nearest = {null};
        above(page, at[1], new int[] {Integer.MIN_VALUE}, nearest);
        return nearest[0] == null || nearest[0] == view ? "" : words(nearest[0]);
    }

    private static void above(View view, int y, int[] best, TextView[] nearest)
    {
        if (view.getVisibility() != View.VISIBLE)
            return;
        if (view instanceof TextView && name(view).contains("heading"))
        {
            int[] at = new int[2];
            view.getLocationInWindow(at);
            if (at[1] <= y && at[1] > best[0])
            {
                best[0] = at[1];
                nearest[0] = (TextView) view;
            }
        }
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
                above(((ViewGroup) view).getChildAt(i), y, best, nearest);
    }

    static String position(View view)
    {
        Rect at = new Rect();
        view.getGlobalVisibleRect(at);
        return at.left + "," + at.top + " " + view.getWidth() + "×" + view.getHeight();
    }

    private static String words(TextView text)
    {
        if (DiagnosticActions.typed(text))
            return "(typed)";
        String words = DiagnosticUsers.hidden(text.getContext(), text.getText().toString().replace('\n', ' '));
        return words.length() > WORDS_MAX ? words.substring(0, WORDS_MAX) + "…" : words;
    }

    /** Every look out of place on the page now. */
    static List<Issue> issues(View root)
    {
        List<Issue> found = new ArrayList<>();
        collect(root, found);
        return found;
    }

    private static void collect(View view, List<Issue> found)
    {
        if (view.getVisibility() != View.VISIBLE || view.getWidth() <= 0 || view.getHeight() <= 0)
            return;
        if (view instanceof TextView)
        {
            TextView text = (TextView) view;
            if (text.getText() != null && text.getText().length() > 0)
            {
                // R52: the hero's synopsis is two lines ending in "…" by design (HOME.md): not a fault.
                if (cutShort(text) && byDesign(text))
                    return;
                if (cutShort(text))
                    found.add(new Issue("text ends in …", text));
                else if (clipped(text))
                    found.add(new Issue("text clipped by its box", text));
            }
        }
        else if (view instanceof ImageView && ((ImageView) view).getDrawable() == null && view.getBackground() == null)
        {
            found.add(new Issue("blank picture", view));
        }
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
                collect(((ViewGroup) view).getChildAt(i), found);
    }

    /** R52: text that is cut short on purpose (the hero's two-line synopsis). */
    static boolean byDesign(TextView text)
    {
        return "semantic:featured.synopsis".equals(text.getTag());
    }

    static boolean cutShort(TextView text)
    {
        Layout layout = text.getLayout();
        if (layout == null)
            return false;
        for (int line = 0; line < layout.getLineCount(); line++)
            if (layout.getEllipsisCount(line) > 0)
                return true;
        return false;
    }

    static boolean clipped(TextView text)
    {
        Layout layout = text.getLayout();
        if (layout == null)
            return false;
        int room = text.getHeight() - text.getCompoundPaddingTop() - text.getCompoundPaddingBottom();
        return layout.getHeight() > room + 1;
    }

    /** The item's tag, else its id name, else its kind. */
    static String name(View view)
    {
        if (view.getTag() instanceof String)
            return (String) view.getTag();
        if (view.getId() != View.NO_ID)
        {
            try
            {
                return view.getResources().getResourceEntryName(view.getId());
            }
            catch (RuntimeException unnamed)
            {
                // Generated ids have no name.
            }
        }
        return view.getClass().getSimpleName();
    }

    /** "name [x,y w×h] words; …": the boxes on screen with words, and the pictures, in drawing order. */
    public static String outline(View root)
    {
        List<String> boxes = new ArrayList<>();
        walk(root, boxes);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < boxes.size() && i < OUTLINE_MAX; i++)
        {
            if (i > 0)
                text.append("; ");
            text.append(boxes.get(i));
        }
        if (boxes.size() > OUTLINE_MAX)
            text.append("; … ").append(boxes.size() - OUTLINE_MAX).append(" more");
        return text.toString();
    }

    private static void walk(View view, List<String> boxes)
    {
        if (view.getVisibility() != View.VISIBLE || view.getWidth() <= 0 || view.getHeight() <= 0)
            return;
        Rect at = new Rect();
        if (!view.getGlobalVisibleRect(at))
            return;
        String place = " [" + at.left + "," + at.top + " " + at.width() + "×" + at.height() + "]";
        if (view instanceof TextView && ((TextView) view).getText() != null
            && ((TextView) view).getText().length() > 0)
        {
            boxes.add(name(view) + place + (view.isFocused() ? " (focus) " : " ") + words((TextView) view));
        }
        else if (view instanceof ImageView)
        {
            boxes.add(name(view) + place + (((ImageView) view).getDrawable() == null ? " picture: blank" : " picture"));
        }
        else if (view.isFocused())
        {
            boxes.add(name(view) + place + " (focus)");
        }
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
                walk(((ViewGroup) view).getChildAt(i), boxes);
    }
}
