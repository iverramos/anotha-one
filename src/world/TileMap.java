package world;

import entities.Entity;
import rendering.SpriteManager;
import utilities.Constants;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * TileMap managing dungeon/biome geometry, autotiling variations, decorative props,
 * swept-axis collision resolution (solids & one-way platforms including modular balconies),
 * and hazard spikes.
 */
public final class TileMap {
    public static final int EMPTY = -1;
    public static final int WALL = 0;
    public static final int FLOOR = 1;
    public static final int COBBLE = 2;
    public static final int WOOD_PLATFORM = 3;
    public static final int SPIKES = 4;
    public static final int BG_WALL = 5;
    public static final int BG_PILLAR = 6;
    public static final int PORTAL = 7;
    public static final int MOSSY_WALL = 8;
    public static final int BOSS_GATE = 9;

    // Environmental decoration tile indices (Row 1 of standardized biome tileset)
    public static final int DECOR_BUSH = 16;
    public static final int DECOR_CRATE = 17;
    public static final int DECOR_CHAIN_TOP = 18;
    public static final int DECOR_CHAIN_END = 19;
    public static final int DECOR_CRYSTAL_A = 20;
    public static final int DECOR_CRYSTAL_B = 21;
    public static final int DECOR_SIGN = 22;

    private final int cols;
    private final int rows;
    private final int[][] bgTiles;
    private final int[][] fgTiles;
    private final int[][] decorTiles;
    private final boolean[][] platformOverlay;
    private final SpriteManager sprites;
    private String tilesetId = "dungeon";
    private BufferedImage bgCache;
    private BufferedImage fgCache;
    private BufferedImage decorCache;
    private boolean hasBgTiles;
    private boolean hasDecorTiles;
    /** Continuous diagonal floor ramp (e.g., Stage 8-1 Grand Entrance Hall staircase). */
    public static final class SlopeRamp {
        public final double x0, y0, x1, y1;

        public SlopeRamp(double x0, double y0, double x1, double y1) {
            this.x0 = Math.min(x0, x1);
            this.y0 = (x0 <= x1) ? y0 : y1;
            this.x1 = Math.max(x0, x1);
            this.y1 = (x0 <= x1) ? y1 : y0;
        }

        public double yAt(double x) {
            double frac = Math.max(0.0, Math.min(1.0, (x - x0) / Math.max(1.0, x1 - x0)));
            return y0 + (y1 - y0) * frac;
        }
    }

    private final List<SlopeRamp> ramps = new ArrayList<>();
    private final Rectangle spikeRectCache = new Rectangle();
    private final Rectangle platCheckCache = new Rectangle();

    public void addSlopeRamp(double x0, double y0, double x1, double y1) {
        ramps.add(new SlopeRamp(x0, y0, x1, y1));
    }

    public List<SlopeRamp> getSlopeRamps() {
        return ramps;
    }

    public TileMap(SpriteManager sprites, int cols, int rows) {
        this.sprites = sprites;
        this.cols = cols;
        this.rows = rows;
        this.bgTiles = new int[rows][cols];
        this.fgTiles = new int[rows][cols];
        this.decorTiles = new int[rows][cols];
        this.platformOverlay = new boolean[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                bgTiles[r][c] = EMPTY;
                fgTiles[r][c] = EMPTY;
                decorTiles[r][c] = EMPTY;
            }
        }
    }

    public void setTileset(String tilesetId) {
        if (tilesetId != null && !tilesetId.isEmpty() && !tilesetId.equals(this.tilesetId)) {
            this.tilesetId = tilesetId;
            releaseCaches();
        }
    }

    public void releaseCaches() {
        bgCache = null;
        fgCache = null;
        decorCache = null;
    }

    public String getTilesetId() {
        return tilesetId;
    }

    public static boolean isSolid(int tile) {
        return tile == WALL || tile == FLOOR || tile == COBBLE || tile == MOSSY_WALL || tile == BOSS_GATE;
    }

    public static boolean isOneWayPlatform(int tile) {
        return tile == WOOD_PLATFORM;
    }

    public static boolean isHazard(int tile) {
        return tile == SPIKES;
    }

    public void setForeground(int col, int row, int tile) {
        if (col >= 0 && col < cols && row >= 0 && row < rows) {
            fgTiles[row][col] = tile;
            fgCache = null;
        }
    }

    public void setBackground(int col, int row, int tile) {
        if (col >= 0 && col < cols && row >= 0 && row < rows) {
            bgTiles[row][col] = tile;
            if (tile >= 0) hasBgTiles = true;
            bgCache = null;
        }
    }

    public void setDecoration(int col, int row, int decorTile) {
        if (col >= 0 && col < cols && row >= 0 && row < rows) {
            decorTiles[row][col] = decorTile;
            if (decorTile >= 0) hasDecorTiles = true;
            decorCache = null;
        }
    }

    public void setPlatformOverlay(int col, int row, boolean active) {
        if (col >= 0 && col < cols && row >= 0 && row < rows) {
            platformOverlay[row][col] = active;
        }
    }

    public boolean isPlatformOverlay(int col, int row) {
        if (col >= 0 && col < cols && row >= 0 && row < rows) {
            return platformOverlay[row][col];
        }
        return false;
    }

    public int getForeground(int col, int row) {
        if (col >= 0 && col < cols && row >= 0 && row < rows) {
            return fgTiles[row][col];
        }
        return WALL;
    }

    public int getDecor(int col, int row) {
        if (col >= 0 && col < cols && row >= 0 && row < rows) {
            return decorTiles[row][col];
        }
        return EMPTY;
    }

    /**
     * Resolves entity collisions against tiles with swept axis separation.
     */
    public void resolveCollisions(Entity e, double dt, boolean dropThrough) {
        resolveCollisions(e, dt, dropThrough, Collections.emptyList(), false);
    }

    /**
     * Resolves entity collisions against tiles plus non-blocky BuildingStructure platforms,
     * optionally enforcing invisible left/right level bounds (for wall-free outdoor stages).
     */
    public void resolveCollisions(Entity e, double dt, boolean dropThrough,
                                  List<Rectangle> extraPlatforms, boolean clampHorizontalEdges) {
        int t = Constants.TILE;
        final double eps = 0.001;
        double newX = e.getX() + e.getVx() * dt;
        double newY = e.getY() + e.getVy() * dt;
        int w = e.getWidth();
        int h = e.getHeight();

        if (clampHorizontalEdges) {
            double maxBound = getPixelWidth() - w - 6.0;
            if (newX < 6.0) {
                newX = 6.0;
                e.setVelocity(0, e.getVy());
            } else if (newX > maxBound) {
                newX = maxBound;
                e.setVelocity(0, e.getVy());
            }
        }

        // 0. Pre-step continuous diagonal SlopeRamp step-up before horizontal solid check so top ledge joints never snag!
        if (!ramps.isEmpty() && e.getVy() >= 0) {
            for (SlopeRamp ramp : ramps) {
                if (newX + w > ramp.x0 - 4 && newX < ramp.x1 + 4) {
                    double sampleX = Math.max(ramp.x0, Math.min(ramp.x1, newX + w * 0.5));
                    if (newX + w > ramp.x1 && ramp.y1 < ramp.y0) sampleX = ramp.x1;
                    double rampY = ramp.yAt(sampleX);
                    double curFoot = e.getY() + h;
                    if (curFoot >= rampY - 14.0 && curFoot <= rampY + 14.0) {
                        double liftedY = rampY - h;
                        if (liftedY < e.getY()) {
                            e.setPosition(e.getX(), liftedY);
                            newY = liftedY + Math.max(0.0, e.getVy() * dt);
                        }
                    }
                }
            }
        }

        // 1. Horizontal movement & collision
        int leftCol = (int) Math.floor((newX + eps) / t);
        int rightCol = (int) Math.floor((newX + w - eps) / t);
        int topRow = (int) Math.floor((e.getY() + eps) / t);
        int bottomRow = (int) Math.floor((e.getY() + h - eps) / t);

        if (e.getVx() > 0) {
            for (int r = topRow; r <= bottomRow; r++) {
                if (isSolid(getForeground(rightCol, r))) {
                    newX = rightCol * t - w;
                    e.setVelocity(0, e.getVy());
                    break;
                }
            }
        } else if (e.getVx() < 0) {
            for (int r = topRow; r <= bottomRow; r++) {
                if (isSolid(getForeground(leftCol, r))) {
                    newX = (leftCol + 1) * t;
                    e.setVelocity(0, e.getVy());
                    break;
                }
            }
        }
        e.setPosition(newX, e.getY());

        // 2. Vertical movement & collision
        leftCol = (int) Math.floor((e.getX() + eps) / t);
        rightCol = (int) Math.floor((e.getX() + w - eps) / t);
        topRow = (int) Math.floor((newY + eps) / t);
        bottomRow = (int) Math.floor((newY + h - eps) / t);

        boolean ground = false;
        if (e.getVy() >= 0) {
            for (int c = leftCol; c <= rightCol; c++) {
                int tile = getForeground(c, bottomRow);
                boolean oneWay = isOneWayPlatform(tile) || isPlatformOverlay(c, bottomRow);
                if (isSolid(tile)) {
                    newY = bottomRow * t - h;
                    e.setVelocity(e.getVx(), 0);
                    ground = true;
                    break;
                } else if (oneWay && !dropThrough) {
                    double oldFoot = e.getY() + h;
                    double platformTop = bottomRow * t;
                    if (oldFoot <= platformTop + 10) {
                        newY = platformTop - h;
                        e.setVelocity(e.getVx(), 0);
                        ground = true;
                        break;
                    }
                }
            }
            if (!ramps.isEmpty() && !dropThrough) {
                double oldFoot = e.getY() + h;
                double newFoot = newY + h;
                double footX = e.getX() + w * 0.5;
                double snapDown = (ground || e.isOnGround()) ? 14.0 : 2.0;
                for (SlopeRamp ramp : ramps) {
                    if (e.getX() + w > ramp.x0 - 2 && e.getX() < ramp.x1 + 2) {
                        double sampleX = Math.max(ramp.x0, Math.min(ramp.x1, footX));
                        if (e.getX() + w > ramp.x1 && ramp.y1 < ramp.y0) {
                            sampleX = ramp.x1;
                        }
                        double rampY = ramp.yAt(sampleX);
                        if (rampY - h <= newY && oldFoot <= rampY + 16.0 && newFoot >= rampY - snapDown) {
                            newY = rampY - h;
                            e.setVelocity(e.getVx(), 0);
                            ground = true;
                            break;
                        }
                    }
                }
            }
            if (!ground && !dropThrough && extraPlatforms != null) {
                double oldFoot = e.getY() + h;
                double newFoot = newY + h;
                for (Rectangle plat : extraPlatforms) {
                    if (e.getX() + w > plat.x + 3 && e.getX() < plat.x + plat.width - 3) {
                        if (oldFoot <= plat.y + 12 && newFoot >= plat.y - 0.5) {
                            newY = plat.y - h;
                            e.setVelocity(e.getVx(), 0);
                            ground = true;
                            break;
                        }
                    }
                }
            }
            if (!ground) {
                int supportRow = (int) Math.floor((newY + h + 0.02) / t);
                double surfaceY = supportRow * t;
                if (Math.abs((newY + h) - surfaceY) <= 0.05) {
                    for (int c = leftCol; c <= rightCol; c++) {
                        int tile = getForeground(c, supportRow);
                        boolean oneWay = isOneWayPlatform(tile) || isPlatformOverlay(c, supportRow);
                        if (isSolid(tile) || (oneWay && !dropThrough)) {
                            newY = surfaceY - h;
                            e.setVelocity(e.getVx(), 0);
                            ground = true;
                            break;
                        }
                    }
                }
            }
        } else {
            for (int c = leftCol; c <= rightCol; c++) {
                if (isSolid(getForeground(c, topRow))) {
                    newY = (topRow + 1) * t;
                    e.setVelocity(e.getVx(), 0);
                    break;
                }
            }
        }

        e.setPosition(e.getX(), newY);
        e.setOnGround(ground);
    }

    /**
     * Validates that a rectangle lies strictly within playable bounds (walls or surface limits)
     * and does not intersect solid tiles or spike hazards.
     */
    public boolean isRectClearOfSolidsAndHazards(double x, double y, int w, int h,
                                                  List<Rectangle> extraPlatforms, boolean outdoor) {
        int t = Constants.TILE;
        double minX = outdoor ? 12.0 : (2.0 * t + 4.0);
        double maxX = (outdoor ? getPixelWidth() - 12.0 : ((cols - 2.0) * t - 4.0)) - w;
        double minY = outdoor ? 24.0 : (2.0 * t + 4.0);
        double maxY = (rows - 2.0) * t - h;
        if (x < minX || x > maxX || y < minY || y > maxY) return false;

        final double eps = 1.0;
        int c0 = Math.max(0, (int) Math.floor((x + eps) / t));
        int c1 = Math.min(cols - 1, (int) Math.floor((x + w - eps) / t));
        int r0 = Math.max(0, (int) Math.floor((y + eps) / t));
        int r1 = Math.min(rows - 1, (int) Math.floor((y + h - eps) / t));

        for (int r = r0; r <= r1; r++) {
            for (int c = c0; c <= c1; c++) {
                int tile = getForeground(c, r);
                if (isSolid(tile) || isHazard(tile)) return false;
            }
        }
        if (extraPlatforms != null) {
            platCheckCache.setBounds((int) Math.round(x), (int) Math.round(y), w, h);
            for (Rectangle plat : extraPlatforms) {
                if (plat.height > 18 && platCheckCache.intersects(plat)) return false;
            }
        }
        if (!ramps.isEmpty()) {
            double cx = x + w * 0.5;
            for (SlopeRamp ramp : ramps) {
                if (cx >= ramp.x0 && cx <= ramp.x1 && y + h > ramp.yAt(cx) + 4) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Finds a guaranteed wall-safe, floor-safe teleport coordinate near (desiredX, desiredY),
     * trying local horizontal/vertical offsets before falling back safely.
     */
    public Point2D.Double findSafeTeleportPos(double desiredX, double desiredY, int w, int h,
                                              double fallbackX, double fallbackY,
                                              List<Rectangle> extraPlatforms, boolean outdoor) {
        int t = Constants.TILE;
        double minX = outdoor ? 12.0 : (2.0 * t + 4.0);
        double maxX = Math.max(minX, (outdoor ? getPixelWidth() - 12.0 : ((cols - 2.0) * t - 4.0)) - w);
        double minY = outdoor ? 24.0 : (2.0 * t + 4.0);
        double maxY = Math.max(minY, (rows - 2.0) * t - h);

        double baseX = Math.max(minX, Math.min(maxX, desiredX));
        double baseY = Math.max(minY, Math.min(maxY, desiredY));
        double floorY = (rows - 2.0) * t - h;

        int[] dxs = {0, -56, 56, -112, 112, -168, 168};
        int[] dys = {0, -32, -64};
        for (int dy : dys) {
            for (int dx : dxs) {
                double cx = Math.max(minX, Math.min(maxX, baseX + dx));
                double cy = Math.max(minY, Math.min(maxY, baseY + dy));
                if (isRectClearOfSolidsAndHazards(cx, cy, w, h, extraPlatforms, outdoor)) {
                    return new Point2D.Double(cx, cy);
                }
            }
        }
        for (int dx : dxs) {
            double cx = Math.max(minX, Math.min(maxX, baseX + dx));
            if (isRectClearOfSolidsAndHazards(cx, floorY, w, h, extraPlatforms, outdoor)) {
                return new Point2D.Double(cx, floorY);
            }
        }
        double fx = Math.max(minX, Math.min(maxX, fallbackX));
        double fy = Math.max(minY, Math.min(maxY, fallbackY));
        return new Point2D.Double(fx, fy);
    }

    /** Clamps any entity strictly inside playable horizontal/vertical stage boundaries. */
    public void clampEntityToPlayableBounds(Entity e, boolean outdoor) {
        int t = Constants.TILE;
        double minX = outdoor ? 8.0 : (2.0 * t + 2.0);
        double maxX = Math.max(minX, (outdoor ? getPixelWidth() - 8.0 : ((cols - 2.0) * t - 2.0)) - e.getWidth());
        double minY = outdoor ? 16.0 : (2.0 * t + 2.0);
        double maxY = Math.max(minY, (rows - 2.0) * t - e.getHeight());
        double cx = Math.max(minX, Math.min(maxX, e.getX()));
        double cy = Math.max(minY, Math.min(maxY, e.getY()));
        if (cx != e.getX() || cy != e.getY()) {
            e.setPosition(cx, cy);
        }
    }

    public boolean checkHazard(Rectangle r) {
        int t = Constants.TILE;
        int c0 = Math.max(0, r.x / t);
        int c1 = Math.min(cols - 1, (r.x + r.width) / t);
        int r0 = Math.max(0, r.y / t);
        int r1 = Math.min(rows - 1, (r.y + r.height) / t);

        for (int row = r0; row <= r1; row++) {
            for (int col = c0; col <= c1; col++) {
                if (isHazard(fgTiles[row][col])) {
                    spikeRectCache.setBounds(col * t + 4, row * t + 16, t - 8, t - 16);
                    if (r.intersects(spikeRectCache)) return true;
                }
            }
        }
        return false;
    }

    public void renderBackground(Graphics2D g, int camX, int camY) {
        if (!hasBgTiles) return;
        if (bgCache == null) {
            bgCache = buildLayerCache(0);
        }
        blitLayer(g, bgCache, camX, camY);
    }

    public void renderDecorations(Graphics2D g, int camX, int camY) {
        if (!hasDecorTiles) return;
        if (decorCache == null) {
            decorCache = buildLayerCache(2);
        }
        blitLayer(g, decorCache, camX, camY);
    }

    /** Renders foreground tiles from pre-autotiled offscreen cache with single-blit viewport copy. */
    public void renderForeground(Graphics2D g, int camX, int camY) {
        if (fgCache == null) {
            fgCache = buildLayerCache(1);
        }
        blitLayer(g, fgCache, camX, camY);
    }

    private BufferedImage buildLayerCache(int layer) {
        int t = Constants.TILE;
        BufferedImage img = new BufferedImage(cols * t, rows * t, BufferedImage.TYPE_INT_ARGB);
        Graphics2D lg = img.createGraphics();
        lg.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int tile = (layer == 0) ? bgTiles[r][c] : ((layer == 1) ? fgTiles[r][c] : decorTiles[r][c]);
                if (tile >= 0) {
                    int renderTile = (layer == 1) ? resolveAutotile(c, r, tile) : tile;
                    lg.drawImage(sprites.tile(tilesetId, renderTile), c * t, r * t, null);
                }
            }
        }
        lg.dispose();
        return img;
    }

    private void blitLayer(Graphics2D g, BufferedImage layerImg, int camX, int camY) {
        int mapW = cols * Constants.TILE;
        int mapH = rows * Constants.TILE;
        int sx1 = Math.max(0, camX);
        int sy1 = Math.max(0, camY);
        int sx2 = Math.min(mapW, camX + Constants.VIEW_W + 4);
        int sy2 = Math.min(mapH, camY + Constants.VIEW_H + 4);
        if (sx2 <= sx1 || sy2 <= sy1) return;
        int dx1 = sx1 - camX;
        int dy1 = sy1 - camY;
        g.drawImage(layerImg, dx1, dy1, dx1 + (sx2 - sx1), dy1 + (sy2 - sy1), sx1, sy1, sx2, sy2, null);
    }

    private int resolveAutotile(int c, int r, int baseTile) {
        int h = Math.abs((c * 73856093) ^ (r * 19349663));
        boolean upSolid = (r > 0) && isSolid(fgTiles[r - 1][c]);
        boolean leftSolid = (c > 0) && isSolid(fgTiles[r][c - 1]);
        boolean rightSolid = (c < cols - 1) && isSolid(fgTiles[r][c + 1]);

        if (baseTile == FLOOR) {
            if (!upSolid) {
                if (!leftSolid) return 12;
                if (!rightSolid) return 13;
                int m = h % 5;
                if (m == 0) return 10;
                if (m == 1) return 11;
                return 1;
            }
            return (h % 3 == 0) ? 15 : 2;
        }
        if (baseTile == WALL) {
            if (!upSolid && r > 1) {
                return (h % 3 == 0) ? 10 : 1;
            }
            return (h % 4 == 0) ? 14 : 0;
        }
        if (baseTile == COBBLE) {
            return (h % 3 == 0) ? 15 : 2;
        }
        return baseTile;
    }

    public int getPixelWidth() { return cols * Constants.TILE; }
    public int getPixelHeight() { return rows * Constants.TILE; }
    public int getCols() { return cols; }
    public int getRows() { return rows; }
}
