package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import android.app.Activity;
import android.app.Application;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.widget.FrameLayout;
import android.widget.ImageView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

/** #284: a page far behind lets go of its pictures, and has them again before Back can reach it. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public final class PagePicturesTest
{
    /** A page with one picture that can be loaded again and an icon that can't. */
    private static final class Page
    {
        final ActivityController<Activity> activity = Robolectric.buildActivity(Activity.class).setup();
        final ImageView picture = new ImageView(activity.get());
        final ImageView icon = new ImageView(activity.get());
        final Drawable sign = new ColorDrawable(1);
        int loaded;

        Page()
        {
            FrameLayout page = new FrameLayout(activity.get());
            page.addView(picture);
            page.addView(icon);
            activity.get().setContentView(page);
            icon.setImageDrawable(sign);
            PagePictures.again(picture, this::load);
            load();
        }

        private void load()
        {
            loaded++;
            picture.setImageDrawable(new ColorDrawable(2));
        }
    }

    @Before
    public void watch()
    {
        PagePictures.install(RuntimeEnvironment.getApplication());
    }

    private static Page over(Page below)
    {
        below.activity.pause();
        Page page = new Page();
        below.activity.stop();
        return page;
    }

    @Test
    public void onlyThePageOnScreenAndTheOneBackLeadsToKeepTheirs()
    {
        Page home = new Page();
        Page movies = over(home);
        assertNotNull("Back leads to it", home.picture.getDrawable());
        Page details = over(movies);
        assertNull("two pages behind", home.picture.getDrawable());
        assertSame("an icon stays", home.sign, home.icon.getDrawable());
        assertNotNull(movies.picture.getDrawable());
        assertNotNull(details.picture.getDrawable());

        details.activity.pause();
        movies.activity.restart().start().resume();
        details.activity.stop().destroy();
        assertNotNull("Back leads to it again", home.picture.getDrawable());
        assertEquals(2, home.loaded);
        assertEquals("never let go", 1, movies.loaded);
    }

    @Test
    public void homeFromTheTopBarHasItsPicturesAtOnce()
    {
        Page home = new Page();
        Page movies = over(home);
        Page details = over(movies);
        details.activity.pause();
        home.activity.restart().start();
        assertNotNull(home.picture.getDrawable());
    }
}
