package entities;

import audio.SoundManager;
import rendering.SpriteManager;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Green bouncy slime. Squashes flat on the ground and leaps towards the player!
 */
public final class SlimeEnemy extends Enemy {
    private double jumpCooldown;
    private int animState = 0; // 0: Idle, 1: Squash, 2: Jump, 3: Land
    private int leapCount = 0;

    public SlimeEnemy(SpriteManager sprites, double x, double y) {
        super(sprites, x, y, 24, 20, 95, 16, 15);
        this.jumpCooldown = 0.45 + Math.random() * 0.5;
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        jumpCooldown -= dt;

        if (onGround) {
            animState = (jumpCooldown < 0.2) ? 1 : 0; // squashing before leap
            if (jumpCooldown <= 0) {
                jumpCooldown = 0.85 + Math.random() * 0.35;
                animState = 2; // leap
                vy = -360.0;
                double dir = (player.getCenterX() > getCenterX()) ? 1.0 : -1.0;
                facingRight = dir > 0;
                vx = dir * 235.0;
                onGround = false;
                leapCount++;
                if (leapCount % 2 == 0) {
                    double aim = Math.atan2(player.getCenterY() - getCenterY(), player.getCenterX() - getCenterX());
                    projectiles.add(new Projectile(sprites, getCenterX(), y + 4, aim, 230.0,
                            Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 13));
                }
                particles.add(Particle.createImpact(sprites, getCenterX(), y + height, Particle.Type.SLIME));
            }
        } else {
            animState = (vy < 0) ? 2 : 3;
            vy += 1080 * dt; // gravity
        }
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);

        BufferedImage[] frames = sprites.sprite("slime");
        int f = Math.min(frames.length - 1, Math.max(0, animState));
        drawSpriteWithFlash(g, frames[f], rx - 4, ry - 12, 32, 32, !facingRight);
    }
}
