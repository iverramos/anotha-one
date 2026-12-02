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
     * Renders compact prompt by default ([E] Equip | [I] Details), or full detailed
     * stat & comparison window when toggled ON via [I].
     */
    public void renderComparisonTooltip(Graphics2D g, int camX, int camY, Player player) {
        renderComparisonTooltip(g, camX, camY, player, false);
    }

    public void renderComparisonTooltip(Graphics2D g, int camX, int camY, Player player, boolean showDetails) {
        if (collected) return;
        if (type == Type.WEAPON && weapon != null) {
            if (!showDetails) {
                drawCompactLabel(g, camX, camY, weapon.getRarity().color,
                        weapon.getName(), "[E] Equip  |  [I] Details");
                return;
            }
            boolean isMelee = (weapon.getType() == Weapon.Type.MELEE);
            Weapon equipped = isMelee ? player.getMeleeWeapon() : player.getRangedWeapon();

            int dmgDiff = weapon.getBaseDamage() - (equipped != null ? equipped.getBaseDamage() : 0);
            String dmgDiffStr = (dmgDiff > 0 ? " (+" + dmgDiff + ")" : (dmgDiff < 0 ? " (" + dmgDiff + ")" : ""));
            double atkPerSec = weapon.getCooldownTime() > 0.01 ? (1.0 / weapon.getCooldownTime()) : 1.0;
            double eqCd = (equipped != null) ? equipped.getCooldownTime() : weapon.getCooldownTime();
            boolean faster = weapon.getCooldownTime() < eqCd - 0.005;
            boolean slower = weapon.getCooldownTime() > eqCd + 0.005;

            String stat1 = "Attack:     " + weapon.getBaseDamage() + dmgDiffStr;
            String stat2 = String.format("Atk Speed:  %.2f/s", atkPerSec);
            String stat3 = "Mana:       " + weapon.getManaCost() + " MP";
            String footer = "[E] Equip  |  [I] Hide";

            Color atkCol = dmgDiff > 0 ? COL_GREEN : (dmgDiff < 0 ? COL_RED : Color.WHITE);
            Color spdCol = faster ? COL_GREEN : (slower ? COL_RED : new Color(0xdce4f0));
            Color mpCol  = weapon.getManaCost() > 0 ? new Color(0x88c8ff) : new Color(0xa8b6cc);

            drawCompactStatsBox(g, camX, camY, weapon.getRarity().color,
                    weapon.getName(), stat1, atkCol, stat2, spdCol, stat3, mpCol, footer);
        } else if (type == Type.CONSUMABLE && consumable != null) {
            if (!showDetails) {
                drawCompactLabel(g, camX, camY, consumable.color,
                        consumable.displayName, "[E] Take  |  [I] Details");
                return;
            }
            String stat1 = "Slot:   [3] or [4]";
            String stat2 = "Stack:  Max x" + Player.MAX_CONSUMABLE_STACK;
            String stat3 = "Value:  " + consumable.price + " G";
            String footer = "[E] Take  |  [I] Hide";
            drawCompactStatsBox(g, camX, camY, consumable.color,
                    consumable.displayName, stat1, COL_CONS_STAT, stat2, new Color(0xdce4f0), stat3, COL_GOLD, footer);
        }
    }

    private void drawCompactLabel(Graphics2D g, int camX, int camY, Color accent, String name, String prompt) {
        g.setFont(FONT_HDR);
        int wn = g.getFontMetrics().stringWidth(name);
        g.setFont(FONT_SUB);
        int wp = g.getFontMetrics().stringWidth(prompt);
        int boxW = Math.max(wn, wp) + 20;
        int boxH = 36;
        int sx = (int) Math.round((x - camX) * Constants.UI_SCALE);
        int sy = (int) Math.round((y - camY) * Constants.UI_SCALE);
        int bx = Math.max(8, Math.min(Constants.UI_W - boxW - 8, sx - boxW / 2));
        int by = Math.max(8, sy - boxH - 18);
        if (bx < 214 && by + boxH > Constants.UI_H - 94) {
            by = Math.max(8, Constants.UI_H - 98 - boxH);
        }

        ui.GothicUI.drawBeveledPanel(g, bx, by, boxW, boxH, COL_TOOLTIP_BG, accent, false);
        g.setFont(FONT_HDR);
        g.setColor(accent);
        g.drawString(name, bx + (boxW - wn) / 2, by + 15);
        g.setFont(FONT_SUB);
        g.setColor(COL_GOLD);
        g.drawString(prompt, bx + (boxW - wp) / 2, by + 30);
    }

    /** Compact 3-stat weapon panel (Attack, Atk Speed, Mana — zero descriptions). */
    private void drawCompactStatsBox(Graphics2D g, int camX, int camY, Color accent,
                                     String title, String s1, Color c1, String s2, Color c2, String s3, Color c3,
                                     String footer) {
        g.setFont(FONT_HDR);
        int maxW = g.getFontMetrics().stringWidth(title);
        g.setFont(FONT_SUB);
        maxW = Math.max(maxW, g.getFontMetrics().stringWidth(s1));
        maxW = Math.max(maxW, g.getFontMetrics().stringWidth(s2));
        maxW = Math.max(maxW, g.getFontMetrics().stringWidth(s3));
        maxW = Math.max(maxW, g.getFontMetrics().stringWidth(footer));

        int boxW = Math.max(158, maxW + 22);
        int boxH = 88;
        int sx = (int) Math.round((x - camX) * Constants.UI_SCALE);
        int sy = (int) Math.round((y - camY) * Constants.UI_SCALE);
        int bx = Math.max(8, Math.min(Constants.UI_W - boxW - 8, sx - boxW / 2));
        int by = Math.max(8, sy - boxH - 18);
        if (bx < 214 && by + boxH > Constants.UI_H - 94) {
            by = Math.max(8, Constants.UI_H - 98 - boxH);
        }

        ui.GothicUI.drawBeveledPanel(g, bx, by, boxW, boxH, COL_TOOLTIP_BG, accent, true);
        ui.GothicUI.drawDividerRule(g, bx + 8, by + 22, boxW - 16);

        g.setFont(FONT_HDR);
        g.setColor(accent);
        g.drawString(title, bx + 10, by + 16);

        g.setFont(FONT_SUB);
        g.setColor(c1);
        g.drawString(s1, bx + 10, by + 36);
        g.setColor(c2);
        g.drawString(s2, bx + 10, by + 50);
        g.setColor(c3);
        g.drawString(s3, bx + 10, by + 64);
        g.setColor(COL_GOLD);
        g.drawString(footer, bx + 10, by + 79);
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
