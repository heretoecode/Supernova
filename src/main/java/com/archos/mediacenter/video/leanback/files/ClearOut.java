package com.archos.mediacenter.video.leanback.files;

import android.app.Activity;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.browser.DeleteRun;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PageInFront;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.PreviewNotice;
import com.archos.mediacenter.video.leanback.PreviewPages;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.Titles;
import com.archos.mediacenter.video.people.UserSwitch;
import com.archos.mediacenter.video.player.PlayerService;
import com.archos.mediacenter.video.requests.HeldFiles;
import com.archos.mediacenter.video.requests.Requests;
import com.archos.mediacenter.video.requests.StopLooking;
import com.archos.mediaprovider.video.VideoStore;
import com.archos.mediaprovider.video.ViewerProgress;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * #365: "Remove watched titles by themselves" (Settings › Services; Never until it is changed). A title goes so many
 * days after the last of all users finished it, and only the files of it that Radarr or Sonarr have themselves; a show
 * only once every episode here was finished by everybody. Whatever isn't known for certain stays: a day that somebody
 * watched, a file's size, a server that doesn't answer, or one that couldn't be told to stop looking first.
 */
public final class ClearOut
{
    private static final long ONCE_A_DAY_MS = TimeUnit.HOURS.toMillis(20);
    private static final AtomicBoolean UNDER_WAY = new AtomicBoolean();

    /** A title that everybody has finished. */
    static final class Finished
    {
        final String title;
        final Entry first;
        final List<Entry> files;
        /** When the last of them did, in seconds. */
        final long lastDay;

        Finished(String title, List<Entry> files, long lastDay)
        {
            this.title = title;
            this.first = files.get(0);
            this.files = files;
            this.lastDay = lastDay;
        }

        boolean film()
        {
            return first.media instanceof Movie;
        }

        long goesAt(int days)
        {
            return TimeUnit.SECONDS.toMillis(lastDay) + TimeUnit.DAYS.toMillis(days);
        }
    }

    private ClearOut()
    {
    }

    /** After how many days; 0 for never. */
    static int days(Context context)
    {
        String days = PreferenceManager.getDefaultSharedPreferences(context).getString(Requests.REMOVE_WATCHED,
                                                                                       Requests.NEVER);
        return days.matches("\\d{1,3}") ? Integer.parseInt(days) : 0;
    }

    /** From the main page as it comes to the front: looks once a day, and never while something plays. */
    public static void whenDue(Context context)
    {
        Context app = context.getApplicationContext();
        long now = System.currentTimeMillis();
        int days = days(app);
        if (days <= 0 || PlayerService.sPlayerService != null || PreviewLibraryLoader.memoryCache() == null
            || Math.abs(now - SpaceChoices.looked(app)) < ONCE_A_DAY_MS || !UNDER_WAY.compareAndSet(false, true))
        {
            return;
        }
        SpaceChoices.looked(app, now);
        new Thread(() -> {
            try
            {
                run(app, days, now);
            }
            catch (RuntimeException failure)
            {
                Diagnostics.error("clear_out_failed", failure);
            }
            finally
            {
                UNDER_WAY.set(false);
            }
        }, "clear-out").start();
    }

    /** Off the main thread. */
    static void run(Context app, int days, long now)
    {
        Set<String> staying = SpaceChoices.kept(app);
        int titles = 0;
        long bytes = 0;
        for (Finished title : finished(app, PreviewLibraryLoader.memoryCache()))
        {
            if (title.goesAt(days) > now || staying.contains(title.title) || SpaceChoices.asking(app, title.title))
            {
                continue;
            }
            long freed = remove(app, title);
            if (freed > 0)
            {
                titles++;
                bytes += freed;
                SpaceChoices.went(app, PreviewPages.displayName(title.first), freed, now);
            }
        }
        Diagnostics.event("clear_out", "days", days, "titles", titles, "bytes", bytes);
        if (titles > 0)
        {
            String words = titles + (titles == 1 ? " watched title" : " watched titles") + " removed · "
                + TransferWords.size(bytes) + " freed";
            new Handler(Looper.getMainLooper()).post(() -> {
                Activity page = PageInFront.now();
                if (page != null)
                {
                    PreviewNotice.show(page, words, false);
                }
            });
        }
    }

    /** What it freed; 0 when it stays. */
    private static long remove(Context app, Finished title)
    {
        long online = title.first.onlineId;
        HeldFiles held = title.film() ? HeldFiles.film(app, online) : HeldFiles.show(app, online);
        List<Entry> theirs = new ArrayList<>(title.files);
        theirs.removeIf(file -> !held.has(((Video) file.media).getFilenameNonCryptic(), file.bytes));
        if (theirs.isEmpty())
        {
            return 0;
        }
        // Told first: a title that goes and is fetched again would go round for ever
        String problem = title.film() ? StopLooking.film(app, online, title.first.media.getName(), title.first.year())
            : StopLooking.show(app, online, ((Episode) title.first.media).getShowName(), 0, episodes(theirs), false);
        if (problem != null)
        {
            return 0;
        }
        List<Uri> files = new ArrayList<>();
        theirs.forEach(file -> files.add(((Video) file.media).getFileUri()));
        DeleteRun.Outcome outcome = DeleteRun.run(app, files, false);
        long freed = 0;
        for (Entry file : theirs)
        {
            freed += outcome.went(((Video) file.media).getFileUri()) ? file.bytes : 0;
        }
        return freed;
    }

    private static Collection<StopLooking.Episode> episodes(List<Entry> files)
    {
        Set<StopLooking.Episode> episodes = new HashSet<>();
        for (Entry file : files)
        {
            Episode episode = (Episode) file.media;
            episodes.add(new StopLooking.Episode(episode.getSeasonNumber(), episode.getEpisodeNumber()));
        }
        return episodes;
    }

    /** When each title goes by itself, by its name here; none while that is switched off. Off the main thread. */
    static Map<String, Long> goes(Context app)
    {
        int days = days(app);
        Map<String, Long> goes = new HashMap<>();
        if (days > 0)
        {
            finished(app, PreviewLibraryLoader.memoryCache()).forEach(title -> goes.put(title.title,
                                                                                         title.goesAt(days)));
        }
        return goes;
    }

    /** The titles of the whole library, whoever is watching, that every user has finished on a day that is known. */
    static List<Finished> finished(Context app, Snapshot shown)
    {
        List<Finished> found = new ArrayList<>();
        Map<String, Long> days = shown == null ? Map.of() : watchedByAll(app);
        if (days.isEmpty())
        {
            return found;
        }
        Snapshot library = shown.whole == null ? shown : shown.whole;
        Map<String, List<Entry>> films = new LinkedHashMap<>();
        Map<String, List<Entry>> shows = new LinkedHashMap<>();
        for (Entry file : library.technical)
        {
            boolean film = file.media instanceof Movie;
            if (film || file.media instanceof Episode)
            {
                (film ? films : shows).computeIfAbsent(Titles.of(file), none -> new ArrayList<>()).add(file);
            }
        }
        films.forEach((title, files) -> add(found, title, files, last(files, days)));
        shows.forEach((title, files) -> {
            Map<StopLooking.Episode, List<Entry>> episodes = new HashMap<>();
            for (Entry file : files)
            {
                episodes.computeIfAbsent(episodes(List.of(file)).iterator().next(), none -> new ArrayList<>()).add(file);
            }
            long last = 0;
            for (List<Entry> copies : episodes.values())
            {
                long day = last(copies, days);
                last = day <= 0 || last < 0 ? -1 : Math.max(last, day);
            }
            add(found, title, files, last);
        });
        return found;
    }

    private static void add(List<Finished> found, String title, List<Entry> files, long lastDay)
    {
        if (title != null && lastDay > 0)
        {
            found.add(new Finished(title, files, lastDay));
        }
    }

    /** When everybody had finished one of these copies; 0 when they haven't, or nobody can say when. */
    private static long last(List<Entry> copies, Map<String, Long> days)
    {
        return copies.stream().mapToLong(copy -> days.getOrDefault(((Video) copy.media).getFilePath(), 0L)).max()
            .orElse(0);
    }

    private static Map<String, Long> watchedByAll(Context app)
    {
        UserSwitch.settle(app);
        List<Person> people = People.of(app).people();
        Bundle ask = new Bundle();
        ask.putLongArray(ViewerProgress.FINISHED_BY, people.stream().mapToLong(person -> person.id).toArray());
        Bundle answer = app.getContentResolver().call(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, ViewerProgress.CALL,
                                                      null, ask);
        Map<String, Long> days = new HashMap<>();
        String[] paths = answer == null ? null : answer.getStringArray(ViewerProgress.PATHS);
        long[] last = answer == null ? null : answer.getLongArray(ViewerProgress.LAST_DAYS);
        for (int i = 0; paths != null && last != null && i < paths.length; i++)
        {
            days.put(paths[i], last[i]);
        }
        return days;
    }
}
