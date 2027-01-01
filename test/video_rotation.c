#include <stdio.h>

#include "video_rotation.h"

#define ONE 0x10000
#define W 0x40000000

static int failures;

static void expect(const char *what, int wanted, int a, int b, int c, int d)
{
	const int32_t matrix[9] = { a, b, 0, c, d, 0, 0, 0, W };
	int got = video_rotation_from_matrix(matrix);

	if (got != wanted) {
		printf("%s: %d, not %d\n", what, got, wanted);
		failures++;
	}
}

int main(void)
{
	expect("as filmed", 0, ONE, 0, 0, ONE);
	// What a phone held upright writes, and what ffmpeg writes for -display_rotation 270, 90 and 180.
	expect("phone upright", 90, 0, ONE, -ONE, 0);
	expect("the other way round", 270, 0, -ONE, ONE, 0);
	expect("upside down", 180, -ONE, 0, 0, -ONE);
	expect("mirrored only", 0, -ONE, 0, 0, ONE);
	expect("upright and mirrored", 90, 0, ONE, ONE, 0);
	expect("not quite a quarter turn", 90, 200, ONE, -ONE, 200);
	expect("smallest number there is", 270, 0, INT32_MIN, ONE, 0);
	expect("nothing in it", 0, 0, 0, 0, 0);
	return failures != 0;
}
