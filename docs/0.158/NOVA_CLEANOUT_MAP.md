# NOVA clean-out map (BRIEF_0158_C item 14; first pass, 2 Dec 2026)

Committed before anything is deleted (brief: "Map first"). **First pass:** every activity in `AndroidManifest.xml`,
whether it is a Supernova page (kept) or a NOVA screen, and which source files still name it (`X.class`), i.e. what
can still open it. Not yet in this pass (next): fragments, dialogs, overlays and layouts; menu, settings, long-press
and deep-link routes checked by hand; the job each NOVA screen still does and its Supernova replacement. Nothing
the owner uses disappears without a replacement (brief).

Stays whatever happens: the playback engine, network-share code (SMB, SFTP, WebDAV, FTP, UPnP), the scanner and the
database.

| Activity | Kind | Files naming it | Named from (first six) |
| --- | --- | --- | --- |
| `BrowserActivityVideo` | NOVA | 0 | — (manifest only: no code opens it) |
| `EntryActivity` | Supernova/kept | 3 | FileManagerService, MainActivityLeanback, UiChoiceDialog |
| `MainActivityStereo` | NOVA | 0 | — (manifest only: no code opens it) |
| `QueryBrowserActivityVideo` | NOVA | 0 | — (manifest only: no code opens it) |
| `FoundationAboutActivity` | Supernova/kept | 1 | FoundationAboutEntry |
| `PlayerActivity` | Supernova/kept | 4 | FloatingPlayerService, PlayUtils, PlayerService, UpdateRecommendationsService |
| `SDKNotSupportedDialogActivity` | NOVA | 0 | — (manifest only: no code opens it) |
| `SubtitlesDownloaderActivity2` | NOVA | 2 | PlayerActivity, VideoDetailsFragment |
| `TraktDeviceAuthActivity` | Supernova/kept | 1 | TraktSigninDialogPreference |
| `CredentialsManagerPreferenceActivity` | NOVA | 1 | VideoPreferencesCommon |
| `SambaPreferenceActivity` | NOVA | 0 | — (manifest only: no code opens it) |
| `HelpOverlayActivity` | NOVA | 0 | — (manifest only: no code opens it) |
| `DiagnosticExportActivity` | Supernova/kept | 0 | — (manifest only: no code opens it) |
| `CustomLibraryActivity` | Supernova/kept | 2 | PreviewSeasonActivity, TopNavigation |
| `LibraryHealthActivity` | Supernova/kept | 0 | — (manifest only: no code opens it) |
| `MainActivityLeanback` | Supernova/kept | 15 | ClosedFully, CrashSafetyNet, CustomLibraryActivity, EntryActivity, LibraryHealthActivity, ManualScrappingSearchFragment … |
| `VideosByListActivity` | NOVA | 1 | MainFragment |
| `AllAnimesGridActivity` | NOVA | 1 | MainFragment |
| `AnimesByAlphaActivity` | NOVA | 1 | AllAnimesGridFragment |
| `AnimesByGenreActivity` | NOVA | 1 | MainFragment |
| `AnimesByRatingActivity` | NOVA | 0 | — (manifest only: no code opens it) |
| `AnimesByYearActivity` | NOVA | 1 | MainFragment |
| `AllAnimeCollectionsGridActivity` | NOVA | 1 | MainFragment |
| `AllCollectionsGridActivity` | NOVA | 1 | MainFragment |
| `CollectionActivity` | NOVA | 2 | CollectionFragment, VideoViewClickedListener |
| `PreviewSeasonActivity` | Supernova/kept | 1 | PreviewMoviePage |
| `VideoDetailsActivity` | Supernova/kept | 9 | ChannelManager, LibraryHealthActivity, LibraryHealthPanel, ListingFragment, LocalStorageView, SearchIntentContract … |
| `VideoDetailsOverlayActivity` | NOVA | 1 | PlayerActivity |
| `ExtStorageListingActivity` | NOVA | 1 | MainFragment |
| `LocalListingActivity` | NOVA | 2 | ListingActivity, MainFragment |
| `AllMoviesGridActivity` | NOVA | 1 | MainFragment |
| `MoviesByAlphaActivity` | NOVA | 2 | AllMoviesGridFragment, MainFragment |
| `MoviesByGenreActivity` | NOVA | 1 | MainFragment |
| `MoviesByRatingActivity` | NOVA | 1 | MainFragment |
| `MoviesByYearActivity` | NOVA | 1 | MainFragment |
| `NetworkRootActivity` | NOVA | 2 | MainFragment, PreviewPages |
| `NetworkShortcutDetailsActivity` | NOVA | 2 | NetworkRootFragment, PreviewPages |
| `FtpListingActivity` | NOVA | 1 | ListingActivity |
| `RescanActivity` | NOVA | 1 | NetworkRootFragment |
| `SmbListingActivity` | NOVA | 1 | ListingActivity |
| `SmbjListingActivity` | NOVA | 1 | ListingActivity |
| `SshjListingActivity` | NOVA | 1 | ListingActivity |
| `UpnpListingActivity` | NOVA | 1 | ListingActivity |
| `WebdavListingActivity` | NOVA | 1 | ListingActivity |
| `NonScrapedVideosActivity` | NOVA | 1 | MainFragment |
| `ManualShowScrappingActivity` | NOVA | 2 | ManualVideoScrappingSearchFragment, TvshowFragment |
| `ManualVideoScrappingActivity` | NOVA | 7 | LibraryHealthActivity, LibraryHealthPanel, PreviewEpisodeMenu, PreviewMoviePage, PreviewPages, PreviewSearch … |
| `VideoSearchActivity` | Supernova/kept | 19 | AllAnimeCollectionsGridFragment, AllAnimeShowsGridFragment, AllAnimesGridFragment, AllCollectionsGridFragment, AllMoviesGridFragment, AllTvshowsGridFragment … |
| `VideoSettingsActivity` | Supernova/kept | 13 | CustomLibraryActivity, LibraryHealthActivity, MainActivityLeanback, MainFragment, NetworkRootFragment, PlayerActivity … |
| `VideoSettingsLicencesActivity` | NOVA | 1 | VideoPreferencesCommon |
| `VideoSettingsMoreLeanbackActivity` | NOVA | 1 | VideoPreferencesCommon |
| `AllAnimeShowsGridActivity` | NOVA | 1 | MainFragment |
| `AllTvshowsGridActivity` | NOVA | 1 | MainFragment |
| `AnimeShowsByAlphaActivity` | NOVA | 1 | AllAnimeShowsGridFragment |
| `DocumentaryTvshowsGridActivity` | NOVA | 1 | MainFragment |
| `EpisodesByDateActivity` | NOVA | 1 | MainFragment |
| `SeasonActivity` | NOVA | 1 | TvshowFragment |
| `TvshowActivity` | NOVA | 4 | ChannelManager, TvshowFragment, VideoDetailsFragment, VideoViewClickedListener |
| `TvshowMoreDetailsActivity` | NOVA | 1 | TvshowFragment |
| `TvshowsByAlphaActivity` | NOVA | 2 | AllTvshowsGridFragment, MainFragment |
| `TvshowsByGenreActivity` | NOVA | 1 | MainFragment |
| `TvshowsByRatingActivity` | NOVA | 1 | MainFragment |
| `SubtitlesWizardActivity` | NOVA | 2 | PlayerActivity, VideoDetailsFragment |
| `PreviewRemoteDetailsActivity` | Supernova/kept | 0 | — (manifest only: no code opens it) |
| `PutioBrowserActivity` | NOVA | 1 | PutioAccountController |
| `WebViewActivity` | NOVA | 1 | WebUtils |

## Reading the first pass
- NOVA screens named by no code (count 0) can only open from the manifest (launcher, intents from other apps or
  the system). They are the first, safest batch once the manifest routes are checked.
- NOVA screens still named by Supernova code are the ones to replace first on Supernova's side (the no-old-screens
  test lists the routes), then remove.
- **`try_new_ui` is pinned** (checked 2 Dec): `FoundationUiPolicy.apply` turns it on at every start-up, the old
  "Try new UI" switch is disabled under Settings › Legacy, and a restore forces it on (`SafeBackup`).

## Batches
| Batch | Removed | Why safe | Shield check |
| --- | --- | --- | --- |
| 1 (2 Dec) | `AnimesByRatingActivity` (+ its only fragment), `SDKNotSupportedDialogActivity` (Android 4.3 warning) | No code names them; no intent filter; not exported | Nothing visible: open Home, a library page, Details and the player once |
| 2 (3 Dec) | The old-UI branches behind `try_new_ui` in 13 files (StreamingActions' two old pop-ups, the streaming button's old size, SeasonFragment's old two-press delete, the old subtitles wizard, the player's old start animation, the old show page switch, the old match-search screens and confirmations, the old network root and shortcut screens, the list rows' old look); then what that left unreachable: the old **rescan screen** (`RescanActivity`, `RescanFragment` and its four step screens) and `SubtitlesWizardFragment` | `try_new_ui` is always on (above), so these branches never ran; the rescan screen was only opened from the old branch | Settings › Library › scan settings still open (Supernova's own); on a network share, Refresh shows the scan panel; Details › More › Subtitles › download opens the subtitle chooser; streaming "On Netflix…" opens the shared pop-up; delete several episodes shows the one warning |

Kept from the "named by no code" list, with reasons: `BrowserActivityVideo` (exported MAIN entry), `QueryBrowserActivityVideo`
(system search intents), `MainActivityStereo` (launcher alias of Supernova's own entry), `SambaPreferenceActivity` and
`HelpOverlayActivity` (library classes still used by FileCore / MediaLib).

## Reachability (2 Dec, automated)
Walking class references from every manifest entry that is not a NOVA screen (plus the exported search and MAIN
entries): 812 of 902 source files are reachable, and **every NOVA activity left is reachable through some chain**
from Supernova's own code (mostly through the NOVA fragments and adapters Supernova pages still host). So the next
batches are route by route: for each NOVA screen, find the Supernova call site that opens it, replace that job on
Supernova's side, then delete. The 90 unreachable files are candidates for a later batch once checked by hand.
