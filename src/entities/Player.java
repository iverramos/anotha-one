package entities;

import audio.SoundManager;
import combat.Consumable;
import combat.DamageNumber;
import combat.PlayerClass;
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
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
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

    // Ultrakill Coin Ricochet Pouch (Mercenary Exclusive)
    private int maxCoins = 0;
    private int coinCharges = 0;
    private double coinRechargeTimer;
    private static final double COIN_RECHARGE_TIME = 1.9;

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

    // Mana Pool & Class Signature Mechanics [C / X / MMB]
    private double mana;
    private int maxMana;
    private final double manaRegen;
    private double signatureCooldown;
    private double signatureCooldownMax;
    private double lowManaMsgCooldown;

    // Scholar Press vs. 3-Tier Levitation Channel Signature
    private static final double SCHOLAR_MID_CHARGE_SEC  = 0.45;
    private static final double SCHOLAR_FULL_CHARGE_SEC = 1.35;
    private boolean scholarSigCharging = false;
    private double scholarSigChargeTime = 0.0;
    private boolean scholarSigMidCuePlayed = false;
    private boolean scholarSigFullCuePlayed = false;
    private double scholarHumTimer = 0.0;
    private double scholarLockX = 0.0;
    private double scholarLockY = 0.0;

    // Knight: Holy Shield & Light Imbue
    private int holyShieldHits = 0;
    private double holyShieldTimer = 0;
    private double holyImbueTimer = 0;
    private boolean shieldBlockedFlag = false;

    // Rogue: Grapple Cross-Slash & Dual-Wield Alternation
    private boolean grappling;
    private double grappleX, grappleY;
    private double grappleMidX, grappleMidY;
    private double grappleTimer;
    private Enemy grappleTarget;
    private boolean rogueOffhandNext = false;

    // Ranger: Aerial Quickdraw
    private int quickdrawShotsLeft = 0;
    private double quickdrawTimer = 0;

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

    // Animation
    private double animTimer;
    private int walkFrame;
    private double attackPulseTimer = 0.0;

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
        if (parryTimer > 0) parryTimer = Math.max(0, parryTimer - dt);
        if (parryCooldown > 0) parryCooldown = Math.max(0, parryCooldown - dt);
        if (parryMsgCooldown > 0) parryMsgCooldown = Math.max(0, parryMsgCooldown - dt);
        if (lowManaMsgCooldown > 0) lowManaMsgCooldown = Math.max(0, lowManaMsgCooldown - dt);
        if (signatureCooldown > 0) signatureCooldown = Math.max(0, signatureCooldown - dt);
        if (holyShieldTimer > 0) {
            holyShieldTimer = Math.max(0, holyShieldTimer - dt);
            if (holyShieldTimer <= 0) holyShieldHits = 0;
        }
        if (holyImbueTimer > 0) holyImbueTimer = Math.max(0, holyImbueTimer - dt);
        if (quickdrawTimer > 0) {
            quickdrawTimer = Math.max(0, quickdrawTimer - dt);
            if (quickdrawTimer <= 0) quickdrawShotsLeft = 0;
        }
        if (manaElixirTimer > 0) manaElixirTimer = Math.max(0, manaElixirTimer - dt);
        if (speedTonicTimer > 0) speedTonicTimer = Math.max(0, speedTonicTimer - dt);
        if (rageTonicTimer > 0) rageTonicTimer = Math.max(0, rageTonicTimer - dt);
        if (waterBounceCooldown > 0) waterBounceCooldown = Math.max(0, waterBounceCooldown - dt);

        // Stage 6 Boiling Water Scalding DoT status effect
        if (scaldingTimer > 0 && !dead) {
            if (utilities.PlaytestCheats.isGodMode()) {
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
                    if (holyShieldHits > 0 && holyShieldTimer > 0) {
                        burnDmg = 2;
                    }
                    health = Math.max(0, health - burnDmg);
                    hitFlashTimer = 0.10;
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
        // Passive Mana Regen (+ Mana Elixir bonus) & Infinite Cheat Enforcement
        double effectiveManaRegen = manaRegen + (manaElixirTimer > 0 ? 14.0 : 0.0);
        mana = Math.min(maxMana, mana + effectiveManaRegen * dt);
        if (utilities.PlaytestCheats.isInfiniteResources()) {
            mana = maxMana;
            signatureCooldown = 0;
            parryCooldown = 0;
            dashCharges = maxDashes;
            dashRechargeTimer = 0;
            if (playerClass == PlayerClass.MERCENARY) {
                coinCharges = Math.max(4, maxCoins);
            }
            if (meleeWeapon != null) meleeWeapon.refillInstantIfInfinite();
            if (rangedWeapon != null) rangedWeapon.refillInstantIfInfinite();
        }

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
            if (coinRechargeTimer >= COIN_RECHARGE_TIME) {
                coinCharges++;
                coinRechargeTimer = 0;
            }
        }

        // Platform drop-down
        droppingThroughPlatform = downPressed;

        // Scholar Arcane Channeling Position Lock: freezes X and Y in place (even mid-air) until release!
        if (scholarSigCharging) {
            dashing = false;
            grappling = false;
            x = scholarLockX;
            y = scholarLockY;
            vx = 0.0;
            vy = 0.0;
            animTimer += dt * 10.0;
            walkFrame = 10 + (((int) animTimer) % 6);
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
                int oy = (def != null) ? def.offsetY : -2;
                particles.add(Particle.createDashGhost(sprites, x + ox, y + oy, heroFrame));
            }

            // Dash Attack: damage enemies in path
            Rectangle dashBox = getBounds();
            java.util.List<Enemy> __el418 = enemies; for (int __ei418 = 0; __ei418 < __el418.size(); __ei418++) { Enemy e = __el418.get(__ei418); if (e == null) continue;
                if (!e.isDead() && e.getBounds().intersects(dashBox) && e.getHitFlashTimer() <= 0) {
                    int dmg = 22 + getEffectiveBonusAttack();
                    e.takeDamage(dmg);
                    e.applyKnockback(dashVx * 0.5, -110);
                    SoundManager.play(SoundManager.Sound.HIT);
                    particles.add(Particle.createImpact(sprites, e.getCenterX(), e.getCenterY(), Particle.Type.BLOOD));
                    damageNumbers.add(new DamageNumber(e.getCenterX(), e.getY() - 4, String.valueOf(dmg), java.awt.Color.YELLOW, false));
                }
            }

            if (dashTimer <= 0) {
                dashing = false;
                vx *= 0.5;
                vy *= 0.5;
            }
        } else if (grappling) {
            grappleTimer -= dt;
            iFrameTimer = Math.max(iFrameTimer, 0.18);

            if (grappleTarget != null && !grappleTarget.isDead()) {
                // Pull both Rogue and target enemy smoothly toward midpoint (boss pulls less so player closes in)
                double pullWeight = (grappleTarget instanceof JuggernautEnemy && ((JuggernautEnemy) grappleTarget).isBossMode()) ? 0.20 : 0.45;
                grappleMidX = getCenterX() * (1.0 - pullWeight) + grappleTarget.getCenterX() * pullWeight;
                grappleMidY = getCenterY() * (1.0 - pullWeight) + grappleTarget.getCenterY() * pullWeight;

                double ex = grappleMidX - grappleTarget.getCenterX();
                double ey = grappleMidY - grappleTarget.getCenterY();
                double ed = Math.hypot(ex, ey);
                if (ed > 6) {
                    double pullSpeed = 420.0;
                    grappleTarget.x += (ex / ed) * pullSpeed * pullWeight * dt;
                    grappleTarget.y += (ey / ed) * pullSpeed * pullWeight * dt;
                    grappleTarget.vy = Math.min(0, grappleTarget.vy);
                }
                grappleX = grappleTarget.getCenterX();
                grappleY = grappleTarget.getCenterY();
            }

            double dx = grappleX - getCenterX();
            double dy = grappleY - getCenterY();
            double dist = Math.hypot(dx, dy);
            if (dist < 36 || grappleTimer <= 0) {
                grappling = false;
                jumpsRemaining = MAX_JUMPS - 1;
                iFrameTimer = Math.max(iFrameTimer, 0.35);
                if (grappleTarget != null && !grappleTarget.isDead() && dist < 64) {
                    // Mid-air X Cross-Slash where Rogue and foe meet in the middle!
                    double cx = (getCenterX() + grappleTarget.getCenterX()) * 0.5;
                    double cy = (getCenterY() + grappleTarget.getCenterY()) * 0.5;
                    particles.add(Particle.createSlash(sprites, cx, cy, aimAngle - 0.62, 1.48));
                    particles.add(Particle.createSlash(sprites, cx, cy, aimAngle + 0.62, 1.48));
                    for (int k = 0; k < 5; k++) {
                        particles.add(Particle.createImpact(sprites, cx, cy, Particle.Type.SPARK));
                    }
                    int crossDmg = 56 + bonusAttack * 2;
                    java.util.List<Enemy> __el474 = enemies; for (int __ei474 = 0; __ei474 < __el474.size(); __ei474++) { Enemy nearby = __el474.get(__ei474); if (nearby == null) continue;
                        if (!nearby.isDead() && Math.hypot(nearby.getCenterX() - cx, nearby.getCenterY() - cy) <= 56) {
                            nearby.takeDamage(crossDmg);
                            nearby.applyKnockback((dx >= 0 ? 1 : -1) * 240, -190);
                            damageNumbers.add(new DamageNumber(nearby.getCenterX(), nearby.getY() - 8,
                                    "CROSS SLASH " + crossDmg + "!", new Color(0x62db58), true));
                        }
                    }
                    SoundManager.play(SoundManager.Sound.SLASH);
                    SoundManager.play(SoundManager.Sound.HIT);
                }
                vy = Math.min(vy, -250);
                grappleTarget = null;
            } else {
                vx = (dx / dist) * 680.0;
                vy = (dy / dist) * 680.0;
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
                if (quickdrawTimer > 0 && vy >= 0 && quickdrawTimer < 2.55) {
                    // End Quickdraw immediately upon landing back on ground
                    quickdrawShotsLeft = 0;
                    quickdrawTimer = 0;
                }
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

                // Double jump visual cue: particle puff at feet
                particles.add(Particle.createDust(sprites, x + width / 2.0, y + height));
                for (int p = 0; p < 4; p++) {
                    particles.add(Particle.createImpact(sprites, x + width / 2.0, y + height, Particle.Type.SPARK));
                }
            }

            // Variable jump height
            if (!jumpDown && vy < -180 && quickdrawTimer <= 0) {
                vy *= 0.65;
            }

            // Gravity (Ranger Aerial Quickdraw floats slowly during aiming descent!)
            double gravMult = (quickdrawTimer > 0 && quickdrawShotsLeft > 0 && vy >= 0) ? 0.22 : 1.0;
            double fallCap = (quickdrawTimer > 0 && quickdrawShotsLeft > 0) ? 110.0 : MAX_FALL;
            vy = Math.min(fallCap, vy + GRAVITY * gravMult * dt);

            // Animation frame (20-frame Seeker sheet: 0..9 Run, 10..15 Idle, 16..18 Jump/Apex/Fall, 19 Dash)
            if (dir != 0 && onGround) {
                animTimer += dt * 14.0;
                walkFrame = ((int) animTimer) % 10;
            } else {
                animTimer += dt * 6.0;
                walkFrame = 10 + (((int) animTimer) % 6);
            }
        }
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
        if (dead) {
            scholarSigCharging = false;
            scholarSigChargeTime = 0.0;
            return false;
        }
        if (playerClass != PlayerClass.SCHOLAR) {
            return sigPressed && trySignature(map, extraPlatforms, enemies, coins, projectiles, particles, damageNumbers, beams, renderer);
        }

        // Scholar 3-Tier Levitation Channeling Signature (Tap / Partial / Full Charge + Radial Shockwave)
        if (sigPressed && !scholarSigCharging) {
            boolean inf = utilities.PlaytestCheats.isInfiniteResources();
            if (!inf && signatureCooldown > 0) return false;
            if (!inf && mana < 26) {
                damageNumbers.add(new DamageNumber(getCenterX(), y - 8, "LOW MANA", new Color(0x66b8ff), false));
                SoundManager.play(SoundManager.Sound.UI_CLICK);
                return false;
            }
            scholarSigCharging = true;
            scholarSigChargeTime = 0.0;
            scholarSigMidCuePlayed = false;
            scholarSigFullCuePlayed = false;
            scholarHumTimer = 0.0;
            // Lock X & Y coordinates immediately (including mid-air levitation!)
            scholarLockX = x;
            scholarLockY = y;
            vx = 0.0;
            vy = 0.0;
            SoundManager.play(SoundManager.Sound.ARCANE_CHARGE_LOW);
            return false;
        }

        if (scholarSigCharging) {
            // Maintain strict X/Y position lock while holding
            x = scholarLockX;
            y = scholarLockY;
            vx = 0.0;
            vy = 0.0;
            if (sigDown) {
                scholarSigChargeTime += dt;
                scholarHumTimer += dt;
                if (scholarSigChargeTime >= SCHOLAR_MID_CHARGE_SEC && !scholarSigMidCuePlayed) {
                    scholarSigMidCuePlayed = true;
                    SoundManager.play(SoundManager.Sound.ARCANE_CHARGE_MID);
                    for (int k = 0; k < 4; k++) {
                        particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
                    }
                }
                if (scholarSigChargeTime >= SCHOLAR_FULL_CHARGE_SEC && !scholarSigFullCuePlayed) {
                    scholarSigFullCuePlayed = true;
                    SoundManager.play(SoundManager.Sound.ARCANE_CHARGE_HIGH);
                    if (renderer != null) renderer.addShake(0.10, 3);
                    for (int k = 0; k < 8; k++) {
                        particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
                    }
                }
                double humInterval = (scholarSigChargeTime >= SCHOLAR_FULL_CHARGE_SEC) ? 0.28
                        : (scholarSigChargeTime >= SCHOLAR_MID_CHARGE_SEC ? 0.22 : 0.24);
                if (scholarHumTimer >= humInterval) {
                    scholarHumTimer = 0.0;
                    SoundManager.Sound hum = (scholarSigChargeTime >= SCHOLAR_FULL_CHARGE_SEC)
                            ? SoundManager.Sound.ARCANE_CHARGE_HIGH
                            : (scholarSigChargeTime >= SCHOLAR_MID_CHARGE_SEC
                            ? SoundManager.Sound.ARCANE_CHARGE_MID
                            : SoundManager.Sound.ARCANE_CHARGE_LOW);
                    SoundManager.play(hum);
                }
                if (Math.random() < (scholarSigChargeTime >= SCHOLAR_FULL_CHARGE_SEC ? 0.65 : 0.35)) {
                    double ang = Math.random() * Math.PI * 2;
                    double r = 18.0 + Math.random() * 14.0;
                    particles.add(Particle.createImpact(sprites,
                            getCenterX() + Math.cos(ang) * r,
                            getCenterY() + Math.sin(ang) * r,
                            Particle.Type.SPARK));
                }
                return false;
            }
            double held = scholarSigChargeTime;
            scholarSigCharging = false;
            scholarSigChargeTime = 0.0;
            scholarSigMidCuePlayed = false;
            scholarSigFullCuePlayed = false;
            return fireScholarSignature(held, map, enemies, projectiles, particles, damageNumbers, beams, renderer);
        }
        return false;
    }

    private boolean fireScholarSignature(double heldSec, TileMap map, List<Enemy> enemies,
                                         List<Projectile> projectiles, List<Particle> particles,
                                         List<DamageNumber> damageNumbers, List<BeamEffect> beams, Renderer renderer) {
        int tier = (heldSec >= SCHOLAR_FULL_CHARGE_SEC) ? 3
                : ((heldSec >= SCHOLAR_MID_CHARGE_SEC) ? 2 : 1);
        int desiredCost = (tier == 3) ? 54 : ((tier == 2) ? 40 : 26);
        boolean inf = utilities.PlaytestCheats.isInfiniteResources();
        if (!inf && mana < 26) {
            damageNumbers.add(new DamageNumber(getCenterX(), y - 8, "LOW MANA", new Color(0x66b8ff), false));
            return false;
        }
        int cost = Math.min((int) Math.floor(mana), desiredCost);

        if (!inf) mana = Math.max(0, mana - cost);
        signatureCooldownMax = (tier == 3) ? 4.4 : ((tier == 2) ? 3.5 : 2.6);
        signatureCooldown = inf ? 0.0 : signatureCooldownMax;
        SoundManager.play(SoundManager.Sound.ARCANE_BURST);
        if (renderer != null) {
            renderer.addShake(tier == 3 ? 0.44 : (tier == 2 ? 0.28 : 0.14), tier == 3 ? 10 : (tier == 2 ? 6 : 3));
        }

        double ox = getCenterX();
        double oy = getCenterY();
        double dx = Math.cos(aimAngle);
        double dy = Math.sin(aimAngle);
        double beamDist = (tier == 3) ? 760.0 : ((tier == 2) ? 520.0 : 260.0);
        double exBeam = ox + dx * beamDist;
        double eyBeam = oy + dy * beamDist;
        if (map != null) {
            for (double d = 12; d <= beamDist; d += 12) {
                int col = (int) ((ox + dx * d) / Constants.TILE);
                int row = (int) ((oy + dy * d) / Constants.TILE);
                if (TileMap.isSolid(map.getForeground(col, row))) {
                    exBeam = ox + dx * d;
                    eyBeam = oy + dy * d;
                    beamDist = d;
                    break;
                }
            }
        }
        float beamWidth = (tier == 3) ? 30.0f : ((tier == 2) ? 18.0f : 7.0f);
        double beamLife = (tier == 3) ? 0.46 : ((tier == 2) ? 0.34 : 0.22);
        Color beamOuter = (tier == 3) ? new Color(0xd866ff) : new Color(0xad47f0);
        Color beamCore  = (tier == 3) ? new Color(0xfff6b8) : Color.WHITE;
        if (beams != null) {
            beams.add(new BeamEffect(ox, oy, exBeam, eyBeam, beamOuter, beamCore, beamWidth, beamLife));
            if (tier == 3) {
                // Full Charge: Expanding Radial Arcane Shockwave ring!
                beams.add(BeamEffect.createShockwave(ox, oy, 215.0,
                        new Color(0xd866ff), new Color(0xffea78), 10.0f, 0.42));
            }
        }

        int effBonus = getEffectiveBonusAttack();
        int beamDmg = ((tier == 3) ? 136 : ((tier == 2) ? 84 : 42)) + effBonus * tier;
        double hitHalfW = (tier == 3) ? 58.0 : ((tier == 2) ? 40.0 : 22.0);
        double shockwaveRadius = (tier == 3) ? 215.0 : 0.0;
        int shockwaveDmg = 72 + effBonus * 2;
        boolean struckAny = false;

        java.util.List<Enemy> __el851 = enemies; for (int __ei851 = 0; __ei851 < __el851.size(); __ei851++) { Enemy e = __el851.get(__ei851); if (e == null) continue;
            if (e.isDead()) continue;
            double rxE = e.getCenterX() - ox;
            double ryE = e.getCenterY() - oy;
            double proj = rxE * dx + ryE * dy;
            double radial = Math.hypot(rxE, ryE);
            boolean onBeam = (proj >= 0 && proj <= beamDist && Math.abs(rxE * (-dy) + ryE * dx) <= hitHalfW);
            boolean inShockwave = (tier == 3 && radial <= shockwaveRadius);
            if (onBeam || inShockwave) {
                struckAny = true;
                int dVal = (onBeam && inShockwave) ? (beamDmg + shockwaveDmg / 2)
                        : (onBeam ? beamDmg : shockwaveDmg);
                e.takeDamage(dVal);
                double kbDirX = (radial > 1.0) ? (rxE / radial) : (dx >= 0 ? 1.0 : -1.0);
                double kbForce = inShockwave ? 420.0 : (tier == 2 ? 290.0 : 190.0);
                e.applyKnockback(kbDirX * kbForce, inShockwave ? -195.0 : -125.0);
                particles.add(Particle.createImpact(sprites, e.getCenterX(), e.getCenterY(), Particle.Type.SPARK));
                String tag = inShockwave && !onBeam ? ("SHOCKWAVE " + dVal + "!") : ("ARCANE " + dVal + "!");
                damageNumbers.add(new DamageNumber(e.getCenterX(), e.getY() - 8, tag,
                        tier == 3 ? new Color(0xffea78) : new Color(0xd68cff), true));
            }
        }
        if (struckAny) {
            SoundManager.play(SoundManager.Sound.ARCANE_ZAP);
        }

        int boltCount = (tier == 3) ? 8 : ((tier == 2) ? 5 : 3);
        int boltDmg = ((tier == 3) ? 26 : ((tier == 2) ? 20 : 15)) + effBonus;
        double spread = (tier == 3) ? 1.80 : ((tier == 2) ? 1.25 : 0.72);
        for (int i = 0; i < boltCount; i++) {
            double frac = (boltCount == 1) ? 0.0 : ((double) i / (boltCount - 1) - 0.5);
            double ang = aimAngle + frac * spread;
            projectiles.add(new Projectile(sprites, ox, oy, ang, 465.0,
                    Projectile.Type.HOMING_VOID, Projectile.Owner.PLAYER, boltDmg, tier >= 2, 0.0));
        }
        return true;
    }

    public void trySpecial(TileMap map, List<Rectangle> extraPlatforms, List<Enemy> enemies,
                           List<TossedCoin> coins, List<Projectile> projectiles, List<Particle> particles,
                           List<DamageNumber> damageNumbers, Renderer renderer) {
        trySignature(map, extraPlatforms, enemies, coins, projectiles, particles, damageNumbers, null, renderer);
    }

    public boolean trySignature(TileMap map, List<Rectangle> extraPlatforms, List<Enemy> enemies,
                                List<TossedCoin> coins, List<Projectile> projectiles, List<Particle> particles,
                                List<DamageNumber> damageNumbers, List<BeamEffect> beams, Renderer renderer) {
        if (dead) return false;
        // Mercenary Coin Toss has ZERO internal cooldown — limited strictly by remaining coin count!
        if (playerClass != PlayerClass.MERCENARY && signatureCooldown > 0) return false;
        signatureCooldownMax = playerClass.signatureCooldownSec;

        switch (playerClass) {
            case KNIGHT: {
                int cost = 25;
                boolean inf = utilities.PlaytestCheats.isInfiniteResources();
                if (!inf && mana < cost) {
                    damageNumbers.add(new DamageNumber(getCenterX(), y - 8, "LOW MANA", new Color(0x66b8ff), false));
                    SoundManager.play(SoundManager.Sound.UI_CLICK);
                    return false;
                }
                if (!inf) mana -= cost;
                signatureCooldown = inf ? 0.0 : signatureCooldownMax;
                holyShieldHits = 2;
                holyShieldTimer = 6.5;
                holyImbueTimer = 6.5;
                SoundManager.play(SoundManager.Sound.HOLY_SHIELD);
                if (renderer != null) renderer.addShake(0.14, 3);
                for (int i = 0; i < 8; i++) {
                    particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
                }
                damageNumbers.add(new DamageNumber(getCenterX(), y - 10, "HOLY SHIELD!", new Color(0xfabc2a), true));
                return true;
            }
            case MERCENARY: {
                if (!tryTossCoin(coins)) {
                    damageNumbers.add(new DamageNumber(getCenterX(), y - 8, "NO COINS", Color.GRAY, false));
                    return false;
                }
                signatureCooldown = 0.0;
                return true;
            }
            case SCHOLAR: {
                return fireScholarSignature(0.0, map, enemies, projectiles, particles, damageNumbers, beams, renderer);
            }
            case ROGUE: {
                int cost = 20;
                boolean inf = utilities.PlaytestCheats.isInfiniteResources();
                if (!inf && mana < cost) {
                    damageNumbers.add(new DamageNumber(getCenterX(), y - 8, "LOW MANA", new Color(0x66b8ff), false));
                    SoundManager.play(SoundManager.Sound.UI_CLICK);
                    return false;
                }
                double dx = Math.cos(aimAngle);
                double dy = Math.sin(aimAngle);
                double bestDist = 420.0;
                Enemy hitEnemy = null;
                java.util.List<Enemy> __el948 = enemies; for (int __ei948 = 0; __ei948 < __el948.size(); __ei948++) { Enemy e = __el948.get(__ei948); if (e == null) continue;
                    if (e.isDead()) continue;
                    double ex = e.getCenterX() - getCenterX();
                    double ey = e.getCenterY() - getCenterY();
                    double proj = ex * dx + ey * dy;
                    if (proj > 16 && proj < bestDist) {
                        double perp = Math.abs(ex * (-dy) + ey * dx);
                        if (perp <= 38.0) {
                            bestDist = proj;
                            hitEnemy = e;
                        }
                    }
                }
                if (hitEnemy != null) {
                    if (!inf) mana -= cost;
                    signatureCooldown = inf ? 0.0 : signatureCooldownMax;
                    grappleTarget = hitEnemy;
                    grappleX = hitEnemy.getCenterX();
                    grappleY = hitEnemy.getCenterY();
                    grappling = true;
                    grappleTimer = 0.55;
                    iFrameTimer = Math.max(iFrameTimer, 0.55);
                    SoundManager.play(SoundManager.Sound.DASH);
                    return true;
                }
                for (double d = 24; d <= 390; d += 12) {
                    double px = getCenterX() + dx * d;
                    double py = getCenterY() + dy * d;
                    int col = (int) (px / Constants.TILE);
                    int row = (int) (py / Constants.TILE);
                    boolean hitPlat = false;
                    if (extraPlatforms != null) {
                        for (Rectangle r : extraPlatforms) {
                            if (r.contains(px, py)) { hitPlat = true; break; }
                        }
                    }
                    if (hitPlat || TileMap.isSolid(map.getForeground(col, row)) || TileMap.isOneWayPlatform(map.getForeground(col, row))) {
                        if (!inf) mana -= cost;
                        signatureCooldown = inf ? 0.0 : signatureCooldownMax;
                        grappleTarget = null;
                        grappleX = px;
                        grappleY = py;
                        grappling = true;
                        grappleTimer = 0.50;
                        iFrameTimer = Math.max(iFrameTimer, 0.50);
                        SoundManager.play(SoundManager.Sound.DASH);
                        return true;
                    }
                }
                signatureCooldown = inf ? 0.0 : 0.45;
                return false;
            }
            case RANGER: {
                int cost = 25;
                boolean inf = utilities.PlaytestCheats.isInfiniteResources();
                if (!inf && mana < cost) {
                    damageNumbers.add(new DamageNumber(getCenterX(), y - 8, "LOW MANA", new Color(0x66b8ff), false));
                    SoundManager.play(SoundManager.Sound.UI_CLICK);
                    return false;
                }
                if (!inf) mana -= cost;
                signatureCooldown = inf ? 0.0 : signatureCooldownMax;
                vy = -520.0;
                onGround = false;
                jumpsRemaining = MAX_JUMPS - 1;
                quickdrawShotsLeft = 3;
                quickdrawTimer = 2.8;
                cancelBowCharge();
                SoundManager.play(SoundManager.Sound.DOUBLE_JUMP);
                particles.add(Particle.createDust(sprites, getCenterX(), y + height));
                damageNumbers.add(new DamageNumber(getCenterX(), y - 12, "QUICKDRAW x3!", new Color(0x3ad6f2), true));
                return true;
            }
        }
        return false;
    }

    /**
     * Handles held vs released attack input cleanly (supports Charge Bow, Hitscan Coin Ricochet, Melee Swing, & Firearms).
     */
    public void handleAttackInput(boolean attackDown, double dt, TileMap map, List<Projectile> projectiles,
                                  List<Particle> particles, List<Enemy> enemies, List<DamageNumber> damageNumbers,
                                  List<TossedCoin> coins, List<BeamEffect> beams, Renderer renderer,
                                  TrainingDummy dummy, ui.TutorialManager tutorial) {
        Weapon w = getActiveWeapon();
        if (dashing || grappling || w == null) {
            cancelBowCharge();
            return;
        }

        if (w.getId() == 2) {
            // Ranger Aerial Quickdraw fires instant full-Crit rapid bow shots!
            if (quickdrawTimer > 0 && quickdrawShotsLeft > 0) {
                cancelBowCharge();
                if (attackDown && w.canAttack()) {
                    fireChargedBow(w, 1.0, projectiles, particles);
                    quickdrawShotsLeft--;
                    w.update(Math.max(0, w.getCooldownTime() - 0.14));
                    if (quickdrawShotsLeft <= 0) {
                        quickdrawTimer = 0;
                    }
                }
                return;
            }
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
        if (dashing || grappling || w == null) return;

        if (w.usesAmmo()) {
            if (w.isReloading()) return;
            if (w.getCurrentAmmo() <= 0) {
                if (w.startReload()) SoundManager.play(SoundManager.Sound.RELOAD_START);
                return;
            }
        }
        boolean quickdrawShot = (quickdrawTimer > 0 && quickdrawShotsLeft > 0);
        if (!quickdrawShot && !w.canAttack()) return;
        attackPulseTimer = 0.16;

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
            fireChargedBow(w, quickdrawShot ? 1.0 : 0.0, projectiles, particles);
            if (quickdrawShot) {
                quickdrawShotsLeft--;
                if (quickdrawShotsLeft <= 0) quickdrawTimer = 0;
            }
            return;
        }

        if (w.usesAmmo()) {
            w.consumeAmmo();
        }
        w.triggerCooldown();
        if (quickdrawShot) {
            w.update(Math.max(0, w.getCooldownTime() - 0.16));
            quickdrawShotsLeft--;
            if (quickdrawShotsLeft <= 0) quickdrawTimer = 0;
        }

        double pCenterX = getCenterX();
        double pCenterY = getCenterY();

        boolean isCrit = quickdrawShot || Math.random() < getEffectiveCritChance();
        double critMult = isCrit ? 1.75 : 1.0;
        int totalDamage = (int) Math.round((w.getBaseDamage() + getEffectiveBonusAttack()) * critMult);

        if (w.getType() == Weapon.Type.MELEE) {
            boolean holyImbued = (playerClass == PlayerClass.KNIGHT && holyImbueTimer > 0);
            if (holyImbued) totalDamage += 14;
            meleeThrustAnim = w.isThrustWeapon();
            SoundManager.play(SoundManager.Sound.SLASH);
            meleeSwingDuration = Math.min(0.24, Math.max(0.12, w.getCooldownTime() * 0.65));
            meleeSwingTimer = meleeSwingDuration;
            meleeSwingDir = -meleeSwingDir;
            rogueOffhandNext = !rogueOffhandNext;

            double slashScale = w.isThrustWeapon() ? 1.48
                    : ((w.getId() == 1 || w.getId() == 9) ? 1.38 : (w.getId() == 5 ? 0.90 : 1.10));
            if (holyImbued) slashScale *= 1.30;

            double slashDist = w.getRange() * 0.68;
            double slashX = pCenterX + Math.cos(aimAngle) * slashDist;
            double slashY = pCenterY + Math.sin(aimAngle) * slashDist;
            particles.add(Particle.createSlash(sprites, slashX, slashY, aimAngle, slashScale));

            if (w.isThrustWeapon() && beams != null) {
                Color thrustCol = (w.getId() == 21) ? new Color(0xe62e3d) : (holyImbued ? new Color(0xffea78) : new Color(0x96f2ff));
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
                java.util.List<Enemy> __el1221 = enemies; for (int __ei1221 = 0; __ei1221 < __el1221.size(); __ei1221++) { Enemy se = __el1221.get(__ei1221); if (se == null) continue;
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
            if (holyImbued || w.getId() == 8 || w.getId() == 9 || w.getId() == 20) {
                for (int k = 0; k < 3; k++) {
                    particles.add(Particle.createImpact(sprites, slashX, slashY, Particle.Type.SPARK));
                }
            }

            double hitCone = w.isThrustWeapon() ? Math.toRadians(36) : Math.toRadians(holyImbued ? 78 : 65);
            java.util.List<Enemy> __el1241 = enemies; for (int __ei1241 = 0; __ei1241 < __el1241.size(); __ei1241++) { Enemy e = __el1241.get(__ei1241); if (e == null) continue;
                if (e.isDead()) continue;
                double dx = e.getCenterX() - pCenterX;
                double dy = e.getCenterY() - pCenterY;
                double dist = Math.hypot(dx, dy);

                if (dist <= w.getRange() + e.getWidth() / 2.0) {
                    double targetAngle = Math.atan2(dy, dx);
                    double angleDiff = Math.abs(normalizeAngle(targetAngle - aimAngle));
                    if (angleDiff < hitCone) {
                        boolean guarded = !holyImbued && e.blocksFrontalHit(pCenterX, pCenterY);
                        int dealt = guarded ? Math.max(1, (int) Math.round(totalDamage * 0.20)) : totalDamage;
                        e.takeDamage(dealt);
                        double kx = Math.cos(aimAngle) * (w.isThrustWeapon() ? 330 : 280) * (guarded ? 0.35 : 1.0);
                        double ky = Math.sin(aimAngle) * 200 - 70;
                        e.applyKnockback(kx, ky);
                        SoundManager.play(guarded ? SoundManager.Sound.PARRY_CLANG : SoundManager.Sound.HIT);
                        particles.add(Particle.createImpact(sprites, e.getCenterX(), e.getCenterY(),
                                guarded ? Particle.Type.SPARK : Particle.Type.BLOOD));
                        int shownDmg = utilities.PlaytestCheats.previewScaledDamage(dealt);
                        damageNumbers.add(new DamageNumber(e.getCenterX(), e.getY() - 4,
                                guarded ? ("GUARD " + shownDmg) : (shownDmg + ((isCrit || holyImbued) ? "!" : "")),
                                guarded ? new Color(0x9cb4cc) : (holyImbued ? new Color(0xffea78) : (isCrit ? new Color(0xfabc2a) : Color.YELLOW)),
                                !guarded && (isCrit || holyImbued)));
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

            Enemy target = findNearestEnemy(enemies, curX, curY, 680.0);
            if (target != null) {
                if (beams != null) {
                    beams.add(new BeamEffect(curX, curY, target.getCenterX(), target.getCenterY(), new Color(0xfabc2a), Color.WHITE, 5.5f, 0.28));
                }
                target.takeDamage(ricochetDmg);
                target.applyKnockback((target.getCenterX() >= curX ? 1 : -1) * 260, -90);
                SoundManager.play(SoundManager.Sound.HIT);
                particles.add(Particle.createImpact(sprites, target.getCenterX(), target.getCenterY(), Particle.Type.SPARK));
                damageNumbers.add(new DamageNumber(target.getCenterX(), target.getY() - 8,
                        (chains > 1 ? "+" + chains + "x RICOCHET " : "RICOCHET ") + utilities.PlaytestCheats.previewScaledDamage(ricochetDmg) + "!", new Color(0xffea78), true));
            } else if (dummy != null) {
                if (beams != null) {
                    beams.add(new BeamEffect(curX, curY, dummy.getCenterX(), dummy.getCenterY(), new Color(0xfabc2a), Color.WHITE, 5.0f, 0.28));
                }
                dummy.onHit(ricochetDmg, dummy.getCenterX() > curX, particles, damageNumbers);
                if (tutorial != null) tutorial.notifyDummyHit();
            } else if (beams != null) {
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
        if (dashing || parryTimer > 0.08 || (meleeSwingTimer > meleeSwingDuration * 0.45 && onGround)) {
            frameIdx = 19; // dash / attack lunge stance
        } else if (!onGround) {
            if (vy < -90.0) frameIdx = 16;      // jump rise
            else if (vy <= 90.0) frameIdx = 17; // apex hang
            else frameIdx = 18;                 // fall
        } else {
            frameIdx = walkFrame;
        }

        BufferedImage heroImg = getHeroSprite(frameIdx);
        String sheetKey = getHeroSheetKey();
        config.GameConfig.SpriteDef def = sprites.getConfig().getSpriteDef(sheetKey);
        int hw = (def != null) ? def.width : 32;
        int hh = (def != null) ? def.height : 32;
        int ox = (def != null) ? def.offsetX : -6;
        int oy = (def != null) ? def.offsetY : -2;

        Object oldInterp = g.getRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        int drawX = rx + ox;
        int drawY = ry + oy;
        if (!facingRight) {
            g.drawImage(heroImg, drawX + hw, drawY, -hw, hh, null);
        } else {
            g.drawImage(heroImg, drawX, drawY, hw, hh, null);
        }

        // Stage 6 Boiling Water Scalding DoT status orange/red tint aura
        if (scaldingTimer > 0) {
            int heatAlpha = 85 + ((int) (scaldingTimer * 18) % 2) * 45;
            g.setColor(new Color(255, 92, 24, heatAlpha));
            g.fillOval(rx - 4, ry - 4, width + 8, height + 8);
            g.setColor(new Color(255, 190, 90, 180));
            g.drawOval(rx - 4, ry - 4, width + 8, height + 8);
        }

        // Rogue grappling hook chain
        if (grappling) {
            Stroke oldS = g.getStroke();
            g.setColor(new Color(0x8fa3b8));
            g.setStroke(STROKE_GRAPPLE);
            g.drawLine(rx + width / 2, ry + height / 2, (int) Math.round(grappleX - camX), (int) Math.round(grappleY - camY));
            g.setColor(new Color(0x62db58));
            g.fillOval((int) Math.round(grappleX - camX) - 4, (int) Math.round(grappleY - camY) - 4, 8, 8);
            g.setStroke(oldS);
        }

        // Knight Holy Shield active radiant aura
        if (holyShieldHits > 0 && holyShieldTimer > 0) {
            g.setColor(new Color(250, 188, 42, 70));
            g.fillOval(rx - 8, ry - 6, width + 16, height + 12);
            g.setColor(new Color(255, 234, 120, 210));
            g.drawOval(rx - 8, ry - 6, width + 16, height + 12);
        }

        // Scholar Signature Levitation Runic Circle & 3-Tier Charge Gauge
        if (scholarSigCharging) {
            double frac = Math.min(1.0, scholarSigChargeTime / SCHOLAR_FULL_CHARGE_SEC);
            boolean fullTier = scholarSigChargeTime >= SCHOLAR_FULL_CHARGE_SEC;
            boolean midTier  = scholarSigChargeTime >= SCHOLAR_MID_CHARGE_SEC;
            Color ringCol = fullTier ? new Color(0xffea78) : (midTier ? new Color(0x88f4ff) : new Color(0xd68cff));

            // Floating arcane levitation runic circle beneath feet
            int footX = rx + width / 2;
            int footY = ry + height + 2;
            int ringRx = 18 + (int) Math.round(frac * 10);
            int ringRy = 6 + (int) Math.round(frac * 3);
            g.setColor(new Color(173, 71, 240, 75));
            g.fillOval(footX - ringRx, footY - ringRy, ringRx * 2, ringRy * 2);
            g.setColor(ringCol);
            g.drawOval(footX - ringRx, footY - ringRy, ringRx * 2, ringRy * 2);
            g.drawOval(footX - ringRx + 5, footY - ringRy + 2, Math.max(4, (ringRx - 5) * 2), Math.max(2, (ringRy - 2) * 2));
            // Orbiting arcane glyph nodes on the levitation circle
            for (int n = 0; n < 6; n++) {
                double ang = animTimer * 0.65 + n * (Math.PI / 3.0);
                int gx = footX + (int) Math.round(Math.cos(ang) * ringRx);
                int gy = footY + (int) Math.round(Math.sin(ang) * ringRy);
                g.setColor(Color.WHITE);
                g.fillRect(gx - 1, gy - 1, 3, 3);
            }

            // Central gathering arcane aura around Scholar
            int rad = 16 + (int) Math.round(frac * 15);
            g.setColor(new Color(173, 71, 240, fullTier ? 115 : 80));
            g.fillOval(rx + width / 2 - rad, ry + height / 2 - rad, rad * 2, rad * 2);
            g.setColor(ringCol);
            g.drawOval(rx + width / 2 - rad, ry + height / 2 - rad, rad * 2, rad * 2);

            // Overhead 3-Tier Charge Progress Bar with mid-tier tick notch
            int barW = 38;
            int bx = rx + (width - barW) / 2;
            int by = ry - 15;
            g.setColor(new Color(0x14121a));
            g.fillRect(bx - 1, by - 1, barW + 2, 6);
            g.setColor(ringCol);
            g.fillRect(bx, by, (int) Math.round(barW * frac), 4);
            int midTick = bx + (int) Math.round(barW * (SCHOLAR_MID_CHARGE_SEC / SCHOLAR_FULL_CHARGE_SEC));
            g.setColor(Color.WHITE);
            g.drawLine(midTick, by - 1, midTick, by + 4);
        }

        // Ranger Aerial Quickdraw mid-air indicator
        if (quickdrawTimer > 0 && quickdrawShotsLeft > 0) {
            g.setColor(new Color(58, 214, 242, 160));
            g.drawOval(rx - 6, ry - 6, width + 12, height + 12);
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

                if (playerClass == PlayerClass.KNIGHT && holyImbueTimer > 0 && w.getType() == Weapon.Type.MELEE) {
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
        if (holyShieldHits > 0 && holyShieldTimer > 0) {
            holyShieldHits--;
            if (holyShieldHits <= 0) holyShieldTimer = 0;
            iFrameTimer = 0.55;
            shieldBlockedFlag = true;
            SoundManager.play(SoundManager.Sound.PARRY_CLANG);
            return;
        }
        super.takeDamage(amount);
        iFrameTimer = 0.85; // 0.85s invulnerability window
        SoundManager.play(SoundManager.Sound.PLAYER_HURT);
    }

    /** Developer Playtest trigger: restores full HP, MP, dashes, coins & clip ammo. */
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
    public int getHolyShieldHits() { return (holyShieldTimer > 0) ? holyShieldHits : 0; }
    public double getHolyShieldTimer() { return holyShieldTimer; }
    public double getHolyImbueTimer() { return holyImbueTimer; }
    public int getQuickdrawShotsLeft() { return (quickdrawTimer > 0) ? quickdrawShotsLeft : 0; }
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
    public boolean isScholarChanneling() { return scholarSigCharging; }
    public boolean isAttackPulseActive() { return attackPulseTimer > 0; }
    public boolean consumeAttackPulseNear(double wx, double wy, double radius) {
        if (attackPulseTimer <= 0) return false;
        if (Math.hypot(getCenterX() - wx, getCenterY() - wy) <= radius) {
            attackPulseTimer = 0.0;
            return true;
        }
        return false;
    }
    public boolean isDashing() { return dashing || grappling; }
    public void grantPostCutsceneGrace(double seconds) {
        this.iFrameTimer = Math.max(this.iFrameTimer, seconds);
    }

    public boolean isInvulnerable() { return dashing || grappling || iFrameTimer > 0; }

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
