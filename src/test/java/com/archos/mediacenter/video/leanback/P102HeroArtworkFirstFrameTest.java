package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;
import androidx.leanback.widget.ArrayObjectAdapter;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.details.PreviewMoviePage;
import com.squareup.picasso.Picasso;
import java.nio.file.Files;
import java.nio.file.Path;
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

/**
 * P102 (HOME.md): going into Details from the Home hero the card stays exactly where it is, picture and all. Before,
 * Details started with an empty card and waited for its own load of the backdrop (the page asked Picasso again,
 * offline-first, and drew nothing meanwhile). Home now hands over the picture it is showing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P102HeroArtworkFirstFrameTest
{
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
    public void detailsOpenedFromTheHeroDrawsItsArtworkInTheFirstFrame() throws Exception
    {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            Bitmap backdrop = Bitmap.createBitmap(192, 108, Bitmap.Config.ARGB_8888);
            backdrop.eraseColor(Color.rgb(180, 120, 60));
            HeroHandOff.give("video:41", new BitmapDrawable(host.get().getResources(), backdrop));
            PreviewMoviePage page = page(host);
            page.bind(film(41));
            Drawable first = artwork(page).getDrawable();
            assertNotNull("the card has its picture as soon as Details is bound", first);
            assertSame(backdrop, ((BitmapDrawable) first).getBitmap());
            PreviewPagesTest.layout(page.getRootView());
            PreviewPagesTest.capture(page.getRootView(), "p102-details-from-hero-first-frame");
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void theHandOffIsForThatTitleOnlyAndTakenOnce() throws Exception
    {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            Bitmap backdrop = Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888);
            HeroHandOff.give("video:41", new BitmapDrawable(host.get().getResources(), backdrop));
            PreviewMoviePage other = page(host);
            other.bind(film(42));
            assertNull("another title never gets the hero's picture", artwork(other).getDrawable());
            HeroHandOff.give("video:41", new BitmapDrawable(host.get().getResources(), backdrop));
            assertNotNull(HeroHandOff.take("video:41", host.get().getResources()));
            assertNull("taken once", HeroHandOff.take("video:41", host.get().getResources()));
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void homeHandsOverTheHeroPictureWhenItOpensDetails() throws Exception
    {
        String home = new String(Files.readAllBytes(Path.of(
            "src/main/java/com/archos/mediacenter/video/leanback/PreviewPages.java")));
        int handOver = home.indexOf("handOverHero(e, v);");
        int open = home.indexOf("click.open(new Presenter.ViewHolder(v), e.media);");
        assertTrue("Home hands over before Details opens", handOver > 0 && handOver < open);
        assertTrue(home.contains("HeroHandOff.give(key, ((PreviewFeaturedCard) hero).shownBackdrop());"));
        assertTrue("R54: shows are handed over too", home.contains("\"show:\" + ((Tvshow) e.media).getTvshowId()"));
    }

    private static PreviewMoviePage page(ActivityController<TopNavigationTest.Host> host)
    {
        PreviewMoviePage page = new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {
        }, () -> {
        }, uri -> {
        });
        TopNavigation nav = new TopNavigation(host.get(), page, i -> {
        }, page::atTop);
        nav.selectTab(1);
        host.get().setContentView(nav);
        return page;
    }

    private static Movie film(long id)
    {
        Movie movie = new Movie(id, "/fixture/" + id, "Film " + id, id, "Synopsis", 2024, 7, "12", null, 100000, 0, 0,
                                0, false, false, false, false, 1, 0, 1920, 1080, "", "", null, null, 0, 1, 0, 0);
        movie.setPreviewBackdrop("file:///fixture/missing-backdrop-" + id + ".jpg");
        return movie;
    }

    private static ImageView artwork(PreviewMoviePage page)
    {
        return ReflectionHelpers.getField(page, "cardArtwork");
    }
}
