package com.archos.mediacenter.video.leanback.files;

import android.app.Dialog;
import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;

import com.archos.filecorelibrary.MetaFile2;
import com.archos.mediacenter.filecoreextension.upnp2.RawListerFactoryWithUpnp;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.filebrowsing.BrowserSelection;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * The one folder picker (RULES §7b) where several can be chosen: OK ticks a folder, Right looks inside it, and Add at
 * the foot keeps what is ticked. The same list for this device, a drive and a server (ONBOARDING.md, "Add your videos:
 * what each row does"). Nothing changes until Add; Back leaves everything as it was.
 */
public final class FoldersPicker
{
    private static final ExecutorService LIST = Executors.newSingleThreadExecutor(work -> {
        Thread thread = new Thread(work, "supernova-folders-picker");
        thread.setDaemon(true);
        return thread;
    });
    /** A folder that answers sooner than this shows no "Looking" line first. */
    private static final long PATIENCE_MS = 300;

    private static final String UP = "Up";

    /** One folder found inside another. */
    static final class Folder
    {
        final String name;
        final Uri place;

        Folder(String name, Uri place)
        {
            this.name = name;
            this.place = place;
        }
    }

    /** What is ticked, by each place's one spelling: never a folder and one above it at once. Pure. */
    static final class Ticked
    {
        private final Map<String, Uri> places = new LinkedHashMap<>();
        /** The folders in each place that was looked into. */
        private final Map<String, List<Folder>> held = new HashMap<>();

        Ticked(Collection<Uri> already)
        {
            for (Uri place : already)
            {
                places.put(BrowserSelection.canonical(place), place);
            }
        }

        /** In use itself, or because a folder above it is. */
        boolean uses(Uri place)
        {
            return uses(BrowserSelection.canonical(place));
        }

        private boolean uses(String key)
        {
            for (String one : places.keySet())
            {
                if (BrowserSelection.contains(one, key))
                {
                    return true;
                }
            }
            return false;
        }

        /** How many ticked folders are somewhere inside this one, itself not counted. */
        int inside(Uri place)
        {
            String key = BrowserSelection.canonical(place);
            int found = 0;
            for (String one : places.keySet())
            {
                found += !one.equals(key) && BrowserSelection.contains(key, one) ? 1 : 0;
            }
            return found;
        }

        void add(Uri place)
        {
            String key = BrowserSelection.canonical(place);
            places.keySet().removeIf(one -> BrowserSelection.contains(key, one) || BrowserSelection.contains(one, key));
            places.put(key, place);
        }

        /** What a folder that was looked into holds, for {@link #press}. */
        void lookedInto(Uri at, List<Folder> folders)
        {
            held.put(BrowserSelection.canonical(at), folders);
        }

        /**
         * OK on a folder: ticked, or no longer. Taking one away from a folder that was used whole leaves everything
         * else in there ticked in its place, on each level down to the one that was taken away.
         */
        void press(Uri place)
        {
            if (!uses(place))
            {
                add(place);
                return;
            }
            String key = BrowserSelection.canonical(place);
            if (places.remove(key) != null)
            {
                return;
            }
            List<String> levels = new ArrayList<>(held.keySet());
            levels.removeIf(at -> at.equals(key) || !BrowserSelection.contains(at, key) || !uses(at));
            levels.sort(Comparator.comparingInt(String::length));
            places.keySet().removeIf(one -> BrowserSelection.contains(one, key));
            for (String level : levels)
            {
                for (Folder folder : held.get(level))
                {
                    String beside = BrowserSelection.canonical(folder.place);
                    if (!BrowserSelection.contains(beside, key))
                    {
                        places.put(beside, folder.place);
                    }
                }
            }
        }

        List<Uri> all()
        {
            return new ArrayList<>(places.values());
        }

        int count()
        {
            return places.size();
        }
    }

    private final Context context;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final String title;
    /** The place's own name ("Media Drive"); its top, above which nothing is offered. */
    private final String name;
    private final Uri top;
    /** "Use the whole drive" and its icon, or null where the whole place can't be used. */
    private final String whole;
    private final String wholeIcon;
    private final boolean hadSome;
    private final Ticked ticked;
    private final Consumer<List<Uri>> done;
    private Dialog shown;
    private int asked;

    private FoldersPicker(Context context, String title, String name, Uri top, String whole, String wholeIcon,
                          Collection<Uri> already, Consumer<List<Uri>> done)
    {
        this.context = context;
        this.title = title;
        this.name = name;
        this.top = top;
        this.whole = whole;
        this.wholeIcon = wholeIcon;
        this.done = done;
        ticked = new Ticked(already);
        hadSome = !already.isEmpty();
    }

    /**
     * @param whole what the first, focused row says ("Use the whole drive"), or null for none
     * @param already the folders in use now, shown ticked
     * @param done what is in use after Add (or the whole place alone); not called on Back
     */
    public static void show(Context context, String title, String name, Uri top, String whole, String wholeIcon,
                            Collection<Uri> already, Consumer<List<Uri>> done)
    {
        new FoldersPicker(context, title, name, top, whole, wholeIcon, already, done).open(top, null);
    }

    // ---- looking inside ----

    private void open(Uri at, Uri from)
    {
        int now = ++asked;
        main.postDelayed(() -> {
            if (now == asked)
            {
                looking(at, now);
            }
        }, PATIENCE_MS);
        LIST.execute(() -> {
            List<Folder> found = folders(at);
            main.post(() -> {
                if (now == asked)
                {
                    asked++;
                    list(at, found, from);
                }
            });
        });
    }

    /** A server that takes its time says so; Back stops waiting for it. */
    private void looking(Uri at, int now)
    {
        close();
        shown = PreviewDialog.list(context, title,
                                   new String[] {"— " + where(at), PreviewDialog.NOTE + "Looking for folders…"}, null,
                                   index -> {
                                   });
        if (shown != null)
        {
            shown.setOnCancelListener(left -> asked = Math.max(asked, now + 1));
        }
    }

    /** The folders inside, by name; null when the place didn't answer. */
    static List<Folder> folders(Uri at)
    {
        List<Folder> found = new ArrayList<>();
        try
        {
            if ("file".equalsIgnoreCase(at.getScheme()))
            {
                File[] inside = new File(String.valueOf(at.getPath())).listFiles(File::isDirectory);
                if (inside == null)
                {
                    return null;
                }
                for (File folder : inside)
                {
                    found.add(new Folder(folder.getName(), Uri.fromFile(folder)));
                }
            }
            else
            {
                for (MetaFile2 one : RawListerFactoryWithUpnp.getRawListerForUrl(at).getFileList())
                {
                    if (one.isDirectory())
                    {
                        found.add(new Folder(one.getName(), one.getUri()));
                    }
                }
            }
        }
        catch (Exception unanswered)
        {
            return null;
        }
        boolean onDrive = "file".equalsIgnoreCase(at.getScheme());
        found.removeIf(folder -> SystemFolders.hides(folder.name, onDrive));
        found.sort((a, b) -> a.name.toLowerCase(Locale.ROOT).compareTo(b.name.toLowerCase(Locale.ROOT)));
        return found;
    }

    // ---- the list ----

    private void close()
    {
        if (shown != null)
        {
            shown.setOnCancelListener(null);
            shown.dismiss();
            shown = null;
        }
    }

    /** "Media Drive › Films". */
    private String where(Uri at)
    {
        List<String> above = top.getPathSegments();
        List<String> all = at.getPathSegments();
        StringBuilder words = new StringBuilder(name);
        for (int i = above.size(); i < all.size(); i++)
        {
            words.append(" › ").append(all.get(i));
        }
        return words.toString();
    }

    private boolean atTop(Uri at)
    {
        return BrowserSelection.canonical(at).equals(BrowserSelection.canonical(top));
    }

    private void list(Uri at, List<Folder> folders, Uri from)
    {
        close();
        boolean first = atTop(at);
        List<String> labels = new ArrayList<>();
        List<String> icons = new ArrayList<>();
        labels.add("— " + where(at));
        icons.add(null);
        String use = first ? whole : "Use this folder";
        if (use != null)
        {
            labels.add(use);
            icons.add(first ? wholeIcon : "check");
        }
        if (!first)
        {
            labels.add(UP);
            icons.add("arrow-up");
        }
        int start = labels.size();
        int focus = from == null ? 1 : -1;
        if (folders == null || folders.isEmpty())
        {
            labels.add(PreviewDialog.NOTE + (folders == null ? name + " can’t be opened just now." :
                                                 "There are no folders in here."));
            icons.add(null);
        }
        else
        {
            for (Folder folder : folders)
            {
                if (from != null && BrowserSelection.canonical(folder.place).equals(BrowserSelection.canonical(from)))
                {
                    focus = labels.size();
                }
                labels.add(label(folder));
                icons.add("folder");
            }
            labels.add(PreviewDialog.NOTE + "OK ticks a folder. Right looks inside it.");
            icons.add(null);
        }
        labels.add("— ");
        icons.add(null);
        int add = labels.size();
        labels.add(foot());
        icons.add("plus");
        List<Folder> inside = folders == null ? Collections.emptyList() : folders;
        ticked.lookedInto(at, inside);
        shown = PreviewDialog.chooseMany(context, title, labels.toArray(new String[0]), icons.toArray(new String[0]),
                                         ticks(inside, start), index -> {
                                             if (index == add)
                                             {
                                                 finish();
                                             }
                                             else if (index >= start)
                                             {
                                                 press(inside, index - start, start, add);
                                             }
                                             else if (index < start && labels.get(index).equals(UP))
                                             {
                                                 open(parent(at), at);
                                             }
                                             else
                                             {
                                                 useAll(at, first);
                                             }
                                         });
        if (shown == null)
        {
            return;
        }
        shown.setOnKeyListener((dialog, key, event) -> look(inside, start, event));
        View wanted = shown.getWindow() == null ? null
                                                : shown.getWindow().getDecorView().findViewWithTag(Math.max(1, focus));
        if (wanted != null)
        {
            wanted.requestFocus();
        }
    }

    /** "TV Shows   ›", with "2 inside" while only some of what it holds is ticked. */
    private String label(Folder folder)
    {
        int within = ticked.uses(folder.place) ? 0 : ticked.inside(folder.place);
        return PreviewDialog.name(folder.name) + (within > 0 ? " · " + within + " inside" : "") + "   ›";
    }

    private Set<Integer> ticks(List<Folder> folders, int start)
    {
        Set<Integer> now = new HashSet<>();
        for (int i = 0; i < folders.size(); i++)
        {
            if (ticked.uses(folders.get(i).place))
            {
                now.add(start + i);
            }
        }
        return now;
    }

    /** "Add 2 folders"; with none left ticked, what that means. */
    private String foot()
    {
        int count = ticked.count();
        if (count == 0)
        {
            return hadSome ? "Use nothing from here" : "Add";
        }
        return "Add " + count + (count == 1 ? " folder" : " folders");
    }

    private void press(List<Folder> folders, int which, int start, int add)
    {
        ticked.press(folders.get(which).place);
        for (int i = 0; i < folders.size(); i++)
        {
            PreviewDialog.updateLabel(shown, start + i, label(folders.get(i)));
        }
        PreviewDialog.updateChecks(shown, ticks(folders, start));
        PreviewDialog.updateLabel(shown, add, foot());
    }

    /** Right looks inside the folder the remote is on. */
    private boolean look(List<Folder> folders, int start, KeyEvent event)
    {
        View focus = shown == null || shown.getWindow() == null ? null : shown.getWindow().getCurrentFocus();
        int which = focus != null && focus.getTag() instanceof Integer ? (Integer) focus.getTag() - start : -1;
        if (event.getKeyCode() != KeyEvent.KEYCODE_DPAD_RIGHT || which < 0 || which >= folders.size())
        {
            return false;
        }
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0)
        {
            open(folders.get(which).place, null);
        }
        return true;
    }

    /** The folder above, on this device or on a server. */
    public static Uri parent(Uri at)
    {
        if ("file".equalsIgnoreCase(at.getScheme()))
        {
            File above = new File(String.valueOf(at.getPath())).getParentFile();
            return above == null ? at : Uri.fromFile(above);
        }
        List<String> parts = at.getPathSegments();
        Uri.Builder above = at.buildUpon().path("/");
        for (int i = 0; i < parts.size() - 1; i++)
        {
            above.appendPath(parts.get(i));
        }
        String made = above.build().toString();
        return Uri.parse(made.endsWith("/") ? made : made + "/");
    }

    /** The whole place at its top is an answer in itself; further in, the folder is ticked and its row shown. */
    private void useAll(Uri at, boolean first)
    {
        ticked.add(at);
        if (first)
        {
            finish();
            return;
        }
        open(parent(at), at);
    }

    private void finish()
    {
        close();
        if (hadSome || ticked.count() > 0)
        {
            done.accept(ticked.all());
        }
    }
}
