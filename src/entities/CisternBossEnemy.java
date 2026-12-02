package entities;

import audio.SoundManager;
import combat.Consumable;
import combat.PlayerClass;
import combat.Weapon;
import rendering.FontManager;
import rendering.Renderer;
import rendering.SpriteManager;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Stage 6-5 Boss: "Nymara, the Drowned Bell"
 * Identity: Bell Tides, Rising Channel water cues, and echoing names of forgotten workers.
 * Reacts fairly and optionally to all 5 playable classes.
 */
public final class CisternBossEnemy extends Enemy {
    public static final String BOSS_NAME = "Nymara, the Drowned Bell";

    private static final String[] WORKER_NAMES = { "Elric", "Sanna", "Tomas", "Mirelle" };
    private static final Color COL_BELL_RING    = new Color(150, 242, 255, 160);
    private static final Color COL_SURGE_WARN   = new Color(58, 214, 242, 115);
    private static final Color COL_ECHO_NAME    = new Color(210, 248, 255, 170);
    private static final Color COL_PIP_CYAN     = new Color(0x96f2ff);
    private static final Font FONT_ECHO         = FontManager.bold(11f);
    private static final BasicStroke STROKE_2   = new BasicStroke(2f);

    private final Renderer renderer;
    private double stateTimer = 1.05;
    private int attackPattern = 0;
    private int currentAnimFrame = 0;
    private boolean summon75Triggered = false;
    private boolean phase2Triggered = false;
    private double arenaShapeCooldown = 4.2;
    private double bellCycleTimer = 2.8;
    private double bellRingVisual = 0.0;
    private double channelWarnTimer = 0.0;
    private double echoRiseOffset = 0.0;
    private int echoWorkerIdx = 0;
    private PlayerClass observedClass = PlayerClass.KNIGHT;
    private int burstShots = 0;
    private double burstTimer = 0;
    private double parryStunTimer = 0;

    public CisternBossEnemy(SpriteManager sprites, Renderer renderer, double x, double y) {
        super(sprites, x, y, 50, 58, 2500, 26, 220);
        this.renderer = renderer;
    }

    @Override
    public String getBossBarTitle() { return BOSS_NAME + (phase2Triggered ? " [ENRAGED]" : ""); }

    @Override
    public String getIntroDialogueEventId() { return "S6_BOSS_INTRO"; }

    @Override
    public String getEnrageDialogueEventId() { return "S6_BOSS_ENRAGE"; }

    @Override
    public boolean isParryableAttack() { return attackPattern == 1; }

    @Override
    public void stunFromParry() {
        boolean knightBonus = (observedClass == PlayerClass.KNIGHT);
        attackPattern = 0;
        classPunishWindow = true;
        stateTimer = knightBonus ? 2.05 : 1.60;
        parryStunTimer = knightBonus ? 1.50 : 1.15;
        vx = (facingRight ? -1 : 1) * (knightBonus ? 120.0 : 185.0);
        hitFlashTimer = 0.25;
        if (knightBonus) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.KNIGHT));
        }
    }

    public String getClassReactionQuoteFor(PlayerClass cls) {
        if (cls == null) return null;
        switch (cls) {
            case KNIGHT:
                return "You stand firm against the tide. The workers did the same, though no one remembers their courage.";
            case MERCENARY:
                return "You wait for the tide to turn. A sensible fighter knows that not every moment is the moment to strike.";
            case SCHOLAR:
                return "You understand the pattern. Then perhaps their warnings will finally be heard.";
            case ROGUE:
                return "You slip between the currents. I tried to carry every warning through these pipes, and none reached the surface.";
            case RANGER:
                return "You watch the water as if it were a living thing. It is. It remembers every hand that worked beneath it.";
            default:
                return null;
        }
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        animTimer += dt * 4.5;
        stateTimer -= dt;
        echoRiseOffset = (echoRiseOffset + dt * 16.0) % 44.0;
        if (bellRingVisual > 0) bellRingVisual = Math.max(0, bellRingVisual - dt);
        if (channelWarnTimer > 0) channelWarnTimer = Math.max(0, channelWarnTimer - dt);

        if (player != null) {
            observedClass = player.getPlayerClass();
            lastAttackerClass = observedClass;
        }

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

        // Bell Tides cycle: resonant chime warns of channel shifts & honors lost workers
        bellCycleTimer -= dt;
        if (bellCycleTimer <= 0) {
            bellCycleTimer = phase2Triggered ? 4.2 : 5.6;
            bellRingVisual = 0.90;
            channelWarnTimer = (observedClass == PlayerClass.SCHOLAR || observedClass == PlayerClass.RANGER) ? 1.25 : 0.85;
            echoWorkerIdx = (echoWorkerIdx + 1) % WORKER_NAMES.length;
            if (observedClass == PlayerClass.SCHOLAR) {
                triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.SCHOLAR));
            } else if (observedClass == PlayerClass.RANGER) {
                triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.RANGER));
            }
        }

        if (observedClass == PlayerClass.KNIGHT && player.getHolyShieldHits() > 0 && bellRingVisual > 0) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.KNIGHT));
        }
        if (observedClass == PlayerClass.ROGUE && player.isDashing() && channelWarnTimer > 0) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.ROGUE));
        }

        if (!summon75Triggered && health <= (maxHealth * 3) / 4) {
            summon75Triggered = true;
            if (roomRef != null) {
                roomRef.spawnBossSummonWave(getCenterX(), 2);
                roomRef.spawnBossArenaPlatform(player.getCenterX(), y - 66, 124, 1);
            }
        }

        if (!phase2Triggered && health <= maxHealth / 2) {
            phase2Triggered = true;
            SoundManager.play(SoundManager.Sound.BOSS_ROAR);
            renderer.addShake(0.55, 7);
            for (int i = 0; i < 10; i++) {
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.FIRE));
            }
            if (roomRef != null) {
                roomRef.spawnBossSummonWave(getCenterX(), 2);
                roomRef.spawnBossArenaWall((getCenterX() + player.getCenterX()) * 0.5, 1);
                roomRef.spawnBossFloorHazard(player.getCenterX(), 185, 0.50, 0.45, 22);
            }
        }

        arenaShapeCooldown -= dt;
        if (arenaShapeCooldown <= 0 && roomRef != null) {
            arenaShapeCooldown = phase2Triggered ? 4.8 : 6.4;
            roomRef.spawnBossArenaWall(player.getCenterX() + (facingRight ? 115 : -115), 1);
            roomRef.spawnBossArenaPlatform((getCenterX() + player.getCenterX()) * 0.5, y - 68, 120, 1);
        }

        double cd = phase2Triggered ? 0.58 : 0.88;
        if (attackPattern == 0) {
            currentAnimFrame = ((int) animTimer) % 2;
            vx = (facingRight ? 1 : -1) * (phase2Triggered ? 152.0 : 114.0);
            if (classPunishWindow && hitFlashTimer > 0 && observedClass == PlayerClass.MERCENARY) {
                triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.MERCENARY));
            }
            if (stateTimer <= 0) {
                classPunishWindow = false;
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
                    bellRingVisual = 0.80;
                    SoundManager.play(SoundManager.Sound.STEAM_BURST);
                }
            }
        } else if (attackPattern == 1) {
            currentAnimFrame = 2;
            vx = (facingRight ? 1 : -1) * (phase2Triggered ? 320.0 : 275.0);
            if (stateTimer <= 0.32 && stateTimer > 0.10) {
                currentAnimFrame = 3;
                particles.add(Particle.createSlash(sprites, getCenterX() + (facingRight ? 42 : -42),
                        getCenterY(), facingRight ? 0 : Math.PI, 1.4));
            }
            if (stateTimer <= 0) {
                attackPattern = 0;
                classPunishWindow = true;
                stateTimer = cd;
            }
        } else if (attackPattern == 2) {
            if (onGround && vy >= 0) {
                currentAnimFrame = 3;
                renderer.addShake(0.45, 6);
                SoundManager.play(SoundManager.Sound.EXPLOSION);
                particles.add(Particle.createShockwave(sprites, getCenterX() + 28, y + height - 8, 360));
                particles.add(Particle.createShockwave(sprites, getCenterX() - 28, y + height - 8, -360));
                if (roomRef != null) {
                    roomRef.spawnBossFloorHazard(player.getCenterX(), phase2Triggered ? 195 : 150, 0.50, 0.45, 22);
                }
                for (int i = 0; i < 5; i++) {
                    double a = -Math.PI * 0.8 + (Math.PI * 0.6) * (i / 4.0);
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), a, 270.0,
                            Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 17));
                }
                attackPattern = 0;
                classPunishWindow = true;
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
                classPunishWindow = true;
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
                classPunishWindow = true;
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

        // Echoing names of forgotten aqueduct workers rising softly in light
        g.setFont(FONT_ECHO);
        g.setColor(COL_ECHO_NAME);
        g.drawString(WORKER_NAMES[echoWorkerIdx], rx - 24, (int) Math.round(ry - 10 - echoRiseOffset));

        if (bellRingVisual > 0) {
            Stroke oldS = g.getStroke();
            g.setStroke(STROKE_2);
            g.setColor(COL_BELL_RING);
            int rad = (int) (36 + (1.0 - bellRingVisual) * 72);
            g.drawOval(rx + width / 2 - rad, ry + height / 2 - rad, rad * 2, rad * 2);
            g.setStroke(oldS);
        }
        if (channelWarnTimer > 0) {
            g.setColor(COL_SURGE_WARN);
            g.fillRect(rx - 96, ry + height - 6, width + 192, 6);
            if (observedClass == PlayerClass.SCHOLAR || observedClass == PlayerClass.RANGER) {
                g.setColor(COL_PIP_CYAN);
                g.fillOval(rx + width / 2 - 4, ry - 20, 8, 8);
            }
        }
        if (phase2Triggered) {
            drawBossEnrageAura(g, rx, ry, new Color(0x3ad6f2));
        }
        BufferedImage[] frames = sprites.sprite("boss_cistern");
        int f = Math.min(frames.length - 1, Math.max(0, currentAnimFrame));
        drawSpriteWithFlash(g, frames[f], rx - 7, ry - 6, 64, 64, !facingRight);
    }
}
