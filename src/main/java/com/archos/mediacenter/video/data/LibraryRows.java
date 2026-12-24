package com.archos.mediacenter.video.data;

import android.app.SearchManager;
import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.provider.BaseColumns;
import android.provider.MediaStore;
import com.archos.filecorelibrary.FileUtils;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.player.PlayerActivity;
import com.archos.mediacenter.video.tvshow.TvshowSortOrderEntries;
import com.archos.mediacenter.video.utils.SortUtils;
import com.archos.mediaprovider.video.LoaderUtils;
import com.archos.mediaprovider.video.PersonalVideoActions;
import com.archos.mediaprovider.video.VideoStore;
import com.archos.mediaprovider.video.VideoStore.Video.VideoColumns;
import com.archos.mediascraper.EpisodeTags;
import java.util.Arrays;

/**
 * Every read Supernova makes of the library database, in one place (0.159.4, REVIEW_0159_1 item 8). Each is plain
 * words for the database: it needs no screen, no main thread and none of NOVA's screen loaders.
 */
public final class LibraryRows
{
    public static final String COLUMN_NAME = "name";
    public static final String COLUMN_COUNT = "count";
    public static final String COLUMN_COVER_PATH = "cover";
    public static final String COLUMN_PLOT = "plot";
    public static final String COLUMN_DATE = "date";
    public static final String COLUMN_RATING = "rating";
    public static final String COLUMN_CONTENT_RATING = "content_rating";
    public static final String COLUMN_SEASON_COUNT = "season_count";
    public static final String COLUMN_EPISODE_COUNT = "episode_count";
    public static final String COLUMN_EPISODE_TOTAL_COUNT = "episode_total_count";
    public static final String COLUMN_EPISODE_WATCHED_COUNT = "episode_watched_count";
    public static final String COLUMN_LAST_ADDED = "max_date";

    public static final String TITLE_SORT = "name COLLATE LOCALIZED ASC";
    static final String EPISODE_SORT = VideoColumns.SCRAPER_E_SEASON + ", " + VideoColumns.SCRAPER_E_EPISODE;
    private static final String TITLE_THEN_EPISODE_SORT =
        "name COLLATE LOCALIZED ASC," + VideoColumns.SCRAPER_E_SEASON + " ASC ," + VideoColumns.SCRAPER_E_EPISODE
        + " ASC";

    public static final String COVER = "COALESCE(" + VideoColumns.SCRAPER_COVER + ",'') AS " + COLUMN_COVER_PATH;
    public static final String NAME =
        "COALESCE(" + VideoColumns.SCRAPER_TITLE + "," + VideoStore.MediaColumns.TITLE + ") AS " + COLUMN_NAME;
    private static final String DATE =
        "COALESCE(" + VideoColumns.SCRAPER_M_YEAR + "," + VideoColumns.SCRAPER_E_AIRED + ") as " + COLUMN_DATE;
    private static final String RATING =
        "COALESCE(" + VideoColumns.SCRAPER_RATING + ",'-1') AS " + COLUMN_RATING;
    private static final String CONTENT_RATING =
        "COALESCE(" + VideoColumns.SCRAPER_CONTENT_RATING + ",'') AS " + COLUMN_CONTENT_RATING;
    private static final String PLOT =
        "COALESCE(" + VideoColumns.SCRAPER_M_PLOT + "," + VideoColumns.SCRAPER_E_PLOT + ") as " + COLUMN_PLOT;

    /** The columns every video row is read with. */
    private static final String[] VIDEO = {
        VideoColumns._ID,
        "poster_id",
        VideoColumns.DATA,
        NAME,
        VideoColumns.BOOKMARK,
        VideoColumns.ARCHOS_BOOKMARK,
        VideoColumns.ARCHOS_LAST_TIME_PLAYED,
        COVER,
        VideoColumns.DURATION,
        VideoColumns.SIZE,
        VideoColumns.ARCHOS_TRAKT_SEEN,
        VideoColumns.ARCHOS_TRAKT_LIBRARY,
        VideoColumns.ARCHOS_VIDEO_STEREO,
        VideoColumns.ARCHOS_VIDEO_DEFINITION,
        VideoColumns.ARCHOS_HIDDEN_BY_USER,
        VideoColumns.SUBTITLE_COUNT_EXTERNAL,
        VideoColumns.SCRAPER_ONLINE_ID,
        VideoColumns.ARCHOS_MEDIA_SCRAPER_TYPE,
        VideoColumns.SCRAPER_S_ONLINE_ID,
        VideoColumns.SCRAPER_TITLE,
        VideoColumns.SCRAPER_SORT_NAME,
        VideoColumns.SCRAPER_BACKDROP_LARGE_URL,
        VideoColumns.SCRAPER_BACKDROP_LARGE_FILE,
        DATE,
        RATING,
        CONTENT_RATING,
        PLOT,
        VideoColumns.ARCHOS_MEDIA_SCRAPER_ID,
        VideoColumns.SCRAPER_MOVIE_ID,
        VideoColumns.SCRAPER_C_ID,
        VideoColumns.SCRAPER_SHOW_ID,
        VideoColumns.SCRAPER_EPISODE_ID,
        VideoColumns.SCRAPER_E_NAME,
        VideoColumns.SCRAPER_E_SEASON,
        VideoColumns.SCRAPER_E_EPISODE,
        VideoColumns.SCRAPER_E_PICTURE,
        VideoColumns.NOVA_PINNED,
    };

    /** What Details reads as well: the file's sound and picture. */
    private static final String[] FILE_FACTS = {
        VideoColumns.ARCHOS_CALCULATED_BEST_AUDIOTRACK_FORMAT,
        VideoColumns.ARCHOS_CALCULATED_VIDEO_FORMAT,
        VideoColumns.ARCHOS_GUESSED_AUDIO_FORMAT,
        VideoColumns.ARCHOS_GUESSED_VIDEO_FORMAT,
        VideoColumns.ARCHOS_VIDEO_BITRATE,
        VideoColumns.ARCHOS_FRAMES_PER_THOUSAND_SECONDS,
        MediaStore.Video.VideoColumns.HEIGHT,
        MediaStore.Video.VideoColumns.WIDTH,
    };

    /** Each title once: files of the same film or episode are one row, counted, with the latest play. */
    private static final String[] GROUPED = {
        "max(" + VideoColumns.ARCHOS_LAST_TIME_PLAYED + ") as last",
        "COUNT(*) as " + COLUMN_COUNT,
    };

    private LibraryRows()
    {
    }

    /** The columns of a video row; the caller may change its copy. */
    public static String[] videoColumns()
    {
        return VIDEO.clone();
    }

    public static String[] with(String[] columns, String... more)
    {
        String[] all = Arrays.copyOf(columns, columns.length + more.length);
        System.arraycopy(more, 0, all, columns.length, more.length);
        return all;
    }

    /** What every list leaves out: files hidden by the owner. */
    public static String visible()
    {
        StringBuilder text = new StringBuilder(PersonalVideoActions.VISIBLE);
        if (LoaderUtils.mustHideUserHiddenObjects())
            text.append(" AND ").append(LoaderUtils.HIDE_USER_HIDDEN_FILTER);
        return text.toString();
    }

    /** Every video in the library, films by title and episodes in order. */
    public static LibraryRead videos(Context context, String... more)
    {
        String sort = SortUtils.resolveSortOrder(context, SortUtils.SortScope.VIDEO_VIEW, TITLE_THEN_EPISODE_SORT);
        return new LibraryRead(with(VIDEO, more), visible(), null, sort);
    }

    /** Every show with its counts of seasons, episodes and watched episodes. */
    public static LibraryRead shows(Context context)
    {
        String selection = visible() + " AND " + VideoColumns.SCRAPER_SHOW_ID + " > '0') GROUP BY ("
            + VideoColumns.SCRAPER_SHOW_ID;
        String sort =
            SortUtils.resolveSortOrder(context, SortUtils.SortScope.SHOW, TvshowSortOrderEntries.DEFAULT_SORT);
        return new LibraryRead(showColumns(), selection, null, sort);
    }

    /** One show with its counts. */
    public static LibraryRead show(long show)
    {
        return new LibraryRead(showColumns(), visible() + ofShow(show),
                               new String[] {Long.toString(show)}, null);
    }

    /**
     * " AND this show's": found from its episodes. s_id alone made the database read every file in the library (0.160.3
     * item 5).
     */
    private static String ofShow(long show)
    {
        return " AND " + VideoColumns.SCRAPER_SHOW_ID + "=? AND " + VideoColumns._ID
            + " IN (SELECT video_id FROM episode WHERE show_episode=" + show + ")";
    }

    private static String[] showColumns()
    {
        return new String[] {
            VideoStore.MediaColumns.DATA,
            VideoColumns.SCRAPER_SHOW_ID + " AS " + BaseColumns._ID,
            VideoColumns.SCRAPER_TITLE,
            VideoColumns.SCRAPER_S_SORT_NAME,
            VideoColumns.SCRAPER_S_ONLINE_ID,
            VideoColumns.SCRAPER_S_COVER,
            VideoColumns.SCRAPER_S_POSTER_ID,
            VideoColumns.SCRAPER_E_SEASON,
            VideoColumns.SCRAPER_S_PREMIERED,
            VideoColumns.SCRAPER_S_STUDIOS,
            VideoColumns.SCRAPER_S_PLOT,
            VideoColumns.SCRAPER_E_ACTORS,
            VideoColumns.SCRAPER_S_RATING,
            VideoColumns.SCRAPER_S_CONTENT_RATING,
            "max(" + VideoColumns.DATE_ADDED + ") AS " + COLUMN_LAST_ADDED,
            "COUNT(DISTINCT " + VideoColumns.SCRAPER_E_SEASON + ") AS " + COLUMN_SEASON_COUNT,
            "COUNT(DISTINCT " + VideoColumns.SCRAPER_E_SEASON + " || ',' || " + VideoColumns.SCRAPER_E_EPISODE
                + ") AS " + COLUMN_EPISODE_COUNT,
            watchedCount(true),
            everyEpisode(VideoColumns.ARCHOS_TRAKT_SEEN),
            everyEpisode(VideoColumns.ARCHOS_TRAKT_LIBRARY),
            VideoColumns.NOVA_PINNED,
        };
    }

    /** 1 when every episode has the mark. */
    private static String everyEpisode(String mark)
    {
        return "CASE WHEN TOTAL(" + mark + ") >= COUNT(" + VideoColumns.SCRAPER_E_EPISODE
            + ") THEN 1 ELSE 0 END AS " + mark;
    }

    /** Watched episodes, each counted once however many files it has. */
    public static String watchedCount(boolean wholeShow)
    {
        String episode = VideoColumns.SCRAPER_E_EPISODE;
        if (wholeShow)
            episode = VideoColumns.SCRAPER_E_SEASON + " || ',' || " + episode;
        return "COUNT(DISTINCT CASE WHEN " + VideoColumns.BOOKMARK + "=" + PlayerActivity.LAST_POSITION_END + " THEN "
            + episode + " ELSE NULL END) AS " + COLUMN_EPISODE_WATCHED_COUNT;
    }

    /** A show's seasons with their episode and watched counts. */
    public static LibraryRead seasons(long show)
    {
        String[] columns = {
            VideoStore.MediaColumns.DATA,
            VideoColumns.SCRAPER_SHOW_ID,
            VideoColumns.SCRAPER_E_SEASON + " AS " + BaseColumns._ID,
            VideoColumns.SCRAPER_TITLE,
            COVER,
            VideoColumns.SCRAPER_E_SEASON,
            "COUNT(DISTINCT " + VideoColumns.SCRAPER_E_EPISODE + ") AS " + COLUMN_EPISODE_TOTAL_COUNT,
            watchedCount(false),
        };
        String selection = visible() + ofShow(show) + ") GROUP BY ("
            + VideoColumns.SCRAPER_E_SEASON;
        return new LibraryRead(columns, selection, new String[] {Long.toString(show)}, VideoColumns.SCRAPER_E_SEASON);
    }

    /** The files of a show's episodes, one season or all of them (-1). */
    public static LibraryRead episodes(long show, int season, String... more)
    {
        String selection = visible() + ofShow(show);
        String[] columns = with(VIDEO, more);
        if (season == -1)
            return new LibraryRead(columns, selection, new String[] {Long.toString(show)}, EPISODE_SORT);
        return new LibraryRead(columns, selection + " AND " + VideoColumns.SCRAPER_E_SEASON + "=?",
                               new String[] {Long.toString(show), Integer.toString(season)}, EPISODE_SORT);
    }

    /** The number of the show this file is an episode of, as its only column. */
    public static LibraryRead showOf(long file)
    {
        return new LibraryRead(new String[] {VideoColumns.SCRAPER_SHOW_ID}, VideoColumns._ID + "=?",
                               new String[] {Long.toString(file)}, null);
    }

    /** A show's episodes, each once however many files it has. */
    public static LibraryRead episodesOnce(long show)
    {
        LibraryRead files = episodes(show, -1);
        return new LibraryRead(once(VideoColumns.SCRAPER_E_ONLINE_ID), with(VIDEO, GROUPED), files.selection,
                               files.selectionArgs, files.sortOrder);
    }

    /** The library's films, each once, in the order chosen on Movies. */
    public static LibraryRead films(Context context, String sort, boolean watchedToo)
    {
        String selection = visible() + " AND " + VideoColumns.SCRAPER_MOVIE_ID + " IS NOT NULL";
        if (!watchedToo)
            selection += " AND " + LoaderUtils.HIDE_WATCHED_FILTER;
        return new LibraryRead(once(VideoColumns.SCRAPER_VIDEO_ONLINE_ID), with(VIDEO, GROUPED), selection, null,
                               SortUtils.resolveSortOrder(context, SortUtils.SortScope.MOVIE, sort));
    }

    private static Uri once(String onlineId)
    {
        String group = "CASE\nWHEN " + onlineId + ">0 THEN " + onlineId + "\n ELSE " + VideoColumns._ID + "\nEND";
        return VideoStore.Video.Media.EXTERNAL_CONTENT_URI.buildUpon().appendQueryParameter("group", group).build();
    }

    /** The next episode the library holds: later in the same season, or the first of the next season there is. */
    public static LibraryRead nextEpisode(EpisodeTags episode)
    {
        String selection = visible() + ofShow(episode.getShowId()) + " AND (("
            + VideoColumns.SCRAPER_E_SEASON + "=? AND " + VideoColumns.SCRAPER_E_EPISODE + ">?) OR "
            + VideoColumns.SCRAPER_E_SEASON + ">?)";
        String[] args = {
            Long.toString(episode.getShowId()),
            Integer.toString(episode.getSeason()),
            Integer.toString(episode.getEpisode()),
            Integer.toString(episode.getSeason()),
        };
        return new LibraryRead(VIDEO, selection, args, EPISODE_SORT + " LIMIT 1");
    }

    /**
     * Every file of a show's episodes, one season or all of them (-1), hidden and watched ones too: for deciding
     * whether a season or a show has anything left, never for showing.
     */
    public static LibraryRead everyFile(long show, int season)
    {
        String selection = "1" + ofShow(show);
        if (season == -1)
            return new LibraryRead(VIDEO, selection, new String[] {Long.toString(show)}, EPISODE_SORT);
        return new LibraryRead(VIDEO, selection + " AND " + VideoColumns.SCRAPER_E_SEASON + "=?",
                               new String[] {Long.toString(show), Integer.toString(season)}, EPISODE_SORT);
    }

    /** The videos directly in a folder, as the database names it. */
    public static LibraryRead inFolder(String path)
    {
        return directlyIn(path, visible());
    }

    /** The same with the hidden ones: for telling whether the library knows a file, never for showing. */
    public static LibraryRead everyFileIn(String path, String... more)
    {
        return directlyIn(path, "1", more);
    }

    private static LibraryRead directlyIn(String path, String which, String... more)
    {
        String folder = folderPath(path);
        String selection = which + " AND " + VideoColumns.DATA + " NOT LIKE ? AND " + VideoColumns.DATA
            + " LIKE ?" + UNDER;
        return new LibraryRead(with(VIDEO, more), selection,
                               new String[] {folder + "%/%", folder + "%.%", folder, folder + LAST}, null);
    }

    /** " AND under this folder" as the index of addresses reads it, for {folder, folder + LAST}. */
    public static final String UNDER = " AND " + VideoColumns.DATA + " COLLATE NOCASE >= ? AND " + VideoColumns.DATA
        + " COLLATE NOCASE < ?";
    /** Sorts after every character a file name can start with. */
    public static final String LAST = "\uDBFF\uDFFF";

    /** The folder as the database stores it: a trailing slash, except for content addresses. */
    public static String folderPath(String path)
    {
        return path.endsWith("/") || path.startsWith("content") ? path : path + "/";
    }

    /** One file by its address. */
    public static LibraryRead file(String path)
    {
        String selection = VideoColumns.DATA + " = ?";
        if (LoaderUtils.mustHideUserHiddenObjects())
            selection = LoaderUtils.HIDE_USER_HIDDEN_FILTER + " AND " + selection;
        return new LibraryRead(VIDEO, selection, new String[] {path}, null);
    }

    /** A title's files, with their sound and picture: the one with this id and every other copy of the same title. */
    public static LibraryRead copies(long id, String... more)
    {
        return copies(VideoColumns._ID, Long.toString(id), more);
    }

    /** As {@link #copies(long)}, from the address the player has. */
    public static LibraryRead copies(String path)
    {
        return copies(VideoColumns.DATA, FileUtils.getMediaDbPath(VideoDbInfo.withScheme(Uri.parse(path))));
    }

    private static LibraryRead copies(String key, String value, String... more)
    {
        boolean hide = LoaderUtils.mustHideUserHiddenObjects();
        String hidden = hide ? " AND " + LoaderUtils.HIDE_USER_HIDDEN_FILTER : "";
        String online = VideoColumns.SCRAPER_VIDEO_ONLINE_ID;
        String selection = (hide ? LoaderUtils.HIDE_USER_HIDDEN_FILTER + " AND " : "")
            + "(" + online + " = (SELECT " + online + " FROM video WHERE " + key + " = ?" + hidden + ")"
            + " AND " + online + " > 0"
            // Only copies of the same kind: a film and an episode can share a number.
            + " AND (" + sameKind(VideoColumns.SCRAPER_MOVIE_ID, key)
            + " OR " + sameKind(VideoColumns.SCRAPER_EPISODE_ID, key) + "))"
            + " OR " + key + " = ? " + hidden;
        // The same answer, looked for only among the files that share the number instead of in the whole library.
        String file = "SELECT _id FROM files WHERE " + key + "=?";
        String among = VideoColumns._ID + " IN (" + file + sameNumber("movie", "m_online_id", file)
            + sameNumber("episode", "e_online_id", file) + ")";
        return new LibraryRead(with(with(VIDEO, FILE_FACTS), more), "(" + selection + ") AND " + among,
                               new String[] {value, value, value, value, value, value, value}, null);
    }

    private static String sameNumber(String table, String number, String file)
    {
        return " UNION ALL SELECT video_id FROM " + table + " WHERE " + number + ">0 AND " + number + " IN (SELECT "
            + number + " FROM " + table + " WHERE video_id IN (" + file + "))";
    }

    /** Every file of a show by its number at TMDb, for the player's episode list. */
    public static LibraryRead episodesOnline(String show)
    {
        String selection = VideoColumns.SCRAPER_S_ONLINE_ID + "=? AND " + PersonalVideoActions.VISIBLE + " AND "
            + VideoColumns._ID + " IN (SELECT video_id FROM episode WHERE show_episode IN (SELECT _id FROM show WHERE "
            + "s_online_id=?))";
        return new LibraryRead(VIDEO, selection, new String[] {show, show}, null);
    }

    private static String sameKind(String kind, String key)
    {
        return "(" + kind + " IS NOT NULL AND (SELECT " + kind + " FROM video WHERE " + key + " = ?) IS NOT NULL)";
    }

    /** Films whose title or file name holds the words. */
    public static LibraryRead searchFilms(String words)
    {
        String like = "%" + words + "%";
        String selection = visible() + " AND " + VideoColumns.SCRAPER_MOVIE_ID + " IS NOT NULL AND ("
            + VideoColumns.SCRAPER_TITLE + " LIKE ? OR " + VideoStore.MediaColumns.TITLE + " LIKE ? )";
        return new LibraryRead(VIDEO, selection, new String[] {like, like}, "name COLLATE NOCASE");
    }

    /** Episodes whose show, name or file name holds the words. */
    public static LibraryRead searchEpisodes(Context context, String words)
    {
        String like = "%" + words + "%";
        String selection = visible() + " AND " + VideoColumns.SCRAPER_EPISODE_ID + " IS NOT NULL AND ("
            + VideoColumns.SCRAPER_TITLE + " LIKE ? OR " + VideoColumns.SCRAPER_E_NAME + " LIKE ? OR "
            + VideoStore.MediaColumns.TITLE + " LIKE ?)";
        String sort = SortUtils.resolveSortOrder(context, SortUtils.SortScope.VIDEO_VIEW, "name COLLATE LOCALIZED,"
            + VideoColumns.SCRAPER_E_SEASON + " ASC," + VideoColumns.SCRAPER_E_EPISODE + " ASC");
        return new LibraryRead(VIDEO, selection, new String[] {like, like, like}, sort);
    }

    /** Files with no match, by file name; the camera's own videos are left out. */
    public static LibraryRead searchUnmatched(String words)
    {
        String camera =
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM).getPath() + "/Camera/%";
        String selection = visible() + " AND " + VideoColumns.SCRAPER_MOVIE_ID + " IS NULL AND "
            + VideoColumns.SCRAPER_SHOW_ID + " IS NULL AND " + VideoStore.MediaColumns.TITLE + " LIKE ? AND "
            + VideoStore.MediaColumns.DATA + " NOT LIKE ?";
        return new LibraryRead(VIDEO, selection, new String[] {"%" + words + "%", camera}, TITLE_SORT);
    }

    /** Everything whose title, episode name or file name holds the words; titles that start with them first. */
    public static LibraryRead search(Context context, String words)
    {
        String like = "%" + words + "%";
        String first = words + "%";
        String selection = visible() + " AND (" + VideoColumns.SCRAPER_TITLE + " LIKE ? OR "
            + VideoStore.MediaColumns.TITLE + " LIKE ? OR " + VideoColumns.SCRAPER_E_NAME + " LIKE ? )";
        String sort = "CASE WHEN " + VideoColumns.SCRAPER_TITLE + " LIKE ? THEN 0 WHEN "
            + VideoStore.MediaColumns.TITLE + " LIKE ? THEN 0 ELSE 1 END, CASE WHEN "
            + VideoColumns.SCRAPER_M_IMDB_ID + " > 0 THEN 0 ELSE 1 END, " + TITLE_THEN_EPISODE_SORT;
        return new LibraryRead(VIDEO, selection, new String[] {like, like, like, first, first},
                               SortUtils.resolveSortOrder(context, SortUtils.SortScope.VIDEO_VIEW, sort));
    }

    /** {@link #search} with the four columns Android's own search shows: title, "S1E4 'Name'", picture and id. */
    public static LibraryRead searchForAndroid(Context context, String words)
    {
        LibraryRead found = search(context, words);
        String quoted = context.getString(R.string.quotation_format, "'||" + VideoColumns.SCRAPER_E_NAME + "||'");
        String title = "coalesce(" + VideoColumns.SCRAPER_TITLE + "," + VideoStore.MediaColumns.TITLE + ") AS "
            + SearchManager.SUGGEST_COLUMN_TEXT_1;
        String episode = "'S'||" + VideoColumns.SCRAPER_E_SEASON + "||'E'||" + VideoColumns.SCRAPER_E_EPISODE
            + "||' " + quoted + "' AS " + SearchManager.SUGGEST_COLUMN_TEXT_2;
        String picture =
            "'file://'||" + VideoColumns.SCRAPER_COVER + " AS " + SearchManager.SUGGEST_COLUMN_ICON_1;
        String id = BaseColumns._ID + " AS " + SearchManager.SUGGEST_COLUMN_INTENT_DATA_ID;
        return new LibraryRead(with(VIDEO, title, episode, picture, id), found.selection, found.selectionArgs,
                               found.sortOrder);
    }
}
