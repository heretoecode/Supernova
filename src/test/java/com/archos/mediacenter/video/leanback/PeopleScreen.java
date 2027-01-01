package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.TextView;

import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.RecyclerView;

import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.people.Titles;
import com.squareup.picasso.Picasso;

import org.robolectric.Robolectric;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.shadows.ShadowChoreographer;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.util.ReflectionHelpers;

import java.io.File;
import java.io.FileOutputStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/** A real page in the real app frame, its panels and menus on top, and the remote: for the users and tags tests. */
public final class PeopleScreen
{
    private static final int WIDTH = 1920;
    private static final int HEIGHT = 1080;
    private final ActivityController<? extends Activity> host;
    private final TopNavigation navigation;
    private View shown;
    public final PreviewPages pages;
    public final Snapshot library;

    /** Before the first page: set up already, pictures can be asked for, nothing goes online, and time stands still. */
    public static void ready()
    {
        startedUp();
        ShadowChoreographer.setPaused(true);
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16));
        PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication()).edit()
            .putBoolean("supernova_onboarding_complete", true).commit();
        PreviewAsyncFixtures.offlineTransport();
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException none)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
    }

    /** The app settles its own set-up a moment after it starts: what a test says has to come after. */
    private static void startedUp()
    {
        for (Thread thread : Thread.getAllStackTraces().keySet())
        {
            if ("nova-deferred-init".equals(thread.getName()))
            {
                try
                {
                    thread.join(10_000);
                }
                catch (InterruptedException stopped)
                {
                    throw new AssertionError(stopped);
                }
            }
        }
    }

    /** Films and shows with made-up names, one of each half-way through. */
    public static Snapshot madeUp()
    {
        return Review0158Fixture.snapshot();
    }

    public PeopleScreen(String tab)
    {
        this(tab, Review0158Fixture.snapshot());
    }

    public PeopleScreen(String tab, Snapshot whole)
    {
        library = whole;
        PreviewLibraryLoader.cached = library;
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        pages = new PreviewPages(host.get(), (holder, item) -> {
        });
        navigation = new TopNavigation(host.get(), pages, pages::setTab, pages::atTop);
        shown = navigation;
        host.get().setContentView(navigation);
        pages.setDiscovery(new PreviewDiscovery());
        pages.setSnapshot(library);
        settle();
        navigation.findViewWithTag("semantic:topnav." + tab).performClick();
        settle();
    }

    /** Over a page that its own activity put there. */
    public PeopleScreen(ActivityController<? extends Activity> started)
    {
        library = null;
        host = started;
        pages = null;
        navigation = null;
        shown = started.get().getWindow().getDecorView();
        settle();
        host.windowFocusChanged(true);
        settle();
    }

    public void close() throws Exception
    {
        for (Dialog dialog : showing())
        {
            dialog.setOnDismissListener(null);
            dialog.dismiss();
        }
        host.pause().stop().destroy();
        PreviewAsyncFixtures.drain();
        PreviewLibraryLoader.cached = null;
    }

    /** The page's own tabs, wherever they stand on it. */
    public PageTabs tabs()
    {
        return tabs(shown);
    }

    private static PageTabs tabs(View view)
    {
        if (view instanceof PageTabs)
        {
            return (PageTabs) view;
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            PageTabs found = tabs(((ViewGroup) view).getChildAt(i));
            if (found != null)
            {
                return found;
            }
        }
        return null;
    }

    /** Another page in this one's place, under the same top bar. */
    public void show(View other)
    {
        shown = new TopNavigation(host.get(), other, tab -> {
        }, () -> false);
        host.get().setContentView(shown);
        settle();
    }

    /** The library has been read again, as after each stretch of a scan; the page has not come to rest yet. */
    public void library(Snapshot now)
    {
        pages.setSnapshot(now);
    }

    public Activity activity()
    {
        return host.get();
    }

    /** Back on the page itself, with nothing open over it. */
    public void leave()
    {
        ((androidx.activity.ComponentActivity) activity()).getOnBackPressedDispatcher().onBackPressed();
    }

    /** Something else is on its way to the front, or has gone again. */
    public void paused(boolean paused)
    {
        host.windowFocusChanged(!paused);
        if (paused)
        {
            host.pause();
        }
        else
        {
            host.resume();
        }
        settle();
    }

    /** What the library's films are called where users and tags are kept, in its order. */
    public List<String> films()
    {
        return names(library.movies);
    }

    public static List<String> names(List<Entry> entries)
    {
        List<String> names = new ArrayList<>();
        for (Entry entry : entries)
        {
            names.add(Titles.of(entry));
        }
        return names;
    }

    public void settle()
    {
        Review0158Fixture.settle(shown);
    }

    public void pass(long ms)
    {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms));
    }

    /** Until every poster is there and has come up fully: what the page draws no longer changes. */
    public void still() throws Exception
    {
        Bitmap before = drawn();
        for (int same = 0, tries = 0; same < 3 && tries < 60; tries++)
        {
            Thread.sleep(40);
            pass(200);
            Bitmap now = drawn();
            same = now.sameAs(before) ? same + 1 : 0;
            before = now;
        }
    }

    private Bitmap drawn()
    {
        Bitmap bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
        activity().getWindow().getDecorView().draw(new Canvas(bitmap));
        return bitmap;
    }

    public void waitFor(BooleanSupplier done) throws Exception
    {
        long until = System.currentTimeMillis() + 60_000;
        while (!done.getAsBoolean() && System.currentTimeMillis() < until)
        {
            Thread.sleep(20);
            settle();
        }
        assertTrue("Waited in vain; the screen says " + said(layers().get(0)), done.getAsBoolean());
        settle();
    }

    // What is on the screen.

    private static List<String> said(View view)
    {
        List<String> said = new ArrayList<>();
        if (view instanceof TextView && view.isShown())
        {
            said.add(((TextView) view).getText().toString());
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            said.addAll(said(((ViewGroup) view).getChildAt(i)));
        }
        return said;
    }

    /** All the words of the window on top, a menu's or the page's. */
    public List<String> onTop()
    {
        return said(layers().get(0));
    }

    /** The open windows, the lowest first. */
    private static List<Dialog> showing()
    {
        List<Dialog> open = new ArrayList<>();
        for (Dialog dialog : ShadowDialog.getShownDialogs())
        {
            if (dialog.isShowing())
            {
                open.add(dialog);
            }
        }
        return open;
    }

    public boolean dialogShowing()
    {
        return !showing().isEmpty();
    }

    /** The windows' content and the page's, the top one first. */
    private List<View> layers()
    {
        List<View> layers = new ArrayList<>();
        for (Dialog dialog : showing())
        {
            layers.add(0, dialog.getWindow().getDecorView());
        }
        layers.add(activity().getWindow().getDecorView());
        return layers;
    }

    /** Null when nothing with this tag is on the screen. */
    public View find(String tag)
    {
        for (View layer : layers())
        {
            View found = layer.findViewWithTag(tag);
            if (found != null)
            {
                return found;
            }
        }
        return null;
    }

    public View row(String tag)
    {
        View found = find(tag);
        assertNotNull(tag + " is on the screen", found);
        return found;
    }

    /** Anything that says this; null when nothing does. */
    public View text(String words)
    {
        for (View layer : layers())
        {
            View found = Review0158Fixture.anyText(layer, words);
            if (found != null)
            {
                return found;
            }
        }
        return null;
    }

    /** What OK would press for these words: the button that says so, or the row they are on. */
    public View clickable(String words)
    {
        for (View layer : layers())
        {
            View found = clickable(layer, words, null);
            if (found != null)
            {
                return found;
            }
        }
        throw new AssertionError("Nothing to press says " + words);
    }

    private static View clickable(View view, String words, View button)
    {
        View presses = view.isClickable() ? view : button;
        if (presses != null && view.isShown() && view instanceof TextView
            && ((TextView) view).getText().toString().contains(words))
        {
            return presses;
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            View found = clickable(((ViewGroup) view).getChildAt(i), words, presses);
            if (found != null)
            {
                return found;
            }
        }
        return null;
    }

    /** How many things on the page say this. */
    public int count(String words)
    {
        return count(shown, words);
    }

    private static int count(View view, String words)
    {
        int count = view instanceof TextView && view.isShown()
                && ((TextView) view).getText().toString().contains(words) ? 1 : 0;
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            count += count(((ViewGroup) view).getChildAt(i), words);
        }
        return count;
    }

    /** A row's value at the right. */
    public String value(String tag)
    {
        return ((TextView) row(tag).findViewWithTag("value")).getText().toString();
    }

    /** The tag of what the remote is on, in the top window. */
    public String focused()
    {
        List<Dialog> open = showing();
        // Asked of the views: Robolectric's activity knows only what a test told it.
        View focus = open.isEmpty() ? activity().getWindow().getDecorView().findFocus()
                                    : open.get(open.size() - 1).getCurrentFocus();
        return focus == null || focus.getTag() == null ? null : focus.getTag().toString();
    }

    public View icon()
    {
        return navigation.findViewWithTag("semantic:topnav.user");
    }

    // The remote.

    public void press(String tag)
    {
        press(row(tag));
    }

    public void press(View view)
    {
        view.requestFocus();
        assertTrue("OK does something on " + view.getTag(), view.performClick());
        settle();
    }

    public void pressIcon()
    {
        press(icon());
    }

    /** The remote on the row that says this; its buttons come up. */
    public void focus(String words)
    {
        clickable(words).requestFocus();
        settle();
    }

    public void pressText(String words)
    {
        press(clickable(words));
    }

    public void pressDescribed(String words)
    {
        for (View layer : layers())
        {
            View found = Review0158Fixture.byDescription(layer, words);
            if (found != null)
            {
                press(found);
                return;
            }
        }
        throw new AssertionError(words + " is not on the screen");
    }

    public void key(String tag, int key)
    {
        key(row(tag), key);
    }

    public void key(View view, int key)
    {
        view.requestFocus();
        view.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        view.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
        settle();
    }

    /** A key as the remote sends it: to the window in front, whatever has the focus there. */
    public void remote(int key)
    {
        View window = layers().get(0);
        window.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        window.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
        settle();
    }

    /** Down at once, whatever the page is doing: what nobody takes moves the focus, as Android does it. */
    public void down()
    {
        View window = layers().get(0);
        if (window.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN)))
        {
            return;
        }
        View focus = window.findFocus();
        View next = focus == null ? null : focus.focusSearch(View.FOCUS_DOWN);
        if (next != null && next != focus)
        {
            next.requestFocus(View.FOCUS_DOWN);
        }
        else if (focus == null)
        {
            window.requestFocus(View.FOCUS_DOWN);
        }
    }

    /** Another page covers this one, whose window Android then neither lays out nor draws; or it is in front again. */
    public void behind(boolean covered)
    {
        Object window = ReflectionHelpers.getField(activity().getWindow().getDecorView(), "mAttachInfo");
        if (covered)
        {
            host.windowFocusChanged(false).pause();
        }
        ReflectionHelpers.setField(window, "mWindowVisibility", covered ? View.INVISIBLE : View.VISIBLE);
        ((RecyclerView) ReflectionHelpers.getField(pages, "list")).suppressLayout(covered);
        if (!covered)
        {
            host.resume().windowFocusChanged(true);
        }
    }

    public void back()
    {
        List<Dialog> open = showing();
        open.get(open.size() - 1).cancel();
        settle();
    }

    public PreviewKeyboard keyboard()
    {
        List<Dialog> open = showing();
        return open.isEmpty() ? null
                              : PreviewPagesTest.keyboardIn(open.get(open.size() - 1).getWindow().getDecorView());
    }

    /** Typed on the one keyboard, then Back, which keeps it. */
    public void type(String words)
    {
        assertNotNull("The keyboard is open", keyboard());
        List<Dialog> open = showing();
        EditText box = box(open.get(open.size() - 1).getWindow().getDecorView());
        assertNotNull(box);
        box.setText(words);
        settle();
        back();
    }

    private static EditText box(View view)
    {
        if (view instanceof EditText)
        {
            return (EditText) view;
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            EditText found = box(((ViewGroup) view).getChildAt(i));
            if (found != null)
            {
                return found;
            }
        }
        return null;
    }

    // Pictures.

    /** The page and every window on it as the TV shows them, each dimming what is behind it. */
    public void picture(String name) throws Exception
    {
        Bitmap bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        centred(shown);
        activity().getWindow().getDecorView().draw(canvas);
        Rect under = new Rect();
        WindowManager.LayoutParams behind = new WindowManager.LayoutParams();
        for (Dialog dialog : showing())
        {
            WindowManager.LayoutParams window = dialog.getWindow().getAttributes();
            if ((window.flags & WindowManager.LayoutParams.FLAG_DIM_BEHIND) != 0)
            {
                canvas.drawColor(Color.argb(Math.round(255 * window.dimAmount), 0, 0, 0));
            }
            View decor = dialog.getWindow().getDecorView();
            Rect at = place(dialog, decor);
            if (PreviewPagesTest.keyboardIn(decor) != null)
            {
                // A test places every window from the left: the keyboard stays with its row in a panel at the right.
                at.offset(under.left - behind.x, under.top - behind.y);
            }
            centred(decor);
            canvas.save();
            canvas.translate(at.left, at.top);
            decor.draw(canvas);
            canvas.restore();
            under = at;
            behind = window;
        }
        File file = new File("build/reports/preview-ui/" + name + ".png");
        file.getParentFile().mkdirs();
        try (FileOutputStream out = new FileOutputStream(file))
        {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }

    private static Rect place(Dialog dialog, View decor)
    {
        WindowManager.LayoutParams window = dialog.getWindow().getAttributes();
        decor.measure(size(window.width, WIDTH), size(window.height, HEIGHT));
        int width = decor.getMeasuredWidth();
        int height = decor.getMeasuredHeight();
        decor.layout(0, 0, width, height);
        int across = window.gravity & android.view.Gravity.HORIZONTAL_GRAVITY_MASK;
        int down = window.gravity & android.view.Gravity.VERTICAL_GRAVITY_MASK;
        int x = across == android.view.Gravity.LEFT ? window.x
            : across == android.view.Gravity.RIGHT ? WIDTH - width - window.x : (WIDTH - width) / 2;
        int y = down == android.view.Gravity.TOP ? window.y
            : down == android.view.Gravity.BOTTOM ? HEIGHT - height - window.y : (HEIGHT - height) / 2;
        return new Rect(x, y, x + width, y + height);
    }

    private static int size(int wanted, int most)
    {
        return View.MeasureSpec.makeMeasureSpec(wanted > 0 ? wanted : most,
                                                wanted == WindowManager.LayoutParams.WRAP_CONTENT
                                                    ? View.MeasureSpec.AT_MOST : View.MeasureSpec.EXACTLY);
    }

    /** Words centred on one line only move into place as they are drawn on a real screen. */
    private static void centred(View view)
    {
        if (view instanceof TextView)
        {
            ((TextView) view).onPreDraw();
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            centred(((ViewGroup) view).getChildAt(i));
        }
    }
}
