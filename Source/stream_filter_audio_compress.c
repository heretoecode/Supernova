/*
 * Copyright 2017 Archos SA
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

/*
 * Audio boost (levels 0 to 3), Night mode and Clearer dialogue (levels 0 to 3), on 16-bit PCM. How loud each moment is
 * played, and how a change of level eases in, is in audio_boost.h; what lifts the voices is in audio_dialogue.h.
 * The app says both of the last two in one number: Night mode is its lowest bit, the dialogue's level the next two.
 */

#include "global.h"
#include "stream_filter_audio.h"
#include "audio_boost.h"
#include "audio_dialogue.h"
#include "debug.h"
#include "astdlib.h"
#include "util.h"
#include <pthread.h>

#define DBG if(0)

struct ctx {
	AUDIO_BOOST boost;
	AUDIO_DIALOGUE dialogue;
	int channels;                    // as the filter was opened, for a frame that doesn't say
	int rate;
	pthread_mutex_t mutex;           // Protects configuration updates against concurrent rendering
};

int _delete( STREAM_FILTER_AUDIO *f )
{
	serprintf("facomp: delete\n" );
	if( f && f->priv ) {
		struct ctx *ctx = f->priv;
		pthread_mutex_destroy( &ctx->mutex );
		afree(f->priv);  // Fix memory leak - free the context
	}
	if( f ) {
		afree(f);
	}
	return 0;
}

// The loudest sound's target, and how many times louder than that gain a quiet moment may be played.
static const int levels[8][2] = {
	{     0,  0 },  // Off
	{ 20480,  0 },  // Low
	{ 28672,  0 },  // Medium
	{ 32767,  0 },  // High
	{ 16384,  8 },  // Night mode
	{ 20480, 10 },  // Night mode and Low
	{ 28672, 12 },  // Night mode and Medium
	{ 32767, 16 },  // Night mode and High
};

static int _open( STREAM_FILTER_AUDIO *f, AUDIO_PROPERTIES *audio )
{
	DBG serprintf("facomp: open - channels=%d sampleRate=%d bitsPerSample=%d\n",
		 audio->channels, audio->samplesPerSec, audio->bitsPerSample);

	struct ctx *ctx = acalloc( 1, sizeof( struct ctx ) );
	if( !ctx ) {
		serprintf("facomp: failed to allocate context\n");
		return -1;
	}
	pthread_mutex_init( &ctx->mutex, NULL );
	audio_boost_init( &ctx->boost );
	audio_dialogue_init( &ctx->dialogue );
	ctx->channels = audio->channels;
	ctx->rate = audio->samplesPerSec;
	f->priv = ctx;
	return 0;
}

static int _close( STREAM_FILTER_AUDIO *f ) 
{
serprintf("facomp: close\n" );
	return 0;
}

static int _filter( STREAM_FILTER_AUDIO *f, AUDIO_FRAME *frame )
{
	struct ctx *ctx = f->priv;

	if( !ctx || !frame || !frame->data || frame->size <= 0 ) {
		return 0;
	}

	pthread_mutex_lock( &ctx->mutex );
	int channels = frame->channels ? frame->channels : ctx->channels;
	int rate = frame->samplesPerSec ? frame->samplesPerSec : ctx->rate;
	audio_dialogue_process( &ctx->dialogue, (int16_t *)frame->data, frame->size / 2, channels, rate );
	audio_boost_process( &ctx->boost, (int16_t *)frame->data, frame->size / 2, channels, rate );
	pthread_mutex_unlock( &ctx->mutex );

	return 0;
}

static int _flush( STREAM_FILTER_AUDIO *f )
{
//serprintf("facomp: flush\n" );
	return 0;
}

static int _set_param( STREAM_FILTER_AUDIO *f, void *params, void *night_on )
{
	if( !f || !f->priv || !params || !night_on ) {
		DBG serprintf("facomp: set_param called with null parameters\n");
		return -1;
	}

	int level = MAX( 0, MIN( 3, *(int *)params ) );
	int night = *(int *)night_on & 1 ? 4 : 0;
	int dialogue = *(int *)night_on >> 1 & 3;
	struct ctx *ctx = f->priv;

	DBG serprintf("facomp: level=%d night=%d dialogue=%d\n", level, night, dialogue);
	pthread_mutex_lock( &ctx->mutex );
	audio_boost_set( &ctx->boost, levels[level + night][0], levels[level + night][1] );
	audio_dialogue_set( &ctx->dialogue, dialogue );
	pthread_mutex_unlock( &ctx->mutex );

	return 0;
}

int _delay( STREAM_FILTER_AUDIO *f )
{
	// Each sample leaves as it comes: no delay of its own
	return 0;
}

STREAM_FILTER_AUDIO *stream_filter_audio_compress_new( void )
{
	STREAM_FILTER_AUDIO *f = acalloc( 1, sizeof( STREAM_FILTER_AUDIO ) );

	if( !f ) {
		serprintf("facomp: failed to allocate filter structure\n");
		return NULL;
	}

	// Initialize function pointers for audio filter interface
	static char name[] = "AudioBoost";
	f->name      = name;
	f->delete    = _delete;
	f->open      = _open;
	f->close     = _close;
	f->filter    = _filter;
	f->flush     = _flush;
	f->set_param = _set_param;
	f->delay     = _delay;

	return f;
}

