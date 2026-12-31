"""Check 7: every pop-up opens, closes with one Back, and gives the remote back where it came from."""
import overs
import page as pages
import places
import remote
from remote import press


def closes(bench, where, before, opener):
    """One Back closes what is on top, and nothing else."""
    count = overs.windows()
    press("back", pause=1.2)
    page = bench.look()
    bench.did(where)
    if remote.front() != before:
        bench.find(where, f"Back left the page too; {remote.front()[1] or 'nothing'} is in front",
                   area="finding the way", key="left|" + where)
        return
    if len(page.windows) >= count:
        bench.find(where, "Back did not close it", area="finding the way", key="open|" + where)
        return
    if len(page.windows) < count - 1:
        bench.find(where, "one Back closed the panel under it as well", area="finding the way", key="both|" + where)
    if opener is None:
        return
    tag, words = opener
    at = page.focus
    if at is None:
        bench.find(where, "after Back nothing is under the remote", area="finding the way", key="lost|" + where)
    elif at.tag != tag or at.says_all()[:20] != words[:20]:
        bench.find(where, f"after Back the remote is on {at.name()}, not on {words[:40] or tag}",
                   area="finding the way", key="elsewhere|" + where)


def run(bench):
    places.ready(bench)
    for place in places.all_places():
        for where, page, opener in overs.opened(bench, place):
            if page.focus is None:
                bench.find(where, "it opened with nothing under the remote", area="finding the way",
                           key="nothing|" + where)
            closes(bench, where, remote.front(), opener)
            if opener is not None and pages.look().focus is not None:
                # Opened again for what comes on top of it, and as the walk left it
                press("ok", pause=1.2)
