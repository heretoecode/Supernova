package com.archos.mediacenter.video.leanback.filebrowsing;

import static org.junit.Assert.assertEquals;

import com.archos.filecorelibrary.connections.DraftConnectionTest.Field;
import org.junit.Test;

public class ConnectionTestWordsTest
{
    @Test
    public void successCountsFoldersAndTheVideosBelowThem()
    {
        assertEquals("Connected · 2 folders · 21 videos",
                     ConnectionTestWords.message(false, Field.NONE, null, 2, 21, true));
        assertEquals("Connected · 1 folder · 1 video", ConnectionTestWords.message(false, Field.NONE, "", 1, 1, true));
        assertEquals("#326: stopped early", "Connected · 3 folders · 1,200+ videos",
                     ConnectionTestWords.message(false, Field.NONE, "", 3, 1234, false));
        assertEquals("none found in the time", "Connected · 3 folders",
                     ConnectionTestWords.message(false, Field.NONE, "", 3, 0, false));
        assertEquals("every folder looked in", "Connected · 3 folders · 0 videos",
                     ConnectionTestWords.message(false, Field.NONE, "", 3, 0, true));
    }

    @Test
    public void aPortSaysOnlyWhatIsWrongWithIt()
    {
        assertEquals("Nothing answered on port 225 · check the port (SFTP is usually 22) and that the server is on.",
                     ConnectionTestWords.message(false, Field.PORT, "Nothing answered on port 225 · check the port "
                                                 + "(SFTP is usually 22) and that the server is on", 0, 0, false));
        assertEquals("Enter a port between 1 and 65535.",
                     ConnectionTestWords.message(false, Field.PORT, "Enter a port between 1 and 65535", 0, 0, false));
    }

    @Test
    public void failureNamesTheFieldAndKeepsThePlainReason()
    {
        assertEquals("Check the user name and password. The server refused the sign-in.",
                     ConnectionTestWords.message(false, Field.SIGN_IN, "The server refused the sign-in", 0, 0, false));
        assertEquals("Check the address. Connection timed out.",
                     ConnectionTestWords.message(false, Field.ADDRESS, "Connection timed out", 0, 0, false));
        assertEquals("Check the port.", ConnectionTestWords.message(false, Field.PORT, null, 0, 0, false));
        assertEquals("Check the folder.", ConnectionTestWords.message(false, Field.FOLDER, "", 0, 0, false));
        assertEquals("The server's certificate was not accepted. Unknown issuer.",
                     ConnectionTestWords.message(false, Field.CERTIFICATE, "Unknown issuer.", 0, 0, false));
    }

    @Test
    public void cancelledSaysStopped()
    {
        assertEquals("Test stopped.", ConnectionTestWords.message(true, Field.ADDRESS, "Test stopped", 0, 0, false));
    }
}
