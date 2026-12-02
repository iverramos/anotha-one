package entities;

import audio.SoundManager;
import combat.DamageNumber;
import combat.SkillBalance;
import rendering.SpriteManager;
import utilities.Constants;
import world.TileMap;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

/**
 * Gold coin tossed into the air by the Mercenary's Coin Toss active skill.
 * - Direct tosses ricochet between nearby enemies & bosses with spinning animation,
 *   golden tracer paths, and spark impacts.
 * - Mid-air coins can also be shot by hitscan weapons or charged arrows to snap
 *   multi-coin crit ricochets onto enemies.
 */
public final class TossedCoin {
    private double x, y;
    private double vx, vy;
    private double spinTimer;
    private double life;
    private final double maxLife = 2.1;
    private boolean active = true;

    private int bounceCount = 0;
    private Enemy homingTarget = null;
    private double ricochetPause = 0.0;
    private final List<Enemy> hitEnemies = new ArrayList<>();
    private final double[] trailX = new double[6];
    private final double[] trailY = new double[6];
    private int trailCount = 0;

    public TossedCoin(double x, double y, double vx, double vy) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
    }

    public void update(double dt, TileMap map) {
        update(dt, map, null, null, null, null, null, 0);
    }

    public void update(double dt, TileMap map, List<Enemy> enemies, List<BeamEffect> beams,
                       List<Particle> particles, List<DamageNumber> damageNumbers,
                       SpriteManager sprites, int bonusAttack) {
        if (!active) return;
        life += dt;
        spinTimer += dt * (homingTarget != null ? 28.0 : 18.0);

        // Shift trail history
        for (int i = Math.min(trailX.length - 1, trailCount); i > 0; i--) {
            trailX[i] = trailX[i - 1];
            trailY[i] = trailY[i - 1];
        }
        trailX[0] = x;
        trailY[0] = y;
        if (trailCount < trailX.length) trailCount++;

        if (ricochetPause > 0) {
            ricochetPause -= dt;
        }

        if (homingTarget != null) {
            if (homingTarget.isDead()) {
                homingTarget = null;
            } else {
                double dx = homingTarget.getCenterX() - x;
                double dy = homingTarget.getCenterY() - y;
                double d = Math.hypot(dx, dy);
                double zipSpeed = 920.0;
                if (d <= zipSpeed * dt + 14.0) {
                    x = homingTarget.getCenterX();
                    y = homingTarget.getCenterY();
                    strikeAndRicochet(homingTarget, enemies, beams, particles, damageNumbers, sprites, bonusAttack);
                    return;
                }
                vx = (dx / d) * zipSpeed;
                vy = (dy / d) * zipSpeed;
                x += vx * dt;
                y += vy * dt;
                return;
            }
        }

        vy += 700.0 * dt;
        x += vx * dt;
        y += vy * dt;

        // Direct contact ricochet with enemy & boss hitboxes once tossed clear of player hand
        if (enemies != null && life >= 0.06 && ricochetPause <= 0) {
            Rectangle box = getBounds();
            for (int i = 0; i < enemies.size(); i++) {
                Enemy e = enemies.get(i);
                if (e == null || e.isDead()) continue;
                if (hitEnemies.contains(e)) continue;
                if (box.intersects(e.getBounds())) {
                    strikeAndRicochet(e, enemies, beams, particles, damageNumbers, sprites, bonusAttack);
                    return;
                }
            }
        }

        int col = (int) (x / Constants.TILE);
        int row = (int) (y / Constants.TILE);
        if (x < 4 || x > map.getPixelWidth() - 4 || y < 4 || TileMap.isSolid(map.getForeground(col, row))) {
            active = false;
        }
        if (life >= maxLife) {
            active = false;
        }
    }

    private void strikeAndRicochet(Enemy hit, List<Enemy> enemies, List<BeamEffect> beams,
                                   List<Particle> particles, List<DamageNumber> damageNumbers,
                                   SpriteManager sprites, int bonusAttack) {
        if (hit == null || hit.isDead()) {
            active = false;
            return;
        }
        hitEnemies.add(hit);
        int dmg = SkillBalance.MERC_DIRECT_BASE_DMG + bounceCount * SkillBalance.MERC_DIRECT_BOUNCE_STEP_DMG + bonusAttack;
        hit.takeDamage(dmg);
        hit.applyKnockback((hit.getCenterX() >= x ? 1 : -1) * 145.0, -70.0);
        SoundManager.play(SoundManager.Sound.COIN);
        SoundManager.play(SoundManager.Sound.HIT);

        if (particles != null && sprites != null) {
            for (int k = 0; k < 4; k++) {
                particles.add(Particle.createImpact(sprites, hit.getCenterX(), hit.getCenterY(), Particle.Type.SPARK));
            }
        }
        if (damageNumbers != null) {
            int shown = utilities.PlaytestCheats.previewScaledDamage(dmg);
            String tag = (bounceCount > 0 ? (bounceCount + 1) + "x COIN " : "COIN ") + shown + "!";
            damageNumbers.add(new DamageNumber(hit.getCenterX(), hit.getY() - 8, tag, new Color(0xffea78), bounceCount > 0));
        }

        bounceCount++;
        if (bounceCount >= SkillBalance.MERC_DIRECT_BOUNCES_MAX || enemies == null) {
            active = false;
            return;
        }

        // Pick next nearest unhit enemy within ricochet range
        Enemy next = null;
        double bestDist = SkillBalance.MERC_RICOCHET_RANGE;
        for (int i = 0; i < enemies.size(); i++) {
            Enemy cand = enemies.get(i);
            if (cand == null || cand.isDead() || hitEnemies.contains(cand)) continue;
            double cd = Math.hypot(cand.getCenterX() - x, cand.getCenterY() - y);
            if (cd < bestDist) {
                bestDist = cd;
                next = cand;
            }
        }

        if (next != null) {
            if (beams != null) {
                beams.add(new BeamEffect(x, y, next.getCenterX(), next.getCenterY(),
                        new Color(0xfabc2a), new Color(0xfff6b8), 3.6f, 0.24));
            }
            homingTarget = next;
            ricochetPause = 0.04;
            life = 0.0;
        } else {
            active = false;
        }
    }

    public void render(Graphics2D g, int camX, int camY) {
        if (!active) return;

        // Visible golden ricochet trail
        for (int i = trailCount - 1; i >= 1; i--) {
            int tx = (int) Math.round(trailX[i] - camX);
            int ty = (int) Math.round(trailY[i] - camY);
            int alpha = Math.max(25, 150 - i * 24);
            int sz = Math.max(2, 6 - i);
            g.setColor(new Color(250, 188, 42, alpha));
            g.fillOval(tx - sz / 2, ty - sz / 2, sz, sz);
        }

        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);

        // Luminous target glint ring
        double pulse = 0.65 + 0.35 * Math.sin(spinTimer * 1.4);
        g.setColor(new Color(255, 234, 120, (int) (105 * pulse)));
        g.fillOval(rx - 10, ry - 10, 20, 20);

        // 8-step foreshortened spinning gold coin with star glint
        int halfW = Math.max(2, (int) Math.round(Math.abs(Math.cos(spinTimer)) * 6.0));
        g.setColor(new Color(0x14121a));
        g.fillOval(rx - halfW - 1, ry - 7, halfW * 2 + 2, 14);
        g.setColor(new Color(0xd48d12));
        g.fillOval(rx - halfW, ry - 6, halfW * 2, 12);
        g.setColor(new Color(0xfabc2a));
        g.fillOval(rx - halfW + (halfW > 2 ? 1 : 0), ry - 5, Math.max(2, halfW * 2 - 1), 10);
        g.setColor(new Color(0xffffc4));
        g.fillRect(rx - Math.max(1, halfW / 2), ry - 4, Math.max(1, halfW), 5);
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
    public Rectangle getBounds() { return new Rectangle((int) (x - 13), (int) (y - 13), 26, 26); }
    public double getX() { return x; }
    public double getY() { return y; }
    public int getBounceCount() { return bounceCount; }
    public boolean isActive() { return active; }
    public void deactivate() { this.active = false; }
}
