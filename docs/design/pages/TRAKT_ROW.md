# Page sheet: Trakt list row (Home)

The one place to build the Trakt list row from. Designed 16 Nov (`trakt-list-row/trakt-optB-*`); redrawn and approved on
today's rules 30 Nov (`trakt-list-row/tv-v3/01`–`05`, Drive "2026-11-30 Trakt list row v3", latest of each). RULES §8
(steppers), §9 (choice lists), §11 (panels), §14c–d (rows, cards), §15 (one keyboard, paste from the phone app), §16
(fade bands), §18 (streaming), §18b (signing in never starts tracking).

## What it is
A public Trakt list shown as a Home row with **only the titles you can stream on your services** (Settings › Services
› Your services); titles already in the library are left out. Each card carries its service's logo **centred** (as
More Like This); OK opens the title in that app (deep link, P36). When a title is on several services, the top one in
Your services wins. Checked every day; the row hides while nothing is available; several lists = several rows.

## Screens
| Frame | Screen | Actions |
| --- | --- | --- |
| `01` | Customise Home (as built: Shown on Home / Hidden), **Add a Trakt list** under Add a row | OK → `02` |
| `02` | **One window, "Add a Trakt list"** (Home dimmed; replaces Customise Home while open; never stacked panels). Left: search / paste row, **Your Lists**, **Trending on Trakt** (seasonal), **Popular on Trakt**, fade band when it scrolls. Right: "Choose a list on the left", then the row's settings greyed | A list → `04` · search row → `03` · Sign in to Trakt → `03b` · Back → Customise Home |
| `03` | Typing: the one keyboard **inside the window**, under the search row; a pasted link (from the phone app) is recognised as typed | Done → matches in the left list |
| `03b` | Sign in to Trakt **in place**, inside Your Lists: the two lines, then the code and QR code side by side; "Waiting for you to confirm · Back cancels"; "This only lets Supernova read your lists. Telling Trakt what you watch stays off; turn it on in Settings › Services › Trakt." | Confirmed on the phone → Your Lists fills in · Back cancels |
| `04` | A list chosen (ticked on the left). Right: name, by, count; **On your services · 21 of 48** with the split by service; Row name (the list's name, editable with the keyboard) · Icon (the icon picker) · Maximum items (stepper, 10–30, default 20); the note; **Add row** | Add row → Home, the new row in place, Customise Home closed |
| `05` | The row on Home: heading with "21 on your services", row design A cards, the service logo centred | OK → the title in its app · long-press → Edit row (the same window, with Delete this row) |

## Never
Stacked panels; Android's keyboard; turning on Trakt scrobbling or sync by signing in.
