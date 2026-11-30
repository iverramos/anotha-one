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
 * Abyssal Juggernaut: Towering biomechanical war-golem forged in The Abyss.
 * Serves as an armored Stage 3/4 elite vanguard OR the Stage 5 Foundry Overlord Boss.
 */
public final class JuggernautEnemy extends Enemy {
    private final boolean bossMode;
    private final String displayTitle;
    private final Renderer renderer;
    private double stateTimer = 1.6;
    private int attackPattern = 0;
    private int currentAnimFrame = 0;
    private boolean phase2;
    private int burstLeft = 0;
    private double burstTimer = 0;
    private double parryStunTimer = 0;

    public JuggernautEnemy(SpriteManager sprites, Renderer renderer, double x, double y, boolean bossMode) {
        super(sprites, x, y, 50, 58, bossMode ? 2200 : 380, bossMode ? 26 : 20, bossMode ? 240 : 85);
        this.renderer = renderer;
        this.bossMode = bossMode;
        this.displayTitle = bossMode ? "VULKAR - ABYSSAL JUGGERNAUT OVERLORD" : "CLOCKWORK BOILER-GOLEM";
    }

    public boolean isBossMode() { return bossMode; }
    public String getDisplayTitle() { return displayTitle; }

    @Override
    public String getBossBarTitle() { return bossMode ? displayTitle : null; }

    @Override
    public boolean isParryableAttack() {
        return attackPattern == 1;
    }

    @Override
    public void stunFromParry() {
        attackPattern = 0;
        stateTimer = 1.65;
        parryStunTimer = 1.15;
        vx = (facingRight ? -1 : 1) * 185.0;
        hitFlashTimer = 0.25;
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        animTimer += dt * 4.5;
        stateTimer -= dt;

        double dx = player.getCenterX() - getCenterX();
        double dy = player.getCenterY() - getCenterY();
        double dist = Math.hypot(dx, dy);
        facingRight = dx > 0;

        if (!onGround) {
            vy += 1200 * dt;
        }

        if (parryStunTimer > 0) {
            parryStunTimer -= dt;
            vx *= 0.88;
            currentAnimFrame = 0;
            return;
        }

        if (bossMode && !phase2 && health <= maxHealth / 2) {
            phase2 = true;
            SoundManager.play(SoundManager.Sound.BOSS_ROAR);
            renderer.addShake(0.55, 7);
            for (int i = 0; i < 10; i++) {
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.FIRE));
            }
        }

        // Elite vanguard only engages once player is reasonably close
        if (!bossMode && dist > 460 && attackPattern == 0) {
            vx *= 0.8;
            currentAnimFrame = ((int) animTimer) % 2;
            return;
        }

        double cd = bossMode ? (phase2 ? 1.1 : 1.7) : 1.9;

        if (attackPattern == 0) {
            currentAnimFrame = ((int) animTimer) % 2;
            double speed = bossMode ? (phase2 ? 120.0 : 90.0) : 75.0;
            vx = (facingRight ? 1 : -1) * speed;

            if (stateTimer <= 0) {
                attackPattern = bossMode ? ((int) (Math.random() * 4) + 1) : ((Math.random() < 0.55) ? 1 : 3);
                if (attackPattern == 1) {
                    // Heavy piston charge
                    stateTimer = 0.95;
                    currentAnimFrame = 2;
                    SoundManager.play(SoundManager.Sound.BOSS_ROAR);
                } else if (attackPattern == 2) {
                    // Leap Slam
                    stateTimer = 1.6;
                    vy = -480;
                    vx = (facingRight ? 1 : -1) * 180;
                    onGround = false;
                    currentAnimFrame = 2;
                    SoundManager.play(SoundManager.Sound.JUMP);
                } else if (attackPattern == 3) {
                    // 3-round Mortar Plasma Burst
                    stateTimer = 1.1;
                    currentAnimFrame = 3;
                    burstLeft = bossMode ? 4 : 2;
                    burstTimer = 0.14;
                } else if (attackPattern == 4) {
                    // Radial Brass-Fire Nova
                    stateTimer = 1.25;
                    currentAnimFrame = 3;
                    SoundManager.play(SoundManager.Sound.BOSS_ROAR);
                }
            }
        } else if (attackPattern == 1) {
            currentAnimFrame = 2;
            vx = (facingRight ? 1 : -1) * (bossMode ? 310.0 : 240.0);
            if (stateTimer <= 0.3 && stateTimer > 0.1) {
                currentAnimFrame = 3;
                particles.add(Particle.createSlash(sprites, getCenterX() + (facingRight ? 36 : -36),
                        getCenterY(), facingRight ? 0 : Math.PI, 1.35));
            }
            if (stateTimer <= 0) {
                attackPattern = 0;
                stateTimer = cd;
            }
        } else if (attackPattern == 2) {
            if (onGround && vy >= 0) {
                currentAnimFrame = 3;
                renderer.addShake(0.45, 6);
                SoundManager.play(SoundManager.Sound.EXPLOSION);
                particles.add(Particle.createShockwave(sprites, getCenterX() + 28, y + height - 8, 350));
                particles.add(Particle.createShockwave(sprites, getCenterX() - 28, y + height - 8, -350));
                for (int i = 0; i < 4; i++) {
                    double angle = -Math.PI / 5 - (Math.PI * 3 / 5) * (i / 3.0);
                    projectiles.add(new Projectile(sprites, getCenterX(), y + height - 16, angle, 240.0,
                            Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 15));
                }
                attackPattern = 0;
                stateTimer = cd;
            }
        } else if (attackPattern == 3) {
            vx = 0;
            currentAnimFrame = 3;
            burstTimer -= dt;
            if (burstTimer <= 0 && burstLeft > 0) {
                burstTimer = 0.20;
                burstLeft--;
                double angle = Math.atan2(dy, dx);
                projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), angle, 250.0,
                        Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 15));
                SoundManager.play(SoundManager.Sound.MAGIC_CAST);
            }
            if (stateTimer <= 0) {
                attackPattern = 0;
                stateTimer = cd;
            }
        } else if (attackPattern == 4) {
            vx = 0;
            currentAnimFrame = 3;
            if (stateTimer <= 0.68 && stateTimer > 0.48) {
                int bullets = phase2 ? 14 : 10;
                for (int i = 0; i < bullets; i++) {
                    double angle = (Math.PI * 2 / bullets) * i;
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), angle, 200.0,
                            Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 16));
                }
                burstLeft = 0;
            }
            if (stateTimer <= 0) {
                attackPattern = 0;
                stateTimer = cd;
            }
        }
    }

    @Override
    public List<Pickup> spawnDeathLoot() {
        List<Pickup> loot = new ArrayList<>();
        SoundManager.play(SoundManager.Sound.EXPLOSION);
        renderer.addShake(bossMode ? 0.85 : 0.35, bossMode ? 9 : 4);

        int coins = bossMode ? 28 : 10;
        for (int i = 0; i < coins; i++) {
            loot.add(Pickup.createCoin(sprites, x + (i % 7) * 8, y + 10, 5));
        }
        loot.add(Pickup.createHeart(sprites, x + 16, y, bossMode ? 45 : 25));
        if (bossMode) {
            loot.add(Pickup.createConsumable(sprites, x + 26, y - 10, combat.Consumable.randomDrop()));
            loot.add(Pickup.createConsumable(sprites, x + 36, y - 10, combat.Consumable.HEALTH_POTION));
        } else {
            Weapon bonus = (Math.random() < 0.5) ? Weapon.createMarksmanRevolver() : Weapon.createThunderHalberd();
            loot.add(Pickup.createWeapon(sprites, x + 22, y - 6, bonus));
        }
        return loot;
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);
        BufferedImage[] frames = sprites.sprite("juggernaut");
        int f = Math.min(frames.length - 1, Math.max(0, currentAnimFrame));
        drawSpriteWithFlash(g, frames[f], rx - 7, ry - 6, 64, 64, !facingRight);
    }
}
