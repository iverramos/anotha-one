package entities;

import audio.SoundManager;
import combat.Consumable;
import combat.PlayerClass;
import combat.Weapon;
import rendering.Renderer;
import rendering.SpriteManager;
import utilities.Constants;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Stage 7-5 Sunlit Courtyard Boss: "Aureon, the Last Radiance"
 * Archetype: Duellist Illusionist & Light Controller (Zero walls, zero platforms, zero minions!).
 * Mechanics:
 *  1) Mirage Triumvirate (Shadow Tell): Splits into 3 courtyard positions—the 2 mirages
 *     cast NO marble shadow (Scholar sees a violet rune flaw on real Aureon). Striking or
 *     parrying the real Aureon during windup shatters all mirages & staggers him!
 *  2) Zenith Solar Flare & Colonnade Shadows: Charges a 1.15s radiant pulse across the
 *     courtyard while projecting 2 dark Colonnade Shadow Safe-Zones onto the floor!
 *  3) Fast Solar Rapier Multi-Dash Fencing (Parriable) & kneeling defeat before the Castle Door.
 */
public final class CourtyardBossEnemy extends Enemy {
    public static final String BOSS_NAME = "Aureon, the Last Radiance";

    private static final Color COL_DOUBLE_GOLD  = new Color(250, 212, 110, 145);
    private static final Color COL_REAL_SHADOW  = new Color(16, 12, 24, 180);
    private static final Color COL_SCHOLAR_TELL = new Color(173, 71, 240, 220);
    private static final Color COL_SOLAR_CHARGE = new Color(255, 224, 110, 72);
    private static final Color COL_SHADOW_ZONE  = new Color(18, 16, 30, 185);
    private static final Color COL_SHADOW_RIM   = new Color(150, 242, 255, 195);
    private static final Color COL_PARADISE_CRK = new Color(36, 26, 48, 210);
    private static final BasicStroke STROKE_2   = new BasicStroke(2f);

    private final Renderer renderer;
    private double stateTimer = 0.95;
    private int attackPattern = 0; // 0: Fence Glide, 1: Solar Dash Combo (Parriable), 2: Mirage Triumvirate, 3: 14-Lance Halo, 4: Zenith Solar Flare (Colonnade Shadows)
    private int nextCycle = 1;
    private int currentAnimFrame = 0;
    private boolean phase2Triggered = false;

    private double mirageWindupTimer = 0.0;
    private int mirageStartHp = 0;
    private double mirageX1 = 0, mirageX2 = 0, mirageY = 0;

    private double solarChargeTimer = 0.0;
    private double shadowSafeX1 = 420.0;
    private double shadowSafeX2 = 760.0;

    private PlayerClass observedClass = PlayerClass.KNIGHT;
    private int dashCombosLeft = 0;
    private double dashSubTimer = 0;
    private double parryStunTimer = 0;
    private boolean defeatedKneeling = false;

    public CourtyardBossEnemy(SpriteManager sprites, Renderer renderer, double x, double y) {
        super(sprites, x, y, 50, 58, 2900, 28, 280);
        this.renderer = renderer;
        this.shadowSafeX1 = x - 140.0;
        this.shadowSafeX2 = x + 140.0;
    }

    @Override
    public String getBossBarTitle() { return BOSS_NAME + (phase2Triggered ? " [FADING PARADISE]" : ""); }

    @Override
    public String getIntroDialogueEventId() { return "S7_BOSS_INTRO"; }

    @Override
    public String getEnrageDialogueEventId() { return "S7_BOSS_ENRAGE"; }

    @Override
    public boolean isParryableAttack() { return attackPattern == 1 || mirageWindupTimer > 0; }

    @Override
    public void stunFromParry() {
        boolean knightBonus = (observedClass == PlayerClass.KNIGHT);
        attackPattern = 0;
        dashCombosLeft = 0;
        mirageWindupTimer = 0.0;
        solarChargeTimer = 0.0;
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
        this.mirageWindupTimer = 0.0;
        this.solarChargeTimer = 0.0;
        this.vx = 0;
        this.vy = 0;
        this.hitFlashTimer = 0;
        this.currentAnimFrame = 7;
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        if (defeatedKneeling) return;
        animTimer += dt * 4.8;
        stateTimer -= dt;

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
            currentAnimFrame = 7;
            return;
        }

        // Mirage Counterplay: damaging real Aureon during Mirage Triumvirate shatters clones immediately!
        if (mirageWindupTimer > 0) {
            if (health <= mirageStartHp - 25) {
                mirageWindupTimer = 0.0;
                attackPattern = 0;
                parryStunTimer = 1.35;
                classPunishWindow = true;
                stateTimer = 1.6;
                SoundManager.play(SoundManager.Sound.PARRY_CLANG);
                particles.add(Particle.createImpact(sprites, mirageX1, mirageY, Particle.Type.SPARK));
                particles.add(Particle.createImpact(sprites, mirageX2, mirageY, Particle.Type.SPARK));
                if (observedClass == PlayerClass.SCHOLAR) {
                    triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.SCHOLAR));
                }
                return;
            }
            mirageWindupTimer -= dt;
            if (mirageWindupTimer <= 0 && player != null) {
                double a1 = Math.atan2(player.getCenterY() - mirageY, player.getCenterX() - mirageX1);
                double a2 = Math.atan2(player.getCenterY() - mirageY, player.getCenterX() - mirageX2);
                projectiles.add(new Projectile(sprites, mirageX1, mirageY, a1, 295.0,
                        Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 15));
                projectiles.add(new Projectile(sprites, mirageX2, mirageY, a2, 295.0,
                        Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 15));
                SoundManager.play(SoundManager.Sound.MAGIC_CAST);
            }
        }

        // Zenith Solar Flare countdown -> damages only if standing outside both Colonnade Shadow Zones
        if (solarChargeTimer > 0) {
            solarChargeTimer -= dt;
            if (solarChargeTimer <= 0) {
                SoundManager.play(SoundManager.Sound.EXPLOSION);
                renderer.addShake(0.45, 6);
                if (player != null && !player.isDead() && !player.isInvulnerable()
                        && !utilities.PlaytestCheats.isGodMode()) {
                    double px = player.getCenterX();
                    boolean inShadow = Math.abs(px - shadowSafeX1) <= 60.0 || Math.abs(px - shadowSafeX2) <= 60.0;
                    if (!inShadow) {
                        player.takeDamage(18);
                        player.setVelocity((px >= getCenterX() ? 1 : -1) * 165.0, -240.0);
                    }
                }
            }
        }

        if (observedClass == PlayerClass.KNIGHT && player.getHolyShieldHits() > 0 && attackPattern == 3) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.KNIGHT));
        }
        if (observedClass == PlayerClass.ROGUE && mirageWindupTimer > 0 && player.isDashing()) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.ROGUE));
        }

        // Phase 2 Enrage ("Fading Paradise") at <= 50% HP (0 platforms, 0 walls, 0 minions!)
        if (!phase2Triggered && health <= maxHealth / 2) {
            phase2Triggered = true;
            SoundManager.play(SoundManager.Sound.BOSS_ROAR);
            renderer.addShake(0.60, 7);
            for (int i = 0; i < 14; i++) {
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
            }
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
                attackPattern = nextCycle;
                nextCycle = (nextCycle % 4) + 1;

                if (attackPattern == 1) {
                    dashCombosLeft = phase2Triggered ? 3 : 2;
                    dashSubTimer = 0.35;
                    stateTimer = 1.4;
                    currentAnimFrame = 4;
                    SoundManager.play(SoundManager.Sound.SLASH);
                } else if (attackPattern == 2) {
                    // Mirage Triumvirate: split across 3 positions (clones have no ground shadow)
                    stateTimer = 1.15;
                    currentAnimFrame = 4;
                    mirageWindupTimer = 0.92;
                    mirageStartHp = health;
                    if (roomMap != null) {
                        double desX = player.getCenterX() + (player.getVx() >= 0 ? -135 : 135);
                        Point2D.Double safe = roomMap.findSafeTeleportPos(desX, y, width, height, x, y, roomExtraPlatforms, roomOutdoor);
                        setPosition(safe.x, safe.y);
                        SoundManager.play(SoundManager.Sound.DASH);
                    }
                    mirageX1 = getCenterX() - 155;
                    mirageX2 = getCenterX() + 155;
                    mirageY = getCenterY();
                } else if (attackPattern == 3) {
                    // 14-Lance Radiant Halo
                    stateTimer = 1.05;
                    currentAnimFrame = 5;
                    SoundManager.play(SoundManager.Sound.BOSS_ROAR);
                } else {
                    // Zenith Solar Flare + 2 Colonnade Shadow Safe-Zones
                    stateTimer = 1.35;
                    currentAnimFrame = 6;
                    solarChargeTimer = (observedClass == PlayerClass.RANGER || observedClass == PlayerClass.SCHOLAR) ? 1.40 : 1.15;
                    shadowSafeX1 = Math.max(120, getCenterX() - 175);
                    shadowSafeX2 = getCenterX() + 175;
                    if (observedClass == PlayerClass.RANGER) {
                        triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.RANGER));
                    }
                    SoundManager.play(SoundManager.Sound.ARCANE_CHARGE_HIGH);
                }
            }
        } else if (attackPattern == 1) {
            dashSubTimer -= dt;
            if (dashSubTimer <= 0 && dashCombosLeft > 0) {
                dashCombosLeft--;
                dashSubTimer = 0.34;
                facingRight = player.getCenterX() >= getCenterX();
                currentAnimFrame = 5;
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
        } else if (attackPattern == 3) {
            vx = 0;
            currentAnimFrame = 5;
            if (stateTimer <= 0.65 && stateTimer > 0.45) {
                int bolts = phase2Triggered ? 16 : 12;
                for (int i = 0; i < bolts; i++) {
                    double ang = (Math.PI * 2.0 / bolts) * i;
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), ang, 250.0,
                            Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 17));
                }
                SoundManager.play(SoundManager.Sound.MAGIC_CAST);
            }
            if (stateTimer <= 0) {
                attackPattern = 0;
                classPunishWindow = true;
                stateTimer = cd;
            }
        } else {
            vx *= 0.80;
            currentAnimFrame = (attackPattern == 4) ? 6 : 4;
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
            int kf = Math.min(frames.length - 1, 7);
            drawSpriteWithFlash(g, frames[kf], rx - 7, ry + 8, 64, 50, !facingRight);
            return;
        }
        if (phase2Triggered) {
            drawBossEnrageAura(g, rx, ry, new Color(0xfabc2a));
            g.setColor(COL_PARADISE_CRK);
            g.fillRect(rx - 40, ry + height - 2, width + 80, 4);
        }

        // Zenith Solar Flare charge glow & 2 clear Colonnade Shadow Safe-Zones
        if (solarChargeTimer > 0) {
            g.setColor(COL_SOLAR_CHARGE);
            g.fillRect(0, 0, Constants.VIEW_W, Constants.VIEW_H);
            Stroke oldS = g.getStroke();
            g.setStroke(STROKE_2);
            int s1 = (int) Math.round(shadowSafeX1 - camX);
            int s2 = (int) Math.round(shadowSafeX2 - camX);
            for (int sx : new int[]{s1, s2}) {
                g.setColor(COL_SHADOW_ZONE);
                g.fillRect(sx - 58, ry + height - 12, 116, 12);
                g.setColor(COL_SHADOW_RIM);
                g.drawRect(sx - 58, ry + height - 12, 116, 12);
            }
            g.setStroke(oldS);
        }

        // Ground marble shadow exclusively under the REAL Aureon (none under mirages!)
        g.setColor(COL_REAL_SHADOW);
        g.fillOval(rx + 6, ry + height - 5, width - 12, 8);

        if (mirageWindupTimer > 0) {
            int m1x = (int) Math.round(mirageX1 - camX);
            int m2x = (int) Math.round(mirageX2 - camX);
            g.setColor(COL_DOUBLE_GOLD);
            g.fillOval(m1x - 22, ry + 4, 44, 52);
            g.fillOval(m2x - 22, ry + 4, 44, 52);
            if (observedClass == PlayerClass.SCHOLAR) {
                g.setColor(COL_SCHOLAR_TELL);
                g.drawOval(rx - 4, ry - 4, width + 8, height + 8);
            }
        }
        int f = Math.min(frames.length - 1, Math.max(0, currentAnimFrame));
        drawSpriteWithFlash(g, frames[f], rx - 7, ry - 6, 64, 64, !facingRight);
    }
}
