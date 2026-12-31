package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import android.app.Activity;
import android.app.Application;
import android.net.Uri;
import android.os.Looper;
import android.view.View;

import androidx.appcompat.widget.SwitchCompat;

import com.archos.environment.ArchosUtils;
import com.archos.filecorelibrary.samba.NetworkCredentialsDatabase;

import javax.crypto.spec.SecretKeySpec;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

/** 0.162.2: "Remember password" switched off on a saved connection takes the saved password away. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
public class RememberPasswordTest
{
    private static final Uri FOLDER = Uri.parse("sshj://box.example/media");
    private Activity activity;
    private ConnectionFormPage form;

    @Before
    public void aConnectionWithItsPasswordSaved()
    {
        SecretKeySpec key = new SecretKeySpec(new byte[32], "AES");
        NetworkCredentialsDatabase.setKeysForTest(() -> key);
        activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        ArchosUtils.setGlobalContext(activity.getApplicationContext());
        ReflectionHelpers.setStaticField(NetworkCredentialsDatabase.class, "networkDatabase", null);
        NetworkCredentialsDatabase logins = NetworkCredentialsDatabase.getInstance();
        logins.loadCredentials(activity);
        logins.saveCredential(
            new NetworkCredentialsDatabase.Credential("anna", "harbour", FOLDER.toString(), "", false));
        form = new ConnectionFormPage(activity, (saved, name) -> { });
        activity.setContentView(form);
        form.startEdit(FOLDER, "Box");
        assertNotNull("saved to begin with", afterARestart());
    }

    /** What the app knows of the login once it has been started afresh. */
    private NetworkCredentialsDatabase.Credential afterARestart()
    {
        NetworkCredentialsDatabase fresh = new NetworkCredentialsDatabase();
        fresh.loadCredentials(activity);
        return fresh.getCredential(FOLDER.toString());
    }

    private void press(String tag)
    {
        View row = form.findViewWithTag(tag);
        assertNotNull(tag, row);
        row.performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    private boolean remembers()
    {
        return ((SwitchCompat) form.findViewWithTag("files.form.switch.state:Remember password")).isChecked();
    }

    @Test
    public void switchedOffTheSavedPasswordGoes()
    {
        press("files.form.switch:Remember password");
        press("files.form.button:Save and browse");
        assertNull("the password is no longer kept", afterARestart());
        assertEquals("still signed in until the app is started afresh", "harbour",
                     NetworkCredentialsDatabase.getInstance().getCredential(FOLDER.toString()).getPassword());
        form.startEdit(FOLDER, "Box");
        assertEquals("the form says so", false, remembers());
    }

    @Test
    public void leftOnItStays()
    {
        assertEquals(true, remembers());
        press("files.form.button:Save and browse");
        assertEquals("harbour", afterARestart().getPassword());
    }
}
