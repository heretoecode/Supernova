package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** R270 (19 Dec report): Home and Details read and parsed a title's kept files again each time they drew. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class R270KeptDetailsTest
{
    private final Context context = RuntimeEnvironment.getApplication();

    @Test
    public void aFileIsReadOnceThenAnsweredFromMemory() throws Exception
    {
        long id = System.nanoTime();
        File file = write(id, "credits", new JSONObject().put("cast_count", 7), 4000);
        assertFalse("not read yet", PreviewMetadataCache.ready(context, "tv", id, "credits"));
        long before = System.nanoTime();
        JSONObject first = PreviewMetadataCache.read(context, "tv", id, "credits");
        long read = System.nanoTime() - before;
        assertEquals(7, first.getJSONObject("data").getInt("cast_count"));
        assertTrue(PreviewMetadataCache.ready(context, "tv", id, "credits"));
        before = System.nanoTime();
        for (int i = 0; i < 100; i++)
            assertSame("the same package, not read again", first, PreviewMetadataCache.read(context, "tv", id, "credits"));
        long kept = (System.nanoTime() - before) / 100;
        System.out.println("R270 kept details: file of " + file.length() / 1024 + " KB read in " + read / 1000
                               + " µs, from memory in " + kept / 1000f + " µs");
        assertTrue("memory is at least ten times quicker (" + read + " against " + kept + ")", kept * 10 < read);
    }

    @Test
    public void aTitleWithNoFileIsRememberedToo()
    {
        long id = System.nanoTime();
        assertNull(PreviewMetadataCache.read(context, "movie", id, "release_dates"));
        assertTrue(PreviewMetadataCache.ready(context, "movie", id, "release_dates"));
    }

    @Test
    public void aBackgroundReadSeesAFileThatChanged() throws Exception
    {
        long id = System.nanoTime();
        write(id, "", new JSONObject().put("name", "First"), 0);
        assertNotNull(PreviewMetadataCache.read(context, "tv", id, ""));
        write(id, "", new JSONObject().put("name", "A longer second name"), 0);
        ExecutorService worker = Executors.newSingleThreadExecutor();
        try
        {
            JSONObject again = worker.submit(() -> PreviewMetadataCache.read(context, "tv", id, "")).get();
            assertEquals("A longer second name", again.getJSONObject("data").getString("name"));
            assertSame("and the screen has it too", again, PreviewMetadataCache.read(context, "tv", id, ""));
        }
        finally
        {
            worker.shutdownNow();
        }
    }

    @Test
    public void aFreshAnswerReplacesWhatWasKept() throws Exception
    {
        long id = System.nanoTime();
        assertNull(PreviewMetadataCache.read(context, "tv", id, "images"));
        PreviewMetadataCache.load(context, "tv", id, "images", () -> new JSONObject().put("logos", new JSONArray()));
        assertNotNull(PreviewMetadataCache.read(context, "tv", id, "images"));
    }

    private File write(long id, String section, JSONObject data, int filler) throws Exception
    {
        JSONArray padding = new JSONArray();
        for (int i = 0; i < filler; i++)
            padding.put(new JSONObject().put("name", "Someone Made Up " + i).put("order", i));
        data.put("cast", padding);
        File folder = new File(context.getFilesDir(), "preview-metadata");
        folder.mkdirs();
        File file = new File(folder,
                             "tv_" + id + "_" + section + "_" + Locale.getDefault().toLanguageTag() + ".json");
        JSONObject envelope = new JSONObject().put("fetched_at", System.currentTimeMillis()).put("complete", true)
            .put("data", data);
        Files.write(file.toPath(), envelope.toString().getBytes(StandardCharsets.UTF_8));
        return file;
    }
}
