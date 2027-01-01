package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Looper;
import android.widget.ImageView;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.squareup.picasso.Picasso;
import java.io.File;
import java.io.FileOutputStream;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;

/** #385 (R456): a hero whose backdrop's file isn't there shows the title's poster, never an empty dark card. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R456HeroWithoutItsPictureTest
{
    private ActivityController<TopNavigationTest.Host> host;

    @Before
    public void setup()
    {
        PreviewAsyncFixtures.offlineTransport();
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException ignored)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
    }

    @After
    public void drain() throws Exception
    {
        host.pause().stop().destroy();
        PreviewAsyncFixtures.drain();
    }

    private static Uri picture(String name) throws Exception
    {
        File file = new File(RuntimeEnvironment.getApplication().getCacheDir(), name);
        Bitmap bitmap = Bitmap.createBitmap(60, 90, Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(Color.rgb(20, 140, 90));
        try (FileOutputStream out = new FileOutputStream(file))
        {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        return Uri.fromFile(file);
    }

    private PreviewFeaturedCard hero(Uri poster, String backdrop) throws Exception
    {
        Movie film = new Movie(7, "/fixture/7", "The Crooked Lighthouse", 7, "Synopsis", 2024, 7, "12", poster, 100000,
                               0, 0, 0, false, false, false, false, 1, 0, 1920, 1080, "", "", null, null, 0, 1, 0, 0);
        film.setPreviewBackdrop(backdrop);
        PreviewFeaturedCard card = new PreviewFeaturedCard(host.get(), List.of(new Entry(film, 1, 0, "Drama")), 0,
                                                          () -> {
                                                          }, () -> {
                                                          });
        host.get().setContentView(card);
        ImageView art = ReflectionHelpers.getField(card, "activeArt");
        for (int go = 0; go < 100 && art.getDrawable() == null; go++)
        {
            PreviewPagesTest.layout(card.getRootView());
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            Thread.sleep(30);
        }
        return card;
    }

    @Test
    public void thePosterComesInTheBackdropsPlace() throws Exception
    {
        PreviewFeaturedCard card = hero(picture("r456-poster.png"), "file:///fixture/not-there.jpg");
        ImageView art = ReflectionHelpers.getField(card, "activeArt");
        assertNotNull("the card isn't empty", art.getDrawable());
        assertEquals("whole, as a poster is", ImageView.ScaleType.FIT_CENTER, art.getScaleType());
        assertNull("Details isn't handed a poster for its backdrop", card.shownBackdrop());
        PreviewPagesTest.layout(card.getRootView());
        PreviewPagesTest.capture(card.getRootView(), "r456-hero-with-its-poster");
    }

    @Test
    public void aBackdropThatIsThereStays() throws Exception
    {
        PreviewFeaturedCard card = hero(picture("r456-poster.png"), picture("r456-backdrop.png").toString());
        ImageView art = ReflectionHelpers.getField(card, "activeArt");
        assertEquals(ImageView.ScaleType.CENTER_CROP, art.getScaleType());
        assertNotNull(card.shownBackdrop());
    }
}
