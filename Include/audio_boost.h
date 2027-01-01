#ifndef _AUDIO_BOOST_H
#define _AUDIO_BOOST_H

/*
 * Audio boost and Night mode: how loud each moment is played (Supernova #306).
 *
 * The aims are those of the AudioCompress library this replaces: bring the loudest sound so far up to the level's
 * target, let quieter moments go "extra" above that, never play below the film's own level and never past full
 * scale. Night mode is the one that does play below it (Supernova #369): a bang comes down to the target too. That library forgot how loud the film is at every change of level, so its gain ran up and was then pulled
 * back between one sample and the next, which is the crackle. Here the gain only ever moves along a ramp: over
 * BOOST_EASE_MS after a change of level, and never in less than BOOST_FASTEST_MS otherwise. The last seconds' loudest
 * sound is known before a change, so the new level starts from it.
 *
 * Not thread safe: the caller holds its lock.
 */

#include <math.h>
#include <stdint.h>
#include <string.h>

#define BOOST_EASE_MS 80
#define BOOST_FASTEST_MS 2
#define BOOST_PACKET 512
#define BOOST_QUIET 20
#define BOOST_FULL 32767
#define BOOST_PIECES 30
#define BOOST_PIECE_MS 100

typedef struct {
	int target;                 // the loudest sound is brought to this; 0: off
	int extra;                  // how far above that gain a quiet moment may go
	double steady;              // the gain the level asks for
	double gain;                // the gain the last sample was played with
	double from;                // the gain when the level was changed
	int ease_left;              // sample frames of the change still to come
	int ease_length;
	int changed;                // a change waits for the next sound
	int loudest;                // since the last change
	int pieces[BOOST_PIECES];   // the loudest sound of each of the last seconds' pieces
	int piece;
	int piece_frames;
} AUDIO_BOOST;

static inline void audio_boost_init(AUDIO_BOOST *b)
{
	memset(b, 0, sizeof(*b));
	b->steady = 1;
	b->gain = 1;
}

static inline void audio_boost_set(AUDIO_BOOST *b, int target, int extra)
{
	if (b->target == target && b->extra == extra)
		return;
	b->target = target;
	b->extra = extra;
	b->changed = 1;
	b->loudest = 0;
	for (int i = 0; i < BOOST_PIECES; i++)
		if (b->pieces[i] > b->loudest)
			b->loudest = b->pieces[i];
}

static inline void audio_boost_remember(AUDIO_BOOST *b, int peak, int frames, int rate)
{
	if (peak > b->pieces[b->piece])
		b->pieces[b->piece] = peak;
	b->piece_frames += frames;
	if (b->piece_frames < rate / 1000 * BOOST_PIECE_MS)
		return;
	b->piece_frames = 0;
	b->piece = (b->piece + 1) % BOOST_PIECES;
	b->pieces[b->piece] = 0;
}

// Night mode is the one with something extra for quiet moments.
static inline int audio_boost_night(AUDIO_BOOST *b)
{
	return b->target && b->extra;
}

// The gain a level asks for at a moment whose loudest sample is peak.
static inline double audio_boost_wanted(AUDIO_BOOST *b, int peak)
{
	if (!b->target)
		return 1;
	if (peak < 1)
		peak = 1;
	if (peak > b->loudest)
		b->loudest = peak;
	double wanted = (double)b->target / peak;
	double most = b->loudest > BOOST_QUIET ? (double)b->target / b->loudest + b->extra : b->extra;
	if (wanted > most)
		wanted = most;
	return wanted < 1 && !audio_boost_night(b) ? 1 : wanted;
}

static inline void audio_boost_process(AUDIO_BOOST *b, int16_t *pcm, int samples, int channels, int rate)
{
	if (channels < 1)
		channels = 2;
	if (rate < 8000)
		rate = 48000;
	int frames = samples / channels;
	int packet = BOOST_PACKET / channels > 0 ? BOOST_PACKET / channels : 1;
	int fastest = rate / 1000 * BOOST_FASTEST_MS;
	int peak = 0;

	for (int start = 0; start < frames; start += packet) {
		int count = frames - start < packet ? frames - start : packet;
		int16_t *here = pcm + start * channels;
		int peak_at = 0;
		int own = 0;
		for (int i = 0; i < count * channels; i++) {
			int value = here[i] < 0 ? -(int)here[i] : here[i];
			if (value > own)
				own = value;
			if (value > peak) {
				peak = value;
				peak_at = i / channels;
			}
		}
		audio_boost_remember(b, own, count, rate);

		double wanted = audio_boost_wanted(b, peak);
		if (b->changed) {
			b->changed = 0;
			b->from = b->gain;
			b->ease_length = rate / 1000 * BOOST_EASE_MS;
			b->ease_left = b->ease_length;
			b->steady = wanted;
		}
		b->steady = (b->steady * 8 + wanted) / 9;
		if (!b->target)
			b->steady = 1;
		if (!b->ease_left && b->steady == 1 && b->gain == 1)
			continue;

		b->ease_left = b->ease_left > count ? b->ease_left - count : 0;
		double next = b->steady;
		if (b->ease_left)
			next = b->from + (b->steady - b->from) * (b->ease_length - b->ease_left) / b->ease_length;
		int ramp = count;
		int ceiling = audio_boost_night(b) && !b->ease_left ? b->target : BOOST_FULL;
		if (next * peak > ceiling) {
			// Down in time for the loud sound, but always along a ramp.
			next = (double)ceiling / peak;
			if (b->steady > next)
				b->steady = next;
			ramp = peak_at;
		}
		if (ramp < fastest)
			ramp = fastest;
		double step = (next - b->gain) / ramp;
		for (int i = 0; i < count; i++) {
			if (i < ramp)
				b->gain += step;
			for (int c = 0; c < channels; c++) {
				long sample = lrint(*here * b->gain);
				if (sample > BOOST_FULL)
					sample = BOOST_FULL;
				if (sample < -BOOST_FULL - 1)
					sample = -BOOST_FULL - 1;
				*here++ = (int16_t)sample;
			}
		}
		if (ramp <= count)
			b->gain = next;
	}
}

#endif
