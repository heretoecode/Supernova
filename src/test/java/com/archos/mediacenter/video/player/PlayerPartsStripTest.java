package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.app.Activity;
import android.app.Application;
import android.net.Uri;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

/** Checks the Chapters · Episodes strip: what shows, the remote path through it, and what OK does. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class PlayerPartsStripTest
{
    private static final class Fixture implements PlayerPartsStrip.Source
    {
        PlaybackParts parts;
        List<PlaybackEpisodes.Item> episodes = new ArrayList<>();
        long position;
        long current = 10;
        long seekedTo = -1;
        PlaybackEpisodes.Item played;

        @Override
        public PlaybackParts parts()
        {
            return parts;
        }

        @Override
        public List<PlaybackEpisodes.Item> episodes()
        {
            return episodes;
        }

        @Override
        public long positionMs()
        {
            return position;
        }

        @Override
        public long currentEpisodeId()
        {
            return current;
        }

        PartPictures.FrameSource frames;
        Uri backdrop;

        @Override
        public PartPictures.FrameSource frames()
        {
            return frames;
        }

        @Override
        public Uri backdrop()
        {
            return backdrop;
        }

        @Override
        public void seekTo(long positionMs)
        {
            seekedTo = positionMs;
        }

        @Override
        public void playEpisode(PlaybackEpisodes.Item item)
        {
            played = item;
        }
    }

    private static PlaybackParts parts()
    {
        List<PlaybackParts.Part> chapters = Arrays.asList(
            new PlaybackParts.Part("Chapter 1", PlaybackParts.Kind.CHAPTER, 0, 600000),
            new PlaybackParts.Part("Chapter 2", PlaybackParts.Kind.CHAPTER, 600000, 1200000),
            new PlaybackParts.Part("Chapter 3", PlaybackParts.Kind.CHAPTER, 1200000, 1800000));
        return PlaybackParts.merge(chapters, Collections.emptyList(), Collections.emptyList(), 1800000, true);
    }

    private static PlaybackEpisodes.Item episode(long id, int number, boolean watched)
    {
        return episode(id, number, watched, 43 * 60000, null, null);
    }

    private static PlaybackEpisodes.Item episode(long id, int number, boolean watched, int length, Uri still,
                                                 Uri backdrop)
    {
        Episode episode = mock(Episode.class);
        when(episode.getId()).thenReturn(id);
        when(episode.getEpisodeNumber()).thenReturn(number);
        when(episode.getEpisodeName()).thenReturn("Name " + number);
        when(episode.getFileUri()).thenReturn(Uri.parse("file:///e" + number + ".mkv"));
        when(episode.getSeasonNumber()).thenReturn(2);
        when(episode.getPictureUri()).thenReturn(still);
        when(episode.getPreviewBackdrop()).thenReturn(backdrop);
        when(episode.getDurationMs()).thenReturn(length);
        when(episode.isWatched()).thenReturn(watched);
        return new PlaybackEpisodes.Item(episode);
    }

    private static final class Host
    {
        ActivityController<Activity> controller;
        View bar;
        long[] lit = {-1, -1};
        PlayerPartsStrip strip;
    }

    private static Host host(Fixture fixture)
    {
        Host host = new Host();
        host.controller = Robolectric.buildActivity(Activity.class).setup();
        Activity activity = host.controller.get();
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        host.bar = new TextView(activity);
        host.bar.setFocusable(true);
        host.bar.setFocusableInTouchMode(true);
        root.addView(host.bar);
        host.strip = new PlayerPartsStrip(activity, fixture, host.bar, (start, end) -> {
            host.lit[0] = start;
            host.lit[1] = end;
        }, () -> {}, Collections.emptyList());
        root.addView(host.strip.view());
        activity.setContentView(root);
        host.bar.requestFocus();
        return host;
    }

    @Test
    public void nothingToShowMeansNoButtonsAndDownDoesNothing()
    {
        Fixture fixture = new Fixture();
        Host host = host(fixture);
        try {
            assertEquals(View.GONE, host.strip.view().getVisibility());
            assertFalse(host.strip.open());
            assertTrue(host.bar.hasFocus());
        } finally {
            host.controller.pause().stop().destroy();
        }
    }

    @Test
    public void downOpensChaptersThenCardsAndOkJumpsToThePart()
    {
        Fixture fixture = new Fixture();
        fixture.parts = parts();
        fixture.position = 700000;
        Host host = host(fixture);
        try {
            assertEquals(View.VISIBLE, host.strip.tabView(PlayerPartsStrip.CHAPTERS).getVisibility());
            assertEquals(View.GONE, host.strip.tabView(PlayerPartsStrip.EPISODES).getVisibility());
            assertTrue(host.strip.open());
            assertTrue(host.strip.expanded());
            assertTrue(host.strip.tabView(PlayerPartsStrip.CHAPTERS).hasFocus());
            assertEquals(3, host.strip.cardViews().size());
            host.strip.vertical(false, host.strip.tabView(PlayerPartsStrip.CHAPTERS));
            View playing = host.strip.cardViews().get(1);
            assertTrue("Down lands on the part that is playing", playing.hasFocus());
            assertEquals(600000, host.lit[0]);
            assertEquals(1200000, host.lit[1]);
            assertTrue(PlayerPartsStripTestText.of(playing).contains("Playing · from 10:00"));
            // #387 (RULES §6): no blue for text; the word and the line under the card say it is playing.
            assertEquals(com.archos.mediacenter.video.leanback.SupernovaStyle.TEXT,
                         PlayerPartsStripTestText.colour(playing, "Playing"));
            assertTrue(PlayerPartsStripTestText.of(host.strip.cardViews().get(2)).contains("From 20:00"));
            playing.performClick();
            assertEquals(600000, fixture.seekedTo);
            assertFalse(host.strip.expanded());
            assertTrue(host.bar.hasFocus());
        } finally {
            host.controller.pause().stop().destroy();
        }
    }

    @Test
    public void episodesOpenAtTheOnePlayingAndUpUpReturnsToTheBar()
    {
        Fixture fixture = new Fixture();
        fixture.episodes.add(episode(9, 9, true));
        fixture.episodes.add(episode(10, 10, false));
        fixture.episodes.add(episode(11, 11, false));
        fixture.position = 60000;
        Host host = host(fixture);
        try {
            assertTrue(host.strip.open());
            assertEquals(PlayerPartsStrip.EPISODES, host.strip.mode());
            host.strip.vertical(false, host.strip.tabView(PlayerPartsStrip.EPISODES));
            View playing = host.strip.cardViews().get(1);
            assertTrue(playing.hasFocus());
            // The episode's name on top; the second line from what is known (0.157 Shield review #15).
            assertTrue(PlayerPartsStripTestText.of(playing).contains("Name 10"));
            assertTrue(PlayerPartsStripTestText.of(playing).contains("Playing · 42 min left"));
            assertTrue(PlayerPartsStripTestText.of(host.strip.cardViews().get(0)).contains("S2 E9 · 43 min"));
            assertFalse(PlayerPartsStripTestText.of(playing).contains("Unknown"));
            host.strip.vertical(true, playing);
            assertTrue(host.strip.tabView(PlayerPartsStrip.EPISODES).hasFocus());
            host.strip.vertical(true, host.strip.tabView(PlayerPartsStrip.EPISODES));
            assertTrue(host.bar.hasFocus());
            assertFalse(host.strip.expanded());
            assertTrue(host.strip.open());
            host.strip.vertical(false, host.strip.tabView(PlayerPartsStrip.EPISODES));
            host.strip.cardViews().get(2).performClick();
            assertEquals(11, fixture.played.id);
        } finally {
            host.controller.pause().stop().destroy();
        }
    }

    /** #295: "S2 E5 · 46 min" on every card, watched or not; a length nobody knows is Unknown. */
    @Test
    public void everyEpisodeCardReadsTheSameWay()
    {
        assertEquals("S2 E9 · 43 min", PlayerPartsStrip.episodeLine(episode(9, 9, true), false, 0));
        assertEquals("S2 E12 · 43 min", PlayerPartsStrip.episodeLine(episode(12, 12, false), false, 0));
        PlaybackEpisodes.Item unknown = episode(13, 13, false, 0, null, null);
        assertEquals("S2 E13 · Unknown", PlayerPartsStrip.episodeLine(unknown, false, 0));
        assertEquals("Playing · S2 E13 · Unknown", PlayerPartsStrip.episodeLine(unknown, true, 0));
        assertEquals("Playing · 23 min left",
                     PlayerPartsStrip.episodeLine(episode(10, 10, false), true, 20 * 60000));
    }

    private static void place(View root)
    {
        for (int i = 0; i < 3; i++) {
            root.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                         View.MeasureSpec.makeMeasureSpec(600, View.MeasureSpec.EXACTLY));
            root.layout(0, 0, 1920, 600);
            root.getViewTreeObserver().dispatchOnPreDraw();
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        }
    }

    /** #295: the strip opens with the playing card whole, at the left margin where the first card stands. */
    @Test
    public void episodesOpenWithThePlayingCardWholeAtTheMargin()
    {
        Fixture fixture = new Fixture();
        for (int i = 1; i <= 24; i++)
            fixture.episodes.add(episode(i, i, i < 10));
        Host host = host(fixture);
        try {
            assertTrue(host.strip.open());
            View root = host.strip.view().getRootView();
            place(root);
            View playing = host.strip.cardViews().get(9);
            int[] at = new int[2];
            playing.getLocationInWindow(at);
            int[] row = new int[2];
            View scroll = (View) playing.getParent().getParent();
            scroll.getLocationInWindow(row);
            assertEquals("whole, at the margin", row[0], at[0]);
            assertTrue("the ones before it are off to the left", scroll.getScrollX() > 0);
        } finally {
            host.controller.pause().stop().destroy();
        }
    }

    private static Uri picture(String name, int colour) throws Exception
    {
        java.io.File file = java.io.File.createTempFile(name, ".png");
        android.graphics.Bitmap bitmap =
            android.graphics.Bitmap.createBitmap(160, 90, android.graphics.Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(colour);
        try (java.io.FileOutputStream out = new java.io.FileOutputStream(file)) {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out);
        }
        return Uri.fromFile(file);
    }

    private static android.widget.ImageView image(View view)
    {
        if (view instanceof android.widget.ImageView)
            return (android.widget.ImageView) view;
        if (view instanceof android.view.ViewGroup)
            for (int i = 0; i < ((android.view.ViewGroup) view).getChildCount(); i++) {
                android.widget.ImageView found = image(((android.view.ViewGroup) view).getChildAt(i));
                if (found != null)
                    return found;
            }
        return null;
    }

    private static void waitForPictures(Host host) throws Exception
    {
        long end = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(20);
        while (System.nanoTime() < end) {
            place(host.strip.view().getRootView());
            boolean all = true;
            for (View card : host.strip.cardViews())
                all &= image(card).getDrawable() != null;
            if (all)
                return;
            // Picasso hands its pictures over in batches, a fifth of a second apart on the test's own clock.
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                .idleFor(java.time.Duration.ofMillis(250));
            Thread.sleep(20);
        }
    }

    private static void ownPicasso()
    {
        try {
            com.squareup.picasso.Picasso.setSingletonInstance(
                new com.squareup.picasso.Picasso.Builder(org.robolectric.RuntimeEnvironment.getApplication()).build());
        } catch (IllegalStateException alreadyThere) {
        }
    }

    /** #295: an episode with no still, or one that can't be had, shows the show's own picture. */
    @Test
    public void anEpisodeWithNoStillShowsTheShowsPicture() throws Exception
    {
        ownPicasso();
        Uri show = picture("show", 0xff336699);
        Fixture fixture = new Fixture();
        fixture.episodes.add(episode(10, 10, false, 1000, null, show));
        fixture.episodes.add(episode(11, 11, false, 1000, Uri.parse("file:///nowhere/still.png"), show));
        Host host = host(fixture);
        try {
            assertTrue(host.strip.open());
            waitForPictures(host);
            for (View card : host.strip.cardViews())
                assertTrue("a card is blank", image(card).getDrawable() != null);
        } finally {
            host.controller.pause().stop().destroy();
        }
    }

    /** #293: a part whose own frame never comes shows the film's picture, not a blank card. */
    @Test
    public void aPartIsNeverLeftBlank() throws Exception
    {
        ownPicasso();
        Fixture fixture = new Fixture();
        fixture.parts = parts();
        fixture.backdrop = picture("film", 0xff996633);
        fixture.frames = (at, callback) -> { };
        Host host = host(fixture);
        try {
            assertTrue(host.strip.open());
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                .idleFor(java.time.Duration.ofMillis(PlayerPartsStrip.SLOW_PICTURE_MS));
            waitForPictures(host);
            for (View card : host.strip.cardViews())
                assertTrue("a card is blank", image(card).getDrawable() != null);
        } finally {
            host.controller.pause().stop().destroy();
        }
    }

    @Test
    public void backClosesTheRowAndReturnsToTheBar()
    {
        Fixture fixture = new Fixture();
        fixture.parts = parts();
        Host host = host(fixture);
        try {
            assertFalse(host.strip.back());
            assertTrue(host.strip.open());
            assertTrue(host.strip.back());
            assertFalse(host.strip.expanded());
            assertTrue(host.bar.hasFocus());
            assertEquals(-1, host.lit[0]);
        } finally {
            host.controller.pause().stop().destroy();
        }
    }

    /**
     * R184 (owner, 14 Dec; PLAYER.md "no bars"): the cards drew a white bar along their foot. Now the only sign of
     * progress is the corner badge: a pie on the part playing, a tick on one already played.
     */
    @Test
    @Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    public void cardsShowTheCornerBadgeAndNoBar() throws Exception
    {
        Fixture fixture = new Fixture();
        fixture.parts = parts();
        fixture.position = 700000;
        Host host = host(fixture);
        try {
            assertTrue(host.strip.open());
            for (View card : host.strip.cardViews())
                assertFalse("no bar along a card's foot", holdsBar(card));
            View played = host.strip.cardViews().get(0).findViewWithTag("progress.badge");
            View playing = host.strip.cardViews().get(1).findViewWithTag("progress.badge");
            View ahead = host.strip.cardViews().get(2).findViewWithTag("progress.badge");
            assertTrue("a tick on the part already played", played != null);
            assertTrue("a pie on the part playing", playing != null);
            assertTrue("nothing on a part not reached", ahead == null);
            View root = host.strip.view().getRootView();
            root.setBackgroundColor(0xff000000);
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
                .idleFor(java.time.Duration.ofMillis(PlayerPartsStrip.SLOW_PICTURE_MS));
            place(root);
            com.archos.mediacenter.video.leanback.PreviewPagesTest.capture(root, "r184-strip-cards-no-bar");
        } finally {
            host.controller.pause().stop().destroy();
        }
    }

    private static boolean holdsBar(View view)
    {
        if (view instanceof PlayerPartsStrip.ProgressLine)
            return true;
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++)
                if (holdsBar(group.getChildAt(i)))
                    return true;
        }
        return false;
    }

    @Test
    public void timesReadLikeTheMockUps()
    {
        assertEquals("0:52", PlayerPartsStrip.time(52000));
        assertEquals("11:40", PlayerPartsStrip.time(700000));
        assertEquals("1:02:05", PlayerPartsStrip.time(3725000));
    }
}
