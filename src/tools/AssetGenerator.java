package tools;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Procedural pixel-art generator crafting 100% original 32x32 / 64x64 medieval dungeon art.
 * Uses warm medieval palettes, 4-tone shading, subtle dithering, and crisp #16131c outlines
 * with selective soft inner shading.
 */
public final class AssetGenerator {
    private AssetGenerator() {}

    // ---- Universal Palette ----
    public static final int TRANSPARENT = 0x00000000;
    public static final int OUTLINE     = 0xFF16131c; // Crisp dark plum/charcoal outline
    public static final int OUTLINE_SOFT= 0xFF282233; // Selective soft inner shade
    public static final int PURE_WHITE  = 0xFFfbf8f3;

    // Stone & Dungeon palette
    public static final int STONE_DARK  = 0xFF2c3042;
    public static final int STONE_MID   = 0xFF454c66;
    public static final int STONE_LIGHT = 0xFF697394;
    public static final int STONE_HI    = 0xFF939ebd;
    public static final int MORTAR      = 0xFF1c1e2b;

    // Wood & Earth palette
    public static final int WOOD_DARK   = 0xFF3d2314;
    public static final int WOOD_MID    = 0xFF6b4125;
    public static final int WOOD_LIGHT  = 0xFF99643c;
    public static final int WOOD_HI     = 0xFFc48b58;

    // Hero / Armor palette
    public static final int STEEL_DARK  = 0xFF434d5e;
    public static final int STEEL_MID   = 0xFF6f7e96;
    public static final int STEEL_LIGHT = 0xFFa5b4cc;
    public static final int STEEL_HI    = 0xFFdde6f2;

    public static final int CAPE_DARK   = 0xFF172e5c;
    public static final int CAPE_MID    = 0xFF234f96;
    public static final int CAPE_LIGHT  = 0xFF3b76d1;
    public static final int CAPE_HI     = 0xFF6da4f5;

    public static final int GOLD_DARK   = 0xFF7a4e12;
    public static final int GOLD_MID    = 0xFFc4861b;
    public static final int GOLD_LIGHT  = 0xFFf7b92c;
    public static final int GOLD_HI     = 0xFFffeb80;

    public static final int LEATHER_DARK  = 0xFF472517;
    public static final int LEATHER_MID   = 0xFF784226;
    public static final int LEATHER_LIGHT = 0xFFaa663f;

    // Warm skin & cozy medieval tones
    public static final int SKIN_DARK   = 0xFFa66646;
    public static final int SKIN_MID    = 0xFFd69670;
    public static final int SKIN_LIGHT  = 0xFFf0bc96;
    public static final int SKIN_HI     = 0xFFffdec2;

    public static final int TERRA_DARK  = 0xFF7d2b24;
    public static final int TERRA_MID   = 0xFFb84635;
    public static final int TERRA_LIGHT = 0xFFde6b4b;
    public static final int CREAM_DARK  = 0xFFb8aa95;
    public static final int CREAM_MID   = 0xFFe6dac5;
    public static final int CREAM_HI    = 0xFFfaf2e3;

    // Organic & Monster palette
    public static final int SLIME_DARK  = 0xFF1d5728;
    public static final int SLIME_MID   = 0xFF318c3f;
    public static final int SLIME_LIGHT = 0xFF5dc754;
    public static final int SLIME_HI    = 0xFFa6f582;

    public static final int BAT_DARK    = 0xFF2a1a38;
    public static final int BAT_MID     = 0xFF4c2c63;
    public static final int BAT_LIGHT   = 0xFF784999;
    public static final int BAT_WING    = 0xFF99394b;
    public static final int BAT_WING_DK = 0xFF5e1d2b;

    public static final int BONE_DARK   = 0xFF6b6457;
    public static final int BONE_MID    = 0xFFa19888;
    public static final int BONE_LIGHT  = 0xFFd9d0be;
    public static final int BONE_HI     = 0xFFf5efe0;

    // Magic & FX palette
    public static final int FIRE_DARK   = 0xFFba2916;
    public static final int FIRE_MID    = 0xFFeb631e;
    public static final int FIRE_LIGHT  = 0xFFfaab2a;
    public static final int FIRE_HI     = 0xFFfcf077;

    public static final int CYAN_DARK   = 0xFF0e576e;
    public static final int CYAN_MID    = 0xFF1995b8;
    public static final int CYAN_LIGHT  = 0xFF3ad6f2;
    public static final int CYAN_HI     = 0xFFa3f4ff;

    public static final int PURPLE_DARK = 0xFF3d1459;
    public static final int PURPLE_MID  = 0xFF6d259c;
    public static final int PURPLE_LIGHT= 0xFFad47f0;
    public static final int PURPLE_HI   = 0xFFe294ff;

    public static final int RED_HEART   = 0xFFe33042;
    public static final int RED_DARK    = 0xFF8c1422;
    public static final int RED_HI      = 0xFFff7a85;

    public static final int MOSS_DARK   = 0xFF254f25;
    public static final int MOSS_MID    = 0xFF3f7d32;
    public static final int MOSS_LIGHT  = 0xFF69ad47;

    public static final String[] DIRS = {
            "sprites/player", "sprites/enemies", "sprites/bosses", "sprites/npcs", "sprites/weapons", "sprites/items",
            "tilesets/village", "tilesets/forest", "tilesets/dungeon", "tilesets/castle", "tilesets/underground", "tilesets/ruins",
            "buildings/medieval", "buildings/shops", "buildings/houses", "buildings/interiors",
            "backgrounds/forest", "backgrounds/dungeon", "backgrounds/town",
            "effects/particles", "effects/magic", "effects/combat",
            "config"
    };

    public static void generateAll(Path root) throws IOException {
        for (String d : DIRS) Files.createDirectories(root.resolve(d));

        write(buildTileset(), root.resolve("tilesets/dungeon/legacy_tileset.png"));
        write(buildTorch(), root.resolve("sprites/items/torch.png"));
        write(buildChest(), root.resolve("sprites/items/chest.png"));
        write(buildFoodCart(), root.resolve("sprites/items/food_cart.png"));
        write(buildPortal(), root.resolve("sprites/items/portal.png"));

        write(buildPlayer(), root.resolve("sprites/player/player.png"));
        write(buildRoguePlayer(), root.resolve("sprites/player/rogue.png"));
        write(buildWeapons(), root.resolve("sprites/weapons/weapons.png"));
        write(buildSingleDagger(), root.resolve("sprites/weapons/rogue_dagger.png"));
        write(buildConsumables(), root.resolve("sprites/items/consumables.png"));

        write(buildSlash(), root.resolve("effects/combat/slash.png"));
        write(buildProjectiles(), root.resolve("effects/magic/projectiles.png"));
        write(buildParticles(), root.resolve("effects/particles/particles.png"));

        write(buildSlime(), root.resolve("sprites/enemies/slime.png"));
        write(buildBat(), root.resolve("sprites/enemies/bat.png"));
        write(buildSkeleton(), root.resolve("sprites/enemies/skeleton.png"));
        write(buildMage(), root.resolve("sprites/enemies/mage.png"));
        write(buildHusk(), root.resolve("sprites/enemies/husk.png"));
        write(buildStray(), root.resolve("sprites/enemies/stray.png"));
        write(buildBlinkStalker(), root.resolve("sprites/enemies/blink_stalker.png"));
        write(buildBlightDrone(), root.resolve("sprites/enemies/blight_drone.png"));
        write(buildAegisSentinel(), root.resolve("sprites/enemies/aegis_sentinel.png"));
        write(buildTrainingTurret(), root.resolve("sprites/enemies/training_turret.png"));
        write(buildGildedSentinel(), root.resolve("sprites/enemies/gilded_sentinel.png"));
        write(buildSeraphConstruct(), root.resolve("sprites/enemies/seraph_construct.png"));
        write(buildBoss(), root.resolve("sprites/bosses/belial.png"));
        write(buildJuggernaut(), root.resolve("sprites/bosses/juggernaut.png"));
        write(buildCisternBoss(), root.resolve("sprites/bosses/cistern_boss.png"));
        write(buildCourtyardBoss(), root.resolve("sprites/bosses/courtyard_boss.png"));
        write(buildSovereignBoss(), root.resolve("sprites/bosses/sovereign.png"));
        BufferedImage isoldeImg = buildPrincessIsolde();
        write(isoldeImg, root.resolve("sprites/npcs/isolde.png"));
        write(isoldeImg, root.resolve("sprites/npcs/lyra.png"));

        write(buildHUD(), root.resolve("sprites/items/hud.png"));
        write(buildCrosshair(), root.resolve("sprites/items/crosshair.png"));

        WorldAssetGenerator.generateWorldAssets(root);
    }

    private static void write(BufferedImage img, Path p) throws IOException {
        ImageIO.write(img, "png", p.toFile());
    }

    // =========================================================================
    // 1. LEGACY FALLBACK TILESET (320x32, 10 tiles of 32x32)
    // =========================================================================
    static BufferedImage buildTileset() {
        BufferedImage im = new BufferedImage(320, 32, BufferedImage.TYPE_INT_ARGB);

        drawDungeonBrick(im, 0, false);          // 0: Wall Brick
        drawStoneFloor(im, 32);                  // 1: Stone Floor
        drawCobble(im, 64);                      // 2: Cobble
        drawWoodPlatform(im, 96);                // 3: Wood Platform
        drawFloorSpikes(im, 128);                // 4: Spikes
        drawBackgroundWall(im, 160);             // 5: Dark BG Wall
        drawBackgroundPillar(im, 192);           // 6: Background Pillar
        drawPortalTile(im, 224);                 // 7: Portal Arch
        drawDungeonBrick(im, 256, true);         // 8: Mossy Stone
        drawBossGate(im, 288);                   // 9: Boss Gate

        return im;
    }

    private static void drawDungeonBrick(BufferedImage im, int ox, boolean mossy) {
        for (int y = 0; y < 32; y++) {
            int row = y / 16;
            int ry = y % 16;
            for (int x = 0; x < 32; x++) {
                int shift = (row == 1) ? 8 : 0;
                int bx = (x + shift) % 16;
                if (ry == 15 || bx == 15) {
                    setPixel(im, ox + x, y, MORTAR);
                } else if (ry == 0 || bx == 0) {
                    setPixel(im, ox + x, y, (ry == 0 && bx == 0) ? STONE_HI : STONE_LIGHT);
                } else if (ry == 14 || bx == 14) {
                    setPixel(im, ox + x, y, STONE_DARK);
                } else {
                    int hash = (x * 7 + y * 13) % 11;
                    int c = (hash == 0) ? STONE_LIGHT : (hash == 1) ? STONE_DARK : STONE_MID;
                    if (((x + y) & 1) == 0 && ry < 4) c = STONE_LIGHT;
                    setPixel(im, ox + x, y, c);
                }
            }
        }
        // Subtle weathered cracks
        drawLine(im, ox + 6, 4, ox + 9, 8, STONE_DARK);
        drawLine(im, ox + 20, 19, ox + 23, 24, STONE_DARK);
        if (mossy) {
            for (int x = 2; x < 30; x++) {
                int len = 3 + ((x * 5) % 6);
                if ((x % 3) != 2) {
                    for (int y = 0; y < len; y++) {
                        int c = (y == 0) ? MOSS_LIGHT : (y < len - 1) ? MOSS_MID : MOSS_DARK;
                        setPixel(im, ox + x, y, c);
                    }
                }
                if (x > 6 && x < 24 && (x % 4) == 0) {
                    fillRect(im, ox + x, 16, 3, 3, MOSS_MID);
                    setPixel(im, ox + x + 1, 16, MOSS_LIGHT);
                }
            }
        }
    }

    private static void drawStoneFloor(BufferedImage im, int ox) {
        drawDungeonBrick(im, ox, false);
        // Carved top paving slab with bevel and moss flecks
        for (int x = 0; x < 32; x++) {
            setPixel(im, ox + x, 0, OUTLINE);
            setPixel(im, ox + x, 1, STONE_HI);
            setPixel(im, ox + x, 2, STONE_HI);
            setPixel(im, ox + x, 3, STONE_LIGHT);
            setPixel(im, ox + x, 4, (x % 2 == 0) ? STONE_LIGHT : STONE_MID);
            setPixel(im, ox + x, 7, MORTAR);
            if (x == 10 || x == 23) {
                for (int y = 1; y <= 6; y++) setPixel(im, ox + x, y, STONE_DARK);
            }
        }
        fillRect(im, ox + 4, 2, 4, 2, MOSS_MID);
        setPixel(im, ox + 5, 2, MOSS_LIGHT);
        fillRect(im, ox + 19, 2, 3, 2, MOSS_MID);
    }

    private static void drawCobble(BufferedImage im, int ox) {
        fillRect(im, ox, 0, 32, 32, MORTAR);
        int[][] stones = {
                {1, 1, 13, 10}, {16, 1, 15, 9},
                {1, 12, 9, 10}, {11, 11, 12, 11}, {24, 11, 7, 10},
                {1, 23, 14, 8}, {16, 22, 15, 9}
        };
        for (int[] s : stones) {
            int sx = s[0], sy = s[1], sw = s[2], sh = s[3];
            for (int dy = 0; dy < sh; dy++) {
                for (int dx = 0; dx < sw; dx++) {
                    if ((dx == 0 && dy == 0) || (dx == sw - 1 && dy == 0) ||
                        (dx == 0 && dy == sh - 1) || (dx == sw - 1 && dy == sh - 1)) continue;
                    int c = STONE_MID;
                    if (dy == 0 || dx == 0) c = STONE_HI;
                    else if (dy == 1 && (dx % 2 == 0)) c = STONE_LIGHT;
                    else if (dy == sh - 1 || dx == sw - 1) c = STONE_DARK;
                    setPixel(im, ox + sx + dx, sy + dy, c);
                }
            }
        }
    }

    private static void drawWoodPlatform(BufferedImage im, int ox) {
        // Top 12px solid timber plank with wood grain & iron brackets
        for (int x = 0; x < 32; x++) {
            setPixel(im, ox + x, 0, OUTLINE);
            setPixel(im, ox + x, 1, WOOD_HI);
            setPixel(im, ox + x, 2, (x % 5 == 0) ? WOOD_HI : WOOD_LIGHT);
            setPixel(im, ox + x, 3, WOOD_LIGHT);
            setPixel(im, ox + x, 4, (x % 7 == 0) ? WOOD_DARK : WOOD_MID);
            setPixel(im, ox + x, 5, WOOD_MID);
            setPixel(im, ox + x, 6, WOOD_DARK);
            setPixel(im, ox + x, 7, OUTLINE);
        }
        // Plank joints
        for (int y = 1; y <= 6; y++) {
            setPixel(im, ox + 15, y, WOOD_DARK);
        }
        // Iron brackets & supports
        int[] brackets = {2, 14, 26};
        for (int bx : brackets) {
            drawRect(im, ox + bx, 1, 4, 9, OUTLINE);
            fillRect(im, ox + bx + 1, 2, 2, 7, STEEL_MID);
            setPixel(im, ox + bx + 1, 2, STEEL_HI);
            setPixel(im, ox + bx + 1, 5, STEEL_LIGHT);
        }
    }

    private static void drawFloorSpikes(BufferedImage im, int ox) {
        // Heavy iron base at y=28..31
        fillRect(im, ox, 28, 32, 3, STEEL_DARK);
        fillRect(im, ox, 28, 32, 1, STEEL_MID);
        fillRect(im, ox, 31, 32, 1, OUTLINE);
        // 4 tall beveled steel spikes along lower half (y=15..28)
        int[] spikeXs = {4, 12, 20, 28};
        for (int i = 0; i < spikeXs.length; i++) {
            int cx = spikeXs[i];
            for (int row = 0; row < 13; row++) {
                int y = 16 + row;
                int half = row / 3;
                for (int dx = -half - 1; dx <= half + 1; dx++) {
                    if (Math.abs(dx) == half + 1) {
                        setPixel(im, ox + cx + dx, y, OUTLINE);
                    } else if (dx < 0) {
                        setPixel(im, ox + cx + dx, y, STEEL_HI);
                    } else if (dx == 0) {
                        setPixel(im, ox + cx + dx, y, STEEL_LIGHT);
                    } else {
                        setPixel(im, ox + cx + dx, y, STEEL_DARK);
                    }
                }
            }
            setPixel(im, ox + cx, 15, OUTLINE);
            setPixel(im, ox + cx, 16, PURE_WHITE);
            if (i == 1 || i == 3) {
                setPixel(im, ox + cx, 17, RED_HEART);
                setPixel(im, ox + cx, 18, RED_DARK);
            }
        }
    }

    private static void drawBackgroundWall(BufferedImage im, int ox) {
        for (int y = 0; y < 32; y++) {
            int ry = y % 16;
            int shift = (y >= 16) ? 8 : 0;
            for (int x = 0; x < 32; x++) {
                int bx = (x + shift) % 16;
                if (ry == 15 || bx == 15) setPixel(im, ox + x, y, 0xFF0e1018);
                else if (ry == 0) setPixel(im, ox + x, y, 0xFF25293b);
                else setPixel(im, ox + x, y, ((x + y) % 5 == 0) ? 0xFF1d2130 : 0xFF171a26);
            }
        }
    }

    private static void drawBackgroundPillar(BufferedImage im, int ox) {
        drawBackgroundWall(im, ox);
        for (int y = 0; y < 32; y++) {
            for (int x = 7; x <= 24; x++) {
                if (x == 7 || x == 24) setPixel(im, ox + x, y, OUTLINE);
                else if (x == 8 || x == 9) setPixel(im, ox + x, y, 0xFF3e465c);
                else if (x == 12 || x == 16 || x == 20) setPixel(im, ox + x, y, 0xFF1f2330);
                else if (x >= 22) setPixel(im, ox + x, y, 0xFF232736);
                else setPixel(im, ox + x, y, 0xFF2e3447);
            }
        }
    }

    private static void drawPortalTile(BufferedImage im, int ox) {
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                int dx = x - 16, dy = y - 16;
                if (x < 4 || x > 27 || y < 4) {
                    setPixel(im, ox + x, y, (x == 4 || x == 27 || y == 4) ? OUTLINE : STONE_DARK);
                } else {
                    double d = Math.hypot(dx, dy);
                    int c = (d < 4) ? PURE_WHITE : (d < 7) ? CYAN_HI : (d < 10) ? CYAN_LIGHT : (d < 13) ? CYAN_MID : CYAN_DARK;
                    setPixel(im, ox + x, y, c);
                }
            }
        }
    }

    private static void drawBossGate(BufferedImage im, int ox) {
        fillRect(im, ox, 0, 32, 32, 0xFF1a060c);
        drawRect(im, ox + 2, 2, 28, 30, STONE_DARK);
        for (int x = 6; x <= 26; x += 5) {
            fillRect(im, ox + x, 4, 2, 28, STEEL_MID);
            fillRect(im, ox + x, 4, 1, 28, STEEL_HI);
        }
        fillRect(im, ox + 4, 14, 24, 3, STEEL_DARK);
        fillRect(im, ox + 13, 13, 6, 5, RED_DARK);
        fillRect(im, ox + 14, 14, 4, 3, RED_HEART);
    }

    // =========================================================================
    // 2. WALL TORCH (192x32, 6 frames of 32x32)
    // Wrought-iron wall sconce bracket, wrapped oiled wood torch, roaring fire & sparks
    // =========================================================================
    static BufferedImage buildTorch() {
        BufferedImage im = new BufferedImage(192, 32, BufferedImage.TYPE_INT_ARGB);
        int[] flameH = {12, 14, 13, 15, 12, 13};
        int[] sway   = {0, 1, 2, 0, -1, -2};
        int[][] sparks = {{13, 4}, {18, 2}, {15, 3}, {19, 5}, {12, 3}, {16, 1}};

        for (int f = 0; f < 6; f++) {
            int ox = f * 32;

            // Wrought-iron wall bracket & backplate
            fillRect(im, ox + 14, 21, 4, 9, STEEL_DARK);
            fillRect(im, ox + 15, 22, 2, 7, STEEL_MID);
            setPixel(im, ox + 15, 23, STEEL_HI);
            setPixel(im, ox + 15, 27, STEEL_HI);
            // Horizontal sconce arm & ring collar
            fillRect(im, ox + 12, 18, 8, 3, STEEL_MID);
            fillRect(im, ox + 13, 18, 5, 1, STEEL_HI);
            fillRect(im, ox + 13, 24, 6, 2, STEEL_MID);
            setPixel(im, ox + 14, 24, STEEL_HI);

            // Oiled wood torch shaft
            fillRect(im, ox + 14, 16, 4, 12, WOOD_MID);
            fillRect(im, ox + 14, 16, 1, 12, WOOD_LIGHT);
            fillRect(im, ox + 17, 16, 1, 12, WOOD_DARK);
            // Oiled rag wrap & iron bowl
            fillRect(im, ox + 13, 14, 6, 3, LEATHER_DARK);
            fillRect(im, ox + 14, 14, 4, 2, LEATHER_MID);
            fillRect(im, ox + 12, 13, 8, 2, STEEL_DARK);
            fillRect(im, ox + 13, 13, 6, 1, STEEL_LIGHT);

            applyLocalOutline(im, ox, 32, 32, OUTLINE);

            // Animated roaring multi-tone fire (above y=13)
            int h = flameH[f];
            int sw = sway[f];
            for (int row = 0; row < h; row++) {
                int y = 13 - row;
                double t = (double) row / h;
                int rad = Math.max(1, (int) Math.round((1.0 - t * 0.85) * 4.5));
                if (row == h - 1) rad = 0;
                int cx = 15 + (int) Math.round(sw * t);
                for (int dx = -rad; dx <= rad; dx++) {
                    int dist = Math.abs(dx);
                    int c;
                    if (row < 3 && dist <= 1) c = PURE_WHITE;
                    else if (row < h * 0.45 && dist <= Math.max(0, rad - 1)) c = FIRE_HI;
                    else if (row < h * 0.72 && dist < rad) c = FIRE_LIGHT;
                    else if (dist < rad || row < h * 0.5) c = FIRE_MID;
                    else c = FIRE_DARK;
                    setPixel(im, ox + cx + dx, y, c);
                }
            }
            // Detached rising flame lick & glowing sparks
            setPixel(im, ox + sparks[f][0], sparks[f][1], FIRE_HI);
            setPixel(im, ox + sparks[f][0], sparks[f][1] + 1, FIRE_LIGHT);
            setPixel(im, ox + 16 - sway[f], 5 + (f % 2), FIRE_MID);
        }
        return im;
    }

    // =========================================================================
    // 3. TREASURE CHEST (96x32, 3 frames of 32x32)
    // Base at y=31. Closed, half-open, open with gold & gems.
    // =========================================================================
    static BufferedImage buildChest() {
        BufferedImage im = new BufferedImage(96, 32, BufferedImage.TYPE_INT_ARGB);

        // Frame 0: Closed chest
        drawChestBody(im, 0);
        // Domed oak lid (y=11..20)
        fillRect(im, 4, 12, 24, 9, WOOD_MID);
        fillRect(im, 5, 11, 22, 1, WOOD_LIGHT);
        fillRect(im, 4, 12, 24, 3, WOOD_LIGHT);
        fillRect(im, 5, 12, 22, 1, WOOD_HI);
        fillRect(im, 4, 19, 24, 2, WOOD_DARK);
        // Plank seams
        drawLine(im, 4, 15, 27, 15, WOOD_DARK);
        // Wrought-iron straps & gold lockplate
        fillRect(im, 6, 11, 3, 10, STEEL_MID);
        fillRect(im, 6, 11, 1, 10, STEEL_HI);
        fillRect(im, 23, 11, 3, 10, STEEL_MID);
        fillRect(im, 23, 11, 1, 10, STEEL_HI);
        fillRect(im, 13, 17, 6, 6, GOLD_MID);
        fillRect(im, 14, 18, 4, 4, GOLD_HI);
        setPixel(im, 15, 19, OUTLINE);
        setPixel(im, 15, 20, OUTLINE);
        setPixel(im, 16, 19, OUTLINE);
        setPixel(im, 16, 20, OUTLINE);
        applyLocalOutline(im, 0, 32, 32, OUTLINE);

        // Frame 1: Half-open chest
        int ox1 = 32;
        drawChestBody(im, ox1);
        // Inner dark cavity & peek of gold
        fillRect(im, ox1 + 5, 16, 22, 5, OUTLINE);
        fillRect(im, ox1 + 7, 18, 18, 2, GOLD_MID);
        // Tilted lid above
        fillRect(im, ox1 + 5, 6, 22, 9, WOOD_MID);
        fillRect(im, ox1 + 6, 6, 20, 2, WOOD_HI);
        fillRect(im, ox1 + 5, 13, 22, 2, WOOD_DARK);
        fillRect(im, ox1 + 7, 6, 3, 9, STEEL_MID);
        fillRect(im, ox1 + 22, 6, 3, 9, STEEL_MID);
        fillRect(im, ox1 + 14, 12, 4, 3, GOLD_HI);
        applyLocalOutline(im, ox1, 32, 32, OUTLINE);

        // Frame 2: Wide open chest overflowing with gold & gems
        int ox2 = 64;
        drawChestBody(im, ox2);
        // Open lid tilted far back
        fillRect(im, ox2 + 5, 4, 22, 7, WOOD_DARK);
        fillRect(im, ox2 + 6, 4, 20, 2, WOOD_LIGHT);
        fillRect(im, ox2 + 7, 4, 3, 7, STEEL_MID);
        fillRect(im, ox2 + 22, 4, 3, 7, STEEL_MID);
        // Gold mound & gems inside
        fillRect(im, ox2 + 5, 11, 22, 9, OUTLINE);
        fillRect(im, ox2 + 6, 14, 20, 6, GOLD_MID);
        fillRect(im, ox2 + 7, 13, 18, 5, GOLD_LIGHT);
        fillRect(im, ox2 + 9, 12, 14, 3, GOLD_HI);
        // Ruby, Sapphire, Emerald
        fillRect(im, ox2 + 10, 14, 3, 3, RED_HEART);
        setPixel(im, ox2 + 10, 14, PURE_WHITE);
        fillRect(im, ox2 + 15, 13, 3, 3, CYAN_LIGHT);
        setPixel(im, ox2 + 15, 13, PURE_WHITE);
        fillRect(im, ox2 + 20, 15, 3, 2, SLIME_LIGHT);
        applyLocalOutline(im, ox2, 32, 32, OUTLINE);
        // Floating star sparkles
        drawSparkle(im, ox2 + 11, 8, PURE_WHITE, GOLD_HI);
        drawSparkle(im, ox2 + 21, 9, PURE_WHITE, CYAN_HI);

        return im;
    }

    private static void drawChestBody(BufferedImage im, int ox) {
        // Wooden box base resting cleanly at y=30 (outline hits y=31)
        fillRect(im, ox + 4, 20, 24, 11, WOOD_DARK);
        fillRect(im, ox + 5, 21, 22, 8, WOOD_MID);
        drawLine(im, ox + 5, 25, ox + 26, 25, WOOD_DARK);
        // Iron vertical bands & corner rivets
        fillRect(im, ox + 6, 20, 3, 11, STEEL_DARK);
        fillRect(im, ox + 6, 21, 1, 9, STEEL_LIGHT);
        fillRect(im, ox + 23, 20, 3, 11, STEEL_DARK);
        fillRect(im, ox + 23, 21, 1, 9, STEEL_LIGHT);
        setPixel(im, ox + 7, 22, STEEL_HI);
        setPixel(im, ox + 7, 28, STEEL_HI);
        setPixel(im, ox + 24, 22, STEEL_HI);
        setPixel(im, ox + 24, 28, STEEL_HI);
    }

    // =========================================================================
    // 4. FOOD CART / HAN'S DINER (256x64, 4 frames of 64x64)
    // Original cozy medieval stall with terracotta-and-cream striped awning,
    // hanging warm lanterns, simmering cauldron over embers, cutting board & bowls,
    // smiling Chef Han, and animated steam + flames. Base at y=63.
    // =========================================================================
    static BufferedImage buildFoodCart() {
        BufferedImage im = new BufferedImage(256, 64, BufferedImage.TYPE_INT_ARGB);

        for (int f = 0; f < 4; f++) {
            int ox = f * 64;

            // Back wooden wall & warm recessed interior
            fillRect(im, ox + 6, 18, 42, 26, WOOD_DARK);
            fillRect(im, ox + 8, 20, 38, 22, 0xFF2a1b14);
            // Shelf with bottles & spice jars inside back wall
            fillRect(im, ox + 9, 27, 13, 2, WOOD_MID);
            fillRect(im, ox + 10, 23, 3, 4, MOSS_MID);   // green bottle
            setPixel(im, ox + 11, 22, WOOD_HI);
            fillRect(im, ox + 15, 24, 3, 3, TERRA_MID);  // spice pot
            fillRect(im, ox + 36, 27, 9, 2, WOOD_MID);
            fillRect(im, ox + 38, 24, 3, 3, CREAM_MID);  // ceramic jug

            // Smiling Chef Han behind counter (centered x=21..33, y=22..41)
            // White chef toque
            fillRect(im, ox + 23, 21, 8, 5, CREAM_MID);
            fillRect(im, ox + 22, 22, 10, 3, CREAM_HI);
            fillRect(im, ox + 23, 25, 8, 2, CREAM_DARK);
            // Head & rosy cheeks & warm smile
            fillRect(im, ox + 23, 27, 8, 6, SKIN_MID);
            fillRect(im, ox + 24, 27, 6, 2, SKIN_LIGHT);
            setPixel(im, ox + 25, 29, OUTLINE); // eye L
            setPixel(im, ox + 29, 29, OUTLINE); // eye R
            setPixel(im, ox + 24, 30, TERRA_LIGHT); // cheek L
            setPixel(im, ox + 30, 30, TERRA_LIGHT); // cheek R
            drawLine(im, ox + 26, 31, ox + 28, 31, TERRA_DARK); // smile
            // Torso & white apron
            fillRect(im, ox + 21, 33, 12, 9, CREAM_MID);
            fillRect(im, ox + 23, 33, 8, 8, CREAM_HI);
            fillRect(im, ox + 26, 34, 2, 3, TERRA_MID); // neckerchief

            // Sturdy wooden stall pillars
            fillRect(im, ox + 5, 19, 4, 43, WOOD_MID);
            fillRect(im, ox + 6, 19, 1, 43, WOOD_LIGHT);
            fillRect(im, ox + 45, 19, 4, 43, WOOD_MID);
            fillRect(im, ox + 46, 19, 1, 43, WOOD_LIGHT);

            // Countertop & planked front desk (y=41..62)
            fillRect(im, ox + 4, 41, 46, 3, WOOD_HI);
            fillRect(im, ox + 4, 43, 46, 1, WOOD_LIGHT);
            fillRect(im, ox + 5, 44, 44, 18, WOOD_MID);
            for (int px = 11; px < 48; px += 6) {
                drawLine(im, ox + px, 45, ox + px, 61, WOOD_DARK);
            }
            fillRect(im, ox + 4, 60, 46, 3, WOOD_DARK);
            // Iron corner straps on counter
            fillRect(im, ox + 5, 44, 3, 16, STEEL_DARK);
            fillRect(im, ox + 46, 44, 3, 16, STEEL_DARK);

            // Wooden "HAN'S DINER" front plaque
            fillRect(im, ox + 15, 47, 24, 9, WOOD_DARK);
            fillRect(im, ox + 16, 48, 22, 7, WOOD_LIGHT);
            // Pixel lettering motif in gold
            for (int lx = 18; lx <= 34; lx += 3) {
                fillRect(im, ox + lx, 50, 2, 3, GOLD_HI);
            }

            // Countertop items: Cutting board + Roast Meat (left), Ramen Bowl (mid-right)
            fillRect(im, ox + 9, 39, 10, 2, WOOD_LIGHT);
            fillRect(im, ox + 11, 36, 6, 3, TERRA_MID);
            setPixel(im, ox + 12, 36, TERRA_LIGHT);
            setPixel(im, ox + 10, 37, BONE_HI);
            setPixel(im, ox + 17, 37, BONE_HI);

            fillRect(im, ox + 34, 38, 8, 3, CYAN_MID);
            fillRect(im, ox + 35, 37, 6, 1, FIRE_LIGHT); // hot broth

            // Terracotta-and-cream striped pitched awning (y=7..20)
            for (int y = 7; y <= 19; y++) {
                int inset = Math.max(0, (14 - y) / 2);
                int xStart = 3 + inset;
                int xEnd = 51 - inset;
                for (int x = xStart; x <= xEnd; x++) {
                    boolean terra = ((x - 3) / 6) % 2 == 0;
                    int c;
                    if (y == 7 || y == 8) c = terra ? TERRA_LIGHT : CREAM_HI;
                    else if (y >= 17) c = terra ? TERRA_DARK : CREAM_DARK;
                    else c = terra ? TERRA_MID : CREAM_MID;
                    // Scalloped bottom edge at y=19
                    if (y == 19 && ((x - 3) % 6 == 0 || (x - 3) % 6 == 5)) continue;
                    setPixel(im, ox + x, y, c);
                }
            }
            // Roof ridge timber cap
            fillRect(im, ox + 6, 6, 42, 2, WOOD_DARK);
            fillRect(im, ox + 7, 6, 40, 1, WOOD_LIGHT);

            // Side Cooking Hearth & Simmering Iron Cauldron (x=49..61, y=42..62)
            // Stone hearth base with glowing embers
            fillRect(im, ox + 49, 54, 13, 9, STONE_DARK);
            fillRect(im, ox + 50, 55, 11, 7, STONE_MID);
            fillRect(im, ox + 52, 57, 7, 4, OUTLINE);
            // Iron cauldron & tripod legs
            fillRect(im, ox + 51, 45, 9, 8, STEEL_DARK);
            fillRect(im, ox + 52, 46, 7, 5, STEEL_MID);
            setPixel(im, ox + 53, 47, STEEL_LIGHT);
            fillRect(im, ox + 50, 44, 11, 2, STEEL_LIGHT); // cauldron rim
            fillRect(im, ox + 52, 44, 7, 1, FIRE_LIGHT);  // bubbling stew inside
            fillRect(im, ox + 51, 53, 2, 3, STEEL_DARK);
            fillRect(im, ox + 58, 53, 2, 3, STEEL_DARK);

            // Hanging lanterns at awning eaves (x=6, x=46)
            drawLantern(im, ox + 6, 20, f);
            drawLantern(im, ox + 46, 20, (f + 2) % 4);

            applyLocalOutline(im, ox, 64, 64, OUTLINE);

            // Animated hearth fire flames (drawn after outline so glow pops!)
            int flOff = (f % 2 == 0) ? 0 : 1;
            fillRect(im, ox + 53, 57 - flOff, 5, 4 + flOff, FIRE_MID);
            fillRect(im, ox + 54, 58 - flOff, 3, 2 + flOff, FIRE_HI);
            setPixel(im, ox + 55 + (f % 3 - 1), 55 - flOff, FIRE_LIGHT);

            // Animated rising steam wisps above ramen bowl & cauldron
            int sy = (f * 2) % 6;
            setPixel(im, ox + 37, 34 - sy, CREAM_HI);
            setPixel(im, ox + 38, 32 - sy, withAlpha(CREAM_HI, 190));
            setPixel(im, ox + 54 + (f % 2), 41 - sy, CREAM_HI);
            setPixel(im, ox + 56 - (f % 2), 38 - sy, withAlpha(CREAM_HI, 180));
            setPixel(im, ox + 55, 35 - (sy / 2), withAlpha(CREAM_MID, 140));
        }
        return im;
    }

    private static void drawLantern(BufferedImage im, int x, int y, int phase) {
        setPixel(im, x + 1, y, STEEL_DARK);
        fillRect(im, x, y + 1, 3, 4, GOLD_DARK);
        int glow = (phase < 2) ? FIRE_HI : FIRE_LIGHT;
        setPixel(im, x + 1, y + 2, PURE_WHITE);
        setPixel(im, x + 1, y + 3, glow);
    }

    // =========================================================================
    // 5. DUNGEON PORTAL (384x64, 6 frames of 64x64)
    // Carved mossy stone archway with glowing arcane runes & swirling cyan/violet vortex!
    // =========================================================================
    static BufferedImage buildPortal() {
        BufferedImage im = new BufferedImage(384, 64, BufferedImage.TYPE_INT_ARGB);

        for (int f = 0; f < 6; f++) {
            int ox = f * 64;
            int cx = 32, cy = 36;

            // Swirling portal vortex inside arch opening
            for (int y = 14; y < 60; y++) {
                for (int x = 14; x < 50; x++) {
                    double dx = (x - cx) / 16.0;
                    double dy = (y - cy) / 21.0;
                    double r = Math.hypot(dx, dy);
                    if (r <= 1.0) {
                        double angle = Math.atan2(dy, dx) + r * 4.5 - f * (Math.PI / 3.0);
                        double swirl = Math.sin(angle * 3.0 + r * 5.0);
                        int c;
                        if (r < 0.22) c = PURE_WHITE;
                        else if (r < 0.45) c = (swirl > 0) ? CYAN_HI : PURPLE_HI;
                        else if (r < 0.72) c = (swirl > 0.1) ? CYAN_LIGHT : PURPLE_LIGHT;
                        else if (r < 0.90) c = (swirl > 0) ? CYAN_MID : PURPLE_MID;
                        else c = PURPLE_DARK;
                        setPixel(im, ox + x, y, c);
                    }
                }
            }

            // Carved stone plinth base (y=58..63)
            fillRect(im, ox + 8, 57, 48, 6, STONE_DARK);
            fillRect(im, ox + 9, 57, 46, 2, STONE_HI);
            fillRect(im, ox + 10, 59, 44, 3, STONE_MID);

            // Left & right carved stone pillars + semicircular arch ring
            for (int y = 4; y <= 58; y++) {
                for (int x = 10; x <= 53; x++) {
                    boolean inArch;
                    if (y >= 34) {
                        inArch = (x >= 11 && x <= 18) || (x >= 45 && x <= 52);
                    } else {
                        double d = Math.hypot(x - 31.5, y - 34.0);
                        inArch = (d >= 13.0 && d <= 21.5);
                    }
                    if (!inArch) continue;

                    boolean outerEdge = false;
                    if (y >= 34) {
                        outerEdge = (x == 11 || x == 18 || x == 45 || x == 52);
                    } else {
                        double d = Math.hypot(x - 31.5, y - 34.0);
                        outerEdge = (d < 14.2 || d > 20.3);
                    }
                    int block = ((x + y) / 7) % 3;
                    int c = outerEdge ? STONE_DARK : (block == 0) ? STONE_LIGHT : STONE_MID;
                    if (y < 14 && !outerEdge && (x % 3 == 0)) c = STONE_HI;
                    // Stone block seams
                    if (y >= 34 && y % 8 == 0) c = MORTAR;
                    setPixel(im, ox + x, y, c);
                }
            }

            // Keystone at top center of arch
            fillRect(im, ox + 29, 9, 6, 9, STONE_LIGHT);
            fillRect(im, ox + 30, 10, 4, 7, STONE_HI);

            // Mossy tufts on stone arch
            fillRect(im, ox + 14, 16, 4, 3, MOSS_MID);
            setPixel(im, ox + 15, 16, MOSS_LIGHT);
            fillRect(im, ox + 44, 21, 5, 3, MOSS_MID);
            setPixel(im, ox + 45, 21, MOSS_LIGHT);
            fillRect(im, ox + 12, 54, 5, 3, MOSS_DARK);

            applyLocalOutline(im, ox, 64, 64, OUTLINE);

            // Glowing arcane runes on pillars & keystone (pulse per frame)
            int runeCol = (f % 2 == 0) ? CYAN_HI : CYAN_LIGHT;
            int runeAlt = (f % 2 == 0) ? PURPLE_HI : CYAN_HI;
            fillRect(im, ox + 31, 12, 2, 3, runeAlt);
            for (int ry : new int[]{38, 46, 52}) {
                setPixel(im, ox + 14, ry, runeCol);
                setPixel(im, ox + 15, ry + 1, runeCol);
                setPixel(im, ox + 48, ry, runeCol);
                setPixel(im, ox + 47, ry + 1, runeCol);
            }
            // Orbiting energy sparkles
            double a = f * Math.PI / 3.0;
            int sx = cx + (int) Math.round(Math.cos(a) * 11);
            int sy = cy + (int) Math.round(Math.sin(a) * 14);
            setPixel(im, ox + sx, sy, PURE_WHITE);
            setPixel(im, ox + (64 - sx), 70 - sy, CYAN_HI);
        }
        return im;
    }

    // =========================================================================
    // 6. PLAYER HERO (320x32, 10 frames of 32x32)
    // 0..5: Walk, 6: Idle, 7: Jump, 8: Fall, 9: Dash
    // Feet touch bottom at y=31.
    // Original medieval dungeon adventurer: shaded steel sallet/knight helm with
    // warm rim light & glowing cyan eye slit, billowing royal cobalt cloak,
    // layered leather/steel pauldrons, belted tunic, buckled leather boots.
    // =========================================================================
    static BufferedImage buildPlayer() {
        BufferedImage im = new BufferedImage(320, 32, BufferedImage.TYPE_INT_ARGB);

        int[] bob = {0, -1, 0, 0, -1, 0};
        int[] leftStride  = {-3, -1, 2, 3, 1, -2};
        int[] rightStride = {3, 1, -2, -3, -1, 2};
        int[] capeFlare   = {1, 2, 3, 2, 1, 2};

        for (int f = 0; f < 6; f++) {
            drawHeroFrame(im, f * 32, bob[f], leftStride[f], rightStride[f], capeFlare[f], false, false);
        }
        // Frame 6: Idle
        drawHeroFrame(im, 6 * 32, 0, -2, 2, 1, false, false);
        // Frame 7: Jump
        drawHeroFrame(im, 7 * 32, -2, -2, 3, 3, true, false);
        // Frame 8: Fall
        drawHeroFrame(im, 8 * 32, 0, -3, 2, 5, false, true);
        // Frame 9: Dash
        drawHeroDash(im, 9 * 32);

        return im;
    }

    private static void drawHeroFrame(BufferedImage im, int ox, int bob, int lLegX, int rLegX,
                                      int capeSpread, boolean jump, boolean fall) {
        int hy = 4 + bob; // head top y

        // Billowing royal cobalt cloak behind adventurer
        int cloakTop = hy + 9;
        int cloakBot = fall ? 25 : 27 + bob / 2;
        for (int y = cloakTop; y <= cloakBot; y++) {
            double t = (double) (y - cloakTop) / Math.max(1, cloakBot - cloakTop);
            int xLeft = (int) Math.round(11 - t * (3 + capeSpread));
            int xRight = 16;
            for (int x = xLeft; x <= xRight; x++) {
                int c = CAPE_MID;
                if (x == xLeft || y == cloakBot) c = CAPE_DARK;
                else if (x <= xLeft + 2 && (y % 2 == 0)) c = CAPE_LIGHT;
                else if (y < cloakTop + 3) c = CAPE_HI;
                setPixel(im, ox + x, y, c);
            }
        }

        // Legs & buckled leather boots (touch y=30 inside outline -> outline reaches y=31!)
        int hipY = 22 + bob;
        int bootBottom = jump ? 27 : 30;
        // Back leg (right/rear)
        drawHeroLeg(im, ox + 16 + rLegX, hipY, bootBottom, LEATHER_DARK, STEEL_DARK);
        // Front leg
        drawHeroLeg(im, ox + 14 + lLegX, hipY, bootBottom, LEATHER_MID, LEATHER_LIGHT);

        // Belted cobalt tunic torso (x=11..20, y=14..22)
        fillRect(im, ox + 11, hy + 10, 10, 9, CAPE_MID);
        fillRect(im, ox + 12, hy + 10, 8, 3, CAPE_LIGHT);
        fillRect(im, ox + 18, hy + 11, 2, 7, CAPE_DARK);
        // Gold chest trim & clasp
        fillRect(im, ox + 15, hy + 10, 2, 6, GOLD_MID);
        setPixel(im, ox + 15, hy + 11, GOLD_HI);
        // Leather belt & gold buckle
        fillRect(im, ox + 11, hy + 17, 10, 2, LEATHER_DARK);
        fillRect(im, ox + 15, hy + 17, 3, 2, GOLD_LIGHT);
        setPixel(im, ox + 16, hy + 17, GOLD_HI);

        // Layered steel/leather pauldrons
        fillRect(im, ox + 9, hy + 9, 4, 4, STEEL_MID);
        fillRect(im, ox + 9, hy + 9, 3, 2, STEEL_HI);
        setPixel(im, ox + 10, hy + 12, LEATHER_MID);
        fillRect(im, ox + 19, hy + 9, 4, 4, STEEL_DARK);
        fillRect(im, ox + 19, hy + 9, 3, 2, STEEL_LIGHT);

        // Gauntlet / forearm
        int armY = fall ? hy + 8 : hy + 13;
        fillRect(im, ox + 19, armY, 3, 4, STEEL_MID);
        setPixel(im, ox + 20, armY, STEEL_HI);

        // Shaded steel sallet/knight helm (x=10..21, y=hy..hy+10)
        fillRect(im, ox + 11, hy + 1, 10, 9, STEEL_MID);
        fillRect(im, ox + 12, hy, 8, 2, STEEL_LIGHT);
        fillRect(im, ox + 11, hy + 1, 5, 3, STEEL_HI);     // warm rim light top-left
        fillRect(im, ox + 19, hy + 2, 2, 7, STEEL_DARK);   // back/right shade
        // Sallet neck guard flare
        fillRect(im, ox + 9, hy + 7, 3, 3, STEEL_DARK);
        setPixel(im, ox + 10, hy + 7, STEEL_MID);
        // Gold helm crest
        fillRect(im, ox + 13, hy - 1, 5, 2, GOLD_MID);
        fillRect(im, ox + 14, hy - 1, 3, 1, GOLD_HI);

        applyLocalOutline(im, ox, 32, 32, OUTLINE);

        // Deep visor slit & glowing cyan eye (drawn after outline so it remains dark inside)
        fillRect(im, ox + 14, hy + 5, 7, 2, OUTLINE);
        setPixel(im, ox + 17, hy + 5, CYAN_HI);
        setPixel(im, ox + 18, hy + 5, PURE_WHITE);
        setPixel(im, ox + 19, hy + 5, CYAN_LIGHT);
    }

    private static void drawHeroLeg(BufferedImage im, int x, int topY, int botY, int bootMain, int bootHi) {
        int midY = (topY + botY) / 2;
        fillRect(im, x, topY, 3, midY - topY, CAPE_DARK);
        fillRect(im, x, midY, 3, botY - midY + 1, bootMain);
        setPixel(im, x, midY, GOLD_MID); // boot buckle
        setPixel(im, x + 1, midY + 1, bootHi);
        fillRect(im, x, botY, 4, 1, bootMain); // boot toe
    }

    private static void drawHeroDash(BufferedImage im, int ox) {
        // Horizontal streamlined dash pose with cyan motion wisps
        // Trailing cyan wisps at x=1..12
        for (int y = 9; y <= 25; y += 3) {
            int len = 6 + (y % 5);
            for (int i = 0; i < len; i++) {
                int c = (i < 3) ? withAlpha(CYAN_DARK, 160) : (i < 6) ? CYAN_MID : CYAN_HI;
                setPixel(im, ox + 2 + i, y, c);
            }
        }
        // Streaming cobalt cloak
        for (int x = 5; x <= 15; x++) {
            setPixel(im, ox + x, 13, CAPE_LIGHT);
            setPixel(im, ox + x, 14, CAPE_MID);
            setPixel(im, ox + x, 15, CAPE_DARK);
        }
        // Leaning armored body & boots
        fillRect(im, ox + 13, 13, 8, 6, CAPE_MID);
        fillRect(im, ox + 15, 13, 5, 2, STEEL_LIGHT);
        fillRect(im, ox + 9, 19, 8, 4, LEATHER_MID);
        setPixel(im, ox + 9, 22, LEATHER_DARK);
        // Forward knight helm
        fillRect(im, ox + 18, 8, 9, 8, STEEL_MID);
        fillRect(im, ox + 19, 8, 6, 3, STEEL_HI);
        fillRect(im, ox + 21, 7, 4, 1, GOLD_HI);
        applyLocalOutline(im, ox, 32, 32, OUTLINE);
        // Glowing cyan visor streak
        fillRect(im, ox + 21, 12, 5, 2, OUTLINE);
        setPixel(im, ox + 23, 12, PURE_WHITE);
        setPixel(im, ox + 24, 12, CYAN_HI);
        setPixel(im, ox + 13, 11, CYAN_HI);
    }

    // =========================================================================
    // 7. WEAPONS (640x32, 20 frames of 32x32)
    // =========================================================================
    static BufferedImage buildWeapons() {
        BufferedImage im = new BufferedImage(640, 32, BufferedImage.TYPE_INT_ARGB);

        // 0: Iron Shortsword
        int ox0 = 0;
        fillRect(im, ox0 + 5, 24, 3, 3, GOLD_MID);
        setPixel(im, ox0 + 6, 25, GOLD_HI);
        drawLine(im, ox0 + 7, 23, ox0 + 10, 20, LEATHER_MID);
        drawLine(im, ox0 + 8, 24, ox0 + 11, 21, LEATHER_DARK);
        // Winged gold crossguard
        drawLine(im, ox0 + 8, 17, ox0 + 14, 23, GOLD_MID);
        drawLine(im, ox0 + 9, 17, ox0 + 14, 22, GOLD_HI);
        // Double-edged steel blade with fuller
        for (int i = 0; i < 14; i++) {
            int bx = ox0 + 12 + i, by = 19 - i;
            setPixel(im, bx - 1, by - 1, STEEL_HI);
            setPixel(im, bx, by - 1, PURE_WHITE);
            setPixel(im, bx, by, (i < 10) ? STEEL_DARK : STEEL_LIGHT); // fuller
            setPixel(im, bx + 1, by, STEEL_LIGHT);
            setPixel(im, bx + 1, by + 1, STEEL_MID);
        }
        setPixel(im, ox0 + 26, 4, PURE_WHITE);
        applyLocalOutline(im, ox0, 32, 32, OUTLINE);

        // 1: Titan Greatsword
        int ox1 = 32;
        fillRect(im, ox1 + 3, 25, 4, 4, PURPLE_MID);
        setPixel(im, ox1 + 4, 26, PURPLE_HI);
        for (int i = 0; i < 4; i++) {
            setPixel(im, ox1 + 6 + i, 25 - i, LEATHER_DARK);
            setPixel(im, ox1 + 7 + i, 25 - i, LEATHER_MID);
        }
        // Heavy iron & gold crossguard
        drawLine(im, ox1 + 6, 17, ox1 + 14, 25, STEEL_DARK);
        drawLine(im, ox1 + 7, 17, ox1 + 14, 24, STEEL_LIGHT);
        fillRect(im, ox1 + 9, 20, 3, 3, GOLD_HI);
        // Massive broad notched blade with crimson rune fuller
        for (int i = 0; i < 16; i++) {
            int bx = ox1 + 11 + i, by = 20 - i;
            setPixel(im, bx - 2, by - 1, STEEL_HI);
            setPixel(im, bx - 1, by - 1, STEEL_LIGHT);
            setPixel(im, bx - 1, by, (i >= 2 && i <= 11) ? RED_HEART : STEEL_MID);
            setPixel(im, bx, by, (i >= 3 && i <= 10) ? RED_HI : STEEL_MID);
            setPixel(im, bx + 1, by, STEEL_DARK);
            setPixel(im, bx + 1, by + 1, STEEL_DARK);
        }
        // Notches & tip
        setPixel(im, ox1 + 27, 3, PURE_WHITE);
        setPixel(im, ox1 + 26, 3, STEEL_HI);
        applyLocalOutline(im, ox1, 32, 32, OUTLINE);

        // 2: Royal Bow (curved forward toward right, string on left, arrow pointing right)
        int ox2 = 64;
        int[] bowX = {12, 14, 16, 17, 18, 18, 18, 17, 16, 14, 12};
        int[] bowY = {4,  6,  9,  12, 15, 16, 17, 20, 23, 26, 28};
        for (int k = 0; k < bowX.length - 1; k++) {
            drawLine(im, ox2 + bowX[k], bowY[k], ox2 + bowX[k + 1], bowY[k + 1], WOOD_MID);
            drawLine(im, ox2 + bowX[k] + 1, bowY[k], ox2 + bowX[k + 1] + 1, bowY[k + 1], WOOD_HI);
        }
        // Gold limb tips & leather grip
        fillRect(im, ox2 + 11, 3, 3, 2, GOLD_HI);
        fillRect(im, ox2 + 11, 27, 3, 2, GOLD_HI);
        fillRect(im, ox2 + 17, 14, 3, 4, LEATHER_DARK);
        // Bowstring (left) & nocked arrow pointing right
        drawLine(im, ox2 + 12, 4, ox2 + 12, 27, CREAM_HI);
        drawLine(im, ox2 + 11, 16, ox2 + 25, 16, WOOD_LIGHT);
        fillRect(im, ox2 + 24, 15, 3, 3, STEEL_HI);
        setPixel(im, ox2 + 27, 16, PURE_WHITE);
        fillRect(im, ox2 + 10, 14, 3, 2, CYAN_LIGHT);
        fillRect(im, ox2 + 10, 17, 3, 2, CYAN_LIGHT);
        applyLocalOutline(im, ox2, 32, 32, OUTLINE);

        // 3: Flintlock Revolver
        int ox3 = 96;
        // Carved walnut grip & brass buttcap
        for (int i = 0; i < 7; i++) {
            fillRect(im, ox3 + 6 - i / 2, 16 + i, 4, 1, (i % 2 == 0) ? WOOD_MID : WOOD_LIGHT);
        }
        fillRect(im, ox3 + 3, 22, 4, 2, GOLD_MID);
        // Rotating steel cylinder
        fillRect(im, ox3 + 9, 12, 6, 6, STEEL_MID);
        fillRect(im, ox3 + 10, 12, 4, 2, STEEL_HI);
        setPixel(im, ox3 + 11, 14, STEEL_DARK);
        setPixel(im, ox3 + 13, 16, STEEL_DARK);
        // Long octagonal steel barrel & gold front sight
        fillRect(im, ox3 + 15, 12, 13, 4, STEEL_MID);
        fillRect(im, ox3 + 15, 12, 13, 2, STEEL_HI);
        setPixel(im, ox3 + 27, 11, GOLD_HI);
        // Hammer & trigger guard
        fillRect(im, ox3 + 7, 11, 2, 2, GOLD_MID);
        drawRect(im, ox3 + 9, 17, 4, 3, GOLD_DARK);
        applyLocalOutline(im, ox3, 32, 32, OUTLINE);

        // 4: Staff of Embers
        int ox4 = 128;
        for (int i = 0; i < 18; i++) {
            int sx = ox4 + 4 + i, sy = 27 - i;
            setPixel(im, sx, sy, WOOD_DARK);
            setPixel(im, sx + 1, sy, WOOD_MID);
            if (i % 4 == 0) setPixel(im, sx + 1, sy, WOOD_HI);
        }
        // Gold socket collar & twin claw prongs
        fillRect(im, ox4 + 19, 8, 4, 4, GOLD_MID);
        setPixel(im, ox4 + 20, 9, GOLD_HI);
        drawLine(im, ox4 + 20, 8, ox4 + 20, 4, GOLD_HI);
        drawLine(im, ox4 + 23, 11, ox4 + 27, 11, GOLD_HI);
        // Glowing blazing ember ruby
        fillCircle(im, ox4 + 24, 7, 3, FIRE_MID);
        fillCircle(im, ox4 + 24, 7, 2, FIRE_LIGHT);
        setPixel(im, ox4 + 24, 6, FIRE_HI);
        setPixel(im, ox4 + 23, 6, PURE_WHITE);
        applyLocalOutline(im, ox4, 32, 32, OUTLINE);
        setPixel(im, ox4 + 26, 3, FIRE_HI);
        setPixel(im, ox4 + 28, 6, FIRE_LIGHT);

        // 5: Shadow Daggers (crossed dual obsidian blades with violet runes)
        int ox5 = 160;
        // Dagger A (bottom-left to top-right)
        drawLine(im, ox5 + 5, 25, ox5 + 8, 22, GOLD_MID);
        drawLine(im, ox5 + 7, 20, ox5 + 10, 23, GOLD_HI);
        for (int i = 0; i < 13; i++) {
            int dx = ox5 + 9 + i, dy = 21 - i;
            setPixel(im, dx, dy, PURPLE_DARK);
            setPixel(im, dx + 1, dy, PURPLE_MID);
            setPixel(im, dx, dy - 1, PURPLE_HI);
            if (i == 4 || i == 8) setPixel(im, dx, dy, CYAN_HI);
        }
        setPixel(im, ox5 + 22, 7, PURE_WHITE);
        // Dagger B (top-left to bottom-right)
        drawLine(im, ox5 + 6, 8, ox5 + 9, 11, GOLD_MID);
        for (int i = 0; i < 12; i++) {
            int dx = ox5 + 9 + i, dy = 11 + i;
            setPixel(im, dx, dy, PURPLE_DARK);
            setPixel(im, dx + 1, dy, PURPLE_LIGHT);
            setPixel(im, dx, dy + 1, PURPLE_MID);
        }
        setPixel(im, ox5 + 21, 23, PURE_WHITE);
        applyLocalOutline(im, ox5, 32, 32, OUTLINE);

        // 6: Heavy Crossbow
        int ox6 = 192;
        // Wooden stock & grip
        fillRect(im, ox6 + 5, 15, 19, 4, WOOD_MID);
        fillRect(im, ox6 + 5, 15, 19, 1, WOOD_HI);
        fillRect(im, ox6 + 6, 19, 4, 4, WOOD_DARK);
        fillRect(im, ox6 + 10, 15, 4, 4, GOLD_MID); // brass inlay
        // Steel bow prod & stirrup
        for (int y = 5; y <= 26; y++) {
            int curve = Math.abs(y - 16) / 3;
            setPixel(im, ox6 + 21 - curve, y, STEEL_MID);
            setPixel(im, ox6 + 22 - curve, y, STEEL_HI);
        }
        drawLine(im, ox6 + 17, 6, ox6 + 17, 25, CREAM_HI); // taut bowstring
        // Heavy loaded bolt
        drawLine(im, ox6 + 10, 14, ox6 + 27, 14, STEEL_LIGHT);
        fillRect(im, ox6 + 26, 13, 3, 3, GOLD_HI);
        setPixel(im, ox6 + 29, 14, PURE_WHITE);
        applyLocalOutline(im, ox6, 32, 32, OUTLINE);

        // 7: Glacial Wand
        int ox7 = 224;
        for (int i = 0; i < 16; i++) {
            int wx = ox7 + 5 + i, wy = 26 - i;
            setPixel(im, wx, wy, CYAN_DARK);
            setPixel(im, wx + 1, wy, (i % 3 == 0) ? STEEL_HI : CYAN_MID);
        }
        fillRect(im, ox7 + 19, 9, 3, 3, STEEL_HI);
        // Faceted ice crystal cluster
        fillCircle(im, ox7 + 23, 7, 4, CYAN_MID);
        fillCircle(im, ox7 + 23, 7, 3, CYAN_LIGHT);
        fillRect(im, ox7 + 22, 4, 2, 5, CYAN_HI);
        setPixel(im, ox7 + 23, 5, PURE_WHITE);
        setPixel(im, ox7 + 23, 2, CYAN_HI);
        setPixel(im, ox7 + 27, 7, CYAN_HI);
        applyLocalOutline(im, ox7, 32, 32, OUTLINE);
        setPixel(im, ox7 + 19, 4, PURE_WHITE);
        setPixel(im, ox7 + 27, 11, CYAN_HI);

        // 8: Thunder Halberd
        int ox8 = 256;
        for (int i = 0; i < 20; i++) {
            int hx = ox8 + 3 + i, hy = 28 - i;
            setPixel(im, hx, hy, WOOD_DARK);
            setPixel(im, hx + 1, hy, WOOD_MID);
        }
        // Gold socket collar
        fillRect(im, ox8 + 19, 8, 4, 4, GOLD_MID);
        setPixel(im, ox8 + 20, 9, GOLD_HI);
        // Spear tip
        drawLine(im, ox8 + 22, 8, ox8 + 27, 3, STEEL_LIGHT);
        drawLine(im, ox8 + 23, 8, ox8 + 27, 4, STEEL_HI);
        setPixel(im, ox8 + 28, 3, PURE_WHITE);
        // Sweeping crescent axe blade
        for (int y = 4; y <= 14; y++) {
            int span = (y < 9) ? (y - 3) : (15 - y);
            for (int dx = 0; dx < span; dx++) {
                int c = (dx == span - 1) ? STEEL_HI : (dx >= span - 2) ? STEEL_LIGHT : STEEL_MID;
                setPixel(im, ox8 + 22 + dx, y + 2, c);
            }
        }
        // Back spike
        drawLine(im, ox8 + 18, 8, ox8 + 15, 5, STEEL_LIGHT);
        applyLocalOutline(im, ox8, 32, 32, OUTLINE);
        // Crackling cyan lightning spark
        setPixel(im, ox8 + 27, 10, CYAN_HI);
        setPixel(im, ox8 + 28, 9, PURE_WHITE);
        setPixel(im, ox8 + 26, 12, CYAN_LIGHT);

        // 9: Sun-Forged Broadsword (golden glowing fuller & winged sun guard)
        int ox9 = 9 * 32;
        fillRect(im, ox9 + 4, 24, 4, 4, GOLD_HI);
        drawLine(im, ox9 + 6, 23, ox9 + 11, 18, LEATHER_MID);
        drawLine(im, ox9 + 7, 15, ox9 + 16, 24, GOLD_HI);
        drawLine(im, ox9 + 8, 15, ox9 + 16, 23, FIRE_LIGHT);
        for (int i = 0; i < 16; i++) {
            int bx = ox9 + 11 + i, by = 19 - i;
            setPixel(im, bx, by, GOLD_HI);
            setPixel(im, bx + 1, by, STEEL_HI);
            setPixel(im, bx - 1, by, FIRE_LIGHT);
            setPixel(im, bx, by + 1, STEEL_MID);
        }
        setPixel(im, ox9 + 27, 3, PURE_WHITE);
        applyLocalOutline(im, ox9, 32, 32, OUTLINE);

        // 10: Trench Flintlock (compact double-banded brass & iron pistol)
        int ox10 = 10 * 32;
        fillRect(im, ox10 + 5, 16, 4, 7, WOOD_MID);
        fillRect(im, ox10 + 4, 22, 4, 2, GOLD_MID);
        fillRect(im, ox10 + 8, 12, 17, 5, STEEL_DARK);
        fillRect(im, ox10 + 8, 12, 17, 2, STEEL_LIGHT);
        fillRect(im, ox10 + 18, 12, 3, 5, GOLD_MID);
        setPixel(im, ox10 + 25, 13, FIRE_HI);
        applyLocalOutline(im, ox10, 32, 32, OUTLINE);

        // 11: Marksman Revolver (silver barrel with gold drum & green laser sight)
        int ox11 = 11 * 32;
        fillRect(im, ox11 + 5, 17, 4, 6, LEATHER_MID);
        fillRect(im, ox11 + 9, 12, 6, 6, GOLD_MID);
        fillRect(im, ox11 + 10, 12, 4, 2, GOLD_HI);
        fillRect(im, ox11 + 15, 11, 14, 4, STEEL_HI);
        fillRect(im, ox11 + 15, 14, 14, 2, STEEL_MID);
        fillRect(im, ox11 + 26, 9, 2, 2, MOSS_LIGHT);
        setPixel(im, ox11 + 12, 14, PURE_WHITE);
        applyLocalOutline(im, ox11, 32, 32, OUTLINE);

        // 12: Void-Magic Burst (amethyst-crested void wand)
        int ox12 = 12 * 32;
        for (int i = 0; i < 16; i++) {
            setPixel(im, ox12 + 5 + i, 26 - i, PURPLE_DARK);
            setPixel(im, ox12 + 6 + i, 26 - i, PURPLE_MID);
        }
        fillCircle(im, ox12 + 23, 8, 4, PURPLE_MID);
        fillCircle(im, ox12 + 23, 8, 2, PURPLE_HI);
        setPixel(im, ox12 + 22, 7, PURE_WHITE);
        applyLocalOutline(im, ox12, 32, 32, OUTLINE);

        // 13: Rune Energy Pistol (cyan-rune infused obsidian sidearm)
        int ox13 = 13 * 32;
        fillRect(im, ox13 + 5, 16, 4, 7, STEEL_DARK);
        fillRect(im, ox13 + 9, 11, 18, 6, STEEL_MID);
        fillRect(im, ox13 + 11, 12, 12, 3, CYAN_LIGHT);
        fillRect(im, ox13 + 13, 13, 8, 1, CYAN_HI);
        setPixel(im, ox13 + 27, 13, PURE_WHITE);
        applyLocalOutline(im, ox13, 32, 32, OUTLINE);

        // 14: Sawed-Off Scattergun (twin brass barrels & oak stock)
        int ox14 = 14 * 32;
        fillRect(im, ox14 + 3, 17, 6, 6, WOOD_MID);
        fillRect(im, ox14 + 4, 17, 5, 2, WOOD_HI);
        fillRect(im, ox14 + 9, 12, 15, 3, STEEL_LIGHT);
        fillRect(im, ox14 + 9, 15, 15, 3, STEEL_DARK);
        fillRect(im, ox14 + 13, 12, 3, 6, GOLD_MID);
        setPixel(im, ox14 + 24, 13, FIRE_LIGHT);
        applyLocalOutline(im, ox14, 32, 32, OUTLINE);

        // 15: High-Caliber Rail-Rifle (long turquoise magnetic coils & stock)
        int ox15 = 15 * 32;
        fillRect(im, ox15 + 2, 16, 7, 5, WOOD_DARK);
        fillRect(im, ox15 + 8, 12, 21, 5, STEEL_MID);
        fillRect(im, ox15 + 11, 11, 4, 7, CYAN_MID);
        fillRect(im, ox15 + 17, 11, 4, 7, CYAN_MID);
        fillRect(im, ox15 + 23, 11, 4, 7, CYAN_LIGHT);
        fillRect(im, ox15 + 10, 14, 19, 1, CYAN_HI);
        setPixel(im, ox15 + 29, 14, PURE_WHITE);
        applyLocalOutline(im, ox15, 32, 32, OUTLINE);

        // 16: Abyssal Brass Railcannon (ornate heavy gold/brass coil cannon)
        int ox16 = 16 * 32;
        fillRect(im, ox16 + 3, 16, 6, 6, GOLD_DARK);
        fillRect(im, ox16 + 8, 10, 21, 8, GOLD_MID);
        fillRect(im, ox16 + 10, 12, 17, 4, FIRE_MID);
        fillRect(im, ox16 + 12, 13, 14, 2, FIRE_HI);
        fillRect(im, ox16 + 14, 9, 3, 10, STEEL_HI);
        fillRect(im, ox16 + 21, 9, 3, 10, STEEL_HI);
        setPixel(im, ox16 + 29, 14, PURE_WHITE);
        applyLocalOutline(im, ox16, 32, 32, OUTLINE);

        // 17: Heavy Cutlass (broad curved pirate/mercenary blade with ornate gold basket guard)
        int ox17 = 17 * 32;
        fillRect(im, ox17 + 4, 24, 3, 4, GOLD_MID);
        drawLine(im, ox17 + 6, 23, ox17 + 10, 19, LEATHER_DARK);
        drawLine(im, ox17 + 6, 18, ox17 + 12, 24, GOLD_HI);
        drawLine(im, ox17 + 5, 22, ox17 + 9, 25, GOLD_LIGHT); // basket knuckle-bow
        for (int i = 0; i < 16; i++) {
            int cx = ox17 + 10 + i;
            int cy = 19 - i + (int) Math.round(Math.sin(i * 0.22) * -1.8);
            fillRect(im, cx, cy - 1, 2, 3, STEEL_LIGHT);
            setPixel(im, cx, cy - 1, STEEL_HI);
            setPixel(im, cx + 1, cy + 1, STEEL_DARK);
        }
        setPixel(im, ox17 + 26, 4, PURE_WHITE);
        applyLocalOutline(im, ox17, 32, 32, OUTLINE);

        // 18: Broken Staff (splintered wooden staff with cracked dim crystal shards - Scholar parry stave)
        int ox18 = 18 * 32;
        for (int i = 0; i < 16; i++) {
            int sx = ox18 + 5 + i, sy = 26 - i;
            setPixel(im, sx, sy, WOOD_DARK);
            setPixel(im, sx + 1, sy, WOOD_MID);
            if (i % 5 == 0) setPixel(im, sx, sy - 1, WOOD_LIGHT);
        }
        // Cracked wooden fork & dull amethyst sliver
        drawLine(im, ox18 + 20, 10, ox18 + 24, 5, WOOD_LIGHT);
        drawLine(im, ox18 + 21, 11, ox18 + 25, 11, WOOD_DARK);
        setPixel(im, ox18 + 23, 8, PURPLE_LIGHT);
        setPixel(im, ox18 + 24, 7, PURPLE_DARK);
        setPixel(im, ox18 + 27, 4, CYAN_DARK);
        applyLocalOutline(im, ox18, 32, 32, OUTLINE);

        // 19: Ranger's Small Dagger (compact steel hunting dirk with emerald wrap & brass crossguard)
        int ox19 = 19 * 32;
        fillRect(im, ox19 + 7, 22, 3, 3, GOLD_MID);
        drawLine(im, ox19 + 9, 21, ox19 + 12, 18, MOSS_MID);
        drawLine(im, ox19 + 10, 15, ox19 + 15, 20, GOLD_HI);
        for (int i = 0; i < 10; i++) {
            int dx = ox19 + 13 + i, dy = 17 - i;
            setPixel(im, dx, dy, STEEL_HI);
            setPixel(im, dx + 1, dy, STEEL_LIGHT);
            setPixel(im, dx + 1, dy + 1, STEEL_DARK);
        }
        setPixel(im, ox19 + 23, 7, PURE_WHITE);
        applyLocalOutline(im, ox19, 32, 32, OUTLINE);

        return im;
    }

    // =========================================================================
    // 8. SLASH ANIMATION (128x32, 4 frames of 32x32)
    // =========================================================================
    static BufferedImage buildSlash() {
        BufferedImage im = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);

        // Frame 0: Initiation spark + thin arc
        drawCrescent(im, 0, 10, 1, CYAN_MID, CYAN_HI, PURE_WHITE);
        drawSparkle(im, 24, 16, PURE_WHITE, CYAN_HI);

        // Frame 1: Full brilliant crescent slash
        drawCrescent(im, 32, 13, 3, CYAN_MID, CYAN_LIGHT, PURE_WHITE);

        // Frame 2: Widened sweeping arc with trailing mist
        drawCrescent(im, 64, 14, 2, CYAN_DARK, CYAN_MID, CYAN_HI);
        setPixel(im, 64 + 26, 7, PURE_WHITE);
        setPixel(im, 64 + 27, 25, PURE_WHITE);
        setPixel(im, 64 + 21, 3, CYAN_HI);

        // Frame 3: Dissipating sparkles & wisps
        int ox3 = 96;
        drawSparkle(im, ox3 + 23, 9, PURE_WHITE, CYAN_LIGHT);
        drawSparkle(im, ox3 + 26, 16, PURE_WHITE, CYAN_HI);
        drawSparkle(im, ox3 + 22, 23, CYAN_HI, CYAN_MID);

        return im;
    }

    private static void drawCrescent(BufferedImage im, int ox, int radius, int thickness, int cEdge, int cMid, int cCore) {
        int cx = ox + 13, cy = 16;
        for (int deg = -72; deg <= 72; deg += 2) {
            double rad = Math.toRadians(deg);
            double taper = 1.0 - (Math.abs(deg) / 80.0);
            int thick = Math.max(1, (int) Math.round(thickness * taper));
            for (int t = -thick; t <= thick; t++) {
                int rx = cx + (int) Math.round(Math.cos(rad) * (radius + t));
                int ry = cy + (int) Math.round(Math.sin(rad) * (radius + t));
                int c = (t == 0) ? cCore : (Math.abs(t) == 1) ? cMid : cEdge;
                if (rx >= ox && rx < ox + 32) setPixel(im, rx, ry, c);
            }
        }
    }

    // =========================================================================
    // 9. PROJECTILES (128x32, 4 frames of 32x32)
    // 0: Fletched Arrow, 1: Brass Bullet, 2: Blazing Fireball, 3: Abyssal Dark Orb
    // =========================================================================
    static BufferedImage buildProjectiles() {
        BufferedImage im = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);

        // 0: Fletched Arrow (centered at y=16, pointing right)
        int ox0 = 0;
        drawLine(im, ox0 + 5, 16, ox0 + 23, 16, WOOD_MID);
        drawLine(im, ox0 + 6, 15, ox0 + 22, 15, WOOD_LIGHT);
        // Steel arrowhead
        fillRect(im, ox0 + 22, 14, 3, 4, STEEL_LIGHT);
        fillRect(im, ox0 + 24, 15, 3, 2, STEEL_HI);
        setPixel(im, ox0 + 27, 16, PURE_WHITE);
        // Cyan/cream fletching
        fillRect(im, ox0 + 5, 13, 4, 2, CYAN_LIGHT);
        fillRect(im, ox0 + 5, 17, 4, 2, CYAN_MID);
        applyLocalOutline(im, ox0, 32, 32, OUTLINE);

        // 1: Brass Bullet with spark trail
        int ox1 = 32;
        fillRect(im, ox1 + 11, 13, 11, 6, GOLD_MID);
        fillRect(im, ox1 + 12, 13, 9, 2, GOLD_HI);
        fillRect(im, ox1 + 21, 14, 3, 4, GOLD_LIGHT);
        setPixel(im, ox1 + 24, 15, PURE_WHITE);
        setPixel(im, ox1 + 24, 16, PURE_WHITE);
        applyLocalOutline(im, ox1, 32, 32, OUTLINE);
        // Spark trail behind
        fillRect(im, ox1 + 4, 15, 5, 2, FIRE_LIGHT);
        setPixel(im, ox1 + 3, 14, FIRE_HI);
        setPixel(im, ox1 + 6, 18, FIRE_MID);

        // 2: Blazing Fireball
        int ox2 = 64;
        fillCircle(im, ox2 + 17, 16, 7, FIRE_DARK);
        fillCircle(im, ox2 + 18, 16, 5, FIRE_MID);
        fillCircle(im, ox2 + 19, 16, 3, FIRE_LIGHT);
        fillCircle(im, ox2 + 20, 16, 2, FIRE_HI);
        setPixel(im, ox2 + 20, 15, PURE_WHITE);
        // Flame tail
        fillRect(im, ox2 + 7, 14, 5, 4, FIRE_DARK);
        fillRect(im, ox2 + 9, 15, 4, 2, FIRE_MID);
        setPixel(im, ox2 + 5, 13, FIRE_LIGHT);
        setPixel(im, ox2 + 6, 18, FIRE_MID);
        applyLocalOutline(im, ox2, 32, 32, OUTLINE);

        // 3: Abyssal Dark Orb
        int ox3 = 96;
        fillCircle(im, ox3 + 16, 16, 8, PURPLE_DARK);
        fillCircle(im, ox3 + 16, 16, 6, PURPLE_MID);
        fillCircle(im, ox3 + 16, 16, 4, PURPLE_LIGHT);
        fillCircle(im, ox3 + 16, 16, 2, PURPLE_HI);
        setPixel(im, ox3 + 15, 15, PURE_WHITE);
        applyLocalOutline(im, ox3, 32, 32, OUTLINE);
        // Orbiting dark sparks
        setPixel(im, ox3 + 7, 11, PURPLE_HI);
        setPixel(im, ox3 + 25, 21, PURPLE_LIGHT);
        setPixel(im, ox3 + 8, 22, PURPLE_MID);

        return im;
    }

    // =========================================================================
    // 10. PARTICLES (128x16, 8 frames of 16x16)
    // 0 Dust, 1 Blood, 2 Slime, 3 Sparkle, 4 Cyan Dash Wisp, 5 Ember, 6 Wood Splinter, 7 Shockwave
    // =========================================================================
    static BufferedImage buildParticles() {
        BufferedImage im = new BufferedImage(128, 16, BufferedImage.TYPE_INT_ARGB);

        // 0: Dust puff
        fillCircle(im, 8, 8, 4, STONE_MID);
        fillCircle(im, 7, 7, 3, STONE_LIGHT);
        setPixel(im, 6, 6, STONE_HI);

        // 1: Blood droplet
        fillCircle(im, 16 + 8, 9, 3, RED_DARK);
        fillCircle(im, 16 + 8, 8, 2, RED_HEART);
        setPixel(im, 16 + 8, 5, RED_HEART);
        setPixel(im, 16 + 7, 7, RED_HI);

        // 2: Slime glob
        fillCircle(im, 32 + 8, 8, 3, SLIME_MID);
        fillCircle(im, 32 + 7, 7, 2, SLIME_LIGHT);
        setPixel(im, 32 + 7, 6, SLIME_HI);

        // 3: Gold Sparkle
        drawSparkle(im, 48 + 8, 8, PURE_WHITE, GOLD_HI);
        setPixel(im, 48 + 8, 4, GOLD_LIGHT);
        setPixel(im, 48 + 8, 12, GOLD_LIGHT);
        setPixel(im, 48 + 4, 8, GOLD_LIGHT);
        setPixel(im, 48 + 12, 8, GOLD_LIGHT);

        // 4: Cyan Dash Wisp
        fillCircle(im, 64 + 8, 8, 3, CYAN_MID);
        fillRect(im, 64 + 3, 7, 6, 2, CYAN_LIGHT);
        setPixel(im, 64 + 9, 8, CYAN_HI);
        setPixel(im, 64 + 10, 8, PURE_WHITE);

        // 5: Ember
        fillCircle(im, 80 + 8, 8, 2, FIRE_MID);
        setPixel(im, 80 + 8, 8, FIRE_HI);
        setPixel(im, 80 + 8, 5, FIRE_LIGHT);
        setPixel(im, 80 + 7, 7, PURE_WHITE);

        // 6: Wood Splinter
        drawLine(im, 96 + 4, 11, 96 + 11, 4, WOOD_DARK);
        drawLine(im, 96 + 5, 11, 96 + 11, 5, WOOD_LIGHT);
        setPixel(im, 96 + 8, 7, WOOD_HI);

        // 7: Shockwave ring/arc
        fillRect(im, 112 + 7, 2, 3, 12, STONE_LIGHT);
        fillRect(im, 112 + 8, 3, 2, 10, STONE_HI);
        fillRect(im, 112 + 8, 5, 1, 6, PURE_WHITE);

        return im;
    }

    // =========================================================================
    // 11. SLIME ENEMY (128x32, 4 frames of 32x32)
    // 0: idle dome, 1: squashed crouch, 2: stretched leap, 3: landing bounce.
    // Bottom at y=31. Translucent forest-moss jelly body with dark outline,
    // 4-tone shading, internal bubbles, glowing core, expressive angry eyes.
    // =========================================================================
    static BufferedImage buildSlime() {
        BufferedImage im = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);

        drawSlimeFrame(im, 0,   16, 30, 11.0, 9.0, 0);   // 0: Idle dome
        drawSlimeFrame(im, 32,  16, 30, 13.0, 6.5, 2);   // 1: Squashed crouch
        drawSlimeFrame(im, 64,  16, 28, 8.5, 13.5, -3);  // 2: Stretched leap
        drawSlimeFrame(im, 96,  16, 30, 12.0, 7.5, 1);   // 3: Landing bounce

        return im;
    }

    private static void drawSlimeFrame(BufferedImage im, int ox, int cx, int baseY,
                                       double rx, double ry, int eyeShiftY) {
        int topY = (int) Math.floor(baseY - ry * 1.8);
        for (int y = topY; y <= baseY; y++) {
            for (int x = (int) (cx - rx - 1); x <= (int) (cx + rx + 1); x++) {
                double dx = (x - cx) / rx;
                double dy = (y - baseY) / (ry * 1.5);
                double d2 = dx * dx + dy * dy;
                if (y <= baseY && d2 <= 1.0) {
                    int c = SLIME_MID;
                    if (d2 > 0.72 || y >= baseY - 1) c = SLIME_DARK;
                    else if (dy < -0.35 && dx < 0.35) c = SLIME_LIGHT;
                    // Subtle dither transition
                    if (d2 > 0.62 && d2 <= 0.72 && ((x + y) & 1) == 0) c = SLIME_DARK;
                    // Glowing emerald inner core
                    if (dx * dx + (dy + 0.35) * (dy + 0.35) < 0.14) c = SLIME_HI;
                    setPixel(im, ox + x, y, c);
                }
            }
        }

        applyLocalOutline(im, ox, 32, 32, OUTLINE);

        // Glossy specular shine & internal air bubbles
        fillRect(im, ox + cx - 6, baseY - (int) (ry * 1.25), 3, 2, PURE_WHITE);
        setPixel(im, ox + cx - 3, baseY - (int) (ry * 1.25) + 1, SLIME_HI);
        setPixel(im, ox + cx + 5, baseY - 4, SLIME_HI);
        setPixel(im, ox + cx - 6, baseY - 3, SLIME_LIGHT);

        // Angry expressive eyes with furrowed brows
        int ey = baseY - (int) (ry * 0.65) + eyeShiftY;
        // Left eye
        fillRect(im, ox + cx - 6, ey - 1, 3, 3, OUTLINE);
        setPixel(im, ox + cx - 5, ey, PURE_WHITE);
        setPixel(im, ox + cx - 6, ey - 2, OUTLINE); // angry brow
        // Right eye
        fillRect(im, ox + cx + 3, ey - 1, 3, 3, OUTLINE);
        setPixel(im, ox + cx + 4, ey, PURE_WHITE);
        setPixel(im, ox + cx + 5, ey - 2, OUTLINE); // angry brow
    }

    // =========================================================================
    // 12. CAVERN BAT (128x32, 4 frames of 32x32)
    // Scalloped veined crimson-plum wings, fuzzy violet body, pointed ears, golden eyes, fangs
    // =========================================================================
    static BufferedImage buildBat() {
        BufferedImage im = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);
        int[] wingTipY = {-7, -2, 6, 1};

        for (int f = 0; f < 4; f++) {
            int ox = f * 32;
            int wy = wingTipY[f];

            // Left & right scalloped veined crimson-plum wings
            for (int d = 3; d <= 13; d++) {
                double t = (d - 3) / 10.0;
                int topY = 14 + (int) Math.round(wy * t);
                int span = (d < 6) ? 6 : (d < 10) ? 7 : (d < 12) ? 5 : 3;
                // Scallop cutouts along bottom membrane edge
                if (d == 6 || d == 10) span -= 2;
                for (int dy = 0; dy < span; dy++) {
                    int y = topY + dy;
                    int c = (dy == 0) ? BAT_DARK : (dy == 1 || d == 7) ? BAT_WING : BAT_WING_DK;
                    setPixel(im, ox + 15 - d, y, c);
                    setPixel(im, ox + 16 + d, y, c);
                }
            }

            // Fuzzy plum-violet body & head oval
            fillEllipse(im, ox + 16, 17, 4, 5, BAT_MID);
            fillCircle(im, ox + 16, 13, 4, BAT_MID);
            fillRect(im, ox + 14, 10, 4, 2, BAT_LIGHT);
            // Pointed ears
            fillRect(im, ox + 11, 7, 2, 4, BAT_MID);
            setPixel(im, ox + 11, 6, BAT_LIGHT);
            setPixel(im, ox + 12, 8, BAT_WING);
            fillRect(im, ox + 19, 7, 2, 4, BAT_MID);
            setPixel(im, ox + 20, 6, BAT_LIGHT);
            setPixel(im, ox + 19, 8, BAT_WING);

            applyLocalOutline(im, ox, 32, 32, OUTLINE);

            // Golden eyes & tiny white fangs
            fillRect(im, ox + 13, 12, 2, 2, GOLD_HI);
            fillRect(im, ox + 17, 12, 2, 2, GOLD_HI);
            setPixel(im, ox + 14, 15, PURE_WHITE);
            setPixel(im, ox + 17, 15, PURE_WHITE);
        }
        return im;
    }

    // =========================================================================
    // 13. SKELETON WARRIOR (128x32, 4 frames of 32x32)
    // Bottom at y=31. Weathered bone skull with jaw & glowing ember eyes,
    // shaded ribcage, rusted iron shoulder pauldron, tattered crimson surcoat, notched broadsword.
    // =========================================================================
    static BufferedImage buildSkeleton() {
        BufferedImage im = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);
        int[] legStride = {-2, 0, 2, 0};
        int[] bob = {0, -1, 0, -1};

        for (int f = 0; f < 4; f++) {
            int ox = f * 32;
            int ls = legStride[f];
            int by = bob[f];

            // Striding bone legs touching y=30 (outline at y=31)
            fillRect(im, ox + 13 + ls, 23, 2, 8, BONE_MID);
            fillRect(im, ox + 13 + ls, 29, 3, 2, BONE_LIGHT);
            fillRect(im, ox + 17 - ls, 23, 2, 8, BONE_DARK);
            fillRect(im, ox + 17 - ls, 29, 3, 2, BONE_MID);

            // Tattered crimson surcoat & belt
            fillRect(im, ox + 12, 19 + by, 8, 5, RED_DARK);
            fillRect(im, ox + 13, 19 + by, 5, 3, RED_HEART);
            fillRect(im, ox + 12, 18 + by, 8, 2, LEATHER_DARK);
            setPixel(im, ox + 16, 18 + by, GOLD_MID);

            // Shaded ribcage & spine
            fillRect(im, ox + 15, 12 + by, 2, 6, BONE_DARK);
            for (int ry = 13 + by; ry <= 17 + by; ry += 2) {
                fillRect(im, ox + 12, ry, 8, 1, BONE_LIGHT);
                setPixel(im, ox + 18, ry, BONE_MID);
            }

            // Rusted iron shoulder pauldron & bone arm
            fillRect(im, ox + 10, 12 + by, 4, 4, STEEL_MID);
            fillRect(im, ox + 10, 12 + by, 3, 1, STEEL_HI);
            setPixel(im, ox + 11, 14 + by, TERRA_MID); // rust spot
            fillRect(im, ox + 19, 13 + by, 3, 4, BONE_MID);

            // Weathered skull & articulated jaw
            fillCircle(im, ox + 16, 7 + by, 4, BONE_MID);
            fillRect(im, ox + 13, 4 + by, 6, 4, BONE_LIGHT);
            fillRect(im, ox + 14, 4 + by, 4, 2, BONE_HI);
            fillRect(im, ox + 13, 10 + by, 6, 2, BONE_MID);

            // Notched iron broadsword
            for (int y = 5 + by; y <= 19 + by; y++) {
                setPixel(im, ox + 24, y, STEEL_HI);
                setPixel(im, ox + 25, y, STEEL_MID);
                setPixel(im, ox + 26, y, STEEL_DARK);
            }
            setPixel(im, ox + 26, 10 + by, TRANSPARENT); // blade notch
            setPixel(im, ox + 25, 4 + by, PURE_WHITE);
            fillRect(im, ox + 22, 19 + by, 6, 2, GOLD_MID);
            fillRect(im, ox + 24, 21 + by, 2, 3, WOOD_MID);

            applyLocalOutline(im, ox, 32, 32, OUTLINE);

            // Dark sockets with glowing ember eyes & teeth
            fillRect(im, ox + 13, 7 + by, 2, 2, OUTLINE);
            setPixel(im, ox + 14, 7 + by, FIRE_HI);
            fillRect(im, ox + 17, 7 + by, 2, 2, OUTLINE);
            setPixel(im, ox + 18, 7 + by, FIRE_HI);
            setPixel(im, ox + 14, 11 + by, OUTLINE);
            setPixel(im, ox + 16, 11 + by, OUTLINE);
            setPixel(im, ox + 18, 11 + by, OUTLINE);
        }
        return im;
    }

    // =========================================================================
    // 14. SKELETON CULTIST MAGE (128x32, 4 frames of 32x32)
    // Hovering near y=30. Pointed plum cultist hood with deep shadow,
    // gold-trimmed draped robes, gnarled amethyst-topped staff, glowing eyes.
    // =========================================================================
    static BufferedImage buildMage() {
        BufferedImage im = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);
        int[] hoverBob = {0, -1, -2, -1};

        for (int f = 0; f < 4; f++) {
            int ox = f * 32;
            int hb = hoverBob[f];

            // Draped plum robes with gold hem trim (y=14..28)
            for (int y = 14 + hb; y <= 28 + hb; y++) {
                int half = 4 + (y - (14 + hb)) / 3;
                for (int dx = -half; dx <= half; dx++) {
                    int c;
                    if (y >= 27 + hb) c = GOLD_MID;
                    else if (y == 26 + hb) c = GOLD_HI;
                    else if (dx < -1) c = PURPLE_LIGHT;
                    else if (dx > 2) c = PURPLE_DARK;
                    else c = ((y + dx) % 2 == 0) ? PURPLE_MID : PURPLE_DARK;
                    setPixel(im, ox + 17 + dx, y, c);
                }
            }
            // Gold center stole
            fillRect(im, ox + 16, 15 + hb, 2, 11, GOLD_MID);

            // Pointed cultist hood (y=3..14)
            for (int y = 3 + hb; y <= 14 + hb; y++) {
                int half = (y - (3 + hb)) / 2 + 1;
                if (half > 5) half = 5;
                int tipShift = (y < 6 + hb) ? -1 : 0;
                for (int dx = -half; dx <= half; dx++) {
                    int c = (dx < 0) ? PURPLE_LIGHT : (dx > 1) ? PURPLE_DARK : PURPLE_MID;
                    setPixel(im, ox + 17 + dx + tipShift, y, c);
                }
            }

            // Gnarled oak staff with glowing amethyst crystal
            drawLine(im, ox + 7, 9 + hb, ox + 6, 26 + hb, WOOD_MID);
            drawLine(im, ox + 8, 9 + hb, ox + 7, 26 + hb, WOOD_LIGHT);
            fillRect(im, ox + 6, 8 + hb, 3, 2, GOLD_HI);
            fillCircle(im, ox + 7, 5 + hb, 3, PURPLE_LIGHT);
            fillCircle(im, ox + 7, 5 + hb, 2, PURPLE_HI);
            setPixel(im, ox + 7, 4 + hb, PURE_WHITE);

            applyLocalOutline(im, ox, 32, 32, OUTLINE);

            // Deep hood shadow cavity & glowing arcane eyes
            fillRect(im, ox + 14, 8 + hb, 6, 4, OUTLINE);
            setPixel(im, ox + 15, 10 + hb, PURPLE_HI);
            setPixel(im, ox + 18, 10 + hb, PURPLE_HI);
            // Orbiting magic spark near staff
            setPixel(im, ox + 4 + (f % 3), 3 + hb + (f % 2), PURPLE_HI);
        }
        return im;
    }

    // =========================================================================
    // 15. BOSS: BELIAL - DEMON WARDEN (256x64, 4 frames of 64x64)
    // 0..1 idle breathe, 2 cleaver raised windup, 3 slam strike. Bottom near y=60.
    // Colossal horned iron Demon Warden with curved bone horns, blazing crimson visor,
    // spiked plate pauldrons, molten rune breastplate, heavy greaves, giant executioner cleaver.
    // =========================================================================
    static BufferedImage buildBoss() {
        BufferedImage im = new BufferedImage(256, 64, BufferedImage.TYPE_INT_ARGB);
        int[] breath = {0, -1, -2, 1};

        for (int f = 0; f < 4; f++) {
            int ox = f * 64;
            int b = breath[f];
            int cy = 12 + b;

            // Curved colossal bone horns
            for (int side = -1; side <= 1; side += 2) {
                int baseX = 32 + side * 8;
                for (int i = 0; i < 9; i++) {
                    int hx = baseX + side * (i < 5 ? i : 5 - (i - 5));
                    int hy = cy + 2 - i;
                    int c = (i > 6) ? BONE_HI : (i > 3) ? BONE_LIGHT : (i > 1) ? BONE_MID : BONE_DARK;
                    fillRect(im, ox + hx - 1, hy, 3, 2, c);
                }
            }

            // Heavy greaves & armored boots planted near y=60
            int footY = 59;
            fillRect(im, ox + 19, cy + 34, 9, footY - (cy + 34) + 1, STEEL_MID);
            fillRect(im, ox + 20, cy + 35, 3, 10, STEEL_HI);
            fillRect(im, ox + 18, footY - 2, 10, 3, STEEL_DARK);

            fillRect(im, ox + 36, cy + 34, 9, footY - (cy + 34) + 1, STEEL_DARK);
            fillRect(im, ox + 37, cy + 35, 3, 10, STEEL_LIGHT);
            fillRect(im, ox + 36, footY - 2, 10, 3, STEEL_DARK);

            // Tattered crimson war-tabard & spiked belt
            fillRect(im, ox + 24, cy + 31, 16, 13, RED_DARK);
            fillRect(im, ox + 26, cy + 31, 12, 9, RED_HEART);
            fillRect(im, ox + 20, cy + 29, 24, 4, LEATHER_DARK);
            fillRect(im, ox + 29, cy + 29, 6, 4, GOLD_MID);

            // Molten rune breastplate
            fillRect(im, ox + 21, cy + 14, 22, 16, STEEL_DARK);
            fillRect(im, ox + 23, cy + 15, 18, 12, STEEL_MID);
            fillRect(im, ox + 24, cy + 15, 6, 4, STEEL_LIGHT);
            // Blazing molten demonic chest sigil
            fillRect(im, ox + 30, cy + 18, 4, 6, FIRE_DARK);
            fillRect(im, ox + 31, cy + 19, 2, 4, FIRE_HI);
            setPixel(im, ox + 27, cy + 21, RED_HEART);
            setPixel(im, ox + 36, cy + 21, RED_HEART);

            // Spiked plate pauldrons
            fillRect(im, ox + 11, cy + 12, 11, 10, STEEL_MID);
            fillRect(im, ox + 12, cy + 13, 8, 4, STEEL_HI);
            fillRect(im, ox + 13, cy + 8, 2, 4, BONE_HI); // left spike
            fillRect(im, ox + 17, cy + 9, 2, 3, BONE_LIGHT);

            fillRect(im, ox + 42, cy + 12, 11, 10, STEEL_MID);
            fillRect(im, ox + 43, cy + 13, 8, 4, STEEL_HI);
            fillRect(im, ox + 49, cy + 8, 2, 4, BONE_HI); // right spike
            fillRect(im, ox + 45, cy + 9, 2, 3, BONE_LIGHT);

            // Armored helm
            fillRect(im, ox + 24, cy, 16, 14, STEEL_DARK);
            fillRect(im, ox + 25, cy + 1, 14, 5, STEEL_MID);
            fillRect(im, ox + 26, cy + 1, 8, 2, STEEL_LIGHT);

            // Giant Executioner Cleaver
            if (f < 2) {
                // Idle / breathing: massive cleaver resting vertically at right
                fillRect(im, ox + 51, cy + 12, 3, 12, WOOD_MID);
                fillRect(im, ox + 50, cy + 22, 8, 28, STEEL_MID);
                fillRect(im, ox + 50, cy + 23, 3, 26, STEEL_HI);
                setPixel(im, ox + 56, cy + 36, RED_HEART);
                setPixel(im, ox + 56, cy + 43, RED_HEART);
            } else if (f == 2) {
                // Windup: cleaver raised high overhead!
                fillRect(im, ox + 45, cy + 6, 4, 14, WOOD_MID);
                fillRect(im, ox + 26, cy - 8, 26, 10, STEEL_MID);
                fillRect(im, ox + 27, cy - 7, 24, 3, STEEL_HI);
                setPixel(im, ox + 34, cy - 3, FIRE_HI);
            } else {
                // Slam strike: cleaver crashing forward to the ground!
                fillRect(im, ox + 45, cy + 26, 6, 4, WOOD_MID);
                fillRect(im, ox + 46, cy + 30, 14, 18, STEEL_MID);
                fillRect(im, ox + 47, cy + 43, 12, 4, STEEL_HI);
                fillRect(im, ox + 51, cy + 32, 3, 6, FIRE_HI);
            }

            applyLocalOutline(im, ox, 64, 64, OUTLINE);

            // Blazing crimson visor & glowing eyes
            fillRect(im, ox + 26, cy + 6, 12, 3, OUTLINE);
            fillRect(im, ox + 27, cy + 7, 10, 2, RED_HEART);
            setPixel(im, ox + 29, cy + 7, FIRE_HI);
            setPixel(im, ox + 34, cy + 7, FIRE_HI);

            if (f == 3) {
                // Slam ground spark impact
                fillRect(im, ox + 44, 58, 16, 2, FIRE_LIGHT);
                setPixel(im, ox + 42, 55, FIRE_HI);
                setPixel(im, ox + 59, 54, FIRE_HI);
            }
        }
        return im;
    }

    // =========================================================================
    // 16. HUD & UI ICONS (256x32)
    // Exact X offsets:
    //  x=0   (24x24): Full Heart
    //  x=26  (24x24): Empty Heart
    //  x=52  (24x24): Dash Wing Active
    //  x=78  (24x24): Dash Wing Recharging
    //  x=104 (20x20, y=2): Gold Coin
    //  x=126 (24x24): Dish 0 Prime Rib Roast
    //  x=152 (24x24): Dish 1 Dragon Ramen
    //  x=178 (24x24): Dish 2 Hellfire Stew
    //  x=204 (24x24): Dish 3 Honey Pancake
    //  x=228 (28x28, y=2): Hotbar Frame
    // =========================================================================
    static BufferedImage buildHUD() {
        BufferedImage im = new BufferedImage(256, 32, BufferedImage.TYPE_INT_ARGB);

        // 1. Full Heart (24x24 at x=0)
        drawHudHeart(im, 0, RED_HEART, RED_DARK, RED_HI, PURE_WHITE);

        // 2. Empty Heart (24x24 at x=26)
        drawHudHeart(im, 26, STONE_DARK, MORTAR, STONE_MID, STONE_LIGHT);

        // 3. Dash Wing Active (24x24 at x=52)
        drawHudWing(im, 52, CYAN_DARK, CYAN_MID, CYAN_LIGHT, CYAN_HI);

        // 4. Dash Wing Recharging (24x24 at x=78)
        drawHudWing(im, 78, MORTAR, STONE_DARK, STONE_MID, STONE_LIGHT);

        // 5. Gold Coin (20x20 at x=104, centered cleanly inside y=2..19)
        fillCircle(im, 104 + 9, 10, 7, OUTLINE);
        fillCircle(im, 104 + 9, 10, 6, GOLD_DARK);
        fillCircle(im, 104 + 9, 10, 5, GOLD_MID);
        fillCircle(im, 104 + 9, 9, 4, GOLD_LIGHT);
        fillRect(im, 104 + 8, 7, 2, 5, GOLD_HI);
        setPixel(im, 104 + 6, 7, PURE_WHITE);

        // 6. Dish 0: Prime Rib Roast (24x24 at x=126)
        fillEllipse(im, 126 + 12, 16, 9, 5, WOOD_MID);
        fillEllipse(im, 126 + 12, 15, 8, 4, WOOD_LIGHT);
        fillEllipse(im, 126 + 12, 12, 6, 4, TERRA_DARK);
        fillEllipse(im, 126 + 12, 11, 5, 3, TERRA_MID);
        fillRect(im, 126 + 9, 9, 4, 2, TERRA_LIGHT);
        fillRect(im, 126 + 4, 11, 3, 2, BONE_HI);
        fillRect(im, 126 + 17, 11, 3, 2, BONE_HI);
        applyLocalOutline(im, 126, 24, 24, OUTLINE);

        // 7. Dish 1: Dragon Ramen (24x24 at x=152)
        fillEllipse(im, 152 + 12, 16, 8, 5, CYAN_MID);
        fillRect(im, 152 + 5, 11, 14, 4, CYAN_LIGHT);
        fillRect(im, 152 + 6, 10, 12, 3, FIRE_LIGHT); // noodles
        fillRect(im, 152 + 9, 10, 3, 2, PURE_WHITE); // egg
        fillRect(im, 152 + 14, 10, 3, 2, TERRA_MID); // chashu
        drawLine(im, 152 + 15, 5, 152 + 21, 9, WOOD_HI); // chopsticks
        applyLocalOutline(im, 152, 24, 24, OUTLINE);
        setPixel(im, 152 + 9, 6, CREAM_HI);
        setPixel(im, 152 + 12, 4, CREAM_HI);

        // 8. Dish 2: Hellfire Stew (24x24 at x=178)
        fillEllipse(im, 178 + 12, 16, 8, 5, STEEL_DARK);
        fillRect(im, 178 + 5, 11, 14, 5, STEEL_MID);
        fillRect(im, 178 + 6, 10, 12, 3, FIRE_DARK);
        fillRect(im, 178 + 7, 10, 10, 2, FIRE_MID);
        setPixel(im, 178 + 9, 10, FIRE_HI);
        setPixel(im, 178 + 14, 9, FIRE_HI);
        setPixel(im, 178 + 12, 11, MOSS_LIGHT); // herb
        applyLocalOutline(im, 178, 24, 24, OUTLINE);

        // 9. Dish 3: Honey Pancake (24x24 at x=204)
        fillEllipse(im, 204 + 12, 18, 9, 4, CREAM_MID);
        fillEllipse(im, 204 + 12, 15, 7, 3, GOLD_DARK);
        fillEllipse(im, 204 + 12, 12, 7, 3, GOLD_MID);
        fillEllipse(im, 204 + 12, 10, 6, 2, GOLD_LIGHT);
        fillRect(im, 204 + 10, 7, 4, 3, GOLD_HI); // melting butter
        setPixel(im, 204 + 11, 7, PURE_WHITE);
        setPixel(im, 204 + 15, 13, FIRE_LIGHT); // honey drip
        applyLocalOutline(im, 204, 24, 24, OUTLINE);

        // 10. Hotbar Frame (28x28 at x=228, kept inside y=2..27 so both y=0..27 & y=2..29 slice cleanly)
        drawRect(im, 229, 2, 26, 26, OUTLINE);
        drawRect(im, 230, 3, 24, 24, STEEL_DARK);
        drawRect(im, 231, 4, 22, 22, GOLD_MID);
        drawRect(im, 232, 5, 20, 20, OUTLINE);
        fillRect(im, 233, 6, 18, 18, withAlpha(0xFF1b1d2b, 215));
        // Corner brass rivets
        setPixel(im, 230, 3, GOLD_HI);
        setPixel(im, 253, 3, GOLD_HI);
        setPixel(im, 230, 26, GOLD_HI);
        setPixel(im, 253, 26, GOLD_HI);

        return im;
    }

    private static void drawHudHeart(BufferedImage im, int ox, int cMain, int cDark, int cLight, int cSpec) {
        int cx = ox + 12, cy = 12;
        for (int y = 3; y <= 21; y++) {
            for (int x = ox + 2; x <= ox + 21; x++) {
                double dx = (x - cx) / 8.5;
                double dy = (y - cy) / 8.5;
                // Classic heart implicit curve
                double nx = dx;
                double ny = -dy + 0.15;
                double f = Math.pow(nx * nx + ny * ny - 0.65, 3) - nx * nx * ny * ny * ny;
                if (f <= 0) {
                    int c = cMain;
                    if (dy > 0.35 || dx > 0.45) c = cDark;
                    else if (dx < -0.15 && dy < 0.05) c = cLight;
                    setPixel(im, x, y, c);
                }
            }
        }
        applyLocalOutline(im, ox, 24, 24, OUTLINE);
        fillRect(im, ox + 7, 7, 2, 2, cSpec);
        setPixel(im, ox + 9, 7, cLight);
    }

    private static void drawHudWing(BufferedImage im, int ox, int cDark, int cMid, int cLight, int cHi) {
        // Feathered arcade dash wing inside 24x24
        for (int i = 0; i < 4; i++) {
            int wy = 5 + i * 3;
            int wx = 4 + i * 2;
            int len = 14 - i * 2;
            fillRect(im, ox + wx, wy, len, 3, cMid);
            fillRect(im, ox + wx, wy, len - 2, 1, cLight);
            setPixel(im, ox + wx, wy, cHi);
            setPixel(im, ox + wx + 1, wy, cHi);
            fillRect(im, ox + wx + len - 3, wy + 2, 3, 1, cDark);
        }
        fillRect(im, ox + 14, 15, 5, 4, cMid);
        setPixel(im, ox + 17, 17, cHi);
        applyLocalOutline(im, ox, 24, 24, OUTLINE);
    }

    // =========================================================================
    // 17. CROSSHAIR (32x32)
    // Precision medieval-tactical pixel reticle
    // =========================================================================
    static BufferedImage buildCrosshair() {
        BufferedImage im = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        int cx = 15, cy = 15;

        // Outer subtle dark halo + crisp center pip
        fillCircle(im, cx, cy, 2, OUTLINE);
        setPixel(im, cx, cy, PURE_WHITE);
        setPixel(im, cx + 1, cy, GOLD_HI);
        setPixel(im, cx, cy + 1, GOLD_HI);

        // Cardinal tactical tick marks
        fillRect(im, cx, 4, 2, 4, GOLD_HI);
        fillRect(im, cx, 24, 2, 4, GOLD_HI);
        fillRect(im, 4, cy, 4, 2, GOLD_HI);
        fillRect(im, 24, cy, 4, 2, GOLD_HI);

        // 4 Crimson & gold corner brackets
        int[][] corners = {
                {7, 7, 1, 1}, {24, 7, -1, 1}, {7, 24, 1, -1}, {24, 24, -1, -1}
        };
        for (int[] b : corners) {
            int bx = b[0], by = b[1], dx = b[2], dy = b[3];
            for (int i = 0; i < 4; i++) {
                setPixel(im, bx + i * dx, by, RED_HEART);
                setPixel(im, bx, by + i * dy, RED_HEART);
            }
            setPixel(im, bx, by, GOLD_HI);
        }

        applyLocalOutline(im, 0, 32, 32, OUTLINE);
        return im;
    }

    // =========================================================================
    // 18. ABYSSAL BIOMECHANICAL ENEMIES & PRINCESS ISOLDE
    // =========================================================================
    static BufferedImage buildHusk() {
        BufferedImage im = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);
        int[] stride = {0, 2, 0, -2};
        for (int f = 0; f < 4; f++) {
            int ox = f * 32;
            int st = stride[f];
            int by = (f % 2 == 1) ? -1 : 0;
            // Mechanical legs
            fillRect(im, ox + 11 + st, 24, 3, 7, STEEL_DARK);
            fillRect(im, ox + 18 - st, 24, 3, 7, STEEL_MID);
            // Flesh-and-brass torso
            fillRect(im, ox + 10, 14 + by, 12, 10, TERRA_DARK);
            fillRect(im, ox + 12, 15 + by, 8, 4, GOLD_MID);
            setPixel(im, ox + 15, 17 + by, CYAN_HI); // glowing core
            // Horned visor skull
            fillRect(im, ox + 11, 5 + by, 10, 8, BONE_MID);
            fillRect(im, ox + 13, 6 + by, 6, 4, STEEL_DARK);
            setPixel(im, ox + 18, 8 + by, RED_HEART);
            // Extended cleaver arm
            fillRect(im, ox + 21, 13 + by, 6, 3, STEEL_LIGHT);
            fillRect(im, ox + 25, 10 + by, 3, 9, STEEL_HI);
            applyLocalOutline(im, ox, 32, 32, OUTLINE);
        }
        return im;
    }

    static BufferedImage buildStray() {
        BufferedImage im = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);
        int[] bob = {0, -1, -2, -1};
        for (int f = 0; f < 4; f++) {
            int ox = f * 32;
            int b = bob[f];
            // Thruster tendrils
            fillRect(im, ox + 12, 22 + b, 2, 6, CYAN_MID);
            fillRect(im, ox + 18, 22 + b, 2, 6, CYAN_MID);
            // Armored biomechanical shell
            fillEllipse(im, ox + 16, 15 + b, 7, 7, PURPLE_DARK);
            fillRect(im, ox + 11, 11 + b, 10, 8, STEEL_MID);
            fillRect(im, ox + 13, 13 + b, 6, 4, OUTLINE);
            fillRect(im, ox + 15, 14 + b, 3, 2, GOLD_HI); // plasma optic
            // Floating halo prongs
            fillRect(im, ox + 7, 9 + b, 3, 8, GOLD_MID);
            fillRect(im, ox + 22, 9 + b, 3, 8, GOLD_MID);
            applyLocalOutline(im, ox, 32, 32, OUTLINE);
        }
        return im;
    }

    static BufferedImage buildJuggernaut() {
        BufferedImage im = new BufferedImage(256, 64, BufferedImage.TYPE_INT_ARGB);
        int[] bob = {0, -1, -2, -1};
        for (int f = 0; f < 4; f++) {
            int ox = f * 64;
            int cy = 10 + bob[f];
            // Heavy brass-armored legs
            fillRect(im, ox + 19, cy + 36, 9, 16, STEEL_DARK);
            fillRect(im, ox + 36, cy + 36, 9, 16, STEEL_DARK);
            fillRect(im, ox + 20, cy + 38, 6, 4, GOLD_MID);
            fillRect(im, ox + 38, cy + 38, 6, 4, GOLD_MID);
            // Massive furnace chest
            fillRect(im, ox + 16, cy + 14, 32, 24, STEEL_MID);
            fillRect(im, ox + 18, cy + 16, 28, 20, GOLD_DARK);
            // Glowing magma/arcane core
            fillCircle(im, ox + 32, cy + 25, 6, FIRE_MID);
            fillCircle(im, ox + 32, cy + 25, 3, FIRE_HI);
            setPixel(im, ox + 32, cy + 25, PURE_WHITE);
            // Spiked boiler pauldrons
            fillRect(im, ox + 8, cy + 11, 10, 12, GOLD_MID);
            fillRect(im, ox + 46, cy + 11, 10, 12, GOLD_MID);
            fillRect(im, ox + 11, cy + 6, 4, 5, STEEL_HI);
            fillRect(im, ox + 49, cy + 6, 4, 5, STEEL_HI);
            // Domed war-helm with glowing visor
            fillRect(im, ox + 23, cy + 2, 18, 12, STEEL_DARK);
            fillRect(im, ox + 26, cy + 6, 12, 3, RED_HEART);
            setPixel(im, ox + 29, cy + 7, FIRE_HI);
            setPixel(im, ox + 34, cy + 7, FIRE_HI);
            // Hydraulic hammer fist
            int armY = (f >= 2) ? cy + 4 : cy + 20;
            fillRect(im, ox + 48, armY, 11, 20, STEEL_HI);
            fillRect(im, ox + 50, armY + 2, 7, 16, GOLD_MID);
            applyLocalOutline(im, ox, 64, 64, OUTLINE);
        }
        return im;
    }

    static BufferedImage buildPrincessIsolde() {
        BufferedImage im = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < 2; f++) {
            int ox = f * 32;
            int dy = (f == 1) ? -1 : 0;
            // Royal gown
            fillRect(im, ox + 11, 16 + dy, 10, 14, CAPE_LIGHT);
            fillRect(im, ox + 13, 17 + dy, 6, 13, PURE_WHITE);
            fillRect(im, ox + 11, 28 + dy, 10, 2, GOLD_HI);
            // Head & golden hair + tiara
            fillRect(im, ox + 12, 7 + dy, 8, 8, SKIN_MID);
            fillRect(im, ox + 11, 5 + dy, 10, 4, GOLD_MID);
            fillRect(im, ox + 11, 8 + dy, 2, 7, GOLD_LIGHT);
            fillRect(im, ox + 19, 8 + dy, 2, 7, GOLD_LIGHT);
            fillRect(im, ox + 13, 4 + dy, 6, 2, GOLD_HI); // crown tiara
            setPixel(im, ox + 16, 4 + dy, CYAN_HI);
            setPixel(im, ox + 14, 11 + dy, OUTLINE);
            setPixel(im, ox + 17, 11 + dy, OUTLINE);
            applyLocalOutline(im, ox, 32, 32, OUTLINE);
        }
        return im;
    }

    // =========================================================================
    // 19. ROGUE DUAL-WIELD SHEET, CONSUMABLES & STAGE 6-8 ENEMIES / BOSSES
    // =========================================================================
    static BufferedImage buildRoguePlayer() {
        BufferedImage im = new BufferedImage(320, 32, BufferedImage.TYPE_INT_ARGB);
        int[] bob = {0, -1, 0, 0, -1, 0};
        int[] leftStride  = {-3, -1, 2, 3, 1, -2};
        int[] rightStride = {3, 1, -2, -3, -1, 2};
        for (int f = 0; f < 6; f++) {
            drawRogueFrame(im, f * 32, bob[f], leftStride[f], rightStride[f], false, false);
        }
        drawRogueFrame(im, 6 * 32, 0, -2, 2, false, false);
        drawRogueFrame(im, 7 * 32, -2, -2, 3, true, false);
        drawRogueFrame(im, 8 * 32, 0, -3, 2, false, true);
        drawRogueDash(im, 9 * 32);
        return im;
    }

    private static void drawRogueFrame(BufferedImage im, int ox, int bob, int lLegX, int rLegX, boolean jump, boolean fall) {
        int hy = 4 + bob;
        // Shadow emerald scarf/cape billowing behind
        for (int y = hy + 8; y <= 25 + bob / 2; y++) {
            int spread = (y - (hy + 8)) / 3;
            fillRect(im, ox + 8 - spread, y, 6, 1, (y % 2 == 0) ? SLIME_DARK : BAT_DARK);
        }
        // Dark leather legs & swift boots
        int hipY = 22 + bob;
        int bootBot = jump ? 27 : 30;
        drawHeroLeg(im, ox + 16 + rLegX, hipY, bootBot, BAT_DARK, STEEL_DARK);
        drawHeroLeg(im, ox + 13 + lLegX, hipY, bootBot, LEATHER_DARK, SLIME_MID);

        // Sleek dark-leather tunic with emerald sash
        fillRect(im, ox + 11, hy + 10, 10, 9, BAT_DARK);
        fillRect(im, ox + 12, hy + 10, 7, 5, OUTLINE_SOFT);
        fillRect(im, ox + 11, hy + 16, 10, 2, SLIME_MID);
        setPixel(im, ox + 16, hy + 16, GOLD_HI);

        // Hooded assassin cowl & mask
        fillRect(im, ox + 10, hy + 1, 11, 9, SLIME_DARK);
        fillRect(im, ox + 11, hy, 9, 3, SLIME_MID);
        fillRect(im, ox + 10, hy + 7, 3, 3, BAT_DARK);
        fillRect(im, ox + 12, hy + 4, 8, 5, OUTLINE_SOFT);

        // Back off-hand arm + reverse-grip dagger held clearly behind
        int backHandX = ox + 8;
        int backHandY = fall ? hy + 10 : hy + 14;
        fillRect(im, backHandX, backHandY, 3, 3, SLIME_MID);
        drawLine(im, backHandX, backHandY + 1, backHandX - 5, backHandY + 5, PURPLE_HI);
        drawLine(im, backHandX - 1, backHandY + 1, backHandX - 6, backHandY + 4, CYAN_HI);
        setPixel(im, backHandX, backHandY, GOLD_HI);

        // Front hand arm + forward dagger held clearly in front
        int frontHandX = ox + 19;
        int frontHandY = fall ? hy + 9 : hy + 13;
        fillRect(im, frontHandX, frontHandY, 3, 3, SLIME_LIGHT);
        drawLine(im, frontHandX + 2, frontHandY + 1, frontHandX + 7, frontHandY - 3, PURPLE_HI);
        drawLine(im, frontHandX + 3, frontHandY + 1, frontHandX + 8, frontHandY - 2, PURE_WHITE);
        setPixel(im, frontHandX + 1, frontHandY, GOLD_HI);

        applyLocalOutline(im, ox, 32, 32, OUTLINE);
        // Emerald/cyan eyes inside hood
        fillRect(im, ox + 14, hy + 5, 6, 2, OUTLINE);
        setPixel(im, ox + 17, hy + 5, SLIME_HI);
        setPixel(im, ox + 19, hy + 5, CYAN_HI);
    }

    private static void drawRogueDash(BufferedImage im, int ox) {
        for (int y = 10; y <= 24; y += 3) {
            drawLine(im, ox + 2, y, ox + 10, y, SLIME_LIGHT);
        }
        fillRect(im, ox + 12, 13, 9, 6, BAT_DARK);
        fillRect(im, ox + 17, 8, 9, 8, SLIME_DARK);
        fillRect(im, ox + 19, 8, 5, 3, SLIME_MID);
        // Twin swept daggers trailing during dash
        drawLine(im, ox + 9, 17, ox + 3, 21, PURPLE_HI);
        drawLine(im, ox + 23, 14, ox + 29, 11, CYAN_HI);
        applyLocalOutline(im, ox, 32, 32, OUTLINE);
        fillRect(im, ox + 21, 11, 4, 2, OUTLINE);
        setPixel(im, ox + 23, 11, SLIME_HI);
    }

    static BufferedImage buildSingleDagger() {
        BufferedImage im = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        int ox = 0;
        // Crisp single obsidian-and-gold dagger pointing right (pivot near x=8, y=16)
        fillRect(im, ox + 6, 15, 3, 3, GOLD_MID);
        fillRect(im, ox + 9, 14, 3, 5, LEATHER_DARK);
        fillRect(im, ox + 12, 12, 2, 9, GOLD_HI); // crossguard
        for (int i = 0; i < 12; i++) {
            int bx = 14 + i;
            setPixel(im, bx, 15, (i < 9) ? STEEL_HI : PURE_WHITE);
            setPixel(im, bx, 16, (i % 3 == 0) ? PURPLE_HI : CYAN_LIGHT);
            if (i < 10) setPixel(im, bx, 17, PURPLE_DARK);
        }
        setPixel(im, 26, 16, PURE_WHITE);
        applyLocalOutline(im, 0, 32, 32, OUTLINE);
        return im;
    }

    static BufferedImage buildConsumables() {
        BufferedImage im = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);
        // 0: Crimson Health Potion
        int ox0 = 0;
        fillRect(im, ox0 + 13, 6, 6, 3, WOOD_LIGHT); // cork
        fillRect(im, ox0 + 12, 9, 8, 3, CREAM_HI); // neck
        fillCircle(im, ox0 + 16, 19, 7, RED_DARK);
        fillCircle(im, ox0 + 16, 19, 6, RED_HEART);
        fillRect(im, ox0 + 12, 15, 3, 3, RED_HI);
        setPixel(im, ox0 + 12, 15, PURE_WHITE);
        applyLocalOutline(im, ox0, 32, 32, OUTLINE);

        // 1: Azure Mana Elixir
        int ox1 = 32;
        fillRect(im, ox1 + 13, 6, 6, 3, GOLD_MID);
        fillRect(im, ox1 + 12, 9, 8, 3, CYAN_HI);
        fillPolygonPoints(im, ox1 + 16, 12, ox1 + 8, 26, ox1 + 24, 26, CYAN_DARK);
        fillPolygonPoints(im, ox1 + 16, 14, ox1 + 10, 25, ox1 + 22, 25, CYAN_LIGHT);
        fillRect(im, ox1 + 14, 17, 2, 4, PURE_WHITE);
        applyLocalOutline(im, ox1, 32, 32, OUTLINE);

        // 2: Zephyr Speed Tonic
        int ox2 = 64;
        fillRect(im, ox2 + 13, 6, 6, 3, CREAM_MID);
        fillRect(im, ox2 + 12, 9, 8, 3, SLIME_HI);
        fillRect(im, ox2 + 10, 12, 12, 14, SLIME_DARK);
        fillRect(im, ox2 + 11, 13, 10, 12, SLIME_MID);
        fillRect(im, ox2 + 12, 14, 4, 5, SLIME_HI);
        // Wing motif
        drawLine(im, ox2 + 7, 16, ox2 + 10, 18, PURE_WHITE);
        drawLine(im, ox2 + 25, 16, ox2 + 22, 18, PURE_WHITE);
        applyLocalOutline(im, ox2, 32, 32, OUTLINE);

        // 3: Sunfire Rage Tonic
        int ox3 = 96;
        fillRect(im, ox3 + 13, 6, 6, 3, GOLD_HI);
        fillRect(im, ox3 + 12, 9, 8, 3, FIRE_LIGHT);
        fillCircle(im, ox3 + 16, 19, 7, FIRE_DARK);
        fillCircle(im, ox3 + 16, 19, 5, FIRE_MID);
        fillRect(im, ox3 + 13, 15, 3, 3, FIRE_HI);
        fillRect(im, ox3 + 7, 13, 3, 4, GOLD_HI);
        fillRect(im, ox3 + 22, 13, 3, 4, GOLD_HI);
        applyLocalOutline(im, ox3, 32, 32, OUTLINE);
        return im;
    }

    static BufferedImage buildGildedSentinel() {
        BufferedImage im = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);
        int[] step = {0, 2, 0, -2};
        for (int f = 0; f < 4; f++) {
            int ox = f * 32;
            int st = step[f];
            // White marble & gold armor greaves
            fillRect(im, ox + 10 + st, 24, 4, 7, CREAM_DARK);
            fillRect(im, ox + 17 - st, 24, 4, 7, CREAM_MID);
            // Ornate cream-marble & gold cuirass
            fillRect(im, ox + 9, 13, 13, 11, CREAM_MID);
            fillRect(im, ox + 11, 14, 9, 5, GOLD_LIGHT);
            // Crested alabaster helm with lavender plume
            fillRect(im, ox + 10, 5, 11, 8, CREAM_HI);
            fillRect(im, ox + 13, 2, 5, 3, PURPLE_HI);
            fillRect(im, ox + 13, 8, 6, 2, OUTLINE);
            setPixel(im, ox + 17, 8, GOLD_HI);
            // Ornate sun-halberd
            int tipY = (f >= 2) ? 6 : 3;
            drawLine(im, ox + 24, 29, ox + 24, tipY, GOLD_MID);
            fillRect(im, ox + 22, tipY, 6, 6, GOLD_HI);
            applyLocalOutline(im, ox, 32, 32, OUTLINE);
        }
        return im;
    }

    static BufferedImage buildSeraphConstruct() {
        BufferedImage im = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);
        int[] wingY = {6, 4, 8, 5};
        for (int f = 0; f < 4; f++) {
            int ox = f * 32;
            int wy = wingY[f];
            // Twin golden feather wings + floral lavender accents
            drawLine(im, ox + 12, 15, ox + 4, wy, GOLD_HI);
            drawLine(im, ox + 12, 17, ox + 5, wy + 5, CREAM_HI);
            drawLine(im, ox + 20, 15, ox + 28, wy, GOLD_HI);
            drawLine(im, ox + 20, 17, ox + 27, wy + 5, CREAM_HI);
            // Halo ring
            fillRect(im, ox + 12, 4, 8, 2, GOLD_HI);
            // Marble construct body + floral purple core
            fillEllipse(im, ox + 16, 15, 5, 7, CREAM_HI);
            fillRect(im, ox + 13, 12, 6, 5, GOLD_MID);
            fillCircle(im, ox + 16, 18, 2, PURPLE_HI);
            setPixel(im, ox + 16, 10, CYAN_HI);
            applyLocalOutline(im, ox, 32, 32, OUTLINE);
        }
        return im;
    }

    static BufferedImage buildCisternBoss() {
        BufferedImage im = new BufferedImage(256, 64, BufferedImage.TYPE_INT_ARGB);
        int[] bob = {0, -2, -1, 1};
        for (int f = 0; f < 4; f++) {
            int ox = f * 64;
            int cy = 8 + bob[f];
            // Heavy hydro-boiler brass legs & bronze torso
            fillRect(im, ox + 18, cy + 38, 10, 16, CYAN_DARK);
            fillRect(im, ox + 36, cy + 38, 10, 16, CYAN_DARK);
            fillRect(im, ox + 14, cy + 16, 36, 24, CYAN_MID); // verdigris hull
            fillRect(im, ox + 18, cy + 18, 28, 20, GOLD_MID); // riveted brass plating
            // Glowing scalding pressure gauge core
            fillCircle(im, ox + 32, cy + 28, 7, FIRE_DARK);
            fillCircle(im, ox + 32, cy + 28, 4, FIRE_HI);
            // Twin steam smokestacks on shoulders
            fillRect(im, ox + 10, cy + 6, 6, 16, STEEL_MID);
            fillRect(im, ox + 48, cy + 6, 6, 16, STEEL_MID);
            fillCircle(im, ox + 13, cy + 4, 3, CREAM_HI);
            fillCircle(im, ox + 51, cy + 4, 3, CREAM_HI);
            // Leviathan diver helm with glowing cyan/amber visor
            fillRect(im, ox + 22, cy + 4, 20, 14, GOLD_DARK);
            fillCircle(im, ox + 32, cy + 11, 5, CYAN_HI);
            // Hydro glaive claw
            int armY = (f >= 2) ? cy + 8 : cy + 22;
            fillRect(im, ox + 50, armY, 10, 18, STEEL_HI);
            fillRect(im, ox + 52, armY - 4, 6, 6, CYAN_LIGHT);
            applyLocalOutline(im, ox, 64, 64, OUTLINE);
        }
        return im;
    }

    static BufferedImage buildCourtyardBoss() {
        BufferedImage im = new BufferedImage(256, 64, BufferedImage.TYPE_INT_ARGB);
        int[] bob = {0, -2, -1, 2};
        for (int f = 0; f < 4; f++) {
            int ox = f * 64;
            int cy = 8 + bob[f];
            // Majestic 4 gold-and-ivory seraph wings
            drawLine(im, ox + 22, cy + 18, ox + 4, cy + 6 + (f % 2) * 3, GOLD_HI);
            drawLine(im, ox + 22, cy + 24, ox + 6, cy + 26, CREAM_HI);
            drawLine(im, ox + 42, cy + 18, ox + 60, cy + 6 + (f % 2) * 3, GOLD_HI);
            drawLine(im, ox + 42, cy + 24, ox + 58, cy + 26, CREAM_HI);
            // Greaves & white-marble knight robe
            fillRect(im, ox + 21, cy + 36, 8, 16, GOLD_DARK);
            fillRect(im, ox + 35, cy + 36, 8, 16, GOLD_DARK);
            fillRect(im, ox + 18, cy + 16, 28, 22, CREAM_HI);
            fillRect(im, ox + 26, cy + 18, 12, 18, PURPLE_MID); // royal sash
            fillRect(im, ox + 20, cy + 14, 24, 6, GOLD_LIGHT); // gorget
            // Sun halo & visored marble helm
            fillRect(im, ox + 22, cy + 1, 20, 3, GOLD_HI);
            fillRect(im, ox + 24, cy + 5, 16, 12, CREAM_HI);
            fillRect(im, ox + 27, cy + 10, 10, 3, PURPLE_HI);
            // Solar Greatsword (overhead on frame 2, extended strike on frame 3)
            if (f == 2) {
                fillRect(im, ox + 44, cy - 2, 6, 26, GOLD_HI);
            } else {
                fillRect(im, ox + 46, cy + 14, 14, 5, GOLD_HI);
            }
            applyLocalOutline(im, ox, 64, 64, OUTLINE);
        }
        return im;
    }

    static BufferedImage buildSovereignBoss() {
        BufferedImage im = new BufferedImage(256, 64, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < 4; f++) {
            int ox = f * 64;
            if (f == 0) {
                // Frame 0: Ornate Abyssal Throne + Vaelgor seated imperiously upon it!
                fillRect(im, ox + 14, 8, 36, 48, PURPLE_DARK);
                fillRect(im, ox + 16, 10, 32, 44, OUTLINE_SOFT);
                fillRect(im, ox + 14, 8, 36, 4, GOLD_MID);
                fillRect(im, ox + 12, 34, 40, 8, GOLD_DARK); // armrests
                fillRect(im, ox + 16, 52, 32, 8, GOLD_MID);
                // Seated Sovereign silhouette & crimson mantle
                fillRect(im, ox + 20, 24, 24, 22, RED_DARK);
                fillRect(im, ox + 23, 25, 18, 16, PURPLE_MID);
                fillRect(im, ox + 25, 14, 14, 12, STEEL_DARK);
                // Crimson crown & glowing eyes
                fillRect(im, ox + 24, 10, 16, 4, GOLD_HI);
                setPixel(im, ox + 29, 19, RED_HEART);
                setPixel(im, ox + 35, 19, RED_HEART);
                applyLocalOutline(im, ox, 64, 64, OUTLINE);
            } else {
                int cy = (f == 3) ? 4 : 6;
                // Dark seraph wings on frame 3 (Phase 2 unleashed) or royal cape
                if (f == 3) {
                    drawLine(im, ox + 22, cy + 20, ox + 3, cy + 4, RED_HEART);
                    drawLine(im, ox + 22, cy + 24, ox + 5, cy + 22, PURPLE_HI);
                    drawLine(im, ox + 42, cy + 20, ox + 61, cy + 4, RED_HEART);
                    drawLine(im, ox + 42, cy + 24, ox + 59, cy + 22, PURPLE_HI);
                } else {
                    fillRect(im, ox + 14, cy + 18, 36, 28, RED_DARK);
                }
                // Sovereign Obsidian-Gold armor
                fillRect(im, ox + 21, cy + 36, 8, 18, STEEL_DARK);
                fillRect(im, ox + 35, cy + 36, 8, 18, STEEL_DARK);
                fillRect(im, ox + 19, cy + 16, 26, 22, OUTLINE_SOFT);
                fillRect(im, ox + 22, cy + 18, 20, 12, PURPLE_MID);
                fillRect(im, ox + 16, cy + 14, 32, 6, GOLD_MID);
                // Crowned Sovereign Helm
                fillRect(im, ox + 24, cy + 3, 16, 12, STEEL_MID);
                fillRect(im, ox + 22, cy, 20, 4, GOLD_HI);
                fillRect(im, ox + 27, cy + 8, 10, 3, RED_HEART);
                setPixel(im, ox + 30, cy + 9, PURE_WHITE);
                setPixel(im, ox + 34, cy + 9, PURE_WHITE);
                // Abyssal Runeblade
                if (f == 2) {
                    fillRect(im, ox + 45, cy - 2, 7, 28, PURPLE_HI);
                } else {
                    fillRect(im, ox + 47, cy + 16, 14, 6, RED_HEART);
                    fillRect(im, ox + 49, cy + 17, 10, 3, PURPLE_HI);
                }
                applyLocalOutline(im, ox, 64, 64, OUTLINE);
            }
        }
        return im;
    }

    static BufferedImage buildBlinkStalker() {
        BufferedImage im = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);
        int[] bob = {0, -1, 0, 1};
        for (int f = 0; f < 4; f++) {
            int ox = f * 32;
            int dy = bob[f];
            // Tapered shadow cloak & nimble legs
            fillRect(im, ox + 11, 24, 3, 7, PURPLE_DARK);
            fillRect(im, ox + 18, 24, 3, 7, PURPLE_DARK);
            fillPolygonPoints(im, ox + 16, 12 + dy, ox + 8, 25 + dy, ox + 23, 25 + dy, PURPLE_DARK);
            fillRect(im, ox + 12, 13 + dy, 8, 10, PURPLE_MID);
            // Hooded cowl & twin cyan eyes
            fillRect(im, ox + 11, 5 + dy, 10, 8, PURPLE_DARK);
            fillRect(im, ox + 12, 6 + dy, 8, 6, PURPLE_MID);
            fillRect(im, ox + 13, 8 + dy, 6, 3, OUTLINE);
            setPixel(im, ox + 15, 9 + dy, CYAN_HI);
            setPixel(im, ox + 18, 9 + dy, CYAN_HI);
            // Dual phase-blades
            drawLine(im, ox + 21, 16 + dy, ox + 28, 10 + dy, CYAN_LIGHT);
            drawLine(im, ox + 21, 17 + dy, ox + 27, 12 + dy, PURE_WHITE);
            drawLine(im, ox + 6, 18 + dy, ox + 11, 15 + dy, PURPLE_HI);
            applyLocalOutline(im, ox, 32, 32, OUTLINE);
        }
        return im;
    }

    private static void fillPolygonPoints(BufferedImage im, int x0, int y0, int x1, int y1, int x2, int y2, int col) {
        int minY = Math.min(y0, Math.min(y1, y2));
        int maxY = Math.max(y0, Math.max(y1, y2));
        for (int y = minY; y <= maxY; y++) {
            int lx = Math.min(x0, Math.min(x1, x2));
            int rx = Math.max(x0, Math.max(x1, x2));
            for (int x = lx; x <= rx; x++) {
                double area = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0);
                if (Math.abs(area) < 0.001) continue;
                double a = ((x1 - x) * (y2 - y) - (x2 - x) * (y1 - y)) / area;
                double b = ((x2 - x) * (y0 - y) - (x0 - x) * (y2 - y)) / area;
                double c = 1.0 - a - b;
                if (a >= -0.02 && b >= -0.02 && c >= -0.02) setPixel(im, x, y, col);
            }
        }
    }

    static BufferedImage buildBlightDrone() {
        BufferedImage im = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);
        int[] wingY = {7, 4, 8, 11};
        for (int f = 0; f < 4; f++) {
            int ox = f * 32;
            int wy = wingY[f];
            // Membranous blight-wings
            drawLine(im, ox + 12, 13, ox + 4, wy, BAT_WING);
            drawLine(im, ox + 12, 14, ox + 5, wy + 2, BAT_WING_DK);
            drawLine(im, ox + 20, 13, ox + 28, wy, BAT_WING);
            drawLine(im, ox + 20, 14, ox + 27, wy + 2, BAT_WING_DK);
            // Brass & chitin fuselage
            fillEllipse(im, ox + 16, 15, 6, 5, STEEL_MID);
            fillEllipse(im, ox + 16, 14, 4, 3, GOLD_MID);
            // Glowing green blight eye & downward emitter
            fillRect(im, ox + 14, 14, 4, 3, SLIME_HI);
            fillRect(im, ox + 15, 20, 2, 4, SLIME_LIGHT);
            setPixel(im, ox + 15, 25 + (f % 2), SLIME_HI);
            applyLocalOutline(im, ox, 32, 32, OUTLINE);
        }
        return im;
    }

    static BufferedImage buildAegisSentinel() {
        BufferedImage im = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);
        int[] step = {0, 1, 0, -1};
        for (int f = 0; f < 4; f++) {
            int ox = f * 32;
            int st = step[f];
            // Heavy armored boots & torso
            fillRect(im, ox + 9 + st, 25, 4, 6, STEEL_DARK);
            fillRect(im, ox + 16 - st, 25, 4, 6, STEEL_MID);
            fillRect(im, ox + 8, 13, 12, 12, STEEL_MID);
            fillRect(im, ox + 10, 15, 8, 4, GOLD_MID);
            // Crested sentinel helm
            fillRect(im, ox + 9, 5, 10, 8, STEEL_LIGHT);
            fillRect(im, ox + 12, 3, 4, 2, RED_HEART);
            fillRect(im, ox + 12, 9, 5, 2, OUTLINE);
            setPixel(im, ox + 15, 9, CYAN_HI);
            // Tall tower Aegis Shield facing right
            fillRect(im, ox + 20, 9, 6, 19, GOLD_DARK);
            fillRect(im, ox + 21, 10, 4, 17, CYAN_MID);
            fillRect(im, ox + 22, 12, 2, 13, CYAN_HI);
            fillRect(im, ox + 20, 17, 6, 3, GOLD_HI);
            applyLocalOutline(im, ox, 32, 32, OUTLINE);
        }
        return im;
    }

    static BufferedImage buildTrainingTurret() {
        BufferedImage im = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < 2; f++) {
            int ox = f * 32;
            // Stone pedestal base
            fillRect(im, ox + 8, 26, 16, 5, STONE_DARK);
            fillRect(im, ox + 10, 19, 12, 7, STONE_MID);
            fillRect(im, ox + 11, 19, 10, 2, STONE_HI);
            // Brass swivel mount & barrel pointing left
            fillRect(im, ox + 12, 13, 8, 6, GOLD_MID);
            fillRect(im, ox + 5, 14, 8, 4, STEEL_LIGHT);
            fillRect(im, ox + 5, 14, 8, 1, STEEL_HI);
            // Floating turquoise/purple arcane core above emitter
            int glow = (f == 0) ? PURPLE_LIGHT : CYAN_HI;
            fillCircle(im, ox + 16, 9, 3, PURPLE_DARK);
            fillRect(im, ox + 15, 8, 2, 2, glow);
            setPixel(im, ox + 4, 15, f == 0 ? PURPLE_HI : GOLD_HI);
            applyLocalOutline(im, ox, 32, 32, OUTLINE);
        }
        return im;
    }

    // =========================================================================
    // Pixel Drawing Utilities (all bounds-safe via setPixel)
    // =========================================================================
    static void fillRect(BufferedImage im, int x, int y, int w, int h, int color) {
        for (int dy = 0; dy < h; dy++) {
            for (int dx = 0; dx < w; dx++) {
                setPixel(im, x + dx, y + dy, color);
            }
        }
    }

    static void drawRect(BufferedImage im, int x, int y, int w, int h, int color) {
        for (int dx = 0; dx < w; dx++) {
            setPixel(im, x + dx, y, color);
            setPixel(im, x + dx, y + h - 1, color);
        }
        for (int dy = 0; dy < h; dy++) {
            setPixel(im, x, y + dy, color);
            setPixel(im, x + w - 1, y + dy, color);
        }
    }

    static void fillCircle(BufferedImage im, int cx, int cy, int radius, int color) {
        for (int dy = -radius; dy <= radius; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                if (dx * dx + dy * dy <= radius * radius) {
                    setPixel(im, cx + dx, cy + dy, color);
                }
            }
        }
    }

    static void fillEllipse(BufferedImage im, int cx, int cy, int rx, int ry, int color) {
        if (rx <= 0 || ry <= 0) return;
        for (int dy = -ry; dy <= ry; dy++) {
            for (int dx = -rx; dx <= rx; dx++) {
                double v = (double) (dx * dx) / (rx * rx) + (double) (dy * dy) / (ry * ry);
                if (v <= 1.0) {
                    setPixel(im, cx + dx, cy + dy, color);
                }
            }
        }
    }

    static void drawLine(BufferedImage im, int x0, int y0, int x1, int y1, int color) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        if (steps == 0) {
            setPixel(im, x0, y0, color);
            return;
        }
        for (int i = 0; i <= steps; i++) {
            int px = (int) Math.round(x0 + (x1 - x0) * (i / (double) steps));
            int py = (int) Math.round(y0 + (y1 - y0) * (i / (double) steps));
            setPixel(im, px, py, color);
        }
    }

    static void drawSparkle(BufferedImage im, int cx, int cy, int cCore, int cArm) {
        setPixel(im, cx, cy, cCore);
        setPixel(im, cx - 1, cy, cArm);
        setPixel(im, cx + 1, cy, cArm);
        setPixel(im, cx, cy - 1, cArm);
        setPixel(im, cx, cy + 1, cArm);
    }

    static int withAlpha(int rgb, int alpha) {
        return ((alpha & 0xFF) << 24) | (rgb & 0x00FFFFFF);
    }

    static void applyLocalOutline(BufferedImage im, int ox, int fw, int fh, int outlineCol) {
        boolean[][] opaque = new boolean[fw][fh];
        for (int y = 0; y < fh; y++) {
            for (int x = 0; x < fw; x++) {
                int px = ox + x;
                if (px >= 0 && px < im.getWidth() && y >= 0 && y < im.getHeight()) {
                    opaque[x][y] = (im.getRGB(px, y) >>> 24) > 0;
                }
            }
        }
        int[] dxs = {-1, 1, 0, 0};
        int[] dys = {0, 0, -1, 1};
        for (int y = 0; y < fh; y++) {
            for (int x = 0; x < fw; x++) {
                if (opaque[x][y]) continue;
                for (int i = 0; i < 4; i++) {
                    int nx = x + dxs[i], ny = y + dys[i];
                    if (nx >= 0 && nx < fw && ny >= 0 && ny < fh && opaque[nx][ny]) {
                        setPixel(im, ox + x, y, outlineCol);
                        break;
                    }
                }
            }
        }
    }

    static void setPixel(BufferedImage im, int x, int y, int color) {
        if (x >= 0 && x < im.getWidth() && y >= 0 && y < im.getHeight()) {
            im.setRGB(x, y, color);
        }
    }

    public static void main(String[] args) throws IOException {
        Path root = Path.of(args.length > 0 ? args[0] : "assets");
        generateAll(root);
        System.out.println("All Dungreed assets generated successfully in " + root.toAbsolutePath());
    }
}
