# Page sheet: Sonarr and Radarr, Space saver, Rate it, Night mode, your own library pages, subtitle presets

**Approved for building (owner, 1 Jan 2027)** ahead of the owner's close look; small changes may follow once built.
Built in 0.163.1. Drawn in `docs/design/proposals/ideas-v1/` (frames `tv/01`–`12`, review copies with numbered notes in
`review/`; Drive "2026-12-31 Ideas not yet drawn - review"). Frames are called i01–i12 here.

**Not built (owner, 1 Jan 2027):** picture in picture (i12, no: removed in 0.157, stays out); background themes (i11, no);
in-app updates (i11, i12: left for now); content warnings (i04: wanted, parked until a reliable source is found,
FD-028); Jellyfin (the Jellyfin group in i06) and anime (the Anime group in i07): left out. Build the frames below
without those parts.

## Frames and actions
| Frame | Screen | Actions |
| --- | --- | --- |
| i06 | **Settings › Services › Sonarr and Radarr** (the Jellyfin group left out): Sonarr ›, Radarr › (address and key on the one keyboard or pasted from the phone app, **Test**, never shown in full, never in backups or reports: as the Seerr panel, `DISCOVER_REQUEST.md` 11); **When I remove a title** (Stop looking for it · Nothing · Ask); **Space Saver** (At the end · In Library Care only · Off); **Remove watched titles by themselves** (Never · 7 · 30 · 90 days; only titles every user has finished) | Sonarr / Radarr › their panel; the rest are steppers in place. Discover's "Coming to Your Library" group uses the same Sonarr connection |
| i05 | **Removing a title** (any remove of a library title): the question gains **Tell Radarr to stop looking for it** (Sonarr for shows; on, following "When I remove a title") and **Take it off my Trakt watchlist too** (off) | Remove → deleted on the server with the usual Undo notice; Radarr / Sonarr told only once Undo has run out |
| i01 | **Files › Library Care › Space Saver:** the server's space (used of total, free) as Radarr and Sonarr report it, with an amber mark for what watched titles take; **Watched, Still Taking Space**, biggest first (part-watched shows say which seasons); focused row **Remove** · **Keep** | Remove → as i05 (Undo); Keep → off the list for good |
| i02 | **When a film ends** (a card as the credits start, where Up Next sits for episodes): **How was it?** 1–10 sent to Trakt (Left / Right, OK sends, Back skips, nothing sent); **Done with it?** with its size: **Remove it** · **Keep it** · **Ask in a week** | Rating needs Trakt signed in, else that half is hidden; the Space saver half follows the Space Saver setting |
| i03 | **Player › Sound panel:** **Night mode** (switch: loud bangs quieter, whispers louder), **Clearer dialogue** (Off · Low · Medium · High), **Night mode on its own** (Off or a time, e.g. 22:00) | With passthrough to an amplifier (Atmos, DTS sent untouched) the rows say to use the amplifier's own night setting |
| i07 | **Settings › Library › Library Pages** (the Anime group left out): your pages (Documentaries today), **Add a page** (up to four of your own) | A page › its panel (as i08, with Delete page) · Add a page → i08 |
| i08 | **New Library Page** side panel: Name › (i09), Icon › (the icon picker), Folders ›, Tags ›, Genres ›, Films and shows (Both · Films · Shows), In the top bar (switch), A row on Home (switch); **Add page** · Cancel | Add page → the page appears in the top bar after the last one and/or as a Home row; Customise Home and this group can reorder or remove it |
| i09 | Naming the page: the one shared keyboard | Back keeps the text and returns to i08 |
| i10 | **Settings › Subtitles › Style** chips at the top of Look: Standard · Large · Gentle for HDR (dimmer white) · Cinema (yellow, lower) · My own; changing any row below moves the chip to My own; **Save these as a preset**; the Preview follows live | Goes on the same tab as Finer settings' F14–F19 (`FINER_SETTINGS.md`) |

**Built in 0.163.1:** i06 (#363), i05, i01 and i02's Space saver half (#365), i02's rating half (#368). "Ask in a week"
brings the same card on Home once the week is over, without the rating. What goes by itself is listed under Space Saver
("Removed by Themselves"), and while that is switched on each title there says when it goes ("goes 14 Jan").

**Also built in 0.163.1:** i03 (#369): **For Quiet Evenings** on the player's Audio tab; i07, i08 and i09 (#370):
`leanback/LibraryPagePanel`, `LibraryPageRows`, `settings/LibraryPagesRows` (`pages/LIBRARY.md`, "Your own pages"); i10
(#367): the presets, under Default Appearance on Settings › Subtitles.

## Judgement calls (Claude, 1 Jan)
- Radarr and Sonarr are told about a removal only when the Undo notice has run out, so Undo never has to un-tell them.
- "Remove watched titles by themselves" never removes anything not watched by every user, and never media outside
  folders Radarr or Sonarr manage.
- Night mode is audio processing of decoded sound (engine work). If a part can't be done in this build, it goes on the
  not-built list.
