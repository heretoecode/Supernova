#ifndef DVD_SUBTITLE_COLOURS_H
#define DVD_SUBTITLE_COLOURS_H

// The colours of a DVD picture subtitle (Supernova #412). It has four, each a place in the disc's palette.
// The file's own are right when it brought a palette and its letters can be read on a dark scene. Without one, FFmpeg
// guesses, so the outline is painted black and the letters white. The outline is the colour that touches what is clear:
// it isn't the commonest, as letters in bold or with a thin edge have more of their own colour than of the edge's.

#include <stdint.h>
#include <string.h>

#define DVD_COLOURS 4
#define DVD_LIGHT_ENOUGH 110 // of 255: letters darker than this can't be read on a dark scene

// Whether a track's init data has a "palette:" line with colours in it. `extra` may lack its NUL.
static inline int dvd_has_palette(const uint8_t *extra, int n)
{
	static const char name[] = "palette:";
	const int length = (int)sizeof(name) - 1;
	for (int i = 0; extra && i + length < n; i++) {
		if ((i == 0 || extra[i - 1] == '\n') && !memcmp(extra + i, name, (size_t)length)) {
			for (int j = i + length; j < n && extra[j] != '\n' && extra[j] != '\r'; j++) {
				if (extra[j] != ' ' && extra[j] != ',' && extra[j] != '0' && extra[j] != 0)
					return 1;
			}
			return 0;
		}
	}
	return 0;
}

static inline int dvd_lightness(uint32_t colour)
{
	return (int)((((colour >> 16) & 0xFF) * 299 + ((colour >> 8) & 0xFF) * 587 + (colour & 0xFF) * 114) / 1000);
}

static inline int dvd_clear(const uint32_t *palette, const uint8_t *pixels, int stride, int w, int h, int x, int y)
{
	return x < 0 || y < 0 || x >= w || y >= h || !(palette[pixels[y * stride + x] & 3] >> 24);
}

// Repaints the palette (0xAARRGGBB) where it must be; each colour keeps its own alpha.
static inline void dvd_settle_colours(uint32_t *palette, const uint8_t *pixels, int stride, int w, int h, int own)
{
	int used[DVD_COLOURS] = {0}, edge[DVD_COLOURS] = {0};
	for (int y = 0; y < h; y++) {
		for (int x = 0; x < w; x++) {
			const int colour = pixels[y * stride + x] & 3;
			if (!(palette[colour] >> 24))
				continue;
			used[colour]++;
			if (dvd_clear(palette, pixels, stride, w, h, x - 1, y) || dvd_clear(palette, pixels, stride, w, h, x + 1, y)
				|| dvd_clear(palette, pixels, stride, w, h, x, y - 1) || dvd_clear(palette, pixels, stride, w, h, x, y + 1))
				edge[colour]++;
		}
	}

	int seen = 0, outline = -1, lightest = 0, darkest = 255;
	for (int c = 0; c < DVD_COLOURS; c++) {
		if (!used[c])
			continue;
		seen++;
		if (outline < 0 || edge[c] > edge[outline])
			outline = c;
		const int light = dvd_lightness(palette[c]);
		if (light > lightest)
			lightest = light;
		if (light < darkest)
			darkest = light;
	}
	// Letters and outline of one colour are a smudge, whatever the file says.
	if (!seen || (own && lightest >= DVD_LIGHT_ENOUGH && (seen == 1 || lightest - darkest >= 40)))
		return;
	for (int c = 0; c < DVD_COLOURS; c++) {
		if (used[c])
			palette[c] = (palette[c] & 0xFF000000) | (seen > 1 && c == outline ? 0 : 0x00FFFFFF);
	}
}

#endif
