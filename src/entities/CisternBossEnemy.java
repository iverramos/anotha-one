package entities;

import audio.SoundManager;
import combat.Consumable;
import combat.Weapon;
import rendering.Renderer;
import rendering.SpriteManager;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Stage 6-5 Boss: "THALASSOR - HYDRO-BOILER LEVIATHAN"
 * Guards the Scalding Cisterns with pressurized steam rings, hydro-mortar arcs, and parriable glaive dashes.
 */
public final class CisternBossEnemy extends Enemy {
    public static final String BOSS_NAME = "THALASSOR - HYDRO-BOILER LEVIATHAN";

    private final Renderer renderer;
    private double stateTimer = 1.7;
    private int attackPattern = 0;
    private int currentAnimFrame = 0;
    private boolean phase2Triggered = false;
    private int burstShots = 0;
    private double burstTimer = 0;
    private double parryStunTimer = 0;

    public CisternBossEnemy(SpriteManager sprites, Renderer renderer, double x, double y) {
        super(sprites, x, y, 50, 58, 2500, 26, 220);
        this.renderer = renderer;
    }

    @Override
    public String getBossBarTitle() { return BOSS_NAME; }

    @Override
    public boolean isParryableAttack() { return attackPattern == 1; }

    @Override
    public void stunFromParry() {
        attackPattern = 0;
        stateTimer = 1.6;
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
        facingRight = dx >= 0;

        if (!onGround) {
            vy += 1200 * dt;
        }
        if (parryStunTimer > 0) {
            parryStunTimer -= dt;
            vx *= 0.88;
            currentAnimFrame = 0;
            return;
        }

        if (!phase2Triggered && health <= maxHealth / 2) {
            phase2Triggered = true;
            SoundManager.play(SoundManager.Sound.BOSS_ROAR);
            renderer.addShake(0.5, 7);
            for (int i = 0; i < 10; i++) {
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.FIRE));
            }
        }

        double cd = phase2Triggered ? 1.15 : 1.7;
        if (attackPattern == 0) {
            currentAnimFrame = ((int) animTimer) % 2;
            vx = (facingRight ? 1 : -1) * (phase2Triggered ? 115.0 : 88.0);
            if (stateTimer <= 0) {
                attackPattern = (int) (Math.random() * 4) + 1;
                if (attackPattern == 1) {
                    stateTimer = 1.05;
                    currentAnimFrame = 2;
                    SoundManager.play(SoundManager.Sound.BOSS_ROAR);
                } else if (attackPattern == 2) {
                    stateTimer = 1.5;
                    vy = -510;
                    vx = (facingRight ? 1 : -1) * 190;
                    onGround = false;
                    currentAnimFrame = 2;
                    SoundManager.play(SoundManager.Sound.JUMP);
                } else if (attackPattern == 3) {
                    stateTimer = 1.15;
                    currentAnimFrame = 3;
                    burstShots = phase2Triggered ? 5 : 3;
                    burstTimer = 0.14;
                } else {
                    stateTimer = 1.2;
                    currentAnimFrame = 3;
                    SoundManager.play(SoundManager.Sound.STEAM_BURST);
                }
            }
        } else if (attackPattern == 1) {
            currentAnimFrame = 2;
            vx = (facingRight ? 1 : -1) * (phase2Triggered ? 330.0 : 280.0);
            if (stateTimer <= 0.32 && stateTimer > 0.10) {
                currentAnimFrame = 3;
                particles.add(Particle.createSlash(sprites, getCenterX() + (facingRight ? 42 : -42),
                        getCenterY(), facingRight ? 0 : Math.PI, 1.4));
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
                particles.add(Particle.createShockwave(sprites, getCenterX() + 28, y + height - 8, 360));
                particles.add(Particle.createShockwave(sprites, getCenterX() - 28, y + height - 8, -360));
                for (int i = 0; i < 5; i++) {
                    double a = -Math.PI * 0.8 + (Math.PI * 0.6) * (i / 4.0);
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), a, 270.0,
                            Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 17));
                }
                attackPattern = 0;
                stateTimer = cd;
            }
        } else if (attackPattern == 3) {
            vx = 0;
            currentAnimFrame = 3;
            burstTimer -= dt;
            if (burstTimer <= 0 && burstShots > 0) {
                burstTimer = 0.18;
                burstShots--;
                double aim = Math.atan2(dy, dx);
                projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), aim, 285.0,
                        Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 16));
                SoundManager.play(SoundManager.Sound.MAGIC_CAST);
            }
            if (stateTimer <= 0) {
                attackPattern = 0;
                stateTimer = cd;
            }
        } else {
            vx = 0;
            currentAnimFrame = 3;
            if (stateTimer <= 0.65 && stateTimer > 0.45) {
                int count = phase2Triggered ? 16 : 12;
                for (int i = 0; i < count; i++) {
                    double a = (Math.PI * 2.0 / count) * i;
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), a, 225.0,
                            Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 16));
                }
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
        SoundManager.play(SoundManager.Sound.BOSS_ROAR);
        SoundManager.play(SoundManager.Sound.EXPLOSION);
        renderer.addShake(0.85, 8);
        for (int i = 0; i < 30; i++) {
            loot.add(Pickup.createCoin(sprites, x + (i % 6) * 8, y + 14, 5));
        }
        loot.add(Pickup.createHeart(sprites, x + 18, y, 45));
        loot.add(Pickup.createConsumable(sprites, x + 28, y - 8, Consumable.randomDrop()));
        loot.add(Pickup.createWeapon(sprites, x + 36, y - 10, Weapon.createAbyssalPiercer()));
        return loot;
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);
        BufferedImage[] frames = sprites.sprite("boss_cistern");
        int f = Math.min(frames.length - 1, Math.max(0, currentAnimFrame));
        drawSpriteWithFlash(g, frames[f], rx - 7, ry - 6, 64, 64, !facingRight);
    }
}
