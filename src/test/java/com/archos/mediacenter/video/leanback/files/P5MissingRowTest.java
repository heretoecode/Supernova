package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * P5 (owner, 27 Nov): the Missing files row is never information only. With items it opens the list; with none, OK
 * runs Check now in the row: "Check now" · "Checking…" · "Done · none missing".
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public class P5MissingRowTest
{
    @Test
    public void theRowSaysWhatOkDoes()
    {
        assertEquals("Loading…", FilesPage.missingPill(false, -1, false, false));
        assertEquals("Check now", FilesPage.missingPill(true, 0, false, false));
        assertEquals("Checking…", FilesPage.missingPill(true, 0, true, false));
        assertEquals("Done · none missing", FilesPage.missingPill(true, 0, false, true));
        assertEquals("Checking…", FilesPage.missingPill(true, 3, true, false));
    }
}
