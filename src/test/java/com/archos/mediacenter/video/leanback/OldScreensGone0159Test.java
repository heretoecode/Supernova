package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.Test;

/**
 * 0.159.4 (BRIEF_FESTIVE_RUN step 1, item 5): the NOVA screens rewired to their approved Supernova pages, or
 * deleted with no replacement, are named nowhere: not in the manifest and not in any source file.
 */
public class OldScreensGone0159Test
{
    /** Each screen this build removes; the list only grows. */
    static final String[] REMOVED = {
        "SubtitlesDownloaderActivity2", "SubtitlesWizardActivity", "PreviewSubtitleChooser",
        "PreviewSubtitleResults",
        "ManualVideoScrapping", "ManualShowScrapping", "FolderPicker", "CredentialsManagerPreference",
        "VideoSettingsLicences", "VideoSettingsMoreLeanback", "HelpOverlayActivity", "MainActivityStereo",
        "VideosByListActivity", "VideosByFragment", "ListingActivity", "ListingFragment", "HiddenNovaContent",
        "VideoSearchFragment", "CategoryBrowseFragment",
        // R333 (0.161): NOVA's Trakt sign-in page and its phone browser window.
        "TraktDeviceAuthActivity", "OAuthDialog", "TraktSigninDialogPreference",
    };

    @Test
    public void removedScreensAreNamedNowhere() throws IOException
    {
        List<String> found = new ArrayList<>();
        scan(Path.of("AndroidManifest.xml"), found);
        scan(Path.of("res/raw/logback_full.xml"), found);
        try (Stream<Path> sources = Files.walk(Path.of("src/main/java")))
        {
            for (Path source : (Iterable<Path>) sources::iterator)
            {
                if (source.toString().endsWith(".java"))
                {
                    scan(source, found);
                }
            }
        }
        assertTrue("Removed screens still named: " + found, found.isEmpty());
    }

    private static void scan(Path file, List<String> found) throws IOException
    {
        String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        for (String name : REMOVED)
        {
            if (text.contains(name))
            {
                found.add(file.getFileName() + ": " + name);
            }
        }
    }
}
