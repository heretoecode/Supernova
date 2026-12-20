package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import com.archos.mediacenter.video.R;

import java.io.File;
import java.io.FileOutputStream;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * P93, P66 (REVIEW_0158_18; BRIEF_0158_E §3; PLAYER.md › Title block readability). The title block was hard to read
 * over a bright sky; the logo sat up in the top band with a gap under it; "Episode 27 · Episode 27". Now: a corner
 * shade about 45 % at the top-left, gone by 55 % of the width; the logo at the foot of its box; the name once. Fails
 * before (no shade: the corner stayed as bright as the picture); passes after.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P93P66TitleBlockTest
{
    private static Bitmap draw(View root, int picture)
    {
        root.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(540, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 960, 540);
        Bitmap image = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        canvas.drawColor(picture);
        root.draw(canvas);
        return image;
    }

    private static void capture(Bitmap image, String name) throws Exception
    {
        File out = new File("build/reports/preview-ui/" + name + ".png");
        out.getParentFile().mkdirs();
        try (FileOutputStream file = new FileOutputStream(out))
        {
            image.compress(Bitmap.CompressFormat.PNG, 100, file);
        }
    }

    @Test
    public void theTitleBlockReadsOverABrightSky() throws Exception
    {
        ActivityController<Activity> host = Robolectric.buildActivity(Activity.class).setup().visible();
        try
        {
            Activity activity = host.get();
            View root = LayoutInflater.from(activity).inflate(R.layout.player_controller_experimental, null);
            activity.setContentView(root);
            TextView title = root.findViewById(R.id.preview_playback_title);
            title.setText("THE LONG TIDE");
            title.setVisibility(View.VISIBLE);
            TextView episode = root.findViewById(R.id.preview_playback_episode);
            episode.setText(PreviewPlaybackLoading.episodeLine(1, 27, "Episode 27"));
            episode.setVisibility(View.VISIBLE);
            TextView facts = root.findViewById(R.id.preview_playback_facts);
            facts.setText("2024 · 52 min · Drama, Mystery");
            facts.setVisibility(View.VISIBLE);
            assertEquals("P66: the name once", "Season 1 · Episode 27", episode.getText().toString());
            // R217 (owner, 18 Dec) replaces P66's foot: the block starts level with the clock, the title at its top.
            assertEquals("R217: the logo and title at the top of the block", Gravity.TOP,
                         title.getGravity() & Gravity.VERTICAL_GRAVITY_MASK);
            assertTrue("P93: a soft shadow under the small lines", episode.getShadowRadius() > 0
                                                                   && facts.getShadowRadius() > 0);
            int sky = 0xFFE8EEF4;
            Bitmap bright = draw(root, sky);
            int corner = Color.red(bright.getPixel(4, 4));
            int beyond = Color.red(bright.getPixel(700, 4));
            float shade = 1f - corner / (float)Color.red(sky);
            // P110 (owner, approved 6 Dec): about 60 % at the corner (was 45 %).
            assertTrue("about 60 % dark at the corner (" + shade + ")", shade > 0.5f && shade < 0.7f);
            assertEquals("nothing past 55 % of the width", Color.red(sky), beyond, 2);
            capture(bright, "p93-title-bright-sky");
            Bitmap dark = draw(root, 0xFF1A1C20);
            capture(dark, "p93-title-dark-scene");
            bright.recycle();
            dark.recycle();
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }
}
