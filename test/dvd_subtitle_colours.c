#include "dvd_subtitle_colours.h"

#include <assert.h>

#define CLEAR 0x00000000u
#define WIDE 40
#define HIGH 20

static uint8_t pixels[WIDE * HIGH];

// A letter stroke of colour 1, `thick` wide, with an edge of colour 2, `rim` wide, on what is clear.
static void letter(int thick, int rim)
{
	memset(pixels, 0, sizeof(pixels));
	for (int y = 0; y < HIGH; y++) {
		for (int x = 0; x < WIDE; x++) {
			const int out_x = x < 12 ? 12 - x : x >= 12 + thick ? x - 12 - thick + 1 : 0;
			const int out_y = y < 5 ? 5 - y : y >= 15 ? y - 14 : 0;
			const int out = out_x > out_y ? out_x : out_y;
			pixels[y * WIDE + x] = out == 0 ? 1 : out <= rim ? 2 : 0;
		}
	}
}

static void settle(uint32_t *palette, int own)
{
	dvd_settle_colours(palette, pixels, WIDE, WIDE, HIGH, own);
}

int main(void)
{
	static const char with[] = "size: 720x576\npalette: 000000, ffff00, 101010\n";
	static const char empty[] = "size: 720x576\npalette: 000000, 000000\n";
	static const char without[] = "size: 720x576\n";
	assert(dvd_has_palette((const uint8_t *)with, sizeof(with) - 1));
	assert(!dvd_has_palette((const uint8_t *)empty, sizeof(empty) - 1));
	assert(!dvd_has_palette((const uint8_t *)without, sizeof(without) - 1));
	assert(!dvd_has_palette(0, 0));

	// The file's own colours show: yellow letters stay yellow.
	letter(8, 1);
	uint32_t yellow[4] = {CLEAR, 0xFFFFFF00, 0xFF101010, CLEAR};
	settle(yellow, 1);
	assert(yellow[1] == 0xFFFFFF00 && yellow[2] == 0xFF101010);

	// Guessed: bold letters, far commoner than their thin edge, are white, and keep how clear they are.
	uint32_t guessed[4] = {CLEAR, 0x80333333, 0xFFBBBBBB, CLEAR};
	settle(guessed, 0);
	assert(guessed[1] == 0x80FFFFFF && guessed[2] == 0xFF000000);

	// And thin ones in a broad edge.
	letter(2, 3);
	uint32_t thin[4] = {CLEAR, 0xFF777777, 0xFF777777, CLEAR};
	settle(thin, 0);
	assert(thin[1] == 0xFFFFFFFF && thin[2] == 0xFF000000);

	// A palette that leaves nothing to read is put right too: all dark, or all one colour.
	uint32_t dark[4] = {CLEAR, 0xFF101010, 0xFF000000, CLEAR};
	settle(dark, 1);
	assert(dark[1] == 0xFFFFFFFF && dark[2] == 0xFF000000);
	uint32_t smudge[4] = {CLEAR, 0xFFFFFFFF, 0xFFF0F0F0, CLEAR};
	settle(smudge, 1);
	assert(smudge[1] == 0xFFFFFFFF && smudge[2] == 0xFF000000);

	// One white block, as health check 17 has it, is white with a palette or without.
	memset(pixels, 3, sizeof(pixels));
	uint32_t block[4] = {CLEAR, CLEAR, CLEAR, 0xFFFFFFFF};
	settle(block, 1);
	assert(block[3] == 0xFFFFFFFF);
	settle(block, 0);
	assert(block[3] == 0xFFFFFFFF);

	// Nothing to see: nothing to do.
	memset(pixels, 0, sizeof(pixels));
	uint32_t none[4] = {CLEAR, 0xFF123456, CLEAR, CLEAR};
	settle(none, 0);
	assert(none[1] == 0xFF123456);
	return 0;
}
