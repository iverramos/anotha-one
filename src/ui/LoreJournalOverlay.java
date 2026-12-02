package ui;

import audio.SoundManager;
import config.CampaignSaveState;
import rendering.AssetFactory;
import rendering.FontManager;
import utilities.Constants;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/**
 * Toggleable Lore & Key Item Journal overlay ([L]) displaying the recovered
 * Moon Archive item and THE HEART IS ALIVE journal revelation.
 */
public final class LoreJournalOverlay {
    private static final Font FONT_HDR   = FontManager.bold(22f);
    private static final Font FONT_SUB   = FontManager.bold(15f);
    private static final Font FONT_BODY  = FontManager.regular(14f);
    private static final Font FONT_HINT  = FontManager.bold(12f);

    private static final Color COL_SCRIM    = new Color(8, 10, 18, 212);
    private static final Color COL_PANEL_BG = new Color(0x161826);
    private static final Color COL_CARD_BG  = new Color(0x1c2236);
    private static final Color COL_CYAN     = new Color(0x96f2ff);
    private static final Color COL_GOLD     = new Color(0xfabc2a);
    private static final Color COL_TEXT     = new Color(0xeef4fc);
    private static final Color COL_DIM      = new Color(0x94a2ba);

    private volatile boolean open = false;

    public boolean isOpen() { return open; }

    public synchronized void open() {
        open = true;
        SoundManager.play(SoundManager.Sound.UI_CLICK);
    }

    public synchronized void close() {
        if (!open) return;
        open = false;
        SoundManager.play(SoundManager.Sound.UI_CLICK);
    }

    public synchronized void toggle() {
        open = !open;
        SoundManager.play(SoundManager.Sound.UI_CLICK);
    }

    public synchronized void render(Graphics2D g, boolean playerHasArchive) {
        if (!open) return;
        boolean unlocked = playerHasArchive || CampaignSaveState.isJournalHeartIsAliveUnlocked();

        g.setColor(COL_SCRIM);
        g.fillRect(0, 0, Constants.UI_W, Constants.UI_H);

        int pw = 660;
        int ph = 370;
        int px = (Constants.UI_W - pw) / 2;
        int py = (Constants.UI_H - ph) / 2;

        GothicUI.drawBeveledPanel(g, px, py, pw, ph, COL_PANEL_BG, COL_CYAN, true);

        g.setFont(FONT_HDR);
        String hdr = "OBSERVATORY RESEARCH JOURNAL";
        int hw = g.getFontMetrics().stringWidth(hdr);
        g.setColor(Color.BLACK);
        g.drawString(hdr, px + (pw - hw) / 2 + 2, py + 36);
        g.setColor(COL_GOLD);
        g.drawString(hdr, px + (pw - hw) / 2, py + 34);
        GothicUI.drawDividerRule(g, px + 26, py + 46, pw - 52);

        if (!unlocked) {
            g.setFont(FONT_SUB);
            String msg = "No Lunar Observatory archives recovered yet.";
            int mw = g.getFontMetrics().stringWidth(msg);
            g.setColor(COL_DIM);
            g.drawString(msg, px + (pw - mw) / 2, py + 158);
            g.setFont(FONT_BODY);
            String hint = "Seek a strange clean metal hatch beneath giant tree roots in Stage 2: The Weeping Woods.";
            int sw = g.getFontMetrics().stringWidth(hint);
            g.setColor(COL_CYAN);
            g.drawString(hint, px + (pw - sw) / 2, py + 190);
        } else {
            // Key Lore Item card: MOON ARCHIVE
            int cardX = px + 28;
            int cardY = py + 62;
            int cardW = pw - 56;
            GothicUI.drawBeveledBadge(g, cardX, cardY, cardW, 78, COL_GOLD, 1.0, null);
            g.setColor(COL_CARD_BG);
            g.fillRect(cardX + 2, cardY + 2, cardW - 4, 74);

            BufferedImage icon = AssetFactory.loadImageOrNull("weapons/moon_archive.png");
            if (icon != null) {
                Object oldHint = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                g.drawImage(icon, cardX + 12, cardY + 7, 64, 64, null);
                if (oldHint != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldHint);
            }

            g.setFont(FONT_SUB);
            g.setColor(COL_GOLD);
            g.drawString(CampaignSaveState.ITEM_MOON_ARCHIVE_NAME + "  [KEY LORE ITEM]", cardX + 88, cardY + 28);
            g.setFont(FONT_BODY);
            g.setColor(COL_TEXT);
            drawWrapped(g, CampaignSaveState.ITEM_MOON_ARCHIVE_SUB, cardX + 88, cardY + 50, cardW - 104, 19);

            // Journal Entry card: THE HEART IS ALIVE
            int jY = cardY + 94;
            int jH = 154;
            GothicUI.drawBeveledBadge(g, cardX, jY, cardW, jH, COL_CYAN, 1.0, null);
            g.setColor(COL_CARD_BG);
            g.fillRect(cardX + 2, jY + 2, cardW - 4, jH - 4);

            g.setFont(FONT_SUB);
            g.setColor(COL_CYAN);
            g.drawString("JOURNAL ENTRY: " + CampaignSaveState.JOURNAL_HEART_TITLE, cardX + 16, jY + 26);
            g.setFont(FONT_BODY);
            g.setColor(COL_TEXT);
            drawWrapped(g, "\"" + CampaignSaveState.JOURNAL_HEART_TEXT + "\"", cardX + 16, jY + 52, cardW - 32, 22);
        }

        g.setFont(FONT_HINT);
        String footer = "[L / ESC] Close Journal";
        int fw = g.getFontMetrics().stringWidth(footer);
        g.setColor(COL_DIM);
        g.drawString(footer, px + (pw - fw) / 2, py + ph - 16);
    }

    private static void drawWrapped(Graphics2D g, String text, int x, int y, int maxW, int lineH) {
        FontMetrics fm = g.getFontMetrics();
        String[] words = text.split(" ");
        StringBuilder cur = new StringBuilder();
        int cy = y;
        for (String w : words) {
            String cand = cur.length() == 0 ? w : cur + " " + w;
            if (fm.stringWidth(cand) > maxW && cur.length() > 0) {
                g.drawString(cur.toString(), x, cy);
                cy += lineH;
                cur = new StringBuilder(w);
            } else {
                cur = new StringBuilder(cand);
            }
        }
        if (cur.length() > 0) {
            g.drawString(cur.toString(), x, cy);
        }
    }
}
