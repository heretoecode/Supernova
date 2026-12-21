package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.graphics.Rect;
import android.graphics.Typeface;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.leanback.widget.ArrayObjectAdapter;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.details.PreviewMoviePage;
import com.squareup.picasso.Picasso;

import java.util.List;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mockito;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * R238 (owner, 18 Dec): Details' hero is Home's exactly; only the buttons differ. The same made-up title laid out on
 * both pages: the text block's inset, the name's box and style, the facts line's weight and the description's size,
 * spacing and width all match. R234: the facts line is medium on both. R235: Home's facts line has the length.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R238OneHeroTest
{
    private static final String PLOT = "A lighthouse keeper on a made-up island finds a ship's log that describes the"
                                       + " storms of the next ten years, one page at a time.";

    @Before
    public void offline()
    {
        PreviewAsyncFixtures.offlineTransport();
        try {
            Picasso.get();
        } catch (IllegalStateException e) {
            Picasso.setSingletonInstance(new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
    }

    @After
    public void drain() throws Exception
    {
        PreviewAsyncFixtures.drain();
    }

    @Test
    public void homeAndDetailsDrawOneHero() throws Exception
    {
        var homeHost = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        var detailsHost = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            Movie movie = movie();
            var entry = new PreviewLibraryLoader.Entry(movie, 1, 0, "Drama");
            PreviewFeaturedCard home = new PreviewFeaturedCard(homeHost.get(), List.of(entry), 0, () -> {
            }, () -> {
            });
            homeHost.get().setContentView(home);
            PreviewPagesTest.layout(home);
            PreviewMoviePage details = new PreviewMoviePage(detailsHost.get(), ArrayObjectAdapter::new, a -> {
            }, () -> {
            }, uri -> {
            });
            TopNavigation shell = new TopNavigation(detailsHost.get(), details, i -> {
            }, details::atTop);
            detailsHost.get().setContentView(shell);
            details.bindRemote(new JSONObject().put("title", "The Long Tide").put("overview", PLOT)
                                   .put("runtime", 115).put("release_date", "2024-03-01"), "movie", 0);
            PreviewPagesTest.layout(shell);
            ViewGroup homeCopy = home.findViewWithTag("featured.copy");
            ViewGroup detailsCopy = details.findViewWithTag("details.copy");
            assertEquals("the 64 px inset", homeCopy.getPaddingLeft(), detailsCopy.getPaddingLeft());
            View homeCard = home.findViewWithTag("semantic:featured.active");
            View detailsCard = details.findViewWithTag("semantic:details.card");
            assertEquals("one block width (55 % of the card)", homeCopy.getWidth() / (float) homeCard.getWidth(),
                         detailsCopy.getWidth() / (float) detailsCard.getWidth(), .01f);
            TextView homeTitle = home.findViewWithTag("semantic:featured.title");
            TextView detailsTitle = titleOf(detailsCopy);
            assertEquals("one name box", homeTitle.getHeight(), detailsTitle.getHeight());
            assertEquals("one name style", style(homeTitle), style(detailsTitle));
            TextView homeFacts = home.findViewWithTag("semantic:featured.metadata");
            TextView detailsFacts = details.findViewWithTag("details.hero.facts");
            assertEquals("R234: medium on both", "sans-serif-medium|" + Typeface.NORMAL, face(homeFacts));
            assertEquals("R234: medium on both", face(homeFacts), face(detailsFacts));
            assertEquals(homeFacts.getTextSize(), detailsFacts.getTextSize(), .5f);
            TextView homeLine = home.findViewWithTag("semantic:featured.synopsis");
            TextView detailsLine = details.findViewWithTag("details.hero.line");
            assertEquals("one description size", homeLine.getTextSize(), detailsLine.getTextSize(), .5f);
            assertEquals("one line spacing", homeLine.getLineSpacingExtra(), detailsLine.getLineSpacingExtra(), .5f);
            assertEquals("one description width (half the card)",
                         (homeLine.getWidth() + homeCopy.getPaddingLeft()) / (float) homeCard.getWidth(),
                         (detailsLine.getWidth() + detailsCopy.getPaddingLeft()) / (float) detailsCard.getWidth(), .01f);
            assertEquals("the text starts at the same place in the card", left(home, homeTitle, "semantic:featured.active"),
                         left(details, detailsTitle, "semantic:details.card"));
            // R239: Home's More is 66 px at 1080p (33 here), at rest and focused.
            View more = home.findViewWithTag("hero:info");
            assertEquals("R239 at rest", 33, more.getHeight());
            more.requestFocus();
            PreviewPagesTest.layout(home);
            assertEquals("R239 focused", 33, more.getHeight());
            PreviewPagesTest.capture(home, "r238-home-hero");
            PreviewPagesTest.capture(shell, "r238-details-hero");
        } finally {
            homeHost.pause().stop().destroy();
            detailsHost.pause().stop().destroy();
        }
    }

    @Test
    public void homesFactsLineHasTheLength()
    {
        var entry = new PreviewLibraryLoader.Entry(movie(), 1, 0, "Drama");
        SharedMetadata.Facts facts = SharedMetadata.entry(RuntimeEnvironment.getApplication(), entry, true);
        assertEquals("R235", "1 h 55 min", facts.context);
    }

    private static Movie movie()
    {
        Movie movie = Mockito.mock(Movie.class);
        Mockito.when(movie.getName()).thenReturn("The Long Tide");
        Mockito.when(movie.getDescriptionBody()).thenReturn(PLOT);
        Mockito.when(movie.getDurationMs()).thenReturn(115 * 60_000);
        Mockito.when(movie.getPosterUri()).thenReturn(Uri.parse("file:///made-up/poster.jpg"));
        return movie;
    }

    private static TextView titleOf(ViewGroup copy)
    {
        for (int i = 0; i < copy.getChildCount(); i++)
            if (copy.getChildAt(i) instanceof TextView && ((TextView) copy.getChildAt(i)).getMaxLines() == 2
                && ((TextView) copy.getChildAt(i)).getGravity() == (android.view.Gravity.BOTTOM
                                                                    | android.view.Gravity.START))
                return (TextView) copy.getChildAt(i);
        throw new AssertionError("no name box");
    }

    private static String style(TextView view)
    {
        Typeface face = view.getTypeface();
        return (face != null && face.isBold()) + "|" + view.getMaxLines() + "|" + view.getGravity() + "|"
               + androidx.core.widget.TextViewCompat.getAutoSizeMaxTextSize(view);
    }

    private static String face(TextView view)
    {
        Typeface medium = Typeface.create("sans-serif-medium", Typeface.NORMAL);
        return (medium.equals(view.getTypeface()) ? "sans-serif-medium" : String.valueOf(view.getTypeface())) + "|"
               + (view.getTypeface() == null ? -1 : view.getTypeface().getStyle());
    }

    private static int left(View root, View child, String cardTag)
    {
        View card = root.findViewWithTag(cardTag);
        assertNotNull(cardTag, card);
        Rect at = new Rect(0, 0, child.getWidth(), child.getHeight());
        ((ViewGroup) card).offsetDescendantRectToMyCoords(child, at);
        return at.left;
    }
}
