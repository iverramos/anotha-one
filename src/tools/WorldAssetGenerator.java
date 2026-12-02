package tools;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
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

        // Modular Buildings & Interior Furniture (256x128) + Local Gothic Environment Assets
        write(buildArchitectureSheet(), root.resolve("buildings/medieval/architecture.png"));
        write(buildInteriorProps(),     root.resolve("buildings/interiors/props.png"));
        write(buildAngelStatue(),       root.resolve("buildings/medieval/angel_statue.png"));
        write(buildWeepingWillow(),     root.resolve("buildings/medieval/weeping_willow.png"));

        // Seamless Dual-Layer Parallax Backgrounds (960x1080: top=far, bottom=near)
        BufferedImage harborP = buildSeamlessParallaxFromGenerated(
                root.resolve("backgrounds/generated/bg_harbor.png"), false, true, 0xFF152730, 0xFF233e4a, 7);
        BufferedImage outskirtsP = buildSeamlessParallaxFromGenerated(
                root.resolve("backgrounds/generated/bg_outskirts.png"), true, true, 0xFF0e1c21, 0xFF172e33, 0);
        BufferedImage forestP = buildSeamlessParallaxFromGenerated(
                root.resolve("backgrounds/generated/bg_forest.png"), false, true, 0xFF0b1c1c, 0xFF13332d, 1);
        BufferedImage ruinsP = buildSeamlessParallaxFromGenerated(
                root.resolve("backgrounds/generated/bg_ruins.png"), true, true, 0xFF141118, 0xFF221c26, 2);
        BufferedImage cavernsP = buildSeamlessParallaxFromGenerated(
                root.resolve("backgrounds/generated/bg_caverns.png"), true, false, 0xFF09171e, 0xFF102833, 3);
        BufferedImage foundryP = buildSeamlessParallaxFromGenerated(
                root.resolve("backgrounds/generated/bg_foundry.png"), true, false, 0xFF18110c, 0xFF291b11, 4);
        BufferedImage courtyardP = buildSeamlessParallaxFromGenerated(
                root.resolve("backgrounds/generated/bg_courtyard.png"), true, true, 0xFF102224, 0xFF1a3634, 5);
        BufferedImage citadelP = buildSeamlessParallaxFromGenerated(
                root.resolve("backgrounds/generated/bg_citadel.png"), true, false, 0xFF0d0c18, 0xFF191529, 6);

        write(harborP,    root.resolve("backgrounds/harbor/parallax.png"));
        write(outskirtsP, root.resolve("backgrounds/outskirts/parallax.png"));
        write(harborP,    root.resolve("backgrounds/town/parallax.png"));
        write(forestP,    root.resolve("backgrounds/forest/parallax.png"));
        write(ruinsP,     root.resolve("backgrounds/ruins/parallax.png"));
        write(cavernsP,   root.resolve("backgrounds/caverns/parallax.png"));
        write(foundryP,   root.resolve("backgrounds/foundry/parallax.png"));
        write(courtyardP, root.resolve("backgrounds/courtyard/parallax.png"));
        write(citadelP,   root.resolve("backgrounds/citadel/parallax.png"));
        write(citadelP,   root.resolve("backgrounds/dungeon/parallax.png"));

        // Characters, NPCs, King Aldric, Dark-Gothic Bust Portraits sheet (128x128 x 15), Dummy & Tier 2 Boss
        write(buildNPCs(),                root.resolve("sprites/npcs/npcs.png"));
        write(buildKingAldric(),          root.resolve("sprites/npcs/king_aldric.png"));
        write(buildPortraitsSheet(root),  root.resolve("sprites/npcs/portraits.png"));
        write(buildTrainingDummy(),       root.resolve("sprites/enemies/dummy.png"));
        write(BossArt.buildVeyraStrip(),  root.resolve("sprites/bosses/malakor.png"));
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
                topHi = 0xFF4de363; topMid = 0xFF239c44; topDark = 0xFF13592f;
                wallHi = 0xFF394252; wallMid = 0xFF272e3b; wallDark = 0xFF181d26; mortar = 0xFF0d1017;
                bgWall = 0xFF242a36; bgDark = 0xFF161a24; accent = 0xFFf7b92c;
                break;
            case FOREST:
                topHi = 0xFF5ef56c; topMid = 0xFF28b848; topDark = 0xFF156b38;
                wallHi = 0xFF223c3f; wallMid = 0xFF172c30; wallDark = 0xFF0e1c20; mortar = 0xFF081014;
                bgWall = 0xFF0f1e22; bgDark = 0xFF091316; accent = 0xFF3ef0d8;
                break;
            case CASTLE:
                topHi = 0xFF91a2c4; topMid = 0xFF536080; topDark = 0xFF31394f;
                wallHi = 0xFF36405c; wallMid = 0xFF22293d; wallDark = 0xFF131724; mortar = 0xFF090b12;
                bgWall = 0xFF181c2b; bgDark = 0xFF0d101a; accent = 0xFFf7b92c;
                break;
            case UNDERGROUND:
                topHi = 0xFF66f7e4; topMid = 0xFF25a89e; topDark = 0xFF135e63;
                wallHi = 0xFF264454; wallMid = 0xFF162a36; wallDark = 0xFF0c1821; mortar = 0xFF070e14;
                bgWall = 0xFF0d1921; bgDark = 0xFF081017; accent = 0xFF3ef0d8;
                break;
            case RUINS:
                topHi = 0xFF7da352; topMid = 0xFF4e6e36; topDark = 0xFF2e4223;
                wallHi = 0xFF3c3442; wallMid = 0xFF27212b; wallDark = 0xFF17131a; mortar = 0xFF0b090e;
                bgWall = 0xFF211c24; bgDark = 0xFF141017; accent = 0xFFf28538;
                break;
            case DUNGEON:
            default:
                topHi = 0xFF5c7a85; topMid = 0xFF344954; topDark = 0xFF1d2b36;
                wallHi = 0xFF2d3b47; wallMid = 0xFF1c2630; wallDark = 0xFF10161e; mortar = 0xFF080b10;
                bgWall = 0xFF121821; bgDark = 0xFF090c12; accent = 0xFF3ad6f2;
                break;
        }

        boolean organicSoil = (style == BiomeStyle.FOREST || style == BiomeStyle.VILLAGE || style == BiomeStyle.RUINS);

        // Row 0 (y=0): Terrain & Functional Tiles
        drawBrickTile(im, 0, 0, wallHi, wallMid, wallDark, mortar, false, accent, 0);
        drawBrickTile(im, 14 * 32, 0, wallHi, wallMid, wallDark, mortar, false, accent, 1);

        drawSurfaceFloorTile(im, 1 * 32, 0, style, topHi, topMid, topDark, wallHi, wallMid, wallDark, mortar, accent, 0, false, false);
        drawSurfaceFloorTile(im, 10 * 32, 0, style, topHi, topMid, topDark, wallHi, wallMid, wallDark, mortar, accent, 1, false, false);
        drawSurfaceFloorTile(im, 11 * 32, 0, style, topHi, topMid, topDark, wallHi, wallMid, wallDark, mortar, accent, 2, false, false);

        drawSurfaceFloorTile(im, 12 * 32, 0, style, topHi, topMid, topDark, wallHi, wallMid, wallDark, mortar, accent, 0, true, false);
        drawSurfaceFloorTile(im, 13 * 32, 0, style, topHi, topMid, topDark, wallHi, wallMid, wallDark, mortar, accent, 0, false, true);

        drawSubsurfaceTile(im, 2 * 32, 0, wallHi, wallMid, wallDark, mortar, 0, organicSoil);
        drawSubsurfaceTile(im, 15 * 32, 0, wallHi, wallMid, wallDark, mortar, 1, organicSoil);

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
        int specHi = adjustBrightness(hi, 1.16);
        int softHi = adjustBrightness(hi, 1.07);
        int deepDk = adjustBrightness(dark, 0.84);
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
                    c = (ry == 0 && bx == 0) ? specHi : (ry == 0 ? hi : softHi);
                } else if (ry == 6 || bx == 14) {
                    c = (ry == 6 && bx == 14) ? deepDk : dark;
                } else {
                    int h = hash(x + var * 17, y + course * 11);
                    boolean bayer = ((x ^ y) & 1) == 0;
                    if (h % 7 == 0) c = softHi;
                    else if (h % 5 == 0) c = bayer ? deepDk : dark;
                    else if (bayer && ry <= 2) c = hi;
                    else c = mid;
                }

                // Weathered diagonal mortar cracks across variants 0 & 1
                if (var == 0 && ((x == 7 && y >= 9 && y <= 14) || (x == 8 && y >= 12 && y <= 15))) {
                    c = mortar;
                } else if (var == 1) {
                    if ((x == 11 && y >= 2 && y <= 6) || (x == 12 && y >= 5 && y <= 11)
                            || (x == 22 && y >= 17 && y <= 23) || (x == 21 && y >= 21 && y <= 26)) {
                        c = mortar;
                    }
                    if ((x == 10 && y == 4) || (x == 23 && y == 19)) c = specHi;
                }
                setPixel(im, ox + x, oy + y, c);
            }
        }

        if (overgrown) {
            int mossHi = adjustBrightness(accent, 1.24);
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
        } else if (var == 2) {
            // Subtle mossy crevice flecks
            int mossMid = adjustBrightness(accent, 0.72);
            int mossHi  = adjustBrightness(accent, 1.05);
            fillRect(im, ox + 4, oy + 7, 4, 2, mossMid);
            setPixel(im, ox + 5, oy + 7, mossHi);
            fillRect(im, ox + 19, oy + 23, 5, 2, mossMid);
            setPixel(im, ox + 21, oy + 23, mossHi);
        }
    }

    private static void drawSurfaceFloorTile(BufferedImage im, int ox, int oy, BiomeStyle style,
                                             int topHi, int topMid, int topDark,
                                             int subHi, int subMid, int subDark, int mortar, int accent,
                                             int var, boolean leftCorner, boolean rightCorner) {
        boolean organicSoil = (style == BiomeStyle.FOREST || style == BiomeStyle.VILLAGE || style == BiomeStyle.RUINS);
        drawSubsurfaceTile(im, ox, oy, subHi, subMid, subDark, mortar, var & 1, organicSoil);

        boolean stoneCap = (style == BiomeStyle.DUNGEON || style == BiomeStyle.CASTLE || style == BiomeStyle.UNDERGROUND);
        int dewHi = adjustBrightness(topHi, 1.18);
        for (int x = 0; x < 32; x++) {
            int overhang;
            if (stoneCap) {
                overhang = 8 + ((x == 7 || x == 15 || x == 23 || x == 31) ? 2 : 0);
            } else {
                int wave = (int) Math.round(Math.sin((x + var * 5) * 0.55) * 2.0);
                int tuft = ((x * 3 + var * 7) % 5 == 0) ? 3 : ((x % 3 == 0) ? 1 : 0);
                overhang = 8 + wave + tuft;
            }
            if (leftCorner && x < 4) overhang += (4 - x) * 2;
            if (rightCorner && x > 27) overhang += (x - 27) * 2;
            overhang = Math.min(16, Math.max(6, overhang));

            // Top crisp outline + layered turf dew highlight or beveled flagstone slab
            setPixel(im, ox + x, oy, OUTLINE);
            for (int y = 1; y <= overhang; y++) {
                int c;
                if (stoneCap && (x == 15 || x == 31) && y <= overhang - 1) {
                    c = mortar; // chipped paving flagstone seam
                } else if (stoneCap && (x == 16 || x == 0) && y < overhang - 1) {
                    c = dewHi;
                } else if (y <= 2) {
                    c = ((x + y + var) % 4 == 0) ? dewHi : topHi;
                } else if (y <= overhang - 3) {
                    c = ((x * 7 + y * 3 + var) % 5 == 0) ? topHi : topMid;
                } else if (y < overhang) {
                    c = topDark;
                } else {
                    c = OUTLINE;
                }
                setPixel(im, ox + x, oy + y, c);
            }
            // Layered pixel grass tips / torchlit stone overhang shadow
            if (!stoneCap && (x % 4 == 1) && overhang < 15) {
                setPixel(im, ox + x, oy + 1, dewHi);
                setPixel(im, ox + x, oy + overhang + 1, topDark);
            } else {
                setPixel(im, ox + x, oy + overhang + 1, mortar);
            }
            if ((x + var) % 2 == 0) setPixel(im, ox + x, oy + overhang + 2, subDark);
        }

        // Brass rivets on Castle / Foundry floor slabs
        if (style == BiomeStyle.CASTLE) {
            for (int rx : new int[]{4, 12, 20, 28}) {
                setPixel(im, ox + rx, oy + 4, GOLD_HI);
                setPixel(im, ox + rx + 1, oy + 4, GOLD_DARK);
            }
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

    private static void drawSubsurfaceTile(BufferedImage im, int ox, int oy, int hi, int mid, int dark, int mortar, int var, boolean organicSoil) {
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                int n = hash(x + var * 13, y * 3);
                if (organicSoil) {
                    int base = (n % 5 == 0) ? dark : ((n % 11 == 0) ? mortar : mid);
                    // Swirling organic root & loam veins (matches lush reference earth shading)
                    int band = (int) Math.round(Math.sin((x + y * 0.6 + var * 5) * 0.45) * 2.0);
                    if (((y + band + n % 3) % 7) == 0) base = dark;
                    if ((n % 17) == 0 && (x % 4 == 1)) base = hi;
                    setPixel(im, ox + x, oy + y, base);
                } else {
                    setPixel(im, ox + x, oy + y, (n % 7 == 0) ? dark : mortar);
                }
            }
        }
        if (organicSoil) {
            fillRoundedStone(im, ox + (var == 0 ? 4 : 16), oy + 12, 7, 5, hi, mid, dark);
            fillRoundedStone(im, ox + (var == 0 ? 19 : 5), oy + 22, 6, 4, hi, mid, dark);
            return;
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
        int hiSpec = adjustBrightness(hi, 1.14);
        int deep = adjustBrightness(dark, 0.82);
        for (int dy = 0; dy < h; dy++) {
            for (int dx = 0; dx < w; dx++) {
                boolean corner = (dx == 0 || dx == w - 1) && (dy == 0 || dy == h - 1);
                if (corner) continue;
                int c = mid;
                int bay = PixelCanvas.BAYER[(y + dy) & 3][(x + dx) & 3];
                if (dy == 0 && dx <= w - 3) c = (dx == 1) ? hiSpec : hi;
                else if (dx == 0 && dy <= h - 3) c = hi;
                else if (dy == h - 1 || dx == w - 1) c = (dy == h - 1 && dx >= w - 3) ? deep : dark;
                else if (dy == 1 && dx == 1) c = hiSpec;
                else if (dy == 1 && bay < 8) c = hi;
                else if (dy == h - 2 && bay >= 8) c = dark;
                else if (bay < 3) c = hi;
                else if (bay >= 13) c = dark;
                setPixel(im, x + dx, y + dy, c);
            }
        }
    }

    private static void drawBiomePlatform(BufferedImage im, int ox, int oy, BiomeStyle style) {
        boolean mossyWood = (style == BiomeStyle.FOREST || style == BiomeStyle.VILLAGE || style == BiomeStyle.RUINS);
        int hi = mossyWood ? 0xFF66f772 : ((style == BiomeStyle.CASTLE) ? 0xFF94a8c7 : (style == BiomeStyle.UNDERGROUND ? 0xFF56f5df : 0xFF7f8ca3));
        int light = mossyWood ? WOOD_HI : ((style == BiomeStyle.CASTLE) ? GOLD_LIGHT : (style == BiomeStyle.UNDERGROUND ? 0xFF2a6e7d : STEEL_MID));
        int mid = mossyWood ? WOOD_MID : ((style == BiomeStyle.CASTLE) ? 0xFF423c36 : (style == BiomeStyle.UNDERGROUND ? 0xFF152836 : STEEL_DARK));
        int dark = mossyWood ? WOOD_DARK : 0xFF121622;
        int patina = 0xFF3e8c78;

        // Top 11 pixels: wood-grain planks w/ iron nails & moss (organic) OR riveted dark-brass/iron plates w/ patina
        for (int x = 0; x < 32; x++) {
            setPixel(im, ox + x, oy, OUTLINE);
            int topC = ((x % 4 == 0) ? adjustBrightness(hi, 1.12) : hi);
            setPixel(im, ox + x, oy + 1, topC);
            setPixel(im, ox + x, oy + 2, ((x % 3 == 0) ? hi : light));
            int g3 = (mossyWood && (x % 8 == 0)) ? dark : light;
            setPixel(im, ox + x, oy + 3, g3);
            int g4 = ((x % 6 == 2) ? dark : mid);
            setPixel(im, ox + x, oy + 4, g4);
            int g5 = (!mossyWood && (x == 6 || x == 7 || x == 23 || x == 24)) ? patina : mid;
            setPixel(im, ox + x, oy + 5, g5);
            setPixel(im, ox + x, oy + 6, ((x % 7 == 0) ? light : mid));
            setPixel(im, ox + x, oy + 7, dark);
            setPixel(im, ox + x, oy + 8, OUTLINE);
            if (mossyWood && (x % 5 == 1 || x % 7 == 3)) {
                setPixel(im, ox + x, oy + 9, (x % 2 == 0) ? 0xFF28b848 : dark);
            }
        }
        // Plank joint splits / plate seam lines
        for (int jx : new int[]{10, 21}) {
            setPixel(im, ox + jx, oy + 2, dark);
            setPixel(im, ox + jx, oy + 4, OUTLINE);
            setPixel(im, ox + jx, oy + 6, dark);
        }

        for (int bx : new int[]{2, 14, 26}) {
            drawRect(im, ox + bx, oy + 1, 4, 10, OUTLINE);
            fillRect(im, ox + bx + 1, oy + 2, 2, 7, mossyWood ? WOOD_DARK : STEEL_MID);
            setPixel(im, ox + bx + 1, oy + 2, hi);
            setPixel(im, ox + bx + 2, oy + 3, light);
            setPixel(im, ox + bx + 1, oy + 6, dark);
            setPixel(im, ox + bx + 2, oy + 7, style == BiomeStyle.UNDERGROUND ? 0xFF3ef0d8 : GOLD_HI);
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
        drawSubsurfaceTile(im, ox, oy, STONE_HI, STONE_MID, STONE_DARK, MORTAR, 0, false);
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

    private static BufferedImage buildSeamlessParallaxFromGenerated(
            Path generatedFile, boolean cropEdges, boolean foliageNearLayer,
            int darkInkCol, int midSilhouetteCol, int fallbackKind) {
        final int W = 960;
        final int H = 540;
        final int lowW = 480;
        final int lowH = 270;

        BufferedImage farBase = null;
        if (generatedFile != null && Files.exists(generatedFile)) {
            try {
                BufferedImage raw = ImageIO.read(generatedFile.toFile());
                if (raw != null && raw.getWidth() > 64 && raw.getHeight() > 64) {
                    int sx = cropEdges ? (int) (raw.getWidth() * 0.09) : (int) (raw.getWidth() * 0.06);
                    int sw = Math.max(64, raw.getWidth() - sx * 2);
                    int sy = (int) (raw.getHeight() * 0.02);
                    int sh = Math.max(64, (int) (raw.getHeight() * 0.90));

                    // Step 1: Render slightly wider (lowW + blendW) so right overflow wraps onto left with ZERO seam!
                    final int blendW = 96;
                    final int extW = lowW + blendW;
                    BufferedImage lowExt = new BufferedImage(extW, lowH, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D lg = lowExt.createGraphics();
                    lg.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                            java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    lg.drawImage(raw, 0, 0, extW, lowH, sx, sy, sx + sw, sy + sh, null);
                    lg.dispose();

                    // Step 2: True zero-seam wrap — lowExt[lowW] continues lowExt[lowW-1] directly at x=0,
                    // smoothly cosine-blending into lowExt[blendW-1] over 96px (192px at final 2x scale)!
                    BufferedImage seamlessLow = new BufferedImage(lowW, lowH, BufferedImage.TYPE_INT_ARGB);
                    for (int y = 0; y < lowH; y++) {
                        for (int x = 0; x < lowW; x++) {
                            if (x < blendW) {
                                double t = (double) x / Math.max(1, blendW - 1);
                                double wLeft = 0.5 * (1.0 - Math.cos(Math.PI * t));
                                int wrapFromRightRgb = lowExt.getRGB(lowW + x, y);
                                int origLeftRgb = lowExt.getRGB(x, y);
                                seamlessLow.setRGB(x, y, lerpRgb(wrapFromRightRgb, origLeftRgb, wLeft));
                            } else {
                                seamlessLow.setRGB(x, y, lowExt.getRGB(x, y));
                            }
                        }
                    }

                    // Step 3: Nearest-neighbor 2x upscale to 960x540 crisp pixels
                    farBase = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D fg = farBase.createGraphics();
                    fg.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                            java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                    fg.drawImage(seamlessLow, 0, 0, W, H, null);
                    fg.dispose();
                }
            } catch (IOException ignored) {}
        }

        if (farBase == null) {
            BufferedImage fb = (fallbackKind == 1) ? buildForestParallax()
                    : ((fallbackKind == 3 || fallbackKind == 4 || fallbackKind == 6) ? buildDungeonParallax() : buildTownParallax());
            farBase = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
            Graphics2D fg = farBase.createGraphics();
            fg.drawImage(fb, 0, 0, W, H, 0, 0, W, H, null);
            fg.dispose();
        }

        BufferedImage out = new BufferedImage(W, H * 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D og = out.createGraphics();
        og.drawImage(farBase, 0, 0, null);
        og.dispose();

        // Build atmospheric Near Parallax strip (y = 540..1079) with layered perspective silhouettes
        if (foliageNearLayer) {
            // Hazy secondary atmospheric ridge/spire layer behind foreground silhouettes (strictly periodic across W!)
            int hazeRidge = lerpRgb(darkInkCol, midSilhouetteCol, 0.55);
            for (int x = 0; x < W; x++) {
                double ang = 2.0 * Math.PI * x / W;
                double farH = 986 + Math.sin(ang * 3 + 1.2) * 18 + Math.cos(ang * 7) * 7;
                int fyTop = (int) farH;
                for (int y = fyTop; y < 1080; y++) {
                    setPixel(out, x, y, (hazeRidge & 0x00FFFFFF) | 0x7A000000);
                }
            }
            // Crisp lower fern/bracken silhouettes along horizon (top sky left clean for generated canopies)
            for (int x = 0; x < W; x++) {
                double ang = 2.0 * Math.PI * x / W;
                double ridgeH = 1032 + Math.sin(ang * 5 + 0.4) * 14 + Math.cos(ang * 12) * 6;
                int topY = (int) ridgeH;
                for (int y = topY; y < 1080; y++) {
                    int c = (y < topY + 3) ? midSilhouetteCol : darkInkCol;
                    setPixel(out, x, y, (c & 0x00FFFFFF) | 0xDC000000);
                }
                if (x % 9 == 0) {
                    int tuftH = 5 + (hash(x, 7) % 9);
                    for (int ty = 1; ty <= tuftH; ty++) {
                        setPixel(out, x, Math.max(540, topY - ty), (darkInkCol & 0x00FFFFFF) | 0xD0000000);
                        setPixel(out, x + 1, Math.max(540, topY - ty / 2), (midSilhouetteCol & 0x00FFFFFF) | 0xB0000000);
                    }
                }
            }
        } else {
            // Subterranean / Cathedral Near Parallax: secondary distant pointed arches + slim buttress pillars
            int hazePillar = (midSilhouetteCol & 0x00FFFFFF) | 0x4C000000;
            for (int px = 180; px < W; px += 240) {
                for (int ox : new int[]{0, -W, W}) {
                    fillRect(out, px + ox, 600, 18, 480, hazePillar);
                }
            }
            int pillarSemi = (darkInkCol & 0x00FFFFFF) | 0x7E000000;
            int rimSemi = (midSilhouetteCol & 0x00FFFFFF) | 0x90000000;
            for (int px = 84; px < W; px += 240) {
                for (int ox : new int[]{0, -W, W}) {
                    int cx = px + ox;
                    fillRect(out, cx, 558, 28, 522, pillarSemi);
                    fillRect(out, cx + 4, 558, 5, 522, rimSemi);
                    fillRect(out, cx - 5, 558, 38, 12, rimSemi);
                    for (int cy = 570; cy < 640; cy += 6) {
                        fillRect(out, cx + 78, cy, 3, 4, rimSemi);
                    }
                }
            }
            for (int x = 0; x < W; x++) {
                double ang = 2.0 * Math.PI * x / W;
                int baseY = 552 + (int) Math.abs(Math.sin(ang * 4) * 14);
                for (int y = 540; y < baseY; y++) {
                    setPixel(out, x, y, pillarSemi);
                }
            }
        }
        return out;
    }

    private static int lerpRgb(int argbA, int argbB, double t) {
        int rA = (argbA >> 16) & 0xFF, gA = (argbA >> 8) & 0xFF, bA = argbA & 0xFF;
        int rB = (argbB >> 16) & 0xFF, gB = (argbB >> 8) & 0xFF, bB = argbB & 0xFF;
        int r = (int) Math.round(rA * (1.0 - t) + rB * t);
        int g = (int) Math.round(gA * (1.0 - t) + gB * t);
        int b = (int) Math.round(bA * (1.0 - t) + bB * t);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    // =========================================================================
    // 4. SEAMLESS DUAL-LAYER PARALLAX FALLBACKS (960x1080)
    // Top (0..539): Far Layer   |   Bottom (540..1079): Near Layer (transparent sky)
    // =========================================================================
    private static BufferedImage buildTownParallax() {
        final int W = 960;
        BufferedImage im = new BufferedImage(W, 1080, BufferedImage.TYPE_INT_ARGB);

        // Far Sky Gradient (0..539) - Moody Dark-Gothic Slate-Blue Sky
        for (int y = 0; y < 540; y++) {
            float t = y / 540f;
            int r = (int) (44 + t * 56);
            int g = (int) (78 + t * 62);
            int b = (int) (114 + t * 44);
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
            double h = 340 + Math.sin(ang * 2) * 44 + Math.cos(ang * 5 + 0.6) * 20 + Math.sin(ang * 9) * 8;
            for (int y = (int) h; y < 540; y++) {
                int c = (y < h + 6) ? 0xFF5d758f : ((y < 430) ? 0xFF3e5269 : 0xFF2f3f52);
                setPixel(im, x, y, c);
            }
        }
        // Distant medieval castle keep on mountain crest (around x=480)
        fillRect(im, 452, 282, 56, 62, 0xFF394a61);
        fillRect(im, 444, 264, 16, 80, 0xFF314054);
        fillRect(im, 500, 268, 16, 76, 0xFF314054);
        for (int tx : new int[]{444, 500}) {
            for (int y = 0; y < 14; y++) {
                fillRect(im, tx + y / 2, 250 + y, 16 - y, 1, 0xFF283447);
            }
        }
        setPixel(im, 478, 302, GOLD_HI);
        setPixel(im, 482, 302, GOLD_HI);

        // Near Layer (540..1079, transparent sky): Moody dark-olive hills + distant gothic roofs
        for (int x = 0; x < W; x++) {
            double ang = 2.0 * Math.PI * x / W;
            double hBack = 855 + Math.sin(ang * 3 + 1.1) * 26 + Math.cos(ang * 6) * 10;
            for (int y = (int) hBack; y < 1080; y++) {
                setPixel(im, x, y, (y < hBack + 6) ? 0xFF3a6332 : 0xFF234224);
            }
            double hFront = 930 + Math.sin(ang * 2 + 2.4) * 20 + Math.cos(ang * 7) * 8;
            for (int y = (int) hFront; y < 1080; y++) {
                setPixel(im, x, y, (y < hFront + 5) ? 0xFF4b7a38 : 0xFF19301a);
            }
        }
        for (int[] house : new int[][]{{120, 840, 42, 34}, {260, 860, 36, 30}, {520, 832, 48, 38}, {760, 852, 40, 32}}) {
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

        // Near Layer trunks & canopy arches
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
    // 5. FRIENDLY "GOOD GUY" NPCs (160x32: Light Royal-Blue, Sky-Azure & Silver)
    // 0: Gareth/Roderick/Caelum, 1: Kaelen/Elena/Valerie, 2: Vorn/Baelen/Theron,
    // 3: Royal City Guard (Halberd), 4: Eldoria Townsfolk Citizen
    // =========================================================================
    private static BufferedImage buildNPCs() {
        BufferedImage im = new BufferedImage(160, 32, BufferedImage.TYPE_INT_ARGB);
        final int ROYAL_DARK  = 0xFF1f4d9e;
        final int ROYAL_BLUE  = 0xFF3478e8;
        final int SKY_AZURE   = 0xFF78c8ff;
        final int SILVER_MID  = 0xFFc4d8f2;
        final int SILVER_HI   = 0xFFeef6ff;

        // 0: Gareth / Roderick / Sir Caelum
        drawNpcCharacter(im, 0, ROYAL_DARK, SILVER_MID, SILVER_HI, ROYAL_BLUE, GOLD_HI, PURE_WHITE, 0);

        // 1: Kaelen / Elena / Dame Valerie
        drawNpcCharacter(im, 32, ROYAL_DARK, ROYAL_BLUE, SKY_AZURE, SILVER_HI, GOLD_HI, BONE_HI, 1);

        // 2: Master Forger Vorn / Baelen / Archivist Theron
        drawNpcCharacter(im, 64, ROYAL_DARK, ROYAL_BLUE, SILVER_MID, SKY_AZURE, GOLD_HI, PURE_WHITE, 2);

        // 3: Royal City Guard (crested silver helm, royal-blue surcoat & upright gleaming halberd)
        drawNpcCharacter(im, 96, ROYAL_DARK, SILVER_MID, SILVER_HI, ROYAL_BLUE, GOLD_HI, BONE_HI, 3);

        // 4: Eldoria Townsfolk Citizen (cream tunic, sky-azure shoulder cape & woven market lantern)
        drawNpcCharacter(im, 128, LEATHER_DARK, CREAM_MID, CREAM_HI, SKY_AZURE, ROYAL_BLUE, WOOD_LIGHT, 4);

        return im;
    }

    private static void drawNpcCharacter(BufferedImage im, int ox, int legCol, int bodyDark, int bodyMain,
                                         int scarfCol, int trimCol, int hairCol, int styleIdx) {
        int cx = ox + 16;
        final int ROYAL_DARK = 0xFF1a3c7a;
        final int ROYAL_BLUE = 0xFF2f72e0;
        final int SKY_AZURE  = 0xFF7dcaff;
        final int CLOAK_DK   = (styleIdx == 4) ? 0xFF234b8a : ROYAL_DARK;
        final int CLOAK_MID  = (styleIdx == 4) ? 0xFF3a74c4 : ROYAL_BLUE;
        final int CLOAK_HI   = SKY_AZURE;

        // Tapered layered cloak / cape behind torso with diagonal fold shading
        int capeTop = (styleIdx == 1) ? 12 : 14;
        int capeBot = (styleIdx == 4) ? 23 : 27;
        for (int y = capeTop; y <= capeBot; y++) {
            int half = 5 + (y - capeTop) / 4;
            for (int dx = -half; dx <= half; dx++) {
                int c = (dx <= -half + 2) ? CLOAK_HI : ((dx >= half - 1) ? CLOAK_DK : CLOAK_MID);
                setPixel(im, cx + dx, y, c);
            }
        }

        // Legs & shaded boots with knee highlights (bottom y=30 before outline)
        fillRect(im, cx - 4, 25, 3, 6, legCol);
        fillRect(im, cx - 4, 25, 2, 2, adjustBrightness(legCol, 1.25));
        fillRect(im, cx - 4, 29, 3, 2, LEATHER_DARK);
        fillRect(im, cx + 1, 25, 3, 6, legCol);
        fillRect(im, cx + 1, 25, 2, 2, adjustBrightness(legCol, 1.25));
        fillRect(im, cx + 1, 29, 3, 2, LEATHER_DARK);

        // Tapered torso: breastplate / surcoat / tunic with shoulder pauldrons & belt
        for (int y = 16; y <= 24; y++) {
            int half = (y <= 18) ? 5 : ((y <= 22) ? 4 : 5);
            for (int dx = -half; dx <= half; dx++) {
                int c;
                if (dx == 0 && styleIdx != 4) c = trimCol;
                else if (y == 16 || dx <= -half + 1) c = adjustBrightness(bodyMain, 1.12);
                else if (dx >= half - 1 || y == 24) c = bodyDark;
                else c = bodyMain;
                setPixel(im, cx + dx, y, c);
            }
        }
        // Leather belt & golden buckle
        fillRect(im, cx - 4, 22, 9, 2, LEATHER_DARK);
        fillRect(im, cx - 3, 22, 6, 1, LEATHER_MID);
        fillRect(im, cx - 1, 22, 2, 2, GOLD_HI);

        // Shoulder pauldrons / draped collar scarf
        fillEllipse(im, cx - 5, 17, 2, 2, (styleIdx == 4) ? CLOAK_HI : STEEL_HI);
        fillEllipse(im, cx + 5, 17, 2, 2, (styleIdx == 4) ? CLOAK_MID : STEEL_MID);
        fillRect(im, cx - 4, 15, 9, 2, scarfCol);
        fillRect(im, cx - 3, 15, 5, 1, adjustBrightness(scarfCol, 1.18));

        // Sleeved arms & hands
        fillRect(im, cx - 6, 18, 2, 5, bodyDark);
        setPixel(im, cx - 6, 18, bodyMain);
        setPixel(im, cx - 6, 23, SKIN_LIGHT);
        fillRect(im, cx + 5, 18, 2, 5, bodyDark);
        setPixel(im, cx + 5, 18, bodyMain);
        setPixel(im, cx + 5, 23, SKIN_LIGHT);

        // Sculpted rounded Head / Hood / Sallet Helm
        if (styleIdx == 3) {
            // Royal City Guard: crested silver sallet helm + flowing azure plume
            fillEllipse(im, cx, 3, 4, 2, ROYAL_BLUE);
            fillRect(im, cx - 3, 2, 5, 1, SKY_AZURE);
            fillEllipse(im, cx, 9, 5, 5, STEEL_MID);
            fillEllipse(im, cx - 1, 7, 3, 3, STEEL_HI);
            fillRect(im, cx - 3, 12, 7, 2, STEEL_DARK);
        } else {
            // Optional ranger hood framing head (style 1)
            if (styleIdx == 1) {
                fillEllipse(im, cx, 9, 6, 6, CLOAK_MID);
                fillRect(im, cx - 4, 4, 8, 2, CLOAK_HI);
            }
            // Natural warm rounded face
            fillEllipse(im, cx, 10, 4, 4, SKIN_LIGHT);
            fillRect(im, cx - 2, 7, 4, 2, SKIN_HI);
            fillRect(im, cx - 2, 12, 5, 2, SKIN_MID);
            // Hair / bangs
            if (styleIdx != 1) {
                fillEllipse(im, cx, 6, 4, 2, hairCol);
                fillRect(im, cx - 4, 6, 2, 4, adjustBrightness(hairCol, 0.85));
                fillRect(im, cx + 3, 6, 2, 4, adjustBrightness(hairCol, 0.85));
            }
            // Character-specific details: beard / goggles / expression
            if (styleIdx == 0) {
                fillEllipse(im, cx, 14, 4, 2, PURE_WHITE);
                fillRect(im, cx - 2, 15, 5, 2, 0xFFd8e4f5);
            } else if (styleIdx == 2) {
                fillRect(im, cx - 4, 7, 9, 3, OUTLINE);
                fillRect(im, cx - 3, 8, 3, 2, SKY_AZURE);
                fillRect(im, cx + 1, 8, 3, 2, SKY_AZURE);
                setPixel(im, cx - 3, 8, PURE_WHITE);
                setPixel(im, cx + 1, 8, PURE_WHITE);
                fillEllipse(im, cx, 14, 4, 2, hairCol);
            } else if (styleIdx == 4) {
                setPixel(im, cx - 1, 12, TERRA_MID);
                setPixel(im, cx, 12, TERRA_MID);
            }
        }

        // Guard upright halberd OR Townsfolk glowing brass street lantern
        if (styleIdx == 3) {
            fillRect(im, cx + 7, 5, 2, 25, WOOD_MID);
            fillRect(im, cx + 7, 5, 1, 25, WOOD_LIGHT);
            fillPolygonPoints(im, cx + 8, 1, cx + 12, 5, cx + 8, 9, STEEL_HI);
            fillRect(im, cx + 7, 2, 2, 6, PURE_WHITE);
        } else if (styleIdx == 4) {
            setPixel(im, cx + 8, 21, GOLD_DARK);
            fillRect(im, cx + 7, 22, 4, 5, GOLD_MID);
            fillRect(im, cx + 8, 23, 2, 3, FIRE_HI);
        }

        applyLocalOutline(im, ox, 32, 32, OUTLINE);

        if (styleIdx == 3) {
            fillRect(im, cx - 3, 9, 7, 2, OUTLINE);
            setPixel(im, cx - 2, 9, SKY_AZURE);
            setPixel(im, cx + 2, 9, SKY_AZURE);
        } else {
            setPixel(im, cx - 2, 10, OUTLINE);
            setPixel(im, cx + 2, 10, OUTLINE);
            setPixel(im, cx - 2, 9, PURE_WHITE);
            if (styleIdx == 4) setPixel(im, cx + 8, 24, PURE_WHITE);
        }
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

            // Tapered Gothic Abyssal Cloak & Tattered Mantle Hem
            for (int y = 26 + bob; y <= 60 + bob; y++) {
                int half = (y < 40 + bob) ? (8 + (y - (26 + bob)) / 4) : (12 + (y - (40 + bob)) / 3);
                for (int x = cx - half; x <= cx + half; x++) {
                    if (y > 55 + bob && ((x + f) % 4 == 0)) continue; // tattered hem
                    int fold = ((x - cx + y / 3 + f) % 5 == 0) ? VOID_LIGHT : VOID_DARK;
                    int c = (y < 39 + bob) ? ((Math.abs(x - cx) < 6) ? VOID_MID : VOID_DARK) : fold;
                    if (y > 41 + bob && Math.abs(x - cx) == half) c = PURPLE_MID;
                    setPixel(im, x, y, c);
                }
            }

            // Sculpted Tapered Cuirass & Rib-Armor (non-blocky silhouette)
            for (int y = 21 + bob; y <= 39 + bob; y++) {
                int half = 12 - (y - (21 + bob)) / 3;
                for (int x = cx - half; x <= cx + half; x++) {
                    int c = (Math.abs(x - cx) < half - 2) ? VOID_MID : VOID_DARK;
                    if (y == 22 + bob || y == 23 + bob) c = GOLD_MID;
                    else if ((y - bob) % 4 == 0 && Math.abs(x - cx) > 3) c = PURPLE_MID;
                    setPixel(im, x, y, c);
                }
            }
            // Spiked Gothic Crystal Pauldrons
            for (int side : new int[]{-1, 1}) {
                for (int py = 0; py < 8; py++) {
                    int pw = 7 - Math.abs(py - 3);
                    for (int px = 0; px < pw; px++) {
                        int c = (py < 3) ? PURPLE_HI : (px < 2 ? GOLD_LIGHT : PURPLE_MID);
                        setPixel(im, cx + side * (11 + px), 19 + bob + py, c);
                    }
                }
                setPixel(im, cx + side * 16, 17 + bob, CYAN_HI);
                setPixel(im, cx + side * 15, 18 + bob, PURPLE_HI);
            }

            // Tapered Horned Gothic Helm & Jaw (rounded crest, pointed chin)
            for (int y = 8 + bob; y <= 21 + bob; y++) {
                int half = (y < 14 + bob) ? (7 + (y - (8 + bob)) / 2) : (9 - (y - (14 + bob)) / 2);
                for (int x = cx - half; x <= cx + half; x++) {
                    int c = (y < 11 + bob) ? VOID_LIGHT : VOID_DARK;
                    if (Math.abs(x - cx) <= 1 && y >= 10 + bob) c = VOID_MID;
                    setPixel(im, x, y, c);
                }
            }
            // Curved Obsidian Crown Horns
            for (int h = 0; h < 10; h++) {
                int off = h / 2 + (h > 6 ? 1 : 0);
                fillRect(im, cx - 9 - off, 10 + bob - h, 3, 2, (h > 6) ? PURPLE_HI : PURPLE_MID);
                fillRect(im, cx + 6 + off, 10 + bob - h, 3, 2, (h > 6) ? PURPLE_HI : PURPLE_MID);
            }

            // Crisp dark-ink outline BEFORE drawing luminous runes, gem & piercing eyes
            applyLocalOutline(im, ox, 64, 64, OUTLINE);

            // Glowing Cyan Void Chest Core
            fillCircle(im, cx, 31 + bob, 6, OUTLINE);
            fillCircle(im, cx, 31 + bob, 5, CYAN_DARK);
            fillCircle(im, cx, 31 + bob, 4, CYAN_MID);
            fillCircle(im, cx, 31 + bob, 2, (f == 3) ? PURE_WHITE : CYAN_HI);
            if (f == 3) {
                setPixel(im, cx - 6, 31 + bob, CYAN_HI);
                setPixel(im, cx + 6, 31 + bob, CYAN_HI);
            }

            // Central Crown Gem & Piercing Cyan Void Eyes (with brow recess)
            fillRect(im, cx - 1, 7 + bob, 2, 3, CYAN_HI);
            fillRect(im, cx - 6, 13 + bob, 12, 3, OUTLINE);
            fillRect(im, cx - 5, 14 + bob, 4, 2, CYAN_HI);
            setPixel(im, cx - 4, 14 + bob, PURE_WHITE);
            fillRect(im, cx + 2, 14 + bob, 4, 2, CYAN_HI);
            setPixel(im, cx + 3, 14 + bob, PURE_WHITE);
        }
        return im;
    }

    // =========================================================================
    // 8. LOCAL DARK-GOTHIC SPRITES, KING ALDRIC & 15 PORTRAITS (64x64)
    // =========================================================================
    private static void drawTiledTintLayer(BufferedImage dst, BufferedImage src, int dstY0, int dstY1,
                                           int dstW, int srcMaxH, double rMul, double gMul, double bMul) {
        int sw = src.getWidth();
        int sh = Math.min(src.getHeight(), srcMaxH);
        int h = Math.min(sh, Math.max(0, dstY1 - dstY0));
        for (int y = 0; y < h; y++) {
            int sy = src.getHeight() - h + y;
            int dy = dstY0 + y;
            for (int dx = 0; dx < dstW; dx++) {
                int sx = dx % sw;
                int argb = src.getRGB(sx, sy);
                int a = (argb >>> 24) & 0xFF;
                if (a < 20) continue;
                int r = Math.min(255, (int) (((argb >> 16) & 0xFF) * rMul));
                int g = Math.min(255, (int) (((argb >> 8) & 0xFF) * gMul));
                int b = Math.min(255, (int) ((argb & 0xFF) * bMul));
                int tint = (a << 24) | (r << 16) | (g << 8) | b;
                int bg = dst.getRGB(dx, dy);
                setPixel(dst, dx, dy, (a >= 245) ? (0xFF000000 | tint) : blendColor(bg, tint));
            }
        }
    }

    private static BufferedImage buildAngelStatue() {
        // Custom 64x64 sculpted dark-gothic winged Angel Statue inspired by Ref Photo 1
        BufferedImage im = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        final int ST_DK  = 0xFF6e6556;
        final int ST_MID = 0xFF9e937e;
        final int ST_LT  = 0xFFc7bca6;
        final int ST_HI  = 0xFFe6dcc8;

        // Sweeping feathered stone wings (layered arches)
        for (int side : new int[]{-1, 1}) {
            for (int f = 0; f < 5; f++) {
                int y0 = 20 + f * 5;
                int span = 21 - f * 2;
                for (int dx = 5; dx <= span; dx++) {
                    int wy = y0 + (int) Math.round(Math.pow((dx - 5) / 8.0, 1.5)) + (f > 2 ? 2 : 0);
                    if (wy < 4 || wy > 50) continue;
                    int wx = 32 + side * dx;
                    int col = (dx > span - 3) ? ST_HI : (f % 2 == 0 ? ST_LT : ST_MID);
                    setPixel(im, wx, wy, col);
                    setPixel(im, wx, wy + 1, ST_MID);
                    setPixel(im, wx, wy + 2, ST_DK);
                }
            }
        }

        // Stepped carved plinth base
        fillRect(im, 14, 57, 36, 5, ST_DK);
        fillRect(im, 15, 57, 34, 2, ST_LT);
        fillRect(im, 18, 53, 28, 4, ST_MID);
        fillRect(im, 19, 53, 26, 1, ST_HI);

        // Draped limestone robes (flowing folds tapering upward)
        for (int y = 26; y <= 53; y++) {
            int half = 6 + (y - 26) / 6;
            for (int x = 32 - half; x <= 32 + half; x++) {
                int fold = ((x - 32 + y / 4) % 4 == 0) ? ST_HI : ((x < 32) ? ST_LT : ST_MID);
                if (x >= 32 + half - 2) fold = ST_DK;
                setPixel(im, x, y, fold);
            }
        }
        // Sculpted upper torso & arms (right arm across chest, left arm raised holding blessing flame)
        fillRect(im, 27, 22, 10, 9, ST_LT);
        fillRect(im, 27, 22, 4, 8, ST_HI);
        fillRect(im, 26, 28, 12, 3, ST_MID);
        // Raised right-side blessing arm
        for (int i = 0; i < 11; i++) {
            fillRect(im, 36 + i / 2, 24 - i, 3, 2, (i < 5) ? ST_LT : ST_HI);
        }
        // Flowing carved hair & serene visage
        fillEllipse(im, 32, 17, 5, 6, ST_LT);
        fillEllipse(im, 31, 16, 3, 4, ST_HI);
        fillRect(im, 25, 16, 3, 12, ST_MID);
        fillRect(im, 36, 16, 3, 12, ST_DK);
        // Horned Gothic Halo Crown arch (Ref 1 motif!)
        for (int i = 0; i < 11; i++) {
            int dx = 6 + (int) Math.round(Math.sin(i * 0.25) * 3.0);
            int hy = 13 - i;
            if (hy >= 2) {
                fillRect(im, 32 - dx, hy, 2, 2, (i > 6) ? ST_HI : ST_LT);
                fillRect(im, 31 + dx, hy, 2, 2, (i > 6) ? ST_HI : ST_LT);
            }
        }
        applyLocalOutline(im, 0, 64, 64, OUTLINE);
        // Subtle recessed eyes & golden offering light in raised palm
        setPixel(im, 30, 17, ST_DK);
        setPixel(im, 34, 17, ST_DK);
        fillCircle(im, 42, 11, 2, GOLD_HI);
        setPixel(im, 42, 11, PURE_WHITE);
        return im;
    }

    private static BufferedImage buildWeepingWillow() {
        // High-detail self-contained dark-gothic 224x192 pixel-art weeping willow
        BufferedImage im = new BufferedImage(224, 192, BufferedImage.TYPE_INT_ARGB);
        // 1. Gnarled tapered trunk + flared buttress roots + grooved 3-tone bark
        for (int y = 78; y < 191; y++) {
            int half = 11 + (int) Math.pow(Math.max(0, y - 140) / 14.0, 1.5);
            int sway = (int) Math.round(Math.sin(y * 0.06) * 3.0);
            for (int x = 112 + sway - half; x <= 112 + sway + half; x++) {
                int rel = x - (112 + sway);
                int c = (rel < -3) ? WOOD_LIGHT : ((rel > 4) ? WOOD_DARK : WOOD_MID);
                if (((x + y / 4) % 5 == 0) && Math.abs(rel) < half - 1) c = WOOD_DARK;
                setPixel(im, x, y, c);
            }
        }
        // Main forked limbs holding foliage canopies
        for (int i = 0; i < 42; i++) {
            fillRect(im, 108 - i, 96 - i / 2, 8, 5, (i % 4 == 0) ? WOOD_DARK : WOOD_MID);
            fillRect(im, 114 + i, 94 - i / 2, 8, 5, (i % 4 == 0) ? WOOD_DARK : WOOD_MID);
        }
        // 2. Layered pixel leaf clusters (deep pine shadow -> emerald mid -> luminous dew rim)
        int[][] clusters = {
                {112, 54, 48}, {68, 74, 38}, {156, 74, 38},
                {42, 92, 26},  {182, 92, 26}, {92, 34, 30}, {132, 34, 30}
        };
        for (int[] cl : clusters) {
            fillCircle(im, cl[0], cl[1], cl[2], 0xFF153322);
            fillCircle(im, cl[0] - 2, cl[1] - 3, cl[2] - 6, 0xFF214f32);
            fillCircle(im, cl[0] - 4, cl[1] - 6, cl[2] - 13, 0xFF337a47);
            fillCircle(im, cl[0] - 6, cl[1] - 8, Math.max(4, cl[2] - 20), 0xFF4fa85c);
        }
        // Pixel leaf dithering across canopy edges
        for (int y = 14; y < 120; y += 3) {
            for (int x = 18; x < 206; x += 3) {
                int a = (im.getRGB(x, y) >>> 24);
                if (a > 0 && hash(x, y) % 5 == 0) {
                    setPixel(im, x, y, (y < 52) ? 0xFF66cc72 : 0xFF1c422a);
                }
            }
        }
        // 3. Staggered draped pixel weeping vines
        for (int x = 22; x < 202; x += 5) {
            int distC = Math.abs(x - 112);
            int topY = 72 + distC / 5;
            int drop = 40 + (hash(x, 19) % 54);
            for (int y = topY; y < Math.min(182, topY + drop); y++) {
                int c = ((y - topY) > drop - 10) ? 0xFF4fa85c : ((x % 10 == 0) ? 0xFF214f32 : 0xFF337a47);
                setPixel(im, x, y, c);
                if ((y & 3) == 0) setPixel(im, x + 1, y, 0xFF153322);
            }
        }
        applyLocalOutline(im, 0, 224, 192, OUTLINE);
        return im;
    }

    private static BufferedImage buildKingAldric() {
        BufferedImage im = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        final int ROYAL_BLUE = 0xFF286ae0;
        final int ROYAL_DK   = 0xFF174094;
        final int SKY_AZURE  = 0xFF72c2ff;
        final int SILVER_HI  = 0xFFe8f4ff;
        final int SILVER_MID = 0xFFb5cce6;
        final int SILVER_DK  = 0xFF7187a6;
        final int CRIMSON    = 0xFFa81c30;

        for (int f = 0; f < 2; f++) {
            int ox = f * 32;
            int cx = ox + 16;

            // 1. Layered Regal Cape (royal blue outer + crimson underside peek + ermine white shoulder fur!)
            fillRect(im, cx - 9, 13, 18, 16, ROYAL_DK);
            fillRect(im, cx - 8, 13, 15, 15, ROYAL_BLUE);
            fillRect(im, cx - 8, 14, 4, 14, SKY_AZURE);
            fillRect(im, cx + 6, 15, 3, 12, CRIMSON);
            // Ermine fur collar & pauldrons
            fillRect(im, cx - 7, 13, 14, 3, PURE_WHITE);
            setPixel(im, cx - 5, 14, OUTLINE);
            setPixel(im, cx + 5, 14, OUTLINE);

            // 2. Sculpted King Head, Long Silver Locks & Proud White Beard
            fillRect(im, cx - 5, 7, 2, 7, SILVER_MID);
            fillRect(im, cx + 3, 7, 2, 7, SILVER_MID);
            fillRect(im, cx - 4, 6, 8, 8, SKIN_HI);
            fillRect(im, cx - 3, 7, 6, 2, SKIN_LIGHT);
            fillRect(im, cx - 4, 11, 8, 5, PURE_WHITE);
            fillRect(im, cx - 3, 15, 6, 2, SILVER_HI);
            // 5-Pointed Royal Crown w/ Crimson Velvet Cap & Sapphire Gem
            fillRect(im, cx - 4, 3, 8, 3, CRIMSON);
            fillRect(im, cx - 5, 4, 10, 3, GOLD_MID);
            fillRect(im, cx - 5, 4, 10, 1, GOLD_HI);
            setPixel(im, cx - 5, 2, GOLD_HI);
            setPixel(im, cx - 2, 1, GOLD_HI);
            setPixel(im, cx, 1, PURE_WHITE);
            setPixel(im, cx + 2, 1, GOLD_HI);
            setPixel(im, cx + 4, 2, GOLD_HI);
            setPixel(im, cx, 5, SKY_AZURE);

            // 3. Engraved Silver & Gold Breastplate + Greaves
            fillRect(im, cx - 5, 17, 10, 8, SILVER_DK);
            fillRect(im, cx - 5, 17, 8, 7, SILVER_MID);
            fillRect(im, cx - 4, 17, 5, 4, SILVER_HI);
            fillRect(im, cx - 1, 18, 2, 4, GOLD_HI); // royal sun crest
            fillRect(im, cx - 5, 22, 10, 2, GOLD_MID);
            fillRect(im, cx - 4, 25, 3, 6, ROYAL_BLUE);
            fillRect(im, cx + 1, 25, 3, 6, ROYAL_BLUE);
            fillRect(im, cx - 4, 28, 3, 3, SILVER_MID);
            fillRect(im, cx + 1, 28, 3, 3, SILVER_MID);

            // 4. Royal Greatsword (frame 0 grounded/poised, frame 1 raised in royal salute!)
            if (f == 0) {
                fillRect(im, cx + 6, 17, 3, 4, SILVER_HI);
                fillRect(im, cx + 5, 16, 6, 2, GOLD_HI);
                fillRect(im, cx + 7, 18, 2, 12, SILVER_HI);
                fillRect(im, cx + 8, 18, 1, 11, SILVER_MID);
            } else {
                fillRect(im, cx + 6, 11, 3, 7, SKIN_HI);
                fillRect(im, cx + 5, 11, 5, 2, GOLD_HI);
                fillRect(im, cx + 7, 1, 2, 10, PURE_WHITE);
                fillRect(im, cx + 8, 2, 1, 9, SKY_AZURE);
            }

            applyLocalOutline(im, ox, 32, 32, OUTLINE);

            // Crisp eyes drawn after outline
            setPixel(im, cx - 2, 9, OUTLINE);
            setPixel(im, cx + 2, 9, OUTLINE);
            setPixel(im, cx - 2, 8, SKIN_LIGHT);
        }
        return im;
    }

    private static BufferedImage buildPortraitsSheet(Path root) {
        final int SZ = 128;
        BufferedImage im = new BufferedImage(15 * SZ, SZ, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = im.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        for (int i = 0; i < 15; i++) {
            Path srcPath = root.resolve(String.format("sprites/npcs/portraits_src/portrait_%02d.png", i));
            boolean loaded = false;
            if (Files.exists(srcPath)) {
                try {
                    BufferedImage bust = ImageIO.read(srcPath.toFile());
                    if (bust != null) {
                        bust = refinePortraitPixelArt(bust);
                        g.drawImage(bust, i * SZ, 0, SZ, SZ, null);
                        loaded = true;
                    }
                } catch (IOException ignored) {}
            }
            if (!loaded) {
                BufferedImage fb = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
                drawPortrait(fb, 0, i);
                g.drawImage(fb, i * SZ, 0, SZ, SZ, null);
            }
        }
        g.dispose();
        return im;
    }

    /**
     * Preserves authentic warm dark-gothic skin tones, crowns, and shading on 128x128 pixel-art
     * portraits while removing semi-transparent edge fringes and enforcing a crisp 1px dark outline.
     */
    private static BufferedImage refinePortraitPixelArt(BufferedImage src) {
        int w = src.getWidth(), h = src.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        boolean[][] opaque = new boolean[w][h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = src.getRGB(x, y);
                int a = (argb >>> 24) & 0xFF;
                if (a < 110) {
                    out.setRGB(x, y, 0);
                } else {
                    int r = (argb >> 16) & 0xFF;
                    int g = (argb >> 8) & 0xFF;
                    int b = argb & 0xFF;
                    // Gentle contrast crispness so highlights pop without shifting natural skin hue
                    r = Math.min(255, Math.max(0, (int) Math.round((r - 128) * 1.08 + 131)));
                    g = Math.min(255, Math.max(0, (int) Math.round((g - 128) * 1.08 + 130)));
                    b = Math.min(255, Math.max(0, (int) Math.round((b - 128) * 1.07 + 129)));
                    out.setRGB(x, y, 0xFF000000 | (r << 16) | (g << 8) | b);
                    opaque[x][y] = true;
                }
            }
        }
        // Crisp 1px dark-ink silhouette outline around the bust
        int[] dxs = {-1, 1, 0, 0};
        int[] dys = {0, 0, -1, 1};
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (opaque[x][y]) continue;
                for (int k = 0; k < 4; k++) {
                    int nx = x + dxs[k], ny = y + dys[k];
                    if (nx >= 0 && nx < w && ny >= 0 && ny < h && opaque[nx][ny]) {
                        out.setRGB(x, y, OUTLINE);
                        break;
                    }
                }
            }
        }
        return out;
    }

    /**
     * Transforms friendly NPC bust portraits (King Aldric, Princess Isolde, Gareth, Kaelen, Vorn, Theron)
     * into a radiant light Royal-Blue, Sky-Azure & Silver heroic palette with a soft ivory/azure rim highlight
     * while preserving natural skin warmth, golden crowns/trim, and dark 1px silhouettes.
     */
    private static BufferedImage applyHeroicRoyalBlueSilverGrade(BufferedImage src) {
        int w = src.getWidth(), h = src.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        float[] hsb = new float[3];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = src.getRGB(x, y);
                int a = (argb >>> 24) & 0xFF;
                if (a < 16) {
                    out.setRGB(x, y, 0);
                    continue;
                }
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;
                java.awt.Color.RGBtoHSB(r, g, b, hsb);
                float hue = hsb[0]; // 0..1
                float sat = hsb[1];
                float bri = hsb[2];

                int nr = r, ng = g, nb = b;
                boolean isSkin = (hue >= 0.02f && hue <= 0.11f && sat >= 0.12f && sat <= 0.56f && bri >= 0.44f && y < h * 0.66);
                boolean isGold = (hue >= 0.08f && hue <= 0.16f && sat >= 0.38f && bri >= 0.36f);
                boolean isInk  = (bri < 0.13f);

                if (isInk) {
                    // Crisp deep midnight-navy outline
                    nr = Math.min(255, (int) (r * 0.85 + 6));
                    ng = Math.min(255, (int) (g * 0.90 + 10));
                    nb = Math.min(255, (int) (b * 1.10 + 22));
                } else if (isGold) {
                    // Keep warm luminous gold trim/crowns bright
                    nr = Math.min(255, (int) (r * 1.08 + 10));
                    ng = Math.min(255, (int) (g * 1.06 + 8));
                    nb = Math.min(255, (int) (b * 0.96 + 6));
                } else if (isSkin) {
                    // Bright, clean, healthy pale-ivory face tones
                    nr = Math.min(255, (int) (r * 1.06 + 8));
                    ng = Math.min(255, (int) (g * 1.05 + 8));
                    nb = Math.min(255, (int) (b * 1.06 + 10));
                } else if (sat > 0.24f && (hue < 0.06f || hue > 0.80f || (hue >= 0.20f && hue <= 0.48f))) {
                    // Shift dark crimson/green/plum cloaks & tunics into luminous Royal-Blue & Sky-Azure!
                    float targetHue = (bri > 0.52f) ? 0.56f : 0.60f; // sky-azure highlights -> royal blue mids
                    float targetSat = Math.min(0.82f, Math.max(0.46f, sat * 1.05f));
                    float targetBri = Math.min(0.98f, Math.max(0.32f, bri * 1.28f + 0.10f));
                    int rgb = java.awt.Color.HSBtoRGB(targetHue, targetSat, targetBri);
                    nr = (rgb >> 16) & 0xFF;
                    ng = (rgb >> 8) & 0xFF;
                    nb = rgb & 0xFF;
                } else {
                    // Shift dark charcoal armor & hair into polished radiant Silver / Ice-Blue Steel!
                    float lift = Math.min(1.0f, bri * 1.24f + 0.10f);
                    nr = Math.min(255, (int) (lift * 218));
                    ng = Math.min(255, (int) (lift * 234));
                    nb = Math.min(255, (int) (lift * 255));
                }

                // Soft luminous sky-blue/ivory rim highlight along top-left silhouette pixels
                boolean nearEdge = (x > 0 && (((src.getRGB(x - 1, y) >>> 24) & 0xFF) < 20))
                        || (y > 0 && (((src.getRGB(x, y - 1) >>> 24) & 0xFF) < 20));
                if (nearEdge && !isInk) {
                    nr = Math.min(255, (int) (nr * 0.55 + 210 * 0.45));
                    ng = Math.min(255, (int) (ng * 0.55 + 236 * 0.45));
                    nb = Math.min(255, (int) (nb * 0.55 + 255 * 0.45));
                }

                out.setRGB(x, y, (a << 24) | (nr << 16) | (ng << 8) | nb);
            }
        }
        return out;
    }

    private static void drawPortrait(BufferedImage im, int ox, int idx) {
        // Chiaroscuro dark-gothic 64x64 pixel-art portraits modeled on Reference Photos 3 & 4
        final int INK   = 0xFF100a14;
        final int BONE  = 0xFFebd9c3;
        final int PARCH = 0xFFc4a88b;
        final int SHADE = 0xFF7a6152;
        final int DEEP  = 0xFF47362e;

        int cloakCol = (idx == 0 || idx == 1 || idx == 2 || idx == 14) ? 0xFF6e1624
                : (idx == 3 ? 0xFF703a18 : (idx == 4 || idx == 11 ? 0xFF3e1f63
                : (idx == 5 ? 0xFF173d4a : (idx == 6 || idx == 8 ? 0xFF1c4a2b : 0xFF2a2838))));
        int cloakHi = adjustBrightness(cloakCol, 1.42);
        int cloakDk = adjustBrightness(cloakCol, 0.58);

        // 1. Draped Gothic Shoulders, Cloak Folds & Armored Pauldrons
        for (int y = 44; y < 64; y++) {
            int span = Math.min(28, 15 + (y - 44));
            fillRect(im, ox + 32 - span, y, span * 2, 1, INK);
            for (int x = ox + 32 - span + 2; x < ox + 32 + span - 2; x++) {
                int rel = x - (ox + 32);
                int c = (rel < -6 && y < 56) ? cloakHi : ((rel > 7 || ((x + y) % 7 == 0)) ? cloakDk : cloakCol);
                setPixel(im, x, y, c);
            }
        }
        // Ornate Collar / Gorget
        fillRect(im, ox + 20, 42, 24, 7, INK);
        fillRect(im, ox + 22, 43, 20, 5, (idx == 0 || idx == 2 || idx == 13 || idx == 14) ? GOLD_MID : STEEL_MID);
        fillRect(im, ox + 23, 43, 9, 2, (idx == 0 || idx == 2 || idx == 13 || idx == 14) ? GOLD_HI : STEEL_HI);

        // 2. Sculpted Neck & Chiaroscuro Head Structure
        fillRect(im, ox + 26, 37, 12, 8, DEEP);
        fillRect(im, ox + 28, 38, 6, 6, SHADE);

        boolean hoodedDarkHero = (idx >= 2 && idx <= 6);
        int faceBase = (idx == 1) ? 0xFFd6c7b4 : (idx == 11 ? 0xFF6b7573 : (idx == 13 ? 0xFFefe6d5 : (hoodedDarkHero ? 0xFF0d1217 : PARCH)));
        int faceHi   = (idx == 1) ? 0xFFf0e4d3 : (idx == 11 ? 0xFF9ea8a4 : (idx == 13 ? PURE_WHITE : (hoodedDarkHero ? 0xFF172029 : BONE)));
        int faceDk   = (idx == 1) ? 0xFF8c7a6b : (idx == 11 ? 0xFF3e4547 : (hoodedDarkHero ? 0xFF070a0e : SHADE));

        if (!hoodedDarkHero) {
            fillEllipse(im, ox + 32, 26, 13, 14, INK);
            fillEllipse(im, ox + 32, 26, 11, 12, faceDk);
            fillEllipse(im, ox + 31, 25, 10, 11, faceBase);
            // Left-side directional moonlight/torchlight cheekbone highlight & brow
            fillEllipse(im, ox + 28, 24, 5, 7, faceHi);
            fillRect(im, ox + 29, 30, 5, 3, faceHi);
            // Nose ridge & shadow + stern mouth
            fillRect(im, ox + 31, 26, 2, 7, faceDk);
            setPixel(im, ox + 30, 31, faceHi);
            fillRect(im, ox + 28, 35, 8, 2, INK);
            fillRect(im, ox + 29, 36, 6, 1, DEEP);
            // Deep gothic brow overhang & eyes
            fillRect(im, ox + 22, 23, 20, 3, INK);
            fillRect(im, ox + 24, 26, 5, 3, INK);
            fillRect(im, ox + 35, 26, 5, 3, INK);
        }

        int eyeCol;
        switch (idx) {
            case 1:  eyeCol = 0xFF72d982; break; // Princess Isolde jade-emerald eyes (Ref 3)
            case 2:  eyeCol = 0xFFffd84a; break; // Knight amber-gold visor glow
            case 3:  eyeCol = 0xFFff9c38; break; // Mercenary blazing amber
            case 4:  eyeCol = 0xFF4df6ff; break; // Scholar arcane cyan
            case 5:  eyeCol = 0xFF42ff88; break; // Rogue venom emerald
            case 6:  eyeCol = 0xFFd8ff58; break; // Ranger sun-lime
            case 10: eyeCol = CYAN_HI; break;
            case 11: eyeCol = PURPLE_HI; break;
            case 12: eyeCol = FIRE_HI; break;
            case 13:
            case 14: eyeCol = GOLD_HI; break;
            default: eyeCol = 0xFFf0e2c8; break;
        }
        if (!hoodedDarkHero) {
            fillRect(im, ox + 25, 27, 3, 2, eyeCol);
            fillRect(im, ox + 36, 27, 3, 2, eyeCol);
            setPixel(im, ox + 25, 27, PURE_WHITE);
            setPixel(im, ox + 36, 27, PURE_WHITE);
        }

        switch (idx) {
            case 0: // King Aldric (Ref 4 top-left: stern silver-bearded monarch + jeweled crown)
                fillRect(im, ox + 19, 17, 26, 6, BONE_LIGHT);
                fillEllipse(im, ox + 32, 39, 11, 9, SHADE);
                fillEllipse(im, ox + 32, 38, 9, 8, BONE_LIGHT);
                fillEllipse(im, ox + 31, 37, 6, 6, PURE_WHITE);
                fillRect(im, ox + 28, 35, 8, 2, INK);
                // Layered gothic royal crown
                fillRect(im, ox + 19, 10, 26, 8, INK);
                fillRect(im, ox + 20, 11, 24, 6, GOLD_MID);
                fillRect(im, ox + 21, 11, 22, 2, GOLD_HI);
                fillRect(im, ox + 21, 6, 4, 5, GOLD_HI);
                fillRect(im, ox + 30, 4, 4, 7, GOLD_HI);
                fillRect(im, ox + 39, 6, 4, 5, GOLD_HI);
                fillRect(im, ox + 31, 12, 2, 3, RED_HEART);
                break;

            case 1: // Princess Isolde (Ref 3: pale silver-blonde hair, iron-thorn crown, roses & sage leaves!)
                // Flowing pale-silver locks framing both sides down to shoulders
                for (int y = 13; y < 60; y++) {
                    int wave = (y % 6 < 3) ? 0 : 1;
                    fillRect(im, ox + 15 + wave, y, 8, 1, (y % 3 == 0) ? BONE_HI : 0xFFc4b59c);
                    fillRect(im, ox + 17 + wave, y, 3, 1, PURE_WHITE);
                    fillRect(im, ox + 41 - wave, y, 8, 1, (y % 3 == 0) ? 0xFF9c8e78 : BONE_LIGHT);
                    fillRect(im, ox + 42 - wave, y, 3, 1, BONE_HI);
                }
                // Parted pale bangs + forehead shadow
                fillRect(im, ox + 20, 11, 24, 9, BONE_HI);
                fillRect(im, ox + 22, 17, 7, 4, BONE_LIGHT);
                fillRect(im, ox + 35, 17, 7, 4, 0xFFb5a58c);
                // Dark gothic iron-thorn circlet
                fillRect(im, ox + 20, 12, 24, 4, INK);
                fillRect(im, ox + 22, 13, 20, 2, STEEL_MID);
                fillRect(im, ox + 31, 7, 2, 6, STEEL_HI);
                fillRect(im, ox + 26, 9, 2, 4, STEEL_MID);
                fillRect(im, ox + 36, 9, 2, 4, STEEL_MID);
                // Crimson-terracotta roses & sage leaves woven into crown (Ref 3!)
                fillCircle(im, ox + 40, 11, 5, INK);
                fillCircle(im, ox + 40, 11, 4, 0xFFb5452e);
                fillCircle(im, ox + 39, 10, 2, 0xFFe88b5a);
                fillCircle(im, ox + 21, 13, 4, 0xFF3a613c);
                fillCircle(im, ox + 45, 15, 3, 0xFF4f7a50);
                // Expressive dark gothic eye shadows & emerald gaze
                fillRect(im, ox + 24, 26, 5, 3, INK);
                fillRect(im, ox + 35, 26, 5, 3, INK);
                fillRect(im, ox + 25, 27, 3, 2, eyeCol);
                fillRect(im, ox + 36, 27, 3, 2, eyeCol);
                setPixel(im, ox + 26, 27, PURE_WHITE);
                setPixel(im, ox + 37, 27, PURE_WHITE);
                break;

            case 2: // Hero Knight (Ref 1 Horned Paladin Helm + Crimson Mantle + Golden Visor Slit)
                fillEllipse(im, ox + 32, 26, 14, 15, INK);
                fillEllipse(im, ox + 32, 26, 12, 13, STEEL_MID);
                fillEllipse(im, ox + 29, 23, 8, 9, STEEL_HI);
                fillRect(im, ox + 31, 13, 2, 24, GOLD_HI); // central helm ridge
                // Twin swept gothic helm horns
                for (int h = 0; h < 12; h++) {
                    fillRect(im, ox + 17 - h / 2, 18 - h, 4, 3, (h > 7) ? STEEL_HI : STEEL_MID);
                    fillRect(im, ox + 43 + h / 2, 18 - h, 4, 3, (h > 7) ? STEEL_HI : STEEL_MID);
                }
                // Dark T-visor slit + radiant golden eyes
                fillRect(im, ox + 22, 25, 20, 4, INK);
                fillRect(im, ox + 30, 25, 4, 13, INK);
                fillRect(im, ox + 25, 26, 4, 2, eyeCol);
                fillRect(im, ox + 35, 26, 4, 2, eyeCol);
                setPixel(im, ox + 26, 26, PURE_WHITE);
                setPixel(im, ox + 36, 26, PURE_WHITE);
                break;

            case 3: // Hero Mercenary (Wide-Brim Gothic Hunter Hat + Crimson Scarf + Amber Eyes)
                fillEllipse(im, ox + 32, 28, 12, 12, INK);
                fillEllipse(im, ox + 32, 28, 10, 10, faceBase);
                // Wide-brim hat silhouette
                fillRect(im, ox + 10, 16, 44, 5, INK);
                fillRect(im, ox + 12, 17, 40, 3, cloakCol);
                fillRect(im, ox + 14, 17, 20, 2, cloakHi);
                fillRect(im, ox + 19, 7, 26, 10, INK);
                fillRect(im, ox + 21, 8, 22, 8, cloakCol);
                fillRect(im, ox + 22, 8, 11, 5, cloakHi);
                fillRect(im, ox + 21, 14, 22, 2, GOLD_HI); // gold hatband
                // High crimson scarf covering lower face
                fillRect(im, ox + 20, 33, 24, 10, INK);
                fillRect(im, ox + 21, 34, 22, 8, RED_DARK);
                fillRect(im, ox + 22, 34, 14, 3, RED_HEART);
                // Glowing amber eyes under hat shadow
                fillRect(im, ox + 25, 25, 4, 3, eyeCol);
                fillRect(im, ox + 35, 25, 4, 3, eyeCol);
                setPixel(im, ox + 26, 25, PURE_WHITE);
                setPixel(im, ox + 36, 25, PURE_WHITE);
                break;

            case 4: // Hero Scholar (Ornate Violet Hood + Gold Trim + Glowing Cyan Eyes)
            case 5: // Hero Rogue (Shadow-Teal Assassin Cowl + Mask + Glowing Emerald Eyes)
            case 6: { // Hero Ranger (Woodland Hood + Gold Plume Feather + Sun-Lime Eyes)
                int hoodMid = adjustBrightness(cloakCol, 1.35);
                int hoodHi  = adjustBrightness(cloakCol, 1.72);
                fillCircle(im, ox + 32, 22, 18, INK);
                fillCircle(im, ox + 32, 22, 16, cloakCol);
                fillRect(im, ox + 16, 21, 32, 20, cloakCol);
                fillRect(im, ox + 21, 11, 22, 10, hoodMid);
                fillRect(im, ox + 25, 6, 14, 6, hoodHi);
                fillRect(im, ox + 18, 15, 4, 25, (idx == 4) ? GOLD_HI : hoodHi);
                fillRect(im, ox + 42, 15, 4, 25, (idx == 4) ? GOLD_MID : hoodMid);
                if (idx == 6) {
                    // Sweeping golden hawk feather on Ranger hood
                    for (int f = 0; f < 10; f++) {
                        fillRect(im, ox + 42 + f / 2, 15 - f, 3, 2, (f > 5) ? GOLD_HI : GOLD_MID);
                    }
                }
                // Deep dark hood cavity + luminous eyes
                fillRect(im, ox + 22, 20, 20, 18, INK);
                fillRect(im, ox + 24, 22, 16, 14, faceBase);
                if (idx == 5) {
                    // Rogue lower face mask wrap
                    fillRect(im, ox + 23, 31, 18, 6, STEEL_DARK);
                    fillRect(im, ox + 24, 31, 10, 2, STEEL_MID);
                }
                fillRect(im, ox + 26, 25, 3, 4, eyeCol);
                fillRect(im, ox + 35, 25, 3, 4, eyeCol);
                setPixel(im, ox + 26, 25, PURE_WHITE);
                setPixel(im, ox + 35, 25, PURE_WHITE);
                // Throat brooch / rune clasp
                fillRect(im, ox + 29, 41, 6, 4, (idx == 4) ? GOLD_HI : eyeCol);
                break;
            }

            case 7: // Commander Gareth / Roderick (veteran scarred knight)
                fillRect(im, ox + 20, 12, 24, 7, BONE_LIGHT);
                fillRect(im, ox + 20, 10, 24, 3, STEEL_HI);
                fillEllipse(im, ox + 32, 39, 10, 7, BONE_LIGHT);
                drawLine(im, ox + 24, 22, ox + 30, 33, RED_DARK);
                break;

            case 8: // Ranger Kaelen / Elena
                fillCircle(im, ox + 32, 21, 15, 0xFF1f472d);
                fillRect(im, ox + 20, 10, 24, 12, 0xFF2d633e);
                fillRect(im, ox + 40, 7, 3, 10, GOLD_HI);
                break;

            case 9: // Blacksmith Vorn / Baelen (brass foundry goggles)
                fillRect(im, ox + 20, 13, 24, 6, WOOD_DARK);
                fillRect(im, ox + 19, 16, 26, 6, GOLD_MID);
                fillCircle(im, ox + 26, 19, 4, CYAN_HI);
                fillCircle(im, ox + 38, 19, 4, CYAN_HI);
                fillEllipse(im, ox + 32, 40, 10, 9, WOOD_MID);
                break;

            case 10: // Scholar Theron / Valerie
                for (int y = 15; y < 52; y++) {
                    fillRect(im, ox + 17, y, 6, 1, PURE_WHITE);
                    fillRect(im, ox + 41, y, 6, 1, STEEL_HI);
                }
                fillRect(im, ox + 21, 12, 22, 4, STEEL_HI);
                fillRect(im, ox + 30, 14, 4, 4, CYAN_HI);
                break;

            case 11: // Belial / Malakor (Horned Abyssal Overlord)
                for (int h = 0; h < 14; h++) {
                    fillRect(im, ox + 18 - h / 2, 18 - h, 5, 3, (h > 9) ? PURPLE_HI : RED_DARK);
                    fillRect(im, ox + 41 + h / 2, 18 - h, 5, 3, (h > 9) ? PURPLE_HI : RED_DARK);
                }
                fillRect(im, ox + 24, 26, 6, 3, RED_HI);
                fillRect(im, ox + 34, 26, 6, 3, RED_HI);
                break;

            case 12: // Vulkar / Thalassor (Molten-Visor Dreadnought)
                fillCircle(im, ox + 32, 26, 15, 0xFF3a4152);
                fillRect(im, ox + 20, 13, 24, 28, GOLD_DARK);
                fillRect(im, ox + 22, 24, 20, 6, INK);
                fillRect(im, ox + 24, 26, 16, 3, FIRE_HI);
                fillRect(im, ox + 29, 10, 6, 4, GOLD_HI);
                break;

            case 13: // Aurelius (Radiant Gilded Skull-Helm Seraph)
                fillCircle(im, ox + 32, 24, 20, GOLD_DARK);
                fillCircle(im, ox + 32, 24, 18, GOLD_HI);
                fillCircle(im, ox + 32, 24, 15, 0xFF1a0d16);
                fillCircle(im, ox + 32, 27, 12, CREAM_HI);
                fillRect(im, ox + 25, 26, 4, 2, GOLD_HI);
                fillRect(im, ox + 35, 26, 4, 2, GOLD_HI);
                fillRect(im, ox + 29, 13, 6, 5, GOLD_HI);
                break;

            case 14: // Sovereign Vaelgor (Obsidian-Crowned Final Boss)
                for (int y = 14; y < 58; y++) {
                    fillRect(im, ox + 16, y, 7, 1, INK);
                    fillRect(im, ox + 41, y, 7, 1, INK);
                }
                fillRect(im, ox + 19, 11, 26, 6, GOLD_MID);
                for (int sx : new int[]{20, 26, 32, 38, 43}) {
                    fillRect(im, ox + sx - 1, (sx == 32 ? 2 : 5), 3, 10, GOLD_HI);
                }
                fillRect(im, ox + 25, 26, 5, 3, RED_HEART);
                fillRect(im, ox + 35, 26, 5, 3, RED_HEART);
                setPixel(im, ox + 27, 27, PURE_WHITE);
                setPixel(im, ox + 37, 27, PURE_WHITE);
                fillRect(im, ox + 29, 12, 6, 4, RED_HEART);
                break;
        }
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
