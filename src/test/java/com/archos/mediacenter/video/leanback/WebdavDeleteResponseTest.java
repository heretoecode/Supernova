package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.net.Uri;
import com.archos.mediacenter.video.browser.DeleteRun;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** Each answer a web server can give to a delete, through the app's own delete and WebDAV library. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class WebdavDeleteResponseTest
{
    private static final String FILM = "Films/The Crossing.mkv";
    private static final String SUBTITLES = "Films/The Crossing.en.srt";

    /** 404 too: "no such file" from a server that goes on showing it is no success. */
    @Test
    public void onlyAFileThatHasGoneCountsAsDeleted() throws Exception
    {
        for (int status : new int[] {204, 404, 401, 403, 405, 423, 500, 503})
        {
            try (ServedFolder server = new ServedFolder())
            {
                Uri film = Uri.parse(server.add(FILM));
                server.add(SUBTITLES);
                if (status != 204)
                {
                    server.refuse("The Crossing.mkv", status);
                }
                DeleteRun.Outcome outcome =
                    DeleteRun.run(RuntimeEnvironment.getApplication(), List.of(film), false);
                boolean went = status == 204;
                assertEquals(status + ": " + outcome.words(), went, outcome.went(film));
                assertEquals(status + ": " + outcome.words(), !went, outcome.keptSome());
                assertFalse("it was asked to", server.asked("DELETE " + FILM).isEmpty());
                assertEquals(status + ": its subtitles go only with it", !went, server.has(SUBTITLES));
                assertTrue(outcome.words(), said(status, outcome.words()));
            }
        }
    }

    private static boolean said(int status, String words)
    {
        switch (status)
        {
            case 204:
                return words.equals("Deleted");
            case 405:
                return words.equals("The Crossing.mkv: 127.0.0.1 doesn't allow deleting files over this connection.");
            case 500:
            case 503:
                return words.equals("The Crossing.mkv: 127.0.0.1 couldn't delete this file (error " + status + ").");
            default:
                return words.equals("The Crossing.mkv: 127.0.0.1 didn't allow this file to be deleted.");
        }
    }
}
