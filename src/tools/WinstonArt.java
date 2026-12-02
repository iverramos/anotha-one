package tools;

import java.awt.image.BufferedImage;

/**
 * Hand-composed, volume-shaded pixel art for Winston, The Last Lunar Scholar (Stage 2 secret boss),
 * adapted from the user's reference: knuckle-walking armoured gorilla scientist, charcoal-violet fur,
 * rectangular glasses, white/slate lunar armour, cyan shoulder emitter, angled thruster fins with
 * yellow cabling and a white/charcoal/olive Tesla cannon.
 */
final class WinstonArt {
    private WinstonArt() {}

    // dark -> light ramps
    static final int[] FUR      = {0xFF19141f, 0xFF29222f, 0xFF3b3245, 0xFF52465f, 0xFF6c5f7c};
    static final int[] FUR_DK   = {0xFF140f19, 0xFF221b29, 0xFF312839, 0xFF433850};
    static final int[] SKIN     = {0xFF2a2433, 0xFF3e3549, 0xFF554a63, 0xFF6f6280, 0xFF8a7d9b};
    static final int[] ARMOR    = {0xFF56657c, 0xFF8796ad, 0xFFb7c3d4, 0xFFdfe7f0, 0xFFfbfdff};
    static final int[] SLATE    = {0xFF333b4a, 0xFF4f5a6d, 0xFF73819a, 0xFF9eacc0};
    static final int[] SUIT     = {0xFF121217, 0xFF1e1e26, 0xFF2d2d38, 0xFF41414f};
    static final int[] GUN_DK   = {0xFF111217, 0xFF1f2129, 0xFF31343e, 0xFF4a4e5a};
    static final int[] OLIVE    = {0xFF3e3510, 0xFF615419, 0xFF887626, 0xFFb19d3c};
    static final int[] CHARGED  = {0xFF0e4a63, 0xFF1a86a8, 0xFF3fd0ee, 0xFFb4f6ff};
    static final int YELLOW   = 0xFFe8bb24;
    static final int YELLOW_D = 0xFF9a7410;
    static final int CYAN     = 0xFF3ad6f2;
    static final int CYAN_HI  = 0xFFa3f4ff;
    static final int WHITE    = 0xFFfbf8f3;
    static final int AMBER    = 0xFFd0782e;
    static final int AMBER_HI = 0xFFffb35c;
    static final int INK      = 0xFF0f1318;
    static final int LENS     = 0xFF1b2533;

    // =====================================================================
    // 256x64 strip: 0 idle knuckle-stance, 1 knuckle stride, 2 jet leap, 3 Tesla discharge
    // =====================================================================
    static BufferedImage buildBossStrip() {
        BufferedImage strip = new BufferedImage(256, 64, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < 4; f++) {
            BufferedImage fr = buildFrame(f);
            int[] px = fr.getRGB(0, 0, 64, 64, null, 0, 64);
            strip.setRGB(f * 64, 0, 64, 64, px, 0, 64);
        }
        return strip;
    }

    private static BufferedImage buildFrame(int f) {
        PixelCanvas c = new PixelCanvas(64, 64);
        final int[] BY = {0, -1, -7, 2};
        final int[] BX = {0, 1, 0, -1};
        int by = BY[f], bx = BX[f];
        boolean leap = f == 2, fire = f == 3;

        // --- thruster fins & pack (behind everything)
        int fin1 = c.part(SLATE, PixelCanvas.TEX_METAL);
        c.polyAt(fin1, bx, by, 9, 21, 15, 9, 22, 7, 25, 11, 19, 23);
        int fin2 = c.part(SLATE, PixelCanvas.TEX_METAL);
        c.polyAt(fin2, bx, by, 4, 30, 9, 21, 15, 22, 18, 26, 11, 32);
        int pack = c.part(SUIT);
        c.rect(pack, 13 + bx, 15 + by, 12, 15);

        // --- back leg / haunch
        int leg = c.part(SUIT);
        int legLift = leap ? -5 : 0;
        int stride = f == 1 ? -2 : 0;
        c.ellipse(leg, 31 + stride + bx, 51 + by + legLift, 6.5, 6);
        int foot = c.part(SLATE);
        c.rect(foot, 25 + stride + bx, 55 + Math.min(0, by) + legLift + (fire ? 1 : 0), 10, 4);

        // --- great armoured back hump
        int hump = c.part(ARMOR, PixelCanvas.TEX_METAL);
        c.ellipse(hump, 31 + bx, 32 + by, 15, 11);
        // hip armour plate
        int hip = c.part(ARMOR);
        c.polyAt(hip, bx, by, 18, 38, 34, 37, 38, 45, 22, 47);

        // --- shoulder pauldron with emitter (rear arm)
        int paul = c.part(ARMOR, PixelCanvas.TEX_METAL);
        c.ellipse(paul, 21 + bx, 28 + by, 8, 7);

        // rear arm reaching down onto the cannon
        int rUpper = c.part(SUIT);
        c.capsule(rUpper, 21 + bx, 33 + by, 17 + bx, 41 + by, 3.2);
        int rFore = c.part(ARMOR);
        c.capsule(rFore, 17 + bx, 41 + by, 23 + bx, 46 + by, 3.6);

        // --- Tesla cannon
        int gy = 45 + by;
        int gRear = c.part(GUN_DK);
        c.rect(gRear, 3 + bx, gy, 10, 11);
        int gBody = c.part(ARMOR, PixelCanvas.TEX_METAL);
        c.polyAt(gBody, bx, gy, 11, 1, 38, 1, 41, 4, 41, 10, 11, 10);
        int gWin = c.part(fire ? CHARGED : OLIVE);
        c.rect(gWin, 21 + bx, gy + 4, 12, 4);
        int gMuz = c.part(GUN_DK);
        c.rect(gMuz, 40 + bx, gy + 2, 6, 7);
        int gCoil = c.part(SLATE);
        c.ellipse(gCoil, 8 + bx, gy + 6, 3.2, 3.2);

        // rear fist gripping the cannon
        int rFist = c.part(FUR_DK);
        c.ellipse(rFist, 25 + bx, gy + 1, 3.5, 2.8);

        // --- chest under-suit & belly plate
        int chest = c.part(SUIT);
        c.ellipse(chest, 41 + bx, 37 + by, 8.5, 7);
        int belly = c.part(ARMOR);
        c.polyAt(belly, bx, by, 34, 39, 45, 38, 47, 45, 36, 46);

        // --- front (knuckle-walking) arm
        int fShoulder = c.part(ARMOR, PixelCanvas.TEX_METAL);
        int fUpper = c.part(SUIT);
        int fFore = c.part(ARMOR, PixelCanvas.TEX_METAL);
        int fBand = c.part(SLATE);
        int fHand = c.part(FUR_DK, PixelCanvas.TEX_GRAIN);
        int handX, handY;
        if (leap) {
            c.ellipse(fShoulder, 48 + bx, 33 + by, 6, 5);
            c.capsule(fUpper, 50 + bx, 32 + by, 55 + bx, 24 + by, 3.4);
            c.capsule(fFore, 55 + bx, 24 + by, 54 + bx, 13 + by, 4.0);
            c.rect(fBand, 50 + bx, 11 + by, 8, 2);
            handX = 54 + bx;
            handY = 8 + by;
            c.ellipse(fHand, handX, handY, 4.5, 3.5);
        } else {
            int reach = f == 1 ? 2 : (fire ? -1 : 0);
            c.ellipse(fShoulder, 48 + bx, 34 + by, 6, 5);
            c.capsule(fUpper, 50 + bx, 36 + by, 53 + reach + bx, 45 + by / 2, 3.4);
            c.capsule(fFore, 53 + reach + bx, 45 + by / 2, 55 + reach + bx, 53, 4.0);
            c.rect(fBand, 51 + reach + bx, 53, 9, 2);
            handX = 55 + reach + bx;
            handY = 57;
            c.ellipse(fHand, handX, handY, 5, 3);
        }

        // --- head
        int head = c.part(FUR, PixelCanvas.TEX_FUR);
        c.ellipse(head, 45 + bx, 22 + by, 9, 8.5);
        c.polyAt(head, bx, by, 36, 19, 38, 12, 41, 15, 44, 10, 47, 14, 50, 11, 52, 15, 54, 20);
        int brow = c.part(FUR_DK, PixelCanvas.TEX_FUR);
        c.ellipse(brow, 47 + bx, 18.5 + by, 7.5, 2.4);
        int face = c.part(SKIN);
        c.ellipse(face, 48 + bx, 22.5 + by, 6, 3);
        int muzzle = c.part(SKIN);
        c.ellipse(muzzle, 49 + bx, 27 + by, 6, 4.2);

        // ---------------- overlays (details)
        // yellow cable from pack over the shoulder
        c.ovLine(22 + bx, 15 + by, 30 + bx, 12 + by, YELLOW);
        c.ovLine(30 + bx, 12 + by, 37 + bx, 15 + by, YELLOW);
        c.ovLine(22 + bx, 16 + by, 30 + bx, 13 + by, YELLOW_D);
        // cyan shoulder emitter
        c.ovCircle(19.5 + bx, 27.5 + by, 2.6, INK);
        c.ovCircle(19.5 + bx, 27.5 + by, 1.9, CYAN);
        c.dot(19 + bx, 27 + by, WHITE);
        // armour seam rivets
        c.dot(27 + bx, 25 + by, ARMOR[0]);
        c.dot(35 + bx, 24 + by, ARMOR[0]);
        c.dot(30 + bx, 36 + by, YELLOW_D);
        // glasses
        int gx = 42 + bx, gyy = 19 + by;
        c.ovFrame(gx, gyy, 5, 4, INK);
        c.ovFrame(gx + 6, gyy, 5, 4, INK);
        c.dot(gx + 5, gyy + 1, INK);
        c.ovLine(gx - 4, gyy + 1, gx - 1, gyy + 1, INK);
        c.ovRect(gx + 1, gyy + 1, 3, 2, LENS);
        c.ovRect(gx + 7, gyy + 1, 3, 2, LENS);
        c.dot(gx + 2, gyy + 2, AMBER);
        c.dot(gx + 8, gyy + 2, AMBER);
        c.dot(gx + 1, gyy + 1, CYAN_HI);
        c.dot(gx + 7, gyy + 1, CYAN_HI);
        // nostrils & mouth
        c.dot(49 + bx, 26 + by, INK);
        c.dot(52 + bx, 26 + by, INK);
        c.ovLine(46 + bx, 29 + by, 52 + bx, 29 + by, SKIN[0]);
        c.dot(53 + bx, 28 + by, SKIN[0]);
        // cannon details
        c.ovLine(13 + bx, gy + 9, 38 + bx, gy + 9, YELLOW);
        c.ovLine(12 + bx, gy + 3, 19 + bx, gy + 3, ARMOR[1]);
        c.dot(26 + bx, gy + 5, INK);
        c.dot(27 + bx, gy + 5, INK);
        c.dot(26 + bx, gy + 6, INK);
        c.ovLine(44 + bx, gy + 4, 45 + bx, gy + 4, INK);
        c.ovLine(44 + bx, gy + 6, 45 + bx, gy + 6, INK);
        // knuckle stripes
        c.ovLine(handX - 2, handY - 1, handX - 2, handY + 1, YELLOW);
        c.ovLine(handX + 1, handY - 1, handX + 1, handY + 1, YELLOW);

        if (leap) {
            // thruster flames
            for (int i = 0; i < 12; i++) {
                int half = Math.max(0, 3 - i / 4);
                for (int dx = -half; dx <= half; dx++) {
                    int col = (i < 3 || dx == 0) ? WHITE : (i < 8 ? CYAN_HI : CYAN);
                    c.dotPost(10 + bx + dx - i / 4, 33 + by + i, col);
                    c.dotPost(5 + bx + dx - i / 4, 34 + by + i, (i % 3 == 0) ? CYAN : col);
                }
            }
        }
        if (fire) {
            // crackling Tesla arcs out of the muzzle
            int ax = 46 + bx, ay = gy + 5;
            int[] zig = {0, -2, 1, -1, 2, 0, -2, 1, 0};
            for (int i = 0; i < zig.length - 1; i++) {
                c.postLine(ax + i * 2, ay + zig[i], ax + i * 2 + 2, ay + zig[i + 1], i % 2 == 0 ? CYAN_HI : WHITE);
            }
            c.postLine(ax + 2, ay + 3, ax + 8, ay + 6, CYAN);
            c.postLine(ax + 3, ay - 3, ax + 9, ay - 6, CYAN);
            c.dotPost(ax + 16, ay, WHITE);
        }
        return c.render();
    }

    // =====================================================================
    // 128x128 bust portrait (3/4 view, faces left toward the dialogue text)
    // =====================================================================
    static BufferedImage buildPortrait() {
        PixelCanvas c = new PixelCanvas(128, 128);

        // thruster fins behind left shoulder
        int fin = c.part(SLATE, PixelCanvas.TEX_METAL);
        c.poly(fin, 4, 74, 18, 44, 30, 40, 36, 50, 22, 80);
        int fin2 = c.part(SLATE, PixelCanvas.TEX_METAL);
        c.poly(fin2, 0, 96, 6, 74, 20, 72, 24, 82, 10, 100);

        // under-suit torso
        int suit = c.part(SUIT);
        c.ellipse(suit, 66, 120, 50, 28);
        // rear pauldron + emitter
        int paulL = c.part(ARMOR, PixelCanvas.TEX_METAL);
        c.ellipse(paulL, 28, 98, 25, 21);
        // chest plate
        int chest = c.part(ARMOR, PixelCanvas.TEX_METAL);
        c.poly(chest, 40, 104, 70, 96, 98, 100, 104, 128, 34, 128);
        int chestLow = c.part(SLATE);
        c.poly(chestLow, 44, 118, 96, 116, 98, 128, 42, 128);
        // front pauldron
        int paulR = c.part(ARMOR, PixelCanvas.TEX_METAL);
        c.ellipse(paulR, 106, 106, 22, 19);

        // neck mane
        int mane = c.part(FUR, PixelCanvas.TEX_FUR);
        c.ellipse(mane, 68, 86, 28, 15);
        // cranium + fur tufts
        int head = c.part(FUR, PixelCanvas.TEX_FUR);
        c.ellipse(head, 66, 54, 30, 32);
        c.poly(head, 36, 44, 39, 26, 46, 33, 51, 18, 58, 28, 66, 14, 73, 26, 80, 17, 86, 30, 93, 26, 96, 46);
        // ear
        int ear = c.part(SKIN);
        c.ellipse(ear, 38, 60, 6, 8);
        // brow ridge
        int brow = c.part(FUR_DK, PixelCanvas.TEX_FUR);
        c.ellipse(brow, 72, 44, 25, 7);
        // facial mask around eyes
        int face = c.part(SKIN);
        c.ellipse(face, 74, 55, 21, 9);
        // muzzle
        int muzzle = c.part(SKIN);
        c.ellipse(muzzle, 78, 71, 21, 13);
        int lip = c.part(SKIN);
        c.ellipse(lip, 79, 81, 13, 4);

        // ---- overlays
        // yellow cabling from fin over the shoulder
        for (int i = 0; i < 2; i++) {
            c.ovLine(26, 52 + i, 40, 72 + i, i == 0 ? YELLOW : YELLOW_D);
            c.ovLine(40, 72 + i, 48, 92 + i, i == 0 ? YELLOW : YELLOW_D);
        }
        // shoulder emitter
        c.ovCircle(22, 96, 7.5, INK);
        c.ovCircle(22, 96, 6, 0xFF1a86a8);
        c.ovCircle(21, 95, 4.2, CYAN);
        c.ovCircle(20, 94, 2, CYAN_HI);
        c.dot(19, 93, WHITE);
        // chest core
        c.ovCircle(70, 110, 5.5, INK);
        c.ovCircle(70, 110, 4, 0xFF1a86a8);
        c.ovCircle(69, 109, 2.4, CYAN_HI);
        // armour seams and rivets
        c.ovLine(56, 100, 52, 126, ARMOR[0]);
        c.ovLine(86, 99, 90, 126, ARMOR[0]);
        int[][] rivets = {{46, 108}, {94, 106}, {100, 98}, {112, 100}, {14, 92}, {36, 86}};
        for (int[] r : rivets) { c.dot(r[0], r[1], ARMOR[0]); c.dot(r[0] - 1, r[1] - 1, WHITE); }
        c.ovRect(46, 121, 12, 2, YELLOW);
        c.ovRect(82, 121, 12, 2, YELLOW);

        // glasses: chunky rectangular frames
        c.ovRect(54, 46, 18, 12, INK);
        c.ovRect(76, 46, 19, 12, INK);
        c.ovRect(71, 49, 6, 3, INK);
        c.ovRect(42, 49, 13, 2, INK);   // temple arm to ear
        c.ovRect(56, 48, 14, 8, LENS);
        c.ovRect(78, 48, 15, 8, LENS);
        // warm amber eyes
        c.ovRect(61, 50, 5, 4, AMBER);
        c.ovRect(84, 50, 5, 4, AMBER);
        c.ovRect(62, 51, 3, 2, INK);
        c.ovRect(85, 51, 3, 2, INK);
        c.dot(61, 50, AMBER_HI);
        c.dot(84, 50, AMBER_HI);
        // lens sheen
        for (int i = 0; i < 4; i++) {
            c.dot(57 + i, 54 - i, 0xFF46607a);
            c.dot(79 + i, 54 - i, 0xFF46607a);
        }
        c.dot(57, 48, CYAN_HI);
        c.dot(58, 48, CYAN_HI);
        c.dot(79, 48, CYAN_HI);
        c.dot(80, 48, CYAN_HI);
        // nostrils
        c.ovRect(72, 66, 4, 3, INK);
        c.ovRect(82, 66, 4, 3, INK);
        c.dot(72, 65, SKIN[1]);
        c.dot(82, 65, SKIN[1]);
        // gentle mouth / smile
        c.ovLine(66, 78, 92, 78, SKIN[0]);
        c.ovLine(64, 76, 66, 78, SKIN[0]);
        c.ovLine(92, 78, 95, 75, SKIN[0]);
        c.ovLine(70, 79, 88, 79, INK);
        // brow furrow texture
        c.ovLine(60, 40, 66, 39, FUR_DK[0]);
        c.ovLine(80, 39, 88, 40, FUR_DK[0]);

        BufferedImage im = c.render(true, 14);
        return PixelCanvas.flipH(im);
    }

    // =====================================================================
    // 128x128 Moon Archive hologram terminal portrait
    // =====================================================================
    static BufferedImage buildArchivePortrait() {
        PixelCanvas c = new PixelCanvas(128, 128);
        int base = c.part(GUN_DK, PixelCanvas.TEX_METAL);
        c.poly(base, 26, 128, 34, 104, 94, 104, 102, 128);
        int deck = c.part(ARMOR, PixelCanvas.TEX_METAL);
        c.poly(deck, 30, 106, 36, 96, 92, 96, 98, 106);
        int lens = c.part(SLATE);
        c.ellipse(lens, 64, 96, 16, 4);
        int panel = c.part(SLATE);
        c.rect(panel, 40, 112, 48, 10);

        // panel lights
        for (int i = 0; i < 6; i++) c.ovRect(44 + i * 7, 115, 4, 3, i % 2 == 0 ? CYAN : YELLOW);
        c.ovLine(40, 108, 88, 108, YELLOW);

        BufferedImage im = c.render(true, 12);

        // translucent dithered holo cone + crescent moon & five stars
        for (int y = 14; y < 96; y++) {
            double t = (96 - y) / 82.0;
            int half = (int) Math.round(14 + 34 * t);
            for (int x = 64 - half; x <= 64 + half; x++) {
                if (x < 0 || x >= 128) continue;
                int bay = PixelCanvas.BAYER[y & 3][x & 3];
                boolean edge = Math.abs(x - 64) >= half - 1;
                boolean scan = (y % 4 == 0);
                if (edge) im.setRGB(x, y, 0xFF3fd0ee);
                else if (scan && bay < 10) im.setRGB(x, y, 0x6a3fd0ee);
                else if (bay < 3) im.setRGB(x, y, 0x502c9cc2);
            }
        }
        // crescent moon
        for (int y = 26; y < 76; y++) {
            for (int x = 36; x < 92; x++) {
                double d1 = Math.hypot(x - 60, y - 50), d2 = Math.hypot(x - 70, y - 45);
                if (d1 <= 20 && d2 > 17) {
                    int col = d1 > 18.5 ? 0xFFfff2b0 : ((d2 < 19.5) ? 0xFFb8901f : 0xFFf2c94c);
                    im.setRGB(x, y, col);
                } else if (d1 <= 21.5 && d2 > 16 && (d1 > 20 || d2 <= 17)) {
                    im.setRGB(x, y, INK);
                }
            }
        }
        int[][] stars = {{84, 32}, {92, 48}, {86, 66}, {40, 30}, {44, 70}};
        for (int[] s : stars) {
            int sx = s[0], sy = s[1];
            im.setRGB(sx, sy, WHITE);
            for (int k = 1; k <= 3; k++) {
                int col = k == 1 ? CYAN_HI : CYAN;
                im.setRGB(sx - k, sy, col);
                im.setRGB(sx + k, sy, col);
                im.setRGB(sx, sy - k, col);
                im.setRGB(sx, sy + k, col);
            }
        }
        return im;
    }
}
