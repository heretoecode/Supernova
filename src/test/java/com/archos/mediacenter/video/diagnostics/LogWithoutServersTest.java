package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.LoggingEvent;
import java.io.IOException;
import java.net.UnknownHostException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.Test;

/**
 * Health check 35: a scan that couldn't open its share wrote the share's whole address into Android's log, which other
 * programs on the device may be allowed to read.
 */
public class LogWithoutServersTest
{
    private static final String NAME = "made-up-box";

    @Test
    public void aFailedScanDoesNotNameItsServer()
    {
        IOException failure = new IOException("smbj://" + NAME + "/Films", new UnknownHostException(NAME));
        LoggingEvent event = new LoggingEvent("", new LoggerContext().getLogger("made.up.Scanner"), Level.ERROR,
                                              "doScan: failed to get MetaFile for {}", failure,
                                              new Object[] {"smbj://" + NAME + ":445/Films"});
        String line = new LogWords().convert(event);
        assertTrue(line, line.contains("failed to get MetaFile for smbj://[server]/Films"));
        assertTrue("the trace is still there: " + line, line.contains("UnknownHostException"));
        assertFalse(line, line.contains(NAME));
    }

    /** An FTP server that isn't there: its name stands a second time, in the failure's own words after a bracket. */
    @Test
    public void theNameGivenASecondTimeGoesToo()
    {
        assertEquals("connection to ftp://[server]/films failed ([server]: gone)",
                     LogWords.clean("connection to ftp://" + NAME + "/films failed (" + NAME + ": gone)"));
        assertEquals("sftp://[server]/a then [server]",
                     LogWords.clean("sftp://film:word@" + NAME + ":22/a then " + NAME));
        assertEquals("a longer word stays", "ftp://[server]/ my" + NAME,
                     LogWords.clean("ftp://" + NAME + "/ my" + NAME));
    }

    /** While the app starts, and after it: every line of both logs passes here. */
    @Test
    public void everyLineOfTheLogPassesHere() throws Exception
    {
        for (String file : new String[] {"src/noamazon/assets/logback.xml", "res/raw/logback_full.xml"})
        {
            String settings = Files.readString(Path.of(file)).replaceAll("(?s)<!--.*?-->", "");
            assertTrue(file, settings.contains("conversionWord=\"words\""));
            assertTrue(file, settings.contains("converterClass=\"" + LogWords.class.getName() + "\""));
            assertTrue("named before it is used: " + file,
                       settings.indexOf("<conversionRule") < settings.indexOf("<appender "));
            Matcher pattern = Pattern.compile("<encoder>\\s*<pattern>(.*)</pattern>")
                                  .matcher(settings);
            int found = 0;
            while (pattern.find())
            {
                assertEquals(file, "%words%n", pattern.group(1));
                found++;
            }
            assertTrue(file, found > 0);
        }
    }

    @Test
    public void everythingElseStaysAsItWas()
    {
        assertEquals("", LogWords.clean(null));
        assertEquals("Library reconciliation: removed=3", LogWords.clean("Library reconciliation: removed=3"));
        assertEquals("file:///storage/Films", LogWords.clean("file:///storage/Films"));
        assertEquals("Unable to resolve host \"[server]\": gone",
                     LogWords.clean("Unable to resolve host \"" + NAME + "\": gone"));
        assertEquals("failed to connect to [server] (port 445)",
                     LogWords.clean("failed to connect to " + NAME + "/10.0.2.2 (port 445)"));
    }
}
