package tools;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

import static tools.AssetGenerator.*;

/**
 * Generates original 32x32 pixel-art assets (with 64x64 Malakor boss & 960x1080 parallax):
 * - 6 Biome Tilesets (512x64 each: 16x2 grid of 32x32 tiles)
 * - Modular Medieval Houses & Architecture (256x128: 8x4 grid of 32x32 cells)
 * - Interior Props (256x128: 32x32 grid)
 * - Dual-layer Seamless Parallax Backgrounds (960x1080: top=far, bottom=near)
 * - NPCs (96x32), Training Dummy (64x32), and Malakor Tier-2 Boss (256x64)
 */
public final class WorldAssetGenerator {
    private WorldAssetGenerator() {}

    // Warm Medieval Architecture & Terrain Palettes
    private static final int PLASTER_HI    = 0xFFf4ecdc;
    private static final int PLASTER_MID   = 0xFFdfd2bc;
    private static final int PLASTER_DARK  = 0xFFb5a58d;

    private static final int SLATE_HI      = 0xFF697694;
    private static final int SLATE_MID     = 0xFF47516b;
    private static final int SLATE_DARK    = 0xFF2b3145;

    private static final int TERRA_HI      = 0xFFe07446;
    private static final int TERRA_MID     = 0xFFb54e2a;
    private static final int TERRA_DARK    = 0xFF7d2f18;

    private static final int GRASS_HI      = 0xFF9ce856;
    private static final int GRASS_MID     = 0xFF56b840;
    private static final int GRASS_DARK    = 0xFF2d7a2c;
    private static final int GRASS_DEEP    = 0xFF1c4f1e;

    private static final int DIRT_HI       = 0xFFa66e42;
    private static final int DIRT_MID      = 0xFF784928;
    private static final int DIRT_DARK     = 0xFF4d2b16;

    private static final int VOID_DARK     = 0xFF170d26;
    private static final int VOID_MID      = 0xFF2d1b4d;
    private static final int VOID_LIGHT    = 0xFF613499;

    private static final int SAND_HI       = 0xFFd1c3a5;
    private static final int SAND_MID      = 0xFF9c8e73;
    private static final int SAND_DARK     = 0xFF665b48;

    private static final int FROST_HI      = 0xFFe0f8ff;
    private static final int FROST_MID     = 0xFF8fd4eb;
    private static final int FROST_DARK    = 0xFF4687a6;

    private static final int SKIN_HI       = 0xFFffdbb8;
    private static final int SKIN_MID      = 0xFFe6b38a;
    private static final int SKIN_DARK     = 0xFFb57d59;

    public static void generateWorldAssets(Path root) throws IOException {
        // 6 Biome Tilesets (512x64 = 16x2 grid of 32x32 tiles)
        write(buildBiomeTileset(BiomeStyle.VILLAGE),     root.resolve("tilesets/village/tileset.png"));
        write(buildBiomeTileset(BiomeStyle.FOREST),      root.resolve("tilesets/forest/tileset.png"));
        write(buildBiomeTileset(BiomeStyle.DUNGEON),     root.resolve("tilesets/dungeon/tileset.png"));
        write(buildBiomeTileset(BiomeStyle.CASTLE),      root.resolve("tilesets/castle/tileset.png"));
        write(buildBiomeTileset(BiomeStyle.UNDERGROUND), root.resolve("tilesets/underground/tileset.png"));
        write(buildBiomeTileset(BiomeStyle.RUINS),       root.resolve("tilesets/ruins/tileset.png"));

        // Modular Buildings & Interior Furniture (256x128)
        write(buildArchitectureSheet(), root.resolve("buildings/medieval/architecture.png"));
        write(buildInteriorProps(),     root.resolve("buildings/interiors/props.png"));

        // Seamless Dual-Layer Parallax Backgrounds (960x1080: top=far, bottom=near)
        write(buildTownParallax(),    root.resolve("backgrounds/town/parallax.png"));
        write(buildForestParallax(),  root.resolve("backgrounds/forest/parallax.png"));
        write(buildDungeonParallax(), root.resolve("backgrounds/dungeon/parallax.png"));

        // Characters, NPCs, Training Dummy & Tier 2 Boss
        write(buildNPCs(),          root.resolve("sprites/npcs/npcs.png"));
        write(buildTrainingDummy(), root.resolve("sprites/enemies/dummy.png"));
        write(buildMalakorBoss(),   root.resolve("sprites/bosses/malakor.png"));
    }

    private static void write(BufferedImage img, Path p) throws IOException {
        ImageIO.write(img, "png", p.toFile());
    }

    private enum BiomeStyle {
        VILLAGE, FOREST, DUNGEON, CASTLE, UNDERGROUND, RUINS
    }

    // =========================================================================
    // 1. BIOME TILESETS (512x64, standardized 16x2 grid of 32x32 tiles)
    // =========================================================================
    private static BufferedImage buildBiomeTileset(BiomeStyle style) {
        BufferedImage im = new BufferedImage(512, 64, BufferedImage.TYPE_INT_ARGB);

        int topHi, topMid, topDark, wallHi, wallMid, wallDark, mortar, bgWall, bgDark, accent;
        switch (style) {
            case VILLAGE:
                topHi = GRASS_HI; topMid = GRASS_MID; topDark = GRASS_DARK;
                wallHi = DIRT_HI; wallMid = DIRT_MID; wallDark = DIRT_DARK; mortar = 0xFF2b180e;
                bgWall = 0xFF423229; bgDark = 0xFF291e18; accent = GOLD_HI;
                break;
            case FOREST:
                topHi = GRASS_HI; topMid = GRASS_MID; topDark = GRASS_DEEP;
                wallHi = DIRT_HI; wallMid = DIRT_MID; wallDark = DIRT_DARK; mortar = 0xFF24130a;
                bgWall = 0xFF1c3324; bgDark = 0xFF112116; accent = FIRE_LIGHT;
                break;
            case CASTLE:
                topHi = STEEL_HI; topMid = STEEL_LIGHT; topDark = STEEL_MID;
                wallHi = SLATE_HI; wallMid = SLATE_MID; wallDark = SLATE_DARK; mortar = 0xFF141724;
                bgWall = 0xFF242a40; bgDark = 0xFF161a29; accent = GOLD_LIGHT;
                break;
            case UNDERGROUND:
                topHi = FROST_HI; topMid = FROST_MID; topDark = FROST_DARK;
                wallHi = 0xFF3d526b; wallMid = 0xFF273647; wallDark = 0xFF17202e; mortar = 0xFF0b0f17;
                bgWall = 0xFF131a26; bgDark = 0xFF0a0e17; accent = PURPLE_LIGHT;
                break;
            case RUINS:
                topHi = 0xFFb5cc52; topMid = 0xFF7a9436; topDark = 0xFF4a5e22;
                wallHi = SAND_HI; wallMid = SAND_MID; wallDark = SAND_DARK; mortar = 0xFF26211a;
                bgWall = 0xFF332c24; bgDark = 0xFF1f1a15; accent = GRASS_HI;
                break;
            case DUNGEON:
            default:
                topHi = STONE_HI; topMid = STONE_LIGHT; topDark = STONE_MID;
                wallHi = STONE_LIGHT; wallMid = STONE_MID; wallDark = STONE_DARK; mortar = MORTAR;
                bgWall = 0xFF1b1e29; bgDark = 0xFF0f111a; accent = SLIME_LIGHT;
                break;
        }

        // Row 0 (y=0): Terrain & Functional Tiles
        drawBrickTile(im, 0, 0, wallHi, wallMid, wallDark, mortar, false, accent, 0);
        drawBrickTile(im, 14 * 32, 0, wallHi, wallMid, wallDark, mortar, false, accent, 1);

        drawSurfaceFloorTile(im, 1 * 32, 0, style, topHi, topMid, topDark, wallHi, wallMid, wallDark, mortar, accent, 0, false, false);
        drawSurfaceFloorTile(im, 10 * 32, 0, style, topHi, topMid, topDark, wallHi, wallMid, wallDark, mortar, accent, 1, false, false);
        drawSurfaceFloorTile(im, 11 * 32, 0, style, topHi, topMid, topDark, wallHi, wallMid, wallDark, mortar, accent, 2, false, false);

        drawSurfaceFloorTile(im, 12 * 32, 0, style, topHi, topMid, topDark, wallHi, wallMid, wallDark, mortar, accent, 0, true, false);
        drawSurfaceFloorTile(im, 13 * 32, 0, style, topHi, topMid, topDark, wallHi, wallMid, wallDark, mortar, accent, 0, false, true);

        drawSubsurfaceTile(im, 2 * 32, 0, wallHi, wallMid, wallDark, mortar, 0);
        drawSubsurfaceTile(im, 15 * 32, 0, wallHi, wallMid, wallDark, mortar, 1);

        drawBiomePlatform(im, 3 * 32, 0, style);
        drawBiomeSpikes(im, 4 * 32, 0, style);
        drawBgTile(im, 5 * 32, 0, bgWall, bgDark);
        drawBgPillarTile(im, 6 * 32, 0, bgWall, bgDark, wallHi, wallMid, wallDark);
        drawBiomePortal(im, 7 * 32, 0, wallHi, wallDark,
                style == BiomeStyle.UNDERGROUND ? PURPLE_LIGHT : CYAN_LIGHT,
                style == BiomeStyle.UNDERGROUND ? PURPLE_HI : CYAN_HI);
        drawBrickTile(im, 8 * 32, 0, wallHi, wallMid, wallDark, mortar, true, accent, 2);
        drawBossGateTile(im, 9 * 32, 0);

        // Row 1 (y=32): Biome Decorations
        drawBiomeDecorations(im, style, accent, wallHi, wallMid, wallDark);

        return im;
    }

    private static void drawBrickTile(BufferedImage im, int ox, int oy, int hi, int mid, int dark, int mortar,
                                      boolean overgrown, int accent, int var) {
        int courseH = 8;
        int[] offsets = {0, 8, 4, 12};
        for (int y = 0; y < 32; y++) {
            int course = y / courseH;
            int ry = y % courseH;
            int shift = offsets[course & 3];
            for (int x = 0; x < 32; x++) {
                int bx = (x + shift) % 16;
                int c;
                if (ry == 7 || bx == 15) {
                    c = mortar;
                } else if (ry == 0 || bx == 0) {
                    c = (ry == 0 && bx == 0) ? adjustBrightness(hi, 1.08) : (ry == 0 ? hi : adjustBrightness(mid, 1.12));
                } else if (ry == 6 || bx == 14) {
                    c = dark;
                } else {
                    int h = hash(x + var * 17, y + course * 11);
                    c = (h % 9 == 0) ? hi : (h % 7 == 0) ? dark : mid;
                }

                // Weathering & cracks on Var B
                if (var == 1) {
                    if ((x == 11 && y >= 2 && y <= 6) || (x == 12 && y >= 5 && y <= 11)
                            || (x == 22 && y >= 17 && y <= 23) || (x == 21 && y >= 21 && y <= 26)) {
                        c = mortar;
                    }
                    if ((x == 10 && y == 4) || (x == 23 && y == 19)) c = hi;
                }
                setPixel(im, ox + x, oy + y, c);
            }
        }

        if (overgrown) {
            int mossHi = adjustBrightness(accent, 1.2);
            int mossDark = adjustBrightness(accent, 0.55);
            for (int x = 0; x < 32; x++) {
                int topDepth = 3 + ((x * 5 + 3) % 4) + (x > 8 && x < 22 ? 3 : 0);
                for (int y = 0; y < topDepth; y++) {
                    int c = (y == 0) ? mossHi : (y == topDepth - 1 ? mossDark : accent);
                    if ((x + y) % 4 == 0 && y > 1) c = mossHi;
                    setPixel(im, ox + x, oy + y, c);
                }
                setPixel(im, ox + x, oy + topDepth, OUTLINE);
                if (x % 7 < 4) {
                    int botH = 26 - (x % 3);
                    for (int y = botH; y < 32; y++) {
                        setPixel(im, ox + x, oy + y, (y == botH) ? mossHi : (y > 29 ? mossDark : accent));
                    }
                }
            }
        }
    }

    private static void drawSurfaceFloorTile(BufferedImage im, int ox, int oy, BiomeStyle style,
                                             int topHi, int topMid, int topDark,
                                             int subHi, int subMid, int subDark, int mortar, int accent,
                                             int var, boolean leftCorner, boolean rightCorner) {
        // Fill organic subsurface cobbles first
        drawSubsurfaceTile(im, ox, oy, subHi, subMid, subDark, mortar, var & 1);

        boolean stoneCap = (style == BiomeStyle.DUNGEON || style == BiomeStyle.CASTLE);
        for (int x = 0; x < 32; x++) {
            int overhang;
            if (stoneCap) {
                overhang = 8 + ((x == 7 || x == 19 || x == 27) ? 2 : 0);
            } else {
                int wave = (int) Math.round(Math.sin((x + var * 5) * 0.55) * 2.0);
                int tuft = ((x * 3 + var * 7) % 5 == 0) ? 3 : ((x % 3 == 0) ? 1 : 0);
                overhang = 8 + wave + tuft;
            }
            if (leftCorner && x < 4) overhang += (4 - x) * 2;
            if (rightCorner && x > 27) overhang += (x - 27) * 2;
            overhang = Math.min(16, Math.max(6, overhang));

            // Top crisp outline + soft overhang shadow beneath cap
            setPixel(im, ox + x, oy, OUTLINE);
            for (int y = 1; y <= overhang; y++) {
                int c;
                if (y <= 2) {
                    c = ((x + y + var) % 5 == 0) ? adjustBrightness(topHi, 1.12) : topHi;
                } else if (y <= overhang - 3) {
                    c = ((x * 7 + y * 3 + var) % 6 == 0) ? topHi : topMid;
                } else if (y < overhang) {
                    c = topDark;
                } else {
                    c = OUTLINE;
                }
                setPixel(im, ox + x, oy + y, c);
            }
            // Drop shadow under overhanging grass/stone lip
            setPixel(im, ox + x, oy + overhang + 1, mortar);
            if ((x + var) % 2 == 0) setPixel(im, ox + x, oy + overhang + 2, subDark);
        }

        // Variation details
        if (var == 1) {
            // Wildflowers / crystal flecks / rivets on top turf
            for (int fx : new int[]{6, 17, 25}) {
                setPixel(im, ox + fx, oy + 2, accent);
                setPixel(im, ox + fx + 1, oy + 2, PURE_WHITE);
                setPixel(im, ox + fx, oy + 3, topHi);
            }
        } else if (var == 2) {
            // Surface pebble & weathering cracks
            fillRoundedStone(im, ox + 10, oy + 4, 5, 4, subHi, subMid, subDark);
            setPixel(im, ox + 22, oy + 20, mortar);
            setPixel(im, ox + 22, oy + 21, mortar);
            setPixel(im, ox + 23, oy + 22, mortar);
        }

        // Exposed left/right corner bevel & rounded edge
        if (leftCorner) {
            for (int y = 0; y < 32; y++) {
                setPixel(im, ox, oy + y, (y == 0 || y == 1) ? TRANSPARENT : OUTLINE);
                if (y >= 2) {
                    setPixel(im, ox + 1, oy + y, (y < 14) ? topHi : subHi);
                    setPixel(im, ox + 2, oy + y, (y < 14) ? topMid : subHi);
                }
            }
            setPixel(im, ox + 1, oy + 1, OUTLINE);
        }
        if (rightCorner) {
            for (int y = 0; y < 32; y++) {
                setPixel(im, ox + 31, oy + y, (y == 0 || y == 1) ? TRANSPARENT : OUTLINE);
                if (y >= 2) {
                    setPixel(im, ox + 30, oy + y, (y < 14) ? topDark : subDark);
                    setPixel(im, ox + 29, oy + y, (y < 14) ? topMid : subDark);
                }
            }
            setPixel(im, ox + 30, oy + 1, OUTLINE);
        }
    }

    private static void drawSubsurfaceTile(BufferedImage im, int ox, int oy, int hi, int mid, int dark, int mortar, int var) {
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                int n = hash(x + var * 13, y * 3);
                setPixel(im, ox + x, oy + y, (n % 7 == 0) ? dark : mortar);
            }
        }
        int[][] stones = (var == 0)
                ? new int[][]{
                {1, 1, 13, 9}, {16, 1, 14, 8},
                {2, 12, 10, 9}, {14, 11, 16, 10},
                {1, 23, 14, 8}, {17, 22, 13, 9}
        }
                : new int[][]{
                {1, 1, 15, 8}, {18, 2, 12, 9},
                {2, 11, 12, 10}, {16, 12, 14, 9},
                {1, 22, 13, 9}, {16, 23, 15, 8}
        };
        for (int[] s : stones) {
            fillRoundedStone(im, ox + s[0], oy + s[1], s[2], s[3], hi, mid, dark);
        }
    }

    private static void fillRoundedStone(BufferedImage im, int x, int y, int w, int h, int hi, int mid, int dark) {
        for (int dy = 0; dy < h; dy++) {
            for (int dx = 0; dx < w; dx++) {
                boolean corner = (dx == 0 || dx == w - 1) && (dy == 0 || dy == h - 1);
                if (corner) continue;
                int c = mid;
                if (dy == 0 || dx == 0) c = hi;
                else if (dy == h - 1 || dx == w - 1) c = dark;
                else if ((dx == 1 && dy == 1) || (dx + dy) % 7 == 0) c = adjustBrightness(hi, 1.06);
                setPixel(im, x + dx, y + dy, c);
            }
        }
    }

    private static void drawBiomePlatform(BufferedImage im, int ox, int oy, BiomeStyle style) {
        int hi = (style == BiomeStyle.CASTLE) ? STEEL_HI : (style == BiomeStyle.UNDERGROUND ? SLATE_HI : WOOD_HI);
        int light = (style == BiomeStyle.CASTLE) ? GOLD_LIGHT : (style == BiomeStyle.UNDERGROUND ? SLATE_MID : WOOD_LIGHT);
        int mid = (style == BiomeStyle.CASTLE) ? STEEL_MID : (style == BiomeStyle.UNDERGROUND ? SLATE_DARK : WOOD_MID);
        int dark = (style == BiomeStyle.CASTLE) ? STEEL_DARK : WOOD_DARK;

        // Top 11 pixels: crisp one-way plank / castle grating with iron brackets
        for (int x = 0; x < 32; x++) {
            setPixel(im, ox + x, oy, OUTLINE);
            setPixel(im, ox + x, oy + 1, hi);
            setPixel(im, ox + x, oy + 2, hi);
            setPixel(im, ox + x, oy + 3, light);
            setPixel(im, ox + x, oy + 4, ((x % 9 == 0) ? dark : mid));
            setPixel(im, ox + x, oy + 5, mid);
            setPixel(im, ox + x, oy + 6, ((x % 7 == 0) ? light : mid));
            setPixel(im, ox + x, oy + 7, dark);
            setPixel(im, ox + x, oy + 8, OUTLINE);
        }
        // Plank joint notches
        setPixel(im, ox + 15, oy + 2, dark);
        setPixel(im, ox + 15, oy + 5, OUTLINE);

        // Iron brackets & rivets at left, center, right (extending down to y=11)
        for (int bx : new int[]{2, 14, 26}) {
            drawRect(im, ox + bx, oy + 1, 4, 10, OUTLINE);
            fillRect(im, ox + bx + 1, oy + 2, 2, 7, STEEL_MID);
            setPixel(im, ox + bx + 1, oy + 2, STEEL_HI);
            setPixel(im, ox + bx + 2, oy + 3, STEEL_LIGHT);
            setPixel(im, ox + bx + 1, oy + 6, STEEL_DARK);
            setPixel(im, ox + bx + 2, oy + 7, GOLD_HI);
        }
    }

    private static void drawBiomeSpikes(BufferedImage im, int ox, int oy, BiomeStyle style) {
        // Solid riveted base at y=28..31
        fillRect(im, ox, oy + 28, 32, 1, OUTLINE);
        fillRect(im, ox, oy + 29, 32, 2, STEEL_DARK);
        fillRect(im, ox, oy + 31, 32, 1, OUTLINE);

        int tipCol = (style == BiomeStyle.UNDERGROUND) ? CYAN_HI : (style == BiomeStyle.FOREST ? SLIME_HI : RED_HEART);
        int hiCol = (style == BiomeStyle.UNDERGROUND) ? CYAN_LIGHT : (style == BiomeStyle.FOREST ? WOOD_HI : STEEL_HI);
        int midCol = (style == BiomeStyle.UNDERGROUND) ? CYAN_MID : (style == BiomeStyle.FOREST ? WOOD_MID : STEEL_MID);
        int darkCol = (style == BiomeStyle.UNDERGROUND) ? CYAN_DARK : (style == BiomeStyle.FOREST ? WOOD_DARK : STEEL_DARK);

        // 4 tall sharp spikes along lower half y=15..28
        for (int sx : new int[]{1, 9, 17, 25}) {
            int cx = ox + sx + 3;
            for (int row = 0; row < 14; row++) {
                int y = oy + 15 + row;
                int half = row / 4; // widens from 0 to 3
                for (int dx = -half; dx <= half; dx++) {
                    int c;
                    if (dx == -half && row > 1) c = OUTLINE;
                    else if (dx == half && row > 1) c = OUTLINE;
                    else if (row <= 2) c = tipCol;
                    else if (dx < 0) c = hiCol;
                    else if (dx == 0) c = midCol;
                    else c = darkCol;
                    setPixel(im, cx + dx, y, c);
                }
                if (row <= 1) {
                    setPixel(im, cx - 1, y, OUTLINE);
                    setPixel(im, cx + 1, y, OUTLINE);
                }
            }
            setPixel(im, cx, oy + 14, OUTLINE);
        }
    }

    private static void drawBgTile(BufferedImage im, int ox, int oy, int bgWall, int bgDark) {
        int bgHi = adjustBrightness(bgWall, 1.22);
        int[] offsets = {0, 8, 4, 12};
        for (int y = 0; y < 32; y++) {
            int course = y / 8;
            int ry = y % 8;
            int shift = offsets[course & 3];
            for (int x = 0; x < 32; x++) {
                int bx = (x + shift) % 16;
                int c;
                if (ry == 7 || bx == 15) c = bgDark;
                else if (ry == 0) c = bgHi;
                else c = (hash(x, y) % 11 == 0) ? bgDark : bgWall;
                setPixel(im, ox + x, oy + y, c);
            }
        }
    }

    private static void drawBgPillarTile(BufferedImage im, int ox, int oy, int bgWall, int bgDark, int hi, int mid, int dark) {
        drawBgTile(im, ox, oy, bgWall, bgDark);
        int colHi = adjustBrightness(hi, 0.85);
        int colMid = adjustBrightness(mid, 0.78);
        int colDark = adjustBrightness(dark, 0.70);
        for (int y = 0; y < 32; y++) {
            for (int x = 6; x <= 25; x++) {
                int c;
                if (x == 6 || x == 25) c = OUTLINE;
                else if (x == 7 || x == 8) c = colHi;
                else if (x == 11 || x == 15 || x == 19) c = colDark;
                else if (x == 12 || x == 16 || x == 20) c = colHi;
                else if (x >= 23) c = colDark;
                else c = colMid;
                // Subtle carved horizontal band
                if (y == 0 || y == 15 || y == 31) {
                    if (x > 6 && x < 25) c = (y == 0 ? colHi : colDark);
                }
                setPixel(im, ox + x, oy + y, c);
            }
        }
    }

    private static void drawBiomePortal(BufferedImage im, int ox, int oy, int stoneHi, int frameDark, int glowMid, int glowHi) {
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                boolean outerArch = (x < 5 || x > 26 || y < 5 || (x + y < 9) || ((31 - x) + y < 9));
                if (outerArch) {
                    boolean border = (x == 0 || x == 31 || y == 0 || x == 4 || x == 27 || y == 4);
                    int c = border ? OUTLINE : ((x + y) % 7 == 0 ? stoneHi : frameDark);
                    if ((x == 2 || x == 29) && (y % 6 == 2 || y % 6 == 3) && y > 5) c = glowMid;
                    if (y == 2 && (x >= 13 && x <= 18)) c = glowHi;
                    setPixel(im, ox + x, oy + y, c);
                } else {
                    double dx = (x - 15.5) / 10.5;
                    double dy = (y - 18.0) / 13.0;
                    double dist = Math.sqrt(dx * dx + dy * dy);
                    int c = adjustBrightness(glowMid, 0.35);
                    if (dist < 0.28) c = PURE_WHITE;
                    else if (dist < 0.52) c = glowHi;
                    else if (dist < 0.78) c = glowMid;
                    if ((x + y * 2) % 13 == 0 && dist < 0.85 && dist > 0.3) c = PURE_WHITE;
                    setPixel(im, ox + x, oy + y, c);
                }
            }
        }
    }

    private static void drawBossGateTile(BufferedImage im, int ox, int oy) {
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                if (x < 4 || x > 27 || y < 4) {
                    boolean edge = (x == 0 || x == 31 || y == 0 || x == 3 || x == 28 || y == 3);
                    setPixel(im, ox + x, oy + y, edge ? OUTLINE : STONE_DARK);
                } else {
                    boolean bar = (x == 7 || x == 8 || x == 13 || x == 14 || x == 19 || x == 20 || x == 25 || x == 26);
                    boolean crossbar = (y == 11 || y == 12 || y == 22 || y == 23);
                    int c = 0xFF1a050b;
                    if (bar) c = (x % 2 == 1) ? STEEL_MID : STEEL_DARK;
                    if (crossbar) c = (y == 11 || y == 22) ? STEEL_LIGHT : OUTLINE;
                    setPixel(im, ox + x, oy + y, c);
                }
            }
        }
        // Crimson boss seal in center
        fillCircle(im, ox + 16, oy + 17, 4, OUTLINE);
        fillCircle(im, ox + 16, oy + 17, 3, RED_DARK);
        fillCircle(im, ox + 16, oy + 17, 2, RED_HEART);
        setPixel(im, ox + 15, oy + 16, GOLD_HI);
    }

    private static void drawBiomeDecorations(BufferedImage im, BiomeStyle style, int accent,
                                             int stoneHi, int stoneMid, int stoneDark) {
        int oy = 32;

        // 16 (x=0, y=32): Lush shaded bush / moss boulder cluster
        int ox16 = 0;
        boolean leafy = (style == BiomeStyle.VILLAGE || style == BiomeStyle.FOREST || style == BiomeStyle.RUINS);
        int bDark = leafy ? GRASS_DEEP : stoneDark;
        int bMid  = leafy ? GRASS_MID  : stoneMid;
        int bHi   = leafy ? GRASS_HI   : stoneHi;
        fillOutlinedCircle(im, ox16 + 10, oy + 23, 7, OUTLINE, bDark);
        fillOutlinedCircle(im, ox16 + 22, oy + 23, 7, OUTLINE, bDark);
        fillOutlinedCircle(im, ox16 + 16, oy + 17, 8, OUTLINE, bMid);
        fillCircle(im, ox16 + 10, oy + 22, 5, bMid);
        fillCircle(im, ox16 + 22, oy + 22, 5, bMid);
        fillCircle(im, ox16 + 15, oy + 15, 6, bMid);
        fillCircle(im, ox16 + 14, oy + 13, 3, bHi);
        fillCircle(im, ox16 + 9, oy + 20, 2, bHi);
        if (leafy) {
            setPixel(im, ox16 + 11, oy + 16, accent);
            setPixel(im, ox16 + 21, oy + 20, RED_HEART);
            setPixel(im, ox16 + 16, oy + 22, accent);
        }
        // Flat grounded base at y=31
        fillRect(im, ox16 + 4, oy + 29, 24, 2, bDark);
        fillRect(im, ox16 + 5, oy + 31, 22, 1, OUTLINE);

        // 17 (x=32, y=32): Slatted wooden crate prop (24x24 grounded at y=31)
        int ox17 = 32;
        drawRect(im, ox17 + 4, oy + 7, 24, 25, OUTLINE);
        fillRect(im, ox17 + 5, oy + 8, 22, 23, WOOD_MID);
        // Horizontal slats
        for (int sy = 12; sy <= 26; sy += 5) {
            fillRect(im, ox17 + 7, oy + sy, 18, 1, WOOD_DARK);
            fillRect(im, ox17 + 7, oy + sy + 1, 18, 1, WOOD_LIGHT);
        }
        // Diagonal brace
        for (int i = 0; i < 18; i++) {
            setPixel(im, ox17 + 7 + i, oy + 10 + i, WOOD_DARK);
            setPixel(im, ox17 + 8 + i, oy + 10 + i, WOOD_LIGHT);
        }
        // Frame borders & corner iron nails
        fillRect(im, ox17 + 5, oy + 8, 22, 3, WOOD_HI);
        fillRect(im, ox17 + 5, oy + 28, 22, 3, WOOD_DARK);
        fillRect(im, ox17 + 5, oy + 8, 3, 23, WOOD_LIGHT);
        fillRect(im, ox17 + 24, oy + 8, 3, 23, WOOD_DARK);
        for (int[] nail : new int[][]{{6, 9}, {25, 9}, {6, 29}, {25, 29}}) {
            setPixel(im, ox17 + nail[0], oy + nail[1], STEEL_HI);
        }

        // 18 (x=64, y=32) & 19 (x=96, y=32): Hanging chain / vine top & end
        int ox18 = 64, ox19 = 96;
        boolean vine = (style == BiomeStyle.FOREST || style == BiomeStyle.RUINS);
        drawHangingStrand(im, ox18, oy, 32, vine, accent);
        drawHangingStrand(im, ox19, oy, 22, vine, accent);
        if (vine) {
            fillCircle(im, ox19 + 16, oy + 23, 3, OUTLINE);
            fillCircle(im, ox19 + 16, oy + 23, 2, GRASS_HI);
            setPixel(im, ox19 + 16, oy + 24, accent);
        } else {
            drawRect(im, ox19 + 13, oy + 20, 6, 6, OUTLINE);
            fillRect(im, ox19 + 14, oy + 21, 4, 4, STEEL_MID);
            setPixel(im, ox19 + 15, oy + 22, STEEL_HI);
        }

        // 20 (x=128, y=32) & 21 (x=160, y=32): Glowing crystal / mushroom / wildflower clusters
        int ox20 = 128, ox21 = 160;
        boolean organic = (style == BiomeStyle.VILLAGE || style == BiomeStyle.FOREST || style == BiomeStyle.RUINS);
        int glowA = (style == BiomeStyle.UNDERGROUND) ? CYAN_HI : (style == BiomeStyle.FOREST ? GOLD_HI : FIRE_LIGHT);
        int glowB = (style == BiomeStyle.UNDERGROUND) ? PURPLE_LIGHT : (style == BiomeStyle.VILLAGE ? RED_HEART : CYAN_LIGHT);
        if (organic) {
            // 20: Wildflower & fern cluster
            fillRect(im, ox20 + 8, oy + 28, 16, 3, GRASS_DARK);
            for (int[] stem : new int[][]{{10, 18, glowA}, {16, 13, glowB}, {22, 20, PURE_WHITE}}) {
                fillRect(im, ox20 + stem[0], oy + stem[1], 2, 31 - stem[1], GRASS_MID);
                fillCircle(im, ox20 + stem[0], oy + stem[1] - 1, 3, OUTLINE);
                fillCircle(im, ox20 + stem[0], oy + stem[1] - 1, 2, stem[2]);
                setPixel(im, ox20 + stem[0], oy + stem[1] - 2, PURE_WHITE);
            }
            // 21: Shaded woodland mushrooms
            drawMushroom(im, ox21 + 11, oy + 20, 5, RED_HEART, PURE_WHITE);
            drawMushroom(im, ox21 + 21, oy + 24, 4, GOLD_MID, GOLD_HI);
        } else {
            // 20 & 21: Faceted glowing crystal shards
            drawCrystalShard(im, ox20 + 10, oy + 17, 5, 14, accent, glowA);
            drawCrystalShard(im, ox20 + 17, oy + 10, 6, 21, glowA, PURE_WHITE);
            drawCrystalShard(im, ox20 + 23, oy + 20, 4, 11, glowB, PURE_WHITE);

            drawCrystalShard(im, ox21 + 8,  oy + 19, 5, 12, glowB, PURE_WHITE);
            drawCrystalShard(im, ox21 + 15, oy + 13, 6, 18, glowA, PURE_WHITE);
            drawCrystalShard(im, ox21 + 22, oy + 21, 4, 10, accent, glowA);
        }

        // 22 (x=192, y=32): Carved wooden signpost
        int ox22 = 192;
        fillRect(im, ox22 + 13, oy + 14, 6, 17, OUTLINE);
        fillRect(im, ox22 + 14, oy + 14, 4, 17, WOOD_MID);
        fillRect(im, ox22 + 14, oy + 14, 1, 17, WOOD_HI);
        fillRect(im, ox22 + 11, oy + 29, 10, 3, OUTLINE);
        fillRect(im, ox22 + 12, oy + 30, 8, 1, GRASS_MID);
        drawRect(im, ox22 + 4, oy + 5, 24, 12, OUTLINE);
        fillRect(im, ox22 + 5, oy + 6, 22, 10, WOOD_LIGHT);
        fillRect(im, ox22 + 5, oy + 6, 22, 2, WOOD_HI);
        fillRect(im, ox22 + 5, oy + 14, 22, 2, WOOD_DARK);
        fillRect(im, ox22 + 8, oy + 9, 14, 1, WOOD_DARK);
        fillRect(im, ox22 + 8, oy + 12, 10, 1, WOOD_DARK);
        setPixel(im, ox22 + 6, oy + 7, GOLD_HI);
        setPixel(im, ox22 + 25, oy + 7, GOLD_HI);
    }

    private static void drawHangingStrand(BufferedImage im, int ox, int oy, int len, boolean vine, int accent) {
        for (int y = 0; y < len; y++) {
            if (vine) {
                int sway = (int) Math.round(Math.sin(y * 0.35));
                setPixel(im, ox + 15 + sway, oy + y, OUTLINE);
                setPixel(im, ox + 16 + sway, oy + y, (y % 3 == 0) ? GRASS_HI : GRASS_MID);
                setPixel(im, ox + 17 + sway, oy + y, GRASS_DARK);
                if (y % 6 == 2) {
                    fillRect(im, ox + 12 + sway, oy + y, 3, 2, GRASS_MID);
                    setPixel(im, ox + 12 + sway, oy + y, GRASS_HI);
                } else if (y % 6 == 5) {
                    fillRect(im, ox + 18 + sway, oy + y, 3, 2, accent);
                }
            } else {
                int linkY = y % 6;
                if (linkY < 4) {
                    setPixel(im, ox + 14, oy + y, OUTLINE);
                    setPixel(im, ox + 15, oy + y, STEEL_HI);
                    setPixel(im, ox + 16, oy + y, STEEL_DARK);
                    setPixel(im, ox + 17, oy + y, OUTLINE);
                } else {
                    setPixel(im, ox + 15, oy + y, OUTLINE);
                    setPixel(im, ox + 16, oy + y, STEEL_LIGHT);
                    setPixel(im, ox + 17, oy + y, OUTLINE);
                }
            }
        }
    }

    private static void drawMushroom(BufferedImage im, int cx, int topY, int r, int capCol, int spotCol) {
        fillRect(im, cx - 2, topY + r - 1, 4, 32 - (topY % 32) - r + 1, OUTLINE);
        fillRect(im, cx - 1, topY + r - 1, 2, 31 - (topY % 32) - r + 1, BONE_LIGHT);
        for (int dy = -r; dy <= 1; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                if (dx * dx + dy * dy <= r * r) {
                    boolean edge = (dx * dx + dy * dy >= (r - 1) * (r - 1)) || dy == 1;
                    setPixel(im, cx + dx, topY + dy, edge ? OUTLINE : capCol);
                }
            }
        }
        setPixel(im, cx - 1, topY - 1, spotCol);
        setPixel(im, cx + 1, topY - 2, spotCol);
    }

    private static void drawCrystalShard(BufferedImage im, int cx, int topY, int w, int h, int mainCol, int hiCol) {
        int half = w / 2;
        for (int dy = 0; dy < h; dy++) {
            int span = Math.min(half, dy / 2 + 1);
            int y = topY + dy;
            for (int dx = -span; dx <= span; dx++) {
                int c;
                if (dx == -span || dx == span || dy == 0 || dy == h - 1) c = OUTLINE;
                else if (dx < 0) c = hiCol;
                else c = mainCol;
                setPixel(im, cx + dx, y, c);
            }
        }
    }

    // =========================================================================
    // 2. MODULAR MEDIEVAL ARCHITECTURE SHEET (256x128, 8x4 grid of 32x32 cells)
    // =========================================================================
    private static BufferedImage buildArchitectureSheet() {
        BufferedImage im = new BufferedImage(256, 128, BufferedImage.TYPE_INT_ARGB);

        // (0,0) stone_wall (32x32)
        drawBrickTile(im, 0, 0, STONE_HI, STONE_MID, STONE_DARK, MORTAR, false, 0, 0);

        // (32,0) timber_wall (32x32): Warm cream plaster + oak Tudor cross-beams
        drawTimberWall(im, 32, 0);

        // (64,0) interior_wall (32x32): Warm wainscot wood paneling
        drawInteriorWall(im, 64, 0);

        // (96,0), (128,0), (160,0) roof_slate_left, mid, right (32x32 each)
        drawRoofSlope(im, 96, 0, true,  SLATE_HI, SLATE_MID, SLATE_DARK);
        drawRoofMid(im, 128, 0,         SLATE_HI, SLATE_MID, SLATE_DARK);
        drawRoofSlope(im, 160, 0, false, SLATE_HI, SLATE_MID, SLATE_DARK);

        // (192,0) roof_peak (32x32)
        drawRoofPeak(im, 192, 0, SLATE_HI, SLATE_MID, SLATE_DARK);

        // (224,0) dormer_window (32x32)
        drawDormerWindow(im, 224, 0);

        // (0,32) shop_window (32x32)
        drawShopWindow(im, 0, 32);

        // (32,32) wooden_door (32x64 — spans y=32..95!)
        drawWoodenDoor(im, 32, 32);

        // (64,32) balcony (32x32)
        drawBalcony(im, 64, 32);

        // (96,32) stairs (32x32)
        drawStairs(im, 96, 32);

        // (128,32) pillar (32x32)
        drawPillar(im, 128, 32);

        // (160,32) chimney (32x32)
        drawChimney(im, 160, 32);

        // (192,32) shop_sign (32x32) & (224,32) blacksmith_sign (32x32)
        drawHangingSign(im, 192, 32, RED_HEART, RED_DARK, GOLD_HI, true);
        drawHangingSign(im, 224, 32, STEEL_MID, STEEL_DARK, FIRE_LIGHT, false);

        // (0,64) house_window (32x32 — shuttered cottage window with flower sill)
        drawHouseWindow(im, 0, 64);

        // (64,64) street_lamp (32x64 — spans y=64..127!)
        drawStreetLamp(im, 64, 64);

        // (96,64) banner_red (32x64) & (128,64) banner_blue (32x64)
        drawBanner(im, 96, 64, RED_HEART, RED_DARK, GOLD_HI);
        drawBanner(im, 128, 64, CAPE_LIGHT, CAPE_DARK, GOLD_HI);

        // (160,64) wood_platform (32x32)
        drawBiomePlatform(im, 160, 64, BiomeStyle.VILLAGE);

        // (192,64) roof_tile_left, (224,64) roof_tile_mid, (192,96) roof_tile_right (warm cedar/terracotta)
        drawRoofSlope(im, 192, 64, true,  TERRA_HI, TERRA_MID, TERRA_DARK);
        drawRoofMid(im, 224, 64,          TERRA_HI, TERRA_MID, TERRA_DARK);
        drawRoofSlope(im, 192, 96, false, TERRA_HI, TERRA_MID, TERRA_DARK);

        // (0,96) flower_planter (32x32)
        drawFlowerPlanter(im, 0, 96);

        // (32,96) cobble_base (32x32)
        drawCobbleBase(im, 32, 96);

        // (160,96) stone_arch (32x32)
        drawStoneArch(im, 160, 96);

        // (224,96) awning_striped (32x32)
        drawAwningStriped(im, 224, 96);

        return im;
    }

    private static void drawTimberWall(BufferedImage im, int ox, int oy) {
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                int c = (hash(x, y) % 13 == 0) ? PLASTER_HI : ((hash(x + 3, y + 7) % 11 == 0) ? PLASTER_DARK : PLASTER_MID);
                setPixel(im, ox + x, oy + y, c);
            }
        }
        // Horizontal & vertical oak framing beams
        fillRect(im, ox, oy, 32, 4, WOOD_MID);
        fillRect(im, ox, oy, 32, 1, WOOD_HI);
        fillRect(im, ox, oy + 3, 32, 1, OUTLINE);
        fillRect(im, ox, oy + 28, 32, 4, WOOD_DARK);
        fillRect(im, ox, oy + 28, 32, 1, WOOD_MID);
        fillRect(im, ox, oy + 31, 32, 1, OUTLINE);

        fillRect(im, ox, oy, 4, 32, WOOD_MID);
        fillRect(im, ox, oy, 1, 32, WOOD_HI);
        fillRect(im, ox + 3, oy + 4, 1, 24, OUTLINE);
        fillRect(im, ox + 28, oy, 4, 32, WOOD_DARK);
        fillRect(im, ox + 28, oy + 4, 1, 24, WOOD_MID);
        fillRect(im, ox + 31, oy, 1, 32, OUTLINE);

        // Diagonal Tudor cross-brace
        for (int i = 4; i < 28; i++) {
            for (int d = -1; d <= 1; d++) {
                int c1 = (d == -1) ? WOOD_HI : (d == 1 ? WOOD_DARK : WOOD_MID);
                setPixel(im, ox + i, oy + i + d, c1);
                setPixel(im, ox + (31 - i), oy + i + d, c1);
            }
        }
        // Brass/iron pegs at joints
        setPixel(im, ox + 2, oy + 2, GOLD_HI);
        setPixel(im, ox + 29, oy + 2, GOLD_HI);
        setPixel(im, ox + 2, oy + 29, GOLD_HI);
        setPixel(im, ox + 29, oy + 29, GOLD_HI);
    }

    private static void drawInteriorWall(BufferedImage im, int ox, int oy) {
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                int c = (y < 19)
                        ? ((hash(x, y) % 9 == 0) ? 0xFF3a261c : 0xFF2e1e16)
                        : ((x % 4 == 0) ? 0xFF24160f : 0xFF4f3322);
                setPixel(im, ox + x, oy + y, c);
            }
        }
        // Chair-rail trim & baseboard
        fillRect(im, ox, oy + 18, 32, 2, WOOD_MID);
        fillRect(im, ox, oy + 18, 32, 1, WOOD_LIGHT);
        fillRect(im, ox, oy + 20, 32, 1, OUTLINE);
        fillRect(im, ox, oy + 29, 32, 3, WOOD_DARK);
    }

    private static void drawRoofSlope(BufferedImage im, int ox, int oy, boolean left, int hi, int mid, int dark) {
        for (int y = 0; y < 32; y++) {
            int startX = left ? Math.max(0, 26 - y) : 0;
            int endX   = left ? 31 : Math.min(31, 5 + y);
            for (int x = startX; x <= endX; x++) {
                boolean outerSlope = left ? (x == startX || x == startX + 1) : (x == endX || x == endX - 1);
                boolean eave = (y >= 29);
                int c;
                if (eave) {
                    c = (y == 31) ? OUTLINE : (y == 29 ? WOOD_HI : WOOD_DARK);
                } else if (outerSlope) {
                    c = (x == startX || x == endX) ? OUTLINE : hi;
                } else {
                    int rowInShingle = y % 6;
                    int colShift = ((y / 6) % 2) * 3;
                    if (rowInShingle == 5) c = dark;
                    else if (rowInShingle == 0) c = hi;
                    else if ((x + colShift) % 6 == 0) c = dark;
                    else c = ((x + y) % 7 == 0) ? hi : mid;
                }
                setPixel(im, ox + x, oy + y, c);
            }
        }
    }

    private static void drawRoofMid(BufferedImage im, int ox, int oy, int hi, int mid, int dark) {
        for (int y = 0; y < 32; y++) {
            int rowInShingle = y % 6;
            int colShift = ((y / 6) % 2) * 3;
            for (int x = 0; x < 32; x++) {
                int c;
                if (y == 31) c = OUTLINE;
                else if (y == 30) c = WOOD_DARK;
                else if (y == 29) c = hi;
                else if (rowInShingle == 5) c = dark;
                else if (rowInShingle == 0) c = hi;
                else if ((x + colShift) % 6 == 0) c = dark;
                else c = (hash(x, y) % 9 == 0) ? hi : mid;
                setPixel(im, ox + x, oy + y, c);
            }
        }
    }

    private static void drawRoofPeak(BufferedImage im, int ox, int oy, int hi, int mid, int dark) {
        // Decorative wooden finial spire
        fillRect(im, ox + 15, oy + 1, 2, 6, GOLD_HI);
        setPixel(im, ox + 15, oy, OUTLINE);
        setPixel(im, ox + 16, oy, OUTLINE);
        for (int y = 6; y < 32; y++) {
            int half = (y - 5) / 2 + 2;
            for (int x = 16 - half; x <= 15 + half; x++) {
                if (x < 0 || x >= 32) continue;
                boolean edge = (x == 16 - half || x == 15 + half);
                int c = edge ? WOOD_DARK : ((y % 5 == 0) ? dark : ((x < 16) ? hi : mid));
                if (y == 31) c = OUTLINE;
                setPixel(im, ox + x, oy + y, c);
            }
        }
    }

    private static void drawDormerWindow(BufferedImage im, int ox, int oy) {
        drawRoofMid(im, ox, oy, SLATE_HI, SLATE_MID, SLATE_DARK);
        // Pitched timber dormer gable
        for (int y = 4; y < 12; y++) {
            int half = (y - 3) + 2;
            for (int x = 16 - half; x <= 15 + half; x++) {
                boolean rim = (x == 16 - half || x == 15 + half);
                setPixel(im, ox + x, oy + y, rim ? OUTLINE : WOOD_MID);
            }
        }
        drawRect(im, ox + 7, oy + 11, 18, 19, OUTLINE);
        fillRect(im, ox + 8, oy + 12, 16, 17, WOOD_MID);
        fillRect(im, ox + 10, oy + 14, 12, 12, FIRE_LIGHT);
        fillRect(im, ox + 11, oy + 15, 10, 10, FIRE_HI);
        // Window mullions & sill
        fillRect(im, ox + 15, oy + 14, 2, 12, WOOD_DARK);
        fillRect(im, ox + 10, oy + 19, 12, 2, WOOD_DARK);
        fillRect(im, ox + 6, oy + 28, 20, 3, STONE_HI);
        fillRect(im, ox + 6, oy + 31, 20, 1, OUTLINE);
    }

    private static void drawShopWindow(BufferedImage im, int ox, int oy) {
        drawTimberWall(im, ox, oy);
        drawRect(im, ox + 4, oy + 5, 24, 21, OUTLINE);
        fillRect(im, ox + 5, oy + 6, 22, 19, WOOD_MID);
        fillRect(im, ox + 7, oy + 8, 18, 15, FIRE_LIGHT);
        fillRect(im, ox + 8, oy + 9, 16, 13, 0xFFffe68c);
        // Glass specular diagonal highlight
        for (int i = 0; i < 6; i++) setPixel(im, ox + 9 + i, oy + 14 - i, PURE_WHITE);
        // Mullion crossbars
        fillRect(im, ox + 15, oy + 8, 2, 15, WOOD_DARK);
        fillRect(im, ox + 7, oy + 15, 18, 2, WOOD_DARK);
        // Carved stone sill
        drawRect(im, ox + 3, oy + 25, 26, 4, OUTLINE);
        fillRect(im, ox + 4, oy + 26, 24, 2, STONE_HI);
    }

    private static void drawWoodenDoor(BufferedImage im, int ox, int oy) {
        // 32x64 arched medieval oak door in stone surround
        drawBrickTile(im, ox, oy, STONE_HI, STONE_MID, STONE_DARK, MORTAR, false, 0, 0);
        drawBrickTile(im, ox, oy + 32, STONE_HI, STONE_MID, STONE_DARK, MORTAR, false, 0, 1);

        // Arched doorway opening (x=5..26, y=10..60)
        for (int y = 10; y < 61; y++) {
            int inset = (y < 18) ? Math.max(0, (18 - y) / 2) : 0;
            for (int x = 5 + inset; x <= 26 - inset; x++) {
                boolean frame = (x == 5 + inset || x == 26 - inset || y == 10);
                boolean inner = (x == 6 + inset || x == 25 - inset || y == 11);
                int c;
                if (frame) c = OUTLINE;
                else if (inner) c = STONE_HI;
                else if (x % 4 == 0) c = WOOD_DARK;
                else if (x % 4 == 1) c = WOOD_LIGHT;
                else c = WOOD_MID;
                setPixel(im, ox + x, oy + y, c);
            }
        }
        // Iron-barred peephole window
        drawRect(im, ox + 12, oy + 22, 8, 8, OUTLINE);
        fillRect(im, ox + 13, oy + 23, 6, 6, 0xFF1a1014);
        fillRect(im, ox + 15, oy + 23, 2, 6, STEEL_MID);
        // Wrought-iron strap hinges & brass ring handle
        fillRect(im, ox + 7, oy + 30, 8, 3, STEEL_DARK);
        fillRect(im, ox + 7, oy + 30, 7, 1, STEEL_HI);
        fillRect(im, ox + 7, oy + 48, 8, 3, STEEL_DARK);
        fillRect(im, ox + 7, oy + 48, 7, 1, STEEL_HI);
        fillCircle(im, ox + 22, oy + 39, 2, GOLD_HI);
        setPixel(im, ox + 22, oy + 39, GOLD_DARK);
        // Stone threshold step at bottom
        drawRect(im, ox + 3, oy + 60, 26, 4, OUTLINE);
        fillRect(im, ox + 4, oy + 61, 24, 2, STONE_HI);
    }

    private static void drawBalcony(BufferedImage im, int ox, int oy) {
        // Warm recessed wall behind balustrade so balcony row reads seamlessly
        drawInteriorWall(im, ox, oy);
        // Turned oak balustrade railing (y=12..24)
        fillRect(im, ox, oy + 12, 32, 3, WOOD_LIGHT);
        fillRect(im, ox, oy + 12, 32, 1, WOOD_HI);
        fillRect(im, ox, oy + 15, 32, 1, OUTLINE);
        for (int x = 2; x < 32; x += 6) {
            fillRect(im, ox + x, oy + 16, 3, 9, WOOD_MID);
            fillRect(im, ox + x, oy + 16, 1, 9, WOOD_HI);
            fillRect(im, ox + x + 2, oy + 16, 1, 9, WOOD_DARK);
        }
        // Heavy cantilevered plank deck & corbel brackets (y=24..31)
        fillRect(im, ox, oy + 24, 32, 1, OUTLINE);
        fillRect(im, ox, oy + 25, 32, 2, WOOD_HI);
        fillRect(im, ox, oy + 27, 32, 2, WOOD_MID);
        fillRect(im, ox, oy + 29, 32, 2, WOOD_DARK);
        fillRect(im, ox, oy + 31, 32, 1, OUTLINE);
        for (int bx : new int[]{3, 15, 27}) {
            fillRect(im, ox + bx, oy + 28, 3, 4, STEEL_DARK);
            setPixel(im, ox + bx + 1, oy + 26, STEEL_HI);
        }
    }

    private static void drawStairs(BufferedImage im, int ox, int oy) {
        for (int step = 0; step < 4; step++) {
            int sx = ox + step * 8;
            int sy = oy + (3 - step) * 8;
            fillRect(im, sx, sy, 8, 3, WOOD_HI);
            fillRect(im, sx, sy + 3, 8, 3, WOOD_MID);
            fillRect(im, sx, sy + 6, 8, 2, OUTLINE);
            fillRect(im, sx, sy, 1, 8, OUTLINE);
        }
    }

    private static void drawPillar(BufferedImage im, int ox, int oy) {
        fillRect(im, ox + 5, oy, 22, 4, OUTLINE);
        fillRect(im, ox + 6, oy + 1, 20, 2, STONE_HI);
        for (int y = 4; y < 28; y++) {
            for (int x = 7; x <= 24; x++) {
                int c = (x == 7 || x == 24) ? OUTLINE : (x <= 10 ? STONE_HI : (x >= 21 ? STONE_DARK : STONE_MID));
                if (x == 13 || x == 18) c = STONE_DARK;
                setPixel(im, ox + x, oy + y, c);
            }
        }
        fillRect(im, ox + 5, oy + 28, 22, 4, OUTLINE);
        fillRect(im, ox + 6, oy + 29, 20, 2, STONE_MID);
    }

    private static void drawChimney(BufferedImage im, int ox, int oy) {
        // Smoke wisps rising above chimney
        fillCircle(im, ox + 17, oy + 4, 2, 0xCCdce4f0);
        fillCircle(im, ox + 20, oy + 2, 2, 0x99fbfbfb);
        // Stone cap
        drawRect(im, ox + 5, oy + 7, 22, 5, OUTLINE);
        fillRect(im, ox + 6, oy + 8, 20, 3, STONE_HI);
        // Brick shaft
        drawRect(im, ox + 7, oy + 12, 18, 20, OUTLINE);
        for (int y = 13; y < 32; y++) {
            int ry = (y - 13) % 5;
            for (int x = 8; x < 24; x++) {
                int c = (ry == 4 || (x + (y / 5) * 4) % 7 == 0) ? TERRA_DARK : ((ry == 0) ? TERRA_HI : TERRA_MID);
                setPixel(im, ox + x, oy + y, c);
            }
        }
    }

    private static void drawHangingSign(BufferedImage im, int ox, int oy, int mainC, int darkC, int emblemC, boolean isShop) {
        // Iron wall bracket
        fillRect(im, ox, oy + 5, 24, 3, OUTLINE);
        fillRect(im, ox, oy + 6, 23, 1, STEEL_MID);
        fillRect(im, ox + 3, oy + 8, 3, 3, STEEL_DARK);
        // Hanging chains
        fillRect(im, ox + 7, oy + 8, 2, 4, STEEL_HI);
        fillRect(im, ox + 19, oy + 8, 2, 4, STEEL_HI);
        // Signboard
        drawRect(im, ox + 4, oy + 11, 20, 17, OUTLINE);
        fillRect(im, ox + 5, oy + 12, 18, 15, WOOD_MID);
        fillRect(im, ox + 6, oy + 13, 16, 13, mainC);
        fillRect(im, ox + 6, oy + 23, 16, 3, darkC);
        if (isShop) {
            // Gold coin / chalice emblem
            fillCircle(im, ox + 14, oy + 19, 4, OUTLINE);
            fillCircle(im, ox + 14, oy + 19, 3, emblemC);
            setPixel(im, ox + 13, oy + 18, PURE_WHITE);
        } else {
            // Anvil emblem
            fillRect(im, ox + 9, oy + 17, 10, 3, emblemC);
            fillRect(im, ox + 11, oy + 20, 6, 3, emblemC);
            fillRect(im, ox + 10, oy + 23, 8, 2, PURE_WHITE);
        }
    }

    private static void drawHouseWindow(BufferedImage im, int ox, int oy) {
        drawTimberWall(im, ox, oy);
        // Opened wooden shutters on left & right
        drawRect(im, ox + 2, oy + 6, 6, 16, OUTLINE);
        fillRect(im, ox + 3, oy + 7, 4, 14, WOOD_MID);
        fillRect(im, ox + 4, oy + 9, 2, 2, WOOD_DARK);
        fillRect(im, ox + 4, oy + 15, 2, 2, WOOD_DARK);

        drawRect(im, ox + 24, oy + 6, 6, 16, OUTLINE);
        fillRect(im, ox + 25, oy + 7, 4, 14, WOOD_MID);
        fillRect(im, ox + 26, oy + 9, 2, 2, WOOD_DARK);
        fillRect(im, ox + 26, oy + 15, 2, 2, WOOD_DARK);

        // Warm glowing paned window
        drawRect(im, ox + 8, oy + 5, 16, 17, OUTLINE);
        fillRect(im, ox + 9, oy + 6, 14, 15, WOOD_DARK);
        fillRect(im, ox + 10, oy + 7, 12, 13, FIRE_LIGHT);
        fillRect(im, ox + 11, oy + 8, 10, 11, FIRE_HI);
        fillRect(im, ox + 15, oy + 7, 2, 13, WOOD_MID);
        fillRect(im, ox + 10, oy + 13, 12, 2, WOOD_MID);

        // Flower box sill
        drawRect(im, ox + 6, oy + 23, 20, 5, OUTLINE);
        fillRect(im, ox + 7, oy + 24, 18, 3, WOOD_LIGHT);
        fillRect(im, ox + 8, oy + 21, 16, 3, GRASS_MID);
        setPixel(im, ox + 10, oy + 20, RED_HEART);
        setPixel(im, ox + 14, oy + 21, GOLD_HI);
        setPixel(im, ox + 19, oy + 20, RED_HEART);
        setPixel(im, ox + 22, oy + 21, CYAN_HI);
    }

    private static void drawStreetLamp(BufferedImage im, int ox, int oy) {
        // 32x64 tall ornate iron street lamp grounded at y=63
        drawRect(im, ox + 11, oy + 57, 10, 7, OUTLINE);
        fillRect(im, ox + 12, oy + 58, 8, 5, STEEL_DARK);
        fillRect(im, ox + 13, oy + 58, 2, 4, STEEL_HI);
        // Fluted iron post
        fillRect(im, ox + 14, oy + 22, 4, 36, OUTLINE);
        fillRect(im, ox + 15, oy + 22, 2, 36, STEEL_MID);
        setPixel(im, ox + 15, oy + 25, STEEL_HI);
        // Ornamental scroll collar
        fillRect(im, ox + 11, oy + 21, 10, 3, OUTLINE);
        fillRect(im, ox + 12, oy + 22, 8, 1, STEEL_HI);
        // Hexagonal lantern head
        fillRect(im, ox + 13, oy + 4, 6, 3, OUTLINE);
        fillRect(im, ox + 9, oy + 7, 14, 3, OUTLINE);
        fillRect(im, ox + 10, oy + 8, 12, 1, STEEL_HI);
        drawRect(im, ox + 10, oy + 10, 12, 12, OUTLINE);
        fillRect(im, ox + 11, oy + 11, 10, 10, FIRE_MID);
        fillRect(im, ox + 12, oy + 12, 8, 8, FIRE_LIGHT);
        fillRect(im, ox + 14, oy + 13, 4, 6, FIRE_HI);
        fillRect(im, ox + 15, oy + 14, 2, 3, PURE_WHITE);
    }

    private static void drawBanner(BufferedImage im, int ox, int oy, int mainC, int darkC, int trimC) {
        // 32x64 medieval swallowtail banner
        fillRect(im, ox + 3, oy + 4, 26, 4, OUTLINE);
        fillRect(im, ox + 4, oy + 5, 24, 2, WOOD_LIGHT);
        fillRect(im, ox + 2, oy + 4, 2, 4, trimC);
        fillRect(im, ox + 28, oy + 4, 2, 4, trimC);

        for (int y = 8; y < 58; y++) {
            int swallow = (y > 46) ? (y - 46) : 0;
            for (int x = 6; x <= 25; x++) {
                if (swallow > 0 && Math.abs(x - 15.5) < swallow) continue;
                int c;
                if (x == 6 || x == 25 || y == 57 || (swallow > 0 && Math.abs(x - 15.5) < swallow + 1.2)) c = OUTLINE;
                else if (x == 7 || x == 8 || x == 23 || x == 24) c = trimC;
                else if (y > 42) c = darkC;
                else c = ((x == 12 || x == 19) && y % 3 == 0) ? darkC : mainC;
                setPixel(im, ox + x, oy + y, c);
            }
        }
        // Central heraldic crest
        fillCircle(im, ox + 16, oy + 26, 6, OUTLINE);
        fillCircle(im, ox + 16, oy + 26, 5, trimC);
        fillCircle(im, ox + 16, oy + 26, 2, PURE_WHITE);
    }

    private static void drawFlowerPlanter(BufferedImage im, int ox, int oy) {
        drawRect(im, ox + 3, oy + 18, 26, 14, OUTLINE);
        fillRect(im, ox + 4, oy + 19, 24, 12, WOOD_MID);
        fillRect(im, ox + 4, oy + 19, 24, 3, WOOD_HI);
        fillRect(im, ox + 4, oy + 29, 24, 2, WOOD_DARK);
        fillRect(im, ox + 6, oy + 20, 3, 10, STEEL_DARK);
        fillRect(im, ox + 23, oy + 20, 3, 10, STEEL_DARK);

        // Lush foliage & bright blossoms
        fillCircle(im, ox + 10, oy + 16, 5, GRASS_DARK);
        fillCircle(im, ox + 16, oy + 14, 6, GRASS_MID);
        fillCircle(im, ox + 22, oy + 16, 5, GRASS_MID);
        fillCircle(im, ox + 14, oy + 12, 3, GRASS_HI);
        for (int[] f : new int[][]{{9, 13, RED_HEART}, {15, 10, GOLD_HI}, {21, 13, CYAN_HI}, {18, 16, RED_HEART}}) {
            fillCircle(im, ox + f[0], oy + f[1], 2, f[2]);
            setPixel(im, ox + f[0], oy + f[1], PURE_WHITE);
        }
    }

    private static void drawCobbleBase(BufferedImage im, int ox, int oy) {
        drawSubsurfaceTile(im, ox, oy, STONE_HI, STONE_MID, STONE_DARK, MORTAR, 0);
        // Heavy plinth top trim & grass tufts at ground level
        fillRect(im, ox, oy, 32, 2, STONE_HI);
        fillRect(im, ox, oy + 2, 32, 1, MORTAR);
        for (int x = 2; x < 30; x += 6) {
            fillRect(im, ox + x, oy + 28, 3, 3, GRASS_DARK);
            setPixel(im, ox + x + 1, oy + 27, GRASS_MID);
            setPixel(im, ox + x + 1, oy + 26, GRASS_HI);
        }
    }

    private static void drawStoneArch(BufferedImage im, int ox, int oy) {
        drawBrickTile(im, ox, oy, STONE_HI, STONE_MID, STONE_DARK, MORTAR, false, 0, 0);
        for (int y = 6; y < 32; y++) {
            int inset = (y < 15) ? Math.max(0, (15 - y)) : 0;
            for (int x = 4 + inset; x <= 27 - inset; x++) {
                boolean rim = (x == 4 + inset || x == 27 - inset || y == 6);
                setPixel(im, ox + x, oy + y, rim ? STONE_HI : 0xFF141118);
            }
        }
        // Keystone highlight
        fillRect(im, ox + 14, oy + 2, 4, 5, STONE_HI);
        drawRect(im, ox + 14, oy + 2, 4, 5, OUTLINE);
    }

    private static void drawAwningStriped(BufferedImage im, int ox, int oy) {
        // Sloped striped shop awning with scalloped fringe & timber brackets
        for (int y = 4; y < 22; y++) {
            int inset = Math.max(0, (14 - y) / 3);
            for (int x = inset; x < 32 - inset; x++) {
                boolean stripe = ((x / 4) % 2 == 0);
                int c = stripe ? RED_HEART : PLASTER_HI;
                if (y >= 19) c = stripe ? RED_DARK : PLASTER_DARK;
                if (y == 4 || x == inset || x == 31 - inset) c = OUTLINE;
                setPixel(im, ox + x, oy + y, c);
            }
        }
        // Scalloped fringe edge (y=22..24)
        for (int x = 0; x < 32; x++) {
            if (x % 4 != 3) {
                setPixel(im, ox + x, oy + 22, ((x / 4) % 2 == 0) ? RED_DARK : PLASTER_MID);
                setPixel(im, ox + x, oy + 23, OUTLINE);
            } else {
                setPixel(im, ox + x, oy + 22, OUTLINE);
            }
        }
        // Wooden support brackets underneath
        fillRect(im, ox + 2, oy + 23, 3, 9, WOOD_DARK);
        fillRect(im, ox + 27, oy + 23, 3, 9, WOOD_DARK);
    }

    // =========================================================================
    // 3. INTERIOR PROPS SHEET (256x128, 32x32 grid)
    // =========================================================================
    private static BufferedImage buildInteriorProps() {
        BufferedImage im = new BufferedImage(256, 128, BufferedImage.TYPE_INT_ARGB);

        // (0,0) bookshelf (32x64)
        drawRect(im, 2, 2, 28, 62, OUTLINE);
        fillRect(im, 3, 3, 26, 60, WOOD_DARK);
        fillRect(im, 3, 3, 26, 3, WOOD_HI);
        int[] bookCols = {RED_HEART, CAPE_LIGHT, GOLD_MID, SLIME_MID, PURPLE_LIGHT, TERRA_HI};
        for (int shelf = 0; shelf < 4; shelf++) {
            int sy = 7 + shelf * 14;
            fillRect(im, 4, sy + 10, 24, 3, WOOD_LIGHT);
            fillRect(im, 4, sy + 12, 24, 1, WOOD_DARK);
            for (int b = 0; b < 7; b++) {
                int bh = 7 + ((b + shelf) % 3);
                int bc = bookCols[(b * 3 + shelf) % bookCols.length];
                fillRect(im, 5 + b * 3, sy + 10 - bh, 3, bh, bc);
                fillRect(im, 5 + b * 3, sy + 10 - bh, 1, bh, adjustBrightness(bc, 1.25));
                setPixel(im, 6 + b * 3, sy + 10 - bh + 2, GOLD_HI);
            }
        }

        // (32,32) table (64x32)
        drawRect(im, 34, 43, 60, 7, OUTLINE);
        fillRect(im, 35, 44, 58, 2, WOOD_HI);
        fillRect(im, 35, 46, 58, 3, WOOD_MID);
        // Legs & stretcher
        drawRect(im, 40, 50, 6, 14, OUTLINE);
        fillRect(im, 41, 50, 4, 13, WOOD_DARK);
        drawRect(im, 82, 50, 6, 14, OUTLINE);
        fillRect(im, 83, 50, 4, 13, WOOD_DARK);
        fillRect(im, 46, 56, 36, 3, WOOD_MID);
        // Candlestick & foamy tankard on table
        fillRect(im, 47, 37, 4, 6, GOLD_MID);
        fillRect(im, 48, 35, 2, 2, PURE_WHITE);
        setPixel(im, 48, 33, FIRE_HI);
        setPixel(im, 49, 34, FIRE_LIGHT);
        drawRect(im, 71, 36, 8, 7, OUTLINE);
        fillRect(im, 72, 37, 6, 5, WOOD_LIGHT);
        fillRect(im, 72, 36, 6, 2, PURE_WHITE);

        // (96,32) anvil (32x32)
        drawRect(im, 102, 52, 20, 12, OUTLINE);
        fillRect(im, 103, 53, 18, 10, WOOD_MID);
        fillRect(im, 103, 55, 18, 2, STEEL_DARK);
        fillRect(im, 100, 44, 24, 8, STEEL_DARK);
        fillRect(im, 97, 41, 29, 5, STEEL_MID);
        fillRect(im, 101, 41, 20, 2, STEEL_HI);

        // (128,32) barrel (32x32)
        drawRect(im, 134, 38, 20, 26, OUTLINE);
        fillRect(im, 135, 39, 18, 24, WOOD_MID);
        for (int x = 138; x <= 150; x += 4) fillRect(im, x, 39, 1, 24, WOOD_DARK);
        fillRect(im, 135, 39, 4, 24, WOOD_LIGHT);
        fillRect(im, 135, 43, 18, 3, STEEL_DARK);
        fillRect(im, 135, 55, 18, 3, STEEL_DARK);
        fillRect(im, 136, 43, 5, 1, STEEL_HI);
        fillRect(im, 149, 51, 3, 2, GOLD_HI);

        // (160,0) candle_stand (32x64)
        fillRect(im, 174, 16, 4, 46, OUTLINE);
        fillRect(im, 175, 16, 2, 46, STEEL_MID);
        fillRect(im, 168, 60, 16, 4, OUTLINE);
        fillRect(im, 169, 61, 14, 2, STEEL_LIGHT);
        fillRect(im, 166, 17, 20, 3, GOLD_MID);
        for (int cx : new int[]{167, 175, 183}) {
            fillRect(im, cx, 11, 3, 6, PURE_WHITE);
            setPixel(im, cx + 1, 8, FIRE_HI);
            setPixel(im, cx + 1, 9, FIRE_LIGHT);
            setPixel(im, cx + 1, 10, FIRE_MID);
        }

        // (192,32) crate_stack (32x32)
        drawRect(im, 194, 46, 17, 18, OUTLINE);
        fillRect(im, 195, 47, 15, 16, WOOD_MID);
        fillRect(im, 195, 47, 15, 2, WOOD_HI);
        drawRect(im, 205, 48, 15, 16, OUTLINE);
        fillRect(im, 206, 49, 13, 14, WOOD_LIGHT);
        drawRect(im, 198, 34, 14, 13, OUTLINE);
        fillRect(im, 199, 35, 12, 11, WOOD_MID);
        fillRect(im, 199, 35, 12, 2, WOOD_HI);

        // (224,32) hearth (32x32)
        drawRect(im, 226, 36, 28, 28, OUTLINE);
        fillRect(im, 227, 37, 26, 26, STONE_MID);
        fillRect(im, 225, 34, 30, 4, OUTLINE);
        fillRect(im, 226, 35, 28, 2, STONE_HI);
        fillRect(im, 231, 45, 18, 18, 0xFF1a0d0a);
        // Crackling logs & bright hearth fire
        fillRect(im, 233, 59, 14, 4, WOOD_DARK);
        fillCircle(im, 240, 55, 5, FIRE_DARK);
        fillCircle(im, 240, 54, 4, FIRE_MID);
        fillCircle(im, 240, 54, 2, FIRE_HI);
        setPixel(im, 240, 52, PURE_WHITE);

        return im;
    }

    // =========================================================================
    // 4. SEAMLESS DUAL-LAYER PARALLAX BACKGROUNDS (960x1080)
    // Top (0..539): Far Layer   |   Bottom (540..1079): Near Layer (transparent sky)
    // =========================================================================
    private static BufferedImage buildTownParallax() {
        final int W = 960;
        BufferedImage im = new BufferedImage(W, 1080, BufferedImage.TYPE_INT_ARGB);

        // Far Sky Gradient (0..539)
        for (int y = 0; y < 540; y++) {
            float t = y / 540f;
            int r = (int) (78 + t * 92);
            int g = (int) (145 + t * 76);
            int b = (int) (218 + t * 30);
            int c = 0xFF000000 | (r << 16) | (g << 8) | b;
            for (int x = 0; x < W; x++) setPixel(im, x, y, c);
        }

        // Seamless Wrapped Fluffy Pixel Clouds
        for (int[] cl : new int[][]{{90, 95, 28}, {310, 72, 24}, {560, 110, 32}, {810, 82, 26}}) {
            drawWrappedCloud(im, W, cl[0], cl[1], cl[2]);
        }

        // Seamless Periodic Mountain Range + Distant Castle Citadel Silhouette
        for (int x = 0; x < W; x++) {
            double ang = 2.0 * Math.PI * x / W;
            double h = 320 + Math.sin(ang * 2) * 52 + Math.cos(ang * 5 + 0.6) * 24 + Math.sin(ang * 9) * 8;
            for (int y = (int) h; y < 540; y++) {
                int c = (y < h + 6) ? 0xFF84a8cc : ((y < 430) ? 0xFF5d80a6 : 0xFF4b6b8f);
                setPixel(im, x, y, c);
            }
        }
        // Distant medieval castle keep on mountain crest (around x=480)
        fillRect(im, 452, 268, 56, 60, 0xFF4f6e91);
        fillRect(im, 444, 250, 16, 80, 0xFF476385);
        fillRect(im, 500, 254, 16, 76, 0xFF476385);
        for (int tx : new int[]{444, 500}) {
            for (int y = 0; y < 14; y++) {
                fillRect(im, tx + y / 2, 236 + y, 16 - y, 1, 0xFF3a5170);
            }
        }
        setPixel(im, 478, 288, GOLD_HI);
        setPixel(im, 482, 288, GOLD_HI);

        // Near Layer (540..1079, transparent sky): Rolling emerald hills + distant village rooftops
        for (int x = 0; x < W; x++) {
            double ang = 2.0 * Math.PI * x / W;
            double hBack = 840 + Math.sin(ang * 3 + 1.1) * 28 + Math.cos(ang * 6) * 12;
            for (int y = (int) hBack; y < 1080; y++) {
                setPixel(im, x, y, (y < hBack + 6) ? GRASS_MID : GRASS_DARK);
            }
            double hFront = 920 + Math.sin(ang * 2 + 2.4) * 22 + Math.cos(ang * 7) * 9;
            for (int y = (int) hFront; y < 1080; y++) {
                setPixel(im, x, y, (y < hFront + 5) ? GRASS_HI : GRASS_DEEP);
            }
        }
        // Distant medieval cottages & spire along the near hillside (seamlessly wrapped)
        for (int[] house : new int[][]{{120, 825, 42, 34}, {260, 845, 36, 30}, {520, 818, 48, 38}, {760, 838, 40, 32}}) {
            drawDistantVillageHouse(im, W, house[0], house[1], house[2], house[3]);
        }

        return im;
    }

    private static void drawWrappedCloud(BufferedImage im, int w, int cx, int cy, int r) {
        for (int ox : new int[]{0, -w, w}) {
            fillCircle(im, cx + ox, cy, r, PURE_WHITE);
            fillCircle(im, cx + ox + r, cy - 4, (int) (r * 1.15), PURE_WHITE);
            fillCircle(im, cx + ox + r * 2, cy + 2, (int) (r * 0.85), 0xFFdbe8f7);
        }
    }

    private static void drawDistantVillageHouse(BufferedImage im, int w, int x0, int y0, int hw, int hh) {
        for (int ox : new int[]{0, -w, w}) {
            int bx = x0 + ox;
            fillRect(im, bx, y0, hw, hh, 0xFF7a6e5f);
            for (int dy = 0; dy < 16; dy++) {
                int half = (dy * (hw / 2 + 4)) / 16;
                fillRect(im, bx + hw / 2 - half, y0 - 16 + dy, half * 2, 1, TERRA_DARK);
            }
            fillRect(im, bx + hw / 2 - 4, y0 + 8, 8, 8, FIRE_HI);
        }
    }

    private static BufferedImage buildForestParallax() {
        final int W = 960;
        BufferedImage im = new BufferedImage(W, 1080, BufferedImage.TYPE_INT_ARGB);

        // Far Misty Canopy Sky (0..539)
        for (int y = 0; y < 540; y++) {
            float t = y / 540f;
            int r = (int) (26 + t * 38);
            int g = (int) (68 + t * 62);
            int b = (int) (72 + t * 44);
            int c = 0xFF000000 | (r << 16) | (g << 8) | b;
            for (int x = 0; x < W; x++) setPixel(im, x, y, c);
        }
        // Misty far pine & oak silhouettes (periodic spacing divides 960 evenly: 48px)
        for (int tx = 0; tx < W; tx += 48) {
            for (int ox : new int[]{0, -W, W}) {
                int px = tx + ox;
                int top = 175 + ((tx * 7) % 55);
                fillRect(im, px + 14, top + 20, 14, 540 - (top + 20), 0xFF1c4234);
                fillCircle(im, px + 21, top + 20, 32, 0xFF23523f);
            }
        }
        // Soft ground mist band
        for (int y = 430; y < 540; y++) {
            int alpha = (y - 430) * 120 / 110;
            int mist = (alpha << 24) | 0x99ccb8;
            for (int x = 0; x < W; x++) {
                int bg = im.getRGB(x, y);
                setPixel(im, x, y, blendColor(bg, mist));
            }
        }

        // Near Layer (540..1079, transparent sky): Ancient shaded trunks & canopy arches
        for (int tx = 0; tx < W; tx += 120) {
            for (int ox : new int[]{0, -W, W}) {
                int px = tx + ox + 20;
                fillRect(im, px, 590, 32, 490, 0xFF14291b);
                fillRect(im, px + 4, 590, 8, 490, 0xFF22422c);
                fillCircle(im, px + 16, 610, 56, 0xFF1a3b24);
                fillCircle(im, px + 36, 635, 42, 0xFF244f31);
            }
        }
        // Undergrowth rolling floor
        for (int x = 0; x < W; x++) {
            double ang = 2.0 * Math.PI * x / W;
            double h = 985 + Math.sin(ang * 6) * 14 + Math.cos(ang * 11) * 7;
            for (int y = (int) h; y < 1080; y++) {
                setPixel(im, x, y, (y < h + 5) ? GRASS_DARK : 0xFF0e1f14);
            }
        }
        return im;
    }

    private static BufferedImage buildDungeonParallax() {
        final int W = 960;
        BufferedImage im = new BufferedImage(W, 1080, BufferedImage.TYPE_INT_ARGB);

        // Far Layer (0..539): Deep Gothic cavern & recessed stone arches
        for (int y = 0; y < 540; y++) {
            float t = y / 540f;
            int r = (int) (12 + t * 14);
            int g = (int) (14 + t * 16);
            int b = (int) (24 + t * 22);
            int c = 0xFF000000 | (r << 16) | (g << 8) | b;
            for (int x = 0; x < W; x++) setPixel(im, x, y, c);
        }
        // Recessed Gothic pointed-arch colonnades (spacing 120 divides 960 evenly)
        for (int px = 0; px < W; px += 120) {
            fillRect(im, px, 110, 24, 430, 0xFF161a26);
            fillRect(im, px + 4, 110, 4, 430, 0xFF1f2536);
            // Pointed arch span across gap
            for (int dx = 24; dx < 120; dx++) {
                int distMid = Math.abs(dx - 72);
                int archY = 120 + (48 - distMid) * (48 - distMid) / 36;
                fillRect(im, px + dx, 110, 1, Math.max(10, archY - 110), 0xFF161a26);
            }
        }

        // Near Layer (540..1079, transparent upper area): Foreground stone columns & chains
        for (int px = 48; px < W; px += 192) {
            for (int ox : new int[]{0, -W, W}) {
                int cx = px + ox;
                fillRect(im, cx, 570, 36, 510, 0xFF0f121c);
                fillRect(im, cx + 5, 570, 7, 510, 0xFF1b2133);
                fillRect(im, cx - 6, 570, 48, 18, 0xFF1b2133);
                // Hanging iron chains
                for (int y = 588; y < 740; y += 6) {
                    fillRect(im, cx + 66, y, 4, 4, 0xFF1c2130);
                }
            }
        }
        return im;
    }

    // =========================================================================
    // 5. NPCs (96x32: 3 frames of 32x32, feet at y=31)
    // =========================================================================
    private static BufferedImage buildNPCs() {
        BufferedImage im = new BufferedImage(96, 32, BufferedImage.TYPE_INT_ARGB);

        // 0: Instructor Gareth (Veteran knight with white beard, gold trim & red cape/scarf)
        drawNpcCharacter(im, 0, STEEL_DARK, STEEL_MID, STEEL_HI, RED_HEART, GOLD_HI, PURE_WHITE, 0);

        // 1: Scout Lyra (Hooded emerald ranger with blonde hair & cyan scarf)
        drawNpcCharacter(im, 32, GRASS_DEEP, SLIME_DARK, SLIME_MID, CYAN_LIGHT, GOLD_LIGHT, GOLD_HI, 1);

        // 2: Master Forger Vorn (Stout blacksmith with leather apron, amber goggles & beard)
        drawNpcCharacter(im, 64, LEATHER_DARK, LEATHER_MID, LEATHER_LIGHT, FIRE_LIGHT, STEEL_HI, WOOD_MID, 2);

        return im;
    }

    private static void drawNpcCharacter(BufferedImage im, int ox, int legCol, int bodyDark, int bodyMain,
                                         int scarfCol, int trimCol, int hairCol, int styleIdx) {
        int cx = ox + 16;

        // Cape / Hood silhouette behind body
        if (styleIdx == 0) {
            fillRect(im, cx - 7, 14, 14, 13, RED_DARK);
            fillRect(im, cx - 7, 14, 2, 13, OUTLINE);
        } else if (styleIdx == 1) {
            // Ranger hood & cloak
            drawRect(im, cx - 6, 3, 12, 11, OUTLINE);
            fillRect(im, cx - 5, 4, 10, 9, bodyMain);
            fillRect(im, cx - 7, 14, 14, 12, bodyDark);
        }

        // Head & Face
        drawRect(im, cx - 5, 5, 10, 10, OUTLINE);
        fillRect(im, cx - 4, 6, 8, 8, SKIN_MID);
        fillRect(im, cx - 4, 6, 8, 2, hairCol);
        // Eyes
        setPixel(im, cx - 2, 10, OUTLINE);
        setPixel(im, cx + 2, 10, OUTLINE);
        setPixel(im, cx - 2, 9, SKIN_HI);

        if (styleIdx == 0) {
            // Gareth's white beard & brow
            fillRect(im, cx - 4, 12, 8, 4, PURE_WHITE);
            fillRect(im, cx - 3, 15, 6, 2, BONE_LIGHT);
        } else if (styleIdx == 2) {
            // Vorn's amber forge goggles & thick beard
            fillRect(im, cx - 5, 7, 10, 3, OUTLINE);
            fillRect(im, cx - 4, 8, 3, 2, FIRE_HI);
            fillRect(im, cx + 1, 8, 3, 2, FIRE_HI);
            fillRect(im, cx - 4, 12, 8, 4, hairCol);
        }

        // Scarf / Collar
        fillRect(im, cx - 5, 15, 10, 3, OUTLINE);
        fillRect(im, cx - 4, 16, 8, 2, scarfCol);

        // Torso & Armor / Apron
        int torsoW = (styleIdx == 2) ? 14 : 12;
        int tx = cx - torsoW / 2;
        drawRect(im, tx, 17, torsoW, 9, OUTLINE);
        fillRect(im, tx + 1, 18, torsoW - 2, 7, bodyMain);
        fillRect(im, cx - 1, 18, 2, 7, trimCol);
        fillRect(im, tx + 1, 23, torsoW - 2, 2, bodyDark);

        // Arms & Boots (feet flush at y=31!)
        fillRect(im, tx - 2, 18, 2, 6, OUTLINE);
        fillRect(im, tx - 1, 19, 1, 4, SKIN_DARK);
        fillRect(im, tx + torsoW, 18, 2, 6, OUTLINE);
        fillRect(im, tx + torsoW, 19, 1, 4, SKIN_MID);

        // Legs & grounded boots (bottom at y=31)
        drawRect(im, cx - 5, 26, 4, 6, OUTLINE);
        fillRect(im, cx - 4, 27, 2, 4, legCol);
        drawRect(im, cx + 1, 26, 4, 6, OUTLINE);
        fillRect(im, cx + 2, 27, 2, 4, legCol);
    }

    // =========================================================================
    // 6. TRAINING DUMMY (64x32: 2 frames of 32x32, base at y=31)
    // =========================================================================
    private static BufferedImage buildTrainingDummy() {
        BufferedImage im = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        drawDummyFrame(im, 0, 0);
        drawDummyFrame(im, 32, 3);
        return im;
    }

    private static void drawDummyFrame(BufferedImage im, int ox, int tilt) {
        int cx = ox + 16;
        // Grounded sturdy oak base (y=28..31)
        drawRect(im, cx - 8, 28, 16, 4, OUTLINE);
        fillRect(im, cx - 7, 29, 14, 2, WOOD_DARK);
        fillRect(im, cx - 6, 29, 12, 1, WOOD_MID);
        // Oak post
        drawRect(im, cx - 2, 21, 4, 8, OUTLINE);
        fillRect(im, cx - 1, 21, 2, 7, WOOD_MID);

        // Tilted upper assembly
        int tx = cx + tilt;
        // Crossbar arms
        drawRect(im, tx - 10, 12, 20, 4, OUTLINE);
        fillRect(im, tx - 9, 13, 18, 2, WOOD_LIGHT);
        // Straw torso sack + bullseye target
        drawRect(im, tx - 6, 11, 12, 12, OUTLINE);
        fillRect(im, tx - 5, 12, 10, 10, GOLD_MID);
        fillRect(im, tx - 5, 12, 3, 10, GOLD_HI);
        fillCircle(im, tx, 17, 4, RED_HEART);
        fillCircle(im, tx, 17, 2, PURE_WHITE);
        setPixel(im, tx, 17, RED_HEART);
        // Straw head
        drawRect(im, tx - 4, 3, 8, 8, OUTLINE);
        fillRect(im, tx - 3, 4, 6, 6, GOLD_HI);
        setPixel(im, tx - 1, 2, GOLD_MID);
        setPixel(im, tx + 2, 2, GOLD_MID);
        setPixel(im, tx - 1, 7, WOOD_DARK);
        setPixel(im, tx + 1, 7, WOOD_DARK);
    }

    // =========================================================================
    // 7. TIER 2 BOSS: MALAKOR - VOID ARCHON (256x64: 4 frames of 64x64)
    // =========================================================================
    private static BufferedImage buildMalakorBoss() {
        BufferedImage im = new BufferedImage(256, 64, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < 4; f++) {
            int ox = f * 64;
            int cx = ox + 32;
            int bob = (f == 1) ? -1 : (f == 2) ? -2 : (f == 3 ? -1 : 0);
            int wingLift = (f == 1) ? -2 : (f == 2) ? -4 : (f == 3 ? -1 : 0);

            // Feathered Shadowy Void Wings (left & right)
            for (int side : new int[]{-1, 1}) {
                for (int layer = 0; layer < 4; layer++) {
                    int baseY = 18 + bob + wingLift + layer * 6;
                    int span = 24 - layer * 3;
                    for (int dx = 8; dx <= span; dx++) {
                        int wy = baseY + (dx - 8) / 3;
                        int wx = cx + side * dx;
                        setPixel(im, wx, wy - 1, OUTLINE);
                        setPixel(im, wx, wy, (dx > span - 3) ? PURPLE_HI : (layer % 2 == 0 ? VOID_LIGHT : PURPLE_MID));
                        setPixel(im, wx, wy + 1, VOID_MID);
                        setPixel(im, wx, wy + 2, VOID_DARK);
                        setPixel(im, wx, wy + 3, OUTLINE);
                    }
                }
            }

            // Layered Tattered Abyssal Robe Skirt (bottom near y=58..60)
            for (int y = 40 + bob; y <= 59 + bob; y++) {
                int half = 11 + (y - (40 + bob)) / 4;
                for (int x = cx - half; x <= cx + half; x++) {
                    if (y > 55 + bob && ((x + f) % 5 == 0)) continue; // tattered hem
                    boolean rim = (x == cx - half || x == cx + half || y == 59 + bob);
                    int c = rim ? OUTLINE : ((y < 43 + bob) ? PURPLE_MID : ((x < cx - 3) ? VOID_LIGHT : VOID_DARK));
                    setPixel(im, x, y, c);
                }
            }

            // Armored Torso & Pauldrons
            drawRect(im, cx - 13, 21 + bob, 26, 20, OUTLINE);
            fillRect(im, cx - 12, 22 + bob, 24, 18, VOID_MID);
            fillRect(im, cx - 15, 20 + bob, 7, 7, OUTLINE);
            fillRect(im, cx - 14, 21 + bob, 5, 5, PURPLE_MID);
            fillRect(im, cx + 8, 20 + bob, 7, 7, OUTLINE);
            fillRect(im, cx + 9, 21 + bob, 5, 5, PURPLE_MID);
            // Gold & violet arcane filigree
            fillRect(im, cx - 10, 23 + bob, 20, 2, GOLD_MID);

            // Glowing Cyan Void Core
            fillCircle(im, cx, 31 + bob, 6, OUTLINE);
            fillCircle(im, cx, 31 + bob, 5, CYAN_DARK);
            fillCircle(im, cx, 31 + bob, 4, CYAN_MID);
            fillCircle(im, cx, 31 + bob, 2, (f == 3) ? PURE_WHITE : CYAN_HI);
            if (f == 3) {
                setPixel(im, cx - 6, 31 + bob, CYAN_HI);
                setPixel(im, cx + 6, 31 + bob, CYAN_HI);
            }

            // Obsidian Horned Crown & Helm
            drawRect(im, cx - 9, 8 + bob, 18, 13, OUTLINE);
            fillRect(im, cx - 8, 9 + bob, 16, 11, VOID_DARK);
            fillRect(im, cx - 7, 9 + bob, 14, 3, VOID_MID);
            // Curved Obsidian Horns
            for (int h = 0; h < 8; h++) {
                int off = h / 2;
                fillRect(im, cx - 10 - off, 10 + bob - h, 3, 2, (h > 5) ? PURPLE_HI : PURPLE_MID);
                fillRect(im, cx + 7 + off, 10 + bob - h, 3, 2, (h > 5) ? PURPLE_HI : PURPLE_MID);
            }
            // Central Crown Gem & Piercing Cyan Void Eyes
            fillRect(im, cx - 1, 7 + bob, 2, 3, CYAN_HI);
            fillRect(im, cx - 5, 14 + bob, 4, 2, CYAN_HI);
            setPixel(im, cx - 4, 14 + bob, PURE_WHITE);
            fillRect(im, cx + 2, 14 + bob, 4, 2, CYAN_HI);
            setPixel(im, cx + 3, 14 + bob, PURE_WHITE);
        }
        return im;
    }

    // =========================================================================
    // Helper Utilities
    // =========================================================================
    private static void fillOutlinedCircle(BufferedImage im, int cx, int cy, int r, int outCol, int fillCol) {
        fillCircle(im, cx, cy, r, outCol);
        fillCircle(im, cx, cy, Math.max(1, r - 1), fillCol);
    }

    private static int hash(int x, int y) {
        int n = x * 374761393 + y * 668265263;
        n = (n ^ (n >> 13)) * 1274126177;
        return (n ^ (n >> 16)) & 0x7FFFFFFF;
    }

    private static int blendColor(int bg, int fg) {
        int a = (fg >>> 24) & 0xFF;
        int inv = 255 - a;
        int r = (((bg >> 16) & 0xFF) * inv + ((fg >> 16) & 0xFF) * a) / 255;
        int g = (((bg >> 8) & 0xFF) * inv + ((fg >> 8) & 0xFF) * a) / 255;
        int b = ((bg & 0xFF) * inv + (fg & 0xFF) * a) / 255;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int adjustBrightness(int argb, double factor) {
        int a = (argb >>> 24) & 0xFF;
        int r = Math.min(255, Math.max(0, (int) (((argb >> 16) & 0xFF) * factor)));
        int g = Math.min(255, Math.max(0, (int) (((argb >> 8) & 0xFF) * factor)));
        int b = Math.min(255, Math.max(0, (int) ((argb & 0xFF) * factor)));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
