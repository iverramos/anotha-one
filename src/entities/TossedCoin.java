package entities;

import utilities.Constants;
import world.TileMap;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * Gold coin tossed into the air (Ultrakill Marksman style).
 * Shooting it with a hyper-velocity hitscan weapon or charged arrow snaps a golden
 * crit ricochet beam directly onto enemies!
 */
public final class TossedCoin {
    private double x, y;
    private double vx, vy;
    private double spinTimer;
    private double life;
    private final double maxLife = 2.1;
    private boolean active = true;

    public TossedCoin(double x, double y, double vx, double vy) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
    }

    public void update(double dt, TileMap map) {
        if (!active) return;
        life += dt;
        spinTimer += dt * 18.0;
        vy += 700.0 * dt;
        x += vx * dt;
        y += vy * dt;

        int col = (int) (x / Constants.TILE);
        int row = (int) (y / Constants.TILE);
        if (x < 4 || x > map.getPixelWidth() - 4 || y < 4 || TileMap.isSolid(map.getForeground(col, row))) {
            active = false;
        }
        if (life >= maxLife) {
            active = false;
        }
    }

    public void render(Graphics2D g, int camX, int camY) {
        if (!active) return;
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);

        // Luminous target glint ring
        double pulse = 0.65 + 0.35 * Math.sin(spinTimer * 1.4);
        g.setColor(new Color(255, 234, 120, (int) (95 * pulse)));
        g.fillOval(rx - 9, ry - 9, 18, 18);

        // Spinning coin width foreshortening
        int halfW = Math.max(2, (int) Math.round(Math.abs(Math.cos(spinTimer)) * 5.0));
        g.setColor(new Color(0x14121a));
        g.fillOval(rx - halfW - 1, ry - 6, halfW * 2 + 2, 12);
        g.setColor(new Color(0xfabc2a));
        g.fillOval(rx - halfW, ry - 5, halfW * 2, 10);
        g.setColor(new Color(0xffffc4));
        g.fillRect(rx - Math.max(1, halfW / 2), ry - 3, Math.max(1, halfW), 4);
    }

    /** Shortest distance from this coin's center to ray segment (ox,oy)->(ox+dx*maxDist, oy+dy*maxDist). */
    public double distanceToRay(double ox, double oy, double dx, double dy, double maxDist) {
        double cx = x - ox;
        double cy = y - oy;
        double proj = cx * dx + cy * dy;
        if (proj < 0) proj = 0;
        if (proj > maxDist) proj = maxDist;
        double closestX = ox + dx * proj;
        double closestY = oy + dy * proj;
        return Math.hypot(x - closestX, y - closestY);
    }

    public double getHitRadius() { return 28.0; }
    public Rectangle getBounds() { return new Rectangle((int) (x - 12), (int) (y - 12), 24, 24); }
    public double getX() { return x; }
    public double getY() { return y; }
    public boolean isActive() { return active; }
    public void deactivate() { this.active = false; }
}
