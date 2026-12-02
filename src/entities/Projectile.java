package entities;

import rendering.SpriteManager;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Ranged combat projectiles: Arrows, Bullets, Fireballs, Void Homing Bolts,
 * Boss Dark Orbs, Parriable Crow Feathers, Moonlight Crescents, Piercing Crossbow Bolts,
 * Alchemist Blight Flasks, and Cursed Weaver Arcane Sigil Bolts.
 */
public final class Projectile {
    public enum Type {
        ARROW, BULLET, FIREBALL, DARK_ORB, HOMING_VOID, FEATHER,
        MOON_CRESCENT, PIERCING_BOLT, BLIGHT_FLASK, ARCANE_SIGIL_BOLT
    }
    public enum Owner { PLAYER, ENEMY }

    private static final Color COL_VOID_OUTER = new Color(173, 71, 240, 110);
    private static final Color COL_VOID_INNER = new Color(130, 240, 255, 220);
    private static final Color COL_FEATHER_INK   = new Color(0x0c0a12);
    private static final Color COL_FEATHER_DARK  = new Color(0x281e38);
    private static final Color COL_FEATHER_MID   = new Color(0x4c3b69);
    private static final Color COL_FEATHER_QUILL = new Color(0xdcd3e8);
    private static final Color COL_FEATHER_TIP   = new Color(0xe83b5c);
    private static final Color COL_FEATHER_PARRY = new Color(0xffea78);
    private static final Color COL_FEATHER_TRAIL = new Color(190, 60, 110, 110);
    private static final Color COL_FEATHER_PTRAIL = new Color(255, 234, 120, 135);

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
    private Set<Enemy> hitEnemies;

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
        this.maxLife = (type == Type.BULLET) ? 0.65
                : (type == Type.MOON_CRESCENT ? 0.52
                : (type == Type.PIERCING_BOLT ? 1.15 : 2.6));
    }

    public void update(double dt) {
        update(dt, null, null);
    }

    public void update(double dt, List<Enemy> enemies) {
        update(dt, enemies, null);
    }

    public void update(double dt, List<Enemy> enemies, Player playerTarget) {
        if (!active) return;
        life += dt;

        if (type == Type.HOMING_VOID && owner == Owner.PLAYER && enemies != null && !enemies.isEmpty()) {
            Enemy nearest = null;
            double bestDist = 420.0;
            java.util.List<Enemy> __el86 = enemies; for (int __ei86 = 0; __ei86 < __el86.size(); __ei86++) { Enemy e = __el86.get(__ei86); if (e == null) continue;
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
        } else if (type == Type.ARCANE_SIGIL_BOLT && owner == Owner.ENEMY && playerTarget != null && !playerTarget.isDead() && life < 1.35) {
            double speed = Math.hypot(vx, vy);
            double desired = Math.atan2(playerTarget.getCenterY() - y, playerTarget.getCenterX() - x);
            double current = Math.atan2(vy, vx);
            double diff = Math.atan2(Math.sin(desired - current), Math.cos(desired - current));
            double maxTurn = 2.6 * dt;
            double nextAngle = current + Math.max(-maxTurn, Math.min(maxTurn, diff));
            vx = Math.cos(nextAngle) * speed;
            vy = Math.sin(nextAngle) * speed;
        }

        x += vx * dt;
        y += vy * dt;
        if (type == Type.ARROW) {
            vy += 160 * gravityScale * dt;
        } else if (type == Type.BLIGHT_FLASK) {
            vy += 540 * gravityScale * dt;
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

        if (type == Type.FEATHER) {
            double angle = Math.atan2(vy, vx);
            boolean reflected = (owner == Owner.PLAYER);
            AffineTransform old = g.getTransform();
            g.translate(rx, ry);
            g.rotate(angle);

            // Subtle trailing motion streak
            g.setColor(reflected ? COL_FEATHER_PTRAIL : COL_FEATHER_TRAIL);
            g.fillRect(-16, -1, 8, 2);

            // Crisp dark-outline pixel-art razor feather oriented along velocity (+X tip)
            g.setColor(COL_FEATHER_INK);
            g.fillPolygon(new int[]{-9, -2, 10, -2}, new int[]{0, -5, 0, 5}, 4);

            // Dark raven plumage vane + mid highlight barb
            g.setColor(reflected ? new Color(0xc78918) : COL_FEATHER_DARK);
            g.fillPolygon(new int[]{-7, -2, 8, -2}, new int[]{0, -3, 0, 3}, 4);
            g.setColor(reflected ? COL_FEATHER_PARRY : COL_FEATHER_MID);
            g.fillPolygon(new int[]{-6, -1, 5, -2}, new int[]{-1, -3, -1, 0}, 4);

            // Razor glowing tip & crisp bone quill shaft
            g.setColor(reflected ? Color.WHITE : COL_FEATHER_TIP);
            g.fillRect(5, -1, 4, 2);
            g.setColor(reflected ? COL_FEATHER_PARRY : COL_FEATHER_QUILL);
            g.fillRect(-10, 0, 14, 1);

            g.setTransform(old);
            return;
        }

        if (type == Type.MOON_CRESCENT) {
            double angle = Math.atan2(vy, vx);
            AffineTransform old = g.getTransform();
            g.translate(rx, ry);
            g.rotate(angle);
            g.setColor(new Color(58, 214, 242, 130));
            g.fillArc(-14, -18, 28, 36, -68, 136);
            g.setColor(new Color(163, 244, 255, 220));
            g.fillArc(-10, -14, 22, 28, -62, 124);
            g.setColor(Color.WHITE);
            g.fillArc(-6, -10, 14, 20, -52, 104);
            g.setTransform(old);
            return;
        }
        if (type == Type.PIERCING_BOLT) {
            double angle = Math.atan2(vy, vx);
            AffineTransform old = g.getTransform();
            g.translate(rx, ry);
            g.rotate(angle);
            g.setColor(new Color(150, 242, 255, 130));
            g.fillRect(-16, -2, 12, 4);
            g.setColor(COL_FEATHER_INK);
            g.fillRect(-10, -2, 21, 5);
            g.setColor(new Color(0xdde6f2));
            g.fillRect(-9, -1, 18, 3);
            g.setColor(new Color(0xfabc2a));
            g.fillRect(-10, -2, 4, 5);
            g.setColor(Color.WHITE);
            g.fillRect(6, -1, 4, 2);
            g.setTransform(old);
            return;
        }
        if (type == Type.BLIGHT_FLASK) {
            AffineTransform old = g.getTransform();
            g.translate(rx, ry);
            g.rotate(life * 9.0);
            g.setColor(COL_FEATHER_INK);
            g.fillOval(-6, -6, 12, 12);
            g.setColor(new Color(0x318c3f));
            g.fillOval(-5, -5, 10, 10);
            g.setColor(new Color(0xa6f582));
            g.fillOval(-3, -4, 6, 5);
            g.setColor(new Color(0xd9d0be));
            g.fillRect(-2, -8, 4, 3);
            g.setTransform(old);
            return;
        }
        if (type == Type.ARCANE_SIGIL_BOLT) {
            boolean reflected = (owner == Owner.PLAYER);
            g.setColor(reflected ? new Color(255, 234, 120, 120) : new Color(173, 71, 240, 125));
            g.fillOval(rx - 9, ry - 9, 18, 18);
            g.setColor(reflected ? Color.WHITE : new Color(0x3ad6f2));
            g.drawRect(rx - 5, ry - 5, 10, 10);
            g.setColor(Color.WHITE);
            g.fillOval(rx - 3, ry - 3, 6, 6);
            return;
        }

        double angle = Math.atan2(vy, vx);
        BufferedImage[] projs = sprites.sprite("projectiles");
        int idx = 0;
        switch (type) {
            case ARROW: idx = 0; break;
            case BULLET: idx = 1; break;
            case FIREBALL: idx = 2; break;
            default: idx = 3; break;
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
        int r = (type == Type.MOON_CRESCENT) ? 16 : ((type == Type.DARK_ORB || type == Type.FIREBALL) ? 10 : 7);
        boundsCache.setBounds((int) (x - r), (int) (y - r), r * 2, r * 2);
        return boundsCache;
    }

    public boolean isPiercingProjectile() {
        return type == Type.PIERCING_BOLT || type == Type.MOON_CRESCENT;
    }

    public boolean hasHitEnemy(Enemy e) {
        return hitEnemies != null && hitEnemies.contains(e);
    }

    public void markEnemyHit(Enemy e) {
        if (hitEnemies == null) hitEnemies = new HashSet<>();
        hitEnemies.add(e);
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
