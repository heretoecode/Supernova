package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.Test;

/**
 * R176 (owner, 13 Dec; RULES §1): the page base is pure black with the same speckle; everything that fades into the
 * page fades to black. Before the fix the base, the top bar's band, a page's list fades and the Trakt sign-in page
 * were #111215.
 */
public class R176BlackBackgroundTest
{
    @Test
    public void thePageBaseAndItsFadesAreBlack()
    {
        assertEquals(0xFF000000, PreviewUtilityBackground.SPECKLE_BASE);
        assertEquals(0x000000, TopNavigation.FADE_COLOUR);
        assertEquals(0xFF000000, FadeBands.PAGE);
        assertEquals(0xFF000000, PreviewMatchSearch.PAGE);
    }

    @Test
    public void noOldPageBaseIsLeftInTheCode() throws IOException
    {
        List<String> found = new ArrayList<>();
        for (String root : new String[] {"src/main/java", "res"})
        {
            try (Stream<Path> files = Files.walk(Paths.get(root)))
            {
                files.filter(Files::isRegularFile)
                     .filter(f -> f.toString().endsWith(".java") || f.toString().endsWith(".xml"))
                     .forEach(f -> {
                         try
                         {
                             String text = new String(Files.readAllBytes(f), StandardCharsets.UTF_8);
                             for (String line : text.split("\n"))
                             {
                                 boolean code = !line.trim().startsWith("*") && !line.trim().startsWith("//");
                                 if (code && line.toLowerCase().contains("111215"))
                                     found.add(f + ": " + line.trim());
                             }
                         }
                         catch (IOException unreadable)
                         {
                             found.add(f + ": unreadable");
                         }
                     });
            }
        }
        assertTrue("page base #111215 still used: " + found, found.isEmpty());
    }
}
