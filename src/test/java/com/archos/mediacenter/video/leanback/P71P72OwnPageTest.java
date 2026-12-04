package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.view.View;
import android.widget.FrameLayout;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.CustomApplication;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;
import org.robolectric.util.ReflectionHelpers;

/**
 * P71, P72 (REVIEW_0158_18; BRIEF_0158_E §2). Your own page (Documentaries) showed "Nothing on this page yet" for a
 * moment before loading: it was handed an empty library before the real one was read. And going from it to TV Shows,
 * focus jumped back to the Documentaries tab the window had kept. Fail before; pass after.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P71P72OwnPageTest
{
    /** Holds the library read back until the test lets it run. */
    static final class HeldWorker extends AbstractExecutorService
    {
        final List<Runnable> held = new ArrayList<>();
        boolean shut;

        @Override
        public void execute(Runnable work)
        {
            held.add(work);
        }

        void runHeld()
        {
            for (Runnable work : new ArrayList<>(held))
                work.run();
            held.clear();
        }

        @Override
        public void shutdown()
        {
            shut = true;
        }

        @Override
        public List<Runnable> shutdownNow()
        {
            shut = true;
            return new ArrayList<>(held);
        }

        @Override
        public boolean isShutdown()
        {
            return shut;
        }

        @Override
        public boolean isTerminated()
        {
            return shut;
        }

        @Override
        public boolean awaitTermination(long timeout, TimeUnit unit)
        {
            return true;
        }
    }

    private Object cachedBefore;

    @Before
    public void setUp()
    {
        Shadows.shadowOf(RuntimeEnvironment.getApplication())
            .grantPermissions("app.supernova.player.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION");
        PreviewAsyncFixtures.offlineTransport();
        PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication())
            .edit()
            .putBoolean("try_new_ui", true)
            .putBoolean("supernova_onboarding_complete", true)
            .commit();
        cachedBefore = PreviewLibraryLoader.cached;
        PreviewLibraryLoader.cached = null;
    }

    @After
    public void tearDown() throws Exception
    {
        CustomLibraryActivity.workers = Executors::newSingleThreadExecutor;
        PreviewLibraryLoader.cached = (PreviewLibraryLoader.Snapshot)cachedBefore;
        PreviewAsyncFixtures.drain();
    }

    private static List<String> titles(PreviewPages pages)
    {
        List<String> titles = new ArrayList<>();
        List<?> cells = ReflectionHelpers.getField(pages, "cells");
        for (Object cell : cells)
            titles.add(ReflectionHelpers.getField(cell, "title"));
        return titles;
    }

    @Test
    public void ownPageSaysLoadingUntilItsLibraryIsRead() throws Exception
    {
        CustomLibraryPage page = new CustomLibraryPage();
        page.name = "Documentaries";
        assertTrue(page.save(RuntimeEnvironment.getApplication()));
        HeldWorker worker = new HeldWorker();
        CustomLibraryActivity.workers = () -> worker;
        var host = Robolectric.buildActivity(CustomLibraryActivity.class).setup().visible();
        try {
            Object workspace = ReflectionHelpers.getField(host.get(), "workspace");
            PreviewPages pages = ReflectionHelpers.getField(workspace, "sharedLibrary");
            List<String> before = titles(pages);
            assertFalse("before it loads: " + before, before.contains("Nothing on this page yet"));
            assertTrue("before it loads: " + before, before.contains("Loading…"));
            View root = host.get().findViewById(android.R.id.content);
            PreviewPagesTest.layout(root);
            PreviewPagesTest.capture(root, "p71-own-page-loading");
            // The library is read (an empty one here): only now may the page say there is nothing.
            worker.runHeld();
            ShadowLooper.idleMainLooper();
            List<String> after = titles(pages);
            assertFalse(after.contains("Loading…"));
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void arrivingOnTvShowsFromYourOwnPageFocusesTvShows()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        FrameLayout content = new FrameLayout(activity);
        TopNavigation navigation = new TopNavigation(activity, content, index -> {
        }, () -> true);
        activity.setContentView(navigation);
        navigation.selectTab(2);
        PreviewPagesTest.layout(navigation);
        View documentaries = navigation.findViewWithTag("semantic:topnav.custom");
        documentaries.setVisibility(View.VISIBLE);
        assertTrue(documentaries.requestFocus());
        // The window comes back with the tab it kept; TV Shows was already the main screen's page.
        navigation.selectTab(2);
        assertTrue("the old behaviour: focus stays on the page left behind", documentaries.isFocused());
        MainFragment.focusArrivedTab(navigation, navigation);
        ShadowLooper.idleMainLooper();
        View focused = navigation.findFocus();
        assertNotEquals(documentaries, focused);
        assertEquals("semantic:topnav.tv", focused.getTag());
    }
}
