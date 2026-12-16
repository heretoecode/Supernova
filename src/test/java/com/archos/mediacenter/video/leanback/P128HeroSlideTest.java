package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.Test;

/**
 * P128 (owner, 11 Dec; `hero-slide/01`, a little slower): the hero slides like a row over about 600 ms, easing out;
 * the whole card moves, the next from the right as the current leaves to the left (Left: the other way); the two
 * cards move together one step apart; the cross-fade is gone.
 */
public class P128HeroSlideTest
{
    private static final int STEP = 1800;

    @Test
    public void lastsAboutSixHundredMillisecondsEasingOut()
    {
        assertEquals(600, HeroSlide.DURATION_MS);
        assertEquals(0f, HeroSlide.progress(0f), 0.001f);
        assertEquals(1f, HeroSlide.progress(1f), 0.001f);
        assertTrue("fast first (easing out)", HeroSlide.progress(.5f) > .7f);
    }

    @Test
    public void theNextComesInFromTheRightAndTheCurrentLeavesLeft()
    {
        assertEquals(STEP, HeroSlide.incoming(0f, STEP, 1));
        assertEquals(0, HeroSlide.incoming(1f, STEP, 1));
        assertEquals(0, HeroSlide.outgoing(0f, STEP, 1));
        assertEquals(-STEP, HeroSlide.outgoing(1f, STEP, 1));
        for (int i = 0; i <= 20; i++) {
            float t = i / 20f;
            assertEquals("one step apart", STEP, HeroSlide.incoming(t, STEP, 1) - HeroSlide.outgoing(t, STEP, 1));
        }
    }

    @Test
    public void leftOnTheRemoteSlidesTheOtherWay()
    {
        assertEquals(-STEP, HeroSlide.incoming(0f, STEP, -1));
        assertEquals(STEP, HeroSlide.outgoing(1f, STEP, -1));
    }

    @Test
    public void aSliverOfTheNextHeroShowsDuringTheMove()
    {
        int screen = 1920;
        int hero = 1776;
        int left = (screen - hero) / 2;
        int nextLeft = left + hero + HeroSlide.GAP_1080P;
        assertTrue("past the current card", nextLeft > left + hero);
        assertTrue("but still on the screen", nextLeft < screen);
    }

    @Test
    public void homeSlidesInsteadOfCrossFading() throws Exception
    {
        String pages = new String(Files.readAllBytes(Path.of(
            "src/main/java/com/archos/mediacenter/video/leanback/PreviewPages.java")));
        assertTrue(pages.contains("slide(v, featured, outgoing, outgoingWords, featuredDirection, moveDot);"));
        assertFalse(pages.contains("crossFade("));
        assertFalse(Files.exists(Path.of("src/main/java/com/archos/mediacenter/video/leanback/HeroFade.java")));
    }
}
