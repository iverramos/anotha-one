package ui;

import audio.SoundManager;
import combat.Consumable;
import combat.Weapon;
import rendering.FontManager;
import utilities.Constants;
import utilities.PlaytestCheats;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Arrow-key & mouse navigable Playtesting & Developer Cheats menu ([F1] or via ESC Pause Menu).
 * Releases its monitor BEFORE invoking external Game callbacks so EDT triggers remain lock-free.
 */
public final class PlaytestMenuOverlay {
    private static final String[] ROWS = {
            "God Mode / Invincibility",
            "Infinite MP, Ammo & Zero CD",
            "Damage Multiplier",
            "Instant Gold Boost",
            "Full HP & MP Restore",
            "Spawn Weapon / Consumable",
            "[WARP] Skip Current Room",
            "[WARP] Warp to Stage (0-8)",
            "[WARP] Jump to Stage Boss",
            "Debug Telemetry & Hitboxes",
            "Resume Game"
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

    private static final int[] BOSS_STAGES = { 1, 2, 3, 5, 6, 7, 8 };
    private static final String[] BOSS_LABELS = {
            "Stage 1: Garran (1-5)",
            "Stage 2: Winston (Observatory)",
            "Stage 3: Mother Veyra (3-5)",
            "Stage 5: Ordrik (5-5)",
            "Stage 6: Nymara (6-5)",
            "Stage 7: Aureon (7-5)",
            "Stage 8: Seraphel (8-4)"
    };

    private static final Font FONT_HDR   = FontManager.bold(22f);
    private static final Font FONT_ITEM  = FontManager.bold(15f);
    private static final Font FONT_VAL   = FontManager.bold(14f);
    private static final Font FONT_HINT  = FontManager.regular(12f);

    private static final Color COL_SCRIM      = new Color(8, 10, 18, 208);
    private static final Color COL_PANEL_BG   = new Color(0x1b1929);
    private static final Color COL_GOLD       = new Color(0xfabc2a);
    private static final Color COL_CYAN       = new Color(0x96f2ff);
    private static final Color COL_ROW_SEL    = new Color(0x322b47);
    private static final Color COL_ROW_NORM   = new Color(0x161321);
    private static final Color COL_ROW_WARP   = new Color(0x192133);
    private static final Color COL_BDR_NORM   = new Color(0x3b3550);
    private static final Color COL_BDR_WARP   = new Color(0x3a6484);
    private static final Color COL_GREEN      = new Color(0x62db58);
    private static final Color COL_RED        = new Color(0xe33042);
    private static final Color COL_ORANGE     = new Color(0xff9a2e);
    private static final Color COL_YELLOW_HI  = new Color(0xffea78);
    private static final Color COL_TIP        = new Color(0xa8b6cc);

    private volatile boolean open;
    private int selectedIndex = 0;
    private int spawnCatalogIndex = 0;
    private int warpStage = 0;
    private int bossIndex = 0;
    private String statusToast = "";

    private final List<String> spawnNames = new ArrayList<>();
    private final int weaponCatalogCount;

    public PlaytestMenuOverlay() {
        List<Weapon> allWeapons = Weapon.getAllWeapons();
        this.weaponCatalogCount = allWeapons.size();
        for (Weapon w : allWeapons) {
            String slotTag = (w.getType() == Weapon.Type.MELEE) ? "M" : (w.usesMana() ? "MAG" : "R");
            spawnNames.add("[" + slotTag + "] " + w.getName());
        }
        for (Consumable c : Consumable.values()) {
            spawnNames.add("[POT] " + c.displayName);
        }
    }

    public boolean isOpen() { return open; }

    public synchronized void open() {
        this.open = true;
        this.selectedIndex = 0;
        this.statusToast = "";
    }

    public synchronized void close() {
        this.open = false;
    }

    public synchronized void toggle() {
        open = !open;
        if (open) {
            selectedIndex = 0;
            statusToast = "";
        }
        SoundManager.play(SoundManager.Sound.UI_CLICK);
    }

    public synchronized int getSpawnCatalogSize() { return spawnNames.size(); }
    public synchronized int getWeaponCatalogCount() { return weaponCatalogCount; }
    public synchronized int getSpawnCatalogIndex() { return spawnCatalogIndex; }
    public synchronized void setSpawnCatalogIndex(int idx) {
        if (spawnNames.isEmpty()) return;
        this.spawnCatalogIndex = ((idx % spawnNames.size()) + spawnNames.size()) % spawnNames.size();
    }
    public synchronized int getWarpStage() { return warpStage; }
    public synchronized void setWarpStage(int s) { this.warpStage = Math.max(0, Math.min(8, s)); }
    public synchronized int getSelectedBossStage() { return BOSS_STAGES[bossIndex]; }
    public synchronized void setBossStageIndex(int idx) {
        this.bossIndex = ((idx % BOSS_STAGES.length) + BOSS_STAGES.length) % BOSS_STAGES.length;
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
        adjustSelected(-1);
    }

    public synchronized void adjustRight() {
        if (!open) return;
        adjustSelected(1);
    }

    private void adjustSelected(int dir) {
        switch (selectedIndex) {
            case 0:
                PlaytestCheats.toggleGodMode();
                statusToast = "God Mode: " + (PlaytestCheats.isGodMode() ? "ON" : "OFF");
                break;
            case 1:
                PlaytestCheats.toggleInfiniteResources();
                statusToast = "Infinite MP/Ammo/CD: " + (PlaytestCheats.isInfiniteResources() ? "ON" : "OFF");
                break;
            case 2:
                PlaytestCheats.cycleDamageMode(dir);
                statusToast = "Damage Multiplier: " + PlaytestCheats.getDamageMode().label;
                break;
            case 5:
                if (!spawnNames.isEmpty()) {
                    spawnCatalogIndex = (spawnCatalogIndex + dir + spawnNames.size()) % spawnNames.size();
                }
                break;
            case 7:
                warpStage = (warpStage + dir + STAGE_LABELS.length) % STAGE_LABELS.length;
                break;
            case 8:
                bossIndex = (bossIndex + dir + BOSS_STAGES.length) % BOSS_STAGES.length;
                break;
            case 9:
                PlaytestCheats.toggleDebugOverlay();
                statusToast = "Debug Overlay: " + (PlaytestCheats.isDebugOverlay() ? "ON" : "OFF");
                break;
            default:
                return;
        }
        SoundManager.play(SoundManager.Sound.UI_CLICK);
    }

    public void confirm(IntConsumer onGrantGold, Runnable onFullRestore, IntConsumer onSpawnItem,
                        Runnable onSkipRoom, IntConsumer onWarpStage, IntConsumer onWarpBoss) {
        final int action;
        final int spawnIdx;
        final int stageTarget;
        final int bossStage;

        synchronized (this) {
            if (!open) return;
            action = selectedIndex;
            spawnIdx = spawnCatalogIndex;
            stageTarget = warpStage;
            bossStage = BOSS_STAGES[bossIndex];

            switch (action) {
                case 0:
                    PlaytestCheats.toggleGodMode();
                    statusToast = "God Mode: " + (PlaytestCheats.isGodMode() ? "ON (Hazard/Enemy Immune)" : "OFF");
                    break;
                case 1:
                    PlaytestCheats.toggleInfiniteResources();
                    statusToast = "Infinite Resources: " + (PlaytestCheats.isInfiniteResources() ? "ON" : "OFF");
                    break;
                case 2:
                    PlaytestCheats.cycleDamageMode(1);
                    statusToast = "Damage Multiplier -> " + PlaytestCheats.getDamageMode().label;
                    break;
                case 3:
                    statusToast = "+1,000 Gold queued!";
                    break;
                case 4:
                    statusToast = "Full HP, MP & Ammo restored!";
                    break;
                case 5:
                    if (spawnIdx >= 0 && spawnIdx < spawnNames.size()) {
                        statusToast = "Spawned beside player: " + spawnNames.get(spawnIdx);
                    }
                    break;
                case 9:
                    PlaytestCheats.toggleDebugOverlay();
                    statusToast = "Debug Telemetry & Hitboxes: " + (PlaytestCheats.isDebugOverlay() ? "ON" : "OFF");
                    break;
                case 6:
                case 7:
                case 8:
                case 10:
                    open = false;
                    break;
                default:
                    break;
            }
        }

        SoundManager.play(SoundManager.Sound.UI_CLICK);
        switch (action) {
            case 3:
                if (onGrantGold != null) onGrantGold.accept(1000);
                break;
            case 4:
                if (onFullRestore != null) onFullRestore.run();
                break;
            case 5:
                if (onSpawnItem != null) onSpawnItem.accept(spawnIdx);
                break;
            case 6:
                if (onSkipRoom != null) onSkipRoom.run();
                break;
            case 7:
                if (onWarpStage != null) onWarpStage.accept(stageTarget);
                break;
            case 8:
                if (onWarpBoss != null) onWarpBoss.accept(bossStage);
                break;
            default:
                break;
        }
    }

    public synchronized void render(Graphics2D g) {
        if (!open) return;

        g.setColor(COL_SCRIM);
        g.fillRect(0, 0, Constants.UI_W, Constants.UI_H);

        int pw = 668;
        int ph = 468;
        int px = (Constants.UI_W - pw) / 2;
        int py = (Constants.UI_H - ph) / 2;

        GothicUI.drawBeveledPanel(g, px, py, pw, ph, COL_PANEL_BG, COL_CYAN, true);

        g.setFont(FONT_HDR);
        String hdr = "PLAYTESTING & DEVELOPER CHEATS";
        int hw = g.getFontMetrics().stringWidth(hdr);
        g.setColor(Color.BLACK);
        g.drawString(hdr, px + (pw - hw) / 2 + 2, py + 34);
        g.setColor(COL_CYAN);
        g.drawString(hdr, px + (pw - hw) / 2, py + 32);
        GothicUI.drawDividerRule(g, px + 24, py + 42, pw - 48);

        int startY = py + 52;
        int rowStep = 33;
        g.setFont(FONT_ITEM);

        for (int i = 0; i < ROWS.length; i++) {
            int ry = startY + i * rowStep;
            boolean sel = (i == selectedIndex);
            boolean isWarp = (i >= 6 && i <= 8);

            GothicUI.drawBeveledBadge(g, px + 24, ry, pw - 48, 28,
                    sel ? COL_GOLD : (isWarp ? COL_BDR_WARP : COL_BDR_NORM), 1.0, null);
            g.setColor(sel ? COL_ROW_SEL : (isWarp ? COL_ROW_WARP : COL_ROW_NORM));
            g.fillRect(px + 26, ry + 2, pw - 52, 24);

            g.setFont(FONT_ITEM);
            g.setColor(sel ? COL_GOLD : (isWarp ? COL_CYAN : Color.WHITE));
            g.drawString((sel ? "> " : "  ") + ROWS[i], px + 34, ry + 19);

            g.setFont(FONT_VAL);
            String valTxt = "";
            Color valCol = COL_YELLOW_HI;
            switch (i) {
                case 0:
                    valTxt = PlaytestCheats.isGodMode() ? "< ON >" : "< OFF >";
                    valCol = PlaytestCheats.isGodMode() ? COL_GREEN : COL_RED;
                    break;
                case 1:
                    valTxt = PlaytestCheats.isInfiniteResources() ? "< ON >" : "< OFF >";
                    valCol = PlaytestCheats.isInfiniteResources() ? COL_GREEN : COL_RED;
                    break;
                case 2:
                    PlaytestCheats.DamageMode dm = PlaytestCheats.getDamageMode();
                    valTxt = "< " + dm.label + " >";
                    valCol = (dm == PlaytestCheats.DamageMode.ONE_HIT_KILL) ? COL_RED
                            : ((dm == PlaytestCheats.DamageMode.BOOST_5X) ? COL_ORANGE : COL_CYAN);
                    break;
                case 3:
                    valTxt = "[ENTER -> +1,000 G]";
                    valCol = COL_GOLD;
                    break;
                case 4:
                    valTxt = "[ENTER -> FULL HEAL & MP]";
                    valCol = COL_GREEN;
                    break;
                case 5:
                    String item = spawnNames.isEmpty() ? "None" : spawnNames.get(spawnCatalogIndex);
                    valTxt = "< " + item + " > [ENTER]";
                    valCol = COL_YELLOW_HI;
                    break;
                case 6:
                    valTxt = "[ENTER -> NEXT ROOM]";
                    valCol = COL_GREEN;
                    break;
                case 7:
                    valTxt = "< " + STAGE_LABELS[warpStage] + " >";
                    valCol = COL_YELLOW_HI;
                    break;
                case 8:
                    valTxt = "< " + BOSS_LABELS[bossIndex] + " >";
                    valCol = COL_ORANGE;
                    break;
                case 9:
                    valTxt = PlaytestCheats.isDebugOverlay() ? "< ON >" : "< OFF >";
                    valCol = PlaytestCheats.isDebugOverlay() ? COL_GREEN : COL_RED;
                    break;
                case 10:
                    valTxt = "[ESC / F1]";
                    valCol = COL_TIP;
                    break;
                default:
                    break;
            }
            int vw = g.getFontMetrics().stringWidth(valTxt);
            g.setColor(valCol);
            g.drawString(valTxt, px + pw - 36 - vw, ry + 19);
        }

        if (!statusToast.isEmpty()) {
            g.setFont(FONT_VAL);
            int sw = g.getFontMetrics().stringWidth(statusToast);
            g.setColor(COL_GREEN);
            g.drawString(statusToast, px + (pw - sw) / 2, py + ph - 32);
        }

        g.setFont(FONT_HINT);
        String tip = "[UP/DOWN] Select  |  [LEFT/RIGHT] Cycle Option/Item  |  [ENTER] Activate  |  [F1 / ESC] Close";
        int tw = g.getFontMetrics().stringWidth(tip);
        g.setColor(COL_TIP);
        g.drawString(tip, px + (pw - tw) / 2, py + ph - 12);
    }
}
