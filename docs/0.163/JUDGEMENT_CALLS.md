# 0.163.1: judgement calls

Things decided without asking, each with its reason, so they can be changed later.

## Fixes

- **#378, the descriptions in Settings.** Their colour was already the agreed one; the letters were so small and thin that
  the screen blended them into grey. They are one size larger (22 px, as in the panels), with a hairline round them, and
  the side panels' second lines have the hairline too. This replaces "reads as about 75%" in RULES for the focused row.
- **#377.** The old name is gone from every language's texts, not only from the English ones.
- **#373.** A film in a folder named after another film and year keeps its own name when it has a year of its own.
- **#374.** "Series 4" and the French, German, Spanish, Portuguese and Italian words for a season count as a season's folder.
- **#376.** FRENCH, WEB and the like at the very end of a title in capitals still go; inside the title they stay.
- **#383.** With only "the", "a" or "an" typed, Search stays as it was before typing; results start with the next word.
- **#379.** One of the 63 stays: the see-through style is used by two screens in the manifest.
- **#380** waits for the next engine build; neither hole can be reached from the app.

## #363 Connections

- **Sonarr's row is there once,** under Sonarr and Radarr. The mock-ups show it under Coming to your library as well, from
  before Radarr joined; it is one connection, and a second row would only open the same panel.
- **Headings are in sentence case** ("Coming to your library"), as every heading in Settings is, not as drawn.
- **No address goes in a backup either,** only the switches. A connection is typed once more after a fresh install.
- **"Remove watched titles by themselves" is in no backup,** as with "Remove the network copy": what deletes files is only
  ever switched on by hand.
- **An address without http:// or https://** is tried both ways, and at the server's usual port when none is typed.
- **A redirect is never followed** (the key would go along with it), except from http to https on the same server.
- **A server that stops answering stays connected.** Test says what is wrong; its switches don't all go grey for an evening.
- **A new address or key tests itself** when the keyboard closes, so Test is only needed to look again.
- **Request as lists Seerr's users by name.** One who has only an email address goes by what stands before its @.
- **Rows that wait for a connection** say so ("Connect Seerr first") instead of hiding.

## #364 Discover and request

- **"Arrived"** is a seventh pill: Seerr has the title, this library hasn't noticed it yet.
- **The rest of a season** goes through Sonarr when Seerr says it has nothing left to ask for.
- **People's pages, and faces you can select in Cast and Crew,** are there only with Seerr connected, as the sheet says of
  everything in it. Without it a person in Search still fills the field.
- **The season picker** opens with the seasons that are out ticked, and its button sends at once; "Ask before requesting"
  is the one extra question.
- **Coming Soon** has at most two new seasons of shows you follow (Sonarr), then films and new shows, soonest first.
- **Trending This Week** is Seerr's own ("through Seerr") when you aren't signed in to Trakt.
- **Not in Your Library** shows ten titles at most and stands above the titles to stream. Missing seasons are looked up for
  the first three shows found.
- **A person's All Titles** comes twenty at a time as the remote nears the end, so the drawing's "and 24 more" isn't there.
  **Known For** is the twelve with the most votes on TMDB. Talk shows and the news are left out.
- **Trakt on a person's page** opens the code to scan, as TMDB does on Details: a TV has no browser worth the name.
- **Coming to Your Library** has fifteen cards at most and includes Radarr's calendar when Radarr is connected. Its one
  switch is in Customise Home and in Settings › Services; Customise Home lists it only with a server connected.
- **The explanatory line under Home's row** in the drawing is taken as a note to the reader, not built.
- **Your Requests** opens from a row at the top of Your Library, under the heading Requests. The drawing doesn't say where.
- **Cancel request there** asks nothing first; a notice says it is cancelled, and asking again is one press.
- **"airs weekly"** isn't shown: Seerr doesn't say it.
- **Search's own headings** are in Title Case now (In Your Library, Genres in Your Library, People in Your Library), as
  the drawings have them and RULES asks of headings.
