package entities;

import audio.SoundManager;
import combat.DamageNumber;
import rendering.SpriteManager;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.util.Collections;
import java.util.List;

/**
 * Interactive Aurelian Observatory Pylon activated during Winston Phase 2 (Emergency Protocol).
 * Pulses telegraphed horizontal cyan energy waves until destroyed by attacks or shut down via [E].
 */
public final class ObservatoryPylonEnemy extends Enemy {
    private static final Color COL_INK      = new Color(0x0f1318);
    private static final Color COL_STEEL_DK = new Color(0x4c586b);
    private static final Color COL_STEEL_LT = new Color(0xdce3ec);
    private static final Color COL_CYAN     = new Color(0x38a8ff);
    private static final Color COL_CYAN_HI  = new Color(0xa3f4ff);
    private static final Color COL_WARN     = new Color(150, 242, 255, 165);
    private static final BasicStroke STROKE_2 = new BasicStroke(2f);

    private double pulseCooldown;
    private double flashRingTimer = 0.0;

    public ObservatoryPylonEnemy(SpriteManager sprites, double x, double y, double initialDelay) {
        super(sprites, x, y, 24, 46, 110, 0, 0);
        this.pulseCooldown = initialDelay;
    }

    @Override
    public void applyKnockback(double kx, double ky) {
        // Bolted into observatory floor conduit
    }

    @Override
    public void checkContactPlayer(Player player, List<DamageNumber> damageNumbers) {
        // Non-contact pylon; only telegraphed energy pulses harm the player
    }

    @Override
    public List<Pickup> spawnDeathLoot() {
        return Collections.emptyList();
    }

    public boolean isPlayerNearbyForShutdown(double px, double py) {
        return !dead && Math.hypot(px - getCenterX(), py - getCenterY()) < 62.0;
    }

    public void disableByInteract(List<Particle> particles, List<DamageNumber> damageNumbers) {
        if (dead) return;
        this.health = 0;
        this.dead = true;
        SoundManager.play(SoundManager.Sound.DOOR_UNLOCK);
        if (particles != null) {
            for (int i = 0; i < 6; i++) {
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
            }
        }
        if (damageNumbers != null) {
            damageNumbers.add(new DamageNumber(getCenterX(), y - 10, "PYLON DISABLED!", COL_CYAN_HI, true));
        }
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        if (dead) return;
        vx = 0;
        vy = 0;
        animTimer += dt * 5.0;
        if (flashRingTimer > 0) flashRingTimer = Math.max(0, flashRingTimer - dt);

        pulseCooldown -= dt;
        if (pulseCooldown <= 0) {
            pulseCooldown = 2.75;
            flashRingTimer = 0.35;
            double oy = y + 14;
            projectiles.add(new Projectile(sprites, getCenterX() - 10, oy, Math.PI, 250.0,
                    Projectile.Type.ARCANE_SIGIL_BOLT, Projectile.Owner.ENEMY, 13, false, 0.0));
            projectiles.add(new Projectile(sprites, getCenterX() + 10, oy, 0.0, 250.0,
                    Projectile.Type.ARCANE_SIGIL_BOLT, Projectile.Owner.ENEMY, 13, false, 0.0));
            if (roomRef != null) {
                roomRef.spawnBossFloorHazard(getCenterX(), 74, 0.55, 0.38, 12);
            }
            SoundManager.play(SoundManager.Sound.ARCANE_ZAP);
        }
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        if (dead) return;
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);
        double pulse = 0.5 + 0.5 * Math.sin(animTimer * 2.2);

        // Telegraph ring before firing pulse
        if (pulseCooldown < 0.70 || flashRingTimer > 0) {
            Stroke oldS = g.getStroke();
            g.setStroke(STROKE_2);
            int rad = (int) (18 + (pulseCooldown < 0.70 ? (1.0 - pulseCooldown / 0.70) * 14 : 10));
            g.setColor(COL_WARN);
            g.drawOval(rx + width / 2 - rad, ry + 14 - rad / 2, rad * 2, rad);
            g.setStroke(oldS);
        }

        // Brushed-silver pylon casing with cyan coil rings
        g.setColor(COL_INK);
        g.fillRect(rx + 2, ry + height - 8, width - 4, 8);
        g.fillRect(rx + 6, ry + 6, width - 12, height - 14);
        g.setColor(COL_STEEL_DK);
        g.fillRect(rx + 4, ry + height - 7, width - 8, 6);
        g.fillRect(rx + 7, ry + 8, width - 14, height - 16);
        g.setColor(COL_STEEL_LT);
        g.fillRect(rx + 8, ry + 10, 4, height - 19);

        // Glowing cyan coil core & top crystal emitter
        g.setColor(hitFlashTimer > 0 ? Color.WHITE : COL_CYAN);
        g.fillRect(rx + 8, ry + 14, width - 16, 4);
        g.fillRect(rx + 8, ry + 24, width - 16, 4);
        int orbR = 6 + (int) Math.round(pulse * 2.0);
        g.setColor(COL_INK);
        g.fillOval(rx + width / 2 - orbR / 2 - 1, ry - 1, orbR + 2, orbR + 2);
        g.setColor(hitFlashTimer > 0 ? Color.WHITE : COL_CYAN_HI);
        g.fillOval(rx + width / 2 - orbR / 2, ry, orbR, orbR);

        // Compact HP bar above pylon
        if (health < maxHealth) {
            int bw = 28;
            int bx = rx + (width - bw) / 2;
            int by = ry - 8;
            g.setColor(COL_INK);
            g.fillRect(bx - 1, by - 1, bw + 2, 5);
            g.setColor(COL_CYAN_HI);
            g.fillRect(bx, by, Math.max(1, (int) Math.round(bw * ((double) health / maxHealth))), 3);
        }
    }
}
