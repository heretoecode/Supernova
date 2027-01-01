#ifndef _VIDEO_ROTATION_H
#define _VIDEO_ROTATION_H

#include <stdint.h>
#include <stdlib.h>

/*
 * How far the picture has to be turned clockwise to stand upright (0, 90, 180 or 270), from the 3x3 display matrix a
 * file carries. Phones store an upright film lying down and say so here.
 *
 * Only the two numbers that decide which way is up are read: a picture that is also mirrored from left to right
 * (some front cameras) then still stands on its feet.
 */
static inline int video_rotation_from_matrix(const int32_t matrix[9])
{
	int64_t sideways = matrix[1];
	int64_t upright = matrix[4];

	if (llabs(sideways) > llabs(upright))
		return sideways > 0 ? 90 : 270;
	return upright < 0 ? 180 : 0;
}

#endif
