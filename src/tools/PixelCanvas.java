package tools;

import java.awt.Polygon;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Material / volume based pixel-art canvas.
 * Shapes are painted as "parts" (each with its own dark->light colour ramp). On render every part is
 * auto-shaded as a rounded volume lit from the top-left (Bayer-dithered ramp steps, bevel highlights,
 * dark seams where parts meet), then wrapped in a crisp 1px dark outline. Detail pixels (eyes, glints,
 * cables, emitters) are layered on top as overlays.
 */
final class PixelCanvas {
    static final int[][] BAYER = {
            {0, 8, 2, 10},
            {12, 4, 14, 6},
            {3, 11, 1, 9},
            {15, 7, 13, 5}
    };
    static final int TEX_NONE = 0;
    static final int TEX_GRAIN = 1;
    static final int TEX_FUR = 2;
    static final int TEX_METAL = 3;

    final int w, h;
    private final int[] part;
    private final int[] pre;
    private final int[] post;
    private final List<int[]> ramps = new ArrayList<>();
    private final List<Integer> textures = new ArrayList<>();
    int outline = 0xFF0f1318;

    PixelCanvas(int w, int h) {
        this.w = w;
        this.h = h;
        this.part = new int[w * h];
        this.pre = new int[w * h];
        this.post = new int[w * h];
    }

    int part(int[] ramp) { return part(ramp, TEX_NONE); }

    int part(int[] ramp, int texture) {
        ramps.add(ramp);
        textures.add(texture);
        return ramps.size();
    }

    private void set(int p, int x, int y) {
        if (x >= 0 && y >= 0 && x < w && y < h) part[y * w + x] = p;
    }

    int get(int x, int y) {
        if (x < 0 || y < 0 || x >= w || y >= h) return 0;
        return part[y * w + x];
    }

    // ---------------------------------------------------------------- shapes
    void ellipse(int p, double cx, double cy, double rx, double ry) {
        if (rx <= 0 || ry <= 0) return;
        int x0 = (int) Math.floor(cx - rx - 1), x1 = (int) Math.ceil(cx + rx + 1);
        int y0 = (int) Math.floor(cy - ry - 1), y1 = (int) Math.ceil(cy + ry + 1);
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                double nx = (x + 0.5 - cx) / rx, ny = (y + 0.5 - cy) / ry;
                if (nx * nx + ny * ny <= 1.0) set(p, x, y);
            }
        }
    }

    void poly(int p, int... xy) {
        Polygon pg = new Polygon();
        for (int i = 0; i + 1 < xy.length; i += 2) pg.addPoint(xy[i], xy[i + 1]);
        java.awt.Rectangle b = pg.getBounds();
        for (int y = b.y - 1; y <= b.y + b.height + 1; y++) {
            for (int x = b.x - 1; x <= b.x + b.width + 1; x++) {
                if (pg.contains(x + 0.5, y + 0.5)) set(p, x, y);
            }
        }
    }

    /** Polygon translated by (dx, dy). */
    void polyAt(int p, int dx, int dy, int... xy) {
        int[] t = new int[xy.length];
        for (int i = 0; i + 1 < xy.length; i += 2) {
            t[i] = xy[i] + dx;
            t[i + 1] = xy[i + 1] + dy;
        }
        poly(p, t);
    }

    void rect(int p, int x, int y, int rw, int rh) {
        for (int yy = y; yy < y + rh; yy++) for (int xx = x; xx < x + rw; xx++) set(p, xx, yy);
    }

    void capsule(int p, double x0, double y0, double x1, double y1, double r) {
        int minX = (int) Math.floor(Math.min(x0, x1) - r - 1), maxX = (int) Math.ceil(Math.max(x0, x1) + r + 1);
        int minY = (int) Math.floor(Math.min(y0, y1) - r - 1), maxY = (int) Math.ceil(Math.max(y0, y1) + r + 1);
        double vx = x1 - x0, vy = y1 - y0;
        double len2 = vx * vx + vy * vy;
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                double px = x + 0.5 - x0, py = y + 0.5 - y0;
                double t = len2 < 1e-9 ? 0 : Math.max(0, Math.min(1, (px * vx + py * vy) / len2));
                double dx = px - vx * t, dy = py - vy * t;
                if (dx * dx + dy * dy <= r * r) set(p, x, y);
            }
        }
    }

    // ---------------------------------------------------------------- overlays
    void dot(int x, int y, int c) { if (x >= 0 && y >= 0 && x < w && y < h) pre[y * w + x] = c; }

    void dotPost(int x, int y, int c) { if (x >= 0 && y >= 0 && x < w && y < h) post[y * w + x] = c; }

    void ovRect(int x, int y, int rw, int rh, int c) {
        for (int yy = y; yy < y + rh; yy++) for (int xx = x; xx < x + rw; xx++) dot(xx, yy, c);
    }

    void ovFrame(int x, int y, int rw, int rh, int c) {
        for (int i = 0; i < rw; i++) { dot(x + i, y, c); dot(x + i, y + rh - 1, c); }
        for (int i = 0; i < rh; i++) { dot(x, y + i, c); dot(x + rw - 1, y + i, c); }
    }

    void ovLine(int x0, int y0, int x1, int y1, int c) { line(x0, y0, x1, y1, c, false); }

    void postLine(int x0, int y0, int x1, int y1, int c) { line(x0, y0, x1, y1, c, true); }

    private void line(int x0, int y0, int x1, int y1, int c, boolean isPost) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= steps; i++) {
            int px = (int) Math.round(x0 + (x1 - x0) * (steps == 0 ? 0 : i / (double) steps));
            int py = (int) Math.round(y0 + (y1 - y0) * (steps == 0 ? 0 : i / (double) steps));
            if (isPost) dotPost(px, py, c); else dot(px, py, c);
        }
    }

    void ovCircle(double cx, double cy, double r, int c) {
        for (int y = (int) Math.floor(cy - r - 1); y <= Math.ceil(cy + r + 1); y++) {
            for (int x = (int) Math.floor(cx - r - 1); x <= Math.ceil(cx + r + 1); x++) {
                double dx = x + 0.5 - cx, dy = y + 0.5 - cy;
                if (dx * dx + dy * dy <= r * r) dot(x, y, c);
            }
        }
    }

    // ---------------------------------------------------------------- render
    private int dist(int x, int y, int dx, int dy, int p, int cap) {
        for (int s = 1; s < cap; s++) {
            if (get(x + dx * s, y + dy * s) != p) return s;
        }
        return cap;
    }

    static int hash(int x, int y) {
        int hh = x * 374761393 + y * 668265263;
        hh = (hh ^ (hh >>> 13)) * 1274126177;
        return (hh ^ (hh >>> 16)) & 0x7fffffff;
    }

    BufferedImage render() { return render(true, 10); }

    BufferedImage render(boolean seams, int cap) {
        BufferedImage im = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int[] out = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int p = part[y * w + x];
                if (p == 0) continue;
                int[] ramp = ramps.get(p - 1);
                int n = ramp.length;
                int dU = dist(x, y, 0, -1, p, cap), dD = dist(x, y, 0, 1, p, cap);
                int dL = dist(x, y, -1, 0, p, cap), dR = dist(x, y, 1, 0, p, cap);
                double tv = dD / (double) (dU + dD);
                double th = dR / (double) (dL + dR);
                double v = 0.68 * tv + 0.32 * th;
                if (dU == 1) v += 0.16;
                if (dL == 1) v += 0.05;
                if (dD == 1) v -= 0.16;
                if (dR == 1) v -= 0.05;
                double idx = v * (n - 1) + (BAYER[y & 3][x & 3] / 16.0 - 0.47) * 0.85;
                int tex = textures.get(p - 1);
                if (tex == TEX_GRAIN) {
                    int hs = hash(x, y);
                    if (hs % 7 == 0) idx -= 0.9; else if (hs % 13 == 0) idx += 0.8;
                } else if (tex == TEX_FUR) {
                    int jitter = hash(x / 2, y / 3) % 3;
                    int m = (x * 2 + y + jitter) % 9;
                    if (m == 0) idx -= 0.75;
                    else if (m == 4 && v > 0.55) idx += 0.6;
                } else if (tex == TEX_METAL) {
                    // crisp specular band near the lit edge
                    if (dU == 2 && dL > 1 && dR > 2) idx += 0.6;
                }
                int k = (int) Math.round(idx);
                if (k < 0) k = 0;
                if (k > n - 1) k = n - 1;
                if (seams) {
                    int pd = get(x, y + 1), pr = get(x + 1, y);
                    if ((pd != 0 && pd != p) || (pr != 0 && pr != p)) k = 0;
                }
                out[y * w + x] = ramp[k];
            }
        }
        for (int i = 0; i < out.length; i++) if (pre[i] != 0) out[i] = pre[i];
        int[] fin = out.clone();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (out[y * w + x] != 0) continue;
                boolean adj = (x > 0 && out[y * w + x - 1] != 0) || (x < w - 1 && out[y * w + x + 1] != 0)
                        || (y > 0 && out[(y - 1) * w + x] != 0) || (y < h - 1 && out[(y + 1) * w + x] != 0);
                if (adj) fin[y * w + x] = outline;
            }
        }
        for (int i = 0; i < fin.length; i++) if (post[i] != 0) fin[i] = post[i];
        im.setRGB(0, 0, w, h, fin, 0, w);
        return im;
    }

    static BufferedImage flipH(BufferedImage src) {
        int w = src.getWidth(), h = src.getHeight();
        BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) o.setRGB(w - 1 - x, y, src.getRGB(x, y));
        return o;
    }
}
