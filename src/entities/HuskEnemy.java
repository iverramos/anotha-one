package entities;

import audio.SoundManager;
import rendering.SpriteManager;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Abyssal Husk: Biomechanical corrupted foot-soldier emerging from the shattered seals.
 * Patrols ledges and charges relentlessly at close range with a rusted cleaver.
 */
public final class HuskEnemy extends Enemy {
    private double patrolTimer = 1.6;
    private int patrolDir = 1;
    private double slashWindup;
    private double parryStunTimer;

    public HuskEnemy(SpriteManager sprites, double x, double y) {
        super(sprites, x, y, 22, 28, 140, 20, 26);
    }

    @Override
    public boolean isParryableAttack() {
        return slashWindup > 0;
    }

    @Override
    public void stunFromParry() {
        slashWindup = 0;
        parryStunTimer = 1.25;
        vx = (facingRight ? -1 : 1) * 195.0;
        vy = -120.0;
        hitFlashTimer = 0.22;
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        animTimer += dt * 7.0;
        if (!onGround) {
            vy += 1150 * dt;
        }

        if (parryStunTimer > 0) {
            parryStunTimer -= dt;
            vx *= 0.86;
            return;
        }

        double dx = player.getCenterX() - getCenterX();
        double dy = player.getCenterY() - getCenterY();
        double dist = Math.hypot(dx, dy);

        if (slashWindup > 0) {
            slashWindup -= dt;
            vx *= 0.6;
            if (slashWindup <= 0) {
                SoundManager.play(SoundManager.Sound.SLASH);
                vx = (facingRight ? 1 : -1) * 220.0;
                particles.add(Particle.createSlash(sprites, getCenterX() + (facingRight ? 26 : -26),
                        getCenterY(), facingRight ? 0 : Math.PI));
            }
            return;
        }

        if (dist < 360 && Math.abs(dy) < 130) {
            facingRight = dx > 0;
            // Shield-wall infantry behavior: if an allied Aegis Sentinel is nearby, hold briefly behind its flank until lunge range
            AegisSentinelEnemy shieldAlly = null;
            if (dist > 115 && !roomAllies.isEmpty()) {
                for (int i = 0; i < roomAllies.size(); i++) {
                    Enemy ally = roomAllies.get(i);
                    if (ally instanceof AegisSentinelEnemy && !ally.isDead()
                            && Math.abs(ally.getCenterX() - getCenterX()) < 170.0) {
                        shieldAlly = (AegisSentinelEnemy) ally;
                        break;
                    }
                }
            }
            if (dist < 52) {
                slashWindup = 0.28;
            } else if (shieldAlly != null) {
                double coverX = shieldAlly.getCenterX() + (facingRight ? -38.0 : 38.0);
                double cdx = coverX - getCenterX();
                vx = (Math.abs(cdx) > 8.0) ? ((cdx >= 0 ? 1 : -1) * 125.0) : 0.0;
            } else {
                vx = (facingRight ? 1 : -1) * 180.0;
            }
        } else {
            patrolTimer -= dt;
            if (patrolTimer <= 0) {
                patrolDir = -patrolDir;
                patrolTimer = 1.5 + Math.random() * 1.4;
            }
            facingRight = patrolDir > 0;
            vx = patrolDir * 75.0;
        }
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);
        BufferedImage[] frames = sprites.sprite("husk");
        int f = ((int) animTimer) % Math.max(1, frames.length);
        drawSpriteWithFlash(g, frames[f], rx - 5, ry - 4, 32, 32, !facingRight);
        if (slashWindup > 0) {
            g.setColor(new Color(255, 224, 68, 220));
            int cx = rx + width / 2;
            int cy = ry - 8;
            g.drawLine(cx - 7, cy, cx + 7, cy);
            g.drawLine(cx, cy - 7, cx, cy + 7);
            g.fillOval(cx - 3, cy - 3, 6, 6);
        }
    }
}
