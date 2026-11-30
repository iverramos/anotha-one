package world;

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
        ROYAL_THRONE_DAIS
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
    private static final Color COL_BANNER_GOLD = new Color(0xfabc2a);
    private static final Color COL_IVY_LEAF    = new Color(0x3a7a4f);
    private static final Color COL_DOOR_WOOD   = new Color(0x473428);
    private static final Color COL_SIGIL_VIO   = new Color(0xad47f0);

    private final Kind kind;
    private final int x;
    private final int groundY;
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
        this.kind = kind;
        this.x = x;
        this.groundY = groundY;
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
        }
    }

    public void render(Graphics2D g, int camX, int camY, double animTime) {
        int rx = x - camX;
        if (rx + cacheOffX + cacheW < -36 || rx + cacheOffX > Constants.VIEW_W + 36) return;
        int ry = groundY - camY;
        if (ry + cacheOffY > Constants.VIEW_H + 36 || ry + cacheOffY + cacheH < -36) return;

        if (staticCache == null) {
            ensureStaticCache();
        }
        g.drawImage(staticCache, rx + cacheOffX, ry + cacheOffY, null);
        drawAnimatedOverlay(g, rx, ry, animTime);
    }

    private void ensureStaticCache() {
        BufferedImage img = new BufferedImage(cacheW, cacheH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D cg = img.createGraphics();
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
            default:
                break;
        }
        g.setStroke(oldStroke);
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
        // Stone plinth foundation
        g.setColor(new Color(0x3a4154));
        g.fillRect(rx + 6, ry - 26, 134, 26);
        g.setColor(new Color(0x1b1d28));
        g.drawRect(rx + 6, ry - 26, 134, 26);

        // Cream Tudor plaster upper body with angled diagonal timber beams
        g.setColor(new Color(0xd6cbb8));
        g.fillRect(rx + 10, ry - 94, 126, 68);
        g.setColor(new Color(0x4a2c1e));
        g.setStroke(STROKE_4);
        g.drawRect(rx + 10, ry - 94, 126, 68);
        g.drawLine(rx + 10, ry - 94, rx + 50, ry - 26);
        g.drawLine(rx + 136, ry - 94, rx + 96, ry - 26);
        g.drawLine(rx + 73, ry - 94, rx + 73, ry - 26);

        // Arched oak front door
        g.setColor(new Color(0x1b141a));
        g.fillArc(rx + 58, ry - 60, 30, 30, 0, 180);
        g.fillRect(rx + 58, ry - 45, 30, 45);
        g.setColor(new Color(0x6e442b));
        g.fillArc(rx + 61, ry - 57, 24, 26, 0, 180);
        g.fillRect(rx + 61, ry - 44, 24, 44);
        g.setColor(COL_BANNER_GOLD);
        g.fillOval(rx + 78, ry - 24, 4, 4);

        // Arched glowing windows
        drawArchedWindow(g, rx + 26, ry - 64, 22, 26, new Color(0xffd266));
        drawArchedWindow(g, rx + 98, ry - 64, 22, 26, new Color(0xffd266));

        // Brick chimney
        g.setColor(new Color(0x78362a));
        g.fillRect(rx + 102, ry - 154, 18, 44);
        g.setColor(new Color(0x1b141a));
        g.drawRect(rx + 102, ry - 154, 18, 44);

        // Multi-layered pitched terracotta Polygon roof (asymmetric Dormer gable!)
        Polygon shadowRoof = new Polygon(
                new int[]{rx - 14, rx + 73, rx + 166, rx + 158, rx + 73, rx - 6},
                new int[]{ry - 88, ry - 146, ry - 88, ry - 82, ry - 134, ry - 82}, 6);
        g.setColor(new Color(0x522119));
        g.fillPolygon(shadowRoof);

        Polygon mainRoof = new Polygon(
                new int[]{rx - 12, rx + 73, rx + 164, rx + 148, rx + 73, rx + 2},
                new int[]{ry - 92, ry - 148, ry - 92, ry - 92, ry - 130, ry - 92}, 6);
        Polygon roofFill = new Polygon(
                new int[]{rx - 14, rx + 73, rx + 164},
                new int[]{ry - 90, ry - 146, ry - 90}, 3);
        g.setColor(new Color(0xa6422b));
        g.fillPolygon(roofFill);
        g.setColor(new Color(0xc75c38));
        g.drawPolygon(mainRoof);
        g.setColor(new Color(0x18131a));
        g.setStroke(STROKE_2_5);
        g.drawPolygon(roofFill);
    }

    private void drawBurningWagonStatic(Graphics2D g, int rx, int ry) {
        // Slanted broken supply wagon body
        Polygon bed = new Polygon(
                new int[]{rx + 8, rx + 96, rx + 102, rx + 14},
                new int[]{ry - 18, ry - 26, ry - 52, ry - 44}, 4);
        g.setColor(new Color(0x5c361e));
        g.fillPolygon(bed);
        g.setColor(new Color(0x1b141a));
        g.setStroke(STROKE_2);
        g.drawPolygon(bed);

        // Tattered canvas ribs
        g.setColor(new Color(0xb5a892));
        g.drawArc(rx + 18, ry - 66, 36, 36, 15, 165);
        g.drawArc(rx + 48, ry - 68, 36, 36, 10, 155);

        // Two spoked wooden wheels
        drawWheel(g, rx + 26, ry - 16, 15);
        drawWheel(g, rx + 82, ry - 16, 15);
    }

    private void drawWatchtowerBarnStatic(Graphics2D g, int rx, int ry) {
        // Tapered stone base + tall timber watchtower
        Polygon tower = new Polygon(
                new int[]{rx + 14, rx + 116, rx + 106, rx + 24},
                new int[]{ry, ry, ry - 162, ry - 162}, 4);
        g.setColor(new Color(0x4b3b30));
        g.fillPolygon(tower);
        g.setColor(new Color(0x1a141c));
        g.setStroke(STROKE_2_5);
        g.drawPolygon(tower);

        // Crossed diagonal structural beams
        g.setColor(new Color(0x70482b));
        g.setStroke(STROKE_4);
        g.drawLine(rx + 18, ry - 8, rx + 110, ry - 90);
        g.drawLine(rx + 112, ry - 8, rx + 22, ry - 90);
        g.drawLine(rx + 8, ry - 92, rx + 122, ry - 92);

        // High lookout arch window
        drawArchedWindow(g, rx + 52, ry - 144, 24, 30, new Color(0xffb838));

        // Steep shingled spire roof
        Polygon roof = new Polygon(
                new int[]{rx + 10, rx + 65, rx + 120},
                new int[]{ry - 160, ry - 216, ry - 160}, 3);
        g.setColor(new Color(0x3a4663));
        g.fillPolygon(roof);
        g.setColor(new Color(0x16131c));
        g.setStroke(STROKE_2_5);
        g.drawPolygon(roof);
    }

    private void drawWeepingTreeStatic(Graphics2D g, int rx, int ry) {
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
        Polygon base = new Polygon(
                new int[]{rx + 4, rx + 96, rx + 84, rx + 16},
                new int[]{ry, ry, ry - 66, ry - 66}, 4);
        g.setColor(new Color(0x3b4a46));
        g.fillPolygon(base);
        Polygon cap = new Polygon(
                new int[]{rx - 6, rx + 50, rx + 106},
                new int[]{ry - 66, ry - 94, ry - 66}, 3);
        g.setColor(new Color(0x296144));
        g.fillPolygon(cap);
        g.setColor(new Color(0x14121a));
        g.drawPolygon(base);
        g.drawPolygon(cap);
    }

    private void drawRuinedHouse(Graphics2D g, int rx, int ry) {
        Polygon wall = new Polygon(
                new int[]{rx + 4, rx + 114, rx + 110, rx + 88, rx + 64, rx + 42, rx + 6},
                new int[]{ry, ry, ry - 114, ry - 96, ry - 118, ry - 82, ry - 86}, 7);
        g.setColor(new Color(0x36323d));
        g.fillPolygon(wall);
        g.setColor(new Color(0x151218));
        g.setStroke(STROKE_2_5);
        g.drawPolygon(wall);

        Polygon roofHalf = new Polygon(
                new int[]{rx + 40, rx + 96, rx + 120, rx + 46},
                new int[]{ry - 114, ry - 134, ry - 106, ry - 106}, 4);
        g.setColor(new Color(0x52312a));
        g.fillPolygon(roofHalf);
        g.setColor(new Color(0x151218));
        g.drawPolygon(roofHalf);

        drawArchedWindow(g, rx + 20, ry - 56, 20, 26, new Color(0xe85a1c));
        g.setColor(new Color(0x18121a));
        g.fillArc(rx + 62, ry - 54, 26, 28, 0, 180);
        g.fillRect(rx + 62, ry - 40, 26, 40);
    }

    private void drawCollapsedBellTower(Graphics2D g, int rx, int ry) {
        Polygon tower = new Polygon(
                new int[]{rx + 8, rx + 104, rx + 94, rx + 70, rx + 44, rx + 18},
                new int[]{ry, ry, ry - 166, ry - 148, ry - 166, ry - 164}, 6);
        g.setColor(new Color(0x45495c));
        g.fillPolygon(tower);
        g.setColor(new Color(0x14121a));
        g.setStroke(STROKE_2_5);
        g.drawPolygon(tower);

        g.setColor(new Color(0x5c3a24));
        g.fillRect(rx + 8, ry - 88, 96, 8);
        g.fillRect(rx + 18, ry - 166, 76, 8);

        g.setColor(new Color(0xb58632));
        g.fillArc(rx + 44, ry - 154, 24, 28, 0, 180);
        Polygon bell = new Polygon(
                new int[]{rx + 42, rx + 70, rx + 64, rx + 48},
                new int[]{ry - 122, ry - 122, ry - 142, ry - 142}, 4);
        g.fillPolygon(bell);
    }

    private void drawMerchantOutpostStatic(Graphics2D g, int rx, int ry) {
        g.setColor(new Color(0x4f301b));
        g.fillRect(rx + 12, ry - 94, 8, 94);
        g.fillRect(rx + 144, ry - 94, 8, 94);
        g.fillRect(rx + 14, ry - 34, 134, 34);
        g.setColor(new Color(0x16131c));
        g.drawRect(rx + 14, ry - 34, 134, 34);

        Polygon awning = new Polygon(
                new int[]{rx + 2, rx + 82, rx + 162},
                new int[]{ry - 90, ry - 134, ry - 90}, 3);
        g.setColor(new Color(0xb82c3a));
        g.fillPolygon(awning);
        for (int s = -2; s <= 2; s += 2) {
            Polygon stripe = new Polygon(
                    new int[]{rx + 82 + s * 22 - 10, rx + 82, rx + 82 + s * 22 + 12},
                    new int[]{ry - 90, ry - 134, ry - 90}, 3);
            g.setColor(new Color(0xe8dcc4));
            g.fillPolygon(stripe);
        }
        g.setColor(COL_BANNER_GOLD);
        g.setStroke(STROKE_3);
        g.drawPolygon(awning);
    }

    private void drawObsidianGatehouseStatic(Graphics2D g, int rx, int ry) {
        Polygon gate = new Polygon(
                new int[]{rx + 4, rx + 146, rx + 132, rx + 18},
                new int[]{ry, ry, ry - 116, ry - 116}, 4);
        g.setColor(new Color(0x1c2436));
        g.fillPolygon(gate);
        g.setColor(new Color(0x0c0e14));
        g.setStroke(STROKE_2_5);
        g.drawPolygon(gate);

        g.setColor(new Color(0x090c14));
        g.fillArc(rx + 46, ry - 86, 58, 58, 0, 180);
        g.fillRect(rx + 46, ry - 58, 58, 58);
    }

    private void drawRunicMonolithStatic(Graphics2D g, int rx, int ry) {
        Polygon stone = new Polygon(
                new int[]{rx + 6, rx + 50, rx + 42, rx + 28, rx + 14},
                new int[]{ry, ry, ry - 98, ry - 122, ry - 98}, 5);
        g.setColor(new Color(0x21293b));
        g.fillPolygon(stone);
        g.setColor(new Color(0x0e1118));
        g.drawPolygon(stone);
    }

    private void drawArcaneBoilerStatic(Graphics2D g, int rx, int ry) {
        g.setColor(new Color(0x523718));
        g.fillRect(rx + 42, ry - 178, 24, 44);
        g.setColor(new Color(0x8c5f24));
        g.fillRoundRect(rx + 10, ry - 88, 90, 88, 28, 28);
        g.setColor(new Color(0x161218));
        g.setStroke(STROKE_2_5);
        g.drawRoundRect(rx + 10, ry - 88, 90, 88, 28, 28);

        g.setColor(new Color(0x4a5266));
        g.fillRect(rx + 24, ry - 142, 62, 10);
    }

    private void drawFoundryGantry(Graphics2D g, int rx, int ry) {
        g.setColor(new Color(0x3a3f4f));
        g.fillRect(rx + 8, ry - 96, 8, 96);
        g.fillRect(rx + 136, ry - 96, 8, 96);
        g.setColor(new Color(0x6b5028));
        g.fillRect(rx, ry - 96, 152, 10);
        g.setColor(new Color(0x16131c));
        g.drawRect(rx, ry - 96, 152, 10);
        g.setColor(new Color(0xffa638));
        g.fillOval(rx + 70, ry - 116, 12, 12);
    }

    private void drawFoundryPipeHorizontal(Graphics2D g, int rx, int ry) {
        g.setColor(new Color(0x4b5466));
        g.fillRect(rx, ry, 176, 18);
        g.setColor(new Color(0x8896ab));
        g.fillRect(rx, ry + 2, 176, 5);
        g.setColor(new Color(0x282d38));
        g.fillRect(rx, ry + 13, 176, 5);
        g.setColor(new Color(0x16131c));
        g.setStroke(STROKE_2);
        g.drawRect(rx, ry, 176, 18);
        int[] joints = {0, 82, 168};
        for (int j : joints) {
            g.setColor(new Color(0x9e6a26));
            g.fillRect(rx + j, ry - 3, 10, 24);
            g.setColor(COL_BANNER_GOLD);
            g.fillRect(rx + j + 2, ry, 3, 18);
            g.setColor(new Color(0x16131c));
            g.drawRect(rx + j, ry - 3, 10, 24);
        }
    }

    private void drawFoundryPipeAngled(Graphics2D g, int rx, int ry, boolean reverse) {
        int yStart = reverse ? ry - 96 : ry - 14;
        int yEnd = reverse ? ry - 14 : ry - 96;
        Polygon pipeBody = new Polygon(
                new int[]{rx, rx + 174, rx + 174, rx},
                new int[]{yStart, yEnd, yEnd + 18, yStart + 18}, 4);
        g.setColor(new Color(0x4f5a6e));
        g.fillPolygon(pipeBody);
        g.setColor(new Color(0x8fa2bd));
        g.setStroke(STROKE_4);
        g.drawLine(rx + 2, yStart + 4, rx + 172, yEnd + 4);
        g.setColor(new Color(0x16131c));
        g.setStroke(STROKE_2);
        g.drawPolygon(pipeBody);
        g.setColor(new Color(0x303645));
        g.fillRect(rx + 18, yStart + 14, 8, ry - (yStart + 14));
        g.fillRect(rx + 146, yEnd + 14, 8, ry - (yEnd + 14));
        for (int j = 0; j < 3; j++) {
            int jx = rx + 26 + j * 58;
            int jy = yStart + (yEnd - yStart) * (26 + j * 58) / 174;
            g.setColor(new Color(0x9e6a26));
            g.fillRect(jx - 4, jy - 3, 10, 24);
            g.setColor(new Color(0x16131c));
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
        g.setColor(new Color(0x131720));
        g.fillRect(rx + 18, ry - 32, 144, 32);
        g.setColor(new Color(0x343d4d));
        g.setStroke(STROKE_3);
        for (int bx = rx + 26; bx <= rx + 150; bx += 14) {
            g.drawLine(bx, ry - 32, bx, ry);
        }

        g.setColor(new Color(0xd8cbb4));
        g.fillRect(rx + 4, ry - 92, 172, 16);
        g.fillRect(rx + 4, ry - 76, 28, 76);
        g.fillRect(rx + 148, ry - 76, 28, 76);
        g.setColor(new Color(0xbaa98e));
        g.fillArc(rx + 32, ry - 76, 116, 68, 0, 180);
        g.setColor(new Color(0xf0e4cf));
        g.fillRect(rx + 4, ry - 94, 172, 5);
        g.setColor(new Color(0x282233));
        g.setStroke(STROKE_2);
        g.drawRect(rx + 4, ry - 92, 172, 16);

        drawIvyAndBlossoms(g, rx + 22, ry - 78, 136);
        drawGoldenTorchBase(g, rx + 22, ry - 118);
        drawGoldenTorchBase(g, rx + 156, ry - 118);
    }

    private void drawCourtyardStaircaseStatic(Graphics2D g, int rx, int ry) {
        for (int step = 0; step < 3; step++) {
            int sx = rx + step * 40;
            int sh = (step + 1) * 36;
            int sw = (step == 2) ? 64 : 48;
            g.setColor(new Color(0xd8cbb4));
            g.fillRect(sx, ry - sh, sw, sh);
            g.setColor(new Color(0xf4ead5));
            g.fillRect(sx, ry - sh, sw, 6);
            g.setColor(new Color(0x4a3e30));
            g.drawRect(sx, ry - sh, sw, sh);
        }
        drawIvyAndBlossoms(g, rx + 12, ry - 26, 72);
        drawGoldenTorchBase(g, rx + 112, ry - 134);
    }

    private void drawIvyColonnadeStatic(Graphics2D g, int rx, int ry) {
        g.setColor(new Color(0xe3d6c0));
        g.fillRect(rx + 12, ry - 120, 22, 120);
        g.fillRect(rx + 110, ry - 120, 22, 120);
        g.fillRect(rx + 4, ry - 128, 136, 14);
        g.setColor(new Color(0xbaa98e));
        g.fillRect(rx + 8, ry - 12, 30, 12);
        g.fillRect(rx + 106, ry - 12, 30, 12);
        g.setColor(new Color(0x3a3228));
        g.drawRect(rx + 12, ry - 120, 22, 120);
        g.drawRect(rx + 110, ry - 120, 22, 120);
        g.drawRect(rx + 4, ry - 128, 136, 14);

        drawIvyAndBlossoms(g, rx + 14, ry - 114, 114);
        drawGoldenTorchBase(g, rx + 72, ry - 102);
    }

    private void drawGrandCastleDoorStatic(Graphics2D g, int rx, int ry) {
        Polygon archWall = new Polygon(
                new int[]{rx - 14, rx + 206, rx + 196, rx - 4},
                new int[]{ry, ry, ry - 168, ry - 168}, 4);
        g.setColor(new Color(0xd8cab2));
        g.fillPolygon(archWall);
        g.setColor(new Color(0xede1cb));
        g.fillRect(rx - 18, ry - 176, 228, 12);
        g.setColor(new Color(0x282233));
        g.setStroke(STROKE_2_5);
        g.drawPolygon(archWall);
        g.drawRect(rx - 18, ry - 176, 228, 12);

        int doorX = rx + 26;
        int doorY = ry - 138;
        int doorW = 140;
        int doorH = 138;
        g.setColor(new Color(0x100b1a));
        g.fillArc(doorX, doorY, doorW, 88, 0, 180);
        g.fillRect(doorX, doorY + 44, doorW, doorH - 44);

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
        g.setColor(new Color(0x281e36));
        g.fillRect(rx, ry - 24, 210, 24);
        g.fillRect(rx + 28, ry - 48, 154, 24);
        g.setColor(COL_BANNER_GOLD);
        g.drawRect(rx, ry - 24, 210, 24);
        g.drawRect(rx + 28, ry - 48, 154, 24);
        g.setColor(new Color(0x521020));
        Polygon crest = new Polygon(
                new int[]{rx + 56, rx + 154, rx + 138, rx + 105, rx + 72},
                new int[]{ry - 48, ry - 48, ry - 156, ry - 196, ry - 156}, 5);
        g.fillPolygon(crest);
        g.setColor(COL_BANNER_GOLD);
        g.drawPolygon(crest);
        drawGoldenTorchBase(g, rx + 20, ry - 72);
        drawGoldenTorchBase(g, rx + 190, ry - 72);
    }

    private void drawArchedWindow(Graphics2D g, int wx, int wy, int w, int h, Color glow) {
        g.setColor(new Color(0x1a131c));
        g.fillArc(wx - 2, wy - 2, w + 4, w + 4, 0, 180);
        g.fillRect(wx - 2, wy + w / 2 - 2, w + 4, h - w / 2 + 4);
        g.setColor(glow);
        g.fillArc(wx, wy, w, w, 0, 180);
        g.fillRect(wx, wy + w / 2, w, h - w / 2);
        g.setColor(new Color(0x4a2c1e));
        g.setStroke(STROKE_2);
        g.drawLine(wx + w / 2, wy + 2, wx + w / 2, wy + h);
        g.drawLine(wx, wy + h / 2, wx + w, wy + h / 2);
    }

    private void drawWheel(Graphics2D g, int cx, int cy, int r) {
        g.setColor(new Color(0x4a2c1e));
        g.setStroke(STROKE_3);
        g.drawOval(cx - r, cy - r, r * 2, r * 2);
        g.drawLine(cx - r, cy, cx + r, cy);
        g.drawLine(cx, cy - r, cx, cy + r);
    }

    public Kind getKind() { return kind; }
    public List<Rectangle> getPlatforms() { return platforms; }
    public List<Point> getLightSources() { return lightSources; }
}
