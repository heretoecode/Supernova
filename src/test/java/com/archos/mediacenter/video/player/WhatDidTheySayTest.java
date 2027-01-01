package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.widget.TextView;

import com.archos.mediacenter.video.utils.VideoMetadata;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** #371 (`ai-picks-v1/tv/04`): hold OK to hear it again with the subtitles on. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WhatDidTheySayTest
{
    private final List<String> did = new ArrayList<>();
    private ActivityController<Activity> host;
    private WhatDidTheySay say;
    private int position = 2_540_000;
    private boolean reading;
    private int track = 2;

    @Before
    public void aFilmPlays()
    {
        host = Robolectric.buildActivity(Activity.class).setup().visible();
        say = new WhatDidTheySay(host.get(), new WhatDidTheySay.Film()
        {
            @Override
            public int position()
            {
                return position;
            }

            @Override
            public void playFrom(int ms)
            {
                position = ms;
                did.add("from " + ms);
            }

            @Override
            public boolean reading()
            {
                return reading;
            }

            @Override
            public int track()
            {
                return track;
            }

            @Override
            public void show(int which)
            {
                did.add("show " + which);
            }
        });
    }

    private void plays(int seconds)
    {
        for (int i = 0; i < seconds * 4; i++)
        {
            position += 250;
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(250, TimeUnit.MILLISECONDS);
        }
    }

    private TextView notice()
    {
        return host.get().findViewById(android.R.id.content).findViewWithTag(WhatDidTheySay.TAG);
    }

    @Test
    public void tenSecondsBackWithSubtitlesUntilThatMoment() throws Exception
    {
        say.ask();
        assertEquals("Back 10 s · subtitles on until 42:20", notice().getText().toString());
        picture("ai-picks-04-what-did-they-say");
        plays(9);
        assertEquals(List.of("show 2", "from 2530000"), did);
        assertNull("the notice goes by itself", notice());
        plays(2);
        assertEquals("show -1", did.get(2));
        plays(20);
        assertEquals(3, did.size());
    }

    @Test
    public void askedTwiceItGoesFurtherBackAndStaysOnToTheSameMoment()
    {
        say.ask();
        plays(2);
        say.ask();
        assertEquals("from 2522000", did.get(3));
        plays(17);
        assertEquals(4, did.size());
        plays(2);
        assertEquals("show -1", did.get(4));
    }

    @Test
    public void subtitlesAlreadyOnAreLeftAlone()
    {
        reading = true;
        say.ask();
        assertEquals(List.of("from 2530000"), did);
        assertEquals("Back 10 s", notice().getText().toString());
        plays(15);
        assertEquals(1, did.size());
    }

    @Test
    public void aSubtitleChosenMeanwhileStays()
    {
        say.ask();
        plays(2);
        reading = true;
        plays(15);
        assertEquals(List.of("show 2", "from 2530000"), did);
    }

    @Test
    public void aFilmWithoutSubtitlesSaysSo()
    {
        track = -1;
        position = 4_000;
        say.ask();
        assertEquals(List.of("from 0"), did);
        assertEquals("Back 4 s · no subtitles to show", notice().getText().toString());
    }

    @Test
    public void jumpingAwayOrLeavingTurnsThemOff()
    {
        say.ask();
        position = 1_000_000;
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(250, TimeUnit.MILLISECONDS);
        assertEquals("show -1", did.get(2));
        say.ask();
        say.stop();
        assertEquals("show -1", did.get(did.size() - 1));
        assertNull(notice());
    }

    @Test
    public void yourLanguageThenTheSpokenOneAndNeverOnlyTheForeignParts()
    {
        VideoMetadata.SubtitleTrack[] tracks = {track("French", 0), track("English forced", 0), track("English", 0),
                                                track("Danish", 0)};
        String[] languages = {"fra", "eng", "eng", "dan"};
        assertEquals(2, WhatDidTheySay.choose(tracks, languages, "en", "dan"));
        assertEquals(3, WhatDidTheySay.choose(tracks, languages, "pt", "dan"));
        assertEquals(0, WhatDidTheySay.choose(tracks, languages, "pt", ""));
        assertEquals(-1, WhatDidTheySay.choose(new VideoMetadata.SubtitleTrack[0], new String[0], "en", "en"));
    }

    private static VideoMetadata.SubtitleTrack track(String name, int disposition)
    {
        VideoMetadata.SubtitleTrack made = org.mockito.Mockito.mock(VideoMetadata.SubtitleTrack.class);
        ReflectionHelpers.setField(made, "name", name);
        ReflectionHelpers.setField(made, "path", "");
        ReflectionHelpers.setField(made, "disposition", disposition);
        return made;
    }

    private static KeyEvent ok(int action, int repeat)
    {
        return new KeyEvent(0, 0, action, KeyEvent.KEYCODE_DPAD_CENTER, repeat);
    }

    @Test
    public void aShortPressIsLeftAloneAndAHeldOneAsksOnce()
    {
        HeldOk held = new HeldOk();
        Runnable ask = () -> did.add("asked");
        assertFalse(held.handle(ok(KeyEvent.ACTION_DOWN, 0), () -> true, ask));
        assertFalse(held.handle(ok(KeyEvent.ACTION_UP, 0), () -> true, ask));
        assertTrue(did.isEmpty());
        assertFalse(held.handle(ok(KeyEvent.ACTION_DOWN, 0), () -> true, ask));
        for (int i = 1; i < 6; i++)
        {
            assertTrue(held.handle(ok(KeyEvent.ACTION_DOWN, i), () -> true, ask));
        }
        assertTrue(held.handle(ok(KeyEvent.ACTION_UP, 0), () -> true, ask));
        assertEquals(List.of("asked"), did);
    }

    @Test
    public void aButtonWithTheRemoteKeepsItsOwnOk()
    {
        HeldOk held = new HeldOk();
        assertFalse(held.handle(ok(KeyEvent.ACTION_DOWN, 0), () -> false, () -> did.add("asked")));
        assertFalse(held.handle(ok(KeyEvent.ACTION_DOWN, 1), () -> true, () -> did.add("asked")));
        assertFalse(held.handle(ok(KeyEvent.ACTION_UP, 0), () -> true, () -> did.add("asked")));
        assertTrue(did.isEmpty());
    }

    private void picture(String name) throws Exception
    {
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertNotNull(notice());
        View decor = host.get().getWindow().getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, 1920, 1080);
        Bitmap shown = Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(shown);
        canvas.drawColor(Color.rgb(28, 44, 58));
        host.get().findViewById(android.R.id.content).draw(canvas);
        File out = new File("build/reports/preview-ui/" + name + ".png");
        out.getParentFile().mkdirs();
        try (FileOutputStream file = new FileOutputStream(out))
        {
            shown.compress(Bitmap.CompressFormat.PNG, 100, file);
        }
    }
}
