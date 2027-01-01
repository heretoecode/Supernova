"""Check 80: trends. Each page's speed and memory, charted build by build.

A limit only trips once a page is already too slow. This draws every page's figures from each health run still kept
(check 52 measures them) next to each other, in trends.html with the figures in a table, and tells of slow creep:
something that went up in most of the last builds and is now a quarter more than it was, long before any limit says so.
"""
import html
import json
from pathlib import Path

import kept

#: What is charted of each page, and how much more of it is worth a word at all.
KINDS = {"ms": 120, "s": 1.5, "MB": 25}
FEWEST = 4
MORE = 1.25
RISING = 0.7
WIDE, HIGH = 300, 64


def figures(summary):
    """{(page, what, unit): figure} of one health run. Pure."""
    running = next((one for one in summary.get("checks", []) if one["check"] == 52), {}).get("measured", {})
    told = {}
    starts = running.get("cold starts, ms")
    if starts:
        told["Starting", "half of the starts take", "ms"] = starts[len(starts) // 2]
    for page, one in running.get("places", {}).items():
        memory = one.get("memory") or {}
        wanted = {("the longest standstill", "ms"): one.get("longest_ms"),
                  ("until it stands still", "s"): one.get("still_after_s"),
                  ("memory", "MB"): (memory.get("java", 0) + memory.get("native", 0)) or None}
        told.update({(page, what, unit): figure for (what, unit), figure in wanted.items() if figure is not None})
    for page, grew in running.get("grew, MB", {}).items():
        told[page, "left behind after six visits", "MB"] = grew
    return told


def by_build(summaries):
    """{(page, what, unit): [(build, figure)]}, the oldest first; of two runs of one build the newer counts. Pure."""
    runs = {}
    for summary in summaries:
        told = figures(summary)
        if told:
            # Put at the end again, so that the order is that of the newest runs
            runs.pop(summary.get("build"), None)
            runs[summary.get("build")] = told
    lines = {}
    for build, told in runs.items():
        for what, figure in told.items():
            lines.setdefault(what, []).append((build, figure))
    return lines


def creeping(line, unit):
    """Whether a figure has crept up over the builds. Pure."""
    values = [figure for _, figure in line][-8:]
    if len(values) < FEWEST:
        return False
    pairs = [(a, b) for at, a in enumerate(values) for b in values[at + 1:]]
    rising = sum(b > a for a, b in pairs) / len(pairs)
    first, last = sum(values[:2]) / 2, sum(values[-2:]) / 2
    return rising >= RISING and last > first * MORE and last - first > KINDS[unit]


def drawn(line, unit):
    """One small chart: a line, its last point marked, the figures of each build on its points."""
    values = [figure for _, figure in line]
    top = max(*values, KINDS[unit], 1e-9)
    step = (WIDE - 16) / max(1, len(values) - 1)
    points = [(8 + at * step, HIGH - 6 - (HIGH - 14) * max(0, figure) / top) for at, figure in enumerate(values)]
    path = " ".join(f"{x:.1f},{y:.1f}" for x, y in points)
    spots = "".join(f'<circle class="spot" cx="{x:.1f}" cy="{y:.1f}" r="10">'
                    f"<title>{html.escape(build)}: {figure} {unit}"
                    f"</title></circle>" for (x, y), (build, figure) in zip(points, line))
    x, y = points[-1]
    return (f'<svg viewBox="0 0 {WIDE} {HIGH}" role="img"><line class="base" x1="8" x2="{WIDE - 8}" y1="{HIGH - 6}" '
            f'y2="{HIGH - 6}"/><polyline points="{path}"/>'
            f'<circle class="last" cx="{x:.1f}" cy="{y:.1f}" r="4"/>{spots}</svg>')


STYLE = """
:root{--page:#f9f9f9;--surface:#fff;--ink:#191919;--quiet:#666;--line:#257de0;--base:#ddd}
@media (prefers-color-scheme:dark){:root{--page:#0b0b0b;--surface:#191919;--ink:#efefef;--quiet:#9c9c9c;
--line:#338ced;
--base:#383838}}
body{background:var(--page);color:var(--ink);font:15px/1.45 system-ui,sans-serif;margin:24px auto;max-width:1040px;
padding:0 16px}
h2{margin:36px 0 10px;font-size:18px}.charts{display:flex;flex-wrap:wrap;gap:12px}
figure{background:var(--surface);margin:0;padding:12px;border-radius:8px;width:300px;max-width:100%;
box-sizing:content-box}
figcaption{color:var(--quiet);font-size:13px}figcaption b{color:var(--ink);font-size:17px;display:block}
svg{width:100%;height:auto;display:block;margin-top:6px}polyline{fill:none;stroke:var(--line);stroke-width:2;
stroke-linejoin:round}.base{stroke:var(--base)}.last{fill:var(--line);stroke:var(--surface);stroke-width:2}
.spot{fill:transparent}.spot:hover{fill:var(--line);fill-opacity:.35}
.wide{overflow-x:auto}table{border-collapse:collapse;font-size:13px;font-variant-numeric:tabular-nums}
td,th{padding:4px 10px;text-align:right;white-space:nowrap}td:first-child,th:first-child{text-align:left}
"""


def page(lines):
    """trends.html. Pure."""
    builds = list(dict.fromkeys(build for line in lines.values() for build, _ in line))
    pages = {}
    for (name, what, unit), line in lines.items():
        pages.setdefault(name, []).append((what, unit, line))
    told = ['<!DOCTYPE html><html lang="en-GB"><meta charset="utf-8">',
            '<meta name="viewport" content="width=device-width">',
            f"<title>Trends</title><style>{STYLE}</style><h1>Each page, build by build</h1>",
            f"<p>From {html.escape(builds[0])} to {html.escape(builds[-1])}, on the emulator. "
            "Every chart starts at nought.</p>"]
    for name, charts in pages.items():
        told.append(f'<h2>{html.escape(name)}</h2><div class="charts">')
        for what, unit, line in charts:
            creep = " · creeping up" if creeping(line, unit) else ""
            told.append(f"<figure><figcaption><b>{line[-1][1]} {unit}</b>{html.escape(what)}{creep}</figcaption>"
                        f"{drawn(line, unit)}</figure>")
        told.append("</div>")
    told.append('<h2>The figures</h2><div class="wide"><table><tr><th>Page</th>'
                + "".join(f"<th>{html.escape(build)}</th>" for build in builds) + "</tr>")
    for (name, what, unit), line in lines.items():
        had = dict(line)
        told.append(f"<tr><td>{html.escape(name)}: {html.escape(what)}, {unit}</td>"
                    + "".join(f"<td>{had.get(build, '–')}</td>" for build in builds) + "</tr>")
    return "\n".join([*told, "</table></div></html>"]) + "\n"


def now():
    """This run's own summary, which gather.py has just written."""
    file = Path("summary/summary.json")
    return [json.loads(file.read_text())] if file.exists() else []


def run(report):
    summaries = [summary for _, summary in kept.summaries(kept.aside(report.folder) / "kept")] + now()
    lines = by_build(summaries)
    if not lines:
        report.skip("Trends", "no health run kept has the figures of check 52 yet")
        return
    (report.folder / "trends.html").write_text(page(lines))
    for (name, what, unit), line in lines.items():
        report.did(f"{name}: {what}, {len(line)} builds")
        if creeping(line, unit):
            report.find(name, f"{what} has crept up from {line[0][1]} to {line[-1][1]} {unit} over {len(line)} builds",
                        area="diagnostics", key=f"trend|{name}|{what}", evidence=dict(line))
    report.measured["builds"] = max(len(line) for line in lines.values())


def rehearsal(folder):
    from unittest import mock
    runs = [("", {"build": f"0.{number}", "checks": [{"check": 52, "measured": {
        "cold starts, ms": [900, 950 + number, 1000], "places": {
            "Home": {"longest_ms": 300 + 100 * number, "still_after_s": 2.0,
                     "memory": {"java": 60, "native": 90 + number}},
            "Film Details": {"longest_ms": 410 - 9 * (number % 3), "still_after_s": 1.4,
                             "memory": {"java": 70, "native": 99}}}}}]})
            for number in range(7)]
    return [mock.patch.object(kept, "summaries", lambda *_: runs)]
