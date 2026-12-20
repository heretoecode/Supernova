package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.player.TitleBlockTitle;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * R217 (owner, 18 Dec; RULES §19): in the player and on Preparing playback the title block's top is level with the
 * clock's top: the logo is drawn from the top of its box and the lines under it follow it. Made-up title.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R217TitleBlockTopTest
{
    @Test
    public void aWideLogoStartsAtTheTopAndTheLinesFollowIt() throws Exception
    {
        ActivityController<Activity> host = Robolectric.buildActivity(Activity.class).setup().visible();
        try {
            View root = LayoutInflater.from(host.get()).inflate(R.layout.player_controller_experimental, null);
            host.get().setContentView(root);
            TitleBlockTitle title = root.findViewById(R.id.preview_playback_title);
            TextView episode = root.findViewById(R.id.preview_playback_episode);
            title.setVisibility(View.VISIBLE);
            episode.setVisibility(View.VISIBLE);
            episode.setText("Season 1 · Episode 2 · The Long Crossing");
            title.setBox(128);
            OfficialTitleArtwork.showLogo(title, logo(600, 120));
            layout(root);
            int logo = OfficialTitleArtwork.logoHeight(title, title.getWidth());
            assertTrue("a wide logo is shorter than its box (" + logo + ")", logo > 0 && logo < 128);
            assertEquals("the title is only as tall as its logo", logo, title.getHeight());
            assertEquals("the block's top is the box's top", firstDrawnRow(title), 0);
            View clock = root.findViewById(R.id.clock);
            assertEquals("the block's top is the clock's top (within the font's inset)",
                         clock.getTop(), title.getTop(), 10);
            int gap = episode.getTop() - title.getBottom();
            assertTrue("the episode line follows the logo (" + gap + ")", gap >= 0 && gap <= 12);
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void aTallLogoFillsItsBox() throws Exception
    {
        ActivityController<Activity> host = Robolectric.buildActivity(Activity.class).setup().visible();
        try {
            View root = LayoutInflater.from(host.get()).inflate(R.layout.player_controller_experimental, null);
            host.get().setContentView(root);
            TitleBlockTitle title = root.findViewById(R.id.preview_playback_title);
            title.setVisibility(View.VISIBLE);
            title.setBox(128);
            OfficialTitleArtwork.showLogo(title, logo(200, 200));
            layout(root);
            assertEquals(128, title.getHeight());
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void aShortNameTakesOneLineNotTwo() throws Exception
    {
        ActivityController<Activity> host = Robolectric.buildActivity(Activity.class).setup().visible();
        try {
            View root = LayoutInflater.from(host.get()).inflate(R.layout.player_controller_experimental, null);
            host.get().setContentView(root);
            TitleBlockTitle title = root.findViewById(R.id.preview_playback_title);
            title.setVisibility(View.VISIBLE);
            title.setBox(128);
            title.setText("TIDE");
            layout(root);
            assertEquals(1, title.getLineCount());
            assertTrue("one line's height (" + title.getHeight() + ")", title.getHeight() < 128 * 3 / 4);
        } finally {
            host.pause().stop().destroy();
        }
    }

    private static Bitmap logo(int width, int height)
    {
        Bitmap logo = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        logo.eraseColor(Color.WHITE);
        return logo;
    }

    private static void layout(View root)
    {
        root.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1920, 1080);
    }

    private static int firstDrawnRow(TextView title)
    {
        Bitmap drawn = Bitmap.createBitmap(title.getWidth(), Math.max(1, title.getHeight()), Bitmap.Config.ARGB_8888);
        title.getForeground().setBounds(0, 0, title.getWidth(), title.getHeight());
        title.getForeground().draw(new Canvas(drawn));
        for (int y = 0; y < drawn.getHeight(); y++)
            for (int x = 0; x < drawn.getWidth(); x += 4)
                if (Color.alpha(drawn.getPixel(x, y)) > 64)
                    return y;
        return -1;
    }
}
