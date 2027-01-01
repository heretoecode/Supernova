package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.archos.mediacenter.video.R;
import java.io.IOException;
import java.io.InputStream;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

/**
 * #401 (R472): a scan that couldn't find its server wrote the server's name into the report: its failure's message is
 * the name alone, and what it means stood in another field.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 28)
public class R472ServerNameAloneTest
{
    private static String line(String event, Object... fields)
    {
        return ReflectionHelpers.callStaticMethod(Diagnostics.class, "record",
                                                  ClassParameter.from(String.class, event),
                                                  ClassParameter.from(Object[].class, fields));
    }

    private static String scan(String message) throws Exception
    {
        String line = line("scan_failed", "stage", "root_resolution", "failure_class",
                           "java.net.UnknownHostException", "failure_message", message);
        return new JSONObject(line).getString("failure_message");
    }

    @Test
    public void aScanThatCannotFindItsServerDoesNotNameIt() throws Exception
    {
        assertEquals("[server]", scan("made-up-box"));
        assertEquals("[server]", scan("made-up-box.example.net"));
        assertEquals("a service everybody uses may be named", "api.trakt.tv", scan("api.trakt.tv"));
        assertEquals("No route to host", scan("No route to host"));
    }

    @Test
    public void norWhenTheFailureIsInsideAnotherOne() throws Exception
    {
        UnknownHostException inner = new UnknownHostException("made-up-box");
        IOException outer = new IOException("made-up-box", inner);
        String line = line("backup_failed", "failure_class", outer.getClass().getName(), "message",
                           outer.getMessage(), "trace", Diagnostics.trace(outer));
        assertTrue(line, line.contains("UnknownHostException"));
        assertEquals("[server]", new JSONObject(line).getString("message"));
        assertFalse(Diagnostics.crashRecord(Thread.currentThread(), inner).contains("made-up-box"));
    }

    /** The file library wrote every address it opened into Android's log and the app's own, in the signed app too. */
    @Test
    public void theLogDoesNotListAddressesEither() throws Exception
    {
        String settings;
        try (InputStream in = RuntimeEnvironment.getApplication().getResources().openRawResource(R.raw.logback_full))
        {
            settings = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertTrue(settings.contains("com.archos.filecorelibrary.FileUtils\" level=\"INFO\""));
        assertFalse(Pattern.compile("com\\.archos\\.filecorelibrary[^\\n]*DEBUG").matcher(settings).find());
    }

    @Test
    public void anyOtherFailureKeepsItsWords() throws Exception
    {
        String line = line("scan_failed", "failure_class", "java.io.IOException", "failure_message", "timeout");
        assertEquals("timeout", new JSONObject(line).getString("failure_message"));
    }
}
