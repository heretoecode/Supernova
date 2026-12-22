package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;

import com.archos.mediacenter.video.player.TitleBlockLine;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;

/** R290: a 90-second clip was "1 min" on its page and "2 min" in the player; two hours was also "2 h 0 min". */
@RunWith(RobolectricTestRunner.class)
public class R290OneLengthTest
{
    @Test public void aFilmsLengthIsTheSameOnItsPageAndInThePlayer()
    {
        long[] lengths = {0, 20_000, 90_000, 47 * 60_000L + 29_000, 119 * 60_000L + 40_000, 7_200_000, 9_285_000};
        String[] words = {"", "1 min", "2 min", "47 min", "2 h", "2 h", "2 h 35 min"};
        for (int i = 0; i < lengths.length; i++)
        {
            assertEquals(words[i], TitleBlockLine.length(lengths[i]));
            assertEquals(words[i], LibraryPageModel.duration(lengths[i]));
            assertEquals(words[i], TitleBlockLine.facts(0, lengths[i], Collections.emptyList()));
        }
    }

    /** Whoever needs a length asks TitleBlockLine; nobody divides a film's milliseconds on their own. */
    @Test public void noPageWorksLengthsOutForItself() throws Exception
    {
        Pattern own = Pattern.compile("getDurationMs\\(\\) / 60_?000|\\bms / 60_?000");
        List<String> found = new ArrayList<>();
        try (Stream<Path> files = Files.walk(Paths.get("src/main/java/com/archos/mediacenter/video/leanback")))
        {
            for (Path file : (Iterable<Path>) files.filter(path -> path.toString().endsWith(".java"))::iterator)
            {
                if (own.matcher(new String(Files.readAllBytes(file), StandardCharsets.UTF_8)).find())
                {
                    found.add(file.getFileName().toString());
                }
            }
        }
        assertEquals(Collections.emptyList(), found);
    }
}
