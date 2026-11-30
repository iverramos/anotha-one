package entities;

import audio.SoundManager;
import combat.Consumable;
import combat.Weapon;
import rendering.Renderer;
import rendering.SpriteManager;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Stage 7-5 Sunlit Courtyard Boss: "AURELIUS - GILDED SERAPH WARDEN"
 * Commands 4 sunlit wings, triple parriable solar dash combos, halo lance volleys,
 * and stays kneeling peacefully on defeat during the live letterbox Grand Door cutscene!
 */
public final class CourtyardBossEnemy extends Enemy {
    public static final String BOSS_NAME = "AURELIUS - GILDED SERAPH WARDEN";

    private final Renderer renderer;
    private double stateTimer = 1.5;
    private int attackPattern = 0; // 0: Stalk, 1: Triple Solar Dash (Parriable), 2: Radiant Leap Slam, 3: 16-Lance Halo, 4: Ambush Volley
    private int currentAnimFrame = 0;
    private boolean phase2Triggered = false;
    private int dashCombosLeft = 0;
    private double dashSubTimer = 0;
    private double parryStunTimer = 0;
    private boolean defeatedKneeling = false;

    public CourtyardBossEnemy(SpriteManager sprites, Renderer renderer, double x, double y) {
        super(sprites, x, y, 50, 58, 2900, 28, 280);
        this.renderer = renderer;
    }

    @Override
    public String getBossBarTitle() { return BOSS_NAME; }

    @Override
    public boolean isParryableAttack() { return attackPattern == 1; }

    @Override
    public void stunFromParry() {
        attackPattern = 0;
        dashCombosLeft = 0;
        stateTimer = 1.65;
        parryStunTimer = 1.25;
        vx = (facingRight ? -1 : 1) * 195.0;
        hitFlashTimer = 0.25;
    }

    public void setDefeatedKneeling(boolean kneeling) {
        this.defeatedKneeling = kneeling;
        this.vx = 0;
        this.vy = 0;
        this.hitFlashTimer = 0;
        this.currentAnimFrame = 3;
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        if (defeatedKneeling) return;
        animTimer += dt * 4.8;
        stateTimer -= dt;

        double dx = player.getCenterX() - getCenterX();
        double dy = player.getCenterY() - getCenterY();
        facingRight = dx >= 0;

        if (!onGround) {
            vy += 1220 * dt;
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
            renderer.addShake(0.55, 7);
            for (int i = 0; i < 12; i++) {
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
            }
        }

        double cd = phase2Triggered ? 0.95 : 1.5;
        if (attackPattern == 0) {
            currentAnimFrame = ((int) animTimer) % 2;
            vx = (facingRight ? 1 : -1) * (phase2Triggered ? 135.0 : 102.0);
            if (stateTimer <= 0) {
                attackPattern = (int) (Math.random() * 4) + 1;
                if (attackPattern == 1) {
                    dashCombosLeft = phase2Triggered ? 3 : 2;
                    dashSubTimer = 0.35;
                    stateTimer = 1.4;
                    currentAnimFrame = 2;
                    SoundManager.play(SoundManager.Sound.SLASH);
                } else if (attackPattern == 2) {
                    stateTimer = 1.55;
                    vy = -540;
                    vx = (facingRight ? 1 : -1) * 210;
                    onGround = false;
                    currentAnimFrame = 2;
                    SoundManager.play(SoundManager.Sound.JUMP);
                } else if (attackPattern == 3) {
                    stateTimer = 1.2;
                    currentAnimFrame = 3;
                    SoundManager.play(SoundManager.Sound.BOSS_ROAR);
                } else {
                    stateTimer = 1.15;
                    currentAnimFrame = 3;
                    if (roomMap != null) {
                        double desX = player.getCenterX() + (player.getVx() >= 0 ? -120 : 120);
                        Point2D.Double safe = roomMap.findSafeTeleportPos(desX, y, width, height, x, y, roomExtraPlatforms, roomOutdoor);
                        setPosition(safe.x, safe.y);
                        SoundManager.play(SoundManager.Sound.DASH);
                    }
                    double base = Math.atan2(player.getCenterY() - getCenterY(), player.getCenterX() - getCenterX());
                    for (int i = -2; i <= 2; i++) {
                        projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), base + i * 0.20, 315.0,
                                Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 17));
                    }
                }
            }
        } else if (attackPattern == 1) {
            dashSubTimer -= dt;
            if (dashSubTimer <= 0 && dashCombosLeft > 0) {
                dashCombosLeft--;
                dashSubTimer = 0.34;
                facingRight = player.getCenterX() >= getCenterX();
                currentAnimFrame = 3;
                vx = (facingRight ? 1 : -1) * 355.0;
                SoundManager.play(SoundManager.Sound.SLASH);
                particles.add(Particle.createSlash(sprites, getCenterX() + (facingRight ? 48 : -48),
                        getCenterY(), facingRight ? 0 : Math.PI, 1.45));
            }
            if (stateTimer <= 0 && dashCombosLeft <= 0) {
                attackPattern = 0;
                stateTimer = cd;
            }
        } else if (attackPattern == 2) {
            if (onGround && vy >= 0) {
                currentAnimFrame = 3;
                renderer.addShake(0.45, 6);
                SoundManager.play(SoundManager.Sound.EXPLOSION);
                particles.add(Particle.createShockwave(sprites, getCenterX() + 30, y + height - 8, 390));
                particles.add(Particle.createShockwave(sprites, getCenterX() - 30, y + height - 8, -390));
                for (int i = 0; i < 6; i++) {
                    double ang = -Math.PI * 0.85 + (Math.PI * 0.70) * (i / 5.0);
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), ang, 285.0,
                            Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 18));
                }
                attackPattern = 0;
                stateTimer = cd;
            }
        } else if (attackPattern == 3) {
            vx = 0;
            currentAnimFrame = 3;
            if (stateTimer <= 0.72 && stateTimer > 0.52) {
                int bolts = phase2Triggered ? 18 : 14;
                for (int i = 0; i < bolts; i++) {
                    double ang = (Math.PI * 2.0 / bolts) * i;
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), ang, 250.0,
                            Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 18));
                }
                SoundManager.play(SoundManager.Sound.MAGIC_CAST);
            }
            if (stateTimer <= 0) {
                attackPattern = 0;
                stateTimer = cd;
            }
        } else {
            vx *= 0.82;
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
        renderer.addShake(0.85, 8);
        for (int i = 0; i < 32; i++) {
            loot.add(Pickup.createCoin(sprites, x + (i % 8) * 7, y + 14, 5));
        }
        loot.add(Pickup.createHeart(sprites, x + 16, y, 50));
        loot.add(Pickup.createConsumable(sprites, x + 28, y - 10, Consumable.HEALTH_POTION));
        loot.add(Pickup.createConsumable(sprites, x + 36, y - 10, Consumable.RAGE_TONIC));
        loot.add(Pickup.createWeapon(sprites, x + 24, y - 12, Weapon.createEnforcerRifle()));
        return loot;
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);
        BufferedImage[] frames = sprites.sprite("boss_courtyard");
        if (defeatedKneeling) {
            // Subtly lowered kneeling defeat silhouette + softened halo glow during cutscene
            g.setColor(new Color(250, 210, 120, 65));
            g.fillOval(rx - 4, ry + 16, 58, 42);
            drawSpriteWithFlash(g, frames[3], rx - 7, ry + 8, 64, 50, !facingRight);
            return;
        }
        int f = Math.min(frames.length - 1, Math.max(0, currentAnimFrame));
        drawSpriteWithFlash(g, frames[f], rx - 7, ry - 6, 64, 64, !facingRight);
    }
}
