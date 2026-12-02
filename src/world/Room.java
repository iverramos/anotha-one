package world;

import audio.SoundManager;
import combat.DamageNumber;
import combat.Weapon;
import config.CampaignSaveState;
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
 * - Outdoor open horizons (Stages 0..3) vs physical enclosing walls (Stages 4..8; Stage 7 sunlit open sky)
 * - Stage 5 standable metallic pipes + RED warning damaging steam vents & clean WHITE updraft steam vents
 * - Stage 6 Scalding Cisterns boiling water pools
 * - Stage 7 Sunlit Courtyard + Winged Angel Statue + centered Grand Castle Entrance Door
 * - Stage 8 Inner Citadel (Continuous Ramp 8-1, Vertical Library 8-2, Banquet Hall + Corridor 8-3, Throne Room 8-4)
 * - Talkable Post-Stage NPCs on ALL cleared final rooms of Stages 1..8 (including 2-5 Kaelen & 8-4 Isolde)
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
        STAGE_8_INNER_CITADEL,
        STAGE_2_OBSERVATORY
    }

    private static final Font FONT_CONTINUE = FontManager.bold(15f);
    private static final Font FONT_WAVE = FontManager.bold(12f);
    private static final Font FONT_TUT = FontManager.bold(12f);

    private static final BasicStroke STROKE_2 = new BasicStroke(2f);
    private static final BasicStroke STROKE_3 = new BasicStroke(3f);
    private static final BasicStroke STROKE_6 = new BasicStroke(6f);

    private static final Color COL_WATER_DEEP = new Color(14, 78, 108, 225);
    private static final Color COL_WATER_MID  = new Color(22, 104, 138, 210);
    private static final Color COL_WATER_GLOW = new Color(255, 118, 36, 110);
    private static final Color COL_WATER_CREST = new Color(140, 240, 255, 195);
    private static final Color COL_WATER_SPEC  = new Color(235, 252, 255, 210);
    private static final Color COL_WATER_BUBBLE = new Color(255, 220, 175, 165);
    private static final Color COL_WATER_STEAM  = new Color(225, 245, 255, 95);
    private static final Color COL_QUAY_TRIM    = new Color(0x464a54);
    private static final Color COL_QUAY_HI      = new Color(0x747d91);
    private static final Color COL_QUAY_MOSS    = new Color(0x28572d);
    private static final Color COL_HARBOR_DEEP  = new Color(0x16414f);
    private static final Color COL_HARBOR_MID   = new Color(0x205b68);
    private static final Color COL_HARBOR_RIPPLE= new Color(0x6fd0dc);
    private static final Color COL_HARBOR_SPEC  = new Color(255, 225, 140, 125);
    private static final Color COL_RING_DARK    = new Color(0x1f232c);
    private static final Color COL_RING_LIGHT   = new Color(0x8892a4);
    private static final Color COL_PILING_DARK  = new Color(0x4a2f1e);
    private static final Color COL_PILING_HI    = new Color(0x784e32);
    private static final Color COL_TUT_BG = new Color(14, 12, 22, 195);
    private static final Color COL_GOLD = new Color(0xfabc2a);
    private static final Color COL_GREEN = new Color(0x62db58);
    private static final Color COL_CYAN = new Color(0x96f2ff);
    private static final Color COL_YELLOW_HI = new Color(0xffea78);
    private static final Color COL_MID_SHADE_OUTDOOR = new Color(0, 0, 0, 24);
    private static final Color COL_MID_SHADE_DUNGEON = new Color(0, 0, 0, 50);
    private static final Color COL_INK_DARK = new Color(0x0c0a12);
    private static final Color COL_PLAT_BRASS = new Color(0x8c6228);
    private static final Color COL_PLAT_ARC   = new Color(0x4b2478);
    private static final Color COL_PLAT_STONE = new Color(0x525a70);
    private static final Color COL_TRIM_ARC   = new Color(0xd68cff);
    private static final Color COL_TRIM_STONE = new Color(0x9fb0cc);
    private static final Color COL_WALL_BRASS = new Color(0x7d5622);
    private static final Color COL_WALL_ARC   = new Color(0x3a1961);
    private static final Color COL_WALL_STONE = new Color(0x464d61);
    private static final Color COL_WALL_HI_A  = new Color(0xad47f0);
    private static final Color COL_WALL_HI_S  = new Color(0x8692b0);
    private static final Color COL_PORTAL_FILL= new Color(173, 71, 240, 125);
    private static final Color COL_PORTAL_RIM = new Color(255, 224, 120, 220);
    private static final Color COL_ACID_OUTER = new Color(38, 138, 48, 190);
    private static final Color COL_ACID_INNER = new Color(142, 245, 98, 220);
    private static final Color COL_WARN_RIM   = new Color(255, 220, 110, 225);
    private static final Color COL_WAVE_OUTER = new Color(255, 96, 38, 195);
    private static final Color COL_WAVE_INNER = new Color(255, 240, 150, 235);
    private static final Color COL_WAVE_BG    = new Color(0, 0, 0, 175);
    private static final Color COL_BEAM_SOFT  = new Color(255, 232, 130, 48);
    private static final Color COL_BEAM_MID   = new Color(255, 244, 185, 84);
    private static final Color COL_BEAM_CORE  = new Color(255, 255, 235, 132);
    private static final Color COL_SEAL_GOLD   = new Color(0xd8a842);
    private static final Color COL_SEAL_VIOLET = new Color(173, 71, 240, 145);
    private static final Color COL_SEAL_CYAN   = new Color(150, 242, 255, 185);
    private static final Color COL_SEAL_RING   = new Color(150, 242, 255, 72);
    private static final Color COL_DAWN_GOLD   = new Color(255, 224, 130, 88);
    private static final Color COL_FRAME_BG    = new Color(0x1f1929);
    private static final Color COL_FRAME_SILV  = new Color(0x9ea8bd);

    private static final class AmbientDot {
        double x, y, vx, vy, phase;
        int size;
    }

    /** Temporary solid wall/pillar raised by a boss mid-fight (blocks movement & shots; cleared on boss defeat). */
    public static final class ArenaWall {
        public final Rectangle rect;
        public final int style; // 0=stone, 1=brass, 2=arcane
        public double warnTimer;
        public double life;

        public ArenaWall(int x, int y, int w, int h, double warnTimer, double life, int style) {
            this.rect = new Rectangle(x, y, w, h);
            this.warnTimer = warnTimer;
            this.life = life;
            this.style = style;
        }

        public boolean isSolidNow() { return warnTimer <= 0 && life > 0; }
    }

    /** Temporary elevated one-way platform conjured by a boss mid-fight (cleared on boss defeat). */
    public static final class ArenaPlatform {
        public final Rectangle rect;
        public final int style; // 0=stone, 1=brass, 2=arcane
        public double life;

        public ArenaPlatform(int x, int y, int w, int h, double life, int style) {
            this.rect = new Rectangle(x, y, w, h);
            this.life = life;
            this.style = style;
        }
    }

    /** Telegraphed minion summoning portal conjured by a boss at HP thresholds. */
    private static final class SummonPortal {
        final double x, y;
        final Enemy pending;
        double timer;

        SummonPortal(double x, double y, double timer, Enemy pending) {
            this.x = x;
            this.y = y;
            this.timer = timer;
            this.pending = pending;
        }
    }

    /** Unparriable boss ground-shockwave hazard zone OR Abyssal Alchemist lingering acid pool. */
    private static final class FloorHazard {
        final Rectangle rect;
        final boolean acidPool;
        final int damage;
        double warnTimer;
        double activeTimer;
        double tickCooldown;

        FloorHazard(int x, int y, int w, int h, double warnTimer, double activeTimer, int damage, boolean acidPool) {
            this.rect = new Rectangle(x, y, w, h);
            this.warnTimer = warnTimer;
            this.activeTimer = activeTimer;
            this.damage = damage;
            this.acidPool = acidPool;
            this.tickCooldown = 0.0;
        }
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
    private final List<Rectangle> combinedPlatformsCache = new ArrayList<>();
    private final List<ArenaWall> arenaWalls = new ArrayList<>();
    private final List<ArenaPlatform> arenaPlatforms = new ArrayList<>();
    private final List<SummonPortal> summonPortals = new ArrayList<>();
    private final List<FloorHazard> floorHazards = new ArrayList<>();
    private final List<Rectangle> bouncePads = new ArrayList<>();
    private final List<SteamVent> steamVents = new ArrayList<>();
    private final List<int[]> boilingPoolColSpans = new ArrayList<>();
    private final List<StageProp> stageProps = new ArrayList<>();
    private final List<NPC> npcs = new ArrayList<>();

    /** Stage-specific interactive environmental prop or Lore Plaque (Stages 1..8). */
    public static final class StageProp {
        public enum Kind {
            LORE_PLAQUE,
            SUPPLY_BARRICADE,
            AETHYR_SPORE_BULB,
            MEMORIAL_LANTERN,
            AURELIAN_CONDUIT,
            FOUNDRY_VALVE,
            CISTERN_BELL,
            SUNDIAL_OBELISK,
            HEARTBEAT_CONDUIT
        }
        public final Kind kind;
        public final double x, y;
        public final String dialogueId;
        public int hp = 2;
        public boolean consumed = false;
        public double cooldown = 0.0;
        public double activeGlow = 0.0;

        StageProp(Kind kind, double x, double y, String dialogueId) {
            this.kind = kind;
            this.x = x;
            this.y = y;
            this.dialogueId = dialogueId;
        }
    }
    private final List<Animation> torches = new ArrayList<>();
    private final List<int[]> torchCoords = new ArrayList<>();
    private final List<AmbientDot> ambientDots = new ArrayList<>();

    private Chest chest;
    private NPC kingAldricNpc;
    private NPC throneAldricNpc;
    private boolean throneAldricVisible = false;
    private NPC merchantNpc;
    private NPC postStageNpc;
    private NPC theronNpc;
    private boolean postStageNpcSpawned = false;
    private int exitFloorRow;
    private final List<TrainingDummy> trainingDummies = new ArrayList<>();
    private TrainingTurret trainingTurret;
    private JuggernautEnemy stageBoss;
    private FinalCitadelBossEnemy finalBoss;
    private CourtyardBossEnemy courtyardBoss;
    private BuildingStructure grandCastleDoor;
    private BuildingStructure lunarHatch;
    private BuildingStructure moonArchiveConsole;
    private BuildingStructure observatoryCore;
    private NPC observatoryWinstonNpc;
    private WinstonBossEnemy winstonBoss;
    private boolean winstonBossActive = false;
    private double princessIsoldeX = -1, princessIsoldeY = -1;
    private boolean princessRescued = false;

    // Stage 0 Tutorial Milestone Tracking
    private boolean tutMoveDashDone = false;
    private boolean tutSwitchStrikeDone = false;
    private boolean tutParryDone = false;
    private boolean tutSignatureDone = false;
    private boolean suppressTutorialPrompts = false;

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
    private int biomeFarTopY = 0;
    private int biomeNearTopY = 0;
    private boolean biomeFarOpaque = false;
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
        biomeFarTopY = 0;
        biomeNearTopY = 0;
        biomeFarOpaque = false;
        map.releaseCaches();
        for (BuildingStructure s : structures) {
            s.releaseCache();
        }
    }

    public boolean isOutdoor() {
        return type == Type.STAGE_0_TUTORIAL
                || type == Type.STAGE_1_OUTSKIRTS
                || type == Type.STAGE_2_WEEPING_WOODS
                || type == Type.STAGE_3_OAKHAVEN;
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
        this.exitFloorRow = (stageNumber == 8 && roomNumber == 1) ? 11 : floorRow;
        boolean outdoor = isOutdoor();
        boolean openSky = outdoor || type == Type.STAGE_7_SUNLIT_COURTYARD;

        // 1. Background fill
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (openSky) {
                    if (r >= rows - 2) map.setBackground(c, r, TileMap.BG_WALL);
                } else {
                    if (r <= 1 || r >= rows - 3) map.setBackground(c, r, TileMap.BG_WALL);
                    else if (c % 12 == 6) map.setBackground(c, r, TileMap.BG_PILLAR);
                }
            }
        }

        // 2. Ground tiles everywhere first
        for (int c = 0; c < cols; c++) {
            map.setForeground(c, rows - 2, TileMap.FLOOR);
            map.setForeground(c, rows - 1, TileMap.COBBLE);
        }

        // 3. Enclosed side walls on Stages 4..8 (Stages 0..3 open horizon; Stage 7 sunlit open sky without ceiling rows)
        if (!outdoor) {
            if (type != Type.STAGE_7_SUNLIT_COURTYARD) {
                for (int c = 0; c < cols; c++) {
                    int ceilDepth = (stageNumber == 8 && roomNumber == 3 && c >= 34) ? 5 : 2;
                    for (int r = 0; r < ceilDepth; r++) {
                        map.setForeground(c, r, TileMap.WALL);
                    }
                }
            }
            for (int r = 0; r < rows; r++) {
                map.setForeground(0, r, TileMap.WALL);
                map.setForeground(1, r, TileMap.WALL);
                if (!isFinalBossRoom() && !isStage7BossRoom()
                        && (r >= exitFloorRow - 3 && r <= exitFloorRow - 1)) {
                    continue;
                }
                map.setForeground(cols - 1, r, TileMap.WALL);
                map.setForeground(cols - 2, r, TileMap.WALL);
            }
        }

        // 4. Per-stage non-blocky structures, platforms, steam vents, boiling pools & chests
        buildRoomStructuresAndTerrain(sprites, cols, rows, t, floorY);

        // 5. Tutorial OR Merchant Sanctuary OR Secret Observatory OR Combat Waves
        if (type == Type.STAGE_0_TUTORIAL || type == Type.STAGE_2_OBSERVATORY) {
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
        int floorRow = rows - 2;
        if (type == Type.STAGE_0_TUTORIAL) {
            // Bustling Gothic Port City of Eldoria: Layered Skyline first, then street-level props & allies
            // 1. Background City Skyline (gate towers, steep-roofed townhouses, stained-glass cathedral, moored ship, eastern portcullis wall)
            addStructure(new BuildingStructure(BuildingStructure.Kind.CITY_FORTIFICATION_WALL, 0, floorY, sprites));
            addStructure(new BuildingStructure(BuildingStructure.Kind.ELDORIA_GATE_TOWER, 5 * t, floorY, sprites));
            addStructure(new BuildingStructure(BuildingStructure.Kind.ROYAL_TOWNHOUSE_TALL, 13 * t, floorY, sprites));
            addStructure(new BuildingStructure(BuildingStructure.Kind.HARBOR_TIMBER_HOUSE, 19 * t, floorY, sprites));
            addStructure(new BuildingStructure(BuildingStructure.Kind.CATHEDRAL_CHAPEL, 28 * t, floorY, sprites));
            addStructure(new BuildingStructure(BuildingStructure.Kind.MOORED_MERCHANT_SHIP, 36 * t, floorY, sprites));
            addStructure(new BuildingStructure(BuildingStructure.Kind.HARBOR_TIMBER_HOUSE, 44 * t, floorY, sprites));
            addStructure(new BuildingStructure(BuildingStructure.Kind.ROYAL_TOWNHOUSE_TALL, 51 * t, floorY, sprites));
            addStructure(new BuildingStructure(BuildingStructure.Kind.CITY_FORTIFICATION_WALL, 56 * t, floorY, sprites));
            addStructure(new BuildingStructure(BuildingStructure.Kind.ELDORIA_GATE_TOWER, 61 * t, floorY, sprites));
            addStructure(new BuildingStructure(BuildingStructure.Kind.CITY_FORTIFICATION_WALL, 67 * t, floorY, sprites));

            // 2. Street-Level Promenade Props (lamps, market stalls, fountain, gothic statue, harbor cargo)
            addStructure(new BuildingStructure(BuildingStructure.Kind.STREET_LAMP, 4 * t, floorY, sprites));
            addStructure(new BuildingStructure(BuildingStructure.Kind.STREET_LAMP, 12 * t, floorY, sprites));
            addStructure(new BuildingStructure(BuildingStructure.Kind.MARKET_STALL, 16 * t, floorY, sprites));
            addStructure(new BuildingStructure(BuildingStructure.Kind.STONE_FOUNTAIN, 23 * t, floorY, sprites));
            addStructure(new BuildingStructure(BuildingStructure.Kind.GOTHIC_STATUE, 32 * t, floorY, sprites));
            addStructure(new BuildingStructure(BuildingStructure.Kind.HARBOR_CARGO, 38 * t, floorY, sprites));
            addStructure(new BuildingStructure(BuildingStructure.Kind.MARKET_STALL, 46 * t, floorY, sprites));
            addStructure(new BuildingStructure(BuildingStructure.Kind.STREET_LAMP, 49 * t, floorY, sprites));
            addStructure(new BuildingStructure(BuildingStructure.Kind.HARBOR_CARGO, 54 * t, floorY, sprites));
            addStructure(new BuildingStructure(BuildingStructure.Kind.STREET_LAMP, 59 * t, floorY, sprites));

            // 3. Friendly Royal City NPCs, Guards & Townsfolk (luminous royal-blue & silver ally palette)
            npcs.add(NPC.createRoyalGuard(sprites, 6 * t, floorY - 28));
            kingAldricNpc = NPC.createKingAldric(sprites, 9 * t, floorY - 28);
            npcs.add(kingAldricNpc);
            npcs.add(NPC.createRoyalGuard(sprites, 11 * t, floorY - 28));
            npcs.add(NPC.createGareth(sprites, 14 * t, floorY - 28));
            npcs.add(NPC.createTownsfolk(sprites, 18 * t, floorY - 28, "Market Vendor"));
            npcs.add(NPC.createTownsfolk(sprites, 25 * t, floorY - 28, "Eldorian Citizen"));
            npcs.add(NPC.createTownsfolk(sprites, 47 * t, floorY - 28, "Harbor Merchant"));
            npcs.add(NPC.createRoyalGuard(sprites, 63 * t, floorY - 28));

            // 4. Elevated Training Platforms in clear open gaps + Training Dummies & Turret
            for (int c = 26; c <= 30; c++) map.setForeground(c, 12, TileMap.WOOD_PLATFORM);
            for (int c = 44; c <= 47; c++) map.setForeground(c, 12, TileMap.WOOD_PLATFORM);

            map.setDecoration(12, rows - 3, TileMap.DECOR_SIGN);
            map.setDecoration(29, rows - 3, TileMap.DECOR_BUSH);
            map.setDecoration(52, rows - 3, TileMap.DECOR_CRATE);

            addTorch(sprites, 6, rows - 4);
            addTorch(sprites, 31, rows - 4);
            addTorch(sprites, 42, rows - 4);
            addTorch(sprites, 60, rows - 4);

            trainingDummies.add(new TrainingDummy(sprites, 27 * t, floorY - 32));
            trainingDummies.add(new TrainingDummy(sprites, 51 * t, floorY - 32));
            trainingTurret = new TrainingTurret(sprites, 44 * t, floorY - 28);
            return;
        }
        if (type == Type.STAGE_1_OUTSKIRTS) {
            if (roomNumber == 1) {
                // 1-1 Entry Vanguard: stepped earth approach, timber barricade & scouting balcony
                buildTerrace(14, 19, floorRow, 1);
                buildTerrace(30, 35, floorRow, 1);
                addStructure(new BuildingStructure(BuildingStructure.Kind.OUTSKIRTS_COTTAGE, 4 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.WOODEN_BARRICADE, 15 * t, (floorRow - 1) * t));
                addStructure(new BuildingStructure(BuildingStructure.Kind.BURNING_WAGON, 21 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.WATCHTOWER_BARN, 37 * t, floorY));
                for (int c = 13; c <= 17; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
                for (int c = 29; c <= 33; c++) map.setForeground(c, floorRow - 5, TileMap.WOOD_PLATFORM);
            } else if (roomNumber == 2) {
                // 1-2 Vertical Ascent (rows=19, floorRow=17): 4-tier climb + Frost Wand high-ground chest
                addStructure(new BuildingStructure(BuildingStructure.Kind.WATCHTOWER_BARN, 5 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.OUTSKIRTS_COTTAGE, 19 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.WATCHTOWER_BARN, (cols - 11) * t, floorY));
                for (int c = 11; c <= 15; c++) map.setForeground(c, floorRow - 3, TileMap.WOOD_PLATFORM);
                for (int c = 15; c <= 19; c++) map.setForeground(c, floorRow - 6, TileMap.WOOD_PLATFORM);
                for (int c = 21; c <= 26; c++) map.setForeground(c, floorRow - 9, TileMap.WOOD_PLATFORM);
                for (int c = 28; c <= 32; c++) map.setForeground(c, floorRow - 11, TileMap.WOOD_PLATFORM);
                for (int c = 34; c <= 38; c++) map.setForeground(c, floorRow - 6, TileMap.WOOD_PLATFORM);
                chest = new Chest(sprites, 29 * t, (floorRow - 12) * t, Weapon.createFrostWand());
            } else if (roomNumber == 3) {
                // 1-3 Hazard Gauntlet: twin spiked chasms with split lower stepping pillars vs high sky catwalk
                addStructure(new BuildingStructure(BuildingStructure.Kind.BURNING_WAGON, 6 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.OUTSKIRTS_COTTAGE, (cols - 14) * t, floorY));
                for (int c = 13; c <= 20; c++) map.setForeground(c, floorRow - 1, TileMap.SPIKES);
                for (int c = 27; c <= 34; c++) map.setForeground(c, floorRow - 1, TileMap.SPIKES);
                for (int c = 15; c <= 17; c++) map.setForeground(c, floorRow - 3, TileMap.FLOOR); // risky lower route pier
                for (int c = 29; c <= 31; c++) map.setForeground(c, floorRow - 3, TileMap.FLOOR);
                for (int c = 13; c <= 18; c++) map.setForeground(c, floorRow - 6, TileMap.WOOD_PLATFORM); // upper route
                for (int c = 21; c <= 25; c++) map.setForeground(c, floorRow - 8, TileMap.WOOD_PLATFORM);
                for (int c = 28; c <= 33; c++) map.setForeground(c, floorRow - 6, TileMap.WOOD_PLATFORM);
                chest = new Chest(sprites, 22 * t, (floorRow - 9) * t, Weapon.createCrimsonRapier());
            } else if (roomNumber == 4) {
                // 1-4 Fortified Chokepoint Gallery (rows=18, floorRow=16): center earth bastion & dual-level catwalks
                buildTerrace(midC - 3, midC + 3, floorRow, 2);
                addStructure(new BuildingStructure(BuildingStructure.Kind.OUTSKIRTS_COTTAGE, 5 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.WOODEN_BARRICADE, 14 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.WATCHTOWER_BARN, (midC - 2) * t, (floorRow - 2) * t));
                addStructure(new BuildingStructure(BuildingStructure.Kind.BURNING_WAGON, (cols - 12) * t, floorY));
                for (int c = 13; c <= 18; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
                for (int c = 15; c <= 20; c++) map.setForeground(c, floorRow - 7, TileMap.WOOD_PLATFORM);
                for (int c = midC + 6; c <= midC + 11; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
                for (int c = midC + 5; c <= midC + 9; c++) map.setForeground(c, floorRow - 7, TileMap.WOOD_PLATFORM);
            } else {
                // 1-5 Sanctum / Belial Boss Arena: open symmetrical courtyard w/ flanking vertical ledges
                addStructure(new BuildingStructure(BuildingStructure.Kind.WATCHTOWER_BARN, 5 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.BURNING_WAGON, midC * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.OUTSKIRTS_COTTAGE, (cols - 15) * t, floorY));
                for (int c = 13; c <= 17; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
                for (int c = cols - 19; c <= cols - 15; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
            }
            map.setDecoration(3, floorRow - 1, TileMap.DECOR_BUSH);
            map.setDecoration(cols - 5, floorRow - 1, TileMap.DECOR_CRATE);
        } else if (type == Type.STAGE_2_WEEPING_WOODS) {
            if (roomNumber == 1) {
                // 2-1 Entry Vanguard: mossy terrace + boulder cover + twilight bounce pad + buried Lunar Hatch under tree roots
                buildTerrace(18, 24, floorRow, 1);
                addStructure(new BuildingStructure(BuildingStructure.Kind.RANGER_SHRINE, 4 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.MOSSY_BOULDER, 12 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.WEEPING_TREE, 30 * t, floorY, sprites));
                lunarHatch = new BuildingStructure(BuildingStructure.Kind.LUNAR_OBSERVATORY_HATCH, 30 * t - 12, floorY, sprites);
                addStructure(lunarHatch);
                bouncePads.add(new Rectangle(20 * t, (floorRow - 1) * t - 18, 36, 18));
                for (int c = 22; c <= 26; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
                for (int c = 36; c <= 40; c++) map.setForeground(c, floorRow - 5, TileMap.WOOD_PLATFORM);
            } else if (roomNumber == 2) {
                // 2-2 Vertical Ascent (rows=19, floorRow=17): willow canopy climb + Arbalest high perch
                addStructure(new BuildingStructure(BuildingStructure.Kind.WEEPING_TREE, 12 * t, floorY, sprites));
                addStructure(new BuildingStructure(BuildingStructure.Kind.RANGER_SHRINE, 22 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.WEEPING_TREE, 34 * t, floorY, sprites));
                bouncePads.add(new Rectangle(10 * t, floorY - 18, 36, 18));
                bouncePads.add(new Rectangle(28 * t, floorY - 18, 36, 18));
                for (int c = 13; c <= 17; c++) map.setForeground(c, floorRow - 3, TileMap.WOOD_PLATFORM);
                for (int c = 16; c <= 21; c++) map.setForeground(c, floorRow - 6, TileMap.WOOD_PLATFORM);
                for (int c = 22; c <= 27; c++) map.setForeground(c, floorRow - 10, TileMap.WOOD_PLATFORM);
                for (int c = 31; c <= 36; c++) map.setForeground(c, floorRow - 7, TileMap.WOOD_PLATFORM);
                chest = new Chest(sprites, 24 * t, (floorRow - 11) * t, Weapon.createArbalest());
            } else if (roomNumber == 3) {
                // 2-3 Hazard Gauntlet: triple bramble beds w/ bounce mushroom lower skips & canopy route
                addStructure(new BuildingStructure(BuildingStructure.Kind.WEEPING_TREE, 7 * t, floorY, sprites));
                addStructure(new BuildingStructure(BuildingStructure.Kind.WEEPING_TREE, (cols - 12) * t, floorY, sprites));
                for (int c = 14; c <= 20; c++) map.setForeground(c, floorRow - 1, TileMap.SPIKES);
                for (int c = 24; c <= 30; c++) map.setForeground(c, floorRow - 1, TileMap.SPIKES);
                for (int c = 34; c <= 39; c++) map.setForeground(c, floorRow - 1, TileMap.SPIKES);
                bouncePads.add(new Rectangle(12 * t, floorY - 18, 36, 18));
                bouncePads.add(new Rectangle(22 * t, floorY - 18, 36, 18));
                bouncePads.add(new Rectangle(32 * t, floorY - 18, 36, 18));
                for (int c = 15; c <= 19; c++) map.setForeground(c, floorRow - 5, TileMap.WOOD_PLATFORM);
                for (int c = 25; c <= 29; c++) map.setForeground(c, floorRow - 7, TileMap.WOOD_PLATFORM);
                for (int c = 35; c <= 38; c++) map.setForeground(c, floorRow - 5, TileMap.WOOD_PLATFORM);
            } else if (roomNumber == 4) {
                // 2-4 Fortified Chokepoint Gallery (rows=18, floorRow=16): central boulder terrace + canopy walkways
                buildTerrace(midC - 4, midC + 4, floorRow, 2);
                addStructure(new BuildingStructure(BuildingStructure.Kind.RANGER_SHRINE, 6 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.WEEPING_TREE, 16 * t, floorY, sprites));
                addStructure(new BuildingStructure(BuildingStructure.Kind.MOSSY_BOULDER, (midC - 1) * t, (floorRow - 2) * t));
                addStructure(new BuildingStructure(BuildingStructure.Kind.WEEPING_TREE, (cols - 13) * t, floorY, sprites));
                bouncePads.add(new Rectangle(14 * t, floorY - 18, 36, 18));
                for (int c = 13; c <= 17; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
                for (int c = midC - 2; c <= midC + 3; c++) map.setForeground(c, floorRow - 8, TileMap.WOOD_PLATFORM);
                for (int c = midC + 7; c <= midC + 12; c++) map.setForeground(c, floorRow - 5, TileMap.WOOD_PLATFORM);
                chest = new Chest(sprites, (midC + 1) * t, (floorRow - 9) * t, Weapon.createClockworkCrossbow());
            } else {
                // 2-5 Forest Clearing Sanctum: symmetrical clearing w/ bounce pads & post-stage Ranger Kaelen
                addStructure(new BuildingStructure(BuildingStructure.Kind.RANGER_SHRINE, 6 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.WEEPING_TREE, 18 * t, floorY, sprites));
                addStructure(new BuildingStructure(BuildingStructure.Kind.WEEPING_TREE, (cols - 14) * t, floorY, sprites));
                bouncePads.add(new Rectangle(14 * t, floorY - 18, 36, 18));
                bouncePads.add(new Rectangle((cols - 16) * t, floorY - 18, 36, 18));
                for (int c = 14; c <= 18; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
                for (int c = midC - 4; c <= midC + 4; c++) map.setForeground(c, floorRow - 6, TileMap.WOOD_PLATFORM);
                for (int c = cols - 18; c <= cols - 14; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
            }
            map.setDecoration(8, floorRow - 1, TileMap.DECOR_CRYSTAL_A);
            map.setDecoration(cols - 10, floorRow - 1, TileMap.DECOR_CRYSTAL_B);
        } else if (type == Type.STAGE_3_OAKHAVEN) {
            if (roomNumber == 1) {
                // 3-1 Entry Vanguard: ruined Oakhaven street w/ low rubble step & burning barricade
                buildTerrace(15, 21, floorRow, 1);
                addStructure(new BuildingStructure(BuildingStructure.Kind.RUINED_HOUSE, 4 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.BURNING_WAGON, 15 * t, (floorRow - 1) * t));
                addStructure(new BuildingStructure(BuildingStructure.Kind.WOODEN_BARRICADE, 27 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.COLLAPSED_BELL_TOWER, 34 * t, floorY));
                for (int c = 13; c <= 17; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
                for (int c = 26; c <= 31; c++) map.setForeground(c, floorRow - 5, TileMap.WOOD_PLATFORM);
            } else if (roomNumber == 2) {
                // 3-2 Vertical Ascent (rows=19, floorRow=17): dual collapsed bell-tower climb + Moonlight Greatsword
                addStructure(new BuildingStructure(BuildingStructure.Kind.RUINED_HOUSE, 5 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.COLLAPSED_BELL_TOWER, 17 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.COLLAPSED_BELL_TOWER, (cols - 14) * t, floorY));
                for (int c = 12; c <= 16; c++) map.setForeground(c, floorRow - 3, TileMap.WOOD_PLATFORM);
                for (int c = 19; c <= 23; c++) map.setForeground(c, floorRow - 6, TileMap.WOOD_PLATFORM);
                for (int c = 25; c <= 30; c++) map.setForeground(c, floorRow - 9, TileMap.WOOD_PLATFORM);
                for (int c = 32; c <= 36; c++) map.setForeground(c, floorRow - 11, TileMap.WOOD_PLATFORM);
                chest = new Chest(sprites, 27 * t, (floorRow - 10) * t, Weapon.createMoonlightGreatsword());
            } else if (roomNumber == 3) {
                // 3-3 Merchant Sanctuary: enriched ruined plaza w/ streetlamp, lookout & upper balcony
                addStructure(new BuildingStructure(BuildingStructure.Kind.RUINED_HOUSE, 4 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.STREET_LAMP, 12 * t, floorY, sprites));
                addStructure(new BuildingStructure(BuildingStructure.Kind.BURNING_WAGON, 14 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.COLLAPSED_BELL_TOWER, (cols - 10) * t, floorY));
                for (int c = 14; c <= 18; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
            } else if (roomNumber == 4) {
                // 3-4 Fortified Chokepoint Gallery (rows=18, floorRow=16): square w/ elevated ruins & Juggernaut gate
                buildTerrace(midC - 3, midC + 3, floorRow, 2);
                addStructure(new BuildingStructure(BuildingStructure.Kind.RUINED_HOUSE, 5 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.BURNING_WAGON, 14 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.COLLAPSED_BELL_TOWER, (midC + 4) * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.RUINED_HOUSE, (cols - 13) * t, floorY));
                for (int c = 13; c <= 17; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
                for (int c = 21; c <= 26; c++) map.setForeground(c, floorRow - 8, TileMap.WOOD_PLATFORM);
                for (int c = midC + 9; c <= midC + 14; c++) map.setForeground(c, floorRow - 5, TileMap.WOOD_PLATFORM);
            } else {
                // 3-5 Sanctum / Malakor Boss Arena
                addStructure(new BuildingStructure(BuildingStructure.Kind.RUINED_HOUSE, 5 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.COLLAPSED_BELL_TOWER, midC * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.BURNING_WAGON, (cols - 12) * t, floorY));
                for (int c = 12; c <= 16; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
                for (int c = cols - 18; c <= cols - 14; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
            }
        } else if (type == Type.STAGE_4_SUNKEN_THRESHOLD) {
            if (roomNumber == 1) {
                // 4-1 Entry Vanguard: obsidian gatehouse + stepped rune stone approach + monolith cover
                buildTerrace(16, 22, floorRow, 1);
                addStructure(new BuildingStructure(BuildingStructure.Kind.OBSIDIAN_GATEHOUSE, 5 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.RUNIC_MONOLITH, 18 * t, (floorRow - 1) * t));
                addStructure(new BuildingStructure(BuildingStructure.Kind.RUNIC_MONOLITH, 33 * t, floorY));
                for (int c = 14; c <= 18; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
                for (int c = 28; c <= 32; c++) map.setForeground(c, floorRow - 5, TileMap.WOOD_PLATFORM);
            } else if (roomNumber == 2) {
                // 4-2 Vertical Ascent (rows=19, floorRow=17): cavernous obsidian ascent + Rune Pistol high perch
                addStructure(new BuildingStructure(BuildingStructure.Kind.OBSIDIAN_GATEHOUSE, 5 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.RUNIC_MONOLITH, 24 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.RUNIC_MONOLITH, (cols - 10) * t, floorY));
                for (int c = 12; c <= 16; c++) map.setForeground(c, floorRow - 3, TileMap.WOOD_PLATFORM);
                for (int c = 18; c <= 22; c++) map.setForeground(c, floorRow - 6, TileMap.WOOD_PLATFORM);
                for (int c = 25; c <= 30; c++) map.setForeground(c, floorRow - 9, TileMap.WOOD_PLATFORM);
                for (int c = 31; c <= 36; c++) map.setForeground(c, floorRow - 12, TileMap.WOOD_PLATFORM);
                for (int c = 36; c <= 40; c++) map.setForeground(c, floorRow - 7, TileMap.WOOD_PLATFORM);
                chest = new Chest(sprites, 33 * t, (floorRow - 13) * t, Weapon.createRunePistol());
            } else if (roomNumber == 3) {
                // 4-3 Hazard Gauntlet: wide sunken abyssal chasm w/ split low stepping piers & high rune bridges
                addStructure(new BuildingStructure(BuildingStructure.Kind.OBSIDIAN_GATEHOUSE, 4 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.RUNIC_MONOLITH, (cols - 9) * t, floorY));
                for (int c = 14; c <= 24; c++) map.setForeground(c, floorRow - 1, TileMap.SPIKES);
                for (int c = 29; c <= 38; c++) map.setForeground(c, floorRow - 1, TileMap.SPIKES);
                for (int c = 16; c <= 19; c++) map.setForeground(c, floorRow - 3, TileMap.FLOOR);
                for (int c = 32; c <= 35; c++) map.setForeground(c, floorRow - 3, TileMap.FLOOR);
                for (int c = 14; c <= 19; c++) map.setForeground(c, floorRow - 6, TileMap.WOOD_PLATFORM);
                for (int c = 23; c <= 28; c++) map.setForeground(c, floorRow - 8, TileMap.WOOD_PLATFORM);
                for (int c = 32; c <= 37; c++) map.setForeground(c, floorRow - 6, TileMap.WOOD_PLATFORM);
            } else if (roomNumber == 4) {
                // 4-4 Fortified Chokepoint Gallery (rows=18, floorRow=16): monolith citadel bastion + Thunder Hammer chest
                buildTerrace(midC - 4, midC + 4, floorRow, 2);
                addStructure(new BuildingStructure(BuildingStructure.Kind.OBSIDIAN_GATEHOUSE, 5 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.RUNIC_MONOLITH, (midC - 3) * t, (floorRow - 2) * t));
                addStructure(new BuildingStructure(BuildingStructure.Kind.RUNIC_MONOLITH, (midC + 2) * t, (floorRow - 2) * t));
                addStructure(new BuildingStructure(BuildingStructure.Kind.OBSIDIAN_GATEHOUSE, (cols - 12) * t, floorY));
                for (int c = 13; c <= 18; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
                for (int c = midC - 2; c <= midC + 3; c++) map.setForeground(c, floorRow - 7, TileMap.WOOD_PLATFORM);
                for (int c = midC + 7; c <= midC + 12; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
                chest = new Chest(sprites, midC * t, (floorRow - 8) * t, Weapon.createThunderWarHammer());
            } else {
                // 4-5 Sanctum Arena: open runic cavern hall leading to Archivist Theron
                addStructure(new BuildingStructure(BuildingStructure.Kind.OBSIDIAN_GATEHOUSE, 5 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.RUNIC_MONOLITH, (midC - 5) * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.RUNIC_MONOLITH, (midC + 4) * t, floorY));
                for (int c = 14; c <= 18; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
                for (int c = midC - 3; c <= midC + 3; c++) map.setForeground(c, floorRow - 6, TileMap.WOOD_PLATFORM);
                for (int c = cols - 18; c <= cols - 14; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
            }
            for (int c = 10; c <= cols - 8; c += 10) {
                map.setDecoration(c, 2, TileMap.DECOR_CHAIN_TOP);
                map.setDecoration(c, 3, TileMap.DECOR_CHAIN_END);
                addTorch(sprites, c, 5);
            }
            map.setDecoration(14, floorRow - 1, TileMap.DECOR_CRYSTAL_A);
        } else if (type == Type.STAGE_5_BRASS_FOUNDRY) {
            addStructure(new BuildingStructure(BuildingStructure.Kind.ARCANE_BOILER, 5 * t, floorY));
            if (roomNumber == 1) {
                // 5-1 Entry Vanguard: stepped brass entry + chasm & angled pipe network + Greatsword chest
                buildTerrace(8, 11, floorRow, 1);
                int chasm1End = Math.min(cols - 16, 23);
                for (int c = 13; c <= chasm1End; c++) map.setForeground(c, floorRow - 1, TileMap.SPIKES);
                addStructure(new BuildingStructure(BuildingStructure.Kind.FOUNDRY_PIPE_ANGLED, 12 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.FOUNDRY_PIPE_HORIZONTAL, 19 * t, floorY - 102));
                addStructure(new BuildingStructure(BuildingStructure.Kind.FOUNDRY_PIPE_ANGLED_REV, 26 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.FOUNDRY_PIPE_HORIZONTAL, (cols - 14) * t, floorY - 116));
                steamVents.add(new SteamVent(SteamVent.Kind.SAFE_UPDRAFT, 11 * t + 16, floorY, 175, 0.0));
                steamVents.add(new SteamVent(SteamVent.Kind.SAFE_UPDRAFT, (cols - 11) * t, floorY, 175, 0.4));
                steamVents.add(new SteamVent(SteamVent.Kind.DAMAGING_RED, 22 * t, floorY - 102, 112, 0.2));
                steamVents.add(new SteamVent(SteamVent.Kind.DAMAGING_RED, (cols - 15) * t, floorY, 128, 1.5));
                chest = new Chest(sprites, 21 * t, floorY - 134, Weapon.createGreatsword());
            } else if (roomNumber == 2) {
                // 5-2 Vertical Ascent (rows=19, floorRow=17): stacked foundry catwalks & Scattergun sky chest
                addStructure(new BuildingStructure(BuildingStructure.Kind.FOUNDRY_GANTRY, 12 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.FOUNDRY_PIPE_ANGLED, 15 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.FOUNDRY_PIPE_HORIZONTAL, 21 * t, floorY - 110));
                addStructure(new BuildingStructure(BuildingStructure.Kind.FOUNDRY_PIPE_HORIZONTAL, 28 * t, floorY - 196));
                steamVents.add(new SteamVent(SteamVent.Kind.SAFE_UPDRAFT, 18 * t, floorY, 215, 0.0));
                steamVents.add(new SteamVent(SteamVent.Kind.SAFE_UPDRAFT, 26 * t, floorY - 110, 175, 0.2));
                steamVents.add(new SteamVent(SteamVent.Kind.DAMAGING_RED, 23 * t, floorY - 110, 110, 0.5));
                steamVents.add(new SteamVent(SteamVent.Kind.DAMAGING_RED, 34 * t, floorY, 125, 1.2));
                chest = new Chest(sprites, 31 * t, floorY - 228, Weapon.createScattergun());
            } else if (roomNumber == 3) {
                // 5-3 Merchant Sanctuary: enriched foundry boiler hall + safe gantry catwalk & updraft vent
                addStructure(new BuildingStructure(BuildingStructure.Kind.FOUNDRY_GANTRY, 12 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.FOUNDRY_PIPE_HORIZONTAL, 34 * t, floorY - 112));
                addStructure(new BuildingStructure(BuildingStructure.Kind.ARCANE_BOILER, (cols - 9) * t, floorY));
                steamVents.add(new SteamVent(SteamVent.Kind.SAFE_UPDRAFT, 17 * t, floorY, 175, 0.0));
            } else if (roomNumber == 4) {
                // 5-4 Fortified Chokepoint Gallery (rows=18, floorRow=16): dual chasm + elevated center forge pier + Burst-Rifle
                buildTerrace(20, 24, floorRow, 2);
                for (int c = 12; c <= 18; c++) map.setForeground(c, floorRow - 1, TileMap.SPIKES);
                for (int c = 26; c <= 33; c++) map.setForeground(c, floorRow - 1, TileMap.SPIKES);
                addStructure(new BuildingStructure(BuildingStructure.Kind.FOUNDRY_PIPE_HORIZONTAL, 13 * t, floorY - 96));
                addStructure(new BuildingStructure(BuildingStructure.Kind.FOUNDRY_PIPE_HORIZONTAL, 27 * t, floorY - 116));
                steamVents.add(new SteamVent(SteamVent.Kind.SAFE_UPDRAFT, 11 * t, floorY, 185, 0.0));
                steamVents.add(new SteamVent(SteamVent.Kind.SAFE_UPDRAFT, 23 * t, (floorRow - 2) * t, 185, 0.2));
                steamVents.add(new SteamVent(SteamVent.Kind.DAMAGING_RED, 16 * t, floorY - 96, 110, 0.3));
                steamVents.add(new SteamVent(SteamVent.Kind.DAMAGING_RED, 30 * t, floorY - 116, 110, 1.4));
                chest = new Chest(sprites, 29 * t, floorY - 148, Weapon.createAbyssalBurstRifle());
            } else {
                // 5-5 Sanctum / Overlord Vulkar Boss Arena
                for (int c = 13; c <= 23; c++) map.setForeground(c, floorRow - 1, TileMap.SPIKES);
                addStructure(new BuildingStructure(BuildingStructure.Kind.FOUNDRY_PIPE_ANGLED, 13 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.FOUNDRY_PIPE_HORIZONTAL, 21 * t, floorY - 102));
                addStructure(new BuildingStructure(BuildingStructure.Kind.FOUNDRY_PIPE_HORIZONTAL, 34 * t, floorY - 134));
                steamVents.add(new SteamVent(SteamVent.Kind.SAFE_UPDRAFT, 12 * t, floorY, 175, 0.0));
                steamVents.add(new SteamVent(SteamVent.Kind.SAFE_UPDRAFT, 31 * t, floorY, 195, 0.5));
                steamVents.add(new SteamVent(SteamVent.Kind.DAMAGING_RED, 24 * t, floorY - 102, 115, 0.4));
                steamVents.add(new SteamVent(SteamVent.Kind.DAMAGING_RED, 39 * t, floorY - 134, 115, 1.8));
            }
            for (int c = 8; c <= cols - 6; c += 10) {
                addTorch(sprites, c, 6);
            }
        } else if (type == Type.STAGE_6_SCALDING_CISTERNS) {
            if (roomNumber == 1) {
                // 6-1 Entry Vanguard: stone cistern landing + single central boiling vat & viaduct span
                buildTerrace(11, 15, floorRow, 1);
                carveBoilingPool(22, 29, rows, t);
                addStructure(new BuildingStructure(BuildingStructure.Kind.CISTERN_AQUEDUCT, 23 * t, floorY));
                for (int c = 16; c <= 20; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
                for (int c = 31; c <= 36; c++) map.setForeground(c, floorRow - 5, TileMap.WOOD_PLATFORM);
            } else if (roomNumber == 2) {
                // 6-2 Vertical Ascent (rows=19, floorRow=17): sluice climb over pool + Stormcall Grimoire apex
                carveBoilingPool(14, 24, rows, t);
                addStructure(new BuildingStructure(BuildingStructure.Kind.CISTERN_AQUEDUCT, 15 * t, floorY));
                for (int c = 10; c <= 14; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
                for (int c = 21; c <= 26; c++) map.setForeground(c, floorRow - 8, TileMap.WOOD_PLATFORM);
                for (int c = 28; c <= 33; c++) map.setForeground(c, floorRow - 11, TileMap.WOOD_PLATFORM);
                for (int c = 34; c <= 39; c++) map.setForeground(c, floorRow - 6, TileMap.WOOD_PLATFORM);
                chest = new Chest(sprites, 29 * t, (floorRow - 12) * t, Weapon.createStormcallGrimoire());
            } else if (roomNumber == 3) {
                // 6-3 Hazard Gauntlet: triple scalding cistern pools w/ split pier jumps & high pipe bridges
                carveBoilingPool(10, 16, rows, t);
                carveBoilingPool(20, 26, rows, t);
                carveBoilingPool(30, 36, rows, t);
                for (int c = 11; c <= 15; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
                for (int c = 21; c <= 25; c++) map.setForeground(c, floorRow - 6, TileMap.WOOD_PLATFORM);
                for (int c = 31; c <= 35; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
            } else if (roomNumber == 4) {
                // 6-4 Fortified Chokepoint Gallery (rows=18, floorRow=16): center island bastion between dual boiling pools
                buildTerrace(21, 28, floorRow, 2);
                carveBoilingPool(12, 19, rows, t);
                carveBoilingPool(30, 37, rows, t);
                addStructure(new BuildingStructure(BuildingStructure.Kind.CISTERN_AQUEDUCT, 13 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.CISTERN_AQUEDUCT, 31 * t, floorY));
                for (int c = 22; c <= 27; c++) map.setForeground(c, floorRow - 6, TileMap.WOOD_PLATFORM);
                for (int c = 39; c <= 44; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
            } else {
                // 6-5 Sanctum / Thalassor Boss Arena
                carveBoilingPool(13, 21, rows, t);
                carveBoilingPool(31, 39, rows, t);
                addStructure(new BuildingStructure(BuildingStructure.Kind.CISTERN_AQUEDUCT, 14 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.CISTERN_AQUEDUCT, 32 * t, floorY));
                for (int c = 23; c <= 29; c++) map.setForeground(c, floorRow - 5, TileMap.WOOD_PLATFORM);
            }
            for (int c = 7; c <= cols - 6; c += 9) {
                addTorch(sprites, c, 5);
            }
        } else if (type == Type.STAGE_7_SUNLIT_COURTYARD) {
            if (roomNumber == 1) {
                // 7-1 Entry Vanguard: sunlit garden steps, angel statue vanguard & ivy colonnade
                buildTerrace(14, 20, floorRow, 1);
                addStructure(new BuildingStructure(BuildingStructure.Kind.IVY_COLONNADE, 5 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.GOTHIC_STATUE, 14 * t, (floorRow - 1) * t, sprites));
                addStructure(new BuildingStructure(BuildingStructure.Kind.COURTYARD_STAIRCASE, 31 * t, floorY));
                for (int c = 24; c <= 29; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
            } else if (roomNumber == 2) {
                // 7-2 Vertical Ascent (rows=19, floorRow=17): garden terrace climb + Marksman Revolver sky perch
                addStructure(new BuildingStructure(BuildingStructure.Kind.COURTYARD_STAIRCASE, 7 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.GOTHIC_STATUE, 20 * t, floorY, sprites));
                addStructure(new BuildingStructure(BuildingStructure.Kind.COURTYARD_ARCH_BRIDGE, (cols - 15) * t, floorY));
                for (int c = 13; c <= 18; c++) map.setForeground(c, floorRow - 5, TileMap.WOOD_PLATFORM);
                for (int c = 21; c <= 26; c++) map.setForeground(c, floorRow - 8, TileMap.WOOD_PLATFORM);
                for (int c = 28; c <= 33; c++) map.setForeground(c, floorRow - 11, TileMap.WOOD_PLATFORM);
                chest = new Chest(sprites, 30 * t, (floorRow - 12) * t, Weapon.createMarksmanRevolver());
            } else if (roomNumber == 3) {
                // 7-3 Merchant Sanctuary: enriched sunlit plaza w/ stone fountain, colonnade & arch bridge
                addStructure(new BuildingStructure(BuildingStructure.Kind.IVY_COLONNADE, 5 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.STONE_FOUNTAIN, 11 * t, floorY, sprites));
                addStructure(new BuildingStructure(BuildingStructure.Kind.COURTYARD_ARCH_BRIDGE, (cols - 13) * t, floorY));
                for (int c = 13; c <= 17; c++) map.setForeground(c, floorRow - 5, TileMap.WOOD_PLATFORM);
            } else if (roomNumber == 4) {
                // 7-4 Fortified Chokepoint Gallery (rows=18, floorRow=16): center arch bastion + Sun-Forged Broadsword chest
                buildTerrace(midC - 4, midC + 4, floorRow, 2);
                addStructure(new BuildingStructure(BuildingStructure.Kind.IVY_COLONNADE, 5 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.COURTYARD_ARCH_BRIDGE, (midC - 5) * t, (floorRow - 2) * t));
                addStructure(new BuildingStructure(BuildingStructure.Kind.GOTHIC_STATUE, (midC + 4) * t, floorY, sprites));
                addStructure(new BuildingStructure(BuildingStructure.Kind.COURTYARD_STAIRCASE, (cols - 13) * t, floorY));
                for (int c = 12; c <= 16; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
                for (int c = midC - 2; c <= midC + 2; c++) map.setForeground(c, floorRow - 7, TileMap.WOOD_PLATFORM);
                chest = new Chest(sprites, (midC - 1) * t, (floorRow - 2) * t - 124, Weapon.createSunBroadsword());
            } else {
                // 7-5 Sanctum / Aurelius Boss Courtyard + centered Grand Castle Entrance Door
                int doorX = (midC - 3) * t;
                grandCastleDoor = new BuildingStructure(BuildingStructure.Kind.GRAND_CASTLE_DOOR, doorX, floorY);
                addStructure(grandCastleDoor);
                addStructure(new BuildingStructure(BuildingStructure.Kind.IVY_COLONNADE, 6 * t, floorY));
                addStructure(new BuildingStructure(BuildingStructure.Kind.GOTHIC_STATUE, 15 * t, floorY, sprites));
                addStructure(new BuildingStructure(BuildingStructure.Kind.IVY_COLONNADE, (cols - 12) * t, floorY));
                for (int c = 14; c <= 19; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
                for (int c = cols - 19; c <= cols - 14; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
            }
            map.setDecoration(4, floorRow - 1, TileMap.DECOR_BUSH);
            map.setDecoration(cols - 5, floorRow - 1, TileMap.DECOR_BUSH);
        } else if (type == Type.STAGE_8_INNER_CITADEL) {
            if (roomNumber == 1) {
                // Room 8-1: Extended Multi-Landing Continuous Ascending Grand Citadel Staircase (96x30, floorRow=28 -> exitRow=11!)
                // Seamless piecewise SlopeRamp chain across 5 flights + 4 flat intermediate landings (zero step snag!)
                int baseX = 12 * t;
                map.addSlopeRamp(baseX,        floorY,       baseX + 384,  floorY - 128); // Flight 1
                map.addSlopeRamp(baseX + 384,  floorY - 128, baseX + 512,  floorY - 128); // Landing 1 (row 24)
                map.addSlopeRamp(baseX + 512,  floorY - 128, baseX + 896,  floorY - 256); // Flight 2
                map.addSlopeRamp(baseX + 896,  floorY - 256, baseX + 1024, floorY - 256); // Landing 2 (row 20)
                map.addSlopeRamp(baseX + 1024, floorY - 256, baseX + 1408, floorY - 384); // Flight 3
                map.addSlopeRamp(baseX + 1408, floorY - 384, baseX + 1536, floorY - 384); // Landing 3 (row 16)
                map.addSlopeRamp(baseX + 1536, floorY - 384, baseX + 1920, floorY - 512); // Flight 4
                map.addSlopeRamp(baseX + 1920, floorY - 512, baseX + 2048, floorY - 512); // Landing 4 (row 12)
                map.addSlopeRamp(baseX + 2048, floorY - 512, baseX + 2176, floorY - 544); // Summit Flight 5 -> row 11

                addStructure(new BuildingStructure(BuildingStructure.Kind.GRAND_CITADEL_RAMP, baseX, floorY, sprites));

                // Upper Summit Landing (cols 80..95, row 11)
                for (int c = 80; c < cols - 2; c++) {
                    map.setForeground(c, 11, TileMap.FLOOR);
                    for (int r = 12; r < rows - 2; r++) {
                        map.setForeground(c, r, TileMap.COBBLE);
                    }
                }
                for (int c = cols - 2; c < cols; c++) {
                    map.setForeground(c, 11, TileMap.FLOOR);
                    for (int r = 12; r < rows; r++) {
                        map.setForeground(c, r, TileMap.COBBLE);
                    }
                }
                addStructure(new BuildingStructure(BuildingStructure.Kind.GOTHIC_STATUE, 83 * t, 11 * t, sprites));
                // Tactical aerial vantage platforms overlooking intermediate landings
                for (int c = 21; c <= 25; c++) map.setForeground(c, 21, TileMap.WOOD_PLATFORM);
                for (int c = 37; c <= 41; c++) map.setForeground(c, 17, TileMap.WOOD_PLATFORM);
                for (int c = 53; c <= 57; c++) map.setForeground(c, 13, TileMap.WOOD_PLATFORM);
                for (int c = 69; c <= 73; c++) map.setForeground(c, 9, TileMap.WOOD_PLATFORM);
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
        } else if (type == Type.STAGE_2_OBSERVATORY) {
            // Subterranean Forgotten Observatory: Left Return Ladder, Elevated Observation Catwalks,
            // Moon Archive Console (x=15*t), Peaceful Winston Scholar (x=18*t), Eastern Archive Core (x=40*t)
            for (int c = 10; c <= 16; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
            for (int c = 28; c <= 34; c++) map.setForeground(c, floorRow - 4, TileMap.WOOD_PLATFORM);
            moonArchiveConsole = new BuildingStructure(BuildingStructure.Kind.MOON_ARCHIVE_CONSOLE, 15 * t, floorY, sprites);
            addStructure(moonArchiveConsole);
            observatoryCore = new BuildingStructure(BuildingStructure.Kind.OBSERVATORY_ARCHIVE_CORE, 40 * t, floorY, sprites);
            addStructure(observatoryCore);
            observatoryWinstonNpc = NPC.createWinstonScholar(sprites, 18 * t, floorY - 28);
            npcs.add(observatoryWinstonNpc);
        }
        populateStageInteractiveProps(cols, floorRow, t, floorY);
    }

    private void populateStageInteractiveProps(int cols, int floorRow, int t, int floorY) {
        if (stageNumber < 1 || stageNumber > 8 || type == Type.STAGE_2_OBSERVATORY) return;
        // 1. Place one non-blocking Lore Plaque on Room 1 (safe spot away from portals/NPCs)
        if (roomNumber == 1) {
            double plaqueX = (stageNumber == 8) ? (10 * t) : (9 * t);
            stageProps.add(new StageProp(StageProp.Kind.LORE_PLAQUE, plaqueX, floorY, "PLAQUE_STAGE" + stageNumber));
        }
        // 2. Stage-appropriate interactive combat/world props on exploration/combat rooms (1..4)
        if (roomNumber >= 1 && roomNumber <= 4) {
            double px = (cols / 2.0 + 3) * t;
            switch (stageNumber) {
                case 1:
                    stageProps.add(new StageProp(StageProp.Kind.SUPPLY_BARRICADE, (cols / 2.0 - 4) * t, floorY, null));
                    break;
                case 2:
                    stageProps.add(new StageProp(StageProp.Kind.AETHYR_SPORE_BULB, px, floorY, null));
                    break;
                case 3:
                    stageProps.add(new StageProp(StageProp.Kind.MEMORIAL_LANTERN, px, floorY, null));
                    break;
                case 4:
                    stageProps.add(new StageProp(StageProp.Kind.AURELIAN_CONDUIT, px, floorY, null));
                    break;
                case 5:
                    stageProps.add(new StageProp(StageProp.Kind.FOUNDRY_VALVE, 16 * t, floorY, null));
                    break;
                case 6:
                    stageProps.add(new StageProp(StageProp.Kind.CISTERN_BELL, 18 * t, floorY, null));
                    break;
                case 7:
                    stageProps.add(new StageProp(StageProp.Kind.SUNDIAL_OBELISK, 22 * t, floorY, null));
                    break;
                case 8:
                    stageProps.add(new StageProp(StageProp.Kind.HEARTBEAT_CONDUIT, 26 * t, floorY, null));
                    break;
                default:
                    break;
            }
        }
    }

    private void buildTerrace(int startCol, int endCol, int floorRow, int height) {
        int s = Math.max(3, startCol);
        int e = Math.min(map.getCols() - 4, endCol);
        for (int c = s; c <= e; c++) {
            for (int r = floorRow - height; r <= floorRow; r++) {
                map.setForeground(c, r, (r == floorRow - height) ? TileMap.FLOOR : TileMap.COBBLE);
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
        double hpMult = 1.15 + Math.max(0, stageNumber - 1) * 0.30;
        double eliteMult = Math.min(1.65, 1.0 + Math.max(0, stageNumber - 1) * 0.10);

        // Major Boss Schedule: End of Stages 1, 3, 5, 6, 7 & 2-Phase Final Boss in Stage 8-4!
        if (stageNumber == 1 && roomNumber == 5) {
            List<Enemy> w1 = new ArrayList<>();
            w1.add(new HuskEnemy(sprites, 22 * t, floorY - 28));
            w1.add(new MossbackGolemEnemy(sprites, 30 * t, floorY - 30));
            w1.add(new StrayEnemy(sprites, 34 * t, 6 * t));
            w1.add(new DuskRavenEnemy(sprites, 39 * t, 5 * t, stageNumber));
            for (Enemy e : w1) e.scaleHealth(hpMult);
            waves.add(w1);

            List<Enemy> w2 = new ArrayList<>();
            w2.add(new BossEnemy(sprites, renderer, 40 * t, floorY - 56));
            Enemy esc = new DuskRavenEnemy(sprites, 28 * t, 5 * t, stageNumber);
            esc.scaleHealth(hpMult);
            w2.add(esc);
            waves.add(w2);
            return;
        }
        if (stageNumber == 3 && roomNumber == 5) {
            List<Enemy> w1 = new ArrayList<>();
            w1.add(new AegisSentinelEnemy(sprites, 24 * t, floorY - 30));
            w1.add(new BlinkStalkerEnemy(sprites, 34 * t, floorY - 28));
            w1.add(new PhantomWispEnemy(sprites, 30 * t, 6 * t));
            for (Enemy e : w1) e.scaleHealth(hpMult);
            waves.add(w1);

            List<Enemy> w2 = new ArrayList<>();
            w2.add(new Tier2BossEnemy(sprites, renderer, 40 * t, floorY - 58));
            Enemy esc = new PhantomWispEnemy(sprites, 26 * t, 5 * t);
            esc.scaleHealth(hpMult);
            w2.add(esc);
            waves.add(w2);
            return;
        }
        if (stageNumber == 5 && roomNumber == 5) {
            List<Enemy> w1 = new ArrayList<>();
            w1.add(new AegisSentinelEnemy(sprites, 27 * t, floorY - 30));
            w1.add(new BlightDroneEnemy(sprites, 32 * t, 6 * t));
            w1.add(new BlinkStalkerEnemy(sprites, 38 * t, floorY - 28));
            w1.add(new VoidReaperEnemy(sprites, 42 * t, floorY - 32));
            for (Enemy e : w1) e.scaleHealth(e instanceof VoidReaperEnemy ? eliteMult : hpMult);
            waves.add(w1);

            List<Enemy> w2 = new ArrayList<>();
            stageBoss = new JuggernautEnemy(sprites, renderer, 44 * t, floorY - 58, true);
            w2.add(stageBoss);
            Enemy esc = new BlightDroneEnemy(sprites, 28 * t, 5 * t);
            esc.scaleHealth(hpMult);
            Enemy esc2 = new DuskRavenEnemy(sprites, 36 * t, 4 * t, stageNumber);
            esc2.scaleHealth(hpMult);
            w2.add(esc);
            w2.add(esc2);
            waves.add(w2);
            return;
        }
        if (stageNumber == 6 && roomNumber == 5) {
            List<Enemy> w1 = new ArrayList<>();
            w1.add(new AegisSentinelEnemy(sprites, 25 * t, floorY - 30));
            w1.add(new BlinkStalkerEnemy(sprites, 38 * t, floorY - 28));
            w1.add(new PhantomWispEnemy(sprites, 30 * t, 6 * t));
            w1.add(new DuskRavenEnemy(sprites, 40 * t, 5 * t, stageNumber));
            for (Enemy e : w1) e.scaleHealth(hpMult);
            waves.add(w1);

            List<Enemy> w2 = new ArrayList<>();
            w2.add(new CisternBossEnemy(sprites, renderer, 44 * t, floorY - 58));
            Enemy esc = new PhantomWispEnemy(sprites, 26 * t, 5 * t);
            esc.scaleHealth(hpMult);
            w2.add(esc);
            waves.add(w2);
            return;
        }
        if (stageNumber == 7 && roomNumber == 5) {
            List<Enemy> w1 = new ArrayList<>();
            courtyardBoss = new CourtyardBossEnemy(sprites, renderer, (cols / 2 + 5) * t, floorY - 58);
            w1.add(courtyardBoss);
            w1.add(new SeraphConstructEnemy(sprites, 22 * t, 5 * t));
            Enemy esc = new DuskRavenEnemy(sprites, 32 * t, 4 * t, stageNumber);
            esc.scaleHealth(hpMult);
            w1.add(esc);
            waves.add(w1);
            return;
        }
        if (isFinalBossRoom()) {
            List<Enemy> w1 = new ArrayList<>();
            // Seated imperiously atop the Royal Throne Dais!
            finalBoss = new FinalCitadelBossEnemy(sprites, renderer, 42 * t, floorY - 108);
            w1.add(finalBoss);
            w1.add(new SeraphConstructEnemy(sprites, 24 * t, 5 * t));
            Enemy reaper = new VoidReaperEnemy(sprites, 28 * t, floorY - 32);
            reaper.scaleHealth(eliteMult);
            w1.add(reaper);
            waves.add(w1);
            return;
        }

        int numWaves = (stageNumber == 8 && roomNumber == 1) ? 5
                : (roomNumber == 1 ? 2 : ((stageNumber >= 2 || roomNumber >= 2) ? 3 : 2));
        for (int w = 0; w < numWaves; w++) {
            List<Enemy> wave = new ArrayList<>();
            int aerialY = Math.max(4 * t, floorY - (roomNumber == 2 ? 9 : 7) * t);
            if (stageNumber == 1) {
                if (roomNumber == 1) {
                    wave.add(new SlimeEnemy(sprites, 22 * t + w * 40, floorY - 20));
                    wave.add(new HuskEnemy(sprites, 32 * t + w * 48, floorY - 62));
                    if (w > 0) wave.add(new StrayEnemy(sprites, maxX - 72, aerialY));
                } else if (roomNumber == 2) {
                    wave.add(new DuskRavenEnemy(sprites, midX - 40, aerialY, stageNumber));
                    wave.add(new StrayEnemy(sprites, maxX - 96, Math.max(4 * t, floorY - 11 * t)));
                    if (w > 0) wave.add(new GargoyleBomberEnemy(sprites, midX + 32, Math.max(4 * t, floorY - 12 * t)));
                    wave.add(new HuskEnemy(sprites, minX + 96 + w * 48, floorY - 28));
                } else if (roomNumber == 3) {
                    wave.add(new AbyssalAlchemistEnemy(sprites, minX + 36, floorY - 28));
                    wave.add(new DuskRavenEnemy(sprites, midX, aerialY, stageNumber));
                    wave.add(new HuskEnemy(sprites, maxX - 90, floorY - 28));
                    if (w > 0) wave.add(new MossbackGolemEnemy(sprites, maxX - 60, floorY - 30));
                } else {
                    wave.add(new MossbackGolemEnemy(sprites, midX - 48, floorY - 92));
                    wave.add(new HuskEnemy(sprites, minX + 64, floorY - 28));
                    wave.add(new StrayEnemy(sprites, maxX - 96, aerialY));
                    if (w > 0) wave.add(new DuskRavenEnemy(sprites, maxX - 64, aerialY, stageNumber));
                    if (w == numWaves - 1) wave.add(new AbyssalAlchemistEnemy(sprites, maxX - 88, floorY - 28));
                }
            } else if (stageNumber == 2) {
                if (roomNumber == 1) {
                    wave.add(new MossbackGolemEnemy(sprites, 26 * t, floorY - 30));
                    wave.add(new HuskEnemy(sprites, midX + 36, floorY - 56));
                    wave.add(new DuskRavenEnemy(sprites, maxX - 90, aerialY, stageNumber));
                } else if (roomNumber == 2) {
                    wave.add(new PhantomWispEnemy(sprites, midX - 30, aerialY));
                    wave.add(new DuskRavenEnemy(sprites, midX + 60, Math.max(4 * t, floorY - 11 * t), stageNumber));
                    wave.add(new GargoyleBomberEnemy(sprites, maxX - 95, Math.max(4 * t, floorY - 12 * t)));
                    if (w > 0) wave.add(new BlinkStalkerEnemy(sprites, maxX - 80, floorY - 28));
                } else if (roomNumber == 3) {
                    wave.add(new BlinkStalkerEnemy(sprites, minX + 42, floorY - 28));
                    wave.add(new AbyssalAlchemistEnemy(sprites, maxX - 84, floorY - 28));
                    wave.add(new PhantomWispEnemy(sprites, midX, aerialY));
                    if (w > 0) wave.add(new DuskRavenEnemy(sprites, maxX - 110, aerialY, stageNumber));
                } else {
                    wave.add(new MossbackGolemEnemy(sprites, midX - 24, floorY - 92));
                    wave.add(new BlinkStalkerEnemy(sprites, minX + 72, floorY - 28));
                    wave.add(new PhantomWispEnemy(sprites, midX + 40, aerialY));
                    if (w > 0) wave.add(new AbyssalAlchemistEnemy(sprites, maxX - 90, floorY - 28));
                    if (w == numWaves - 1) wave.add(new GargoyleBomberEnemy(sprites, maxX - 100, 4 * t));
                }
            } else if (stageNumber == 3) {
                if (roomNumber == 1) {
                    wave.add(new AegisSentinelEnemy(sprites, midX, floorY - 56));
                    wave.add(new BlinkStalkerEnemy(sprites, 24 * t, floorY - 28));
                    wave.add(new DuskRavenEnemy(sprites, maxX - 90, aerialY, stageNumber));
                } else if (roomNumber == 2) {
                    wave.add(new DuskRavenEnemy(sprites, midX - 36, aerialY, stageNumber));
                    wave.add(new CursedWeaverEnemy(sprites, midX + 48, Math.max(4 * t, floorY - 10 * t)));
                    wave.add(new GargoyleBomberEnemy(sprites, maxX - 100, Math.max(4 * t, floorY - 12 * t)));
                    wave.add(new BlinkStalkerEnemy(sprites, maxX - 75, floorY - 28));
                } else {
                    wave.add(new AegisSentinelEnemy(sprites, midX - 32, floorY - 92));
                    wave.add(new AbyssalAlchemistEnemy(sprites, minX + 64, floorY - 28));
                    wave.add(new CursedWeaverEnemy(sprites, midX + 45, aerialY));
                    if (w == numWaves - 1) {
                        stageBoss = new JuggernautEnemy(sprites, renderer, maxX - 96, floorY - 58, false);
                        wave.add(stageBoss);
                    } else if (w > 0) {
                        wave.add(new GargoyleBomberEnemy(sprites, maxX - 110, 4 * t));
                    }
                }
            } else if (stageNumber == 4) {
                if (roomNumber == 1) {
                    wave.add(new MossbackGolemEnemy(sprites, 25 * t, floorY - 30));
                    wave.add(new ClockworkHoundEnemy(sprites, midX, floorY - 54));
                    wave.add(new CursedWeaverEnemy(sprites, maxX - 90, aerialY));
                } else if (roomNumber == 2) {
                    wave.add(new CursedWeaverEnemy(sprites, midX - 24, Math.max(4 * t, floorY - 10 * t)));
                    wave.add(new GargoyleBomberEnemy(sprites, maxX - 110, Math.max(4 * t, floorY - 12 * t)));
                    wave.add(new ClockworkHoundEnemy(sprites, maxX - 80, floorY - 26));
                    if (w > 0) wave.add(new VoidReaperEnemy(sprites, minX + 72, floorY - 32));
                } else if (roomNumber == 3) {
                    wave.add(new AbyssalAlchemistEnemy(sprites, minX + 36, floorY - 28));
                    wave.add(new ClockworkHoundEnemy(sprites, maxX - 84, floorY - 26));
                    wave.add(new CursedWeaverEnemy(sprites, midX, aerialY));
                    if (w > 0) wave.add(new GargoyleBomberEnemy(sprites, midX + 60, 4 * t));
                } else {
                    wave.add(new VoidReaperEnemy(sprites, midX - 16, floorY - 96));
                    wave.add(new MossbackGolemEnemy(sprites, minX + 56, floorY - 30));
                    wave.add(new ClockworkHoundEnemy(sprites, maxX - 88, floorY - 26));
                    wave.add(new CursedWeaverEnemy(sprites, midX + 52, aerialY));
                    if (w == numWaves - 1) wave.add(new GargoyleBomberEnemy(sprites, minX + 120, 4 * t));
                }
            } else if (stageNumber == 5) {
                if (roomNumber == 1) {
                    wave.add(new AegisSentinelEnemy(sprites, 25 * t, floorY - 30));
                    wave.add(new ClockworkHoundEnemy(sprites, (cols - 9) * t, floorY - 26));
                    wave.add(new DuskRavenEnemy(sprites, midX, aerialY, stageNumber));
                } else if (roomNumber == 2) {
                    wave.add(new CursedWeaverEnemy(sprites, 24 * t, floorY - 140));
                    wave.add(new GargoyleBomberEnemy(sprites, 30 * t, Math.max(4 * t, floorY - 12 * t)));
                    wave.add(new DuskRavenEnemy(sprites, 36 * t, Math.max(4 * t, floorY - 9 * t), stageNumber));
                    wave.add(new ClockworkHoundEnemy(sprites, (cols - 8) * t, floorY - 26));
                    if (w > 0) wave.add(new VoidReaperEnemy(sprites, (cols - 10) * t, floorY - 32));
                } else {
                    wave.add(new AegisSentinelEnemy(sprites, 22 * t, floorY - 96));
                    wave.add(new ClockworkHoundEnemy(sprites, (cols - 9) * t, floorY - 26));
                    wave.add(new VoidReaperEnemy(sprites, (cols - 12) * t, floorY - 32));
                    wave.add(new CursedWeaverEnemy(sprites, (cols - 14) * t, aerialY));
                    if (w == numWaves - 1) wave.add(new GargoyleBomberEnemy(sprites, 28 * t, 4 * t));
                }
            } else if (stageNumber == 6) {
                if (roomNumber == 1) {
                    wave.add(new AegisSentinelEnemy(sprites, 25 * t, floorY - 134));
                    wave.add(new ClockworkHoundEnemy(sprites, 36 * t, floorY - 26));
                    wave.add(new DuskRavenEnemy(sprites, maxX - 80, aerialY, stageNumber));
                } else if (roomNumber == 2) {
                    wave.add(new CursedWeaverEnemy(sprites, 26 * t, Math.max(4 * t, floorY - 10 * t)));
                    wave.add(new DuskRavenEnemy(sprites, maxX - 96, Math.max(4 * t, floorY - 11 * t), stageNumber));
                    wave.add(new AegisSentinelEnemy(sprites, 17 * t, floorY - 134));
                    if (w > 0) wave.add(new GargoyleBomberEnemy(sprites, 32 * t, Math.max(4 * t, floorY - 12 * t)));
                } else if (roomNumber == 3) {
                    wave.add(new AbyssalAlchemistEnemy(sprites, 40 * t, floorY - 28));
                    wave.add(new CursedWeaverEnemy(sprites, midX, aerialY));
                    wave.add(new DuskRavenEnemy(sprites, maxX - 80, aerialY, stageNumber));
                    if (w > 0) wave.add(new VoidReaperEnemy(sprites, 44 * t, floorY - 32));
                } else {
                    wave.add(new AegisSentinelEnemy(sprites, 24 * t, floorY - 96));
                    wave.add(new AbyssalAlchemistEnemy(sprites, 16 * t, floorY - 134));
                    wave.add(new CursedWeaverEnemy(sprites, midX + 50, aerialY));
                    wave.add(new DuskRavenEnemy(sprites, maxX - 80, aerialY, stageNumber));
                    if (w > 0) wave.add(new VoidReaperEnemy(sprites, 34 * t, floorY - 140));
                }
            } else if (stageNumber == 7) {
                if (roomNumber == 1) {
                    wave.add(new GildedSentinelEnemy(sprites, midX, floorY - 30));
                    wave.add(new ClockworkHoundEnemy(sprites, maxX - 90, floorY - 26));
                    wave.add(new SeraphConstructEnemy(sprites, maxX - 60, aerialY));
                } else if (roomNumber == 2) {
                    wave.add(new SeraphConstructEnemy(sprites, midX - 24, Math.max(4 * t, floorY - 11 * t)));
                    wave.add(new GargoyleBomberEnemy(sprites, maxX - 110, Math.max(4 * t, floorY - 12 * t)));
                    wave.add(new DuskRavenEnemy(sprites, maxX - 80, aerialY, stageNumber));
                    wave.add(new GildedSentinelEnemy(sprites, 36 * t, floorY - 30));
                    if (w > 0) wave.add(new VoidReaperEnemy(sprites, 38 * t, floorY - 32));
                } else {
                    wave.add(new GildedSentinelEnemy(sprites, midX - 32, floorY - 96));
                    wave.add(new ClockworkHoundEnemy(sprites, maxX - 96, floorY - 26));
                    wave.add(new SeraphConstructEnemy(sprites, midX + 20, aerialY));
                    wave.add(new CursedWeaverEnemy(sprites, maxX - 75, aerialY));
                    if (w == numWaves - 1) wave.add(new VoidReaperEnemy(sprites, maxX - 80, floorY - 32));
                }
            } else if (stageNumber == 8) {
                if (roomNumber == 1) {
                    // Stage 8-1: 5 Escalating Ambush Waves along the Extended 4-Landing Grand Ascending Staircase!
                    int[] landingCols = {26, 42, 58, 74, 86};
                    int[] landingRows = {24, 20, 16, 12, 11};
                    int lc = landingCols[Math.min(4, w)];
                    int lr = landingRows[Math.min(4, w)];
                    int ly = lr * t;
                    // Ground chargers rushing down the steps + aerial swoopers overhead!
                    wave.add(new GildedSentinelEnemy(sprites, lc * t, ly - 32));
                    wave.add(new ClockworkHoundEnemy(sprites, (lc + 2) * t, ly - 28));
                    wave.add(new GargoyleBomberEnemy(sprites, (lc - 4) * t, Math.max(3 * t, ly - 150)));
                    wave.add(new DuskRavenEnemy(sprites, (lc + 3) * t, Math.max(3 * t, ly - 130), stageNumber));
                    if (w >= 1) wave.add(new CursedWeaverEnemy(sprites, (lc - 2) * t, Math.max(3 * t, ly - 110)));
                    if (w >= 2) wave.add(new VoidReaperEnemy(sprites, (lc + 1) * t, ly - 34));
                    if (w >= 3) wave.add(new AbyssalAlchemistEnemy(sprites, Math.max(14 * t, (lc - 6) * t), ly - 30));
                } else if (roomNumber == 2) {
                    wave.add(new SeraphConstructEnemy(sprites, 16 * t, 6 * t));
                    wave.add(new CursedWeaverEnemy(sprites, 24 * t, floorY - 185));
                    wave.add(new GildedSentinelEnemy(sprites, 38 * t, floorY - 258));
                    wave.add(new VoidReaperEnemy(sprites, 37 * t, floorY - 32));
                    if (w > 0) wave.add(new DuskRavenEnemy(sprites, 30 * t, 5 * t, stageNumber));
                    if (w > 0) wave.add(new GargoyleBomberEnemy(sprites, 20 * t, 4 * t));
                } else {
                    wave.add(new GildedSentinelEnemy(sprites, 14 * t, floorY - 88));
                    wave.add(new ClockworkHoundEnemy(sprites, 24 * t, floorY - 88));
                    wave.add(new SeraphConstructEnemy(sprites, 28 * t, 5 * t));
                    wave.add(new VoidReaperEnemy(sprites, 44 * t, floorY - 32));
                    if (w > 0) wave.add(new CursedWeaverEnemy(sprites, 36 * t, 5 * t));
                }
            }

            for (Enemy e : wave) {
                if (e instanceof JuggernautEnemy && ((JuggernautEnemy) e).isBossMode()) continue;
                if (e instanceof GildedSentinelEnemy || e instanceof SeraphConstructEnemy) continue;
                if (e instanceof VoidReaperEnemy || e instanceof MossbackGolemEnemy) {
                    e.scaleHealth(eliteMult);
                } else {
                    e.scaleHealth(hpMult);
                }
            }
            waves.add(wave);
        }
    }

    private void updateStageProps(double dt, Player player, List<Particle> particles, List<DamageNumber> damageNumbers) {
        if (stageProps.isEmpty()) return;
        for (int i = 0; i < stageProps.size(); i++) {
            StageProp sp = stageProps.get(i);
            if (sp.cooldown > 0) sp.cooldown = Math.max(0, sp.cooldown - dt);
            if (sp.activeGlow > 0) sp.activeGlow = Math.max(0, sp.activeGlow - dt);
            if (sp.consumed || sp.kind == StageProp.Kind.LORE_PLAQUE || sp.cooldown > 0 || player == null) continue;
            if (player.consumeAttackPulseNear(sp.x, sp.y - 16, 62.0)) {
                activateStageProp(sp, player, particles, damageNumbers);
            }
        }
    }

    public String tryInteractStageProp(Player player, List<Particle> particles, List<DamageNumber> damageNumbers) {
        if (player == null || stageProps.isEmpty()) return null;
        double px = player.getCenterX();
        double py = player.getCenterY();
        for (int i = 0; i < stageProps.size(); i++) {
            StageProp sp = stageProps.get(i);
            if (sp.consumed) continue;
            if (Math.abs(px - sp.x) <= 44.0 && Math.abs(py - (sp.y - 16)) <= 56.0) {
                if (sp.kind == StageProp.Kind.LORE_PLAQUE) {
                    return sp.dialogueId;
                }
                if (sp.cooldown <= 0) {
                    activateStageProp(sp, player, particles, damageNumbers);
                    return ""; // Handled non-dialogue interactive prop cleanly
                }
            }
        }
        return null;
    }

    private void activateStageProp(StageProp sp, Player player, List<Particle> particles, List<DamageNumber> damageNumbers) {
        switch (sp.kind) {
            case SUPPLY_BARRICADE:
                sp.hp--;
                SoundManager.play(SoundManager.Sound.PARRY_CLANG);
                if (sprites != null && particles != null) {
                    particles.add(Particle.createImpact(sprites, sp.x, sp.y - 14, Particle.Type.SPARK));
                }
                if (sp.hp <= 0) {
                    sp.consumed = true;
                    player.addGold(5);
                    if (damageNumbers != null) {
                        damageNumbers.add(new DamageNumber(sp.x, sp.y - 24, "+5G SUPPLY", COL_GOLD, false));
                    }
                }
                break;
            case AETHYR_SPORE_BULB:
                sp.consumed = true;
                SoundManager.play(SoundManager.Sound.EXPLOSION);
                if (sprites != null && particles != null) {
                    particles.add(Particle.createImpact(sprites, sp.x, sp.y - 16, Particle.Type.SLIME));
                }
                for (int i = 0; i < enemies.size(); i++) {
                    Enemy e = enemies.get(i);
                    if (!e.isDead() && Math.hypot(e.getCenterX() - sp.x, e.getCenterY() - sp.y) <= 135.0) {
                        e.takeDamage(32);
                    }
                }
                if (damageNumbers != null) {
                    damageNumbers.add(new DamageNumber(sp.x, sp.y - 28, "SPORE BURST!", COL_GREEN, true));
                }
                break;
            case MEMORIAL_LANTERN:
                sp.consumed = true;
                sp.activeGlow = 8.0;
                player.heal(8);
                SoundManager.play(SoundManager.Sound.HOLY_SHIELD);
                if (damageNumbers != null) {
                    damageNumbers.add(new DamageNumber(sp.x, sp.y - 28, "+8 HP LANTERN LIT", COL_GOLD, false));
                }
                break;
            case AURELIAN_CONDUIT:
                sp.cooldown = 4.5;
                sp.activeGlow = 1.1;
                SoundManager.play(SoundManager.Sound.ARCANE_ZAP);
                for (int i = 0; i < enemies.size(); i++) {
                    Enemy e = enemies.get(i);
                    if (!e.isDead() && Math.hypot(e.getCenterX() - sp.x, e.getCenterY() - sp.y) <= 170.0) {
                        e.takeDamage(28);
                    }
                }
                if (damageNumbers != null) {
                    damageNumbers.add(new DamageNumber(sp.x, sp.y - 28, "AURELIAN ARC!", COL_CYAN, true));
                }
                break;
            case FOUNDRY_VALVE:
                sp.cooldown = 5.5;
                sp.activeGlow = 5.0;
                SoundManager.play(SoundManager.Sound.STEAM_BURST);
                for (int i = 0; i < steamVents.size(); i++) {
                    steamVents.get(i).silenceFor(5.0);
                }
                if (damageNumbers != null) {
                    damageNumbers.add(new DamageNumber(sp.x, sp.y - 28, "VENTS SILENCED (5s)", COL_CYAN, false));
                }
                break;
            case CISTERN_BELL:
                sp.cooldown = 6.0;
                sp.activeGlow = 1.5;
                SoundManager.play(SoundManager.Sound.PARRY_CLANG);
                for (int i = 0; i < enemies.size(); i++) {
                    Enemy e = enemies.get(i);
                    if (!e.isDead() && Math.hypot(e.getCenterX() - sp.x, e.getCenterY() - sp.y) <= 210.0) {
                        e.setVelocity((e.getCenterX() >= sp.x ? 1 : -1) * 260.0, -240.0);
                    }
                }
                spawnBossArenaPlatform(sp.x + 120, sp.y - 32, 96, 1);
                if (damageNumbers != null) {
                    damageNumbers.add(new DamageNumber(sp.x, sp.y - 28, "BELL RESONANCE!", COL_CYAN, true));
                }
                break;
            case SUNDIAL_OBELISK:
                sp.cooldown = 5.5;
                sp.activeGlow = 4.0;
                SoundManager.play(SoundManager.Sound.ARCANE_CHARGE_MID);
                if (damageNumbers != null) {
                    damageNumbers.add(new DamageNumber(sp.x, sp.y - 28, "TRUE STONE REVEALED", COL_GOLD, false));
                }
                break;
            case HEARTBEAT_CONDUIT:
                sp.cooldown = 5.0;
                sp.activeGlow = 2.0;
                player.restoreMana(15);
                SoundManager.play(SoundManager.Sound.ARCANE_BURST);
                if (damageNumbers != null) {
                    damageNumbers.add(new DamageNumber(sp.x, sp.y - 28, "+15 MP HEART PULSE", COL_TRIM_ARC, true));
                }
                break;
            default:
                break;
        }
    }

    public List<StageProp> getStageProps() { return stageProps; }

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
        updateStageProps(dt, player, particles, damageNumbers);
        if (player != null && !player.isDead()) {
            Rectangle pBox = player.getBounds();
            // Dynamic temporary boss walls block player horizontal movement cleanly
            for (ArenaWall w : arenaWalls) {
                if (w.isSolidNow() && pBox.intersects(w.rect)) {
                    if (player.getCenterX() < w.rect.getCenterX()) {
                        player.setPosition(w.rect.x - player.getWidth(), player.getY());
                    } else {
                        player.setPosition(w.rect.x + w.rect.width, player.getY());
                    }
                    player.setVelocity(0, player.getVy());
                    pBox = player.getBounds();
                }
            }
            if (!bouncePads.isEmpty() && player.getVy() >= 0) {
                for (Rectangle pad : bouncePads) {
                    if (pBox.intersects(pad)) {
                        player.applySteamUpdraft(-590.0);
                        SoundManager.play(SoundManager.Sound.JUMP);
                        if (sprites != null && particles != null) {
                            particles.add(Particle.createImpact(sprites, pad.getCenterX(), pad.y, Particle.Type.SPARK));
                        }
                        break;
                    }
                }
            }
            if (isTouchingBoilingWater(pBox)) {
                player.bounceFromBoilingWater(particles, damageNumbers);
            }
            // Floor hazards: unparriable boss shockwave zones & Abyssal Alchemist lingering acid pools
            for (int hi = 0; hi < floorHazards.size(); hi++) {
                FloorHazard hz = floorHazards.get(hi);
                if (hz.warnTimer <= 0 && hz.activeTimer > 0 && hz.tickCooldown <= 0
                        && !player.isInvulnerable() && !utilities.PlaytestCheats.isGodMode()
                        && pBox.intersects(hz.rect)) {
                    hz.tickCooldown = hz.acidPool ? 0.55 : 0.40;
                    player.takeDamage(hz.damage);
                    if (!hz.acidPool) {
                        player.setVelocity((player.getCenterX() >= hz.rect.getCenterX() ? 1 : -1) * 190.0, -320.0);
                    }
                    if (damageNumbers != null) {
                        if (player.consumeShieldBlockedPop()) {
                            damageNumbers.add(new DamageNumber(player.getCenterX(), player.getY() - 6, "SHIELDED!", COL_GOLD, true));
                        } else {
                            damageNumbers.add(new DamageNumber(player.getCenterX(), player.getY() - 6,
                                    "-" + hz.damage + (hz.acidPool ? " ACID" : ""),
                                    hz.acidPool ? COL_GREEN : new Color(0xff5252), !hz.acidPool));
                        }
                    }
                }
            }
        }
    }

    /** Spawns a lingering bubbling Acid Pool (from Abyssal Alchemist's shattered Blight Flask). */
    public void spawnAcidPool(double worldX, double worldY) {
        if (floorHazards.size() > 14) floorHazards.remove(0);
        int px = (int) Math.round(worldX) - 34;
        int py = (int) Math.round(worldY) - 10;
        floorHazards.add(new FloorHazard(px, py, 68, 14, 0.0, 4.6, 8, true));
    }

    /** Boss Environment Interaction: Raises a temporary solid wall/pillar mid-fight (cleared on boss defeat). */
    public void spawnBossArenaWall(double worldX, int style) {
        if (arenaWalls.size() >= 3) arenaWalls.remove(0);
        int floorY = (map.getRows() - 2) * Constants.TILE;
        int clampedX = Math.max(4 * Constants.TILE, Math.min(map.getPixelWidth() - 5 * Constants.TILE, (int) Math.round(worldX) - 14));
        arenaWalls.add(new ArenaWall(clampedX, floorY - 128, 28, 128, 0.45, 7.0, style));
        SoundManager.play(SoundManager.Sound.DOOR_UNLOCK);
    }

    /** Boss Environment Interaction: Conjures a temporary elevated platform to dodge floor hazards or reach airborne bosses. */
    public void spawnBossArenaPlatform(double worldX, double worldY, int width, int style) {
        if (arenaPlatforms.size() >= 4) arenaPlatforms.remove(0);
        int clampedX = Math.max(3 * Constants.TILE, Math.min(map.getPixelWidth() - width - 3 * Constants.TILE, (int) Math.round(worldX) - width / 2));
        int clampedY = Math.max(5 * Constants.TILE, Math.min((map.getRows() - 4) * Constants.TILE, (int) Math.round(worldY)));
        arenaPlatforms.add(new ArenaPlatform(clampedX, clampedY, width, 12, 9.0, style));
    }

    /** Boss Environment Interaction: Telegraphed unparriable ground shockwave/eruption zone requiring jumps/dashes/platforms. */
    public void spawnBossFloorHazard(double centerX, int width, double warnSec, double activeSec, int damage) {
        if (floorHazards.size() > 16) floorHazards.remove(0);
        int floorY = (map.getRows() - 2) * Constants.TILE;
        floorHazards.add(new FloorHazard((int) Math.round(centerX) - width / 2, floorY - 26, width, 26, warnSec, activeSec, damage, false));
    }

    /** Boss Environment Interaction: Telegraphed summoning runes spawning stage-appropriate minions (capped at 4 active). */
    public void spawnBossSummonWave(double bossX, int count) {
        int activeMinions = 0;
        for (Enemy e : enemies) {
            if (!e.isDead() && e.getBossBarTitle() == null) activeMinions++;
        }
        int allowed = Math.max(0, 4 - activeMinions - summonPortals.size());
        int toSpawn = Math.min(count, allowed);
        if (toSpawn <= 0) return;
        int floorY = (map.getRows() - 2) * Constants.TILE;
        double minX = 4 * Constants.TILE;
        double maxX = map.getPixelWidth() - 5 * Constants.TILE;
        for (int i = 0; i < toSpawn; i++) {
            double sx = Math.max(minX, Math.min(maxX, bossX + (i % 2 == 0 ? -120 : 120) + (i * 24)));
            Enemy minion;
            if (stageNumber <= 2) {
                minion = (i % 2 == 0) ? new HuskEnemy(sprites, sx, floorY - 28) : new DuskRavenEnemy(sprites, sx, floorY - 120, stageNumber);
            } else if (stageNumber <= 4) {
                minion = (i % 2 == 0) ? new AbyssalAlchemistEnemy(sprites, sx, floorY - 28) : new GargoyleBomberEnemy(sprites, sx, floorY - 135);
            } else if (stageNumber <= 6) {
                minion = (i % 2 == 0) ? new ClockworkHoundEnemy(sprites, sx, floorY - 26) : new CursedWeaverEnemy(sprites, sx, floorY - 120);
            } else {
                minion = (i % 2 == 0) ? new GargoyleBomberEnemy(sprites, sx, floorY - 140) : new CursedWeaverEnemy(sprites, sx, floorY - 120);
            }
            summonPortals.add(new SummonPortal(sx, minion.getY() + minion.getHeight(), 0.85, minion));
        }
        SoundManager.play(SoundManager.Sound.WAVE_SPAWN);
    }

    /** Spawns 3 interactive Aurelian Observatory Pylons during Winston's Phase 2 Emergency Protocol. */
    public void spawnObservatoryPylons() {
        if (type != Type.STAGE_2_OBSERVATORY) return;
        for (int i = 0; i < enemies.size(); i++) {
            Enemy e = enemies.get(i);
            if (e instanceof ObservatoryPylonEnemy && !e.isDead()) return;
        }
        for (int i = 0; i < summonPortals.size(); i++) {
            if (summonPortals.get(i).pending instanceof ObservatoryPylonEnemy) return;
        }
        int t = Constants.TILE;
        int floorY = (map.getRows() - 2) * t;
        int[] cols = {13, 26, 39};
        for (int i = 0; i < cols.length; i++) {
            // Deferred via teleport portals: NEVER mutate the live enemy list here, because this is
            // invoked from inside Enemy.takeDamage() while the Player is iterating room enemies.
            ObservatoryPylonEnemy pylon = new ObservatoryPylonEnemy(sprites, cols[i] * t, floorY - 46, 0.8 + i * 0.85);
            summonPortals.add(new SummonPortal(pylon.getX() + pylon.getWidth() / 2.0,
                    pylon.getY() + pylon.getHeight(), 0.35 + i * 0.12, pylon));
        }
    }

    /** Synchronizes Winston / Observatory security state cleanly from CampaignSaveState on entry. */
    public void syncObservatoryStateFromSave(Renderer renderer) {
        if (type != Type.STAGE_2_OBSERVATORY) return;
        int t = Constants.TILE;
        int floorY = (map.getRows() - 2) * t;
        if (CampaignSaveState.isWinstonDefeated()) {
            winstonBossActive = false;
            cleared = true;
            winstonBoss = null;
            enemies.clear();
            clearBossArenaEffects();
            if (observatoryCore != null) observatoryCore.setDoorOpenProgress(1.0);
            if (observatoryWinstonNpc == null || observatoryWinstonNpc.getRole() != NPC.Role.WINSTON_POST_FIGHT) {
                npcs.clear();
                observatoryWinstonNpc = NPC.createWinstonPostFight(sprites, 18 * t, floorY - 28);
                npcs.add(observatoryWinstonNpc);
            }
        } else if (!winstonBossActive) {
            cleared = true;
            if (observatoryCore != null) observatoryCore.setDoorOpenProgress(0.0);
            if (observatoryWinstonNpc == null || observatoryWinstonNpc.getRole() != NPC.Role.WINSTON_SCHOLAR) {
                npcs.clear();
                observatoryWinstonNpc = NPC.createWinstonScholar(sprites, 18 * t, floorY - 28);
                npcs.add(observatoryWinstonNpc);
            }
        }
    }

    /** Activates Observatory security & initiates optional boss fight with Winston. */
    public void triggerObservatorySecurityBoss(Renderer renderer) {
        if (type != Type.STAGE_2_OBSERVATORY || CampaignSaveState.isWinstonDefeated() || winstonBossActive) return;
        int t = Constants.TILE;
        int floorY = (map.getRows() - 2) * t;
        npcs.clear();
        observatoryWinstonNpc = null;
        enemies.clear();
        clearBossArenaEffects();
        winstonBoss = new WinstonBossEnemy(sprites, renderer, 38 * t, floorY - 56);
        // Initialize room context immediately so a first-frame hit can safely reach roomRef
        winstonBoss.setRoomContext(map, getStructurePlatforms(), isOutdoor());
        winstonBoss.setRoomAllies(enemies, this);
        enemies.add(winstonBoss);
        winstonBossActive = true;
        cleared = false;
        SoundManager.play(SoundManager.Sound.DOOR_UNLOCK);
    }

    /** Transitions Observatory into calm non-lethal post-fight state with Winston surviving beside console. */
    public void completeWinstonNonLethalDefeat() {
        if (type != Type.STAGE_2_OBSERVATORY) return;
        int t = Constants.TILE;
        int floorY = (map.getRows() - 2) * t;
        winstonBossActive = false;
        cleared = true;
        enemies.clear();
        clearBossArenaEffects();
        if (observatoryCore != null) {
            observatoryCore.setDoorOpenProgress(1.0);
        }
        npcs.clear();
        observatoryWinstonNpc = NPC.createWinstonPostFight(sprites, 18 * t, floorY - 28);
        npcs.add(observatoryWinstonNpc);
    }

    /** Resets unfinished boss encounter cleanly if the player retreats back up the Observatory ladder. */
    public void resetObservatoryIfRetreated() {
        if (type != Type.STAGE_2_OBSERVATORY || CampaignSaveState.isWinstonDefeated()) return;
        winstonBossActive = false;
        cleared = true;
        winstonBoss = null;
        enemies.clear();
        clearBossArenaEffects();
        syncObservatoryStateFromSave(null);
    }

    /** Clears all temporary boss walls, platforms, floor hazards & summon portals immediately upon boss defeat. */
    public void clearBossArenaEffects() {
        arenaWalls.clear();
        arenaPlatforms.clear();
        summonPortals.clear();
        floorHazards.clear();
    }

    public List<ArenaWall> getArenaWalls() { return arenaWalls; }
    public List<ArenaPlatform> getArenaPlatforms() { return arenaPlatforms; }
    public int getActiveSummonPortalCount() { return summonPortals.size(); }

    public void spawnPostStageNpcIfNeeded() {
        if (postStageNpcSpawned || !isStageEndRoom()) return;
        if (stageNumber == 8 && roomNumber == 3 && theronNpc == null) {
            int t = Constants.TILE;
            int floorY = (map.getRows() - 2) * t;
            theronNpc = NPC.createTheron(sprites, 56 * t, floorY - 28);
            npcs.add(theronNpc);
            return;
        }
        if (stageNumber >= 1 && stageNumber <= 8) {
            postStageNpcSpawned = true;
            int t = Constants.TILE;
            int floorY = (map.getRows() - 2) * t;
            double nx;
            if (isFinalBossRoom()) {
                nx = (princessIsoldeX > 0) ? princessIsoldeX : (35 * t);
                if (theronNpc == null) {
                    theronNpc = NPC.createTheron(sprites, 8 * t, floorY - 28);
                    npcs.add(theronNpc);
                }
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
        clearBossArenaEffects();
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
        if (stageNumber == 8 && roomNumber == 3 && theronNpc == null) {
            int t = Constants.TILE;
            int fy = (map.getRows() - 2) * t;
            theronNpc = NPC.createTheron(sprites, 56 * t, fy - 28);
            npcs.add(theronNpc);
        }
        spawnPostStageNpcIfNeeded();
    }

    /** Developer Jump to Boss helper: skips any pre-boss minion waves so the boss wave spawns immediately. */
    public void skipPreBossWavesToBoss() {
        clearBossArenaEffects();
        enemies.clear();
        if (waves.size() > 1) {
            currentWaveIndex = waves.size() - 1;
        }
        awaitingWaveSpawn = false;
        waveTelegraphTimer = 0.0;
        if (currentWaveIndex < waves.size()) {
            enemies.addAll(waves.get(currentWaveIndex));
        }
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

    public void updateVisualsOnly(double dt) {
        animTime += dt;
        for (Animation a : torches) a.update(dt);
        if (chest != null) chest.update(dt);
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

        // Update dynamic Boss Arena walls, elevated platforms, floor hazards & summon portals
        for (int i = arenaWalls.size() - 1; i >= 0; i--) {
            ArenaWall aw = arenaWalls.get(i);
            if (aw.warnTimer > 0) aw.warnTimer -= dt;
            else {
                aw.life -= dt;
                if (aw.life <= 0) arenaWalls.remove(i);
            }
        }
        for (int i = arenaPlatforms.size() - 1; i >= 0; i--) {
            ArenaPlatform ap = arenaPlatforms.get(i);
            ap.life -= dt;
            if (ap.life <= 0) arenaPlatforms.remove(i);
        }
        for (int i = summonPortals.size() - 1; i >= 0; i--) {
            SummonPortal sp = summonPortals.get(i);
            sp.timer -= dt;
            if (sp.timer <= 0) {
                enemies.add(sp.pending);
                summonPortals.remove(i);
            }
        }
        for (int i = floorHazards.size() - 1; i >= 0; i--) {
            FloorHazard hz = floorHazards.get(i);
            if (hz.tickCooldown > 0) hz.tickCooldown -= dt;
            if (hz.warnTimer > 0) {
                hz.warnTimer -= dt;
                if (hz.warnTimer <= 0 && !hz.acidPool) {
                    SoundManager.play(SoundManager.Sound.EXPLOSION);
                }
            } else {
                hz.activeTimer -= dt;
                if (hz.activeTimer <= 0) floorHazards.remove(i);
            }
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
                boolean allDead = summonPortals.isEmpty();
                if (allDead) {
                    for (Enemy e : enemies) {
                        if (!e.isDead()) {
                            allDead = false;
                            break;
                        }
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
                        clearBossArenaEffects();
                        clearBannerTimer = 2.6;
                        if (isFinalBossRoom()) {
                            princessRescued = true;
                        }
                        if (!fullnessTicked) {
                            pendingClearFullness = true;
                        }
                        if (stageNumber == 8 && roomNumber == 3 && theronNpc == null) {
                            int t = Constants.TILE;
                            int fy = (map.getRows() - 2) * t;
                            theronNpc = NPC.createTheron(sprites, 56 * t, fy - 28);
                            npcs.add(theronNpc);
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

        // 3. Non-Blocky Architectural Structures (Frustum-culled + indexed loop)
        for (int i = 0, n = structures.size(); i < n; i++) {
            BuildingStructure s = structures.get(i);
            if (s.isWithinViewport(camX, camY, Constants.VIEW_W, Constants.VIEW_H)) {
                s.render(g, camX, camY, animTime);
            }
        }

        // 4. Torches
        int t = Constants.TILE;
        for (int i = 0, n = torches.size(); i < n; i++) {
            int[] pos = torchCoords.get(i);
            int tx = pos[0] * t - camX;
            if (tx < -48 || tx > Constants.VIEW_W + 48) continue;
            BufferedImage tf = torches.get(i).frame();
            int ox = (tf.getWidth() - t) / 2;
            int oy = (tf.getHeight() - t) / 2;
            g.drawImage(tf, tx - ox, pos[1] * t - camY - oy, null);
        }

        // 5. Chest, Tutorial Dummies & Turret, NPCs & Princess Isolde (8-4)
        if (chest != null) {
            double cx = chest.getX() - camX;
            if (cx >= -64 && cx <= Constants.VIEW_W + 64) {
                chest.render(g, camX, camY, playerX, playerY);
            }
        }
        for (int i = 0, n = trainingDummies.size(); i < n; i++) {
            TrainingDummy d = trainingDummies.get(i);
            double dx = d.getCenterX() - camX;
            if (dx >= -64 && dx <= Constants.VIEW_W + 64) {
                d.render(g, camX, camY);
            }
        }
        if (trainingTurret != null) {
            double tx = trainingTurret.getCenterX() - camX;
            if (tx >= -64 && tx <= Constants.VIEW_W + 64) {
                trainingTurret.render(g, camX, camY);
            }
        }
        for (int i = 0, n = npcs.size(); i < n; i++) {
            NPC npc = npcs.get(i);
            npc.update(Constants.DT, playerX);
            double nx = npc.getX() - camX;
            if (nx >= -64 && nx <= Constants.VIEW_W + 64) {
                npc.render(g, camX, camY);
            }
        }
        if (throneAldricVisible && throneAldricNpc != null) {
            throneAldricNpc.update(Constants.DT, playerX);
            throneAldricNpc.render(g, camX, camY);
        }
        renderPrincessIsoldeCage(g, camX, camY);

        // 6. Foreground Tiles, Harbor Dock, Mushrooms/Brambles, Steam Vents, Boiling Water & Decorations
        map.renderForeground(g, camX, camY);
        if (type == Type.STAGE_0_TUTORIAL) {
            renderStage0HarborDock(g, camX, camY);
        }
        if (type == Type.STAGE_2_WEEPING_WOODS) {
            renderBounceMushrooms(g, camX, camY);
            renderForestBrambles(g, camX, camY);
        }
        map.renderDecorations(g, camX, camY);
        renderStageProps(g, camX, camY, playerX, playerY);
        renderBoilingPools(g, camX, camY);
        renderBossArenaDynamicElements(g, camX, camY);
        for (int i = 0, n = steamVents.size(); i < n; i++) {
            SteamVent vent = steamVents.get(i);
            int vx = vent.getX() - camX;
            if (vx >= -64 && vx <= Constants.VIEW_W + 64) {
                vent.render(g, camX, camY, animTime);
            }
        }

        // 7. Tutorial Prompts, Wave Telegraphs, Atmosphere & Exit Beacon / Grand Door Prompt
        renderTutorialPrompts(g, camX, camY);
        renderWaveTelegraphs(g, camX, camY);
        renderAtmosphere(g, biomeDef, camX, camY);
        renderExitBeacon(g, camX, camY);
    }

    private void renderStageProps(Graphics2D g, int camX, int camY, double playerX, double playerY) {
        if (stageProps.isEmpty()) return;
        for (int i = 0, n = stageProps.size(); i < n; i++) {
            StageProp sp = stageProps.get(i);
            if (sp.consumed && sp.activeGlow <= 0) continue;
            int sx = (int) Math.round(sp.x - camX);
            int sy = (int) Math.round(sp.y - camY);
            if (sx < -48 || sx > Constants.VIEW_W + 48) continue;

            if (sp.kind == StageProp.Kind.LORE_PLAQUE) {
                g.setColor(COL_INK_DARK);
                g.fillRect(sx - 9, sy - 26, 18, 26);
                g.setColor(COL_WALL_STONE);
                g.fillRect(sx - 8, sy - 25, 16, 24);
                g.setColor(COL_GOLD);
                g.drawRect(sx - 6, sy - 23, 12, 12);
                if (Math.abs(playerX + 12 - sp.x) <= 44.0 && Math.abs(playerY + 14 - (sp.y - 16)) <= 56.0) {
                    g.setFont(FONT_TUT);
                    g.setColor(COL_GOLD);
                    g.drawString("[E] Inspect", sx - 28, sy - 32);
                }
            } else {
                Color mainCol = (sp.kind == StageProp.Kind.AETHYR_SPORE_BULB) ? COL_GREEN
                        : ((sp.kind == StageProp.Kind.AURELIAN_CONDUIT || sp.kind == StageProp.Kind.CISTERN_BELL) ? COL_CYAN
                        : ((sp.kind == StageProp.Kind.HEARTBEAT_CONDUIT) ? COL_TRIM_ARC : COL_GOLD));
                g.setColor(COL_INK_DARK);
                g.fillRect(sx - 11, sy - 22, 22, 22);
                g.setColor(sp.cooldown > 0 ? COL_WALL_STONE : mainCol);
                g.fillRect(sx - 9, sy - 20, 18, 18);
                if (sp.activeGlow > 0) {
                    g.setColor(new Color(mainCol.getRed(), mainCol.getGreen(), mainCol.getBlue(), 80));
                    g.fillOval(sx - 28, sy - 38, 56, 48);
                }
            }
        }
    }

    private void renderBossArenaDynamicElements(Graphics2D g, int camX, int camY) {
        if (arenaPlatforms.isEmpty() && arenaWalls.isEmpty() && summonPortals.isEmpty() && floorHazards.isEmpty()) return;
        double pulse = 0.5 + 0.5 * Math.sin(animTime * 18.0);

        // 1. Temporary Boss Elevated Platforms
        for (int i = 0, n = arenaPlatforms.size(); i < n; i++) {
            ArenaPlatform ap = arenaPlatforms.get(i);
            int sx = ap.rect.x - camX;
            int sy = ap.rect.y - camY;
            if (sx + ap.rect.width < -16 || sx > Constants.VIEW_W + 16) continue;
            Color body = (ap.style == 1) ? COL_PLAT_BRASS : ((ap.style == 2) ? COL_PLAT_ARC : COL_PLAT_STONE);
            Color trim = (ap.style == 1) ? COL_GOLD : ((ap.style == 2) ? COL_TRIM_ARC : COL_TRIM_STONE);
            g.setColor(COL_INK_DARK);
            g.fillRect(sx - 1, sy - 1, ap.rect.width + 2, ap.rect.height + 2);
            g.setColor(body);
            g.fillRect(sx, sy, ap.rect.width, ap.rect.height);
            g.setColor(trim);
            g.fillRect(sx, sy, ap.rect.width, 3);
        }

        // 2. Temporary Boss Arena Walls / Pillars
        for (int i = 0, n = arenaWalls.size(); i < n; i++) {
            ArenaWall aw = arenaWalls.get(i);
            int sx = aw.rect.x - camX;
            int sy = aw.rect.y - camY;
            if (sx + aw.rect.width < -16 || sx > Constants.VIEW_W + 16) continue;
            if (aw.warnTimer > 0) {
                g.setColor(new Color(255, 110, 60, (int) (95 + 100 * pulse)));
                g.fillRect(sx, sy + aw.rect.height - 14, aw.rect.width, 14);
                g.drawRect(sx, sy, aw.rect.width, aw.rect.height);
            } else {
                Color body = (aw.style == 1) ? COL_WALL_BRASS : ((aw.style == 2) ? COL_WALL_ARC : COL_WALL_STONE);
                Color hi   = (aw.style == 1) ? COL_GOLD : ((aw.style == 2) ? COL_WALL_HI_A : COL_WALL_HI_S);
                g.setColor(COL_INK_DARK);
                g.fillRect(sx - 1, sy - 1, aw.rect.width + 2, aw.rect.height + 2);
                g.setColor(body);
                g.fillRect(sx, sy, aw.rect.width, aw.rect.height);
                g.setColor(hi);
                g.fillRect(sx + 2, sy + 2, 5, aw.rect.height - 4);
                for (int by = sy + 16; by < sy + aw.rect.height; by += 18) {
                    g.setColor(COL_INK_DARK);
                    g.fillRect(sx, by, aw.rect.width, 2);
                }
            }
        }

        // 3. Telegraphed Boss Summoning Portals
        for (int i = 0, n = summonPortals.size(); i < n; i++) {
            SummonPortal sp = summonPortals.get(i);
            int sx = (int) Math.round(sp.x - camX);
            int sy = (int) Math.round(sp.y - camY);
            if (sx < -40 || sx > Constants.VIEW_W + 40) continue;
            int rad = (int) (14 + 8 * pulse);
            g.setColor(COL_PORTAL_FILL);
            g.fillOval(sx - rad, sy - rad - 10, rad * 2, rad * 2);
            g.setColor(COL_PORTAL_RIM);
            g.drawOval(sx - rad, sy - rad - 10, rad * 2, rad * 2);
        }

        // 4. Floor Hazards: Unparriable Boss Ground Shockwaves & Alchemist Acid Pools
        for (int i = 0, n = floorHazards.size(); i < n; i++) {
            FloorHazard hz = floorHazards.get(i);
            int sx = hz.rect.x - camX;
            int sy = hz.rect.y - camY;
            if (sx + hz.rect.width < -20 || sx > Constants.VIEW_W + 20) continue;
            if (hz.acidPool) {
                g.setColor(COL_ACID_OUTER);
                g.fillOval(sx, sy, hz.rect.width, hz.rect.height);
                g.setColor(COL_ACID_INNER);
                g.fillOval(sx + 6, sy + 2, hz.rect.width - 12, Math.max(4, hz.rect.height - 6));
                int bubX = sx + 10 + (int) ((animTime * 42 + sx) % Math.max(8, hz.rect.width - 20));
                g.setColor(Color.WHITE);
                g.fillOval(bubX, sy - 4, 4, 4);
            } else if (hz.warnTimer > 0) {
                g.setColor(new Color(235, 52, 68, (int) (90 + 115 * pulse)));
                g.fillRect(sx, sy + hz.rect.height - 10, hz.rect.width, 10);
                g.setColor(COL_WARN_RIM);
                g.drawRect(sx, sy + hz.rect.height - 10, hz.rect.width, 10);
            } else {
                g.setColor(COL_WAVE_OUTER);
                g.fillRect(sx, sy - 10, hz.rect.width, hz.rect.height + 10);
                g.setColor(COL_WAVE_INNER);
                g.fillRect(sx + 4, sy - 4, hz.rect.width - 8, hz.rect.height);
            }
        }
    }

    private void renderBoilingPools(Graphics2D g, int camX, int camY) {
        for (int[] pool : boilingPoolColSpans) {
            int x0 = pool[0] - camX;
            int w = pool[1] - pool[0];
            int y0 = pool[2] - camY + 6;
            if (x0 + w < -20 || x0 > Constants.VIEW_W + 20) continue;

            // Multi-depth scalding water layers + volcanic under-glow
            g.setColor(COL_WATER_MID);
            g.fillRect(x0, y0, w, 12);
            g.setColor(COL_WATER_DEEP);
            g.fillRect(x0, y0 + 10, w, 20);
            g.setColor(COL_WATER_GLOW);
            g.fillRect(x0, y0 + 14, w, 16);

            // Specular cyan/white surface ripples, bubbling steam pop & rising mist wisps
            for (int bx = 8; bx < w - 8; bx += 20) {
                int waveOff = (int) Math.round(Math.sin(animTime * 8.0 + bx * 0.2) * 3.0);
                g.setColor(COL_WATER_CREST);
                g.fillOval(x0 + bx, y0 - 2 + waveOff, 14, 5);
                g.setColor(COL_WATER_SPEC);
                g.fillRect(x0 + bx + 3, y0 - 1 + waveOff, 6, 2);
                if (((int) (animTime * 6 + bx)) % 3 == 0) {
                    int bRise = (int) ((animTime * 28 + bx) % 26);
                    g.setColor(COL_WATER_BUBBLE);
                    g.fillOval(x0 + bx + 4, y0 - 6 - bRise, 7, 7);
                } else if (((int) (animTime * 4 + bx)) % 4 == 0) {
                    int sRise = (int) ((animTime * 22 + bx) % 30);
                    g.setColor(COL_WATER_STEAM);
                    g.fillOval(x0 + bx + 2, y0 - 8 - sRise, 10, 6);
                }
            }
        }
    }

    private void renderStage0HarborDock(Graphics2D g, int camX, int camY) {
        int t = Constants.TILE;
        int dockTopY = (map.getRows() - 1) * t - camY;
        if (dockTopY > Constants.VIEW_H + 16) return;
        int dockW = Constants.VIEW_W;

        // Coursed stone quay curb + mossy waterline crevices
        g.setColor(COL_QUAY_TRIM);
        g.fillRect(0, dockTopY - 6, dockW, 10);
        g.setColor(COL_QUAY_HI);
        g.fillRect(0, dockTopY - 6, dockW, 2);
        // Layered deep-teal harbor canal water below promenade
        int waterH = Math.max(28, Constants.VIEW_H - dockTopY);
        g.setColor(COL_HARBOR_MID);
        g.fillRect(0, dockTopY + 4, dockW, 10);
        g.setColor(COL_HARBOR_DEEP);
        g.fillRect(0, dockTopY + 12, dockW, waterH);

        // Animated specular ripples & warm streetlamp reflections on harbor water
        for (int x = 14; x < dockW; x += 52) {
            int shimmer = (int) Math.round(Math.sin(animTime * 3.0 + (x + camX) * 0.04) * 4.0);
            g.setColor(COL_HARBOR_RIPPLE);
            g.fillRect(x + shimmer, dockTopY + 7, 20, 2);
            g.fillRect(x + 12 - shimmer, dockTopY + 15, 14, 1);
            if (((x + camX) / 52) % 3 == 0) {
                g.setColor(COL_HARBOR_SPEC);
                g.fillRect(x + 4 + shimmer / 2, dockTopY + 9, 12, 3);
            }
        }

        // Subtle flickering violet Aethyr cracks beneath Eldoria's cobblestone streets (foreshadowing the seal below)
        int crackFloorY = (map.getRows() - 2) * t - camY;
        g.setColor(COL_SEAL_VIOLET);
        for (int cx = 140; cx < map.getPixelWidth() - 120; cx += 210) {
            int sx = cx - camX;
            if (sx < -24 || sx > Constants.VIEW_W + 24) continue;
            if (((int) (animTime * 3.0 + cx)) % 3 != 0) {
                g.fillRect(sx, crackFloorY + 3, 18, 2);
                g.fillRect(sx + 6, crackFloorY + 5, 10, 2);
            }
        }

        // Mooring iron rings, mossy quay blocks & wood-grained dock pilings along the stone quay
        for (int wx = 120; wx < map.getPixelWidth() - 80; wx += 220) {
            int sx = wx - camX;
            if (sx < -48 || sx > Constants.VIEW_W + 48) continue;
            g.setColor(COL_QUAY_MOSS);
            g.fillRect(sx - 24, dockTopY + 1, 14, 3);
            g.setColor(COL_RING_DARK);
            g.fillOval(sx - 6, dockTopY - 4, 12, 12);
            g.setColor(COL_RING_LIGHT);
            g.drawOval(sx - 5, dockTopY - 3, 10, 10);

            int px = sx + 108;
            g.setColor(COL_PILING_DARK);
            g.fillRect(px, dockTopY - 2, 11, 34);
            g.setColor(COL_PILING_HI);
            g.fillRect(px + 2, dockTopY - 2, 3, 34);
            g.setColor(COL_INK_DARK);
            g.drawRect(px, dockTopY - 2, 11, 34);
        }
    }

    private void renderBounceMushrooms(Graphics2D g, int camX, int camY) {
        double pulse = 0.5 + 0.5 * Math.sin(animTime * 4.5);
        for (Rectangle pad : bouncePads) {
            int sx = pad.x - camX;
            if (sx + pad.width < -24 || sx > Constants.VIEW_W + 24) continue;
            int sy = pad.y - camY;
            g.setColor(new Color(62, 232, 198, (int) (36 + 26 * pulse)));
            g.fillOval(sx - 6, sy - 8, pad.width + 12, pad.height + 10);
            // Stem
            g.setColor(new Color(0xd8d2e2));
            g.fillRect(sx + pad.width / 2 - 5, sy + 7, 10, 11);
            // Bioluminescent mushroom cap
            g.setColor(new Color(0x1f9c8c));
            g.fillArc(sx, sy, pad.width, 18, 0, 180);
            g.setColor(new Color(0x5ffae0));
            g.fillOval(sx + 7, sy + 2, 6, 4);
            g.fillOval(sx + pad.width - 14, sy + 3, 5, 4);
            g.setColor(new Color(0x142024));
            g.drawArc(sx, sy, pad.width, 18, 0, 180);
        }
    }

    private void renderForestBrambles(Graphics2D g, int camX, int camY) {
        int t = Constants.TILE;
        int spikeRow = map.getRows() - 3;
        int sy = spikeRow * t - camY + 14;
        g.setColor(new Color(0x284d2c));
        Stroke oldS = g.getStroke();
        g.setStroke(STROKE_2);
        for (int c = 2; c < map.getCols() - 2; c++) {
            if (map.getForeground(c, spikeRow) == TileMap.SPIKES) {
                int sx = c * t - camX;
                if (sx < -t || sx > Constants.VIEW_W + t) continue;
                g.drawArc(sx, sy, t / 2, 14, 0, 180);
                g.drawArc(sx + t / 2 - 2, sy + 2, t / 2, 12, 0, 180);
                g.setColor(new Color(0x7c2d42));
                g.fillOval(sx + 6, sy + 3, 4, 4);
                g.fillOval(sx + 20, sy + 5, 4, 4);
                g.setColor(new Color(0x284d2c));
            }
        }
        g.setStroke(oldS);
    }

    private void renderTutorialPrompts(Graphics2D g, int camX, int camY) {
        if (type != Type.STAGE_0_TUTORIAL || suppressTutorialPrompts) return;
        int t = Constants.TILE;
        int baseY = (map.getRows() - 10) * t - camY;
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
        int[] worldXs = {9 * t, 23 * t, 39 * t, 52 * t, 64 * t};
        boolean[] done = {tutMoveDashDone, tutSwitchStrikeDone, tutParryDone, tutSignatureDone, false};

        g.setFont(FONT_TUT);
        for (int i = 0; i < titles.length; i++) {
            int cx = worldXs[i] - camX;
            if (cx < -220 || cx > Constants.VIEW_W + 220) continue;
            int wBox = Math.max(g.getFontMetrics().stringWidth(titles[i]), g.getFontMetrics().stringWidth(hints[i])) + 20;
            int bx = cx - wBox / 2;
            int by = baseY;
            g.setColor(COL_TUT_BG);
            g.fillRoundRect(bx, by, wBox, 40, 6, 6);
            g.setColor(done[i] ? COL_GREEN : COL_GOLD);
            g.drawRoundRect(bx, by, wBox, 40, 6, 6);

            String hdr = done[i] ? titles[i] + "  [DONE]" : titles[i];
            g.setColor(done[i] ? COL_GREEN : COL_GOLD);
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
            g.setColor(new Color(255, 138, 60, 52));
            for (int i = 0; i < 6; i++) {
                int sx = ((i * 230) - (int) (camX * 0.35)) % (Constants.VIEW_W + 180);
                if (sx < -60) sx += Constants.VIEW_W + 120;
                int yOff = (int) ((animTime * 28 + i * 33) % 160);
                g.fillOval(sx - 6, 360 - yOff, 14, 10);
                g.fillOval(sx + 8, 325 - yOff, 8, 6);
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
            if (roomNumber == 1 || roomNumber == 4 || roomNumber == 5) {
                int lavaX = 13 * Constants.TILE - camX;
                int lavaY = (map.getRows() - 3) * Constants.TILE + 12 - camY;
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
            if (roomNumber == 1) {
                // Ancestral royal portraits along the subterranean Grand Ascending Staircase:
                // faces grow more fractured/monochrome at higher landings!
                int[] landCols = {24, 40, 56, 72};
                int[] landRows = {24, 20, 16, 12};
                for (int pIdx = 0; pIdx < landCols.length; pIdx++) {
                    int px = landCols[pIdx] * Constants.TILE - camX;
                    int py = (landRows[pIdx] - 4) * Constants.TILE - camY;
                    if (px < -40 || px > Constants.VIEW_W + 40) continue;
                    g.setColor(COL_FRAME_BG);
                    g.fillRect(px, py, 24, 32);
                    g.setColor(pIdx < 2 ? COL_SEAL_GOLD : COL_FRAME_SILV);
                    g.drawRect(px, py, 24, 32);
                    // Sovereign bust silhouette: warmer crown earlier -> fractured silver/violet near top
                    g.setColor(pIdx < 2 ? new Color(0xd8c49c) : new Color(0x9ca4ba));
                    g.fillOval(px + 8, py + 7, 8, 9);
                    g.fillRect(px + 6, py + 17, 12, 11);
                    if (pIdx >= 2) {
                        g.setColor(COL_SEAL_VIOLET);
                        g.drawLine(px + 6, py + 8, px + 18, py + 24);
                    }
                }
            } else if (roomNumber == 2) {
                // Royal Library lectern showcasing the unedited Aurelian Covenant scroll
                int lx = 28 * Constants.TILE - camX;
                int ly = (map.getRows() - 2) * Constants.TILE - 26 - camY;
                if (lx >= -32 && lx <= Constants.VIEW_W + 32) {
                    g.setColor(COL_PILING_DARK);
                    g.fillRect(lx + 6, ly + 8, 8, 18);
                    g.setColor(COL_SEAL_CYAN);
                    g.fillRect(lx + 2, ly + 4, 16, 6);
                }
            } else if (roomNumber == 3) {
                // Banquet memorial candles & Isolde's engraved final chair plate at the eastern table head
                int fx = 25 * Constants.TILE - camX;
                int fy = (map.getRows() - 2) * Constants.TILE - 34 - camY;
                if (fx >= -32 && fx <= Constants.VIEW_W + 32) {
                    g.setColor(COL_SEAL_RING);
                    g.fillOval(fx - 10, fy - 10, 24, 24);
                    g.setColor(COL_SEAL_CYAN);
                    g.fillRect(fx, fy - 4, 4, 12);
                }
            }
        } else if (type == Type.STAGE_2_OBSERVATORY) {
            // Subterranean Celestial Observatory Dome: starry vault arches, lunar crescent + 5 stars seal, and West Return Ladder
            int floorY = (map.getRows() - 2) * Constants.TILE - camY;
            g.setColor(new Color(14, 28, 52, 160));
            for (int archX = 160; archX < map.getPixelWidth() - 160; archX += 260) {
                int sx = archX - camX;
                if (sx < -160 || sx > Constants.VIEW_W + 160) continue;
                g.fillArc(sx, 68 - camY, 160, 140, 0, 180);
                g.setColor(new Color(150, 242, 255, 72));
                g.drawArc(sx, 68 - camY, 160, 140, 0, 180);
                g.setColor(new Color(14, 28, 52, 160));
            }
            // Faint celestial star dots in vault
            g.setColor(new Color(220, 244, 255, 130));
            for (int sx = 120; sx < map.getPixelWidth() - 100; sx += 95) {
                int x = sx - camX;
                if (x < -10 || x > Constants.VIEW_W + 10) continue;
                int sy = 88 + (sx % 60) - camY;
                g.fillRect(x, sy, 2, 2);
                g.fillRect(x + 28, sy + 18, 2, 2);
            }
            // West exit ladder back up to Weeping Woods hatch (x = 3*TILE..4*TILE)
            int lx = 3 * Constants.TILE - camX;
            if (lx > -48 && lx < Constants.VIEW_W + 48) {
                int topY = 64 - camY;
                g.setColor(new Color(0x7d8fa6));
                g.fillRect(lx, topY, 4, Math.max(20, floorY - topY));
                g.fillRect(lx + 24, topY, 4, Math.max(20, floorY - topY));
                g.setColor(new Color(0xdce3ec));
                for (int ry = topY + 12; ry < floorY - 8; ry += 18) {
                    g.fillRect(lx + 4, ry, 20, 3);
                }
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
            // Ancient stone & silver Abyssal Seal conduits + Princess Isolde channeling royal aether rings
            double pulse = 0.5 + 0.5 * Math.sin(animTime * 4.0);
            int rOuter = (int) (26 + pulse * 6);
            g.setColor(COL_SEAL_RING);
            g.fillOval(rx + 16 - rOuter, ry + 16 - rOuter, rOuter * 2, rOuter * 2);
            g.setColor(COL_SEAL_CYAN);
            g.drawOval(rx + 16 - rOuter, ry + 16 - rOuter, rOuter * 2, rOuter * 2);
            // Silver conduit pylons flanking the central seal
            g.setColor(COL_FRAME_SILV);
            g.fillRect(rx - 12, ry - 18, 4, 50);
            g.fillRect(rx + 40, ry - 18, 4, 50);
            g.setColor(COL_SEAL_VIOLET);
            g.fillOval(rx - 14, ry - 22, 8, 8);
            g.fillOval(rx + 38, ry - 22, 8, 8);
        } else {
            g.setColor(COL_DAWN_GOLD);
            g.fillOval(rx - 8, ry - 8, 48, 48);
        }
    }

    public void setThroneAldricVisible(boolean visible) {
        this.throneAldricVisible = visible;
        if (visible && throneAldricNpc == null) {
            int t = Constants.TILE;
            int floorY = (map.getRows() - 2) * t;
            throneAldricNpc = NPC.createKingAldric(sprites, 31 * t, floorY - 28);
        }
    }

    public NPC getThroneAldricNpc() { return throneAldricNpc; }

    private void renderExitBeacon(Graphics2D g, int camX, int camY) {
        if (!cleared || isFinalBossRoom() || type == Type.STAGE_2_OBSERVATORY) return;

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
        int floorY = exitFloorRow * Constants.TILE - camY;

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
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        if (!biomeFarOpaque || biomeFarLayer == null) {
            g.drawImage(skyCache, 0, 0, null);
        }

        if (biome != null) {
            if (biomeFarLayer != null) {
                drawWrappedStrip(g, biomeFarLayer, camX, biome.parallaxFar, biomeFarTopY);
            }
            if (biomeNearLayer != null) {
                drawWrappedStrip(g, biomeNearLayer, camX, biome.parallaxNear, biomeNearTopY);
            }
        }
    }

    private static void drawWrappedStrip(Graphics2D g, BufferedImage strip, int camX, double factor, int drawY) {
        if (strip == null) return;
        int layerW = strip.getWidth();
        if (layerW <= 0) return;
        int scrollPx = (int) Math.floor(camX * factor + 0.5);
        int off = -Math.floorMod(scrollPx, layerW);
        for (int drawX = off; drawX < Constants.VIEW_W; drawX += layerW) {
            g.drawImage(strip, drawX, drawY, null);
        }
    }

    private void buildParallaxCaches(GameConfig.BiomeDef biome) {
        parallaxStripFar = null;
        parallaxStripNear = null;
        biomeFarLayer = null;
        biomeNearLayer = null;
        biomeFarTopY = 0;
        biomeNearTopY = 0;
        biomeFarOpaque = false;

        if (type == Type.STAGE_2_OBSERVATORY) {
            skyCache = new BufferedImage(Constants.VIEW_W, Constants.VIEW_H, BufferedImage.TYPE_INT_RGB);
            Graphics2D sg = skyCache.createGraphics();
            sg.setPaint(new GradientPaint(0, 0, new Color(0x070b18), 0, Constants.VIEW_H, new Color(0x111c36)));
            sg.fillRect(0, 0, Constants.VIEW_W, Constants.VIEW_H);
            // Faint celestial starlight & lunar dome rings in subterranean background
            sg.setColor(new Color(0x233863));
            sg.drawOval(180, -90, 600, 420);
            sg.drawOval(260, -40, 440, 320);
            Random starRng = new Random(2042L);
            for (int i = 0; i < 95; i++) {
                int sx = starRng.nextInt(Constants.VIEW_W);
                int sy = starRng.nextInt(Constants.VIEW_H - 96);
                sg.setColor((i % 5 == 0) ? new Color(0x96f2ff) : new Color(0xc8dcf7));
                sg.fillRect(sx, sy, (i % 7 == 0) ? 2 : 1, (i % 7 == 0) ? 2 : 1);
            }
            sg.dispose();
            return;
        }

        skyCache = new BufferedImage(Constants.VIEW_W, Constants.VIEW_H, BufferedImage.TYPE_INT_RGB);
        Graphics2D sg = skyCache.createGraphics();
        Color skyTop = (biome != null) ? biome.skyColor : new Color(0x0e1017);
        Color skyBot = skyTop.darker();
        sg.setPaint(new GradientPaint(0, 0, skyTop, 0, Constants.VIEW_H, skyBot));
        sg.fillRect(0, 0, Constants.VIEW_W, Constants.VIEW_H);
        sg.dispose();

        if (biome != null) {
            BufferedImage rawFar = rendering.AssetFactory.loadImageOrNull("backgrounds/stage" + stageNumber + "_bg_far.png");
            BufferedImage rawNear = rendering.AssetFactory.loadImageOrNull("backgrounds/stage" + stageNumber + "_bg_mid.png");
            if (rawFar == null || rawNear == null) {
                BufferedImage sheet = sprites.get(biome.backgroundFile);
                if (sheet.getWidth() >= Constants.VIEW_W && sheet.getHeight() >= Constants.VIEW_H * 2) {
                    rawFar = sprites.subimage(biome.backgroundFile, 0, 0, Constants.VIEW_W, Constants.VIEW_H);
                    rawNear = sprites.subimage(biome.backgroundFile, 0, Constants.VIEW_H, Constants.VIEW_W, Constants.VIEW_H);
                }
            }
            if (rawFar != null) {
                if (isFullyOpaque(rawFar)) {
                    biomeFarLayer = toOpaqueRgb(rawFar);
                    biomeFarTopY = 0;
                    biomeFarOpaque = true;
                } else {
                    int[] span = findOpaqueRowSpan(rawFar);
                    biomeFarTopY = span[0];
                    biomeFarLayer = cropVerticalRows(rawFar, span[0], span[1]);
                }
            }
            if (rawNear != null) {
                int[] span = findOpaqueRowSpan(rawNear);
                biomeNearTopY = span[0];
                biomeNearLayer = cropVerticalRows(rawNear, span[0], span[1]);
            }
        }
    }

    private static boolean isFullyOpaque(BufferedImage img) {
        if (img.getType() == BufferedImage.TYPE_INT_RGB) return true;
        int w = img.getWidth();
        int h = img.getHeight();
        for (int y = 0; y < h; y += 8) {
            for (int x = 0; x < w; x += 8) {
                if (((img.getRGB(x, y) >>> 24) & 0xFF) < 254) return false;
            }
        }
        return true;
    }

    private static BufferedImage toOpaqueRgb(BufferedImage src) {
        if (src.getType() == BufferedImage.TYPE_INT_RGB) return src;
        BufferedImage rgb = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return rgb;
    }

    private static int[] findOpaqueRowSpan(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        int minY = h;
        int maxY = -1;
        for (int y = 0; y < h; y++) {
            boolean rowHasPixel = false;
            for (int x = 0; x < w; x += 4) {
                if (((img.getRGB(x, y) >>> 24) & 0xFF) > 0) {
                    rowHasPixel = true;
                    break;
                }
            }
            if (!rowHasPixel) {
                for (int x = 1; x < w; x += 4) {
                    if (((img.getRGB(x, y) >>> 24) & 0xFF) > 0) {
                        rowHasPixel = true;
                        break;
                    }
                }
            }
            if (rowHasPixel) {
                if (y < minY) minY = y;
                maxY = y;
            }
        }
        if (maxY < minY) return new int[]{0, Math.max(0, h - 1)};
        return new int[]{minY, maxY};
    }

    private static BufferedImage cropVerticalRows(BufferedImage src, int minY, int maxY) {
        int h = maxY - minY + 1;
        if (minY == 0 && h >= src.getHeight()) return src;
        BufferedImage cropped = new BufferedImage(src.getWidth(), h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = cropped.createGraphics();
        g.drawImage(src, 0, 0, src.getWidth(), h, 0, minY, src.getWidth(), maxY + 1, null);
        g.dispose();
        return cropped;
    }

    private void renderAtmosphere(Graphics2D g, GameConfig.BiomeDef biome, int camX, int camY) {
        if (cachedAmbientOverlayCol != null) {
            g.setColor(cachedAmbientOverlayCol);
            g.fillRect(0, 0, Constants.VIEW_W, Constants.VIEW_H);
        }

        int t = Constants.TILE;
        for (int i = 0, n = torchCoords.size(); i < n; i++) {
            int[] pos = torchCoords.get(i);
            int lx = pos[0] * t + t / 2 - camX;
            if (lx < -60 || lx > Constants.VIEW_W + 60) continue;
            int ly = pos[1] * t + t / 3 - camY;
            g.setColor(cachedOuterGlowCol);
            g.fillOval(lx - 48, ly - 48, 96, 96);
            g.setColor(cachedInnerGlowCol);
            g.fillOval(lx - 24, ly - 24, 48, 48);
        }
        for (int si = 0, sn = structures.size(); si < sn; si++) {
            BuildingStructure s = structures.get(si);
            if (!s.isWithinViewport(camX, camY, Constants.VIEW_W, Constants.VIEW_H)) continue;
            List<Point> pts = s.getLightSources();
            for (int pi = 0, pn = pts.size(); pi < pn; pi++) {
                Point pt = pts.get(pi);
                int lx = pt.x - camX;
                if (lx < -50 || lx > Constants.VIEW_W + 50) continue;
                int ly = pt.y - camY;
                g.setColor(cachedOuterGlowCol);
                g.fillOval(lx - 38, ly - 38, 76, 76);
            }
        }

        g.setColor(cachedDotCol);
        for (int i = 0, n = ambientDots.size(); i < n; i++) {
            AmbientDot d = ambientDots.get(i);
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

    public NPC getKingAldricNpc() { return kingAldricNpc; }
    public List<Rectangle> getBouncePads() { return bouncePads; }
    public int getExitFloorRow() { return exitFloorRow; }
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
    public boolean hasActiveCombat() {
        if (type == Type.STAGE_2_OBSERVATORY) return winstonBossActive;
        return !isTutorialRoom() && !isMerchantSanctuary() && !cleared;
    }

    public boolean isObservatoryRoom() { return type == Type.STAGE_2_OBSERVATORY; }
    public BuildingStructure getLunarHatch() { return lunarHatch; }
    public BuildingStructure getMoonArchiveConsole() { return moonArchiveConsole; }
    public BuildingStructure getObservatoryCore() { return observatoryCore; }
    public WinstonBossEnemy getWinstonBoss() { return winstonBoss; }
    public boolean hasActiveWinstonBoss() { return winstonBossActive; }
    public NPC getObservatoryWinstonNpc() { return observatoryWinstonNpc; }

    public boolean isNearLunarHatch(double px, double py) {
        return lunarHatch != null && Math.hypot(px - (lunarHatch.getX() + 20), py - (lunarHatch.getGroundY() - 16)) < 68.0;
    }

    public boolean isNearObservatoryExitLadder(double px, double py) {
        return type == Type.STAGE_2_OBSERVATORY && Math.abs(px - (3.5 * Constants.TILE)) < 58.0;
    }

    public boolean isNearMoonArchiveConsole(double px, double py) {
        return type == Type.STAGE_2_OBSERVATORY && moonArchiveConsole != null
                && Math.hypot(px - (moonArchiveConsole.getX() + 34), py - (moonArchiveConsole.getGroundY() - 24)) < 74.0;
    }

    public boolean isNearObservatoryCore(double px, double py) {
        return type == Type.STAGE_2_OBSERVATORY && observatoryCore != null
                && Math.hypot(px - (observatoryCore.getX() + 36), py - (observatoryCore.getGroundY() - 40)) < 110.0;
    }
    public Type getType() { return type; }
    public String getTitle() { return title; }
    public int getTier() { return tier; }
    public String getBiomeId() { return biomeId; }
    public TileMap getMap() { return map; }
    public List<Enemy> getEnemies() { return enemies; }
    public List<NPC> getNpcs() { return npcs; }
    public NPC getPostStageNpc() { return postStageNpc; }
    public List<Rectangle> getStructurePlatforms() {
        if (arenaPlatforms.isEmpty()) return structurePlatforms;
        combinedPlatformsCache.clear();
        combinedPlatformsCache.addAll(structurePlatforms);
        for (ArenaPlatform ap : arenaPlatforms) {
            combinedPlatformsCache.add(ap.rect);
        }
        return combinedPlatformsCache;
    }
    public boolean hasMerchant() { return merchantNpc != null; }
    public int getStructureCount() { return structures.size(); }

    /** Structural & geometric fingerprint used to verify every room 1..5 per stage is distinct. */
    public String getLayoutSignature() {
        StringBuilder sb = new StringBuilder();
        sb.append(map.getCols()).append('x').append(map.getRows()).append('|');
        for (BuildingStructure s : structures) {
            sb.append(s.getKind().ordinal()).append('@').append(s.getX() / Constants.TILE).append(',');
        }
        sb.append('|');
        for (int r = 0; r < map.getRows(); r++) {
            for (int c = 0; c < map.getCols(); c++) {
                int fg = map.getForeground(c, r);
                if (fg == TileMap.WOOD_PLATFORM || fg == TileMap.SPIKES) {
                    sb.append(fg).append(':').append(c).append(',').append(r).append(';');
                }
            }
        }
        sb.append("|V").append(steamVents.size()).append("|B").append(boilingPoolColSpans.size());
        return sb.toString();
    }
    public NPC getMerchantNpc() { return merchantNpc; }
    public JuggernautEnemy getStageBoss() { return stageBoss; }
    public TrainingDummy getTrainingDummy() { return trainingDummies.isEmpty() ? null : trainingDummies.get(0); }
    public List<TrainingDummy> getTrainingDummies() { return trainingDummies; }
    public TrainingTurret getTrainingTurret() { return trainingTurret; }
    public Chest getChest() { return chest; }
    public boolean isCleared() { return cleared; }
    public boolean isPrincessRescued() { return princessRescued; }

    public void setSuppressTutorialPrompts(boolean suppress) { this.suppressTutorialPrompts = suppress; }
    public void notifyTutorialMoveOrDash() { if (isTutorialRoom()) tutMoveDashDone = true; }
    public void notifyTutorialSwitchOrHit() { if (isTutorialRoom()) tutSwitchStrikeDone = true; }
    public void notifyTutorialParryReflect() { if (isTutorialRoom()) tutParryDone = true; }
    public void notifyTutorialSignature() { if (isTutorialRoom()) tutSignatureDone = true; }
}
