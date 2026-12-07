package me.fix.xmas;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure-JDK voxel builder: turns a 64x64 Minecraft skin into a list of coloured boxes
 * (greedy-meshed per face) in "skin pixel" units. Model faces +Z, x+ = Santa's left, y+ = up.
 * Feet at y=0, head top at y=32.
 */
final class SantaModel {
    record Box(float x, float y, float z, float w, float h, float d, String mat) {}

    static final String[] NAMES = {
        "WHITE_CONCRETE","ORANGE_CONCRETE","MAGENTA_CONCRETE","LIGHT_BLUE_CONCRETE","YELLOW_CONCRETE","LIME_CONCRETE",
        "PINK_CONCRETE","GRAY_CONCRETE","LIGHT_GRAY_CONCRETE","CYAN_CONCRETE","PURPLE_CONCRETE","BLUE_CONCRETE",
        "BROWN_CONCRETE","GREEN_CONCRETE","RED_CONCRETE","BLACK_CONCRETE","SNOW_BLOCK","RED_WOOL","GOLD_BLOCK",
        "ORANGE_TERRACOTTA","WHITE_TERRACOTTA","PINK_TERRACOTTA","REDSTONE_BLOCK","BROWN_WOOL","BLACK_WOOL","LIGHT_GRAY_WOOL","TERRACOTTA"
    };
    static final int[][] RGB = {
        {207,213,214},{224,97,0},{169,48,159},{36,137,199},{240,175,21},{94,168,24},
        {213,101,142},{54,57,61},{125,125,115},{21,119,136},{100,31,156},{45,47,143},
        {96,60,32},{73,91,36},{142,33,33},{8,10,15},{249,254,254},{160,39,34},{246,208,61},
        {161,83,37},{209,178,161},{161,78,78},{171,27,9},{114,71,40},{20,21,25},{142,142,134},{152,94,67}
    };

    static int nearest(int r, int g, int b) {
        int best = 0; double bd = Double.MAX_VALUE;
        for (int i = 0; i < RGB.length; i++) {
            double rm = (r + RGB[i][0]) / 2.0;
            double dr = r - RGB[i][0], dg = g - RGB[i][1], db = b - RGB[i][2];
            double d = (2 + rm / 256) * dr * dr + 4 * dg * dg + (2 + (255 - rm) / 256) * db * db;
            if (d < bd) { bd = d; best = i; }
        }
        return best;
    }

    // part: cx, y0, w, h, d, baseU, baseV, overU, overV
    private static final int[][] PARTS = {
        {0, 24, 8, 8, 8, 0, 0, 32, 0},      // head
        {0, 12, 8, 12, 4, 16, 16, 16, 32},  // body
        {-6, 12, 4, 12, 4, 40, 16, 40, 32}, // right arm (x-)
        {6, 12, 4, 12, 4, 32, 48, 48, 48},  // left arm
        {-2, 0, 4, 12, 4, 0, 16, 0, 32},    // right leg
        {2, 0, 4, 12, 4, 16, 48, 0, 48},    // left leg
    };

    static List<Box> build(BufferedImage skin) {
        List<Box> out = new ArrayList<>();
        for (int[] p : PARTS) {
            int cx = p[0], y0 = p[1], w = p[2], h = p[3], d = p[4];
            int[][] base = new int[64][64], over = new int[64][64];
            for (int x = 0; x < 64; x++) for (int y = 0; y < 64; y++) {
                base[x][y] = idx(skin, x, y);
                over[x][y] = idx(skin, x, y);
            }
            // core
            Map<Integer, Integer> count = new HashMap<>();
            float h2 = 0.5f;
            for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
                int c = base[p[5] + d + i][p[6] + d + j];
                if (c >= 0) count.merge(c, 1, Integer::sum);
            }
            int core = count.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(17);
            out.add(new Box(cx - w / 2f + h2, y0 + h2, -d / 2f + h2, w - 1, h - 1, d - 1, NAMES[core]));
            for (int layer = 0; layer < 2; layer++) {
                int u0 = layer == 0 ? p[5] : p[7], v0 = layer == 0 ? p[6] : p[8];
                float ytop = y0 + h;
                // face: u,v,dimI,dimJ, origin, di, dj, n
                face(out, skin, layer, u0 + d, v0 + d, w, h, new float[]{cx - w / 2f, ytop, d / 2f}, new float[]{1, 0, 0}, new float[]{0, -1, 0}, new float[]{0, 0, 1}, p, layer == 1 ? over : null);
                face(out, skin, layer, u0 + d + w + d, v0 + d, w, h, new float[]{cx + w / 2f, ytop, -d / 2f}, new float[]{-1, 0, 0}, new float[]{0, -1, 0}, new float[]{0, 0, -1}, p, null);
                face(out, skin, layer, u0, v0 + d, d, h, new float[]{cx - w / 2f, ytop, -d / 2f}, new float[]{0, 0, 1}, new float[]{0, -1, 0}, new float[]{-1, 0, 0}, p, null);
                face(out, skin, layer, u0 + d + w, v0 + d, d, h, new float[]{cx + w / 2f, ytop, d / 2f}, new float[]{0, 0, -1}, new float[]{0, -1, 0}, new float[]{1, 0, 0}, p, null);
                face(out, skin, layer, u0 + d, v0, w, d, new float[]{cx - w / 2f, ytop, -d / 2f}, new float[]{1, 0, 0}, new float[]{0, 0, 1}, new float[]{0, 1, 0}, p, null);
                face(out, skin, layer, u0 + d + w, v0, w, d, new float[]{cx - w / 2f, y0, d / 2f}, new float[]{1, 0, 0}, new float[]{0, 0, -1}, new float[]{0, -1, 0}, p, null);
            }
        }
        return out;
    }

    private static int idx(BufferedImage s, int x, int y) {
        int argb = s.getRGB(x, y);
        if (((argb >>> 24) & 0xff) < 128) return -1;
        return nearest((argb >> 16) & 0xff, (argb >> 8) & 0xff, argb & 0xff);
    }

    private static void face(List<Box> out, BufferedImage skin, int layer, int u, int v, int wi, int hj,
                             float[] o, float[] di, float[] dj, float[] n, int[] part, int[][] unused) {
        int[][] g = new int[wi][hj];
        for (int i = 0; i < wi; i++) for (int j = 0; j < hj; j++) g[i][j] = idx(skin, u + i, v + j);
        // base layer: skip pixels covered by the overlay
        if (layer == 0) {
            int ou = overlayU(part, u, v), ov = overlayV(part, u, v);
            for (int i = 0; i < wi; i++) for (int j = 0; j < hj; j++)
                if (idx(skin, ou + i, ov + j) >= 0) g[i][j] = -1;
        }
        boolean[][] used = new boolean[wi][hj];
        for (int j = 0; j < hj; j++) for (int i = 0; i < wi; i++) {
            if (g[i][j] < 0 || used[i][j]) continue;
            int c = g[i][j], w = 1;
            while (i + w < wi && !used[i + w][j] && g[i + w][j] == c) w++;
            int h = 1;
            outer:
            while (j + h < hj) {
                for (int k = 0; k < w; k++) if (used[i + k][j + h] || g[i + k][j + h] != c) break outer;
                h++;
            }
            for (int a = 0; a < w; a++) for (int b = 0; b < h; b++) used[i + a][j + b] = true;
            float[] p0 = pt(o, di, dj, i, j), p1 = pt(o, di, dj, i + w, j + h);
            float[] mn = new float[3], mx = new float[3];
            for (int k = 0; k < 3; k++) {
                mn[k] = Math.min(p0[k], p1[k]); mx[k] = Math.max(p0[k], p1[k]);
                if (n[k] != 0) {
                    float s = p0[k], t = s + (layer == 0 ? -0.5f : 0.5f) * n[k];
                    mn[k] = Math.min(s, t); mx[k] = Math.max(s, t);
                }
            }
            out.add(new Box(mn[0], mn[1], mn[2], mx[0] - mn[0], mx[1] - mn[1], mx[2] - mn[2], NAMES[c]));
        }
    }

    private static float[] pt(float[] o, float[] di, float[] dj, int i, int j) {
        return new float[]{o[0] + di[0] * i + dj[0] * j, o[1] + di[1] * i + dj[1] * j, o[2] + di[2] * i + dj[2] * j};
    }

    /** Given a base-layer face origin (u,v), find the same face's overlay origin. */
    private static int overlayU(int[] p, int u, int v) { return u - p[5] + p[7]; }
    private static int overlayV(int[] p, int u, int v) { return v - p[6] + p[8]; }
}
