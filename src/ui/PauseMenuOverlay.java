package ui;

import audio.AudioSettings;
import audio.SoundManager;
import config.CampaignSaveState;
import rendering.FontManager;
import utilities.Constants;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.util.function.IntConsumer;

/**
 * Translucent dark arrow-key driven Pause Menu overlay rendered directly on the canvas.
 * Includes audio/screen-shake settings plus Developer Testing Skip Room & Warp to Stage (0-8).
 */
public final class PauseMenuOverlay {
    private static final String[] ROWS = {
            "Resume",
            "Master Volume",
            "SFX Volume",
            "Music Volume",
            "Screen Shake",
            "[TEST] Skip Room",
            "[TEST] Warp to Stage",
            "[DEV] Playtesting & Cheats [F1]",
            "Return to Title",
            "Quit"
    };

    private static final String[] STAGE_LABELS = {
            "Stage 0 (Tutorial)",
            "Stage 1 (Outskirts)",
            "Stage 2 (Woods)",
            "Stage 3 (Oakhaven)",
            "Stage 4 (Threshold)",
            "Stage 5 (Foundry)",
            "Stage 6 (Cisterns)",
            "Stage 7 (Courtyard)",
            "Stage 8 (Inner Citadel)"
    };

    private static final Font FONT_HDR  = FontManager.bold(26f);
    private static final Font FONT_ITEM = FontManager.bold(17f);
    private static final Font FONT_HINT = FontManager.regular(13f);

    private static final Color COL_SCRIM      = new Color(10, 8, 16, 200);
    private static final Color COL_PANEL_BG   = new Color(0x1f1b2b);
    private static final Color COL_GOLD       = new Color(0xfabc2a);
    private static final Color COL_ROW_SEL    = new Color(0x342d47);
    private static final Color COL_ROW_TEST   = new Color(0x1e2234);
    private static final Color COL_ROW_NORM   = new Color(0x181422);
    private static final Color COL_BDR_TEST   = new Color(0x3a6484);
    private static final Color COL_BDR_NORM   = new Color(0x3f3854);
    private static final Color COL_TXT_TEST   = new Color(0x96f2ff);
    private static final Color COL_BAR_BG     = new Color(0x12101a);
    private static final Color COL_BAR_SFX    = new Color(0x3ad6f2);
    private static final Color COL_GREEN      = new Color(0x62db58);
    private static final Color COL_RED        = new Color(0xe33042);
    private static final Color COL_YELLOW_HI  = new Color(0xffea78);
    private static final Color COL_TIP        = new Color(0xa8b6cc);

    private volatile boolean open;
    private int selectedIndex;
    private int warpStage = 0;

    public boolean isOpen() { return open; }
    public synchronized void open() { this.open = true; this.selectedIndex = 0; }
    public synchronized void close() { this.open = false; }
    public synchronized int getWarpStage() { return warpStage; }
    public synchronized void setWarpStage(int s) { this.warpStage = Math.max(0, Math.min(8, s)); }

    public synchronized void toggle() {
        open = !open;
        if (open) selectedIndex = 0;
        SoundManager.play(SoundManager.Sound.UI_CLICK);
    }

    public synchronized void moveUp() {
        if (!open) return;
        selectedIndex = (selectedIndex - 1 + ROWS.length) % ROWS.length;
        SoundManager.play(SoundManager.Sound.UI_CLICK);
    }

    public synchronized void moveDown() {
        if (!open) return;
        selectedIndex = (selectedIndex + 1) % ROWS.length;
        SoundManager.play(SoundManager.Sound.UI_CLICK);
    }

    public synchronized void adjustLeft() {
        if (!open) return;
        if (selectedIndex == 6) {
            warpStage = (warpStage - 1 + STAGE_LABELS.length) % STAGE_LABELS.length;
            SoundManager.play(SoundManager.Sound.UI_CLICK);
        } else {
            adjustSelected(-0.10);
        }
    }

    public synchronized void adjustRight() {
        if (!open) return;
        if (selectedIndex == 6) {
            warpStage = (warpStage + 1) % STAGE_LABELS.length;
            SoundManager.play(SoundManager.Sound.UI_CLICK);
        } else {
            adjustSelected(0.10);
        }
    }

    private void adjustSelected(double delta) {
        if (selectedIndex == 1) {
            AudioSettings.setMasterVolume(Math.round((AudioSettings.getMasterVolume() + delta) * 10.0) / 10.0);
            SoundManager.play(SoundManager.Sound.UI_CLICK);
        } else if (selectedIndex == 2) {
            AudioSettings.setSfxVolume(Math.round((AudioSettings.getSfxVolume() + delta) * 10.0) / 10.0);
            SoundManager.play(SoundManager.Sound.UI_CLICK);
        } else if (selectedIndex == 3) {
            AudioSettings.setBgmVolume(Math.round((AudioSettings.getBgmVolume() + delta) * 10.0) / 10.0);
            SoundManager.play(SoundManager.Sound.UI_CLICK);
        } else if (selectedIndex == 4) {
            AudioSettings.toggleScreenShake();
            SoundManager.play(SoundManager.Sound.UI_CLICK);
        }
    }

    public void confirm(Runnable onReturnToTitle, Runnable onQuit) {
        confirm(null, null, null, onReturnToTitle, onQuit);
    }

    public void confirm(Runnable onSkipRoom, IntConsumer onWarpStage,
                        Runnable onReturnToTitle, Runnable onQuit) {
        confirm(onSkipRoom, onWarpStage, null, onReturnToTitle, onQuit);
    }

    /**
     * Releases the PauseMenuOverlay monitor BEFORE invoking external callbacks
     * so EDT callers can never AB-BA deadlock with the game loop thread.
     */
    public void confirm(Runnable onSkipRoom, IntConsumer onWarpStage, Runnable onOpenCheats,
                        Runnable onReturnToTitle, Runnable onQuit) {
        final int action;
        final int targetStage;
        synchronized (this) {
            if (!open) return;
            action = selectedIndex;
            targetStage = warpStage;
            if (action == 4) {
                AudioSettings.toggleScreenShake();
            } else if (action == 0 || action == 5 || action == 6 || action == 7 || action == 8 || action == 9) {
                open = false;
            }
        }

        SoundManager.play(SoundManager.Sound.UI_CLICK);
        switch (action) {
            case 5:
                if (onSkipRoom != null) onSkipRoom.run();
                break;
            case 6:
                if (onWarpStage != null) onWarpStage.accept(targetStage);
                break;
            case 7:
                if (onOpenCheats != null) onOpenCheats.run();
                break;
            case 8:
                if (onReturnToTitle != null) onReturnToTitle.run();
                break;
            case 9:
                if (onQuit != null) onQuit.run();
                break;
            default:
                break;
        }
    }

    public synchronized void render(Graphics2D g) {
        if (!open) return;

        g.setColor(COL_SCRIM);
        g.fillRect(0, 0, Constants.UI_W, Constants.UI_H);

        int pw = 576;
        int ph = 462;
        int px = (Constants.UI_W - pw) / 2;
        int py = (Constants.UI_H - ph) / 2;

        GothicUI.drawBeveledPanel(g, px, py, pw, ph, COL_PANEL_BG, COL_GOLD, true);

        g.setFont(FONT_HDR);
        String hdr = "PAUSED & DEV TOOLS";
        int hw = g.getFontMetrics().stringWidth(hdr);
        g.setColor(Color.BLACK);
        g.drawString(hdr, px + (pw - hw) / 2 + 2, py + 38);
        g.setColor(COL_GOLD);
        g.drawString(hdr, px + (pw - hw) / 2, py + 36);
        GothicUI.drawDividerRule(g, px + 26, py + 46, pw - 52);

        g.setFont(FONT_ITEM);
        for (int i = 0; i < ROWS.length; i++) {
            int ry = py + 56 + i * 36;
            boolean sel = (i == selectedIndex);
            boolean isTestRow = (i == 5 || i == 6 || i == 7);

            GothicUI.drawBeveledBadge(g, px + 26, ry, pw - 52, 30,
                    sel ? COL_GOLD : (isTestRow ? COL_BDR_TEST : COL_BDR_NORM), 1.0, null);
            g.setColor(sel ? COL_ROW_SEL : (isTestRow ? COL_ROW_TEST : COL_ROW_NORM));
            g.fillRect(px + 28, ry + 2, pw - 56, 26);

            g.setColor(sel ? COL_GOLD : (isTestRow ? COL_TXT_TEST : Color.WHITE));
            String label = (sel ? "> " : "  ") + ROWS[i];
            g.drawString(label, px + 36, ry + 20);

            if (i == 1 || i == 2 || i == 3) {
                double val = (i == 1) ? AudioSettings.getMasterVolume()
                        : ((i == 2) ? AudioSettings.getSfxVolume() : AudioSettings.getBgmVolume());
                int pct = (int) Math.round(val * 100);
                int barW = 120;
                int bx = px + pw - 202;
                int by = ry + 9;
                if (i == 3) {
                    GothicUI.drawBeveledBar(g, bx, by, barW, 12, val, COL_GOLD, GothicUI.GOLD_HI, GothicUI.GOLD_DARK);
                } else {
                    GothicUI.drawBeveledBar(g, bx, by, barW, 12, val, COL_BAR_SFX, new Color(0x9ef6ff), new Color(0x165e73));
                }
                g.setColor(Color.WHITE);
                g.drawString("< " + pct + "% >", px + pw - 72, ry + 20);
            } else if (i == 4) {
                String state = AudioSettings.isScreenShakeEnabled() ? "< ON >" : "< OFF >";
                g.setColor(AudioSettings.isScreenShakeEnabled() ? COL_GREEN : COL_RED);
                int sw = g.getFontMetrics().stringWidth(state);
                g.drawString(state, px + pw - 40 - sw, ry + 20);
            } else if (i == 5) {
                String tag = "[ENTER -> NEXT]";
                g.setColor(COL_GREEN);
                int tw = g.getFontMetrics().stringWidth(tag);
                g.drawString(tag, px + pw - 40 - tw, ry + 20);
            } else if (i == 6) {
                String stageTxt = "< " + STAGE_LABELS[warpStage] + " >";
                g.setColor(COL_YELLOW_HI);
                int sw = g.getFontMetrics().stringWidth(stageTxt);
                g.drawString(stageTxt, px + pw - 40 - sw, ry + 20);
            } else if (i == 7) {
                String tag = "[ENTER / F1 -> OPEN]";
                g.setColor(COL_BAR_SFX);
                int tw = g.getFontMetrics().stringWidth(tag);
                g.drawString(tag, px + pw - 40 - tw, ry + 20);
            }
        }

        g.setFont(FONT_HINT);
        if (CampaignSaveState.isJournalHeartIsAliveUnlocked()) {
            String jTip = "[L] Read Moon Archive — Journal Unlocked: " + CampaignSaveState.JOURNAL_HEART_TITLE;
            int jw = g.getFontMetrics().stringWidth(jTip);
            g.setColor(COL_TXT_TEST);
            g.drawString(jTip, px + (pw - jw) / 2, py + ph - 30);
        }
        String tip = "[UP/DOWN] Select  |  [LEFT/RIGHT] Adjust / Stage  |  [ENTER] Confirm  |  [ESC] Resume";
        int tw = g.getFontMetrics().stringWidth(tip);
        g.setColor(COL_TIP);
        g.drawString(tip, px + (pw - tw) / 2, py + ph - 14);
    }
}
