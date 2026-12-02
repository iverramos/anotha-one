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
 * Mossback Runic Tortoise-Golem: Ancient forest/citadel guardian with etched turquoise shell runes.
 * Retracts to block frontal strikes temporarily, then telegraphs a parryable runic slam
 * unleashing a 5-orb turquoise radial volley and floor tremor!
 */
public final class MossbackGolemEnemy extends Enemy {
    private static final Color COL_RUNE = new Color(62, 240, 216, 200);
    private static final Color COL_SHIELD = new Color(62, 240, 216, 150);
    private static final Color COL_PARRY_FLASH = new Color(255, 224, 68, 225);
    private static final Stroke STROKE_SHIELD = new BasicStroke(2.5f);

    private double stateTimer = 1.6;
    private double armoredTimer = 0.0;
    private double slamWindup = 0.0;
    private double parryStunTimer = 0.0;
    private int patrolDir = 1;
    private int recentHits = 0;

    public MossbackGolemEnemy(SpriteManager sprites, double x, double y) {
        super(sprites, x, y, 36, 28, 210, 20, 45);
    }

    @Override
    public void takeDamage(int amount) {
        super.takeDamage(amount);
        recentHits++;
        if (recentHits >= 3 && armoredTimer <= 0 && slamWindup <= 0 && parryStunTimer <= 0 && !dead) {
            recentHits = 0;
            armoredTimer = 0.85; // Raises turquoise Carapace Guard against sustained long-range fire
        }
    }

    @Override
    public boolean blocksFrontalHit(double attackerX, double attackerY) {
        if (parryStunTimer > 0 || slamWindup > 0 || armoredTimer <= 0) return false;
        if (attackerY < y - 10) return false;
        return facingRight ? (attackerX > getCenterX()) : (attackerX < getCenterX());
    }

    @Override
    public boolean isParryableAttack() {
        return slamWindup > 0;
    }

    @Override
    public void stunFromParry() {
        slamWindup = 0;
        armoredTimer = 0;
        parryStunTimer = 1.5;
        stateTimer = 1.6;
        vx = (facingRight ? -1 : 1) * 160.0;
        vy = -90.0;
        hitFlashTimer = 0.25;
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        animTimer += dt * 5.0;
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

        if (slamWindup > 0) {
            slamWindup -= dt;
            vx *= 0.6;
            if (slamWindup <= 0) {
                SoundManager.play(SoundManager.Sound.EXPLOSION);
                particles.add(Particle.createShockwave(sprites, getCenterX() + 18, y + height - 4, 240));
                particles.add(Particle.createShockwave(sprites, getCenterX() - 18, y + height - 4, -240));
                for (int i = 0; i < 5; i++) {
                    double ang = -Math.PI * 0.88 + (Math.PI * 0.76) * (i / 4.0);
                    projectiles.add(new Projectile(sprites, getCenterX(), y + 8, ang, 250.0,
                            Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 17));
                }
                stateTimer = 1.9 + Math.random() * 0.5;
            }
            return;
        }

        if (armoredTimer > 0) {
            armoredTimer -= dt;
            facingRight = dx >= 0;
            vx *= 0.75;
            if (armoredTimer <= 0) {
                slamWindup = 0.44;
                SoundManager.play(SoundManager.Sound.MAGIC_CAST);
            }
            return;
        }

        stateTimer -= dt;
        if (dist < 380 && Math.abs(dy) < 150) {
            facingRight = dx >= 0;
            if (stateTimer <= 0 && dist < 300) {
                armoredTimer = 1.05;
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
            } else if (dist > 56) {
                vx = (facingRight ? 1 : -1) * 74.0;
            } else {
                vx *= 0.8;
            }
        } else {
            if (stateTimer <= 0) {
                patrolDir = -patrolDir;
                stateTimer = 1.8;
            }
            facingRight = patrolDir > 0;
            vx = patrolDir * 52.0;
        }
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);
        BufferedImage[] frames = sprites.sprite("mossback_golem");
        int f;
        if (parryStunTimer > 0 || armoredTimer > 0) {
            f = Math.min(frames.length - 1, 2);
        } else if (slamWindup > 0) {
            f = Math.min(frames.length - 1, 3);
        } else {
            f = ((int) animTimer) % Math.max(1, frames.length);
        }
        drawSpriteWithFlash(g, frames[f], rx - 2, ry - 4, 40, 32, !facingRight);

        if (armoredTimer > 0 && parryStunTimer <= 0) {
            Stroke oldS = g.getStroke();
            g.setColor(COL_SHIELD);
            g.setStroke(STROKE_SHIELD);
            g.drawArc(rx - 4, ry - 4, width + 8, height + 6, 0, 180);
            g.setStroke(oldS);
        } else if (slamWindup > 0) {
            g.setColor(COL_RUNE);
            g.drawOval(rx + width / 2 - 14, ry - 10, 28, 12);
            g.setColor(COL_PARRY_FLASH);
            int cx = rx + width / 2;
            int cy = ry - 8;
            g.drawLine(cx - 7, cy, cx + 7, cy);
            g.drawLine(cx, cy - 7, cx, cy + 7);
        }
    }
}
