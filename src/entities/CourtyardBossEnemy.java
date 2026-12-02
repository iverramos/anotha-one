package entities;

import audio.SoundManager;
import combat.Consumable;
import combat.PlayerClass;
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
 * Stage 7-5 Sunlit Courtyard Boss: "Aureon, the Last Radiance"
 * Identity: Reflected Light, non-damaging Gilded Doubles with visual flaw tells, Fading Paradise cracks,
 * and kneeling defeat before the centered Grand Castle Entrance Door.
 */
public final class CourtyardBossEnemy extends Enemy {
    public static final String BOSS_NAME = "Aureon, the Last Radiance";

    private static final Color COL_DOUBLE_GOLD  = new Color(250, 212, 110, 92);
    private static final Color COL_SCHOLAR_TELL = new Color(173, 71, 240, 210);
    private static final Color COL_LIGHT_SAFE   = new Color(98, 219, 88, 100);
    private static final Color COL_PARADISE_CRK = new Color(36, 26, 48, 210);

    private final Renderer renderer;
    private double stateTimer = 0.95;
    private int attackPattern = 0; // 0: Stalk, 1: Solar Dash (Parriable), 2: Radiant Leap Slam, 3: 16-Lance Halo, 4: Gilded Doubles Feint & Volley
    private int currentAnimFrame = 0;
    private boolean summon75Triggered = false;
    private boolean phase2Triggered = false;
    private double arenaShapeCooldown = 4.0;
    private double gildedDoublesTimer = 0.0;
    private double safeShadowWorldX = 520.0;
    private double shadowCueTimer = 0.0;
    private PlayerClass observedClass = PlayerClass.KNIGHT;
    private int dashCombosLeft = 0;
    private double dashSubTimer = 0;
    private double parryStunTimer = 0;
    private boolean defeatedKneeling = false;

    public CourtyardBossEnemy(SpriteManager sprites, Renderer renderer, double x, double y) {
        super(sprites, x, y, 50, 58, 2900, 28, 280);
        this.renderer = renderer;
        this.safeShadowWorldX = x - 110.0;
    }

    @Override
    public String getBossBarTitle() { return BOSS_NAME + (phase2Triggered ? " [ENRAGED]" : ""); }

    @Override
    public String getIntroDialogueEventId() { return "S7_BOSS_INTRO"; }

    @Override
    public String getEnrageDialogueEventId() { return "S7_BOSS_ENRAGE"; }

    @Override
    public boolean isParryableAttack() { return attackPattern == 1; }

    @Override
    public void stunFromParry() {
        boolean knightBonus = (observedClass == PlayerClass.KNIGHT);
        attackPattern = 0;
        dashCombosLeft = 0;
        classPunishWindow = true;
        stateTimer = knightBonus ? 2.00 : 1.65;
        parryStunTimer = knightBonus ? 1.55 : 1.25;
        vx = (facingRight ? -1 : 1) * 195.0;
        hitFlashTimer = 0.25;
        if (knightBonus) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.KNIGHT));
        }
    }

    public String getClassReactionQuoteFor(PlayerClass cls) {
        if (cls == null) return null;
        switch (cls) {
            case KNIGHT:
                return "You still believe a guardian should protect the living. I have guarded only the memory of them.";
            case MERCENARY:
                return "You are not impressed by gold or ceremony. Perhaps you see the cost hidden beneath the shine.";
            case SCHOLAR:
                return "You see the flaw in the memory. I was ordered to preserve every detail, but no one asked whether the memory was true.";
            case ROGUE:
                return "You pass through the illusion as though it were a locked room. I have been trapped here by a door that was never real.";
            case RANGER:
                return "You trust the shadow more than the light. Wise. Even a perfect garden must obey the sun.";
            default:
                return null;
        }
    }

    public void setDefeatedKneeling(boolean kneeling) {
        this.defeatedKneeling = kneeling;
        this.gildedDoublesTimer = 0.0;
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
        if (gildedDoublesTimer > 0) gildedDoublesTimer = Math.max(0, gildedDoublesTimer - dt);
        if (shadowCueTimer > 0) shadowCueTimer = Math.max(0, shadowCueTimer - dt);

        if (player != null) {
            observedClass = player.getPlayerClass();
            lastAttackerClass = observedClass;
        }

        double dx = player.getCenterX() - getCenterX();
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

        if (observedClass == PlayerClass.KNIGHT && player.getHolyShieldHits() > 0 && attackPattern == 3) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.KNIGHT));
        }
        if (observedClass == PlayerClass.ROGUE && gildedDoublesTimer > 0 && player.isDashing()) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.ROGUE));
        }

        if (!summon75Triggered && health <= (maxHealth * 3) / 4) {
            summon75Triggered = true;
            if (roomRef != null) {
                roomRef.spawnBossSummonWave(getCenterX(), 2);
                roomRef.spawnBossArenaPlatform(player.getCenterX(), y - 68, 126, 0);
            }
        }

        if (!phase2Triggered && health <= maxHealth / 2) {
            phase2Triggered = true;
            SoundManager.play(SoundManager.Sound.BOSS_ROAR);
            renderer.addShake(0.60, 7);
            for (int i = 0; i < 14; i++) {
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
            }
            if (roomRef != null) {
                roomRef.spawnBossSummonWave(getCenterX(), 2);
                roomRef.spawnBossArenaWall((getCenterX() + player.getCenterX()) * 0.5, 0);
                roomRef.spawnBossFloorHazard(player.getCenterX(), 200, 0.48, 0.45, 24);
            }
        }

        arenaShapeCooldown -= dt;
        if (arenaShapeCooldown <= 0 && roomRef != null) {
            arenaShapeCooldown = phase2Triggered ? 4.4 : 6.0;
            roomRef.spawnBossArenaWall(player.getCenterX() + (facingRight ? 110 : -110), 0);
            roomRef.spawnBossArenaPlatform((getCenterX() + player.getCenterX()) * 0.5, y - 70, 124, 0);
        }

        double cd = phase2Triggered ? 0.52 : 0.82;
        if (attackPattern == 0) {
            currentAnimFrame = ((int) animTimer) % 2;
            vx = (facingRight ? 1 : -1) * (phase2Triggered ? 168.0 : 124.0);
            if (classPunishWindow && hitFlashTimer > 0 && observedClass == PlayerClass.MERCENARY) {
                triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.MERCENARY));
            }
            if (stateTimer <= 0) {
                classPunishWindow = false;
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
                    shadowCueTimer = (observedClass == PlayerClass.RANGER) ? 1.15 : 0.70;
                    safeShadowWorldX = getCenterX() + (facingRight ? -130 : 130);
                    if (observedClass == PlayerClass.RANGER) {
                        triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.RANGER));
                    }
                    SoundManager.play(SoundManager.Sound.JUMP);
                } else if (attackPattern == 3) {
                    stateTimer = 1.2;
                    currentAnimFrame = 3;
                    SoundManager.play(SoundManager.Sound.BOSS_ROAR);
                } else {
                    stateTimer = 1.15;
                    currentAnimFrame = 3;
                    gildedDoublesTimer = 1.25;
                    if (observedClass == PlayerClass.SCHOLAR) {
                        triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.SCHOLAR));
                    }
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
                vx = (facingRight ? 1 : -1) * 345.0;
                SoundManager.play(SoundManager.Sound.SLASH);
                particles.add(Particle.createSlash(sprites, getCenterX() + (facingRight ? 48 : -48),
                        getCenterY(), facingRight ? 0 : Math.PI, 1.45));
            }
            if (stateTimer <= 0 && dashCombosLeft <= 0) {
                attackPattern = 0;
                classPunishWindow = true;
                stateTimer = cd;
            }
        } else if (attackPattern == 2) {
            if (onGround && vy >= 0) {
                currentAnimFrame = 3;
                renderer.addShake(0.45, 6);
                SoundManager.play(SoundManager.Sound.EXPLOSION);
                particles.add(Particle.createShockwave(sprites, getCenterX() + 30, y + height - 8, 390));
                particles.add(Particle.createShockwave(sprites, getCenterX() - 30, y + height - 8, -390));
                if (roomRef != null) {
                    roomRef.spawnBossFloorHazard(player.getCenterX(), phase2Triggered ? 200 : 155, 0.48, 0.45, 24);
                }
                for (int i = 0; i < 6; i++) {
                    double ang = -Math.PI * 0.85 + (Math.PI * 0.70) * (i / 5.0);
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), ang, 285.0,
                            Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 18));
                }
                attackPattern = 0;
                classPunishWindow = true;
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
                classPunishWindow = true;
                stateTimer = cd;
            }
        } else {
            vx *= 0.82;
            if (stateTimer <= 0) {
                attackPattern = 0;
                classPunishWindow = true;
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
            g.setColor(new Color(250, 210, 120, 65));
            g.fillOval(rx - 4, ry + 16, 58, 42);
            drawSpriteWithFlash(g, frames[3], rx - 7, ry + 8, 64, 50, !facingRight);
            return;
        }
        if (phase2Triggered) {
            drawBossEnrageAura(g, rx, ry, new Color(0xfabc2a));
            // Fading Paradise stone cracks beneath Aureon's illusion
            g.setColor(COL_PARADISE_CRK);
            g.fillRect(rx - 40, ry + height - 2, width + 80, 4);
        }
        if (shadowCueTimer > 0 && observedClass == PlayerClass.RANGER) {
            int sx = (int) Math.round(safeShadowWorldX - camX);
            g.setColor(COL_LIGHT_SAFE);
            g.fillRect(sx - 56, ry + height - 8, 112, 8);
        }
        if (gildedDoublesTimer > 0) {
            g.setColor(COL_DOUBLE_GOLD);
            g.fillOval(rx - 96, ry + 4, 48, 52);
            g.fillOval(rx + width + 48, ry + 4, 48, 52);
            if (observedClass == PlayerClass.SCHOLAR) {
                g.setColor(COL_SCHOLAR_TELL);
                g.drawOval(rx - 4, ry - 4, width + 8, height + 8);
            }
        }
        int f = Math.min(frames.length - 1, Math.max(0, currentAnimFrame));
        drawSpriteWithFlash(g, frames[f], rx - 7, ry - 6, 64, 64, !facingRight);
    }
}
