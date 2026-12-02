package tools;

import java.awt.image.BufferedImage;

/**
 * Hand-composed, volume-shaded 8-frame (512x64) sprite sheets for all 6 main Dungeons Descent bosses
 * plus dedicated 128x128 bust portraits for Mother Veyra (Stage 3) and Nymara (Stage 6).
 * Every frame aligns feet cleanly near y=58..60 inside its 64x64 cell with crisp 1px #0f1318 outlines.
 */
final class BossArt {
    private BossArt() {}

    static final int[] IRON      = {0xFF222733, 0xFF394254, 0xFF56647d, 0xFF8191ad, 0xFFb5c4db};
    static final int[] SILVER    = {0xFF4b566b, 0xFF72819c, 0xFF9fb0cc, 0xFFcedaeb, 0xFFf4f8ff};
    static final int[] CRIMSON   = {0xFF4a0d16, 0xFF7a1724, 0xFFad2434, 0xFFd93b4b, 0xFFff7885};
    static final int[] GOLD      = {0xFF5e3d0e, 0xFF966316, 0xFFcc8c22, 0xFFf7b92c, 0xFFfff090};
    static final int[] BRASS     = {0xFF4a3110, 0xFF78511a, 0xFFa87528, 0xFFd9a13b, 0xFFffe07d};
    static final int[] VERDIGRIS = {0xFF153636, 0xFF215452, 0xFF327873, 0xFF4ba39a, 0xFF7bd4c8};
    static final int[] ASH_ROBE  = {0xFF1c1a24, 0xFF2f2b3b, 0xFF494359, 0xFF69617d, 0xFF8c83a3};
    static final int[] VIOLET    = {0xFF270d3b, 0xFF48196b, 0xFF742aa8, 0xFFad47f0, 0xFFe294ff};
    static final int[] PARCHMENT = {0xFF7a6f5e, 0xFFa69985, 0xFFcfc4b0, 0xFFede5d5, 0xFFfcf9f0};
    static final int[] SKIN_PALE = {0xFF6b626e, 0xFF948996, 0xFFbfb3bf, 0xFFe3d8e3, 0xFFf7eff7};
    static final int[] WATER     = {0xFF0e4a63, 0xFF1985a8, 0xFF3ad6f2, 0xFFa3f4ff};
    static final int[] FIRE      = {0xFF8a1c0e, 0xFFcf4618, 0xFFfa9828, 0xFFfcf077};
    static final int[] BONE      = {0xFF524b3f, 0xFF807665, 0xFFb5a996, 0xFFe6dac5, 0xFFfbf4e6};

    static final int INK   = 0xFF0f1318;
    static final int WHITE = 0xFFfbf8f3;
    static final int CYAN  = 0xFF3ad6f2;
    static final int GLOW_F = 0xFFfaab2a;

    private static void blitFrame(BufferedImage strip, int idx, BufferedImage fr) {
        int[] px = fr.getRGB(0, 0, 64, 64, null, 0, 64);
        strip.setRGB(idx * 64, 0, 64, 64, px, 0, 64);
    }

    /** Plots a crisp 1px hollow circle (optionally skipping a top-right fracture gap). */
    private static void drawRing(PixelCanvas c, double cx, double cy, double r, int color, boolean post) {
        drawRing(c, cx, cy, r, color, post, false);
    }

    private static void drawRing(PixelCanvas c, double cx, double cy, double r, int color,
                                 boolean post, boolean brokenTopRight) {
        int minX = (int) Math.floor(cx - r - 1), maxX = (int) Math.ceil(cx + r + 1);
        int minY = (int) Math.floor(cy - r - 1), maxY = (int) Math.ceil(cy + r + 1);
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                double dx = x + 0.5 - cx, dy = y + 0.5 - cy;
                double d = Math.hypot(dx, dy);
                if (Math.abs(d - r) <= 0.65) {
                    if (brokenTopRight && dx > r * 0.25 && dy < -r * 0.25) continue;
                    if (post) c.dotPost(x, y, color); else c.dot(x, y, color);
                }
            }
        }
    }

    // =========================================================================
    // 1. STAGE 1: GARRAN, THE HOLLOW STANDARD (512x64, 8 frames)
    // 0-1 idle, 2-3 shield march, 4 windup, 5 strike, 6 plant standard, 7 stagger
    // =========================================================================
    static BufferedImage buildGarranStrip() {
        BufferedImage strip = new BufferedImage(512, 64, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < 8; f++) {
            PixelCanvas c = new PixelCanvas(64, 64);
            int by = (f == 1 || f == 3) ? -1 : (f == 4 ? -2 : (f == 7 ? 5 : 0));
            int step = (f == 2) ? 3 : ((f == 3) ? -3 : 0);

            // Tattered crimson war-cloak behind back
            int cloak = c.part(CRIMSON);
            c.polyAt(cloak, 0, by, 14, 18, 28, 18, 22, 54, 10, 54);

            // Back war-standard pole when not planting
            if (f != 6) {
                int pole = c.part(BRASS);
                c.rect(pole, 18, 8 + by, 2, 42);
                int flag = c.part(CRIMSON);
                c.polyAt(flag, 0, by, 6, 10, 19, 9, 19, 24, 9, 22);
            }

            // Heavy greaves (feet anchored near y=59)
            int lLeg = c.part(IRON, PixelCanvas.TEX_METAL);
            c.capsule(lLeg, 24, 39 + by, 23 - step, 56, 3.5);
            int rLeg = c.part(IRON, PixelCanvas.TEX_METAL);
            c.capsule(rLeg, 35, 39 + by, 37 + step, 56, 3.5);
            int boot = c.part(SILVER);
            c.rect(boot, 19 - step, 55, 8, 4);
            c.rect(boot, 33 + step, 55, 8, 4);

            // Waist tabard & breastplate
            int tabard = c.part(CRIMSON);
            c.polyAt(tabard, 0, by, 25, 36, 36, 36, 39, 49, 23, 49);
            int chest = c.part(IRON, PixelCanvas.TEX_METAL);
            c.ellipse(chest, 31, 27 + by, 9, 9);
            int paulL = c.part(SILVER, PixelCanvas.TEX_METAL);
            c.ellipse(paulL, 21, 21 + by, 6, 5);
            int paulR = c.part(SILVER, PixelCanvas.TEX_METAL);
            c.ellipse(paulR, 40, 21 + by, 6, 5);

            // Horned Commander Sallet Helm
            int helm = c.part(IRON, PixelCanvas.TEX_METAL);
            c.ellipse(helm, 31, 13 + by, 7, 7);
            int crest = c.part(GOLD, PixelCanvas.TEX_METAL);
            c.polyAt(crest, 0, by, 25, 8, 31, 4, 37, 8);
            int hL = c.part(BONE);
            c.polyAt(hL, 0, by, 25, 10, 20, 4, 24, 12);
            int hR = c.part(BONE);
            c.polyAt(hR, 0, by, 37, 10, 42, 4, 38, 12);

            // Tower Shield (prominent forward on 2-3 march, angled on strike/stagger)
            if (f == 2 || f == 3 || f == 0 || f == 1) {
                int sx = (f == 2 || f == 3) ? 39 : 36;
                int sh = c.part(IRON, PixelCanvas.TEX_METAL);
                c.polyAt(sh, sx, 20 + by, 0, 0, 12, 2, 11, 24, 5, 30, 0, 24);
                int shTrim = c.part(GOLD);
                c.rect(shTrim, sx + 4, 24 + by, 3, 18);
            }

            // Halberd / Standard planting action
            int halberd = c.part(SILVER, PixelCanvas.TEX_METAL);
            if (f == 4) {
                c.polyAt(halberd, 0, by, 26, 2, 42, 2, 45, 11, 24, 11);
                c.ovLine(28, 12 + by, 41, 24 + by, BRASS[2]);
            } else if (f == 5) {
                c.polyAt(halberd, 0, by, 44, 26, 61, 28, 56, 40, 42, 36);
                c.ovLine(32, 28 + by, 54, 31 + by, BRASS[2]);
            } else if (f == 6) {
                int stPole = c.part(GOLD);
                c.rect(stPole, 47, 12, 3, 47);
                int stBanner = c.part(CRIMSON);
                c.poly(stBanner, 50, 14, 62, 16, 60, 32, 50, 30);
            } else {
                c.polyAt(halberd, 0, by, 48, 8, 56, 13, 52, 20, 46, 17);
                c.ovLine(46, 15 + by, 46, 56, BRASS[2]);
            }

            // Crimson visor glow + standard emblem
            c.ovRect(27, 13 + by, 9, 3, INK);
            c.ovRect(28, 14 + by, 2, 1, GLOW_F);
            c.ovRect(33, 14 + by, 2, 1, GLOW_F);
            blitFrame(strip, f, c.render());
        }
        return strip;
    }

    // =========================================================================
    // 2. STAGE 3: MOTHER VEYRA, THE ASHEN MATRIARCH (512x64, 8 frames)
    // =========================================================================
    static BufferedImage buildVeyraStrip() {
        BufferedImage strip = new BufferedImage(512, 64, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < 8; f++) {
            PixelCanvas c = new PixelCanvas(64, 64);
            int by = (f == 1 || f == 3) ? -2 : (f == 6 ? -4 : (f == 7 ? 4 : 0));

            // Trailing tattered ash shawl & mourning skirt
            int skirt = c.part(ASH_ROBE);
            c.polyAt(skirt, 0, by, 21, 24, 41, 24, 47, 56, 36, 53, 31, 58, 25, 53, 15, 57);
            int stole = c.part(VIOLET);
            c.polyAt(stole, 0, by, 27, 25, 35, 25, 37, 52, 25, 52);

            // Flowing cowl & veil shoulders
            int shawl = c.part(ASH_ROBE);
            c.ellipse(shawl, 31, 23 + by, 12, 6);
            int cowl = c.part(ASH_ROBE);
            c.ellipse(cowl, 31, 13 + by, 8, 8);
            c.polyAt(cowl, 0, by, 25, 8, 31, 3, 37, 8);
            int face = c.part(SKIN_PALE);
            c.ellipse(face, 32, 14 + by, 4, 5);

            // Mourning Scythe
            int blade = c.part(SILVER, PixelCanvas.TEX_METAL);
            if (f == 4) {
                c.polyAt(blade, 0, by, 30, 4, 48, 8, 42, 15, 28, 12);
                c.ovLine(24, 34 + by, 40, 10 + by, ASH_ROBE[2]);
            } else if (f == 5) {
                c.polyAt(blade, 0, by, 42, 22, 61, 30, 50, 42, 38, 33);
                c.ovLine(22, 26 + by, 52, 30 + by, ASH_ROBE[2]);
            } else {
                c.polyAt(blade, 0, by, 12, 8, 24, 4, 21, 14, 14, 15);
                c.ovLine(18, 10 + by, 16, 56, ASH_ROBE[2]);
            }

            // Hanging Brass Hearth-Lantern in right hand
            int lx = (f == 4 || f == 6) ? 48 : 44;
            int ly = (f == 4 || f == 6) ? 20 + by : 32 + by;
            int lantern = c.part(GOLD);
            c.rect(lantern, lx - 3, ly, 6, 9);
            c.ovLine(39, 25 + by, lx, ly, GOLD[1]);
            c.ovRect(lx - 1, ly + 2, 2, 5, GLOW_F);
            c.dotPost(lx, ly + 4, WHITE);

            // Glowing amethyst sorrow eyes
            c.dotPost(31, 13 + by, VIOLET[4]);
            c.dotPost(34, 13 + by, VIOLET[4]);
            blitFrame(strip, f, c.render());
        }
        return strip;
    }

    // =========================================================================
    // 3. STAGE 5: ORDRIK, THE BRASS PENITENT (512x64, 8 frames)
    // =========================================================================
    static BufferedImage buildOrdrikStrip() {
        BufferedImage strip = new BufferedImage(512, 64, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < 8; f++) {
            PixelCanvas c = new PixelCanvas(64, 64);
            int by = (f == 1 || f == 3) ? -1 : (f == 7 ? 4 : 0);
            int step = (f == 2) ? 3 : ((f == 3) ? -3 : 0);

            // Twin angled Brass Smokestacks with riveted caps
            int stackL = c.part(IRON, PixelCanvas.TEX_METAL);
            c.polyAt(stackL, 0, by, 12, 6, 17, 6, 22, 22, 16, 22);
            int stackR = c.part(IRON, PixelCanvas.TEX_METAL);
            c.polyAt(stackR, 0, by, 45, 6, 50, 6, 46, 22, 40, 22);
            int cap = c.part(BRASS, PixelCanvas.TEX_METAL);
            c.rect(cap, 11, 5 + by, 7, 2);
            c.rect(cap, 44, 5 + by, 7, 2);

            // Piston Dreadnought Legs
            int legL = c.part(IRON, PixelCanvas.TEX_METAL);
            c.capsule(legL, 23, 41 + by, 21 - step, 56, 4.5);
            int legR = c.part(IRON, PixelCanvas.TEX_METAL);
            c.capsule(legR, 39, 41 + by, 41 + step, 56, 4.5);
            int feet = c.part(BRASS, PixelCanvas.TEX_METAL);
            c.rect(feet, 16 - step, 54, 10, 5);
            c.rect(feet, 36 + step, 54, 10, 5);

            // Massive Riveted Brass Furnace Carapace & Waist Piston Belt
            int torso = c.part(BRASS, PixelCanvas.TEX_METAL);
            c.ellipse(torso, 31, 29 + by, 15, 13);
            int plate = c.part(IRON, PixelCanvas.TEX_METAL);
            c.ellipse(plate, 31, 29 + by, 10, 9);
            int belt = c.part(IRON, PixelCanvas.TEX_METAL);
            c.rect(belt, 18, 39 + by, 26, 4);
            int buckle = c.part(GOLD, PixelCanvas.TEX_METAL);
            c.rect(buckle, 28, 38 + by, 6, 6);

            // Broad Dreadnought Pauldrons + Left Gauntlet Forearm
            int paulL = c.part(BRASS, PixelCanvas.TEX_METAL);
            c.ellipse(paulL, 14, 21 + by, 7, 6);
            int armL = c.part(IRON, PixelCanvas.TEX_METAL);
            c.capsule(armL, 13, 26 + by, 10, 38 + by, 3.2);
            int paulR = c.part(BRASS, PixelCanvas.TEX_METAL);
            c.ellipse(paulR, 48, 21 + by, 7, 6);

            // Domed Pressure-Boiler Helm with Brass Crest & Rivets
            int helm = c.part(IRON, PixelCanvas.TEX_METAL);
            c.ellipse(helm, 31, 13 + by, 8, 7);
            int crest = c.part(BRASS, PixelCanvas.TEX_METAL);
            c.polyAt(crest, 0, by, 28, 7, 31, 3, 34, 7, 33, 12, 29, 12);

            // Connected Piston Forge-Hammer Arm (shaft anchored in right pauldron)
            int shaft = c.part(IRON, PixelCanvas.TEX_METAL);
            int ham = c.part(BRASS, PixelCanvas.TEX_METAL);
            int trim = c.part(GOLD, PixelCanvas.TEX_METAL);
            if (f == 4) {
                // Overhead windup
                c.capsule(shaft, 49, 20 + by, 47, 10 + by, 2.2);
                c.rect(ham, 38, 3 + by, 16, 10);
                c.rect(trim, 38, 3 + by, 3, 10);
            } else if (f == 5) {
                // Crushing downward strike
                c.capsule(shaft, 49, 22 + by, 52, 41 + by, 2.2);
                c.rect(ham, 44, 39 + by, 16, 12);
                c.rect(trim, 44, 48 + by, 16, 3);
            } else {
                // Braced furnace-hammer stance
                c.capsule(shaft, 49, 22 + by, 52, 31 + by, 2.2);
                c.rect(ham, 46, 28 + by, 13, 15);
                c.rect(trim, 46, 40 + by, 13, 3);
            }

            // Blazing Molten Reactor Window, Rivets & Visor
            c.ovCircle(31, 29 + by, 4.5, INK);
            c.ovCircle(31, 29 + by, 3.3, FIRE[2]);
            c.dotPost(31, 28 + by, FIRE[3]);
            c.dotPost(25, 10 + by, GOLD[3]);
            c.dotPost(37, 10 + by, GOLD[3]);
            c.dotPost(21, 29 + by, GOLD[3]);
            c.dotPost(41, 29 + by, GOLD[3]);
            c.ovRect(26, 12 + by, 10, 3, INK);
            c.ovRect(27, 13 + by, 3, 1, GLOW_F);
            c.ovRect(32, 13 + by, 3, 1, GLOW_F);
            if (f == 6 || f == 7) {
                c.dotPost(14, 3 + by, WHITE);
                c.dotPost(48, 3 + by, WHITE);
                c.dotPost(13, 1 + by, WATER[3]);
                c.dotPost(49, 1 + by, WATER[3]);
            }
            blitFrame(strip, f, c.render());
        }
        return strip;
    }

    // =========================================================================
    // 4. STAGE 6: NYMARA, THE DROWNED BELL (512x64, 8 frames)
    // =========================================================================
    static BufferedImage buildNymaraStrip() {
        BufferedImage strip = new BufferedImage(512, 64, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < 8; f++) {
            PixelCanvas c = new PixelCanvas(64, 64);
            int by = (f == 1 || f == 3) ? -2 : (f == 6 ? -3 : (f == 7 ? 4 : 0));

            // Massive Inscribed Sunken Bronze Bell Yoke rising behind her shoulders
            int bell = c.part(VERDIGRIS, PixelCanvas.TEX_METAL);
            c.polyAt(bell, 0, by, 21, 5, 41, 5, 48, 25, 14, 25);
            int bellRim = c.part(GOLD, PixelCanvas.TEX_METAL);
            c.rect(bellRim, 14, 23 + by, 34, 3);

            // Flowing Aqueduct Mantle & Armored Brass Pauldrons
            int skirt = c.part(VERDIGRIS);
            c.polyAt(skirt, 0, by, 22, 34, 40, 34, 45, 58, 18, 58);
            int chest = c.part(BRASS, PixelCanvas.TEX_METAL);
            c.ellipse(chest, 31, 29 + by, 10, 8);
            int paulL = c.part(BRASS, PixelCanvas.TEX_METAL);
            c.ellipse(paulL, 20, 24 + by, 5, 4);
            int paulR = c.part(BRASS, PixelCanvas.TEX_METAL);
            c.ellipse(paulR, 42, 24 + by, 5, 4);

            // Abyssal Porthole Helm + Fin Crest
            int helm = c.part(BRASS, PixelCanvas.TEX_METAL);
            c.ellipse(helm, 31, 14 + by, 7, 7);
            int crest = c.part(GOLD, PixelCanvas.TEX_METAL);
            c.polyAt(crest, 0, by, 28, 7, 31, 3, 34, 7);

            // 3-Pronged Hydro-Trident Glaive / Bell Striker
            int tri = c.part(SILVER, PixelCanvas.TEX_METAL);
            if (f == 4 || f == 5) {
                c.ovLine(24, 29 + by, 51, 29 + by, BRASS[2]);
                c.polyAt(tri, 0, by, 49, 25, 62, 29, 49, 33);
                c.ovLine(49, 23 + by, 57, 23 + by, SILVER[4]);
                c.ovLine(49, 35 + by, 57, 35 + by, SILVER[4]);
            } else if (f == 6) {
                // Tolling hammer swinging against the Sunken Bell
                c.ovLine(36, 28 + by, 46, 17 + by, BRASS[2]);
                c.rect(tri, 44, 13 + by, 7, 7);
            } else {
                c.ovLine(51, 14 + by, 51, 56, BRASS[2]);
                c.polyAt(tri, 0, by, 48, 5, 51, 1, 54, 5, 54, 15, 48, 15);
                c.ovLine(47, 7 + by, 47, 13 + by, SILVER[4]);
                c.ovLine(55, 7 + by, 55, 13 + by, SILVER[4]);
            }

            // Glowing Sea-Cyan Porthole Glass & Aqueduct Seal
            c.ovCircle(31, 14 + by, 3.6, INK);
            c.ovCircle(31, 14 + by, 2.5, CYAN);
            c.dotPost(30, 13 + by, WHITE);
            c.ovCircle(31, 29 + by, 3.2, WATER[2]);
            c.dotPost(19, 24 + by, GOLD[3]);
            c.dotPost(43, 24 + by, GOLD[3]);
            if (f == 6) {
                // Hollow concentric sonic bell ripples (never obscuring face!)
                drawRing(c, 31, 16 + by, 15.0, WATER[2], true);
                drawRing(c, 31, 16 + by, 20.5, WATER[3], true);
            }
            blitFrame(strip, f, c.render());
        }
        return strip;
    }

    // =========================================================================
    // 5. STAGE 7: AUREON, THE LAST RADIANCE (512x64, 8 frames; frame 7 = kneeling)
    // =========================================================================
    static BufferedImage buildAureonStrip() {
        BufferedImage strip = new BufferedImage(512, 64, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < 8; f++) {
            PixelCanvas c = new PixelCanvas(64, 64);
            boolean kneel = (f == 7);
            int by = kneel ? 9 : ((f == 1 || f == 3) ? -2 : (f == 6 ? -4 : 0));
            int sp = (f == 6) ? -4 : (kneel ? 3 : 0);

            // Multi-tiered 6-Wing Seraph Silhouette (3 sculpted feather pairs per side)
            int wUpL = c.part(PARCHMENT), wUpR = c.part(PARCHMENT);
            c.polyAt(wUpL, 0, by, 25, 20, 4, 4 + sp, 10, 15 + sp, 22, 23);
            c.polyAt(wUpR, 0, by, 37, 20, 58, 4 + sp, 52, 15 + sp, 40, 23);
            int wMidL = c.part(PARCHMENT), wMidR = c.part(PARCHMENT);
            c.polyAt(wMidL, 0, by, 24, 24, 3, 18 + sp, 9, 27 + sp, 22, 29);
            c.polyAt(wMidR, 0, by, 38, 24, 59, 18 + sp, 53, 27 + sp, 40, 29);
            int wLoL = c.part(GOLD, PixelCanvas.TEX_METAL), wLoR = c.part(GOLD, PixelCanvas.TEX_METAL);
            c.polyAt(wLoL, 0, by, 23, 29, 7, 30 + sp, 13, 38 + sp, 22, 35);
            c.polyAt(wLoR, 0, by, 39, 29, 55, 30 + sp, 49, 38 + sp, 40, 35);

            // Alabaster Paladin Greaves, Tapered Cuirass & Heraldic Stole
            if (!kneel) {
                int legL = c.part(IRON, PixelCanvas.TEX_METAL);
                int legR = c.part(IRON, PixelCanvas.TEX_METAL);
                c.capsule(legL, 26, 40 + by, 25, 57, 3.0);
                c.capsule(legR, 36, 40 + by, 37, 57, 3.0);
            }
            int skirt = c.part(PARCHMENT);
            c.polyAt(skirt, 0, by, 23, 34, 39, 34, 43, kneel ? 47 : 54, 19, kneel ? 47 : 54);
            int stole = c.part(VIOLET);
            c.polyAt(stole, 0, by, 28, 23, 34, 23, 36, kneel ? 46 : 53, 26, kneel ? 46 : 53);
            int chest = c.part(PARCHMENT, PixelCanvas.TEX_METAL);
            c.polyAt(chest, 0, by, 22, 20, 40, 20, 37, 36, 25, 36);
            int paulL = c.part(GOLD, PixelCanvas.TEX_METAL);
            int paulR = c.part(GOLD, PixelCanvas.TEX_METAL);
            c.ellipse(paulL, 20, 21 + by, 5, 4);
            c.ellipse(paulR, 42, 21 + by, 5, 4);

            // Sculpted Seraph Paladin Helm + Radiant Cross-Visor
            int helm = c.part(PARCHMENT, PixelCanvas.TEX_METAL);
            c.ellipse(helm, 31, 13 + by, 6, 7);
            int crest = c.part(GOLD, PixelCanvas.TEX_METAL);
            c.polyAt(crest, 0, by, 28, 7, 31, 3, 34, 7);

            // Radiant Solar Greatsword with Gold Crossguard
            int sword = c.part(GOLD, PixelCanvas.TEX_METAL);
            int guard = c.part(SILVER, PixelCanvas.TEX_METAL);
            if (f == 4 || f == 6) {
                c.rect(guard, 41, 22 + by, 10, 3);
                c.polyAt(sword, 0, by, 44, 2, 48, 2, 48, 22, 44, 22);
            } else if (f == 5) {
                c.rect(guard, 39, 23 + by, 3, 10);
                c.polyAt(sword, 0, by, 42, 26, 62, 26, 58, 30, 42, 30);
            } else if (kneel) {
                c.rect(guard, 39, 32, 9, 3);
                c.rect(sword, 42, 35, 3, 23);
            } else {
                c.rect(guard, 41, 23 + by, 8, 3);
                c.polyAt(sword, 0, by, 44, 23, 59, 9, 57, 14, 46, 24);
            }

            // Broken Golden Halo behind/above helm & T-Visor violet glow
            drawRing(c, 31, 11 + by, 10.5, GOLD[3], true, true);
            c.ovRect(27, 12 + by, 8, 2, INK);
            c.ovRect(30, 11 + by, 2, 6, INK);
            c.dotPost(29, 12 + by, VIOLET[4]);
            c.dotPost(33, 12 + by, VIOLET[4]);
            blitFrame(strip, f, c.render());
        }
        return strip;
    }

    // =========================================================================
    // 6. STAGE 8: SERAPHEL, FIRST WARDEN / BOUND SOVEREIGN (512x64, 8 frames)
    // 0: Seated on Covenant Throne
    // 1-3: Phase 1 First Warden (silver plate, twilight cloak, fractured crown, runeblade)
    // 4-6: Phase 2 Bound Sovereign (winged crimson-violet Aethyr overload)
    // 7: Defeated kneeling
    // =========================================================================
    static BufferedImage buildSeraphelStrip() {
        BufferedImage strip = new BufferedImage(512, 64, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < 8; f++) {
            PixelCanvas c = new PixelCanvas(64, 64);
            if (f == 0) {
                // Seated upon the Gothic Covenant Throne
                int throne = c.part(VIOLET);
                c.poly(throne, 14, 56, 17, 10, 32, 3, 47, 10, 50, 56);
                int trim = c.part(GOLD);
                c.rect(trim, 14, 34, 36, 7);
                c.rect(trim, 16, 52, 32, 8);
                int cloak = c.part(CRIMSON);
                c.ellipse(cloak, 32, 34, 12, 13);
                int plate = c.part(SILVER, PixelCanvas.TEX_METAL);
                c.poly(plate, 23, 21, 41, 21, 38, 37, 26, 37);
                int paulL = c.part(GOLD, PixelCanvas.TEX_METAL);
                int paulR = c.part(GOLD, PixelCanvas.TEX_METAL);
                c.ellipse(paulL, 21, 22, 5, 4);
                c.ellipse(paulR, 43, 22, 5, 4);
                int helm = c.part(SILVER, PixelCanvas.TEX_METAL);
                c.ellipse(helm, 32, 15, 6, 7);
                int crown = c.part(GOLD);
                c.poly(crown, 25, 11, 27, 5, 30, 10, 32, 3, 34, 10, 37, 5, 39, 11);
                c.ovRect(28, 15, 8, 2, INK);
                c.dotPost(29, 15, CRIMSON[4]);
                c.dotPost(34, 15, CRIMSON[4]);
                blitFrame(strip, 0, c.render());
                continue;
            }

            boolean phase2 = (f >= 4 && f <= 6);
            boolean kneel = (f == 7);
            int by = kneel ? 8 : (phase2 ? -2 : 0);
            int step = (f == 2 || f == 5) ? 3 : 0;

            if (phase2) {
                // Multi-pinion Crimson-Violet Sovereign Wings
                int wL = c.part(VIOLET), wR = c.part(VIOLET);
                c.polyAt(wL, 0, by, 24, 21, 2, 4, 8, 18, 2, 26, 10, 34, 22, 34);
                c.polyAt(wR, 0, by, 39, 21, 61, 4, 55, 18, 61, 26, 53, 34, 41, 34);
                int wTrimL = c.part(CRIMSON), wTrimR = c.part(CRIMSON);
                c.polyAt(wTrimL, 0, by, 23, 25, 6, 17, 13, 28, 21, 31);
                c.polyAt(wTrimR, 0, by, 40, 25, 57, 17, 50, 28, 42, 31);
            } else {
                int cloak = c.part(ASH_ROBE);
                c.polyAt(cloak, 0, by, 18, 20, 44, 20, 49, kneel ? 49 : 56, 14, kneel ? 49 : 56);
            }

            // Armored Greaves & Royal Covenant Tabard
            if (!kneel) {
                int legL = c.part(IRON, PixelCanvas.TEX_METAL);
                int legR = c.part(IRON, PixelCanvas.TEX_METAL);
                c.capsule(legL, 26, 39 + by, 24 - step, 57, 3.2);
                c.capsule(legR, 37, 39 + by, 39 + step, 57, 3.2);
            }
            int tabard = c.part(phase2 ? CRIMSON : VIOLET);
            c.polyAt(tabard, 0, by, 25, 35, 38, 35, 41, kneel ? 48 : 53, 22, kneel ? 48 : 53);

            // Tapered Sovereign Cuirass & Layered Shoulder Pauldrons
            int armor = c.part(phase2 ? IRON : SILVER, PixelCanvas.TEX_METAL);
            c.polyAt(armor, 0, by, 21, 20, 41, 20, 38, 37, 25, 37);
            int paulL = c.part(phase2 ? CRIMSON : GOLD, PixelCanvas.TEX_METAL);
            int paulR = c.part(phase2 ? CRIMSON : GOLD, PixelCanvas.TEX_METAL);
            c.ellipse(paulL, 19, 21 + by, 6, 5);
            c.ellipse(paulR, 43, 21 + by, 6, 5);

            // Helm & Fractured Sovereign Crown
            int helm = c.part(phase2 ? IRON : SILVER, PixelCanvas.TEX_METAL);
            c.ellipse(helm, 31, 13 + by, 6, 7);
            int crown = c.part(GOLD);
            c.polyAt(crown, 0, by, 25, 8, 27, 2, 31, 7, 35, 2, 37, 8);

            // Crossguarded Sovereign Runeblade with glowing Rune Core
            int blade = c.part(phase2 ? CRIMSON : SILVER, PixelCanvas.TEX_METAL);
            int guard = c.part(GOLD, PixelCanvas.TEX_METAL);
            int rune = phase2 ? FIRE[2] : CYAN;
            if (f == 2 || f == 5) {
                c.rect(guard, 39, 23 + by, 3, 9);
                c.polyAt(blade, 0, by, 42, 25, 62, 25, 58, 30, 42, 29);
                c.ovLine(44, 27 + by, 57, 27 + by, rune);
            } else if (f == 3 || f == 6) {
                c.rect(guard, 42, 23 + by, 9, 3);
                c.polyAt(blade, 0, by, 45, 2, 49, 2, 49, 23, 45, 23);
                c.ovLine(47, 5 + by, 47, 21 + by, rune);
            } else {
                c.rect(guard, 41, 22 + by, 7, 3);
                c.polyAt(blade, 0, by, 43, 22, 58, 9, 55, 16, 45, 25);
                c.ovLine(46, 21 + by, 55, 12 + by, rune);
            }

            c.ovRect(27, 13 + by, 8, 2, INK);
            c.dotPost(29, 13 + by, phase2 ? WHITE : CYAN);
            c.dotPost(33, 13 + by, phase2 ? WHITE : CYAN);
            c.dotPost(31, 27 + by, phase2 ? CRIMSON[4] : CYAN);
            blitFrame(strip, f, c.render());
        }
        return strip;
    }

    // =========================================================================
    // CUSTOM 128x128 BUST PORTRAITS: MOTHER VEYRA (Stage 3) & NYMARA (Stage 6)
    // =========================================================================
    static BufferedImage buildVeyraPortrait() {
        PixelCanvas c = new PixelCanvas(128, 128);
        // Sculpted layered mourning cowl & shoulder mantle
        int hood = c.part(ASH_ROBE);
        c.ellipse(hood, 64, 58, 36, 40);
        c.poly(hood, 24, 72, 64, 14, 104, 72, 118, 128, 10, 128);
        int stole = c.part(VIOLET);
        c.poly(stole, 36, 86, 64, 102, 92, 86, 102, 128, 26, 128);

        // Silver-ash braided/framing hair locks inside cowl + sculpted face
        int hair = c.part(PARCHMENT);
        c.ellipse(hair, 64, 49, 25, 24);
        c.poly(hair, 39, 54, 47, 54, 45, 84, 35, 82);
        c.poly(hair, 81, 54, 89, 54, 93, 82, 83, 84);
        int face = c.part(SKIN_PALE);
        c.ellipse(face, 64, 57, 19, 23);
        c.poly(face, 50, 72, 64, 83, 78, 72);

        // Hanging Wrought-Iron & Gold Hearth-Lantern in foreground left
        c.ovLine(24, 56, 24, 76, GOLD[1]);
        int lCap = c.part(GOLD, PixelCanvas.TEX_METAL);
        c.poly(lCap, 16, 78, 24, 72, 32, 78);
        c.rect(lCap, 15, 78, 18, 3);
        c.rect(lCap, 15, 101, 18, 4);
        int lGlass = c.part(FIRE);
        c.rect(lGlass, 17, 81, 14, 20);
        c.ovRect(21, 84, 6, 14, FIRE[3]);
        c.ovLine(18, 81, 18, 101, INK);
        c.ovLine(24, 81, 24, 101, INK);
        c.ovLine(30, 81, 30, 101, INK);
        c.dotPost(24, 88, WHITE);

        // Expressive sorrowful amethyst eyes, nose bridge & subtle cheek shadow
        c.ovRect(50, 52, 8, 4, INK);
        c.ovRect(70, 52, 8, 4, INK);
        c.ovRect(53, 53, 3, 2, VIOLET[4]);
        c.ovRect(72, 53, 3, 2, VIOLET[4]);
        c.dot(53, 53, WHITE);
        c.dot(72, 53, WHITE);
        c.ovLine(64, 55, 63, 63, SKIN_PALE[1]);
        c.ovLine(63, 63, 66, 63, SKIN_PALE[0]);
        c.ovLine(57, 69, 71, 69, SKIN_PALE[0]);
        c.ovLine(60, 71, 68, 71, SKIN_PALE[1]);
        c.ovLine(51, 48, 59, 46, ASH_ROBE[0]);
        c.ovLine(69, 46, 77, 48, ASH_ROBE[0]);
        c.ovLine(40, 92, 64, 108, GOLD[2]);
        c.ovLine(88, 92, 64, 108, GOLD[2]);
        return c.render(true, 12);
    }

    static BufferedImage buildNymaraPortrait() {
        PixelCanvas c = new PixelCanvas(128, 128);
        // Arched Verdigris Sunken Bell Yoke rising behind her head & shoulders
        int bellArch = c.part(VERDIGRIS, PixelCanvas.TEX_METAL);
        c.ellipse(bellArch, 64, 46, 40, 32);
        c.poly(bellArch, 18, 52, 110, 52, 118, 94, 10, 94);
        int bellBand = c.part(GOLD, PixelCanvas.TEX_METAL);
        c.rect(bellBand, 14, 76, 100, 5);

        // Draped Sea-Shawl & Broad Riveted Brass Aqueduct Pauldrons
        int shawl = c.part(VERDIGRIS);
        c.poly(shawl, 18, 84, 110, 84, 120, 128, 8, 128);
        int chest = c.part(BRASS, PixelCanvas.TEX_METAL);
        c.poly(chest, 34, 82, 94, 82, 102, 128, 26, 128);
        int paulL = c.part(BRASS, PixelCanvas.TEX_METAL);
        int paulR = c.part(BRASS, PixelCanvas.TEX_METAL);
        c.ellipse(paulL, 26, 94, 18, 13);
        c.ellipse(paulR, 102, 94, 18, 13);

        // Abyssal Diver / Oracle Helm with Fin-Crests & Gorget Collar
        int gorget = c.part(IRON, PixelCanvas.TEX_METAL);
        c.ellipse(gorget, 64, 82, 24, 9);
        int finL = c.part(VERDIGRIS, PixelCanvas.TEX_METAL);
        int finR = c.part(VERDIGRIS, PixelCanvas.TEX_METAL);
        c.poly(finL, 38, 44, 24, 34, 28, 58, 40, 62);
        c.poly(finR, 90, 44, 104, 34, 100, 58, 88, 62);
        int helm = c.part(BRASS, PixelCanvas.TEX_METAL);
        c.ellipse(helm, 64, 56, 24, 25);
        int crest = c.part(GOLD, PixelCanvas.TEX_METAL);
        c.poly(crest, 57, 32, 64, 21, 71, 32, 68, 40, 60, 40);

        // Ornate Sea-Cyan Illuminated Porthole Faceplate & Chest Conduit
        c.ovCircle(64, 56, 14, INK);
        c.ovCircle(64, 56, 12, WATER[0]);
        c.ovCircle(64, 56, 10, WATER[1]);
        c.ovCircle(61, 53, 6, WATER[2]);
        c.ovCircle(59, 50, 2.8, WHITE);
        // Brass cross-grille & rivets around faceplate
        c.ovLine(64, 42, 64, 70, INK);
        c.ovLine(50, 56, 78, 56, INK);
        c.dotPost(64, 39, GOLD[3]);
        c.dotPost(46, 56, GOLD[3]);
        c.dotPost(82, 56, GOLD[3]);
        c.dotPost(20, 90, GOLD[3]);
        c.dotPost(108, 90, GOLD[3]);

        // Chest Bell Resonance Core
        c.ovCircle(64, 106, 9, INK);
        c.ovCircle(64, 106, 7, CYAN);
        c.dotPost(62, 104, WHITE);
        return c.render(true, 12);
    }
}
