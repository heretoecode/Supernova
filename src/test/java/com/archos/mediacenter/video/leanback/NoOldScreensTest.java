package com.archos.mediacenter.video.leanback;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.Assert.assertTrue;

/**
 * Definition of done 2 (owner, 17 Nov 2026): the old NOVA and three-panel screens may never open from a redesigned
 * page. Each redesigned page's code is listed here with the screens it must not name; the build fails if one does.
 * Page sheets: docs/design/pages/FILES.md, DETAILS.md ("Never opens from …").
 */
public class NoOldScreensTest
{
    /** Never opens from Files (FILES.md). */
    static final String[] NEVER_FROM_FILES = {
        "LibraryHealthActivity", "LibraryHealthPanel", "UniversalFileBrowser", "PreviewNetworkWorkspace",
        "NetworkListingFragment", "NetworkRootActivity", "NetworkShortcutDetailsFragment", "CreateShareDialog",
        "SharedThreePanel", "networkSection(", "InputMethodManager", "showSoftInput", "LocalListingFragment",
        "ListingActivity",
    };

    @Test
    public void filesPageNamesNoOldScreen() throws IOException
    {
        List<String> found = new ArrayList<>();
        try (Stream<Path> sources = Files.list(Path.of("src/main/java/com/archos/mediacenter/video/leanback/files")))
        {
            for (Path source : (Iterable<Path>) sources::iterator)
            {
                check(source.getFileName().toString(), read(source), NEVER_FROM_FILES, found);
            }
        }
        String pages = read(Path.of("src/main/java/com/archos/mediacenter/video/leanback/PreviewPages.java"));
        check("PreviewPages.filesLayout", between(pages, "private void filesLayout(", "private Uri storageRoot("),
              NEVER_FROM_FILES, found);
        assertTrue("Old screens reachable from Files: " + found, found.isEmpty());
    }

    /** Never opens from 0.161's new pages (ONBOARDING.md, TRAKT_ROW.md, the screensaver). */
    static final String[] NEVER_FROM_THE_NEW_PAGES = {
        "new PermissionChecker", "checkAndRequestPermission", "ACTION_OPEN_DOCUMENT", "InputMethodManager",
        "showSoftInput", "SharedThreePanel", "createChooser", "UniversalFileBrowser", "PreviewNetworkWorkspace",
        "CreateShareDialog", "GuidedStep", "AlertDialog",
    };

    @Test
    public void theNewPagesNameNoOldScreen() throws IOException
    {
        List<String> found = new ArrayList<>();
        Path leanback = Path.of("src/main/java/com/archos/mediacenter/video/leanback");
        for (String folder : new String[] {"onboarding", "trakt", "screensaver"})
        {
            try (Stream<Path> sources = Files.list(leanback.resolve(folder)))
            {
                for (Path source : (Iterable<Path>) sources::iterator)
                {
                    check(source.getFileName().toString(), read(source), NEVER_FROM_THE_NEW_PAGES, found);
                }
            }
        }
        for (String file : new String[] {"TraktListWindow.java", "TraktRowColumn.java", "BoostQuestion.java",
                                         "LeanbackActivity.java"})
        {
            check(file, read(leanback.resolve(file)), NEVER_FROM_THE_NEW_PAGES, found);
        }
        assertTrue("Old screens reachable from the new pages: " + found, found.isEmpty());
    }

    /**
     * Never opens from Settings (SETTINGS.md): the old tiles, Android's preference screens and pickers, the "Open
     * with" chooser, Android's keyboard, NOVA's old licence and settings screens.
     */
    static final String[] NEVER_FROM_SETTINGS = {
        "LandingTile", "VideoSettingsMoreLeanbackFragment", "VideoSettingsLicencesFragment", "InputMethodManager",
        "showSoftInput", "ACTION_OPEN_DOCUMENT_TREE", "createChooser", "showGrid()",
    };

    @Test
    public void settingsPageNamesNoOldScreen() throws IOException
    {
        List<String> found = new ArrayList<>();
        String workspace = read(Path.of(
            "src/main/java/com/archos/mediacenter/video/leanback/settings/SettingsWorkspace.java"));
        check("SettingsWorkspace.page", between(workspace, "    void open(int index", "    static boolean inline("),
              NEVER_FROM_SETTINGS, found);
        assertTrue("Old screens reachable from Settings: " + found, found.isEmpty());
    }

    /**
     * P120 (SETTINGS.md › About): About opens nothing over itself: not NOVA's old About and licence screens, nor the
     * 27 Nov page's floating lists, pop-ups and reader. Everything opens in its right column.
     */
    static final String[] NEVER_FROM_ABOUT = {
        "FoundationAboutActivity", "FoundationAboutWorkspace", "VideoSettingsLicencesFragment", "AboutLists.popup",
        "PreviewDialog.list(", "PreviewDialog.readText(", "PreviewDialog.message(", "startActivity(",
    };

    @Test
    public void p120AboutOpensNothingOverItself() throws IOException
    {
        List<String> found = new ArrayList<>();
        String about = read(Path.of(
            "src/main/java/com/archos/mediacenter/video/leanback/settings/SettingsAboutPage.java"));
        check("SettingsAboutPage", about, NEVER_FROM_ABOUT, found);
        assertTrue("Old screens reachable from About: " + found, found.isEmpty());
    }

    /** #305: work shows on the page it was asked for on; no NOVA or Android progress box opens anywhere. */
    @Test
    public void noProgressBoxOpensAnywhere() throws IOException
    {
        List<String> found = new ArrayList<>();
        try (Stream<Path> sources = Files.walk(Path.of("src/main/java")))
        {
            for (Path source : (Iterable<Path>) sources.filter(file -> file.toString().endsWith(".java"))::iterator)
            {
                check(source.getFileName().toString(), read(source),
                      new String[] {"NovaProgressDialog", "new ProgressDialog", "ProgressDialog.show"}, found);
            }
        }
        assertTrue("Progress boxes: " + found, found.isEmpty());
    }

    /** Never opens from Details (DETAILS.md), including a streaming title's own Supernova page (RULES §18). */
    static final String[] NEVER_FROM_DETAILS = {
        "PreviewRemoteDetailsActivity", "InputMethodManager", "showSoftInput", "LibraryHealthActivity",
        "UniversalFileBrowser",
    };

    @Test
    public void detailsPageNamesNoOldScreen() throws IOException
    {
        List<String> found = new ArrayList<>();
        Path page = Path.of("src/main/java/com/archos/mediacenter/video/leanback/details/PreviewMoviePage.java");
        check("PreviewMoviePage", read(page), NEVER_FROM_DETAILS, found);
        assertTrue("Old screens reachable from Details: " + found, found.isEmpty());
    }

    /**
     * R115 + R116 (owner, 12 Dec): Details' and an episode's Subtitles never open NOVA's subtitle wizard ("Choose
     * Subtitles") or its old downloader box; Find subtitles online always asks for the player's Download subtitles list.
     */
    static final String[] NEVER_FROM_DETAILS_SUBTITLES = {
        "SubtitlesWizardActivity", "PreviewOperationDialog", "subtitle_chooser",
    };

    @Test
    public void r115r116DetailsSubtitlesNameNoOldScreen() throws IOException
    {
        List<String> found = new ArrayList<>();
        String root = "src/main/java/com/archos/mediacenter/video/leanback/details/";
        for (String file : new String[] {"PreviewMoviePage", "EpisodeSubtitles", "PreviewEpisodeMenu"})
        {
            check(file, read(Path.of(root + file + ".java")), NEVER_FROM_DETAILS_SUBTITLES, found);
        }
        assertTrue("Old subtitle screens reachable from Details: " + found, found.isEmpty());
        // R213/R214 (0.159.4): Find subtitles online opens the one Download subtitles list (the old screen is gone).
        for (String file : new String[] {"EpisodeSubtitles", "VideoDetailsFragment"})
        {
            assertTrue(file + " opens the one Download subtitles list",
                       read(Path.of(root + file + ".java")).contains("OnlineSubtitlesList.open("));
        }
    }

    /**
     * Never opens from a library page (LIBRARY.md): NOVA's old browse screens, the old Edit library / Edit page panel,
     * the old long-press dialog, the Fix match side panel, Android's keyboard.
     */
    static final String[] NEVER_FROM_LIBRARY = {
        "EditPagePanel", "PreviewMatchSearch", "InputMethodManager", "showSoftInput", "VideosByListActivity",
        "CategoryBrowseFragment", "SeasonActivity", "contextMenu(", "PreviewDialog.choose(", "networkSection(",
        "LibraryPageHeader",
    };

    @Test
    public void libraryPagesNameNoOldScreen() throws IOException
    {
        List<String> found = new ArrayList<>();
        String pages = read(Path.of("src/main/java/com/archos/mediacenter/video/leanback/PreviewPages.java"));
        check("PreviewPages.library", between(pages, "// ---- 0.158 library page", "private TextView text("),
              NEVER_FROM_LIBRARY, found);
        String[] files = {"CustomLibraryActivity", "LibraryCustomisePanel", "LibraryFilters", "LibraryActions",
                          "FloatingPanel", "UndoNotice"};
        for (String file : files)
        {
            check(file, read(Path.of("src/main/java/com/archos/mediacenter/video/leanback/" + file + ".java")),
                  NEVER_FROM_LIBRARY, found);
        }
        assertTrue("Old screens reachable from a library page: " + found, found.isEmpty());
    }

    /** Never opens from Home (HOME.md): the old Edit row / Home settings dialogs, the old long-press dialog. */
    static final String[] NEVER_FROM_HOME = {
        "CustomiseHomeEditor", "contextMenu(", "PreviewDialog.choose(", "InputMethodManager", "showSoftInput",
    };

    @Test
    public void homeNamesNoOldScreen() throws IOException
    {
        List<String> found = new ArrayList<>();
        String pages = read(Path.of("src/main/java/com/archos/mediacenter/video/leanback/PreviewPages.java"));
        check("PreviewPages.RailAdapter", between(pages, "class RailAdapter", "private void contextMenu("),
              NEVER_FROM_HOME, found);
        check("HomeCustomisePanel", read(Path.of(
            "src/main/java/com/archos/mediacenter/video/leanback/HomeCustomisePanel.java")), NEVER_FROM_HOME, found);
        String rows = read(Path.of("src/main/java/com/archos/mediacenter/video/leanback/PreviewHomeRows.java"));
        check("PreviewHomeRows.editor", between(rows, "private void editor(", "MAXIMUM_PRESETS"), NEVER_FROM_HOME,
              found);
        assertTrue("Old screens reachable from Home: " + found, found.isEmpty());
    }

    /**
     * 0.158.26 (brief H, item 43): the old home's library rows (All movies, Movies by genre, TV shows by rating …)
     * are sealed, so their screens were removed. The old home's click listener may open only the file boxes that
     * PreviewPages still hands it; no source names a removed screen, and the manifest declares none.
     */
    static final String[] REMOVED_OLD_LIBRARY_SCREENS = {
        "AllMoviesGridActivity", "MoviesByAlphaActivity", "MoviesByGenreActivity", "MoviesByRatingActivity",
        "MoviesByYearActivity", "AllAnimesGridActivity", "AnimesByGenreActivity", "AnimesByYearActivity",
        "AllAnimeShowsGridActivity", "NonScrapedVideosActivity", "AllTvshowsGridActivity",
        "DocumentaryTvshowsGridActivity", "TvshowsByAlphaActivity", "TvshowsByGenreActivity",
        "TvshowsByRatingActivity", "EpisodesByDateActivity", "AllCollectionsGridActivity",
        "AllAnimeCollectionsGridActivity",
    };

    @Test
    public void oldHomeLibraryScreensAreGone() throws IOException
    {
        List<String> found = new ArrayList<>();
        String main = read(Path.of("src/main/java/com/archos/mediacenter/video/leanback/MainFragment.java"));
        assertTrue("NOVA's own home is not built behind Supernova's", !main.contains("BrowseSupportFragment"));
        check("AndroidManifest.xml", read(Path.of("AndroidManifest.xml")), REMOVED_OLD_LIBRARY_SCREENS, found);
        try (Stream<Path> sources = Files.walk(Path.of("src/main/java")))
        {
            for (Path source : (Iterable<Path>) sources::iterator)
            {
                if (source.toString().endsWith(".java"))
                {
                    check(source.getFileName().toString(), read(source), REMOVED_OLD_LIBRARY_SCREENS, found);
                }
            }
        }
        assertTrue("Old home library screens still named: " + found, found.isEmpty());
    }

    /**
     * 0.159.1 item 5: NOVA's old show page, its season screen and its "more details" screen are gone; a show opens
     * Supernova's own show Details from every route (a card, Search, an episode's "Episodes", the Shield's rows).
     */
    static final String[] REMOVED_OLD_SHOW_SCREENS = {
        "TvshowActivity", "TvshowFragment", "TvshowMoreDetailsActivity", "TvshowMoreDetailsFragment",
        "tvshow.SeasonActivity", "SeasonFragment", "TvshowDetailsDescriptionPresenter",
    };

    @Test
    public void oldShowScreensAreGoneAndEveryRouteOpensSupernovaDetails() throws IOException
    {
        List<String> found = new ArrayList<>();
        check("AndroidManifest.xml", read(Path.of("AndroidManifest.xml")), REMOVED_OLD_SHOW_SCREENS, found);
        try (Stream<Path> sources = Files.walk(Path.of("src/main/java")))
        {
            for (Path source : (Iterable<Path>) sources::iterator)
            {
                if (source.toString().endsWith(".java"))
                {
                    check(source.getFileName().toString(), read(source), REMOVED_OLD_SHOW_SCREENS, found);
                }
            }
        }
        assertTrue("Old show screens still named: " + found, found.isEmpty());
        String leanback = "src/main/java/com/archos/mediacenter/video/leanback/";
        String[] routes = {"VideoViewClickedListener.java", "details/VideoDetailsFragment.java",
                           "homescreen/HomeScreenOpen.java"};
        for (String route : routes)
        {
            assertTrue(route + " opens the show's Details",
                       read(Path.of(leanback + route)).contains("PreviewShowActivity.intent("));
        }
        assertTrue(read(Path.of("AndroidManifest.xml")).contains("leanback.details.PreviewShowActivity"));
    }

    /**
     * 0.159.1 item 6: the other old screens Supernova leaned on. The player's info opens Supernova's technical panel,
     * not NOVA's Details overlay; NOVA's network root, connection details and per-protocol listings (only reachable
     * from a Files panel that was never shown) are gone, Files browses inside its own browser; NOVA's collection page
     * (only reachable from collection rows nothing builds) is gone. WebViewActivity is kept: no page covers it yet.
     */
    static final String[] REMOVED_OTHER_OLD_SCREENS = {
        "VideoDetailsOverlayActivity", "NetworkRootActivity", "NetworkRootFragment", "NetworkShortcutDetailsActivity",
        "NetworkShortcutDetailsFragment", "NetworkListingFragment", "FtpListingActivity", "SmbListingActivity",
        "SmbjListingActivity", "SshjListingActivity", "UpnpListingActivity", "WebdavListingActivity",
        "CollectionActivity", "CollectionFragment", "AllCollectionsGridFragment",
        "AnimesByAlphaActivity", "AnimeShowsByAlphaActivity", "TvshowsByFragment",
    };

    @Test
    public void otherLeanedOnScreensAreGone() throws IOException
    {
        List<String> found = new ArrayList<>();
        check("AndroidManifest.xml", read(Path.of("AndroidManifest.xml")), REMOVED_OTHER_OLD_SCREENS, found);
        try (Stream<Path> sources = Files.walk(Path.of("src/main/java")))
        {
            for (Path source : (Iterable<Path>) sources::iterator)
            {
                if (source.toString().endsWith(".java"))
                {
                    check(source.getFileName().toString(), read(source), REMOVED_OTHER_OLD_SCREENS, found);
                }
            }
        }
        assertTrue("Old screens still named: " + found, found.isEmpty());
        String player = read(Path.of("src/main/java/com/archos/mediacenter/video/player/PlayerActivity.java"));
        String info = between(player, "private void showNativeVideoInfos()", "private void applyNotificationsMode(");
        assertTrue("The player's info is Supernova's technical panel", info.contains("PreviewTechnicalInfo.show("));
        assertTrue(read(Path.of("AndroidManifest.xml")).contains("utils.WebViewActivity"));
    }

    @Test
    public void filesHostOpensNoOldBrowserForADrive() throws IOException
    {
        String pages = read(Path.of("src/main/java/com/archos/mediacenter/video/leanback/PreviewPages.java"));
        String files = between(pages, "private void filesLayout(", "private Uri storageRoot(");
        assertTrue("A drive must browse inside Files, never through click.open(box)",
                   !files.contains("click.open(new Presenter.ViewHolder(container), box)"));
    }

    /**
     * 0.158.21 (brief F, step 1 item 7): Settings never opens in NOVA's VideoSettingsActivity or its PrefsFragment.
     * Every way in starts Supernova's SettingsActivity with SettingsPrefsFragment, which diagnostics do not count as
     * NOVA pieces. Proof: no source starts the old ones, and the new names are not "legacy".
     */
    static final String[] NEVER_STARTED = {
        "VideoSettingsActivity.class", "new VideoSettingsFragment.PrefsFragment()",
    };

    @Test
    public void nothingOpensTheOldNovaSettings() throws IOException
    {
        List<String> found = new ArrayList<>();
        try (Stream<Path> sources = Files.walk(Path.of("src/main/java")))
        {
            for (Path source : (Iterable<Path>) sources::iterator)
            {
                if (source.toString().endsWith(".java"))
                {
                    check(source.getFileName().toString(), read(source), NEVER_STARTED, found);
                }
            }
        }
        assertTrue("Old NOVA Settings still started: " + found, found.isEmpty());
        assertTrue(!com.archos.mediacenter.video.diagnostics.DiagnosticTimings.legacy(
            "com.archos.mediacenter.video.leanback.settings.SettingsActivity"));
        assertTrue(!com.archos.mediacenter.video.diagnostics.DiagnosticTimings.legacy(
            "com.archos.mediacenter.video.leanback.settings.SettingsPrefsFragment"));
        assertTrue(com.archos.mediacenter.video.diagnostics.DiagnosticTimings.legacy(
            "com.archos.mediacenter.video.leanback.settings.VideoSettingsActivity"));
    }

    static void check(String name, String code, String[] forbidden, List<String> found)
    {
        for (String screen : forbidden)
        {
            if (withoutComments(code).contains(screen))
            {
                found.add(name + " → " + screen);
            }
        }
    }

    static String between(String code, String start, String end)
    {
        int from = code.indexOf(start);
        int to = code.indexOf(end, Math.max(0, from));
        assertTrue("Marker missing: " + start + " … " + end, from >= 0 && to > from);
        return code.substring(from, to);
    }

    /** Comments may name the old screens (to say they are gone); only code counts. */
    static String withoutComments(String code)
    {
        return code.replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("//[^\\n]*", "");
    }

    static String read(Path path) throws IOException
    {
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
    }
}
