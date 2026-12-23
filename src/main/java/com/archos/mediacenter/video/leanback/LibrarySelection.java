package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.people.SuggestedTags;
import com.archos.mediacenter.video.leanback.people.TagsList;
import com.archos.mediacenter.video.people.Titles;
import com.archos.mediacenter.video.people.UserViews;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Select mode on a library page (USERS_TAGS.md, `users-tags-v8/tv/11`): OK ticks titles, and the toolbar tags all that
 * are ticked at once. Entered from a title's long-press menu, the list view's toolbar, or Library Care's Tag them, which
 * shows only the titles it is about.
 */
public final class LibrarySelection
{
    /** The page it is on. */
    interface Page
    {
        Context getContext();

        List<Entry> shown();

        Snapshot library();

        /** Drawn anew: select mode came or went. */
        void drawn(String why);

        /** Every card on the screen again, for its tick. */
        void marked();

        TextView button(String label, String icon, Runnable run);
    }

    static final String MARK = "select.mark";
    /** The toolbar's first button in select mode; the page's own controls are "control:0" and on. */
    static final String TAG = "control:select.tag";
    private final Page page;
    /** The titles ticked; null when the page isn't in select mode. */
    private Set<String> ticked;
    private Set<String> only;
    private Runnable leave;
    private TextView tag;
    private TextView all;
    private TextView facts;

    LibrarySelection(Page page)
    {
        this.page = page;
    }

    boolean on()
    {
        return ticked != null;
    }

    /** From a title's menu (that one is ticked) or the toolbar (none yet). */
    void start(Entry first)
    {
        ticked = new LinkedHashSet<>();
        if (first != null)
        {
            ticked.add(Titles.of(first));
        }
        page.drawn("select_mode");
    }

    /** Library Care: these titles alone, all ticked; leaving goes back there. */
    void start(Collection<String> titles, Runnable back)
    {
        ticked = new LinkedHashSet<>(titles);
        only = new LinkedHashSet<>(titles);
        leave = back;
        page.drawn("select_mode");
    }

    /** False when there was nothing to leave. */
    boolean done()
    {
        if (!on())
        {
            return false;
        }
        Runnable back = leave;
        forget();
        page.drawn("select_mode_left");
        if (back != null)
        {
            back.run();
        }
        return true;
    }

    /** Another page was opened from here. */
    void forget()
    {
        ticked = null;
        only = null;
        leave = null;
    }

    /** The titles Library Care asked about, films and shows, whoever's they are; null for the page's own. */
    List<Entry> pool()
    {
        if (only == null)
        {
            return null;
        }
        List<Entry> found = new ArrayList<>(UserViews.everything(page.library()));
        found.removeIf(entry -> !only.contains(Titles.of(entry)));
        return found;
    }

    /** OK on a title; false when it should open as usual. */
    boolean press(Entry entry)
    {
        if (!on())
        {
            return false;
        }
        String title = Titles.of(entry);
        if (!ticked.remove(title))
        {
            ticked.add(title);
        }
        changed();
        return true;
    }

    /** The ticked titles that are still on the page: one given to somebody else may have left it. */
    private List<String> chosen()
    {
        Set<String> chosen = here();
        chosen.retainAll(ticked);
        return new ArrayList<>(chosen);
    }

    /** Every title on the page: two copies of one film are one title, and one tick. */
    private Set<String> here()
    {
        Set<String> here = new LinkedHashSet<>();
        for (Entry entry : page.shown())
        {
            here.add(Titles.of(entry));
        }
        return here;
    }

    private void changed()
    {
        page.marked();
        words();
    }

    private void selectAll()
    {
        Set<String> here = here();
        boolean everything = ticked.containsAll(here);
        ticked.clear();
        if (!everything)
        {
            ticked.addAll(here);
        }
        changed();
    }

    /** Tag N titles, Add suggested tags, Select all, Done; how many are ticked at the right. */
    View bar()
    {
        Context context = page.getContext();
        PreviewToolbar controls = new PreviewToolbar(context, true);
        tag = page.button("", TagsList.ICON, () -> {
            if (!chosen().isEmpty())
            {
                TagsList.forAll(context, chosen(), this::changed);
            }
        });
        TextView suggested = page.button("Add suggested tags", "sparkle", () -> {
            if (!chosen().isEmpty())
            {
                SuggestedTags.preview(context, page.library(), chosen(), SuggestedTags.USUAL, this::changed);
            }
        });
        all = page.button("", PickerIcons.MARK + "Select", this::selectAll);
        TextView done = page.button("Done", "check", this::done);
        TextView[] buttons = {tag, suggested, all, done};
        String[] tags = {TAG, "control:select.suggested", "control:select.all", "control:select.done"};
        for (int i = 0; i < buttons.length; i++)
        {
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-2, -2);
            size.leftMargin = i == 0 ? 0 : PageTabs.boxGap(context);
            buttons[i].setTag(tags[i]);
            controls.addView(buttons[i], size);
            SupernovaStyle.applyPlainButton(buttons[i]);
        }
        View shown = LibraryToolbarFacts.beside(LibraryToolbarFacts.alone(controls), 1, "Select mode");
        facts = shown.findViewWithTag("library.toolbar.facts");
        words();
        return shown;
    }

    private void words()
    {
        if (tag == null)
        {
            return;
        }
        int count = chosen().size();
        int here = here().size();
        say(tag, count == 0 ? "Tag titles" : "Tag " + count + (count == 1 ? " title" : " titles"));
        say(all, count > 0 && count == here ? "Untick all" : "Select all");
        String ticked = "Select mode · " + count + " of " + here + " ticked";
        facts.setText(ticked);
    }

    private static void say(TextView button, String words)
    {
        button.setText(words);
        button.setContentDescription(words);
    }

    /** A title's tick or empty ring, on its poster's corner or before its picture in the list view. */
    void mark(View card, Entry entry)
    {
        if (!on())
        {
            return;
        }
        boolean chosen = ticked.contains(Titles.of(entry));
        if (card instanceof LinearLayout)
        {
            View title = ((LinearLayout) card).getChildAt(0);
            View mark = card.findViewWithTag(MARK);
            if (mark == null)
            {
                mark = new View(card.getContext());
                mark.setTag(MARK);
                int side = SupernovaStyle.dp(card.getContext(), 18);
                LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(side, side);
                size.rightMargin = SupernovaStyle.dp(card.getContext(), 8);
                ((ViewGroup) title).addView(mark, 0, size);
            }
            mark.setBackground(ProgressBadge.choice(card.getContext(), chosen));
        }
        else
        {
            ProgressBadge.choose((FrameLayout) ((ViewGroup) card).getChildAt(0), chosen);
        }
        CharSequence words = card.getContentDescription();
        String said = (words == null ? "" : words.toString()).replaceFirst("^(Ticked|Not ticked), ", "");
        card.setContentDescription((chosen ? "Ticked, " : "Not ticked, ") + said);
    }

    static final int RING_FILL = Color.argb(0x59, 0, 0, 0);
}
