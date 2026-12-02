package entities;

import audio.SoundManager;
import rendering.SpriteManager;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Abyssal Blink-Stalker: Agile void assassin that telegraphs a wall-safe teleport
 * near/behind the player before unleashing a parryable phase-blade strike.
 */
public final class BlinkStalkerEnemy extends Enemy {
    private double blinkCooldown = 1.35;
    private double daggerCooldown = 1.4;
    private double blinkTelegraphTimer = 0;
    private double destX, destY;
    private double slashWindup = 0;
    private double parryStunTimer = 0;

    public BlinkStalkerEnemy(SpriteManager sprites, double x, double y) {
        super(sprites, x, y, 22, 28, 140, 20, 34);
    }

    @Override
    public boolean isParryableAttack() {
        return slashWindup > 0;
    }

    @Override
    public void stunFromParry() {
        slashWindup = 0;
        blinkTelegraphTimer = 0;
        parryStunTimer = 1.35;
        vx = (facingRight ? -1 : 1) * 210.0;
        vy = -130.0;
        hitFlashTimer = 0.24;
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        animTimer += dt * 8.0;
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
            vx *= 0.65;
            facingRight = dx > 0;
            if (slashWindup <= 0) {
                SoundManager.play(SoundManager.Sound.SLASH);
                particles.add(Particle.createSlash(sprites, getCenterX() + (facingRight ? 26 : -26),
                        getCenterY(), facingRight ? 0 : Math.PI, 1.15));
                vx = (facingRight ? 1 : -1) * 180.0;
            }
            return;
        }

        if (blinkTelegraphTimer > 0) {
            blinkTelegraphTimer -= dt;
            vx *= 0.5;
            if (blinkTelegraphTimer <= 0) {
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
                // Re-validate right before commit so dynamic platforms/edges are strictly respected
                if (roomMap != null) {
                    Point2D.Double safe = roomMap.findSafeTeleportPos(
                            destX, destY, width, height, x, y, roomExtraPlatforms, roomOutdoor);
                    setPosition(safe.x, safe.y);
                } else {
                    setPosition(destX, destY);
                }
                vy = 0;
                facingRight = (player.getCenterX() >= getCenterX());
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
                SoundManager.play(SoundManager.Sound.DASH);
                slashWindup = 0.34;
                blinkCooldown = 1.85 + Math.random() * 0.6;
            }
            return;
        }

        blinkCooldown -= dt;
        daggerCooldown -= dt;
        facingRight = dx > 0;

        if (blinkCooldown <= 0 && dist > 90 && dist < 440) {
            double behindOffset = (player.getVx() >= 0) ? -58.0 : 58.0;
            double desiredX = player.getCenterX() + behindOffset - width / 2.0;
            double desiredY = player.getY();
            if (roomMap != null) {
                Point2D.Double safe = roomMap.findSafeTeleportPos(
                        desiredX, desiredY, width, height, x, y, roomExtraPlatforms, roomOutdoor);
                destX = safe.x;
                destY = safe.y;
            } else {
                destX = x;
                destY = y;
            }
            blinkTelegraphTimer = 0.48;
            return;
        }

        if (dist < 48 && Math.abs(dy) < 60) {
            slashWindup = 0.30;
        } else {
            if (dist > 140 && dist < 320 && daggerCooldown <= 0) {
                daggerCooldown = 2.1;
                double aim = Math.atan2(dy, dx);
                projectiles.add(new Projectile(sprites, getCenterX(), getCenterY() - 2, aim, 320.0,
                        Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 14));
                SoundManager.play(SoundManager.Sound.SLASH);
            }
            if (dist < 400) {
                vx = (facingRight ? 1 : -1) * 200.0;
            } else {
                vx *= 0.85;
            }
        }
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);

        if (blinkTelegraphTimer > 0) {
            int r = 10 + (int) Math.round((0.48 - blinkTelegraphTimer) * 16);
            g.setColor(new Color(173, 71, 240, 150));
            g.drawOval(rx + width / 2 - r, ry + height / 2 - r, r * 2, r * 2);

            int tx = (int) Math.round(destX - camX);
            int ty = (int) Math.round(destY - camY);
            g.setColor(new Color(58, 214, 242, 185));
            g.drawOval(tx + width / 2 - 12, ty + height / 2 - 12, 24, 24);
        }

        BufferedImage[] frames = sprites.sprite("blink_stalker");
        int f = ((int) animTimer) % Math.max(1, frames.length);
        drawSpriteWithFlash(g, frames[f], rx - 5, ry - 4, 32, 32, !facingRight);

        if (slashWindup > 0) {
            g.setColor(new Color(255, 224, 68, 230));
            int cx = rx + width / 2;
            int cy = ry - 8;
            g.drawLine(cx - 7, cy, cx + 7, cy);
            g.drawLine(cx, cy - 7, cx, cy + 7);
            g.fillOval(cx - 3, cy - 3, 6, 6);
        }
    }
}
