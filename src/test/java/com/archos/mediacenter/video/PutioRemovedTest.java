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
 * 0.159.1 step 1 item 2 (owner, 15 Dec 2026): Put.io is removed. No class, string, route or setting of the
 * integration is left in the app's code, resources, manifest or assets. A Put.io server added as an ordinary WebDAV
 * connection still works and is still named "Put.io" by its host (webdav.put.io), so only the integration's own
 * names ("putio") are forbidden, not the host's spelling.
 */
public class PutioRemovedTest
{
    @Test
    public void noPutioClassStringRouteOrSettingIsLeft() throws IOException
    {
        List<String> found = new ArrayList<>();
        for (String root : new String[] {"src/main", "res", "assets"})
        {
            try (Stream<Path> files = Files.walk(Path.of(root)))
            {
                for (Path file : (Iterable<Path>) files::iterator)
                {
                    scan(file, found);
                }
            }
        }
        scan(Path.of("AndroidManifest.xml"), found);
        assertTrue("Put.io left in: " + found, found.isEmpty());
        assertFalse(Files.exists(Path.of("src/main/java/com/archos/mediacenter/video/streaming/putio")));
    }

    private static void scan(Path file, List<String> found) throws IOException
    {
        String name = file.toString();
        if (!Files.isRegularFile(file) || !(name.endsWith(".java") || name.endsWith(".xml") || name.endsWith(".json")))
        {
            return;
        }
        if (name.endsWith("release-history.json"))
        {
            // What's New keeps the history of versions that had Put.io.
            return;
        }
        String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
        if (text.contains("putio") || text.contains("put_io"))
        {
            found.add(name);
        }
    }
}
