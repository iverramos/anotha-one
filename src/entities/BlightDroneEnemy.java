package entities;

import audio.SoundManager;
import rendering.SpriteManager;
import utilities.Constants;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Blight-Wing Drone: Aerial hovering construct that patrols elevated canopy/foundry airspace
 * and alternates between downward blight orbs and a parriable swoop dive.
 */
public final class BlightDroneEnemy extends Enemy {
    private double hoverPhase;
    private double attackTimer = 1.6;
    private double diveWindup = 0;
    private boolean diving = false;
    private double diveTimer = 0;
    private double parryStunTimer = 0;

    public BlightDroneEnemy(SpriteManager sprites, double x, double y) {
        super(sprites, x, y, 24, 22, 115, 17, 29);
        this.hoverPhase = Math.random() * Math.PI * 2;
    }

    @Override
    public boolean isParryableAttack() {
        return diveWindup > 0 || diving;
    }

    @Override
    public void stunFromParry() {
        diveWindup = 0;
        diving = false;
        parryStunTimer = 1.3;
        vx = (facingRight ? -1 : 1) * 180.0;
        vy = -120.0;
        hitFlashTimer = 0.24;
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        animTimer += dt * 10.0;
        hoverPhase += dt * 4.0;

        if (parryStunTimer > 0) {
            parryStunTimer -= dt;
            vx *= 0.88;
            vy *= 0.88;
            return;
        }

        double dx = player.getCenterX() - getCenterX();
        double dy = player.getCenterY() - getCenterY();
        double dist = Math.hypot(dx, dy);
        facingRight = dx > 0;

        if (diving) {
            diveTimer -= dt;
            if (diveTimer <= 0 || onGround) {
                diving = false;
                attackTimer = 1.9;
                vy = -140.0;
            }
            return;
        }

        if (diveWindup > 0) {
            diveWindup -= dt;
            vx *= 0.7;
            vy *= 0.7;
            if (diveWindup <= 0) {
                diving = true;
                diveTimer = 0.50;
                double ang = Math.atan2(dy, dx);
                vx = Math.cos(ang) * 375.0;
                vy = Math.sin(ang) * 375.0;
                SoundManager.play(SoundManager.Sound.DASH);
            }
            return;
        }

        double desiredY = Math.max(roomOutdoor ? 48.0 : 3.0 * Constants.TILE, player.getY() - 108.0);
        if (Math.abs(dx) > 48) {
            vx = (facingRight ? 1 : -1) * 142.0;
        } else {
            vx *= 0.85;
        }
        vy = (desiredY - y) * 2.4 + Math.sin(hoverPhase) * 24.0;

        attackTimer -= dt;
        if (attackTimer <= 0 && dist < 480) {
            if (dist < 245 && Math.random() < 0.45) {
                diveWindup = 0.36;
            } else {
                SoundManager.play(SoundManager.Sound.MAGIC_CAST);
                double ang = Math.atan2(dy, dx);
                projectiles.add(new Projectile(sprites, getCenterX(), getCenterY() + 6, ang - 0.13, 275.0,
                        Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 15));
                projectiles.add(new Projectile(sprites, getCenterX(), getCenterY() + 6, ang + 0.13, 275.0,
                        Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 15));
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY() + 8, Particle.Type.SLIME));
                attackTimer = 1.45 + Math.random() * 0.45;
            }
        }
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);
        BufferedImage[] frames = sprites.sprite("blight_drone");
        int f = ((int) animTimer) % Math.max(1, frames.length);
        drawSpriteWithFlash(g, frames[f], rx - 4, ry - 5, 32, 32, !facingRight);

        if (diveWindup > 0 || diving) {
            g.setColor(new Color(255, 224, 68, 225));
            int cx = rx + width / 2;
            int cy = ry - 8;
            g.drawLine(cx - 7, cy, cx + 7, cy);
            g.drawLine(cx, cy - 7, cx, cy + 7);
            g.fillOval(cx - 3, cy - 3, 6, 6);
        }
    }
}
