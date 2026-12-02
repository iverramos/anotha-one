package ui;

import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Shared Dark-Gothic UI drawing helpers (zero per-frame heap allocations).
 * Provides cohesive beveled dark-iron and tarnished-gold pixel borders,
 * corner brass rivets, beveled resource bars, and hotbar slots across HUD,
 * DialogueBox, WeaponShop, PauseMenuOverlay, and Pickup tooltips.
 */
public final class GothicUI {
    public static final Color INK          = new Color(0x0b0910);
    public static final Color IRON_DARK    = new Color(0x1f212e);
    public static final Color IRON_MID     = new Color(0x363b4f);
    public static final Color IRON_HI      = new Color(0x5c6480);
    public static final Color GOLD_DARK    = new Color(0x78551a);
    public static final Color GOLD_TARNISH = new Color(0xc79634);
    public static final Color GOLD_BRIGHT  = new Color(0xfabc2a);
    public static final Color GOLD_HI      = new Color(0xffe68a);
    public static final Color PANEL_BG     = new Color(15, 12, 22, 228);
    public static final Color PANEL_BG_HUD = new Color(13, 11, 20, 198);
    public static final Color SLOT_BG      = new Color(20, 18, 30, 232);
    public static final Color BAR_TRACK    = new Color(0x110e1a);

    private GothicUI() {}

    /**
     * Draws a dark-gothic beveled iron & tarnished-gold pixel frame with corner rivets.
     */
    public static void drawBeveledPanel(Graphics2D g, int x, int y, int w, int h,
                                        Color bg, Color trimColor, boolean rivets) {
        if (w < 8 || h < 8) return;
        Color trim = (trimColor != null) ? trimColor : GOLD_TARNISH;

        // 1. Crisp 1px outer dark-ink outline (drawRect preserves alpha translucency of bg!) + backdrop fill
        g.setColor(INK);
        g.drawRect(x - 1, y - 1, w + 1, h + 1);
        g.setColor(bg != null ? bg : PANEL_BG);
        g.fillRect(x, y, w, h);

        // 2. Dark-iron outer bevel (top/left lighter steel, bottom/right deep shadow)
        g.setColor(IRON_HI);
        g.fillRect(x, y, w, 2);
        g.fillRect(x, y, 2, h);
        g.setColor(IRON_DARK);
        g.fillRect(x, y + h - 2, w, 2);
        g.fillRect(x + w - 2, y, 2, h);

        // 3. Recessed tarnished-gold inner hairline frame
        g.setColor(INK);
        g.drawRect(x + 2, y + 2, w - 5, h - 5);
        g.setColor(trim);
        g.drawRect(x + 3, y + 3, w - 7, h - 7);

        // 4. Corner iron brackets & brass rivets
        if (rivets && w >= 24 && h >= 20) {
            drawCornerRivet(g, x + 2, y + 2, trim);
            drawCornerRivet(g, x + w - 6, y + 2, trim);
            drawCornerRivet(g, x + 2, y + h - 6, trim);
            drawCornerRivet(g, x + w - 6, y + h - 6, trim);
        }
    }

    private static void drawCornerRivet(Graphics2D g, int rx, int ry, Color accent) {
        g.setColor(INK);
        g.fillRect(rx, ry, 4, 4);
        g.setColor(accent);
        g.fillRect(rx + 1, ry + 1, 2, 2);
        g.setColor(GOLD_HI);
        g.fillRect(rx + 1, ry + 1, 1, 1);
    }

    /**
     * Draws a beveled dark-iron & tarnished-gold hotbar slot frame.
     */
    public static void drawBeveledSlot(Graphics2D g, int x, int y, int size, boolean active, Color accent) {
        g.setColor(INK);
        g.fillRect(x - 2, y - 2, size + 4, size + 4);

        g.setColor(active ? GOLD_BRIGHT : IRON_HI);
        g.fillRect(x - 1, y - 1, size + 2, 2);
        g.fillRect(x - 1, y - 1, 2, size + 2);
        g.setColor(active ? GOLD_DARK : IRON_DARK);
        g.fillRect(x - 1, y + size - 1, size + 2, 2);
        g.fillRect(x + size - 1, y - 1, 2, size + 2);

        g.setColor(SLOT_BG);
        g.fillRect(x + 1, y + 1, size - 2, size - 2);

        g.setColor(active ? GOLD_HI : (accent != null ? accent : IRON_MID));
        g.drawRect(x + 1, y + 1, size - 3, size - 3);

        // Corner studs
        Color stud = active ? GOLD_HI : GOLD_TARNISH;
        g.setColor(stud);
        g.fillRect(x, y, 2, 2);
        g.fillRect(x + size - 2, y, 2, 2);
        g.fillRect(x, y + size - 2, 2, 2);
        g.fillRect(x + size - 2, y + size - 2, 2, 2);
    }

    /**
     * Draws a beveled pixel progress bar (MP, Dash, Boss HP, Volume) with top specular highlight.
     */
    public static void drawBeveledBar(Graphics2D g, int x, int y, int w, int h, double ratio,
                                      Color fillMain, Color fillHi, Color fillDark) {
        double clamped = Math.max(0.0, Math.min(1.0, ratio));
        g.setColor(INK);
        g.fillRect(x - 1, y - 1, w + 2, h + 2);
        g.setColor(BAR_TRACK);
        g.fillRect(x, y, w, h);

        int innerW = Math.max(0, w - 2);
        int fillW = (int) Math.round(innerW * clamped);
        if (fillW > 0 && h >= 4) {
            g.setColor(fillMain);
            g.fillRect(x + 1, y + 1, fillW, h - 2);
            g.setColor(fillHi);
            g.fillRect(x + 1, y + 1, fillW, Math.max(1, (h - 2) / 3));
            g.setColor(fillDark);
            g.fillRect(x + 1, y + h - 2, fillW, 1);
        }

        // Iron bevel border
        g.setColor(IRON_HI);
        g.fillRect(x, y, w, 1);
        g.fillRect(x, y, 1, h);
        g.setColor(IRON_DARK);
        g.fillRect(x, y + h - 1, w, 1);
        g.fillRect(x + w - 1, y, 1, h);
    }

    /**
     * Draws a dark-iron beveled ability / cooldown pill badge.
     */
    public static void drawBeveledBadge(Graphics2D g, int x, int y, int w, int h,
                                        Color borderCol, double readyRatio, Color fillTint) {
        g.setColor(INK);
        g.fillRect(x - 1, y - 1, w + 2, h + 2);
        g.setColor(SLOT_BG);
        g.fillRect(x, y, w, h);

        if (readyRatio > 0.0 && readyRatio < 1.0 && fillTint != null) {
            g.setColor(fillTint);
            g.fillRect(x + 1, y + 1, (int) Math.round((w - 2) * readyRatio), h - 2);
        }

        g.setColor(IRON_MID);
        g.drawRect(x, y, w - 1, h - 1);
        g.setColor(borderCol != null ? borderCol : GOLD_TARNISH);
        g.drawRect(x + 1, y + 1, w - 3, h - 3);
        // Tiny corner pips
        g.setColor(GOLD_HI);
        g.fillRect(x, y, 2, 2);
        g.fillRect(x + w - 2, y, 2, 2);
    }

    /** Draws a tarnished-gold horizontal ornamental divider rule with centered diamond pip. */
    public static void drawDividerRule(Graphics2D g, int x, int y, int w) {
        g.setColor(IRON_DARK);
        g.fillRect(x, y + 1, w, 2);
        g.setColor(GOLD_DARK);
        g.fillRect(x, y, w, 1);
        int mid = x + w / 2;
        g.setColor(GOLD_BRIGHT);
        g.fillRect(mid - 16, y, 32, 1);
        g.fillRect(mid - 2, y - 1, 5, 3);
        g.setColor(GOLD_HI);
        g.fillRect(mid - 1, y, 3, 1);
    }
}
