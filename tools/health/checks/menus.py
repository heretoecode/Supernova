"""Check 5: every icon is there, and every menu keeps its rules (RULES section 10).

In a menu each row has an icon of its own, no two alike; the current choice has its tick on the right and nowhere
else; the menu is as wide as its longest row and no wider; no row is cut. Long lists of values (languages, services)
have flags or no icons, and are held to the tick and the width only. On the pages: every button of the top bar and of
a tab row, and every row of Settings, has its icon.
"""
import overs
import page as pages
import places


def rows(page):
    """[(words, icon names, tick shown, view)] of a menu's rows."""
    told = []
    for view in places.menu_items(page):
        if not any("dialog.choice." in tag and tag[-1].isdigit() for tag in view.tags):
            continue
        tick = next((one for one in view.inside() if (one.told.get("tag") or "").startswith("preview-check:")), None)
        # "Mark as watched" has a tick for its icon; the tick of the current choice is another one
        icons = [name for one in view.inside() if one is not tick for name in one.icons()]
        told.append((view.says_all(), icons, tick, view))
    return told


def broken(page):
    """What is against the rules in the menu in front: [(rule, what)]. Pure, for its test."""
    listed = rows(page)
    if not listed:
        return []
    wrong = []
    long_list = any("dialog.choice.search" in view.tags for view in page.front) or len(listed) > 14
    if not long_list:
        with_icon = [icons[0] for _, icons, _, _ in listed if icons]
        for words, icons, _, view in listed:
            # A flag has no name, yet is an icon
            flag = any((one.told.get("picture") or {}).get("kind", "none") != "none" for one in view.inside())
            if with_icon and not icons and not flag:
                wrong.append(("icon", f"“{words[:40]}” has no icon"))
        # People and tags carry the icon their owner chose for them
        chosen = [icons[0] for _, icons, _, _ in listed if icons and not icons[0].startswith("pick:")]
        for name in sorted({name for name in chosen if chosen.count(name) > 1}):
            twins = [words[:30] for words, icons, _, _ in listed if icons and icons[0] == name]
            wrong.append(("alike", "the same icon stands beside " + " and ".join(f"“{one}”" for one in twins[:3])))
    for words, _, tick, view in listed:
        if tick is not None and tick.seen and tick.middle[0] < view.middle[0]:
            wrong.append(("tick", f"the tick of “{words[:40]}” is on the left"))
    for _, _, _, view in listed:
        for one in view.inside():
            if one.told.get("cut") == "side":
                wrong.append(("cut", f"“{one.text[:60]}” is cut in its menu"))
    # What a side panel opens stands over it and keeps its width
    behind = [views[0] for focused, views in page.windows if not focused and views and views[0].width < 1900]
    wrong += width(listed, any(abs(one.right - page.front[0].right) < 60 for one in behind))
    return wrong


def width(listed, over_a_panel=False):
    """Room to spare beside the longest row: a menu a third wider than it needs is wrong, unless it is the narrowest."""
    spare = []
    for _, _, _, view in listed:
        for one in view.inside():
            if one.told.get("wide") and (one.told.get("tag") or "").startswith("preview-label:"):
                spare.append(one.width - one.told["wide"])
    menu = listed[0][3].width
    if over_a_panel:
        return []
    if spare and min(spare) > 160 and menu > 420:
        return [("wide", f"the menu is {menu:.0f} px wide with {min(spare):.0f} px to spare beside its longest row")]
    return []


def without_icon(page):
    """The buttons of the bar and the tabs, and rows of Settings, that show none."""
    found = []
    for view in page.shown():
        tag = view.tag
        if not view.focusable or not view.says_all():
            continue
        named = tag.startswith(("semantic:tabs.", "settings.tab.", "settings:preference:", "settings.preference."))
        if named and not view.icons_in() and not any(one.told.get("picture") for one in view.inside()):
            found.append(view)
    return found


def judge(bench, where, page):
    listed = rows(page)
    if listed:
        bench.did(f"{where}: a menu of {len(listed)}")
    for rule, what in broken(page):
        bench.find(where, what, area="design", key=f"{rule}|{where}")


def run(bench):
    places.ready(bench)
    for place, page in places.visit(bench):
        bench.did(place.name)
        for view in without_icon(page):
            bench.find(place.name, f"“{view.says_all()[:40]}” has no icon", area="design", key="none|" + view.tag)
        judge(bench, place.name, page)
    for place in places.all_places():
        if place.name in ("Who's watching", "Player › Playback Settings"):
            continue
        for where, page, _ in overs.opened(bench, place):
            judge(bench, where, page)
            if pages.look().focus is None:
                bench.find(where, "nothing in it is under the remote", area="finding the way", key="none|" + where)
