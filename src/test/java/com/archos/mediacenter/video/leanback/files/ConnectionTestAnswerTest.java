package com.archos.mediacenter.video.leanback.files;

import static org.junit.Assert.assertEquals;

import android.app.Activity;
import android.net.Uri;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.time.Duration;
import java.util.Set;

import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

/** Test connection on the form, against a real little server: what it finds below, and a connection that is off. */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ConnectionTestAnswerTest
{
    private static String row(String path, boolean folder)
    {
        return "<d:response><d:href>" + path + "</d:href><d:propstat><d:prop><d:resourcetype>"
            + (folder ? "<d:collection/>" : "") + "</d:resourcetype></d:prop><d:status>HTTP/1.1 200 OK</d:status>"
            + "</d:propstat></d:response>";
    }

    private static Dispatcher library()
    {
        return new Dispatcher()
        {
            @Override
            public MockResponse dispatch(RecordedRequest request)
            {
                String path = request.getPath();
                String in = path.equals("/Media") ? row("/Media/Films/", true) + row("/Media/TV/", true)
                    : row(path + "/One.mkv", false) + row(path + "/Two.mkv", false);
                return new MockResponse().setResponseCode(207).setBody(
                    "<d:multistatus xmlns:d=\"DAV:\">" + row(path + "/", true) + in + "</d:multistatus>");
            }
        };
    }

    private static TextView saying(View view, String start)
    {
        if (view instanceof TextView && String.valueOf(((TextView) view).getText()).startsWith(start))
        {
            return (TextView) view;
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            TextView found = saying(((ViewGroup) view).getChildAt(i), start);
            if (found != null)
            {
                return found;
            }
        }
        return null;
    }

    private static String answer(View form, String start) throws Exception
    {
        TextView button = saying(form, "Test connection");
        View press = button;
        while (!press.isClickable())
        {
            press = (View) press.getParent();
        }
        press.performClick();
        for (int i = 0; i < 200; i++)
        {
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(10));
            TextView said = saying(form, start);
            if (said != null)
            {
                return String.valueOf(said.getText());
            }
            Thread.sleep(50);
        }
        return "nothing said";
    }

    @Test
    public void theFormCountsBelowAndSaysWhenTheConnectionIsOff() throws Exception
    {
        try (MockWebServer server = new MockWebServer())
        {
            server.setDispatcher(library());
            server.start();
            Uri uri = Uri.parse("webdav://" + server.getHostName() + ":" + server.getPort() + "/Media");
            Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
            ConnectionFormPage form = new ConnectionFormPage(activity, (saved, name) -> { });
            form.setBackgroundColor(0xff16181c);
            activity.setContentView(form);
            form.startEdit(uri, "Seedbox");
            assertEquals("Connected · 2 folders · 4 videos", answer(form, "Connected"));

            PreferenceManager.getDefaultSharedPreferences(activity).edit()
                .putStringSet(SupernovaLibraryPolicy.CONNECTIONS_OFF, Set.of(SupernovaLibraryPolicy.canonical(uri)))
                .commit();
            form.startEdit(uri, "Seedbox");
            answer(form, "Testing");
            assertEquals("Connected · 2 folders · 4 videos\nSwitched off, so Supernova isn't looking in it",
                         answer(form, "Connected"));
            form.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
            form.layout(0, 0, 1920, 1080);
            PreviewPagesTest.capture(form, "connection-test-off");
        }
    }
}
