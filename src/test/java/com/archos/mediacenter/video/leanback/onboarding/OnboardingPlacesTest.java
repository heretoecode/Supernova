package com.archos.mediacenter.video.leanback.onboarding;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.net.Uri;

import com.archos.environment.ArchosUtils;
import com.archos.filecorelibrary.samba.NetworkCredentialsDatabase;
import com.archos.mediacenter.video.leanback.files.FilesPage;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** What onboarding's Add your videos keeps, and how its rows say it (ONBOARDING.md). */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class OnboardingPlacesTest
{
    private Context context;

    @Before
    public void app()
    {
        context = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(context);
        Onboarding.restartForTest();
    }

    private static File folder(String path)
    {
        return new File("/storage/made-up/" + path);
    }

    private static FilesPage.Connection server(String... folders)
    {
        List<Uri> places = new java.util.ArrayList<>();
        for (String one : folders)
        {
            places.add(Uri.parse("sftp://seedbox:22/" + one));
        }
        return new FilesPage.Connection("Seedbox", places.get(0), null, 0, 0, null, places, Collections.emptyMap());
    }

    @Test
    public void aRowSaysHowMuchIsUsed()
    {
        File drive = folder("");
        assertEquals("", OnboardingPlaces.count(Collections.emptyList(), drive));
        assertEquals("1 folder", OnboardingPlaces.count(Collections.singletonList(folder("Films")), drive));
        assertEquals("3 folders",
                     OnboardingPlaces.count(Arrays.asList(folder("Films"), folder("TV"), folder("Home")), null));
        assertEquals("Whole drive", OnboardingPlaces.count(Collections.singletonList(drive), drive));
    }

    @Test
    public void whatIsNoLongerTickedGoesAndTheRestStays()
    {
        List<Uri> before = OnboardingPlaces.places(Arrays.asList(folder("Films"), folder("TV")));
        assertTrue(OnboardingPlaces.use(context, Collections.emptyList(), before));
        assertEquals(Arrays.asList(folder("Films"), folder("TV")), OnboardingPlaces.read(context).folders);
        List<Uri> now = OnboardingPlaces.places(Arrays.asList(folder("Home"), folder("TV")));
        assertTrue(OnboardingPlaces.use(context, before, now));
        assertEquals(Arrays.asList(folder("Home"), folder("TV")), OnboardingPlaces.read(context).folders);
        assertTrue(OnboardingPlaces.use(context, now, Collections.emptyList()));
        assertEquals(Collections.emptyList(), OnboardingPlaces.read(context).folders);
    }

    @Test
    public void aServersFoldersAreLookedForWhereItWasSignedInTo()
    {
        assertEquals("the folder that holds both", "/media",
                     trimmed(OnboardingPlaces.top(server("media/Movies", "media/TV Shows"))));
        assertEquals("one folder: what is in it", "/media/Movies",
                     trimmed(OnboardingPlaces.top(server("media/Movies"))));
        NetworkCredentialsDatabase.getInstance().addCredential(
            new NetworkCredentialsDatabase.Credential("someone", "made up", "sftp://seedbox:22/media", "", true));
        assertEquals("the address signed in to", "/media", trimmed(OnboardingPlaces.top(server("media/Movies"))));
    }

    private static String trimmed(Uri place)
    {
        String path = place.getPath();
        return path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
    }
}
