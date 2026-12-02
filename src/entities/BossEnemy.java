package entities;

import audio.SoundManager;
import combat.PlayerClass;
import combat.Weapon;
import rendering.Renderer;
import rendering.SpriteManager;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Stage 1-5 Boss: "Garran, the Hollow Standard"
 * Identity: Formation, Standard Guard, Vanguard Advance, and Last Formation lane standards.
 * Reacts fairly and optionally to all 5 playable classes without mandating any build.
 */
public final class BossEnemy extends Enemy {
    public static final String BOSS_NAME = "Garran, the Hollow Standard";

    private static final Color COL_GUARD_GOLD  = new Color(250, 188, 42, 185);
    private static final Color COL_GUARD_FILL  = new Color(250, 188, 42, 42);
    private static final Color COL_SAFE_LANE   = new Color(98, 219, 88, 95);
    private static final Color COL_WARN_LANE   = new Color(227, 48, 66, 95);
    private static final Color COL_WIND_CUE    = new Color(150, 242, 255, 165);
    private static final Color COL_SPECTRAL    = new Color(190, 210, 255, 130);
    private static final BasicStroke STROKE_2  = new BasicStroke(2f);

    private double stateTimer;
    private int attackPattern = 0; // 0: Stalk/Standard Guard, 1: Vanguard Advance (Parriable), 2: Leap Slam, 3: Hellfire Ring, 4: Aimed Burst
    private boolean summon75Triggered;
    private boolean phase2Triggered;
    private double arenaShapeCooldown = 4.2;
    private double standardGuardTimer = 0.0;
    private double safeCueTimer = 0.0;
    private PlayerClass observedClass = PlayerClass.KNIGHT;
    private final Renderer renderer;
    private int currentAnimFrame = 0;
    private int burstShotsLeft = 0;
    private double burstTimer = 0;
    private double parryStunTimer = 0;

    public BossEnemy(SpriteManager sprites, Renderer renderer, double x, double y) {
        super(sprites, x, y, 48, 56, 950, 22, 100);
        this.renderer = renderer;
        this.stateTimer = 1.15;
    }

    @Override
    public String getBossBarTitle() { return BOSS_NAME + (phase2Triggered ? " [ENRAGED]" : ""); }

    @Override
    public String getIntroDialogueEventId() { return "S1_BOSS_INTRO"; }

    @Override
    public String getEnrageDialogueEventId() { return "S1_BOSS_ENRAGE"; }

    @Override
    public boolean isParryableAttack() { return attackPattern == 1; }

    @Override
    public boolean blocksFrontalHit(double attackerX, double attackerY) {
        if (standardGuardTimer <= 0 || parryStunTimer > 0) return false;
        boolean attackerInFront = facingRight ? (attackerX >= getCenterX()) : (attackerX <= getCenterX());
        return attackerInFront;
    }

    @Override
    public void stunFromParry() {
        boolean knightBonus = (observedClass == PlayerClass.KNIGHT);
        attackPattern = 0;
        standardGuardTimer = 0.0;
        classPunishWindow = true;
        stateTimer = knightBonus ? 2.05 : 1.65;
        parryStunTimer = knightBonus ? 1.50 : 1.10;
        vx = (facingRight ? -1 : 1) * 180.0;
        hitFlashTimer = 0.25;
        if (knightBonus) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.KNIGHT));
        }
    }

    public String getClassReactionQuoteFor(PlayerClass cls) {
        if (cls == null) return null;
        switch (cls) {
            case KNIGHT:
                return "You know the weight of a shield. Then you know why I cannot lower mine.";
            case MERCENARY:
                return "No oath binds your blade. Yet you know exactly when to strike. Perhaps that is its own kind of discipline.";
            case SCHOLAR:
                return "You read the formation marks... The old manuals survived, then. I thought the kingdom had forgotten them.";
            case ROGUE:
                return "You refuse to meet the standard head-on. A clever choice. My soldiers would have called it dishonorable.";
            case RANGER:
                return "You watch the field, not just your enemy. A good scout would have made you proud.";
            default:
                return null;
        }
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        animTimer += dt * 4.0;
        stateTimer -= dt;
        if (standardGuardTimer > 0) standardGuardTimer = Math.max(0, standardGuardTimer - dt);
        if (safeCueTimer > 0) safeCueTimer = Math.max(0, safeCueTimer - dt);

        if (player != null) {
            observedClass = player.getPlayerClass();
            lastAttackerClass = observedClass;
        }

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

        // Rogue flanking behind Standard Guard breaks formation guard smoothly
        if (standardGuardTimer > 0 && observedClass == PlayerClass.ROGUE) {
            boolean playerBehind = facingRight ? (player.getCenterX() < getCenterX() - 14) : (player.getCenterX() > getCenterX() + 14);
            if (playerBehind && (player.isDashing() || dist < 120)) {
                standardGuardTimer = 0.0;
                classPunishWindow = true;
                triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.ROGUE));
            }
        }

        // Ranger spacing awareness + early cue reaction
        if (observedClass == PlayerClass.RANGER && dist > 175 && attackPattern == 1) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.RANGER));
        }
        // Knight Holy Shield recognition
        if (observedClass == PlayerClass.KNIGHT && player.getHolyShieldHits() > 0 && dist < 140 && attackPattern == 1) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.KNIGHT));
        }

        // 75% HP Minion Summon Threshold
        if (!summon75Triggered && health <= (maxHealth * 3) / 4) {
            summon75Triggered = true;
            if (roomRef != null) {
                roomRef.spawnBossSummonWave(getCenterX(), 2);
                roomRef.spawnBossArenaPlatform(getCenterX() + (facingRight ? -130 : 130), y - 54, 110, 0);
            }
        }

        // Phase 2 Enrage visuals/summon at <= 50% HP (shared 50% dialogue crossing also fires from Enemy.takeDamage)
        if (!phase2Triggered && health <= maxHealth / 2) {
            phase2Triggered = true;
            SoundManager.play(SoundManager.Sound.BOSS_ROAR);
            renderer.addShake(0.55, 7);
            for (int i = 0; i < 10; i++) {
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.FIRE));
            }
            if (roomRef != null) {
                roomRef.spawnBossSummonWave(getCenterX(), 2);
                roomRef.spawnBossArenaWall((getCenterX() + player.getCenterX()) * 0.5, 0);
                roomRef.spawnBossArenaPlatform(player.getCenterX(), y - 62, 120, 0);
            }
        }

        arenaShapeCooldown -= dt;
        if (arenaShapeCooldown <= 0 && roomRef != null) {
            arenaShapeCooldown = phase2Triggered ? 5.2 : 7.0;
            roomRef.spawnBossArenaWall(player.getCenterX() + (facingRight ? 115 : -115), 0);
            roomRef.spawnBossArenaPlatform((getCenterX() + player.getCenterX()) * 0.5, y - 58, 116, 0);
        }

        double patternCooldown = phase2Triggered ? 0.62 : 0.95;

        if (attackPattern == 0) {
            currentAnimFrame = ((int) animTimer) % 2;
            double speed = (standardGuardTimer > 0) ? 58.0 : (phase2Triggered ? 152.0 : 112.0);
            vx = (facingRight ? 1 : -1) * speed;

            // Brief earlier formation lane visual cue for Scholar / Ranger before Vanguard Advance
            if (stateTimer <= 0.42 && stateTimer > 0.05 && (observedClass == PlayerClass.SCHOLAR || observedClass == PlayerClass.RANGER)) {
                safeCueTimer = 0.45;
            }
            if (classPunishWindow && hitFlashTimer > 0 && observedClass == PlayerClass.MERCENARY) {
                triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.MERCENARY));
            }

            if (stateTimer <= 0) {
                classPunishWindow = false;
                attackPattern = (int) (Math.random() * 4) + 1;

                if (attackPattern == 1) {
                    // Vanguard Advance (Parriable, earlier safe lane cue for Scholar/Ranger)
                    stateTimer = phase2Triggered ? 0.84 : 1.00;
                    safeCueTimer = (observedClass == PlayerClass.SCHOLAR || observedClass == PlayerClass.RANGER) ? 1.15 : 0.70;
                    currentAnimFrame = 2;
                    SoundManager.play(SoundManager.Sound.SLASH);
                    particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
                    if (observedClass == PlayerClass.SCHOLAR) {
                        triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.SCHOLAR));
                    }
                } else if (attackPattern == 2) {
                    stateTimer = 1.35;
                    vy = -500;
                    vx = (facingRight ? 1 : -1) * (phase2Triggered ? 230 : 195);
                    onGround = false;
                    currentAnimFrame = 2;
                    SoundManager.play(SoundManager.Sound.JUMP);
                } else if (attackPattern == 3) {
                    stateTimer = 0.95;
                    currentAnimFrame = 3;
                    SoundManager.play(SoundManager.Sound.BOSS_ROAR);
                } else if (attackPattern == 4) {
                    stateTimer = 0.95;
                    currentAnimFrame = 3;
                    burstShotsLeft = phase2Triggered ? 5 : 3;
                    burstTimer = 0.10;
                    SoundManager.play(SoundManager.Sound.MAGIC_CAST);
                }
            }
        } else if (attackPattern == 1) {
            currentAnimFrame = 2;
            vx = (facingRight ? 1 : -1) * (phase2Triggered ? 375.0 : 325.0);
            if (stateTimer <= 0.35 && stateTimer > 0.1) {
                currentAnimFrame = 3;
                particles.add(Particle.createSlash(sprites, getCenterX() + (facingRight ? 48 : -48),
                        getCenterY(), facingRight ? 0 : Math.PI));
            }
            if (stateTimer <= 0) {
                attackPattern = 0;
                classPunishWindow = true;
                standardGuardTimer = 0.65; // braces behind standard briefly while leaving back open
                stateTimer = patternCooldown;
            }
        } else if (attackPattern == 2) {
            if (onGround && vy >= 0) {
                currentAnimFrame = 3;
                renderer.addShake(0.45, 6);
                SoundManager.play(SoundManager.Sound.EXPLOSION);
                particles.add(Particle.createShockwave(sprites, getCenterX() + 30, y + height - 6, 360));
                particles.add(Particle.createShockwave(sprites, getCenterX() - 30, y + height - 6, -360));
                if (roomRef != null) {
                    roomRef.spawnBossFloorHazard(player.getCenterX(), phase2Triggered ? 180 : 140, 0.55, 0.45, 18);
                }
                for (int i = 0; i < (phase2Triggered ? 5 : 3); i++) {
                    double angle = -Math.PI / 5 - (Math.PI * 3 / 5) * (i / (double) Math.max(1, (phase2Triggered ? 4 : 2)));
                    projectiles.add(new Projectile(sprites, getCenterX(), y + height - 12, angle, 275.0,
                            Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 15));
                }
                attackPattern = 0;
                classPunishWindow = true;
                stateTimer = patternCooldown;
            }
        } else if (attackPattern == 3) {
            currentAnimFrame = 3;
            vx = 0;
            if (stateTimer <= 0.52 && stateTimer > 0.36) {
                int bullets = phase2Triggered ? 18 : 12;
                for (int i = 0; i < bullets; i++) {
                    double angle = (Math.PI * 2 / bullets) * i;
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), angle, phase2Triggered ? 275.0 : 245.0,
                            Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 16));
                }
            }
            if (stateTimer <= 0) {
                attackPattern = 0;
                classPunishWindow = true;
                stateTimer = patternCooldown;
            }
        } else if (attackPattern == 4) {
            vx = 0;
            currentAnimFrame = 3;
            burstTimer -= dt;
            if (burstTimer <= 0 && burstShotsLeft > 0) {
                burstTimer = phase2Triggered ? 0.14 : 0.18;
                burstShotsLeft--;
                double angle = Math.atan2(dy, dx);
                projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), angle, phase2Triggered ? 310.0 : 280.0,
                        Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 14));
                if (phase2Triggered) {
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), angle + 0.14, 290.0,
                            Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 13));
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), angle - 0.14, 290.0,
                            Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 13));
                }
                SoundManager.play(SoundManager.Sound.MAGIC_CAST);
            }
            if (stateTimer <= 0) {
                attackPattern = 0;
                classPunishWindow = true;
                stateTimer = patternCooldown;
            }
        }
    }

    @Override
    public List<Pickup> spawnDeathLoot() {
        List<Pickup> loot = new ArrayList<>();
        SoundManager.play(SoundManager.Sound.BOSS_ROAR);
        SoundManager.play(SoundManager.Sound.EXPLOSION);
        renderer.addShake(0.8, 8);

        for (int i = 0; i < 24; i++) {
            loot.add(Pickup.createCoin(sprites, x + (i % 6) * 8, y + 16, 5));
        }
        loot.add(Pickup.createHeart(sprites, x + 16, y, 40));
        loot.add(Pickup.createHeart(sprites, x + 36, y, 40));

        Weapon legendary = (Math.random() < 0.5) ? Weapon.createGreatsword() : Weapon.createFireStaff();
        loot.add(Pickup.createWeapon(sprites, x + 24, y - 12, legendary));
        loot.add(Pickup.createConsumable(sprites, x + 10, y - 12, combat.Consumable.randomDrop()));
        return loot;
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);

        // Spectral Vanguard Standards & Safe/Attack Lane Telegraph Cues
        if (phase2Triggered) {
            drawBossEnrageAura(g, rx, ry, new Color(0xff5238));
            g.setColor(COL_SPECTRAL);
            for (int off : new int[]{-74, 0, 74}) {
                int sx = rx + width / 2 + off;
                g.fillRect(sx - 2, ry - 18, 4, 28);
                g.fillRect(sx - 6, ry - 18, 12, 9);
            }
        }
        if (safeCueTimer > 0) {
            int dir = facingRight ? 1 : -1;
            int laneX = rx + (dir > 0 ? width : -128);
            g.setColor(COL_WARN_LANE);
            g.fillRect(laneX, ry + height - 10, 128, 10);
            if (observedClass == PlayerClass.SCHOLAR || observedClass == PlayerClass.RANGER) {
                // Safe counter/leap cue opposite the Vanguard Advance lane
                int safeX = rx + (dir > 0 ? -92 : width + 24);
                g.setColor(COL_SAFE_LANE);
                g.fillRect(safeX, ry + height - 10, 68, 10);
                g.setColor(COL_WIND_CUE);
                g.drawRect(safeX, ry + height - 10, 68, 10);
            }
        }
        if (standardGuardTimer > 0 && parryStunTimer <= 0) {
            int gx = facingRight ? (rx + width - 4) : (rx - 10);
            Stroke oldS = g.getStroke();
            g.setStroke(STROKE_2);
            g.setColor(COL_GUARD_FILL);
            g.fillRect(gx, ry + 4, 14, height - 8);
            g.setColor(COL_GUARD_GOLD);
            g.drawRect(gx, ry + 4, 14, height - 8);
            g.setStroke(oldS);
        }

        BufferedImage[] frames = sprites.sprite("boss_belial");
        int f = Math.min(frames.length - 1, Math.max(0, currentAnimFrame));
        drawSpriteWithFlash(g, frames[f], rx - 8, ry - 8, 64, 64, !facingRight);
    }
}
