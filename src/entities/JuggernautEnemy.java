package entities;

import audio.SoundManager;
import combat.PlayerClass;
import combat.Weapon;
import rendering.Renderer;
import rendering.SpriteManager;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Abyssal Juggernaut:
 * - Elite mob mode: "CLOCKWORK BOILER-GOLEM"
 * - Stage 5-5 Boss mode: "Ordrik, the Brass Penitent" (Assembly Cycle lanes, Pressure Vent Gauge,
 *   optional Emergency Shutdown valve opening, and class-reactive Foundry dialogue).
 */
public final class JuggernautEnemy extends Enemy {
    private static final Color COL_LANE_HAZARD  = new Color(255, 136, 40, 86);
    private static final Color COL_LANE_SAFE    = new Color(98, 219, 88, 120);
    private static final Color COL_GAUGE_BG     = new Color(22, 18, 28, 210);
    private static final Color COL_GAUGE_FILL   = new Color(0xff9a2e);
    private static final Color COL_GAUGE_CRIT   = new Color(0xe33042);
    private static final Color COL_VALVE_GLOW   = new Color(150, 242, 255, 195);

    private final boolean bossMode;
    private final String displayTitle;
    private final Renderer renderer;
    private double stateTimer = 1.05;
    private int attackPattern = 0;
    private int currentAnimFrame = 0;
    private boolean summon75Triggered;
    private boolean phase2;
    private double arenaShapeCooldown = 4.2;
    private double pressureGauge = 0.0;
    private double assemblyWarnTimer = 0.0;
    private int safeLaneIdx = 1;
    private double shutdownValveTimer = 0.0;
    private double shutdownValveWorldX = 0.0;
    private PlayerClass observedClass = PlayerClass.KNIGHT;
    private int burstLeft = 0;
    private double burstTimer = 0;
    private double parryStunTimer = 0;

    public JuggernautEnemy(SpriteManager sprites, Renderer renderer, double x, double y, boolean bossMode) {
        super(sprites, x, y, 50, 58, bossMode ? 2200 : 380, bossMode ? 26 : 20, bossMode ? 240 : 85);
        this.renderer = renderer;
        this.bossMode = bossMode;
        this.displayTitle = bossMode ? "Ordrik, the Brass Penitent" : "CLOCKWORK BOILER-GOLEM";
    }

    public boolean isBossMode() { return bossMode; }
    public String getDisplayTitle() { return displayTitle + (bossMode && phase2 ? " [ENRAGED]" : ""); }

    @Override
    public String getBossBarTitle() { return bossMode ? getDisplayTitle() : null; }

    @Override
    public String getIntroDialogueEventId() { return bossMode ? "S5_BOSS_INTRO" : null; }

    @Override
    public String getEnrageDialogueEventId() { return bossMode ? "S5_BOSS_ENRAGE" : null; }

    @Override
    public boolean isParryableAttack() { return attackPattern == 1; }

    @Override
    public void stunFromParry() {
        boolean knightBonus = (bossMode && observedClass == PlayerClass.KNIGHT);
        attackPattern = 0;
        classPunishWindow = true;
        stateTimer = knightBonus ? 2.00 : 1.65;
        parryStunTimer = knightBonus ? 1.50 : 1.15;
        vx = (facingRight ? -1 : 1) * 185.0;
        hitFlashTimer = 0.25;
        if (knightBonus) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.KNIGHT));
        }
    }

    public String getClassReactionQuoteFor(PlayerClass cls) {
        if (!bossMode || cls == null) return null;
        switch (cls) {
            case KNIGHT:
                return "A shield built to protect. I built machines that forgot what protection meant.";
            case MERCENARY:
                return "You understand a machine's weakness. It is always the moment it believes its work is finished.";
            case SCHOLAR:
                return "You understand the gauges. Then you can see the failure I refused to acknowledge.";
            case ROGUE:
                return "You find the maintenance routes. I designed them for workers, not for escape. I should have thought of that.";
            case RANGER:
                return "You study movement. I spent my life studying gears and forgot that living things move for a reason.";
            default:
                return null;
        }
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        animTimer += dt * 4.5;
        stateTimer -= dt;
        if (assemblyWarnTimer > 0) assemblyWarnTimer = Math.max(0, assemblyWarnTimer - dt);
        if (shutdownValveTimer > 0) shutdownValveTimer = Math.max(0, shutdownValveTimer - dt);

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

        if (bossMode) {
            // Optional Emergency Shutdown valve release during recovery
            if (shutdownValveTimer > 0 && Math.abs(player.getCenterX() - shutdownValveWorldX) < 34) {
                shutdownValveTimer = 0.0;
                pressureGauge = 0.0;
                parryStunTimer = 0.75;
                SoundManager.play(SoundManager.Sound.STEAM_BURST);
                particles.add(Particle.createImpact(sprites, shutdownValveWorldX, y + height - 16, Particle.Type.SPARK));
            }
            if (observedClass == PlayerClass.KNIGHT && player.getHolyShieldHits() > 0 && dist < 150) {
                triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.KNIGHT));
            }
            if (observedClass == PlayerClass.ROGUE && player.getY() + player.getHeight() < y + 8) {
                triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.ROGUE));
            }
            if (observedClass == PlayerClass.RANGER && pressureGauge > 0.70) {
                triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.RANGER));
            }
        }

        if (bossMode && !summon75Triggered && health <= (maxHealth * 3) / 4) {
            summon75Triggered = true;
            if (roomRef != null) {
                roomRef.spawnBossSummonWave(getCenterX(), 2);
                roomRef.spawnBossArenaPlatform(player.getCenterX(), y - 62, 122, 1);
            }
        }

        if (bossMode && !phase2 && health <= maxHealth / 2) {
            phase2 = true;
            SoundManager.play(SoundManager.Sound.BOSS_ROAR);
            renderer.addShake(0.55, 7);
            for (int i = 0; i < 10; i++) {
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.FIRE));
            }
            if (roomRef != null) {
                roomRef.spawnBossSummonWave(getCenterX(), 2);
                roomRef.spawnBossArenaWall((getCenterX() + player.getCenterX()) * 0.5, 1);
                roomRef.spawnBossFloorHazard(player.getCenterX(), 190, 0.52, 0.45, 22);
            }
        }

        if (bossMode && roomRef != null) {
            arenaShapeCooldown -= dt;
            if (arenaShapeCooldown <= 0) {
                arenaShapeCooldown = phase2 ? 4.6 : 6.4;
                roomRef.spawnBossArenaWall(player.getCenterX() + (facingRight ? 115 : -115), 1);
                roomRef.spawnBossArenaPlatform((getCenterX() + player.getCenterX()) * 0.5, y - 68, 120, 1);
            }
        }

        if (!bossMode && dist > 460 && attackPattern == 0) {
            vx *= 0.8;
            currentAnimFrame = ((int) animTimer) % 2;
            return;
        }

        double cd = bossMode ? (phase2 ? 0.58 : 0.88) : 1.15;

        if (attackPattern == 0) {
            currentAnimFrame = ((int) animTimer) % 2;
            double speed = bossMode ? (phase2 ? 152.0 : 114.0) : 88.0;
            vx = (facingRight ? 1 : -1) * speed;

            if (bossMode && classPunishWindow && hitFlashTimer > 0 && observedClass == PlayerClass.MERCENARY) {
                triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.MERCENARY));
            }

            if (stateTimer <= 0) {
                classPunishWindow = false;
                attackPattern = bossMode ? ((int) (Math.random() * 4) + 1) : ((Math.random() < 0.55) ? 1 : 3);
                if (attackPattern == 1) {
                    stateTimer = 0.95;
                    currentAnimFrame = 2;
                    SoundManager.play(SoundManager.Sound.BOSS_ROAR);
                } else if (attackPattern == 2) {
                    stateTimer = 1.6;
                    vy = -480;
                    vx = (facingRight ? 1 : -1) * 180;
                    onGround = false;
                    currentAnimFrame = 2;
                    SoundManager.play(SoundManager.Sound.JUMP);
                } else if (attackPattern == 3) {
                    stateTimer = 1.15;
                    currentAnimFrame = 3;
                    burstLeft = bossMode ? 4 : 2;
                    burstTimer = 0.14;
                    if (bossMode) {
                        assemblyWarnTimer = (observedClass == PlayerClass.SCHOLAR || observedClass == PlayerClass.RANGER) ? 1.35 : 0.95;
                        safeLaneIdx = (int) (Math.random() * 3);
                        if (observedClass == PlayerClass.SCHOLAR) {
                            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.SCHOLAR));
                        }
                    }
                } else if (attackPattern == 4) {
                    stateTimer = 1.25;
                    currentAnimFrame = 3;
                    pressureGauge = 1.0;
                    SoundManager.play(SoundManager.Sound.BOSS_ROAR);
                }
            } else if (bossMode) {
                pressureGauge = Math.min(0.85, pressureGauge + dt * 0.25);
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
                classPunishWindow = true;
                stateTimer = cd;
            }
        } else if (attackPattern == 2) {
            if (onGround && vy >= 0) {
                currentAnimFrame = 3;
                renderer.addShake(0.45, 6);
                SoundManager.play(SoundManager.Sound.EXPLOSION);
                particles.add(Particle.createShockwave(sprites, getCenterX() + 28, y + height - 8, 350));
                particles.add(Particle.createShockwave(sprites, getCenterX() - 28, y + height - 8, -350));
                if (bossMode && roomRef != null) {
                    roomRef.spawnBossFloorHazard(player.getCenterX(), phase2 ? 190 : 145, 0.52, 0.45, 22);
                }
                for (int i = 0; i < 4; i++) {
                    double angle = -Math.PI / 5 - (Math.PI * 3 / 5) * (i / 3.0);
                    projectiles.add(new Projectile(sprites, getCenterX(), y + height - 16, angle, 240.0,
                            Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 15));
                }
                attackPattern = 0;
                classPunishWindow = true;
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
                classPunishWindow = true;
                if (bossMode) {
                    shutdownValveTimer = 1.35;
                    shutdownValveWorldX = getCenterX() + (facingRight ? -75 : 75);
                }
                stateTimer = cd;
            }
        } else if (attackPattern == 4) {
            vx = 0;
            currentAnimFrame = 3;
            if (stateTimer <= 0.68 && stateTimer > 0.48) {
                pressureGauge = 0.0;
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
                classPunishWindow = true;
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
        if (bossMode) {
            if (assemblyWarnTimer > 0) {
                int laneStart = rx - 150;
                for (int lane = 0; lane < 3; lane++) {
                    int lx = laneStart + lane * 116;
                    g.setColor(lane == safeLaneIdx ? COL_LANE_SAFE : COL_LANE_HAZARD);
                    g.fillRect(lx, ry + height - 8, 96, 8);
                }
            }
            if (shutdownValveTimer > 0) {
                int vxScreen = (int) Math.round(shutdownValveWorldX - camX);
                g.setColor(COL_VALVE_GLOW);
                g.fillOval(vxScreen - 9, ry + height - 24, 18, 18);
                g.drawRect(vxScreen - 11, ry + height - 26, 22, 22);
            }
            // Overhead readable brass Pressure Vent Gauge
            g.setColor(COL_GAUGE_BG);
            g.fillRect(rx + 4, ry - 12, width - 8, 5);
            g.setColor(pressureGauge >= 0.8 ? COL_GAUGE_CRIT : COL_GAUGE_FILL);
            g.fillRect(rx + 5, ry - 11, (int) Math.round((width - 10) * Math.min(1.0, pressureGauge)), 3);
            if (phase2) {
                drawBossEnrageAura(g, rx, ry, new Color(0xff9a2e));
            }
        }
        BufferedImage[] frames = sprites.sprite("juggernaut");
        int f = Math.min(frames.length - 1, Math.max(0, currentAnimFrame));
        drawSpriteWithFlash(g, frames[f], rx - 7, ry - 6, 64, 64, !facingRight);
    }
}
