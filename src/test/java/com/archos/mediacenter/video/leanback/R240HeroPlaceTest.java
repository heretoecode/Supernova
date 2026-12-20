package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.graphics.Color;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import java.time.Duration;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * R240 (with R199 and R226; owner, 18 Dec): the hero jumped up 104 px at cold starts, when it changed by itself with
 * focus in the top bar, after Back from the player and after scrolling to the foot of Home and back. Its place was
 * measured from where the card was drawn, so a page still moving (104 px) was baked into its padding. One test per
 * trigger: each ends with the hero's top at 112 px at 1080p. Made-up layout, no real titles.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w1920dp-h1080dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R240HeroPlaceTest
{
    private static final int SHIFT = 104;
    private ActivityController<Activity> host;
    private FrameLayout page;
    private FrameLayout list;
    private LinearLayout holder;
    private View card;

    @Before
    public void setUp()
    {
        host = Robolectric.buildActivity(Activity.class).setup().visible();
        Activity activity = host.get();
        page = new FrameLayout(activity);
        page.setBackgroundColor(Color.BLACK);
        list = new FrameLayout(activity);
        // The list starts 20 px down with its own top padding, as Home's (the bar's inset and 10 dp).
        list.setPadding(0, 40, 0, 0);
        FrameLayout.LayoutParams listAt = new FrameLayout.LayoutParams(-1, -1);
        listAt.topMargin = 20;
        page.addView(list, listAt);
        holder = new LinearLayout(activity);
        holder.setOrientation(LinearLayout.VERTICAL);
        holder.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        list.addView(holder, new FrameLayout.LayoutParams(-1, 112 + TvLayout.heroHeight(activity) + 4));
        card = newCard();
        activity.setContentView(page);
        settle();
    }

    @After
    public void tearDown()
    {
        host.pause().stop().destroy();
    }

    private View newCard()
    {
        View made = new View(host.get());
        made.setBackgroundColor(Color.rgb(40, 90, 160));
        LinearLayout.LayoutParams size =
            new LinearLayout.LayoutParams(TvLayout.heroWidth(host.get()), TvLayout.heroHeight(host.get()));
        holder.addView(made, size);
        return made;
    }

    private void settle()
    {
        for (int i = 0; i < 6; i++)
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(20));
    }

    private int top()
    {
        int[] at = new int[2];
        card.getLocationInWindow(at);
        return at[1];
    }

    @Test
    public void aColdStartWithAWrongFirstMeasurementEndsAt112()
    {
        // The window is still settling: the whole page drawn 104 px low at the first frames.
        page.setTranslationY(SHIFT);
        HeroPin.follow(list, holder, card, "first_frame");
        HeroPin.pin(list, holder, card);
        settle();
        page.setTranslationY(0);
        page.requestLayout();
        settle();
        assertEquals("the hero's top at 112 px", TvLayout.heroTop(host.get()), top());
        assertEquals(112, TvLayout.heroTop(host.get()));
    }

    @Test
    public void anAutomaticChangeWithFocusInTheTopBarEndsAt112() throws Exception
    {
        HeroPin.follow(list, holder, card, "first_frame");
        settle();
        // Focus in the top bar: the page offset while the hero changes by itself; the new card is bound then.
        page.setTranslationY(-SHIFT);
        holder.removeAllViews();
        card = newCard();
        HeroPin.pin(list, holder, card);
        HeroPin.follow(list, holder, card, "change");
        settle();
        page.setTranslationY(0);
        settle();
        assertEquals(TvLayout.heroTop(host.get()), top());
        PreviewPagesTest.capture(page, "r240-hero-at-112");
    }

    @Test
    public void backFromThePlayerEndsAt112()
    {
        HeroPin.follow(list, holder, card, "first_frame");
        settle();
        // Back from the player: Home comes back sliding in, the hero attached again while it moves.
        list.removeView(holder);
        settle();
        page.setTranslationY(SHIFT);
        list.addView(holder, new FrameLayout.LayoutParams(-1, holder.getHeight()));
        settle();
        page.setTranslationY(0);
        settle();
        assertEquals(TvLayout.heroTop(host.get()), top());
    }

    @Test
    public void scrollingToTheFootAndBackEndsAt112()
    {
        HeroPin.follow(list, holder, card, "first_frame");
        settle();
        // Scrolled down by the hero's lift and laid out there, then back to the top.
        list.scrollTo(0, SHIFT);
        list.requestLayout();
        settle();
        HeroPin.pin(list, holder, card);
        list.scrollTo(0, 2000);
        list.requestLayout();
        settle();
        list.scrollTo(0, 0);
        list.requestLayout();
        settle();
        assertEquals(TvLayout.heroTop(host.get()), top());
    }

    @Test
    public void theLayoutTopIgnoresEveryOffset()
    {
        int still = HeroPin.layoutTop(list);
        page.setTranslationY(SHIFT);
        list.setTranslationY(-30);
        assertEquals(still, HeroPin.layoutTop(list));
        assertTrue("an offset page counts as moving", HeroPin.moving(card));
        page.setTranslationY(0);
        list.setTranslationY(0);
        assertTrue(!HeroPin.moving(card));
    }
}
