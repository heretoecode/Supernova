package com.archos.mediacenter.video.leanback.details;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.graphics.Rect;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.archos.mediascraper.ScraperImage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * R222 (owner, 18 Dec): the focused picture's grown size and ring were cut at the top and right of the grid.
 * R228: on posters the Suggested badge ran into the tick; it now sits bottom left.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R222R228ArtworkPanelTest
{
    @Test
    public void aFocusedPictureInTheTopRightCornerIsNeverCut()
    {
        Activity host = Robolectric.buildActivity(Activity.class).setup().visible().get();
        Dialog dialog = PreviewArtworkPanel.show(host, images(ScraperImage.Type.MOVIE_BACKDROP, 4), null,
                                                 Collections.emptyList(), null, uri -> { },
                                                 (image, poster, done) -> done.accept(true));
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        View root = dialog.getWindow().getDecorView();
        View scroll = root.findViewWithTag("artwork.scroll");
        View corner = root.findViewWithTag("artwork:backdrop:1");
        assertNotNull(corner);
        Rect at = new Rect(0, 0, corner.getWidth(), corner.getHeight());
        ((ViewGroup) scroll).offsetDescendantRectToMyCoords(corner, at);
        int growX = Math.round(corner.getWidth() * .025f) + 1;
        int growY = Math.round(corner.getHeight() * .025f) + 1;
        assertTrue("room above the grown picture (" + at.top + ")", at.top - growY >= scroll.getPaddingTop());
        assertTrue("room right of the grown picture (" + at.right + " of " + scroll.getWidth() + ")",
                   at.right + growX <= scroll.getWidth() - scroll.getPaddingRight());
        dialog.dismiss();
    }

    @Test
    public void onPostersTheSuggestedBadgeSitsBottomLeft()
    {
        Activity host = Robolectric.buildActivity(Activity.class).setup().visible().get();
        Dialog dialog = PreviewArtworkPanel.show(host, Collections.emptyList(), null,
                                                 images(ScraperImage.Type.MOVIE_POSTER, 3), null, uri -> { },
                                                 (image, poster, done) -> done.accept(true));
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        View root = dialog.getWindow().getDecorView();
        root.findViewWithTag("artwork.choice:1").performClick();
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        View badge = root.findViewWithTag("artwork.suggested");
        assertNotNull(badge);
        int gravity = ((FrameLayout.LayoutParams) badge.getLayoutParams()).gravity;
        assertEquals(Gravity.BOTTOM, gravity & Gravity.VERTICAL_GRAVITY_MASK);
        assertEquals(Gravity.START, gravity & Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK);
        dialog.dismiss();
    }

    private static List<ScraperImage> images(ScraperImage.Type type, int count)
    {
        List<ScraperImage> images = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            ScraperImage image = new ScraperImage(type, "made-up-" + i);
            image.setLargeUrl("https://image.example/made-up-" + i + ".jpg");
            images.add(image);
        }
        return images;
    }
}
