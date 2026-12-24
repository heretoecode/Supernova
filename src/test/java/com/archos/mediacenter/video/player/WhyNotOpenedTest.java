package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;

import android.app.Application;
import android.content.Context;
import android.net.Uri;
import com.archos.mediacenter.video.leanback.ServedFolder;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** R422: a server that was switched off had the file blamed: "The file isn't where the library expects it". */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, application = Application.class)
public class WhyNotOpenedTest
{
    private final Context context = RuntimeEnvironment.getApplication();

    @Test public void onlyTheServersOwnWordSaysTheFileIsntThere() throws Exception
    {
        ServedFolder server = new ServedFolder();
        Uri film = Uri.parse(server.add("Films/Anchor (2020).mkv"));
        assertEquals("The file couldn't be read", why(film));
        assertEquals("The file isn't where the library expects it on the server",
                     why(Uri.parse(server.at("Films/Lantern (2001).mkv"))));
        server.close();
        assertEquals("The connection to the server was lost", why(film));
    }

    /** Asked as the player asks: never on the main thread. */
    private String why(Uri file) throws Exception
    {
        FutureTask<String> asked = new FutureTask<>(() -> LoginCheck.why(context, file));
        new Thread(asked).start();
        return asked.get(60, TimeUnit.SECONDS);
    }
}
