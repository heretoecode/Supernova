package com.archos.mediacenter.video.foundation;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** R338: the report names nobody's servers or folders; the screen goes on doing so, without a login. */
public final class ShownNameTest
{
    @Test
    public void theScreenSaysTheNameYouGave()
    {
        for (String name : new String[] {"192.0.2.20", "192.0.2.20 › media", "nas:445", "Login: old films", "/storage",
                                         "Ocean's Eleven.mkv", "Émile's NAS 📺", "sftp://box.example/TV"})
        {
            assertEquals(name, ShownName.of(name));
        }
    }

    @Test
    public void neverALogin()
    {
        assertEquals("smb://nas/Films", ShownName.of("smb://ada:p@ss@nas/Films"));
        assertEquals("sftp://box.example/a@b", ShownName.of("sftp://ada@box.example/a@b"));
    }

    @Test
    public void whatCannotBeDrawnIsLeftOutAndALongNameEndsAtALetter()
    {
        assertEquals("Films  on the shelf", ShownName.of("\tFilms\r\non the shelf\n"));
        assertEquals(160, ShownName.of("x".repeat(500)).length());
        assertEquals("x".repeat(159), ShownName.of("x".repeat(159) + "📺"));
        assertEquals("", ShownName.of(null));
    }
}
