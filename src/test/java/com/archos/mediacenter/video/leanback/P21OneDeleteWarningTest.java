package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.Test;

/**
 * P21 (owner, 27 Nov: "that's not our design"): every delete opens the one delete warning (DeleteWarning). The old
 * centred warning (PreviewDialog.warning) may never be opened again from anywhere in the app.
 */
public class P21OneDeleteWarningTest
{
    @Test
    public void nothingOpensTheOldDeleteWarning() throws IOException
    {
        List<String> found = new ArrayList<>();
        try (Stream<Path> sources = Files.walk(Path.of("src/main/java")))
        {
            for (Path source : (Iterable<Path>) sources::iterator)
            {
                if (!source.toString().endsWith(".java") || source.getFileName().toString().equals("PreviewDialog.java"))
                    continue;
                String text = Files.readString(source);
                if (text.contains("PreviewDialog.warning(") || text.matches("(?s).*[^.\\w]warning\\(activity,.*"))
                    found.add(source.getFileName().toString());
            }
        }
        assertTrue("The old delete warning still opens from: " + found, found.isEmpty());
    }
}
