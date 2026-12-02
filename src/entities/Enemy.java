package entities;

import audio.SoundManager;
import combat.DamageNumber;
import rendering.SpriteManager;
import world.TileMap;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Base enemy class providing AI hooks, room context for safe navigation/teleports,
 * shield/parry hooks, contact damage, hit flashes, and loot drops.
 */
public abstract class Enemy extends Entity {
    private static final Map<BufferedImage, BufferedImage> FLASH_CACHE = new IdentityHashMap<>();
    protected final SpriteManager sprites;
    protected final int contactDamage;
    protected final int goldReward;
    protected boolean facingRight = true;
    protected double animTimer;
    protected TileMap roomMap;
    protected List<Rectangle> roomExtraPlatforms = Collections.emptyList();
    protected List<Enemy> roomAllies = Collections.emptyList();
    protected world.Room roomRef;
    protected boolean roomOutdoor = true;
    protected double allyShieldTimer = 0.0;
    protected boolean enrageThresholdTriggered = false;
    protected boolean enrageDialoguePending = false;
    protected boolean introDialogueTriggered = false;
    protected String activeClassReactionQuote = null;
    protected double classReactionQuoteTimer = 0.0;
    protected boolean classReactionTriggered = false;
    protected boolean classPunishWindow = false;
    protected combat.PlayerClass lastAttackerClass = combat.PlayerClass.KNIGHT;
    protected double skillStaggerTimer = 0.0;
    protected double snareSlowTimer = 0.0;
    protected double snareSlowMult = 1.0;

    public Enemy(SpriteManager sprites, double x, double y, int width, int height, int maxHealth, int contactDamage, int goldReward) {
        super(x, y, width, height, maxHealth);
        this.sprites = sprites;
        this.contactDamage = contactDamage;
        this.goldReward = goldReward;
    }

    public void setRoomContext(TileMap map, List<Rectangle> extraPlatforms, boolean outdoor) {
        this.roomMap = map;
        this.roomExtraPlatforms = (extraPlatforms != null) ? extraPlatforms : Collections.emptyList();
        this.roomOutdoor = outdoor;
    }

    public void setRoomAllies(List<Enemy> allies, world.Room room) {
        this.roomAllies = (allies != null) ? allies : Collections.emptyList();
        this.roomRef = room;
    }

    public void applyAllyShield(double duration) {
        this.allyShieldTimer = Math.max(this.allyShieldTimer, duration);
    }

    public boolean hasAllyShield() {
        return allyShieldTimer > 0;
    }

    @Override
    public void takeDamage(int amount) {
        int previousHP = this.health;
        int scaled = utilities.PlaytestCheats.applyPlayerDamageMultiplier(amount, maxHealth);
        int eff = (allyShieldTimer > 0 && scaled > 1
                && utilities.PlaytestCheats.getDamageMode() != utilities.PlaytestCheats.DamageMode.ONE_HIT_KILL)
                ? Math.max(1, (int) Math.round(scaled * 0.55)) : scaled;
        if (classPunishWindow && lastAttackerClass == combat.PlayerClass.MERCENARY && eff > 1) {
            eff = (int) Math.round(eff * 1.18);
        }
        super.takeDamage(eff);
        String enrageId = getEnrageDialogueEventId();
        if (!enrageThresholdTriggered && enrageId != null
                && previousHP > maxHealth * 0.5
                && this.health <= maxHealth * 0.5
                && this.health > 0) {
            enrageThresholdTriggered = true;
            enrageDialoguePending = true;
            onEnrageThresholdCrossed();
        }
    }

    public String getIntroDialogueEventId() { return null; }
    public String getEnrageDialogueEventId() { return null; }
    public String getDefeatDialogueEventId() { return null; }
    protected void onEnrageThresholdCrossed() {}

    public boolean tryConsumeIntroDialogue() {
        if (!introDialogueTriggered && getIntroDialogueEventId() != null && !dead) {
            introDialogueTriggered = true;
            return true;
        }
        return false;
    }

    public boolean consumeEnrageDialoguePending() {
        if (enrageDialoguePending) {
            enrageDialoguePending = false;
            return !dead;
        }
        return false;
    }

    public boolean hasTriggeredEnrageDialogue() { return enrageThresholdTriggered; }
    public String getActiveClassReactionQuote() {
        return (classReactionQuoteTimer > 0) ? activeClassReactionQuote : null;
    }

    protected void triggerClassReactionOnce(String quote) {
        if (!classReactionTriggered && quote != null && !quote.isEmpty()) {
            classReactionTriggered = true;
            activeClassReactionQuote = quote;
            classReactionQuoteTimer = 4.6;
        }
    }

    public void scaleHealth(double mult) {
        int scaled = Math.max(1, (int) Math.round(maxHealth * mult));
        this.maxHealth = scaled;
        this.health = scaled;
    }

    public boolean isParryableAttack() { return false; }
    public void stunFromParry() {}
    public boolean blocksFrontalHit(double attackerX, double attackerY) { return false; }
    public String getBossBarTitle() { return null; }

    public void applySkillStagger(double duration) {
        if (isParryableAttack()) {
            stunFromParry();
        }
        hitFlashTimer = Math.max(hitFlashTimer, 0.22);
        if (getBossBarTitle() == null) {
            skillStaggerTimer = Math.max(skillStaggerTimer, duration);
            vx *= 0.2;
        }
    }

    public double getSkillStaggerTimer() { return skillStaggerTimer; }

    public void applyNatureSnare(double duration, double slowMult) {
        snareSlowTimer = Math.max(snareSlowTimer, duration);
        snareSlowMult = Math.min(snareSlowMult, Math.max(0.10, slowMult));
    }

    public boolean isNatureSnared() { return snareSlowTimer > 0; }

    public void applySnareMotionDamping() {
        if (snareSlowTimer > 0) {
            vx *= snareSlowMult;
        }
    }

    protected BufferedImage selectEnemyFrame(BufferedImage[] frames, int normalIdx) {
        if (frames == null || frames.length == 0) return null;
        if (hitFlashTimer > 0.01 && frames.length >= 5 && getBossBarTitle() == null) {
            return frames[4];
        }
        return frames[Math.min(frames.length - 1, Math.max(0, normalIdx))];
    }

    public abstract void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles);

    @Override
    public void update(double dt) {
        if (hitFlashTimer > 0) hitFlashTimer -= dt;
        if (allyShieldTimer > 0) allyShieldTimer = Math.max(0, allyShieldTimer - dt);
        if (classReactionQuoteTimer > 0) classReactionQuoteTimer = Math.max(0, classReactionQuoteTimer - dt);
        if (skillStaggerTimer > 0) skillStaggerTimer = Math.max(0, skillStaggerTimer - dt);
        if (snareSlowTimer > 0) {
            snareSlowTimer = Math.max(0, snareSlowTimer - dt);
            if (snareSlowTimer <= 0) snareSlowMult = 1.0;
        }
        vx *= 0.88; // horizontal friction
    }

    public void checkContactPlayer(Player player, List<DamageNumber> damageNumbers) {
        if (dead || player.isDead() || player.isInvulnerable()) return;
        if (getBounds().intersects(player.getBounds())) {
            player.takeDamage(contactDamage);
            if (player.consumeShieldBlockedPop()) {
                damageNumbers.add(new DamageNumber(player.getCenterX(), player.getY() - 6,
                        "SHIELDED!", new Color(0xfabc2a), true));
            } else {
                damageNumbers.add(new DamageNumber(player.getCenterX(), player.getY() - 4,
                        "-" + contactDamage, new Color(0xe62e3d), false));
            }
        }
    }

    public List<Pickup> spawnDeathLoot() {
        List<Pickup> loot = new ArrayList<>();
        int coinCount = Math.max(1, goldReward / 5);
        for (int i = 0; i < coinCount; i++) {
            loot.add(Pickup.createCoin(sprites, x + width / 2.0 + (i - coinCount / 2.0) * 4, y, 5));
        }
        // 25% chance of health heart drop
        if (Math.random() < 0.25) {
            loot.add(Pickup.createHeart(sprites, x + width / 2.0, y - 4, 20));
        }
        // Rare 14% chance of random consumable drop (Potions & Tonics for Slots 3-4)
        if (Math.random() < 0.14) {
            loot.add(Pickup.createConsumable(sprites, x + width / 2.0 + 6, y - 8, combat.Consumable.randomDrop()));
        }
        return loot;
    }

    private static BufferedImage getWhiteFlashImage(BufferedImage img) {
        synchronized (FLASH_CACHE) {
            BufferedImage cached = FLASH_CACHE.get(img);
            if (cached != null) return cached;
            if (FLASH_CACHE.size() > 512) {
                FLASH_CACHE.clear();
            }
            int w = img.getWidth();
            int h = img.getHeight();
            BufferedImage flashImg = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int argb = img.getRGB(x, y);
                    if ((argb >>> 24) > 50) {
                        flashImg.setRGB(x, y, 0xFFFFFFFF);
                    }
                }
            }
            FLASH_CACHE.put(img, flashImg);
            return flashImg;
        }
    }

    protected void drawSpriteWithFlash(Graphics2D g, BufferedImage img, int drawX, int drawY, int w, int h, boolean flipH) {
        if (allyShieldTimer > 0) {
            g.setColor(new Color(173, 71, 240, 68));
            g.fillOval(drawX - 2, drawY - 2, w + 4, h + 4);
            g.setColor(new Color(150, 242, 255, 195));
            g.drawOval(drawX - 2, drawY - 2, w + 4, h + 4);
        }
        if (hitFlashTimer > 0) {
            img = getWhiteFlashImage(img);
        }

        if (flipH) {
            g.drawImage(img, drawX + w, drawY, -w, h, null);
        } else {
            g.drawImage(img, drawX, drawY, w, h, null);
        }
        if (snareSlowTimer > 0) {
            int baseY = drawY + h - 8;
            g.setColor(new Color(45, 168, 72, 200));
            g.drawOval(drawX + 2, baseY - 3, Math.max(8, w - 4), 8);
            g.setColor(new Color(140, 240, 120, 210));
            g.drawLine(drawX + 4, baseY + 4, drawX + w / 2, baseY - 3);
            g.drawLine(drawX + w / 2, baseY - 3, drawX + w - 4, baseY + 4);
        }
    }

    /** Pulsing crimson/gold/void 50% HP Enrage aura rendered behind enraged bosses. */
    protected void drawBossEnrageAura(Graphics2D g, int rx, int ry, Color auraColor) {
        double pulse = 0.5 + 0.5 * Math.sin(animTimer * 2.4);
        int pad = 8 + (int) Math.round(pulse * 6);
        g.setColor(new Color(auraColor.getRed(), auraColor.getGreen(), auraColor.getBlue(), 46 + (int) (pulse * 42)));
        g.fillOval(rx - pad, ry - pad, width + pad * 2, height + pad * 2);
        g.setColor(new Color(auraColor.getRed(), auraColor.getGreen(), auraColor.getBlue(), 185));
        g.drawOval(rx - pad + 2, ry - pad + 2, width + (pad - 2) * 2, height + (pad - 2) * 2);
    }

    public double getHitFlashTimer() { return hitFlashTimer; }
    public int getContactDamage() { return contactDamage; }
}
