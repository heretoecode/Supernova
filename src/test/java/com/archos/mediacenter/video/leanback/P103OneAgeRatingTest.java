package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.streaming.StreamingRepository;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * P103 (owner's video IMG_5836, 6 Dec): Home's hero said 12A, Details PG-13 for the same film. Details fell back to
 * the film's stored (US) rating while Home read the kept ratings for the country set in Settings. Both read the one
 * country rating now.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class P103OneAgeRatingTest
{
    private static final long FILM = 693134;

    @Test
    public void homeAndDetailsGiveTheSameRating() throws Exception
    {
        Context context = RuntimeEnvironment.getApplication();
        PreferenceManager.getDefaultSharedPreferences(context).edit()
            .putString(StreamingRepository.COUNTRY, "GB").commit();
        JSONObject releases = new JSONObject("{\"results\":["
            + "{\"iso_3166_1\":\"US\",\"release_dates\":[{\"certification\":\"PG-13\",\"type\":3}]},"
            + "{\"iso_3166_1\":\"GB\",\"release_dates\":[{\"certification\":\"12A\",\"type\":3}]}]}");
        PreviewMetadataCache.load(context, "movie", FILM, "release_dates", () -> releases);
        assertEquals("12A", SharedMetadata.countryCertificate(context, "movie", FILM));
        assertEquals("12A", SharedMetadata.certificate(releases, StreamingRepository.country(context)));
        assertEquals("", SharedMetadata.countryCertificate(context, "movie", 0));
    }

    @Test
    public void detailsAsksForTheCountryRatingBeforeTheStoredOne() throws IOException
    {
        String page = new String(Files.readAllBytes(Path.of(
            "src/main/java/com/archos/mediacenter/video/leanback/details/PreviewMoviePage.java")));
        int country = page.indexOf("keptRating.of(getContext(), ratingKind(), metadataIdentity())");
        int stored = page.indexOf("certificate = storedRating();");
        assertTrue("Details reads the country rating", country > 0);
        // R270 (0.159.5): through KeptRating, which reads the same rating in the background when it isn't in memory.
        String kept = new String(Files.readAllBytes(Path.of(
            "src/main/java/com/archos/mediacenter/video/leanback/details/KeptRating.java")));
        assertTrue(kept.contains("rating = SharedMetadata.countryRating(context, kind, onlineId);"));
        assertTrue("before the stored rating", country < stored);
        String home = new String(Files.readAllBytes(Path.of(
            "src/main/java/com/archos/mediacenter/video/leanback/SharedMetadata.java")));
        assertTrue("Home reads the same", home.contains("String local = countryCertificate(c, kind, entry.onlineId);"));
    }
}
