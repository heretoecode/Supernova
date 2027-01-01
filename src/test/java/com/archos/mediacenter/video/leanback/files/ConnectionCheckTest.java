package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import android.net.Uri;

import com.archos.filecorelibrary.AuthenticationException;
import com.archos.mediacenter.video.leanback.files.ConnectionCheck.Folder;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutionException;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** What Test on a connection's row says (#424): a wrong password was "Connected · films is empty". Made-up names. */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 30)
public class ConnectionCheckTest
{
    private static final Uri FILMS = Uri.parse("smbj://media-pc.example/films/");
    private static final Uri SHOWS = Uri.parse("smbj://media-pc.example/shows/");

    private static String says(Folder... states)
    {
        return ConnectionCheck.answer(Arrays.asList(FILMS, SHOWS).subList(0, states.length), Arrays.asList(states));
    }

    @Test
    public void aFolderThatCannotBeListedIsNotEmpty()
    {
        assertEquals(Folder.UNREACHABLE, ConnectionCheck.state((List<?>)null));
        assertEquals(Folder.EMPTY, ConnectionCheck.state(List.of()));
        assertEquals(Folder.HOLDS_FILES, ConnectionCheck.state(List.of("a film")));
    }

    @Test
    public void aRefusedLoginIsSaidToBeOne()
    {
        Folder refused = ConnectionCheck.state(new ExecutionException(new AuthenticationException()));
        assertEquals(Folder.REFUSED, refused);
        assertFalse("nothing was seen of it", refused.answered());
        assertEquals("The login was refused · check the user name and password", says(refused));
        assertEquals("The login was refused · check the user name and password", says(Folder.UNREACHABLE, refused));
    }

    @Test
    public void aServerThatIsOffCannotBeReached()
    {
        Folder off = ConnectionCheck.state(new ExecutionException(new IOException("no route")));
        assertEquals(Folder.UNREACHABLE, off);
        assertEquals("Can't reach it · check it's switched on and on this network", says(off));
    }

    @Test
    public void aFolderThatAnswersIsConnected()
    {
        assertEquals("Connected", says(Folder.HOLDS_FILES));
        assertEquals("Connected · films is empty", says(Folder.EMPTY));
        assertEquals("Connected · shows (2) is empty", says(Folder.HOLDS_FILES, Folder.EMPTY));
    }
}
