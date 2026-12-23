package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.view.View;
import android.widget.TextView;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/** R328: select mode counts titles, not cards, and stays quick however many there are. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public final class LibrarySelectionTest
{
    private final List<Entry> shown = new ArrayList<>();
    private LibrarySelection selection;
    private View bar;

    @Before
    public void aPage()
    {
        ArchosUtils.setGlobalContext(RuntimeEnvironment.getApplication());
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        selection = new LibrarySelection(new LibrarySelection.Page()
        {
            @Override
            public Context getContext()
            {
                return activity;
            }

            @Override
            public List<Entry> shown()
            {
                return shown;
            }

            @Override
            public Snapshot library()
            {
                return new Snapshot();
            }

            @Override
            public void drawn(String why)
            {
                bar = selection.bar();
            }

            @Override
            public void marked()
            {
            }

            @Override
            public TextView button(String label, String icon, Runnable run)
            {
                TextView button = new TextView(activity);
                button.setText(label);
                button.setOnClickListener(pressed -> run.run());
                return button;
            }
        });
    }

    private Entry show(long id, String name, long online)
    {
        Entry entry = new Entry(new Tvshow(id, name, null, 1, 8, 0, "/storage/TV/" + name), 1, id, "Drama");
        entry.onlineId = online;
        shown.add(entry);
        return entry;
    }

    private void press(String tag, String words)
    {
        TextView button = bar.findViewWithTag(tag);
        assertNotNull(tag + " is in the toolbar", button);
        assertEquals(words, button.getText().toString());
        button.performClick();
    }

    private String facts()
    {
        return ((TextView) bar.findViewWithTag("library.toolbar.facts")).getText().toString();
    }

    /** One show the library holds under two names, from two folders: one title, so one tick. */
    @Test
    public void twoCardsOfOneTitleAreOneTick()
    {
        show(1, "The Harbour Watch", 71);
        show(2, "Harbour Watch, The", 71);
        show(3, "Quiet Shore", 72);
        selection.start(null);
        assertEquals("Select mode · 0 of 2 ticked", facts());
        press("control:select.all", "Select all");
        assertEquals("Select mode · 2 of 2 ticked", facts());
        press("control:select.all", "Untick all");
        assertEquals("Select mode · 0 of 2 ticked", facts());
    }

    /** Every press went through all the ticked titles once for each title on the page. */
    @Test
    public void tenThousandTitlesAreTickedInAMoment()
    {
        for (int i = 0; i < 10_000; i++)
        {
            show(i + 1, "Show " + i, 100_000 + i);
        }
        selection.start(null);
        long began = System.nanoTime();
        press("control:select.all", "Select all");
        for (int i = 0; i < 40; i++)
        {
            selection.press(shown.get(i));
        }
        long took = (System.nanoTime() - began) / 1_000_000;
        assertEquals("Select mode · 9960 of 10000 ticked", facts());
        assertTrue("Forty-one presses took " + took + " ms", took < 4_000);
    }
}
