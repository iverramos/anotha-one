package entities;

import audio.SoundManager;
import rendering.SpriteManager;
import utilities.Constants;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Cursed Spell-Weaver: Floating dark mage conjuring 3 orbiting arcane sigils that fire
 * staggered homing bolts toward the player while periodically shielding nearby allies.
 */
public final class CursedWeaverEnemy extends Enemy {
    private double hoverPhase;
    private double volleyCooldown = 1.5;
    private double shieldCooldown = 2.6;
    private int sigilsReady = 3;
    private double staggerTimer = 0.0;
    private double shieldPulseVisual = 0.0;

    public CursedWeaverEnemy(SpriteManager sprites, double x, double y) {
        super(sprites, x, y, 24, 28, 135, 14, 42);
        this.hoverPhase = Math.random() * Math.PI * 2;
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        animTimer += dt * 7.5;
        hoverPhase += dt * 3.6;
        if (shieldPulseVisual > 0) shieldPulseVisual = Math.max(0, shieldPulseVisual - dt);

        double dx = player.getCenterX() - getCenterX();
        double dy = player.getCenterY() - getCenterY();
        double dist = Math.hypot(dx, dy);
        facingRight = dx >= 0;

        // Float at safe range above ground
        double desiredY = Math.max(roomOutdoor ? 46.0 : 3.2 * Constants.TILE, player.getY() - 92.0);
        if (dist < 170) {
            vx = (facingRight ? -1 : 1) * 95.0;
        } else if (dist > 340 && dist < 540) {
            vx = (facingRight ? 1 : -1) * 85.0;
        } else {
            vx *= 0.80;
        }
        vy = (desiredY - y) * 2.2 + Math.sin(hoverPhase) * 22.0;

        // Periodically cast arcane shields onto nearby allied enemies
        shieldCooldown -= dt;
        if (shieldCooldown <= 0 && !roomAllies.isEmpty()) {
            boolean shieldedAny = false;
            java.util.List<Enemy> __el55 = roomAllies; for (int __ei55 = 0; __ei55 < __el55.size(); __ei55++) { Enemy ally = __el55.get(__ei55); if (ally == null) continue;
                if (ally == this || ally.isDead()) continue;
                if (Math.hypot(ally.getCenterX() - getCenterX(), ally.getCenterY() - getCenterY()) <= 260.0) {
                    ally.applyAllyShield(4.2);
                    shieldedAny = true;
                }
            }
            if (shieldedAny) {
                shieldPulseVisual = 0.55;
                SoundManager.play(SoundManager.Sound.HOLY_SHIELD);
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
            }
            shieldCooldown = 4.6;
        }

        // Staggered homing bolt releases from the 3 orbiting arcane sigils
        if (sigilsReady < 3) {
            staggerTimer -= dt;
            if (staggerTimer <= 0) {
                if (sigilsReady > 0) {
                    fireSigilBolt(sigilsReady, dx, dy, projectiles);
                    sigilsReady--;
                    staggerTimer = 0.28;
                } else {
                    volleyCooldown -= dt;
                    if (volleyCooldown <= 0) {
                        sigilsReady = 3;
                        volleyCooldown = 2.1;
                    }
                }
            }
        } else {
            volleyCooldown -= dt;
            if (volleyCooldown <= 0 && dist < 480) {
                fireSigilBolt(3, dx, dy, projectiles);
                sigilsReady = 2;
                staggerTimer = 0.28;
                volleyCooldown = 2.15;
            }
        }
    }

    private void fireSigilBolt(int slot, double dx, double dy, List<Projectile> projectiles) {
        double orbitAng = hoverPhase * 1.4 + slot * (Math.PI * 2.0 / 3.0);
        double sx = getCenterX() + Math.cos(orbitAng) * 20.0;
        double sy = getCenterY() + Math.sin(orbitAng) * 16.0;
        double aim = Math.atan2(dy, dx) + (slot - 2) * 0.14;
        projectiles.add(new Projectile(sprites, sx, sy, aim, 235.0,
                Projectile.Type.ARCANE_SIGIL_BOLT, Projectile.Owner.ENEMY, 14, false, 0.0));
        SoundManager.play(SoundManager.Sound.MAGIC_CAST);
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);
        int cx = rx + width / 2;
        int cy = ry + height / 2;

        if (shieldPulseVisual > 0) {
            int rad = (int) (24 + (0.55 - shieldPulseVisual) * 120);
            g.setColor(new Color(173, 71, 240, (int) (shieldPulseVisual * 260)));
            g.drawOval(cx - rad, cy - rad, rad * 2, rad * 2);
        }

        // Render active orbiting arcane sigils
        for (int s = 1; s <= sigilsReady; s++) {
            double ang = hoverPhase * 1.4 + s * (Math.PI * 2.0 / 3.0);
            int sx = cx + (int) Math.round(Math.cos(ang) * 20.0);
            int sy = cy + (int) Math.round(Math.sin(ang) * 16.0);
            g.setColor(new Color(173, 71, 240, 150));
            g.fillOval(sx - 5, sy - 5, 10, 10);
            g.setColor(new Color(0x96f2ff));
            g.drawRect(sx - 3, sy - 3, 6, 6);
            g.setColor(Color.WHITE);
            g.fillRect(sx - 1, sy - 1, 2, 2);
        }

        BufferedImage[] frames = sprites.sprite("cursed_weaver");
        int f = ((int) animTimer) % Math.max(1, frames.length);
        drawSpriteWithFlash(g, frames[f], rx - 4, ry - 4, 32, 32, !facingRight);
    }
}
