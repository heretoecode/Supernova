package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.leanback.widget.ArrayObjectAdapter;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.details.PreviewMoviePage;
import com.archos.mediacenter.video.streaming.StreamingRepository;
import com.archos.mediascraper.ScraperTrailer;
import com.squareup.picasso.Picasso;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

/**
 * P73, P74 (REVIEW_0158_18; BRIEF_0158_E §2). Details' tab names had the bottom of their letters cut (9 px padding
 * top and bottom inside the 26 px box), and More Like This sat lower than Extras (its heading's 22 px service logo
 * made the heading taller). Fail before; pass after.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P73P74DetailsTabsTest
{
    private static final String CARD = "com.archos.mediacenter.video.leanback.details.PreviewLandscapeCard";

    @Before
    public void offline()
    {
        PreviewAsyncFixtures.offlineTransport();
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException e)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
    }

    @After
    public void drain() throws Exception
    {
        PreviewAsyncFixtures.drain();
    }

    @Test
    public void tabNamesWholeAndEveryTabStartsAlike() throws Exception
    {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try
        {
            PreviewMoviePage page = new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {
            }, () -> {
            }, uri -> {
            });
            TopNavigation shell = new TopNavigation(host.get(), page, i -> {
            }, page::atTop);
            host.get().setContentView(shell);
            page.bindShow(new Tvshow(100, "Fixture Series", null, 1, 4, 0, "/fixture/tv"), () -> {
            });
            page.setSeason(1, episodes());
            List<ScraperTrailer> extras = new ArrayList<>();
            extras.add(new ScraperTrailer(ScraperTrailer.Type.SHOW_TRAILER, "Trailer", "abcdefghijk", "YouTube", ""));
            page.setTags(null, extras, Collections.emptyList());
            StreamingRepository.Provider service = new StreamingRepository.Provider(337, "Made Up Plus");
            Class<?> cardClass = Class.forName(CARD);
            for (int i = 0; i < 3; i++)
            {
                View card = (View)ReflectionHelpers.callConstructor(
                    cardClass, ClassParameter.from(android.content.Context.class, host.get()));
                card.setTag("remote:" + i);
                ReflectionHelpers.callInstanceMethod(page, "addRecommendation",
                                                     ClassParameter.from(cardClass, card),
                                                     ClassParameter.from(StreamingRepository.Provider.class,
                                                                         service));
            }
            ReflectionHelpers.callInstanceMethod(page, "layoutRelatedRows");
            ReflectionHelpers.callInstanceMethod(page, "rebuildTabs");
            PreviewPagesTest.layout(shell);
            for (String name : new String[] {"Details", "Episodes", "Extras", "More Like This"})
            {
                TextView tab = page.findViewWithTag("section:" + name);
                assertNotNull(name, tab);
                int room = tab.getHeight() - tab.getPaddingTop() - tab.getPaddingBottom();
                int letters = tab.getLayout().getHeight();
                assertTrue(name + ": letters " + letters + " px in " + room + " px", letters <= room);
            }
            int[] extrasAt = firstHeadingAndCard(page, shell, "Extras");
            int[] relatedAt = firstHeadingAndCard(page, shell, "More Like This");
            assertEquals("first heading at the same height", extrasAt[0], relatedAt[0], 1);
            assertEquals("first card at the same height", extrasAt[1], relatedAt[1], 1);
            assertEquals("first card at the same left", extrasAt[2], relatedAt[2], 1);
            PreviewPagesTest.capture(shell, "p74-more-like-this");
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    /** {heading words' top, first card's top, first card's left}, each from the tab row's bottom-left. */
    private static int[] firstHeadingAndCard(PreviewMoviePage page, View shell, String tab) throws Exception
    {
        ReflectionHelpers.callInstanceMethod(page, "showSection", ClassParameter.from(String.class, tab),
                                             ClassParameter.from(boolean.class, false));
        PreviewPagesTest.layout(shell);
        View tabRow = (View)page.findViewWithTag("section:" + tab).getParent();
        int[] row = new int[2];
        tabRow.getLocationInWindow(row);
        int rowBottom = row[1] + tabRow.getHeight();
        View content = visibleContent(page);
        assertNotNull(tab + " content", content);
        TextView words = firstWords(content);
        View card = firstCard(content);
        assertNotNull(tab + " heading", words);
        assertNotNull(tab + " card", card);
        int[] at = new int[2];
        words.getLocationInWindow(at);
        int headingTop = at[1] - rowBottom;
        card.getLocationInWindow(at);
        PreviewPagesTest.capture(shell, "Extras".equals(tab) ? "p73-extras-tabs" : "p73-more-like-this-tabs");
        return new int[] {headingTop, at[1] - rowBottom, at[0] - row[0]};
    }

    private static View visibleContent(View root)
    {
        if (!root.isShown())
            return null;
        if ("details.section.content".equals(root.getTag()) && ((ViewGroup)root).getChildCount() > 0)
            return root;
        if (root instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup)root).getChildCount(); i++)
            {
                View found = visibleContent(((ViewGroup)root).getChildAt(i));
                if (found != null)
                    return found;
            }
        return null;
    }

    private static TextView firstWords(View root)
    {
        if (root instanceof TextView && !root.isFocusable() && ((TextView)root).length() > 0)
            return (TextView)root;
        if (root instanceof ViewGroup && !CARD.equals(root.getClass().getName()))
            for (int i = 0; i < ((ViewGroup)root).getChildCount(); i++)
            {
                TextView found = firstWords(((ViewGroup)root).getChildAt(i));
                if (found != null)
                    return found;
            }
        return null;
    }

    private static View firstCard(View root)
    {
        if (CARD.equals(root.getClass().getName()))
            return root;
        if (root instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup)root).getChildCount(); i++)
            {
                View found = firstCard(((ViewGroup)root).getChildAt(i));
                if (found != null)
                    return found;
            }
        return null;
    }

    private static List<Episode> episodes()
    {
        List<Episode> list = new ArrayList<>();
        for (int n = 1; n <= 4; n++)
        {
            long id = 100 + n;
            list.add(new Episode(id, id, 1, n, "Episode " + n, 1642377600000L, 0, "", "Synopsis", "Fixture Series",
                                 "/fixture/tv/S1E" + n, null, null, 0, 0, 0, 0, false, false, false, false, 1, 0,
                                 1920, 1080, null, null, null, null, 0, 1, 2000));
        }
        return list;
    }
}
