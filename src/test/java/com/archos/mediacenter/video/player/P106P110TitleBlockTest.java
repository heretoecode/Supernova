package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import com.archos.mediacenter.video.leanback.PreviewAsyncFixtures;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import com.squareup.picasso.Picasso;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;

/**
 * P106 (owner, 5 Dec): the age badge sat alone on its own line under "Season 1 · Episode 1 · Pilot", with a dot
 * after it. Now one line, badge first, no dot: "[15] Season 1 · Episode 1 · Pilot"; a film
 * "[12A] 2026 · 2 h 8 min · …".
 * P110 (approved 6 Dec): the small lines one step larger, medium weight, a firmer shadow; the corner shade about 60 %
 * and reaching past "Preparing playback…"; films show no tagline. Same on the player.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P106P110TitleBlockTest
{
    @Test
    public void theBadgeComesFirstOnOneLineWithNoDotAfterIt()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        CharSequence[] episode =
            TitleBlockLine.lines(activity, "15", "Season 1 · Episode 1 · Pilot", "2025 · 45 min");
        assertEquals("15 Season 1 · Episode 1 · Pilot", episode[0].toString());
        assertEquals("2025 · 45 min", episode[1].toString());
        CharSequence[] film = TitleBlockLine.lines(activity, "12A", "", "2026 · 2 h 8 min · Music · Drama");
        assertEquals("", film[0].toString());
        assertEquals("12A 2026 · 2 h 8 min · Music · Drama", film[1].toString());
        CharSequence[] none = TitleBlockLine.lines(activity, "", "Season 1 · Episode 1", "2025");
        assertEquals("Season 1 · Episode 1", none[0].toString());
        assertFalse("never a dot after the badge", episode[0].toString().startsWith("15 ·"));
    }

    @Test
    public void preparingPlaybackShowsTheApprovedTitleBlock() throws Exception
    {
        PreviewAsyncFixtures.offlineTransport();
        var host = Robolectric.buildActivity(Activity.class).setup().visible();
        try {
            try {
                Picasso.get();
            } catch (IllegalStateException absent) {
                Picasso.setSingletonInstance(new Picasso.Builder(host.get()).build());
            }
            PreviewPlaybackLoading loading = new PreviewPlaybackLoading(host.get(), new Intent());
            host.get().setContentView(loading);
            VideoDbInfo info = new VideoDbInfo();
            info.isShow = true;
            info.isScraped = true;
            info.scraperTitle = "Fixture Harbour";
            info.scraperShowId = "0";
            info.scraperSeasonNr = 1;
            info.scraperEpisodeNr = 1;
            info.scraperEpisodeName = "Pilot";
            loading.bind(info, "Fallback");
            ReflectionHelpers.setField(loading, "details", "2025 · 45 min · Drama · Comedy");
            loading.showBadge("15");
            TextView episode = ReflectionHelpers.getField(loading, "episode");
            TextView facts = ReflectionHelpers.getField(loading, "facts");
            assertEquals("15 Season 1 · Episode 1 · Pilot", episode.getText().toString());
            assertEquals("2025 · 45 min · Drama · Comedy", facts.getText().toString());
            float density = loading.getResources().getDisplayMetrics().density;
            float scaled = loading.getResources().getDisplayMetrics().scaledDensity;
            for (TextView line : new TextView[] {episode, facts}) {
                assertEquals("one step larger", 15 * scaled, line.getTextSize(), 0.5f);
                assertEquals("a firmer shadow", 0x99000000, line.getShadowColor());
                assertTrue("a little wider", line.getShadowRadius() >= 8 * density - 0.5f);
            }
            Bitmap sky = Bitmap.createBitmap(96, 54, Bitmap.Config.ARGB_8888);
            sky.eraseColor(0xFFE8EEF4);
            ImageView artwork = ReflectionHelpers.getField(loading, "artwork");
            artwork.setImageDrawable(new BitmapDrawable(loading.getResources(), sky));
            loading.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(540, View.MeasureSpec.EXACTLY));
            loading.layout(0, 0, 960, 540);
            Bitmap image = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888);
            loading.draw(new Canvas(image));
            View preparing = findText(loading, "Preparing playback");
            int[] at = new int[2];
            int[] origin = new int[2];
            preparing.getLocationInWindow(at);
            loading.getLocationInWindow(origin);
            int y = at[1] - origin[1] + preparing.getHeight() / 2;
            float corner = 1f - Color.red(image.getPixel(2, 2)) / 232f;
            float beside = 1f - Color.red(image.getPixel(2, y)) / 232f;
            assertTrue("about 60 % at the corner (" + corner + ")", corner > 0.5f && corner < 0.7f);
            assertTrue("still shaded beside Preparing playback (" + beside + ")", beside > 0.3f);
            PreviewPagesTest.capture(loading, "p110-preparing-playback-title-block");
        } finally {
            host.pause().stop().destroy();
            PreviewAsyncFixtures.drain();
        }
    }

    private static View findText(View view, String words)
    {
        if (view instanceof TextView && ((TextView) view).getText().toString().contains(words))
            return view;
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = findText(group.getChildAt(i), words);
                if (found != null)
                    return found;
            }
        }
        return null;
    }
}
