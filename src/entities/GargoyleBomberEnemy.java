package entities;

import audio.SoundManager;
import rendering.SpriteManager;
import utilities.Constants;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Gargoyle Dive-Bomber: Stone predator that perches on elevated ledges/rafters before
 * flaring its wings and swooping diagonally at high speed (parriable during dive).
 */
public final class GargoyleBomberEnemy extends Enemy {
    private final double homePerchX;
    private final double homePerchY;
    private double perchCooldown = 1.1;
    private double diveWindup = 0.0;
    private boolean diving = false;
    private boolean returning = false;
    private double diveTimer = 0.0;
    private double diveTargetX, diveTargetY;
    private double parryStunTimer = 0.0;

    public GargoyleBomberEnemy(SpriteManager sprites, double x, double y) {
        super(sprites, x, y, 28, 26, 150, 22, 40);
        this.homePerchX = x;
        this.homePerchY = y;
    }

    @Override
    public boolean isParryableAttack() {
        return diveWindup > 0 || diving;
    }

    @Override
    public void stunFromParry() {
        diveWindup = 0;
        diving = false;
        returning = true;
        parryStunTimer = 1.5;
        perchCooldown = 1.7;
        vx = (facingRight ? -1 : 1) * 190.0;
        vy = -170.0;
        hitFlashTimer = 0.25;
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        animTimer += dt * (diving ? 14.0 : (returning ? 10.0 : 4.0));

        if (parryStunTimer > 0) {
            parryStunTimer -= dt;
            vx *= 0.88;
            vy *= 0.88;
            return;
        }

        double dx = player.getCenterX() - getCenterX();
        double dy = player.getCenterY() - getCenterY();
        double dist = Math.hypot(dx, dy);

        if (diving) {
            diveTimer -= dt;
            if (diveTimer <= 0 || onGround) {
                diving = false;
                returning = true;
                vy = -210.0;
                SoundManager.play(SoundManager.Sound.EXPLOSION);
                particles.add(Particle.createImpact(sprites, getCenterX(), y + height, Particle.Type.SPARK));
            }
            return;
        }

        if (returning) {
            double rx = homePerchX - x;
            double ry = Math.max(roomOutdoor ? 42.0 : 3.0 * Constants.TILE, homePerchY) - y;
            double rdist = Math.hypot(rx, ry);
            facingRight = rx >= 0;
            if (rdist < 22.0) {
                returning = false;
                vx = 0;
                vy = 0;
                perchCooldown = 1.25 + Math.random() * 0.45;
            } else {
                vx = (rx / rdist) * 215.0;
                vy = (ry / rdist) * 215.0;
            }
            return;
        }

        facingRight = dx >= 0;
        if (diveWindup > 0) {
            diveWindup -= dt;
            vx = 0;
            vy = 0;
            if (diveWindup <= 0) {
                diving = true;
                diveTimer = 0.62;
                double ang = Math.atan2(diveTargetY - getCenterY(), diveTargetX - getCenterX());
                vx = Math.cos(ang) * 440.0;
                vy = Math.sin(ang) * 440.0;
                SoundManager.play(SoundManager.Sound.DASH);
            }
            return;
        }

        // Perching vigilantly on elevated stone vantage
        vx = 0;
        vy = Math.sin(animTimer) * 6.0;
        perchCooldown -= dt;
        if (perchCooldown <= 0 && dist < 480) {
            diveTargetX = player.getCenterX();
            diveTargetY = player.getCenterY();
            diveWindup = 0.46;
            particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
        }
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);
        if (diveWindup > 0) {
            g.setColor(new Color(255, 92, 72, 160));
            g.drawLine(rx + width / 2, ry + height / 2,
                    (int) Math.round(diveTargetX - camX), (int) Math.round(diveTargetY - camY));
            g.setColor(new Color(255, 224, 100, 220));
            g.fillOval(rx + width / 2 - 4, ry - 10, 8, 8);
        }
        BufferedImage[] frames = sprites.sprite("gargoyle_bomber");
        int f = (diving || diveWindup > 0) ? 2 : (returning ? (((int) animTimer) % frames.length) : 0);
        drawSpriteWithFlash(g, frames[f], rx - 4, ry - 4, 36, 32, !facingRight);
    }
}
