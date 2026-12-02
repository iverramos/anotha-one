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
 * Clockwork Chain-Hound: Armored brass hound that fires a telegraphed iron chain tether
 * across mid-range and lunges rapidly along the chain toward the player (parriable during lunge).
 */
public final class ClockworkHoundEnemy extends Enemy {
    private static final BasicStroke CHAIN_STROKE = new BasicStroke(2.2f);
    private double tetherCooldown = 1.45;
    private double tetherWindup = 0.0;
    private boolean lunging = false;
    private double lungeTimer = 0.0;
    private double anchorX, anchorY;
    private double parryStunTimer = 0.0;
    private double gearVentRecovery = 0.0;

    public ClockworkHoundEnemy(SpriteManager sprites, double x, double y) {
        super(sprites, x, y, 28, 24, 145, 20, 38);
    }

    @Override
    public boolean isParryableAttack() {
        return tetherWindup > 0 || lunging;
    }

    @Override
    public void stunFromParry() {
        tetherWindup = 0;
        lunging = false;
        parryStunTimer = 1.45;
        tetherCooldown = 2.0;
        vx = (facingRight ? -1 : 1) * 210.0;
        vy = -120.0;
        hitFlashTimer = 0.25;
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        animTimer += dt * (lunging ? 16.0 : 9.5);
        if (!onGround) {
            vy = Math.min(560.0, vy + 1250.0 * dt);
        }

        if (parryStunTimer > 0) {
            parryStunTimer -= dt;
            vx *= 0.86;
            return;
        }
        if (gearVentRecovery > 0) {
            gearVentRecovery -= dt;
            vx *= 0.80;
            return;
        }

        double dx = player.getCenterX() - getCenterX();
        double dy = player.getCenterY() - getCenterY();
        double dist = Math.hypot(dx, dy);

        if (lunging) {
            lungeTimer -= dt;
            double ldx = anchorX - getCenterX();
            double ldy = anchorY - getCenterY();
            double ldist = Math.hypot(ldx, ldy);
            if (lungeTimer <= 0 || ldist < 22) {
                lunging = false;
                vx *= 0.35;
                gearVentRecovery = 0.50; // brief steam-vent punish window after pounce
                tetherCooldown = 1.85 + Math.random() * 0.45;
            } else {
                vx = (ldx / ldist) * 440.0;
                if (ldy < -28 && onGround) {
                    vy = -340.0;
                    onGround = false;
                }
            }
            return;
        }

        facingRight = dx >= 0;

        if (tetherWindup > 0) {
            tetherWindup -= dt;
            vx *= 0.60;
            if (tetherWindup <= 0) {
                lunging = true;
                lungeTimer = 0.52;
                SoundManager.play(SoundManager.Sound.DASH);
                particles.add(Particle.createImpact(sprites, anchorX, anchorY, Particle.Type.SPARK));
            }
            return;
        }

        if (dist < 480) {
            vx = (facingRight ? 1 : -1) * 128.0;
        }
        tetherCooldown -= dt;
        if (tetherCooldown <= 0 && dist > 85 && dist < 340) {
            // Fire telegraphed chain tether toward player's current position
            anchorX = player.getCenterX();
            anchorY = player.getCenterY();
            tetherWindup = 0.44;
            SoundManager.play(SoundManager.Sound.PARRY_CLANG);
            particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
        }
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);

        if (tetherWindup > 0 || lunging) {
            Stroke oldS = g.getStroke();
            int cx = rx + width / 2;
            int cy = ry + height / 2;
            int ax = (int) Math.round(anchorX - camX);
            int ay = (int) Math.round(anchorY - camY);
            g.setStroke(CHAIN_STROKE);
            g.setColor(tetherWindup > 0 ? new Color(255, 110, 90, 210) : new Color(240, 200, 95, 230));
            g.drawLine(cx, cy, ax, ay);
            g.setColor(new Color(0xdde6f2));
            for (int k = 1; k <= 6; k++) {
                int lx = cx + (ax - cx) * k / 7;
                int ly = cy + (ay - cy) * k / 7;
                g.fillRect(lx - 2, ly - 2, 4, 4);
            }
            g.setColor(new Color(0xe62e3d));
            g.fillOval(ax - 5, ay - 5, 10, 10);
            g.setStroke(oldS);
        }

        BufferedImage[] frames = sprites.sprite("clockwork_hound");
        int f = ((int) animTimer) % Math.max(1, frames.length);
        drawSpriteWithFlash(g, frames[f], rx - 4, ry - 6, 36, 32, !facingRight);
    }
}
