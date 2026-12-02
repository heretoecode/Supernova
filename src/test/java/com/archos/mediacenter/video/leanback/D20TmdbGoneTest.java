package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.content.Context;
import com.archos.mediacenter.video.streaming.StreamingRepository;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import static org.junit.Assert.*;

/**
 * D20 (0.158.12 report; BRIEF_0158_C item 16): a show whose TMDB page answered 404 was still refreshed and failed 33
 * times in five days ("Season refresh retained stale cache"), because the cache handed back its stale copy and hid
 * the 404, so the queue never saw it. The 404 behind a stale copy is now remembered and the title counts as gone.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class D20TmdbGoneTest {
    private static final long SHOW = 205037;

    @Test
    public void notFoundBehindStaleCacheMarksTheTitleGone() throws Exception {
        Context app = RuntimeEnvironment.getApplication();
        writeStale(app, "tv", SHOW, "", new JSONObject().put("name", "Old copy"));
        JSONObject shown = PreviewMetadataCache.load(app, "tv", SHOW, "", () -> {
            throw notFound();
        });
        assertEquals("the stale copy is still shown", "Old copy", shown.getString("name"));
        assertTrue("the 404 is remembered", PreviewMetadataCache.notFound("tv", SHOW, ""));
        IOException seasonFailure = new IOException("Season refresh retained stale cache");
        assertTrue("a seasons-stage failure of a 404'd show counts as gone",
                   PreviewEnrichmentQueue.titleGone("seasons", seasonFailure, "tv", SHOW));
    }

    @Test
    public void ordinaryStaleRefreshIsNotGone() throws Exception {
        Context app = RuntimeEnvironment.getApplication();
        writeStale(app, "tv", 4242, "", new JSONObject().put("name", "Fine"));
        PreviewMetadataCache.load(app, "tv", 4242, "", () -> {
            throw new IOException("timeout");
        });
        assertFalse(PreviewMetadataCache.notFound("tv", 4242, ""));
        assertFalse(PreviewEnrichmentQueue.titleGone("seasons", new IOException("Season refresh retained stale cache"),
                                                     "tv", 4242));
    }

    @Test
    public void aLaterGoodAnswerClearsTheRemembered404() throws Exception {
        Context app = RuntimeEnvironment.getApplication();
        writeStale(app, "movie", 77, "", new JSONObject().put("title", "Old"));
        PreviewMetadataCache.load(app, "movie", 77, "", () -> {
            throw notFound();
        });
        assertTrue(PreviewMetadataCache.notFound("movie", 77, ""));
        writeStale(app, "movie", 77, "", new JSONObject().put("title", "Old"));
        PreviewMetadataCache.load(app, "movie", 77, "", () -> new JSONObject().put("title", "Back again"));
        assertFalse(PreviewMetadataCache.notFound("movie", 77, ""));
    }

    @Test
    public void goneTitlesAreListedForFixMatch() {
        Context app = RuntimeEnvironment.getApplication();
        TmdbGone.mark(app, "tv", SHOW);
        assertTrue(TmdbGone.gone(app, "tv", SHOW));
        assertEquals("TMDB no longer knows this show: Fix match", TmdbGone.line("tv"));
    }

    private static Exception notFound() throws Exception {
        java.lang.reflect.Constructor<StreamingRepository.StatusException> make =
            StreamingRepository.StatusException.class.getDeclaredConstructor(int.class);
        make.setAccessible(true);
        return make.newInstance(404);
    }

    private static void writeStale(Context app, String kind, long id, String section, JSONObject data)
        throws Exception {
        File file = ReflectionHelpers.callStaticMethod(PreviewMetadataCache.class, "file",
                                                       ReflectionHelpers.ClassParameter.from(Context.class, app),
                                                       ReflectionHelpers.ClassParameter.from(String.class, kind),
                                                       ReflectionHelpers.ClassParameter.from(long.class, id),
                                                       ReflectionHelpers.ClassParameter.from(String.class, section));
        file.getParentFile().mkdirs();
        JSONObject envelope = new JSONObject().put("fetched_at", 1L).put("complete", true).put("data", data);
        try (FileOutputStream output = new FileOutputStream(file)) {
            output.write(envelope.toString().getBytes(StandardCharsets.UTF_8));
        }
    }
}
