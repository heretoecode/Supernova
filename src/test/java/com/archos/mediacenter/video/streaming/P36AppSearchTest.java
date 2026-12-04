package com.archos.mediacenter.video.streaming;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.app.SearchManager;
import android.content.Intent;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * P36 (owner, 27 Nov): "On Netflix" opened the app, not the title. Where the app won't take the title link, its own
 * search opens with the title filled in, before falling back to the app's home.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class P36AppSearchTest {
    @Test
    public void theAppsSearchCarriesTheTitle() {
        List<Intent> intents = StreamingActions.searchIntents("The Agency", "com.netflix.ninja");
        assertEquals(2, intents.size());
        for (Intent intent : intents) {
            assertEquals("com.netflix.ninja", intent.getPackage());
            assertEquals("The Agency", intent.getStringExtra(SearchManager.QUERY));
        }
        assertEquals(Intent.ACTION_SEARCH, intents.get(0).getAction());
    }

    @Test
    public void noTitleNoSearch() {
        assertTrue(StreamingActions.searchIntents("", "com.netflix.ninja").isEmpty());
    }
}
