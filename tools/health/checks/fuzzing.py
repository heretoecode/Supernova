"""Check 73: fuzzing the readers.

Everything in the app that reads what others wrote is given millions of damaged and random inputs: what services on the
internet answer, subtitles, file names, addresses, and what was kept in a backup or the settings. Each reader begins
with good examples; letters are taken out, doubled, cut off and swapped for odd ones. A reader may refuse; it may never
fail in a way its callers don't expect, or think for seconds. The engine's own subtitle reader is tried in check 18.
"""
import json
import os

import javatests

#: For each reader, in ms, when nothing else is asked.
EACH = 45_000
BASE = "com.archos.mediacenter.video."
UTILS = "com.archos.mediacenter.utils."
SCRAPER = "com.archos.mediascraper."
SRT = "1\n00:00:01,000 --> 00:00:03,500\n<i>Hello</i>\n\n2\n00:01:02,250 --> 00:01:04,000\nTwo\nlines\n"
NAMES = ["The.Copper.Orchard.1986.1080p.BluRay.x264-NOBODY", "Kettle and Quill - S01E02 - A Name [720p]", "Show 1x02",
         "[Nobody] Ferry - 07 (1080p) [ABCD1234]", "Éclair (2001) {tmdb-123}", "Nightly.2019.03.04.HDTV"]
WEBDAV = ('<?xml version="1.0"?><d:multistatus xmlns:d="DAV:"><d:response><d:href>/films/a%20b.mkv</d:href><d:propstat>'
          "<d:prop><d:resourcetype><d:collection/></d:resourcetype><d:getcontentlength>12</d:getcontentlength></d:prop>"
          "<d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response></d:multistatus>")
OMDB = json.dumps({"Title": "A", "imdbID": "tt0000001", "Type": "movie", "imdbRating": "7.1", "imdbVotes": "1,234",
                   "Ratings": [{"Source": "Rotten Tomatoes", "Value": "91%"}], "Metascore": "70", "Response": "True"})
PROVIDERS = json.dumps({"results": {"GB": {"link": "https://a.example/1", "flatrate": [
    {"provider_id": 8, "provider_name": "N", "logo_path": "/a.jpg", "display_priority": 1}]}}})
CERTIFICATES = json.dumps({"results": [{"iso_3166_1": "GB", "rating": "15", "release_dates": [
    {"certification": "15", "type": 3, "release_date": "2001-02-03T00:00:00.000Z"}]}]})
DETAILS = json.dumps({"title": "A", "release_date": "2001-02-03", "first_air_date": "2001-02-03",
                      "alternative_titles": {
    "titles": [{"iso_3166_1": "GB", "title": "B", "type": ""}]}})
TRAKT = json.dumps({"rank": 1, "type": "movie", "movie": {"title": "A", "year": 2001, "ids": {"trakt": 1, "tmdb": 2}},
                    "show": {"title": "B", "year": None, "ids": {"tmdb": 3}}})
LISTS = json.dumps([{"name": "A", "ids": {"trakt": 1, "slug": "a"}, "item_count": 3, "user": {"ids": {"slug": "me"}}}])
SEGMENTS = json.dumps({"intro": [{"start_ms": 1000, "end_ms": 9000}], "recap": [], "credits": [{"start_ms": 50000,
                       "end_ms": None}], "outro": {"start_sec": 1.5, "end_sec": 3}, "media": {"tmdb_id": 1}})


def reader(name, method, takes, *seeds, more=()):
    return {"name": name.rpartition(".")[2] + "." + method, "class": name, "method": method, "takes": list(takes),
            "seeds": list(seeds), "more": list(more)}


def readers():
    """Each a method of the app, by name: one that is renamed is told as missing, and so never forgotten."""
    text = ("String",)
    return [
        reader(BASE + "player.ForeignPartsOverlay", "parseSrt", text, SRT, "\ufeff" + SRT.replace("\n", "\r\n")),
        reader(BASE + "metadata.OmdbSupplement", "parse", ("JSONObject", "String", "String"), OMDB,
               more=("tt0000001", "movie")),
        reader(BASE + "metadata.AgeCertificates", "parse", ("JSONObject", "boolean"), CERTIFICATES, more=(False,)),
        reader(BASE + "metadata.AgeCertificates", "parse", ("JSONObject", "boolean"), CERTIFICATES, more=(True,)),
        reader(BASE + "streaming.StreamingRepository", "parseAvailability", ("JSONObject", "String"), PROVIDERS,
               more=("GB",)),
        reader(BASE + "streaming.StreamingRepository", "parseWatchLinks", ("String", "String"),
               '<li class="ott"><a href="https://a.example/r?u=https%3A%2F%2Fb.example" title="Watch A on N"></a></li>',
               more=("GB",)),
        reader(BASE + "streaming.StreamingRepository", "parseExtraDuration", ("String", "String"),
               '{"lengthSeconds":"123","approxDurationMs":"1234"}', more=("abc",)),
        reader(BASE + "leanback.PreviewDiscovery", "parse", ("JSONArray", "String", "Map", "int"), f"[{TRAKT}]",
               more=("movie", None, 0)),
        reader(BASE + "leanback.trakt.TraktLists", "title", ("JSONObject",), TRAKT),
        reader(BASE + "leanback.trakt.TraktLists", "named", ("JSONArray",), LISTS),
        reader(BASE + "leanback.details.PreviewDetailsFacts", "alternativeNames", ("JSONObject", "String"), DETAILS,
               more=("GB",)),
        reader(BASE + "leanback.details.PreviewDetailsFacts", "year", ("JSONObject",), DETAILS),
        reader(UTILS + "introdb.IntroDbApiHelper", "parseMedia", ("JSONObject",), SEGMENTS),
        reader(UTILS + "introdb.IntroDbAppApiHelper", "parseSegments", ("JSONObject",), SEGMENTS),
        reader("com.archos.filecorelibrary.connections.DraftConnectionTest", "parseWebdav", ("byte[]", "URI"), WEBDAV,
               more=("https://a.example/films/",)),
        reader("com.archos.filecorelibrary.NetworkHost", "parseAuthority", text, "nas.example:445",
               "[fe80::1%25eth0]:22",
               "user:pa%20ss@10.0.0.1"),
        reader(SCRAPER + "ShowUtils", "parseShowName", text, *NAMES),
        reader(SCRAPER + "ShowUtils", "cleanUpName", text, *NAMES),
        reader(SCRAPER + "ShowUtils", "extractEpisodeTitle", ("String", "int", "int"), *NAMES, more=(1, 2)),
        reader(SCRAPER + "preprocess.ParseUtils", "cleanTvPatternInput", text, *NAMES),
        reader(SCRAPER + "preprocess.ParseUtils", "cleanExtractedTitle", text, *NAMES),
        reader(SCRAPER + "preprocess.ParseUtils", "parenthesisYearExtractor", text, *NAMES),
        reader(SCRAPER + "preprocess.ParseUtils", "yearExtractorEndString", text, *NAMES),
        reader(SCRAPER + "preprocess.SortTitleUtils", "extractSortTitle", ("String", "String"), "The Copper Orchard",
               "L'été", "De 't Oude Huis", more=("en",)),
        reader(SCRAPER + "GenreUtils", "parseGenreIds", text, "12,18,35", "|12|"),
        reader(UTILS + "ISO639codes", "findLanguageInString", text, "film.eng.forced", "pt-BR"),
        reader(UTILS + "ISO639codes", "replaceLanguageCodeInString", text, "film.eng.forced", "(fre) SDH"),
        reader(UTILS + "ISO639codes", "convertISO6391ToLanguageNames", text, "en,fr", "zh-Hant"),
        reader(BASE + "utils.SubtitleDiscovery", "sidecarLanguage", ("String", "String"), "Film (2001)", *NAMES,
               more=("Film (2001).en.forced.srt",)),
        reader(BASE + "leanback.files.MatchSanity", "writtenName", text, *NAMES),
        reader(BASE + "leanback.CustomLibraryPage", "decode", text,
               '{"id":"a","name":"Page","type":"movies","rules":[]}'),
        reader(BASE + "leanback.PreviewGenres", "parse", text, "Drama, Comedy", "Action & Adventure|Drama"),
        reader(BASE + "leanback.PreviewGenres", "parseJoined", text, "Drama, Comedy"),
        reader(BASE + "player.PlaybackViewingCoverage", "decode", text, "0-1000,2000-3000", "1:0:1000"),
        reader(BASE + "transfers.Transfer", "read", ("JSONObject",),
               '{"id":"a","from":"smbj://a.example/b.mkv","to":"file:///c.mkv","state":"PAUSED","size":12,"done":3}'),
        reader(BASE + "transfers.FollowedSeries", "read", ("JSONObject",),
               '{"show":1,"name":"A","from":"smbj://a.example/"}'),
        reader(BASE + "leanback.settings.SettingsAboutPage", "versions", ("JSONObject",),
               '{"current":{"version":"0.1","date":"2026-01-02"},"releases":[{"version":"0.1","items":["a"]}]}'),
        reader(BASE + "about.AboutCredits", "read", ("InputStream",),
               '{"schema":1,"credits":[{"name":"A","role":"B","url":"https://a.example"}]}'),
        reader(BASE + "diagnostics.DiagnosticRedactor", "clean", text,
               "smbj://user:word@nas.example/a b.mkv?key=1 x@a.example"),
        reader(BASE + "leanback.search.SearchStreaming", "year", text, "2001-02-03"),
        reader(BASE + "leanback.files.ConnectionFormPage", "suggestedName", text, "smbj://nas.example/films/",
               "https://[::1]/")]


def told_of(report, answers):
    for one in answers:
        name = one["reader"]
        if one.get("missing"):
            report.skip(name, "the app has no such reader any more: this list wants looking after")
            continue
        report.did(f"{name}: {one['inputs']} inputs")
        report.measured.setdefault("inputs", {})[name] = one["inputs"]
        for fault in one["faults"]:
            slow = fault["key"] == "slow"
            report.find(f"The reader {name}",
                        (f"takes {fault['what']} over one input" if slow else fault["what"][:300]),
                        area="engine", key=f"fuzz|{name}|{fault['key']}",
                        evidence={"input": fault["input"][:2000], "times": fault["times"], "at": fault["key"]})


def run(report):
    each = os.environ.get("SUPERNOVA_FUZZ_MS", str(EACH))
    answers = javatests.run(report, "ReadersFuzz", json.dumps(readers()), {"SUPERNOVA_HEALTH_MS": each})
    told_of(report, json.loads(answers))


def rehearsal(folder):
    from unittest import mock

    def answer(report, name, given, *more):
        return json.dumps([{"reader": one["name"], "inputs": 9, "refused": 1,
                            "faults": []} for one in json.loads(given)])
    return [mock.patch.object(javatests, "run", answer)]
