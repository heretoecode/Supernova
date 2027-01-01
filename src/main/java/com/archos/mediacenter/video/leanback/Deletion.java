package com.archos.mediacenter.video.leanback;

import android.app.Activity;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import com.archos.mediacenter.video.browser.DeleteFailure;
import com.archos.mediacenter.video.browser.DeleteRun;
import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.data.LibraryRows;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.files.EmptyFolders;
import com.archos.mediacenter.video.leanback.files.PlaceName;
import com.archos.mediacenter.video.leanback.files.StaleConnections;
import com.archos.mediacenter.video.leanback.homescreen.HomeScreen;
import com.archos.mediacenter.video.requests.StopLooking;
import com.uwetrottmann.trakt5.entities.EpisodeIds;
import com.uwetrottmann.trakt5.entities.MovieIds;
import com.uwetrottmann.trakt5.entities.SyncEpisode;
import com.uwetrottmann.trakt5.entities.SyncItems;
import com.uwetrottmann.trakt5.entities.SyncMovie;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.regex.Pattern;

/**
 * Deletes a title's files, the same from every menu (LIBRARY.md › Delete warnings, DETAILS.md; RULES §7b): finds all
 * that the library has of it, asks with the {@link DeleteWarning}, has a {@link DeleteRun} do it, and says what came
 * of it on the page that has the screen by then.
 *
 * A title leaves every page the moment all of it is to go, and comes back only if a file can't be deleted (R100).
 */
public final class Deletion
{
    /** A page about one title, which has nothing left to show once that has gone. */
    public interface TitlePage
    {
        /**
         * What was asked for on this page has been done.
         *
         * @param files the numbers the library gave the files of those titles that went whole
         * @return whether nothing is left to show here, so the page closes
         */
        boolean goesWith(Set<Long> files);
    }

    /** A file as one of the library's records has it. */
    private record Copy(Uri uri, Video video)
    {
    }

    /** A film, an episode or a video without a title, with all its copies. */
    private static final class Title
    {
        final List<Copy> records = new ArrayList<>();
        /** What there is to delete: each file once (R36), none on a connection that was removed. */
        List<Copy> files = new ArrayList<>();

        Video first()
        {
            return records.get(0).video();
        }

        boolean holds(long number)
        {
            return records.stream().anyMatch(copy -> copy.video().getId() == number);
        }

        boolean goesWith(Collection<Uri> gone)
        {
            return !files.isEmpty() && files.stream().allMatch(copy -> gone.contains(copy.uri()));
        }
    }

    private static final int EVERY_SEASON = -1;
    private static final Set<Integer> WHOLE_SHOW = Set.of(EVERY_SEASON);
    /** Looking takes longer than this only while a server is slow to answer: then the page says what it waits for. */
    private static final long SILENT_MS = 500;
    private static final Pattern SEASON_EPISODE = Pattern.compile("(?i)s\\d{1,4}\\s*e\\d{1,4}");
    private static final Handler SCREEN = new Handler(Looper.getMainLooper());

    /** Asks Trakt to forget that these were watched; false when it didn't answer. Tests answer for it. */
    static BiPredicate<Context, Collection<VideoDbInfo>> trakt = Deletion::forgottenByTrakt;

    /** The one whose files are being looked for. On the screen's thread only. */
    private static Deletion looking;
    /** Those that are being done. On the screen's thread only. */
    private static final Set<Deletion> UNDER_WAY = new HashSet<>();

    private final Context app;
    private final WeakReference<Activity> page;
    /** "Delete <name>?" */
    private final String name;
    /** The film, episode or video; null for a show or a season of it. */
    private final Video video;
    /** {@link #WHOLE_SHOW}, or only these. */
    private final Set<Integer> seasons;
    private final boolean offersEarlier;
    /** Its show's number in the library; 0 for what belongs to none. */
    private long show;
    /** The title itself, or every episode of its show. */
    private final List<Title> titles = new ArrayList<>();
    /** Those of them that are asked about. */
    private final List<Title> asked = new ArrayList<>();
    /** What the library knew of the files that are to go, by their addresses. */
    private final Map<Uri, VideoDbInfo> known = new HashMap<>();
    /** False once it was answered elsewhere. */
    private boolean asks = true;
    /** Who else knows the title (#365). Found with the question. */
    private TitleServices services;

    private Deletion(Activity page, String name, Video video, long show, Set<Integer> seasons, boolean offersEarlier)
    {
        app = page.getApplicationContext();
        this.page = new WeakReference<>(page);
        this.name = name;
        this.video = video;
        this.show = show;
        this.seasons = seasons;
        this.offersEarlier = offersEarlier;
    }

    /** False for a file on a media server, which nobody can delete: its menu doesn't offer it. */
    public static boolean possible(Base title)
    {
        return !(title instanceof Video) || ((Video) title).locationSupportsDelete();
    }

    /** From a poster's menu on Home, on a library page or in Search: a film, an episode or a whole show. */
    public static void of(Activity page, Base title, String name)
    {
        if (title instanceof Tvshow)
        {
            new Deletion(page, name, null, ((Tvshow) title).getTvshowId(), WHOLE_SHOW, false).look();
        }
        else if (title instanceof Video)
        {
            new Deletion(page, name, (Video) title, 0, WHOLE_SHOW, false).look();
        }
    }

    /** On Details, where an episode's warning also offers the season's earlier ones (`details-v3/tv/28`). */
    public static void onDetails(Activity page, Video title)
    {
        new Deletion(page, ownName(title), title, 0, WHOLE_SHOW, true).look();
    }

    /** It was asked already, as the film ended: all its copies, with the Undo notice and no further question (#365). */
    public static void atOnce(Activity page, Video film, String name)
    {
        Deletion deletion = new Deletion(page, name, film, 0, WHOLE_SHOW, false);
        deletion.asks = false;
        deletion.look();
    }

    /** @param name "Season 2", "Specials" */
    public static void ofSeason(Activity page, long show, int season, String name)
    {
        ofSeasons(page, show, Set.of(season), name);
    }

    /** Several seasons of a show at once: those that were watched (#365). */
    public static void ofSeasons(Activity page, long show, Set<Integer> seasons, String name)
    {
        new Deletion(page, name, null, show, Set.copyOf(seasons), false).look();
    }

    /** Whether files asked for on this page are being deleted: what the library misses meanwhile, it learns then. */
    public static boolean underWay(Activity page)
    {
        return UNDER_WAY.stream().anyMatch(deletion -> deletion.page.get() == page);
    }

    private Activity here()
    {
        Activity here = page.get();
        return here == null || here.isFinishing() || here.isDestroyed() ? null : here;
    }

    private void look()
    {
        if (looking != null && looking.page.get() == page.get())
        {
            return;
        }
        looking = this;
        Runnable waiting = () -> tell("Looking for its files…", false);
        SCREEN.postDelayed(waiting, SILENT_MS);
        new Thread(() -> {
            DeleteWarning.Question question = null;
            String refusal = couldNotDelete(null);
            try
            {
                if (read())
                {
                    question = question();
                    refusal = question == null ? neverDeletes() : refusal;
                }
            }
            catch (RuntimeException failure)
            {
                // R19: a plain message, never the end of the app
                Diagnostics.error("delete_warning_failed", failure);
                refusal = couldNotDelete(failure);
            }
            finally
            {
                DeleteWarning.Question found = question;
                String words = refusal;
                SCREEN.post(() -> {
                    looking = looking == this ? null : looking;
                    SCREEN.removeCallbacks(waiting);
                    ask(found, words);
                });
            }
        }, "delete-warning-files").start();
    }

    private void ask(DeleteWarning.Question question, String refusal)
    {
        Activity here = here();
        if (here == null)
        {
            return;
        }
        if (question == null)
        {
            PreviewNotice.show(here, refusal, true);
            return;
        }
        try
        {
            if (asks)
            {
                DeleteWarning.show(here, question, answer -> go(question, answer));
            }
            else
            {
                go(question, new DeleteWarning.Answer(question.files(), false, false, question.folders(),
                                                      question.services().stop(), false));
            }
        }
        catch (RuntimeException failure)
        {
            Diagnostics.error("delete_warning_failed", failure);
            PreviewNotice.show(here, couldNotDelete(failure), true);
        }
    }

    /** Reads the title, or its show, from the library. False when that can't be read, or has nothing of it. */
    private boolean read()
    {
        if (video instanceof Episode)
        {
            show = showOf(video.getId());
        }
        List<PreviewLibraryLoader.Entry> files = show > 0 ? PreviewLibraryLoader.showFiles(app, show, EVERY_SEASON)
                                                          : PreviewLibraryLoader.copies(app, video.getId());
        if (files == null)
        {
            return false;
        }
        Map<String, Title> each = new LinkedHashMap<>();
        for (PreviewLibraryLoader.Entry file : files)
        {
            Video copy = (Video) file.media;
            each.computeIfAbsent(show > 0 ? place((Episode) copy) : "", none -> new Title())
                .records.add(new Copy(copy.getFileUri(), copy));
        }
        titles.addAll(each.values());
        if (video != null && titles.stream().noneMatch(title -> title.holds(video.getId())))
        {
            // Not in the library, or no longer: this file alone
            Title alone = new Title();
            alone.records.add(new Copy(video.getFileUri(), video));
            titles.clear();
            titles.add(alone);
            show = 0;
        }
        asked.addAll(titles);
        asked.removeIf(title -> video != null ? !title.holds(video.getId())
                                              : seasons != WHOLE_SHOW
                                                  && !seasons.contains(((Episode) title.first()).getSeasonNumber()));
        findFiles();
        return !asked.isEmpty();
    }

    private static String place(Episode episode)
    {
        return episode.getSeasonNumber() + ":" + episode.getEpisodeNumber();
    }

    private long showOf(long file)
    {
        try (Cursor row = LibraryRows.showOf(file).read(app))
        {
            return row != null && row.moveToFirst() ? row.getLong(0) : 0;
        }
    }

    private void findFiles()
    {
        List<Uri> connections = StaleConnections.connections(app);
        for (Title title : titles)
        {
            title.files = once(StaleConnections.reachable(connections, title.records, Copy::uri), connections);
        }
        if (asked.stream().allMatch(title -> title.files.isEmpty()))
        {
            // P4: their connection was removed. Asked all the same: it is told then, and they leave the library
            asked.forEach(title -> title.files = once(title.records, connections));
        }
    }

    private static List<Copy> once(List<Copy> copies, List<Uri> connections)
    {
        List<Uri> each = StaleConnections.oneCopyEach(addresses(copies), connections);
        List<Copy> once = new ArrayList<>(copies);
        once.removeIf(copy -> !each.remove(copy.uri()));
        return once;
    }

    private static List<Uri> addresses(List<Copy> copies)
    {
        List<Uri> addresses = new ArrayList<>();
        copies.forEach(copy -> addresses.add(copy.uri()));
        return addresses;
    }

    private static List<Uri> chosen(List<DeleteWarning.File> files)
    {
        List<Uri> addresses = new ArrayList<>();
        files.forEach(file -> addresses.add(file.uri));
        return addresses;
    }

    /** Null when none of its files can be deleted, whatever is answered. */
    private DeleteWarning.Question question()
    {
        PlaceName places = new PlaceName(app);
        List<DeleteWarning.File> files = new ArrayList<>();
        asked.forEach(title -> files.addAll(listed(title, places)));
        if (files.isEmpty())
        {
            return null;
        }
        boolean several = video == null;
        if (several)
        {
            List<Uri> ours = chosen(files);
            seasons.forEach(season -> files.addAll(StrayEpisodes.beside(app, ours, show, season)));
            // The library's own in their order, then those it doesn't know, season by season
            files.sort(Comparator.comparingInt(file -> file.season));
        }
        else
        {
            files.sort(Comparator.comparingInt(file -> CopyRows.here(file.uri) ? 0 : 1));
        }
        List<EarlierEpisodes.Step> earlier =
            offersEarlier && show > 0 ? EarlierEpisodes.steps(earlier(places)) : List.of();
        List<DeleteWarning.File> all = new ArrayList<>(files);
        earlier.forEach(step -> all.addAll(step.files()));
        EmptyFolders library = new EmptyFolders(app);
        boolean folders = all.stream().anyMatch(file -> library.mayGoWith(file.uri));
        boolean onTrakt = Trakt.isTraktV2Enabled(app, PreferenceManager.getDefaultSharedPreferences(app));
        services = TitleServices.of(asked.get(0).first(), show, video == null && seasons == WHOLE_SHOW);
        return new DeleteWarning.Question(name, several, files, earlier, onTrakt, folders,
                                          services.offered(app, onTrakt));
    }

    /** Its files that can be deleted: a media server's can't. */
    private static List<DeleteWarning.File> listed(Title title, PlaceName places)
    {
        List<DeleteWarning.File> files = new ArrayList<>();
        for (Copy copy : title.files)
        {
            Video video = copy.video();
            if (!video.locationSupportsDelete())
            {
                continue;
            }
            DeleteWarning.File file = new DeleteWarning.File(copy.uri(), video.getFilenameNonCryptic(),
                                                             PreviewVariants.facts(video),
                                                             CopyRows.place(places, copy.uri()),
                                                             video.getSize());
            file.video = video;
            if (video instanceof Episode)
            {
                Episode episode = (Episode) video;
                file.season = episode.getSeasonNumber();
                file.episode = episodeLine(file.season, episode.getEpisodeNumber(), episode.getEpisodeName(), file.name);
            }
            files.add(file);
        }
        return files;
    }

    /** The episodes of the season that come before this one and can go with it. */
    private List<EarlierEpisodes.Episode> earlier(PlaceName places)
    {
        Episode episode = (Episode) asked.get(0).first();
        List<EarlierEpisodes.Episode> earlier = new ArrayList<>();
        for (Title title : titles)
        {
            Episode other = (Episode) title.first();
            boolean before = other.getSeasonNumber() == episode.getSeasonNumber()
                && other.getEpisodeNumber() < episode.getEpisodeNumber();
            List<DeleteWarning.File> files = before ? listed(title, places) : List.of();
            if (!files.isEmpty())
            {
                boolean watched = title.records.stream().anyMatch(copy -> PreviewSeriesJourney.completed(copy.video()));
                earlier.add(new EarlierEpisodes.Episode(other.getEpisodeNumber(), watched, files));
            }
        }
        earlier.sort(Comparator.comparingInt(EarlierEpisodes.Episode::number));
        return earlier;
    }

    private String neverDeletes()
    {
        Copy one = asked.stream().flatMap(title -> title.files.stream()).findFirst().get();
        return DeleteFailure.never(new PlaceName(app), one.uri());
    }

    private void go(DeleteWarning.Question question, DeleteWarning.Answer answer)
    {
        List<Uri> files = chosen(answer.files());
        Set<String> leaving = keys(goingWith(files));
        if (!leaving.isEmpty())
        {
            Departures.leaving(leaving);
        }
        boolean others = !question.earlier().isEmpty() && answer.files().size() > question.files().size();
        String what = others ? ((Episode) asked.get(0).first()).getShowName() : name;
        Activity here = here();
        if (asks && !question.services().undo() || here == null)
        {
            tell(deletingWords(what, files.size()), false);
            start(answer, files, leaving);
            return;
        }
        // #365: nothing is deleted, and nobody is told, before the notice has gone. Should Supernova be closed before
        // that, everything is where it was
        UndoNotice.started(here, "delete", deletedWords(what, files.size()), services.notice(answer), () -> {
            if (!leaving.isEmpty())
            {
                Departures.stays(leaving);
            }
        }, () -> start(answer, files, leaving));
    }

    private void start(DeleteWarning.Answer answer, List<Uri> files, Set<String> leaving)
    {
        UNDER_WAY.add(this);
        new Thread(() -> carryOut(answer, files, leaving), "delete-files").start();
    }

    /**
     * The titles of which nothing is left once these files have gone. With the last of a show, or of a season, go the
     * episodes it had on connections that were removed.
     */
    private List<Title> goingWith(Collection<Uri> files)
    {
        Set<Uri> gone = new HashSet<>(files);
        boolean all = asked.stream().allMatch(title -> title.files.isEmpty() || title.goesWith(gone));
        List<Title> going = new ArrayList<>(titles);
        going.removeIf(title -> !title.goesWith(gone) && !(all && title.files.isEmpty() && asked.contains(title)));
        return going;
    }

    private Set<String> keys(List<Title> gone)
    {
        Set<String> keys = new HashSet<>();
        gone.forEach(title -> title.records.forEach(copy -> keys.add(Departures.key(copy.video()))));
        if (show > 0 && gone.size() == titles.size())
        {
            keys.add(Departures.show(show));
        }
        return keys;
    }

    private void carryOut(DeleteWarning.Answer answer, List<Uri> files, Set<String> leaving)
    {
        if (answer.clearHistory() || answer.removeFromTrakt())
        {
            remember(answer.files());
        }
        DeleteRun.Outcome outcome = DeleteRun.run(app, files, answer.deleteEmptyFolders());
        files.removeIf(file -> !outcome.went(file));
        List<Title> gone = goingWith(files);
        // A copy that nobody can reach any more doesn't keep the title in the library
        gone.forEach(title -> title.records.forEach(copy -> {
            if (!title.files.contains(copy))
            {
                DeleteRun.forget(app, copy.uri());
            }
        }));
        known.keySet().retainAll(files);
        if (answer.clearHistory())
        {
            ViewingHistory.clear(app, new ArrayList<>(known.values()), show > 0 && gone.size() == titles.size());
        }
        List<StopLooking.Episode> episodes = show > 0 ? episodes(files) : List.of();
        SCREEN.post(() -> done(outcome, leaving, gone));
        if (!files.isEmpty())
        {
            String untold = services.tell(app, answer, episodes, gone.size() == titles.size());
            if (untold != null)
            {
                SCREEN.post(() -> tell(untold, true));
            }
        }
        if (answer.removeFromTrakt() && !trakt.test(app, known.values()))
        {
            SCREEN.post(() -> tell("Trakt didn't answer, so some history may be left there. Try again later.", true));
        }
    }

    /** Those of the show that these files were. */
    private List<StopLooking.Episode> episodes(Collection<Uri> files)
    {
        List<StopLooking.Episode> episodes = new ArrayList<>();
        for (Title title : titles)
        {
            if (title.files.stream().anyMatch(copy -> files.contains(copy.uri())))
            {
                Episode episode = (Episode) title.first();
                episodes.add(new StopLooking.Episode(episode.getSeasonNumber(), episode.getEpisodeNumber()));
            }
        }
        return episodes;
    }

    /** Which titles these files are to the viewing history: the library can't say any more once they have gone. */
    private void remember(List<DeleteWarning.File> files)
    {
        Map<Long, Uri> numbers = new HashMap<>();
        for (DeleteWarning.File file : files)
        {
            if (file.video != null)
            {
                numbers.put(file.video.getId(), file.uri);
            }
        }
        String which = "_id IN (" + TextUtils.join(",", numbers.keySet()) + ")";
        try (Cursor rows = app.getContentResolver().query(VideoDbInfo.URI, VideoDbInfo.COLUMNS, which, null, null))
        {
            while (rows != null && rows.moveToNext())
            {
                VideoDbInfo title = VideoDbInfo.fromCursor(rows, false);
                known.put(numbers.get(title.id), title);
            }
        }
        catch (RuntimeException unavailable)
        {
            Diagnostics.error("delete_history_unread", unavailable, "reason", "library_unavailable");
        }
    }

    private static boolean forgottenByTrakt(Context app, Collection<VideoDbInfo> titles)
    {
        Map<Integer, SyncMovie> films = new LinkedHashMap<>();
        Map<Integer, SyncEpisode> episodes = new LinkedHashMap<>();
        for (VideoDbInfo title : titles)
        {
            String number = title.isShow ? title.scraperEpisodeId : title.scraperMovieId;
            if (number == null || !number.matches("[1-9]\\d{0,8}"))
            {
                continue;
            }
            int online = Integer.parseInt(number);
            if (title.isShow)
            {
                episodes.put(online, new SyncEpisode().id(EpisodeIds.tmdb(online)));
            }
            else
            {
                films.put(online, new SyncMovie().id(MovieIds.tmdb(online)));
            }
        }
        if (films.isEmpty() && episodes.isEmpty())
        {
            return true;
        }
        SyncItems items = new SyncItems().movies(new ArrayList<>(films.values()))
                              .episodes(new ArrayList<>(episodes.values()));
        return new Trakt(app).markAs(Trakt.ACTION_UNSEEN, items, false).status == Trakt.Status.SUCCESS;
    }

    private void done(DeleteRun.Outcome outcome, Set<String> leaving, List<Title> gone)
    {
        Set<String> left = keys(gone);
        Departures.left(left);
        leaving.removeAll(left);
        if (!leaving.isEmpty())
        {
            Departures.stays(leaving);
        }
        UNDER_WAY.remove(this);
        Set<Long> numbers = new HashSet<>();
        gone.forEach(title -> title.records.forEach(copy -> numbers.add(copy.video().getId())));
        Activity here = here();
        if (here instanceof TitlePage && ((TitlePage) here).goesWith(numbers))
        {
            close(here, outcome);
        }
        else
        {
            tell(outcome.words(), outcome.keptSome());
        }
    }

    /** Its title has gone. The page it was opened from tells, unless another has come to the front since. */
    private void close(Activity here, DeleteRun.Outcome outcome)
    {
        if (here != PageInFront.now())
        {
            tell(outcome.words(), outcome.keptSome());
            here.finish();
        }
        else if (here.isTaskRoot() || HomeScreen.opened(here))
        {
            PreviewNotice.show(app, outcome.words(), outcome.keptSome());
            here.finishAfterTransition();
        }
        else
        {
            UndoNotice.onThePageBehind(
                behind -> PreviewNotice.show(behind, outcome.words(), outcome.keptSome()));
            here.finish();
        }
    }

    /** On the page that has the screen; over a film, or outside Supernova, only what went wrong. */
    private void tell(String words, boolean error)
    {
        Activity front = PageInFront.now();
        if (front != null || error)
        {
            PreviewNotice.show(front != null ? front : app, words, error);
        }
    }

    /** "Deleting Match of the Day · 2 files". */
    static String deletingWords(String name, int files)
    {
        return "Deleting " + name + " · " + files + (files == 1 ? " file" : " files");
    }

    /** "Match of the Day deleted", "Match of the Day · 2 files deleted". */
    static String deletedWords(String name, int files)
    {
        return name + (files == 1 ? " deleted" : " · " + files + " files deleted");
    }

    /** R19: "Couldn't delete: …" with the failure's own words when it has any. */
    static String couldNotDelete(Throwable failure)
    {
        String why = failure == null ? null : failure.getMessage();
        return "Couldn't delete: " + (why == null || why.trim().isEmpty() ? "something went wrong" : why.trim())
            + ". Nothing was removed.";
    }

    /** What its own page calls it: "Harbour Lights", or "Episode 12" for one without a name. */
    private static String ownName(Video video)
    {
        if (video instanceof Episode)
        {
            Episode episode = (Episode) video;
            return episodeName(episode.getEpisodeNumber(), episode.getEpisodeName(), video.getFilenameNonCryptic());
        }
        return video.getName() == null ? video.getFilenameNonCryptic() : video.getName();
    }

    /**
     * R99: "S1 E1 · The Long Tide"; an episode without a TMDB name (none, or only the file's own name, e.g. "Match of
     * the Day 1964 S2026E1202") reads "S2026 E1202 · Episode 1202".
     */
    static String episodeLine(int season, int episode, String name, String fileName)
    {
        return "S" + season + " E" + episode + " · " + episodeName(episode, name, fileName);
    }

    private static String episodeName(int episode, String name, String fileName)
    {
        String own = name == null ? "" : name.trim();
        String file = fileName == null ? "" : fileName;
        String bare = file.replaceFirst("\\.[^.]*$", "");
        boolean named = !own.isEmpty() && !own.equalsIgnoreCase(file) && !own.equalsIgnoreCase(bare)
            && !SEASON_EPISODE.matcher(own).find();
        return named ? own : "Episode " + episode;
    }
}
