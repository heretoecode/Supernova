package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.app.Application;
import android.net.Uri;
import android.text.Layout;
import android.widget.TextView;

import androidx.core.widget.TextViewCompat;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.squareup.picasso.Picasso;
import com.squareup.picasso.RequestCreator;

import java.util.List;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * Cut-off titles (owner, 17 Dec 2026; 0.159.2 item 13): the diagnostics found Home's hero title ending in "…". It was
 * one line; now, as on Details, a long title takes a second line and comes down in size before it would be cut.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CutOffTitlesTest
{
    private static final String LONG = "Dr. Strangelove or: How I Learned to Stop Worrying and Love the Bomb";

    @Test
    public void homesHeroGivesALongTitleASecondLine() throws Exception
    {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        var picasso = Mockito.mock(Picasso.class);
        var request = Mockito.mock(RequestCreator.class, Mockito.RETURNS_SELF);
        try (var singleton = Mockito.mockStatic(Picasso.class))
        {
            singleton.when(Picasso::get).thenReturn(picasso);
            Mockito.when(picasso.load(ArgumentMatchers.any(Uri.class))).thenReturn(request);
            var movie = Mockito.mock(Movie.class);
            Mockito.when(movie.getName()).thenReturn(LONG);
            var entry = new PreviewLibraryLoader.Entry(movie, 1, 0, "");
            PreviewFeaturedCard card = new PreviewFeaturedCard(host.get(), List.of(entry), 0, () -> {
            }, () -> {
            });
            host.get().setContentView(card);
            PreviewPagesTest.layout(card);
            TextView title = card.findViewWithTag("semantic:featured.title");
            assertNotNull(title);
            assertEquals(2, title.getMaxLines());
            assertEquals(TextViewCompat.AUTO_SIZE_TEXT_TYPE_UNIFORM, TextViewCompat.getAutoSizeTextType(title));
            PreviewPagesTest.capture(card, "cutoff-home-hero-title");
            Layout layout = title.getLayout();
            assertNotNull(layout);
            int cut = 0;
            for (int line = 0; line < layout.getLineCount(); line++)
                cut += layout.getEllipsisCount(line);
            assertEquals("the whole title shows: " + LONG, 0, cut);
        }
    }
}
