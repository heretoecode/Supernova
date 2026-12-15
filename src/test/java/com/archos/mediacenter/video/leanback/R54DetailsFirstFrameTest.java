package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.TransitionDrawable;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * R54 (owner, 11 Dec, Home hero › More › Details of a show): the picture popped in 0.35 s late and the genres changed
 * order twice. Before the fix the hand-off took only films (a show's Details never took it) and refused the hero's
 * cross-fade drawable; Details read the genres from three sources, each in its own order.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public class R54DetailsFirstFrameTest
{
    @Test
    public void aShowGetsTheHerosPictureAndALayeredPictureIsAccepted()
    {
        Bitmap backdrop = Bitmap.createBitmap(32, 18, Bitmap.Config.ARGB_8888);
        backdrop.eraseColor(Color.rgb(200, 90, 40));
        BitmapDrawable top = new BitmapDrawable(RuntimeEnvironment.getApplication().getResources(), backdrop);
        Drawable fading = new TransitionDrawable(new Drawable[] {new ColorDrawable(Color.BLACK), top});
        HeroHandOff.give("show:7", fading);
        Drawable taken = HeroHandOff.take("show:7", RuntimeEnvironment.getApplication().getResources());
        assertNotNull("the cross-fade's picture is handed over", taken);
        assertEquals(backdrop, ((BitmapDrawable) taken).getBitmap());
    }

    @Test
    public void detailsTakesTheHandOffForShowsAndReadsGenresInOneOrder() throws Exception
    {
        String page = new String(Files.readAllBytes(Paths.get(
            "src/main/java/com/archos/mediacenter/video/leanback/details/PreviewMoviePage.java")),
            StandardCharsets.UTF_8);
        int bindShow = page.indexOf("public void bindShow(");
        int take = page.indexOf("HeroHandOff.take(\"show:\"", bindShow);
        assertTrue("bindShow takes the hero's picture", take > bindShow);
        assertTrue("the drawn genre line is kept", page.contains("genre = GenreOrder.keep(boundTitle, genre);"));
    }

    @Test
    public void aGenreLineOnceDrawnIsNeverReordered() throws Exception
    {
        Class<?> order = Class.forName("com.archos.mediacenter.video.leanback.details.GenreOrder");
        java.lang.reflect.Method keep = order.getDeclaredMethod("keep", String.class, String.class);
        keep.setAccessible(true);
        assertEquals("Drama, War & Politics, Crime", keep.invoke(null, "show:7", "Drama, War & Politics, Crime"));
        assertEquals("Drama, War & Politics, Crime", keep.invoke(null, "show:7", "War & Politics, Drama, Crime"));
        assertEquals("Drama, War & Politics, Crime", keep.invoke(null, "show:7", "Drama, Crime, War & Politics"));
        assertEquals("a new genre goes at the end", "Drama, War & Politics, Crime, Mystery",
                     keep.invoke(null, "show:7", "Crime, Mystery"));
        assertEquals("another title starts afresh", "Comedy", keep.invoke(null, "show:8", "Comedy"));
    }
}
