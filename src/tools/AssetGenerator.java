package tools;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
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
    public static final int OUTLINE     = 0xFF0f1318; // Crisp dark-ink outline matching lush reference art
    public static final int OUTLINE_SOFT= 0xFF1f232e; // Selective soft inner shade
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
            "buildings/medieval", "buildings/interiors",
            "backgrounds/harbor", "backgrounds/outskirts", "backgrounds/forest", "backgrounds/ruins", "backgrounds/caverns",
            "backgrounds/foundry", "backgrounds/courtyard", "backgrounds/citadel",
            "backgrounds/dungeon", "backgrounds/town", "backgrounds/generated",
            "effects/particles", "effects/magic", "effects/combat",
            "config"
    };

    public static void generateAll(Path root) throws IOException {
        generateAll(root, false);
    }

    public static void generateAll(Path root, boolean forceOverwriteUnified) throws IOException {
        for (String d : DIRS) Files.createDirectories(root.resolve(d));

        write(buildTileset(), root.resolve("tilesets/dungeon/legacy_tileset.png"));
        write(buildTorch(), root.resolve("sprites/items/torch.png"));
        write(buildChest(), root.resolve("sprites/items/chest.png"));
        write(buildPortal(), root.resolve("sprites/items/portal.png"));

        BufferedImage knightSheet = buildGothicHeroSheet(HeroArchetype.KNIGHT);
        BufferedImage mercSheet   = buildGothicHeroSheet(HeroArchetype.MERCENARY);
        BufferedImage scholSheet  = buildGothicHeroSheet(HeroArchetype.SCHOLAR);
        BufferedImage rogueSheet  = buildGothicHeroSheet(HeroArchetype.ROGUE);
        BufferedImage rangerSheet = buildGothicHeroSheet(HeroArchetype.RANGER);

        write(knightSheet, root.resolve("sprites/player/hero_knight.png"));
        write(mercSheet,   root.resolve("sprites/player/hero_mercenary.png"));
        write(scholSheet,  root.resolve("sprites/player/hero_scholar.png"));
        write(rogueSheet,  root.resolve("sprites/player/hero_rogue.png"));
        write(rangerSheet, root.resolve("sprites/player/hero_ranger.png"));
        write(knightSheet, root.resolve("sprites/player/player.png"));
        write(rogueSheet,  root.resolve("sprites/player/rogue.png"));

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
        write(buildMossbackGolem(), root.resolve("sprites/enemies/mossback_golem.png"));
        write(buildPhantomWisp(), root.resolve("sprites/enemies/phantom_wisp.png"));
        write(buildDuskRaven(), root.resolve("sprites/enemies/dusk_raven.png"));
        write(buildVoidReaper(), root.resolve("sprites/enemies/void_reaper.png"));
        write(buildAbyssalAlchemist(), root.resolve("sprites/enemies/abyssal_alchemist.png"));
        write(buildClockworkHound(), root.resolve("sprites/enemies/clockwork_hound.png"));
        write(buildGargoyleBomber(), root.resolve("sprites/enemies/gargoyle_bomber.png"));
        write(buildCursedWeaver(), root.resolve("sprites/enemies/cursed_weaver.png"));
        write(buildBoss(), root.resolve("sprites/bosses/belial.png"));
        write(buildJuggernaut(), root.resolve("sprites/bosses/juggernaut.png"));
        write(buildCisternBoss(), root.resolve("sprites/bosses/cistern_boss.png"));
        write(buildCourtyardBoss(), root.resolve("sprites/bosses/courtyard_boss.png"));
        write(buildSovereignBoss(), root.resolve("sprites/bosses/sovereign.png"));
        write(buildWinstonBoss(), root.resolve("sprites/bosses/winston.png"));
        write(buildWinstonPortrait(), root.resolve("sprites/npcs/winston_portrait.png"));
        write(buildArchiveRecordingPortrait(), root.resolve("sprites/npcs/archive_recording.png"));
        write(buildMoonArchiveItem(), root.resolve("sprites/items/moon_archive.png"));
        BufferedImage isoldeImg = buildPrincessIsolde();
        write(isoldeImg, root.resolve("sprites/npcs/isolde.png"));
        write(isoldeImg, root.resolve("sprites/npcs/lyra.png"));

        write(buildHUD(), root.resolve("sprites/items/hud.png"));
        write(buildCrosshair(), root.resolve("sprites/items/crosshair.png"));

        WorldAssetGenerator.generateWorldAssets(root);

        config.DialogueRegistry.ensureDefaultFilesOnDisk();
        rendering.AssetFactory.ensureUnifiedResourcesExported(root, forceOverwriteUnified);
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
    // =========================================================================
    // 6. UNIFIED DARK-GOTHIC 5-CLASS HERO SHEETS (640x32, 20 frames of 32x32)
    // 0..9: Run cycle, 10..15: Breathing Idle, 16..18: Jump/Apex/Fall, 19: Dash/Attack Lunge
    // Feet anchored cleanly at y=30, center x=16; crisp 1px dark-ink OUTLINE & 3-tone shading.
    // =========================================================================
    public enum HeroArchetype {
        KNIGHT, MERCENARY, SCHOLAR, ROGUE, RANGER
    }

    static BufferedImage buildGothicHeroSheet(HeroArchetype arch) {
        final int FRAMES = 20;
        BufferedImage im = new BufferedImage(FRAMES * 32, 32, BufferedImage.TYPE_INT_ARGB);

        // Class 3-tone dark-gothic palettes (cloak, armor/tunic, trim/metal, eye glow)
        int cloakDk, cloakMid, cloakHi;
        int armorDk, armorMid, armorHi;
        int trimCol, eyeCol, bootDk, bootMid;
        switch (arch) {
            case MERCENARY:
                cloakDk  = 0xFF522512; cloakMid = 0xFF8c4520; cloakHi  = 0xFFc46c36;
                armorDk  = 0xFF28242e; armorMid = 0xFF453f4f; armorHi  = 0xFF6e667a;
                trimCol  = GOLD_MID;   eyeCol   = 0xFFff9c38; bootDk   = 0xFF2e1a12; bootMid = 0xFF543222;
                break;
            case SCHOLAR:
                cloakDk  = 0xFF281242; cloakMid = 0xFF532885; cloakHi  = 0xFF844ec4;
                armorDk  = 0xFF1a1429; armorMid = 0xFF332652; armorHi  = 0xFF594385;
                trimCol  = GOLD_HI;    eyeCol   = 0xFF4df6ff; bootDk   = 0xFF191326; bootMid = 0xFF35284f;
                break;
            case ROGUE:
                cloakDk  = 0xFF102c36; cloakMid = 0xFF1f5566; cloakHi  = 0xFF388ea3;
                armorDk  = 0xFF1a222b; armorMid = 0xFF313e4d; armorHi  = 0xFF54687d;
                trimCol  = 0xFF2db86c; eyeCol   = 0xFF42ff88; bootDk   = 0xFF151921; bootMid = 0xFF2b3442;
                break;
            case RANGER:
                cloakDk  = 0xFF143821; cloakMid = 0xFF266b3c; cloakHi  = 0xFF4aa65f;
                armorDk  = 0xFF3b2518; armorMid = 0xFF66422b; armorHi  = 0xFF946545;
                trimCol  = GOLD_LIGHT; eyeCol   = 0xFFd8ff58; bootDk   = 0xFF2b1a10; bootMid = 0xFF4f311f;
                break;
            case KNIGHT:
            default:
                cloakDk  = 0xFF590f1d; cloakMid = 0xFF9c1c30; cloakHi  = 0xFFcf3a4e;
                armorDk  = 0xFF5c626e; armorMid = 0xFF98a0ad; armorHi  = 0xFFdce2eb;
                trimCol  = GOLD_HI;    eyeCol   = 0xFFffd84a; bootDk   = 0xFF3b404a; bootMid = 0xFF707887;
                break;
        }

        for (int f = 0; f < FRAMES; f++) {
            int ox = f * 32;
            int cx = ox + 16;

            boolean isRun   = (f < 10);
            boolean isIdle  = (f >= 10 && f <= 15);
            boolean isJump  = (f == 16);
            boolean isApex  = (f == 17);
            boolean isFall  = (f == 18);
            boolean isDash  = (f == 19);

            double runPhase = isRun ? (f * Math.PI * 2.0 / 10.0) : 0.0;
            int bob = isRun ? (int) Math.round(-Math.abs(Math.sin(runPhase)) * 1.4)
                    : (isIdle ? ((f == 12 || f == 13) ? -1 : 0)
                    : (isJump ? -2 : (isApex ? -1 : (isDash ? 1 : 0))));
            int lean = isDash ? 2 : (isRun ? 1 : 0);

            int stride = isRun ? (int) Math.round(Math.sin(runPhase) * 4.2) : 0;
            int lFootY = 30;
            int rFootY = 30;
            int lLegX, rLegX;
            if (isRun) {
                lLegX = stride;
                rLegX = -stride;
                if (Math.cos(runPhase) > 0.2) lFootY = 29;
                if (Math.cos(runPhase) < -0.2) rFootY = 29;
            } else if (isJump) {
                lLegX = -2; rLegX = 2; lFootY = 28; rFootY = 27;
            } else if (isApex) {
                lLegX = -3; rLegX = 2; lFootY = 29; rFootY = 28;
            } else if (isFall) {
                lLegX = -2; rLegX = 3; lFootY = 30; rFootY = 29;
            } else if (isDash) {
                lLegX = -5; rLegX = 4; lFootY = 29; rFootY = 30;
            } else {
                lLegX = -2; rLegX = 2;
            }

            int capeWave = isRun ? (int) Math.round(Math.cos(runPhase) * 2.0)
                    : (isIdle ? ((f % 3 == 0) ? 0 : 1) : (isFall ? 3 : (isDash ? 4 : 1)));

            // 1. Flowing Back Cloak / Duster / Scarf Tails (behind torso & legs)
            int capeTopY = 12 + bob;
            int capeBotY = (arch == HeroArchetype.SCHOLAR) ? 29 : (arch == HeroArchetype.ROGUE ? 25 : 27);
            if (isFall) capeBotY -= 3;
            for (int y = capeTopY; y <= capeBotY; y++) {
                double frac = (double) (y - capeTopY) / Math.max(1, capeBotY - capeTopY);
                int trail = (int) Math.round(frac * (4.0 + capeWave));
                int w = (arch == HeroArchetype.ROGUE) ? (3 + (int) (frac * 3)) : (4 + (int) (frac * 4));
                int sx = cx - 4 - trail + lean / 2;
                if (arch == HeroArchetype.ROGUE && y > 20 && (y % 2 == 0)) {
                    // Split twin assassin scarf tails
                    fillRect(im, sx, y, 2, 1, cloakMid);
                    fillRect(im, sx + 3, y, 2, 1, cloakDk);
                } else {
                    fillRect(im, sx, y, w, 1, (frac < 0.35) ? cloakHi : ((frac < 0.72) ? cloakMid : cloakDk));
                    if (arch == HeroArchetype.SCHOLAR && y == capeBotY) {
                        fillRect(im, sx, y, w, 1, trimCol); // gold embroidered hem
                    }
                }
            }

            // Ranger's back quiver & fletched arrows peeking over shoulder
            if (arch == HeroArchetype.RANGER) {
                drawLine(im, cx - 6 + lean, 10 + bob, cx - 2 + lean, 18 + bob, LEATHER_DARK);
                drawLine(im, cx - 5 + lean, 10 + bob, cx - 1 + lean, 18 + bob, LEATHER_MID);
                setPixel(im, cx - 7 + lean, 8 + bob, PURE_WHITE);
                setPixel(im, cx - 5 + lean, 8 + bob, CYAN_HI);
                setPixel(im, cx - 6 + lean, 9 + bob, WOOD_HI);
            }

            // 2. Back Arm (swings opposite front leg)
            int backArmX = cx - 3 + lean - stride / 2;
            int backArmY = 15 + bob;
            fillRect(im, backArmX, backArmY, 3, 6, armorDk);
            setPixel(im, backArmX + 1, backArmY + 5, LEATHER_MID);

            // 3. Articulated Legs & Boots (hip y=22 -> foot y=29..30)
            drawHeroLimb(im, cx - 1 + lean, 22 + bob, cx + lLegX, lFootY, armorDk, bootDk, bootMid);
            drawHeroLimb(im, cx + 1 + lean, 22 + bob, cx + rLegX, rFootY, armorMid, bootMid, armorHi);

            // Scholar lower robe front skirt drape over legs
            if (arch == HeroArchetype.SCHOLAR) {
                for (int y = 21 + bob; y <= 28; y++) {
                    int half = 3 + (y - (21 + bob)) / 3;
                    fillRect(im, cx - half + lean, y, half * 2, 1, (y % 2 == 0) ? cloakMid : cloakDk);
                }
                fillRect(im, cx - 1 + lean, 21 + bob, 2, 7, trimCol);
            }

            // 4. Sculpted Torso, Armor / Tunic, Belt & Pauldron (3-tone folds + belt holsters/sheaths)
            int ty = 13 + bob;
            fillRect(im, cx - 4 + lean, ty, 8, 9, armorDk);
            fillRect(im, cx - 3 + lean, ty + 1, 6, 7, armorMid);
            fillRect(im, cx - 3 + lean, ty + 1, 3, 4, armorHi); // crisp chest specular bevel
            setPixel(im, cx - 3 + lean, ty + 1, PURE_WHITE);    // warm 1px shoulder glint
            // Waist belt & class clasp + sheath/holster accents
            fillRect(im, cx - 4 + lean, ty + 7, 8, 2, LEATHER_DARK);
            fillRect(im, cx - 4 + lean, ty + 7, 3, 1, LEATHER_MID);
            fillRect(im, cx - 1 + lean, ty + 7, 2, 2, trimCol);

            if (arch == HeroArchetype.KNIGHT) {
                // Crimson surcoat drape, cross-engraved chestplate & sculpted steel pauldron
                fillRect(im, cx - 5 + lean, ty, 3, 4, armorHi);
                setPixel(im, cx - 5 + lean, ty, PURE_WHITE);
                fillRect(im, cx - 4 + lean, ty + 3, 3, 2, cloakMid);
                fillRect(im, cx + 2 + lean, ty, 3, 4, armorMid);
                fillRect(im, cx - 1 + lean, ty + 2, 2, 4, trimCol); // gold chest cross
                fillRect(im, cx - 2 + lean, ty + 3, 4, 1, trimCol);
                fillRect(im, cx - 2 + lean, ty + 8, 4, 3, cloakMid); // crimson tasset
                setPixel(im, cx - 1 + lean, ty + 10, trimCol);
            } else if (arch == HeroArchetype.MERCENARY) {
                // Open burnt-copper coat lapels, crimson neck scarf & embossed brass bandolier buckles
                fillRect(im, cx - 4 + lean, ty, 3, 9, cloakMid);
                fillRect(im, cx + 2 + lean, ty, 2, 9, cloakDk);
                drawLine(im, cx - 3 + lean, ty + 1, cx + 2 + lean, ty + 6, LEATHER_MID);
                setPixel(im, cx - 2 + lean, ty + 2, GOLD_HI); // brass bandolier buckle 1
                setPixel(im, cx + 1 + lean, ty + 5, GOLD_HI); // brass bandolier buckle 2
                fillRect(im, cx - 5 + lean, ty + 7, 2, 4, LEATHER_MID); // pistol holster
                fillRect(im, cx - 4 + lean, ty - 1, 8, 2, RED_HEART); // scarf wrap
                setPixel(im, cx - 3 + lean, ty - 1, RED_HI);
            } else if (arch == HeroArchetype.SCHOLAR) {
                // Gold gothic mantle shoulders, gilded runic chest trim & glowing cyan sigil
                fillRect(im, cx - 5 + lean, ty, 10, 3, cloakHi);
                fillRect(im, cx - 4 + lean, ty + 2, 8, 1, trimCol);
                setPixel(im, cx - 4 + lean, ty, GOLD_HI);
                setPixel(im, cx + 4 + lean, ty, GOLD_HI);
                setPixel(im, cx + lean, ty + 4, eyeCol);
                setPixel(im, cx + lean, ty + 5, PURE_WHITE);
            } else if (arch == HeroArchetype.ROGUE) {
                // Sleek belted shadow tunic, dark-iron pauldron & twin scabbard hilts at waist!
                fillRect(im, cx - 5 + lean, ty, 4, 3, armorHi);
                setPixel(im, cx - 5 + lean, ty, CYAN_HI);
                drawLine(im, cx - 3 + lean, ty + 1, cx + 3 + lean, ty + 7, cloakHi);
                setPixel(im, cx + lean, ty + 7, eyeCol);
                // Twin waist dagger scabbard hilts angled behind & ahead of hip
                drawLine(im, cx - 6 + lean, ty + 6, cx - 4 + lean, ty + 9, trimCol);
                drawLine(im, cx + 3 + lean, ty + 7, cx + 5 + lean, ty + 9, GOLD_HI);
            } else if (arch == HeroArchetype.RANGER) {
                // Leaf-layered woodland shoulder mantle & diagonal quiver leather strap
                fillRect(im, cx - 5 + lean, ty, 10, 3, cloakMid);
                fillRect(im, cx - 4 + lean, ty, 5, 2, cloakHi);
                setPixel(im, cx - 4 + lean, ty + 3, MOSS_LIGHT);
                setPixel(im, cx + 3 + lean, ty + 3, cloakDk);
                drawLine(im, cx - 3 + lean, ty + 2, cx + 2 + lean, ty + 7, LEATHER_LIGHT);
                setPixel(im, cx - 1 + lean, ty + 4, GOLD_HI);
            }

            // 5. Head / Helm / Wide-Brim Hat / Gothic Hood (y=4..12)
            int hy = 5 + bob;
            int hx = cx + lean;
            if (arch == HeroArchetype.KNIGHT) {
                // Horned Dark-Gothic Paladin Helm + plumed crest + top-left rim light
                fillRect(im, hx - 4, hy + 1, 8, 7, armorMid);
                fillRect(im, hx - 3, hy, 6, 3, armorHi);
                setPixel(im, hx - 2, hy, PURE_WHITE);
                fillRect(im, hx + 1, hy + 2, 3, 5, armorDk);
                // Flowing crimson crest plume & swept metallic helm horns/wings
                fillRect(im, hx - 2, hy - 2, 3, 2, cloakMid);
                setPixel(im, hx - 3, hy - 1, cloakHi);
                drawLine(im, hx - 4, hy + 2, hx - 6, hy - 2, armorHi);
                drawLine(im, hx - 3, hy + 2, hx - 5, hy - 1, armorMid);
                drawLine(im, hx + 3, hy + 2, hx + 5, hy - 2, armorHi);
                drawLine(im, hx + 2, hy + 2, hx + 4, hy - 1, armorMid);
                fillRect(im, hx - 4, hy + 7, 8, 2, cloakMid);
            } else if (arch == HeroArchetype.MERCENARY) {
                // Wide-brim Gothic Hunter Hat + shadowed face + silver rim highlight
                fillRect(im, hx - 3, hy + 3, 7, 5, SKIN_MID);
                fillRect(im, hx - 3, hy + 3, 7, 2, SKIN_DARK);
                fillRect(im, hx - 6, hy + 2, 13, 2, cloakDk); // wide brim
                fillRect(im, hx - 5, hy + 2, 11, 1, cloakHi);
                fillRect(im, hx - 3, hy - 1, 7, 3, cloakMid); // crown
                fillRect(im, hx - 2, hy - 1, 4, 1, cloakHi);
                fillRect(im, hx - 3, hy + 1, 7, 1, trimCol); // gold hatband
            } else if (arch == HeroArchetype.SCHOLAR) {
                // Pointed Ornate Gothic Arcane Hood + crisp 1px cyan/gold rim light
                fillRect(im, hx - 4, hy + 1, 8, 7, cloakMid);
                fillRect(im, hx - 5, hy + 2, 3, 6, cloakDk);
                fillRect(im, hx - 3, hy - 1, 6, 3, cloakHi);
                setPixel(im, hx - 2, hy - 2, cloakHi);
                setPixel(im, hx - 3, hy, PURE_WHITE);
                fillRect(im, hx + 3, hy + 1, 1, 6, trimCol); // gold hood trim
            } else if (arch == HeroArchetype.ROGUE) {
                // Sleek Shadow Assassin Cowl & Mask + sharp emerald rim glint
                fillRect(im, hx - 4, hy + 1, 8, 7, cloakMid);
                fillRect(im, hx - 3, hy, 6, 2, cloakHi);
                setPixel(im, hx - 2, hy, CYAN_HI);
                setPixel(im, hx - 5, hy + 3, cloakDk);
                fillRect(im, hx - 2, hy + 6, 6, 2, armorDk); // lower face mask
            } else {
                // Ranger Woodland Hood + Sweeping Plume Feather
                fillRect(im, hx - 4, hy + 1, 8, 7, cloakMid);
                fillRect(im, hx - 3, hy, 6, 2, cloakHi);
                setPixel(im, hx - 2, hy, MOSS_LIGHT);
                drawLine(im, hx - 4, hy + 1, hx - 7, hy - 2, GOLD_HI);
                setPixel(im, hx - 6, hy - 1, PURE_WHITE);
            }

            // 6. Front Arm (poised forward near weapon hand pivot)
            int frontArmX = cx + 1 + lean + (isDash ? 2 : (stride / 3));
            int frontArmY = 15 + bob + (isJump ? -1 : 0);
            fillRect(im, frontArmX, frontArmY, 3, 5, armorHi);
            setPixel(im, frontArmX + 2, frontArmY + 3, LEATHER_MID); // gauntlet/glove

            // 7. Crisp 1px Dark-Ink Outline around the entire 32x32 frame
            applyLocalOutline(im, ox, 32, 32, OUTLINE);

            // 8. Draw Dark Visor / Shadowed Face Cavity + Luminous Class Eyes AFTER outline so they stay razor-sharp!
            if (arch == HeroArchetype.KNIGHT) {
                fillRect(im, hx - 1, hy + 4, 5, 2, OUTLINE);
                setPixel(im, hx + 1, hy + 4, eyeCol);
                setPixel(im, hx + 2, hy + 4, (f == 13 || isDash) ? PURE_WHITE : eyeCol);
            } else if (arch == HeroArchetype.MERCENARY) {
                fillRect(im, hx - 1, hy + 4, 5, 2, OUTLINE);
                setPixel(im, hx + 1, hy + 4, eyeCol);
                setPixel(im, hx + 3, hy + 4, eyeCol);
            } else {
                // Hooded face shadow cavity (Scholar, Rogue, Ranger)
                fillRect(im, hx - 1, hy + 3, 5, 4, OUTLINE);
                setPixel(im, hx,     hy + 4, eyeCol);
                setPixel(im, hx + 2, hy + 4, (f == 13 || isDash) ? PURE_WHITE : eyeCol);
                if (arch == HeroArchetype.SCHOLAR) {
                    setPixel(im, hx, hy + 5, CYAN_MID);
                    setPixel(im, hx + 2, hy + 5, CYAN_MID);
                }
            }

            // 9. Dash / Attack-Lunge Motion Wisps on Frame 19
            if (isDash) {
                for (int y = 10; y <= 24; y += 4) {
                    for (int x = 1; x <= 6; x++) {
                        if ((im.getRGB(ox + x, y) >>> 24) == 0) {
                            im.setRGB(ox + x, y, (eyeCol & 0x00FFFFFF) | ((x * 34) << 24));
                        }
                    }
                }
            }
        }
        return im;
    }

    private static void drawHeroLimb(BufferedImage im, int x0, int y0, int x1, int y1,
                                     int legCol, int bootDk, int bootMid) {
        drawLine(im, x0, y0, x1, y1 - 2, legCol);
        drawLine(im, x0 + 1, y0, x1 + 1, y1 - 2, legCol);
        fillRect(im, x1 - 1, y1 - 3, 4, 3, bootDk);
        fillRect(im, x1, y1 - 3, 3, 2, bootMid);
        setPixel(im, x1 + 2, y1 - 1, bootDk); // boot toe
    }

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
    // 7. COHESIVE DARK-GOTHIC WEAPONS (640x32, 20 frames of 32x32)
    // All weapons horizontally oriented right (grip near x=6..9, y=16) with
    // unified 1px dark-ink OUTLINE and 3-tone shading matching hero sprites.
    // =========================================================================
    static BufferedImage buildWeapons() {
        BufferedImage im = new BufferedImage(832, 32, BufferedImage.TYPE_INT_ARGB);

        // 0: Iron Shortsword (horizontal right, brass crossguard, tapered steel fuller)
        int ox0 = 0;
        fillRect(im, ox0 + 3, 14, 3, 4, GOLD_MID);
        setPixel(im, ox0 + 4, 15, GOLD_HI);
        fillRect(im, ox0 + 6, 15, 4, 2, LEATHER_MID);
        fillRect(im, ox0 + 6, 16, 4, 1, LEATHER_DARK);
        fillRect(im, ox0 + 10, 11, 2, 10, GOLD_MID);
        fillRect(im, ox0 + 10, 12, 1, 4, GOLD_HI);
        fillRect(im, ox0 + 12, 14, 13, 4, STEEL_MID);
        fillRect(im, ox0 + 12, 14, 14, 1, STEEL_HI);
        fillRect(im, ox0 + 12, 15, 10, 1, STEEL_DARK);
        fillRect(im, ox0 + 25, 15, 3, 2, STEEL_HI);
        setPixel(im, ox0 + 28, 15, PURE_WHITE);
        applyLocalOutline(im, ox0, 32, 32, OUTLINE);

        // 1: Titan Greatsword (heavy notched dark-steel cleaver with crimson rune fuller)
        int ox1 = 32;
        fillRect(im, ox1 + 2, 14, 3, 4, PURPLE_MID);
        setPixel(im, ox1 + 3, 15, PURPLE_HI);
        fillRect(im, ox1 + 5, 15, 4, 2, LEATHER_DARK);
        fillRect(im, ox1 + 9, 10, 3, 12, STEEL_DARK);
        fillRect(im, ox1 + 9, 11, 2, 5, STEEL_LIGHT);
        fillRect(im, ox1 + 10, 15, 2, 2, GOLD_HI);
        fillRect(im, ox1 + 12, 13, 15, 6, STEEL_MID);
        fillRect(im, ox1 + 12, 13, 16, 2, STEEL_HI);
        fillRect(im, ox1 + 12, 17, 14, 2, STEEL_DARK);
        fillRect(im, ox1 + 14, 15, 9, 2, RED_HEART);
        fillRect(im, ox1 + 15, 15, 6, 1, RED_HI);
        fillRect(im, ox1 + 27, 14, 3, 4, STEEL_HI);
        setPixel(im, ox1 + 30, 15, PURE_WHITE);
        applyLocalOutline(im, ox1, 32, 32, OUTLINE);

        // 2: Enchanted Longbow (recurve limbs curved right, string left, arrow pointing right)
        int ox2 = 64;
        int[] bowX = {12, 14, 16, 17, 18, 18, 18, 17, 16, 14, 12};
        int[] bowY = {4,  6,  9,  12, 15, 16, 17, 20, 23, 26, 28};
        for (int k = 0; k < bowX.length - 1; k++) {
            drawLine(im, ox2 + bowX[k], bowY[k], ox2 + bowX[k + 1], bowY[k + 1], WOOD_MID);
            drawLine(im, ox2 + bowX[k] + 1, bowY[k], ox2 + bowX[k + 1] + 1, bowY[k + 1], WOOD_HI);
        }
        fillRect(im, ox2 + 11, 3, 3, 2, GOLD_HI);
        fillRect(im, ox2 + 11, 27, 3, 2, GOLD_HI);
        fillRect(im, ox2 + 17, 14, 3, 4, LEATHER_DARK);
        drawLine(im, ox2 + 12, 4, ox2 + 12, 27, CREAM_HI);
        drawLine(im, ox2 + 11, 16, ox2 + 25, 16, WOOD_LIGHT);
        fillRect(im, ox2 + 24, 15, 3, 3, STEEL_HI);
        setPixel(im, ox2 + 27, 16, PURE_WHITE);
        fillRect(im, ox2 + 10, 14, 3, 2, CYAN_LIGHT);
        fillRect(im, ox2 + 10, 17, 3, 2, CYAN_LIGHT);
        applyLocalOutline(im, ox2, 32, 32, OUTLINE);

        // 3: Flintlock Revolver
        int ox3 = 96;
        for (int i = 0; i < 7; i++) {
            fillRect(im, ox3 + 6 - i / 2, 16 + i, 4, 1, (i % 2 == 0) ? WOOD_MID : WOOD_LIGHT);
        }
        fillRect(im, ox3 + 3, 22, 4, 2, GOLD_MID);
        fillRect(im, ox3 + 9, 12, 6, 6, STEEL_MID);
        fillRect(im, ox3 + 10, 12, 4, 2, STEEL_HI);
        setPixel(im, ox3 + 11, 14, STEEL_DARK);
        setPixel(im, ox3 + 13, 16, STEEL_DARK);
        fillRect(im, ox3 + 15, 12, 13, 4, STEEL_MID);
        fillRect(im, ox3 + 15, 12, 13, 2, STEEL_HI);
        setPixel(im, ox3 + 27, 11, GOLD_HI);
        fillRect(im, ox3 + 7, 11, 2, 2, GOLD_MID);
        drawRect(im, ox3 + 9, 17, 4, 3, GOLD_DARK);
        applyLocalOutline(im, ox3, 32, 32, OUTLINE);

        // 4: Staff of Embers (horizontal arcane stave with gold prongs & blazing ember orb)
        int ox4 = 128;
        fillRect(im, ox4 + 3, 15, 18, 2, WOOD_DARK);
        fillRect(im, ox4 + 3, 15, 18, 1, WOOD_MID);
        for (int x = 5; x < 20; x += 4) setPixel(im, ox4 + x, 15, WOOD_HI);
        fillRect(im, ox4 + 19, 13, 3, 6, GOLD_MID);
        fillRect(im, ox4 + 20, 14, 1, 4, GOLD_HI);
        fillRect(im, ox4 + 22, 11, 5, 2, GOLD_HI);
        fillRect(im, ox4 + 22, 19, 5, 2, GOLD_MID);
        fillCircle(im, ox4 + 25, 16, 3, FIRE_MID);
        fillCircle(im, ox4 + 25, 16, 2, FIRE_LIGHT);
        setPixel(im, ox4 + 24, 15, PURE_WHITE);
        applyLocalOutline(im, ox4, 32, 32, OUTLINE);
        setPixel(im, ox4 + 29, 13, FIRE_HI);
        setPixel(im, ox4 + 29, 18, FIRE_LIGHT);

        // 5: Twin Daggers (paired sleek dark-obsidian & emerald-rune blades)
        int ox5 = 160;
        // Upper dagger
        fillRect(im, ox5 + 4, 11, 4, 2, LEATHER_DARK);
        fillRect(im, ox5 + 8, 9, 2, 6, GOLD_HI);
        fillRect(im, ox5 + 10, 10, 14, 3, 0xFF283440);
        fillRect(im, ox5 + 10, 10, 15, 1, STEEL_HI);
        fillRect(im, ox5 + 13, 11, 7, 1, 0xFF42ff88);
        setPixel(im, ox5 + 25, 11, PURE_WHITE);
        // Lower dagger
        fillRect(im, ox5 + 6, 19, 4, 2, LEATHER_DARK);
        fillRect(im, ox5 + 10, 17, 2, 6, GOLD_MID);
        fillRect(im, ox5 + 12, 18, 14, 3, 0xFF283440);
        fillRect(im, ox5 + 12, 18, 15, 1, STEEL_HI);
        fillRect(im, ox5 + 15, 19, 7, 1, CYAN_HI);
        setPixel(im, ox5 + 27, 19, PURE_WHITE);
        applyLocalOutline(im, ox5, 32, 32, OUTLINE);

        // 6: Heavy Crossbow
        int ox6 = 192;
        fillRect(im, ox6 + 4, 15, 20, 4, WOOD_MID);
        fillRect(im, ox6 + 4, 15, 20, 1, WOOD_HI);
        fillRect(im, ox6 + 5, 19, 4, 4, WOOD_DARK);
        fillRect(im, ox6 + 10, 15, 4, 4, GOLD_MID);
        for (int y = 5; y <= 26; y++) {
            int curve = Math.abs(y - 16) / 3;
            setPixel(im, ox6 + 21 - curve, y, STEEL_MID);
            setPixel(im, ox6 + 22 - curve, y, STEEL_HI);
        }
        drawLine(im, ox6 + 17, 6, ox6 + 17, 25, CREAM_HI);
        drawLine(im, ox6 + 10, 14, ox6 + 27, 14, STEEL_LIGHT);
        fillRect(im, ox6 + 26, 13, 3, 3, GOLD_HI);
        setPixel(im, ox6 + 29, 14, PURE_WHITE);
        applyLocalOutline(im, ox6, 32, 32, OUTLINE);

        // 7: Glacial Wand (horizontal frost crystal rod)
        int ox7 = 224;
        fillRect(im, ox7 + 4, 15, 16, 2, CYAN_DARK);
        fillRect(im, ox7 + 4, 15, 16, 1, STEEL_HI);
        fillRect(im, ox7 + 19, 13, 3, 6, STEEL_HI);
        fillCircle(im, ox7 + 24, 16, 4, CYAN_MID);
        fillCircle(im, ox7 + 24, 16, 3, CYAN_LIGHT);
        fillRect(im, ox7 + 23, 14, 3, 3, CYAN_HI);
        setPixel(im, ox7 + 24, 15, PURE_WHITE);
        setPixel(im, ox7 + 29, 16, CYAN_HI);
        applyLocalOutline(im, ox7, 32, 32, OUTLINE);

        // 8: Consecrated Halberd (long horizontal gothic polearm + crescent axe + spear tip)
        int ox8 = 256;
        fillRect(im, ox8 + 2, 15, 22, 2, WOOD_DARK);
        fillRect(im, ox8 + 2, 15, 22, 1, WOOD_MID);
        fillRect(im, ox8 + 20, 13, 3, 6, GOLD_MID);
        setPixel(im, ox8 + 21, 14, GOLD_HI);
        // Forward spear point
        fillRect(im, ox8 + 23, 14, 6, 4, STEEL_MID);
        fillRect(im, ox8 + 23, 14, 7, 2, STEEL_HI);
        setPixel(im, ox8 + 30, 15, PURE_WHITE);
        // Lower sweeping crescent axe blade
        for (int dx = 0; dx < 8; dx++) {
            int depth = 5 - Math.abs(dx - 3);
            for (int dy = 0; dy < depth; dy++) {
                int c = (dy == depth - 1) ? STEEL_HI : ((dy == depth - 2) ? STEEL_LIGHT : STEEL_MID);
                setPixel(im, ox8 + 18 + dx, 18 + dy, c);
            }
        }
        // Upper armor-piercing fluke spike
        drawLine(im, ox8 + 21, 13, ox8 + 19, 9, STEEL_HI);
        applyLocalOutline(im, ox8, 32, 32, OUTLINE);
        setPixel(im, ox8 + 26, 20, GOLD_HI);

        // 9: Sun-Forged Broadsword (horizontal radiant broadsword with winged sun crossguard)
        int ox9 = 9 * 32;
        fillRect(im, ox9 + 2, 14, 3, 4, GOLD_MID);
        setPixel(im, ox9 + 3, 15, GOLD_HI);
        fillRect(im, ox9 + 5, 15, 4, 2, RED_DARK);
        // Winged gold crossguard
        fillRect(im, ox9 + 9, 10, 3, 12, GOLD_MID);
        fillRect(im, ox9 + 10, 9, 2, 14, GOLD_HI);
        setPixel(im, ox9 + 10, 15, FIRE_HI);
        // Broad steel blade with radiant gold fuller
        fillRect(im, ox9 + 12, 13, 14, 6, STEEL_MID);
        fillRect(im, ox9 + 12, 13, 15, 2, STEEL_HI);
        fillRect(im, ox9 + 12, 17, 13, 2, STEEL_DARK);
        fillRect(im, ox9 + 13, 15, 11, 2, GOLD_HI);
        fillRect(im, ox9 + 26, 14, 3, 4, STEEL_HI);
        setPixel(im, ox9 + 29, 15, PURE_WHITE);
        applyLocalOutline(im, ox9, 32, 32, OUTLINE);

        // 10: Aether Machine-Pistol (compact dark-iron automatic pistol + brass bands + vertical mag)
        int ox10 = 10 * 32;
        fillRect(im, ox10 + 5, 16, 4, 7, WOOD_MID);
        fillRect(im, ox10 + 4, 22, 4, 2, GOLD_MID);
        fillRect(im, ox10 + 14, 17, 3, 7, STEEL_DARK); // extended magazine
        fillRect(im, ox10 + 8, 12, 18, 5, STEEL_DARK);
        fillRect(im, ox10 + 8, 12, 18, 2, STEEL_LIGHT);
        fillRect(im, ox10 + 18, 12, 3, 5, GOLD_MID);
        setPixel(im, ox10 + 26, 13, CYAN_HI);
        applyLocalOutline(im, ox10, 32, 32, OUTLINE);

        // 11: Marksman Revolver (silver barrel + ornate gold cylinder + emerald sight)
        int ox11 = 11 * 32;
        fillRect(im, ox11 + 5, 17, 4, 6, LEATHER_MID);
        fillRect(im, ox11 + 9, 12, 6, 6, GOLD_MID);
        fillRect(im, ox11 + 10, 12, 4, 2, GOLD_HI);
        fillRect(im, ox11 + 15, 11, 14, 4, STEEL_HI);
        fillRect(im, ox11 + 15, 14, 14, 2, STEEL_MID);
        fillRect(im, ox11 + 26, 9, 2, 2, 0xFF42ff88);
        setPixel(im, ox11 + 12, 14, PURE_WHITE);
        applyLocalOutline(im, ox11, 32, 32, OUTLINE);

        // 12: Void Grimoire (ornate gothic leather spellbook with brass clasps & glowing void sigil)
        int ox12 = 12 * 32;
        fillRect(im, ox12 + 8, 8, 16, 17, PURPLE_DARK);
        fillRect(im, ox12 + 10, 9, 13, 15, PURPLE_MID);
        fillRect(im, ox12 + 8, 8, 3, 17, 0xFF1e102e); // spine
        fillRect(im, ox12 + 22, 10, 2, 13, CREAM_HI); // parchment pages edge
        // Gold corner clasps
        fillRect(im, ox12 + 9, 8, 3, 3, GOLD_HI);
        fillRect(im, ox12 + 20, 8, 3, 3, GOLD_HI);
        fillRect(im, ox12 + 9, 22, 3, 3, GOLD_HI);
        fillRect(im, ox12 + 20, 22, 3, 3, GOLD_HI);
        // Glowing arcane eye / rune sigil on cover
        fillCircle(im, ox12 + 16, 16, 3, CYAN_MID);
        fillRect(im, ox12 + 15, 15, 2, 2, CYAN_HI);
        setPixel(im, ox12 + 16, 16, PURE_WHITE);
        applyLocalOutline(im, ox12, 32, 32, OUTLINE);

        // 13: Rune Energy Pistol (obsidian sidearm with glowing cyan rune chamber)
        int ox13 = 13 * 32;
        fillRect(im, ox13 + 5, 16, 4, 7, STEEL_DARK);
        fillRect(im, ox13 + 9, 11, 18, 6, STEEL_MID);
        fillRect(im, ox13 + 11, 12, 12, 3, CYAN_LIGHT);
        fillRect(im, ox13 + 13, 13, 8, 1, CYAN_HI);
        setPixel(im, ox13 + 27, 13, PURE_WHITE);
        applyLocalOutline(im, ox13, 32, 32, OUTLINE);

        // 14: Sawed-Off Scattergun (twin stacked steel barrels & carved oak stock)
        int ox14 = 14 * 32;
        fillRect(im, ox14 + 3, 17, 6, 6, WOOD_MID);
        fillRect(im, ox14 + 4, 17, 5, 2, WOOD_HI);
        fillRect(im, ox14 + 9, 12, 16, 3, STEEL_LIGHT);
        fillRect(im, ox14 + 9, 15, 16, 3, STEEL_DARK);
        fillRect(im, ox14 + 13, 12, 3, 6, GOLD_MID);
        setPixel(im, ox14 + 25, 13, FIRE_LIGHT);
        applyLocalOutline(im, ox14, 32, 32, OUTLINE);

        // 15: Eldorian Enforcer Rifle (M1 Garand-style full walnut stock, blued barrel & brass receiver)
        int ox15 = 15 * 32;
        fillRect(im, ox15 + 2, 16, 8, 5, WOOD_MID);
        fillRect(im, ox15 + 3, 16, 7, 2, WOOD_HI);
        fillRect(im, ox15 + 9, 14, 13, 4, WOOD_MID);
        fillRect(im, ox15 + 10, 14, 11, 1, WOOD_HI);
        fillRect(im, ox15 + 10, 12, 6, 3, GOLD_MID); // brass en-bloc receiver
        fillRect(im, ox15 + 16, 12, 14, 3, STEEL_DARK);
        fillRect(im, ox15 + 16, 12, 14, 1, STEEL_HI);
        setPixel(im, ox15 + 28, 11, GOLD_HI); // front blade sight
        applyLocalOutline(im, ox15, 32, 32, OUTLINE);

        // 16: Abyssal Railcannon (ornate heavy brass coil cannon with molten core)
        int ox16 = 16 * 32;
        fillRect(im, ox16 + 3, 16, 6, 6, GOLD_DARK);
        fillRect(im, ox16 + 8, 10, 21, 8, GOLD_MID);
        fillRect(im, ox16 + 10, 12, 17, 4, FIRE_MID);
        fillRect(im, ox16 + 12, 13, 14, 2, FIRE_HI);
        fillRect(im, ox16 + 14, 9, 3, 10, STEEL_HI);
        fillRect(im, ox16 + 21, 9, 3, 10, STEEL_HI);
        setPixel(im, ox16 + 29, 14, PURE_WHITE);
        applyLocalOutline(im, ox16, 32, 32, OUTLINE);

        // 17: Heavy Cutlass (horizontal curved dark-steel saber with gold basket knuckle-guard)
        int ox17 = 17 * 32;
        fillRect(im, ox17 + 4, 15, 5, 2, LEATHER_DARK);
        drawRect(im, ox17 + 4, 16, 6, 5, GOLD_MID); // basket knuckle-bow
        fillRect(im, ox17 + 9, 12, 2, 8, GOLD_HI);
        for (int i = 0; i < 18; i++) {
            int cx = ox17 + 11 + i;
            int curve = (i > 9) ? -((i - 9) / 3) : 0;
            int w = (i > 14) ? 2 : 4;
            fillRect(im, cx, 14 + curve, 1, w, STEEL_MID);
            setPixel(im, cx, 14 + curve, STEEL_HI);
            setPixel(im, cx, 14 + curve + w - 1, STEEL_DARK);
        }
        setPixel(im, ox17 + 29, 12, PURE_WHITE);
        applyLocalOutline(im, ox17, 32, 32, OUTLINE);

        // 18: Broken Staff (horizontal splintered oak stave with jagged fork & dim amethyst shard)
        int ox18 = 18 * 32;
        fillRect(im, ox18 + 3, 15, 17, 2, WOOD_DARK);
        fillRect(im, ox18 + 4, 15, 15, 1, WOOD_MID);
        drawLine(im, ox18 + 20, 15, ox18 + 25, 12, WOOD_LIGHT);
        drawLine(im, ox18 + 20, 16, ox18 + 24, 18, WOOD_DARK);
        fillRect(im, ox18 + 24, 14, 3, 3, PURPLE_MID);
        setPixel(im, ox18 + 25, 14, PURPLE_HI);
        applyLocalOutline(im, ox18, 32, 32, OUTLINE);

        // 19: Ranger's Small Dagger (compact horizontal hunting dirk with woodland wrap & brass guard)
        int ox19 = 19 * 32;
        fillRect(im, ox19 + 5, 15, 2, 2, GOLD_MID);
        fillRect(im, ox19 + 7, 15, 4, 2, MOSS_MID);
        fillRect(im, ox19 + 11, 12, 2, 8, GOLD_HI);
        fillRect(im, ox19 + 13, 14, 10, 4, STEEL_MID);
        fillRect(im, ox19 + 13, 14, 11, 1, STEEL_HI);
        fillRect(im, ox19 + 23, 15, 3, 2, STEEL_HI);
        setPixel(im, ox19 + 26, 15, PURE_WHITE);
        applyLocalOutline(im, ox19, 32, 32, OUTLINE);

        // 20: Moonlight Greatsword (radiant icy-cyan astral claymore with crescent crossguard)
        int ox20 = 20 * 32;
        fillRect(im, ox20 + 2, 14, 3, 4, CYAN_MID);
        setPixel(im, ox20 + 3, 15, PURE_WHITE);
        fillRect(im, ox20 + 5, 15, 4, 2, CAPE_DARK);
        fillRect(im, ox20 + 9, 9, 3, 14, STEEL_HI);
        fillRect(im, ox20 + 10, 10, 2, 12, CYAN_LIGHT);
        setPixel(im, ox20 + 10, 15, PURE_WHITE);
        fillRect(im, ox20 + 12, 13, 15, 6, CYAN_MID);
        fillRect(im, ox20 + 12, 13, 16, 2, CYAN_HI);
        fillRect(im, ox20 + 12, 17, 14, 2, CAPE_MID);
        fillRect(im, ox20 + 14, 15, 12, 2, PURE_WHITE);
        fillRect(im, ox20 + 27, 14, 3, 4, CYAN_HI);
        setPixel(im, ox20 + 30, 15, PURE_WHITE);
        applyLocalOutline(im, ox20, 32, 32, OUTLINE);

        // 21: Crimson Rapier (ornate gold basket-hilt + razor-slim crimson-edged dueling blade)
        int ox21 = 21 * 32;
        fillRect(im, ox21 + 2, 15, 3, 2, GOLD_MID);
        fillRect(im, ox21 + 5, 15, 4, 2, RED_DARK);
        drawRect(im, ox21 + 8, 11, 5, 10, GOLD_LIGHT);
        fillRect(im, ox21 + 10, 12, 2, 8, GOLD_HI);
        setPixel(im, ox21 + 11, 15, RED_HEART);
        fillRect(im, ox21 + 13, 15, 15, 2, STEEL_HI);
        fillRect(im, ox21 + 13, 16, 13, 1, RED_HEART);
        fillRect(im, ox21 + 27, 15, 3, 1, PURE_WHITE);
        applyLocalOutline(im, ox21, 32, 32, OUTLINE);

        // 22: Thunder War-Hammer (massive iron-and-gold storm warhammer crackling with electric arcs)
        int ox22 = 22 * 32;
        fillRect(im, ox22 + 3, 15, 17, 2, WOOD_MID);
        fillRect(im, ox22 + 3, 15, 17, 1, WOOD_HI);
        fillRect(im, ox22 + 3, 14, 3, 4, GOLD_MID);
        fillRect(im, ox22 + 19, 8, 9, 16, STEEL_DARK);
        fillRect(im, ox22 + 20, 9, 7, 14, STEEL_MID);
        fillRect(im, ox22 + 20, 9, 7, 3, STEEL_HI);
        fillRect(im, ox22 + 19, 11, 9, 2, GOLD_LIGHT);
        fillRect(im, ox22 + 19, 19, 9, 2, GOLD_LIGHT);
        fillRect(im, ox22 + 22, 14, 4, 4, CYAN_HI);
        setPixel(im, ox22 + 23, 15, PURE_WHITE);
        setPixel(im, ox22 + 28, 12, CYAN_HI);
        setPixel(im, ox22 + 29, 15, PURE_WHITE);
        setPixel(im, ox22 + 28, 19, CYAN_HI);
        applyLocalOutline(im, ox22, 32, 32, OUTLINE);

        // 23: Clockwork Crossbow (brass gear crank wheel, recurve steel prod & piercing bolt)
        int ox23 = 23 * 32;
        fillRect(im, ox23 + 3, 16, 9, 4, WOOD_MID);
        fillRect(im, ox23 + 4, 16, 7, 1, WOOD_HI);
        fillRect(im, ox23 + 11, 14, 13, 4, STEEL_MID);
        fillRect(im, ox23 + 11, 14, 13, 1, STEEL_HI);
        // Brass clockwork gear wheel
        fillCircle(im, ox23 + 13, 19, 3, GOLD_MID);
        setPixel(im, ox23 + 13, 19, GOLD_HI);
        // Steel bow prod & loaded piercing bolt
        fillRect(im, ox23 + 21, 7, 3, 18, GOLD_MID);
        fillRect(im, ox23 + 22, 8, 1, 16, GOLD_HI);
        fillRect(im, ox23 + 14, 15, 14, 2, CYAN_LIGHT);
        fillRect(im, ox23 + 27, 15, 3, 2, PURE_WHITE);
        applyLocalOutline(im, ox23, 32, 32, OUTLINE);

        // 24: Abyssal Burst-Rifle (obsidian-violet tactical burst carbine with glowing magazine)
        int ox24 = 24 * 32;
        fillRect(im, ox24 + 2, 14, 6, 6, BAT_DARK);
        fillRect(im, ox24 + 3, 14, 5, 2, STEEL_MID);
        fillRect(im, ox24 + 8, 13, 14, 5, STEEL_DARK);
        fillRect(im, ox24 + 8, 13, 14, 2, PURPLE_MID);
        fillRect(im, ox24 + 10, 12, 8, 2, PURPLE_HI); // top optic rail
        fillRect(im, ox24 + 13, 18, 4, 6, PURPLE_LIGHT); // glowing abyssal mag
        fillRect(im, ox24 + 14, 19, 2, 4, CYAN_HI);
        fillRect(im, ox24 + 22, 14, 7, 3, STEEL_MID);
        fillRect(im, ox24 + 28, 13, 2, 5, GOLD_HI); // muzzle brake
        applyLocalOutline(im, ox24, 32, 32, OUTLINE);

        // 25: Stormcall Grimoire (royal sapphire & gold leatherbound storm tome + lightning sigil)
        int ox25 = 25 * 32;
        fillRect(im, ox25 + 7, 7, 17, 19, CAPE_DARK);
        fillRect(im, ox25 + 8, 8, 15, 17, CAPE_MID);
        fillRect(im, ox25 + 9, 8, 13, 3, CAPE_HI);
        fillRect(im, ox25 + 22, 9, 2, 15, BONE_HI); // parchment pages edge
        drawRect(im, ox25 + 8, 8, 14, 16, GOLD_LIGHT);
        // Lightning bolt emblem on cover
        fillRect(im, ox25 + 15, 10, 3, 4, GOLD_HI);
        fillRect(im, ox25 + 13, 13, 5, 3, CYAN_HI);
        fillRect(im, ox25 + 14, 16, 3, 5, PURE_WHITE);
        applyLocalOutline(im, ox25, 32, 32, OUTLINE);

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
                    int c = 0xFF218a49;
                    if (d2 > 0.72 || y >= baseY - 1) c = 0xFF10452b;
                    else if (dy < -0.35 && dx < 0.35) c = 0xFF4be06b;
                    // Subtle dither transition
                    if (d2 > 0.60 && d2 <= 0.74 && ((x + y) & 1) == 0) c = 0xFF176138;
                    // Glowing emerald-mint inner core
                    if (dx * dx + (dy + 0.35) * (dy + 0.35) < 0.16) c = 0xFF9dff96;
                    setPixel(im, ox + x, y, c);
                }
            }
        }

        applyLocalOutline(im, ox, 32, 32, OUTLINE);

        // Soft bottom contact shadow & glossy specular shine + internal air bubbles
        fillRect(im, ox + cx - 6, baseY - 1, 13, 1, 0xFF0c3120);
        fillRect(im, ox + cx - 6, baseY - (int) (ry * 1.25), 3, 2, PURE_WHITE);
        setPixel(im, ox + cx - 3, baseY - (int) (ry * 1.25) + 1, 0xFFa4ff9c);
        setPixel(im, ox + cx + 5, baseY - 4, 0xFF9dff96);
        setPixel(im, ox + cx - 6, baseY - 3, 0xFF4be06b);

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
            // Articulated biomechanical stride legs
            drawLine(im, ox + 13, 21 + by, ox + 11 + st, 29, STEEL_DARK);
            drawLine(im, ox + 14, 21 + by, ox + 12 + st, 29, STEEL_MID);
            drawLine(im, ox + 18, 21 + by, ox + 19 - st, 29, STEEL_DARK);
            fillRect(im, ox + 10 + st, 29, 4, 2, STEEL_MID);
            fillRect(im, ox + 18 - st, 29, 4, 2, STEEL_DARK);
            // Hunched sinew & rusted brass ribcage
            fillEllipse(im, ox + 15, 17 + by, 6, 6, TERRA_DARK);
            fillEllipse(im, ox + 14, 15 + by, 5, 4, STEEL_DARK);
            fillEllipse(im, ox + 16, 15 + by, 3, 2, GOLD_MID);
            setPixel(im, ox + 17, 15 + by, CYAN_HI);
            // Asymmetric spiked shoulder & hunched horned skull
            fillCircle(im, ox + 12, 12 + by, 3, STEEL_MID);
            drawLine(im, ox + 11, 9 + by, ox + 8, 6 + by, BONE_LIGHT);
            fillCircle(im, ox + 16, 8 + by, 4, BONE_MID);
            fillEllipse(im, ox + 15, 7 + by, 3, 2, BONE_LIGHT);
            drawLine(im, ox + 13, 5 + by, ox + 11, 2 + by, BONE_HI);
            // Curved notched butcher cleaver
            fillEllipse(im, ox + 24, 15 + by, 3, 6, STEEL_MID);
            drawLine(im, ox + 26, 9 + by, ox + 26, 20 + by, STEEL_HI);
            drawLine(im, ox + 20, 16 + by, ox + 24, 18 + by, WOOD_MID);
            applyLocalOutline(im, ox, 32, 32, OUTLINE);
            fillRect(im, ox + 17, 8 + by, 2, 2, OUTLINE);
            setPixel(im, ox + 18, 8 + by, RED_HEART);
        }
        return im;
    }

    static BufferedImage buildStray() {
        BufferedImage im = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);
        int[] bob = {0, -1, -2, -1};
        for (int f = 0; f < 4; f++) {
            int ox = f * 32;
            int b = bob[f];
            // Trailing ethereal wisps
            drawLine(im, ox + 12, 22 + b, ox + 10 + (f % 2), 28 + b, CYAN_DARK);
            drawLine(im, ox + 16, 23 + b, ox + 16, 29 + b, CYAN_MID);
            drawLine(im, ox + 20, 22 + b, ox + 22 - (f % 2), 28 + b, CYAN_DARK);
            // Tapered bronze-and-obsidian carapace shell + curved crescent wings
            drawLine(im, ox + 9, 13 + b, ox + 5, 7 + b, GOLD_MID);
            drawLine(im, ox + 9, 17 + b, ox + 6, 22 + b, GOLD_DARK);
            drawLine(im, ox + 23, 13 + b, ox + 27, 7 + b, GOLD_MID);
            drawLine(im, ox + 23, 17 + b, ox + 26, 22 + b, GOLD_DARK);
            fillEllipse(im, ox + 16, 15 + b, 7, 8, PURPLE_DARK);
            fillEllipse(im, ox + 16, 13 + b, 5, 5, STEEL_MID);
            fillRect(im, ox + 14, 7 + b, 4, 2, GOLD_HI);
            applyLocalOutline(im, ox, 32, 32, OUTLINE);
            // Cyclopean recessed dark visor & blazing amber optic
            fillEllipse(im, ox + 16, 15 + b, 4, 3, OUTLINE);
            fillCircle(im, ox + 17, 15 + b, 2, GOLD_MID);
            setPixel(im, ox + 17, 15 + b, PURE_WHITE);
        }
        return im;
    }

    static BufferedImage buildJuggernaut() {
        BufferedImage im = new BufferedImage(256, 64, BufferedImage.TYPE_INT_ARGB);
        int[] bob = {0, -1, -2, -1};
        for (int f = 0; f < 4; f++) {
            int ox = f * 64;
            int cy = 10 + bob[f];
            // Tapered dreadnought legs & piston knees
            fillEllipse(im, ox + 23, cy + 43, 6, 9, STEEL_DARK);
            fillEllipse(im, ox + 41, cy + 43, 6, 9, STEEL_DARK);
            fillRect(im, ox + 18, cy + 48, 10, 4, STEEL_MID);
            fillRect(im, ox + 36, cy + 48, 10, 4, STEEL_MID);
            // Domed furnace carapace & riveted brass rib plates
            fillEllipse(im, ox + 32, cy + 25, 17, 14, STEEL_MID);
            fillEllipse(im, ox + 32, cy + 25, 14, 11, GOLD_DARK);
            fillEllipse(im, ox + 32, cy + 22, 11, 7, GOLD_MID);
            // Molten magma core
            fillCircle(im, ox + 32, cy + 25, 6, OUTLINE);
            fillCircle(im, ox + 32, cy + 25, 5, FIRE_MID);
            fillCircle(im, ox + 32, cy + 25, 3, FIRE_HI);
            setPixel(im, ox + 32, cy + 24, PURE_WHITE);
            // Swept horned boiler pauldrons
            fillEllipse(im, ox + 13, cy + 16, 7, 7, STEEL_DARK);
            fillEllipse(im, ox + 13, cy + 14, 5, 4, GOLD_MID);
            fillEllipse(im, ox + 51, cy + 16, 7, 7, STEEL_DARK);
            fillEllipse(im, ox + 51, cy + 14, 5, 4, GOLD_MID);
            drawLine(im, ox + 11, cy + 10, ox + 8, cy + 4, BONE_HI);
            drawLine(im, ox + 53, cy + 10, ox + 56, cy + 4, BONE_HI);
            // Curved pressure-dome helm
            fillEllipse(im, ox + 32, cy + 8, 9, 7, STEEL_DARK);
            fillEllipse(im, ox + 32, cy + 6, 6, 4, STEEL_LIGHT);
            // Massive articulated siege-maul arm
            int armY = (f >= 2) ? cy + 4 : cy + 22;
            fillEllipse(im, ox + 53, armY + 8, 7, 10, STEEL_HI);
            fillEllipse(im, ox + 53, armY + 8, 4, 7, GOLD_MID);
            applyLocalOutline(im, ox, 64, 64, OUTLINE);
            fillRect(im, ox + 26, cy + 7, 12, 3, OUTLINE);
            fillRect(im, ox + 27, cy + 8, 10, 2, RED_HEART);
            setPixel(im, ox + 29, cy + 8, FIRE_HI);
            setPixel(im, ox + 34, cy + 8, FIRE_HI);
        }
        return im;
    }

    static BufferedImage buildPrincessIsolde() {
        BufferedImage im = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        final int ROYAL_BLUE = 0xFF3378e8;
        final int SKY_AZURE  = 0xFF7ac6ff;
        final int SILVER_HI  = 0xFFe8f3ff;
        for (int f = 0; f < 2; f++) {
            int ox = f * 32;
            int dy = (f == 1) ? -1 : 0;
            // Radiant Royal-Blue, Sky-Azure & Silver Gown with warm gold trim
            fillRect(im, ox + 10, 16 + dy, 12, 14, ROYAL_BLUE);
            fillRect(im, ox + 11, 16 + dy, 3, 13, SKY_AZURE);
            fillRect(im, ox + 13, 17 + dy, 6, 13, SILVER_HI);
            fillRect(im, ox + 14, 18 + dy, 4, 11, PURE_WHITE);
            fillRect(im, ox + 10, 28 + dy, 12, 2, GOLD_HI);
            // Luminous silver-ivory cape shoulders
            fillRect(im, ox + 9, 15 + dy, 14, 3, SKY_AZURE);
            fillRect(im, ox + 10, 15 + dy, 12, 1, PURE_WHITE);
            // Head, silver-blonde hair & radiant gold/sapphire circlet
            fillRect(im, ox + 12, 7 + dy, 8, 8, SKIN_LIGHT);
            fillRect(im, ox + 11, 5 + dy, 10, 4, BONE_HI);
            fillRect(im, ox + 10, 8 + dy, 3, 8, SILVER_HI);
            fillRect(im, ox + 19, 8 + dy, 3, 8, BONE_HI);
            fillRect(im, ox + 13, 4 + dy, 6, 2, GOLD_HI);
            setPixel(im, ox + 16, 3 + dy, SKY_AZURE);
            setPixel(im, ox + 16, 4 + dy, CYAN_HI);
            setPixel(im, ox + 14, 11 + dy, ROYAL_BLUE);
            setPixel(im, ox + 17, 11 + dy, ROYAL_BLUE);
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
        // Crisp single dark-obsidian & emerald-rune assassin dagger pointing right (grip near x=7..10, y=16)
        fillRect(im, ox + 5, 15, 2, 2, GOLD_MID);
        fillRect(im, ox + 7, 15, 4, 2, LEATHER_DARK);
        fillRect(im, ox + 11, 12, 2, 8, GOLD_HI); // crossguard
        for (int i = 0; i < 14; i++) {
            int bx = 13 + i;
            setPixel(im, bx, 15, (i < 11) ? STEEL_HI : PURE_WHITE);
            setPixel(im, bx, 16, (i >= 2 && i <= 9) ? 0xFF42ff88 : STEEL_MID);
            if (i < 12) setPixel(im, bx, 17, 0xFF283440);
        }
        setPixel(im, 27, 16, PURE_WHITE);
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
            drawLine(im, ox + 13, 22, ox + 11 + st, 30, CREAM_DARK);
            drawLine(im, ox + 18, 22, ox + 19 - st, 30, CREAM_MID);
            // Sculpted alabaster cuirass + crimson sash & pauldrons
            fillEllipse(im, ox + 15, 17, 6, 6, CREAM_MID);
            fillEllipse(im, ox + 15, 16, 4, 3, GOLD_LIGHT);
            fillCircle(im, ox + 10, 13, 3, CREAM_HI);
            fillCircle(im, ox + 20, 13, 3, CREAM_HI);
            // Crested ivory helm + flowing violet plume
            fillCircle(im, ox + 15, 8, 5, CREAM_HI);
            fillEllipse(im, ox + 12, 3, 4, 2, PURPLE_HI);
            // Curved gilded halberd
            int tipY = (f >= 2) ? 5 : 2;
            drawLine(im, ox + 25, 29, ox + 25, tipY, GOLD_MID);
            fillPolygonPoints(im, ox + 25, tipY, ox + 29, tipY + 4, ox + 25, tipY + 9, GOLD_HI);
            applyLocalOutline(im, ox, 32, 32, OUTLINE);
            fillRect(im, ox + 13, 8, 5, 2, OUTLINE);
            setPixel(im, ox + 17, 8, GOLD_HI);
        }
        return im;
    }

    static BufferedImage buildSeraphConstruct() {
        BufferedImage im = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);
        int[] wingY = {6, 4, 8, 5};
        for (int f = 0; f < 4; f++) {
            int ox = f * 32;
            int wy = wingY[f];
            // Layered scalloped alabaster-gold angel wings
            for (int w = 0; w < 3; w++) {
                drawLine(im, ox + 13, 15 + w * 2, ox + 4 + w, wy + w * 3, w == 0 ? GOLD_HI : CREAM_HI);
                drawLine(im, ox + 19, 15 + w * 2, ox + 28 - w, wy + w * 3, w == 0 ? GOLD_HI : CREAM_HI);
            }
            // Golden filigree ring halo & tapered construct hull
            fillEllipse(im, ox + 16, 5, 5, 2, GOLD_HI);
            fillPolygonPoints(im, ox + 16, 27, ox + 11, 13, ox + 21, 13, CREAM_MID);
            fillEllipse(im, ox + 16, 13, 5, 5, CREAM_HI);
            fillCircle(im, ox + 16, 15, 3, GOLD_MID);
            fillCircle(im, ox + 16, 18, 2, PURPLE_HI);
            setPixel(im, ox + 16, 11, CYAN_HI);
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
            // Armored leviathan legs & scalloped bronze boiler shell
            fillEllipse(im, ox + 23, cy + 44, 6, 10, CYAN_DARK);
            fillEllipse(im, ox + 41, cy + 44, 6, 10, CYAN_DARK);
            fillEllipse(im, ox + 32, cy + 27, 19, 14, CYAN_MID);
            fillEllipse(im, ox + 32, cy + 26, 15, 11, GOLD_MID);
            // Glowing scalding pressure reactor
            fillCircle(im, ox + 32, cy + 28, 7, OUTLINE);
            fillCircle(im, ox + 32, cy + 28, 6, FIRE_DARK);
            fillCircle(im, ox + 32, cy + 28, 3, FIRE_HI);
            // Swept copper smokestacks with escaping steam wisps
            drawLine(im, ox + 14, cy + 20, ox + 11, cy + 6, STEEL_MID);
            drawLine(im, ox + 15, cy + 20, ox + 12, cy + 6, STEEL_HI);
            drawLine(im, ox + 50, cy + 20, ox + 53, cy + 6, STEEL_MID);
            drawLine(im, ox + 51, cy + 20, ox + 54, cy + 6, STEEL_HI);
            fillCircle(im, ox + 11, cy + 4, 3, CREAM_HI);
            fillCircle(im, ox + 53, cy + 4, 3, CREAM_HI);
            // Domed abyssal diver helm + glowing turquoise viewport
            fillEllipse(im, ox + 32, cy + 10, 10, 8, GOLD_DARK);
            fillCircle(im, ox + 32, cy + 11, 5, OUTLINE);
            fillCircle(im, ox + 32, cy + 11, 4, CYAN_HI);
            // Crescent hydro-trident glaive
            int armY = (f >= 2) ? cy + 8 : cy + 20;
            drawLine(im, ox + 53, armY + 18, ox + 53, armY - 6, STEEL_HI);
            fillPolygonPoints(im, ox + 53, armY - 10, ox + 48, armY, ox + 58, armY, CYAN_LIGHT);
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
            // Majestic 6-layered feathered seraph wings
            for (int w = 0; w < 3; w++) {
                drawLine(im, ox + 22, cy + 18 + w * 3, ox + 4 + w * 2, cy + 4 + w * 7 + (f % 2) * 3, w == 0 ? GOLD_HI : CREAM_HI);
                drawLine(im, ox + 42, cy + 18 + w * 3, ox + 60 - w * 2, cy + 4 + w * 7 + (f % 2) * 3, w == 0 ? GOLD_HI : CREAM_HI);
            }
            // Flowing sculpted ivory mantle & purple heraldic stole
            fillPolygonPoints(im, ox + 32, cy + 16, ox + 17, cy + 52, ox + 47, cy + 52, CREAM_HI);
            fillRect(im, ox + 27, cy + 18, 10, 28, PURPLE_MID);
            fillEllipse(im, ox + 32, cy + 16, 13, 4, GOLD_LIGHT);
            // Sunburst ring halo & visored marble helm
            fillCircle(im, ox + 32, cy + 6, 8, GOLD_MID);
            fillCircle(im, ox + 32, cy + 8, 7, CREAM_HI);
            // Radiant greatsword
            if (f == 2) {
                fillPolygonPoints(im, ox + 47, cy - 6, ox + 43, cy + 20, ox + 51, cy + 20, GOLD_HI);
            } else {
                drawLine(im, ox + 44, cy + 16, ox + 61, cy + 16, GOLD_HI);
                drawLine(im, ox + 44, cy + 17, ox + 60, cy + 17, PURE_WHITE);
            }
            applyLocalOutline(im, ox, 64, 64, OUTLINE);
            fillRect(im, ox + 27, cy + 9, 10, 3, OUTLINE);
            fillRect(im, ox + 28, cy + 10, 8, 2, PURPLE_HI);
        }
        return im;
    }

    static BufferedImage buildSovereignBoss() {
        BufferedImage im = new BufferedImage(256, 64, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < 4; f++) {
            int ox = f * 64;
            if (f == 0) {
                // Frame 0: Ornate pointed Gothic Abyssal Throne + Vaelgor seated imperiously
                fillPolygonPoints(im, ox + 32, 3, ox + 13, 56, ox + 51, 56, PURPLE_DARK);
                fillPolygonPoints(im, ox + 32, 6, ox + 16, 54, ox + 48, 54, OUTLINE_SOFT);
                fillRect(im, ox + 12, 34, 40, 8, GOLD_DARK);
                fillRect(im, ox + 15, 52, 34, 8, GOLD_MID);
                fillEllipse(im, ox + 32, 32, 13, 12, RED_DARK);
                fillEllipse(im, ox + 32, 31, 9, 9, PURPLE_MID);
                fillCircle(im, ox + 32, 19, 7, STEEL_DARK);
                fillPolygonPoints(im, ox + 24, 14, ox + 27, 7, ox + 30, 14, GOLD_HI);
                fillPolygonPoints(im, ox + 30, 14, ox + 32, 5, ox + 34, 14, GOLD_HI);
                fillPolygonPoints(im, ox + 34, 14, ox + 37, 7, ox + 40, 14, GOLD_HI);
                applyLocalOutline(im, ox, 64, 64, OUTLINE);
                setPixel(im, ox + 29, 19, RED_HEART);
                setPixel(im, ox + 35, 19, RED_HEART);
            } else {
                int cy = (f == 3) ? 4 : 6;
                if (f == 3) {
                    for (int w = 0; w < 3; w++) {
                        drawLine(im, ox + 22, cy + 20 + w * 3, ox + 2 + w * 2, cy + 2 + w * 7, w == 0 ? RED_HEART : PURPLE_HI);
                        drawLine(im, ox + 42, cy + 20 + w * 3, ox + 62 - w * 2, cy + 2 + w * 7, w == 0 ? RED_HEART : PURPLE_HI);
                    }
                } else {
                    fillPolygonPoints(im, ox + 32, cy + 16, ox + 12, cy + 52, ox + 52, cy + 52, RED_DARK);
                }
                fillEllipse(im, ox + 24, cy + 44, 5, 10, STEEL_DARK);
                fillEllipse(im, ox + 40, cy + 44, 5, 10, STEEL_DARK);
                fillEllipse(im, ox + 32, cy + 26, 13, 12, OUTLINE_SOFT);
                fillEllipse(im, ox + 32, cy + 24, 10, 7, PURPLE_MID);
                fillEllipse(im, ox + 32, cy + 16, 15, 4, GOLD_MID);
                fillCircle(im, ox + 32, cy + 9, 8, STEEL_MID);
                fillPolygonPoints(im, ox + 23, cy + 3, ox + 27, cy - 2, ox + 31, cy + 3, GOLD_HI);
                fillPolygonPoints(im, ox + 33, cy + 3, ox + 37, cy - 2, ox + 41, cy + 3, GOLD_HI);
                // Abyssal Crescent Runeblade
                if (f == 2) {
                    fillPolygonPoints(im, ox + 48, cy - 4, ox + 43, cy + 24, ox + 53, cy + 24, PURPLE_HI);
                } else {
                    drawLine(im, ox + 44, cy + 18, ox + 61, cy + 15, RED_HEART);
                    drawLine(im, ox + 44, cy + 19, ox + 61, cy + 17, PURPLE_HI);
                }
                applyLocalOutline(im, ox, 64, 64, OUTLINE);
                fillRect(im, ox + 27, cy + 8, 10, 3, OUTLINE);
                setPixel(im, ox + 29, cy + 9, PURE_WHITE);
                setPixel(im, ox + 34, cy + 9, PURE_WHITE);
            }
        }
        return im;
    }

    /**
     * Original pixel-art sprite strip for Winston, The Last Lunar Scholar (256x64, 4 frames x 64x64):
     * 0: Idle knuckle-stance, 1: Knuckle stride, 2: Primal Impact jetpack leap, 3: Tesla discharge / kneeling tending console.
     */
    static BufferedImage buildWinstonBoss() {
        BufferedImage im = new BufferedImage(256, 64, BufferedImage.TYPE_INT_ARGB);
        final int FUR_DK   = 0xFF282230;
        final int FUR_MID  = 0xFF3c3347;
        final int FUR_HI   = 0xFF564a66;
        final int SNOUT    = 0xFF4b4058;
        final int SNOUT_HI = 0xFF685a78;
        final int ARM_WH   = 0xFFdce3ec;
        final int ARM_LT   = 0xFFb0bccb;
        final int ARM_DK   = 0xFF7d8fa6;
        final int SUIT_DK  = 0xFF222229;
        final int CABLE_YL = 0xFFe6b822;
        final int COIL_OLV = 0xFF948228;
        final int EYE_AMB  = 0xFFc4682b;

        int[] bodyBob = {0, -1, -5, 3};
        for (int f = 0; f < 4; f++) {
            int ox = f * 64;
            int dy = bodyBob[f];
            boolean leap = (f == 2);
            boolean kneel = (f == 3);

            // Jetpack thruster flames during Primal Impact leap
            if (leap) {
                fillPolygonPoints(im, ox + 10, 26 + dy, ox + 4, 42, ox + 17, 38, CYAN_LIGHT);
                fillPolygonPoints(im, ox + 11, 28 + dy, ox + 7, 38, ox + 15, 35, PURE_WHITE);
            }

            // Twin angled back lunar thruster fins + yellow cables
            fillPolygonPoints(im, ox + 10, 14 + dy, ox + 24, 16 + dy, ox + 16, 28 + dy, ARM_DK);
            fillPolygonPoints(im, ox + 12, 16 + dy, ox + 22, 17 + dy, ox + 16, 25 + dy, ARM_LT);
            fillRect(im, ox + 20, 14 + dy, 8, 12, SUIT_DK);
            drawLine(im, ox + 22, 12 + dy, ox + 30, 16 + dy, CABLE_YL);

            // Broad armored gorilla torso (dark tactical undersuit + white/slate breastplate)
            fillEllipse(im, ox + 28, 33 + dy, 14, 12, SUIT_DK);
            fillEllipse(im, ox + 31, 35 + dy, 11, 9, ARM_DK);
            fillEllipse(im, ox + 32, 33 + dy, 9, 7, ARM_WH);
            fillRect(im, ox + 27, 41 + dy, 10, 3, COIL_OLV);

            // Back leg + knuckle-support front legs
            int step = (f == 1) ? 3 : 0;
            fillEllipse(im, ox + 22 - step, 49 + (leap ? -4 : 0), 5, 7, FUR_DK);
            fillEllipse(im, ox + 35 + step, 49 + (leap ? -4 : 0), 5, 7, ARM_DK);
            fillRect(im, ox + 19 - step, 55 + (leap ? -4 : 0), 7, 3, ARM_LT);
            fillRect(im, ox + 32 + step, 55 + (leap ? -4 : 0), 7, 3, ARM_WH);

            // Knuckle-walking left support arm (or raised slam fist in frame 2)
            if (leap) {
                fillEllipse(im, ox + 45, 19 + dy, 5, 9, ARM_WH);
                fillCircle(im, ox + 46, 12 + dy, 5, FUR_MID);
            } else {
                int armY = kneel ? 38 : 37;
                fillRect(im, ox + 44, armY + dy, 7, 15 - (kneel ? 2 : 0), ARM_LT);
                fillRect(im, ox + 45, armY + 2 + dy, 5, 9, ARM_WH);
                fillEllipse(im, ox + 47, 54, 6, 4, FUR_DK);
                drawLine(im, ox + 46, 52, ox + 46, 55, CABLE_YL);
                drawLine(im, ox + 49, 52, ox + 49, 55, CABLE_YL);
            }

            // Head silhouette: proud cranial silver crest + dark charcoal-violet gorilla fur & muzzle
            fillEllipse(im, ox + 37, 19 + dy, 10, 10, FUR_DK);
            fillEllipse(im, ox + 38, 18 + dy, 8, 8, FUR_MID);
            fillEllipse(im, ox + 38, 11 + dy, 6, 3, ARM_LT);
            fillRect(im, ox + 35, 9 + dy, 6, 2, ARM_WH);
            fillEllipse(im, ox + 43, 24 + dy, 6, 5, SNOUT);
            fillEllipse(im, ox + 44, 23 + dy, 4, 3, SNOUT_HI);

            // Right armored shoulder pauldron with glowing cyan circular emitter
            fillEllipse(im, ox + 21, 27 + dy, 8, 8, ARM_DK);
            fillEllipse(im, ox + 21, 25 + dy, 6, 6, ARM_WH);
            fillCircle(im, ox + 19, 25 + dy, 3, CYAN_LIGHT);
            setPixel(im, ox + 19, 25 + dy, PURE_WHITE);

            // Right forearm bracing oversized white & charcoal Tesla cannon
            fillRect(im, ox + 14, 34 + dy, 8, 11, ARM_WH);
            fillRect(im, ox + 15, 36 + dy, 5, 7, ARM_LT);

            // Oversized Technological Tesla Energy Cannon along bottom-front
            int gunY = 42 + dy + (kneel ? 1 : 0);
            fillRect(im, ox + 10, gunY, 34, 11, SUIT_DK);
            fillRect(im, ox + 12, gunY + 1, 10, 8, ARM_DK);
            fillRect(im, ox + 22, gunY, 22, 8, ARM_WH);
            fillRect(im, ox + 23, gunY + 4, 13, 4, COIL_OLV); // olive-gold plasma coil window
            fillRect(im, ox + 38, gunY + 2, 6, 3, OUTLINE);
            drawLine(im, ox + 12, gunY + 10, ox + 24, gunY + 11, CABLE_YL);
            if (kneel) {
                // Active cyan Tesla prongs crackling at barrel front
                setPixel(im, ox + 46, gunY + 1, CYAN_HI);
                setPixel(im, ox + 49, gunY + 3, CYAN_LIGHT);
                setPixel(im, ox + 47, gunY + 5, PURE_WHITE);
            }

            applyLocalOutline(im, ox, 64, 64, OUTLINE);

            // Signature rectangular glasses & warm intelligent amber eyes + smile
            fillRect(im, ox + 37, 17 + dy, 11, 4, OUTLINE);
            fillRect(im, ox + 38, 18 + dy, 3, 2, EYE_AMB);
            fillRect(im, ox + 44, 18 + dy, 3, 2, EYE_AMB);
            setPixel(im, ox + 39, 18 + dy, PURE_WHITE);
            setPixel(im, ox + 45, 18 + dy, PURE_WHITE);
            setPixel(im, ox + 42, 22 + dy, OUTLINE);
            setPixel(im, ox + 44, 22 + dy, OUTLINE);
            drawLine(im, ox + 41, 26 + dy, ox + 46, 26 + dy, OUTLINE);
        }
        return im;
    }

    /** Original 128x128 transparent dark-gothic bust portrait for Winston, The Last Lunar Scholar. */
    static BufferedImage buildWinstonPortrait() {
        BufferedImage im = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        final int FUR_DK   = 0xFF282230;
        final int FUR_MID  = 0xFF3c3347;
        final int FUR_HI   = 0xFF5b4e6b;
        final int SNOUT    = 0xFF4b4058;
        final int SNOUT_HI = 0xFF6e5f80;
        final int ARM_WH   = 0xFFdce3ec;
        final int ARM_LT   = 0xFFb0bccb;
        final int ARM_DK   = 0xFF7d8fa6;
        final int SUIT_DK  = 0xFF202028;
        final int CABLE_YL = 0xFFe6b822;
        final int EYE_AMB  = 0xFFc4682b;

        // Back thruster pack & yellow telemetry cabling framing shoulders
        fillRect(im, 20, 62, 16, 46, ARM_DK);
        fillRect(im, 22, 64, 10, 38, ARM_LT);
        fillRect(im, 92, 62, 16, 46, ARM_DK);
        fillRect(im, 96, 64, 10, 38, ARM_LT);
        drawLine(im, 28, 66, 44, 78, CABLE_YL);
        drawLine(im, 100, 66, 84, 78, CABLE_YL);

        // Broad lunar armored bust & breastplate
        fillEllipse(im, 64, 104, 46, 26, SUIT_DK);
        fillEllipse(im, 64, 108, 36, 20, ARM_DK);
        fillEllipse(im, 64, 104, 30, 16, ARM_WH);
        fillCircle(im, 64, 106, 7, CYAN_DARK);
        fillCircle(im, 64, 106, 4, CYAN_LIGHT);
        fillCircle(im, 64, 105, 2, PURE_WHITE);

        // Pauldrons + glowing cyan emitter on left shoulder
        fillEllipse(im, 32, 92, 16, 16, ARM_DK);
        fillEllipse(im, 32, 90, 12, 12, ARM_WH);
        fillCircle(im, 30, 90, 5, CYAN_LIGHT);
        fillCircle(im, 30, 89, 2, PURE_WHITE);
        fillEllipse(im, 96, 92, 16, 16, ARM_DK);
        fillEllipse(im, 96, 90, 12, 12, ARM_WH);

        // Gorilla neck, mane & sculpted head
        fillEllipse(im, 64, 76, 24, 14, FUR_DK);
        fillEllipse(im, 64, 52, 26, 28, FUR_DK);
        fillEllipse(im, 64, 50, 22, 24, FUR_MID);
        fillEllipse(im, 64, 34, 16, 10, FUR_HI);
        // Ears
        fillCircle(im, 38, 52, 6, FUR_DK);
        fillCircle(im, 39, 52, 3, SNOUT);
        fillCircle(im, 90, 52, 6, FUR_DK);
        fillCircle(im, 89, 52, 3, SNOUT);
        // Lunar sensor brow plate
        fillEllipse(im, 64, 27, 14, 5, ARM_LT);
        fillRect(im, 54, 24, 20, 4, ARM_WH);
        // Snout & gentle thoughtful expression
        fillEllipse(im, 64, 61, 16, 12, SNOUT);
        fillEllipse(im, 64, 58, 12, 7, SNOUT_HI);

        applyLocalOutline(im, 0, 128, 128, OUTLINE);

        // Prominent rectangular black-framed scientist glasses with subtle lens sheen & warm eyes
        fillRect(im, 43, 41, 19, 10, OUTLINE);
        fillRect(im, 66, 41, 19, 10, OUTLINE);
        fillRect(im, 62, 44, 4, 3, OUTLINE);
        fillRect(im, 45, 43, 15, 6, 0xFF1b2230);
        fillRect(im, 68, 43, 15, 6, 0xFF1b2230);
        fillRect(im, 49, 44, 7, 4, EYE_AMB);
        fillRect(im, 72, 44, 7, 4, EYE_AMB);
        fillRect(im, 51, 45, 2, 2, PURE_WHITE);
        fillRect(im, 74, 45, 2, 2, PURE_WHITE);
        setPixel(im, 46, 43, CYAN_HI);
        setPixel(im, 69, 43, CYAN_HI);

        // Nostrils & gentle mouth
        fillRect(im, 59, 55, 3, 2, OUTLINE);
        fillRect(im, 66, 55, 3, 2, OUTLINE);
        drawLine(im, 55, 64, 73, 64, OUTLINE);
        setPixel(im, 54, 63, OUTLINE);
        setPixel(im, 74, 63, OUTLINE);
        return im;
    }

    /** Original 128x128 portrait for the Moon Archive holographic recording / Observatory terminal. */
    static BufferedImage buildArchiveRecordingPortrait() {
        BufferedImage im = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        fillRect(im, 32, 92, 64, 24, STEEL_DARK);
        fillRect(im, 36, 94, 56, 18, STEEL_MID);
        fillRect(im, 48, 84, 32, 10, GOLD_MID);
        fillCircle(im, 64, 54, 34, CYAN_DARK);
        fillCircle(im, 64, 54, 28, 0xFF0e2136);
        // Glowing crescent moon + 5 stars inside holo-projection
        fillCircle(im, 60, 52, 13, GOLD_HI);
        fillCircle(im, 66, 50, 11, 0xFF0e2136);
        int[][] stars = {{74, 38}, {82, 48}, {78, 62}, {44, 40}, {46, 66}};
        for (int[] s : stars) {
            drawSparkle(im, s[0], s[1], PURE_WHITE, CYAN_HI);
        }
        applyLocalOutline(im, 0, 128, 128, OUTLINE);
        return im;
    }

    /** Original 32x32 cosmic key item icon for MOON ARCHIVE (crescent moon + starry obsidian sky). */
    static BufferedImage buildMoonArchiveItem() {
        BufferedImage im = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        // Beveled cosmic crystal tablet
        fillRect(im, 5, 4, 22, 24, 0xFF101833);
        fillRect(im, 7, 6, 18, 20, 0xFF17264d);
        drawRect(im, 5, 4, 22, 24, GOLD_MID);
        drawRect(im, 6, 5, 20, 22, CYAN_MID);
        // Starry cosmic horizon + luminous crescent moon + 5 stars
        fillCircle(im, 14, 15, 6, GOLD_HI);
        fillCircle(im, 17, 14, 5, 0xFF17264d);
        setPixel(im, 21, 9, PURE_WHITE);
        setPixel(im, 23, 14, CYAN_HI);
        setPixel(im, 20, 20, GOLD_HI);
        setPixel(im, 9, 9, CYAN_HI);
        setPixel(im, 10, 22, PURE_WHITE);
        applyLocalOutline(im, 0, 32, 32, OUTLINE);
        return im;
    }

    static BufferedImage buildBlinkStalker() {
        BufferedImage im = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);
        int[] bob = {0, -1, 0, 1};
        for (int f = 0; f < 4; f++) {
            int ox = f * 32;
            int dy = bob[f];
            // Fluttering shadow scarf tails & crouched void legs
            drawLine(im, ox + 11, 13 + dy, ox + 4, 11 + dy + (f % 2) * 2, PURPLE_HI);
            drawLine(im, ox + 12, 21 + dy, ox + 9, 29, PURPLE_DARK);
            drawLine(im, ox + 19, 21 + dy, ox + 21, 29, PURPLE_DARK);
            fillPolygonPoints(im, ox + 16, 10 + dy, ox + 7, 25 + dy, ox + 24, 25 + dy, PURPLE_DARK);
            fillEllipse(im, ox + 16, 16 + dy, 5, 6, PURPLE_MID);
            // Pointed void assassin hood
            fillCircle(im, ox + 16, 9 + dy, 5, PURPLE_DARK);
            fillRect(im, ox + 12, 5 + dy, 6, 3, PURPLE_MID);
            // Crossed twin cyan-white phase daggers
            drawLine(im, ox + 21, 16 + dy, ox + 29, 9 + dy, CYAN_LIGHT);
            drawLine(im, ox + 21, 17 + dy, ox + 28, 11 + dy, PURE_WHITE);
            drawLine(im, ox + 5, 19 + dy, ox + 11, 15 + dy, PURPLE_HI);
            applyLocalOutline(im, ox, 32, 32, OUTLINE);
            fillRect(im, ox + 14, 8 + dy, 5, 3, OUTLINE);
            setPixel(im, ox + 15, 9 + dy, CYAN_HI);
            setPixel(im, ox + 18, 9 + dy, CYAN_HI);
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
            // Double scalloped insect/moth blight wings
            for (int d = 3; d <= 12; d++) {
                int yTop = 13 - (int) Math.round((13 - wy) * ((d - 3) / 9.0));
                int span = (d < 8) ? 5 : 3;
                for (int dy = 0; dy < span; dy++) {
                    int c = (dy == 0) ? BAT_WING : ((dy == 1) ? SLIME_MID : BAT_WING_DK);
                    setPixel(im, ox + 15 - d, yTop + dy, c);
                    setPixel(im, ox + 16 + d, yTop + dy, c);
                }
            }
            // Segmented brass & chitin carapace + stinger emitter
            fillEllipse(im, ox + 16, 15, 6, 6, STEEL_MID);
            fillEllipse(im, ox + 16, 13, 4, 3, GOLD_MID);
            fillPolygonPoints(im, ox + 16, 26, ox + 13, 19, ox + 19, 19, SLIME_DARK);
            setPixel(im, ox + 16, 26 + (f % 2), SLIME_HI);
            applyLocalOutline(im, ox, 32, 32, OUTLINE);
            fillCircle(im, ox + 16, 14, 2, SLIME_HI);
        }
        return im;
    }

    static BufferedImage buildAegisSentinel() {
        BufferedImage im = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);
        int[] step = {0, 1, 0, -1};
        for (int f = 0; f < 4; f++) {
            int ox = f * 32;
            int st = step[f];
            drawLine(im, ox + 12, 23, ox + 10 + st, 30, STEEL_DARK);
            drawLine(im, ox + 17, 23, ox + 18 - st, 30, STEEL_MID);
            fillEllipse(im, ox + 14, 17, 6, 6, STEEL_MID);
            fillEllipse(im, ox + 14, 15, 4, 3, GOLD_MID);
            fillCircle(im, ox + 14, 8, 5, STEEL_LIGHT);
            fillEllipse(im, ox + 13, 4, 3, 2, RED_HEART);
            // Arched kite Aegis shield with luminous crystal inlay
            fillEllipse(im, ox + 23, 18, 4, 9, GOLD_DARK);
            fillEllipse(im, ox + 23, 18, 3, 7, CYAN_MID);
            fillRect(im, ox + 22, 13, 2, 10, CYAN_HI);
            fillRect(im, ox + 20, 17, 6, 2, GOLD_HI);
            applyLocalOutline(im, ox, 32, 32, OUTLINE);
            fillRect(im, ox + 12, 8, 5, 2, OUTLINE);
            setPixel(im, ox + 15, 8, CYAN_HI);
        }
        return im;
    }

    // =========================================================================
    // NEW REFERENCE-INSPIRED ENEMIES:
    // Mossback Golem (40x32), Phantom Wisp (32x32), Dusk Raven (32x32), Void Reaper (36x36)
    // =========================================================================
    static BufferedImage buildMossbackGolem() {
        BufferedImage im = new BufferedImage(160, 32, BufferedImage.TYPE_INT_ARGB);
        int[] walkBob = {0, -1, 1, -1};
        for (int f = 0; f < 4; f++) {
            int ox = f * 40;
            int dy = (f >= 2) ? 2 : walkBob[f]; // crouch shell on frames 2..3
            // Stout granite feet
            if (f < 2) {
                int st = (f == 0) ? -2 : 2;
                fillEllipse(im, ox + 13 + st, 28, 4, 3, STONE_DARK);
                fillEllipse(im, ox + 27 - st, 28, 4, 3, STONE_MID);
            }
            // Sculpted obsidian-slate carapace dome
            fillEllipse(im, ox + 20, 19 + dy, 13, 9, STONE_DARK);
            fillEllipse(im, ox + 19, 17 + dy, 11, 7, STONE_MID);
            // Lush overhanging forest moss ridge along shell crest (matching ref tortoise!)
            fillEllipse(im, ox + 20, 12 + dy, 10, 4, 0xFF156b38);
            fillEllipse(im, ox + 19, 11 + dy, 8, 2, 0xFF52f262);
            // Peeking ancient stone head & turquoise eyes
            fillCircle(im, ox + 33, 22 + dy, 4, STONE_MID);
            // Glowing turquoise arcane runes carved across carapace!
            int runeCol = (f == 3) ? PURE_WHITE : 0xFF3ef0d8;
            drawLine(im, ox + 13, 18 + dy, ox + 27, 18 + dy, 0xFF1995b8);
            setPixel(im, ox + 15, 17 + dy, runeCol);
            setPixel(im, ox + 20, 16 + dy, runeCol);
            setPixel(im, ox + 25, 17 + dy, runeCol);
            setPixel(im, ox + 20, 21 + dy, runeCol);
            applyLocalOutline(im, ox, 40, 32, OUTLINE);
            fillRect(im, ox + 34, 21 + dy, 2, 2, runeCol);
        }
        return im;
    }

    static BufferedImage buildPhantomWisp() {
        BufferedImage im = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < 4; f++) {
            int ox = f * 32;
            int sway = (f == 1) ? -2 : (f == 3 ? 2 : 0);
            int bob = (f == 2) ? -2 : (f == 0 ? 1 : 0);
            // Trailing serpentine spirit flame tail
            fillPolygonPoints(im, ox + 16 + sway, 29, ox + 12, 18 + bob, ox + 20, 18 + bob, 0xFF136b5e);
            fillCircle(im, ox + 16 + sway / 2, 23 + bob, 3, 0xFF28b899);
            // Undulating emerald-cyan phantom bulb head
            fillCircle(im, ox + 16, 13 + bob, 7, 0xFF28d4b0);
            fillCircle(im, ox + 16, 12 + bob, 5, 0xFF6fffe3);
            fillPolygonPoints(im, ox + 16 - sway, 3 + bob, ox + 12, 10 + bob, ox + 20, 10 + bob, 0xFF9effec);
            // Floating ambient ember motes
            setPixel(im, ox + 8 + f, 10 + bob, 0xFF9effec);
            setPixel(im, ox + 24 - f, 15 + bob, 0xFF3ef0d8);
            applyLocalOutline(im, ox, 32, 32, OUTLINE);
            // Hollow dark-ink spectral eyes (directly inspired by reference wisp!)
            fillRect(im, ox + 13, 12 + bob, 2, 3, OUTLINE);
            fillRect(im, ox + 18, 12 + bob, 2, 3, OUTLINE);
        }
        return im;
    }

    static BufferedImage buildDuskRaven() {
        BufferedImage im = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);
        int[] wingY = {6, 12, 19, 10};
        for (int f = 0; f < 4; f++) {
            int ox = f * 32;
            int wy = wingY[f];
            // Fanning obsidian wings (full sweep across 4 frames)
            fillPolygonPoints(im, ox + 15, 16, ox + 4, wy, ox + 11, 20, 0xFF1c202e);
            fillPolygonPoints(im, ox + 16, 16, ox + 27, wy + 1, ox + 21, 20, 0xFF282e42);
            drawLine(im, ox + 5, wy + 1, ox + 14, 15, 0xFF536080);
            drawLine(im, ox + 26, wy + 2, ox + 17, 15, 0xFF536080);
            // Sleek aerodynamic crow body, hooked beak & tail feathers
            drawLine(im, ox + 9, 20, ox + 4, 24, 0xFF141824);
            fillEllipse(im, ox + 16, 17, 6, 4, 0xFF181c28);
            fillCircle(im, ox + 20, 13, 4, 0xFF262c3d);
            fillPolygonPoints(im, ox + 24, 12, ox + 29, 14, ox + 24, 15, STONE_HI);
            applyLocalOutline(im, ox, 32, 32, OUTLINE);
            setPixel(im, ox + 22, 12, RED_HEART);
            setPixel(im, ox + 21, 12, PURE_WHITE);
        }
        return im;
    }

    static BufferedImage buildVoidReaper() {
        BufferedImage im = new BufferedImage(144, 36, BufferedImage.TYPE_INT_ARGB);
        int[] bob = {0, -1, -2, -1};
        for (int f = 0; f < 4; f++) {
            int ox = f * 36;
            int dy = bob[f];
            // Dark Seeker-mirror fluttering tattered cloak & shadow striding legs
            fillPolygonPoints(im, ox + 17, 12 + dy, ox + 7, 32, ox + 26, 32, 0xFF12101c);
            fillEllipse(im, ox + 17, 20 + dy, 6, 8, 0xFF261730);
            // Pointed dark Seeker cowl + crimson rim edge
            fillCircle(im, ox + 17, 11 + dy, 6, 0xFF14121f);
            fillPolygonPoints(im, ox + 15, 3 + dy, ox + 12, 10 + dy, ox + 22, 10 + dy, 0xFF3a1d4f);
            // Large sweeping crimson-violet crescent scythe!
            int bladeShift = (f == 2) ? 4 : (f == 3 ? 2 : 0);
            drawLine(im, ox + 23, 30, ox + 27 + bladeShift, 7 + dy, 0xFF423b4f);
            drawLine(im, ox + 24, 30, ox + 28 + bladeShift, 7 + dy, 0xFF7a6e8c);
            fillPolygonPoints(im, ox + 28 + bladeShift, 6 + dy, ox + 18 + bladeShift, 12 + dy, ox + 26 + bladeShift, 15 + dy, RED_HEART);
            drawLine(im, ox + 28 + bladeShift, 6 + dy, ox + 19 + bladeShift, 12 + dy, 0xFFff8fa3);
            applyLocalOutline(im, ox, 36, 36, OUTLINE);
            // Hollow pitch-black face shadow + blazing crimson Seeker eyes!
            fillRect(im, ox + 15, 9 + dy, 7, 5, OUTLINE);
            fillRect(im, ox + 16, 11 + dy, 2, 2, RED_HEART);
            fillRect(im, ox + 20, 11 + dy, 2, 2, RED_HEART);
            setPixel(im, ox + 16, 11 + dy, PURE_WHITE);
            setPixel(im, ox + 20, 11 + dy, PURE_WHITE);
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

    /** 4 new unique enemy sprites matching hero pixel scale, dark 1px outline & 3-tone gothic shading. */
    static BufferedImage buildAbyssalAlchemist() {
        BufferedImage im = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < 4; f++) {
            int ox = f * 32;
            int bob = (f % 2 == 1) ? -1 : 0;
            // Dark tattered alchemist robe
            fillRect(im, ox + 10, 15 + bob, 12, 13, BAT_DARK);
            fillRect(im, ox + 11, 16 + bob, 9, 11, BAT_MID);
            fillRect(im, ox + 10, 26, 4, 4, LEATHER_DARK);
            fillRect(im, ox + 18, 26, 4, 4, LEATHER_DARK);
            // Hood & plague-beak mask with glowing venom-green goggles
            fillRect(im, ox + 10, 5 + bob, 11, 10, BAT_MID);
            fillRect(im, ox + 11, 6 + bob, 8, 4, BAT_LIGHT);
            fillRect(im, ox + 18, 10 + bob, 6, 4, BONE_LIGHT); // plague beak
            fillRect(im, ox + 22, 11 + bob, 3, 2, BONE_MID);
            fillRect(im, ox + 15, 9 + bob, 4, 3, SLIME_HI); // glowing eye lens
            setPixel(im, ox + 16, 10 + bob, PURE_WHITE);
            // Glowing emerald blight flask held forward (lifts on frame 2-3 throw)
            int fy = (f >= 2) ? (10 + bob) : (16 + bob);
            fillCircle(im, ox + 24, fy + 3, 3, SLIME_MID);
            fillCircle(im, ox + 24, fy + 2, 2, SLIME_HI);
            fillRect(im, ox + 23, fy - 1, 2, 2, BONE_HI);
            applyLocalOutline(im, ox, 32, 32, OUTLINE);
        }
        return im;
    }

    static BufferedImage buildClockworkHound() {
        BufferedImage im = new BufferedImage(144, 32, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < 4; f++) {
            int ox = f * 36;
            int stride = (f == 0) ? -3 : (f == 1 ? 2 : (f == 2 ? 3 : -2));
            int bob = (f % 2 == 0) ? 0 : -1;
            // Armored brass & dark-iron hound torso
            fillRect(im, ox + 8, 14 + bob, 18, 9, STEEL_DARK);
            fillRect(im, ox + 9, 15 + bob, 16, 6, GOLD_DARK);
            fillRect(im, ox + 10, 14 + bob, 14, 3, GOLD_MID);
            fillRect(im, ox + 14, 16 + bob, 5, 4, GOLD_HI); // exposed clockwork gear core
            // Mechanical legs
            fillRect(im, ox + 9 + stride, 22, 3, 8, STEEL_MID);
            fillRect(im, ox + 13 - stride, 22, 3, 8, STEEL_DARK);
            fillRect(im, ox + 21 - stride, 22, 3, 8, STEEL_MID);
            fillRect(im, ox + 24 + stride, 22, 3, 8, STEEL_DARK);
            // Snarling steel head, crimson eye & spiked chain collar
            fillRect(im, ox + 24, 10 + bob, 8, 7, STEEL_MID);
            fillRect(im, ox + 29, 13 + bob, 4, 4, STEEL_HI);
            fillRect(im, ox + 27, 11 + bob, 3, 2, RED_HEART);
            setPixel(im, ox + 28, 11 + bob, PURE_WHITE);
            fillRect(im, ox + 22, 12 + bob, 3, 7, GOLD_HI); // chain tether collar
            // Whipping chain tail
            fillRect(im, ox + 4, 13 + bob + (f % 2), 5, 2, STEEL_HI);
            applyLocalOutline(im, ox, 36, 32, OUTLINE);
        }
        return im;
    }

    static BufferedImage buildGargoyleBomber() {
        BufferedImage im = new BufferedImage(144, 32, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < 4; f++) {
            int ox = f * 36;
            int wingY = (f == 0) ? 4 : (f == 1 ? 8 : (f == 2 ? 12 : 7));
            int bob = (f == 2) ? 2 : 0;
            // Sweeping stone-charcoal bat wings
            fillRect(im, ox + 3, wingY, 12, 7, STONE_DARK);
            fillRect(im, ox + 5, wingY + 1, 9, 4, STONE_MID);
            fillRect(im, ox + 21, wingY, 12, 7, STONE_DARK);
            fillRect(im, ox + 22, wingY + 1, 9, 4, STONE_MID);
            // Muscular carved gothic stone body & claws
            fillRect(im, ox + 13, 12 + bob, 10, 12, STONE_MID);
            fillRect(im, ox + 14, 13 + bob, 6, 8, STONE_LIGHT);
            fillRect(im, ox + 13, 24 + bob, 3, 5, STONE_DARK);
            fillRect(im, ox + 20, 24 + bob, 3, 5, STONE_DARK);
            // Horned gargoyle head + blazing amber eyes
            fillRect(im, ox + 14, 6 + bob, 8, 7, STONE_LIGHT);
            fillRect(im, ox + 12, 3 + bob, 3, 4, STONE_HI);
            fillRect(im, ox + 21, 3 + bob, 3, 4, STONE_HI);
            fillRect(im, ox + 15, 9 + bob, 2, 2, FIRE_HI);
            fillRect(im, ox + 19, 9 + bob, 2, 2, FIRE_HI);
            applyLocalOutline(im, ox, 36, 32, OUTLINE);
        }
        return im;
    }

    static BufferedImage buildCursedWeaver() {
        BufferedImage im = new BufferedImage(128, 32, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < 4; f++) {
            int ox = f * 32;
            int bob = (f == 1 || f == 2) ? -2 : 0;
            // Levitating tattered abyssal shroud
            fillRect(im, ox + 10, 13 + bob, 12, 14, PURPLE_DARK);
            fillRect(im, ox + 11, 14 + bob, 10, 11, PURPLE_MID);
            fillRect(im, ox + 13, 15 + bob, 6, 9, GOLD_MID);
            // Deep pointed void hood + glowing cyan eyes
            fillRect(im, ox + 11, 4 + bob, 10, 10, PURPLE_DARK);
            fillRect(im, ox + 12, 5 + bob, 8, 4, PURPLE_LIGHT);
            fillRect(im, ox + 13, 9 + bob, 2, 2, CYAN_HI);
            fillRect(im, ox + 17, 9 + bob, 2, 2, CYAN_HI);
            // Orbiting arcane sigils flanking robes
            int sx = (f % 2 == 0) ? 5 : 6;
            fillRect(im, ox + sx, 12 + bob + (f % 2) * 3, 3, 3, CYAN_HI);
            fillRect(im, ox + 28 - sx, 16 + bob - (f % 2) * 3, 3, 3, PURPLE_HI);
            applyLocalOutline(im, ox, 32, 32, OUTLINE);
        }
        return im;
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
        generateAll(root, true);
        System.out.println("All Dungreed assets generated successfully in " + root.toAbsolutePath());
    }
}
