package com.archos.mediacenter.video.robot;

import android.app.Application;
import android.net.Uri;

import com.archos.environment.ArchosUtils;
import com.archos.mediascraper.preprocess.MovieSearchInfo;
import com.archos.mediascraper.preprocess.SearchInfo;
import com.archos.mediascraper.preprocess.SearchPreprocessor;
import com.archos.mediascraper.preprocess.TvShowSearchInfo;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * Check 74 (the test expansion): what the app's file-name reader makes of each path in a list, one line of JSON each.
 * It judges nothing: checks/names.py made the names and knows what they mean. Not among conformance's tests.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class FileNames
{
    @Test public void read() throws Exception
    {
        ArchosUtils.setGlobalContext(RuntimeEnvironment.getApplication());
        List<String> told = new ArrayList<>();
        for (String path : Files.readAllLines(Path.of(System.getenv("SUPERNOVA_HEALTH_IN"))))
            told.add(one(path).toString());
        Files.write(Path.of(System.getenv("SUPERNOVA_HEALTH_OUT")), told);
    }

    private static JSONObject one(String path) throws Exception
    {
        // Just as AutoScrapeService does it: the path as the library keeps it, taken for an address without encoding
        Uri file = Uri.parse(path);
        long began = System.nanoTime();
        JSONObject told = new JSONObject();
        try
        {
            String title = path.substring(path.lastIndexOf('/') + 1).replaceFirst("\\.[^.]*$", "");
            SearchInfo info = SearchPreprocessor.instance().parseFileBasedWithTitleFallback(file, title);
            if (info instanceof TvShowSearchInfo show)
                told.put("kind", "episode").put("title", show.getShowName()).put("season", show.getSeason())
                    .put("episode", show.getEpisode()).put("year", show.getFirstAiredYear());
            else if (info instanceof MovieSearchInfo film)
                told.put("kind", "film").put("title", film.getName()).put("year", film.getYear());
        }
        catch (RuntimeException | StackOverflowError failed)
        {
            told.put("kind", "fault").put("fault", failed.toString()).put("at", at(failed));
        }
        return told.put("ms", (System.nanoTime() - began) / 1_000_000);
    }

    private static String at(Throwable failed)
    {
        for (StackTraceElement step : failed.getStackTrace())
        {
            if (step.getClassName().startsWith("com.archos"))
                return step.toString();
        }
        return "";
    }
}
