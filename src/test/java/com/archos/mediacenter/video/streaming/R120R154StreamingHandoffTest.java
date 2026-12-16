package com.archos.mediacenter.video.streaming;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/**
 * Streaming hand-off (REVIEW_0158_25 R120, R154): a per-service link table with Netflix's {@code ?source=30} in the
 * address itself, one hand-off for More Like This and Search that tries the title before the app's front page, the
 * honest "Open <service>" pill, and "Test streaming links" in Settings › Diagnostics.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class R120R154StreamingHandoffTest
{
    private static String source(String path) throws Exception
    {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }

    @Test
    public void r154NetflixGetsItsSourceInTheAddress()
    {
        assertEquals("https://www.netflix.com/title/80057281?source=30",
                     StreamingLinks.forApp("Netflix", "https://www.netflix.com/gb/title/80057281?trackId=1"));
        String disney = "https://www.disneyplus.com/series/the-mandalorian/3jLIGMDYINqD";
        assertEquals("Unknown forms pass through unchanged", disney, StreamingLinks.forApp("Disney Plus", disney));
        assertEquals("", StreamingLinks.forApp("Netflix", null));
        Intent intent = StreamingActions.titleIntent("https://www.netflix.com/title/80057281", "com.netflix.ninja");
        assertEquals("https://www.netflix.com/title/80057281?source=30", intent.getDataString());
    }

    @Test
    public void r154ThePillPromisesOnlyWhatTheHandOffDoes()
    {
        assertEquals("Netflix", StreamingLinks.pill("Netflix"));
        assertEquals("Open Disney Plus", StreamingLinks.pill("Disney Plus"));
        assertEquals("Open Amazon Prime Video", StreamingLinks.pill("Amazon Prime Video"));
    }

    @Test
    public void r120ATitleOpensByItsLinkBeforeTheAppsFrontPage()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        assertTrue(StreamingActions.launchTitle(activity, "Netflix", "https://www.netflix.com/title/80057281",
                                                "Stranger Things"));
        Intent sent = Shadows.shadowOf(activity).getNextStartedActivity();
        assertNotNull(sent);
        assertEquals(Intent.ACTION_VIEW, sent.getAction());
        assertEquals("https://www.netflix.com/title/80057281?source=30", sent.getDataString());
        assertTrue(StreamingActions.launchTitle(activity, "Disney Plus", "", "The Mandalorian"));
        Intent search = Shadows.shadowOf(activity).getNextStartedActivity();
        assertEquals("No title link: the app's own search with the title", Intent.ACTION_SEARCH, search.getAction());
        assertEquals("com.disney.disneyplus", search.getPackage());
    }

    @Test
    public void r120r154DetailsSearchAndSettingsUseTheOneHandOff() throws Exception
    {
        String details = source("src/main/java/com/archos/mediacenter/video/leanback/details/PreviewMoviePage.java");
        assertTrue(details.contains("StreamingActions.openTitle("));
        assertFalse("More Like This never opens only the app", details.contains("StreamingActions.openApp("));
        String search = source("src/main/java/com/archos/mediacenter/video/leanback/search/PreviewSearch.java");
        assertTrue(search.contains("StreamingActions.openTitle("));
        assertTrue(search.contains("StreamingLinks.pill(title.service)"));
        String settings = source(
            "src/main/java/com/archos/mediacenter/video/leanback/settings/PreviewSettings.java");
        assertTrue(settings.contains("\"Test streaming links\""));
        String actions = source("src/main/java/com/archos/mediacenter/video/streaming/StreamingActions.java");
        assertTrue("The report records the route and the address's form",
                   actions.contains("\"how\",") && actions.contains("\"address_form\", addressForm(address)"));
    }
}
