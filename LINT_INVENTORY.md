# Android lint inventory

432 findings.

| Count | Category | Issue | Severity | What it means |
|---:|---|---|---|---|
| 118 | Internationalization:Bidirectional Text | `RtlHardcoded` | Warning | Using left/right instead of start/end attributes |
| 54 | Internationalization | `SetTextI18n` | Warning | TextView Internationalization |
| 38 | Usability | `ViewConstructor` | Warning | Missing View constructors for XML inflation |
| 30 | Internationalization | `HardcodedText` | Warning | Hardcoded text |
| 22 | Performance | `StaticFieldLeak` | Warning | Static Field Leaks |
| 20 | Correctness | `SpUsage` | Warning | Using `dp` instead of `sp` for text sizes |
| 14 | Performance | `UnusedResources` | Warning | Unused resources |
| 11 | Correctness | `ApplySharedPref` | Warning | Use `apply()` on `SharedPreferences` |
| 11 | Internationalization | `RelativeOverlap` | Warning | Overlapping items in RelativeLayout |
| 10 | Correctness | `UseCompatTextViewDrawableXml` | Warning | Compat compound drawable attributes should be used on `TextView` |
| 10 | Usability | `AlwaysShowAction` | Warning | Usage of `showAsAction=always` |
| 9 | Correctness | `InflateParams` | Warning | Layout Inflation without a Parent |
| 8 | Accessibility | `ContentDescription` | Warning | Image without `contentDescription` |
| 6 | Correctness | `PrivateResource` | Warning | Using private resources |
| 6 | Performance | `DrawAllocation` | Warning | Memory allocations within drawing code |
| 4 | Correctness | `DiscouragedApi` | Warning | Using discouraged APIs |
| 4 | Correctness | `UnusedAttribute` | Warning | Attribute unused on older versions |
| 4 | Correctness:Messages | `PluralsCandidate` | Warning | Potential Plurals |
| 3 | Correctness | `UseCompatLoadingForDrawables` | Warning | Should not call `Context.getDrawable` or `Resources.getDrawable` directly |
| 3 | Internationalization:Bidirectional Text | `RtlSymmetry` | Warning | Padding and margin symmetry |
| 3 | Performance | `NotifyDataSetChanged` | Warning | Invalidating All RecyclerView Data |
| 3 | Performance | `Overdraw` | Warning | Overdraw: Painting regions more than once |
| 3 | Performance | `UselessParent` | Warning | Unnecessary parent layout |
| 3 | Security | `TrustAllX509TrustManager` | Warning | Insecure TLS/SSL trust manager |
| 3 | Usability:Icons | `IconDensities` | Warning | Icon densities validation |
| 2 | Correctness | `FragmentTagUsage` | Warning | Use FragmentContainerView instead of the <fragment> tag |
| 2 | Correctness | `InconsistentLayout` | Warning | Inconsistent Layouts |
| 2 | Correctness | `SelectedPhotoAccess` | Warning | Behavior change when requesting photo library access |
| 2 | Performance | `ObsoleteSdkInt` | Warning | Obsolete SDK_INT Version Check |
| 2 | Usability:Icons | `IconDuplicates` | Warning | Duplicated icons under different names |
| 1 | Accessibility | `ClickableViewAccessibility` | Warning | Accessibility in Custom Views |
| 1 | Accessibility | `LabelFor` | Warning | Missing accessibility label |
| 1 | Correctness | `CutPasteId` | Warning | Likely cut & paste mistakes |
| 1 | Correctness | `PxUsage` | Warning | Using 'px' dimension |
| 1 | Correctness | `RedundantLabel` | Warning | Redundant label on activity |
| 1 | Correctness | `SdCardPath` | Warning | Hardcoded reference to `/sdcard` |
| 1 | Correctness | `UseSwitchCompatOrMaterialCode` | Warning | Replace usage of `Switch` widget |
| 1 | Correctness | `UseSwitchCompatOrMaterialXml` | Warning | Replace usage of `Switch` widget |
| 1 | Correctness | `VectorRaster` | Warning | Vector Image Generation |
| 1 | Internationalization:Bidirectional Text | `RtlEnabled` | Warning | Using RTL attributes without enabling RTL support |
| 1 | Performance | `InefficientWeight` | Warning | Inefficient layout weight |
| 1 | Performance | `MergeRootFrame` | Warning | FrameLayout can be replaced with `<merge>` tag |
| 1 | Performance | `RedundantNamespace` | Warning | Redundant namespace |
| 1 | Performance | `UnusedNamespace` | Warning | Unused namespace |
| 1 | Performance | `UsableSpace` | Warning | Using getUsableSpace() |
| 1 | Performance | `UseCompoundDrawables` | Warning | Node can be replaced by a `TextView` with compound drawables |
| 1 | Performance | `VectorPath` | Warning | Long vector paths |
| 1 | Security | `DataExtractionRules` | Warning | Missing data extraction rules |
| 1 | Security | `InsecureBaseConfiguration` | Warning | Insecure Base Configuration |
| 1 | Security | `SetJavaScriptEnabled` | Warning | Using `setJavaScriptEnabled` |
| 1 | Usability | `Autofill` | Warning | Use Autofill |
| 1 | Usability:Icons | `IconMissingDensityFolder` | Warning | Missing density folder |

## Files with the most findings

| Count | File |
|---:|---|
| 24 | `res/layout-sw500dp-notouch/player_controller_inside.xml` |
| 23 | `res/layout/player_controller_inside.xml` |
| 22 | `res/layout/player_controller_experimental.xml` |
| 18 | `src/main/java/com/archos/mediacenter/video/player/PlayerActivity.java` |
| 18 | `src/main/java/com/archos/mediacenter/video/player/PreviewPlaybackMenus.java` |
| 17 | `res/layout-land/player_controller_inside.xml` |
| 17 | `res/layout-sw600dp/player_controller_inside.xml` |
| 14 | `res/layout/subtitle_settings_dialog.xml` |
| 12 | `res/values/dimens.xml` |
| 12 | `src/main/java/com/archos/mediacenter/video/leanback/files/ConnectionFormPage.java` |
| 9 | `AndroidManifest.xml` |
| 8 | `res/layout/floating_player.xml` |
| 7 | `src/main/java/com/archos/mediacenter/video/leanback/PreviewMatchSearch.java` |
| 6 | `src/main/java/com/archos/mediacenter/video/utils/SubtitleDiscovery.java` |
| 6 | `res/layout/menu_item_switchable_layout.xml` |
| 6 | `res/layout/audio_delay_tv_picker.xml` |
| 6 | `res/layout/audio_speed_tv_picker.xml` |
| 6 | `src/main/java/com/archos/mediacenter/video/leanback/search/PreviewSearch.java` |
| 5 | `src/main/java/com/archos/mediacenter/video/leanback/PreviewFeaturedCard.java` |
| 5 | `src/main/java/com/archos/mediacenter/video/leanback/details/PreviewMoviePage.java` |
| 5 | `res/layout/audio_delay_picker.xml` |
| 5 | `res/layout/unlock_instructions.xml` |
| 4 | `res/layout/subtitle_delay_tv_picker.xml` |
| 4 | `res/values/strings.xml` |
| 4 | `src/main/java/com/archos/mediacenter/video/leanback/CinematicCard.java` |
| 4 | `build.gradle` |
| 4 | `src/main/java/com/archos/mediacenter/video/leanback/requests/PersonPage.java` |
| 4 | `src/main/java/com/archos/mediacenter/video/leanback/settings/InlineOpenSubtitles.java` |
| 4 | `src/main/java/com/archos/mediacenter/video/player/PreviewUpNext.java` |
| 4 | `res/layout/menu_track_info_summary_view.xml` |
| 3 | `src/main/java/com/archos/mediacenter/video/diagnostics/Diagnostics.java` |
| 3 | `res/layout/clock.xml` |
| 3 | `src/main/java/com/archos/mediacenter/video/leanback/PreviewDialog.java` |
| 3 | `res/layout/card_layout_experimental.xml` |
| 3 | `res/values/donottranslate.xml` |
| 3 | `res/layout/subtitle_color_picker_box.xml` |
| 3 | `src/main/java/com/archos/mediacenter/video/leanback/files/FolderBrowser.java` |
| 3 | `src/main/java/com/archos/mediacenter/video/leanback/presenter/PreviewCardPresenter.java` |
| 3 | `src/main/java/com/archos/mediacenter/video/leanback/details/PreviewArtworkPanel.java` |
| 3 | `src/main/java/com/archos/mediacenter/video/leanback/SurprisePick.java` |
