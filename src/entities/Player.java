package entities;

import audio.SoundManager;
import combat.Consumable;
import combat.DamageNumber;
import combat.PlayerClass;
import combat.SkillBalance;
import combat.Weapon;
import rendering.Renderer;
import rendering.SpriteManager;
import utilities.Constants;
import world.TileMap;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Hero character combining Dungreed's platforming/dash/double-jump with Ultrakill's
 * momentum combat: strict 4-slot [Melee, Ranged, Consumable x2] hotbar, kinetic melee parries,
 * tossed coin ricochets, hyper-velocity hitscans, grappling hook, and 5 playable classes.
 */
public final class Player extends Entity {
    public static final int MAX_FULLNESS = 100;
    public static final int MAX_CONSUMABLE_STACK = 3;
    public static final int MAX_STAT_UPGRADES = 3;
    private static final AlphaComposite ALPHA_IFRAME = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f);
    private static final BasicStroke STROKE_GRAPPLE = new BasicStroke(2.2f);
    private static final Stroke STROKE_1 = new BasicStroke(1f);

    private final SpriteManager sprites;
    private final String heroName;
    private final PlayerClass playerClass;

    // Class-scaled Movement tuning (TILE = 32)
    private final double baseMoveSpeed;
    private static final double JUMP_FORCE = -475.0;
    private static final double GRAVITY = 1320.0;
    private static final double MAX_FALL = 640.0;

    // Dash (Dodge) with Class-Differentiated Recharge Time
    public static final int MAX_DASHES = 2;
    private int maxDashes = MAX_DASHES;
    private int dashCharges = MAX_DASHES;
    private double dashRechargeTimer;
    private final double dashRechargeTime;
    private boolean dashing;
    private double dashTimer;
    private static final double DASH_DURATION = 0.16;
    private static final double DASH_SPEED = 760.0;
    private double dashVx, dashVy;
    private double dashGhostTimer;

    // Ultrakill Coin Ricochet Pouch (Mercenary Exclusive Active Skill)
    private int maxCoins = 0;
    private int coinCharges = 0;
    private double coinRechargeTimer;

    // Strict Melee-Only Kinetic Parry & Impact Hook
    private static final double PARRY_WINDOW = 0.24;
    private static final double PARRY_COOLDOWN_FULL = 1.60;
    private static final double PARRY_COOLDOWN_SUCCESS = 0.45;
    private double parryTimer;
    private double parryCooldown;
    private boolean parryHitTriggered;
    private boolean parryImpactPending;
    private boolean parrySuccessFlag;
    private double parryMsgCooldown;
    private double lastParryX;
    private double lastParryY;

    // Mana Pool, Active Skill [C / MMB], & Ultimate [V / X]
    private double mana;
    private int maxMana;
    private final double manaRegen;
    private double signatureCooldown;
    private double signatureCooldownMax;
    private double lowManaMsgCooldown;
    private double ultimateCharge = 0.0;
    private final List<SkillEffect> pendingSkillEffects = new ArrayList<>();

    // HUD & Cooldown Feedback Timers
    private boolean prevSigReady = true;
    private boolean prevUltReady = false;
    private double skillReadyFlashTimer = 0.0;
    private double ultReadyFlashTimer = 0.0;
    private double skillDenyFlashTimer = 0.0;
    private double ultDenyFlashTimer = 0.0;

    // Class 1 — Knight: Shieldbreaker (Active) & Last Bastion (Ultimate)
    private double shieldbreakerTimer = 0.0;
    private int shieldbreakerDir = 1;
    private final Set<Enemy> shieldbreakerHitSet = new HashSet<>();
    private double lastBastionTimer = 0.0;
    private int bastionAbsorbedDmg = 0;
    private boolean shieldBlockedFlag = false;

    // Class 3 — Scholar: Astral Cataclysm brief levitation channel
    private double scholarUltChannelTimer = 0.0;
    private double scholarUltLockX = 0.0;
    private double scholarUltLockY = 0.0;

    // Class 4 — Rogue: Shadowstep vanish + Death's Invitation sequence + dual-wield
    private double rogueVanishTimer = 0.0;
    private boolean rogueOffhandNext = false;
    private double deathsInvitationTimer = 0.0;
    private int deathsInvitationStrikesLeft = 0;
    private double deathsInvitationStepTimer = 0.0;
    private double deathsInvitationOriginX = 0.0;
    private double deathsInvitationOriginY = 0.0;
    private final Map<Enemy, Integer> deathsInvitationHits = new HashMap<>();
    private Enemy deathsInvitationLastTarget = null;

    // Class 5 — Ranger: Wrath of the Wild windup pose
    private double wrathWindupTimer = 0.0;

    // Jump mechanics (Ground jump + 1 Air Double-Jump)
    private static final int MAX_JUMPS = 2;
    private int jumpsRemaining = MAX_JUMPS;
    private double coyoteTimer;
    private double jumpBufferTimer;
    private boolean droppingThroughPlatform;

    // Strict 4-Slot Hotbar:
    // Slot 1 (index 0): Melee Weapon | Slot 2 (index 1): Ranged/Magic Weapon
    // Slot 3 (consumables[0]) | Slot 4 (consumables[1])
    private Weapon meleeWeapon;
    private Weapon rangedWeapon;
    private int activeWeaponSlot = 0;
    private final Consumable[] consumableSlots = new Consumable[2];
    private final int[] consumableCounts = new int[2];
    private final Set<Integer> ownedWeaponIds = new HashSet<>();
    private final List<Weapon> pendingDroppedWeapons = new ArrayList<>();
    private double aimAngle;
    private double lastMouseWorldX;
    private double lastMouseWorldY;
    private int moonlightSwingCount = 0;
    private int burstShotsQueued = 0;
    private double burstQueueTimer = 0.0;
    private boolean facingRight = true;

    // Stats, Food, Tonic Buffs & Scalding Status DoT (Stage 6)
    private int gold = 0;
    private int fullness = 30;
    private double displayFullness = 30.0;
    private double fullnessDrainFlashTimer = 0;
    private int bonusAttack = 0;
    private double bonusSpeed = 0;
    private double bonusCrit = 0.05; // 5% base crit
    private double iFrameTimer = 0;

    private double manaElixirTimer = 0;
    private double speedTonicTimer = 0;
    private double rageTonicTimer = 0;
    private double scaldingTimer = 0;
    private double scaldingTickTimer = 0;
    private double scaldingSteamTimer = 0;
    private double waterBounceCooldown = 0;

    // Secret Lore Key Items & Journal Unlocks
    private boolean hasMoonArchive = false;
    private boolean journalHeartIsAliveUnlocked = false;

    // Animation (28-frame 64x64 anime/JRPG hero sheet)
    private double animTimer;
    private int walkFrame = 10;
    private double attackPulseTimer = 0.0;
    private double attackAnimTimer = 0.0;
    private double skillAnimTimer = 0.0;
    private double skillAnimMax = 0.36;
    private double ultAnimTimer = 0.0;
    private double ultAnimMax = 0.55;
    private double hurtAnimTimer = 0.0;

    // Melee slash swing / thrust animation
    private double meleeSwingTimer;
    private double meleeSwingDuration = 0.18;
    private int meleeSwingDir = 1;
    private boolean meleeThrustAnim;

    // Charged Bow state
    private static final double BOW_CHARGE_TIME = 0.65;
    private boolean bowCharging;
    private double bowCharge;
    private boolean bowFullCuePlayed;

    public Player(SpriteManager sprites, double x, double y) {
        this(sprites, x, y, "Vanguard", PlayerClass.KNIGHT);
    }

    public Player(SpriteManager sprites, double x, double y, String heroName, PlayerClass playerClass) {
        super(x, y, 20, 28, playerClass != null ? playerClass.maxHp : 100);
        this.sprites = sprites;
        this.heroName = (heroName == null || heroName.trim().isEmpty()) ? "Vanguard" : heroName.trim();
        this.playerClass = (playerClass != null) ? playerClass : PlayerClass.KNIGHT;
        this.baseMoveSpeed = this.playerClass.moveSpeed;
        this.maxDashes = this.playerClass.maxDashes;
        this.dashRechargeTime = this.playerClass.dashRechargeTime;
        this.dashCharges = this.maxDashes;
        this.maxCoins = this.playerClass.maxCoins;
        this.coinCharges = this.maxCoins;
        this.maxMana = this.playerClass.maxMana;
        this.manaRegen = this.playerClass.manaRegen;
        this.mana = this.maxMana;
        this.signatureCooldownMax = this.playerClass.signatureCooldownSec;

        for (Weapon w : this.playerClass.createStartingWeapons()) {
            ownedWeaponIds.add(w.getId());
            if (w.getType() == Weapon.Type.MELEE) {
                this.meleeWeapon = w;
            } else {
                this.rangedWeapon = w;
            }
        }
        if (this.meleeWeapon == null) {
            this.meleeWeapon = Weapon.createShortsword();
            ownedWeaponIds.add(this.meleeWeapon.getId());
        }
        if (this.rangedWeapon == null) {
            this.rangedWeapon = Weapon.createPistol();
            ownedWeaponIds.add(this.rangedWeapon.getId());
        }
        this.activeWeaponSlot = 0;
        // Start with 1 Health Potion in Slot 3 ([3])
        this.consumableSlots[0] = Consumable.HEALTH_POTION;
        this.consumableCounts[0] = 1;
    }

    public void update(double dt, boolean left, boolean right, boolean jumpDown, boolean jumpPressed,
                       boolean downPressed, boolean dashPressed, int mouseAimX, int mouseAimY,
                       List<Projectile> projectiles, List<Particle> particles, List<Enemy> enemies,
                       List<DamageNumber> damageNumbers) {
        // Aim direction
        if (attackPulseTimer > 0) attackPulseTimer = Math.max(0.0, attackPulseTimer - dt);
        double centerX = getCenterX();
        double centerY = getCenterY();
        lastMouseWorldX = mouseAimX;
        lastMouseWorldY = mouseAimY;
        aimAngle = Math.atan2(mouseAimY - centerY, mouseAimX - centerX);
        facingRight = mouseAimX >= centerX;

        // Abyssal Burst-Rifle queued follow-up rounds (rapid 3-round burst!)
        if (burstShotsQueued > 0) {
            burstQueueTimer -= dt;
            if (burstQueueTimer <= 0) {
                burstShotsQueued--;
                burstQueueTimer = 0.065;
                Weapon aw = getActiveWeapon();
                if (aw != null && aw.isBurstRifle() && !aw.isReloading() && aw.getCurrentAmmo() > 0) {
                    aw.consumeAmmo();
                    boolean bc = Math.random() < getEffectiveCritChance();
                    int bd = (int) Math.round((aw.getBaseDamage() + getEffectiveBonusAttack()) * (bc ? 1.75 : 1.0));
                    double spread = (Math.random() - 0.5) * 0.045;
                    SoundManager.play(SoundManager.Sound.RIFLE_SHOT);
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), aimAngle + spread,
                            aw.getProjSpeed(), Projectile.Type.BULLET, Projectile.Owner.PLAYER, bd, bc, 0.0));
                    vx -= Math.cos(aimAngle) * 42.0;
                    if (aw.getCurrentAmmo() <= 0 && aw.startReload()) {
                        SoundManager.play(SoundManager.Sound.RELOAD_START);
                    }
                } else {
                    burstShotsQueued = 0;
                }
            }
        }

        // Timers
        if (hitFlashTimer > 0) hitFlashTimer -= dt;
        if (iFrameTimer > 0) iFrameTimer -= dt;
        if (meleeSwingTimer > 0) meleeSwingTimer = Math.max(0, meleeSwingTimer - dt);
        if (attackAnimTimer > 0) attackAnimTimer = Math.max(0, attackAnimTimer - dt);
        if (skillAnimTimer > 0) skillAnimTimer = Math.max(0, skillAnimTimer - dt);
        if (ultAnimTimer > 0) ultAnimTimer = Math.max(0, ultAnimTimer - dt);
        if (hurtAnimTimer > 0) hurtAnimTimer = Math.max(0, hurtAnimTimer - dt);
        if (skillReadyFlashTimer > 0) skillReadyFlashTimer = Math.max(0, skillReadyFlashTimer - dt);
        if (ultReadyFlashTimer > 0) ultReadyFlashTimer = Math.max(0, ultReadyFlashTimer - dt);
        if (skillDenyFlashTimer > 0) skillDenyFlashTimer = Math.max(0, skillDenyFlashTimer - dt);
        if (ultDenyFlashTimer > 0) ultDenyFlashTimer = Math.max(0, ultDenyFlashTimer - dt);
        if (rogueVanishTimer > 0) rogueVanishTimer = Math.max(0, rogueVanishTimer - dt);
        if (wrathWindupTimer > 0) wrathWindupTimer = Math.max(0, wrathWindupTimer - dt);

        if (parryTimer > 0) parryTimer = Math.max(0, parryTimer - dt);
        if (parryCooldown > 0) parryCooldown = Math.max(0, parryCooldown - dt);
        if (parryMsgCooldown > 0) parryMsgCooldown = Math.max(0, parryMsgCooldown - dt);
        if (lowManaMsgCooldown > 0) lowManaMsgCooldown = Math.max(0, lowManaMsgCooldown - dt);
        if (signatureCooldown > 0) signatureCooldown = Math.max(0, signatureCooldown - dt);
        if (manaElixirTimer > 0) manaElixirTimer = Math.max(0, manaElixirTimer - dt);
        if (speedTonicTimer > 0) speedTonicTimer = Math.max(0, speedTonicTimer - dt);
        if (rageTonicTimer > 0) rageTonicTimer = Math.max(0, rageTonicTimer - dt);
        if (waterBounceCooldown > 0) waterBounceCooldown = Math.max(0, waterBounceCooldown - dt);

        // Stage 6 Boiling Water Scalding DoT status effect
        if (scaldingTimer > 0 && !dead) {
            if (utilities.PlaytestCheats.isGodMode() || lastBastionTimer > 0) {
                scaldingTimer = 0;
                scaldingTickTimer = 0;
            } else {
                scaldingTimer = Math.max(0, scaldingTimer - dt);
                scaldingTickTimer -= dt;
                scaldingSteamTimer -= dt;
                if (scaldingSteamTimer <= 0) {
                    scaldingSteamTimer = 0.16;
                    particles.add(Particle.createDust(sprites, getCenterX() + (Math.random() - 0.5) * 14, y + 6));
                    particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.FIRE));
                }
                if (scaldingTickTimer <= 0) {
                    scaldingTickTimer = 0.78;
                    int burnDmg = 5;
                    health = Math.max(0, health - burnDmg);
                    hitFlashTimer = 0.10;
                    hurtAnimTimer = 0.20;
                    if (health <= 0) {
                        dead = true;
                    }
                    damageNumbers.add(new DamageNumber(getCenterX(), y - 8, "-" + burnDmg + " SCALD", new Color(0xff7722), false));
                }
            }
        }

        if (fullnessDrainFlashTimer > 0) fullnessDrainFlashTimer = Math.max(0, fullnessDrainFlashTimer - dt);
        if (Math.abs(displayFullness - fullness) > 0.1) {
            double rate = 45.0 * dt;
            if (displayFullness > fullness) displayFullness = Math.max(fullness, displayFullness - rate);
            else displayFullness = Math.min(fullness, displayFullness + rate);
        } else {
            displayFullness = fullness;
        }
        // Passive Mana Regen, Passive Ultimate Charge & Infinite Cheat Enforcement
        double effectiveManaRegen = manaRegen + (manaElixirTimer > 0 ? 14.0 : 0.0);
        mana = Math.min(maxMana, mana + effectiveManaRegen * dt);
        if (enemies != null && !enemies.isEmpty() && lastBastionTimer <= 0 && deathsInvitationTimer <= 0) {
            addUltimateCharge(SkillBalance.ULT_PASSIVE_PER_SEC * dt);
        }
        if (utilities.PlaytestCheats.isInfiniteResources()) {
            mana = maxMana;
            signatureCooldown = 0;
            parryCooldown = 0;
            dashCharges = maxDashes;
            dashRechargeTimer = 0;
            ultimateCharge = SkillBalance.ULT_MAX;
            if (playerClass == PlayerClass.MERCENARY) {
                coinCharges = Math.max(4, maxCoins);
            }
            if (meleeWeapon != null) meleeWeapon.refillInstantIfInfinite();
            if (rangedWeapon != null) rangedWeapon.refillInstantIfInfinite();
        }

        // Skill & Ultimate readiness flash detection
        boolean sigReadyNow = (playerClass == PlayerClass.MERCENARY) ? (coinCharges > 0) : (signatureCooldown <= 0.01);
        if (sigReadyNow && !prevSigReady) {
            skillReadyFlashTimer = 0.65;
        }
        prevSigReady = sigReadyNow;

        boolean ultReadyNow = (ultimateCharge >= SkillBalance.ULT_MAX);
        if (ultReadyNow && !prevUltReady) {
            ultReadyFlashTimer = 0.85;
            SoundManager.play(SoundManager.Sound.COIN);
        }
        prevUltReady = ultReadyNow;

        // Weapons cooldowns & firearm reloads (Slot 1 Melee + Slot 2 Ranged)
        Weapon[] pair = { meleeWeapon, rangedWeapon };
        for (Weapon w : pair) {
            if (w != null && w.updateAndCheckReloadDone(dt)) {
                SoundManager.play(SoundManager.Sound.RELOAD_DONE);
                damageNumbers.add(new DamageNumber(getCenterX(), y - 10, "RELOADED", new Color(0x96f2ff), false));
            }
        }

        // Class-Differentiated Dash Recharge (boosted by Speed Tonic)
        if (dashCharges < maxDashes) {
            dashRechargeTimer += dt * (speedTonicTimer > 0 ? 1.40 : 1.0);
            if (dashRechargeTimer >= dashRechargeTime) {
                dashCharges++;
                dashRechargeTimer = 0;
            }
        }
        // Coin Pouch Recharge
        if (coinCharges < maxCoins) {
            coinRechargeTimer += dt;
            if (coinRechargeTimer >= SkillBalance.MERC_COIN_RECHARGE_SEC) {
                coinCharges++;
                coinRechargeTimer = 0;
            }
        }

        // Platform drop-down
        droppingThroughPlatform = downPressed;

        // Scholar Astral Cataclysm brief levitation channel lock
        if (scholarUltChannelTimer > 0) {
            scholarUltChannelTimer = Math.max(0.0, scholarUltChannelTimer - dt);
            dashing = false;
            x = scholarUltLockX;
            y = scholarUltLockY;
            vx = 0.0;
            vy = 0.0;
            animTimer += dt * 10.0;
            walkFrame = 24;
            return;
        }

        // Rogue Death's Invitation shadow blitz freeze
        if (deathsInvitationTimer > 0) {
            dashing = false;
            vx = 0.0;
            vy = 0.0;
            iFrameTimer = Math.max(iFrameTimer, 0.25);
            animTimer += dt * 12.0;
            walkFrame = 24 + (((int) animTimer) % 2);
            return;
        }

        // Knight Shieldbreaker forward lunge bash
        if (shieldbreakerTimer > 0) {
            shieldbreakerTimer = Math.max(0.0, shieldbreakerTimer - dt);
            vx = shieldbreakerDir * SkillBalance.KNIGHT_SHIELD_LUNGE_SPEED;
            vy = Math.min(vy, 0);
            iFrameTimer = Math.max(iFrameTimer, 0.14);
            double strikeX = getCenterX() + shieldbreakerDir * 24.0;
            double strikeY = getCenterY();
            if (enemies != null) {
                for (int i = 0; i < enemies.size(); i++) {
                    Enemy e = enemies.get(i);
                    if (e == null || e.isDead() || shieldbreakerHitSet.contains(e)) continue;
                    if (Math.hypot(e.getCenterX() - strikeX, e.getCenterY() - strikeY) <= SkillBalance.KNIGHT_SHIELD_RANGE) {
                        shieldbreakerHitSet.add(e);
                        int sdmg = SkillBalance.KNIGHT_SHIELD_DMG + getEffectiveBonusAttack() * 2;
                        e.takeDamage(sdmg);
                        e.applySkillStagger(SkillBalance.KNIGHT_SHIELD_STAGGER_SEC);
                        e.applyKnockback(shieldbreakerDir * 340.0, -140.0);
                        addUltimateCharge(Math.min(SkillBalance.ULT_MAX_GAIN_PER_HIT, sdmg * SkillBalance.ULT_PER_DAMAGE_POINT));
                        SoundManager.play(SoundManager.Sound.PARRY_CLANG);
                        SoundManager.play(SoundManager.Sound.HIT);
                        particles.add(Particle.createImpact(sprites, e.getCenterX(), e.getCenterY(), Particle.Type.SPARK));
                        damageNumbers.add(new DamageNumber(e.getCenterX(), e.getY() - 10,
                                "SHIELDBREAK " + utilities.PlaytestCheats.previewScaledDamage(sdmg) + "!",
                                new Color(0xffea78), true));
                    }
                }
            }
            if (shieldbreakerTimer <= 0) {
                vx *= 0.35;
                shieldbreakerHitSet.clear();
            }
            return;
        }

        // Trigger Dash (Dodge)
        if (dashPressed && dashCharges > 0 && !dashing) {
            cancelBowCharge();
            dashCharges--;
            dashing = true;
            dashTimer = DASH_DURATION;
            dashGhostTimer = 0;
            SoundManager.play(SoundManager.Sound.DASH);

            double moveX = (right ? 1 : 0) - (left ? 1 : 0);
            double dAngle;
            if (moveX != 0) {
                dAngle = Math.atan2(0, moveX);
            } else {
                dAngle = aimAngle;
            }
            dashVx = Math.cos(dAngle) * DASH_SPEED;
            dashVy = Math.sin(dAngle) * (DASH_SPEED * 0.4); // horizontal bias
        }

        if (dashing) {
            dashTimer -= dt;
            vx = dashVx;
            vy = dashVy;
            dashGhostTimer += dt;
            if (dashGhostTimer >= 0.035) {
                dashGhostTimer = 0;
                BufferedImage heroFrame = getHeroSprite(19);
                String sheetKey = getHeroSheetKey();
                config.GameConfig.SpriteDef def = sprites.getConfig().getSpriteDef(sheetKey);
                int ox = (def != null) ? def.offsetX : -6;
                int oy = (def != null) ? def.offsetY : -4;
                particles.add(Particle.createDashGhost(sprites, x + ox, y + oy, heroFrame, 32, 32, !facingRight));
            }

            // Dash Attack: damage enemies in path
            Rectangle dashBox = getBounds();
            List<Enemy> __el418 = enemies; for (int __ei418 = 0; __ei418 < __el418.size(); __ei418++) { Enemy e = __el418.get(__ei418); if (e == null) continue;
                if (!e.isDead() && e.getBounds().intersects(dashBox) && e.getHitFlashTimer() <= 0) {
                    int dmg = 22 + getEffectiveBonusAttack();
                    e.takeDamage(dmg);
                    e.applyKnockback(dashVx * 0.5, -110);
                    addUltimateCharge(Math.min(SkillBalance.ULT_MAX_GAIN_PER_HIT, dmg * SkillBalance.ULT_PER_DAMAGE_POINT));
                    SoundManager.play(SoundManager.Sound.HIT);
                    particles.add(Particle.createImpact(sprites, e.getCenterX(), e.getCenterY(), Particle.Type.BLOOD));
                    damageNumbers.add(new DamageNumber(e.getCenterX(), e.getY() - 4, String.valueOf(dmg), Color.YELLOW, false));
                }
            }

            if (dashTimer <= 0) {
                dashing = false;
                vx *= 0.5;
                vy *= 0.5;
            }
        } else {
            // Standard horizontal movement with class agility speed (+ Speed Tonic boost)
            double speed = baseMoveSpeed * (1.0 + bonusSpeed) * (speedTonicTimer > 0 ? 1.35 : 1.0);
            int dir = (right ? 1 : 0) - (left ? 1 : 0);
            vx = dir * speed;

            // Ground check & reset jumps
            if (onGround) {
                coyoteTimer = 0.10;
                jumpsRemaining = MAX_JUMPS;
            } else {
                coyoteTimer -= dt;
            }

            if (jumpPressed) {
                jumpBufferTimer = 0.12;
            } else {
                jumpBufferTimer -= dt;
            }

            // 1. Ground / Coyote Jump
            if (jumpBufferTimer > 0 && coyoteTimer > 0) {
                vy = JUMP_FORCE;
                jumpBufferTimer = 0;
                coyoteTimer = 0;
                onGround = false;
                jumpsRemaining = MAX_JUMPS - 1;
                SoundManager.play(SoundManager.Sound.JUMP);
                particles.add(Particle.createDust(sprites, x + width / 2.0, y + height));
            }
            // 2. Air Double-Jump
            else if (jumpPressed && jumpsRemaining > 0 && coyoteTimer <= 0) {
                jumpsRemaining--;
                vy = JUMP_FORCE * 0.95;
                onGround = false;
                SoundManager.play(SoundManager.Sound.DOUBLE_JUMP);

                particles.add(Particle.createDust(sprites, x + width / 2.0, y + height));
                for (int p = 0; p < 4; p++) {
                    particles.add(Particle.createImpact(sprites, x + width / 2.0, y + height, Particle.Type.SPARK));
                }
            }

            // Variable jump height
            if (!jumpDown && vy < -180) {
                vy *= 0.65;
            }

            vy = Math.min(MAX_FALL, vy + GRAVITY * dt);

            // Animation frame (28-frame anime sheet: 0..3 Walk, 4..9 Run, 10..15 Idle, 16..18 Jump/Apex/Fall, 19 Dash)
            if (dir != 0 && onGround) {
                if (speed < 255.0) {
                    animTimer += dt * 9.0;
                    walkFrame = ((int) animTimer) % 4;
                } else {
                    animTimer += dt * 14.0;
                    walkFrame = 4 + (((int) animTimer) % 6);
                }
            } else {
                animTimer += dt * 6.0;
                walkFrame = 10 + (((int) animTimer) % 6);
            }
        }
    }

    /**
     * Advances multi-tick persistent player Ultimates (Knight Last Bastion aura/counter-wave
     * and Rogue Death's Invitation chain blitz) cleanly with full room/beam context.
     */
    public void updateSkillStates(double dt, TileMap map, List<Enemy> enemies, List<Particle> particles,
                                  List<DamageNumber> damageNumbers, List<BeamEffect> beams, Renderer renderer) {
        if (lastBastionTimer > 0) {
            lastBastionTimer = Math.max(0.0, lastBastionTimer - dt);
            if (lastBastionTimer <= 0) {
                // Defensive shockwave / counterattack when Last Bastion ends
                int endDmg = SkillBalance.KNIGHT_ULT_END_BASE_DMG
                        + Math.min(SkillBalance.KNIGHT_ULT_END_MAX_BONUS, bastionAbsorbedDmg * 2)
                        + getEffectiveBonusAttack();
                double rad = SkillBalance.KNIGHT_ULT_END_RADIUS;
                SoundManager.play(SoundManager.Sound.EXPLOSION);
                SoundManager.play(SoundManager.Sound.HOLY_SHIELD);
                if (renderer != null) renderer.addShake(0.32, 7);
                if (beams != null) {
                    beams.add(BeamEffect.createShockwave(getCenterX(), getCenterY(), rad,
                            new Color(0xfabc2a), Color.WHITE, 9.5f, 0.38));
                }
                if (enemies != null) {
                    for (int i = 0; i < enemies.size(); i++) {
                        Enemy e = enemies.get(i);
                        if (e == null || e.isDead()) continue;
                        if (Math.hypot(e.getCenterX() - getCenterX(), e.getCenterY() - getCenterY()) <= rad) {
                            e.takeDamage(endDmg);
                            double kbDir = e.getCenterX() >= getCenterX() ? 1.0 : -1.0;
                            e.applyKnockback(kbDir * 320.0, -160.0);
                            e.applySkillStagger(0.75);
                            if (damageNumbers != null) {
                                damageNumbers.add(new DamageNumber(e.getCenterX(), e.getY() - 10,
                                        "BASTION " + utilities.PlaytestCheats.previewScaledDamage(endDmg) + "!",
                                        new Color(0xffea78), true));
                            }
                        }
                    }
                }
                bastionAbsorbedDmg = 0;
            }
        }

        if (deathsInvitationTimer > 0) {
            deathsInvitationTimer = Math.max(0.0, deathsInvitationTimer - dt);
            deathsInvitationStepTimer -= dt;
            if (deathsInvitationStepTimer <= 0 && deathsInvitationStrikesLeft > 0) {
                deathsInvitationStepTimer = SkillBalance.ROGUE_ULT_STRIKE_INTERVAL;
                deathsInvitationStrikesLeft--;

                Enemy target = pickDeathsInvitationTarget(enemies);
                if (target != null) {
                    // Leave a shadow afterimage at current spot before snapping to target
                    if (particles != null) {
                        BufferedImage ghostImg = getHeroSprite(24);
                        particles.add(Particle.createDashGhost(sprites, x - 6, y - 4, ghostImg, 32, 32, !facingRight));
                    }
                    double sideOff = ((deathsInvitationStrikesLeft & 1) == 0) ? -22.0 : 22.0;
                    double tx = target.getCenterX() + sideOff - width * 0.5;
                    double ty = target.getY();
                    if (map != null) {
                        Point2D.Double safe = map.findSafeTeleportPos(tx, ty, width, height, x, y, null, true);
                        x = safe.x;
                        y = safe.y;
                    } else {
                        x = tx;
                        y = ty;
                    }
                    facingRight = (target.getCenterX() >= getCenterX());
                    int prevHits = deathsInvitationHits.getOrDefault(target, 0);
                    deathsInvitationHits.put(target, prevHits + 1);
                    deathsInvitationLastTarget = target;

                    int sdmg = SkillBalance.ROGUE_ULT_STRIKE_DMG + getEffectiveBonusAttack();
                    target.takeDamage(sdmg);
                    SoundManager.play(SoundManager.Sound.SLASH);
                    SoundManager.play(SoundManager.Sound.HIT);
                    double hitAng = (deathsInvitationStrikesLeft & 1) == 0 ? -0.55 : 0.55;
                    if (particles != null) {
                        particles.add(Particle.createSlash(sprites, target.getCenterX(), target.getCenterY(), hitAng, 1.38));
                        particles.add(Particle.createImpact(sprites, target.getCenterX(), target.getCenterY(), Particle.Type.SPARK));
                    }
                    if (beams != null) {
                        beams.add(new BeamEffect(target.getCenterX() - 26, target.getCenterY() - 18,
                                target.getCenterX() + 26, target.getCenterY() + 18,
                                new Color(0x62db58), new Color(0xad47f0), 4.0f, 0.22));
                    }
                    if (damageNumbers != null) {
                        damageNumbers.add(new DamageNumber(target.getCenterX(), target.getY() - 8,
                                utilities.PlaytestCheats.previewScaledDamage(sdmg) + "!",
                                new Color(0x62db58), true));
                    }
                } else {
                    deathsInvitationStrikesLeft = 0;
                    deathsInvitationTimer = 0.0;
                }
            }

            if (deathsInvitationTimer <= 0 || deathsInvitationStrikesLeft <= 0) {
                deathsInvitationTimer = 0.0;
                deathsInvitationStrikesLeft = 0;
                // Dramatic Finishing Sever around current / last target
                double fx = (deathsInvitationLastTarget != null && !deathsInvitationLastTarget.isDead())
                        ? deathsInvitationLastTarget.getCenterX() : getCenterX();
                double fy = (deathsInvitationLastTarget != null && !deathsInvitationLastTarget.isDead())
                        ? deathsInvitationLastTarget.getCenterY() : getCenterY();
                if (beams != null) {
                    beams.add(BeamEffect.createShockwave(fx, fy, SkillBalance.ROGUE_ULT_FINISHER_RADIUS,
                            new Color(0x62db58), new Color(0xad47f0), 8.5f, 0.34));
                }
                if (particles != null) {
                    particles.add(Particle.createSlash(sprites, fx, fy, -0.65, 1.65));
                    particles.add(Particle.createSlash(sprites, fx, fy, 0.65, 1.65));
                }
                int finDmg = SkillBalance.ROGUE_ULT_FINISHER_DMG + getEffectiveBonusAttack() * 2;
                if (enemies != null) {
                    for (int i = 0; i < enemies.size(); i++) {
                        Enemy e = enemies.get(i);
                        if (e == null || e.isDead()) continue;
                        if (Math.hypot(e.getCenterX() - fx, e.getCenterY() - fy) <= SkillBalance.ROGUE_ULT_FINISHER_RADIUS) {
                            e.takeDamage(finDmg);
                            e.applyKnockback((e.getCenterX() >= fx ? 1 : -1) * 240.0, -150.0);
                            if (damageNumbers != null) {
                                damageNumbers.add(new DamageNumber(e.getCenterX(), e.getY() - 12,
                                        "INVITATION " + utilities.PlaytestCheats.previewScaledDamage(finDmg) + "!",
                                        new Color(0xd68cff), true));
                            }
                        }
                    }
                }
                SoundManager.play(SoundManager.Sound.EXPLOSION);
                if (renderer != null) renderer.addShake(0.32, 7);
                iFrameTimer = Math.max(iFrameTimer, 0.45);
                deathsInvitationHits.clear();
                deathsInvitationLastTarget = null;
            }
        }
    }

    private Enemy pickDeathsInvitationTarget(List<Enemy> enemies) {
        if (enemies == null || enemies.isEmpty()) return null;
        Enemy best = null;
        double bestDist = SkillBalance.ROGUE_ULT_SEARCH_RADIUS;
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < enemies.size(); i++) {
                Enemy e = enemies.get(i);
                if (e == null || e.isDead()) continue;
                int hits = deathsInvitationHits.getOrDefault(e, 0);
                if (e.getBossBarTitle() != null && hits >= SkillBalance.ROGUE_ULT_MAX_STRIKES_PER_BOSS) continue;
                if (pass == 0 && e == deathsInvitationLastTarget) continue;
                double d = Math.hypot(e.getCenterX() - deathsInvitationOriginX, e.getCenterY() - deathsInvitationOriginY);
                if (d < bestDist) {
                    bestDist = d;
                    best = e;
                }
            }
            if (best != null) break;
        }
        return best;
    }

    public boolean tryTossCoin(List<TossedCoin> coins) {
        if (dead || playerClass != PlayerClass.MERCENARY || coins == null) return false;
        boolean inf = utilities.PlaytestCheats.isInfiniteResources();
        if (!inf && coinCharges <= 0) return false;
        if (!inf) coinCharges--;
        double launchVx = vx * 0.55 + Math.cos(aimAngle) * 145.0;
        double launchVy = -355.0 + Math.sin(aimAngle) * 60.0;
        coins.add(new TossedCoin(getCenterX(), getCenterY() - 8, launchVx, launchVy));
        SoundManager.play(SoundManager.Sound.COIN);
        return true;
    }

    public boolean tryParry(List<Projectile> projectiles, List<Enemy> enemies, List<Particle> particles,
                            List<DamageNumber> damageNumbers, Renderer renderer) {
        if (dead || parryCooldown > 0) return false;
        if (!isHoldingMeleeWeapon()) {
            if (parryMsgCooldown <= 0) {
                parryMsgCooldown = 0.45;
                SoundManager.play(SoundManager.Sound.UI_CLICK);
                damageNumbers.add(new DamageNumber(getCenterX(), y - 10, "MELEE ONLY!", new Color(0xff9a2e), true));
            }
            return false;
        }
        Weapon heldMelee = getActiveWeapon();
        parryTimer = (heldMelee != null && heldMelee.hasGenerousParryWindow()) ? (PARRY_WINDOW + 0.14) : PARRY_WINDOW;
        parryCooldown = PARRY_COOLDOWN_FULL;
        parryHitTriggered = false;
        SoundManager.play(SoundManager.Sound.SLASH);

        double px = getCenterX() + Math.cos(aimAngle) * 28;
        double py = getCenterY() + Math.sin(aimAngle) * 28;
        particles.add(Particle.createSlash(sprites, px, py, aimAngle, 1.25));

        double parryRadius = 66.0 * playerClass.parryRangeMult;
        boolean parried = false;
        java.util.List<Enemy> __el596 = enemies; for (int __ei596 = 0; __ei596 < __el596.size(); __ei596++) { Enemy e = __el596.get(__ei596); if (e == null) continue;
            if (e.isDead()) continue;
            if (Math.hypot(e.getCenterX() - px, e.getCenterY() - py) <= parryRadius) {
                boolean strikeParried = e.isParryableAttack();
                if (strikeParried) {
                    e.stunFromParry();
                }
                int bashDmg = (strikeParried ? 46 : ((playerClass == PlayerClass.KNIGHT) ? 34 : 20)) + bonusAttack;
                e.takeDamage(bashDmg);
                e.applyKnockback(Math.cos(aimAngle) * 320, -110);
                damageNumbers.add(new DamageNumber(e.getCenterX(), e.getY() - 6, bashDmg + (strikeParried ? "!" : ""),
                        strikeParried ? new Color(0xffea78) : new Color(0x3ad6f2), strikeParried));
                if (strikeParried && !parryHitTriggered) {
                    triggerParrySuccess((getCenterX() + e.getCenterX()) * 0.5, (getCenterY() + e.getCenterY()) * 0.5,
                            particles, damageNumbers, renderer);
                }
                parried = true;
            }
        }
        return checkActiveParry(projectiles, enemies, particles, damageNumbers, renderer) || parried;
    }

    public boolean checkActiveParry(List<Projectile> projectiles, List<Enemy> enemies, List<Particle> particles,
                                    List<DamageNumber> damageNumbers, Renderer renderer) {
        // Strict Rule: projectile reflection & attack parries occur ONLY during active melee parry window!
        if (parryTimer <= 0 || !isHoldingMeleeWeapon()) return false;

        double radius = 66.0 * playerClass.parryRangeMult;
        boolean parriedAny = false;
        double parryPointX = getCenterX();
        double parryPointY = getCenterY();

        if (projectiles != null) {
            for (Projectile p : projectiles) {
                if (!p.isActive() || p.getOwner() != Projectile.Owner.ENEMY) continue;
                if (Math.hypot(p.getX() - getCenterX(), p.getY() - getCenterY()) <= radius) {
                    double refAngle = aimAngle;
                    Enemy nearest = findNearestEnemy(enemies, p.getX(), p.getY(), 520.0);
                    if (nearest != null) {
                        refAngle = Math.atan2(nearest.getCenterY() - p.getY(), nearest.getCenterX() - p.getX());
                    }
                    int refDmg = Math.max(48, (int) Math.round(p.getDamage() * 2.8) + bonusAttack);
                    p.reflect(refAngle, 600.0, refDmg);
                    parryPointX = p.getX();
                    parryPointY = p.getY();
                    parriedAny = true;
                }
            }
        }

        if (enemies != null) {
            java.util.List<Enemy> __el647 = enemies; for (int __ei647 = 0; __ei647 < __el647.size(); __ei647++) { Enemy e = __el647.get(__ei647); if (e == null) continue;
                if (e.isDead()) continue;
                if (Math.hypot(e.getCenterX() - getCenterX(), e.getCenterY() - getCenterY()) <= radius * 1.1) {
                    if (e.isParryableAttack()) {
                        e.stunFromParry();
                        int counterDmg = 46 + bonusAttack * 2;
                        e.takeDamage(counterDmg);
                        e.applyKnockback((e.getCenterX() >= getCenterX() ? 1 : -1) * 320, -120);
                        damageNumbers.add(new DamageNumber(e.getCenterX(), e.getY() - 8, counterDmg + "!", new Color(0xffea78), true));
                        parryPointX = (getCenterX() + e.getCenterX()) * 0.5;
                        parryPointY = (getCenterY() + e.getCenterY()) * 0.5;
                        parriedAny = true;
                    }
                }
            }
        }

        if (parriedAny && !parryHitTriggered) {
            triggerParrySuccess(parryPointX, parryPointY, particles, damageNumbers, renderer);
            return true;
        }
        return false;
    }

    private void triggerParrySuccess(double px, double py, List<Particle> particles,
                                     List<DamageNumber> damageNumbers, Renderer renderer) {
        parryHitTriggered = true;
        parryImpactPending = true;
        parrySuccessFlag = true;
        parryCooldown = Math.min(parryCooldown, PARRY_COOLDOWN_SUCCESS);
        lastParryX = px;
        lastParryY = py;
        heal(playerClass == PlayerClass.KNIGHT ? 18 : 12);
        dashCharges = Math.min(maxDashes, dashCharges + 1);
        iFrameTimer = Math.max(iFrameTimer, 0.42);
        addUltimateCharge(SkillBalance.ULT_ON_PARRY_BONUS);
        SoundManager.play(SoundManager.Sound.PARRY_CLANG);
        if (renderer != null) renderer.addShake(0.24, 7);
        for (int i = 0; i < 6; i++) {
            particles.add(Particle.createImpact(sprites, px, py, Particle.Type.SPARK));
        }
        damageNumbers.add(new DamageNumber(getCenterX(), y - 10, "+PARRY!", new Color(0xffea78), true));
    }

    public boolean tryReload() {
        Weapon w = getActiveWeapon();
        if (dead || w == null) return false;
        if (w.startReload()) {
            SoundManager.play(SoundManager.Sound.RELOAD_START);
            return true;
        }
        return false;
    }

    public boolean handleSignatureInput(boolean sigPressed, boolean sigDown, double dt,
                                        TileMap map, List<Rectangle> extraPlatforms, List<Enemy> enemies,
                                        List<TossedCoin> coins, List<Projectile> projectiles, List<Particle> particles,
                                        List<DamageNumber> damageNumbers, List<BeamEffect> beams, Renderer renderer) {
        if (dead) return false;
        return sigPressed && trySignature(map, extraPlatforms, enemies, coins, projectiles, particles, damageNumbers, beams, renderer);
    }

    public void trySpecial(TileMap map, List<Rectangle> extraPlatforms, List<Enemy> enemies,
                           List<TossedCoin> coins, List<Projectile> projectiles, List<Particle> particles,
                           List<DamageNumber> damageNumbers, Renderer renderer) {
        trySignature(map, extraPlatforms, enemies, coins, projectiles, particles, damageNumbers, null, renderer);
    }

    public List<SkillEffect> pollPendingSkillEffects() {
        if (pendingSkillEffects.isEmpty()) return Collections.emptyList();
        List<SkillEffect> out = new ArrayList<>(pendingSkillEffects);
        pendingSkillEffects.clear();
        return out;
    }

    /**
     * Executes the class's single Active Skill [C / MMB]:
     * 1. Knight: Shieldbreaker | 2. Mercenary: Coin Toss | 3. Scholar: Gravity Well
     * 4. Rogue: Shadowstep | 5. Ranger: Thorn Snare.
     */
    public boolean trySignature(TileMap map, List<Rectangle> extraPlatforms, List<Enemy> enemies,
                                List<TossedCoin> coins, List<Projectile> projectiles, List<Particle> particles,
                                List<DamageNumber> damageNumbers, List<BeamEffect> beams, Renderer renderer) {
        return trySignature(map, extraPlatforms, enemies, coins, projectiles, particles, damageNumbers, beams, null, renderer);
    }

    public boolean trySignature(TileMap map, List<Rectangle> extraPlatforms, List<Enemy> enemies,
                                List<TossedCoin> coins, List<Projectile> projectiles, List<Particle> particles,
                                List<DamageNumber> damageNumbers, List<BeamEffect> beams,
                                List<SkillEffect> skillEffects, Renderer renderer) {
        if (dead) return false;
        boolean inf = utilities.PlaytestCheats.isInfiniteResources();
        if (playerClass != PlayerClass.MERCENARY && !inf && signatureCooldown > 0) {
            skillDenyFlashTimer = 0.35;
            SoundManager.play(SoundManager.Sound.UI_CLICK);
            return false;
        }
        signatureCooldownMax = playerClass.signatureCooldownSec;

        switch (playerClass) {
            case KNIGHT: {
                int cost = SkillBalance.KNIGHT_ACTIVE_MANA;
                if (!inf && mana < cost) {
                    triggerLowManaFeedback(damageNumbers, true);
                    return false;
                }
                if (!inf) mana -= cost;
                signatureCooldown = inf ? 0.0 : signatureCooldownMax;
                shieldbreakerDir = (Math.cos(aimAngle) >= 0) ? 1 : -1;
                facingRight = (shieldbreakerDir >= 0);
                shieldbreakerTimer = SkillBalance.KNIGHT_SHIELD_LUNGE_DUR;
                shieldbreakerHitSet.clear();
                skillAnimMax = 0.28;
                skillAnimTimer = 0.28;
                SoundManager.play(SoundManager.Sound.DASH);
                SoundManager.play(SoundManager.Sound.PARRY_CLANG);
                if (renderer != null) renderer.addShake(0.18, 5);
                if (beams != null) {
                    beams.add(BeamEffect.createShockwave(getCenterX() + shieldbreakerDir * 24.0, getCenterY(),
                            56.0, new Color(0xfabc2a), Color.WHITE, 6.0f, 0.20));
                }
                if (particles != null) {
                    for (int i = 0; i < 6; i++) {
                        particles.add(Particle.createImpact(sprites, getCenterX() + shieldbreakerDir * 16.0,
                                getCenterY(), Particle.Type.SPARK));
                    }
                }
                if (damageNumbers != null) {
                    damageNumbers.add(new DamageNumber(getCenterX(), y - 10, "SHIELDBREAKER!", new Color(0xfabc2a), true));
                }
                return true;
            }
            case MERCENARY: {
                if (!tryTossCoin(coins)) {
                    skillDenyFlashTimer = 0.35;
                    if (damageNumbers != null) {
                        damageNumbers.add(new DamageNumber(getCenterX(), y - 8, "NO COINS", Color.GRAY, false));
                    }
                    SoundManager.play(SoundManager.Sound.UI_CLICK);
                    return false;
                }
                signatureCooldown = 0.0;
                skillAnimMax = 0.22;
                skillAnimTimer = 0.22;
                return true;
            }
            case SCHOLAR: {
                int cost = SkillBalance.SCHOLAR_ACTIVE_MANA;
                if (!inf && mana < cost) {
                    triggerLowManaFeedback(damageNumbers, true);
                    return false;
                }
                if (!inf) mana -= cost;
                signatureCooldown = inf ? 0.0 : signatureCooldownMax;
                double dx = lastMouseWorldX - getCenterX();
                double dy = lastMouseWorldY - getCenterY();
                double d = Math.hypot(dx, dy);
                double tx = getCenterX() + Math.cos(aimAngle) * 145.0;
                double ty = getCenterY() + Math.sin(aimAngle) * 145.0;
                if (d > 8.0) {
                    double clamped = Math.min(SkillBalance.SCHOLAR_WELL_CAST_RANGE, d);
                    tx = getCenterX() + (dx / d) * clamped;
                    ty = getCenterY() + (dy / d) * clamped;
                }
                if (map != null) {
                    tx = Math.max(48.0, Math.min(map.getPixelWidth() - 48.0, tx));
                    ty = Math.max(48.0, Math.min(map.getPixelHeight() - 48.0, ty));
                }
                SkillEffect well = SkillEffect.createGravityWell(this, sprites, tx, ty, getEffectiveBonusAttack());
                emitSkillEffect(well, skillEffects);
                skillAnimMax = 0.34;
                skillAnimTimer = 0.34;
                SoundManager.play(SoundManager.Sound.ARCANE_CHARGE_MID);
                if (beams != null) {
                    beams.add(new BeamEffect(getCenterX(), getCenterY(), tx, ty,
                            new Color(0xad47f0), new Color(0x96f2ff), 4.0f, 0.22));
                }
                if (damageNumbers != null) {
                    damageNumbers.add(new DamageNumber(tx, ty - 14, "GRAVITY WELL!", new Color(0xd68cff), true));
                }
                return true;
            }
            case ROGUE: {
                int cost = SkillBalance.ROGUE_ACTIVE_MANA;
                if (!inf && mana < cost) {
                    triggerLowManaFeedback(damageNumbers, true);
                    return false;
                }
                if (!inf) mana -= cost;
                signatureCooldown = inf ? 0.0 : signatureCooldownMax;
                double startX = getCenterX();
                double startY = getCenterY();
                double dx = Math.cos(aimAngle);
                double dy = Math.sin(aimAngle) * 0.45;
                double len = Math.max(0.001, Math.hypot(dx, dy));
                dx /= len;
                dy /= len;

                double targetDist = SkillBalance.ROGUE_SHADOWSTEP_DIST;
                if (map != null) {
                    for (double d = 12.0; d <= SkillBalance.ROGUE_SHADOWSTEP_DIST; d += 12.0) {
                        double px = startX + dx * d;
                        double py = startY + dy * d;
                        int col = (int) (px / Constants.TILE);
                        int row = (int) (py / Constants.TILE);
                        if (TileMap.isSolid(map.getForeground(col, row))) {
                            targetDist = Math.max(0.0, d - 18.0);
                            break;
                        }
                    }
                }
                double goalX = startX + dx * targetDist - width * 0.5;
                double goalY = startY + dy * targetDist - height * 0.5;
                if (map != null) {
                    Point2D.Double safe = map.findSafeTeleportPos(goalX, goalY, width, height, x, y, extraPlatforms, true);
                    goalX = safe.x;
                    goalY = safe.y;
                }
                // Disappear shadow puff + shadow afterimage trail along dash path
                if (particles != null) {
                    BufferedImage shadowImg = getHeroSprite(22);
                    for (int gIdx = 0; gIdx < 5; gIdx++) {
                        double t = gIdx / 4.0;
                        double gx = x + (goalX - x) * t;
                        double gy = y + (goalY - y) * t;
                        particles.add(Particle.createDashGhost(sprites, gx - 6, gy - 4, shadowImg, 32, 32, !facingRight));
                    }
                }
                x = goalX;
                y = goalY;
                double endX = getCenterX();
                double endY = getCenterY();
                facingRight = (endX >= startX);
                iFrameTimer = Math.max(iFrameTimer, SkillBalance.ROGUE_SHADOWSTEP_IFRAMES);
                rogueVanishTimer = 0.24;
                skillAnimMax = 0.34;
                skillAnimTimer = 0.34;

                if (beams != null) {
                    beams.add(new BeamEffect(startX, startY, endX, endY, new Color(0x62db58), new Color(0xad47f0), 6.5f, 0.26));
                }
                SoundManager.play(SoundManager.Sound.DASH);
                SoundManager.play(SoundManager.Sound.SLASH);

                // Strike every enemy crossed along the Shadowstep segment
                double segDx = endX - startX;
                double segDy = endY - startY;
                double segLen = Math.max(1.0, Math.hypot(segDx, segDy));
                int stepDmg = SkillBalance.ROGUE_SHADOWSTEP_DMG + getEffectiveBonusAttack() * 2;
                if (enemies != null) {
                    for (int i = 0; i < enemies.size(); i++) {
                        Enemy e = enemies.get(i);
                        if (e == null || e.isDead()) continue;
                        double ex = e.getCenterX() - startX;
                        double ey = e.getCenterY() - startY;
                        double proj = (ex * segDx + ey * segDy) / segLen;
                        if (proj >= -16.0 && proj <= segLen + 16.0) {
                            double perp = Math.abs(ex * (-segDy / segLen) + ey * (segDx / segLen));
                            if (perp <= SkillBalance.ROGUE_SHADOWSTEP_HALF_W + e.getWidth() * 0.35) {
                                e.takeDamage(stepDmg);
                                e.applyKnockback((segDx >= 0 ? 1 : -1) * 180.0, -95.0);
                                addUltimateCharge(Math.min(SkillBalance.ULT_MAX_GAIN_PER_HIT, stepDmg * SkillBalance.ULT_PER_DAMAGE_POINT));
                                if (particles != null) {
                                    particles.add(Particle.createSlash(sprites, e.getCenterX(), e.getCenterY(), aimAngle, 1.35));
                                    particles.add(Particle.createImpact(sprites, e.getCenterX(), e.getCenterY(), Particle.Type.SPARK));
                                }
                                if (damageNumbers != null) {
                                    damageNumbers.add(new DamageNumber(e.getCenterX(), e.getY() - 8,
                                            "SHADOW " + utilities.PlaytestCheats.previewScaledDamage(stepDmg) + "!",
                                            new Color(0x62db58), true));
                                }
                            }
                        }
                    }
                }
                return true;
            }
            case RANGER: {
                int cost = SkillBalance.RANGER_ACTIVE_MANA;
                if (!inf && mana < cost) {
                    triggerLowManaFeedback(damageNumbers, true);
                    return false;
                }
                if (!inf) mana -= cost;
                signatureCooldown = inf ? 0.0 : signatureCooldownMax;
                cancelBowCharge();
                double dx = lastMouseWorldX - getCenterX();
                double dy = lastMouseWorldY - getCenterY();
                double dist = Math.hypot(dx, dy);
                double throwAng = (dist > 6.0) ? Math.atan2(dy, dx) : aimAngle;
                double spd = Math.min(420.0, Math.max(210.0, dist * 1.4));
                SkillEffect snare = SkillEffect.createThornSnare(this, sprites,
                        getCenterX() + Math.cos(throwAng) * 12, getCenterY(),
                        Math.cos(throwAng) * spd, Math.sin(throwAng) * spd - 140.0, getEffectiveBonusAttack());
                emitSkillEffect(snare, skillEffects);
                skillAnimMax = 0.32;
                skillAnimTimer = 0.32;
                SoundManager.play(SoundManager.Sound.BOW_SHOOT);
                if (damageNumbers != null) {
                    damageNumbers.add(new DamageNumber(getCenterX(), y - 10, "THORN SNARE!", new Color(0x62db58), true));
                }
                return true;
            }
        }
        return false;
    }

    /**
     * Executes the class's single Ultimate Ability [V / X] when Ultimate Charge == 100%.
     * 1. Knight: Last Bastion | 2. Mercenary: Fortune's End | 3. Scholar: Astral Cataclysm
     * 4. Rogue: Death's Invitation | 5. Ranger: Wrath of the Wild.
     */
    public boolean tryUltimate(TileMap map, List<Enemy> enemies, List<Particle> particles,
                               List<DamageNumber> damageNumbers, List<BeamEffect> beams,
                               List<SkillEffect> skillEffects, Renderer renderer) {
        if (dead) return false;
        boolean inf = utilities.PlaytestCheats.isInfiniteResources();
        if (!inf && ultimateCharge < SkillBalance.ULT_MAX) {
            ultDenyFlashTimer = 0.40;
            SoundManager.play(SoundManager.Sound.UI_CLICK);
            if (damageNumbers != null) {
                damageNumbers.add(new DamageNumber(getCenterX(), y - 12,
                        "ULT " + (int) Math.floor(ultimateCharge) + "%", new Color(0xa8b6cc), false));
            }
            return false;
        }
        if (!inf) {
            ultimateCharge = 0.0;
        }
        ultAnimMax = 0.55;
        ultAnimTimer = 0.55;

        switch (playerClass) {
            case KNIGHT: {
                lastBastionTimer = SkillBalance.KNIGHT_ULT_DURATION;
                bastionAbsorbedDmg = 0;
                iFrameTimer = Math.max(iFrameTimer, 0.55);
                SoundManager.play(SoundManager.Sound.HOLY_SHIELD);
                SoundManager.play(SoundManager.Sound.BOSS_ROAR);
                if (renderer != null) renderer.addShake(0.28, 6);
                if (beams != null) {
                    beams.add(BeamEffect.createShockwave(getCenterX(), getCenterY(), SkillBalance.KNIGHT_ULT_OPEN_RADIUS,
                            new Color(0xfabc2a), Color.WHITE, 9.0f, 0.34));
                }
                int openDmg = SkillBalance.KNIGHT_ULT_OPEN_DMG + getEffectiveBonusAttack();
                if (enemies != null) {
                    for (int i = 0; i < enemies.size(); i++) {
                        Enemy e = enemies.get(i);
                        if (e == null || e.isDead()) continue;
                        if (Math.hypot(e.getCenterX() - getCenterX(), e.getCenterY() - getCenterY()) <= SkillBalance.KNIGHT_ULT_OPEN_RADIUS) {
                            e.takeDamage(openDmg);
                            e.applyKnockback((e.getCenterX() >= getCenterX() ? 1 : -1) * 260.0, -110.0);
                            if (damageNumbers != null) {
                                damageNumbers.add(new DamageNumber(e.getCenterX(), e.getY() - 8,
                                        utilities.PlaytestCheats.previewScaledDamage(openDmg) + "!", new Color(0xfabc2a), true));
                            }
                        }
                    }
                }
                if (damageNumbers != null) {
                    damageNumbers.add(new DamageNumber(getCenterX(), y - 14, "LAST BASTION!", new Color(0xffea78), true));
                }
                return true;
            }
            case MERCENARY: {
                SkillEffect fort = SkillEffect.createFortunesEnd(this, sprites,
                        getCenterX(), getCenterY() - 20.0, getEffectiveBonusAttack());
                emitSkillEffect(fort, skillEffects);
                SoundManager.play(SoundManager.Sound.COIN);
                SoundManager.play(SoundManager.Sound.ARCANE_CHARGE_HIGH);
                if (damageNumbers != null) {
                    damageNumbers.add(new DamageNumber(getCenterX(), y - 14, "FORTUNE'S END!", new Color(0xfabc2a), true));
                }
                return true;
            }
            case SCHOLAR: {
                double dx = lastMouseWorldX - getCenterX();
                double dy = lastMouseWorldY - getCenterY();
                double d = Math.hypot(dx, dy);
                double tx = getCenterX() + Math.cos(aimAngle) * 165.0;
                double ty = getCenterY() + Math.sin(aimAngle) * 165.0;
                if (d > 8.0) {
                    double clamped = Math.min(SkillBalance.SCHOLAR_ULT_CAST_RANGE, d);
                    tx = getCenterX() + (dx / d) * clamped;
                    ty = getCenterY() + (dy / d) * clamped;
                }
                if (map != null) {
                    tx = Math.max(48.0, Math.min(map.getPixelWidth() - 48.0, tx));
                    ty = Math.max(48.0, Math.min(map.getPixelHeight() - 48.0, ty));
                }
                scholarUltChannelTimer = SkillBalance.SCHOLAR_ULT_CHANNEL_SEC;
                scholarUltLockX = x;
                scholarUltLockY = y;
                SkillEffect cat = SkillEffect.createAstralCataclysm(this, sprites, tx, ty, getEffectiveBonusAttack());
                emitSkillEffect(cat, skillEffects);
                SoundManager.play(SoundManager.Sound.ARCANE_CHARGE_HIGH);
                if (damageNumbers != null) {
                    damageNumbers.add(new DamageNumber(getCenterX(), y - 14, "ASTRAL CATACLYSM!", new Color(0xd68cff), true));
                }
                return true;
            }
            case ROGUE: {
                deathsInvitationOriginX = getCenterX();
                deathsInvitationOriginY = getCenterY();
                deathsInvitationHits.clear();
                deathsInvitationLastTarget = null;
                deathsInvitationStrikesLeft = SkillBalance.ROGUE_ULT_STRIKE_COUNT;
                deathsInvitationStepTimer = 0.0; // first strike immediately
                deathsInvitationTimer = SkillBalance.ROGUE_ULT_STRIKE_COUNT * SkillBalance.ROGUE_ULT_STRIKE_INTERVAL + 0.08;
                iFrameTimer = Math.max(iFrameTimer, deathsInvitationTimer + 0.35);
                SoundManager.play(SoundManager.Sound.DASH);
                if (damageNumbers != null) {
                    damageNumbers.add(new DamageNumber(getCenterX(), y - 14, "DEATH'S INVITATION!", new Color(0x62db58), true));
                }
                return true;
            }
            case RANGER: {
                int dirSign = (Math.cos(aimAngle) >= 0) ? 1 : -1;
                facingRight = (dirSign >= 0);
                wrathWindupTimer = SkillBalance.RANGER_ULT_WINDUP_SEC;
                SkillEffect wrath = SkillEffect.createWrathOfTheWild(this, sprites,
                        getCenterX(), y + height, dirSign, getEffectiveBonusAttack());
                emitSkillEffect(wrath, skillEffects);
                SoundManager.play(SoundManager.Sound.BOSS_ROAR);
                if (damageNumbers != null) {
                    damageNumbers.add(new DamageNumber(getCenterX(), y - 14, "WRATH OF THE WILD!", new Color(0x3ad6f2), true));
                }
                return true;
            }
        }
        return false;
    }

    private void emitSkillEffect(SkillEffect eff, List<SkillEffect> directList) {
        if (eff == null) return;
        if (directList != null) {
            directList.add(eff);
        } else {
            pendingSkillEffects.add(eff);
        }
    }

    private void triggerLowManaFeedback(List<DamageNumber> damageNumbers, boolean activeSkill) {
        if (activeSkill) skillDenyFlashTimer = 0.35;
        SoundManager.play(SoundManager.Sound.UI_CLICK);
        if (damageNumbers != null) {
            damageNumbers.add(new DamageNumber(getCenterX(), y - 8, "LOW MANA", new Color(0x66b8ff), false));
        }
    }

    /**
     * Handles held vs released attack input cleanly (supports Charge Bow, Hitscan Coin Ricochet, Melee Swing, & Firearms).
     */
    public void handleAttackInput(boolean attackDown, double dt, TileMap map, List<Projectile> projectiles,
                                  List<Particle> particles, List<Enemy> enemies, List<DamageNumber> damageNumbers,
                                  List<TossedCoin> coins, List<BeamEffect> beams, Renderer renderer,
                                  TrainingDummy dummy, ui.TutorialManager tutorial) {
        Weapon w = getActiveWeapon();
        if (dashing || deathsInvitationTimer > 0 || scholarUltChannelTimer > 0 || shieldbreakerTimer > 0 || w == null) {
            cancelBowCharge();
            return;
        }

        if (w.getId() == 2) {
            if (attackDown) {
                if (!bowCharging) {
                    if (!w.canAttack()) return;
                    bowCharging = true;
                    bowCharge = 0;
                    bowFullCuePlayed = false;
                } else {
                    bowCharge = Math.min(1.0, bowCharge + dt / BOW_CHARGE_TIME);
                    if (bowCharge >= 1.0 && !bowFullCuePlayed) {
                        bowFullCuePlayed = true;
                        SoundManager.play(SoundManager.Sound.UI_CLICK);
                        particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY() - 10, Particle.Type.SPARK));
                    }
                }
            } else if (bowCharging) {
                fireChargedBow(w, bowCharge, projectiles, particles);
                cancelBowCharge();
            }
            return;
        }

        cancelBowCharge();
        if (attackDown) {
            tryAttack(map, projectiles, particles, enemies, damageNumbers, coins, beams, renderer, dummy, tutorial);
        }
    }

    public void handleAttackInput(boolean attackDown, double dt, List<Projectile> projectiles, List<Particle> particles,
                                  List<Enemy> enemies, List<DamageNumber> damageNumbers,
                                  TrainingDummy dummy, ui.TutorialManager tutorial) {
        handleAttackInput(attackDown, dt, null, projectiles, particles, enemies, damageNumbers,
                null, null, null, dummy, tutorial);
    }

    private void fireChargedBow(Weapon w, double charge, List<Projectile> projectiles, List<Particle> particles) {
        w.triggerCooldown();
        attackAnimTimer = 0.22;
        boolean fullCharge = charge >= 1.0;
        boolean isCrit = fullCharge;
        double chargeDmgMult = fullCharge ? 1.75 : (0.55 + 0.45 * charge);
        int totalDamage = Math.max(1, (int) Math.round((w.getBaseDamage() + getEffectiveBonusAttack()) * chargeDmgMult));

        double speedMult = fullCharge ? 1.25 : (0.60 + 0.40 * charge);
        double gravScale = fullCharge ? 0.65 : (1.35 - 0.35 * charge);
        double spawnX = getCenterX() + Math.cos(aimAngle) * 10;
        double spawnY = getCenterY() + Math.sin(aimAngle) * 10;

        SoundManager.play(SoundManager.Sound.BOW_SHOOT);
        projectiles.add(new Projectile(sprites, spawnX, spawnY, aimAngle, w.getProjSpeed() * speedMult,
                Projectile.Type.ARROW, Projectile.Owner.PLAYER, totalDamage, isCrit, gravScale));

        if (fullCharge) {
            for (int i = 0; i < 3; i++) {
                particles.add(Particle.createImpact(sprites, spawnX, spawnY, Particle.Type.SPARK));
            }
        }
    }

    public void cancelBowCharge() {
        bowCharging = false;
        bowCharge = 0;
        bowFullCuePlayed = false;
    }

    public void tryAttack(List<Projectile> projectiles, List<Particle> particles, List<Enemy> enemies, List<DamageNumber> damageNumbers) {
        tryAttack(null, projectiles, particles, enemies, damageNumbers, null, null, null, null, null);
    }

    public void tryAttack(TileMap map, List<Projectile> projectiles, List<Particle> particles, List<Enemy> enemies,
                          List<DamageNumber> damageNumbers, List<TossedCoin> coins, List<BeamEffect> beams,
                          Renderer renderer, TrainingDummy dummy, ui.TutorialManager tutorial) {
        Weapon w = getActiveWeapon();
        if (dashing || deathsInvitationTimer > 0 || scholarUltChannelTimer > 0 || shieldbreakerTimer > 0 || w == null) return;

        if (w.usesAmmo()) {
            if (w.isReloading()) return;
            if (w.getCurrentAmmo() <= 0) {
                if (w.startReload()) SoundManager.play(SoundManager.Sound.RELOAD_START);
                return;
            }
        }
        if (!w.canAttack()) return;
        attackPulseTimer = 0.16;
        attackAnimTimer = 0.22;

        if (w.usesMana()) {
            boolean inf = utilities.PlaytestCheats.isInfiniteResources();
            if (!inf && mana < w.getManaCost()) {
                if (lowManaMsgCooldown <= 0) {
                    lowManaMsgCooldown = 0.45;
                    SoundManager.play(SoundManager.Sound.UI_CLICK);
                    damageNumbers.add(new DamageNumber(getCenterX(), y - 8,
                            "LOW MANA (" + w.getManaCost() + " MP)", new Color(0x66b8ff), false));
                }
                return;
            }
            if (!inf) mana -= w.getManaCost();
        }

        if (w.getId() == 2) {
            fireChargedBow(w, 0.0, projectiles, particles);
            return;
        }

        if (w.usesAmmo()) {
            w.consumeAmmo();
        }
        w.triggerCooldown();

        double pCenterX = getCenterX();
        double pCenterY = getCenterY();

        boolean isCrit = Math.random() < getEffectiveCritChance();
        double critMult = isCrit ? 1.75 : 1.0;
        int totalDamage = (int) Math.round((w.getBaseDamage() + getEffectiveBonusAttack()) * critMult);

        if (w.getType() == Weapon.Type.MELEE) {
            meleeThrustAnim = w.isThrustWeapon();
            SoundManager.play(SoundManager.Sound.SLASH);
            meleeSwingDuration = Math.min(0.24, Math.max(0.12, w.getCooldownTime() * 0.65));
            meleeSwingTimer = meleeSwingDuration;
            meleeSwingDir = -meleeSwingDir;
            rogueOffhandNext = !rogueOffhandNext;

            double slashScale = w.isThrustWeapon() ? 1.48
                    : ((w.getId() == 1 || w.getId() == 9) ? 1.38 : (w.getId() == 5 ? 0.90 : 1.10));

            double slashDist = w.getRange() * 0.68;
            double slashX = pCenterX + Math.cos(aimAngle) * slashDist;
            double slashY = pCenterY + Math.sin(aimAngle) * slashDist;
            particles.add(Particle.createSlash(sprites, slashX, slashY, aimAngle, slashScale));

            if (w.isThrustWeapon() && beams != null) {
                Color thrustCol = (w.getId() == 21) ? new Color(0xe62e3d) : new Color(0x96f2ff);
                beams.add(new BeamEffect(pCenterX, pCenterY, pCenterX + Math.cos(aimAngle) * w.getRange(),
                        pCenterY + Math.sin(aimAngle) * w.getRange(),
                        thrustCol, Color.WHITE, w.getId() == 21 ? 3.2f : 4.0f, 0.12));
                vx += Math.cos(aimAngle) * (w.getId() == 21 ? 95.0 : 115.0);
            }
            if (w.getId() == 20) {
                // Moonlight Greatsword: launches short-range luminous crescent arc on every 3rd swing!
                moonlightSwingCount++;
                if (moonlightSwingCount >= 3) {
                    moonlightSwingCount = 0;
                    SoundManager.play(SoundManager.Sound.ARCANE_BURST);
                    int waveDmg = (int) Math.round(totalDamage * 0.85);
                    projectiles.add(new Projectile(sprites, slashX, slashY, aimAngle, w.getProjSpeed(),
                            Projectile.Type.MOON_CRESCENT, Projectile.Owner.PLAYER, waveDmg, true, 0.0));
                    if (renderer != null) renderer.addShake(0.14, 4);
                }
            } else if (w.getId() == 22) {
                // Thunder War-Hammer: ground-slam thunder shockwave with high stagger & knockback!
                SoundManager.play(SoundManager.Sound.EXPLOSION);
                SoundManager.play(SoundManager.Sound.ARCANE_ZAP);
                if (renderer != null) renderer.addShake(0.22, 6);
                if (beams != null) {
                    beams.add(BeamEffect.createShockwave(slashX, slashY, 108.0,
                            new Color(0x3ad6f2), new Color(0xffea78), 7.5f, 0.28));
                }
                List<Enemy> __el1221 = enemies; for (int __ei1221 = 0; __ei1221 < __el1221.size(); __ei1221++) { Enemy se = __el1221.get(__ei1221); if (se == null) continue;
                    if (se.isDead()) continue;
                    double sdist = Math.hypot(se.getCenterX() - slashX, se.getCenterY() - slashY);
                    if (sdist <= 112.0) {
                        int shockDmg = Math.max(18, (int) Math.round(totalDamage * 0.45));
                        se.takeDamage(shockDmg);
                        double dirX = (se.getCenterX() >= pCenterX) ? 1.0 : -1.0;
                        se.applyKnockback(dirX * 390.0, -210.0);
                        damageNumbers.add(new DamageNumber(se.getCenterX(), se.getY() - 10,
                                "THUNDER " + shockDmg + "!", new Color(0x96f2ff), true));
                    }
                }
            }
            if (w.getId() == 8 || w.getId() == 9 || w.getId() == 20) {
                for (int k = 0; k < 3; k++) {
                    particles.add(Particle.createImpact(sprites, slashX, slashY, Particle.Type.SPARK));
                }
            }

            double hitCone = w.isThrustWeapon() ? Math.toRadians(36) : Math.toRadians(65);
            List<Enemy> __el1241 = enemies; for (int __ei1241 = 0; __ei1241 < __el1241.size(); __ei1241++) { Enemy e = __el1241.get(__ei1241); if (e == null) continue;
                if (e.isDead()) continue;
                double dx = e.getCenterX() - pCenterX;
                double dy = e.getCenterY() - pCenterY;
                double dist = Math.hypot(dx, dy);

                if (dist <= w.getRange() + e.getWidth() / 2.0) {
                    double targetAngle = Math.atan2(dy, dx);
                    double angleDiff = Math.abs(normalizeAngle(targetAngle - aimAngle));
                    if (angleDiff < hitCone) {
                        boolean guarded = e.blocksFrontalHit(pCenterX, pCenterY);
                        int dealt = guarded ? Math.max(1, (int) Math.round(totalDamage * 0.20)) : totalDamage;
                        e.takeDamage(dealt);
                        addUltimateCharge(Math.min(SkillBalance.ULT_MAX_GAIN_PER_HIT, dealt * SkillBalance.ULT_PER_DAMAGE_POINT));
                        double kx = Math.cos(aimAngle) * (w.isThrustWeapon() ? 330 : 280) * (guarded ? 0.35 : 1.0);
                        double ky = Math.sin(aimAngle) * 200 - 70;
                        e.applyKnockback(kx, ky);
                        SoundManager.play(guarded ? SoundManager.Sound.PARRY_CLANG : SoundManager.Sound.HIT);
                        particles.add(Particle.createImpact(sprites, e.getCenterX(), e.getCenterY(),
                                guarded ? Particle.Type.SPARK : Particle.Type.BLOOD));
                        int shownDmg = utilities.PlaytestCheats.previewScaledDamage(dealt);
                        damageNumbers.add(new DamageNumber(e.getCenterX(), e.getY() - 4,
                                guarded ? ("GUARD " + shownDmg) : (shownDmg + (isCrit ? "!" : "")),
                                guarded ? new Color(0x9cb4cc) : (isCrit ? new Color(0xfabc2a) : Color.YELLOW),
                                !guarded && isCrit));
                    }
                }
            }

            if (dummy != null) {
                double dx = dummy.getCenterX() - pCenterX;
                double dy = dummy.getCenterY() - pCenterY;
                double dist = Math.hypot(dx, dy);
                if (dist <= w.getRange() + dummy.getWidth() / 2.0) {
                    double targetAngle = Math.atan2(dy, dx);
                    double angleDiff = Math.abs(normalizeAngle(targetAngle - aimAngle));
                    if (angleDiff < hitCone) {
                        dummy.onHit(totalDamage, pCenterX < dummy.getCenterX(), particles, damageNumbers);
                        if (tutorial != null) tutorial.notifyDummyHit();
                    }
                }
            }
        } else if (w.isHitscan()) {
            fireHitscanWeapon(w, map, projectiles, particles, enemies, damageNumbers, coins, beams, renderer, dummy, tutorial);
        } else if (w.getType() == Weapon.Type.RANGED) {
            if (w.getId() == 6) {
                SoundManager.play(SoundManager.Sound.BOW_SHOOT);
                projectiles.add(new Projectile(sprites, pCenterX, pCenterY, aimAngle, w.getProjSpeed(),
                        Projectile.Type.ARROW, Projectile.Owner.PLAYER, totalDamage, isCrit, 1.0));
            } else if (w.getId() == 10) {
                // Aether Machine-Pistol: hyper-crisp rapid firearm round
                SoundManager.play(SoundManager.Sound.GUN_SHOOT);
                double jitter = (Math.random() - 0.5) * 0.05;
                projectiles.add(new Projectile(sprites, pCenterX, pCenterY, aimAngle + jitter, w.getProjSpeed(),
                        Projectile.Type.BULLET, Projectile.Owner.PLAYER, totalDamage, isCrit, 1.0));
            } else if (w.getId() == 14) {
                // Sawed-Off Scattergun: 6-pellet cone + Ultrakill recoil jump boost!
                SoundManager.play(SoundManager.Sound.SHOTGUN_BLAST);
                if (renderer != null) renderer.addShake(0.16, 5);
                for (int i = 0; i < 6; i++) {
                    double spread = (i - 2.5) * 0.085;
                    projectiles.add(new Projectile(sprites, pCenterX, pCenterY, aimAngle + spread, w.getProjSpeed(),
                            Projectile.Type.BULLET, Projectile.Owner.PLAYER, totalDamage, isCrit, 1.0));
                }
                vx -= Math.cos(aimAngle) * 155;
                vy -= Math.sin(aimAngle) * 120;
            } else if (w.getId() == 23) {
                // Clockwork Crossbow: high-velocity piercing steel bolt
                SoundManager.play(SoundManager.Sound.BOW_SHOOT);
                SoundManager.play(SoundManager.Sound.RELOAD_START);
                projectiles.add(new Projectile(sprites, pCenterX, pCenterY, aimAngle, w.getProjSpeed(),
                        Projectile.Type.PIERCING_BOLT, Projectile.Owner.PLAYER, totalDamage, isCrit, 0.0));
            } else if (w.isBurstRifle()) {
                // Abyssal Burst-Rifle: 3-round rapid burst with sharp recoil!
                SoundManager.play(SoundManager.Sound.RIFLE_SHOT);
                if (renderer != null) renderer.addShake(0.10, 3);
                projectiles.add(new Projectile(sprites, pCenterX, pCenterY, aimAngle, w.getProjSpeed(),
                        Projectile.Type.BULLET, Projectile.Owner.PLAYER, totalDamage, isCrit, 0.0));
                vx -= Math.cos(aimAngle) * 58.0;
                burstShotsQueued = Math.min(2, w.getCurrentAmmo());
                burstQueueTimer = 0.065;
            } else {
                SoundManager.play(SoundManager.Sound.GUN_SHOOT);
                projectiles.add(new Projectile(sprites, pCenterX, pCenterY, aimAngle, w.getProjSpeed(),
                        Projectile.Type.BULLET, Projectile.Owner.PLAYER, totalDamage, isCrit, 1.0));
            }
        } else if (w.getType() == Weapon.Type.MAGIC) {
            if (w.isStormcallGrimoire()) {
                // Stormcall Grimoire: calls an instant vertical sky-to-target lightning bolt!
                double strikeX = lastMouseWorldX;
                double strikeY = lastMouseWorldY;
                Enemy snapTarget = findNearestEnemy(enemies, strikeX, strikeY, 130.0);
                if (snapTarget != null) {
                    strikeX = snapTarget.getCenterX();
                    strikeY = snapTarget.getCenterY();
                } else {
                    Enemy fallback = findNearestEnemy(enemies, pCenterX, pCenterY, 440.0);
                    if (fallback != null && Math.hypot(strikeX - pCenterX, strikeY - pCenterY) < 40.0) {
                        strikeX = fallback.getCenterX();
                        strikeY = fallback.getCenterY();
                    }
                }
                double topY = Math.max(12.0, strikeY - 340.0);
                SoundManager.play(SoundManager.Sound.ARCANE_ZAP);
                SoundManager.play(SoundManager.Sound.EXPLOSION);
                if (renderer != null) renderer.addShake(0.24, 6);
                if (beams != null) {
                    beams.add(new BeamEffect(strikeX, topY, strikeX, strikeY + 18,
                            new Color(0x3ad6f2), Color.WHITE, 14.0f, 0.30));
                    beams.add(BeamEffect.createShockwave(strikeX, strikeY, 64.0,
                            new Color(0x3ad6f2), new Color(0xffea78), 5.5f, 0.26));
                }
                for (int k = 0; k < 6; k++) {
                    particles.add(Particle.createImpact(sprites, strikeX, strikeY, Particle.Type.SPARK));
                }
                java.util.List<Enemy> __el1355 = enemies; for (int __ei1355 = 0; __ei1355 < __el1355.size(); __ei1355++) { Enemy se = __el1355.get(__ei1355); if (se == null) continue;
                    if (se.isDead()) continue;
                    if (Math.abs(se.getCenterX() - strikeX) <= 52.0 && Math.abs(se.getCenterY() - strikeY) <= 120.0) {
                        se.takeDamage(totalDamage);
                        se.applyKnockback((se.getCenterX() >= strikeX ? 1 : -1) * 180.0, -160.0);
                        damageNumbers.add(new DamageNumber(se.getCenterX(), se.getY() - 8,
                                "STORM " + totalDamage + "!", new Color(0x96f2ff), true));
                    }
                }
            } else {
                SoundManager.play(SoundManager.Sound.MAGIC_CAST);
                if (w.getId() == 7) {
                    projectiles.add(new Projectile(sprites, pCenterX, pCenterY, aimAngle, w.getProjSpeed(),
                            Projectile.Type.DARK_ORB, Projectile.Owner.PLAYER, totalDamage, isCrit, 1.0));
                    particles.add(Particle.createImpact(sprites, pCenterX, pCenterY, Particle.Type.SPARK));
                } else if (w.isHomingMagic()) {
                    // Void Grimoire: homing void magic bolts!
                    for (int i = -1; i <= 1; i++) {
                        projectiles.add(new Projectile(sprites, pCenterX, pCenterY, aimAngle + i * 0.24, w.getProjSpeed() * 0.88,
                                Projectile.Type.HOMING_VOID, Projectile.Owner.PLAYER, totalDamage, isCrit, 0.0));
                    }
                } else {
                    projectiles.add(new Projectile(sprites, pCenterX, pCenterY, aimAngle, w.getProjSpeed(),
                            Projectile.Type.FIREBALL, Projectile.Owner.PLAYER, totalDamage, isCrit, 1.0));
                }
            }
        }

        // Trigger M1 Garand PING + automatic reload on empty clip!
        if (w.usesAmmo() && w.getCurrentAmmo() <= 0) {
            if (w.hasGarandPing()) {
                SoundManager.play(SoundManager.Sound.GARAND_PING);
                damageNumbers.add(new DamageNumber(getCenterX(), y - 16, "PING!", Color.WHITE, true));
            }
            if (w.startReload()) {
                SoundManager.play(SoundManager.Sound.RELOAD_START);
            }
        }
    }

    private void fireHitscanWeapon(Weapon w, TileMap map, List<Projectile> projectiles, List<Particle> particles,
                                   List<Enemy> enemies, List<DamageNumber> damageNumbers, List<TossedCoin> coins,
                                   List<BeamEffect> beams, Renderer renderer, TrainingDummy dummy, ui.TutorialManager tutorial) {
        if (w.isRifle()) {
            SoundManager.play(SoundManager.Sound.RIFLE_SHOT);
        } else {
            SoundManager.play(w.getType() == Weapon.Type.MAGIC ? SoundManager.Sound.MAGIC_CAST : SoundManager.Sound.GUN_SHOOT);
        }
        double ox = getCenterX() + Math.cos(aimAngle) * 12;
        double oy = getCenterY() + Math.sin(aimAngle) * 12;
        double dx = Math.cos(aimAngle);
        double dy = Math.sin(aimAngle);
        double maxDist = 780.0;

        Color tracerOuter = (w.getId() == 13 || w.getId() == 15) ? new Color(0x3ad6f2)
                : (w.getId() == 16 ? new Color(0xff9a2e) : new Color(0xfabc2a));

        // 1. Check Tossed Coin Ricochet First!
        TossedCoin hitCoin = null;
        double bestCoinProj = maxDist;
        if (coins != null) {
            for (TossedCoin c : coins) {
                if (!c.isActive()) continue;
                if (c.distanceToRay(ox, oy, dx, dy, maxDist) <= c.getHitRadius()) {
                    double proj = (c.getX() - ox) * dx + (c.getY() - oy) * dy;
                    if (proj < bestCoinProj) {
                        bestCoinProj = proj;
                        hitCoin = c;
                    }
                }
            }
        }

        if (hitCoin != null) {
            SoundManager.play(SoundManager.Sound.COIN);
            if (renderer != null) renderer.addShake(0.20, 6);
            double curX = ox, curY = oy;
            int chains = 0;
            while (hitCoin != null) {
                hitCoin.deactivate();
                chains++;
                if (beams != null) {
                    beams.add(new BeamEffect(curX, curY, hitCoin.getX(), hitCoin.getY(), new Color(0xfabc2a), Color.WHITE, 4.5f, 0.24));
                }
                particles.add(Particle.createImpact(sprites, hitCoin.getX(), hitCoin.getY(), Particle.Type.SPARK));
                curX = hitCoin.getX();
                curY = hitCoin.getY();

                // Chain onto next nearest active coin!
                TossedCoin nextCoin = null;
                double nextDist = 420.0;
                for (TossedCoin c : coins) {
                    if (!c.isActive()) continue;
                    double cd = Math.hypot(c.getX() - curX, c.getY() - curY);
                    if (cd < nextDist) { nextDist = cd; nextCoin = c; }
                }
                hitCoin = nextCoin;
            }

            double classMult = (playerClass == PlayerClass.MERCENARY) ? 1.25 : 1.0;
            int ricochetDmg = (int) Math.round((w.getBaseDamage() + getEffectiveBonusAttack()) * (2.0 + 0.5 * (chains - 1)) * classMult);

            // Multi-target coin-shot ricochet chaining across up to 3 nearby enemies
            List<Enemy> hitTargets = new ArrayList<>();
            double beamStartX = curX, beamStartY = curY;
            int maxSplits = (enemies != null) ? SkillBalance.MERC_SHOT_CHAIN_MAX_ENEMIES : 0;
            for (int split = 0; split < maxSplits; split++) {
                Enemy splitTarget = null;
                double bestD = (split == 0) ? 680.0 : SkillBalance.MERC_RICOCHET_RANGE;
                for (int ei = 0; ei < enemies.size(); ei++) {
                    Enemy cand = enemies.get(ei);
                    if (cand == null || cand.isDead() || hitTargets.contains(cand)) continue;
                    double d = Math.hypot(cand.getCenterX() - beamStartX, cand.getCenterY() - beamStartY);
                    if (d < bestD) {
                        bestD = d;
                        splitTarget = cand;
                    }
                }
                if (splitTarget == null) break;
                hitTargets.add(splitTarget);
                int splitDmg = (split == 0) ? ricochetDmg : Math.max(12, (int) Math.round(ricochetDmg * Math.pow(0.75, split)));
                if (beams != null) {
                    beams.add(new BeamEffect(beamStartX, beamStartY, splitTarget.getCenterX(), splitTarget.getCenterY(),
                            new Color(0xfabc2a), Color.WHITE, Math.max(3.5f, 5.5f - split), 0.28));
                }
                splitTarget.takeDamage(splitDmg);
                splitTarget.applyKnockback((splitTarget.getCenterX() >= beamStartX ? 1 : -1) * 240, -85);
                addUltimateCharge(Math.min(SkillBalance.ULT_MAX_GAIN_PER_HIT, splitDmg * SkillBalance.ULT_PER_DAMAGE_POINT * 0.5));
                SoundManager.play(SoundManager.Sound.HIT);
                particles.add(Particle.createImpact(sprites, splitTarget.getCenterX(), splitTarget.getCenterY(), Particle.Type.SPARK));
                damageNumbers.add(new DamageNumber(splitTarget.getCenterX(), splitTarget.getY() - 8,
                        (chains > 1 ? "+" + chains + "x RICOCHET " : "RICOCHET ") + utilities.PlaytestCheats.previewScaledDamage(splitDmg) + "!",
                        new Color(0xffea78), true));
                beamStartX = splitTarget.getCenterX();
                beamStartY = splitTarget.getCenterY();
            }
            if (hitTargets.isEmpty() && dummy != null) {
                if (beams != null) {
                    beams.add(new BeamEffect(curX, curY, dummy.getCenterX(), dummy.getCenterY(), new Color(0xfabc2a), Color.WHITE, 5.0f, 0.28));
                }
                dummy.onHit(ricochetDmg, dummy.getCenterX() > curX, particles, damageNumbers);
                if (tutorial != null) tutorial.notifyDummyHit();
            } else if (hitTargets.isEmpty() && beams != null) {
                beams.add(new BeamEffect(curX, curY, curX + 180, curY - 120, new Color(0xfabc2a), Color.WHITE, 4.0f, 0.20));
            }
            return;
        }

        // 2. Standard Hyper-Velocity Raycast to Walls & Enemies
        double endX = ox + dx * maxDist;
        double endY = oy + dy * maxDist;
        double wallDist = maxDist;
        if (map != null) {
            for (double d = 8; d <= maxDist; d += 8) {
                double px = ox + dx * d;
                double py = oy + dy * d;
                int col = (int) (px / Constants.TILE);
                int row = (int) (py / Constants.TILE);
                if (TileMap.isSolid(map.getForeground(col, row))) {
                    wallDist = d;
                    endX = px;
                    endY = py;
                    particles.add(Particle.createImpact(sprites, px, py, Particle.Type.SPARK));
                    break;
                }
            }
        }

        boolean isCrit = Math.random() < getEffectiveCritChance();
        int dmg = (int) Math.round((w.getBaseDamage() + getEffectiveBonusAttack()) * (isCrit ? 1.75 : 1.0));
        boolean piercing = w.isPiercing();
        if (renderer != null && (w.getId() == 15 || w.getId() == 16)) renderer.addShake(0.14, 4);

        List<Enemy> hitList = new ArrayList<>();
        double closestHit = wallDist;
        java.util.List<Enemy> __el1507 = enemies; for (int __ei1507 = 0; __ei1507 < __el1507.size(); __ei1507++) { Enemy e = __el1507.get(__ei1507); if (e == null) continue;
            if (e.isDead()) continue;
            double ex = e.getCenterX() - ox;
            double ey = e.getCenterY() - oy;
            double proj = ex * dx + ey * dy;
            if (proj >= 0 && proj <= wallDist) {
                double perp = Math.abs(ex * (-dy) + ey * dx);
                if (perp <= Math.max(e.getWidth(), e.getHeight()) * 0.55) {
                    if (piercing) {
                        hitList.add(e);
                    } else if (proj < closestHit) {
                        closestHit = proj;
                        hitList.clear();
                        hitList.add(e);
                    }
                }
            }
        }

        if (!piercing && !hitList.isEmpty()) {
            endX = ox + dx * closestHit;
            endY = oy + dy * closestHit;
        }

        for (Enemy e : hitList) {
            boolean guarded = !isCrit && !piercing && e.blocksFrontalHit(ox, oy);
            int dealt = guarded ? Math.max(1, (int) Math.round(dmg * 0.20)) : dmg;
            e.takeDamage(dealt);
            addUltimateCharge(Math.min(SkillBalance.ULT_MAX_GAIN_PER_HIT, dealt * SkillBalance.ULT_PER_DAMAGE_POINT));
            e.applyKnockback(dx * (guarded ? 90 : 220), -50);
            SoundManager.play(guarded ? SoundManager.Sound.PARRY_CLANG : SoundManager.Sound.HIT);
            particles.add(Particle.createImpact(sprites, e.getCenterX(), e.getCenterY(),
                    guarded ? Particle.Type.SPARK : ((e instanceof SlimeEnemy) ? Particle.Type.SLIME : Particle.Type.BLOOD)));
            int shownDmg = utilities.PlaytestCheats.previewScaledDamage(dealt);
            damageNumbers.add(new DamageNumber(e.getCenterX(), e.getY() - 4,
                    guarded ? ("GUARD " + shownDmg) : (shownDmg + (isCrit ? "!" : "")),
                    guarded ? new Color(0x9cb4cc) : (isCrit ? new Color(0xfabc2a) : Color.YELLOW), !guarded && isCrit));
        }

        if (dummy != null && (piercing || hitList.isEmpty())) {
            double ex = dummy.getCenterX() - ox;
            double ey = dummy.getCenterY() - oy;
            double proj = ex * dx + ey * dy;
            if (proj >= 0 && proj <= closestHit && Math.abs(ex * (-dy) + ey * dx) <= 22.0) {
                dummy.onHit(dmg, dx >= 0, particles, damageNumbers);
                if (tutorial != null) tutorial.notifyDummyHit();
                if (!piercing) {
                    endX = dummy.getCenterX();
                    endY = dummy.getCenterY();
                }
            }
        }

        if (beams != null) {
            beams.add(new BeamEffect(ox, oy, endX, endY, tracerOuter, Color.WHITE, piercing ? 4.5f : 3.0f, piercing ? 0.22 : 0.14));
        }
    }

    private static Enemy findNearestEnemy(List<Enemy> enemies, double x, double y, double maxRange) {
        if (enemies == null) return null;
        Enemy best = null;
        double bestDist = maxRange;
        java.util.List<Enemy> __el1568 = enemies; for (int __ei1568 = 0; __ei1568 < __el1568.size(); __ei1568++) { Enemy e = __el1568.get(__ei1568); if (e == null) continue;
            if (e.isDead()) continue;
            double d = Math.hypot(e.getCenterX() - x, e.getCenterY() - y);
            if (d < bestDist) {
                bestDist = d;
                best = e;
            }
        }
        return best;
    }

    private static double normalizeAngle(double a) {
        while (a > Math.PI) a -= Math.PI * 2;
        while (a < -Math.PI) a += Math.PI * 2;
        return a;
    }

    @Override
    public void update(double dt) {}

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);

        // Visual blinking / flashing during invulnerability frames (0.85s window)
        Composite oldComp = null;
        if (iFrameTimer > 0) {
            if (((int) (iFrameTimer * 24)) % 2 == 0) {
                oldComp = g.getComposite();
                g.setComposite(ALPHA_IFRAME);
            }
        }

        int frameIdx;
        if (dead) {
            frameIdx = 27;
        } else if (hurtAnimTimer > 0) {
            frameIdx = 26;
        } else if (ultAnimTimer > 0) {
            double frac = (ultAnimMax > 0) ? (1.0 - ultAnimTimer / ultAnimMax) : 0.0;
            frameIdx = (frac < 0.45) ? 24 : 25;
        } else if (skillAnimTimer > 0 || shieldbreakerTimer > 0) {
            double frac = (skillAnimMax > 0) ? (1.0 - skillAnimTimer / skillAnimMax) : 0.5;
            frameIdx = (frac < 0.42) ? 22 : 23;
        } else if (dashing || parryTimer > 0.08) {
            frameIdx = 19; // dash / parry lunge stance
        } else if (attackAnimTimer > 0 || meleeSwingTimer > 0) {
            frameIdx = (meleeSwingTimer > meleeSwingDuration * 0.45 || attackAnimTimer > 0.11) ? 20 : 21;
        } else if (!onGround) {
            if (vy < -90.0) frameIdx = 16;      // jump rise
            else if (vy <= 90.0) frameIdx = 17; // apex hang
            else frameIdx = 18;                 // fall
        } else {
            frameIdx = walkFrame;
        }

        BufferedImage heroImg = getHeroSprite(frameIdx);
        // 64x64 sprite frames drawn into 32x32 world units = exact 64x64 pixels at UI_SCALE=2
        int hw = 32;
        int hh = 32;
        int ox = -6;
        int oy = -4;

        Object oldInterp = g.getRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        Composite rogueComp = null;
        if (deathsInvitationTimer > 0) {
            rogueComp = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f));
        } else if (rogueVanishTimer > 0) {
            rogueComp = g.getComposite();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.30f));
        }

        int drawX = rx + ox;
        int drawY = ry + oy;
        if (!facingRight) {
            g.drawImage(heroImg, drawX + hw, drawY, -hw, hh, null);
        } else {
            g.drawImage(heroImg, drawX, drawY, hw, hh, null);
        }
        if (rogueComp != null) {
            g.setComposite(rogueComp);
        }

        // Stage 6 Boiling Water Scalding DoT status orange/red tint aura
        if (scaldingTimer > 0) {
            int heatAlpha = 85 + ((int) (scaldingTimer * 18) % 2) * 45;
            g.setColor(new Color(255, 92, 24, heatAlpha));
            g.fillOval(rx - 4, ry - 4, width + 8, height + 8);
            g.setColor(new Color(255, 190, 90, 180));
            g.drawOval(rx - 4, ry - 4, width + 8, height + 8);
        }

        // Knight Active: Shieldbreaker forward ram impact cone
        if (shieldbreakerTimer > 0) {
            int frontX = rx + (facingRight ? width - 2 : -18);
            g.setColor(new Color(250, 198, 66, 125));
            g.fillOval(frontX, ry + 2, 20, height - 4);
            g.setColor(new Color(255, 244, 170, 230));
            g.drawOval(frontX, ry + 2, 20, height - 4);
        }

        // Knight Ultimate: Last Bastion protective energy dome
        if (lastBastionTimer > 0) {
            double pulse = 0.5 + 0.5 * Math.sin(animTimer * 1.4);
            int domePad = 14 + (int) Math.round(pulse * 2.0);
            int domeAlpha = (lastBastionTimer < 1.2 && ((int) (lastBastionTimer * 12) % 2 == 0)) ? 130 : 72;
            g.setColor(new Color(250, 202, 72, domeAlpha));
            g.fillOval(rx - domePad, ry - domePad + 2, width + domePad * 2, height + domePad * 2 - 4);
            g.setColor(new Color(255, 238, 138, 220));
            g.drawOval(rx - domePad, ry - domePad + 2, width + domePad * 2, height + domePad * 2 - 4);
            g.setColor(new Color(255, 250, 210, 175));
            g.drawOval(rx - domePad + 4, ry - domePad + 6, width + domePad * 2 - 8, height + domePad * 2 - 12);
        }

        // Scholar Ultimate: Astral Cataclysm levitation runic circle
        if (scholarUltChannelTimer > 0) {
            int footX = rx + width / 2;
            int footY = ry + height + 2;
            g.setColor(new Color(173, 71, 240, 110));
            g.fillOval(footX - 24, footY - 8, 48, 16);
            g.setColor(new Color(224, 150, 255, 235));
            g.drawOval(footX - 24, footY - 8, 48, 16);
            g.setColor(new Color(136, 244, 255, 210));
            g.drawOval(rx - 10, ry - 10, width + 20, height + 20);
        }

        // Rogue Active/Ultimate: Shadowstep & Death's Invitation shroud
        if (deathsInvitationTimer > 0 || rogueVanishTimer > 0) {
            g.setColor(new Color(45, 22, 68, 95));
            g.fillOval(rx - 8, ry - 6, width + 16, height + 12);
            g.setColor(new Color(98, 219, 88, 200));
            g.drawOval(rx - 8, ry - 6, width + 16, height + 12);
        }

        // Ranger Ultimate: Wrath of the Wild emerald invocation ring
        if (wrathWindupTimer > 0) {
            g.setColor(new Color(88, 224, 120, 195));
            g.drawOval(rx - 10, ry - 8, width + 20, height + 16);
        }

        // Kinetic Parry active aura
        if (parryTimer > 0) {
            g.setColor(new Color(255, 234, 120, 110));
            g.drawOval(rx - 14, ry - 10, width + 28, height + 20);
        }

        // Render Held Weapon rotated towards aimAngle (Dual-Wield Rogue Daggers, Melee Swing, Thrust, or Bow Charge)
        Weapon w = getActiveWeapon();
        if (w != null && !dashing) {
            BufferedImage[] wImgs = sprites.sprite("weapons");
            int wImgIdx = w.getId() < wImgs.length ? w.getId() : 0;
            BufferedImage wImg = wImgs[wImgIdx];

            if (playerClass == PlayerClass.ROGUE && w.getId() == 5) {
                renderRogueDualDaggers(g, rx, ry);
            } else {
                AffineTransform oldTransform = g.getTransform();
                int weaponPivotX = rx + width / 2 + (facingRight ? 2 : -2);
                int weaponPivotY = ry + height / 2 + 2;

                double renderAngle = aimAngle;
                int forwardOffset = -5;
                if (w.getType() == Weapon.Type.MELEE && meleeSwingTimer > 0) {
                    double progress = 1.0 - (meleeSwingTimer / meleeSwingDuration);
                    if (meleeThrustAnim) {
                        renderAngle += 0.08 * meleeSwingDir * Math.sin(progress * Math.PI);
                        forwardOffset = -3 + (int) Math.round(Math.sin(progress * Math.PI) * 18.0);
                    } else {
                        double sweep = (-1.15 + progress * 2.30) * meleeSwingDir;
                        renderAngle += sweep;
                        forwardOffset = -3 + (int) Math.round(Math.sin(progress * Math.PI) * 7.0);
                    }
                }

                g.translate(weaponPivotX, weaponPivotY);
                g.rotate(renderAngle);
                if (!facingRight) {
                    g.scale(1, -1);
                }

                if (playerClass == PlayerClass.KNIGHT && (lastBastionTimer > 0 || shieldbreakerTimer > 0) && w.getType() == Weapon.Type.MELEE) {
                    g.setColor(new Color(255, 224, 90, 95));
                    g.fillOval(forwardOffset + 2, -10, 26, 20);
                }

                if (w.getId() == 2) {
                    g.drawImage(wImg, -6, -16, null);
                    if (bowCharging) {
                        int pull = (int) Math.round(bowCharge * 7.0);
                        g.setColor(bowCharge >= 1.0 ? new java.awt.Color(0xffea78) : new java.awt.Color(0x96f2ff));
                        g.drawLine(6, -12, 6 - pull, 0);
                        g.drawLine(6 - pull, 0, 6, 11);
                        if (bowCharge >= 1.0) {
                            g.fillOval(19 - pull / 2, -2, 5, 5);
                        }
                    }
                } else {
                    g.drawImage(wImg, forwardOffset, -16, null);
                }
                g.setTransform(oldTransform);
            }

            // Bow charge gauge above hero OR Firearm Reload bar above hero
            if (w.getId() == 2 && bowCharging) {
                int barW = 28;
                int barH = 4;
                int bx = rx + (width - barW) / 2;
                int by = ry - 12;
                g.setColor(new java.awt.Color(0x14121a));
                g.fillRect(bx - 1, by - 1, barW + 2, barH + 2);
                int fillW = (int) Math.round(barW * bowCharge);
                g.setColor(bowCharge >= 1.0 ? new java.awt.Color(0xfabc2a) : new java.awt.Color(0x3ad6f2));
                g.fillRect(bx, by, fillW, barH);
            } else if (w.isReloading()) {
                int barW = 30;
                int barH = 4;
                int bx = rx + (width - barW) / 2;
                int by = ry - 12;
                g.setColor(new java.awt.Color(0x14121a));
                g.fillRect(bx - 1, by - 1, barW + 2, barH + 2);
                int fillW = (int) Math.round(barW * w.getReloadProgress());
                g.setColor(new java.awt.Color(0xffb830));
                g.fillRect(bx, by, fillW, barH);
            }
        }

        if (oldInterp != null) {
            g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, oldInterp);
        }
        if (oldComp != null) {
            g.setComposite(oldComp);
        }
    }

    private void renderRogueDualDaggers(Graphics2D g, int rx, int ry) {
        BufferedImage dagger = sprites.sprite("rogue_dagger")[0];
        boolean swingActive = (meleeSwingTimer > 0);
        double progress = swingActive ? (1.0 - meleeSwingTimer / meleeSwingDuration) : 0.0;
        double arcSweep = swingActive ? (-1.20 + progress * 2.40) * meleeSwingDir : 0.0;
        int lunge = swingActive ? (int) Math.round(Math.sin(progress * Math.PI) * 8.0) : 0;

        // 1. Back / Off-hand Dagger (swings on odd combos when rogueOffhandNext is true)
        AffineTransform oldTx = g.getTransform();
        int backX = rx + width / 2 + (facingRight ? -5 : 5);
        int backY = ry + height / 2 + 2;
        g.translate(backX, backY);
        if (swingActive && rogueOffhandNext) {
            g.rotate(aimAngle + arcSweep);
            if (!facingRight) g.scale(1, -1);
            g.drawImage(dagger, -7 + lunge, -16, null);
        } else {
            double idleBackAngle = facingRight ? (Math.PI * 0.80) : (Math.PI * 0.20);
            g.rotate(idleBackAngle);
            if (!facingRight) g.scale(1, -1);
            g.drawImage(dagger, -8, -16, null);
        }
        g.setTransform(oldTx);

        // 2. Front / Main-hand Dagger (swings on even combos when !rogueOffhandNext)
        int frontX = rx + width / 2 + (facingRight ? 4 : -4);
        int frontY = ry + height / 2 + 1;
        g.translate(frontX, frontY);
        if (swingActive && !rogueOffhandNext) {
            g.rotate(aimAngle + arcSweep);
            if (!facingRight) g.scale(1, -1);
            g.drawImage(dagger, -6 + lunge, -16, null);
        } else {
            g.rotate(aimAngle);
            if (!facingRight) g.scale(1, -1);
            g.drawImage(dagger, -7, -16, null);
        }
        g.setTransform(oldTx);
    }

    private String getHeroSheetKey() {
        switch (playerClass) {
            case MERCENARY: return "hero_mercenary";
            case SCHOLAR:   return "hero_scholar";
            case ROGUE:     return "hero_rogue";
            case RANGER:    return "hero_ranger";
            case KNIGHT:
            default:        return "hero_knight";
        }
    }

    private BufferedImage getHeroSprite(int frame) {
        BufferedImage[] frames = sprites.sprite(getHeroSheetKey());
        return frames[Math.min(frames.length - 1, Math.max(0, frame))];
    }

    @Override
    public void takeDamage(int amount) {
        if (isInvulnerable() || dead || utilities.PlaytestCheats.isGodMode()) return;
        if (lastBastionTimer > 0) {
            int reduced = Math.max(1, (int) Math.round(amount * (1.0 - SkillBalance.KNIGHT_ULT_DMG_REDUCTION)));
            bastionAbsorbedDmg += Math.max(0, amount - reduced);
            super.takeDamage(reduced);
            hurtAnimTimer = 0.16;
            iFrameTimer = 0.45;
            shieldBlockedFlag = true;
            SoundManager.play(SoundManager.Sound.PARRY_CLANG);
            return;
        }
        super.takeDamage(amount);
        hurtAnimTimer = 0.25;
        iFrameTimer = 0.85; // 0.85s invulnerability window
        SoundManager.play(SoundManager.Sound.PLAYER_HURT);
    }

    /** Developer Playtest trigger: restores full HP, MP, dashes, coins, ultimate charge & clip ammo. */
    public void fullRestoreCheat() {
        this.dead = false;
        this.health = this.maxHealth;
        this.mana = this.maxMana;
        this.scaldingTimer = 0;
        this.scaldingTickTimer = 0;
        this.dashCharges = this.maxDashes;
        this.dashRechargeTimer = 0;
        this.parryCooldown = 0;
        this.signatureCooldown = 0;
        this.ultimateCharge = SkillBalance.ULT_MAX;
        if (this.playerClass == PlayerClass.MERCENARY) {
            this.coinCharges = Math.max(4, this.maxCoins);
        }
        if (this.meleeWeapon != null) this.meleeWeapon.refillAmmoFull();
        if (this.rangedWeapon != null) this.rangedWeapon.refillAmmoFull();
    }

    public boolean consumeShieldBlockedPop() {
        if (shieldBlockedFlag) {
            shieldBlockedFlag = false;
            return true;
        }
        return false;
    }

    public boolean consumeParryImpactTriggered() {
        if (parryImpactPending) {
            parryImpactPending = false;
            return true;
        }
        return false;
    }

    public double getLastParryX() { return lastParryX; }
    public double getLastParryY() { return lastParryY; }

    public void switchWeapon(int delta) {
        cancelBowCharge();
        activeWeaponSlot = (activeWeaponSlot == 0) ? 1 : 0;
    }

    public void setWeaponSlot(int slot) {
        if (slot == 0 || slot == 1) {
            cancelBowCharge();
            activeWeaponSlot = slot;
        }
    }

    /**
     * Swaps an incoming Weapon into Slot 1 (if MELEE) or Slot 2 (if RANGED/MAGIC),
     * returning the previously equipped Weapon so callers can drop it on the floor.
     */
    public Weapon swapWeapon(Weapon incoming) {
        if (incoming == null) return null;
        cancelBowCharge();
        unlockWeapon(incoming.getId());
        if (incoming.getType() == Weapon.Type.MELEE) {
            Weapon old = meleeWeapon;
            meleeWeapon = incoming;
            activeWeaponSlot = 0;
            return (old != null && old.getId() != incoming.getId()) ? old : null;
        } else {
            Weapon old = rangedWeapon;
            rangedWeapon = incoming;
            activeWeaponSlot = 1;
            return (old != null && old.getId() != incoming.getId()) ? old : null;
        }
    }

    public void addWeapon(Weapon w) {
        Weapon prev = swapWeapon(w);
        if (prev != null) pendingDroppedWeapons.add(prev);
    }

    public void equipWeapon(Weapon w) {
        Weapon prev = swapWeapon(w);
        if (prev != null) pendingDroppedWeapons.add(prev);
    }

    public List<Weapon> pollDroppedWeapons() {
        if (pendingDroppedWeapons.isEmpty()) return Collections.emptyList();
        List<Weapon> out = new ArrayList<>(pendingDroppedWeapons);
        pendingDroppedWeapons.clear();
        return out;
    }

    public boolean tryAddConsumable(Consumable c) {
        if (c == null) return false;
        for (int i = 0; i < 2; i++) {
            if (consumableSlots[i] == c && consumableCounts[i] < MAX_CONSUMABLE_STACK) {
                consumableCounts[i]++;
                return true;
            }
        }
        for (int i = 0; i < 2; i++) {
            if (consumableSlots[i] == null || consumableCounts[i] <= 0) {
                consumableSlots[i] = c;
                consumableCounts[i] = 1;
                return true;
            }
        }
        return false;
    }

    public Consumable swapConsumable(Consumable incoming) {
        if (incoming == null) return null;
        if (tryAddConsumable(incoming)) return null;
        Consumable displaced = consumableSlots[0];
        consumableSlots[0] = incoming;
        consumableCounts[0] = 1;
        return displaced;
    }

    public boolean useConsumableSlot(int slotIdx, List<Particle> particles, List<DamageNumber> damageNumbers) {
        if (dead || slotIdx < 0 || slotIdx >= 2) return false;
        Consumable c = consumableSlots[slotIdx];
        if (c == null || consumableCounts[slotIdx] <= 0) return false;

        consumableCounts[slotIdx]--;
        if (consumableCounts[slotIdx] <= 0) {
            consumableSlots[slotIdx] = null;
            consumableCounts[slotIdx] = 0;
        }
        SoundManager.play(SoundManager.Sound.POTION_DRINK);

        switch (c) {
            case HEALTH_POTION:
                heal(45);
                damageNumbers.add(new DamageNumber(getCenterX(), y - 8, "+45 HP!", new Color(0x62db58), true));
                break;
            case MANA_ELIXIR:
                mana = Math.min(maxMana, mana + 75);
                manaElixirTimer = 8.0;
                damageNumbers.add(new DamageNumber(getCenterX(), y - 8, "+75 MP ELIXIR!", new Color(0x3ad6f2), true));
                break;
            case SPEED_TONIC:
                speedTonicTimer = 12.0;
                dashCharges = maxDashes;
                damageNumbers.add(new DamageNumber(getCenterX(), y - 8, "SPEED TONIC!", new Color(0x62db58), true));
                break;
            case RAGE_TONIC:
                rageTonicTimer = 12.0;
                damageNumbers.add(new DamageNumber(getCenterX(), y - 8, "RAGE TONIC!", new Color(0xff9a2e), true));
                break;
        }
        for (int i = 0; i < 6; i++) {
            particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
        }
        return true;
    }

    public void bounceFromBoilingWater(List<Particle> particles, List<DamageNumber> damageNumbers) {
        if (dead || waterBounceCooldown > 0) return;
        waterBounceCooldown = 0.48;
        vy = -515.0;
        onGround = false;
        jumpsRemaining = Math.max(1, MAX_JUMPS - 1);
        SoundManager.play(SoundManager.Sound.STEAM_BURST);
        for (int i = 0; i < 6; i++) {
            particles.add(Particle.createDust(sprites, getCenterX(), y + height));
            particles.add(Particle.createImpact(sprites, getCenterX(), y + height, Particle.Type.FIRE));
        }
        if (!isInvulnerable() && !utilities.PlaytestCheats.isGodMode()) {
            takeDamage(8);
            if (consumeShieldBlockedPop()) {
                damageNumbers.add(new DamageNumber(getCenterX(), y - 6, "SHIELDED!", new Color(0xfabc2a), true));
            } else {
                damageNumbers.add(new DamageNumber(getCenterX(), y - 6, "SCALDING!", new Color(0xff7722), true));
            }
            scaldingTimer = 3.6;
            scaldingTickTimer = 0.65;
        } else {
            scaldingTimer = 0;
        }
    }

    public void inflictScalding(double duration) {
        this.scaldingTimer = Math.max(this.scaldingTimer, duration);
    }

    public void applySteamUpdraft(double targetUpVy) {
        vy = Math.min(vy, targetUpVy);
        onGround = false;
        jumpsRemaining = Math.max(1, MAX_JUMPS - 1);
    }

    public boolean ownsWeapon(int weaponId) {
        return ownedWeaponIds.contains(weaponId);
    }

    public void unlockWeapon(int weaponId) {
        ownedWeaponIds.add(weaponId);
    }

    public Set<Integer> getOwnedWeaponIds() {
        return ownedWeaponIds;
    }

    // Stat Buff Helpers
    public void addGold(int g) { this.gold += g; }
    public void spendGold(int g) { this.gold = Math.max(0, this.gold - g); }
    public int getGold() { return gold; }

    public void addFullness(int f) { this.fullness = Math.min(MAX_FULLNESS, this.fullness + f); }
    public int consumeFullness(int amount) {
        if (fullness <= 0 || amount <= 0) return 0;
        int prev = fullness;
        fullness = Math.max(0, fullness - amount);
        int delta = prev - fullness;
        if (delta > 0) {
            fullnessDrainFlashTimer = 0.9;
        }
        return delta;
    }
    public int getFullness() { return fullness; }
    public double getDisplayFullness() { return displayFullness; }
    public double getFullnessDrainFlashTimer() { return fullnessDrainFlashTimer; }

    private int hpUpgradesBought = 0;
    private int classUpgradesBought = 0;

    public void increaseMaxHp(int bonus) {
        this.maxHealth += bonus;
        this.health += bonus;
    }
    public void increaseMaxMana(int bonus) {
        this.maxMana += bonus;
        this.mana = Math.min(this.maxMana, this.mana + bonus);
    }
    public void addBonusAttack(int ba) { this.bonusAttack += ba; }
    public void addBonusSpeed(double bs) { this.bonusSpeed += bs; }
    public void addBonusCrit(double bc) { this.bonusCrit += bc; }
    public int getHpUpgradesBought() { return hpUpgradesBought; }
    public boolean canBuyHpUpgrade() { return hpUpgradesBought < MAX_STAT_UPGRADES; }
    public void recordHpUpgradePurchase() { if (hpUpgradesBought < MAX_STAT_UPGRADES) hpUpgradesBought++; }
    public int getClassUpgradesBought() { return classUpgradesBought; }
    public boolean canBuyClassUpgrade() { return classUpgradesBought < MAX_STAT_UPGRADES; }
    public void recordClassUpgradePurchase() { if (classUpgradesBought < MAX_STAT_UPGRADES) classUpgradesBought++; }
    public void addMaxCoins(int c) {
        if (playerClass != PlayerClass.MERCENARY) return;
        this.maxCoins += c;
        this.coinCharges = this.maxCoins;
    }
    public void restockAndExpandCoins(int addCoins, int addMax) {
        if (playerClass != PlayerClass.MERCENARY) return;
        this.maxCoins += addMax;
        this.coinCharges = Math.min(this.maxCoins, this.coinCharges + addCoins);
    }

    public String getHeroName() { return heroName; }
    public PlayerClass getPlayerClass() { return playerClass; }
    public int getMaxDashes() { return maxDashes; }
    public int getDashCharges() { return dashCharges; }
    public double getDashRechargeProgress() {
        return (dashRechargeTime > 0) ? Math.min(1.0, dashRechargeTimer / dashRechargeTime) : 1.0;
    }
    public int getCoinCharges() { return coinCharges; }
    public int getMaxCoins() { return maxCoins; }
    public boolean isHoldingMeleeWeapon() {
        Weapon w = getActiveWeapon();
        return w != null && w.getType() == Weapon.Type.MELEE;
    }
    public double getParryCooldownRemaining() { return parryCooldown; }
    public double getParryCooldownMax() { return PARRY_COOLDOWN_FULL; }
    public double getParryCooldownProgress() { return Math.max(0.0, parryCooldown / PARRY_COOLDOWN_FULL); }
    public boolean consumeParrySuccessFlag() {
        if (parrySuccessFlag) { parrySuccessFlag = false; return true; }
        return false;
    }
    public double getSignatureCooldownRemaining() { return signatureCooldown; }
    public double getSignatureCooldownMax() { return signatureCooldownMax; }
    public double getSignatureCooldownProgress() {
        return (signatureCooldownMax > 0) ? Math.max(0.0, signatureCooldown / signatureCooldownMax) : 0.0;
    }
    public double getSpecialCooldownProgress() { return getSignatureCooldownProgress(); }
    public double getMana() { return mana; }
    public int getMaxMana() { return maxMana; }
    public void restoreMana(double amount) {
        if (amount > 0) mana = Math.min(maxMana, mana + amount);
    }
    public double getManaRatio() { return maxMana > 0 ? Math.max(0.0, Math.min(1.0, mana / maxMana)) : 0.0; }
    public int getHolyShieldHits() { return (lastBastionTimer > 0 || shieldbreakerTimer > 0) ? 1 : 0; }
    public double getLastBastionTimer() { return lastBastionTimer; }
    public boolean isDeathsInvitationActive() { return deathsInvitationTimer > 0; }
    public double getUltimateCharge() { return ultimateCharge; }
    public double getUltimateChargeRatio() { return Math.min(1.0, Math.max(0.0, ultimateCharge / SkillBalance.ULT_MAX)); }
    public boolean isUltimateReady() { return ultimateCharge >= SkillBalance.ULT_MAX || utilities.PlaytestCheats.isInfiniteResources(); }
    public void addUltimateCharge(double amt) {
        if (amt > 0 && lastBastionTimer <= 0 && deathsInvitationTimer <= 0) {
            ultimateCharge = Math.min(SkillBalance.ULT_MAX, ultimateCharge + amt);
        }
    }
    public double getSkillReadyFlashTimer() { return skillReadyFlashTimer; }
    public double getUltReadyFlashTimer() { return ultReadyFlashTimer; }
    public double getSkillDenyFlashTimer() { return skillDenyFlashTimer; }
    public double getUltDenyFlashTimer() { return ultDenyFlashTimer; }
    public List<SkillEffect> pollPendingSkillEffects() {
        if (pendingSkillEffects.isEmpty()) return Collections.emptyList();
        List<SkillEffect> out = new ArrayList<>(pendingSkillEffects);
        pendingSkillEffects.clear();
        return out;
    }
    public int getJumpsRemaining() { return jumpsRemaining; }
    public boolean isDroppingThroughPlatform() { return droppingThroughPlatform; }
    public Weapon getMeleeWeapon() { return meleeWeapon; }
    public Weapon getRangedWeapon() { return rangedWeapon; }
    public Consumable getConsumable(int slotIdx) { return (slotIdx >= 0 && slotIdx < 2) ? consumableSlots[slotIdx] : null; }
    public int getConsumableCount(int slotIdx) { return (slotIdx >= 0 && slotIdx < 2) ? consumableCounts[slotIdx] : 0; }
    public List<Weapon> getWeapons() {
        List<Weapon> list = new ArrayList<>(2);
        if (meleeWeapon != null) list.add(meleeWeapon);
        if (rangedWeapon != null) list.add(rangedWeapon);
        return list;
    }
    public int getActiveWeaponIndex() { return activeWeaponSlot; }
    public Weapon getActiveWeapon() { return (activeWeaponSlot == 0) ? meleeWeapon : rangedWeapon; }
    public int getEffectiveBonusAttack() { return bonusAttack + (rageTonicTimer > 0 ? 12 : 0); }
    public double getEffectiveCritChance() { return bonusCrit + (rageTonicTimer > 0 ? 0.25 : 0.0); }
    public double getManaElixirTimer() { return manaElixirTimer; }
    public double getSpeedTonicTimer() { return speedTonicTimer; }
    public double getRageTonicTimer() { return rageTonicTimer; }
    public double getScaldingTimer() { return scaldingTimer; }
    public double getAimAngle() { return aimAngle; }
    public boolean isAttackPulseActive() { return attackPulseTimer > 0; }
    public boolean consumeAttackPulseNear(double wx, double wy, double radius) {
        if (attackPulseTimer <= 0) return false;
        if (Math.hypot(getCenterX() - wx, getCenterY() - wy) <= radius) {
            attackPulseTimer = 0.0;
            return true;
        }
        return false;
    }
    public boolean isDashing() { return dashing || shieldbreakerTimer > 0 || deathsInvitationTimer > 0; }
    public void grantPostCutsceneGrace(double seconds) {
        this.iFrameTimer = Math.max(this.iFrameTimer, seconds);
    }

    public boolean isInvulnerable() { return dashing || shieldbreakerTimer > 0 || deathsInvitationTimer > 0 || iFrameTimer > 0; }

    public boolean hasMoonArchive() { return hasMoonArchive; }
    public boolean isJournalHeartIsAliveUnlocked() { return journalHeartIsAliveUnlocked; }

    /** Idempotently awards Moon Archive & THE HEART IS ALIVE journal entry; returns true only on first unlock. */
    public boolean unlockMoonArchive() {
        boolean firstTime = !hasMoonArchive;
        hasMoonArchive = true;
        journalHeartIsAliveUnlocked = true;
        return firstTime;
    }
}
