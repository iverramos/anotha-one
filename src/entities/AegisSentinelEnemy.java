package entities;

import audio.SoundManager;
import rendering.SpriteManager;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Aegis Sentinel: Heavy armored front-shielded knight that blocks frontal ground hits
 * unless flanked, struck from above, hit with explosive/coin ricochets, or guard-broken via Parry.
 */
public final class AegisSentinelEnemy extends Enemy {
    private double attackTimer = 2.0;
    private double bashWindup = 0;
    private double shieldBrokenTimer = 0;
    private double parryStunTimer = 0;

    public AegisSentinelEnemy(SpriteManager sprites, double x, double y) {
        super(sprites, x, y, 26, 30, 195, 22, 42);
    }

    @Override
    public boolean blocksFrontalHit(double attackerX, double attackerY) {
        if (shieldBrokenTimer > 0 || parryStunTimer > 0 || bashWindup > 0) return false;
        // Aerial / downward attacks bypass shield height
        if (attackerY < y - 14) return false;
        return facingRight ? (attackerX > getCenterX()) : (attackerX < getCenterX());
    }

    @Override
    public boolean isParryableAttack() {
        return bashWindup > 0;
    }

    @Override
    public void stunFromParry() {
        bashWindup = 0;
        parryStunTimer = 1.35;
        shieldBrokenTimer = 2.8;
        vx = (facingRight ? -1 : 1) * 195.0;
        vy = -120.0;
        hitFlashTimer = 0.25;
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        animTimer += dt * 6.0;
        if (!onGround) {
            vy += 1180 * dt;
        }
        if (shieldBrokenTimer > 0) {
            shieldBrokenTimer = Math.max(0, shieldBrokenTimer - dt);
        }
        if (parryStunTimer > 0) {
            parryStunTimer -= dt;
            vx *= 0.86;
            return;
        }

        double dx = player.getCenterX() - getCenterX();
        double dy = player.getCenterY() - getCenterY();
        double dist = Math.hypot(dx, dy);

        if (bashWindup > 0) {
            bashWindup -= dt;
            vx *= 0.65;
            if (bashWindup <= 0) {
                SoundManager.play(SoundManager.Sound.SLASH);
                vx = (facingRight ? 1 : -1) * 310.0;
                particles.add(Particle.createSlash(sprites, getCenterX() + (facingRight ? 28 : -28),
                        getCenterY(), facingRight ? 0 : Math.PI, 1.3));
                projectiles.add(new Projectile(sprites, getCenterX() + (facingRight ? 18 : -18),
                        getCenterY() + 2, facingRight ? 0.0 : Math.PI, 280.0,
                        Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 14));
                attackTimer = 1.65;
            }
            return;
        }

        facingRight = dx > 0;
        attackTimer -= dt;
        if (dist < 85 && Math.abs(dy) < 60 && attackTimer <= 0) {
            bashWindup = 0.38;
        } else if (dist < 380) {
            vx = (facingRight ? 1 : -1) * 98.0;
        } else {
            vx *= 0.85;
        }
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);
        BufferedImage[] frames = sprites.sprite("aegis_sentinel");
        int f = ((int) animTimer) % Math.max(1, frames.length);
        drawSpriteWithFlash(g, frames[f], rx - 3, ry - 2, 32, 32, !facingRight);

        // Front-facing translucent Aegis Guard barrier when intact
        if (shieldBrokenTimer <= 0 && parryStunTimer <= 0 && bashWindup <= 0) {
            Stroke oldS = g.getStroke();
            int sx = facingRight ? (rx + width + 2) : (rx - 2);
            g.setColor(new Color(58, 214, 242, 180));
            g.setStroke(new BasicStroke(3f));
            g.drawLine(sx, ry + 2, sx, ry + height - 2);
            g.setStroke(oldS);
        }

        if (bashWindup > 0) {
            g.setColor(new Color(255, 224, 68, 230));
            int cx = rx + width / 2;
            int cy = ry - 8;
            g.drawLine(cx - 7, cy, cx + 7, cy);
            g.drawLine(cx, cy - 7, cx, cy + 7);
            g.fillOval(cx - 3, cy - 3, 6, 6);
        }
    }
}
