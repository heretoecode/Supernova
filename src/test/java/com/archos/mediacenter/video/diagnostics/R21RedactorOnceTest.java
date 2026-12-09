package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.Test;

/**
 * R21 (report of 6 Dec 19:03:45): the redactor compiled a regular expression for every event, on the main thread
 * (a 1.1 s freeze on Home). Every pattern is now compiled once; String.replaceAll / matches (which compile each call)
 * are gone from the redactor.
 */
public class R21RedactorOnceTest
{
    @Test
    public void noPatternIsCompiledPerCall() throws Exception
    {
        String source = Files.readString(
            Path.of("src/main/java/com/archos/mediacenter/video/diagnostics/DiagnosticRedactor.java"));
        assertFalse(source.matches("(?s).*\\.replaceAll\\(\"(?!\\[).*"));
        assertFalse(source.contains(".matches(\""));
    }

    @Test
    public void redactionStillWorks()
    {
        assertEquals("open [location] at [path]", DiagnosticRedactor.clean("open sftp://host/media at /storage/x.mkv"));
        assertEquals("password=[redacted] ok", DiagnosticRedactor.clean("password=hunter2 ok"));
        assertTrue(DiagnosticRedactor.secretSetting("Account_Name"));
        assertFalse(DiagnosticRedactor.secretSetting("subtitle_size"));
    }
}
