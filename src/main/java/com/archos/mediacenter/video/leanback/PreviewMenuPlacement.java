package com.archos.mediacenter.video.leanback;

/** Pure geometry: a menu occupies safe space beside its anchor, with a deliberate gap. */
public final class PreviewMenuPlacement {
    private PreviewMenuPlacement() {
    }
    public static int[] place(int width, int height, int left, int top, int right, int bottom, int screenWidth,
        int screenHeight, int margin, int gap) {
        int[][] spaces = {{right + gap, margin, screenWidth - margin, screenHeight - margin},
            {margin, margin, left - gap, screenHeight - margin},
            {margin, bottom + gap, screenWidth - margin, screenHeight - margin},
            {margin, margin, screenWidth - margin, top - gap}};
        int[] best = null;
        long bestArea = -1;
        for (int[] space : spaces) {
            int w = Math.min(width, space[2] - space[0]), h = Math.min(height, space[3] - space[1]);
            if (w <= 0 || h <= 0)
                continue;
            long area = (long) w * h;
            if (area > bestArea) {
                int x = Math.max(space[0], Math.min(left, space[2] - w));
                int y = Math.max(space[1], Math.min(top, space[3] - h));
                best = new int[] {x, y, w, h};
                bestArea = area;
            }
            if (w == width && h == height)
                break;
        }
        if (best != null && best[3] < height && width <= screenWidth - 2 * margin) {
            // #331: no side of a wide row has the room, so the menu lies over the row's right end and moves up until it
            // shows whole; only one taller than the screen scrolls.
            int whole = Math.min(height, screenHeight - 2 * margin);
            int x = Math.max(margin, Math.min(right, screenWidth - margin) - width);
            int y = Math.max(margin, Math.min(top, screenHeight - margin - whole));
            return new int[] {x, y, width, whole};
        }
        // Full-screen anchors (rare, e.g. an accessibility root) have no adjacent area.
        return best == null ? new int[] {margin, margin, Math.max(1, Math.min(width, screenWidth - 2 * margin)),
                                  Math.max(1, Math.min(height, screenHeight - 2 * margin))}
                            : best;
    }

    /**
     * R73 (owner, 11 Dec): the gap between a menu and what opened it, 24 px at 1080p, the gap the hero's More menu
     * shows; measured from what is seen, not the opener's resting frame.
     */
    public static final float GAP_DP = 12f;
    /** The focused card's white ring, drawn outside the grown artwork: 4 px at 1080p. */
    static final float RING_DP = 2f;

    /**
     * R73: the opener's frame on screen as it is seen: a focused card's artwork grows (it is scaled inside the card)
     * and its 4 px ring sits outside that, so the menu is placed from the ring, never from the card at rest.
     * Returns left, top, right, bottom.
     */
    /** The part that grows on focus: the opener itself or the first child down its first-child line (3 deep). */
    static android.view.View grownPart(android.view.View anchor) {
        android.view.View part = anchor;
        for (int depth = 0; depth < 4; depth++) {
            if (part.getScaleX() > 1.001f)
                return part;
            if (!(part instanceof android.view.ViewGroup) || ((android.view.ViewGroup) part).getChildCount() == 0)
                break;
            part = ((android.view.ViewGroup) part).getChildAt(0);
        }
        return anchor;
    }

    public static int[] visibleFrame(android.view.View anchor) {
        int[] at = new int[2];
        anchor.getLocationOnScreen(at);
        float left = at[0];
        float top = at[1];
        float right = at[0] + anchor.getWidth();
        float bottom = at[1] + anchor.getHeight();
        android.view.View grown = grownPart(anchor);
        float scale = grown.getScaleX();
        if (scale > 1.001f) {
            int[] child = new int[2];
            grown.getLocationOnScreen(child);
            float w = grown.getWidth() * grown.getScaleX();
            float h = grown.getHeight() * grown.getScaleY();
            float ring = RING_DP * anchor.getResources().getDisplayMetrics().density;
            left = Math.min(left, child[0] - ring);
            top = Math.min(top, child[1] - ring);
            right = Math.max(right, child[0] + w + ring);
            bottom = Math.max(bottom, child[1] + h + ring);
        }
        return new int[] {Math.round(left), Math.round(top), Math.round(right), Math.round(bottom)};
    }
}
