package entities;

import audio.SoundManager;
import combat.DamageNumber;
import rendering.SpriteManager;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Stationary Royal Arcane Training Turret placed in Stage 0 Zone 3.
 * Fires slow, well-telegraphed orbs for melee parry & reflection practice.
 */
public final class TrainingTurret {
    private final SpriteManager sprites;
    private final double x;
    private final double y;
    private final int width = 28;
    private final int height = 28;

    private double fireCooldown = 1.4;
    private double telegraphTimer = 0;
    private double hitFlashTimer = 0;
    private boolean parryMastered = false;
    private double animTimer = 0;

    public TrainingTurret(SpriteManager sprites, double x, double y) {
        this.sprites = sprites;
        this.x = x;
        this.y = y;
    }

    public void update(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        animTimer += dt * 4.0;
        if (hitFlashTimer > 0) hitFlashTimer = Math.max(0, hitFlashTimer - dt);

        if (player == null || player.isDead()) return;
        double dx = player.getCenterX() - getCenterX();
        double dy = player.getCenterY() - getCenterY();
        double dist = Math.hypot(dx, dy);

        if (dist > 440) {
            telegraphTimer = 0;
            return;
        }

        if (telegraphTimer > 0) {
            telegraphTimer -= dt;
            if (telegraphTimer <= 0) {
                SoundManager.play(SoundManager.Sound.MAGIC_CAST);
                double ang = Math.atan2(dy, dx);
                projectiles.add(new Projectile(sprites, getCenterX() - 10, getCenterY() - 2, ang, 185.0,
                        Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 8));
                particles.add(Particle.createImpact(sprites, getCenterX() - 10, getCenterY(), Particle.Type.SPARK));
                fireCooldown = parryMastered ? 2.4 : 1.75;
            }
            return;
        }

        fireCooldown -= dt;
        if (fireCooldown <= 0) {
            telegraphTimer = 0.45;
        }
    }

    public boolean onReflectedHit(List<Particle> particles, List<DamageNumber> damageNumbers) {
        hitFlashTimer = 0.25;
        for (int i = 0; i < 6; i++) {
            particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
        }
        if (!parryMastered) {
            parryMastered = true;
            SoundManager.play(SoundManager.Sound.ROOM_CLEAR);
            damageNumbers.add(new DamageNumber(getCenterX(), y - 14, "PARRY MASTERED!", new Color(0x62db58), true));
            return true;
        }
        SoundManager.play(SoundManager.Sound.HIT);
        damageNumbers.add(new DamageNumber(getCenterX(), y - 10, "DEFLECTED!", new Color(0xffea78), true));
        return false;
    }

    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);
        BufferedImage[] frames = sprites.sprite("training_turret");
        int idx = ((int) animTimer) % Math.max(1, frames.length);
        g.drawImage(frames[idx], rx - 2, ry - 4, 32, 32, null);

        if (telegraphTimer > 0) {
            int rad = 5 + (int) Math.round((0.45 - telegraphTimer) * 14);
            g.setColor(new Color(255, 224, 68, 190));
            g.fillOval(rx + 2 - rad, ry + 11 - rad, rad * 2, rad * 2);
        }
        if (hitFlashTimer > 0) {
            g.setColor(new Color(255, 255, 255, 160));
            g.fillOval(rx - 2, ry - 4, 32, 32);
        }
    }

    public Rectangle getBounds() {
        return new Rectangle((int) Math.round(x), (int) Math.round(y), width, height);
    }

    public double getCenterX() { return x + width / 2.0; }
    public double getCenterY() { return y + height / 2.0; }
    public boolean isParryMastered() { return parryMastered; }
}
