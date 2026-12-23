# Page sheet: Supernova on the Shield's home screen

Drawn 22 Dec 2026 (owner asked): `home-screen-rows-v1/tv/01`–`04` (Drive "2026-12-22 Shield home screen rows v1").
**Approved for building (owner, 22 Dec 2026)** ahead of the owner's look at the mock-ups; small adjustments may
follow. Joins FD-004, NOVA 6.6.9's Continue Watching (#2042) and issue #78. Built after users and tags (it follows
who's watching). NOVA's old `ChannelManager` stays switched off (0.159.1); this is new code with Android TV's
`TvContractCompat` (preview channels and the Watch Next / Play Next programs).

## Whole flow
| Frame | Screen | Actions |
| --- | --- | --- |
| `01` | **Settings › Library**, new group **Shield Home Screen** after Home Hero: **Supernova on the home screen** (switch, on: off removes every row and Play Next entry Supernova put there) · **Continue Watching in Play Next** (switch, on) · **Rows on the home screen** (› "2 rows") · **Rows for** ‹Whoever watched last · each user› (only with more than one user) | Rows on the home screen → `02` |
| `02` | Side panel over Settings (RULES §11): one switch per Home row in Home's order (built-in and the owner's own), Continue Watching not listed (it is the Play Next switch) | A switch turned on → `03` (once per row) |
| `03` | **Android's own question**, "Add <row> to the home screen?" (Android's words and look; drawn plainly) | Yes → the row appears, switch on · No → switch stays off, notice "<row> isn't on the home screen · Android needs a yes" |
| `04` | **The Shield's home screen** (Android's launcher): Supernova's started titles in **Play Next** with progress; one **Supernova · <row>** row per switch, each led by Supernova's tile | OK on Play Next → Supernova opens and plays from where you left off · OK on a row's title → Supernova opens on its Details · Back from either → the home screen |

## Behaviour
- Rows hold up to 20 titles in Home's order for that row; updated after a scan, after playback and at most every
  30 min otherwise (Android's background job), never on the drawing thread.
- Play Next: a title is added when started (over 2 min, under 90%), updated on stop, removed when finished, when
  hidden, or when its file leaves the library; a series shows its next episode.
- Artwork (owner, 22 Dec): the 16:9 backdrop with a **dark fade baked into its lower part** (as Home's cards do),
  so white words stay readable on light artwork, and more room under the title (`04` re-rendered). Android's
  launcher draws the words itself, so the fade lives in the picture Supernova sends; title and "S1 E6 · 38 min left" / "Film" / "TV show".
- A title without a backdrop shows its poster whole, as Home's cards do. With no network the pictures that are missing
  wait for the next update.
- Users: "Rows for" follows who watched last by default; switching user refreshes rows and Play Next.
- A title opened from the home screen that no longer exists opens Home with the notice "That title isn't in your
  library any more".
- Hidden titles and kids' rules from users and tags apply to everything sent to the home screen.

## Built 22 Dec 2026 on `claude/features-0161` (0.161)
- `leanback/homescreen/`: what goes there (`HomeScreenUpdate`), Android's store (`HomeScreenStore`), the pictures,
  Android's question, the panel, and what OK opens. NOVA's `ChannelManager` is deleted, not left switched off.
- Said where the frames are silent: with the main switch off the rows below say what to turn on; Trakt list rows
  aren't offered (their titles have no Details); a row taken off on the Shield turns its own switch off.
- Choices made while building: `docs/0.161/JUDGEMENT_CALLS_0161.md`.

## Judgement calls
- Settings › Library (not System): the rows are library content.
- No setting for what OK does: Play Next plays (it is "carry on"), every other row opens Details.
- Continue Watching uses Android's Play Next row rather than a Supernova row of its own, so it sits with other apps'.
- Trending on Trakt on the home screen shows only titles in the library (like Home).
