#include "audio_boost.h"
#include <assert.h>
#include <stdio.h>
#include <stdlib.h>

#define RATE 48000
#define FRAME 1024

static AUDIO_BOOST boost;
static double steepest;
static double last;
static int have;

/* A steady level, so what comes out over what went in is the gain; now and then a louder moment. */
static double play(int milliseconds, int channels, int quiet, int loud)
{
    int16_t pcm[FRAME * 8];
    int left = RATE / 1000 * milliseconds;
    int at = 0;
    while (left > 0) {
        int value = loud && at / 7 % 3 == 2 ? loud : quiet;
        for (int i = 0; i < FRAME * channels; i++)
            pcm[i] = value;
        audio_boost_process(&boost, pcm, FRAME * channels, channels, RATE);
        for (int i = 0; i < FRAME; i++) {
            if (pcm[i * channels] == BOOST_FULL) {
                have = 0; /* held at full scale while the gain comes down: the gain can't be read from it */
                continue;
            }
            double gain = (double)pcm[i * channels] / value;
            for (int c = 1; c < channels; c++)
                assert(pcm[i * channels + c] == pcm[i * channels]);
            if (have && fabs(gain - last) > steepest)
                steepest = fabs(gain - last);
            last = gain;
            have = 1;
        }
        left -= FRAME;
        at++;
    }
    return last;
}

static void step(int target, int extra)
{
    audio_boost_set(&boost, target, extra);
}

int main(void)
{
    int targets[] = {20480, 28672, 32767, 0, 32767, 28672, 20480, 0};
    for (int channels = 1; channels <= 8; channels++) {
        audio_boost_init(&boost);
        have = 0;
        steepest = 0;
        assert(play(3000, channels, 6000, 0) == 1);
        for (unsigned i = 0; i < sizeof(targets) / sizeof(targets[0]); i++) {
            double before = last;
            double after = targets[i] ? targets[i] / 6000. : 1;
            steepest = 0;
            step(targets[i], 0);
            assert(fabs(play(200, channels, 6000, 0) - after) < .01);
            /* No jump between two samples larger than the ramp allows (and one step of 16-bit rounding). */
            double allowed = fabs(after - before) / (RATE / 1000 * BOOST_EASE_MS) * 1.5 + 1.01 / 6000;
            if (steepest > allowed) {
                fprintf(stderr, "%d channels, step %u: %f, allowed %f\n", channels, i, steepest, allowed);
                return 1;
            }
        }
        /* Quiet talk and bangs: the boost gives way along a ramp and never passes full scale. */
        steepest = 0;
        step(32767, 0);
        play(4000, channels, 1500, 30000);
        assert(steepest < 32767. / 1500 / (RATE / 1000 * BOOST_FASTEST_MS) + 1.01 / 1500);
        /* The last seconds' loudest sound is known when the level changes, so the gain doesn't run up first. */
        step(28672, 0);
        steepest = 0;
        double most = 0;
        for (int i = 0; i < 20; i++) {
            double now = play(20, channels, 1500, 0);
            if (now > most)
                most = now;
        }
        assert(most < 1.3);
        /* Night mode lifts quiet moments, and off means untouched. */
        step(16384, 8);
        assert(play(1000, channels, 1500, 0) > 4);
        /* A bang comes down to Night mode's level, and a whisper after it goes up again. */
        play(1000, channels, 30000, 0);
        assert(last * 30000 < 16384 * 1.02);
        assert(play(1500, channels, 1500, 0) > 4);
        step(0, 0);
        assert(play(1000, channels, 1500, 0) == 1);
    }
    return 0;
}
