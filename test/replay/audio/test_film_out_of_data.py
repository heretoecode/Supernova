"""R353: the film says when it has nothing left to play and its source hasn't delivered any more."""
import unittest
from native_replay import extract, run_c, source

NO_CHUNK = 'if ( s->parser->get_audio_cdata( s, &s->audio_now, &cdata  ) ) {'
NOTED = 'frame_observation_starved( &s->frame_observation, 1, atime64() );'
FED = 'frame_observation_starved( &s->frame_observation, 0, 0 );'


class FilmOutOfDataTest(unittest.TestCase):
    def test_the_first_moment_is_kept_until_there_is_something_to_play(self):
        run_c(r'''
#include <assert.h>
#include "frame_observation.h"
int main(void) {
    FRAME_OBSERVATION film = { 0 };
    assert(frame_observation_starved_ms(&film, 5000) == 0);
    frame_observation_starved(&film, 1, 1000);
    frame_observation_starved(&film, 1, 4000);
    assert(frame_observation_starved_ms(&film, 5000) == 4000);
    assert(frame_observation_starved_ms(&film, 1000) == 1);
    frame_observation_starved(&film, 0, 0);
    assert(frame_observation_starved_ms(&film, 6000) == 0);
    frame_observation_starved(&film, 1, 0);
    assert(frame_observation_starved_ms(&film, 9) == 8);
    return 0;
}
''')

    def test_a_film_without_sound_is_told_of_by_its_picture(self):
        chunk = extract(source('stream_video.c'), 'static void _get_next_chunk( STREAM *s )')
        run_c(r'''
#include <assert.h>
#include <stdint.h>
#include <string.h>
#include "frame_observation.h"
#define DBGS if (0)
#define serprintf(...) do { } while (0)
typedef uint32_t UINT32;
typedef uint64_t UINT64;
typedef struct { int valid, time, video_media_time_valid; int64_t pos; } STREAM_CDATA;
typedef struct { int valid; } PART;
typedef struct STREAM STREAM;
typedef struct { int (*get_video_cdata)(STREAM *, void *, STREAM_CDATA *); } PARSER;
typedef struct { void (*write)(STREAM *, void *, STREAM_CDATA *); } DUMPER;
typedef struct { void (*pre)(STREAM *, void *, STREAM_CDATA *); } MANGLER;
struct STREAM {
    int seek, video_parse_end, video_end;
    int64_t video_pos;
    STREAM_CDATA cdata_next, cdata_now;
    PARSER *parser;
    PART *audio;
    DUMPER *video_dumper;
    MANGLER *video_mangler;
    void *cbe;
    int cc;
    FRAME_OBSERVATION frame_observation;
};
static int stream_video_paused, cdata_v_time, stream_fake_ts_post, stream_fake_ts_num, stream_fake_ts_den;
static int stream_fake_ts_count, stream_tweak_fps;
static int there, now = 100;
static int atime(void) { return now; }
static int64_t atime64(void) { return now; }
static void *cbe_get_p(void *cbe) { return cbe; }
static int stream_get_chunk_cache(int *cc, void *cbe, STREAM_CDATA *c) { (void)cc; (void)cbe; (void)c; return 1; }
static void stream_put_chunk_cache(int *cc, void *cbe, STREAM_CDATA *c) { (void)cc; (void)cbe; (void)c; }
static int read_chunk(STREAM *s, void *cbe, STREAM_CDATA *c) {
    (void)s; (void)cbe;
    if (!there) return 1;
    there = 0;
    c->valid = 1;
    return 0;
}
''' + chunk + r'''
int main(void) {
    PARSER parser = { read_chunk };
    PART sound = { 0 };
    STREAM film = { 0 };
    film.parser = &parser;
    film.audio = &sound;
    _get_next_chunk(&film);
    now = 900;
    assert(frame_observation_starved_ms(&film.frame_observation, now) == 800);
    there = 1;
    _get_next_chunk(&film);
    assert(film.cdata_now.valid);
    assert(frame_observation_starved_ms(&film.frame_observation, now) == 0);
    /* The film's own end isn't a wait. */
    film.video_parse_end = 1;
    _get_next_chunk(&film);
    assert(film.video_end && frame_observation_starved_ms(&film.frame_observation, now) == 0);
    /* Where there is sound, the sound's own thread tells it. */
    film.video_parse_end = 0;
    sound.valid = 1;
    _get_next_chunk(&film);
    assert(frame_observation_starved_ms(&film.frame_observation, now) == 0);
    return 0;
}
''')

    def test_the_sound_tells_it_while_it_waits_and_not_at_its_end(self):
        decode = extract(source('stream_audio.c'), 'static void _audio_decode( STREAM *s )')
        waits = decode.index('if( !s->audio_parse_end ) {', decode.index(NO_CHUNK))
        self.assertEqual(1, decode.count(NOTED))
        self.assertEqual(1, decode.count(FED))
        self.assertLess(waits, decode.index(NOTED))
        self.assertLess(decode.index(NOTED), decode.index('AUDIO_STARVED'))
        between = decode[decode.index('// no more chunks, wait....'):decode.index(FED)]
        self.assertEqual(['stream_yield_RT();', 'continue;', '}'],
                         [line.strip() for line in between.splitlines()[1:] if line.strip()])


if __name__ == '__main__':
    unittest.main()
