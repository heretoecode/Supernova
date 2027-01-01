package com.archos.mediacenter.video.leanback.search;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * R207 (owner, 17 Dec; video 23:15:09): Search opened with empty genre and people boxes; the pictures came 0.2–0.4 s
 * later. Prepared once the library is read, every card has its picture on the page's first frame: no layout pass,
 * no waiting, nothing loaded.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R207SearchArtworkReadyTest
{
    @After
    public void forget()
    {
        SearchLandingCache.put(null, Collections.emptyMap());
    }

    @Test
    public void onOpeningEveryGenreAndPersonCardHasItsPictureOnTheFirstFrame() throws Exception
    {
        String[] genres = {"Drama", "Crime", "Science Fiction", "Documentary", "Comedy", "Thriller"};
        String[] people = {"Mara Ellison", "Avery Lindqvist", "Sam Okoro", "Jo Hart", "Theo"};
        List<SearchLanding.Card> genreCards = new ArrayList<>();
        List<SearchLanding.Card> peopleCards = new ArrayList<>();
        Map<String, Bitmap> pictures = new HashMap<>();
        for (int i = 0; i < genres.length; i++)
        {
            String art = "file:///fixture/genre-" + i + ".jpg";
            genreCards.add(new SearchLanding.Card(genres[i], 10 - i, art));
            pictures.put(art, picture(0xFF305080 + i * 0x101010, 214, 120));
        }
        for (int i = 0; i < people.length; i++)
        {
            String art = "file:///fixture/person-" + i + ".jpg";
            peopleCards.add(new SearchLanding.Card(people[i], 6 - i, art));
            pictures.put(art, picture(0xFF805030 + i * 0x101010, 112, 168));
        }
        SearchLandingCache.put(new SearchLanding(genreCards, peopleCards), pictures);
        var host = Robolectric.buildActivity(androidx.fragment.app.FragmentActivity.class).setup().visible();
        try
        {
            PreviewSearch search = new PreviewSearch(host.get(), 0, null);
            host.get().setContentView(search);
            for (int i = 0; i < genres.length; i++)
            {
                View card = search.findViewWithTag("search.genre." + genres[i]);
                if (card == null)
                    continue;
                assertPicture(genres[i], card, pictures.get("file:///fixture/genre-" + i + ".jpg"));
            }
            assertNotNull("the first genre is shown", search.findViewWithTag("search.genre.Drama"));
            for (int i = 0; i < people.length; i++)
            {
                View card = search.findViewWithTag("search.person." + people[i]);
                assertNotNull(people[i], card);
                assertPicture(people[i], card, pictures.get("file:///fixture/person-" + i + ".jpg"));
            }
            search.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                           View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
            search.layout(0, 0, 1920, 1080);
            View first = search.findViewWithTag("search.genre.Drama");
            for (String genre : genres)
            {
                // #404: six genres are a row of four and one of two; the two stretched to twice the size.
                View card = search.findViewWithTag("search.genre." + genre);
                assertNotNull(genre, card);
                assertEquals(genre + " is as wide as the first", first.getWidth(), card.getWidth(), 1);
                assertEquals(genre + " is as tall", first.getHeight(), card.getHeight(), 1);
            }
            PreviewPagesTest.capture(search, "r207-search-first-frame");
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    private static void assertPicture(String name, View card, Bitmap expected)
    {
        ImageView picture = (ImageView) ((FrameLayout) card).getChildAt(0);
        assertNotNull(name + " has its picture at once", picture.getDrawable());
        assertSame(name + ": the prepared picture", expected,
                   ((android.graphics.drawable.BitmapDrawable) picture.getDrawable()).getBitmap());
    }

    private static Bitmap picture(int colour, int width, int height)
    {
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(colour | Color.BLACK);
        return bitmap;
    }
}
