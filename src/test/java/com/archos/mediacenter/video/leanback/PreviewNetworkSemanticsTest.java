package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.net.Uri;
import android.view.View;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.R;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import java.util.*;
import static org.junit.Assert.*;

/** Home before the owner has set the library up. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class PreviewNetworkSemanticsTest {
    @Before
    public void isolatePreviewTransport() {
        PreviewAsyncFixtures.offlineTransport();
    }

    @After
    public void drainPreviewWorkers() throws Exception {
        PreviewAsyncFixtures.drain();
    }

    @Before
    public void configuredLibraryFixture() {
        PreferenceManager
            .getDefaultSharedPreferences(RuntimeEnvironment.getApplication())
            .edit()
            .putBoolean("supernova_onboarding_complete", true)
            .commit();
    }

    @Test
    public void unconfirmedHomeCannotBeReplacedByUnexpectedIndexedMedia() {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreferenceManager.getDefaultSharedPreferences(host.get())
                .edit()
                .putBoolean("supernova_onboarding_complete", false)
                .commit();
            PreviewPages pages = new PreviewPages(host.get(), (holder, item) -> {
            });
            ReflectionHelpers.setField(pages, "sourcesLoading", true);
            host.get().setContentView(pages);
            var snapshot = new PreviewLibraryLoader.Snapshot();
            var entry = new PreviewPagesTest().episode(1, 0, false, 0, 1);
            entry.heroEligible = true;
            entry.backdrop = Uri.parse("file:///fixture/artwork");
            snapshot.featured.add(entry);
            snapshot.episodes.add(entry);
            snapshot.technical.add(entry);
            pages.setSnapshot(snapshot);
            PreviewPagesTest.layout(pages);
            // ONBOARDING.md: until its first set-up is done, Home is the set-up and nothing else.
            assertNotNull(pages.findViewWithTag("onboarding"));
            assertNull(pages.findViewWithTag("hero:info"));
            assertNull(pages.findViewWithTag("semantic:network.category.network_shares"));
            assertNull(
                "No network scan action during first setup", PreviewPagesTest.findText(pages, "Network Scanning"));
            java.util.List<PreviewPages.Cell> cells = ReflectionHelpers.getField(pages, "cells");
            assertFalse(cells.stream().anyMatch(cell -> cell.value instanceof PreviewLibraryLoader.Entry));

        } finally {
            host.pause().stop().destroy();
        }
    }

    private static Object identity(View view) {
        return view.getTag(R.id.preview_diagnostic_semantic);
    }
}
