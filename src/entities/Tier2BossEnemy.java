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
 * Stage 3-5 Boss: "Mother Veyra, the Ashen Matriarch"
 * Archetype: Grief-Mist Mystic & Spirit Summoner (Zero summoned platforms, zero walls!).
 * Mechanics:
 *  1) Ashen Veil & Hearth Sanctuary: Envelops the chamber in swirling ash while lighting a warm
 *     amber Hearth Lantern Safe Circle; standing outside the lantern circle applies light ash-burn.
 *  2) Orbiting Cinder-Wisp Choir: 4 spirit flames orbit Veyra and peel off individually on cue.
 *  3) Spectral Blink Scythe Reap (Parriable) & Oakhaven Spirit Summons at 75% & 50% HP.
 */
public final class Tier2BossEnemy extends Enemy {
    public static final String BOSS_NAME = "Mother Veyra, the Ashen Matriarch";

    private static final Color COL_ASH_VEIL     = new Color(46, 38, 56, 82);
    private static final Color COL_HEARTH_SAFE  = new Color(255, 198, 92, 65);
    private static final Color COL_HEARTH_RIM   = new Color(255, 224, 130, 200);
    private static final Color COL_CIRCLE_WARN  = new Color(255, 128, 56, 175);
    private static final Color COL_ECHO_SILH    = new Color(235, 230, 245, 72);
    private static final Color COL_WISP_OUTER   = new Color(173, 71, 240, 180);
    private static final Color COL_WISP_CORE    = new Color(255, 232, 165, 235);
    private static final BasicStroke STROKE_2   = new BasicStroke(2f);

    private double stateTimer = 1.1;
    private int attackPattern = 0; // 0: Mist Float, 1: Spectral Blink Scythe Reap (Parriable), 2: Cinder-Wisp Choir, 3: Ashen Veil Sanctuary, 4: Sorrow Fan
    private int nextCycle = 1;
    private boolean summon75Triggered;
    private boolean phase2Triggered;

    private double ashVeilTimer = 0.0;
    private double ashBurnGrace = 0.0;
    private double ashBurnTick = 0.0;
    private double veilSafeWorldX = 640.0;

    private int orbitingWisps = 0;
    private double wispLaunchTimer = 0.0;
    private double wispOrbitPhase = 0.0;

    private double memoryEchoPhase = 0.0;
    private PlayerClass observedClass = PlayerClass.KNIGHT;
    private final Renderer renderer;
    private int currentAnimFrame = 0;
    private double parryStunTimer = 0;

    public Tier2BossEnemy(SpriteManager sprites, Renderer renderer, double x, double y) {
        super(sprites, x, y, 50, 58, 1550, 26, 150);
        this.renderer = renderer;
        this.veilSafeWorldX = x - 110.0;
    }

    @Override
    public String getBossBarTitle() { return BOSS_NAME + (phase2Triggered ? " [VEIL OF SORROW]" : ""); }

    @Override
    public String getIntroDialogueEventId() { return "S3_BOSS_INTRO"; }

    @Override
    public String getEnrageDialogueEventId() { return "S3_BOSS_ENRAGE"; }

    @Override
    public String getDefeatDialogueEventId() { return "S3_BOSS_DEFEATED"; }

    @Override
    public boolean isParryableAttack() { return attackPattern == 1; }

    @Override
    public void stunFromParry() {
        boolean knightHesitate = (observedClass == PlayerClass.KNIGHT);
        attackPattern = 0;
        classPunishWindow = true;
        stateTimer = knightHesitate ? 2.00 : 1.65;
        parryStunTimer = knightHesitate ? 1.50 : 1.15;
        vx = (facingRight ? -1 : 1) * 190.0;
        hitFlashTimer = 0.25;
        if (knightHesitate) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.KNIGHT));
        }
    }

    public String getClassReactionQuoteFor(PlayerClass cls) {
        if (cls == null) return null;
        switch (cls) {
            case KNIGHT:
                return "You stand between danger and the helpless. I once believed the kingdom would do the same.";
            case MERCENARY:
                return "You count the cost before you strike. I wish the people who ruled this place had done the same.";
            case SCHOLAR:
                return "You can read the village beneath the ruin. Then remember us as we were, not only as we ended.";
            case ROGUE:
                return "You find a way through every closed door. I only wanted one door to open for my people.";
            case RANGER:
                return "You listen to the wind. It carried their voices away, but you still know how to hear it.";
            default:
                return null;
        }
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        animTimer += dt * 4.5;
        memoryEchoPhase += dt;
        wispOrbitPhase += dt * 3.8;
        stateTimer -= dt;

        if (player != null) {
            observedClass = player.getPlayerClass();
            lastAttackerClass = observedClass;
        }

        double dx = player.getCenterX() - getCenterX();
        double dy = player.getCenterY() - getCenterY();
        facingRight = dx > 0;

        if (!onGround) {
            vy += 1250 * dt;
        }

        // Active Ashen Veil & Hearth Sanctuary environmental mechanic
        if (ashVeilTimer > 0) {
            ashVeilTimer = Math.max(0, ashVeilTimer - dt);
            if (ashBurnGrace > 0) ashBurnGrace -= dt;
            if (ashBurnTick > 0) ashBurnTick -= dt;
            if (ashBurnGrace <= 0 && ashBurnTick <= 0 && player != null && !player.isDead()
                    && !player.isInvulnerable() && !utilities.PlaytestCheats.isGodMode()) {
                double distToHearth = Math.abs(player.getCenterX() - veilSafeWorldX);
                if (distToHearth > 106.0) {
                    ashBurnTick = 0.78;
                    player.takeDamage(5);
                    particles.add(Particle.createImpact(sprites, player.getCenterX(), player.getCenterY(), Particle.Type.FIRE));
                }
            }
        }

        // Orbiting Cinder-Wisp Choir staggered launches
        if (orbitingWisps > 0) {
            wispLaunchTimer -= dt;
            if (wispLaunchTimer <= 0 && player != null) {
                orbitingWisps--;
                wispLaunchTimer = phase2Triggered ? 0.34 : 0.48;
                double ang = wispOrbitPhase + orbitingWisps * (Math.PI * 0.5);
                double sx = getCenterX() + Math.cos(ang) * 38.0;
                double sy = getCenterY() - 6 + Math.sin(ang) * 28.0;
                double aim = Math.atan2(player.getCenterY() - sy, player.getCenterX() - sx);
                projectiles.add(new Projectile(sprites, sx, sy, aim, 255.0,
                        Projectile.Type.ARCANE_SIGIL_BOLT, Projectile.Owner.ENEMY, 14, false, 0.0));
                SoundManager.play(SoundManager.Sound.MAGIC_CAST);
            }
        }

        if (parryStunTimer > 0) {
            parryStunTimer -= dt;
            vx *= 0.88;
            currentAnimFrame = 7;
            return;
        }

        if (observedClass == PlayerClass.KNIGHT && player.getHolyShieldHits() > 0 && ashVeilTimer > 0) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.KNIGHT));
        }
        if (observedClass == PlayerClass.ROGUE && ashVeilTimer > 0 && player.isDashing()) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.ROGUE));
        }
        if (observedClass == PlayerClass.RANGER && ashVeilTimer > 0) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.RANGER));
        }

        // Summoner Boss Identity: calls Oakhaven villager echoes/spirits at 75% & 50% (0 walls, 0 platforms!)
        if (!summon75Triggered && health <= (maxHealth * 3) / 4) {
            summon75Triggered = true;
            ashVeilTimer = 5.0;
            ashBurnGrace = 1.15;
            veilSafeWorldX = (getCenterX() + player.getCenterX()) * 0.5;
            orbitingWisps = 4;
            wispLaunchTimer = 0.60;
            if (roomRef != null) {
                roomRef.spawnBossSummonWave(getCenterX(), 2);
            }
        }

        if (!phase2Triggered && health <= maxHealth / 2) {
            phase2Triggered = true;
            ashVeilTimer = 6.2;
            ashBurnGrace = 1.15;
            veilSafeWorldX = player.getCenterX();
            orbitingWisps = 4;
            wispLaunchTimer = 0.45;
            SoundManager.play(SoundManager.Sound.BOSS_ROAR);
            renderer.addShake(0.6, 7);
            for (int i = 0; i < 12; i++) {
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
            }
            if (roomRef != null) {
                roomRef.spawnBossSummonWave(getCenterX(), 3);
            }
        }

        double patternCooldown = phase2Triggered ? 0.62 : 0.92;

        if (attackPattern == 0) {
            currentAnimFrame = ((int) animTimer) % 2;
            double speed = phase2Triggered ? 148.0 : 112.0;
            vx = (facingRight ? 1 : -1) * speed;

            if (classPunishWindow && hitFlashTimer > 0 && observedClass == PlayerClass.MERCENARY) {
                triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.MERCENARY));
            }

            if (stateTimer <= 0) {
                classPunishWindow = false;
                attackPattern = nextCycle;
                nextCycle = (nextCycle % 4) + 1;

                if (attackPattern == 1) {
                    // Spectral Ash-Blink + Parriable Scythe Reap
                    if (roomMap != null) {
                        double desiredX = player.getCenterX() + (player.getVx() >= 0 ? -96 : 96);
                        java.awt.geom.Point2D.Double safe = roomMap.findSafeTeleportPos(
                                desiredX, y, width, height, x, y, roomExtraPlatforms, roomOutdoor);
                        particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
                        setPosition(safe.x, safe.y);
                        particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
                        SoundManager.play(SoundManager.Sound.DASH);
                    }
                    stateTimer = 0.96;
                    currentAnimFrame = 4;
                } else if (attackPattern == 2) {
                    // Summon Orbiting Cinder-Wisp Choir
                    orbitingWisps = phase2Triggered ? 5 : 4;
                    wispLaunchTimer = 0.55;
                    stateTimer = 1.10;
                    currentAnimFrame = 4;
                    SoundManager.play(SoundManager.Sound.MAGIC_CAST);
                } else if (attackPattern == 3) {
                    // Signature Ashen Veil + Hearth Sanctuary zone
                    ashVeilTimer = 5.5;
                    ashBurnGrace = (observedClass == PlayerClass.SCHOLAR || observedClass == PlayerClass.RANGER) ? 1.45 : 1.15;
                    veilSafeWorldX = (getCenterX() + player.getCenterX()) * 0.5;
                    stateTimer = 1.05;
                    currentAnimFrame = 6;
                    if (observedClass == PlayerClass.SCHOLAR) {
                        triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.SCHOLAR));
                    }
                    SoundManager.play(SoundManager.Sound.BOSS_ROAR);
                } else {
                    // Aimed Lament Orb Fan
                    stateTimer = 0.95;
                    currentAnimFrame = 5;
                    double baseAngle = Math.atan2(dy, dx);
                    int count = phase2Triggered ? 7 : 5;
                    double spread = Math.toRadians(48);
                    for (int i = 0; i < count; i++) {
                        double angle = baseAngle - spread / 2 + (spread / (count - 1)) * i;
                        projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), angle, 245.0,
                                Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 15));
                    }
                    SoundManager.play(SoundManager.Sound.MAGIC_CAST);
                }
            }
        } else if (attackPattern == 1) {
            currentAnimFrame = (stateTimer > 0.48) ? 4 : 5;
            if (stateTimer > 0.48) {
                vx *= 0.65;
            } else {
                vx = (facingRight ? 1 : -1) * 320.0;
                if (stateTimer <= 0.34 && stateTimer > 0.14) {
                    particles.add(Particle.createSlash(sprites, getCenterX() + (facingRight ? 48 : -48),
                            getCenterY(), facingRight ? 0 : Math.PI, 1.35));
                }
            }
            if (stateTimer <= 0) {
                attackPattern = 0;
                classPunishWindow = true;
                stateTimer = patternCooldown;
            }
        } else {
            vx *= 0.78;
            currentAnimFrame = (attackPattern == 3) ? 6 : 4;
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
        renderer.addShake(0.9, 10);

        for (int i = 0; i < 32; i++) {
            loot.add(Pickup.createCoin(sprites, x + (i % 8) * 7, y + 16, 5));
        }
        loot.add(Pickup.createHeart(sprites, x + 16, y, 40));
        loot.add(Pickup.createHeart(sprites, x + 36, y, 40));

        Weapon legendary = (Math.random() < 0.5) ? Weapon.createThunderHalberd() : Weapon.createGreatsword();
        loot.add(Pickup.createWeapon(sprites, x + 25, y - 12, legendary));
        loot.add(Pickup.createConsumable(sprites, x + 10, y - 12, combat.Consumable.randomDrop()));
        return loot;
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);

        // Villager Memory Echoes drifting peacefully around Oakhaven
        int floorEchoY = ry + height - 26;
        g.setColor(COL_ECHO_SILH);
        for (int idx = 0; idx < 2; idx++) {
            int ex = rx + (idx == 0 ? -96 : 112) + (int) Math.round(Math.sin(memoryEchoPhase * 1.4 + idx) * 8);
            g.fillOval(ex + 3, floorEchoY, 10, 10);
            g.fillRect(ex + 1, floorEchoY + 10, 14, 16);
        }

        // Ashen Veil haze + clear warm Hearth Sanctuary Safe Circle
        if (ashVeilTimer > 0) {
            int safeScreenX = (int) Math.round(veilSafeWorldX - camX);
            g.setColor(COL_ASH_VEIL);
            g.fillRect(0, ry - 90, Math.max(0, safeScreenX - 106), 190);
            g.fillRect(safeScreenX + 106, ry - 90, 960, 190);

            Stroke oldS = g.getStroke();
            g.setStroke(STROKE_2);
            g.setColor(COL_HEARTH_SAFE);
            g.fillOval(safeScreenX - 106, ry - 26, 212, 92);
            g.setColor(ashBurnGrace > 0 ? COL_CIRCLE_WARN : COL_HEARTH_RIM);
            g.drawOval(safeScreenX - 106, ry - 26, 212, 92);
            g.setStroke(oldS);
        }

        // Orbiting Cinder Wisps
        for (int w = 0; w < orbitingWisps; w++) {
            double ang = wispOrbitPhase + w * (Math.PI * 0.5);
            int wx = rx + width / 2 + (int) Math.round(Math.cos(ang) * 38.0);
            int wy = ry + height / 2 - 6 + (int) Math.round(Math.sin(ang) * 28.0);
            g.setColor(COL_WISP_OUTER);
            g.fillOval(wx - 7, wy - 7, 14, 14);
            g.setColor(COL_WISP_CORE);
            g.fillOval(wx - 3, wy - 3, 6, 6);
        }

        if (phase2Triggered) {
            drawBossEnrageAura(g, rx, ry, new Color(0xad47f0));
        }
        BufferedImage[] frames = sprites.sprite("boss_malakor");
        int f = Math.min(frames.length - 1, Math.max(0, currentAnimFrame));
        drawSpriteWithFlash(g, frames[f], rx - 7, ry - 6, 64, 64, !facingRight);
    }
}
