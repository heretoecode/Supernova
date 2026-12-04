package com.archos.mediacenter.video.leanback.details;

import android.app.Application;
import androidx.leanback.widget.ArrayObjectAdapter;
import com.archos.mediacenter.video.leanback.PreviewAsyncFixtures;
import com.archos.mediacenter.video.leanback.TopNavigationTest;
import com.archos.mediascraper.ScraperTrailer;
import com.squareup.picasso.Picasso;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/** P38 (owner, 27 Nov): every Extras card carries the red play mark, centred, at rest and focused. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
public class P38ExtrasMarkTest {
    @Test
    public void everyExtrasCardHasTheMark() throws Exception {
        PreviewAsyncFixtures.offlineTransport();
        try {
            Picasso.get();
        } catch (IllegalStateException e) {
            Picasso.setSingletonInstance(new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreviewMoviePage page = new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {
            }, () -> {
            }, uri -> {
            });
            host.get().setContentView(page);
            page.setTags(null, Arrays.asList(
                new ScraperTrailer(ScraperTrailer.Type.SHOW_TRAILER, "Official Trailer", "abcdefghijk", "YouTube", ""),
                new ScraperTrailer(ScraperTrailer.Type.SHOW_TRAILER, "Teaser", "lmnopqrstuv", "YouTube", "")),
                         Collections.emptyList());
            for (String key : new String[] {"abcdefghijk", "lmnopqrstuv"}) {
                PreviewLandscapeCard card = page.findViewWithTag("extra:" + key);
                assertNotNull(key, card);
                assertTrue(key + " shows the mark", card.showsYouTubeMark());
                card.requestFocus();
                assertTrue(key + " keeps the mark when focused", card.showsYouTubeMark());
            }
        } finally {
            host.pause().stop().destroy();
            PreviewAsyncFixtures.drain();
        }
    }
}
