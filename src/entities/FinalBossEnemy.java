package entities;

import audio.SoundManager;
import combat.Weapon;
import rendering.Renderer;
import rendering.SpriteManager;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Floor 2 Final Boss: "MALAKAR - ABYSSAL ARCH-LICH"
 * A formidable 650 HP final boss wielding the Abyssal Soul Scythe with:
 * 1. Abyssal Scythe Cleave rush
 * 2. Meteor Cataclysm falling from the ceiling
 * 3. 4-way Homing Void Vortex
 * 4. 16-way Hellfire Nova ring
 * 5. Phase 2 Enrage & Minion Summon (< 50% HP)
 */
public final class FinalBossEnemy extends Enemy {
    public static final String BOSS_NAME = "MALAKAR - ABYSSAL ARCH-LICH";

    private double stateTimer;
    private int attackPattern = 0; // 0: Idle/Float, 1: Scythe Cleave, 2: Meteor Rain, 3: Void Vortex, 4: Hellfire Nova
    private boolean phase2Triggered;
    private final Renderer renderer;
    private int currentAnimFrame = 0;
    private boolean hasSpawnedMinions;

    public FinalBossEnemy(SpriteManager sprites, Renderer renderer, double x, double y) {
        super(sprites, x, y, 48, 56, 650, 26, 150);
        this.renderer = renderer;
        this.stateTimer = 1.8;
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        animTimer += dt * 5.0;
        stateTimer -= dt;

        double dx = player.getCenterX() - getCenterX();
        double dy = player.getCenterY() - getCenterY();
        facingRight = dx > 0;

        // Gravity / Float
        if (!onGround) {
            vy += 800 * dt;
        }

        // Phase 2 Enrage Trigger (< 50% HP)
        if (!phase2Triggered && health <= maxHealth / 2) {
            phase2Triggered = true;
            SoundManager.play(SoundManager.Sound.BOSS_ROAR);
            renderer.addShake(0.6, 7);
            for (int i = 0; i < 12; i++) {
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.FIRE));
            }
        }

        double patternCooldown = phase2Triggered ? 1.1 : 1.7;

        if (attackPattern == 0) {
            // Hovering & Stalking
            currentAnimFrame = ((int) animTimer) % 2;
            double speed = phase2Triggered ? 135.0 : 95.0;
            vx = (facingRight ? 1 : -1) * speed;

            if (stateTimer <= 0) {
                // Select attack pattern (1 to 4)
                attackPattern = (int) (Math.random() * 4) + 1;
                stateTimer = (attackPattern == 1) ? 1.0 : (attackPattern == 2) ? 1.6 : (attackPattern == 3) ? 1.2 : 1.3;

                if (attackPattern == 1) {
                    currentAnimFrame = 2; // Windup overhead
                    SoundManager.play(SoundManager.Sound.SLASH);
                } else if (attackPattern == 2) {
                    // Meteor Cataclysm
                    currentAnimFrame = 2;
                    SoundManager.play(SoundManager.Sound.MAGIC_CAST);
                    renderer.addShake(0.3, 4);
                } else if (attackPattern == 3) {
                    // Void Vortex
                    currentAnimFrame = 2;
                    SoundManager.play(SoundManager.Sound.MAGIC_CAST);
                } else if (attackPattern == 4) {
                    // Hellfire Nova
                    currentAnimFrame = 3;
                    SoundManager.play(SoundManager.Sound.BOSS_ROAR);
                }
            }
        } else if (attackPattern == 1) {
            // Scythe Cleave Rush
            currentAnimFrame = 2;
            vx = (facingRight ? 1 : -1) * 350.0;
            if (stateTimer <= 0.35 && stateTimer > 0.1) {
                currentAnimFrame = 3; // Strike
                particles.add(Particle.createSlash(sprites, getCenterX() + (facingRight ? 54 : -54),
                        getCenterY(), facingRight ? 0 : Math.PI));
            }
            if (stateTimer <= 0) {
                attackPattern = 0;
                stateTimer = patternCooldown;
            }
        } else if (attackPattern == 2) {
            // Meteor Rain: falling fireballs from ceiling
            currentAnimFrame = 2;
            vx = 0;
            if (stateTimer <= 1.2 && stateTimer > 1.0) {
                double startX = getCenterX() - 300;
                for (int i = 0; i < 6; i++) {
                    double mx = startX + i * 120 + (Math.random() - 0.5) * 50;
                    projectiles.add(new Projectile(sprites, mx, 32, Math.PI / 2 + (Math.random() - 0.5) * 0.3, 340.0,
                            Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 18));
                }
                renderer.addShake(0.4, 5);
                SoundManager.play(SoundManager.Sound.EXPLOSION);
            }
            if (stateTimer <= 0) {
                attackPattern = 0;
                stateTimer = patternCooldown;
            }
        } else if (attackPattern == 3) {
            // Homing Void Vortex: 4 homing dark orbs
            currentAnimFrame = 2;
            vx = 0;
            if (stateTimer <= 0.8 && stateTimer > 0.6) {
                double baseAngle = Math.atan2(dy, dx);
                for (int i = -1; i <= 2; i++) {
                    double angle = baseAngle + i * 0.35;
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), angle, 250.0,
                            Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 16));
                }
                SoundManager.play(SoundManager.Sound.MAGIC_CAST);
            }
            if (stateTimer <= 0) {
                attackPattern = 0;
                stateTimer = patternCooldown;
            }
        } else if (attackPattern == 4) {
            // Hellfire Nova: 16-way radial fire ring
            currentAnimFrame = 3;
            vx = 0;
            if (stateTimer <= 0.7 && stateTimer > 0.5) {
                int bullets = phase2Triggered ? 18 : 14;
                for (int i = 0; i < bullets; i++) {
                    double angle = (Math.PI * 2 / bullets) * i;
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), angle, 230.0,
                            Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 16));
                }
                SoundManager.play(SoundManager.Sound.BOSS_ROAR);
                renderer.addShake(0.3, 4);
            }
            if (stateTimer <= 0) {
                attackPattern = 0;
                stateTimer = patternCooldown;
            }
        }
    }

    public boolean shouldSpawnMinions() {
        if (phase2Triggered && !hasSpawnedMinions) {
            hasSpawnedMinions = true;
            return true;
        }
        return false;
    }

    @Override
    public List<Pickup> spawnDeathLoot() {
        List<Pickup> loot = new ArrayList<>();
        SoundManager.play(SoundManager.Sound.BOSS_ROAR);
        SoundManager.play(SoundManager.Sound.EXPLOSION);
        renderer.addShake(1.2, 10);

        // Huge shower of gold coins
        for (int i = 0; i < 35; i++) {
            loot.add(Pickup.createCoin(sprites, x + (i % 7) * 8, y + 16, 5));
        }
        // Healing hearts
        loot.add(Pickup.createHeart(sprites, x + 16, y, 50));
        loot.add(Pickup.createHeart(sprites, x + 36, y, 50));

        // Guaranteed Legendary Weapon drop
        Weapon legendary = (Math.random() < 0.5) ? Weapon.createGreatsword() : Weapon.createFireStaff();
        loot.add(Pickup.createWeapon(sprites, x + 24, y - 12, legendary));

        return loot;
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);

        BufferedImage[] frames = sprites.slice("bosses/malakor.png", 64, 64);
        int f = Math.min(frames.length - 1, Math.max(0, currentAnimFrame));
        drawSpriteWithFlash(g, frames[f], rx - 8, ry - 8, 64, 64, !facingRight);
    }
}
