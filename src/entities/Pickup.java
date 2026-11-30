package entities;

import combat.Consumable;
import combat.Weapon;
import rendering.FontManager;
import rendering.SpriteManager;
import utilities.Constants;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

/**
 * Floor drops: Bouncing gold coins, healing hearts, Consumables (Slots 3-4),
 * and Weapons requiring deliberate [E] pickup & stat comparison (no auto-equip).
 */
public final class Pickup {
    public enum Type { COIN, HEART, WEAPON, CONSUMABLE }

    private static final Font FONT_HDR = FontManager.bold(12f);
    private static final Font FONT_SUB = FontManager.regular(11f);
    private static final Color COL_TOOLTIP_BG = new Color(14, 12, 22, 232);
    private static final Color COL_GOLD = new Color(0xfabc2a);
    private static final Color COL_GREEN = new Color(0x62db58);
    private static final Color COL_RED = new Color(0xe62e3d);
    private static final Color COL_SUB = new Color(0xa8b6cc);
    private static final Color COL_CONS_STAT = new Color(0xd0dced);

    private double x, y;
    private double vx, vy;
    private final Type type;
    private final int value; // gold amount or heal amount
    private final Weapon weapon;
    private final Consumable consumable;
    private boolean onGround;
    private boolean collected;
    private double bobTimer;
    private final SpriteManager sprites;
    private final Rectangle boundsCache = new Rectangle();
    private final BufferedImage coinSprite;
    private final BufferedImage heartSprite;
    private final Color itemGlowColor;

    public Pickup(SpriteManager sprites, double x, double y, Type type, int value, Weapon weapon) {
        this(sprites, x, y, type, value, weapon, null);
    }

    public Pickup(SpriteManager sprites, double x, double y, Type type, int value, Weapon weapon, Consumable consumable) {
        this.sprites = sprites;
        this.x = x;
        this.y = y;
        this.type = type;
        this.value = value;
        this.weapon = weapon;
        this.consumable = consumable;
        this.vx = (Math.random() - 0.5) * 110;
        this.vy = -110 - Math.random() * 90;
        this.bobTimer = Math.random() * Math.PI * 2;
        BufferedImage hud = sprites.sprite("hud")[0];
        this.heartSprite = hud.getSubimage(0, 0, 24, 24);
        this.coinSprite = hud.getSubimage(104, 0, 20, 20);
        if (type == Type.WEAPON && weapon != null) {
            Color glow = weapon.getRarity().color;
            this.itemGlowColor = new Color(glow.getRed(), glow.getGreen(), glow.getBlue(), 60);
        } else if (type == Type.CONSUMABLE && consumable != null) {
            Color c = consumable.color;
            this.itemGlowColor = new Color(c.getRed(), c.getGreen(), c.getBlue(), 55);
        } else {
            this.itemGlowColor = null;
        }
    }

    public static Pickup createCoin(SpriteManager sm, double x, double y, int value) {
        return new Pickup(sm, x, y, Type.COIN, value, null, null);
    }

    public static Pickup createHeart(SpriteManager sm, double x, double y, int heal) {
        return new Pickup(sm, x, y, Type.HEART, heal, null, null);
    }

    public static Pickup createWeapon(SpriteManager sm, double x, double y, Weapon w) {
        return new Pickup(sm, x, y, Type.WEAPON, 0, w, null);
    }

    public static Pickup createConsumable(SpriteManager sm, double x, double y, Consumable c) {
        return new Pickup(sm, x, y, Type.CONSUMABLE, 1, null, c);
    }

    public void update(double dt, double playerX, double playerY) {
        if (collected) return;
        bobTimer += dt * 4;

        // Magnet attraction toward player ONLY for coins
        double dx = playerX - x;
        double dy = playerY - y;
        double distSq = dx * dx + dy * dy;
        if (type == Type.COIN && distSq < 120 * 120) {
            double dist = Math.sqrt(distSq);
            double speed = 320;
            vx += (dx / dist) * speed * dt * 5;
            vy += (dy / dist) * speed * dt * 5;
            x += vx * dt;
            y += vy * dt;
            return;
        }

        if (!onGround) {
            vy += 500 * dt;
            x += vx * dt;
            y += vy * dt;
        } else {
            vx *= 0.85;
            x += vx * dt;
        }
    }

    public void render(Graphics2D g, int camX, int camY) {
        if (collected) return;
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY + (onGround ? Math.sin(bobTimer) * 3 : 0));

        if (type == Type.COIN) {
            g.drawImage(coinSprite, rx - 10, ry - 10, null);
        } else if (type == Type.HEART) {
            g.drawImage(heartSprite, rx - 12, ry - 12, null);
        } else if (type == Type.WEAPON && weapon != null) {
            if (itemGlowColor != null) {
                g.setColor(itemGlowColor);
                g.fillOval(rx - 18, ry - 18, 36, 36);
            }
            BufferedImage[] wImgs = sprites.sprite("weapons");
            if (weapon.getId() < wImgs.length) {
                g.drawImage(wImgs[weapon.getId()], rx - 16, ry - 16, null);
            }
        } else if (type == Type.CONSUMABLE && consumable != null) {
            if (itemGlowColor != null) {
                g.setColor(itemGlowColor);
                g.fillOval(rx - 16, ry - 16, 32, 32);
            }
            BufferedImage[] cImgs = sprites.sprite("consumables");
            int idx = Math.min(cImgs.length - 1, Math.max(0, consumable.spriteIndex));
            g.drawImage(cImgs[idx], rx - 14, ry - 14, 28, 28, null);
        }
    }

    /**
     * Renders floating comparison tooltip when the Hero stands near a dropped weapon or consumable.
     */
    public void renderComparisonTooltip(Graphics2D g, int camX, int camY, Player player) {
        if (collected) return;
        if (type == Type.WEAPON && weapon != null) {
            boolean isMelee = (weapon.getType() == Weapon.Type.MELEE);
            Weapon equipped = isMelee ? player.getMeleeWeapon() : player.getRangedWeapon();
            String slotLabel = isMelee ? "SLOT 1 (MELEE)" : "SLOT 2 (RANGED)";

            int dmgDiff = weapon.getBaseDamage() - (equipped != null ? equipped.getBaseDamage() : 0);
            String diffStr = (dmgDiff > 0 ? "(+" + dmgDiff + ")" : (dmgDiff < 0 ? "(" + dmgDiff + ")" : "(=)"));
            String line1 = "[E] SWAP INTO " + slotLabel;
            String line2 = weapon.getName() + " [" + weapon.getRarity().name() + "]";
            String line3 = "ATK: " + weapon.getBaseDamage() + " " + diffStr + "  |  SPD: " + String.format("%.2fs", weapon.getCooldownTime());
            String line4 = "Current: " + (equipped != null ? equipped.getName() + " (ATK " + equipped.getBaseDamage() + ")" : "None");

            drawTooltipBox(g, camX, camY, weapon.getRarity().color, line1, line2, line3, line4,
                    dmgDiff > 0 ? new Color(0x62db58) : (dmgDiff < 0 ? new Color(0xe62e3d) : Color.WHITE));
        } else if (type == Type.CONSUMABLE && consumable != null) {
            String line1 = "[E] PICK UP / SWAP CONSUMABLE";
            String line2 = consumable.displayName;
            String line3 = consumable.description;
            String line4 = "Stores in Hotbar Slots 3 or 4";
            drawTooltipBox(g, camX, camY, consumable.color, line1, line2, line3, line4, new Color(0xd0dced));
        }
    }

    private void drawTooltipBox(Graphics2D g, int camX, int camY, Color accent,
                                String l1, String l2, String l3, String l4, Color statColor) {
        g.setFont(FONT_HDR);
        int w1 = g.getFontMetrics().stringWidth(l1);
        int w2 = g.getFontMetrics().stringWidth(l2);
        g.setFont(FONT_SUB);
        int w3 = g.getFontMetrics().stringWidth(l3);
        int w4 = g.getFontMetrics().stringWidth(l4);

        int boxW = Math.max(Math.max(w1, w2), Math.max(w3, w4)) + 22;
        int boxH = 68;
        int sx = (int) Math.round((x - camX) * Constants.UI_SCALE);
        int sy = (int) Math.round((y - camY) * Constants.UI_SCALE);
        int bx = Math.max(8, Math.min(Constants.UI_W - boxW - 8, sx - boxW / 2));
        int by = Math.max(8, sy - boxH - 22);

        g.setColor(new Color(14, 12, 22, 232));
        g.fillRoundRect(bx, by, boxW, boxH, 8, 8);
        g.setColor(accent);
        g.drawRoundRect(bx, by, boxW, boxH, 8, 8);

        g.setFont(FONT_HDR);
        g.setColor(new Color(0xfabc2a));
        g.drawString(l1, bx + 10, by + 15);
        g.setColor(accent);
        g.drawString(l2, bx + 10, by + 31);

        g.setFont(FONT_SUB);
        g.setColor(statColor);
        g.drawString(l3, bx + 10, by + 46);
        g.setColor(new Color(0xa8b6cc));
        g.drawString(l4, bx + 10, by + 60);
    }

    public boolean isPlayerNearForInteract(double px, double py) {
        return !collected && Math.hypot(px - x, py - y) <= 60.0;
    }

    public Rectangle getBounds() {
        boundsCache.setBounds((int) x - 10, (int) y - 10, 20, 20);
        return boundsCache;
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public void setOnGround(boolean og) { this.onGround = og; if (og) vy = 0; }
    public boolean isOnGround() { return onGround; }
    public Type getType() { return type; }
    public int getValue() { return value; }
    public Weapon getWeapon() { return weapon; }
    public Consumable getConsumable() { return consumable; }
    public boolean isCollected() { return collected; }
    public void collect() { this.collected = true; }
}
