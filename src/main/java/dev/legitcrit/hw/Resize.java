// Java 21, Resize.java, Fabric 1.21.4 (yarn), client. Pure math for dragging window edges.
package dev.legitcrit.hw;

public final class Resize {
    public static final int LEFT = 1;
    public static final int RIGHT = 2;
    public static final int TOP = 4;
    public static final int BOTTOM = 8;

    private static final float OUTER = 7;
    private static final float INNER = 3;

    public record Result(float x, float y, float scale) {
    }

    /** Which edges of the box the pointer grabs, 0 if none. */
    public static int edges(double mx, double my, float x, float y, float w, float h) {
        if (mx < x - OUTER || mx > x + w + OUTER || my < y - OUTER || my > y + h + OUTER) return 0;
        int edges = 0;
        if (mx <= x + INNER) edges |= LEFT;
        else if (mx >= x + w - INNER) edges |= RIGHT;
        if (my <= y + INNER) edges |= TOP;
        else if (my >= y + h - INNER) edges |= BOTTOM;
        return edges;
    }

    /**
     * Uniform resize: the opposite side stays in place. x, y, w, h describe the box when the drag started,
     * mx and my are the current position of the grabbed edge.
     */
    public static Result apply(int edges, double mx, double my, float x, float y, float w, float h,
                               float baseW, float baseH, float min, float max) {
        float sum = 0;
        int count = 0;
        if ((edges & (LEFT | RIGHT)) != 0) {
            sum += (float) ((edges & LEFT) != 0 ? x + w - mx : mx - x) / baseW;
            count++;
        }
        if ((edges & (TOP | BOTTOM)) != 0) {
            sum += (float) ((edges & TOP) != 0 ? y + h - my : my - y) / baseH;
            count++;
        }
        float scale = count == 0 ? w / baseW : sum / count;
        scale = Math.max(min, Math.min(Math.max(min, max), scale));
        float nw = baseW * scale;
        float nh = baseH * scale;
        float nx = (edges & LEFT) != 0 ? x + w - nw : (edges & RIGHT) != 0 ? x : x + (w - nw) / 2;
        float ny = (edges & TOP) != 0 ? y + h - nh : (edges & BOTTOM) != 0 ? y : y + (h - nh) / 2;
        return new Result(nx, ny, scale);
    }
}
