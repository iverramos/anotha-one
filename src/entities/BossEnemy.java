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
 * Archetype: Tactical Fortress Commander (Zero summoned platforms!).
 * Mechanics:
 *  1) Phalanx Bulwark Guard: blocks frontal ground hits; back/aerial/coin ricochets bypass.
 *  2) Plant the Hollow Standard: deploys a destructible War-Standard Banner boosting march &
 *     calling horizontal disciplined javelin volleys (destroy banner for a stagger!).
 *  3) Parriable Vanguard Halberd Advance & 50% Legion-Breaker 3-Hit Rush.
 *  4) Environmental cover: raises stone breastwork barricade walls at 75% & 50% HP.
 */
public final class BossEnemy extends Enemy {
    public static final String BOSS_NAME = "Garran, the Hollow Standard";

    private static final Color COL_GUARD_GOLD  = new Color(250, 188, 42, 185);
    private static final Color COL_GUARD_FILL  = new Color(250, 188, 42, 42);
    private static final Color COL_SAFE_LANE   = new Color(98, 219, 88, 95);
    private static final Color COL_WARN_LANE   = new Color(227, 48, 66, 95);
    private static final Color COL_WIND_CUE    = new Color(150, 242, 255, 165);
    private static final Color COL_BANNER_RING = new Color(250, 188, 42, 65);
    private static final Color COL_BANNER_GOLD = new Color(0xfabc2a);
    private static final Color COL_BANNER_RED  = new Color(0xc72838);
    private static final BasicStroke STROKE_2  = new BasicStroke(2f);

    private double stateTimer;
    private int attackPattern = 0; // 0: Shield March, 1: Vanguard Advance (Parriable), 2: Shield Slam Shockwave, 3: Plant Standard + Javelin Volley, 4: Aimed Halberd Throw
    private int nextPatternCycle = 1;
    private boolean wall75Triggered;
    private boolean phase2Triggered;

    private double standardGuardTimer = 0.0;
    private double safeCueTimer = 0.0;
    private double standardPlantedTimer = 0.0;
    private double standardWorldX = 0.0;
    private double standardWorldY = 0.0;
    private int standardHp = 0;
    private double javelinCooldown = 0.0;

    private PlayerClass observedClass = PlayerClass.KNIGHT;
    private final Renderer renderer;
    private int currentAnimFrame = 0;
    private int comboLeft = 0;
    private double comboSubTimer = 0.0;
    private double parryStunTimer = 0;

    public BossEnemy(SpriteManager sprites, Renderer renderer, double x, double y) {
        super(sprites, x, y, 48, 56, 950, 22, 100);
        this.renderer = renderer;
        this.stateTimer = 1.15;
    }

    @Override
    public String getBossBarTitle() { return BOSS_NAME + (phase2Triggered ? " [LAST FORMATION]" : ""); }

    @Override
    public String getIntroDialogueEventId() { return "S1_BOSS_INTRO"; }

    @Override
    public String getEnrageDialogueEventId() { return "S1_BOSS_ENRAGE"; }

    @Override
    public String getDefeatDialogueEventId() { return "S1_BOSS_DEFEATED"; }

    @Override
    public boolean isParryableAttack() { return attackPattern == 1; }

    @Override
    public boolean blocksFrontalHit(double attackerX, double attackerY) {
        if (standardGuardTimer <= 0 || parryStunTimer > 0) return false;
        if (attackerY < y - 10) return false; // aerial plunge bypasses shield top
        return facingRight ? (attackerX >= getCenterX()) : (attackerX <= getCenterX());
    }

    @Override
    public void stunFromParry() {
        boolean knightBonus = (observedClass == PlayerClass.KNIGHT);
        attackPattern = 0;
        comboLeft = 0;
        standardGuardTimer = 0.0;
        classPunishWindow = true;
        stateTimer = knightBonus ? 2.05 : 1.65;
        parryStunTimer = knightBonus ? 1.55 : 1.15;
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
        animTimer += dt * 4.5;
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

        // Update destructible War-Standard Banner (takes damage from player strikes/bolts)
        if (standardPlantedTimer > 0) {
            standardPlantedTimer -= dt;
            updateWarStandard(dt, player, projectiles, particles);
        }

        if (parryStunTimer > 0) {
            parryStunTimer -= dt;
            vx *= 0.88;
            currentAnimFrame = 7; // Stagger pose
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

        if (observedClass == PlayerClass.RANGER && dist > 175 && attackPattern == 1) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.RANGER));
        }
        if (observedClass == PlayerClass.KNIGHT && player.getHolyShieldHits() > 0 && dist < 140 && attackPattern == 1) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.KNIGHT));
        }

        // 75% HP Battlefield Cover: Raises ruined stone barricade wall (0 platforms!)
        if (!wall75Triggered && health <= (maxHealth * 3) / 4) {
            wall75Triggered = true;
            if (roomRef != null) {
                roomRef.spawnBossArenaWall(getCenterX() + (facingRight ? 105 : -105), 0);
            }
        }

        // Phase 2 Enrage at <= 50% HP ("Last Formation"): 1 barricade + 1 final soldier squad rally
        if (!phase2Triggered && health <= maxHealth / 2) {
            phase2Triggered = true;
            SoundManager.play(SoundManager.Sound.BOSS_ROAR);
            renderer.addShake(0.55, 7);
            for (int i = 0; i < 10; i++) {
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
            }
            if (roomRef != null) {
                roomRef.spawnBossArenaWall((getCenterX() + player.getCenterX()) * 0.5, 0);
                roomRef.spawnBossSummonWave(getCenterX(), 2);
            }
        }

        double patternCooldown = phase2Triggered ? 0.58 : 0.90;
        double bannerBuff = (standardPlantedTimer > 0) ? 1.25 : 1.0;

        if (attackPattern == 0) {
            currentAnimFrame = (standardGuardTimer > 0) ? (2 + ((int) animTimer) % 2) : (((int) animTimer) % 2);
            double speed = ((standardGuardTimer > 0) ? 68.0 : (phase2Triggered ? 156.0 : 114.0)) * bannerBuff;
            vx = (facingRight ? 1 : -1) * speed;

            if (stateTimer <= 0.42 && stateTimer > 0.05 && (observedClass == PlayerClass.SCHOLAR || observedClass == PlayerClass.RANGER)) {
                safeCueTimer = 0.45;
            }
            if (classPunishWindow && hitFlashTimer > 0 && observedClass == PlayerClass.MERCENARY) {
                triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.MERCENARY));
            }

            if (stateTimer <= 0) {
                classPunishWindow = false;
                attackPattern = nextPatternCycle;
                nextPatternCycle = (nextPatternCycle % 4) + 1;
                if (attackPattern == 3 && standardPlantedTimer > 1.5) {
                    attackPattern = 1; // don't replant if banner already up
                }

                if (attackPattern == 1) {
                    // Vanguard Halberd Advance (Parriable, 3-hit Legion Breaker in Phase 2)
                    comboLeft = phase2Triggered ? 3 : 1;
                    comboSubTimer = 0.0;
                    stateTimer = phase2Triggered ? 1.35 : 0.95;
                    safeCueTimer = (observedClass == PlayerClass.SCHOLAR || observedClass == PlayerClass.RANGER) ? 1.15 : 0.72;
                    currentAnimFrame = 4;
                    SoundManager.play(SoundManager.Sound.SLASH);
                    particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
                    if (observedClass == PlayerClass.SCHOLAR) {
                        triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.SCHOLAR));
                    }
                } else if (attackPattern == 2) {
                    // Earth-Shaker Shield Slam (direct physical shockwave on landing, no radial fireballs)
                    stateTimer = 1.45;
                    vy = -510;
                    vx = (facingRight ? 1 : -1) * (phase2Triggered ? 240 : 200);
                    onGround = false;
                    currentAnimFrame = 4;
                    SoundManager.play(SoundManager.Sound.JUMP);
                } else if (attackPattern == 3) {
                    // Signature Ability: Plant the Hollow Standard Banner!
                    stateTimer = 0.85;
                    currentAnimFrame = 6;
                    standardPlantedTimer = 9.0;
                    standardWorldX = getCenterX() + (facingRight ? 36 : -36);
                    standardWorldY = y + height;
                    standardHp = 85;
                    javelinCooldown = 1.35;
                    SoundManager.play(SoundManager.Sound.BOSS_ROAR);
                    particles.add(Particle.createImpact(sprites, standardWorldX, standardWorldY - 24, Particle.Type.SPARK));
                } else {
                    // Disciplined Spear-Javelin Throw
                    stateTimer = 0.82;
                    currentAnimFrame = 5;
                    double aim = Math.atan2(dy, dx);
                    int spears = phase2Triggered ? 3 : 2;
                    for (int i = 0; i < spears; i++) {
                        double off = (i - (spears - 1) * 0.5) * 0.14;
                        projectiles.add(new Projectile(sprites, getCenterX(), getCenterY() - 6, aim + off, 345.0,
                                Projectile.Type.FEATHER, Projectile.Owner.ENEMY, 15));
                    }
                    SoundManager.play(SoundManager.Sound.SLASH);
                }
            }
        } else if (attackPattern == 1) {
            comboSubTimer -= dt;
            if (comboSubTimer <= 0 && comboLeft > 0) {
                comboLeft--;
                comboSubTimer = 0.34;
                facingRight = dx >= 0;
                currentAnimFrame = 5;
                vx = (facingRight ? 1 : -1) * (phase2Triggered ? 375.0 : 325.0) * bannerBuff;
                SoundManager.play(SoundManager.Sound.SLASH);
                particles.add(Particle.createSlash(sprites, getCenterX() + (facingRight ? 46 : -46),
                        getCenterY(), facingRight ? 0 : Math.PI, 1.35));
            }
            if (stateTimer <= 0 && comboLeft <= 0) {
                attackPattern = 0;
                classPunishWindow = true;
                standardGuardTimer = 0.90; // braces shield forward, back remains open
                stateTimer = patternCooldown;
            }
        } else if (attackPattern == 2) {
            if (onGround && vy >= 0) {
                currentAnimFrame = 5;
                renderer.addShake(0.45, 6);
                SoundManager.play(SoundManager.Sound.EXPLOSION);
                particles.add(Particle.createShockwave(sprites, getCenterX() + 30, y + height - 6, 360));
                particles.add(Particle.createShockwave(sprites, getCenterX() - 30, y + height - 6, -360));
                if (roomRef != null) {
                    roomRef.spawnBossFloorHazard(getCenterX(), phase2Triggered ? 185 : 140, 0.42, 0.45, 18);
                }
                attackPattern = 0;
                classPunishWindow = true;
                standardGuardTimer = 0.55;
                stateTimer = patternCooldown;
            }
        } else if (attackPattern == 3) {
            vx = 0;
            currentAnimFrame = 6;
            if (stateTimer <= 0) {
                attackPattern = 0;
                classPunishWindow = true;
                stateTimer = patternCooldown;
            }
        } else {
            vx *= 0.78;
            currentAnimFrame = 5;
            if (stateTimer <= 0) {
                attackPattern = 0;
                classPunishWindow = true;
                stateTimer = patternCooldown;
            }
        }
    }

    private void updateWarStandard(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        if (standardHp <= 0) {
            standardPlantedTimer = 0;
            return;
        }
        // Disciplined horizontal spear volley while banner stands
        javelinCooldown -= dt;
        if (javelinCooldown <= 0 && player != null) {
            javelinCooldown = phase2Triggered ? 2.25 : 2.95;
            double fireX = standardWorldX;
            double fireY = standardWorldY - 26;
            double dirAngle = (player.getCenterX() >= fireX) ? 0.0 : Math.PI;
            projectiles.add(new Projectile(sprites, fireX, fireY, dirAngle, 310.0,
                    Projectile.Type.FEATHER, Projectile.Owner.ENEMY, 13));
            SoundManager.play(SoundManager.Sound.BOW_SHOOT);
        }

        // Player can smash the planted War-Standard Banner to stagger Garran!
        if (player != null && player.consumeAttackPulseNear(standardWorldX, standardWorldY - 26, 62)) {
            standardHp -= 45;
            particles.add(Particle.createImpact(sprites, standardWorldX, standardWorldY - 28, Particle.Type.SPARK));
        }
        for (int i = 0; i < projectiles.size(); i++) {
            Projectile pr = projectiles.get(i);
            if (pr.getOwner() == Projectile.Owner.PLAYER
                    && Math.abs(pr.getX() - standardWorldX) < 22
                    && Math.abs(pr.getY() - (standardWorldY - 28)) < 36) {
                standardHp -= Math.max(20, pr.getDamage());
                particles.add(Particle.createImpact(sprites, standardWorldX, standardWorldY - 28, Particle.Type.SPARK));
            }
        }
        if (standardHp <= 0) {
            standardPlantedTimer = 0.0;
            parryStunTimer = 1.10; // Shattering his standard briefly breaks his morale!
            standardGuardTimer = 0.0;
            classPunishWindow = true;
            SoundManager.play(SoundManager.Sound.PARRY_CLANG);
            if (renderer != null) renderer.addShake(0.35, 5);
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

        // Planted Destructible War-Standard Banner + Command Ring
        if (standardPlantedTimer > 0 && standardHp > 0) {
            int bx = (int) Math.round(standardWorldX - camX);
            int by = (int) Math.round(standardWorldY - camY);
            g.setColor(COL_BANNER_RING);
            g.fillOval(bx - 64, by - 10, 128, 16);
            g.setColor(new Color(0x5c381c));
            g.fillRect(bx - 2, by - 58, 4, 58);
            g.setColor(COL_BANNER_RED);
            g.fillRect(bx + 2, by - 56, 22, 18);
            g.setColor(COL_BANNER_GOLD);
            g.drawRect(bx + 2, by - 56, 22, 18);
            g.fillRect(bx - 12, by - 64, Math.max(2, (int) Math.round(24 * (standardHp / 85.0))), 3);
        }

        if (phase2Triggered) {
            drawBossEnrageAura(g, rx, ry, new Color(0xff5238));
        }
        if (safeCueTimer > 0) {
            int dir = facingRight ? 1 : -1;
            int laneX = rx + (dir > 0 ? width : -128);
            g.setColor(COL_WARN_LANE);
            g.fillRect(laneX, ry + height - 10, 128, 10);
            if (observedClass == PlayerClass.SCHOLAR || observedClass == PlayerClass.RANGER) {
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
