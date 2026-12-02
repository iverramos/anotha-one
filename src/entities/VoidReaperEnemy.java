package entities;

import audio.SoundManager;
import rendering.SpriteManager;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Abyssal Void Reaper: Corrupted dark-cloaked mirror of the Hero wielding a crimson-violet
 * crescent scythe, executing parriable high-speed dash-cleaves and 3-way crescent waves.
 */
public final class VoidReaperEnemy extends Enemy {
    private static final Color COL_CRIMSON_GLINT = new Color(255, 72, 98, 225);

    private double actionCooldown = 1.2;
    private double cleaveWindup = 0.0;
    private double cleaveDashTimer = 0.0;
    private double waveWindup = 0.0;
    private double parryStunTimer = 0.0;

    public VoidReaperEnemy(SpriteManager sprites, double x, double y) {
        super(sprites, x, y, 24, 32, 190, 24, 55);
    }

    @Override
    public boolean isParryableAttack() {
        return cleaveWindup > 0 || cleaveDashTimer > 0;
    }

    @Override
    public void stunFromParry() {
        cleaveWindup = 0;
        cleaveDashTimer = 0;
        waveWindup = 0;
        parryStunTimer = 1.45;
        actionCooldown = 1.3;
        vx = (facingRight ? -1 : 1) * 220.0;
        vy = -120.0;
        hitFlashTimer = 0.25;
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        animTimer += dt * 8.5;
        if (!onGround) {
            vy += 1200 * dt;
        }
        if (parryStunTimer > 0) {
            parryStunTimer -= dt;
            vx *= 0.85;
            return;
        }

        double dx = player.getCenterX() - getCenterX();
        double dy = player.getCenterY() - getCenterY();
        double dist = Math.hypot(dx, dy);

        if (cleaveDashTimer > 0) {
            cleaveDashTimer -= dt;
            if (cleaveDashTimer <= 0) {
                SoundManager.play(SoundManager.Sound.SLASH);
                particles.add(Particle.createSlash(sprites, getCenterX() + (facingRight ? 30 : -30),
                        getCenterY(), facingRight ? 0 : Math.PI, 1.35));
                actionCooldown = 1.35;
            }
            return;
        }

        if (cleaveWindup > 0) {
            cleaveWindup -= dt;
            vx *= 0.65;
            if (cleaveWindup <= 0) {
                cleaveDashTimer = 0.22;
                vx = (facingRight ? 1 : -1) * 340.0;
                SoundManager.play(SoundManager.Sound.DASH);
            }
            return;
        }

        if (waveWindup > 0) {
            waveWindup -= dt;
            vx *= 0.7;
            if (waveWindup <= 0) {
                SoundManager.play(SoundManager.Sound.MAGIC_CAST);
                double aim = Math.atan2(dy, dx);
                for (int i = -1; i <= 1; i++) {
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), aim + i * 0.20,
                            295.0, Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 18));
                }
                actionCooldown = 1.5;
            }
            return;
        }

        facingRight = dx >= 0;
        actionCooldown -= dt;

        if (dist < 460) {
            if (actionCooldown <= 0 && dist < 210 && Math.abs(dy) < 90) {
                cleaveWindup = 0.34;
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.FIRE));
            } else if (actionCooldown <= 0 && dist >= 170) {
                waveWindup = 0.32;
            } else {
                vx = (facingRight ? 1 : -1) * 175.0;
            }
        } else {
            vx *= 0.85;
        }
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);
        BufferedImage[] frames = sprites.sprite("void_reaper");
        int f;
        if (cleaveWindup > 0 || cleaveDashTimer > 0) {
            f = Math.min(frames.length - 1, 2);
        } else if (waveWindup > 0) {
            f = Math.min(frames.length - 1, 3);
        } else {
            f = ((int) animTimer) % Math.max(1, frames.length);
        }
        drawSpriteWithFlash(g, frames[f], rx - 6, ry - 4, 36, 36, !facingRight);

        if (cleaveWindup > 0 || cleaveDashTimer > 0) {
            g.setColor(COL_CRIMSON_GLINT);
            int cx = rx + width / 2;
            int cy = ry - 8;
            g.drawLine(cx - 8, cy, cx + 8, cy);
            g.drawLine(cx, cy - 8, cx, cy + 8);
            g.fillOval(cx - 3, cy - 3, 6, 6);
        }
    }
}
