#include "audio_dialogue.h"
#include <assert.h>
#include <stdio.h>
#include <stdlib.h>

#define RATE 48000
#define FRAME 1024

static AUDIO_DIALOGUE dialogue;

/* How loud a tone comes out of speaker c, as a share of how loud it went in. Each speaker has its own sign. */
static double heard(int channels, int c, double hz, int loud, const int *signs)
{
    int16_t pcm[FRAME * 8];
    double in = 0;
    double out = 0;
    for (int at = 0; at < 48; at++) {
        for (int i = 0; i < FRAME; i++)
            for (int j = 0; j < channels; j++)
                pcm[i * channels + j] = lrint(signs[j] * loud * sin(2 * M_PI * hz * (at * FRAME + i) / RATE));
        if (at > 23)
            for (int i = 0; i < FRAME; i++)
                in += pow(pcm[i * channels + c], 2);
        audio_dialogue_process(&dialogue, pcm, FRAME * channels, channels, RATE);
        if (at > 23)
            for (int i = 0; i < FRAME; i++)
                out += pow(pcm[i * channels + c], 2);
    }
    return sqrt(out / in);
}

/* The steepest step between two samples of a slow tone while the level changes at every second frame. */
static double steepest(int channels)
{
    int16_t pcm[FRAME * 8];
    double most = 0;
    int last = 0;
    for (int at = 0; at < 64; at++) {
        if (at % 2 == 0)
            audio_dialogue_set(&dialogue, at / 2 * 7 % 4);
        for (int i = 0; i < FRAME * channels; i++)
            pcm[i] = lrint(8000 * sin(2 * M_PI * 50 * (at * FRAME + i / channels) / RATE));
        audio_dialogue_process(&dialogue, pcm, FRAME * channels, channels, RATE);
        for (int i = 0; i < FRAME; i++) {
            int value = pcm[i * channels];
            if (at + i > 0 && abs(value - last) > most)
                most = abs(value - last);
            last = value;
        }
    }
    return most;
}

int main(void)
{
    const int same[8] = {1, 1, 1, 1, 1, 1, 1, 1};
    const int apart[2] = {1, -1};
    int16_t sound[4096];
    int16_t before[4096];
    for (int channels = 1; channels <= 8; channels++) {
        audio_dialogue_init(&dialogue);
        srand(7);
        for (int i = 0; i < 4096; i++)
            before[i] = sound[i] = rand() % 65536 - 32768;
        audio_dialogue_process(&dialogue, sound, 4096 / channels * channels, channels, RATE);
        assert(!memcmp(sound, before, sizeof(sound))); /* off is untouched */

        double lift = 1;
        for (int level = 1; level <= 3; level++) {
            audio_dialogue_set(&dialogue, level);
            double voice = heard(channels, channels > 4 ? 2 : 0, 2000, 6000, same);
            double music = channels > 4 ? heard(channels, 0, 2000, 6000, same) : heard(channels, 0, 50, 6000, same);
            assert(voice > 1 && music < 1);
            assert(voice / music > lift * 1.2); /* each level more than the one before */
            lift = voice / music;
            if (channels == 2)
                assert(heard(channels, 0, 2000, 6000, apart) < 1); /* what only one side has comes down */
        }
        assert(lift > 2.8 && lift < 5);

        /* A voice at full scale stays a voice: turned down, never cut off at the top. */
        double full = heard(channels, channels > 4 ? 2 : 0, 2000, 32000, same);
        assert(full > .95 && full < 1.05);

        /* And off is untouched again. */
        audio_dialogue_set(&dialogue, 0);
        heard(channels, 0, 400, 6000, same);
        for (int i = 0; i < 4096; i++)
            sound[i] = before[i];
        audio_dialogue_process(&dialogue, sound, 4096 / channels * channels, channels, RATE);
        assert(!memcmp(sound, before, sizeof(sound)));

        /* 8000 x 2 pi x 50 Hz / 48000 is 52 a sample; the ramps may add a little, a click would add hundreds. */
        double jump = steepest(channels);
        if (jump > 100) {
            fprintf(stderr, "%d channels: %f\n", channels, jump);
            return 1;
        }
    }
    return 0;
}
