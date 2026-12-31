#!/usr/bin/env python3
"""The page sheets' own lists (the test expansion): every action with where it leads, from docs/design/pages/."""
import re
from pathlib import Path

FOLDER = Path(__file__).resolve().parents[2] / "docs" / "design" / "pages"
#: Said in a sheet, this is what must be there after the press: a screen in front, or words on it.
LEADS = [(r"Fix match page", "screen", {"FixMatchActivity"}),
         (r"^(That title's|The title's|Details for|Its) .{0,12}Details|^Details\b", "screen",
          {"VideoDetailsActivity", "PreviewShowActivity", "PreviewSeasonActivity"}),
         (r"^(Preparing playback|Plays it|Plays that)", "screen", {"PlayerActivity"}),
         (r"[Uu]ndo notice|with Understood · Undo|Undo\b.*notice", "words", r"Undo"),
         (r"^(The delete warning|Warning)", "words", r"Keep .*")]


def rows(text):
    """The rows of every action table in a sheet: (action, where it leads)."""
    found = []
    for table in re.finditer(r"\| Action \| Leads to \|\n\|[ -|]*\|\n((?:\|.*\n?)+)", text):
        for line in table.group(1).splitlines():
            cells = [cell.strip() for cell in line.strip().strip("|").split(" | ")]
            if len(cells) >= 2:
                found.append((plain(cells[0]), plain(" | ".join(cells[1:]))))
    return found


def plain(words):
    return re.sub(r"\*\*|`", "", words).strip()


def every():
    """{sheet: [(action, leads)]} of the sheets that list any."""
    listed = {file.stem: rows(file.read_text()) for file in sorted(FOLDER.glob("*.md"))}
    return {name: found for name, found in listed.items() if found}


def labels(action):
    """The words on the button or in the menu that an action is about, or an empty list when it is a key or a card."""
    words = re.sub(r"\([^)]*\)", "", action).strip()
    words = re.sub(r"^(OK on|Open on|Add on|Remove on|Exclude on|Edit on) .*", "", words)
    if re.match(r"(Left|Right|Up|Down|Back|Focus|OK|Menu|Long|Typing|A |An |The )\b", words) or not words:
        return []
    return [part.strip(" ›") for part in re.split(r" / | · | or ", words) if part.strip(" ›")]


def expected(leads):
    """How to know that a press led where the sheet says; None when only eyes can tell."""
    for pattern, kind, what in LEADS:
        if re.search(pattern, leads):
            return kind, what
    return None


if __name__ == "__main__":
    for sheet, actions in every().items():
        print(sheet, len(actions))
        for action, leads in actions:
            print("   ", labels(action) or "·", "|", action[:70], "|", expected(leads))
