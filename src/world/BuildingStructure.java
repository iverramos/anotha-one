package world;

import rendering.SpriteManager;
import utilities.Constants;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Non-blocky architectural and environmental structures rendered using layered Java2D Polygons,
 * angled timber trusses, arched doorways/windows, and asymmetric silhouettes rather than grid tiles.
 * Supplies separate one-way Rectangle platforms aligned with rooftops, tree limbs, and catwalks.
 */
public final class BuildingStructure {
    public enum Kind {
        OUTSKIRTS_COTTAGE,
        BURNING_WAGON,
        WATCHTOWER_BARN,
        WEEPING_TREE,
        RANGER_SHRINE,
        RUINED_HOUSE,
        COLLAPSED_BELL_TOWER,
        MERCHANT_OUTPOST,
        OBSIDIAN_GATEHOUSE,
        RUNIC_MONOLITH,
        ARCANE_BOILER,
        FOUNDRY_GANTRY,
        FOUNDRY_PIPE_HORIZONTAL,
        FOUNDRY_PIPE_ANGLED,
        FOUNDRY_PIPE_ANGLED_REV,
        CISTERN_AQUEDUCT,
        COURTYARD_ARCH_BRIDGE,
        COURTYARD_STAIRCASE,
        IVY_COLONNADE,
        GRAND_CASTLE_DOOR,
        CITADEL_STAIRCASE,
        LIBRARY_BOOKSHELF,
        BANQUET_TABLE,
        ROYAL_THRONE_DAIS,
        ELDORIA_GATE_TOWER,
        HARBOR_TIMBER_HOUSE,
        GOTHIC_STATUE,
        WOODEN_BARRICADE,
        MOSSY_BOULDER,
        GRAND_CITADEL_RAMP,
        CITY_FORTIFICATION_WALL,
        ROYAL_TOWNHOUSE_TALL,
        CATHEDRAL_CHAPEL,
        STREET_LAMP,
        STONE_FOUNTAIN,
        MARKET_STALL,
        HARBOR_CARGO,
        MOORED_MERCHANT_SHIP,
        LUNAR_OBSERVATORY_HATCH,
        MOON_ARCHIVE_CONSOLE,
        OBSERVATORY_ARCHIVE_CORE
    }

    private static final BasicStroke STROKE_2 = new BasicStroke(2f);
    private static final BasicStroke STROKE_2_2 = new BasicStroke(2.2f);
    private static final BasicStroke STROKE_2_5 = new BasicStroke(2.5f);
    private static final BasicStroke STROKE_3 = new BasicStroke(3f);
    private static final BasicStroke STROKE_4 = new BasicStroke(4f);
    private static final BasicStroke STROKE_7_ROUND = new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

    private static final Color COL_FLAME_OUTER = new Color(0xe85a1c);
    private static final Color COL_FLAME_INNER = new Color(0xffdf68);
    private static final Color COL_TORCH_OUTER = new Color(0xff9a2e);
    private static final Color COL_TORCH_INNER = new Color(0xfff085);
    private static final Color COL_BANNER_RED  = new Color(0xc72838);
    private static final Color COL_BANNER_BLUE = new Color(0x286ae0);
    private static final Color COL_BANNER_GOLD = new Color(0xfabc2a);
    private static final Color COL_IVY_LEAF    = new Color(0x3a7a4f);
    private static final Color COL_DOOR_WOOD   = new Color(0x473428);
    private static final Color COL_SIGIL_VIO   = new Color(0xad47f0);
    private static final Color COL_SMOKE_0     = new Color(220, 225, 235, 115);
    private static final Color COL_SMOKE_1     = new Color(210, 218, 230, 82);
    private static final Color COL_SMOKE_2     = new Color(200, 210, 224, 52);
    private static final Color COL_LAMP_HALO   = new Color(255, 210, 96, 52);
    private static final Color COL_WATER_ARC   = new Color(118, 212, 245, 215);
    private static final Color COL_WATER_FOAM  = new Color(225, 248, 255, 230);

    private final Kind kind;
    private final int x;
    private final int groundY;
    private final SpriteManager sprites;
    private final List<Rectangle> platforms = new ArrayList<>();
    private final List<Point> lightSources = new ArrayList<>();
    private double doorOpenProgress = 0.0;

    private BufferedImage staticCache;
    private int cacheOffX, cacheOffY, cacheW, cacheH;
    private final int[] polyX3 = new int[3];
    private final int[] polyY3 = new int[3];
    private final int[] polyX5 = new int[5];
    private final int[] polyY5 = new int[5];

    public BuildingStructure(Kind kind, int x, int groundY) {
        this(kind, x, groundY, null);
    }

    public BuildingStructure(Kind kind, int x, int groundY, SpriteManager sprites) {
        this.kind = kind;
        this.x = x;
        this.groundY = groundY;
        this.sprites = sprites;
        buildLayout();
        computeCacheBounds();
    }

    public void releaseCache() {
        staticCache = null;
    }

    private void computeCacheBounds() {
        switch (kind) {
            case OUTSKIRTS_COTTAGE:       cacheOffX = -18; cacheOffY = -162; cacheW = 192; cacheH = 166; break;
            case BURNING_WAGON:           cacheOffX = 0;   cacheOffY = -74;  cacheW = 112; cacheH = 78;  break;
            case WATCHTOWER_BARN:         cacheOffX = 2;   cacheOffY = -222; cacheW = 126; cacheH = 226; break;
            case WEEPING_TREE:            cacheOffX = -72; cacheOffY = -204; cacheW = 196; cacheH = 208; break;
            case RANGER_SHRINE:           cacheOffX = -10; cacheOffY = -100; cacheW = 122; cacheH = 104; break;
            case RUINED_HOUSE:            cacheOffX = 0;   cacheOffY = -140; cacheW = 126; cacheH = 144; break;
            case COLLAPSED_BELL_TOWER:    cacheOffX = 4;   cacheOffY = -172; cacheW = 106; cacheH = 176; break;
            case MERCHANT_OUTPOST:        cacheOffX = -2;  cacheOffY = -140; cacheW = 170; cacheH = 144; break;
            case OBSIDIAN_GATEHOUSE:      cacheOffX = 0;   cacheOffY = -122; cacheW = 152; cacheH = 126; break;
            case RUNIC_MONOLITH:          cacheOffX = 0;   cacheOffY = -128; cacheW = 56;  cacheH = 132; break;
            case ARCANE_BOILER:           cacheOffX = 4;   cacheOffY = -184; cacheW = 102; cacheH = 188; break;
            case FOUNDRY_GANTRY:          cacheOffX = -4;  cacheOffY = -124; cacheW = 160; cacheH = 128; break;
            case FOUNDRY_PIPE_HORIZONTAL: cacheOffX = -4;  cacheOffY = -8;   cacheW = 186; cacheH = 34;  break;
            case FOUNDRY_PIPE_ANGLED:
            case FOUNDRY_PIPE_ANGLED_REV: cacheOffX = -4;  cacheOffY = -102; cacheW = 184; cacheH = 106; break;
            case CISTERN_AQUEDUCT:        cacheOffX = -4;  cacheOffY = -136; cacheW = 184; cacheH = 140; break;
            case COURTYARD_ARCH_BRIDGE:   cacheOffX = 0;   cacheOffY = -142; cacheW = 184; cacheH = 146; break;
            case COURTYARD_STAIRCASE:     cacheOffX = -4;  cacheOffY = -156; cacheW = 154; cacheH = 160; break;
            case IVY_COLONNADE:           cacheOffX = 0;   cacheOffY = -136; cacheW = 148; cacheH = 140; break;
            case GRAND_CASTLE_DOOR:       cacheOffX = -24; cacheOffY = -184; cacheW = 240; cacheH = 190; break;
            case CITADEL_STAIRCASE:       cacheOffX = -4;  cacheOffY = -178; cacheW = 210; cacheH = 182; break;
            case LIBRARY_BOOKSHELF:       cacheOffX = -8;  cacheOffY = -236; cacheW = 148; cacheH = 240; break;
            case BANQUET_TABLE:           cacheOffX = 0;   cacheOffY = -98;  cacheW = 186; cacheH = 102; break;
            case ROYAL_THRONE_DAIS:       cacheOffX = -4;  cacheOffY = -204; cacheW = 220; cacheH = 208; break;
            case ELDORIA_GATE_TOWER:      cacheOffX = -12; cacheOffY = -268; cacheW = 220; cacheH = 272; break;
            case HARBOR_TIMBER_HOUSE:     cacheOffX = -16; cacheOffY = -212; cacheW = 216; cacheH = 216; break;
            case GOTHIC_STATUE:           cacheOffX = -12; cacheOffY = -196; cacheW = 196; cacheH = 200; break;
            case WOODEN_BARRICADE:        cacheOffX = -4;  cacheOffY = -56;  cacheW = 92;  cacheH = 60;  break;
            case MOSSY_BOULDER:           cacheOffX = -4;  cacheOffY = -68;  cacheW = 104; cacheH = 72;  break;
            case GRAND_CITADEL_RAMP:      cacheOffX = -8;  cacheOffY = -690; cacheW = 2210; cacheH = 720; break;
            case CITY_FORTIFICATION_WALL: cacheOffX = -8;  cacheOffY = -236; cacheW = 240;  cacheH = 240; break;
            case ROYAL_TOWNHOUSE_TALL:    cacheOffX = -12; cacheOffY = -240; cacheW = 172;  cacheH = 244; break;
            case CATHEDRAL_CHAPEL:        cacheOffX = -12; cacheOffY = -282; cacheW = 204;  cacheH = 286; break;
            case STREET_LAMP:             cacheOffX = -16; cacheOffY = -114; cacheW = 48;   cacheH = 118; break;
            case STONE_FOUNTAIN:          cacheOffX = -4;  cacheOffY = -94;  cacheW = 132;  cacheH = 98;  break;
            case MARKET_STALL:            cacheOffX = -4;  cacheOffY = -96;  cacheW = 128;  cacheH = 100; break;
            case HARBOR_CARGO:            cacheOffX = -4;  cacheOffY = -58;  cacheW = 98;   cacheH = 62;  break;
            case MOORED_MERCHANT_SHIP:    cacheOffX = -16; cacheOffY = -254; cacheW = 232;  cacheH = 258; break;
            case LUNAR_OBSERVATORY_HATCH: cacheOffX = -36; cacheOffY = -44;  cacheW = 112;  cacheH = 52;  break;
            case MOON_ARCHIVE_CONSOLE:    cacheOffX = -8;  cacheOffY = -68;  cacheW = 84;   cacheH = 72;  break;
            case OBSERVATORY_ARCHIVE_CORE:cacheOffX = -24; cacheOffY = -156; cacheW = 120;  cacheH = 160; break;
        }
    }

    public void setDoorOpenProgress(double progress) {
        this.doorOpenProgress = Math.max(0.0, Math.min(1.0, progress));
    }

    public double getDoorOpenProgress() {
        return doorOpenProgress;
    }

    public int getX() { return x; }
    public int getGroundY() { return groundY; }

    private void buildLayout() {
        switch (kind) {
            case OUTSKIRTS_COTTAGE:
                // Stepped one-way platforms following the pitched cottage roof slopes + awning
                platforms.add(new Rectangle(x - 10, groundY - 96, 62, 10));
                platforms.add(new Rectangle(x + 28, groundY - 126, 92, 10));
                platforms.add(new Rectangle(x + 104, groundY - 96, 60, 10));
                lightSources.add(new Point(x + 48, groundY - 52));
                lightSources.add(new Point(x + 114, groundY - 52));
                break;
            case BURNING_WAGON:
                platforms.add(new Rectangle(x + 10, groundY - 52, 84, 10));
                lightSources.add(new Point(x + 56, groundY - 64));
                break;
            case WATCHTOWER_BARN:
                platforms.add(new Rectangle(x + 8, groundY - 92, 114, 10));
                platforms.add(new Rectangle(x + 30, groundY - 168, 70, 10));
                lightSources.add(new Point(x + 65, groundY - 135));
                break;
            case WEEPING_TREE:
                // Asymmetric wide canopy branch platforms for twilight woods traversal
                platforms.add(new Rectangle(x - 66, groundY - 84, 88, 10));
                platforms.add(new Rectangle(x + 14, groundY - 122, 104, 10));
                platforms.add(new Rectangle(x - 36, groundY - 166, 92, 10));
                lightSources.add(new Point(x - 24, groundY - 96));
                lightSources.add(new Point(x + 76, groundY - 134));
                break;
            case RANGER_SHRINE:
                platforms.add(new Rectangle(x + 4, groundY - 68, 92, 10));
                lightSources.add(new Point(x + 50, groundY - 46));
                break;
            case RUINED_HOUSE:
                platforms.add(new Rectangle(x - 6, groundY - 84, 68, 10));
                platforms.add(new Rectangle(x + 44, groundY - 118, 66, 10));
                lightSources.add(new Point(x + 28, groundY - 46));
                break;
            case COLLAPSED_BELL_TOWER:
                platforms.add(new Rectangle(x + 8, groundY - 88, 96, 10));
                platforms.add(new Rectangle(x + 18, groundY - 166, 76, 10));
                lightSources.add(new Point(x + 56, groundY - 140));
                break;
            case MERCHANT_OUTPOST:
                platforms.add(new Rectangle(x + 8, groundY - 96, 148, 10));
                lightSources.add(new Point(x + 28, groundY - 66));
                lightSources.add(new Point(x + 132, groundY - 66));
                break;
            case OBSIDIAN_GATEHOUSE:
                platforms.add(new Rectangle(x + 12, groundY - 116, 126, 10));
                lightSources.add(new Point(x + 36, groundY - 78));
                lightSources.add(new Point(x + 114, groundY - 78));
                break;
            case RUNIC_MONOLITH:
                platforms.add(new Rectangle(x + 4, groundY - 98, 48, 10));
                lightSources.add(new Point(x + 28, groundY - 64));
                break;
            case ARCANE_BOILER:
                platforms.add(new Rectangle(x + 4, groundY - 88, 102, 10));
                platforms.add(new Rectangle(x + 24, groundY - 142, 62, 10));
                lightSources.add(new Point(x + 55, groundY - 52));
                break;
            case FOUNDRY_GANTRY:
                platforms.add(new Rectangle(x, groundY - 96, 152, 10));
                lightSources.add(new Point(x + 76, groundY - 112));
                break;
            case FOUNDRY_PIPE_HORIZONTAL:
                // Solid standable horizontal metallic pipe at groundY
                platforms.add(new Rectangle(x, groundY, 176, 16));
                lightSources.add(new Point(x + 88, groundY - 10));
                break;
            case FOUNDRY_PIPE_ANGLED:
                // Angled climbing pipe ascending left -> right with 4 stepped standable segments
                platforms.add(new Rectangle(x, groundY - 22, 48, 12));
                platforms.add(new Rectangle(x + 42, groundY - 48, 48, 12));
                platforms.add(new Rectangle(x + 84, groundY - 74, 48, 12));
                platforms.add(new Rectangle(x + 126, groundY - 100, 50, 12));
                break;
            case FOUNDRY_PIPE_ANGLED_REV:
                platforms.add(new Rectangle(x, groundY - 100, 50, 12));
                platforms.add(new Rectangle(x + 42, groundY - 74, 48, 12));
                platforms.add(new Rectangle(x + 84, groundY - 48, 48, 12));
                platforms.add(new Rectangle(x + 126, groundY - 22, 48, 12));
                break;
            case CISTERN_AQUEDUCT:
                // Stone & copper hydro-bridge suspended above boiling water
                platforms.add(new Rectangle(x, groundY - 104, 176, 14));
                lightSources.add(new Point(x + 88, groundY - 124));
                break;
            case COURTYARD_ARCH_BRIDGE:
                platforms.add(new Rectangle(x + 8, groundY - 92, 164, 12));
                lightSources.add(new Point(x + 28, groundY - 118));
                lightSources.add(new Point(x + 152, groundY - 118));
                break;
            case COURTYARD_STAIRCASE:
                platforms.add(new Rectangle(x, groundY - 36, 48, 10));
                platforms.add(new Rectangle(x + 40, groundY - 72, 48, 10));
                platforms.add(new Rectangle(x + 80, groundY - 108, 64, 10));
                lightSources.add(new Point(x + 112, groundY - 134));
                break;
            case IVY_COLONNADE:
                platforms.add(new Rectangle(x + 6, groundY - 122, 132, 12));
                lightSources.add(new Point(x + 72, groundY - 78));
                break;
            case GRAND_CASTLE_DOOR:
                platforms.add(new Rectangle(x - 14, groundY - 168, 220, 12));
                lightSources.add(new Point(x - 4, groundY - 110));
                lightSources.add(new Point(x + 196, groundY - 110));
                break;
            case CITADEL_STAIRCASE:
                platforms.add(new Rectangle(x, groundY - 42, 62, 10));
                platforms.add(new Rectangle(x + 54, groundY - 84, 62, 10));
                platforms.add(new Rectangle(x + 108, groundY - 126, 92, 10));
                lightSources.add(new Point(x + 154, groundY - 156));
                break;
            case LIBRARY_BOOKSHELF:
                platforms.add(new Rectangle(x + 6, groundY - 78, 120, 10));
                platforms.add(new Rectangle(x + 6, groundY - 154, 120, 10));
                platforms.add(new Rectangle(x + 16, groundY - 228, 100, 10));
                lightSources.add(new Point(x + 66, groundY - 188));
                break;
            case BANQUET_TABLE:
                platforms.add(new Rectangle(x + 6, groundY - 56, 172, 12));
                lightSources.add(new Point(x + 52, groundY - 84));
                lightSources.add(new Point(x + 132, groundY - 84));
                break;
            case ROYAL_THRONE_DAIS:
                platforms.add(new Rectangle(x, groundY - 24, 210, 10));
                platforms.add(new Rectangle(x + 28, groundY - 48, 154, 10));
                lightSources.add(new Point(x + 20, groundY - 120));
                lightSources.add(new Point(x + 190, groundY - 120));
                break;
            case ELDORIA_GATE_TOWER:
                platforms.add(new Rectangle(x + 12, groundY - 160, 168, 12));
                lightSources.add(new Point(x + 20, groundY - 90));
                lightSources.add(new Point(x + 172, groundY - 90));
                break;
            case HARBOR_TIMBER_HOUSE:
                platforms.add(new Rectangle(x - 4, groundY - 134, 188, 10));
                platforms.add(new Rectangle(x + 28, groundY - 172, 124, 10));
                lightSources.add(new Point(x + 36, groundY - 104));
                lightSources.add(new Point(x + 144, groundY - 104));
                break;
            case GOTHIC_STATUE:
                platforms.add(new Rectangle(x + 46, groundY - 26, 80, 10));
                lightSources.add(new Point(x + 86, groundY - 136));
                break;
            case WOODEN_BARRICADE:
                platforms.add(new Rectangle(x + 8, groundY - 38, 68, 10));
                break;
            case MOSSY_BOULDER:
                platforms.add(new Rectangle(x + 12, groundY - 46, 72, 10));
                lightSources.add(new Point(x + 48, groundY - 26));
                break;
            case GRAND_CITADEL_RAMP:
                // Ornate torch light sources on all 4 intermediate staircase landings + base & summit
                for (int[] lp : new int[][]{
                        {192, -64}, {448, -160}, {960, -288}, {1472, -416}, {1984, -544}
                }) {
                    lightSources.add(new Point(x + lp[0], groundY + lp[1]));
                }
                break;
            case CITY_FORTIFICATION_WALL:
                platforms.add(new Rectangle(x, groundY - 180, 224, 12));
                lightSources.add(new Point(x + 42, groundY - 114));
                lightSources.add(new Point(x + 182, groundY - 114));
                break;
            case ROYAL_TOWNHOUSE_TALL:
                platforms.add(new Rectangle(x + 2, groundY - 144, 144, 10));
                platforms.add(new Rectangle(x + 22, groundY - 190, 104, 10));
                lightSources.add(new Point(x + 42, groundY - 96));
                lightSources.add(new Point(x + 106, groundY - 148));
                break;
            case CATHEDRAL_CHAPEL:
                platforms.add(new Rectangle(x + 4, groundY - 134, 172, 10));
                lightSources.add(new Point(x + 90, groundY - 154));
                break;
            case STREET_LAMP:
                lightSources.add(new Point(x + 8, groundY - 94));
                break;
            case STONE_FOUNTAIN:
                platforms.add(new Rectangle(x + 12, groundY - 34, 100, 10));
                break;
            case MARKET_STALL:
                platforms.add(new Rectangle(x + 4, groundY - 82, 112, 10));
                lightSources.add(new Point(x + 60, groundY - 64));
                break;
            case HARBOR_CARGO:
                platforms.add(new Rectangle(x + 6, groundY - 40, 78, 10));
                break;
            case MOORED_MERCHANT_SHIP:
                lightSources.add(new Point(x + 30, groundY - 56));
                break;
            case LUNAR_OBSERVATORY_HATCH:
                lightSources.add(new Point(x + 20, groundY - 12));
                break;
            case MOON_ARCHIVE_CONSOLE:
                lightSources.add(new Point(x + 34, groundY - 36));
                break;
            case OBSERVATORY_ARCHIVE_CORE:
                platforms.add(new Rectangle(x - 10, groundY - 82, 92, 10));
                lightSources.add(new Point(x + 36, groundY - 96));
                break;
        }
    }

    public boolean isWithinViewport(int camX, int camY, int viewW, int viewH) {
        int rx = x - camX;
        if (rx + cacheOffX + cacheW < -48 || rx + cacheOffX > viewW + 48) return false;
        int ry = groundY - camY;
        return !(ry + cacheOffY > viewH + 48 || ry + cacheOffY + cacheH < -48);
    }

    public void render(Graphics2D g, int camX, int camY, double animTime) {
        if (!isWithinViewport(camX, camY, Constants.VIEW_W, Constants.VIEW_H)) return;
        int rx = x - camX;
        int ry = groundY - camY;

        if (staticCache == null) {
            ensureStaticCache();
        }
        g.drawImage(staticCache, rx + cacheOffX, ry + cacheOffY, null);
        drawAnimatedOverlay(g, rx, ry, animTime);
    }

    private void ensureStaticCache() {
        BufferedImage img = new BufferedImage(cacheW, cacheH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D cg = img.createGraphics();
        cg.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        int bx = -cacheOffX;
        int by = -cacheOffY;
        switch (kind) {
            case OUTSKIRTS_COTTAGE:       drawOutskirtsCottageStatic(cg, bx, by); break;
            case BURNING_WAGON:           drawBurningWagonStatic(cg, bx, by); break;
            case WATCHTOWER_BARN:         drawWatchtowerBarnStatic(cg, bx, by); break;
            case WEEPING_TREE:            drawWeepingTreeStatic(cg, bx, by); break;
            case RANGER_SHRINE:           drawRangerShrineStatic(cg, bx, by); break;
            case RUINED_HOUSE:            drawRuinedHouse(cg, bx, by); break;
            case COLLAPSED_BELL_TOWER:    drawCollapsedBellTower(cg, bx, by); break;
            case MERCHANT_OUTPOST:        drawMerchantOutpostStatic(cg, bx, by); break;
            case OBSIDIAN_GATEHOUSE:      drawObsidianGatehouseStatic(cg, bx, by); break;
            case RUNIC_MONOLITH:          drawRunicMonolithStatic(cg, bx, by); break;
            case ARCANE_BOILER:           drawArcaneBoilerStatic(cg, bx, by); break;
            case FOUNDRY_GANTRY:          drawFoundryGantry(cg, bx, by); break;
            case FOUNDRY_PIPE_HORIZONTAL: drawFoundryPipeHorizontal(cg, bx, by); break;
            case FOUNDRY_PIPE_ANGLED:     drawFoundryPipeAngled(cg, bx, by, false); break;
            case FOUNDRY_PIPE_ANGLED_REV: drawFoundryPipeAngled(cg, bx, by, true); break;
            case CISTERN_AQUEDUCT:        drawCisternAqueductStatic(cg, bx, by); break;
            case COURTYARD_ARCH_BRIDGE:   drawCourtyardArchBridgeStatic(cg, bx, by); break;
            case COURTYARD_STAIRCASE:     drawCourtyardStaircaseStatic(cg, bx, by); break;
            case IVY_COLONNADE:           drawIvyColonnadeStatic(cg, bx, by); break;
            case GRAND_CASTLE_DOOR:       drawGrandCastleDoorStatic(cg, bx, by); break;
            case CITADEL_STAIRCASE:       drawCitadelStaircaseStatic(cg, bx, by); break;
            case LIBRARY_BOOKSHELF:       drawLibraryBookshelfStatic(cg, bx, by); break;
            case BANQUET_TABLE:           drawBanquetTableStatic(cg, bx, by); break;
            case ROYAL_THRONE_DAIS:       drawRoyalThroneDaisStatic(cg, bx, by); break;
            case ELDORIA_GATE_TOWER:      drawEldoriaGateTowerStatic(cg, bx, by); break;
            case HARBOR_TIMBER_HOUSE:     drawHarborTimberHouseStatic(cg, bx, by); break;
            case GOTHIC_STATUE:           drawGothicStatueStatic(cg, bx, by); break;
            case WOODEN_BARRICADE:        drawWoodenBarricadeStatic(cg, bx, by); break;
            case MOSSY_BOULDER:           drawMossyBoulderStatic(cg, bx, by); break;
            case GRAND_CITADEL_RAMP:      drawGrandCitadelRampStatic(cg, bx, by); break;
            case CITY_FORTIFICATION_WALL: drawCityFortificationWallStatic(cg, bx, by); break;
            case ROYAL_TOWNHOUSE_TALL:    drawRoyalTownhouseTallStatic(cg, bx, by); break;
            case CATHEDRAL_CHAPEL:        drawCathedralChapelStatic(cg, bx, by); break;
            case STREET_LAMP:             drawStreetLampStatic(cg, bx, by); break;
            case STONE_FOUNTAIN:          drawStoneFountainStatic(cg, bx, by); break;
            case MARKET_STALL:            drawMarketStallStatic(cg, bx, by); break;
            case HARBOR_CARGO:            drawHarborCargoStatic(cg, bx, by); break;
            case MOORED_MERCHANT_SHIP:    drawMooredMerchantShipStatic(cg, bx, by); break;
            case LUNAR_OBSERVATORY_HATCH: drawLunarHatchStatic(cg, bx, by); break;
            case MOON_ARCHIVE_CONSOLE:    drawMoonArchiveConsoleStatic(cg, bx, by); break;
            case OBSERVATORY_ARCHIVE_CORE:drawObservatoryCoreStatic(cg, bx, by); break;
        }
        cg.dispose();
        staticCache = img;
    }

    private void drawAnimatedOverlay(Graphics2D g, int rx, int ry, double t) {
        Stroke oldStroke = g.getStroke();
        switch (kind) {
            case OUTSKIRTS_COTTAGE:
                for (int s = 0; s < 3; s++) {
                    int sy = ry - 166 - (int) (((t * 18 + s * 14) % 36));
                    int sx = rx + 108 + (int) Math.round(Math.sin(t * 2 + s) * 4);
                    g.setColor(new Color(220, 225, 235, 110 - s * 28));
                    g.fillOval(sx, sy, 10, 8);
                }
                break;
            case BURNING_WAGON:
                for (int i = 0; i < 4; i++) {
                    int fx = rx + 30 + i * 16;
                    int fh = 16 + (int) Math.round(Math.sin(t * 11 + i * 2.1) * 5);
                    polyX3[0] = fx - 8; polyX3[1] = fx;           polyX3[2] = fx + 8;
                    polyY3[0] = ry - 46; polyY3[1] = ry - 46 - fh; polyY3[2] = ry - 46;
                    g.setColor(COL_FLAME_OUTER);
                    g.fillPolygon(polyX3, polyY3, 3);
                    g.setColor(COL_FLAME_INNER);
                    g.fillOval(fx - 3, ry - 54, 6, 8);
                }
                break;
            case WATCHTOWER_BARN: {
                int wave = (int) Math.round(Math.sin(t * 4) * 3);
                polyX5[0] = rx + 56; polyX5[1] = rx + 74; polyX5[2] = rx + 74 + wave; polyX5[3] = rx + 65; polyX5[4] = rx + 56 + wave;
                polyY5[0] = ry - 88; polyY5[1] = ry - 88; polyY5[2] = ry - 48;        polyY5[3] = ry - 58; polyY5[4] = ry - 48;
                g.setColor(COL_BANNER_RED);
                g.fillPolygon(polyX5, polyY5, 5);
                g.setColor(COL_BANNER_GOLD);
                g.fillOval(rx + 61, ry - 78, 8, 8);
                break;
            }
            case WEEPING_TREE: {
                g.setColor(COL_IVY_LEAF);
                g.setStroke(STROKE_2_2);
                int[] canX = {-24, 66, 10};
                int[] canY = {-92, -130, -172};
                int[] canW = {54, 58, 56};
                for (int i = 0; i < 3; i++) {
                    int half = canW[i] / 2;
                    for (int vx = -half + 6; vx <= half - 6; vx += 10) {
                        int sway = (int) Math.round(Math.sin(t * 2.2 + vx) * 3);
                        g.drawLine(rx + canX[i] + vx, ry + canY[i] + 6, rx + canX[i] + vx + sway, ry + canY[i] + 34);
                    }
                }
                break;
            }
            case RANGER_SHRINE: {
                double glow = 0.7 + 0.3 * Math.sin(t * 5);
                g.setColor(new Color(100, 255, 190, (int) (180 * glow)));
                g.fillOval(rx + 42, ry - 52, 16, 22);
                break;
            }
            case MERCHANT_OUTPOST: {
                double sway = Math.sin(t * 3.0) * 2.0;
                g.setColor(new Color(0xffe178));
                g.fillOval((int) (rx + 22 + sway), ry - 78, 12, 16);
                g.fillOval((int) (rx + 128 - sway), ry - 78, 12, 16);
                break;
            }
            case OBSIDIAN_GATEHOUSE: {
                int pulse = (int) (170 + 70 * Math.sin(t * 4));
                g.setColor(new Color(58, 214, 242, pulse));
                g.fillRect(rx + 28, ry - 96, 6, 72);
                g.fillRect(rx + 116, ry - 96, 6, 72);
                break;
            }
            case RUNIC_MONOLITH: {
                int pulse = (int) (180 + 70 * Math.sin(t * 5));
                g.setColor(new Color(58, 214, 242, pulse));
                g.setStroke(STROKE_2_5);
                g.drawLine(rx + 28, ry - 94, rx + 28, ry - 26);
                g.drawLine(rx + 18, ry - 70, rx + 38, ry - 52);
                g.drawLine(rx + 38, ry - 70, rx + 18, ry - 52);
                break;
            }
            case ARCANE_BOILER: {
                int glow = (int) (200 + 55 * Math.sin(t * 9));
                g.setColor(new Color(255, 130, 30, glow));
                g.fillOval(rx + 39, ry - 60, 32, 32);
                g.setColor(COL_YELLOW_INNER);
                g.fillOval(rx + 47, ry - 52, 16, 16);
                break;
            }
            case CISTERN_AQUEDUCT: {
                int pulse = (int) (190 + 50 * Math.sin(t * 7));
                g.setColor(new Color(255, 165, 65, pulse));
                g.fillOval(rx + 82, ry - 130, 12, 16);
                break;
            }
            case COURTYARD_ARCH_BRIDGE:
                drawGoldenTorchFlame(g, rx + 22, ry - 118, x + 22, t);
                drawGoldenTorchFlame(g, rx + 156, ry - 118, x + 156, t);
                break;
            case COURTYARD_STAIRCASE:
                drawGoldenTorchFlame(g, rx + 112, ry - 134, x + 112, t);
                break;
            case IVY_COLONNADE: {
                int sway = (int) Math.round(Math.sin(t * 2.5) * 4);
                polyX5[0] = rx + 56; polyX5[1] = rx + 88; polyX5[2] = rx + 88 + sway; polyX5[3] = rx + 72 + sway; polyX5[4] = rx + 56 + sway;
                polyY5[0] = ry - 114; polyY5[1] = ry - 114; polyY5[2] = ry - 52; polyY5[3] = ry - 38; polyY5[4] = ry - 52;
                g.setColor(new Color(0x9b2442));
                g.fillPolygon(polyX5, polyY5, 5);
                g.setColor(COL_BANNER_GOLD);
                g.fillOval(rx + 65 + sway / 2, ry - 94, 14, 14);
                drawGoldenTorchFlame(g, rx + 72, ry - 102, x + 72, t);
                break;
            }
            case GRAND_CASTLE_DOOR: {
                int doorX = rx + 26;
                int doorY = ry - 138;
                int doorW = 140;
                int doorH = 138;
                if (doorOpenProgress > 0.05) {
                    int glowAlpha = (int) Math.min(220, 70 + 150 * doorOpenProgress);
                    g.setColor(new Color(250, 188, 42, glowAlpha));
                    g.fillArc(doorX + 12, doorY + 12, doorW - 24, 72, 0, 180);
                    g.fillRect(doorX + 12, doorY + 48, doorW - 24, doorH - 48);
                }
                int leafSpan = (int) Math.round((doorW / 2.0) * (1.0 - doorOpenProgress * 0.88));
                if (leafSpan > 4) {
                    g.setStroke(STROKE_2_5);
                    g.setColor(COL_DOOR_WOOD);
                    g.fillRect(doorX, doorY + 42, leafSpan, doorH - 42);
                    g.setColor(COL_BANNER_GOLD);
                    g.drawRect(doorX + 2, doorY + 44, Math.max(2, leafSpan - 4), doorH - 46);

                    int rightStart = doorX + doorW - leafSpan;
                    g.setColor(COL_DOOR_WOOD);
                    g.fillRect(rightStart, doorY + 42, leafSpan, doorH - 42);
                    g.setColor(COL_BANNER_GOLD);
                    g.drawRect(rightStart + 2, doorY + 44, Math.max(2, leafSpan - 4), doorH - 46);
                }
                if (doorOpenProgress < 0.25) {
                    g.setColor(new Color(250, 188, 42, 220));
                    g.fillOval(rx + 84, ry - 72, 24, 24);
                    g.setColor(COL_SIGIL_VIO);
                    g.fillOval(rx + 90, ry - 66, 12, 12);
                }
                drawGoldenTorchFlame(g, rx - 4, ry - 110, x - 4, t);
                drawGoldenTorchFlame(g, rx + 196, ry - 110, x + 196, t);
                break;
            }
            case CITADEL_STAIRCASE:
                drawGoldenTorchFlame(g, rx + 154, ry - 156, x + 154, t);
                break;
            case LIBRARY_BOOKSHELF:
                drawGoldenTorchFlame(g, rx + 66, ry - 188, x + 66, t);
                break;
            case BANQUET_TABLE:
                drawGoldenTorchFlame(g, rx + 52, ry - 74, x + 52, t);
                drawGoldenTorchFlame(g, rx + 132, ry - 74, x + 132, t);
                break;
            case ROYAL_THRONE_DAIS:
                drawGoldenTorchFlame(g, rx + 20, ry - 72, x + 20, t);
                drawGoldenTorchFlame(g, rx + 190, ry - 72, x + 190, t);
                break;
            case ELDORIA_GATE_TOWER: {
                int sway = (int) Math.round(Math.sin(t * 3.0) * 3);
                polyX5[0] = rx + 24; polyX5[1] = rx + 48; polyX5[2] = rx + 48 + sway; polyX5[3] = rx + 36 + sway; polyX5[4] = rx + 24 + sway;
                polyY5[0] = ry - 150; polyY5[1] = ry - 150; polyY5[2] = ry - 68; polyY5[3] = ry - 54; polyY5[4] = ry - 68;
                g.setColor(COL_BANNER_RED);
                g.fillPolygon(polyX5, polyY5, 5);
                g.setColor(COL_BANNER_GOLD);
                g.setStroke(STROKE_2);
                g.drawLine(rx + 29, ry - 134, rx + 43 + sway / 2, ry - 118);
                g.drawLine(rx + 43, ry - 134, rx + 29 + sway / 2, ry - 118);
                g.drawLine(rx + 29, ry - 112, rx + 43 + sway / 2, ry - 96);
                g.drawLine(rx + 43, ry - 112, rx + 29 + sway / 2, ry - 96);
                drawGoldenTorchFlame(g, rx + 20, ry - 90, x + 20, t);
                drawGoldenTorchFlame(g, rx + 172, ry - 90, x + 172, t);
                break;
            }
            case HARBOR_TIMBER_HOUSE:
                drawGoldenTorchFlame(g, rx + 48, ry - 70, x + 48, t);
                break;
            case GOTHIC_STATUE:
                drawGoldenTorchFlame(g, rx + 22, ry - 78, x + 22, t);
                drawGoldenTorchFlame(g, rx + 150, ry - 78, x + 150, t);
                break;
            case GRAND_CITADEL_RAMP: {
                // Swaying crimson royal banners & flickering torch flames on all 4 ornate landings!
                int[][] landingDecor = {
                        {384, -128}, {896, -256}, {1408, -384}, {1920, -512}
                };
                for (int i = 0; i < landingDecor.length; i++) {
                    int lx = rx + landingDecor[i][0];
                    int ly = ry + landingDecor[i][1];
                    int sway = (int) Math.round(Math.sin(t * 2.6 + i * 1.1) * 3);
                    drawRoyalBanner(g, lx + 20, ly - 128, 22, 72, sway);
                    drawRoyalBanner(g, lx + 86, ly - 128, 22, 72, -sway);
                    drawGoldenTorchFlame(g, lx + 12, ly - 44, x + landingDecor[i][0] + 12, t);
                    drawGoldenTorchFlame(g, lx + 116, ly - 44, x + landingDecor[i][0] + 116, t);
                }
                break;
            }
            case CITY_FORTIFICATION_WALL: {
                int sway1 = (int) Math.round(Math.sin(t * 2.8 + x) * 3);
                int sway2 = (int) Math.round(Math.sin(t * 2.8 + x + 1.4) * 3);
                drawRoyalBanner(g, rx + 72, ry - 166, 22, 74, sway1, true);
                drawRoyalBanner(g, rx + 132, ry - 166, 22, 74, sway2, false);
                drawGoldenTorchFlame(g, rx + 42, ry - 114, x + 42, t);
                drawGoldenTorchFlame(g, rx + 182, ry - 114, x + 182, t);
                break;
            }
            case ROYAL_TOWNHOUSE_TALL: {
                for (int s = 0; s < 3; s++) {
                    int sy = ry - 234 - (int) ((t * 16 + s * 12) % 30);
                    int sx = rx + 114 + (int) Math.round(Math.sin(t * 2.2 + s) * 3);
                    g.setColor(s == 0 ? COL_SMOKE_0 : (s == 1 ? COL_SMOKE_1 : COL_SMOKE_2));
                    g.fillOval(sx, sy, 9, 7);
                }
                break;
            }
            case CATHEDRAL_CHAPEL: {
                int sway = (int) Math.round(Math.sin(t * 2.6 + x) * 3);
                drawRoyalBanner(g, rx + 20, ry - 120, 18, 56, sway, true);
                drawRoyalBanner(g, rx + 142, ry - 120, 18, 56, -sway, true);
                break;
            }
            case STREET_LAMP: {
                int pulse = (int) Math.round(Math.sin(t * 9.0 + x) * 2);
                g.setColor(COL_LAMP_HALO);
                g.fillOval(rx - 10 - pulse, ry - 112 - pulse, 36 + pulse * 2, 36 + pulse * 2);
                g.setColor(COL_TORCH_OUTER);
                g.fillOval(rx + 3, ry - 100, 10, 12);
                g.setColor(COL_TORCH_INNER);
                g.fillOval(rx + 5, ry - 98, 6, 8);
                break;
            }
            case STONE_FOUNTAIN: {
                int splash = (int) ((t * 14) % 10);
                g.setColor(COL_WATER_ARC);
                g.setStroke(STROKE_2);
                g.drawArc(rx + 42, ry - 86, 20, 40, 20, 160);
                g.drawArc(rx + 62, ry - 86, 20, 40, 0, 160);
                g.setColor(COL_WATER_FOAM);
                g.fillRect(rx + 58, ry - 88 - (splash % 4), 8, 5);
                g.fillOval(rx + 36 + splash, ry - 32, 12, 4);
                g.fillOval(rx + 78 - splash, ry - 31, 10, 4);
                break;
            }
            case MARKET_STALL:
                drawGoldenTorchFlame(g, rx + 60, ry - 64, x + 60, t);
                break;
            case MOORED_MERCHANT_SHIP: {
                int sway = (int) Math.round(Math.sin(t * 3.4 + x) * 4);
                g.setColor(COL_BANNER_BLUE);
                polyX3[0] = rx + 72; polyX3[1] = rx + 72; polyX3[2] = rx + 98 + sway;
                polyY3[0] = ry - 242; polyY3[1] = ry - 230; polyY3[2] = ry - 236;
                g.fillPolygon(polyX3, polyY3, 3);
                g.setColor(COL_BANNER_RED);
                polyX3[0] = rx + 150; polyX3[1] = rx + 150; polyX3[2] = rx + 178 + sway;
                polyY3[0] = ry - 226; polyY3[1] = ry - 214; polyY3[2] = ry - 220;
                g.fillPolygon(polyX3, polyY3, 3);
                drawGoldenTorchFlame(g, rx + 26, ry - 64, x + 26, t);
                break;
            }
            case LUNAR_OBSERVATORY_HATCH: {
                double pulse = 0.55 + 0.45 * Math.sin(t * 3.8);
                // Clean uncorrupted crescent moon + 5 stars emblem glowing softly on brushed titanium plate
                g.setColor(new Color(150, 242, 255, (int) (140 + 95 * pulse)));
                g.fillOval(rx + 14, ry - 15, 10, 10);
                g.setColor(new Color(0x8896ab));
                g.fillOval(rx + 17, ry - 16, 8, 8);
                g.setColor(new Color(255, 234, 120, (int) (175 + 75 * pulse)));
                g.fillRect(rx + 25, ry - 14, 2, 2);
                g.fillRect(rx + 28, ry - 10, 2, 2);
                g.fillRect(rx + 24, ry - 7, 2, 2);
                g.fillRect(rx + 10, ry - 12, 2, 2);
                g.fillRect(rx + 11, ry - 7, 2, 2);
                if (doorOpenProgress > 0.15) {
                    // Open hatch shaft light
                    g.setColor(new Color(56, 168, 255, (int) (120 + 60 * pulse)));
                    g.fillRect(rx + 4, ry - 24, 32, 8);
                }
                break;
            }
            case MOON_ARCHIVE_CONSOLE: {
                int scrX = rx + 20, scrY = ry - 48;
                g.setColor(new Color(0x0f2438));
                g.fillRect(scrX, scrY, 28, 16);
                g.setColor(new Color(56, 168, 255, 200));
                int waveShift = (int) (t * 8) % 24;
                g.fillRect(scrX + 2, scrY + 7, 24, 2);
                g.setColor(new Color(0xa3f4ff));
                g.fillRect(scrX + 2 + waveShift, scrY + 4, 4, 8);
                g.fillOval(scrX + 9, scrY + 2, 6, 6);
                g.setColor(new Color(0x0f2438));
                g.fillOval(scrX + 11, scrY + 2, 5, 5);
                break;
            }
            case OBSERVATORY_ARCHIVE_CORE: {
                double pulse = 0.5 + 0.5 * Math.sin(t * 4.5);
                boolean disarmed = (doorOpenProgress >= 0.90);
                int cx = rx + 36, cy = ry - 86;
                int rad = disarmed ? 16 : (int) (20 + pulse * 5);
                g.setColor(disarmed ? new Color(56, 168, 255, 85) : new Color(150, 242, 255, 115));
                g.fillOval(cx - rad, cy - rad, rad * 2, rad * 2);
                g.setColor(disarmed ? new Color(0x5daeff) : new Color(0xfabc2a));
                g.setStroke(STROKE_2);
                g.drawOval(cx - rad - 5, cy - rad - 5, (rad + 5) * 2, (rad + 5) * 2);
                g.setColor(disarmed ? new Color(0xa3f4ff) : Color.WHITE);
                g.fillOval(cx - 8, cy - 8, 16, 16);
                break;
            }
            default:
                break;
        }
        g.setStroke(oldStroke);
    }

    private void drawRoyalBanner(Graphics2D g, int bx, int by, int bw, int bh, int sway) {
        drawRoyalBanner(g, bx, by, bw, bh, sway, false);
    }

    private void drawRoyalBanner(Graphics2D g, int bx, int by, int bw, int bh, int sway, boolean royalBlue) {
        polyX5[0] = bx;          polyX5[1] = bx + bw;        polyX5[2] = bx + bw + sway;
        polyX5[3] = bx + bw / 2 + sway; polyX5[4] = bx + sway;
        polyY5[0] = by;          polyY5[1] = by;             polyY5[2] = by + bh - 12;
        polyY5[3] = by + bh;     polyY5[4] = by + bh - 12;
        g.setColor(new Color(0x0c1015));
        g.fillPolygon(new int[]{polyX5[0] - 1, polyX5[1] + 1, polyX5[2] + 1, polyX5[3], polyX5[4] - 1},
                new int[]{polyY5[0] - 1, polyY5[1] - 1, polyY5[2] + 1, polyY5[3] + 2, polyY5[4] + 1}, 5);
        g.setColor(royalBlue ? COL_BANNER_BLUE : COL_BANNER_RED);
        g.fillPolygon(polyX5, polyY5, 5);
        // Gold vertical trim + crossed X heraldic emblem
        g.setColor(COL_BANNER_GOLD);
        g.fillRect(bx - 2, by - 3, bw + 4, 4);
        g.setStroke(STROKE_2);
        g.drawLine(bx + 5, by + 16, bx + bw - 5 + sway / 2, by + 30);
        g.drawLine(bx + bw - 5, by + 16, bx + 5 + sway / 2, by + 30);
        if (bh >= 64) {
            g.drawLine(bx + 5, by + 36, bx + bw - 5 + sway / 2, by + 50);
            g.drawLine(bx + bw - 5, by + 36, bx + 5 + sway / 2, by + 50);
        }
    }

    private static final Color COL_YELLOW_INNER = new Color(0xffea78);

    private void drawGoldenTorchFlame(Graphics2D g, int tx, int ty, int worldTx, double t) {
        int fl = (int) Math.round(Math.sin(t * 14 + worldTx) * 3);
        g.setColor(COL_TORCH_OUTER);
        g.fillOval(tx - 5, ty - 14 - Math.max(0, fl), 10, 14);
        g.setColor(COL_TORCH_INNER);
        g.fillOval(tx - 3, ty - 10, 6, 8);
    }

    private void drawOutskirtsCottageStatic(Graphics2D g, int rx, int ry) {
        // 1. Flush ground-anchored weathered slate stone plinth foundation (exact ry bottom)
        drawPixelMasonry(g, rx + 8, ry - 26, 130, 26, 0x454d5e, 0x2f3545, 0x1d212e, 0x0c1015, 16, 8);
        g.setColor(new Color(0x0c1015));
        g.fillRect(rx + 6, ry - 2, 134, 2); // grounded contact shadow

        // 2. Half-timbered weathered Tudor plaster wall flush atop plinth
        drawPixelTimberPlaster(g, rx + 10, ry - 90, 126, 64, 0xb8ad98, 0x9c917e, 0x7a7060, 0x3b2216, 0x0c1015);
        // Stone sill ledge separating plinth & timber wall
        g.setColor(new Color(0x666d80));
        g.fillRect(rx + 8, ry - 28, 130, 3);
        g.setColor(new Color(0x0c1015));
        g.drawRect(rx + 8, ry - 28, 130, 3);

        // 3. Arched gothic oak door seated flush on ry with stone threshold
        drawPixelGothicArch(g, rx + 58, ry - 58, 30, 58, 0x4f301e, 0x331d12, 0x6b6150, 0x0c1015, false);
        g.setColor(new Color(0x1f222b));
        g.fillRect(rx + 60, ry - 36, 26, 3);
        g.fillRect(rx + 60, ry - 16, 26, 3);
        g.setColor(COL_BANNER_GOLD);
        g.fillRect(rx + 78, ry - 26, 4, 4);

        // 4. Framed warm leaded arched windows
        drawPixelLeadedWindow(g, rx + 22, ry - 64, 22, 26, 0xffd266, 0xfff0a8);
        drawPixelLeadedWindow(g, rx + 102, ry - 64, 22, 26, 0xffd266, 0xfff0a8);

        // 5. Pixel-coursed brick chimney rising cleanly behind roof slope
        drawPixelMasonry(g, rx + 104, ry - 152, 18, 52, 0x733528, 0x54231a, 0x381510, 0x0c1015, 8, 6);
        g.setColor(new Color(0x6b7180));
        g.fillRect(rx + 101, ry - 156, 24, 6);
        g.setColor(new Color(0x0c1015));
        g.drawRect(rx + 101, ry - 156, 24, 6);

        // 6. Pitched shingled gable roof flush onto top timber beam (yBase = ry - 88)
        drawPixelShingledRoof(g, rx - 10, rx + 73, rx + 156, ry - 88, ry - 144,
                0xa3432e, 0x782a1e, 0x4a1712, 0x0c1015, true);
        drawPixelMossCluster(g, rx + 16, ry - 106, 24);
        drawPixelMossCluster(g, rx + 104, ry - 110, 20);
    }

    private void drawBurningWagonStatic(Graphics2D g, int rx, int ry) {
        // Slanted weathered plank supply wagon body
        Polygon bed = new Polygon(
                new int[]{rx + 8, rx + 96, rx + 102, rx + 14},
                new int[]{ry - 18, ry - 26, ry - 52, ry - 44}, 4);
        g.setColor(new Color(0x5c361e));
        g.fillPolygon(bed);
        g.setColor(new Color(0x3a2012));
        for (int i = 0; i < 3; i++) {
            g.drawLine(rx + 10 + i * 2, ry - 24 - i * 8, rx + 96 + i * 2, ry - 32 - i * 8);
        }
        g.setColor(new Color(0x0c1015));
        g.setStroke(STROKE_2);
        g.drawPolygon(bed);

        // Tattered canvas ribs
        g.setColor(new Color(0xb5a892));
        g.drawArc(rx + 18, ry - 66, 36, 36, 15, 165);
        g.drawArc(rx + 48, ry - 68, 36, 36, 10, 155);

        // Two iron-rimmed spoked wooden wheels
        drawWheel(g, rx + 26, ry - 16, 15);
        drawWheel(g, rx + 82, ry - 16, 15);
    }

    private void drawWatchtowerBarnStatic(Graphics2D g, int rx, int ry) {
        // Tapered stone-coursed base + timber watchtower
        drawPixelMasonry(g, rx + 16, ry - 78, 98, 78, 0x5c5b63, 0x45454d, 0x2e2e36, 0x0c1015, 16, 10);
        drawPixelWoodPlanks(g, rx + 22, ry - 162, 86, 84, 0x6b4a33, 0x4f3524, 0x332016, 0x0c1015);

        // Overhanging wooden gallery deck & crossed diagonal structural beams
        g.setColor(new Color(0x2e1c12));
        g.setStroke(STROKE_4);
        g.drawLine(rx + 20, ry - 8, rx + 110, ry - 88);
        g.drawLine(rx + 110, ry - 8, rx + 20, ry - 88);
        drawPixelWoodPlanks(g, rx + 8, ry - 94, 114, 10, 0x7a5438, 0x543824, 0x332014, 0x0c1015);

        // High lookout leaded gothic window
        drawPixelLeadedWindow(g, rx + 53, ry - 144, 24, 30, 0xffb838, 0xffea94);

        // Steep slate-blue shingled spire roof with gold finial
        drawPixelShingledRoof(g, rx + 8, rx + 65, rx + 122, ry - 160, ry - 216,
                0x52648a, 0x394766, 0x222b40, 0x0c1015, true);
        g.setColor(COL_BANNER_GOLD);
        g.fillRect(rx + 63, ry - 222, 4, 8);
    }

    private void drawWeepingTreeStatic(Graphics2D g, int rx, int ry) {
        if (sprites != null) {
            BufferedImage[] w = sprites.sprite("weeping_willow");
            if (w != null && w.length > 0) {
                g.drawImage(w[0], rx - 70, ry - 192, 224, 192, null);
                return;
            }
        }
        // Gnarled tapered trunk with curved buttress roots
        Polygon trunk = new Polygon(
                new int[]{rx - 22, rx + 36, rx + 24, rx + 54, rx + 18, rx - 46, rx - 10, rx - 14},
                new int[]{ry, ry, ry - 86, ry - 124, ry - 168, ry - 92, ry - 74, ry - 22}, 8);
        g.setColor(new Color(0x38251e));
        g.fillPolygon(trunk);
        g.setColor(new Color(0x16121a));
        g.setStroke(STROKE_2);
        g.drawPolygon(trunk);

        // Branch beams supporting platform ledges
        g.setColor(new Color(0x523628));
        g.setStroke(STROKE_7_ROUND);
        g.drawLine(rx - 4, ry - 82, rx - 62, ry - 82);
        g.drawLine(rx + 18, ry - 120, rx + 112, ry - 120);
        g.drawLine(rx + 4, ry - 162, rx - 32, ry - 162);

        // Hanging weeping willow canopy clusters
        int[][] canopies = {{-24, -92, 54}, {66, -130, 58}, {10, -172, 56}};
        for (int[] c : canopies) {
            g.setColor(new Color(0x193b2a));
            g.fillOval(rx + c[0] - c[2] / 2, ry + c[1] - 24, c[2], 42);
            g.setColor(new Color(0x28593c));
            g.fillOval(rx + c[0] - c[2] / 2 + 4, ry + c[1] - 22, c[2] - 8, 28);
        }
    }

    private void drawRangerShrineStatic(Graphics2D g, int rx, int ry) {
        // Cohesive pixel-dithered woodland stone shrine flush at ry
        drawPixelMasonry(g, rx + 8, ry - 68, 84, 68, 0x62736d, 0x455450, 0x2b3634, 0x0c1015, 14, 10);
        drawPixelGothicArch(g, rx + 32, ry - 48, 36, 48, 0x162422, 0x0d1715, 0x768a82, 0x0c1015, false);
        drawPixelShingledRoof(g, rx - 4, rx + 50, rx + 104, ry - 66, ry - 96,
                0x468c64, 0x2f6948, 0x1c422c, 0x0c1015, true);
        drawPixelMossCluster(g, rx + 14, ry - 72, 26);
        drawPixelMossCluster(g, rx + 62, ry - 70, 22);
    }

    private void drawRuinedHouse(Graphics2D g, int rx, int ry) {
        // Cracked gothic ruined stonework with jagged skyline silhouette
        drawPixelMasonry(g, rx + 6, ry - 84, 106, 84, 0x4c4857, 0x383440, 0x24202b, 0x0c1015, 16, 10);
        drawPixelMasonry(g, rx + 46, ry - 116, 64, 34, 0x4c4857, 0x383440, 0x24202b, 0x0c1015, 14, 10);
        // Broken half-shingled charred gable roof
        drawPixelShingledRoof(g, rx + 42, rx + 94, rx + 120, ry - 108, ry - 134,
                0x6e3d32, 0x4f2a22, 0x2e1712, 0x0c1015, false);
        // Glowing embers window & hollowed stone archway
        drawPixelLeadedWindow(g, rx + 18, ry - 56, 20, 26, 0xe85a1c, 0xffb84a);
        drawPixelGothicArch(g, rx + 62, ry - 54, 28, 54, 0x100c14, 0x09070c, 0x5c5769, 0x0c1015, false);
        drawPixelMossCluster(g, rx + 10, ry - 86, 28);
    }

    private void drawCollapsedBellTower(Graphics2D g, int rx, int ry) {
        drawPixelMasonry(g, rx + 10, ry - 164, 92, 164, 0x5d6278, 0x45495c, 0x2d3040, 0x0c1015, 16, 12);
        // Jagged collapsed crown cutout
        g.setColor(new Color(0x0c1015));
        g.fillRect(rx + 42, ry - 166, 28, 12);
        drawPixelWoodPlanks(g, rx + 8, ry - 88, 96, 10, 0x6b442b, 0x4d301e, 0x2e1c12, 0x0c1015);
        drawPixelWoodPlanks(g, rx + 18, ry - 166, 76, 8, 0x6b442b, 0x4d301e, 0x2e1c12, 0x0c1015);
        // Belfry stone arch & weathered bronze bell
        drawPixelGothicArch(g, rx + 34, ry - 156, 44, 52, 0x121018, 0x0a080f, 0x6e748c, 0x0c1015, false);
        g.setColor(new Color(0xb58632));
        g.fillArc(rx + 44, ry - 150, 24, 26, 0, 180);
        Polygon bell = new Polygon(
                new int[]{rx + 42, rx + 70, rx + 64, rx + 48},
                new int[]{ry - 120, ry - 120, ry - 140, ry - 140}, 4);
        g.fillPolygon(bell);
        g.setColor(new Color(0xe8be64));
        g.fillRect(rx + 48, ry - 138, 4, 14);
        g.setColor(new Color(0x0c1015));
        g.drawPolygon(bell);
    }

    private void drawMerchantOutpostStatic(Graphics2D g, int rx, int ry) {
        // Cohesive pixel-art timber stall, plank counter, iron supports & royal-blue/silver striped awning
        drawPixelWoodPlanks(g, rx + 12, ry - 96, 10, 96, 0x7a5032, 0x573720, 0x362012, 0x0c1015);
        drawPixelWoodPlanks(g, rx + 142, ry - 96, 10, 96, 0x7a5032, 0x573720, 0x362012, 0x0c1015);
        drawPixelWoodPlanks(g, rx + 14, ry - 36, 136, 36, 0x875838, 0x633e25, 0x3d2414, 0x0c1015);
        drawPixelMasonry(g, rx + 10, ry - 10, 144, 10, 0x697082, 0x4b5163, 0x2f3442, 0x0c1015, 18, 10);
        // Pitched royal-blue & crisp ivory striped pixel canopy
        drawPixelShingledRoof(g, rx + 2, rx + 82, rx + 162, ry - 92, ry - 134,
                0x529eff, 0x2b6fd4, 0x1a448c, 0x0c1015, true);
        g.setColor(new Color(0xe8f3ff));
        for (int sx = rx + 22; sx < rx + 142; sx += 28) {
            g.fillRect(sx, ry - 94, 12, 6);
        }
        g.setColor(COL_BANNER_GOLD);
        g.fillRect(rx + 2, ry - 92, 160, 3);
        g.setColor(new Color(0x0c1015));
        g.drawRect(rx + 2, ry - 92, 160, 3);
    }

    private void drawObsidianGatehouseStatic(Graphics2D g, int rx, int ry) {
        drawPixelMasonry(g, rx + 6, ry - 116, 138, 116, 0x3b4863, 0x273145, 0x171d2b, 0x0c1015, 18, 12);
        drawPixelMasonry(g, rx + 2, ry - 122, 146, 10, 0x4c5b7a, 0x344059, 0x1f2738, 0x0c1015, 16, 10);
        drawPixelGothicArch(g, rx + 46, ry - 86, 58, 86, 0x0b0e17, 0x06080f, 0x4e5c78, 0x0c1015, true);
    }

    private void drawRunicMonolithStatic(Graphics2D g, int rx, int ry) {
        drawPixelMasonry(g, rx + 10, ry - 102, 36, 102, 0x3b4966, 0x273247, 0x171e2e, 0x0c1015, 12, 12);
        Polygon cap = new Polygon(
                new int[]{rx + 10, rx + 28, rx + 46},
                new int[]{ry - 102, ry - 126, ry - 102}, 3);
        g.setColor(new Color(0x32405c));
        g.fillPolygon(cap);
        g.setColor(new Color(0x0c1015));
        g.drawPolygon(cap);
        g.setColor(new Color(0x3ad6f2));
        g.fillRect(rx + 26, ry - 90, 4, 24);
        g.fillRect(rx + 22, ry - 78, 12, 4);
    }

    private void drawArcaneBoilerStatic(Graphics2D g, int rx, int ry) {
        drawPixelMasonry(g, rx + 42, ry - 178, 24, 46, 0x6e4a22, 0x523718, 0x36230f, 0x0c1015, 12, 8);
        drawPixelMasonry(g, rx + 10, ry - 88, 90, 88, 0xb58038, 0x8c5f24, 0x5c3c14, 0x0c1015, 18, 14);
        // Riveted dark-brass gantry platform & oxidized verdigris patina accents
        g.setColor(new Color(0x4a5266));
        g.fillRect(rx + 24, ry - 142, 62, 10);
        g.setColor(new Color(0x0c1015));
        g.drawRect(rx + 24, ry - 142, 62, 10);
        g.setColor(COL_BANNER_GOLD);
        g.fillRect(rx + 10, ry - 66, 90, 5);
        g.fillRect(rx + 10, ry - 26, 90, 5);
        g.setColor(new Color(0x3e8c78)); // verdigris patina
        g.fillRect(rx + 14, ry - 60, 12, 5);
        g.fillRect(rx + 74, ry - 20, 14, 6);
        g.setColor(new Color(0x0c1015));
        for (int vx = rx + 14; vx <= rx + 92; vx += 12) {
            g.fillRect(vx, ry - 65, 2, 2);
            g.fillRect(vx, ry - 25, 2, 2);
        }
    }

    private void drawFoundryGantry(Graphics2D g, int rx, int ry) {
        // Riveted iron support posts w/ dark-ink outlines
        g.setColor(new Color(0x282d38));
        g.fillRect(rx + 8, ry - 96, 10, 96);
        g.fillRect(rx + 134, ry - 96, 10, 96);
        g.setColor(new Color(0x525d73));
        g.fillRect(rx + 10, ry - 96, 3, 96);
        g.fillRect(rx + 136, ry - 96, 3, 96);
        g.setColor(new Color(0x0c1015));
        g.drawRect(rx + 8, ry - 96, 10, 96);
        g.drawRect(rx + 134, ry - 96, 10, 96);

        // Riveted dark-brass girder + verdigris patina
        g.setColor(new Color(0x6b4c20));
        g.fillRect(rx, ry - 96, 152, 12);
        g.setColor(new Color(0xb58638));
        g.fillRect(rx + 1, ry - 95, 150, 3);
        g.setColor(new Color(0x3e8c78));
        g.fillRect(rx + 28, ry - 89, 14, 4);
        g.fillRect(rx + 108, ry - 89, 12, 4);
        g.setColor(new Color(0x0c1015));
        g.drawRect(rx, ry - 96, 152, 12);
        for (int gx = rx + 6; gx < rx + 148; gx += 14) {
            g.fillRect(gx, ry - 92, 2, 2);
        }
        g.setColor(new Color(0xffa638));
        g.fillOval(rx + 70, ry - 116, 12, 12);
    }

    private void drawFoundryPipeHorizontal(Graphics2D g, int rx, int ry) {
        // Dark-brass riveted pipe w/ oxidized teal verdigris patina & bolted flange collars
        g.setColor(new Color(0x6e4e20));
        g.fillRect(rx, ry, 176, 18);
        g.setColor(new Color(0xbd8d3c));
        g.fillRect(rx, ry + 2, 176, 4);
        g.setColor(new Color(0xffdb78));
        g.fillRect(rx, ry + 2, 176, 1);
        g.setColor(new Color(0x3b270e));
        g.fillRect(rx, ry + 13, 176, 5);
        g.setColor(new Color(0x3e8c78));
        g.fillRect(rx + 26, ry + 11, 14, 5);
        g.fillRect(rx + 118, ry + 10, 18, 6);
        g.setColor(new Color(0x0c1015));
        g.setStroke(STROKE_2);
        g.drawRect(rx, ry, 176, 18);
        int[] joints = {0, 56, 114, 166};
        for (int j : joints) {
            g.setColor(new Color(0x394152));
            g.fillRect(rx + j, ry - 3, 10, 24);
            g.setColor(COL_BANNER_GOLD);
            g.fillRect(rx + j + 2, ry, 2, 18);
            g.setColor(new Color(0x0c1015));
            g.fillRect(rx + j + 6, ry + 1, 2, 2);
            g.fillRect(rx + j + 6, ry + 14, 2, 2);
            g.drawRect(rx + j, ry - 3, 10, 24);
        }
    }

    private void drawFoundryPipeAngled(Graphics2D g, int rx, int ry, boolean reverse) {
        int yStart = reverse ? ry - 96 : ry - 14;
        int yEnd = reverse ? ry - 14 : ry - 96;
        Polygon pipeBody = new Polygon(
                new int[]{rx, rx + 174, rx + 174, rx},
                new int[]{yStart, yEnd, yEnd + 18, yStart + 18}, 4);
        g.setColor(new Color(0x6e4e20));
        g.fillPolygon(pipeBody);
        g.setColor(new Color(0xc79642));
        g.setStroke(STROKE_4);
        g.drawLine(rx + 2, yStart + 4, rx + 172, yEnd + 4);
        g.setColor(new Color(0x3e8c78));
        g.setStroke(STROKE_3);
        g.drawLine(rx + 40, yStart + (yEnd - yStart) * 40 / 174 + 13, rx + 62, yStart + (yEnd - yStart) * 62 / 174 + 13);
        g.setColor(new Color(0x0c1015));
        g.setStroke(STROKE_2);
        g.drawPolygon(pipeBody);
        g.setColor(new Color(0x303645));
        g.fillRect(rx + 18, yStart + 14, 8, ry - (yStart + 14));
        g.fillRect(rx + 146, yEnd + 14, 8, ry - (yEnd + 14));
        for (int j = 0; j < 3; j++) {
            int jx = rx + 26 + j * 58;
            int jy = yStart + (yEnd - yStart) * (26 + j * 58) / 174;
            g.setColor(new Color(0x394152));
            g.fillRect(jx - 4, jy - 3, 10, 24);
            g.setColor(COL_BANNER_GOLD);
            g.fillRect(jx - 2, jy, 2, 18);
            g.setColor(new Color(0x0c1015));
            g.drawRect(jx - 4, jy - 3, 10, 24);
        }
    }

    private void drawCisternAqueductStatic(Graphics2D g, int rx, int ry) {
        g.setColor(new Color(0x3a4a5e));
        g.fillRect(rx, ry - 104, 176, 16);
        g.fillRect(rx + 8, ry - 88, 22, 88);
        g.fillRect(rx + 146, ry - 88, 22, 88);
        g.setColor(new Color(0x161a24));
        g.fillArc(rx + 30, ry - 88, 116, 76, 0, 180);
        g.setColor(new Color(0x70879e));
        g.setStroke(STROKE_3);
        g.drawArc(rx + 30, ry - 88, 116, 76, 0, 180);
        g.setColor(new Color(0x9e6a26));
        g.fillRect(rx, ry - 104, 176, 4);
    }

    private void drawCourtyardArchBridgeStatic(Graphics2D g, int rx, int ry) {
        // Recessed gothic iron portcullis below arch
        g.setColor(new Color(0x0f121a));
        g.fillRect(rx + 18, ry - 38, 144, 38);
        g.setColor(new Color(0x3a4354));
        for (int bx = rx + 26; bx <= rx + 150; bx += 12) {
            g.fillRect(bx, ry - 38, 3, 38);
        }
        g.fillRect(rx + 18, ry - 20, 144, 3);

        // Weathered pixel-coursed limestone bridge piers & arch deck
        drawPixelMasonry(g, rx + 4, ry - 92, 172, 18, 0xc2b69d, 0x9e927c, 0x736957, 0x0c1015, 18, 8);
        drawPixelMasonry(g, rx + 4, ry - 74, 28, 74, 0xb8ac95, 0x968b76, 0x6b6150, 0x0c1015, 14, 10);
        drawPixelMasonry(g, rx + 148, ry - 74, 28, 74, 0xb8ac95, 0x968b76, 0x6b6150, 0x0c1015, 14, 10);
        // Voussoir stone arch crown
        g.setColor(new Color(0x786f5e));
        g.fillArc(rx + 32, ry - 76, 116, 68, 0, 180);
        g.setColor(new Color(0x131720));
        g.fillArc(rx + 42, ry - 66, 96, 56, 0, 180);
        g.setColor(new Color(0xd6cab2));
        g.fillRect(rx + 4, ry - 94, 172, 4);
        g.setColor(new Color(0x0c1015));
        g.drawRect(rx + 4, ry - 94, 172, 18);

        drawIvyAndBlossoms(g, rx + 22, ry - 78, 136);
        drawGoldenTorchBase(g, rx + 22, ry - 118);
        drawGoldenTorchBase(g, rx + 156, ry - 118);
    }

    private void drawCourtyardStaircaseStatic(Graphics2D g, int rx, int ry) {
        for (int step = 0; step < 3; step++) {
            int sx = rx + step * 40;
            int sh = (step + 1) * 36;
            int sw = (step == 2) ? 64 : 48;
            drawPixelMasonry(g, sx, ry - sh, sw, sh, 0xb8ac95, 0x918672, 0x696050, 0x0c1015, 14, 10);
            g.setColor(new Color(0xd6cab2));
            g.fillRect(sx, ry - sh, sw, 4);
            g.setColor(new Color(0x0c1015));
            g.drawRect(sx, ry - sh, sw, sh);
        }
        drawIvyAndBlossoms(g, rx + 12, ry - 26, 72);
        drawGoldenTorchBase(g, rx + 112, ry - 134);
    }

    private void drawIvyColonnadeStatic(Graphics2D g, int rx, int ry) {
        drawPixelFlutedColumn(g, rx + 12, ry - 120, 24, 120, 0xbab09b, 0x8f8573, 0x5c5447, 0x0c1015);
        drawPixelFlutedColumn(g, rx + 108, ry - 120, 24, 120, 0xbab09b, 0x8f8573, 0x5c5447, 0x0c1015);
        drawPixelMasonry(g, rx + 4, ry - 130, 136, 16, 0xc7bca6, 0x9c927d, 0x6e6656, 0x0c1015, 18, 8);

        drawIvyAndBlossoms(g, rx + 14, ry - 114, 114);
        drawGoldenTorchBase(g, rx + 72, ry - 102);
    }

    private void drawGrandCastleDoorStatic(Graphics2D g, int rx, int ry) {
        drawPixelMasonry(g, rx - 14, ry - 168, 220, 168, 0xb0a48e, 0x8c816d, 0x61594b, 0x0c1015, 20, 12);
        drawPixelMasonry(g, rx - 18, ry - 178, 228, 14, 0xd1c5ae, 0xa69a83, 0x736957, 0x0c1015, 16, 7);

        int doorX = rx + 26;
        int doorY = ry - 138;
        int doorW = 140;
        int doorH = 138;
        drawPixelGothicArch(g, doorX, doorY, doorW, doorH, 0x100b1a, 0x08060d, 0xc7bca6, 0x0c1015, false);

        drawIvyAndBlossoms(g, rx + 2, ry - 154, 184);
        drawGoldenTorchBase(g, rx - 4, ry - 110);
        drawGoldenTorchBase(g, rx + 196, ry - 110);
    }

    private void drawIvyAndBlossoms(Graphics2D g, int startX, int startY, int spanW) {
        g.setStroke(STROKE_3);
        for (int x = startX; x < startX + spanW; x += 18) {
            int drop = 14 + ((x * 13) % 24);
            g.setColor(new Color(0x2d7a36));
            g.drawLine(x, startY, x + 2, startY + drop);
            g.setColor(new Color(0x52ad47));
            g.fillOval(x - 3, startY + drop / 2, 8, 6);
            if ((x / 18) % 2 == 0) {
                g.setColor(new Color(0xb57cf5));
                g.fillOval(x - 2, startY + drop - 5, 7, 7);
                g.setColor(new Color(0xf4d8ff));
                g.fillOval(x, startY + drop - 3, 3, 3);
            }
        }
    }

    private void drawGoldenTorchBase(Graphics2D g, int tx, int ty) {
        g.setColor(new Color(0xb88628));
        g.fillRect(tx - 3, ty, 6, 16);
        g.fillRect(tx - 6, ty - 2, 12, 4);
    }

    private void drawCitadelStaircaseStatic(Graphics2D g, int rx, int ry) {
        for (int s = 0; s < 3; s++) {
            int sx = rx + s * 54;
            int sh = (s + 1) * 42;
            int sw = (s == 2) ? 92 : 62;
            g.setColor(new Color(0x3a324d));
            g.fillRect(sx, ry - sh, sw, sh);
            g.setColor(new Color(0xb82438));
            g.fillRect(sx + 4, ry - sh, sw - 8, 8);
            g.setColor(COL_BANNER_GOLD);
            g.fillRect(sx, ry - sh - 2, sw, 3);
            g.setColor(new Color(0x16121e));
            g.drawRect(sx, ry - sh, sw, sh);
        }
        drawGoldenTorchBase(g, rx + 154, ry - 156);
    }

    private void drawLibraryBookshelfStatic(Graphics2D g, int rx, int ry) {
        g.setColor(new Color(0x3b2316));
        g.fillRect(rx, ry - 228, 132, 228);
        g.setColor(new Color(0x181014));
        g.setStroke(STROKE_2_5);
        g.drawRect(rx, ry - 228, 132, 228);
        Color[] spineColors = {
                new Color(0x9b2c3b), new Color(0x2e6494), new Color(0x6b3a8c),
                new Color(0x347044), new Color(0xc48b28)
        };
        int[] shelfYs = { ry - 78, ry - 154, ry - 228 };
        for (int sy : shelfYs) {
            g.setColor(new Color(0x6e4429));
            g.fillRect(rx - 4, sy, 140, 10);
            g.setColor(new Color(0x181014));
            g.drawRect(rx - 4, sy, 140, 10);
            for (int bx = 10; bx < 118; bx += 11) {
                int bh = 22 + ((bx * 7) % 16);
                g.setColor(spineColors[(bx / 11) % spineColors.length]);
                g.fillRect(rx + bx, sy - bh, 9, bh);
                g.setColor(COL_BANNER_GOLD);
                g.drawLine(rx + bx + 1, sy - bh + 5, rx + bx + 7, sy - bh + 5);
            }
        }
        drawGoldenTorchBase(g, rx + 66, ry - 188);
    }

    private void drawBanquetTableStatic(Graphics2D g, int rx, int ry) {
        g.setColor(new Color(0x4a2c1e));
        g.fillRect(rx + 20, ry - 52, 12, 52);
        g.fillRect(rx + 150, ry - 52, 12, 52);
        g.setColor(new Color(0x8c1828));
        g.fillRect(rx + 6, ry - 56, 172, 20);
        g.setColor(COL_BANNER_GOLD);
        g.fillRect(rx + 6, ry - 58, 172, 4);
        g.setColor(new Color(0x16121a));
        g.drawRect(rx + 6, ry - 56, 172, 20);
        drawGoldenTorchBase(g, rx + 52, ry - 74);
        drawGoldenTorchBase(g, rx + 132, ry - 74);
        g.setColor(new Color(0xdce6f2));
        g.fillOval(rx + 82, ry - 64, 22, 7);
    }

    private void drawRoyalThroneDaisStatic(Graphics2D g, int rx, int ry) {
        drawPixelMasonry(g, rx, ry - 24, 210, 24, 0x45365c, 0x2f2442, 0x1c1529, 0x0c1015, 18, 8);
        drawPixelMasonry(g, rx + 28, ry - 48, 154, 24, 0x45365c, 0x2f2442, 0x1c1529, 0x0c1015, 16, 8);
        // Crimson & gold carpet runner on dais steps
        g.setColor(new Color(0x8c1828));
        g.fillRect(rx + 68, ry - 48, 74, 48);
        g.setColor(COL_BANNER_GOLD);
        g.drawRect(rx + 68, ry - 48, 74, 48);
        g.drawRect(rx, ry - 24, 210, 24);
        g.drawRect(rx + 28, ry - 48, 154, 24);
        // Sculpted gothic crimson velvet & obsidian throne back
        Polygon crest = new Polygon(
                new int[]{rx + 56, rx + 154, rx + 138, rx + 105, rx + 72},
                new int[]{ry - 48, ry - 48, ry - 156, ry - 196, ry - 156}, 5);
        g.setColor(new Color(0x5c1122));
        g.fillPolygon(crest);
        g.setColor(new Color(0x3a0a16));
        for (int ty = ry - 150; ty < ry - 52; ty += 12) {
            g.fillRect(rx + 74, ty, 62, 3);
        }
        g.setColor(COL_BANNER_GOLD);
        g.setStroke(STROKE_2_5);
        g.drawPolygon(crest);
        drawGoldenTorchBase(g, rx + 20, ry - 72);
        drawGoldenTorchBase(g, rx + 190, ry - 72);
    }

    private void drawEldoriaGateTowerStatic(Graphics2D g, int rx, int ry) {
        // Stage 0 Walled Gothic Harbor Gatehouse modeled on Ref Photo 2: pixel-dithered limestone masonry + terracotta spire
        drawPixelMasonry(g, rx + 12, ry - 160, 168, 160, 0x9e927c, 0x7d7260, 0x544b3e, 0x0c1015, 16, 10);
        // Side buttress piers with lighter dressed stone
        drawPixelMasonry(g, rx + 16, ry - 156, 36, 156, 0xb5a992, 0x8f8470, 0x615849, 0x0c1015, 14, 10);
        drawPixelMasonry(g, rx + 140, ry - 156, 36, 156, 0xb5a992, 0x8f8470, 0x615849, 0x0c1015, 14, 10);

        // Crenellated battlement merlons along parapet
        for (int cx = 12; cx < 176; cx += 24) {
            drawPixelMasonry(g, rx + cx, ry - 176, 16, 16, 0xc2b69d, 0x998e7a, 0x6b6252, 0x0c1015, 8, 8);
        }
        // Watchtower turret & terracotta shingled conical spire
        drawPixelMasonry(g, rx + 124, ry - 224, 48, 64, 0xb0a48e, 0x8a7f6c, 0x5e5648, 0x0c1015, 12, 8);
        g.setColor(new Color(0x0c1015));
        g.fillRect(rx + 144, ry - 208, 6, 14); // narrow arrow-slit
        drawPixelShingledRoof(g, rx + 116, rx + 148, rx + 180, ry - 222, ry - 266,
                0xa8452e, 0x7d2c1e, 0x4d1812, 0x0c1015, true);
        g.setColor(COL_BANNER_GOLD);
        g.fillRect(rx + 147, ry - 270, 3, 6);

        // Gothic stone-voussoir arched portcullis gateway + iron grate & drawbridge chains
        int gx = rx + 58, gy = ry - 104, gw = 76, gh = 104;
        drawPixelGothicArch(g, gx, gy, gw, gh, 0x0b0d12, 0x07080c, 0xc2b69d, 0x0c1015, true);
        // Diagonal drawbridge chains
        g.setColor(new Color(0x282d38));
        g.setStroke(STROKE_2_5);
        g.drawLine(rx + 20, ry - 94, rx + 54, ry - 2);
        g.drawLine(rx + 172, ry - 94, rx + 138, ry - 2);

        drawGoldenTorchBase(g, rx + 20, ry - 90);
        drawGoldenTorchBase(g, rx + 172, ry - 90);
    }

    private void drawHarborTimberHouseStatic(Graphics2D g, int rx, int ry) {
        // Multi-story half-timbered harbor house seated flush on ry with proper architectural proportions
        // 1. Ground-floor dressed stone base + heavy foundation plinth flush at ry
        drawPixelMasonry(g, rx + 10, ry - 68, 160, 68, 0x998e7a, 0x786e5d, 0x524a3e, 0x0c1015, 16, 10);
        g.setColor(new Color(0x524a3e));
        g.fillRect(rx + 8, ry - 8, 164, 8);
        g.setColor(new Color(0x0c1015));
        g.drawRect(rx + 8, ry - 8, 164, 8);

        // 2. Carved timber corbel brackets supporting the overhanging upper Tudor story
        for (int cx : new int[]{rx + 10, rx + 54, rx + 120, rx + 164}) {
            g.setColor(new Color(0x3b2216));
            g.fillRect(cx, ry - 68, 8, 12);
            g.setColor(new Color(0x0c1015));
            g.drawRect(cx, ry - 68, 8, 12);
        }

        // 3. Overhanging upper half-timbered story flush atop ground wall (ry - 134 .. ry - 68)
        drawPixelTimberPlaster(g, rx + 2, ry - 134, 176, 66, 0xc7bba4, 0xa89c86, 0x827866, 0x3b2216, 0x0c1015);
        // Dark horizontal timber fascia beam along eave & floor line
        drawPixelWoodPlanks(g, rx, ry - 70, 180, 6, 0x5c3724, 0x3b2216, 0x24130c, 0x0c1015);

        // 4. Steep terracotta shingled roof aligned flush with upper story eave (yBase = ry - 132, yPeak = ry - 198)
        drawPixelShingledRoof(g, rx - 10, rx + 90, rx + 190, ry - 132, ry - 198,
                0xad4730, 0x7d2c1e, 0x4d1812, 0x0c1015, true);
        drawPixelMossCluster(g, rx + 28, ry - 156, 24);
        drawPixelMossCluster(g, rx + 124, ry - 150, 20);

        // 5. Symmetrical framed leaded arched windows with timber shutters
        drawPixelLeadedWindow(g, rx + 24, ry - 116, 22, 26, 0xffe07d, 0xfff6bd);
        drawPixelLeadedWindow(g, rx + 79, ry - 116, 22, 26, 0xffe07d, 0xfff6bd);
        drawPixelLeadedWindow(g, rx + 134, ry - 116, 22, 26, 0xffe07d, 0xfff6bd);

        // 6. Ground-floor arched oak door flush at ry + striped harbor market awning + timber counter
        drawPixelGothicArch(g, rx + 24, ry - 52, 28, 52, 0x4d3020, 0x2e1b11, 0xa89c86, 0x0c1015, false);
        g.setColor(COL_BANNER_GOLD);
        g.fillRect(rx + 44, ry - 24, 4, 4);

        Polygon awning = new Polygon(
                new int[]{rx + 82, rx + 166, rx + 174, rx + 82},
                new int[]{ry - 60, ry - 60, ry - 42, ry - 42}, 4);
        g.setColor(new Color(0x285e36));
        g.fillPolygon(awning);
        g.setColor(new Color(0x1b4226));
        for (int sx = rx + 92; sx < rx + 166; sx += 16) {
            g.fillRect(sx, ry - 60, 6, 18);
        }
        g.setColor(new Color(0x0c1015));
        g.drawPolygon(awning);
        drawPixelLeadedWindow(g, rx + 114, ry - 38, 26, 20, 0xffd266, 0xfff0a8);
        drawGoldenTorchBase(g, rx + 58, ry - 66);
    }

    private void drawCityFortificationWallStatic(Graphics2D g, int rx, int ry) {
        // Towering 224px-wide fortified gothic curtain wall for Stage 0 Eldoria Royal Perimeter
        // 1. Heavy dressed limestone curtain wall & broad chamfered plinth flush at ry
        drawPixelMasonry(g, rx, ry - 180, 224, 180, 0xa89d88, 0x827764, 0x574e41, 0x0c1015, 18, 12);
        drawPixelMasonry(g, rx - 2, ry - 24, 228, 24, 0x8f8470, 0x6b6252, 0x453e34, 0x0c1015, 22, 12);

        // 2. Twin projecting stone buttress piers framing recessed vaulted patrol arches
        drawPixelMasonry(g, rx + 2, ry - 184, 34, 184, 0xbfb49e, 0x948974, 0x635b4c, 0x0c1015, 14, 12);
        drawPixelMasonry(g, rx + 188, ry - 184, 34, 184, 0xbfb49e, 0x948974, 0x635b4c, 0x0c1015, 14, 12);
        drawPixelGothicArch(g, rx + 48, ry - 86, 52, 86, 0x16141c, 0x0d0b12, 0xb5a992, 0x0c1015, true);
        drawPixelGothicArch(g, rx + 124, ry - 86, 52, 86, 0x16141c, 0x0d0b12, 0xb5a992, 0x0c1015, true);

        // 3. Machicolation corbel gallery & deep shadow band beneath parapet
        g.setColor(new Color(0x2e2a24));
        g.fillRect(rx - 4, ry - 184, 232, 10);
        for (int cx = rx; cx < rx + 220; cx += 16) {
            g.setColor(new Color(0x9e927c));
            g.fillRect(cx, ry - 184, 8, 12);
            g.setColor(new Color(0x0c1015));
            g.drawRect(cx, ry - 184, 8, 12);
        }
        drawPixelMasonry(g, rx - 4, ry - 196, 232, 14, 0xc7bba4, 0x9e927c, 0x6e6454, 0x0c1015, 16, 7);

        // 4. Crenellated stone merlons along towering battlement crest
        for (int mx = 0; mx <= 204; mx += 28) {
            drawPixelMasonry(g, rx + mx, ry - 216, 18, 20, 0xd1c5ae, 0xa89c86, 0x736957, 0x0c1015, 9, 10);
        }

        // 5. Tall arrow-slit embrasures & iron wall torch sconces
        g.setColor(new Color(0x0c1015));
        for (int ex : new int[]{rx + 16, rx + 109, rx + 202}) {
            g.fillRect(ex, ry - 154, 6, 26);
            g.fillRect(ex - 4, ry - 144, 14, 4);
        }
        drawGoldenTorchBase(g, rx + 42, ry - 114);
        drawGoldenTorchBase(g, rx + 182, ry - 114);
    }

    private void drawGothicStatueStatic(Graphics2D g, int rx, int ry) {
        // Tall fluted gothic twin pillars + weathered limestone plinth + custom Angel Statue + golden blooms (Ref 1!)
        drawPixelFlutedColumn(g, rx + 6, ry - 186, 26, 186, 0x80879e, 0x585e73, 0x323645, 0x0c1015);
        drawPixelFlutedColumn(g, rx + 136, ry - 186, 26, 186, 0x80879e, 0x585e73, 0x323645, 0x0c1015);
        // Carved stone statue plinth
        drawPixelMasonry(g, rx + 44, ry - 26, 84, 26, 0xc7bda5, 0x9e947e, 0x6e6656, 0x0c1015, 16, 9);
        g.setColor(new Color(0xe0d6bf));
        g.fillRect(rx + 42, ry - 28, 88, 4);
        g.setColor(new Color(0x0c1015));
        g.drawRect(rx + 42, ry - 28, 88, 6);

        // Custom sculpted pixel-art Angel Statue (64x64 -> 96x96 nearest-neighbor)
        if (sprites != null) {
            BufferedImage[] imgs = sprites.sprite("angel_statue");
            if (imgs != null && imgs.length > 0) {
                g.drawImage(imgs[0], rx + 38, ry - 122, 96, 96, null);
            }
        }
        // Pixel-clustered golden amber flowers & foliage around statue base (Ref 1)
        for (int fx = 28; fx <= 138; fx += 12) {
            int bh = ((fx * 7) % 6);
            g.setColor(new Color(0x0c1015));
            g.fillRect(rx + fx - 5, ry - 11, 12, 10);
            g.setColor(new Color(0x28572d));
            g.fillRect(rx + fx - 4, ry - 10, 10, 8);
            g.setColor(new Color(0xe09b26));
            g.fillRect(rx + fx - 3, ry - 14 - bh, 8, 6);
            g.setColor(new Color(0xffdf78));
            g.fillRect(rx + fx - 2, ry - 13 - bh, 4, 3);
        }
        drawGoldenTorchBase(g, rx + 22, ry - 78);
        drawGoldenTorchBase(g, rx + 150, ry - 78);
    }

    private void drawWoodenBarricadeStatic(Graphics2D g, int rx, int ry) {
        g.setColor(new Color(0x52311c));
        g.fillRect(rx + 8, ry - 38, 68, 12);
        g.setStroke(STROKE_4);
        g.setColor(new Color(0x70482b));
        g.drawLine(rx + 6, ry - 48, rx + 76, ry - 2);
        g.drawLine(rx + 76, ry - 48, rx + 6, ry - 2);
        g.setColor(new Color(0x9c8b70));
        g.fillOval(rx + 18, ry - 18, 22, 16);
        g.fillOval(rx + 42, ry - 18, 22, 16);
    }

    private void drawMossyBoulderStatic(Graphics2D g, int rx, int ry) {
        Polygon rock = new Polygon(
                new int[]{rx + 4, rx + 92, rx + 84, rx + 62, rx + 28, rx + 8},
                new int[]{ry, ry, ry - 42, ry - 58, ry - 54, ry - 36}, 6);
        g.setColor(new Color(0x474f5c));
        g.fillPolygon(rock);
        g.setColor(new Color(0x161820));
        g.setStroke(STROKE_2_5);
        g.drawPolygon(rock);
        g.setColor(new Color(0x3a7a42));
        g.fillOval(rx + 16, ry - 56, 56, 16);
        g.setColor(new Color(0x68bf54));
        g.fillOval(rx + 22, ry - 54, 42, 8);
    }

    private void drawGrandCitadelRampStatic(Graphics2D g, int rx, int ry) {
        // Extended 68-tile (2176px) Multi-Landing Grand Ascending Staircase for Stage 8-1:
        // 5 continuous smooth ramp flights + 4 ornate intermediate landings with stained glass & torches!
        // Segment endpoints relative to (rx, ry): {x0, y0, x1, y1}
        int[][] segments = {
                {0,    0,    384,  -128}, // Flight 1
                {384,  -128, 512,  -128}, // Landing 1
                {512,  -128, 896,  -256}, // Flight 2
                {896,  -256, 1024, -256}, // Landing 2
                {1024, -256, 1408, -384}, // Flight 3
                {1408, -384, 1536, -384}, // Landing 3
                {1536, -384, 1920, -512}, // Flight 4
                {1920, -512, 2048, -512}, // Landing 4
                {2048, -512, 2176, -544}  // Final Summit Flight 5
        };

        // 1. Stone supporting substructure & vaulted gothic under-arches
        for (int[] seg : segments) {
            int sx0 = rx + seg[0], sy0 = ry + seg[1], sx1 = rx + seg[2], sy1 = ry + seg[3];
            Polygon under = new Polygon(
                    new int[]{sx0, sx1, sx1, sx0},
                    new int[]{sy0, sy1, ry + 24, ry + 24}, 4);
            g.setColor(new Color(0x211b2e));
            g.fillPolygon(under);
            g.setColor(new Color(0x312842));
            g.drawLine(sx0, sy0 + 18, sx1, sy1 + 18);
            int span = sx1 - sx0;
            if (span >= 120) {
                int archX = sx0 + span / 2 - 44;
                int archTop = Math.max(sy0, sy1) + 42;
                if (ry - archTop > 36) {
                    g.setColor(new Color(0x0f0b17));
                    g.fillArc(archX, archTop, 88, (ry - archTop) * 2, 0, 180);
                    g.setColor(COL_BANNER_GOLD);
                    g.setStroke(STROKE_2);
                    g.drawArc(archX, archTop, 88, (ry - archTop) * 2, 0, 180);
                }
            }
        }

        // 2. Ornate Intermediate Landings: Tall Gothic Stained-Glass Windows & Torch Sconces
        int[][] landings = {
                {384, -128}, {896, -256}, {1408, -384}, {1920, -512}
        };
        for (int[] ld : landings) {
            int lx = rx + ld[0];
            int ly = ry + ld[1];
            // Flanking fluted stone pilasters
            drawPixelFlutedColumn(g, lx + 2, ly - 156, 16, 156, 0x6f6885, 0x4c465e, 0x2a2638, 0x0c1015);
            drawPixelFlutedColumn(g, lx + 110, ly - 156, 16, 156, 0x6f6885, 0x4c465e, 0x2a2638, 0x0c1015);
            // Tall crimson & gold Gothic stained-glass rose-lancet window centered behind landing
            drawPixelGothicArch(g, lx + 44, ly - 146, 40, 104, 0x6b1530, 0x3d0b1d, 0x7a7191, 0x0c1015, false);
            g.setColor(new Color(0xe04868));
            g.fillOval(lx + 52, ly - 134, 24, 24);
            g.setColor(COL_BANNER_GOLD);
            g.drawOval(lx + 52, ly - 134, 24, 24);
            g.fillRect(lx + 63, ly - 142, 2, 98);
            g.fillRect(lx + 46, ly - 98, 36, 2);
            drawGoldenTorchBase(g, lx + 12, ly - 44);
            drawGoldenTorchBase(g, lx + 116, ly - 44);
        }

        // 3. Continuous Crimson-Carpeted Marble Staircase Beam & Carved Stone Balustrade
        for (int[] seg : segments) {
            int sx0 = rx + seg[0], sy0 = ry + seg[1], sx1 = rx + seg[2], sy1 = ry + seg[3];
            Polygon carpet = new Polygon(
                    new int[]{sx0, sx1, sx1, sx0},
                    new int[]{sy0 - 8, sy1 - 8, sy1 + 8, sy0 + 8}, 4);
            g.setColor(new Color(0x8c1828));
            g.fillPolygon(carpet);
            g.setColor(COL_BANNER_GOLD);
            g.setStroke(STROKE_4);
            g.drawLine(sx0, sy0 - 2, sx1, sy1 - 2);
            g.setColor(new Color(0x70648a));
            g.setStroke(STROKE_3);
            g.drawLine(sx0, sy0 - 26, sx1, sy1 - 26);
            int span = sx1 - sx0;
            for (int px = 28; px < span; px += 48) {
                double f = px / (double) Math.max(1, span);
                int by = (int) Math.round(sy0 + (sy1 - sy0) * f);
                g.fillRect(sx0 + px - 3, by - 26, 6, 24);
            }
        }
    }

    // =========================================================================
    // Stage 0 Royal City of Eldoria Architectural & Promenade Structures
    // =========================================================================
    private void drawRoyalTownhouseTallStatic(Graphics2D g, int rx, int ry) {
        // 1. Stone ground foundation & stepped threshold flush at ry
        drawPixelMasonry(g, rx + 10, ry - 72, 128, 72, 0x9c927d, 0x7a7160, 0x524b3f, 0x0c1015, 16, 10);
        // 2. Corbeled half-timbered 2nd story overhang (ry - 134 .. ry - 72)
        drawPixelWoodPlanks(g, rx + 2, ry - 74, 144, 6, 0x6b4125, 0x4a2a16, 0x2b170b, 0x0c1015);
        drawPixelTimberPlaster(g, rx + 4, ry - 134, 140, 60, 0xc7bba4, 0xa89c86, 0x807563, 0x3b2216, 0x0c1015);
        // 3. Narrower 3rd attic dormer story (ry - 184 .. ry - 134)
        drawPixelTimberPlaster(g, rx + 18, ry - 184, 112, 50, 0xc7bba4, 0xa89c86, 0x807563, 0x3b2216, 0x0c1015);
        // Brick chimney rising past gable
        drawPixelMasonry(g, rx + 108, ry - 232, 18, 56, 0x7a3a2c, 0x59271d, 0x381710, 0x0c1015, 9, 6);
        g.setColor(new Color(0x70788c));
        g.fillRect(rx + 105, ry - 236, 24, 5);
        // Steep dark-slate gothic shingled gable roof
        drawPixelShingledRoof(g, rx - 8, rx + 74, rx + 156, ry - 180, ry - 236,
                0x52648a, 0x394766, 0x222b40, 0x0c1015, true);
        // Glowing arched leaded windows + wooden door + flower planter
        drawPixelGothicArch(g, rx + 58, ry - 52, 28, 52, 0x4d3020, 0x2e1b11, 0xa89c86, 0x0c1015, false);
        drawPixelLeadedWindow(g, rx + 22, ry - 54, 20, 24, 0xffd266, 0xfff0a8);
        drawPixelLeadedWindow(g, rx + 102, ry - 54, 20, 24, 0xffd266, 0xfff0a8);
        drawPixelLeadedWindow(g, rx + 26, ry - 118, 22, 26, 0xffe07d, 0xfff6bd);
        drawPixelLeadedWindow(g, rx + 96, ry - 118, 22, 26, 0xffe07d, 0xfff6bd);
        drawPixelLeadedWindow(g, rx + 62, ry - 170, 22, 24, 0xffd266, 0xfff0a8);
        drawPixelMossCluster(g, rx + 24, ry - 90, 26);
        drawPixelMossCluster(g, rx + 94, ry - 90, 26);
    }

    private void drawCathedralChapelStatic(Graphics2D g, int rx, int ry) {
        // Towering royal gothic chapel with fluted side buttresses, lancet stained glass & golden cross spire
        drawPixelMasonry(g, rx + 10, ry - 134, 160, 134, 0xb8ad97, 0x8f8572, 0x61594b, 0x0c1015, 18, 12);
        drawPixelFlutedColumn(g, rx + 6, ry - 138, 20, 138, 0xd1c5ae, 0x9c927d, 0x6b6252, 0x0c1015);
        drawPixelFlutedColumn(g, rx + 154, ry - 138, 20, 138, 0xd1c5ae, 0x9c927d, 0x6b6252, 0x0c1015);
        // Central belfry tower (ry - 216 .. ry - 134)
        drawPixelMasonry(g, rx + 44, ry - 216, 92, 82, 0xc2b69d, 0x998e7a, 0x6b6252, 0x0c1015, 16, 10);
        // Steep slate spire + golden cross finial
        drawPixelShingledRoof(g, rx + 36, rx + 90, rx + 144, ry - 214, ry - 270,
                0x4a638f, 0x314468, 0x1e2942, 0x0c1015, true);
        g.setColor(COL_BANNER_GOLD);
        g.fillRect(rx + 88, ry - 282, 4, 14);
        g.fillRect(rx + 83, ry - 278, 14, 3);
        // Side nave pitched roofs
        drawPixelShingledRoof(g, rx, rx + 26, rx + 46, ry - 132, ry - 166, 0x4a638f, 0x314468, 0x1e2942, 0x0c1015, false);
        drawPixelShingledRoof(g, rx + 134, rx + 154, rx + 180, ry - 132, ry - 166, 0x4a638f, 0x314468, 0x1e2942, 0x0c1015, false);
        // Twin royal stained-glass lancets + rose window + carved oak chapel portal
        drawPixelGothicArch(g, rx + 64, ry - 68, 52, 68, 0x452a1b, 0x2b190f, 0xd1c5ae, 0x0c1015, false);
        drawPixelLeadedWindow(g, rx + 34, ry - 110, 22, 34, 0x3ad6f2, 0xb8f4ff);
        drawPixelLeadedWindow(g, rx + 124, ry - 110, 22, 34, 0xe84a64, 0xffd288);
        // Stained glass rose window in upper tower
        g.setColor(new Color(0x0c1015));
        g.fillOval(rx + 70, ry - 196, 40, 40);
        g.setColor(new Color(0x3a64c8));
        g.fillOval(rx + 73, ry - 193, 34, 34);
        g.setColor(new Color(0xe84868));
        g.fillOval(rx + 80, ry - 186, 20, 20);
        g.setColor(COL_BANNER_GOLD);
        g.fillOval(rx + 85, ry - 181, 10, 10);
        g.fillRect(rx + 89, ry - 193, 2, 34);
        g.fillRect(rx + 73, ry - 177, 34, 2);
    }

    private void drawStreetLampStatic(Graphics2D g, int rx, int ry) {
        // Ornate wrought-iron streetlamp post with scrolled bracket & brass lantern housing
        g.setColor(new Color(0x2e3545));
        g.fillRect(rx + 2, ry - 12, 12, 12);
        g.fillRect(rx + 5, ry - 94, 6, 82);
        g.setColor(new Color(0x525d75));
        g.fillRect(rx + 6, ry - 92, 2, 78);
        // Scrolled top arm & gilded lantern cage
        g.setColor(new Color(0x2e3545));
        g.fillRect(rx + 3, ry - 104, 12, 4);
        g.setColor(COL_BANNER_GOLD);
        g.fillRect(rx + 2, ry - 102, 12, 14);
        g.setColor(new Color(0xfff0a8));
        g.fillRect(rx + 4, ry - 99, 8, 9);
        g.setColor(new Color(0x0c1015));
        g.drawRect(rx + 2, ry - 12, 12, 12);
        g.drawRect(rx + 5, ry - 94, 6, 82);
        g.drawRect(rx + 2, ry - 102, 12, 14);
    }

    private void drawStoneFountainStatic(Graphics2D g, int rx, int ry) {
        // Carved tiered limestone plaza fountain w/ crystalline turquoise basin water
        drawPixelMasonry(g, rx + 8, ry - 32, 108, 32, 0xc7bda5, 0x9c927d, 0x6b6252, 0x0c1015, 18, 10);
        g.setColor(new Color(0xdcd2bc));
        g.fillRect(rx + 4, ry - 34, 116, 6);
        g.setColor(new Color(0x0c1015));
        g.drawRect(rx + 4, ry - 34, 116, 6);
        // Basin water surface & central tier pedestal
        g.setColor(new Color(0x2884a6));
        g.fillRect(rx + 12, ry - 32, 100, 6);
        drawPixelFlutedColumn(g, rx + 52, ry - 76, 20, 44, 0xc7bda5, 0x9c927d, 0x6b6252, 0x0c1015);
        g.setColor(new Color(0xdcd2bc));
        g.fillRect(rx + 36, ry - 64, 52, 6);
        g.setColor(new Color(0x0c1015));
        g.drawRect(rx + 36, ry - 64, 52, 6);
        g.setColor(COL_BANNER_GOLD);
        g.fillRect(rx + 59, ry - 86, 6, 10);
    }

    private void drawMarketStallStatic(Graphics2D g, int rx, int ry) {
        // Timber street market stall w/ stocked crates & striped royal-blue/crimson awning
        drawPixelWoodPlanks(g, rx + 8, ry - 80, 8, 80, 0x7a5032, 0x573720, 0x362012, 0x0c1015);
        drawPixelWoodPlanks(g, rx + 104, ry - 80, 8, 80, 0x7a5032, 0x573720, 0x362012, 0x0c1015);
        drawPixelWoodPlanks(g, rx + 10, ry - 32, 100, 32, 0x8c5b3a, 0x663f26, 0x3d2414, 0x0c1015);
        // Wares on counter: apples, bread loaves, alchemy flasks, cloth rolls
        g.setColor(new Color(0x9e6a3a));
        g.fillRect(rx + 18, ry - 40, 20, 8);
        g.setColor(new Color(0xe33042));
        for (int ax = rx + 20; ax <= rx + 32; ax += 4) g.fillOval(ax, ry - 44, 5, 5);
        g.setColor(new Color(0xf0bd66));
        g.fillOval(rx + 46, ry - 40, 14, 8);
        g.fillOval(rx + 62, ry - 39, 12, 7);
        g.setColor(new Color(0x3ad6f2));
        g.fillRect(rx + 84, ry - 42, 5, 10);
        g.setColor(new Color(0xc72838));
        g.fillRect(rx + 92, ry - 41, 6, 9);
        // Striped royal-blue & crimson pitched awning
        for (int y = ry - 94; y < ry - 76; y++) {
            int inset = Math.max(0, (ry - 76 - y) / 2);
            for (int px = rx + inset; px < rx + 120 - inset; px += 10) {
                boolean blueStripe = ((px - rx) / 10) % 2 == 0;
                g.setColor(blueStripe ? COL_BANNER_BLUE : COL_BANNER_RED);
                g.fillRect(px, y, Math.min(10, (rx + 120 - inset) - px), 1);
            }
        }
        g.setColor(COL_BANNER_GOLD);
        g.fillRect(rx + 2, ry - 76, 116, 3);
        g.setColor(new Color(0x0c1015));
        g.drawRect(rx + 2, ry - 76, 116, 3);
    }

    private void drawHarborCargoStatic(Graphics2D g, int rx, int ry) {
        // Stacked wood-grained harbor crates, iron-hooped barrel & coiled mooring rope
        drawPixelWoodPlanks(g, rx + 4, ry - 30, 34, 30, 0x99643c, 0x784928, 0x4d2b16, 0x0c1015);
        drawPixelWoodPlanks(g, rx + 40, ry - 26, 26, 26, 0x8c5b3a, 0x663f26, 0x3d2414, 0x0c1015);
        drawPixelWoodPlanks(g, rx + 18, ry - 48, 28, 18, 0xa66e42, 0x7d4e2a, 0x52311a, 0x0c1015);
        // Diagonal crate braces
        g.setColor(new Color(0x3d2314));
        g.setStroke(STROKE_2);
        g.drawLine(rx + 6, ry - 28, rx + 36, ry - 2);
        g.drawLine(rx + 20, ry - 46, rx + 44, ry - 32);
        // Iron-hooped barrel on right
        g.setColor(new Color(0x784928));
        g.fillRoundRect(rx + 66, ry - 28, 20, 28, 6, 6);
        g.setColor(new Color(0x394152));
        g.fillRect(rx + 66, ry - 22, 20, 3);
        g.fillRect(rx + 66, ry - 10, 20, 3);
        g.setColor(new Color(0x0c1015));
        g.drawRoundRect(rx + 66, ry - 28, 20, 28, 6, 6);
    }

    private void drawMooredMerchantShipStatic(Graphics2D g, int rx, int ry) {
        // Moored Eldorian merchant caravel behind the dock wall: timber hull, tall masts & billowing sails
        // Tall pine masts & yardarms
        drawPixelWoodPlanks(g, rx + 66, ry - 246, 8, 200, 0x784928, 0x57341b, 0x361f0e, 0x0c1015);
        drawPixelWoodPlanks(g, rx + 144, ry - 230, 8, 184, 0x784928, 0x57341b, 0x361f0e, 0x0c1015);
        // Yardarm crossbeams & crow's nests
        g.setColor(new Color(0x4d2b16));
        g.fillRect(rx + 22, ry - 208, 96, 5);
        g.fillRect(rx + 26, ry - 138, 88, 5);
        g.fillRect(rx + 106, ry - 196, 84, 5);
        g.fillRect(rx + 108, ry - 132, 80, 5);
        drawPixelWoodPlanks(g, rx + 58, ry - 224, 24, 10, 0x8c5b3a, 0x663f26, 0x3d2414, 0x0c1015);
        drawPixelWoodPlanks(g, rx + 136, ry - 210, 24, 10, 0x8c5b3a, 0x663f26, 0x3d2414, 0x0c1015);
        // Standing rope rigging lines
        g.setColor(new Color(0x3b2c20));
        g.setStroke(STROKE_2);
        g.drawLine(rx + 70, ry - 238, rx + 14, ry - 58);
        g.drawLine(rx + 70, ry - 238, rx + 114, ry - 48);
        g.drawLine(rx + 148, ry - 222, rx + 198, ry - 56);
        // Layered canvas sails with royal-blue heraldic band
        int[][] sails = {
                {rx + 26, ry - 204, 88, 58},
                {rx + 30, ry - 134, 80, 52},
                {rx + 110, ry - 192, 76, 52},
                {rx + 112, ry - 128, 72, 48}
        };
        for (int[] s : sails) {
            g.setColor(new Color(0xe6dac5));
            g.fillRoundRect(s[0], s[1], s[2], s[3], 12, 12);
            g.setColor(new Color(0xfaf2e3));
            g.fillRect(s[0] + 6, s[1] + 4, s[2] / 3, s[3] - 10);
            g.setColor(COL_BANNER_BLUE);
            g.fillRect(s[0] + 2, s[1] + s[3] / 2 - 4, s[2] - 4, 8);
            g.setColor(new Color(0x0c1015));
            g.drawRoundRect(s[0], s[1], s[2], s[3], 12, 12);
        }
        // Dark timber caravel hull & stern lantern cabin seated cleanly along dock horizon
        Polygon hull = new Polygon(
                new int[]{rx + 4, rx + 34, rx + 184, rx + 210, rx + 188, rx + 26},
                new int[]{ry - 60, ry - 46, ry - 46, ry - 58, ry, ry}, 6);
        g.setColor(new Color(0x52311c));
        g.fillPolygon(hull);
        g.setColor(new Color(0x3b2216));
        g.fillRect(rx + 24, ry - 30, 166, 8);
        g.fillRect(rx + 24, ry - 14, 166, 6);
        g.setColor(COL_BANNER_GOLD);
        g.fillRect(rx + 16, ry - 46, 178, 3);
        g.setColor(new Color(0x0c1015));
        g.drawPolygon(hull);
    }

    // =========================================================================
    // Pixel-Art Dark-Gothic Architectural Primitives (cached onto staticCache)
    // =========================================================================
    private static void drawPixelMasonry(Graphics2D g, int x, int y, int w, int h,
                                         int hiRgb, int midRgb, int dkRgb, int inkRgb, int bw, int bh) {
        Color cHi = new Color(hiRgb), cMid = new Color(midRgb), cDk = new Color(dkRgb), cInk = new Color(inkRgb);
        g.setColor(cDk);
        g.fillRect(x, y, w, h);
        for (int row = 0, yy = y; yy < y + h; row++, yy += bh) {
            int rh = Math.min(bh, y + h - yy);
            int shift = (row % 2 == 0) ? 0 : (bw / 2);
            for (int xx = x - shift; xx < x + w; xx += bw) {
                int bx = Math.max(x, xx);
                int rw = Math.min(x + w, xx + bw) - bx;
                if (rw <= 2 || rh <= 2) continue;
                int hash = ((bx * 31 + yy * 17) & 7);
                g.setColor(hash == 0 ? cHi : (hash >= 5 ? cDk : cMid));
                g.fillRect(bx + 1, yy + 1, rw - 1, rh - 1);
                // Top-left 2px stone bevel highlight & weathered diagonal crack / dither speck
                g.setColor(cHi);
                g.fillRect(bx + 1, yy + 1, Math.max(1, rw - 3), 2);
                if (hash == 2 && rw > 6 && rh > 4) {
                    g.setColor(cDk);
                    g.fillRect(bx + rw / 2, yy + rh / 2, 2, 2);
                } else if (hash == 3 && rw > 8 && rh > 6) {
                    g.setColor(cInk);
                    g.fillRect(bx + 3, yy + 2, 2, 2);
                    g.fillRect(bx + 5, yy + 4, 2, Math.max(1, rh - 5));
                }
                // Mortar seams
                g.setColor(cInk);
                g.fillRect(bx, yy, rw, 1);
                g.fillRect(bx, yy, 1, rh);
            }
        }
        g.setColor(cInk);
        g.drawRect(x, y, w, h);
    }

    private static void drawPixelWoodPlanks(Graphics2D g, int x, int y, int w, int h,
                                            int hiRgb, int midRgb, int dkRgb, int inkRgb) {
        Color cHi = new Color(hiRgb), cMid = new Color(midRgb), cDk = new Color(dkRgb), cInk = new Color(inkRgb);
        g.setColor(cMid);
        g.fillRect(x, y, w, h);
        for (int py = y; py < y + h; py += 6) {
            g.setColor(cHi);
            g.fillRect(x + 1, py + 1, Math.max(1, w - 2), 2);
            g.setColor(cDk);
            g.fillRect(x + 1, py + 4, Math.max(1, w - 2), 1);
            // Wood grain streaks & plank seam joints
            if (w > 18) {
                int jx = x + 6 + (((py * 19 + x * 7) & 3) * (w / 6));
                if (jx < x + w - 4) {
                    g.setColor(cDk);
                    g.fillRect(jx, py + 1, 6, 1);
                    g.setColor(cInk);
                    g.fillRect(jx + 2, py, 1, 5);
                }
            }
            g.setColor(cInk);
            g.fillRect(x, py, w, 1);
        }
        // Iron nail heads on plank ends
        g.setColor(cInk);
        for (int py = y + 3; py < y + h - 2; py += 6) {
            g.fillRect(x + 3, py, 2, 2);
            g.fillRect(x + w - 5, py, 2, 2);
        }
        g.drawRect(x, y, w, h);
    }

    private static void drawPixelTimberPlaster(Graphics2D g, int x, int y, int w, int h,
                                               int pHi, int pMid, int pDk, int beamCol, int inkRgb) {
        Color cHi = new Color(pHi), cMid = new Color(pMid), cDk = new Color(pDk);
        Color cBeam = new Color(beamCol), cInk = new Color(inkRgb);
        g.setColor(cMid);
        g.fillRect(x, y, w, h);
        // Subtle 2px pixel-dithered aged plaster mottling + under-eave shadow
        g.setColor(cDk);
        g.fillRect(x, y, w, 6);
        for (int py = y + 6; py < y + h - 4; py += 4) {
            for (int px = x + 4; px < x + w - 4; px += 6) {
                int hsh = (px * 13 + py * 29) & 15;
                if (hsh < 3) {
                    g.setColor(cHi);
                    g.fillRect(px, py, 4, 2);
                } else if (hsh == 7) {
                    g.setColor(cDk);
                    g.fillRect(px, py, 4, 2);
                }
            }
        }
        // Heavy dark-walnut timber framing & X-braces
        g.setColor(cBeam);
        g.fillRect(x, y, w, 6);
        g.fillRect(x, y + h - 6, w, 6);
        g.fillRect(x, y, 6, h);
        g.fillRect(x + w - 6, y, 6, h);
        g.fillRect(x + w / 2 - 3, y, 6, h);
        Stroke oldS = g.getStroke();
        g.setStroke(STROKE_4);
        g.drawLine(x + 4, y + 4, x + w / 3, y + h - 4);
        g.drawLine(x + w - 4, y + 4, x + (w * 2) / 3, y + h - 4);
        g.setStroke(oldS);
        // Timber border ink outline
        g.setColor(cInk);
        g.drawRect(x, y, w, h);
        g.drawRect(x + 6, y + 6, w - 12, h - 12);
    }

    private static void drawPixelShingledRoof(Graphics2D g, int xL, int xPeak, int xR, int yBase, int yPeak,
                                              int hiRgb, int midRgb, int dkRgb, int inkRgb, boolean ridgeCap) {
        Color cHi = new Color(hiRgb), cMid = new Color(midRgb), cDk = new Color(dkRgb), cInk = new Color(inkRgb);
        int totalH = Math.max(1, yBase - yPeak);
        // Shadow overhang eave beneath base
        g.setColor(cDk);
        g.fillRect(xL + 2, yBase, (xR - xL) - 4, 5);
        // Stepped staggered pixel shingle rows (4px courses)
        for (int row = 0, yy = yPeak; yy < yBase; row++, yy += 4) {
            double frac = (double) (yy - yPeak) / totalH;
            int lx = (int) Math.round(xPeak + (xL - xPeak) * frac);
            int rx = (int) Math.round(xPeak + (xR - xPeak) * frac);
            int rowW = Math.max(2, rx - lx);
            int rowH = Math.min(4, yBase - yy);
            g.setColor(cMid);
            g.fillRect(lx, yy, rowW, rowH);
            // Individual staggered shingle tabs
            int off = (row % 2 == 0) ? 0 : 4;
            for (int sx = lx + off; sx < rx - 2; sx += 8) {
                int sh = ((sx * 19 + row * 11) & 3);
                g.setColor(sh == 0 ? cHi : (sh == 3 ? cDk : cMid));
                g.fillRect(sx, yy, Math.min(6, rx - sx), Math.max(1, rowH - 1));
                g.setColor(cInk);
                g.fillRect(sx, yy + rowH - 1, Math.min(8, rx - sx), 1);
                g.fillRect(sx, yy, 1, rowH);
            }
            // Crisp dark-ink stepped gable slope outline
            g.setColor(cInk);
            g.fillRect(lx - 2, yy, 3, rowH);
            g.fillRect(rx - 1, yy, 3, rowH);
        }
        g.setColor(cInk);
        g.fillRect(xL - 2, yBase, (xR - xL) + 4, 2);
        if (ridgeCap) {
            g.setColor(cHi);
            g.fillRect(xPeak - 4, yPeak - 2, 8, 4);
            g.setColor(cInk);
            g.drawRect(xPeak - 4, yPeak - 2, 8, 4);
        }
    }

    private static void drawPixelGothicArch(Graphics2D g, int x, int y, int w, int h,
                                            int fillRgb, int shadeRgb, int stoneTrimRgb, int inkRgb, boolean portcullis) {
        Color cFill = new Color(fillRgb), cShade = new Color(shadeRgb), cTrim = new Color(stoneTrimRgb), cInk = new Color(inkRgb);
        int archH = Math.min(h / 2, w / 2 + 6);
        // Stone voussoir surround
        g.setColor(cTrim);
        g.fillArc(x - 4, y - 4, w + 8, archH * 2 + 8, 0, 180);
        g.fillRect(x - 4, y + archH, w + 8, h - archH);
        g.setColor(cInk);
        g.drawArc(x - 4, y - 4, w + 8, archH * 2 + 8, 0, 180);
        // Recessed interior
        g.setColor(cFill);
        g.fillArc(x, y, w, archH * 2, 0, 180);
        g.fillRect(x, y + archH, w, h - archH);
        g.setColor(cShade);
        g.fillRect(x + w - Math.max(4, w / 5), y + archH, Math.max(4, w / 5), h - archH);
        if (portcullis) {
            g.setColor(new Color(0x3a4152));
            for (int bx = x + 8; bx < x + w - 4; bx += 10) {
                g.fillRect(bx, y + 10, 3, h - 18);
            }
            for (int by = y + 26; by < y + h - 14; by += 16) {
                g.fillRect(x + 4, by, w - 8, 3);
            }
        }
        g.setColor(cInk);
        g.drawArc(x, y, w, archH * 2, 0, 180);
        g.drawRect(x, y + archH, w, h - archH);
    }

    private static void drawPixelFlutedColumn(Graphics2D g, int x, int y, int w, int h,
                                              int hiRgb, int midRgb, int dkRgb, int inkRgb) {
        Color cHi = new Color(hiRgb), cMid = new Color(midRgb), cDk = new Color(dkRgb), cInk = new Color(inkRgb);
        g.setColor(cMid);
        g.fillRect(x, y, w, h);
        // Fluted vertical stone grooves
        g.setColor(cHi);
        g.fillRect(x + 3, y + 10, 4, h - 22);
        g.fillRect(x + w / 2 - 1, y + 10, 4, h - 22);
        g.setColor(cDk);
        g.fillRect(x + 8, y + 10, 2, h - 22);
        g.fillRect(x + w - 6, y + 10, 4, h - 22);
        // Horizontal stone drum joints
        g.setColor(cInk);
        for (int jy = y + 24; jy < y + h - 18; jy += 24) {
            g.fillRect(x, jy, w, 1);
            g.setColor(cHi);
            g.fillRect(x + 2, jy + 1, w - 6, 1);
            g.setColor(cInk);
        }
        // Carved capital & stepped plinth base
        g.setColor(cHi);
        g.fillRect(x - 4, y, w + 8, 10);
        g.setColor(cDk);
        g.fillRect(x - 4, y + h - 14, w + 8, 14);
        g.setColor(cMid);
        g.fillRect(x - 3, y + h - 13, w + 6, 4);
        g.setColor(cInk);
        g.drawRect(x, y, w, h);
        g.drawRect(x - 4, y, w + 8, 10);
        g.drawRect(x - 4, y + h - 14, w + 8, 14);
    }

    private static void drawPixelLeadedWindow(Graphics2D g, int wx, int wy, int w, int h, int glowRgb, int coreRgb) {
        g.setColor(new Color(0x0c1015));
        g.fillArc(wx - 2, wy - 2, w + 4, w + 4, 0, 180);
        g.fillRect(wx - 2, wy + w / 2 - 2, w + 4, h - w / 2 + 4);
        g.setColor(new Color(glowRgb));
        g.fillArc(wx, wy, w, w, 0, 180);
        g.fillRect(wx, wy + w / 2, w, h - w / 2);
        g.setColor(new Color(coreRgb));
        g.fillRect(wx + 3, wy + 5, Math.max(2, w / 2 - 3), Math.max(4, h / 2 - 3));
        // Dark iron mullions & sill
        g.setColor(new Color(0x2e1c14));
        g.fillRect(wx + w / 2 - 1, wy + 1, 2, h);
        g.fillRect(wx, wy + h / 2 - 1, w, 2);
        g.setColor(new Color(0x6e6656));
        g.fillRect(wx - 3, wy + h, w + 6, 4);
        g.setColor(new Color(0x0c1015));
        g.drawRect(wx - 3, wy + h, w + 6, 4);
    }

    private static void drawPixelMossCluster(Graphics2D g, int x, int y, int w) {
        g.setColor(new Color(0x0c1015));
        g.fillRect(x - 1, y - 1, w + 2, 8);
        g.setColor(new Color(0x1f4d2c));
        g.fillRect(x, y, w, 6);
        g.setColor(new Color(0x3a8544));
        for (int mx = x + 2; mx < x + w - 4; mx += 6) {
            g.fillRect(mx, y, 4, 3);
        }
        g.setColor(new Color(0x65bd57));
        g.fillRect(x + 4, y, 4, 2);
    }

    private void drawArchedWindow(Graphics2D g, int wx, int wy, int w, int h, Color glow) {
        drawPixelLeadedWindow(g, wx, wy, w, h, glow.getRGB() & 0xFFFFFF, 0xfff4bd);
    }

    private void drawWheel(Graphics2D g, int cx, int cy, int r) {
        g.setColor(new Color(0x4a2c1e));
        g.setStroke(STROKE_3);
        g.drawOval(cx - r, cy - r, r * 2, r * 2);
        g.drawLine(cx - r, cy, cx + r, cy);
        g.drawLine(cx, cy - r, cx, cy + r);
    }

    private void drawLunarHatchStatic(Graphics2D g, int x, int y) {
        // Ancient gnarled roots arching over a suspiciously clean silver-titanium hatch
        Color rootDk = new Color(0x281c16);
        Color rootMid = new Color(0x473326);
        Color ink = new Color(0x0f1318);
        g.setColor(ink);
        g.fillRoundRect(x - 30, y - 34, 18, 34, 8, 8);
        g.fillRoundRect(x + 48, y - 32, 20, 32, 8, 8);
        g.setColor(rootDk);
        g.fillRoundRect(x - 28, y - 32, 14, 32, 6, 6);
        g.fillRoundRect(x + 50, y - 30, 16, 30, 6, 6);
        g.setColor(rootMid);
        g.fillRect(x - 25, y - 28, 6, 26);
        g.fillRect(x + 53, y - 26, 6, 24);

        // Clean uncorrupted brushed silver-titanium hatch casing buried under the roots
        g.setColor(ink);
        g.fillRoundRect(x - 4, y - 22, 48, 22, 6, 6);
        g.setColor(new Color(0x7d8fa6));
        g.fillRoundRect(x - 2, y - 20, 44, 18, 5, 5);
        g.setColor(new Color(0xcfd8e6));
        g.fillRect(x + 2, y - 18, 36, 12);
        g.setColor(new Color(0x8896ab));
        g.fillRect(x + 4, y - 16, 32, 9);
        // Clean rivets
        g.setColor(new Color(0xeef4fc));
        g.fillRect(x + 1, y - 17, 2, 2);
        g.fillRect(x + 37, y - 17, 2, 2);
        g.fillRect(x + 1, y - 6, 2, 2);
        g.fillRect(x + 37, y - 6, 2, 2);
    }

    private void drawMoonArchiveConsoleStatic(Graphics2D g, int x, int y) {
        Color ink = new Color(0x0f1318);
        g.setColor(ink);
        g.fillRect(x + 6, y - 38, 56, 38);
        g.fillRect(x + 14, y - 54, 40, 18);
        g.setColor(new Color(0x525e73));
        g.fillRect(x + 8, y - 36, 52, 34);
        g.setColor(new Color(0xb0bccb));
        g.fillRect(x + 10, y - 34, 48, 8);
        g.setColor(new Color(0x7d8fa6));
        g.fillRect(x + 16, y - 52, 36, 20);
        g.setColor(new Color(0xfabc2a));
        g.fillRect(x + 18, y - 22, 8, 4);
        g.fillRect(x + 30, y - 22, 16, 4);
    }

    private void drawObservatoryCoreStatic(Graphics2D g, int x, int y) {
        Color ink = new Color(0x0f1318);
        // Subterranean Aurelian-Lunar pedestal & containment pillars
        g.setColor(ink);
        g.fillRect(x - 16, y - 18, 104, 18);
        g.fillRect(x + 6, y - 48, 60, 30);
        g.fillRect(x - 8, y - 134, 14, 116);
        g.fillRect(x + 66, y - 134, 14, 116);
        g.setColor(new Color(0x464f63));
        g.fillRect(x - 14, y - 16, 100, 14);
        g.fillRect(x + 8, y - 46, 56, 28);
        g.setColor(new Color(0x8c9bb0));
        g.fillRect(x - 6, y - 132, 10, 114);
        g.fillRect(x + 68, y - 132, 10, 114);
        g.setColor(new Color(0xdce3ec));
        g.fillRect(x - 4, y - 130, 4, 110);
        g.fillRect(x + 72, y - 130, 4, 110);
        // Gold containment bands
        g.setColor(new Color(0xd8a842));
        g.fillRect(x - 10, y - 84, 92, 6);
        g.fillRect(x + 10, y - 48, 52, 4);
    }

    public Kind getKind() { return kind; }
    public List<Rectangle> getPlatforms() { return platforms; }
    public List<Point> getLightSources() { return lightSources; }
}
