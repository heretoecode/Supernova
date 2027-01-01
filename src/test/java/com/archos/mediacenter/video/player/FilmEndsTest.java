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
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.FinishedCard;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** #365, #368 (`ideas-v1/tv/02`): the card that comes as a film's credits start, with a made-up film. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class FilmEndsTest
{
    private static final String SPACE = "It takes 31 GB on Seedbox. Removing it tells Radarr not to fetch it again.";

    private final List<String> answers = new ArrayList<>();
    private ActivityController<Activity> host;
    private FilmEnds ends;
    private Object playing = 1L;
    private boolean credits;
    private boolean busy;
    private boolean rates = true;
    private String space = SPACE;
    private int asked;

    @Before
    public void aFilmPlays()
    {
        host = Robolectric.buildActivity(Activity.class).setup().visible();
        host.windowFocusChanged(true);
        ends = new FilmEnds(host.get(), new FilmEnds.Film()
        {
            @Override
            public Object playing()
            {
                return playing;
            }

            @Override
            public boolean inCredits()
            {
                return credits;
            }

            @Override
            public boolean busy()
            {
                return busy;
            }

            @Override
            public void ask(Consumer<FilmEnds.Asked> ready)
            {
                asked++;
                ready.accept(new FilmEnds.Asked("Glass Garden", rates, space, new Answers()));
            }

            @Override
            public void leave()
            {
                answers.add("left the player");
            }
        });
    }

    private final class Answers implements FinishedCard.Answers
    {
        @Override
        public void rated(int rating)
        {
            answers.add("rated " + rating);
        }

        @Override
        public void remove()
        {
            answers.add("remove");
        }

        @Override
        public void keep()
        {
            answers.add("keep");
        }

        @Override
        public void askInAWeek()
        {
            answers.add("a week");
        }

        @Override
        public void done()
        {
            answers.add("done");
        }
    }

    @After
    public void close()
    {
        ends.stop();
        host.pause().stop().destroy();
    }

    private View find(String tag)
    {
        return host.get().findViewById(android.R.id.content).findViewWithTag(tag);
    }

    private String focused()
    {
        View focus = host.get().getWindow().getDecorView().findFocus();
        return focus == null ? null : (String) focus.getTag();
    }

    private void creditsStart()
    {
        credits = true;
        ends.check();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(1, TimeUnit.SECONDS);
    }

    private boolean press(int key)
    {
        boolean mine = ends.handleKey(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        ends.handleKey(new KeyEvent(KeyEvent.ACTION_UP, key));
        return mine;
    }

    private void picture(String name) throws Exception
    {
        View root = host.get().findViewById(android.R.id.content);
        ((ViewGroup) root).setBackgroundColor(0xFF1A2230);
        root.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, 1920, 1080);
        Bitmap picture = Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(picture));
        File to = new File("build/reports/preview-ui/" + name + ".png");
        to.getParentFile().mkdirs();
        try (FileOutputStream out = new FileOutputStream(to))
        {
            picture.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }

    @Test
    public void rateItThenKeepItAndTheFilmPlaysOn() throws Exception
    {
        ends.check();
        assertNull(find("finished.card"));
        assertFalse("the remote is the film's", press(KeyEvent.KEYCODE_DPAD_CENTER));
        creditsStart();
        assertEquals("finished.rate.8", focused());
        assertEquals("8 · Great. Left and Right to change, OK to send. Back skips it.",
                     ((TextView) find("finished.rate.words")).getText().toString());
        assertEquals(SPACE, ((TextView) find("finished.space")).getText().toString());
        picture("space-i02-film-ends");
        press(KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals("finished.rate.9", focused());
        press(KeyEvent.KEYCODE_DPAD_CENTER);
        assertEquals(List.of("rated 9"), answers);
        assertEquals("nothing goes for an OK too many", "finished.Keep it", focused());
        assertEquals("Sent to Trakt: 9 · Superb", ((TextView) find("finished.rate.words")).getText().toString());
        picture("space-i02-film-ends-rated");
        press(KeyEvent.KEYCODE_DPAD_UP);
        assertEquals("it was answered", "finished.Keep it", focused());
        press(KeyEvent.KEYCODE_DPAD_CENTER);
        assertEquals(List.of("rated 9", "keep", "done"), answers);
        assertNull(find("finished.card"));
        ends.check();
        assertNull("once a film", find("finished.card"));
        assertEquals(1, asked);
    }

    @Test
    public void removeItLeavesThePlayer()
    {
        rates = false;
        creditsStart();
        assertNull(find("finished.rate.8"));
        assertEquals("finished.Keep it", focused());
        press(KeyEvent.KEYCODE_DPAD_LEFT);
        press(KeyEvent.KEYCODE_DPAD_CENTER);
        assertEquals(List.of("remove", "left the player", "done"), answers);
    }

    @Test
    public void ratingAloneEndsWithTheRating()
    {
        space = null;
        creditsStart();
        assertNull(find("finished.Keep it"));
        press(KeyEvent.KEYCODE_DPAD_DOWN);
        assertEquals("finished.rate.8", focused());
        press(KeyEvent.KEYCODE_DPAD_CENTER);
        assertEquals(List.of("rated 8", "done"), answers);
    }

    @Test
    public void withNothingToAskNothingComes()
    {
        rates = false;
        space = null;
        creditsStart();
        assertNull(find("finished.card"));
    }

    @Test
    public void itWaitsForTheControlsAndGoesWithTheCredits()
    {
        busy = true;
        creditsStart();
        assertNull(find("finished.card"));
        busy = false;
        ends.check();
        assertNotNull(find("finished.card"));
        credits = false;
        ends.check();
        assertNull("back in the film", find("finished.card"));
        creditsStart();
        assertNotNull("and the credits again", find("finished.card"));
        assertTrue(ends.back());
        assertNull(find("finished.card"));
        assertFalse(ends.back());
        ends.check();
        assertNull("Back was the answer", find("finished.card"));
    }

    /** An OK meant for the film, as the card comes. */
    @Test
    public void anOkAsItComesAnswersNothing()
    {
        credits = true;
        ends.check();
        assertTrue(press(KeyEvent.KEYCODE_DPAD_CENTER));
        assertEquals(List.of(), answers);
        assertNotNull(find("finished.card"));
    }
}
