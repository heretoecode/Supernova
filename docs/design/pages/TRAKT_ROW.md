# Page sheet: Trakt list row (Home)

**Approved for building (owner, 22 Dec 2026)** ahead of the owner's look at the redrawn mock-ups; small
adjustments may follow and are made on `claude/features-0161`.

The one place to build the Trakt list row from. Designed 16 Nov (`trakt-list-row/trakt-optB-*`); redrawn and approved on
today's rules 30 Nov (`trakt-list-row/tv-v3/01`–`05`, Drive "2026-11-30 Trakt list row v3", latest of each). **Redrawn 21 Dec** on today's rules:
`trakt-list-row/tv-v4/01`–`05`, `03b` (Drive "2026-12-21 Trakt list row v4"), awaiting the owner's check; see the last
section. RULES §8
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
| `04` | A list chosen (its tick on the right; every list has a plain list icon on its left, #276). Right: name, by, count; **On your services · 21 of 48** with the split by service; Row name (the list's name, editable with the keyboard) · Icon (the icon picker) · Maximum items (stepper, 10–30, default 20); the note; **Add row** | Add row → Home, the new row in place, Customise Home closed |
| `05` | The row on Home: heading with "21 on your services", row design A cards, the service logo centred | OK → the title in its app · long-press → Edit row (the same window, with Delete this row) |

## Never
Stacked panels; Android's keyboard; turning on Trakt scrobbling or sync by signing in.

## Redrawn 21 Dec 2026 on today's rules (awaiting the owner's check)
Redrawn by the discussion session on RULES.md as of 21 Dec (pure black speckle, 66 px boxes, plain buttons at rest, panels and lists over the same spot, the one keyboard without Done or Cancel, the new two-ring mark). Nothing in the behaviour below changed. **Once the owner has checked them, these frames replace the earlier ones** and the frame names in this sheet point at them. Judgement calls are listed per sheet below.
- **What changed:** Customise Home in its current form (groups Shown On Home · Hidden, centred headings with lines);
  Home scrolled to its foot in `01` so the Customise Home button shows, with the panel clear of it; the window has
  **no title** (opened from a named row, RULES §11); the one keyboard in `03` (outlined, mic, Delete word, no Done or
  Cancel: Back closes it and keeps the text, the list filters live underneath); the sign-in in `03b` is the current
  Trakt pop-up content (code, QR code, status line, New code) shown in place in Your Lists; Maximum items is a stepper
  with ‹ › always shown; cards are design A with the service logos in full colour, no background.
- **Judgement calls:** the window keeps its two columns at 1656 px wide (list 760 px); the scroll hint at the foot of
  the list is a down arrow with the rows fading above it (fade bands); "On your services" reads "21 of 48" as a value.

## Built 22 Dec 2026 on `claude/features-0161` (0.161)
Item by item, with the test and picture that prove each: `docs/0.161/DONE_CHECKLIST.md`. Choices made while building:
`docs/0.161/JUDGEMENT_CALLS_0161.md`.

**"On your services" (#274, owner, 25 Dec 2026):** an ordinary row: icon, label and value level with each other, value at
the right. Before a list is chosen the value is "Choose a list first", quieter. The split by service comes under the
label once there is one.
