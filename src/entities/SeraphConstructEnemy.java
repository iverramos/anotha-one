package entities;

import audio.SoundManager;
import rendering.SpriteManager;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Stage 7 (Sunlit Courtyard) & Stage 8 Elite Flyer: Seraph Floral Construct.
 * Deceptively delicate angelic porcelain exterior concealing aggressive 5-orb fan volleys
 * and fast swooping dive barrages.
 */
public final class SeraphConstructEnemy extends Enemy {
    private int animFrame = 0;
    private double hoverPhase;
    private double attackTimer = 1.1;
    private int volleyMode = 0;

    public SeraphConstructEnemy(SpriteManager sprites, double x, double y) {
        super(sprites, x, y, 26, 28, 205, 20, 38);
        this.hoverPhase = Math.random() * Math.PI * 2;
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        animTimer += dt * 8.0;
        animFrame = ((int) animTimer) % 4;
        hoverPhase += dt * 4.2;

        double dx = player.getCenterX() - getCenterX();
        double dy = (player.getCenterY() - 90.0) - getCenterY();
        facingRight = dx >= 0;

        // Crisp hovering kite motion above player
        double dist = Math.hypot(dx, dy);
        if (dist > 30) {
            vx = (dx / dist) * 145.0;
            vy = (dy / dist) * 125.0 + Math.sin(hoverPhase) * 45.0;
        } else {
            vx *= 0.85;
            vy = Math.sin(hoverPhase) * 50.0;
        }

        attackTimer -= dt;
        if (attackTimer <= 0 && Math.abs(player.getCenterX() - getCenterX()) < 540) {
            double aim = Math.atan2(player.getCenterY() - getCenterY(), player.getCenterX() - getCenterX());
            volleyMode = (volleyMode + 1) % 2;
            if (volleyMode == 0) {
                // 5-way aggressive celestial fan
                for (int i = -2; i <= 2; i++) {
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), aim + i * 0.22,
                            300.0, Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 16));
                }
                attackTimer = 1.25;
            } else {
                // High-speed 3-round sniper volley
                for (int i = -1; i <= 1; i++) {
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), aim + i * 0.10,
                            380.0, Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 17));
                }
                attackTimer = 1.15;
            }
            SoundManager.play(SoundManager.Sound.MAGIC_CAST);
        }
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);
        BufferedImage[] frames = sprites.sprite("seraph_construct");
        int f = Math.min(frames.length - 1, Math.max(0, animFrame));
        drawSpriteWithFlash(g, frames[f], rx - 3, ry - 2, 32, 32, !facingRight);
    }
}
