package com.archos.mediacenter.video.utils;

import static org.junit.Assert.assertEquals;

import android.app.Activity;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

/** R346: what a view asks of its window ends when the view leaves it. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, application = android.app.Application.class)
public class WhileOnScreenTest
{
    private ActivityController<Activity> screen;
    private FrameLayout page;
    private View view;
    private int told;

    @Before
    public void open()
    {
        screen = Robolectric.buildActivity(Activity.class).setup();
        page = new FrameLayout(screen.get());
        screen.get().setContentView(page);
        view = new View(screen.get());
    }

    @After
    public void close()
    {
        screen.pause().stop().destroy();
    }

    private ViewTreeObserver window()
    {
        return page.getViewTreeObserver();
    }

    @Test
    public void aViewIsToldOfEachPictureOnlyWhileItIsThere()
    {
        WhileOnScreen.beforeEachPicture(view, () ->
        {
            told++;
            return true;
        });
        window().dispatchOnPreDraw();
        assertEquals("not there yet", 0, told);
        page.addView(view);
        window().dispatchOnPreDraw();
        window().dispatchOnPreDraw();
        assertEquals("each picture, once", 2, told);
        page.removeView(view);
        window().dispatchOnPreDraw();
        assertEquals("it has gone", 2, told);
        page.addView(view);
        window().dispatchOnPreDraw();
        assertEquals("it is back", 3, told);
    }

    @Test
    public void aViewAlreadyThereIsToldToo()
    {
        page.addView(view);
        WhileOnScreen.beforeEachPicture(view, () ->
        {
            told++;
            return true;
        });
        window().dispatchOnPreDraw();
        assertEquals(1, told);
        page.removeView(view);
        window().dispatchOnPreDraw();
        assertEquals(1, told);
    }

    @Test
    public void onlyTheNextPicture()
    {
        page.addView(view);
        WhileOnScreen.beforeNextPicture(view, () -> told++);
        window().dispatchOnPreDraw();
        window().dispatchOnPreDraw();
        assertEquals(1, told);
    }

    @Test
    public void aViewThatLeavesBeforeItsPictureIsForgotten()
    {
        page.addView(view);
        WhileOnScreen.beforeNextPicture(view, () -> told++);
        page.removeView(view);
        window().dispatchOnPreDraw();
        assertEquals("its picture never came", 0, told);
        page.addView(view);
        window().dispatchOnPreDraw();
        assertEquals("nor does it come later", 0, told);
    }

    @Test
    public void whatAViewAsksBeforeItIsThereIsKept()
    {
        WhileOnScreen.beforeNextPicture(view, () -> told++);
        page.addView(view);
        window().dispatchOnPreDraw();
        window().dispatchOnPreDraw();
        assertEquals(1, told);
    }

    @Test
    public void picturesUntilItIsDone()
    {
        page.addView(view);
        WhileOnScreen.beforePictures(view, () -> ++told == 3);
        for (int picture = 0; picture < 6; picture++)
        {
            window().dispatchOnPreDraw();
        }
        assertEquals(3, told);
    }

    @Test
    public void layoutsAndTheFocusToo()
    {
        WhileOnScreen.afterEachLayout(view, () -> told++);
        page.addView(view);
        int before = told;
        window().dispatchOnGlobalLayout();
        assertEquals(before + 1, told);
        page.removeView(view);
        int gone = told;
        window().dispatchOnGlobalLayout();
        assertEquals(gone, told);
        int[] moves = {0};
        View first = new View(screen.get());
        View second = new View(screen.get());
        for (View card : new View[] {first, second})
        {
            card.setFocusable(true);
            card.setFocusableInTouchMode(true);
            page.addView(card, new FrameLayout.LayoutParams(50, 50));
        }
        first.requestFocus();
        WhileOnScreen.focusMoves(first, (from, to) -> moves[0]++);
        second.requestFocus();
        assertEquals(1, moves[0]);
        page.removeView(first);
        int left = moves[0];
        second.clearFocus();
        second.requestFocus();
        assertEquals("the first card has gone", left, moves[0]);
    }
}
