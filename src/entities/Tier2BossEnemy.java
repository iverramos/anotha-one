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
 * Identity: Ashen Veil, Protective Circle, and non-damaging villager Memory Echoes.
 * Responds to player class & restraint without mandating any build.
 */
public final class Tier2BossEnemy extends Enemy {
    public static final String BOSS_NAME = "Mother Veyra, the Ashen Matriarch";

    private static final Color COL_ASH_VEIL     = new Color(86, 74, 96, 62);
    private static final Color COL_VEIL_GAP     = new Color(150, 242, 255, 110);
    private static final Color COL_CIRCLE_WARN  = new Color(255, 128, 56, 175);
    private static final Color COL_CIRCLE_FILL  = new Color(210, 48, 72, 54);
    private static final Color COL_ECHO_SILH    = new Color(235, 230, 245, 72);
    private static final Color COL_WIND_STREAK  = new Color(210, 240, 255, 120);
    private static final BasicStroke STROKE_2   = new BasicStroke(2f);

    private double stateTimer;
    private int attackPattern = 0;
    private boolean summon75Triggered;
    private boolean phase2Triggered;
    private double arenaShapeCooldown = 4.0;
    private double ashVeilTimer = 0.0;
    private double veilSafeWorldX = 640.0;
    private double protectiveCircleTimer = 0.0;
    private double circleWorldX = 520.0;
    private double memoryEchoPhase = 0.0;
    private PlayerClass observedClass = PlayerClass.KNIGHT;
    private final Renderer renderer;
    private int currentAnimFrame = 0;
    private double burstTimer = 0;
    private int burstCount = 0;
    private double parryStunTimer = 0;

    public Tier2BossEnemy(SpriteManager sprites, Renderer renderer, double x, double y) {
        super(sprites, x, y, 50, 58, 1550, 26, 150);
        this.renderer = renderer;
        this.stateTimer = 1.1;
        this.veilSafeWorldX = x - 120.0;
        this.circleWorldX = x;
    }

    @Override
    public String getBossBarTitle() { return BOSS_NAME + (phase2Triggered ? " [ENRAGED]" : ""); }

    @Override
    public String getIntroDialogueEventId() { return "S3_BOSS_INTRO"; }

    @Override
    public String getEnrageDialogueEventId() { return "S3_BOSS_ENRAGE"; }

    @Override
    public boolean isParryableAttack() { return attackPattern == 1; }

    @Override
    public void stunFromParry() {
        boolean knightHesitate = (observedClass == PlayerClass.KNIGHT);
        attackPattern = 0;
        classPunishWindow = true;
        stateTimer = knightHesitate ? 2.00 : 1.65;
        parryStunTimer = knightHesitate ? 1.45 : 1.10;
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
        stateTimer -= dt;
        if (ashVeilTimer > 0) ashVeilTimer = Math.max(0, ashVeilTimer - dt);
        if (protectiveCircleTimer > 0) protectiveCircleTimer = Math.max(0, protectiveCircleTimer - dt);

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

        if (parryStunTimer > 0) {
            parryStunTimer -= dt;
            vx *= 0.88;
            currentAnimFrame = 0;
            return;
        }

        if (observedClass == PlayerClass.KNIGHT && player.getHolyShieldHits() > 0 && protectiveCircleTimer > 0) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.KNIGHT));
        }
        if (observedClass == PlayerClass.ROGUE && protectiveCircleTimer > 0 && player.isDashing()) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.ROGUE));
        }
        if (observedClass == PlayerClass.RANGER && ashVeilTimer > 0) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.RANGER));
        }

        if (!summon75Triggered && health <= (maxHealth * 3) / 4) {
            summon75Triggered = true;
            ashVeilTimer = 4.0;
            veilSafeWorldX = (getCenterX() + player.getCenterX()) * 0.5;
            if (roomRef != null) {
                roomRef.spawnBossSummonWave(getCenterX(), 2);
                roomRef.spawnBossArenaPlatform(getCenterX(), y - 64, 120, 2);
            }
        }

        if (!phase2Triggered && health <= maxHealth / 2) {
            phase2Triggered = true;
            ashVeilTimer = 5.2;
            veilSafeWorldX = player.getCenterX();
            SoundManager.play(SoundManager.Sound.BOSS_ROAR);
            renderer.addShake(0.6, 7);
            for (int i = 0; i < 12; i++) {
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.FIRE));
            }
            if (roomRef != null) {
                roomRef.spawnBossSummonWave(getCenterX(), 2);
                roomRef.spawnBossArenaWall((getCenterX() + player.getCenterX()) * 0.5, 2);
                roomRef.spawnBossFloorHazard(player.getCenterX(), 180, 0.55, 0.45, 20);
            }
        }

        arenaShapeCooldown -= dt;
        if (arenaShapeCooldown <= 0 && roomRef != null) {
            arenaShapeCooldown = phase2Triggered ? 4.8 : 6.6;
            roomRef.spawnBossArenaWall(player.getCenterX() + (facingRight ? 110 : -110), 2);
            roomRef.spawnBossArenaPlatform(player.getCenterX(), y - 66, 118, 2);
        }

        double patternCooldown = phase2Triggered ? 0.60 : 0.90;

        if (attackPattern == 0) {
            currentAnimFrame = ((int) animTimer) % 2;
            double speed = phase2Triggered ? 156.0 : 118.0;
            vx = (facingRight ? 1 : -1) * speed;

            if (classPunishWindow && hitFlashTimer > 0 && observedClass == PlayerClass.MERCENARY) {
                triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.MERCENARY));
            }

            if (stateTimer <= 0) {
                classPunishWindow = false;
                attackPattern = (int) (Math.random() * 4) + 1;

                if (phase2Triggered && Math.random() < 0.35) {
                    particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.FIRE));
                    double desiredX = player.getCenterX() + (player.getVx() >= 0 ? -110 : 110);
                    if (roomMap != null) {
                        java.awt.geom.Point2D.Double safe = roomMap.findSafeTeleportPos(
                                desiredX, y, width, height, x, y, roomExtraPlatforms, roomOutdoor);
                        setPosition(safe.x, safe.y);
                    }
                    particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.FIRE));
                    SoundManager.play(SoundManager.Sound.DASH);
                }

                if (attackPattern == 1) {
                    stateTimer = 1.0;
                    currentAnimFrame = 2;
                    SoundManager.play(SoundManager.Sound.SLASH);
                    particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
                } else if (attackPattern == 2) {
                    stateTimer = 1.6;
                    vy = -520;
                    vx = (facingRight ? 1 : -1) * 200;
                    onGround = false;
                    currentAnimFrame = 2;
                    SoundManager.play(SoundManager.Sound.JUMP);
                } else if (attackPattern == 3) {
                    stateTimer = 1.2;
                    currentAnimFrame = 3;
                    burstCount = 0;
                    burstTimer = 0.15;
                    protectiveCircleTimer = 2.1;
                    circleWorldX = getCenterX();
                    SoundManager.play(SoundManager.Sound.MAGIC_CAST);
                } else if (attackPattern == 4) {
                    stateTimer = 1.4;
                    currentAnimFrame = 3;
                    ashVeilTimer = 3.2;
                    veilSafeWorldX = (getCenterX() + player.getCenterX()) * 0.5;
                    if (observedClass == PlayerClass.SCHOLAR) {
                        triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.SCHOLAR));
                    }
                    SoundManager.play(SoundManager.Sound.BOSS_ROAR);
                }
            }
        } else if (attackPattern == 1) {
            currentAnimFrame = 2;
            vx = (facingRight ? 1 : -1) * 335.0;
            if (stateTimer <= 0.35 && stateTimer > 0.1) {
                currentAnimFrame = 3;
                particles.add(Particle.createSlash(sprites, getCenterX() + (facingRight ? 54 : -54),
                        getCenterY(), facingRight ? 0 : Math.PI));
            }
            if (stateTimer <= 0) {
                attackPattern = 0;
                classPunishWindow = true;
                stateTimer = patternCooldown;
            }
        } else if (attackPattern == 2) {
            if (onGround && vy >= 0) {
                currentAnimFrame = 3;
                renderer.addShake(0.5, 6);
                SoundManager.play(SoundManager.Sound.EXPLOSION);
                particles.add(Particle.createShockwave(sprites, getCenterX() + 32, y + height - 6, 370));
                particles.add(Particle.createShockwave(sprites, getCenterX() - 32, y + height - 6, -370));
                if (roomRef != null) {
                    roomRef.spawnBossFloorHazard(player.getCenterX(), phase2Triggered ? 185 : 140, 0.55, 0.45, 20);
                }
                for (int i = 0; i < 6; i++) {
                    double angle = -Math.PI / 6 - (Math.PI * 2 / 3) * (i / 5.0);
                    projectiles.add(new Projectile(sprites, getCenterX(), y + height - 12, angle, 280.0,
                            Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 16));
                }
                attackPattern = 0;
                classPunishWindow = true;
                stateTimer = patternCooldown;
            }
        } else if (attackPattern == 3) {
            vx = 0;
            currentAnimFrame = 3;
            burstTimer -= dt;
            if (burstTimer <= 0 && burstCount < (phase2Triggered ? 2 : 1)) {
                burstTimer = 0.25;
                burstCount++;
                double baseAngle = Math.atan2(dy, dx);
                int count = 5;
                double spread = Math.toRadians(40);
                for (int i = 0; i < count; i++) {
                    double angle = baseAngle - spread / 2 + (spread / (count - 1)) * i;
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), angle, 250.0,
                            Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 15));
                }
                SoundManager.play(SoundManager.Sound.MAGIC_CAST);
            }
            if (stateTimer <= 0) {
                attackPattern = 0;
                classPunishWindow = true;
                stateTimer = patternCooldown;
            }
        } else if (attackPattern == 4) {
            vx = 0;
            currentAnimFrame = 3;
            if (stateTimer <= 0.8 && stateTimer > 0.6) {
                int bullets = phase2Triggered ? 20 : 16;
                for (int i = 0; i < bullets; i++) {
                    double angle = (Math.PI * 2 / bullets) * i;
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), angle, 210.0,
                            Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 16));
                }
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

        // Harmless villager Memory Echo silhouettes gently drifting in background atmosphere
        int floorEchoY = ry + height - 26;
        g.setColor(COL_ECHO_SILH);
        for (int idx = 0; idx < 2; idx++) {
            int ex = rx + (idx == 0 ? -96 : 112) + (int) Math.round(Math.sin(memoryEchoPhase * 1.4 + idx) * 8);
            g.fillOval(ex + 3, floorEchoY, 10, 10);
            g.fillRect(ex + 1, floorEchoY + 10, 14, 16);
        }

        // Ashen Veil atmospheric mist with street-plan safe gap indicator
        if (ashVeilTimer > 0) {
            int safeScreenX = (int) Math.round(veilSafeWorldX - camX);
            g.setColor(COL_ASH_VEIL);
            g.fillRect(0, ry - 48, Math.max(0, safeScreenX - 66), 96);
            g.fillRect(safeScreenX + 66, ry - 48, 480, 96);
            if (observedClass == PlayerClass.SCHOLAR || observedClass == PlayerClass.RANGER) {
                g.setColor(observedClass == PlayerClass.SCHOLAR ? COL_VEIL_GAP : COL_WIND_STREAK);
                g.drawRect(safeScreenX - 66, ry - 44, 132, 90);
            }
        }

        // Protective Circle marker
        if (protectiveCircleTimer > 0) {
            int cx = (int) Math.round(circleWorldX - camX);
            Stroke oldS = g.getStroke();
            g.setStroke(STROKE_2);
            g.setColor(COL_CIRCLE_FILL);
            g.fillOval(cx - 72, ry - 20, 144, 82);
            g.setColor(COL_CIRCLE_WARN);
            g.drawOval(cx - 72, ry - 20, 144, 82);
            g.setStroke(oldS);
        }

        if (phase2Triggered) {
            drawBossEnrageAura(g, rx, ry, new Color(0xad47f0));
        }
        BufferedImage[] frames = sprites.sprite("boss_malakor");
        int f = Math.min(frames.length - 1, Math.max(0, currentAnimFrame));
        drawSpriteWithFlash(g, frames[f], rx - 7, ry - 6, 64, 64, !facingRight);
    }
}
