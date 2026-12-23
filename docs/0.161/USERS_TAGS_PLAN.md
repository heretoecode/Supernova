# Users and tags: how it is kept (planned before it was built)

The page sheet `docs/design/pages/USERS_TAGS.md` says what users and tags do. This says where everything is kept and
why, so a later change doesn't undo a reason nobody remembers.

## The store: `supernova-people.db`

One small database of its own (`PeopleStore`), read once into memory (`People`) and written through.

| Table | Holds | Why like this |
| --- | --- | --- |
| `users` | Everyone: `kind` is person, group or guest | A group is a user like any other: its own titles, progress and Trakt-free account. People and groups are one table from the start, so nothing needs changing for groups |
| `members` | Who is in a group | A person can be in several groups; two people at least is a rule in `People`, not in the table |
| `tags` | Name, icon, who made it, its row on Home and its season | The season is month × 100 + day, so "1 December to 6 January" runs over New Year by itself |
| `title_users`, `title_tags` | Whose a title is, and its tags | Several of each |
| `folder_rules`, `rule_titles` | A folder that gives its videos to one user or one tag, and the titles it has already given | Each title is given once: one taken off by hand stays off |
| `skipped` | Suggestions that were turned down | They never come back for that title and tag |
| `plays` | Who watched each play | From the first day, for "Only Alex watches this". The newest 5,000 |

**Titles are named by what they are**, never by a library row: `tmdb:movie:42`, `tmdb:tv:500` (the whole show), or a
fingerprint of the file for one without a match. A rescan, a new drive or a restore forgets nothing. A file that is
matched later takes its users and tags along (`UserViews.follow`, `People.moved`), and so does one whose match is
corrected (0.161.1: `Rematch`, which every way of changing a match goes through).

**A deleted user's number is never used again**, so nothing they left behind can become somebody else's.

## Whose progress it is: one viewer at a time

Every page, the player, Trakt and the scanner already read a file's progress from the library's `files` table and the
app's settings. Making each of them ask "whose?" would be hundreds of places, and one forgotten place would show or
overwrite somebody else's. So:

- **Those places hold one user at a time**: whoever is watching. Nothing that reads them changes.
- **Everyone else's is put away**: progress in `viewer_progress` (library schema 67), watched history in a store of
  each user's own (`supernova-viewing-history-u3.db`), and their settings (Continue Watching's choices, their Trakt
  account) in one entry each, `supernova_viewer_kept:3`.
- **A switch swaps them** (`UserSwitch`), on a worker: wait for the player's last write, one settings commit which also
  names the new user, then the library in one transaction. If the power goes in between, `settle()` finishes the
  library's half before its next read, so one user's progress is never shown or written as another's.
- The first user (Me) keeps everything that was there before users arrived; the others start fresh, with Trakt off.
- What a group finishes is written for each of its members at the same moment. Where they stopped stays theirs.
- The place kept beside a network file for other devices belongs to the device's default user alone.

## What each user sees

The library is always read and kept whole. `UserViews.of()` gives a page its view: the user's own titles plus
untagged ones; Guest sees everything. Search, Files, storage, health and backups use the whole library. With nobody's
titles set apart the view *is* the library, so one user alone pays nothing.

## Per device, per user, shared

| Per user | Per device | Shared by everyone |
| --- | --- | --- |
| Progress, watched, Continue Watching's choices, last played, Trakt account and its switches | The default user | Home's rows and their order, search history, which version of a film was chosen, all other settings |

After four hours away Supernova opens as the default user again, unless something is playing.

## Backup

One part, "Users and tags": users, groups, tags, whose each title is, skipped suggestions. Everyone's watched history
goes with it only when Viewing history is chosen, positions only with positions, folder rules only when the backup may
name folders. Never a sign-in: each Trakt account connects again. Restoring gives the backup's own history to the user
who was watching when it was made.

## Suggestions

`Suggestions` is given plain facts (`TitleFacts`) and works everything out from them, so each rule has a test. The
facts come from what is on the device already: the library, the scraper's cast and directors, and the TMDB keywords the
page details keep. Nothing is asked online for them.

## Tests

`PeopleTest` (who there is, whose a title is, tags, rules), `UserSwitchTest` (progress, history, settings, Trakt and
backup in the library's real database), `SuggestionsTest`, `UsersAndTagsScreensTest` and the tests listed in
`docs/0.161/DONE_CHECKLIST.md`.
