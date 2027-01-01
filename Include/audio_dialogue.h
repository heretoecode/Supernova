#ifndef _AUDIO_DIALOGUE_H
#define _AUDIO_DIALOGUE_H

/*
 * Clearer dialogue: voices lifted above music and effects, on 16-bit PCM (Supernova #369).
 *
 * With surround sound the voices have a speaker of their own, the centre one: it goes up and the others come down.
 * In stereo a voice is what both speakers share: there the range that makes speech clear is lifted, the rumble under
 * it comes down a little, and so does what only one side has. Both are one amount between 0 (the sound untouched) and
 * 1 (High), and a change of level moves that amount along a ramp of DIALOGUE_EASE_MS, so nothing clicks.
 *
 * Nothing leaves past full scale: the whole moment is turned down for a loud voice, and let up again slowly.
 *
 * Not thread safe: the caller holds its lock.
 */

#include <math.h>
#include <stdint.h>
#include <string.h>

#define DIALOGUE_EASE_MS 80
#define DIALOGUE_LET_UP_MS 400
#define DIALOGUE_PACKET 128
#define DIALOGUE_CHANNELS 8
#define DIALOGUE_FULL 32767
#define DIALOGUE_CENTRE 2           // front left, front right, centre: the order every 5.0 and larger sound has
#define DIALOGUE_CENTRE_UP 0.6      // High: the centre 4 dB up,
#define DIALOGUE_REST_DOWN 0.5      // and the others 6 dB down
#define DIALOGUE_SIDE_DOWN 0.45
#define DIALOGUE_VOICE_HZ 2000
#define DIALOGUE_VOICE_DB 7
#define DIALOGUE_RUMBLE_HZ 150
#define DIALOGUE_RUMBLE_DB -5

typedef struct {
	double b0, b1, b2, a1, a2;
	double z1, z2;
} DIALOGUE_FILTER;

typedef struct {
	double wanted;              // the level's amount, 0 to 1
	double amount;              // the amount the last sample was played with
	double held;                // below 1 while a loud voice is kept under full scale
	int rate;                   // what the two filters were made for
	DIALOGUE_FILTER voice;
	DIALOGUE_FILTER rumble;
} AUDIO_DIALOGUE;

static inline void audio_dialogue_init(AUDIO_DIALOGUE *d)
{
	memset(d, 0, sizeof(*d));
	d->held = 1;
}

/* Off, Low, Medium, High: 0 to 3. */
static inline void audio_dialogue_set(AUDIO_DIALOGUE *d, int level)
{
	static const double amounts[4] = { 0, 0.35, 0.65, 1 };
	d->wanted = amounts[level < 0 ? 0 : level > 3 ? 3 : level];
}

static inline void audio_dialogue_filters(AUDIO_DIALOGUE *d, int rate)
{
	double a = pow(10, DIALOGUE_VOICE_DB / 40.);
	double w = 2 * M_PI * DIALOGUE_VOICE_HZ / rate;
	double alpha = sin(w) / (2 * 0.6);
	double a0 = 1 + alpha / a;

	memset(&d->voice, 0, sizeof(d->voice));
	d->voice.b0 = (1 + alpha * a) / a0;
	d->voice.b1 = -2 * cos(w) / a0;
	d->voice.b2 = (1 - alpha * a) / a0;
	d->voice.a1 = -2 * cos(w) / a0;
	d->voice.a2 = (1 - alpha / a) / a0;

	a = pow(10, DIALOGUE_RUMBLE_DB / 40.);
	w = 2 * M_PI * DIALOGUE_RUMBLE_HZ / rate;
	alpha = sin(w) / 2 * sqrt(2);
	double root = 2 * sqrt(a) * alpha;
	a0 = (a + 1) + (a - 1) * cos(w) + root;
	memset(&d->rumble, 0, sizeof(d->rumble));
	d->rumble.b0 = a * ((a + 1) - (a - 1) * cos(w) + root) / a0;
	d->rumble.b1 = 2 * a * ((a - 1) - (a + 1) * cos(w)) / a0;
	d->rumble.b2 = a * ((a + 1) - (a - 1) * cos(w) - root) / a0;
	d->rumble.a1 = -2 * ((a - 1) + (a + 1) * cos(w)) / a0;
	d->rumble.a2 = ((a + 1) + (a - 1) * cos(w) - root) / a0;
	d->rate = rate;
}

static inline double audio_dialogue_filter(DIALOGUE_FILTER *f, double in)
{
	double out = f->b0 * in + f->z1;
	f->z1 = f->b1 * in - f->a1 * out + f->z2;
	f->z2 = f->b2 * in - f->a2 * out;
	return out;
}

/* One moment of the sound, every speaker of it, with the voices lifted by amount. */
static inline void audio_dialogue_frame(AUDIO_DIALOGUE *d, double *frame, int channels)
{
	double amount = d->amount;
	if (channels > 4) {
		for (int c = 0; c < channels; c++)
			frame[c] *= c == DIALOGUE_CENTRE ? 1 + DIALOGUE_CENTRE_UP * amount : 1 - DIALOGUE_REST_DOWN * amount;
		return;
	}
	double shared = channels > 1 ? (frame[0] + frame[1]) / 2 : frame[0];
	double side = channels > 1 ? (frame[0] - frame[1]) / 2 : 0;
	double lifted = audio_dialogue_filter(&d->rumble, audio_dialogue_filter(&d->voice, shared));
	shared += (lifted - shared) * amount;
	side *= 1 - DIALOGUE_SIDE_DOWN * amount;
	frame[0] = shared + side;
	if (channels > 1)
		frame[1] = shared - side;
}

static inline void audio_dialogue_process(AUDIO_DIALOGUE *d, int16_t *pcm, int samples, int channels, int rate)
{
	if (channels < 1)
		channels = 2;
	if (channels > DIALOGUE_CHANNELS)
		return;
	if (rate < 8000)
		rate = 48000;
	if (d->wanted == 0 && d->amount == 0 && d->held == 1) {
		d->rate = 0;        // the filters start afresh when they are next needed
		return;
	}
	if (d->rate != rate)
		audio_dialogue_filters(d, rate);

	double lifted[DIALOGUE_PACKET][DIALOGUE_CHANNELS];
	int frames = samples / channels;
	double ease = 1000. / rate / DIALOGUE_EASE_MS;
	double let_up = 1000. / rate / DIALOGUE_LET_UP_MS;

	for (int start = 0; start < frames; start += DIALOGUE_PACKET) {
		int count = frames - start < DIALOGUE_PACKET ? frames - start : DIALOGUE_PACKET;
		int16_t *here = pcm + start * channels;
		double peak = 0;
		int peak_at = 0;
		for (int i = 0; i < count; i++) {
			if (d->amount < d->wanted)
				d->amount = fmin(d->wanted, d->amount + ease);
			else if (d->amount > d->wanted)
				d->amount = fmax(d->wanted, d->amount - ease);
			for (int c = 0; c < channels; c++)
				lifted[i][c] = here[i * channels + c];
			audio_dialogue_frame(d, lifted[i], channels);
			for (int c = 0; c < channels; c++) {
				if (fabs(lifted[i][c]) > peak) {
					peak = fabs(lifted[i][c]);
					peak_at = i;
				}
			}
		}
		double most = peak > DIALOGUE_FULL ? DIALOGUE_FULL / peak : 1;
		double step = most < d->held ? (most - d->held) / (peak_at + 1) : let_up;
		for (int i = 0; i < count; i++) {
			d->held += step;
			if (step < 0 ? d->held < most : d->held > most)
				d->held = most;
			for (int c = 0; c < channels; c++) {
				long sample = lrint(lifted[i][c] * d->held);
				if (sample > DIALOGUE_FULL)
					sample = DIALOGUE_FULL;
				if (sample < -DIALOGUE_FULL - 1)
					sample = -DIALOGUE_FULL - 1;
				*here++ = (int16_t)sample;
			}
		}
	}
}

#endif
