package entities;

import audio.SoundManager;
import rendering.SpriteManager;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Abyssal Alchemist: Hooded plague-mask caster that keeps mid-range spacing and hurls
 * arcing Blight Flasks that shatter on ground/platform impact into temporary damaging Acid Pools.
 */
public final class AbyssalAlchemistEnemy extends Enemy {
    private double throwCooldown = 1.35;
    private double throwWindup = 0.0;

    public AbyssalAlchemistEnemy(SpriteManager sprites, double x, double y) {
        super(sprites, x, y, 22, 28, 130, 14, 34);
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        animTimer += dt * 7.0;
        if (!onGround) {
            vy = Math.min(540.0, vy + 1200.0 * dt);
        }

        double dx = player.getCenterX() - getCenterX();
        double dy = player.getCenterY() - getCenterY();
        double dist = Math.hypot(dx, dy);
        facingRight = dx >= 0;

        if (throwWindup > 0) {
            throwWindup -= dt;
            vx *= 0.65;
            if (throwWindup <= 0) {
                // Arcing blight flask aimed toward player's platform position
                double flightT = Math.max(0.45, Math.min(1.05, Math.abs(dx) / 260.0));
                double reqVx = Math.max(-320.0, Math.min(320.0, dx / flightT));
                double reqVy = Math.max(-390.0, Math.min(-140.0, (dy - 0.5 * 540.0 * flightT * flightT) / flightT));
                double speed = Math.hypot(reqVx, reqVy);
                double ang = Math.atan2(reqVy, reqVx);
                projectiles.add(new Projectile(sprites, getCenterX(), getCenterY() - 6, ang, speed,
                        Projectile.Type.BLIGHT_FLASK, Projectile.Owner.ENEMY, 14, false, 1.0));
                SoundManager.play(SoundManager.Sound.MAGIC_CAST);
                throwCooldown = 1.95 + Math.random() * 0.45;
            }
            return;
        }

        // Agile skirmisher spacing: kite swiftly away when approached in close quarters
        if (dist < 145) {
            vx = (facingRight ? -1 : 1) * 145.0;
        } else if (dist > 310 && dist < 520) {
            vx = (facingRight ? 1 : -1) * 95.0;
        } else {
            vx *= 0.78;
        }

        throwCooldown -= dt;
        if (throwCooldown <= 0 && dist < 460) {
            throwWindup = 0.36;
            particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY() - 8, Particle.Type.SLIME));
        }
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);
        BufferedImage[] frames = sprites.sprite("abyssal_alchemist");
        int f = (throwWindup > 0) ? 2 : (((int) animTimer) % Math.max(1, frames.length));
        if (throwWindup > 0) {
            g.setColor(new Color(98, 219, 88, 170));
            g.fillOval(rx + width / 2 - 6, ry - 10, 12, 12);
        }
        drawSpriteWithFlash(g, frames[f], rx - 5, ry - 4, 32, 32, !facingRight);
    }
}
