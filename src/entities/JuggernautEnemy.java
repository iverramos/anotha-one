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
 * Abyssal Juggernaut:
 * - Elite mob mode: "CLOCKWORK BOILER-GOLEM"
 * - Stage 5-5 Boss mode: "Ordrik, the Brass Penitent" (Zero minions, Zero summoned platforms!).
 * Mechanics:
 *  1) Live Boiler Pressure Gauge (0% -> 100%) built by attacks.
 *  2) Electromagnet Draw & Rotary Cleave: cyan coil pulse gently pulls player before swing.
 *  3) Molten Slag Mortar Lobs: upward-arcing parabolic mortar shells hitting different zones.
 *  4) Interactive Emergency Relief Valve: at high pressure / overheat cycle, touching or
 *     pressing [E] on the glowing floor valve vents Ordrik's boiler & stuns him for 1.6s!
 */
public final class JuggernautEnemy extends Enemy {
    private static final Color COL_GAUGE_BG     = new Color(22, 18, 28, 210);
    private static final Color COL_GAUGE_FILL   = new Color(0xff9a2e);
    private static final Color COL_GAUGE_CRIT   = new Color(0xe33042);
    private static final Color COL_VALVE_GLOW   = new Color(150, 242, 255, 205);
    private static final Color COL_MAG_RING     = new Color(58, 214, 242, 155);
    private static final BasicStroke STROKE_2   = new BasicStroke(2f);

    private final boolean bossMode;
    private final String displayTitle;
    private final Renderer renderer;
    private double stateTimer = 1.05;
    private int attackPattern = 0; // 0: Piston March, 1: Piston Forge-Ram (Parriable), 2: Electromagnet Draw & Cleave, 3: Slag Mortar Lob, 4: Boiler Overheat Eruption
    private int nextBossCycle = 1;
    private int currentAnimFrame = 0;
    private boolean wall75Triggered;
    private boolean phase2;

    private double pressureGauge = 0.0;
    private double magnetPullTimer = 0.0;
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
    public String getDisplayTitle() { return displayTitle + (bossMode && phase2 ? " [OVERHEATED]" : ""); }

    @Override
    public String getBossBarTitle() { return bossMode ? getDisplayTitle() : null; }

    @Override
    public String getIntroDialogueEventId() { return bossMode ? "S5_BOSS_INTRO" : null; }

    @Override
    public String getEnrageDialogueEventId() { return bossMode ? "S5_BOSS_ENRAGE" : null; }

    @Override
    public String getDefeatDialogueEventId() { return bossMode ? "S5_BOSS_DEFEATED" : null; }

    @Override
    public boolean isParryableAttack() { return attackPattern == 1; }

    @Override
    public void stunFromParry() {
        boolean knightBonus = (bossMode && observedClass == PlayerClass.KNIGHT);
        attackPattern = 0;
        magnetPullTimer = 0.0;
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
        if (magnetPullTimer > 0) magnetPullTimer = Math.max(0, magnetPullTimer - dt);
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
            currentAnimFrame = 7;
            return;
        }

        if (bossMode && player != null) {
            // Interactive Relief Valve release cancels overheat eruption & vents Ordrik for a full punish window!
            if (shutdownValveTimer > 0 && Math.abs(player.getCenterX() - shutdownValveWorldX) < 38
                    && Math.abs(player.getY() + player.getHeight() - (y + height)) < 48) {
                shutdownValveTimer = 0.0;
                pressureGauge = 0.0;
                attackPattern = 0;
                magnetPullTimer = 0.0;
                parryStunTimer = 1.60;
                classPunishWindow = true;
                SoundManager.play(SoundManager.Sound.STEAM_BURST);
                particles.add(Particle.createImpact(sprites, shutdownValveWorldX, y + height - 16, Particle.Type.SPARK));
                return;
            }
            if (observedClass == PlayerClass.KNIGHT && player.getHolyShieldHits() > 0 && dist < 150) {
                triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.KNIGHT));
            }
            if (observedClass == PlayerClass.ROGUE && shutdownValveTimer > 0) {
                triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.ROGUE));
            }
            if (observedClass == PlayerClass.RANGER && pressureGauge > 0.72) {
                triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.RANGER));
            }
        }

        // 75% HP Valve pops open automatically
        if (bossMode && !wall75Triggered && health <= (maxHealth * 3) / 4) {
            wall75Triggered = true;
            shutdownValveTimer = 3.6;
            shutdownValveWorldX = getCenterX() + (facingRight ? -115 : 115);
        }

        // 50% HP Brass Blast Bulkhead + Overheat Surge (0 minions, 0 platforms!)
        if (bossMode && !phase2 && health <= maxHealth / 2) {
            phase2 = true;
            SoundManager.play(SoundManager.Sound.BOSS_ROAR);
            renderer.addShake(0.55, 7);
            for (int i = 0; i < 10; i++) {
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.FIRE));
            }
            if (roomRef != null) {
                roomRef.spawnBossArenaWall((getCenterX() + player.getCenterX()) * 0.5, 1);
            }
            shutdownValveTimer = 3.8;
            shutdownValveWorldX = getCenterX() + (facingRight ? -125 : 125);
        }

        if (!bossMode && dist > 460 && attackPattern == 0) {
            vx *= 0.8;
            currentAnimFrame = ((int) animTimer) % 2;
            return;
        }

        double cd = bossMode ? (phase2 ? 0.56 : 0.86) : 1.15;

        if (attackPattern == 0) {
            currentAnimFrame = 2 + (((int) animTimer) % 2);
            double speed = bossMode ? (phase2 ? 152.0 : 114.0) : 88.0;
            vx = (facingRight ? 1 : -1) * speed;

            if (bossMode && classPunishWindow && hitFlashTimer > 0 && observedClass == PlayerClass.MERCENARY) {
                triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.MERCENARY));
            }

            if (stateTimer <= 0) {
                classPunishWindow = false;
                if (bossMode) {
                    if (pressureGauge >= 0.96) {
                        attackPattern = 4;
                    } else {
                        attackPattern = nextBossCycle;
                        nextBossCycle = (nextBossCycle % 3) + 1;
                    }
                } else {
                    attackPattern = (Math.random() < 0.55) ? 1 : 3;
                }

                if (attackPattern == 1) {
                    // Piston Forge-Ram (Parriable)
                    stateTimer = 0.92;
                    currentAnimFrame = 4;
                    pressureGauge = Math.min(1.0, pressureGauge + 0.25);
                    SoundManager.play(SoundManager.Sound.BOSS_ROAR);
                } else if (attackPattern == 2) {
                    // Electromagnet Draw & Rotary Forge Cleave (no jump/platform)
                    stateTimer = 1.05;
                    magnetPullTimer = 0.62;
                    currentAnimFrame = 6;
                    pressureGauge = Math.min(1.0, pressureGauge + 0.28);
                    SoundManager.play(SoundManager.Sound.ARCANE_CHARGE_MID);
                } else if (attackPattern == 3) {
                    // Molten Slag Mortar Lobs
                    stateTimer = 1.05;
                    currentAnimFrame = 4;
                    burstLeft = bossMode ? (phase2 ? 4 : 3) : 2;
                    burstTimer = 0.14;
                    pressureGauge = Math.min(1.0, pressureGauge + 0.30);
                    if (bossMode && observedClass == PlayerClass.SCHOLAR) {
                        triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.SCHOLAR));
                    }
                } else {
                    // 100% Pressure Boiler Overheat Eruption + Relief Valve appears
                    stateTimer = 1.25;
                    currentAnimFrame = 6;
                    shutdownValveTimer = 3.2;
                    shutdownValveWorldX = getCenterX() + (facingRight ? -95 : 95);
                    SoundManager.play(SoundManager.Sound.STEAM_BURST);
                }
            } else if (bossMode) {
                pressureGauge = Math.min(1.0, pressureGauge + dt * 0.14);
            }
        } else if (attackPattern == 1) {
            currentAnimFrame = 4;
            vx = (facingRight ? 1 : -1) * (bossMode ? 320.0 : 240.0);
            if (stateTimer <= 0.28 && stateTimer > 0.08) {
                currentAnimFrame = 5;
                particles.add(Particle.createSlash(sprites, getCenterX() + (facingRight ? 38 : -38),
                        getCenterY(), facingRight ? 0 : Math.PI, 1.35));
            }
            if (stateTimer <= 0) {
                attackPattern = 0;
                classPunishWindow = true;
                stateTimer = cd;
            }
        } else if (attackPattern == 2) {
            vx = 0;
            if (magnetPullTimer > 0 && player != null && !player.isDashing() && dist > 62 && dist < 340) {
                // Gentle readable magnetic tug (player can dash or walk out smoothly)
                double pullDir = (getCenterX() >= player.getCenterX()) ? 1.0 : -1.0;
                player.setPosition(player.getX() + pullDir * 135.0 * dt, player.getY());
            }
            if (stateTimer <= 0.32 && stateTimer > 0.24) {
                currentAnimFrame = 5;
                renderer.addShake(0.45, 6);
                SoundManager.play(SoundManager.Sound.EXPLOSION);
                particles.add(Particle.createShockwave(sprites, getCenterX() + 34, y + height - 8, 340));
                particles.add(Particle.createShockwave(sprites, getCenterX() - 34, y + height - 8, -340));
                if (bossMode && roomRef != null) {
                    roomRef.spawnBossFloorHazard(getCenterX(), 180, 0.30, 0.45, 20);
                }
            } else {
                currentAnimFrame = 6;
            }
            if (stateTimer <= 0) {
                attackPattern = 0;
                classPunishWindow = true;
                stateTimer = cd;
            }
        } else if (attackPattern == 3) {
            vx = 0;
            currentAnimFrame = 4;
            burstTimer -= dt;
            if (burstTimer <= 0 && burstLeft > 0) {
                burstTimer = 0.22;
                burstLeft--;
                // Lob molten slag upward on alternating steep arcs
                double lobSpread = (burstLeft - 1.5) * 0.28;
                double ang = (facingRight ? -Math.PI * 0.28 : -Math.PI * 0.72) + lobSpread;
                projectiles.add(new Projectile(sprites, getCenterX(), y + 10, ang, 315.0,
                        Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 15));
                SoundManager.play(SoundManager.Sound.MAGIC_CAST);
            }
            if (stateTimer <= 0) {
                attackPattern = 0;
                classPunishWindow = true;
                stateTimer = cd;
            }
        } else {
            vx = 0;
            currentAnimFrame = 6;
            if (stateTimer <= 0.55 && stateTimer > 0.35) {
                pressureGauge = 0.0;
                if (roomRef != null) {
                    roomRef.spawnBossFloorHazard(getCenterX() - 120, 120, 0.55, 0.50, 20);
                    roomRef.spawnBossFloorHazard(getCenterX() + 120, 120, 0.55, 0.50, 20);
                }
                for (int i = 0; i < 6; i++) {
                    double a = -Math.PI * 0.85 + (Math.PI * 0.70) * (i / 5.0);
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), a, 240.0,
                            Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 16));
                }
                SoundManager.play(SoundManager.Sound.EXPLOSION);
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
            if (magnetPullTimer > 0) {
                Stroke oldS = g.getStroke();
                g.setStroke(STROKE_2);
                g.setColor(COL_MAG_RING);
                int rad = (int) (36 + magnetPullTimer * 130);
                g.drawOval(rx + width / 2 - rad, ry + height / 2 - rad, rad * 2, rad * 2);
                g.setStroke(oldS);
            }
            if (shutdownValveTimer > 0) {
                int vxScreen = (int) Math.round(shutdownValveWorldX - camX);
                g.setColor(COL_VALVE_GLOW);
                g.fillOval(vxScreen - 10, ry + height - 26, 20, 20);
                g.drawRect(vxScreen - 13, ry + height - 29, 26, 26);
            }
            // Overhead readable brass Boiler Pressure Gauge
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
