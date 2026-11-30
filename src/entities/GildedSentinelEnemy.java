package entities;

import audio.SoundManager;
import rendering.SpriteManager;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Stage 7 (Sunlit Courtyard) & Stage 8 Elite Defender: Gilded Marble Sentinel.
 * Deceptively serene ivory-and-gold armor disguises high HP and fast 3-hit advancing combos.
 */
public final class GildedSentinelEnemy extends Enemy {
    private int animFrame = 0;
    private int state = 0; // 0: Stalk, 1: Windup (Parriable), 2: 3-Hit Combo Rush, 3: Golden Crescent Wave
    private double stateTimer = 0.85;
    private int comboHitsLeft = 0;
    private double comboStepTimer = 0;
    private double parryStunTimer = 0;

    public GildedSentinelEnemy(SpriteManager sprites, double x, double y) {
        super(sprites, x, y, 26, 30, 195, 20, 35);
    }

    @Override
    public boolean isParryableAttack() {
        return state == 1 || state == 2;
    }

    @Override
    public void stunFromParry() {
        state = 0;
        comboHitsLeft = 0;
        parryStunTimer = 1.25;
        stateTimer = 1.4;
        vx = (facingRight ? -1 : 1) * 185.0;
        hitFlashTimer = 0.25;
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        animTimer += dt * 7.5;
        if (!onGround) {
            vy += 1200 * dt;
        }
        if (parryStunTimer > 0) {
            parryStunTimer -= dt;
            vx *= 0.86;
            animFrame = 0;
            return;
        }

        double dx = player.getCenterX() - getCenterX();
        double dy = player.getCenterY() - getCenterY();
        double dist = Math.hypot(dx, dy);
        stateTimer -= dt;

        if (state == 0) {
            facingRight = dx >= 0;
            animFrame = ((int) animTimer) % 2;
            vx = (facingRight ? 1 : -1) * (dist > 60 ? 115.0 : 55.0);
            if (dist <= 165 && stateTimer <= 0) {
                state = 1;
                stateTimer = 0.48; // brief golden telegraph
                animFrame = 2;
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY() - 8, Particle.Type.SPARK));
            } else if (dist > 165 && dist < 440 && stateTimer <= 0) {
                state = 3;
                stateTimer = 0.72;
                animFrame = 3;
                double ang = Math.atan2(dy, dx);
                projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), ang - 0.16, 310.0,
                        Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 15));
                projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), ang + 0.16, 310.0,
                        Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 15));
                SoundManager.play(SoundManager.Sound.SLASH);
            }
        } else if (state == 1) {
            vx *= 0.75;
            animFrame = 2;
            if (stateTimer <= 0) {
                state = 2;
                comboHitsLeft = 3;
                comboStepTimer = 0.0;
                stateTimer = 0.90;
            }
        } else if (state == 2) {
            comboStepTimer -= dt;
            if (comboStepTimer <= 0 && comboHitsLeft > 0) {
                comboHitsLeft--;
                comboStepTimer = 0.24;
                facingRight = dx >= 0;
                animFrame = 3;
                vx = (facingRight ? 1 : -1) * 295.0;
                SoundManager.play(SoundManager.Sound.SLASH);
                particles.add(Particle.createSlash(sprites, getCenterX() + (facingRight ? 28 : -28),
                        getCenterY(), facingRight ? 0 : Math.PI, 1.15));
            }
            if (stateTimer <= 0 && comboHitsLeft <= 0) {
                state = 0;
                stateTimer = 0.95;
            }
        } else if (state == 3) {
            vx *= 0.8;
            if (stateTimer <= 0) {
                state = 0;
                stateTimer = 0.85;
            }
        }
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);
        BufferedImage[] frames = sprites.sprite("gilded_sentinel");
        int f = Math.min(frames.length - 1, Math.max(0, animFrame));
        drawSpriteWithFlash(g, frames[f], rx - 3, ry - 2, 32, 32, !facingRight);
    }
}
