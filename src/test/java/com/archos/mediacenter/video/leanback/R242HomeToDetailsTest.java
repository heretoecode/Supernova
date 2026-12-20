package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.view.View;
import android.widget.TextView;

import androidx.leanback.widget.ArrayObjectAdapter;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.details.PreviewMoviePage;
import com.squareup.picasso.Picasso;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * R220 / R242 (owner, 18 Dec; video 124414): from Home, Details showed the name as text for 1.25 s, then swapped to
 * the logo, with nothing focused for 1.3 s. Now its first frame has Home's logo and the focus on Play; a title with
 * no logo kept shows nothing in the logo's space (never the name as a stand-in) until the lookup answers.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R242HomeToDetailsTest
{
    @Before
    public void offline()
    {
        PreviewAsyncFixtures.offlineTransport();
        try {
            Picasso.get();
        } catch (IllegalStateException e) {
            Picasso.setSingletonInstance(new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
    }

    @After
    public void drain() throws Exception
    {
        PreviewAsyncFixtures.drain();
    }

    private static Movie film(long id)
    {
        return new Movie(id, "/fixture/" + id, "Example Film", id, "Synopsis", 2024, 7, "12", null, 100000, 0, 0,
                         0, false, false, false, false, 1, 0, 1920, 1080, "", "", null, null, 0, 1, 0, 0);
    }

    @Test
    public void theFirstFrameHasHomesLogoAndPlayHasTheFocus() throws Exception
    {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            Bitmap logo = Bitmap.createBitmap(200, 60, Bitmap.Config.ARGB_8888);
            logo.eraseColor(Color.WHITE);
            HeroHandOff.giveLogo("video:41", logo);
            PreviewMoviePage page = new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {
            }, () -> {
            }, uri -> {
            });
            TopNavigation nav = new TopNavigation(host.get(), page, i -> {
            }, page::atTop);
            nav.selectTab(1);
            host.get().setContentView(nav);
            page.bind(film(41));
            page.focusInFirstFrame();
            // The first frame: just before it is drawn, with nothing else run yet.
            nav.getViewTreeObserver().dispatchOnPreDraw();
            TextView title = title(page);
            assertSame("Home's logo in the first frame", logo, OfficialTitleArtwork.logoBitmap(title));
            assertEquals("no name under the logo", Color.TRANSPARENT, title.getCurrentTextColor());
            View focused = page.findFocus();
            assertTrue("Play has the focus in the first frame, not " + focused,
                       focused instanceof TextView && ((TextView) focused).getText().toString().matches("Play|Resume"));
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void withNoLogoKeptTheSpaceStaysEmptyUntilTheLookupAnswers() throws Exception
    {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreviewMoviePage page = new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {
            }, () -> {
            }, uri -> {
            });
            TopNavigation nav = new TopNavigation(host.get(), page, i -> {
            }, page::atTop);
            nav.selectTab(1);
            host.get().setContentView(nav);
            page.bind(film(42));
            TextView title = title(page);
            assertNull("no logo kept", OfficialTitleArtwork.logoBitmap(title));
            assertEquals("the name is not a stand-in while the logo loads", Color.TRANSPARENT,
                         title.getCurrentTextColor());
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void aLateLogoFadesIn()
    {
        assertTrue("a short fade, not a one-frame swap", OfficialTitleArtwork.FADE_MS >= 150
                                                         && OfficialTitleArtwork.FADE_MS <= 300);
    }

    private static TextView title(PreviewMoviePage page)
    {
        TextView found = find(page, "Example Film");
        assertTrue("the title view", found != null);
        return found;
    }

    private static TextView find(View view, String text)
    {
        if (view instanceof TextView && text.equals(((TextView) view).getText().toString()))
            return (TextView) view;
        if (view instanceof android.view.ViewGroup)
            for (int i = 0; i < ((android.view.ViewGroup) view).getChildCount(); i++) {
                TextView found = find(((android.view.ViewGroup) view).getChildAt(i), text);
                if (found != null)
                    return found;
            }
        return null;
    }
}
