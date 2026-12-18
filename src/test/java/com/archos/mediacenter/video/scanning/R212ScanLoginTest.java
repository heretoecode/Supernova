package com.archos.mediacenter.video.scanning;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.archos.mediacenter.video.leanback.files.FilesLogin;
import com.archos.mediacenter.video.leanback.files.FilesPage;

import org.junit.Test;

/**
 * R212 (owner, 17 Dec 2026): a scan refused for its login says "Log in again to Seedbox" (it said "Couldn't sign in
 * to Seedbox" and went after five seconds) and stays until the login is opened or another scan starts; OK on it opens
 * the connection's login.
 */
public class R212ScanLoginTest
{
    private static ScanProgress refused(long finished)
    {
        return new ScanProgress("b1", "s1", "Seedbox", 0, 0, 0, 0, 0, finished - 2000, 2000, false, false,
                                ScanProgress.Failure.SIGN_IN);
    }

    @Test
    public void aRefusedLoginSaysLogInAgain()
    {
        assertEquals("Log in again to Seedbox", FilesPage.narrate(refused(10_000)));
    }

    @Test
    public void itStaysUntilTheLoginIsOpenedOrAnotherScanStarts()
    {
        assertTrue(FilesLogin.loginNeeded(refused(10_000), false, 0));
        assertFalse("the login was opened since", FilesLogin.loginNeeded(refused(10_000), false, 20_000));
        assertFalse("another scan is running", FilesLogin.loginNeeded(refused(10_000), true, 0));
        ScanProgress other = new ScanProgress("b1", "s1", "Seedbox", 0, 0, 0, 0, 0, 8000, 2000, false, false,
                                              ScanProgress.Failure.TIMEOUT);
        assertFalse(FilesLogin.loginNeeded(other, false, 0));
    }
}
