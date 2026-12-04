package com.archos.mediacenter.video.leanback.search;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.leanback.PreviewAsyncFixtures;

import java.util.ArrayList;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;

/**
 * P78, P91 (REVIEW_0158_18; BRIEF_0158_E §2; mock-up `search-v7/tv/12`). "Searching…" was split across the screen
 * (the ring at the far left, the word at the far right of the status line); the services line of "What you can
 * search" was cut. Fail before; pass after.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P78P91SearchTest
{
    @Before
    public void offline()
    {
        PreviewAsyncFixtures.offlineTransport();
    }

    @After
    public void drain() throws Exception
    {
        PreviewAsyncFixtures.drain();
    }

    @Test
    public void searchingIsOneLineRingBesideItsWords() throws Exception
    {
        var host = Robolectric.buildActivity(androidx.fragment.app.FragmentActivity.class).setup().visible();
        try
        {
            PreviewSearch search = new PreviewSearch(host.get(), 0, null);
            host.get().setContentView(search);
            EditText query = ReflectionHelpers.getField(search, "query");
            query.setText("june");
            com.archos.mediacenter.video.leanback.PreviewPagesTestAccess.layout(search);
            ViewGroup line = (ViewGroup)search.findViewWithTag("search.searching");
            assertTrue("a line of its own", line != null && line.isShown());
            View ring = line.getChildAt(0);
            TextView title = ReflectionHelpers.getField(search, "searchingTitle");
            assertEquals("Searching for \"june\"…", title.getText().toString());
            int[] ringAt = new int[2];
            int[] wordsAt = new int[2];
            ring.getLocationInWindow(ringAt);
            title.getLocationInWindow(wordsAt);
            int gap = wordsAt[0] - (ringAt[0] + ring.getWidth());
            assertTrue("the words sit just after the ring (" + gap + " px)", gap >= 0 && gap <= 40);
            TextView status = ReflectionHelpers.getField(search, "status");
            assertFalse("not also on the right", status.getText().toString().contains("Searching"));
            com.archos.mediacenter.video.leanback.PreviewPagesTestAccess.capture(search, "p78-searching-line");
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void lookingThroughCountsTheLibrary()
    {
        assertEquals("Looking through 2,155 titles in your library", PreviewSearch.lookingThrough(2155));
        assertEquals("Looking through your library", PreviewSearch.lookingThrough(0));
    }

    @Test
    public void everyLineOfWhatYouCanSearchFits() throws Exception
    {
        var host = Robolectric.buildActivity(androidx.fragment.app.FragmentActivity.class).setup().visible();
        try
        {
            androidx.preference.PreferenceManager.getDefaultSharedPreferences(host.get())
                .edit()
                .putBoolean(com.archos.mediacenter.video.streaming.StreamingRepository.ENABLED, true)
                .commit();
            PreviewSearch search = new PreviewSearch(host.get(), 0, null);
            host.get().setContentView(search);
            com.archos.mediacenter.video.leanback.PreviewPagesTestAccess.layout(search);
            List<TextView> lines = new ArrayList<>();
            collect(search, lines);
            boolean services = false;
            for (TextView line : lines)
            {
                String words = line.getText().toString();
                if (words.startsWith("related titles"))
                {
                    services = true;
                    assertEquals("related titles you can stream", words);
                }
                if (line.getLayout() != null && line.isShown())
                    assertEquals(words + ": not cut", 0, line.getLayout().getEllipsisCount(0));
            }
            assertTrue("the services line is listed when Where to Watch is on, or the wording is checked above",
                       services || !com.archos.mediacenter.video.streaming.StreamingRepository.enabled(host.get()));
            com.archos.mediacenter.video.leanback.PreviewPagesTestAccess.capture(search, "p91-what-you-can-search");
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    private static void collect(View root, List<TextView> into)
    {
        if (root instanceof TextView)
            into.add((TextView)root);
        if (root instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup)root).getChildCount(); i++)
                collect(((ViewGroup)root).getChildAt(i), into);
    }
}
