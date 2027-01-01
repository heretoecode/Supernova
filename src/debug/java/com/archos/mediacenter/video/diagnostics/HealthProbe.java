package com.archos.mediacenter.video.diagnostics;

import android.app.ActivityManager;
import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.strictmode.Violation;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.inspector.WindowInspector;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.RequiresApi;
import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.foundation.DoubleRingDrawable;
import com.archos.mediacenter.video.leanback.PreviewLibraryScan;
import com.archos.mediacenter.video.player.Player;
import com.archos.mediaprovider.video.VideoStore;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The health check's eyes inside the app (0.160.3 items 1 to 3). Only the emulator's debug build has it: it tells the
 * walk where the remote is, sets up the made-up library, and lists every disk, database or network use on the
 * screen's own thread. Its receiver answers adb alone (android.permission.DUMP).
 */
@RequiresApi(29)
public final class HealthProbe extends BroadcastReceiver
{
    private static final int FRAMES = 60;
    private static final Map<String, JSONObject> FINDINGS = new LinkedHashMap<>();

    /** Starts before the app does, so the first findings of a cold start are listed too. */
    public static final class Starter extends ContentProvider
    {
        @Override
        public boolean onCreate()
        {
            SlowWork.everyFinding = HealthProbe::found;
            SlowWork.install();
            if (getContext().getApplicationContext() instanceof Application)
                QueueWatch.start((Application) getContext().getApplicationContext());
            return true;
        }

        @Override
        public Cursor query(Uri uri, String[] columns, String where, String[] values, String order)
        {
            return null;
        }

        @Override
        public String getType(Uri uri)
        {
            return null;
        }

        @Override
        public Uri insert(Uri uri, ContentValues values)
        {
            return null;
        }

        @Override
        public int delete(Uri uri, String where, String[] values)
        {
            return 0;
        }

        @Override
        public int update(Uri uri, ContentValues values, String where, String[] arguments)
        {
            return 0;
        }
    }

    private static void found(Violation violation)
    {
        StackTraceElement[] stack = violation.getStackTrace();
        String kind = SlowWork.kind(violation, stack);
        String key = kind + "|" + SlowWork.site(stack);
        synchronized (FINDINGS)
        {
            try
            {
                JSONObject finding = FINDINGS.get(key);
                if (finding == null)
                {
                    JSONArray frames = new JSONArray();
                    for (int i = 0; i < stack.length && frames.length() < FRAMES; i++)
                        if (!stack[i].getClassName().startsWith("android.os.StrictMode"))
                            frames.put(stack[i].toString());
                    finding = new JSONObject()
                                  .put("kind", kind)
                                  .put("site", SlowWork.site(stack))
                                  .put("screen", Diagnostics.screenNow())
                                  .put("page", Diagnostics.openPage())
                                  .put("stack", frames)
                                  .put("times", 0);
                    FINDINGS.put(key, finding);
                }
                finding.put("times", finding.getInt("times") + 1);
            }
            catch (JSONException impossible)
            {
                throw new IllegalStateException(impossible);
            }
        }
    }

    @Override
    public void onReceive(Context context, Intent intent)
    {
        String ask = intent.getStringExtra("ask");
        try
        {
            if ("state".equals(ask))
                answer(state());
            else if ("setup".equals(ask))
                answer(setUp(context, intent.getStringExtra("roots")));
            else if ("library".equals(ask))
                later(context, HealthProbe::library);
            else if ("findings".equals(ask))
                later(context, HealthProbe::findings);
            else if ("words".equals(ask))
                answer(words());
            else if ("drawn".equals(ask))
                answer(DrawnCount.told());
            else if ("film".equals(ask))
                answer(film());
            else if ("result".equals(ask))
                answer(HealthSetUp.last());
            else
                answer(audit(context, String.valueOf(ask), intent));
        }
        catch (JSONException | IOException | RuntimeException failed)
        {
            setResult(1, String.valueOf(failed), null);
        }
    }

    /** What the player itself says of its film; while it waits for a server it may not be asked (it would freeze). */
    private static JSONObject film() throws JSONException
    {
        Player player = Player.sPlayer;
        JSONObject film = new JSONObject();
        if (player == null || player.isBusy())
            return film.put("state", player == null ? "none" : "busy");
        String state = player.isPlaying() ? "playing" : player.isPaused() ? "paused" : "neither";
        return film.put("state", state)
            .put("at", player.getCurrentPosition())
            .put("of", player.getDuration())
            .put("buffered", player.getBufferPosition());
    }

    /** The deep audit's questions (0.161.1). */
    private JSONObject audit(Context context, String ask, Intent intent) throws JSONException, IOException
    {
        switch (ask)
        {
            case "fill":
                String[] many = intent.getStringExtra("many").split(",");
                return HealthSetUp.start(ask, () -> HealthSetUp.fill(context, Integer.parseInt(many[0]),
                                                                     Integer.parseInt(many[1]),
                                                                     Integer.parseInt(many[2])));
            case "people":
                return HealthSetUp.start(ask, () -> HealthSetUp.people(context));
            case "share":
                return HealthSetUp.share(context, intent.getStringExtra("address"), intent.getStringExtra("user"),
                                         intent.getStringExtra("password"), intent.getStringExtra("name"));
            case "copy":
                return HealthSetUp.copy(context, intent.getStringExtra("address"));
            case "backup":
                return HealthSetUp.backup(context);
            case "open":
                return HealthSetUp.open(context, intent.getStringExtra("words"));
            case "card":
                return HealthSetUp.card(context, intent.getStringExtra("words"));
            case "change":
                return HealthSetUp.change(context, String.valueOf(intent.getStringExtra("id")),
                                          intent.getStringExtra("what"));
            case "copies":
                return HealthSetUp.copies(context);
            case "use":
                return HealthSetUp.start(ask, () -> HealthSetUp.use(context));
            case "report":
                // After a long walk it takes longer than a broadcast may
                return HealthSetUp.start(ask, () -> report(context));
            case "listing":
                return HealthSetUp.start(ask, () -> HealthSetUp.listing(intent.getStringExtra("address")));
            case "restore":
                return HealthSetUp.start(ask, () -> HealthRestore.tried(context, intent.getStringExtra("file")));
            case "gather":
                return HealthSetUp.start(ask, () -> HealthSetUp.gather(context));
            case "check":
                return HealthSetUp.start(ask, () -> HealthSetUp.check(context));
            case "recent":
                return recent(context);
            case "tree":
                return HealthView.written(context);
            case "watch":
                return HealthWatch.start();
            case "watched":
                return HealthWatch.written(context);
            case "old_database":
                return HealthOldDatabase.made(context, Integer.parseInt(intent.getStringExtra("version")),
                                              intent.getStringExtra("film"));
            case "old_film":
                return HealthOldDatabase.film(context, intent.getStringExtra("film"));
            case "person":
                return HealthPeople.step(context, intent);
            case "titles":
                return HealthTitles.written(context, "viewer".equals(intent.getStringExtra("whose")));
            case "player":
                return HealthPlayer.told();
            case "choose":
                return HealthPlayer.choose(intent.getStringExtra("what"),
                                           Integer.parseInt(intent.getStringExtra("value")));
            case "sound":
                return HealthSound.wanted(context, intent.getStringExtra("how"));
            case "type":
                return HealthView.type(intent.getStringExtra("words"));
            case "cards":
                return HealthCards.start();
            case "carded":
                return HealthCards.written(context);
            case "guard":
                return HealthGuard.start(context);
            case "guarded":
                return HealthGuard.written(context);
            case "prefs":
                return HealthPrefs.written(context);
            case "pref":
                return HealthPrefs.set(context, intent.getStringExtra("name"), intent.getStringExtra("kind"),
                                       intent.getStringExtra("value"));
            default:
                return new JSONObject().put("error", "no such question: " + ask);
        }
    }

    /** Back in front with whatever was on top, as from Android's own list of the apps used last. */
    private static JSONObject recent(Context context) throws JSONException
    {
        List<ActivityManager.AppTask> tasks = context.getSystemService(ActivityManager.class).getAppTasks();
        if (!tasks.isEmpty())
            tasks.get(0).moveToFront();
        return new JSONObject().put("tasks", tasks.size());
    }

    private interface Reading
    {
        JSONObject read(Context context) throws JSONException, IOException;
    }

    private void later(Context context, Reading reading)
    {
        PendingResult result = goAsync();
        new Thread(() -> {
            try
            {
                result.setResult(0, reading.read(context).toString(), null);
            }
            catch (JSONException | IOException | RuntimeException failed)
            {
                result.setResult(1, String.valueOf(failed), null);
            }
            result.finish();
        }, "HealthProbe").start();
    }

    private void answer(JSONObject words)
    {
        setResult(0, words.toString(), null);
    }

    /** Where the remote is: the window in front, what has focus, and roughly how much is on the page. */
    private static JSONObject state() throws JSONException
    {
        JSONObject state = new JSONObject()
                               .put("screen", Diagnostics.screenNow())
                               .put("page", Diagnostics.openPage())
                               .put("uptime", SystemClock.uptimeMillis());
        List<View> windows = WindowInspector.getGlobalWindowViews();
        state.put("windows", windows.size());
        for (View window : windows)
        {
            if (!window.hasWindowFocus())
                continue;
            int[] seen = new int[3];
            count(window, seen);
            state.put("texts", seen[0]).put("views", seen[1]).put("waiting", seen[2]);
            View focused = window.findFocus();
            if (focused != null)
                state.put("focus", focus(focused));
        }
        return state;
    }

    private static JSONObject focus(View view) throws JSONException
    {
        Rect box = new Rect();
        view.getGlobalVisibleRect(box);
        Object tag = view.getTag(R.id.preview_diagnostic_semantic);
        if (!(tag instanceof String))
            tag = view.getTag();
        StringBuilder words = new StringBuilder();
        words(view, words);
        return new JSONObject()
            .put("type", view.getClass().getSimpleName())
            .put("tag", tag instanceof String ? tag : "")
            .put("says", view.getContentDescription() == null ? "" : view.getContentDescription().toString())
            .put("words", words.toString())
            .put("around", around(view))
            .put("box", box.flattenToString());
    }

    /** The words of the row it stands in: a button says "Open", and its row says of what. */
    private static JSONArray around(View view)
    {
        JSONArray rows = new JSONArray();
        ViewParent above = view.getParent();
        for (int i = 0; i < 4 && above instanceof View; i++)
        {
            StringBuilder said = new StringBuilder();
            words((View) above, said);
            rows.put(said.toString());
            above = above.getParent();
        }
        return rows;
    }

    private static void words(View view, StringBuilder into)
    {
        if (view.getVisibility() != View.VISIBLE || into.length() > 80)
            return;
        if (view instanceof TextView && ((TextView) view).length() > 0)
            into.append(into.length() == 0 ? "" : " · ").append(((TextView) view).getText());
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
                words(((ViewGroup) view).getChildAt(i), into);
    }

    private static void count(View view, int[] seen)
    {
        if (view.getVisibility() != View.VISIBLE || view.getAlpha() == 0)
            return;
        seen[1]++;
        if (view instanceof TextView && ((TextView) view).length() > 0 && view.getGlobalVisibleRect(new Rect()))
            seen[0]++;
        if (waits(view))
            seen[2]++;
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
                count(((ViewGroup) view).getChildAt(i), seen);
    }

    /** A ring that says "wait": Supernova's own turning, as a picture or beside words, or Android's. */
    private static boolean waits(View view)
    {
        if (!view.isShown() || !view.getGlobalVisibleRect(new Rect()))
            return false;
        if (view instanceof ProgressBar && ((ProgressBar) view).isIndeterminate())
            return true;
        boolean ring = turns(view.getBackground());
        if (view instanceof ImageView)
            ring |= turns(((ImageView) view).getDrawable());
        if (view instanceof TextView)
            for (Drawable beside : ((TextView) view).getCompoundDrawablesRelative())
                ring |= turns(beside);
        return ring;
    }

    /** Standing still it is Supernova's mark, as on Settings › About. */
    private static boolean turns(Drawable picture)
    {
        return picture instanceof DoubleRingDrawable && ((DoubleRingDrawable) picture).isRunning();
    }

    /** Every word that can be read on the page in front, with the ring's count: what a page says without a network. */
    private static JSONObject words() throws JSONException
    {
        JSONArray said = new JSONArray();
        int[] seen = new int[3];
        for (View window : WindowInspector.getGlobalWindowViews())
            if (window.hasWindowFocus())
            {
                count(window, seen);
                say(window, said);
            }
        return new JSONObject().put("words", said).put("waiting", seen[2]);
    }

    private static void say(View view, JSONArray said)
    {
        if (view.getVisibility() != View.VISIBLE || view.getAlpha() == 0)
            return;
        if (view instanceof TextView && ((TextView) view).length() > 0 && view.getGlobalVisibleRect(new Rect()))
            said.put(((TextView) view).getText().toString());
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
                say(((ViewGroup) view).getChildAt(i), said);
    }

    /** What Files' Save does for a first library: its folders, then a scan. */
    private static JSONObject setUp(Context context, String folders) throws JSONException
    {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        Set<String> roots = new LinkedHashSet<>(Arrays.asList(folders.split(",")));
        boolean saved = prefs.edit()
                            .putStringSet("supernova_library_roots", roots)
                            .putBoolean("supernova_library_policy_initialized", true)
                            .putBoolean("supernova_onboarding_complete", true)
                            .commit();
        new Handler(Looper.getMainLooper()).post(() -> PreviewLibraryScan.request(context));
        return new JSONObject().put("saved", saved).put("roots", new JSONArray(roots));
    }

    /** How much of the made-up library is in, and how much of it has its details. */
    private static JSONObject library(Context context) throws JSONException
    {
        JSONObject library = new JSONObject();
        library.put("videos", rows(context, null));
        library.put("matched", rows(context, VideoStore.Video.VideoColumns.ARCHOS_MEDIA_SCRAPER_ID + ">0"));
        return library;
    }

    private static int rows(Context context, String where)
    {
        try (Cursor cursor = context.getContentResolver().query(VideoStore.Video.Media.EXTERNAL_CONTENT_URI,
                                                                new String[] {VideoStore.Video.VideoColumns._ID}, where,
                                                                null, null))
        {
            return cursor == null ? -1 : cursor.getCount();
        }
    }

    private static JSONObject findings(Context context) throws JSONException, IOException
    {
        JSONArray all = new JSONArray();
        synchronized (FINDINGS)
        {
            for (JSONObject finding : FINDINGS.values())
                all.put(finding);
        }
        byte[] words = new JSONObject().put("findings", all).toString().getBytes(StandardCharsets.UTF_8);
        try (FileOutputStream file = context.openFileOutput("health-findings.json", Context.MODE_PRIVATE))
        {
            file.write(words);
        }
        return new JSONObject().put("count", all.length());
    }

    /** The owner's own diagnostics report, as Settings would save it. */
    private static JSONObject report(Context context) throws JSONException, IOException
    {
        try (FileOutputStream file = context.openFileOutput("health-report.zip", Context.MODE_PRIVATE))
        {
            Diagnostics.export(context, file);
        }
        return new JSONObject().put("saved", true);
    }
}
