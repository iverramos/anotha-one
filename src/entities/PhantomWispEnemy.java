package entities;

import audio.SoundManager;
import rendering.SpriteManager;
import utilities.Constants;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Phantom Spirit Wisp: Translucent emerald-cyan flame spirit that phase-blinks safely
 * around subterranean vaults/woods, launches twin predictive spirit orbs, and bursts
 * into 4 radial bolts upon vanishing/death!
 */
public final class PhantomWispEnemy extends Enemy {
    private static final Color COL_BLINK = new Color(62, 240, 216, 175);

    private double hoverPhase;
    private double castCooldown = 1.25;
    private double blinkCooldown = 2.6;
    private double telegraphTimer = 0.0;
    private boolean deathBurstReleased = false;
    private List<Projectile> projectilesRef;

    public PhantomWispEnemy(SpriteManager sprites, double x, double y) {
        super(sprites, x, y, 22, 26, 115, 16, 35);
        this.hoverPhase = Math.random() * Math.PI * 2;
    }

    @Override
    public void takeDamage(int amount) {
        boolean wasAlive = !dead;
        super.takeDamage(amount);
        if (wasAlive && dead && !deathBurstReleased && projectilesRef != null) {
            deathBurstReleased = true;
            SoundManager.play(SoundManager.Sound.MAGIC_CAST);
            for (int i = 0; i < 4; i++) {
                double ang = (Math.PI / 4.0) + i * (Math.PI / 2.0);
                projectilesRef.add(new Projectile(sprites, getCenterX(), getCenterY(), ang, 235.0,
                        Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 15));
            }
        }
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        this.projectilesRef = projectiles;
        animTimer += dt * 9.0;
        hoverPhase += dt * 4.8;
        castCooldown -= dt;
        blinkCooldown -= dt;

        double dx = player.getCenterX() - getCenterX();
        double dy = player.getCenterY() - getCenterY();
        double dist = Math.hypot(dx, dy);
        facingRight = dx >= 0;

        if (telegraphTimer > 0) {
            telegraphTimer -= dt;
            vx *= 0.6;
            if (telegraphTimer <= 0) {
                SoundManager.play(SoundManager.Sound.MAGIC_CAST);
                double leadX = player.getCenterX() + player.getVx() * 0.22;
                double leadY = player.getCenterY() + player.getVy() * 0.12;
                double aim = Math.atan2(leadY - getCenterY(), leadX - getCenterX());
                projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), aim - 0.14, 275.0,
                        Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 16));
                projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), aim + 0.14, 275.0,
                        Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 16));
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
                castCooldown = 1.65 + Math.random() * 0.45;
            }
        } else if (castCooldown <= 0 && dist < 480) {
            telegraphTimer = 0.30;
        }

        if (blinkCooldown <= 0 && dist < 440) {
            blinkCooldown = 2.8 + Math.random() * 0.9;
            if (roomMap != null) {
                double desiredX = player.getCenterX() + (facingRight ? -160.0 : 160.0);
                double desiredY = Math.max(roomOutdoor ? 48.0 : 3.0 * Constants.TILE, player.getY() - 92.0);
                Point2D.Double safe = roomMap.findSafeTeleportPos(
                        desiredX, desiredY, width, height, x, y, roomExtraPlatforms, roomOutdoor);
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
                setPosition(safe.x, safe.y);
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
                SoundManager.play(SoundManager.Sound.DASH);
            }
        }

        double desiredY = Math.max(roomOutdoor ? 46.0 : 3.0 * Constants.TILE, player.getY() - 88.0);
        if (dist < 110) {
            vx = (facingRight ? -1 : 1) * 105.0;
        } else if (dist > 280) {
            vx = (facingRight ? 1 : -1) * 95.0;
        } else {
            vx *= 0.85;
        }
        vy = (desiredY - y) * 2.1 + Math.sin(hoverPhase) * 34.0;
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);
        BufferedImage[] frames = sprites.sprite("phantom_wisp");
        int f = ((int) animTimer) % Math.max(1, frames.length);
        drawSpriteWithFlash(g, frames[f], rx - 5, ry - 3, 32, 32, !facingRight);

        if (telegraphTimer > 0) {
            int r = 6 + (int) Math.round((0.30 - telegraphTimer) * 18);
            g.setColor(COL_BLINK);
            g.drawOval(rx + width / 2 - r, ry + height / 2 - r, r * 2, r * 2);
        }
    }
}
