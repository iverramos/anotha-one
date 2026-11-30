package entities;

import rendering.SpriteManager;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Ranged combat projectiles: Arrows, Bullets, Fireballs, Void Homing Bolts, and Boss Dark Orbs.
 */
public final class Projectile {
    public enum Type { ARROW, BULLET, FIREBALL, DARK_ORB, HOMING_VOID }
    public enum Owner { PLAYER, ENEMY }

    private static final Color COL_VOID_OUTER = new Color(173, 71, 240, 110);
    private static final Color COL_VOID_INNER = new Color(130, 240, 255, 220);

    private double x, y;
    private double vx, vy;
    private final Type type;
    private Owner owner;
    private int damage;
    private boolean crit;
    private final double gravityScale;
    private final double maxLife;
    private double life;
    private boolean active = true;
    private final SpriteManager sprites;
    private final Rectangle boundsCache = new Rectangle();

    public Projectile(SpriteManager sprites, double x, double y, double angle, double speed, Type type, Owner owner, int damage) {
        this(sprites, x, y, angle, speed, type, owner, damage, false, 1.0);
    }

    public Projectile(SpriteManager sprites, double x, double y, double angle, double speed, Type type, Owner owner, int damage, boolean crit, double gravityScale) {
        this.sprites = sprites;
        this.x = x;
        this.y = y;
        this.vx = Math.cos(angle) * speed;
        this.vy = Math.sin(angle) * speed;
        this.type = type;
        this.owner = owner;
        this.damage = damage;
        this.crit = crit;
        this.gravityScale = gravityScale;
        this.maxLife = (type == Type.BULLET) ? 0.6 : 2.5;
    }

    public void update(double dt) {
        update(dt, null);
    }

    public void update(double dt, List<Enemy> enemies) {
        if (!active) return;
        life += dt;

        if (type == Type.HOMING_VOID && owner == Owner.PLAYER && enemies != null && !enemies.isEmpty()) {
            Enemy nearest = null;
            double bestDist = 420.0;
            for (Enemy e : enemies) {
                if (e.isDead()) continue;
                double d = Math.hypot(e.getCenterX() - x, e.getCenterY() - y);
                if (d < bestDist) {
                    bestDist = d;
                    nearest = e;
                }
            }
            if (nearest != null) {
                double speed = Math.hypot(vx, vy);
                double desired = Math.atan2(nearest.getCenterY() - y, nearest.getCenterX() - x);
                double current = Math.atan2(vy, vx);
                double diff = Math.atan2(Math.sin(desired - current), Math.cos(desired - current));
                double maxTurn = 7.2 * dt;
                double clamped = Math.max(-maxTurn, Math.min(maxTurn, diff));
                double nextAngle = current + clamped;
                vx = Math.cos(nextAngle) * speed;
                vy = Math.sin(nextAngle) * speed;
            }
        }

        x += vx * dt;
        y += vy * dt;
        if (type == Type.ARROW) {
            vy += 160 * gravityScale * dt; // arrow drop (flatter when fully charged)
        }
        if (life >= maxLife) {
            active = false;
        }
    }

    public void render(Graphics2D g, int camX, int camY) {
        if (!active) return;
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);

        if (type == Type.HOMING_VOID) {
            g.setColor(COL_VOID_OUTER);
            g.fillOval(rx - 9, ry - 9, 18, 18);
            g.setColor(COL_VOID_INNER);
            g.fillOval(rx - 4, ry - 4, 8, 8);
            g.setColor(Color.WHITE);
            g.fillOval(rx - 2, ry - 2, 4, 4);
            return;
        }

        double angle = Math.atan2(vy, vx);
        BufferedImage[] projs = sprites.sprite("projectiles");
        int idx = 0;
        switch (type) {
            case ARROW: idx = 0; break;
            case BULLET: idx = 1; break;
            case FIREBALL: idx = 2; break;
            case DARK_ORB:
            case HOMING_VOID: idx = 3; break;
        }

        if (idx < projs.length) {
            AffineTransform old = g.getTransform();
            g.translate(rx, ry);
            g.rotate(angle);
            g.drawImage(projs[idx], -16, -16, null);
            g.setTransform(old);
        }
    }

    public Rectangle getBounds() {
        int r = (type == Type.DARK_ORB || type == Type.FIREBALL) ? 10 : 7;
        boundsCache.setBounds((int) (x - r), (int) (y - r), r * 2, r * 2);
        return boundsCache;
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getVx() { return vx; }
    public double getVy() { return vy; }
    public Type getType() { return type; }
    public Owner getOwner() { return owner; }
    public int getDamage() { return damage; }
    public boolean isCrit() { return crit; }
    public boolean isActive() { return active; }
    public void deactivate() { this.active = false; }

    /** Reverses an enemy projectile upon kinetic parry into a hyper-velocity player crit bolt. */
    public void reflect(double angle, double newSpeed, int newDamage) {
        this.owner = Owner.PLAYER;
        this.damage = newDamage;
        this.crit = true;
        this.vx = Math.cos(angle) * newSpeed;
        this.vy = Math.sin(angle) * newSpeed;
        this.life = 0;
    }
}
