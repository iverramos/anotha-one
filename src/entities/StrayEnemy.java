package entities;

import audio.SoundManager;
import rendering.SpriteManager;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Abyssal Stray: Floating biomechanical construct that telegraphs & fires parryable
 * plasma orbs across chasms and rooftops.
 */
public final class StrayEnemy extends Enemy {
    private double castCooldown;
    private double hoverTimer;
    private double telegraphTimer;

    public StrayEnemy(SpriteManager sprites, double x, double y) {
        super(sprites, x, y, 22, 28, 120, 16, 28);
        this.castCooldown = 0.9 + Math.random() * 0.7;
        this.hoverTimer = Math.random() * Math.PI * 2;
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        hoverTimer += dt * 4.5;
        animTimer += dt * 7.5;
        castCooldown -= dt;

        double dx = player.getCenterX() - getCenterX();
        double dy = player.getCenterY() - getCenterY();
        double dist = Math.hypot(dx, dy);
        facingRight = dx > 0;

        if (telegraphTimer > 0) {
            telegraphTimer -= dt;
            if (telegraphTimer <= 0) {
                SoundManager.play(SoundManager.Sound.MAGIC_CAST);
                double leadX = player.getCenterX() + player.getVx() * 0.16;
                double leadY = player.getCenterY() + player.getVy() * 0.08;
                double angle = Math.atan2(leadY - getCenterY(), leadX - getCenterX());
                projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), angle - 0.11, 285.0,
                        Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 15));
                projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), angle + 0.11, 285.0,
                        Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 15));
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.FIRE));
                castCooldown = 1.50 + Math.random() * 0.45;
            }
        } else if (castCooldown <= 0 && dist < 480) {
            telegraphTimer = 0.30; // clear visual parry telegraph before firing
        }

        // Active skirmisher spacing: briskly backstep when hero closes inside 115px
        if (dist < 115) {
            vx = (facingRight ? -1 : 1) * 142.0;
        } else if (dist > 340) {
            vx = (facingRight ? 1 : -1) * 70.0;
        } else {
            vx *= 0.8;
        }
        vy = Math.sin(hoverTimer) * 28.0;
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);
        BufferedImage[] frames = sprites.sprite("stray");
        int f = ((int) animTimer) % Math.max(1, frames.length);
        drawSpriteWithFlash(g, frames[f], rx - 5, ry - 4, 32, 32, !facingRight);

        if (telegraphTimer > 0) {
            int pulseR = 5 + (int) Math.round((0.34 - telegraphTimer) * 14);
            g.setColor(new Color(255, 220, 80, 170));
            g.fillOval(rx + width / 2 - pulseR, ry + 8 - pulseR, pulseR * 2, pulseR * 2);
        }
    }
}
