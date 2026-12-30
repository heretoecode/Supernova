package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.net.Uri;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.widget.TextView;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.leanback.TopNavigationTest;
import com.archos.mediacenter.video.leanback.filebrowsing.BrowserSelection;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.io.File;
import java.time.Duration;

/** #323: Include puts a folder back in the library in one press; its notice offers Undo. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
public final class IncludeInOnePressTest
{
    private static final int WIDTH = 1920;
    private static final int HEIGHT = 1080;
    @Rule public TemporaryFolder folder = new TemporaryFolder();
    private ActivityController<TopNavigationTest.Host> host;
    private FolderBrowser browser;

    @Before
    public void aScreen()
    {
        ArchosUtils.setGlobalContext(RuntimeEnvironment.getApplication());
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
    }

    @After
    public void close()
    {
        host.pause().stop().destroy();
    }

    @Test
    public void includeAddsTheFolder() throws Exception
    {
        File shows = folder.newFolder("Lantern Street (2019) {tmdb-123}");
        Uri place = Uri.fromFile(shows);
        LibraryChanges.apply(host.get(), selection -> selection.exclude(place));
        assertTrue(LibraryChanges.excluded(host.get(), place));
        browser = new FolderBrowser(host.get(), (file, inLibrary) -> {
        }, () -> {
        });
        host.get().setContentView(browser);
        browser.start(Uri.fromFile(folder.getRoot()), "Drive");
        View row = waitFor(shows.getName());
        assertEquals("Excluded", pill(shows));
        row.requestFocus();
        settle();
        host.get().dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT));
        host.get().dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_RIGHT));
        row.performClick();
        settle();
        assertFalse("one press", LibraryChanges.excluded(host.get(), place));
        assertTrue("in the library", LibraryChanges.inLibrary(host.get()).stream().anyMatch(
            uri -> BrowserSelection.canonical(uri).equals(BrowserSelection.canonical(place))));
        assertEquals("In library", pill(shows));
        View notice = ShadowDialog.getLatestDialog().getWindow().getDecorView();
        assertEquals("Lantern Street (2019) included in your library", words(notice, "title") + words(notice, "ending"));
        notice.findViewWithTag("undo.notice.undo").performClick();
        settle();
        assertTrue("Undo", LibraryChanges.excluded(host.get(), place));
        assertEquals("Excluded", pill(shows));
    }

    private String pill(File file)
    {
        return ((TextView) browser.findViewWithTag("files.pill:" + file.getName())).getText().toString();
    }

    private static String words(View notice, String part)
    {
        return ((TextView) notice.findViewWithTag("undo.notice." + part)).getText().toString();
    }

    private View waitFor(String name) throws Exception
    {
        long until = System.currentTimeMillis() + 60_000;
        while (item(name) == null && System.currentTimeMillis() < until)
        {
            Thread.sleep(20);
            settle();
        }
        settle();
        assertNotNull(name, item(name));
        return item(name);
    }

    private View item(String name)
    {
        return browser.findViewWithTag(FolderBrowser.itemTag(name));
    }

    private void settle()
    {
        for (int i = 0; i < 3; i++)
        {
            browser.measure(View.MeasureSpec.makeMeasureSpec(WIDTH, View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(HEIGHT, View.MeasureSpec.EXACTLY));
            browser.layout(0, 0, WIDTH, HEIGHT);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(40));
        }
    }
}
