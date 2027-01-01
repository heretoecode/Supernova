"""Check 17: subtitles.

A dark film with one white line of subtitles in it, over and over: as SRT, ASS, Blu-ray and DVD pictures, inside the
film and in a file beside it, in old and odd encodings, broken, forced, very long, and with ASS's own marks for the
top of the picture. Each is chosen, and the screen looked at: the words are there, in the right part of the picture,
on no more lines than they need, and gone when their time is over.
"""
import time

import cinema
import media

SHOWN = (6, 40)
SECONDS = 60
PLAIN = "The ferry leaves at midnight"
LONG = "If you ever find yourself on the last ferry of the night, do not ask the captain where it goes"
VERY_LONG = "Nobody on the island remembers who built the lighthouse or why its lamp was never lit " * 5
TWO = "Where does it go?\nNobody knows."

#: (name, words, how the file is written, least and most lines, the part of the picture: "foot", "top" or "")
BESIDE = [
    ("plain SRT", PLAIN, "utf-8", 1, 1, "foot"), ("SRT with a byte mark", PLAIN, "utf-8-sig", 1, 1, "foot"),
    ("two lines", TWO, "utf-8", 2, 2, "foot"), ("a long line", LONG, "utf-8", 1, 2, "foot"),
    ("a very long line", VERY_LONG, "utf-8", 2, 14, ""),
    ("Latin-1", "Un café à la crème, s’il te plaît", "cp1252", 1, 1, "foot"),
    ("UTF-16", PLAIN, "utf-16", 1, 1, "foot"), ("Cyrillic of old", "Паром уходит в полночь", "cp1251", 1, 1, "foot"),
    ("Arabic", "العبّارة تغادر عند منتصف الليل", "utf-8", 1, 1, "foot"),
    ("Japanese", "真夜中に船が出る", "utf-8", 1, 1, "foot"),
    ("Greek of old", "Το πλοίο φεύγει τα μεσάνυχτα", "cp1253", 1, 1, "foot"),
    ("marks for italics", "<i>The ferry</i> leaves at <b>midnight</b>", "utf-8", 1, 1, "foot"),
    ("Windows line ends", PLAIN, "crlf", 1, 1, "foot")]
#: Files that no player could make sense of: the film must play on, whatever is shown.
BROKEN = {
    "empty": b"", "only noise": bytes(range(256)) * 40, "cut short": b"1\n00:00:06,000 --> 00:0",
    "times back to front": b"1\n00:00:40,000 --> 00:00:06,000\nBackwards\n\n",
    "no numbers": b"00:00:06,000 --> 00:00:40,000\nThe ferry leaves at midnight\n\n",
    "a hundred thousand lines": b"".join(b"%d\n00:00:06,000 --> 00:00:40,000\nLine\n\n" % n for n in range(100_000))}


def judged(lines, least, most, part):
    """What is wrong with the lines seen, or "". Pure."""
    if not lines:
        return "nothing is shown"
    if not least <= len(lines) <= most:
        return f"{len(lines)} lines are shown; {least if least == most else f'{least} to {most}'} belong there"
    if part == "foot" and lines[0][0] < 600:
        return f"it stands {lines[0][0]} px from the top, not at the foot"
    if part == "top" and lines[-1][1] > 480:
        return f"it stands {lines[-1][1]} px from the top, not at the top"
    middle = (min(line[2] for line in lines) + max(line[3] for line in lines)) / 2
    if abs(middle - 960) > 60:
        return f"its middle is {abs(middle - 960):.0f} px from the picture's"
    if min(line[2] for line in lines) < 10 or max(line[3] for line in lines) > 1910:
        return "it runs off the edge of the screen"
    return ""


def lines_at(second, earlier=0):
    """The lines on the screen at about this second, with the controls gone; the film may start a while before it."""
    cinema.choose("place", (second - earlier) * 1000)
    until = time.time() + cinema.CONTROLS - 2 + earlier * 3
    time.sleep(cinema.CONTROLS - 2)
    while time.time() < until and cinema.told().get("at", 0) < second * 1000:
        time.sleep(0.5)
    picture = cinema.seen()
    return cinema.lines_of_words(picture) if picture else []


def shown(bench, where, least, most, part):
    bench.did(where)
    # From before the words begin: a player that is sent into the middle of them may leave those out
    wrong = judged(lines_at(12, 10), least, most, part)
    if not wrong and not lines_at(20):
        bench.measured.setdefault("not shown when the film is sent into the middle of the words", []).append(where)
    if wrong:
        now = cinema.told()
        # Chosen once more: a track that shows then was lost in the change from the one before
        number = (now.get("chosen") or {}).get("mSubtitleTrack", -1)
        cinema.choose("subtitle", -1)
        cinema.choose("subtitle", number)
        again = "nothing either" if judged(lines_at(12, 10), least, most, part) else "it shows"
        bench.find(where, wrong, area="player", key="subtitles|" + where,
                   evidence={"chosen": now.get("chosen"), "the film's": now.get("subtitles"), "at": now.get("at"),
                             "chosen once more": again,
                             "log": cinema.player_log(90)})
    left = lines_at(46)
    if left:
        bench.find(where, "its words are still there after their time", area="player", key="stays|" + where)
    bench.alive(where)


def number_of(tracks, wanted):
    """The number of the track that fits, for the player."""
    return next((at for at, track in enumerate(tracks) if wanted(track)), None)


def wait_for_tracks(most=1, limit=15):
    until = time.time() + limit
    while time.time() < until and len(cinema.told().get("subtitles", [])) < most:
        time.sleep(1)
    return cinema.told().get("subtitles", [])


def written(words, how):
    text = media.srt([(*SHOWN, words)])
    return text.replace("\n", "\r\n").encode() if how == "crlf" else text.encode(how)


def beside(bench, folder):
    """A file beside the film, one after the other under the same name."""
    film = media.quiet_film(folder, "Beside.mkv", SECONDS)
    media.push(film)
    for name, words, how, least, most, part in BESIDE:
        file = folder / "Beside.srt"
        file.write_bytes(written(words, how))
        media.push(file)
        where = f"Subtitles beside the film: {name}"
        if not opened(bench, film.name, where):
            continue
        shown(bench, where, least, most, part)
        cinema.close(bench)
    for name, body in BROKEN.items():
        file = folder / "Beside.srt"
        file.write_bytes(body)
        media.push(file)
        where = f"Subtitles beside the film: {name}"
        bench.did(where)
        if opened(bench, film.name, where, needed=False):
            plays_on(bench, where)
        cinema.close(bench)


def opened(bench, name, where, needed=True):
    if not cinema.play(name):
        bench.find(where, f"the film never starts: {cinema.told().get('error') or ''}", area="player",
                   evidence={"the player said": cinema.FIRST_STEPS[-4:], "log": cinema.player_log()})
        bench.alive(where)
        return False
    tracks = wait_for_tracks()
    if tracks:
        cinema.choose("subtitle", 0)
    elif needed:
        bench.find(where, "the player doesn't see the file", area="player", key="not seen|" + where)
        cinema.close(bench)
        return False
    return True


def plays_on(bench, where):
    before = cinema.told().get("at", 0)
    time.sleep(5)
    if cinema.told().get("at", 0) <= before:
        bench.find(where, "the film stands still", area="player", serious=True)
    bench.alive(where)


def inside(bench, folder):
    """The kinds that stand in the film itself, in one film."""
    words, styled, blue = folder / "in.srt", folder / "in.ass", folder / "in.sup"
    words.write_text(media.srt([(*SHOWN, PLAIN)]))
    styled.write_text(media.ass([(*SHOWN, r"{\an8}" + PLAIN)]))
    blue.write_bytes(media.pgs([(*SHOWN, (560, 900, 800, 60))]))
    # The engine takes a DVD subtitle's commonest colour for its edge: letters with a thick edge, and with a thin one
    thick, thin = folder / "thick.sup", folder / "thin.sup"
    thick.write_bytes(media.pgs([(*SHOWN, (560, 880, 800, 80))], edge=25))
    thin.write_bytes(media.pgs([(*SHOWN, (560, 880, 800, 80))], edge=4))
    kinds = [("SRT inside", words, "srt", 1, 1, "foot"), ("ASS at the top", styled, "ass", 1, 1, "top"),
             ("Blu-ray pictures", blue, "copy", 1, 1, "foot"), ("DVD pictures", thick, "dvdsub", 1, 1, "foot"),
             ("DVD pictures with a thin edge", thin, "dvdsub", 1, 1, "foot"),
             ("forced SRT", words, "srt", 1, 1, "foot")]
    listed = [(str(file), coder, "eng", ("-disposition:s:#", "forced" if "forced" in name else "0"))
              for name, file, coder, *_ in kinds]
    film = media.quiet_film(folder, "Inside.mkv", SECONDS, listed)
    media.push(film)
    if not cinema.play(film.name):
        bench.find("Subtitles inside the film", "the film never starts", area="player")
        return
    tracks = wait_for_tracks(len(kinds))
    if len(tracks) != len(kinds):
        bench.find("Subtitles inside the film", f"the player knows {len(tracks)} of {len(kinds)} tracks", area="player")
    for number, (name, _, _, least, most, part) in enumerate(kinds[:len(tracks)]):
        cinema.choose("subtitle", number)
        shown(bench, f"Subtitles: {name}", least, most, part)
    forced = tracks[-1].get("disposition", 0) if len(tracks) == len(kinds) else 0
    if len(tracks) == len(kinds) and not forced & 0x40:
        bench.find("Subtitles: forced SRT", "the player doesn't know that the track is forced", area="player")
    bench.measured["the last of them told as chosen"] = cinema.told().get("chosen")
    cinema.choose("subtitle", -1)
    bench.did("subtitles switched off")
    if lines_at(12):
        bench.find("Subtitles switched off", "words are still shown", area="player")
    cinema.close(bench)
    alone(bench, folder, [(kind, track) for kind, track in zip(kinds, listed) if kind[0] not in ("SRT inside",)])


def alone(bench, folder, kinds):
    """Each kind as the only track of its film: what one track does to the next can't be to blame here."""
    for (name, _, _, least, most, part), track in kinds:
        where = f"Subtitles: {name}, the film's only track"
        file, coder, language, marks = track
        film = media.quiet_film(folder, "Alone.mkv", SECONDS, [(file, coder, language, marks)])
        media.push(film)
        if opened(bench, film.name, where):
            shown(bench, where, least, most, part)
            cinema.close(bench)


def run(bench):
    folder = bench.folder / "films"
    folder.mkdir(exist_ok=True)
    try:
        inside(bench, folder)
        beside(bench, folder)
    finally:
        media.clear()


def rehearsal(folder):
    from unittest import mock
    return [mock.patch.object(media, "ffmpeg", lambda *parts, **more: parts[-1].write_bytes(b"film"))]
