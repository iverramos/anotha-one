package entities;

import audio.SoundManager;
import rendering.SpriteManager;
import utilities.Constants;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Dusk Carrion Raven: Swift dark-feathered aerial raptor circling overhead, flaring its wings
 * to shoot razor-sharp parriable feather projectiles (single aimed feather in early stages,
 * tight 3-feather fan spread in later stages) alongside crimson dive-bomb strikes.
 */
public final class DuskRavenEnemy extends Enemy {
    private static final Color COL_DIVE_FLASH     = new Color(255, 86, 86, 220);
    private static final Color COL_FEATHER_GLINT  = new Color(224, 96, 255, 225);
    private static final Color COL_FEATHER_AURA   = new Color(173, 56, 140, 88);

    private final int stageTier;
    private double hoverPhase;
    private double swoopCooldown = 2.4;
    private double featherCooldown = 1.15;
    private double featherWindup = 0.0;
    private double diveWindup = 0.0;
    private boolean diving = false;
    private double diveTimer = 0.0;
    private double parryStunTimer = 0.0;

    public DuskRavenEnemy(SpriteManager sprites, double x, double y) {
        this(sprites, x, y, 1);
    }

    public DuskRavenEnemy(SpriteManager sprites, double x, double y, int stageTier) {
        super(sprites, x, y, 24, 22, 105, 18, 32);
        this.stageTier = Math.max(1, stageTier);
        this.hoverPhase = Math.random() * Math.PI * 2;
        this.featherCooldown = 0.95 + Math.random() * 0.55;
    }

    @Override
    public boolean isParryableAttack() {
        return diveWindup > 0 || diving;
    }

    @Override
    public void stunFromParry() {
        diveWindup = 0;
        featherWindup = 0;
        diving = false;
        parryStunTimer = 1.4;
        swoopCooldown = 2.0;
        featherCooldown = 1.5;
        vx = (facingRight ? -1 : 1) * 190.0;
        vy = -140.0;
        hitFlashTimer = 0.25;
    }

    private void fireFeatherVolley(double aimAngle, List<Projectile> projectiles) {
        SoundManager.play(SoundManager.Sound.SLASH);
        int dmg = (stageTier >= 5) ? 16 : 13;
        double speed = (stageTier >= 5) ? 335.0 : 295.0;
        if (stageTier >= 3) {
            // Later stages: tight 3-feather fan spread
            for (int i = -1; i <= 1; i++) {
                projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), aimAngle + i * 0.16,
                        speed, Projectile.Type.FEATHER, Projectile.Owner.ENEMY, dmg, false, 0.0));
            }
        } else {
            // Earlier stages (1-2): crisp single aimed razor feather
            projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), aimAngle,
                    speed, Projectile.Type.FEATHER, Projectile.Owner.ENEMY, dmg, false, 0.0));
        }
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        animTimer += dt * (featherWindup > 0 ? 18.0 : 11.0);
        hoverPhase += dt * 4.5;

        if (parryStunTimer > 0) {
            parryStunTimer -= dt;
            vx *= 0.88;
            vy *= 0.88;
            return;
        }

        double dx = player.getCenterX() - getCenterX();
        double dy = player.getCenterY() - getCenterY();
        double dist = Math.hypot(dx, dy);

        if (diving) {
            diveTimer -= dt;
            if (diveTimer <= 0 || onGround) {
                diving = false;
                vy = -210.0;
                swoopCooldown = 2.3 + Math.random() * 0.6;
                featherCooldown = Math.max(featherCooldown, 1.0);
                // Pull-up razor feather volley
                fireFeatherVolley(Math.atan2(dy, dx), projectiles);
            }
            return;
        }

        facingRight = dx >= 0;

        // Hover & wing-flare ranged feather attack telegraph
        if (featherWindup > 0) {
            featherWindup -= dt;
            vx *= 0.72;
            vy = Math.sin(hoverPhase * 2.2) * 14.0;
            if (featherWindup <= 0) {
                fireFeatherVolley(Math.atan2(dy, dx), projectiles);
                featherCooldown = (stageTier >= 4 ? 1.55 : 1.90) + Math.random() * 0.45;
            }
            return;
        }

        if (diveWindup > 0) {
            diveWindup -= dt;
            vx *= 0.65;
            vy *= 0.65;
            if (diveWindup <= 0) {
                diving = true;
                diveTimer = 0.48;
                double ang = Math.atan2(dy, dx);
                vx = Math.cos(ang) * 395.0;
                vy = Math.sin(ang) * 395.0;
                SoundManager.play(SoundManager.Sound.DASH);
            }
            return;
        }

        double desiredY = Math.max(roomOutdoor ? 42.0 : 3.0 * Constants.TILE, player.getY() - 122.0);
        vx = (facingRight ? 1 : -1) * (dist > 72 ? 138.0 : 58.0);
        vy = (desiredY - y) * 2.4 + Math.sin(hoverPhase) * 28.0;

        featherCooldown -= dt;
        swoopCooldown -= dt;
        if (featherCooldown <= 0 && dist < 440) {
            // Brief hover & wing-flare telegraph before firing dark feather(s)
            featherWindup = 0.40;
            particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
        } else if (swoopCooldown <= 0 && dist < 340) {
            diveWindup = 0.36;
            particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
        }
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);
        BufferedImage[] frames = sprites.sprite("dusk_raven");
        int f = ((int) animTimer) % Math.max(1, frames.length);

        // Wing-flare visual telegraph aura during ranged feather windup
        if (featherWindup > 0) {
            int cx = rx + width / 2;
            int cy = ry + height / 2;
            g.setColor(COL_FEATHER_AURA);
            g.fillOval(cx - 18, cy - 12, 36, 24);
            g.setColor(COL_FEATHER_GLINT);
            g.drawLine(cx - 16, cy - 5, cx - 8, cy);
            g.drawLine(cx + 16, cy - 5, cx + 8, cy);
            g.fillRect(cx - 2, ry - 9, 4, 6);
        }

        drawSpriteWithFlash(g, frames[f], rx - 4, ry - 5, 32, 32, !facingRight);

        if (diveWindup > 0 || diving) {
            g.setColor(COL_DIVE_FLASH);
            int cx = rx + width / 2;
            int cy = ry - 8;
            g.drawLine(cx - 7, cy, cx + 7, cy);
            g.drawLine(cx, cy - 7, cx, cy + 7);
            g.fillOval(cx - 3, cy - 3, 6, 6);
        }
    }
}
