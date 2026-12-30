package com.archos.mediacenter.video.leanback.scrapping;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Intent;
import android.os.Looper;
import android.view.View;

import androidx.fragment.app.FragmentActivity;

import com.archos.mediacenter.video.leanback.MainActivityLeanback;
import com.archos.mediacenter.video.leanback.TopNavigation;
import com.archos.mediacenter.video.leanback.search.VideoSearchActivity;
import com.archos.mediacenter.video.leanback.settings.SettingsActivity;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;

import java.time.Duration;

/** R371: the words of the top bar on the Fix match page lead where they say. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
public final class FixMatchTopBarTest
{
    private ActivityController<FragmentActivity> host;
    private TopNavigation bar;

    @Before
    public void open()
    {
        host = Robolectric.buildActivity(FragmentActivity.class).setup();
        PreviewMatchFragmentTest.Fixture page = new PreviewMatchFragmentTest.Fixture();
        host.get().getSupportFragmentManager().beginTransaction().add(android.R.id.content, page).commitNow();
        bar = bar(page.requireView());
        assertNotNull(bar);
    }

    @After
    public void close()
    {
        host.pause().stop().destroy();
    }

    private static TopNavigation bar(View page)
    {
        return (TopNavigation) ((android.view.ViewGroup) page).getChildAt(0);
    }

    private Intent choose(String tab)
    {
        View word = bar.findViewWithTag("semantic:topnav." + tab);
        word.performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2));
        return Shadows.shadowOf(host.get()).getNextStartedActivity();
    }

    @Test
    public void settingsAndSearchOpenOverIt()
    {
        assertEquals(SettingsActivity.class.getName(), choose("settings").getComponent().getClassName());
        assertFalse("Back returns to the match", host.get().isFinishing());
        assertEquals(VideoSearchActivity.class.getName(), choose("search").getComponent().getClassName());
        assertFalse(host.get().isFinishing());
    }

    @Test
    public void homeClosesItAndFilesIsWhereItIs()
    {
        assertNull("it is under Files already", choose("network"));
        assertFalse(host.get().isFinishing());
        Intent home = choose("home");
        assertEquals(MainActivityLeanback.class.getName(), home.getComponent().getClassName());
        assertEquals(0, home.getIntExtra("preview_tab", -1));
        assertTrue(host.get().isFinishing());
    }
}
