package com.archos.mediacenter.video;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 0.159.1 item 9: Sentry (switched off, yet its Gradle plugin, start-up providers and three libraries' worth of
 * jars were in every build) and the observable-scroll library are gone from the app and from the prepared MediaLib
 * and FileCore modules. Before this build all of these checks failed.
 */
public class UnusedLibrariesRemovedTest
{
    private static String read(String path) throws IOException
    {
        return new String(Files.readAllBytes(Path.of(path)), StandardCharsets.UTF_8);
    }

    @Test
    public void sentryAndTheScrollLibraryAreOutOfEveryBuildFile() throws IOException
    {
        for (String file : new String[] {"build.gradle", "../MediaLib/build.gradle", "../FileCoreLibrary/build.gradle",
                                         "AndroidManifest.xml"})
        {
            String text = read(file);
            assertFalse(file, text.contains("io.sentry"));
            assertFalse(file, text.contains("observablescrollview"));
        }
    }

    @Test
    public void noSourceUsesThem() throws IOException
    {
        List<String> found = new ArrayList<>();
        for (String root : new String[] {"src/main", "res", "../MediaLib/src", "../FileCoreLibrary/src"})
        {
            try (Stream<Path> files = Files.walk(Path.of(root)))
            {
                for (Path file : (Iterable<Path>) files::iterator)
                {
                    String name = file.toString();
                    if (!name.endsWith(".java") && !name.endsWith(".xml"))
                    {
                        continue;
                    }
                    String text = read(name);
                    if (text.contains("io.sentry") || text.contains("SentryLevel") || text.contains("observablescroll"))
                    {
                        found.add(name);
                    }
                }
            }
        }
        assertTrue("Still used: " + found, found.isEmpty());
    }

    @Test
    public void creditsAndInventoryNoLongerListThem() throws IOException
    {
        for (String file : new String[] {"assets/supernova/credits.json", "docs/foundation/RUNTIME_SBOM.json",
                                         "assets/foundation/licences.json"})
        {
            String text = read(file).toLowerCase(Locale.ROOT);
            assertFalse(file, text.contains("sentry"));
            assertFalse(file, text.contains("observablescroll"));
        }
    }
}
