package world;

import audio.SoundManager;
import combat.DamageNumber;
import combat.Weapon;
import config.GameConfig;
import entities.*;
import rendering.Animation;
import rendering.FontManager;
import rendering.Renderer;
import rendering.SpriteManager;
import utilities.Constants;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Chamber across Eldoria's Stage 0 (Tutorial) + Stages 1..8 (40 rooms total):
 * - Sequential wave spawning with portal telegraphs
 * - Outdoor open horizons (Stages 0, 1, 2, 3, 7) vs physical underground/citadel walls (Stages 4, 5, 6, 8)
 * - Stage 5 standable metallic pipes + RED warning damaging steam vents & clean WHITE updraft steam vents
 * - Stage 6 Scalding Cisterns boiling water pools
 * - Stage 7 Sunlit Courtyard + centered Grand Castle Entrance Door
 * - Stage 8 Inner Citadel (Entrance Hall, Vertical Library, Banquet Hall + Corridor, Throne Room)
 * - Post-Stage Talkable NPCs on cleared final rooms of Stages 1, 3, 4, 5, 6, and 7
 */
public final class Room {
    public enum Type {
        STAGE_0_TUTORIAL,
        STAGE_1_OUTSKIRTS,
        STAGE_2_WEEPING_WOODS,
        STAGE_3_OAKHAVEN,
        STAGE_4_SUNKEN_THRESHOLD,
        STAGE_5_BRASS_FOUNDRY,
        STAGE_6_SCALDING_CISTERNS,
        STAGE_7_SUNLIT_COURTYARD,
        STAGE_8_INNER_CITADEL
    }

    private static final Font FONT_CONTINUE = FontManager.bold(15f);
    private static final Font FONT_WAVE = FontManager.bold(12f);
    private static final Font FONT_TUT = FontManager.bold(12f);

    private static final BasicStroke STROKE_2 = new BasicStroke(2f);
    private static final BasicStroke STROKE_3 = new BasicStroke(3f);
    private static final BasicStroke STROKE_6 = new BasicStroke(6f);

    private static final Color COL_WATER_DEEP = new Color(14, 78, 108, 225);
    private static final Color COL_WATER_GLOW = new Color(255, 118, 36, 110);
    private static final Color COL_WATER_CREST = new Color(140, 240, 255, 190);
    private static final Color COL_WATER_BUBBLE = new Color(255, 220, 175, 165);
    private static final Color COL_TUT_BG = new Color(14, 12, 22, 195);
    private static final Color COL_GOLD = new Color(0xfabc2a);
    private static final Color COL_GREEN = new Color(0x62db58);
    private static final Color COL_CYAN = new Color(0x96f2ff);
    private static final Color COL_YELLOW_HI = new Color(0xffea78);
    private static final Color COL_MID_SHADE_OUTDOOR = new Color(0, 0, 0, 24);
    private static final Color COL_MID_SHADE_DUNGEON = new Color(0, 0, 0, 50);

    private static final class AmbientDot {
        double x, y, vx, vy, phase;
        int size;
    }

    private final int id;
    private final int stageNumber;
    private final int roomNumber;
    private final Type type;
    private final String title;
    private final int tier;
    private final String biomeId;
    private final SpriteManager sprites;
    private final TileMap map;

    private final List<Enemy> enemies = new ArrayList<>();
    private final List<List<Enemy>> waves = new ArrayList<>();
    private int currentWaveIndex = 0;
    private boolean awaitingWaveSpawn = false;
    private double waveTelegraphTimer = 0.0;

    private final List<BuildingStructure> structures = new ArrayList<>();
    private final List<Rectangle> structurePlatforms = new ArrayList<>();
    private final List<SteamVent> steamVents = new ArrayList<>();
    private final List<int[]> boilingPoolColSpans = new ArrayList<>();
    private final List<NPC> npcs = new ArrayList<>();
    private final List<Animation> torches = new ArrayList<>();
    private final List<int[]> torchCoords = new ArrayList<>();
    private final List<AmbientDot> ambientDots = new ArrayList<>();

    private Chest chest;
    private NPC merchantNpc;
    private NPC postStageNpc;
    private boolean postStageNpcSpawned = false;
    private final List<TrainingDummy> trainingDummies = new ArrayList<>();
    private TrainingTurret trainingTurret;
    private JuggernautEnemy stageBoss;
    private FinalCitadelBossEnemy finalBoss;
    private CourtyardBossEnemy courtyardBoss;
    private BuildingStructure grandCastleDoor;
    private double princessIsoldeX = -1, princessIsoldeY = -1;
    private boolean princessRescued = false;

    // Stage 0 Tutorial Milestone Tracking
    private boolean tutMoveDashDone = false;
    private boolean tutSwitchStrikeDone = false;
    private boolean tutParryDone = false;
    private boolean tutSignatureDone = false;

    private boolean cleared;
    private double clearBannerTimer;
    private double animTime;
    private boolean fullnessTicked;
    private boolean pendingClearFullness;

    // Offscreen caches & reusable scratch buffers (created lazily when entering room, released on exit)
    private final GameConfig.BiomeDef biomeDef;
    private final Color cachedAmbientOverlayCol;
    private final Color cachedOuterGlowCol;
    private final Color cachedInnerGlowCol;
    private final Color cachedDotCol;
    private BufferedImage skyCache;
    private BufferedImage parallaxStripFar;
    private BufferedImage parallaxStripNear;
    private BufferedImage biomeFarLayer;
    private BufferedImage biomeNearLayer;
    private final Rectangle waterBoxCache = new Rectangle();
    private final Rectangle rightExitZoneCache = new Rectangle();
    private final Rectangle grandDoorZoneCache = new Rectangle();
    private final int[] polyX4 = new int[4];
    private final int[] polyY4 = new int[4];
    private final int[] polyX7 = new int[7];
    private final int[] polyY7 = new int[7];
    private final int[] vineX3 = new int[3];
    private final int[] vineY3 = new int[3];

    public Room(int id, int stageNumber, int roomNumber, Type type, String title,
                SpriteManager sprites, Renderer renderer, int cols, int rows, int tier, String biomeId) {
        this.id = id;
        this.stageNumber = stageNumber;
        this.roomNumber = roomNumber;
        this.type = type;
        this.title = title;
        this.tier = tier;
        this.biomeId = biomeId;
        this.sprites = sprites;
        this.map = new TileMap(sprites, cols, rows);

        this.biomeDef = sprites.getConfig().getBiome(biomeId);
        if (this.biomeDef != null) {
            this.map.setTileset(this.biomeDef.tilesetId);
        }
        this.cachedAmbientOverlayCol = (biomeDef != null && biomeDef.ambientAlpha > 0)
                ? new Color(biomeDef.ambientColor.getRed(), biomeDef.ambientColor.getGreen(),
                biomeDef.ambientColor.getBlue(), biomeDef.ambientAlpha)
                : null;
        Color lightCol = (biomeDef != null) ? biomeDef.torchColor : new Color(0xffa63b);
        this.cachedOuterGlowCol = new Color(lightCol.getRed(), lightCol.getGreen(), lightCol.getBlue(), 24);
        this.cachedInnerGlowCol = new Color(lightCol.getRed(), lightCol.getGreen(), lightCol.getBlue(), 38);
        this.cachedDotCol = new Color(lightCol.getRed(), lightCol.getGreen(), lightCol.getBlue(), 150);

        buildStageLayout(sprites, renderer);
        initAmbientParticles();
    }

    public void releaseCaches() {
        skyCache = null;
        parallaxStripFar = null;
        parallaxStripNear = null;
        biomeFarLayer = null;
        biomeNearLayer = null;
        map.releaseCaches();
        for (BuildingStructure s : structures) {
            s.releaseCache();
        }
    }

    public boolean isOutdoor() {
        return type == Type.STAGE_0_TUTORIAL
                || type == Type.STAGE_1_OUTSKIRTS
                || type == Type.STAGE_2_WEEPING_WOODS
                || type == Type.STAGE_3_OAKHAVEN
                || type == Type.STAGE_7_SUNLIT_COURTYARD;
    }

    public boolean isTutorialRoom() {
        return type == Type.STAGE_0_TUTORIAL;
    }

    public boolean isMerchantSanctuary() {
        return (stageNumber == 3 && roomNumber == 3)
                || (stageNumber == 5 && roomNumber == 3)
                || (stageNumber == 7 && roomNumber == 3);
    }

    public boolean isFinalBossRoom() {
        return stageNumber == 8 && roomNumber == 4;
    }

    public boolean isStageEndRoom() {
        return (stageNumber >= 1 && stageNumber <= 7 && roomNumber == 5) || isFinalBossRoom();
    }

    public boolean isFinalRoom() {
        return isFinalBossRoom();
    }

    public boolean isStage7BossRoom() {
        return stageNumber == 7 && roomNumber == 5;
    }

    private void buildStageLayout(SpriteManager sprites, Renderer renderer) {
        int cols = map.getCols();
        int rows = map.getRows();
        int t = Constants.TILE;
        int floorRow = rows - 2;
        int floorY = floorRow * t;
        boolean outdoor = isOutdoor();

        // 1. Background fill
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (outdoor) {
                    if (r >= rows - 2) map.setBackground(c, r, TileMap.BG_WALL);
                } else {
                    if (c % 10 == 5) map.setBackground(c, r, TileMap.BG_PILLAR);
                    else map.setBackground(c, r, TileMap.BG_WALL);
                }
            }
        }

        // 2. Ground tiles everywhere first
        for (int c = 0; c < cols; c++) {
            map.setForeground(c, rows - 2, TileMap.FLOOR);
            map.setForeground(c, rows - 1, TileMap.COBBLE);
        }

        // 3. Underground & Citadel Walls (Stages 4, 5, 6, 8); Outdoor Stages 0..3 & 7 remain open horizon
        if (!outdoor) {
            for (int c = 0; c < cols; c++) {
                int ceilDepth = (stageNumber == 8 && roomNumber == 3 && c >= 34) ? 5 : 2;
                for (int r = 0; r < ceilDepth; r++) {
                    map.setForeground(c, r, TileMap.WALL);
                }
            }
            for (int r = 0; r < rows; r++) {
                map.setForeground(0, r, TileMap.WALL);
                map.setForeground(1, r, TileMap.WALL);
                if (!isFinalBossRoom() && (r >= rows - 5 && r <= rows - 3)) {
                    continue;
                }
                map.setForeground(cols - 1, r, TileMap.WALL);
                map.setForeground(cols - 2, r, TileMap.WALL);
            }
        }

        // 4. Per-stage non-blocky structures, platforms, steam vents, boiling pools & chests
        buildRoomStructuresAndTerrain(sprites, cols, rows, t, floorY);

        // 5. Tutorial OR Merchant Sanctuary OR Combat Waves
        if (type == Type.STAGE_0_TUTORIAL) {
            cleared = true;
        } else if (isMerchantSanctuary()) {
            addStructure(new BuildingStructure(BuildingStructure.Kind.MERCHANT_OUTPOST, 22 * t, floorY));
            merchantNpc = NPC.createVorn(sprites, 24 * t, floorY - 28);
            npcs.add(merchantNpc);
            map.setDecoration(19, rows - 3, TileMap.DECOR_SIGN);
            map.setDecoration(29, rows - 3, TileMap.DECOR_CRATE);
            if (stageNumber == 3) {
                chest = new Chest(sprites, 33 * t, floorY - 32, Weapon.createFireStaff());
            } else if (stageNumber == 5) {
                chest = new Chest(sprites, 33 * t, floorY - 32, Weapon.createConsecratedHalberd());
            } else {
                chest = new Chest(sprites, 33 * t, floorY - 32, Weapon.createAbyssalPiercer());
            }
            cleared = true;
        } else {
            buildRoomWaves(sprites, renderer, cols, floorY, t);
            if (!waves.isEmpty()) {
                currentWaveIndex = 0;
                awaitingWaveSpawn = true;
                waveTelegraphTimer = isFinalBossRoom() ? 0.15 : 0.65;
            } else {
                cleared = true;
            }
        }
    }

    private void buildRoomStructuresAndTerrain(SpriteManager sprites, int cols, int rows, int t, int floorY) {
        int midC = cols / 2;
        if (type == Type.STAGE_0_TUTORIAL) {
            addStructure(new BuildingStructure(BuildingStructure.Kind.OUTSKIRTS_COTTAGE, 3 * t, floorY));
            addStructure(new BuildingStructure(BuildingStructure.Kind.WATCHTOWER_BARN, 26 * t, floorY));
            addStructure(new BuildingStructure(BuildingStructure.Kind.RANGER_SHRINE, 55 * t, floorY));

            for (int c = 12; c <= 16; c++) map.setForeground(c, 12, TileMap.WOOD_PLATFORM);
            for (int c = 33; c <= 37; c++) map.setForeground(c, 11, TileMap.WOOD_PLATFORM);
            for (int c = 43; c <= 46; c++) map.setForeground(c, 11, TileMap.WOOD_PLATFORM);

            map.setDecoration(9, rows - 3, TileMap.DECOR_SIGN);
            map.setDecoration(18, rows - 3, TileMap.DECOR_BUSH);
            map.setDecoration(31, rows - 3, TileMap.DECOR_CRATE);
            map.setDecoration(48, rows - 3, TileMap.DECOR_SIGN);

            trainingDummies.add(new TrainingDummy(sprites, 21 * t, floorY - 32));
            trainingDummies.add(new TrainingDummy(sprites, 50 * t, floorY - 32));
            trainingTurret = new TrainingTurret(sprites, 40 * t, floorY - 28);
            return;
        }
        if (type == Type.STAGE_1_OUTSKIRTS) {
            if (roomNumber == 1) {
                addStructure(new BuildingStructure(BuildingStructure.Kind.OUTSKIRTS_COTTAGE, 4 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.BURNING_WAGON, 17 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.WATCHTOWER_BARN, 27 * t, floorY));
            } else if (roomNumber == 5) {
                addStructure(new BuildingStructure(BuildingStructure.Kind.WATCHTOWER_BARN, 5 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.BURNING_WAGON, 20 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.OUTSKIRTS_COTTAGE, (cols - 15) * t, floorY));
            } else if (roomNumber % 2 == 0) {
                addStructure(new BuildingStructure(BuildingStructure.Kind.WATCHTOWER_BARN, 7 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.OUTSKIRTS_COTTAGE, (midC + 2) * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.BURNING_WAGON, (cols - 12) * t, floorY));
            } else {
                addStructure(new BuildingStructure(BuildingStructure.Kind.BURNING_WAGON, 8 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.OUTSKIRTS_COTTAGE, (midC - 3) * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.WATCHTOWER_BARN, (cols - 13) * t, floorY));
            }
            for (int c = 13; c <= 16; c++) map.setForeground(c, 12, TileMap.WOOD_PLATFORM);
            for (int c = midC + 5; c <= midC + 9; c++) {
                if (c < cols - 3) map.setForeground(c, 11, TileMap.WOOD_PLATFORM);
            }
            map.setDecoration(4, rows - 3, TileMap.DECOR_BUSH);
            map.setDecoration(15, rows - 3, TileMap.DECOR_SIGN);
            map.setDecoration(cols - 8, rows - 3, TileMap.DECOR_CRATE);
            if (roomNumber == 3) {
                chest = new Chest(sprites, (midC + 7) * t, 10 * t, Weapon.createAetherMachinePistol());
            }
        } else if (type == Type.STAGE_2_WEEPING_WOODS) {
            addStructure(new BuildingStructure(BuildingStructure.Kind.RANGER_SHRINE, (roomNumber == 1 ? 4 : 8) * t, floorY));
            addStructure(new BuildingStructure(BuildingStructure.Kind.WEEPING_TREE, 15 * t, floorY));
            addStructure(new BuildingStructure(BuildingStructure.Kind.WEEPING_TREE, (cols - 14) * t, floorY));
            int pRowA = (roomNumber % 2 == 0) ? 10 : 11;
            int pRowB = (roomNumber % 2 == 0) ? 11 : 9;
            for (int c = 19; c <= 23; c++) map.setForeground(c, pRowA, TileMap.WOOD_PLATFORM);
            for (int c = midC + 3; c <= midC + 7; c++) {
                if (c < cols - 4) map.setForeground(c, pRowB, TileMap.WOOD_PLATFORM);
            }
            map.setDecoration(9, rows - 3, TileMap.DECOR_CRYSTAL_A);
            map.setDecoration(cols - 10, rows - 3, TileMap.DECOR_CRYSTAL_B);
            if (roomNumber == 4) {
                chest = new Chest(sprites, (midC + 5) * t, (pRowB - 1) * t, Weapon.createFrostWand());
            }
        } else if (type == Type.STAGE_3_OAKHAVEN) {
            if (roomNumber == 3) {
                addStructure(new BuildingStructure(BuildingStructure.Kind.RUINED_HOUSE, 4 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.BURNING_WAGON, 13 * t, floorY));
            } else {
                addStructure(new BuildingStructure(BuildingStructure.Kind.RUINED_HOUSE, 5 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.COLLAPSED_BELL_TOWER, midC * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.BURNING_WAGON, (cols - 11) * t, floorY));
                for (int c = 12; c <= 16; c++) map.setForeground(c, 12, TileMap.WOOD_PLATFORM);
                for (int c = midC + 5; c <= midC + 8; c++) {
                    if (c < cols - 4) map.setForeground(c, 10, TileMap.WOOD_PLATFORM);
                }
                if (roomNumber == 2) {
                    chest = new Chest(sprites, (midC + 6) * t, 9 * t, Weapon.createShadowDaggers());
                }
            }
        } else if (type == Type.STAGE_4_SUNKEN_THRESHOLD) {
            addStructure(new BuildingStructure(BuildingStructure.Kind.OBSIDIAN_GATEHOUSE, 5 * t, floorY));
            addStructure(new BuildingStructure(BuildingStructure.Kind.RUNIC_MONOLITH, (midC - 2) * t, floorY));
            addStructure(new BuildingStructure(BuildingStructure.Kind.RUNIC_MONOLITH, (cols - 10) * t, floorY));
            if (roomNumber == 3 || roomNumber == 4) {
                int c0 = midC - 5;
                int c1 = midC + 5;
                for (int c = c0; c <= c1; c++) map.setForeground(c, rows - 3, TileMap.SPIKES);
                for (int c = c0; c <= c0 + 3; c++) map.setForeground(c, 11, TileMap.FLOOR);
                for (int c = midC - 1; c <= midC + 2; c++) map.setForeground(c, 9, TileMap.WOOD_PLATFORM);
                for (int c = c1 - 3; c <= c1; c++) map.setForeground(c, 11, TileMap.FLOOR);
                if (roomNumber == 4) {
                    chest = new Chest(sprites, midC * t, 8 * t, Weapon.createArbalest());
                }
            } else {
                for (int c = 14; c <= 18; c++) map.setForeground(c, 11, TileMap.WOOD_PLATFORM);
                for (int c = midC + 3; c <= midC + 7; c++) map.setForeground(c, 10, TileMap.WOOD_PLATFORM);
            }
            for (int c = 10; c <= cols - 8; c += 10) {
                map.setDecoration(c, 2, TileMap.DECOR_CHAIN_TOP);
                map.setDecoration(c, 3, TileMap.DECOR_CHAIN_END);
                addTorch(sprites, c, 5);
            }
            map.setDecoration(14, rows - 3, TileMap.DECOR_CRYSTAL_A);
        } else if (type == Type.STAGE_5_BRASS_FOUNDRY) {
            // Overhaul: wider molten-brass gaps, standable horizontal & angled metallic pipes,
            // clean WHITE updraft steam vents, and pulsing RED telegraphed damaging steam vents!
            addStructure(new BuildingStructure(BuildingStructure.Kind.ARCANE_BOILER, 5 * t, floorY));
            if (roomNumber == 3) {
                addStructure(new BuildingStructure(BuildingStructure.Kind.FOUNDRY_GANTRY, 13 * t, floorY));
            } else if (roomNumber == 5) {
                // Overlord Vulkar Boss Arena with wide chasm + climbing pipes + updraft & red pipe joint vent
                for (int c = 13; c <= 23; c++) map.setForeground(c, rows - 3, TileMap.SPIKES);
                addStructure(new BuildingStructure(BuildingStructure.Kind.FOUNDRY_PIPE_ANGLED, 13 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.FOUNDRY_PIPE_HORIZONTAL, 21 * t, floorY - 102));
                addStructure(new BuildingStructure(BuildingStructure.Kind.FOUNDRY_PIPE_HORIZONTAL, 34 * t, floorY - 134));
                steamVents.add(new SteamVent(SteamVent.Kind.SAFE_UPDRAFT, 12 * t, floorY, 175, 0.0));
                steamVents.add(new SteamVent(SteamVent.Kind.SAFE_UPDRAFT, 31 * t, floorY, 195, 0.5));
                steamVents.add(new SteamVent(SteamVent.Kind.DAMAGING_RED, 24 * t, floorY - 102, 115, 0.4));
                steamVents.add(new SteamVent(SteamVent.Kind.DAMAGING_RED, 39 * t, floorY - 134, 115, 1.8));
            } else {
                // Wide platforming chasms across Brass Foundry walkways
                int chasm1End = Math.min(cols - 16, 23);
                for (int c = 13; c <= chasm1End; c++) map.setForeground(c, rows - 3, TileMap.SPIKES);
                addStructure(new BuildingStructure(BuildingStructure.Kind.FOUNDRY_PIPE_ANGLED, 12 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.FOUNDRY_PIPE_HORIZONTAL, 19 * t, floorY - 102));
                addStructure(new BuildingStructure(BuildingStructure.Kind.FOUNDRY_PIPE_ANGLED_REV, 26 * t, floorY));

                // Safe white updraft vent launching up onto pipe network & across gap (NO red warning!)
                steamVents.add(new SteamVent(SteamVent.Kind.SAFE_UPDRAFT, 11 * t + 16, floorY, 175, 0.0));
                steamVents.add(new SteamVent(SteamVent.Kind.SAFE_UPDRAFT, (cols - 11) * t, floorY, 175, 0.4));
                // Localized RED telegraphed damaging steam bursts at specific pipe joints
                steamVents.add(new SteamVent(SteamVent.Kind.DAMAGING_RED, 22 * t, floorY - 102, 112, 0.2));
                steamVents.add(new SteamVent(SteamVent.Kind.DAMAGING_RED, (cols - 15) * t, floorY, 128, 1.5));

                if (cols >= 48) {
                    addStructure(new BuildingStructure(BuildingStructure.Kind.FOUNDRY_PIPE_HORIZONTAL, (cols - 14) * t, floorY - 116));
                }
                if (roomNumber == 1) {
                    chest = new Chest(sprites, 21 * t, floorY - 134, Weapon.createGreatsword());
                }
            }
            for (int c = 8; c <= cols - 6; c += 10) {
                addTorch(sprites, c, 6);
            }
        } else if (type == Type.STAGE_6_SCALDING_CISTERNS) {
            // Boiling water channels along the bottom of every cistern room + aqueduct bridges above
            if (roomNumber == 5) {
                carveBoilingPool(13, 21, rows, t);
                carveBoilingPool(31, 39, rows, t);
                addStructure(new BuildingStructure(BuildingStructure.Kind.CISTERN_AQUEDUCT, 14 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.CISTERN_AQUEDUCT, 32 * t, floorY));
                for (int c = 23; c <= 29; c++) map.setForeground(c, 10, TileMap.WOOD_PLATFORM);
            } else {
                int p1a = 12, p1b = Math.min(21, midC - 2);
                int p2a = midC + 3, p2b = Math.min(cols - 9, midC + 12);
                carveBoilingPool(p1a, p1b, rows, t);
                carveBoilingPool(p2a, p2b, rows, t);
                addStructure(new BuildingStructure(BuildingStructure.Kind.CISTERN_AQUEDUCT, (p1a + 1) * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.CISTERN_AQUEDUCT, (p2a + 1) * t, floorY));
                for (int c = midC - 2; c <= midC + 2; c++) map.setForeground(c, 10, TileMap.WOOD_PLATFORM);
                if (roomNumber == 2) {
                    chest = new Chest(sprites, midC * t, 9 * t, Weapon.createScattergun());
                }
            }
            for (int c = 7; c <= cols - 6; c += 9) {
                addTorch(sprites, c, 5);
            }
        } else if (type == Type.STAGE_7_SUNLIT_COURTYARD) {
            // Peaceful garden visuals: sandstone arches, carved stairs, ivied colonnades, golden torches
            if (roomNumber == 3) {
                addStructure(new BuildingStructure(BuildingStructure.Kind.IVY_COLONNADE, 6 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.COURTYARD_ARCH_BRIDGE, 13 * t, floorY));
            } else if (roomNumber == 5) {
                // Stage 7 Final Room: Massive Grand Castle Entrance Door centered in the middle!
                int doorX = (midC - 3) * t;
                grandCastleDoor = new BuildingStructure(BuildingStructure.Kind.GRAND_CASTLE_DOOR, doorX, floorY);
                addStructure(grandCastleDoor);
                addStructure(new BuildingStructure(BuildingStructure.Kind.IVY_COLONNADE, 6 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.IVY_COLONNADE, (cols - 12) * t, floorY));
                for (int c = 14; c <= 19; c++) map.setForeground(c, 11, TileMap.WOOD_PLATFORM);
                for (int c = cols - 19; c <= cols - 14; c++) map.setForeground(c, 11, TileMap.WOOD_PLATFORM);
            } else {
                addStructure(new BuildingStructure(BuildingStructure.Kind.IVY_COLONNADE, 5 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.COURTYARD_ARCH_BRIDGE, (midC - 4) * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.COURTYARD_STAIRCASE, (cols - 13) * t, floorY));
                for (int c = 12; c <= 16; c++) map.setForeground(c, 11, TileMap.WOOD_PLATFORM);
                if (roomNumber == 4) {
                    chest = new Chest(sprites, (midC - 1) * t, floorY - 124, Weapon.createSunBroadsword());
                }
            }
            map.setDecoration(4, rows - 3, TileMap.DECOR_BUSH);
            map.setDecoration(cols - 5, rows - 3, TileMap.DECOR_BUSH);
        } else if (type == Type.STAGE_8_INNER_CITADEL) {
            if (roomNumber == 1) {
                // Room 8-1: The Grand Entrance Hall (sweeping central staircase + upper marble balconies)
                addStructure(new BuildingStructure(BuildingStructure.Kind.CITADEL_STAIRCASE, (midC - 6) * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.CITADEL_STAIRCASE, (midC + 2) * t, floorY));
                for (int c = 8; c <= 14; c++) map.setForeground(c, 10, TileMap.WOOD_PLATFORM);
                for (int c = cols - 15; c <= cols - 9; c++) map.setForeground(c, 10, TileMap.WOOD_PLATFORM);
            } else if (roomNumber == 2) {
                // Room 8-2: The Royal Library & Study (tall vertical bookshelves, chandelier tiers & floor traps)
                addStructure(new BuildingStructure(BuildingStructure.Kind.LIBRARY_BOOKSHELF, 9 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.LIBRARY_BOOKSHELF, 22 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.LIBRARY_BOOKSHELF, 35 * t, floorY));
                for (int c = 15; c <= 20; c++) map.setForeground(c, rows - 3, TileMap.SPIKES);
                for (int c = 28; c <= 33; c++) map.setForeground(c, rows - 3, TileMap.SPIKES);
                steamVents.add(new SteamVent(SteamVent.Kind.DAMAGING_RED, 18 * t, floorY - 104, 120, 0.3));
                steamVents.add(new SteamVent(SteamVent.Kind.DAMAGING_RED, 31 * t, floorY - 156, 120, 1.5));
                for (int c = 15; c <= 20; c++) map.setForeground(c, rows - 6, TileMap.WOOD_PLATFORM);
                for (int c = 28; c <= 33; c++) map.setForeground(c, rows - 8, TileMap.WOOD_PLATFORM);
                chest = new Chest(sprites, 24 * t, floorY - 260, Weapon.createEnforcerRifle());
            } else if (roomNumber == 3) {
                // Room 8-3: First half = Grand Dining Hall (Banquet tables); Second half = Long Atmospheric Corridor
                addStructure(new BuildingStructure(BuildingStructure.Kind.BANQUET_TABLE, 8 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.BANQUET_TABLE, 20 * t, floorY));
                for (int c = 12; c <= 18; c++) map.setForeground(c, 10, TileMap.WOOD_PLATFORM);
                for (int c = 35; c <= cols - 4; c += 6) {
                    map.setDecoration(c, 5, TileMap.DECOR_CHAIN_TOP);
                    map.setDecoration(c, 6, TileMap.DECOR_CHAIN_END);
                }
            } else if (roomNumber == 4) {
                // Room 8-4: The Royal Throne Room (Princess Isolde + Sovereign Vaelgor on Throne Dais!)
                addStructure(new BuildingStructure(BuildingStructure.Kind.ROYAL_THRONE_DAIS, 39 * t, floorY));
                for (int c = 11; c <= 17; c++) map.setForeground(c, 11, TileMap.WOOD_PLATFORM);
                for (int c = 25; c <= 31; c++) map.setForeground(c, 10, TileMap.WOOD_PLATFORM);
                princessIsoldeX = 35 * t;
                princessIsoldeY = floorY - 32;
            }
            for (int c = 7; c <= cols - 6; c += 9) {
                addTorch(sprites, c, (roomNumber == 3 && c >= 34) ? 8 : 5);
            }
        }
    }

    private void carveBoilingPool(int startCol, int endCol, int rows, int t) {
        int s = Math.max(3, startCol);
        int e = Math.min(map.getCols() - 4, endCol);
        if (s > e) return;
        for (int c = s; c <= e; c++) {
            map.setForeground(c, rows - 2, TileMap.EMPTY);
            map.setForeground(c, rows - 1, TileMap.COBBLE);
        }
        boilingPoolColSpans.add(new int[]{s * t, (e + 1) * t, (rows - 2) * t});
    }

    private void buildRoomWaves(SpriteManager sprites, Renderer renderer, int cols, int floorY, int t) {
        int minX = 16 * t;
        int maxX = Math.max(24 * t, (cols - 6) * t);
        int midX = (minX + maxX) / 2;
        double hpMult = 1.0 + Math.max(0, stageNumber - 1) * 0.25;

        // Major Boss Schedule: End of Stages 1, 3, 5, 6, 7 & 2-Phase Final Boss in Stage 8-4!
        if (stageNumber == 1 && roomNumber == 5) {
            List<Enemy> w1 = new ArrayList<>();
            w1.add(new HuskEnemy(sprites, 24 * t, floorY - 28));
            w1.add(new StrayEnemy(sprites, 34 * t, 6 * t));
            waves.add(w1);

            List<Enemy> w2 = new ArrayList<>();
            w2.add(new BossEnemy(sprites, renderer, 40 * t, floorY - 56));
            waves.add(w2);
            return;
        }
        if (stageNumber == 3 && roomNumber == 5) {
            List<Enemy> w1 = new ArrayList<>();
            w1.add(new AegisSentinelEnemy(sprites, 24 * t, floorY - 30));
            w1.add(new BlinkStalkerEnemy(sprites, 34 * t, floorY - 28));
            for (Enemy e : w1) e.scaleHealth(hpMult);
            waves.add(w1);

            List<Enemy> w2 = new ArrayList<>();
            w2.add(new Tier2BossEnemy(sprites, renderer, 40 * t, floorY - 58));
            waves.add(w2);
            return;
        }
        if (stageNumber == 5 && roomNumber == 5) {
            List<Enemy> w1 = new ArrayList<>();
            w1.add(new AegisSentinelEnemy(sprites, 27 * t, floorY - 30));
            w1.add(new BlightDroneEnemy(sprites, 32 * t, 6 * t));
            w1.add(new BlinkStalkerEnemy(sprites, 38 * t, floorY - 28));
            for (Enemy e : w1) e.scaleHealth(hpMult);
            waves.add(w1);

            List<Enemy> w2 = new ArrayList<>();
            stageBoss = new JuggernautEnemy(sprites, renderer, 44 * t, floorY - 58, true);
            w2.add(stageBoss);
            Enemy esc = new BlightDroneEnemy(sprites, 28 * t, 5 * t);
            esc.scaleHealth(hpMult);
            w2.add(esc);
            waves.add(w2);
            return;
        }
        if (stageNumber == 6 && roomNumber == 5) {
            List<Enemy> w1 = new ArrayList<>();
            w1.add(new AegisSentinelEnemy(sprites, 25 * t, floorY - 30));
            w1.add(new BlightDroneEnemy(sprites, 34 * t, 6 * t));
            for (Enemy e : w1) e.scaleHealth(hpMult);
            waves.add(w1);

            List<Enemy> w2 = new ArrayList<>();
            w2.add(new CisternBossEnemy(sprites, renderer, 44 * t, floorY - 58));
            waves.add(w2);
            return;
        }
        if (stageNumber == 7 && roomNumber == 5) {
            List<Enemy> w1 = new ArrayList<>();
            courtyardBoss = new CourtyardBossEnemy(sprites, renderer, (cols / 2 + 5) * t, floorY - 58);
            w1.add(courtyardBoss);
            w1.add(new SeraphConstructEnemy(sprites, 22 * t, 5 * t));
            waves.add(w1);
            return;
        }
        if (isFinalBossRoom()) {
            List<Enemy> w1 = new ArrayList<>();
            // Seated imperiously atop the Royal Throne Dais!
            finalBoss = new FinalCitadelBossEnemy(sprites, renderer, 42 * t, floorY - 108);
            w1.add(finalBoss);
            waves.add(w1);
            return;
        }

        int numWaves = (stageNumber >= 3 && roomNumber >= 3) ? 3 : 2;
        for (int w = 0; w < numWaves; w++) {
            List<Enemy> wave = new ArrayList<>();
            if (stageNumber == 1) {
                wave.add(new SlimeEnemy(sprites, (w == 0 ? minX : midX) + 32, floorY - 20));
                wave.add(new HuskEnemy(sprites, midX + (w * 72), floorY - 28));
                if (w > 0 || roomNumber >= 2) wave.add(new StrayEnemy(sprites, maxX - 60, 6 * t));
                if (w == numWaves - 1 && roomNumber >= 3) wave.add(new BlightDroneEnemy(sprites, midX - 40, 5 * t));
            } else if (stageNumber == 2) {
                wave.add(new HuskEnemy(sprites, minX + 48, floorY - 28));
                wave.add(new BlightDroneEnemy(sprites, midX, 5 * t));
                if (roomNumber >= 2 && w > 0) wave.add(new BlinkStalkerEnemy(sprites, maxX - 80, floorY - 28));
                else wave.add(new StrayEnemy(sprites, maxX - 70, 5 * t));
                if (w > 0 || roomNumber >= 4) wave.add(new SkeletonEnemy(sprites, maxX - 58, floorY - 28));
            } else if (stageNumber == 3) {
                wave.add(new AegisSentinelEnemy(sprites, minX + 64, floorY - 30));
                wave.add(new BlinkStalkerEnemy(sprites, midX, floorY - 28));
                wave.add(new StrayEnemy(sprites, maxX - 80, 6 * t));
                if (roomNumber == 4 && w == numWaves - 1) {
                    stageBoss = new JuggernautEnemy(sprites, renderer, maxX - 96, floorY - 58, false);
                    wave.add(stageBoss);
                } else if (w > 0) {
                    wave.add(new BlightDroneEnemy(sprites, midX + 55, 5 * t));
                }
            } else if (stageNumber == 4) {
                wave.add(new AegisSentinelEnemy(sprites, minX + 68, floorY - 30));
                wave.add(new BlinkStalkerEnemy(sprites, midX - 30, floorY - 28));
                wave.add(new BlightDroneEnemy(sprites, midX + 40, 5 * t));
                wave.add(new MageEnemy(sprites, maxX - 110, 6 * t));
            } else if (stageNumber == 5) {
                wave.add(new AegisSentinelEnemy(sprites, 25 * t, floorY - 30));
                wave.add(new BlinkStalkerEnemy(sprites, (cols - 9) * t, floorY - 28));
                wave.add(new BlightDroneEnemy(sprites, midX, 5 * t));
                wave.add(new MageEnemy(sprites, (cols - 12) * t, 6 * t));
            } else if (stageNumber == 6) {
                // Spawn ground foes on aqueducts or solid piers rather than inside boiling pools
                wave.add(new AegisSentinelEnemy(sprites, 16 * t, floorY - 134));
                wave.add(new BlinkStalkerEnemy(sprites, midX, floorY - 140));
                wave.add(new BlightDroneEnemy(sprites, midX + 60, 5 * t));
                wave.add(new StrayEnemy(sprites, maxX - 80, 5 * t));
            } else if (stageNumber == 7) {
                // Deceptively serene Sunlit Courtyard: extremely difficult gilded & seraphic enemies
                wave.add(new GildedSentinelEnemy(sprites, minX + 60, floorY - 30));
                wave.add(new GildedSentinelEnemy(sprites, midX + 40, floorY - 30));
                wave.add(new SeraphConstructEnemy(sprites, midX - 20, 5 * t));
                wave.add(new SeraphConstructEnemy(sprites, maxX - 90, 5 * t));
                if (w > 0) wave.add(new GildedSentinelEnemy(sprites, maxX - 75, floorY - 30));
            } else if (stageNumber == 8) {
                if (roomNumber == 1) {
                    // Grand Entrance Hall: ground + flying mix
                    wave.add(new GildedSentinelEnemy(sprites, 22 * t, floorY - 30));
                    wave.add(new BlinkStalkerEnemy(sprites, midX + 60, floorY - 28));
                    wave.add(new SeraphConstructEnemy(sprites, midX, 5 * t));
                    wave.add(new BlightDroneEnemy(sprites, maxX - 90, 6 * t));
                } else if (roomNumber == 2) {
                    // Royal Library & Study: vertical platforming ambushers
                    wave.add(new SeraphConstructEnemy(sprites, 16 * t, 6 * t));
                    wave.add(new MageEnemy(sprites, 24 * t, floorY - 185));
                    wave.add(new GildedSentinelEnemy(sprites, 38 * t, floorY - 258));
                    wave.add(new BlinkStalkerEnemy(sprites, 37 * t, floorY - 30));
                } else {
                    // Room 8-3 Banquet Hall & Corridor
                    wave.add(new GildedSentinelEnemy(sprites, 14 * t, floorY - 88));
                    wave.add(new AegisSentinelEnemy(sprites, 24 * t, floorY - 88));
                    wave.add(new SeraphConstructEnemy(sprites, 28 * t, 5 * t));
                    wave.add(new GildedSentinelEnemy(sprites, 44 * t, floorY - 30));
                }
            }

            for (Enemy e : wave) {
                if (!(e instanceof JuggernautEnemy && ((JuggernautEnemy) e).isBossMode())
                        && !(e instanceof GildedSentinelEnemy)
                        && !(e instanceof SeraphConstructEnemy)) {
                    e.scaleHealth(hpMult);
                }
            }
            waves.add(wave);
        }
    }

    public boolean isTouchingBoilingWater(Rectangle playerBounds) {
        for (int[] pool : boilingPoolColSpans) {
            waterBoxCache.setBounds(pool[0], pool[2] + 8, pool[1] - pool[0], 48);
            if (playerBounds.intersects(waterBoxCache)) return true;
        }
        return false;
    }

    public void updateEnvironmentHazards(double dt, Player player, List<Particle> particles, List<DamageNumber> damageNumbers) {
        for (SteamVent v : steamVents) {
            v.update(dt);
            v.affectPlayer(player, sprites, particles, damageNumbers);
        }
        if (player != null && !player.isDead() && isTouchingBoilingWater(player.getBounds())) {
            player.bounceFromBoilingWater(particles, damageNumbers);
        }
    }

    public void spawnPostStageNpcIfNeeded() {
        if (postStageNpcSpawned || !isStageEndRoom()) return;
        if (stageNumber >= 1 && stageNumber <= 8) {
            postStageNpcSpawned = true;
            int t = Constants.TILE;
            int floorY = (map.getRows() - 2) * t;
            double nx;
            if (isFinalBossRoom()) {
                nx = (princessIsoldeX > 0) ? princessIsoldeX : (35 * t);
            } else if (isStage7BossRoom()) {
                nx = 11 * t;
            } else {
                nx = (map.getCols() - 10) * t;
            }
            postStageNpc = NPC.createPostStageNpc(sprites, stageNumber, nx, floorY - 28);
            npcs.add(postStageNpc);
        }
    }

    /** Developer [TEST] Skip Room helper: clears all remaining waves immediately. */
    public void forceClearAllWavesForSkip() {
        waves.clear();
        enemies.clear();
        awaitingWaveSpawn = false;
        waveTelegraphTimer = 0;
        cleared = true;
        clearBannerTimer = 2.0;
        if (isStage7BossRoom() && grandCastleDoor != null) {
            grandCastleDoor.setDoorOpenProgress(1.0);
        }
        if (isFinalBossRoom()) {
            princessRescued = true;
        }
        spawnPostStageNpcIfNeeded();
    }

    private void addStructure(BuildingStructure s) {
        structures.add(s);
        structurePlatforms.addAll(s.getPlatforms());
    }

    private void addTorch(SpriteManager sprites, int col, int row) {
        Animation torch = new Animation(sprites.sprite("torch"), 0.12, true);
        torch.update(Math.random());
        torches.add(torch);
        torchCoords.add(new int[]{col, row});
    }

    private void initAmbientParticles() {
        Random r = new Random(id * 97L + 17L);
        int w = map.getPixelWidth();
        int h = map.getPixelHeight();
        for (int i = 0; i < 28; i++) {
            AmbientDot d = new AmbientDot();
            d.x = r.nextDouble() * w;
            d.y = r.nextDouble() * (h - 48);
            d.vx = (r.nextDouble() - 0.5) * 24;
            d.vy = -8 - r.nextDouble() * 14;
            d.phase = r.nextDouble() * Math.PI * 2;
            d.size = r.nextBoolean() ? 3 : 2;
            ambientDots.add(d);
        }
    }

    public boolean pollClearFullnessTrigger() {
        if (pendingClearFullness && !fullnessTicked) {
            pendingClearFullness = false;
            fullnessTicked = true;
            return true;
        }
        return false;
    }

    public boolean consumeFirstEntryFullnessTrigger() {
        if (cleared && !fullnessTicked) {
            fullnessTicked = true;
            return true;
        }
        return false;
    }

    public void update(double dt) {
        animTime += dt;
        for (Animation a : torches) a.update(dt);
        if (chest != null) chest.update(dt);

        int maxW = map.getPixelWidth();
        int maxH = map.getPixelHeight() - 48;
        for (AmbientDot d : ambientDots) {
            d.phase += dt * 3.0;
            d.x += (d.vx + Math.sin(d.phase) * 14.0) * dt;
            d.y += d.vy * dt;
            if (d.y < 8) d.y = maxH;
            if (d.x < 16) d.x = maxW - 24;
            if (d.x > maxW - 16) d.x = 24;
        }

        if (!cleared) {
            if (awaitingWaveSpawn) {
                waveTelegraphTimer -= dt;
                if (waveTelegraphTimer <= 0) {
                    awaitingWaveSpawn = false;
                    if (currentWaveIndex < waves.size()) {
                        enemies.addAll(waves.get(currentWaveIndex));
                        if (!isFinalBossRoom()) {
                            SoundManager.play(SoundManager.Sound.WAVE_SPAWN);
                        }
                    }
                }
            } else {
                boolean allDead = true;
                for (Enemy e : enemies) {
                    if (!e.isDead()) {
                        allDead = false;
                        break;
                    }
                }
                if (allDead) {
                    if (currentWaveIndex + 1 < waves.size()) {
                        currentWaveIndex++;
                        awaitingWaveSpawn = true;
                        waveTelegraphTimer = 0.85;
                        SoundManager.play(SoundManager.Sound.WAVE_SPAWN);
                    } else {
                        cleared = true;
                        clearBannerTimer = 2.6;
                        if (isFinalBossRoom()) {
                            princessRescued = true;
                        }
                        if (!fullnessTicked) {
                            pendingClearFullness = true;
                        }
                        spawnPostStageNpcIfNeeded();
                        SoundManager.play(SoundManager.Sound.ROOM_CLEAR);
                    }
                }
            }
        } else if (clearBannerTimer > 0) {
            clearBannerTimer -= dt;
        }
    }

    public void render(Graphics2D g, int camX, int camY, double playerX, double playerY) {
        // 1. Sky + Seamless Cached Parallax
        renderParallax(g, biomeDef, camX);

        // 2. Background Tiles & Specialty Backdrop Atmosphere
        map.renderBackground(g, camX, camY);
        renderStageBackdropDetails(g, camX, camY);

        // 3. Non-Blocky Architectural Structures (Pipes, Aqueducts, Bridges, Colonnades, Grand Door, Library, Throne)
        for (BuildingStructure s : structures) {
            s.render(g, camX, camY, animTime);
        }

        // 4. Torches
        int t = Constants.TILE;
        for (int i = 0; i < torches.size(); i++) {
            int[] pos = torchCoords.get(i);
            int tx = pos[0] * t - camX;
            if (tx < -48 || tx > Constants.VIEW_W + 48) continue;
            BufferedImage tf = torches.get(i).frame();
            int ox = (tf.getWidth() - t) / 2;
            int oy = (tf.getHeight() - t) / 2;
            g.drawImage(tf, tx - ox, pos[1] * t - camY - oy, null);
        }

        // 5. Chest, Tutorial Dummies & Turret, NPCs & Princess Isolde (8-4)
        if (chest != null) chest.render(g, camX, camY, playerX, playerY);
        for (TrainingDummy d : trainingDummies) {
            d.render(g, camX, camY);
        }
        if (trainingTurret != null) {
            trainingTurret.render(g, camX, camY);
        }
        for (NPC npc : npcs) {
            npc.update(Constants.DT, playerX);
            npc.render(g, camX, camY);
        }
        renderPrincessIsoldeCage(g, camX, camY);

        // 6. Foreground Tiles, Steam Vents, Boiling Water & Decorations
        map.renderForeground(g, camX, camY);
        map.renderDecorations(g, camX, camY);
        renderBoilingPools(g, camX, camY);
        for (SteamVent vent : steamVents) {
            vent.render(g, camX, camY, animTime);
        }

        // 7. Tutorial Prompts, Wave Telegraphs, Atmosphere & Exit Beacon / Grand Door Prompt
        renderTutorialPrompts(g, camX, camY);
        renderWaveTelegraphs(g, camX, camY);
        renderAtmosphere(g, biomeDef, camX, camY);
        renderExitBeacon(g, camX, camY);
    }

    private void renderBoilingPools(Graphics2D g, int camX, int camY) {
        for (int[] pool : boilingPoolColSpans) {
            int x0 = pool[0] - camX;
            int w = pool[1] - pool[0];
            int y0 = pool[2] - camY + 6;
            if (x0 + w < -20 || x0 > Constants.VIEW_W + 20) continue;

            g.setColor(COL_WATER_DEEP);
            g.fillRect(x0, y0, w, 30);
            g.setColor(COL_WATER_GLOW);
            g.fillRect(x0, y0 + 12, w, 18);

            // Cresting boiling waves & bubbling steam pop on surface
            g.setColor(COL_WATER_CREST);
            for (int bx = 8; bx < w - 8; bx += 22) {
                int waveOff = (int) Math.round(Math.sin(animTime * 8.0 + bx * 0.2) * 3.0);
                g.fillOval(x0 + bx, y0 - 2 + waveOff, 14, 5);
                if (((int) (animTime * 6 + bx)) % 3 == 0) {
                    int bRise = (int) ((animTime * 28 + bx) % 24);
                    g.setColor(COL_WATER_BUBBLE);
                    g.fillOval(x0 + bx + 4, y0 - 6 - bRise, 7, 7);
                    g.setColor(COL_WATER_CREST);
                }
            }
        }
    }

    private void renderTutorialPrompts(Graphics2D g, int camX, int camY) {
        if (type != Type.STAGE_0_TUTORIAL) return;
        int t = Constants.TILE;
        int baseY = (map.getRows() - 6) * t - camY;
        String[] titles = {
                "1. MOVEMENT & DASH",
                "2. WEAPONS & CONSUMABLES",
                "3. MELEE PARRY REFLECT",
                "4. CLASS SIGNATURE",
                "5. BEGIN DESCENT"
        };
        String[] hints = {
                "[A/D] Move  [SPACE] Jump x2  [SHIFT/RMB] Dash",
                "[1/2/Q] Melee & Ranged  |  [3/4] Potions  |  [LMB] Attack",
                "Hold MELEE Slot [1] -> [F] Parry Turret Shot!",
                "[C / MMB] Activate Signature (Scholar can Hold!)",
                "Walk Right into Light Beam to Enter Stage 1 ->"
        };
        int[] worldXs = {8 * t, 21 * t, 35 * t, 50 * t, 64 * t};
        boolean[] done = {tutMoveDashDone, tutSwitchStrikeDone, tutParryDone, tutSignatureDone, false};

        g.setFont(FONT_TUT);
        for (int i = 0; i < titles.length; i++) {
            int cx = worldXs[i] - camX;
            if (cx < -220 || cx > Constants.VIEW_W + 220) continue;
            int wBox = Math.max(g.getFontMetrics().stringWidth(titles[i]), g.getFontMetrics().stringWidth(hints[i])) + 20;
            int bx = cx - wBox / 2;
            int by = (i == 2) ? baseY - 34 : baseY;
            g.setColor(new Color(14, 12, 22, 195));
            g.fillRoundRect(bx, by, wBox, 40, 6, 6);
            g.setColor(done[i] ? new Color(0x62db58) : new Color(0xfabc2a));
            g.drawRoundRect(bx, by, wBox, 40, 6, 6);

            String hdr = done[i] ? titles[i] + "  [DONE]" : titles[i];
            g.setColor(done[i] ? new Color(0x62db58) : new Color(0xfabc2a));
            g.drawString(hdr, bx + 10, by + 16);
            g.setColor(Color.WHITE);
            g.drawString(hints[i], bx + 10, by + 32);
        }
    }

    private void renderWaveTelegraphs(Graphics2D g, int camX, int camY) {
        if (!awaitingWaveSpawn || currentWaveIndex >= waves.size() || isFinalBossRoom()) return;
        double pulse = 0.55 + 0.45 * Math.sin(animTime * 16.0);
        int beamAlpha = (int) (135 * pulse);
        int floorY = (map.getRows() - 2) * Constants.TILE - camY;
        Stroke oldS = g.getStroke();

        for (Enemy pending : waves.get(currentWaveIndex)) {
            int cx = (int) Math.round(pending.getCenterX() - camX);
            int cy = (int) Math.round(pending.getY() + pending.getHeight() - camY);
            if (cx < -40 || cx > Constants.VIEW_W + 40) continue;

            boolean boss = (pending.getBossBarTitle() != null);
            Color col = boss ? new Color(255, 70, 50, beamAlpha) : new Color(58, 214, 242, beamAlpha);
            g.setColor(col);
            g.fillRect(cx - 8, Math.max(0, cy - 110), 16, Math.min(110, floorY));
            g.setColor(boss ? Color.ORANGE : new Color(200, 248, 255, 210));
            g.setStroke(STROKE_2);
            int rad = (int) (14 + 6 * pulse);
            g.drawOval(cx - rad, cy - 6, rad * 2, 12);
        }
        g.setFont(FONT_WAVE);
        String msg = "WAVE " + (currentWaveIndex + 1) + " / " + waves.size() + " INCOMING";
        int mw = g.getFontMetrics().stringWidth(msg);
        g.setColor(new Color(0, 0, 0, 175));
        g.fillRoundRect(Constants.VIEW_W / 2 - mw / 2 - 12, 108, mw + 24, 22, 6, 6);
        g.setColor(COL_CYAN);
        g.drawString(msg, Constants.VIEW_W / 2 - mw / 2, 123);
        g.setStroke(oldS);
    }

    private void renderStageBackdropDetails(Graphics2D g, int camX, int camY) {
        Stroke oldS = g.getStroke();
        if (type == Type.STAGE_0_TUTORIAL || type == Type.STAGE_1_OUTSKIRTS || type == Type.STAGE_7_SUNLIT_COURTYARD) {
            g.setColor(type == Type.STAGE_7_SUNLIT_COURTYARD ? new Color(255, 245, 200, 32) : new Color(255, 240, 175, 26));
            polyY4[0] = 0; polyY4[1] = 0; polyY4[2] = Constants.VIEW_H; polyY4[3] = Constants.VIEW_H;
            for (int i = 0; i < 4; i++) {
                int sx = (i * 340 - (int) (camX * 0.35)) % (Constants.VIEW_W + 260) - 80;
                polyX4[0] = sx; polyX4[1] = sx + 74; polyX4[2] = sx + 190; polyX4[3] = sx + 116;
                g.fillPolygon(polyX4, polyY4, 4);
            }
        } else if (type == Type.STAGE_2_WEEPING_WOODS) {
            g.setColor(new Color(145, 245, 210, 22));
            polyY4[0] = 0; polyY4[1] = 0; polyY4[2] = Constants.VIEW_H; polyY4[3] = Constants.VIEW_H;
            for (int i = 0; i < 4; i++) {
                int sx = (i * 320 - (int) (camX * 0.30)) % (Constants.VIEW_W + 260) - 60;
                polyX4[0] = sx; polyX4[1] = sx + 60; polyX4[2] = sx + 165; polyX4[3] = sx + 105;
                g.fillPolygon(polyX4, polyY4, 4);
            }
            g.setColor(new Color(26, 54, 38));
            g.setStroke(STROKE_3);
            for (int vx = 140; vx < map.getPixelWidth() - 100; vx += 170) {
                int x = vx - camX;
                if (x < -40 || x > Constants.VIEW_W + 40) continue;
                int sway = (int) Math.round(Math.sin(animTime * 1.8 + vx) * 8);
                int len = 76 + (vx % 45);
                vineX3[0] = x; vineX3[1] = x + sway / 3; vineX3[2] = x + sway;
                vineY3[0] = 0; vineY3[1] = len / 2;      vineY3[2] = len;
                g.drawPolyline(vineX3, vineY3, 3);
            }
        } else if (type == Type.STAGE_3_OAKHAVEN) {
            g.setColor(new Color(42, 34, 40, 75));
            for (int i = 0; i < 6; i++) {
                int sx = ((i * 230) - (int) (camX * 0.35)) % (Constants.VIEW_W + 180);
                if (sx < -60) sx += Constants.VIEW_W + 120;
                int yOff = (int) ((animTime * 18 + i * 33) % 140);
                g.fillOval(sx - 24, 340 - yOff, 48, 36);
                g.fillOval(sx - 12, 300 - yOff, 36, 28);
            }
        } else if (type == Type.STAGE_4_SUNKEN_THRESHOLD || type == Type.STAGE_6_SCALDING_CISTERNS) {
            Color wfCol = type == Type.STAGE_6_SCALDING_CISTERNS
                    ? new Color(110, 210, 235, 95)
                    : new Color(32, 130, 175, 95);
            Color foamCol = new Color(195, 248, 255, 135);
            int maxRowY = (map.getRows() - 2) * Constants.TILE;
            int foamY = (int) ((animTime * 140) % 48);
            for (int wxWorld = 280; wxWorld < map.getPixelWidth() - 220; wxWorld += 440) {
                int wx = wxWorld - camX;
                if (wx < -80 || wx > Constants.VIEW_W + 80) continue;
                g.setColor(wfCol);
                g.fillRect(wx, 64, 36, maxRowY - 64);
                g.setColor(foamCol);
                for (int fy = 70 + foamY; fy < maxRowY - 12; fy += 48) {
                    g.fillRect(wx + 6, fy, 4, 16);
                    g.fillRect(wx + 24, fy + 10, 4, 14);
                }
            }
        } else if (type == Type.STAGE_5_BRASS_FOUNDRY) {
            drawGear(g, 360 - camX, 200 - camY, 58, animTime * 0.75);
            drawGear(g, 466 - camX, 242 - camY, 40, -animTime * 1.15);
            drawGear(g, 1140 - camX, 185 - camY, 68, animTime * 0.6);
            drawGear(g, 1490 - camX, 210 - camY, 54, -animTime * 0.9);
            if (roomNumber != 3) {
                int lavaX = 13 * Constants.TILE - camX;
                int lavaY = 14 * Constants.TILE + 12 - camY;
                g.setColor(new Color(255, 140, 30, 145));
                g.fillRect(lavaX, lavaY, 11 * Constants.TILE, 24);
            }
        } else if (type == Type.STAGE_8_INNER_CITADEL) {
            Color winCol = new Color(0x6e1836);
            Color beamCol = new Color(210, 80, 120, 26);
            polyY4[2] = Constants.VIEW_H;
            polyY4[3] = Constants.VIEW_H;
            for (int wx = 190; wx < map.getPixelWidth() - 160; wx += 290) {
                int x = wx - camX;
                if (x < -120 || x > Constants.VIEW_W + 80) continue;
                int wy = (roomNumber == 3 && wx > 34 * Constants.TILE) ? 170 - camY : 86 - camY;
                g.setColor(winCol);
                g.fillArc(x, wy, 48, 48, 0, 180);
                g.fillRect(x, wy + 24, 48, 68);
                g.setColor(beamCol);
                polyX4[0] = x;      polyX4[1] = x + 48; polyX4[2] = x + 112; polyX4[3] = x + 40;
                polyY4[0] = wy + 92; polyY4[1] = wy + 92;
                g.fillPolygon(polyX4, polyY4, 4);
            }
        }
        g.setStroke(oldS);
    }

    private void drawGear(Graphics2D g, int cx, int cy, int r, double rot) {
        if (cx + r + 12 < 0 || cx - r - 12 > Constants.VIEW_W) return;
        g.setColor(new Color(0x4a3519));
        g.fillOval(cx - r, cy - r, r * 2, r * 2);
        g.setColor(new Color(0x6e5025));
        g.setStroke(STROKE_6);
        for (int i = 0; i < 8; i++) {
            double a = rot + i * Math.PI / 4.0;
            int tx = cx + (int) Math.round(Math.cos(a) * (r + 8));
            int ty = cy + (int) Math.round(Math.sin(a) * (r + 8));
            g.drawLine(cx, cy, tx, ty);
        }
        g.setColor(new Color(0x161218));
        g.fillOval(cx - r / 3, cy - r / 3, (r * 2) / 3, (r * 2) / 3);
    }

    private void renderPrincessIsoldeCage(Graphics2D g, int camX, int camY) {
        if (princessIsoldeX < 0) return;
        if (postStageNpc != null && postStageNpc.getRole() == NPC.Role.STAGE8_PRINCESS_ISOLDE) {
            return;
        }
        int rx = (int) Math.round(princessIsoldeX - camX);
        int ry = (int) Math.round(princessIsoldeY - camY);

        BufferedImage[] frames = sprites.sprite("princess_isolde");
        int f = ((int) (animTime * 4.0)) % Math.max(1, frames.length);
        g.drawImage(frames[f], rx, ry, 32, 32, null);

        if (!princessRescued) {
            g.setColor(new Color(0x4a5468));
            for (int bx = rx - 8; bx <= rx + 40; bx += 8) {
                g.fillRect(bx, ry - 14, 3, 46);
            }
            g.drawRect(rx - 10, ry - 14, 52, 46);
        }
    }

    private void renderExitBeacon(Graphics2D g, int camX, int camY) {
        if (!cleared || isFinalBossRoom()) return;

        // Stage 7-5 transitions via the centered Grand Castle Entrance Door!
        if (isStage7BossRoom() && grandCastleDoor != null) {
            if (grandCastleDoor.getDoorOpenProgress() < 0.85) return;
            Rectangle entry = getGrandCastleDoorEntryZone();
            int cx = (int) entry.getCenterX() - camX;
            int cy = entry.y - camY - 26 + (int) Math.round(Math.sin(animTime * 5.0) * 4.0);
            g.setFont(FONT_CONTINUE);
            String label = "[E] ENTER CITADEL";
            int lw = g.getFontMetrics().stringWidth(label);
            int lx = Math.max(8, Math.min(Constants.VIEW_W - lw - 8, cx - lw / 2));
            g.setColor(Color.BLACK);
            g.drawString(label, lx + 1, cy + 1);
            g.setColor(COL_YELLOW_HI);
            g.drawString(label, lx, cy);
            return;
        }

        int edgeWorldX = map.getPixelWidth() - 68;
        int sx = edgeWorldX - camX;
        int floorY = (map.getRows() - 2) * Constants.TILE - camY;

        double pulse = 0.72 + 0.28 * Math.sin(animTime * 4.5);
        g.setColor(new Color(255, 232, 130, (int) (45 * pulse)));
        g.fillRect(sx - 10, 0, 74, floorY);
        g.setColor(new Color(255, 244, 185, (int) (80 * pulse)));
        g.fillRect(sx + 8, 0, 38, floorY);
        g.setColor(new Color(255, 255, 235, (int) (130 * pulse)));
        g.fillRect(sx + 20, 0, 14, floorY);

        int bobX = (int) Math.round(Math.sin(animTime * 5.0) * 5.0);
        int ay = floorY - 96;
        int ax = Math.min(Constants.VIEW_W - 26, sx + 26 + bobX);

        g.setFont(FONT_CONTINUE);
        String label = "CONTINUE";
        int lw = g.getFontMetrics().stringWidth(label);
        int lx = Math.max(8, Math.min(Constants.VIEW_W - lw - 10, sx + 24 - lw / 2));
        g.setColor(Color.BLACK);
        g.drawString(label, lx + 1, ay - 22 + 1);
        g.setColor(COL_YELLOW_HI);
        g.drawString(label, lx, ay - 22);

        polyX7[0] = ax - 14; polyX7[1] = ax + 4;  polyX7[2] = ax + 4;  polyX7[3] = ax + 18;
        polyX7[4] = ax + 4;  polyX7[5] = ax + 4;  polyX7[6] = ax - 14;
        polyY7[0] = ay - 6;  polyY7[1] = ay - 6;  polyY7[2] = ay - 13; polyY7[3] = ay;
        polyY7[4] = ay + 13; polyY7[5] = ay + 6;  polyY7[6] = ay + 6;
        g.setColor(COL_GOLD);
        g.fillPolygon(polyX7, polyY7, 7);
        g.setColor(Color.BLACK);
        g.drawPolygon(polyX7, polyY7, 7);
    }

    private void renderParallax(Graphics2D g, GameConfig.BiomeDef biome, int camX) {
        if (skyCache == null) {
            buildParallaxCaches(biome);
        }
        g.drawImage(skyCache, 0, 0, null);

        if (type == Type.STAGE_3_OAKHAVEN) {
            drawWrappedStrip(g, parallaxStripFar, camX, 0.10);
            drawWrappedStrip(g, parallaxStripNear, camX, 0.20);
            return;
        }
        if (type == Type.STAGE_7_SUNLIT_COURTYARD) {
            drawWrappedStrip(g, parallaxStripFar, camX, 0.06);
            drawWrappedStrip(g, parallaxStripNear, camX, 0.16);
            return;
        }
        if (parallaxStripFar != null) {
            drawWrappedStrip(g, parallaxStripFar, camX, 0.06);
        }

        if (biome != null && biomeFarLayer != null && biomeNearLayer != null) {
            drawWrappedStrip(g, biomeFarLayer, camX, biome.parallaxFar);

            int midOff = -((int) Math.round(camX * ((biome.parallaxFar + biome.parallaxNear) * 0.55)) % Constants.VIEW_W);
            if (midOff > 0) midOff -= Constants.VIEW_W;
            g.setColor(isOutdoor() ? COL_MID_SHADE_OUTDOOR : COL_MID_SHADE_DUNGEON);
            for (int rep = 0; rep <= 1; rep++) {
                for (int mx = 80; mx < Constants.VIEW_W; mx += 220) {
                    g.fillOval(midOff + rep * Constants.VIEW_W + mx - 80, Constants.VIEW_H - 180, 200, 180);
                }
            }

            drawWrappedStrip(g, biomeNearLayer, camX, biome.parallaxNear);
        }
    }

    private static void drawWrappedStrip(Graphics2D g, BufferedImage strip, int camX, double factor) {
        if (strip == null) return;
        int off = -((int) Math.round(camX * factor) % Constants.VIEW_W);
        if (off > 0) off -= Constants.VIEW_W;
        g.drawImage(strip, off, 0, null);
        g.drawImage(strip, off + Constants.VIEW_W, 0, null);
    }

    private void buildParallaxCaches(GameConfig.BiomeDef biome) {
        skyCache = new BufferedImage(Constants.VIEW_W, Constants.VIEW_H, BufferedImage.TYPE_INT_RGB);
        Graphics2D sg = skyCache.createGraphics();

        if (type == Type.STAGE_3_OAKHAVEN) {
            sg.setPaint(new GradientPaint(0, 0, new Color(0x1b111c), 0, Constants.VIEW_H, new Color(0x6b2c20)));
            sg.fillRect(0, 0, Constants.VIEW_W, Constants.VIEW_H);
            sg.setColor(new Color(45, 28, 34, 170));
            sg.fillOval(70, 52, 170, 44);
            sg.fillOval(440, 38, 220, 52);
            sg.fillOval(760, 72, 150, 40);
            sg.dispose();

            parallaxStripFar = new BufferedImage(Constants.VIEW_W, Constants.VIEW_H, BufferedImage.TYPE_INT_ARGB);
            Graphics2D fg = parallaxStripFar.createGraphics();
            fg.setColor(new Color(0x281720));
            for (int hx = 30; hx < Constants.VIEW_W; hx += 140) {
                fg.fillRect(hx, 235, 76, 130);
                fg.fillPolygon(new int[]{hx - 8, hx + 38, hx + 84}, new int[]{235, 192, 235}, 3);
                fg.setColor(new Color(255, 120, 32, 150));
                fg.fillRect(hx + 28, 265, 16, 22);
                fg.setColor(new Color(0x281720));
            }
            fg.dispose();

            parallaxStripNear = new BufferedImage(Constants.VIEW_W, Constants.VIEW_H, BufferedImage.TYPE_INT_ARGB);
            Graphics2D ng = parallaxStripNear.createGraphics();
            ng.setColor(new Color(0x1f141a));
            for (int mx = 0; mx < Constants.VIEW_W; mx += 240) {
                ng.fillOval(mx - 40, Constants.VIEW_H - 210, 320, 190);
            }
            ng.dispose();
            return;
        }

        if (type == Type.STAGE_7_SUNLIT_COURTYARD) {
            sg.setPaint(new GradientPaint(0, 0, new Color(0x63a6e0), 0, Constants.VIEW_H, new Color(0xd6e8c8)));
            sg.fillRect(0, 0, Constants.VIEW_W, Constants.VIEW_H);
            sg.setColor(new Color(255, 246, 195, 210));
            sg.fillOval(690, 44, 68, 68);
            sg.dispose();

            parallaxStripFar = new BufferedImage(Constants.VIEW_W, Constants.VIEW_H, BufferedImage.TYPE_INT_ARGB);
            Graphics2D fg = parallaxStripFar.createGraphics();
            fg.setColor(new Color(0x8aa0b8));
            int bx = 300;
            fg.fillRect(bx, 180, 190, 160);
            fg.fillRect(bx - 22, 145, 34, 195);
            fg.fillRect(bx + 178, 145, 34, 195);
            fg.fillPolygon(new int[]{bx - 28, bx - 5, bx + 18}, new int[]{145, 108, 145}, 3);
            fg.fillPolygon(new int[]{bx + 172, bx + 195, bx + 218}, new int[]{145, 108, 145}, 3);
            fg.dispose();

            parallaxStripNear = new BufferedImage(Constants.VIEW_W, Constants.VIEW_H, BufferedImage.TYPE_INT_ARGB);
            Graphics2D ng = parallaxStripNear.createGraphics();
            ng.setColor(new Color(0x3a6e44));
            for (int nx = 0; nx < Constants.VIEW_W; nx += 200) {
                ng.fillOval(nx - 20, Constants.VIEW_H - 165, 240, 140);
            }
            ng.dispose();
            return;
        }

        Color skyTop = (biome != null) ? biome.skyColor : new Color(0x0e1017);
        Color skyBot = skyTop.darker();
        sg.setPaint(new GradientPaint(0, 0, skyTop, 0, Constants.VIEW_H, skyBot));
        sg.fillRect(0, 0, Constants.VIEW_W, Constants.VIEW_H);
        if (type == Type.STAGE_0_TUTORIAL || type == Type.STAGE_1_OUTSKIRTS) {
            sg.setColor(new Color(255, 242, 180, 190));
            sg.fillOval(710, 56, 56, 56);
            parallaxStripFar = new BufferedImage(Constants.VIEW_W, Constants.VIEW_H, BufferedImage.TYPE_INT_ARGB);
            Graphics2D fg = parallaxStripFar.createGraphics();
            fg.setColor(new Color(0x3a5275));
            int bx = 410;
            fg.fillRect(bx, 220, 130, 120);
            fg.fillRect(bx - 18, 190, 26, 150);
            fg.fillRect(bx + 122, 190, 26, 150);
            fg.fillPolygon(new int[]{bx - 22, bx - 5, bx + 12}, new int[]{190, 160, 190}, 3);
            fg.fillPolygon(new int[]{bx + 118, bx + 135, bx + 152}, new int[]{190, 160, 190}, 3);
            fg.dispose();
        } else if (type == Type.STAGE_2_WEEPING_WOODS) {
            parallaxStripFar = new BufferedImage(Constants.VIEW_W, Constants.VIEW_H, BufferedImage.TYPE_INT_ARGB);
            Graphics2D fg = parallaxStripFar.createGraphics();
            fg.setColor(new Color(0x11252c));
            for (int tx = 60; tx < Constants.VIEW_W; tx += 190) {
                fg.fillRect(tx, 40, 38, Constants.VIEW_H - 40);
            }
            fg.dispose();
        }
        sg.dispose();

        if (biome != null) {
            BufferedImage sheet = sprites.get(biome.backgroundFile);
            if (sheet.getWidth() >= Constants.VIEW_W && sheet.getHeight() >= Constants.VIEW_H * 2) {
                biomeFarLayer = sprites.subimage(biome.backgroundFile, 0, 0, Constants.VIEW_W, Constants.VIEW_H);
                biomeNearLayer = sprites.subimage(biome.backgroundFile, 0, Constants.VIEW_H, Constants.VIEW_W, Constants.VIEW_H);
            }
        }
    }

    private void renderAtmosphere(Graphics2D g, GameConfig.BiomeDef biome, int camX, int camY) {
        if (cachedAmbientOverlayCol != null) {
            g.setColor(cachedAmbientOverlayCol);
            g.fillRect(0, 0, Constants.VIEW_W, Constants.VIEW_H);
        }

        int t = Constants.TILE;
        for (int[] pos : torchCoords) {
            int lx = pos[0] * t + t / 2 - camX;
            if (lx < -60 || lx > Constants.VIEW_W + 60) continue;
            int ly = pos[1] * t + t / 3 - camY;
            g.setColor(cachedOuterGlowCol);
            g.fillOval(lx - 48, ly - 48, 96, 96);
            g.setColor(cachedInnerGlowCol);
            g.fillOval(lx - 24, ly - 24, 48, 48);
        }
        for (BuildingStructure s : structures) {
            for (Point pt : s.getLightSources()) {
                int lx = pt.x - camX;
                if (lx < -50 || lx > Constants.VIEW_W + 50) continue;
                int ly = pt.y - camY;
                g.setColor(cachedOuterGlowCol);
                g.fillOval(lx - 38, ly - 38, 76, 76);
            }
        }

        g.setColor(cachedDotCol);
        for (AmbientDot d : ambientDots) {
            int dx = (int) Math.round(d.x - camX);
            int dy = (int) Math.round(d.y - camY);
            if (dx >= 0 && dx < Constants.VIEW_W && dy >= 0 && dy < Constants.VIEW_H) {
                g.fillRect(dx, dy, d.size, d.size);
            }
        }
    }

    public Rectangle getRightExitZone() {
        rightExitZoneCache.setBounds(map.getPixelWidth() - 78, 0, 78, map.getPixelHeight());
        return rightExitZoneCache;
    }

    public Rectangle getGrandCastleDoorEntryZone() {
        if (grandCastleDoor == null) {
            grandDoorZoneCache.setBounds(-100, -100, 0, 0);
        } else {
            grandDoorZoneCache.setBounds(grandCastleDoor.getX() + 36, grandCastleDoor.getGroundY() - 120, 120, 120);
        }
        return grandDoorZoneCache;
    }

    public BuildingStructure getGrandCastleDoor() { return grandCastleDoor; }
    public CourtyardBossEnemy getCourtyardBoss() { return courtyardBoss; }
    public FinalCitadelBossEnemy getFinalBoss() { return finalBoss; }
    public double getPrincessIsoldeX() { return princessIsoldeX; }
    public double getPrincessIsoldeY() { return princessIsoldeY; }
    public void setPrincessRescued(boolean rescued) { this.princessRescued = rescued; }
    public List<SteamVent> getSteamVents() { return steamVents; }

    public boolean isClearBannerActive() { return clearBannerTimer > 0; }
    public int getId() { return id; }
    public int getStageNumber() { return stageNumber; }
    public int getRoomNumber() { return roomNumber; }
    public int getCurrentWaveNumber() { return waves.isEmpty() ? 0 : Math.min(waves.size(), currentWaveIndex + 1); }
    public int getTotalWaves() { return waves.size(); }
    public boolean isWaveTelegraphing() { return awaitingWaveSpawn; }
    public boolean hasActiveCombat() { return !isTutorialRoom() && !isMerchantSanctuary() && !cleared; }
    public Type getType() { return type; }
    public String getTitle() { return title; }
    public int getTier() { return tier; }
    public String getBiomeId() { return biomeId; }
    public TileMap getMap() { return map; }
    public List<Enemy> getEnemies() { return enemies; }
    public List<NPC> getNpcs() { return npcs; }
    public NPC getPostStageNpc() { return postStageNpc; }
    public List<Rectangle> getStructurePlatforms() { return structurePlatforms; }
    public boolean hasMerchant() { return merchantNpc != null; }
    public NPC getMerchantNpc() { return merchantNpc; }
    public JuggernautEnemy getStageBoss() { return stageBoss; }
    public TrainingDummy getTrainingDummy() { return trainingDummies.isEmpty() ? null : trainingDummies.get(0); }
    public List<TrainingDummy> getTrainingDummies() { return trainingDummies; }
    public TrainingTurret getTrainingTurret() { return trainingTurret; }
    public Chest getChest() { return chest; }
    public boolean isCleared() { return cleared; }
    public boolean isPrincessRescued() { return princessRescued; }

    public void notifyTutorialMoveOrDash() { if (isTutorialRoom()) tutMoveDashDone = true; }
    public void notifyTutorialSwitchOrHit() { if (isTutorialRoom()) tutSwitchStrikeDone = true; }
    public void notifyTutorialParryReflect() { if (isTutorialRoom()) tutParryDone = true; }
    public void notifyTutorialSignature() { if (isTutorialRoom()) tutSignatureDone = true; }
}
