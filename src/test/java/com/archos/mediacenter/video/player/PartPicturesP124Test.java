package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Color;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * P124 (owner, 11 Dec; R62: a plain red first card, and every card the same with seek preview off): the opening card
 * keeps the episode's still; others a frame about 10% in; dull frames are tried again; no two cards alike.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PartPicturesP124Test
{
    /** A frame with real detail, different for each seed. */
    static Bitmap lively(long seed)
    {
        Bitmap frame = Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888);
        java.util.Random random = new java.util.Random(seed * 7919L + 13);
        for (int y = 0; y < 9; y++)
            for (int x = 0; x < 16; x++) {
                int light = 30 + random.nextInt(190);
                frame.setPixel(x, y, Color.rgb(light, light, light));
            }
        return frame;
    }

    static Bitmap flat(int colour)
    {
        Bitmap frame = Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888);
        frame.eraseColor(colour);
        return frame;
    }

    private static PlaybackParts episode()
    {
        return PlaybackParts.merge(List.of(
            new PlaybackParts.Part("Opening", PlaybackParts.Kind.CHAPTER, 0, 600000),
            new PlaybackParts.Part("Chapter", PlaybackParts.Kind.CHAPTER, 600000, 1800000)), List.of(), List.of(),
            1800000, true);
    }

    @Test
    public void theOpeningCardKeepsTheEpisodesStill()
    {
        Bitmap still = lively(1);
        List<Long> asked = new ArrayList<>();
        PartPictures pictures = new PartPictures(episode(), still, true, (at, callback) -> {
            asked.add(at);
            callback.accept(lively(at));
        }, picture -> {});
        assertSame("the opening card keeps the still", still, pictures.pictures().get(0).bitmap);
        assertEquals("only the chapter asks for a frame, 2 min into a 20 min part", List.of(720000L), asked);
    }

    @Test
    public void aRedLogoOrBlackFrameIsTriedAgainAndTheBestKept()
    {
        List<Long> asked = new ArrayList<>();
        Bitmap good = lively(5);
        PartPictures pictures = new PartPictures(episode(), null, false, (at, callback) -> {
            asked.add(at);
            int n = asked.size();
            callback.accept(n == 1 ? flat(0xFF8B0000) : n == 2 ? flat(Color.BLACK) : n == 3 ? good : lively(at));
        }, picture -> {});
        assertEquals("the red logo card and the black frame are passed over", good,
                     pictures.pictures().get(0).bitmap);
        assertEquals("the opening card, then later each try", List.of(60000L, 63000L, 66000L, 720000L), asked);
        assertTrue(PartPictures.score(flat(0xFF8B0000)) < PartPictures.GOOD);
        assertTrue(PartPictures.score(flat(Color.WHITE)) < PartPictures.GOOD);
        assertTrue(PartPictures.score(good) >= PartPictures.GOOD);
    }

    /** #293: the named parts showed nothing while better frames were looked for: the first is shown at once. */
    @Test
    public void theFirstFrameIsShownWhileALivelierOneIsLookedFor()
    {
        List<java.util.function.Consumer<Bitmap>> waiting = new ArrayList<>();
        List<Bitmap> shown = new ArrayList<>();
        PlaybackParts named = PlaybackParts.merge(List.of(
            new PlaybackParts.Part("Intro", PlaybackParts.Kind.CHAPTER, 0, 60000)), List.of(), List.of(), 60000, true);
        new PartPictures(named, null, false, (at, callback) -> waiting.add(callback), picture -> {
            shown.add(picture.bitmap);
        });
        Bitmap plain = flat(0xFF8B0000);
        waiting.get(0).accept(plain);
        assertEquals("shown straight away", List.of(plain), shown);
        Bitmap good = lively(3);
        waiting.get(1).accept(good);
        assertSame("then the better one", good, shown.get(shown.size() - 1));
    }

    @Test
    public void twoCardsNeverShowTheSamePictureWhenAnotherCanBeFound()
    {
        Bitmap same = lively(9);
        List<Long> asked = new ArrayList<>();
        PartPictures pictures = new PartPictures(episode(), null, false, (at, callback) -> {
            asked.add(at);
            callback.accept(asked.size() <= 2 ? same : lively(at));
        }, picture -> {});
        assertSame(same, pictures.pictures().get(0).bitmap);
        assertNotSame("the second card looked again", same, pictures.pictures().get(1).bitmap);
        assertEquals(3, asked.size());
    }

    @Test
    public void framesAreTakenTenPercentInBetweenTenSecondsAndTwoMinutes()
    {
        assertEquals(10000, PartPictures.pictureAt(
            new PlaybackParts.Part("Short", PlaybackParts.Kind.CHAPTER, 0, 60000)));
        assertEquals(30000 + 30000, PartPictures.pictureAt(
            new PlaybackParts.Part("Middle", PlaybackParts.Kind.CHAPTER, 30000, 330000)));
        assertEquals(120000, PartPictures.pictureAt(
            new PlaybackParts.Part("Long", PlaybackParts.Kind.CHAPTER, 0, 3000000)));
        assertEquals(4000, PartPictures.pictureAt(
            new PlaybackParts.Part("Tiny", PlaybackParts.Kind.CHAPTER, 0, 8000)));
    }
}
