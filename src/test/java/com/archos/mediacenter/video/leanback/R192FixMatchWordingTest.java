package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.graphics.Color;
import android.view.View;
import android.widget.TextView;

import com.archos.mediascraper.MovieTags;

import java.util.Arrays;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * R192 (owner, 14 Dec): Fix match said "Film" where the app says "Movie"; a match with no artwork was a blank grey box
 * with no year; "Matches on TMDB" was grey with no icon; there were no lines between the match rows.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R192FixMatchWordingTest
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
    public void moviesSayMovieAndAMissingYearSaysUnknown()
    {
        assertEquals("2024 · Movie", PreviewMatchSearch.about(movie("Example", 2024)));
        assertEquals("Unknown · Movie", PreviewMatchSearch.about(movie("Example", 0)));
    }

    @Test
    public void noArtworkCardHeadingAndFaintLines() throws Exception
    {
        Activity host = Robolectric.buildActivity(Activity.class).setup().get();
        PreviewMatchSearch page = new PreviewMatchSearch(host, "Example", q -> { }, t -> { });
        host.setContentView(page);
        page.setResults(Arrays.asList(movie("Example", 2024), movie("Example Two", 0), movie("Third", 2020)));
        PreviewPagesTest.layout(page);
        assertNotNull("the no-artwork card", page.findViewWithTag("semantic:match.no-artwork"));
        View first = page.findViewWithTag("semantic:match.result:0");
        View last = page.findViewWithTag("semantic:match.result:2");
        assertTrue("a faint line under a row", first.getBackground() instanceof PreviewMatchSearch.RowRule);
        assertNull("none under the last", last.getBackground());
        TextView heading = findText(page, "Matches on TMDB");
        assertNotNull(heading);
        assertEquals("white", Color.WHITE, heading.getCurrentTextColor());
        boolean icon = false;
        for (android.graphics.drawable.Drawable d : heading.getCompoundDrawablesRelative())
            icon |= d != null;
        for (android.graphics.drawable.Drawable d : heading.getCompoundDrawables())
            icon |= d != null;
        assertTrue("with an icon", icon);
        assertFalse("never Film", findText(page, "Film") != null);
        PreviewPagesTest.capture(page, "r192-fix-match-wording");
    }

    private static TextView findText(View view, String words)
    {
        if (view instanceof TextView && ((TextView) view).getText().toString().contains(words))
            return (TextView) view;
        if (view instanceof android.view.ViewGroup)
        {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++)
            {
                TextView found = findText(group.getChildAt(i), words);
                if (found != null)
                    return found;
            }
        }
        return null;
    }

    private static MovieTags movie(String title, int year)
    {
        MovieTags tags = new MovieTags();
        tags.setTitle(title);
        tags.setYear(year);
        return tags;
    }
}
