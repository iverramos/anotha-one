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
    protected boolean roomOutdoor = true;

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

    public void scaleHealth(double mult) {
        int scaled = Math.max(1, (int) Math.round(maxHealth * mult));
        this.maxHealth = scaled;
        this.health = scaled;
    }

    public boolean isParryableAttack() { return false; }
    public void stunFromParry() {}
    public boolean blocksFrontalHit(double attackerX, double attackerY) { return false; }
    public String getBossBarTitle() { return null; }

    public abstract void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles);

    @Override
    public void update(double dt) {
        if (hitFlashTimer > 0) hitFlashTimer -= dt;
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
        if (hitFlashTimer > 0) {
            img = getWhiteFlashImage(img);
        }

        if (flipH) {
            g.drawImage(img, drawX + w, drawY, -w, h, null);
        } else {
            g.drawImage(img, drawX, drawY, w, h, null);
        }
    }

    public double getHitFlashTimer() { return hitFlashTimer; }
    public int getContactDamage() { return contactDamage; }
}
