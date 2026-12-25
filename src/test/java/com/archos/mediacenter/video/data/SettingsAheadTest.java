package com.archos.mediacenter.video.data;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** #286: a settings file that a page reads is loaded while the app starts; the screen's thread never waits for it. */
public final class SettingsAheadTest
{
    private static final Path SOURCE = Path.of("src/main/java/com/archos/mediacenter/video");
    private static final Pattern ASKED = Pattern.compile("getSharedPreferences\\(\\s*(\"[^\"]+\"|STORE|SEEN)\\s*,");

    private static String text(Path file)
    {
        try
        {
            return Files.readString(file);
        }
        catch (IOException unreadable)
        {
            throw new IllegalStateException(unreadable);
        }
    }

    @Test
    public void everyFileAPageReadsIsLoadedAtTheStart() throws IOException
    {
        String app = text(SOURCE.resolve("CustomApplication.java"));
        String ahead = app.substring(app.indexOf("BackgroundWork.loadSettingsAhead("));
        ahead = ahead.substring(0, ahead.indexOf(");"));
        List<Path> sources;
        try (Stream<Path> files = Files.walk(SOURCE.resolve("leanback")))
        {
            sources = files.filter(file -> file.toString().endsWith(".java")).collect(Collectors.toList());
        }
        sources.addAll(List.of(SOURCE.resolve("utils/SubtitleDiscovery.java"),
                               SOURCE.resolve("metadata/AgeCertificates.java"),
                               SOURCE.resolve("player/PlayerActivity.java")));
        for (Path file : sources)
        {
            String source = text(file);
            Matcher asked = ASKED.matcher(source);
            while (asked.find())
            {
                String name = asked.group(1);
                String owner = file.getFileName().toString().replace(".java", "");
                if (!name.startsWith("\""))
                {
                    Matcher value = Pattern.compile("String " + name + " = (\"[^\"]+\")").matcher(source);
                    assertTrue(file + " " + name, value.find());
                    name = value.group(1);
                }
                assertTrue(name + " of " + owner, ahead.contains(name) || ahead.contains(owner + "."));
            }
        }
    }
}
