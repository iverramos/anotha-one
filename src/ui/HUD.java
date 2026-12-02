package ui;

import combat.Weapon;
import entities.BossEnemy;
import entities.Enemy;
import entities.JuggernautEnemy;
import entities.Player;
import rendering.AssetFactory;
import rendering.SpriteManager;
import utilities.Constants;
import world.Dungeon;
import world.Room;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * High-readability Dungreed HUD rendered at 960x540 UI resolution:
 * Hearts, dash charge wing gems, gold counter, animated fullness gauge,
 * weapon loadout frames, dungeon minimap, boss health bar, and crosshair.
 */
public final class HUD {
    private static final Font FONT_LARGE = rendering.FontManager.bold(18f);
    private static final Font FONT_BODY  = rendering.FontManager.bold(15f);
    private static final Font FONT_SMALL = rendering.FontManager.bold(12f);
    private static final Font FONT_MINI  = rendering.FontManager.bold(11f);
    private static final Font FONT_TINY  = rendering.FontManager.bold(10f);
    private static final Font FONT_SLOT_TAG = rendering.FontManager.bold(10f);

    private static final Color COL_PANEL_BG   = new Color(15, 12, 22, 205);
    private static final Color COL_QUOTE_BG   = new Color(16, 12, 24, 198);
    private static final Color COL_QUOTE_TXT  = new Color(0xf0e9dc);
    private static final Color COL_BADGE_BG   = new Color(15, 12, 22, 190);
    private static final Color COL_AB_BG      = new Color(16, 14, 24, 200);
    private static final Color COL_GOLD       = new Color(0xfabc2a);
    private static final Color COL_CYAN       = new Color(0x38d7f2);
    private static final Color COL_DIVIDER    = new Color(0x4a526e);
    private static final Color COL_EMPTY_TAG  = new Color(0x6e7894);
    private static final Color COL_INACT_TAG  = new Color(0xa8b6cc);
    private static final Color COL_RELOAD_BG  = new Color(0, 0, 0, 150);
    private static final Color COL_BORDER_DIM = new Color(0x788096);
    private static final Color COL_PARRY_READY = new Color(0x96f2ff);
    private static final Color COL_PARRY_WARN  = new Color(0xff9a2e);
    private static final Color COL_PARRY_FILL  = new Color(110, 124, 152, 120);
    private static final Color COL_COIN_FILL   = new Color(250, 188, 42, 70);
    private static final Color COL_HP_MAIN     = new Color(0xd62436);
    private static final Color COL_HP_HI       = new Color(0xff7886);
    private static final Color COL_HP_DK       = new Color(0x6e101b);
    private static final Color COL_MANA_SCHOL  = new Color(0x9b3be0);
    private static final Color COL_MANA_SCHOL_H = new Color(0xd68cff);
    private static final Color COL_MANA_SCHOL_D = new Color(0x521b80);
    private static final Color COL_MANA_DEF    = new Color(0x2f7ef0);
    private static final Color COL_MANA_DEF_H  = new Color(0x78c4ff);
    private static final Color COL_MANA_DEF_D  = new Color(0x164180);
    private static final Color COL_DASH_HI     = new Color(0xa8f9ff);
    private static final Color COL_DASH_DK     = new Color(0x16647a);

    private final SpriteManager sprites;
    private final BufferedImage heartFull;
    private final BufferedImage heartEmpty;
    private final BufferedImage dashFull;
    private final BufferedImage dashEmpty;
    private final BufferedImage coinIcon;
    private final BufferedImage slotFrame;

    public HUD(SpriteManager sprites) {
        this.sprites = sprites;
        BufferedImage hudSheet = sprites.sprite("hud")[0];
        this.heartFull  = hudSheet.getSubimage(0, 0, 24, 24);
        this.heartEmpty = hudSheet.getSubimage(26, 0, 24, 24);
        this.dashFull   = hudSheet.getSubimage(52, 0, 24, 24);
        this.dashEmpty  = hudSheet.getSubimage(78, 0, 24, 24);
        this.coinIcon   = hudSheet.getSubimage(104, 0, 20, 20);
        this.slotFrame  = hudSheet.getSubimage(228, 0, 28, 28);
    }

    public void render(Graphics2D g, Player player, Dungeon dungeon, int mouseX, int mouseY) {
        render(g, player, dungeon, mouseX, mouseY, false);
    }

    /**
     * Renders HUD clusters:
     * - Top-Left: Compact 4-slot Items & Weapon Hotbar (+ Ammo/Reload)
     * - Bottom-Left: Vitals (HP/MP), Dash, Gold, Parry & Signature Cooldowns / Mercenary Coin Count
     *   (automatically hidden when {@code hideBottomLeft} is true during dialogue/cutscenes!)
     * - Top-Right: Stage Minimap & Wave Status
     */
    public void render(Graphics2D g, Player player, Dungeon dungeon, int mouseX, int mouseY, boolean hideBottomLeft) {
        // 1. TOP-LEFT CORNER: Compact 4-Slot Items / Hotbar & Active Ammo Indicator (Zero Descriptions!)
        renderTopLeftHotbar(g, player);

        // 2. BOTTOM-LEFT CORNER: Vitals (HP, MP, Dash, Gold) + Parry & Signature Cooldowns / Mercenary Coins
        if (!hideBottomLeft) {
            renderBottomLeftVitalsAndCooldowns(g, player);
        }

        // 3. TOP-RIGHT CORNER: Stage Minimap & Wave Badge
        renderMinimap(g, dungeon);

        // 4. Boss Health Bar (Stages 1, 3, 5, 6, 7 & Final Boss 8-4)
        Room currentRoom = dungeon.getCurrentRoom();
        JuggernautEnemy jBoss = currentRoom.getStageBoss();
        if (jBoss != null && !jBoss.isDead() && currentRoom.getEnemies().contains(jBoss)) {
            renderBossHealthBar(g, jBoss.getDisplayTitle(), jBoss.getHealth(), jBoss.getMaxHealth(),
                    jBoss.getActiveClassReactionQuote());
        } else {
            for (Enemy e : currentRoom.getEnemies()) {
                if (!e.isDead()) {
                    String barTitle = e.getBossBarTitle();
                    if (barTitle != null) {
                        renderBossHealthBar(g, barTitle, e.getHealth(), e.getMaxHealth(), e.getActiveClassReactionQuote());
                        break;
                    } else if (e instanceof BossEnemy) {
                        renderBossHealthBar(g, BossEnemy.BOSS_NAME, e.getHealth(), e.getMaxHealth(), e.getActiveClassReactionQuote());
                        break;
                    } else if (e instanceof entities.Tier2BossEnemy) {
                        renderBossHealthBar(g, entities.Tier2BossEnemy.BOSS_NAME, e.getHealth(), e.getMaxHealth(), e.getActiveClassReactionQuote());
                        break;
                    }
                }
            }
        }

        // 5. Aim Crosshair
        BufferedImage crosshair = sprites.sprite("crosshair")[0];
        g.drawImage(crosshair, mouseX - 16, mouseY - 16, 32, 32, null);
    }

    private void renderTopLeftHotbar(Graphics2D g, Player player) {
        int activeIdx = player.getActiveWeaponIndex();
        BufferedImage[] wSprites = sprites.sprite("weapons");
        BufferedImage[] cSprites = sprites.sprite("consumables");

        int barX = 8;
        int barY = 8;
        int barW = 224;
        int barH = 74;
        GothicUI.drawBeveledPanel(g, barX, barY, barW, barH, GothicUI.PANEL_BG_HUD, GothicUI.GOLD_TARNISH, true);

        int slotX = barX + 10;
        int slotY = barY + 17;
        Weapon[] weaponSlots = { player.getMeleeWeapon(), player.getRangedWeapon() };
        String[] weaponTags = { "[1] MEL", "[2] RNG" };

        for (int i = 0; i < 2; i++) {
            int bx = slotX + i * 48;
            boolean active = (i == activeIdx);
            Weapon w = weaponSlots[i];
            GothicUI.drawBeveledSlot(g, bx, slotY, 38, active, w != null ? w.getRarity().color : null);

            if (w != null) {
                int wIdx = w.getId() < wSprites.length ? w.getId() : 0;
                g.drawImage(wSprites[wIdx], bx + 5, slotY + 5, 28, 28, null);
                double cd = w.getCooldownProgress();
                if (cd > 0) {
                    g.setColor(COL_RELOAD_BG);
                    int fillH = (int) Math.round(34 * cd);
                    g.fillRect(bx + 2, slotY + 36 - fillH, 34, fillH);
                }
            }
            g.setFont(FONT_SLOT_TAG);
            int lw = g.getFontMetrics().stringWidth(weaponTags[i]);
            text(g, weaponTags[i], bx + (38 - lw) / 2, slotY - 3, active ? COL_GOLD : COL_INACT_TAG);
        }

        // Ornate Vertical Iron/Gold Divider between Weapons [1-2] and Consumables [3-4]
        g.setColor(GothicUI.GOLD_DARK);
        g.fillRect(slotX + 94, slotY - 1, 2, 40);
        g.setColor(GothicUI.GOLD_HI);
        g.fillRect(slotX + 94, slotY + 17, 2, 4);

        for (int cIdx = 0; cIdx < 2; cIdx++) {
            int bx = slotX + 104 + cIdx * 48;
            combat.Consumable cons = player.getConsumable(cIdx);
            int cnt = player.getConsumableCount(cIdx);
            GothicUI.drawBeveledSlot(g, bx, slotY, 38, false, (cons != null && cnt > 0) ? cons.color : null);
            if (cons != null && cnt > 0) {
                int imgIdx = Math.min(cSprites.length - 1, Math.max(0, cons.spriteIndex));
                g.drawImage(cSprites[imgIdx], bx + 5, slotY + 5, 28, 28, null);
                g.setFont(FONT_TINY);
                text(g, "x" + cnt, bx + 23, slotY + 34, Color.WHITE);
            }
            g.setFont(FONT_SLOT_TAG);
            String cTag = "[" + (cIdx + 3) + "]";
            int lw = g.getFontMetrics().stringWidth(cTag);
            text(g, cTag, bx + (38 - lw) / 2, slotY - 3, (cons != null && cnt > 0) ? cons.color : COL_EMPTY_TAG);
        }

        // Compact Active Weapon Name & Ammo/Reload Indicator (Zero Descriptions)
        Weapon activeW = player.getActiveWeapon();
        if (activeW != null) {
            int rowY = barY + 67;
            g.setFont(FONT_MINI);
            text(g, activeW.getName(), slotX, rowY, activeW.getRarity().color);
            if (activeW.usesAmmo()) {
                if (activeW.isReloading()) {
                    int rx = barX + barW - 96;
                    text(g, "RELOAD", rx, rowY, new Color(0xffb830));
                    GothicUI.drawBeveledBar(g, rx + 44, rowY - 8, 44, 7, activeW.getReloadProgress(),
                            new Color(0xe89b24), new Color(0xffe68a), new Color(0x78480e));
                } else {
                    int cur = activeW.getCurrentAmmo();
                    int max = activeW.getMaxAmmo();
                    Color ammoCol = (cur == 0) ? new Color(0xe62e3d) : ((cur <= 1) ? new Color(0xfabc2a) : new Color(0x96f2ff));
                    String aStr = utilities.PlaytestCheats.isInfiniteResources() ? "INF" : (cur + "/" + max + " [R]");
                    int aw = g.getFontMetrics().stringWidth(aStr);
                    text(g, aStr, barX + barW - aw - 9, rowY, ammoCol);
                }
            } else {
                String atkStr = "ATK " + (activeW.getBaseDamage() + player.getEffectiveBonusAttack());
                int aw = g.getFontMetrics().stringWidth(atkStr);
                text(g, atkStr, barX + barW - aw - 9, rowY, new Color(0xdce4f0));
            }
        }

        // Compact Key Lore Item badge when Moon Archive has been unlocked
        if (player.hasMoonArchive()) {
            int bx = barX;
            int by = barY + barH + 5;
            String lbl = "MOON ARCHIVE [L]";
            g.setFont(FONT_TINY);
            int lw = g.getFontMetrics().stringWidth(lbl);
            GothicUI.drawBeveledBadge(g, bx, by, lw + 32, 20, new Color(0x96f2ff), 1.0, null);
            BufferedImage archImg = AssetFactory.loadImageOrNull("weapons/moon_archive.png");
            if (archImg != null) {
                g.drawImage(archImg, bx + 5, by + 2, 16, 16, null);
            }
            text(g, lbl, bx + 25, by + 13, new Color(0x96f2ff));
        }
    }

    private void renderBottomLeftVitalsAndCooldowns(Graphics2D g, Player player) {
        int hp = player.getHealth();
        int maxHp = Math.max(1, player.getMaxHealth());

        // Significantly smaller, sleek compact Bottom-Left Vitals Plate (194x60)
        int statusW = 194;
        int statusH = 60;
        int statusX = 8;
        int statusY = Constants.UI_H - statusH - 8;

        // Compact Ability & Parry Cooldown Badges right above the Vitals Plate
        int abX = statusX;
        int abY = statusY - 18;
        g.setFont(FONT_TINY);
        double pProg = player.getParryCooldownProgress();
        double pRem = player.getParryCooldownRemaining();
        boolean meleeHeld = player.isHoldingMeleeWeapon();
        String pTxt = (pRem > 0.05) ? String.format("PARRY %.1fs", pRem)
                : (meleeHeld ? "[F] PARRY" : "[F] MELEE!");
        int pBoxW = Math.max(66, g.getFontMetrics().stringWidth(pTxt) + 12);
        Color pBorder = (pRem > 0.05) ? COL_BORDER_DIM : (meleeHeld ? COL_PARRY_READY : COL_PARRY_WARN);
        GothicUI.drawBeveledBadge(g, abX, abY, pBoxW, 15, pBorder,
                pProg > 0 ? (1.0 - pProg) : 1.0, COL_PARRY_FILL);
        text(g, pTxt, abX + 6, abY + 11, pBorder);

        // Compact [C] SIGNATURE Badge (+ Zero-Cooldown Mercenary Remaining Coin Count)
        int sigX = abX + pBoxW + 5;
        boolean isMercenary = (player.getPlayerClass() == combat.PlayerClass.MERCENARY);
        int maxCoins = player.getMaxCoins();
        Color ac = player.getPlayerClass().accentColor;
        int sBoxW;
        if (isMercenary && maxCoins > 0) {
            int curCoins = player.getCoinCharges();
            String sigTitle = "[C] COIN x" + curCoins + "/" + maxCoins;
            sBoxW = g.getFontMetrics().stringWidth(sigTitle) + 22;
            Color sBorder = (curCoins > 0) ? COL_GOLD : COL_BORDER_DIM;
            GothicUI.drawBeveledBadge(g, sigX, abY, sBoxW, 15, sBorder,
                    curCoins > 0 ? 1.0 : 0.0, COL_COIN_FILL);
            g.drawImage(coinIcon, sigX + 4, abY + 2, 11, 11, null);
            text(g, sigTitle, sigX + 17, abY + 11, sBorder);
        } else {
            double sProg = player.getSignatureCooldownProgress();
            double sRem = player.getSignatureCooldownRemaining();
            String sigTitle = (sRem > 0.05)
                    ? String.format("%s %.1fs", player.getPlayerClass().signatureName.toUpperCase(), sRem)
                    : "[C] " + player.getPlayerClass().signatureName.toUpperCase();
            sBoxW = g.getFontMetrics().stringWidth(sigTitle) + 12;
            Color sBorder = (sRem > 0.05) ? COL_BORDER_DIM : ac;
            GothicUI.drawBeveledBadge(g, sigX, abY, sBoxW, 15, sBorder,
                    sProg > 0 ? (1.0 - sProg) : 1.0, new Color(ac.getRed(), ac.getGreen(), ac.getBlue(), 80));
            text(g, sigTitle, sigX + 6, abY + 11, sBorder);
        }

        // Compact Status Buff Tags beside Signature Badge
        int buffX = sigX + sBoxW + 7;
        int buffY = abY + 11;
        if (player.getScaldingTimer() > 0) {
            String sc = String.format("SCALD %.1fs", player.getScaldingTimer());
            text(g, sc, buffX, buffY, new Color(0xff6b28));
            buffX += g.getFontMetrics().stringWidth(sc) + 8;
        }
        if (player.getHolyShieldHits() > 0) {
            String sh = "SHIELD x" + player.getHolyShieldHits();
            text(g, sh, buffX, buffY, new Color(0xffea78));
            buffX += g.getFontMetrics().stringWidth(sh) + 8;
        }
        if (player.getHolyImbueTimer() > 0) {
            String hl = "HOLY LIGHT";
            text(g, hl, buffX, buffY, COL_GOLD);
            buffX += g.getFontMetrics().stringWidth(hl) + 8;
        }
        if (player.getQuickdrawShotsLeft() > 0) {
            String qd = "QUICK x" + player.getQuickdrawShotsLeft();
            text(g, qd, buffX, buffY, new Color(0x3ad6f2));
            buffX += g.getFontMetrics().stringWidth(qd) + 8;
        }
        if (player.getRageTonicTimer() > 0) {
            String rg = String.format("RAGE %.0fs", player.getRageTonicTimer());
            text(g, rg, buffX, buffY, COL_PARRY_WARN);
            buffX += g.getFontMetrics().stringWidth(rg) + 8;
        }
        if (player.getSpeedTonicTimer() > 0) {
            String sp = String.format("HASTE %.0fs", player.getSpeedTonicTimer());
            text(g, sp, buffX, buffY, new Color(0x62db58));
            buffX += g.getFontMetrics().stringWidth(sp) + 8;
        }
        if (player.getManaElixirTimer() > 0) {
            String mn = String.format("MP REGEN %.0fs", player.getManaElixirTimer());
            text(g, mn, buffX, buffY, new Color(0x66b8ff));
        }

        // Main Compact Bottom-Left Vitals Plate (194x60)
        GothicUI.drawBeveledPanel(g, statusX, statusY, statusW, statusH, GothicUI.PANEL_BG_HUD, GothicUI.GOLD_TARNISH, true);

        // Row 1: Compact Hero Name - Class & Right-Aligned Gold Counter
        g.setFont(FONT_MINI);
        String title = player.getHeroName() + " - " + player.getPlayerClass().displayName;
        String goldTxt = player.getGold() + "G";
        int goldTw = g.getFontMetrics().stringWidth(goldTxt);
        int goldNumX = statusX + statusW - 8 - goldTw;
        int maxTitleW = goldNumX - (statusX + 26);
        while (title.length() > 4 && g.getFontMetrics().stringWidth(title) > maxTitleW) {
            title = title.substring(0, title.length() - 2) + ".";
        }
        text(g, title, statusX + 8, statusY + 13, player.getPlayerClass().accentColor);
        g.drawImage(coinIcon, goldNumX - 14, statusY + 4, 11, 11, null);
        text(g, goldTxt, goldNumX, statusY + 13, COL_GOLD);

        // Row 2: Compact Heart Icon + Slim HP Bar + Crisp HP Numbers
        int hy = statusY + 19;
        g.drawImage(hp > 0 ? heartFull : heartEmpty, statusX + 7, hy - 1, 12, 12, null);
        double hpRatio = Math.max(0.0, Math.min(1.0, (double) hp / maxHp));
        GothicUI.drawBeveledBar(g, statusX + 22, hy + 1, 102, 7, hpRatio, COL_HP_MAIN, COL_HP_HI, COL_HP_DK);
        g.setFont(FONT_TINY);
        text(g, hp + "/" + maxHp, statusX + 129, hy + 8, Color.WHITE);

        // Row 3: Slim MP Bar + Crisp MP Numbers
        int my = statusY + 32;
        boolean isScholar = (player.getPlayerClass() == combat.PlayerClass.SCHOLAR);
        Color manaMain = isScholar ? COL_MANA_SCHOL : COL_MANA_DEF;
        Color manaHi   = isScholar ? COL_MANA_SCHOL_H : COL_MANA_DEF_H;
        Color manaDk   = isScholar ? COL_MANA_SCHOL_D : COL_MANA_DEF_D;
        GothicUI.drawBeveledBar(g, statusX + 22, my + 1, 102, 6, player.getManaRatio(), manaMain, manaHi, manaDk);
        text(g, "MP " + (int) Math.floor(player.getMana()) + "/" + player.getMaxMana(),
                statusX + 129, my + 7, new Color(0xa8dcff));

        // Row 4: Mini Dash Charge Pips + Recharge Progress Strip
        int dy = statusY + 44;
        int maxDashes = player.getMaxDashes();
        int charges = player.getDashCharges();
        for (int i = 0; i < maxDashes; i++) {
            int dx = statusX + 8 + i * 13;
            g.drawImage(i < charges ? dashFull : dashEmpty, dx, dy, 11, 11, null);
        }
        int afterDashX = statusX + 12 + maxDashes * 13;
        if (charges < maxDashes) {
            GothicUI.drawBeveledBar(g, afterDashX, dy + 4, 48, 4, player.getDashRechargeProgress(),
                    COL_CYAN, COL_DASH_HI, COL_DASH_DK);
            afterDashX += 53;
        }
        text(g, "DASH", afterDashX, dy + 9, COL_CYAN);
    }

    private void renderMinimap(Graphics2D g, Dungeon dungeon) {
        int mmW = 166, mmH = 60;
        int mmX = Constants.UI_W - mmW - 12;
        int mmY = 8;

        GothicUI.drawBeveledPanel(g, mmX, mmY, mmW, mmH, GothicUI.PANEL_BG_HUD, GothicUI.GOLD_TARNISH, true);

        int stageNum = dungeon.getCurrentStageNumber();
        int roomNum = dungeon.getCurrentRoomInStage();
        int curIdx = dungeon.getCurrentRoomIndex();

        if (dungeon.isInSecretObservatory()) {
            g.setFont(FONT_SMALL);
            text(g, "STAGE 2  (SECRET)", mmX + 10, mmY + 20, new Color(0x96f2ff));
            int rx = mmX + 14;
            int ry = mmY + 29;
            g.setColor(new Color(0x1e3554));
            g.fillRect(rx, ry, mmW - 28, 18);
            g.setColor(new Color(0x96f2ff));
            g.drawRect(rx, ry, mmW - 28, 18);
            text(g, "OBSERVATORY", rx + 18, ry + 13, Color.WHITE);

            Room cur = dungeon.getCurrentRoom();
            String badge = cur.hasActiveWinstonBoss() ? "SECURITY ACTIVE" : "LUNAR SANCTUM";
            Color badgeCol = cur.hasActiveWinstonBoss() ? new Color(0xff9a2e) : new Color(0x96f2ff);
            int bw = g.getFontMetrics().stringWidth(badge);
            int bx = mmX + mmW - bw - 16;
            int by = mmY + mmH + 6;
            GothicUI.drawBeveledBadge(g, bx, by, bw + 16, 20, badgeCol, 1.0, null);
            text(g, badge, bx + 8, by + 14, badgeCol);
            return;
        }

        if (stageNum == 0) {
            g.setFont(FONT_SMALL);
            text(g, "STAGE 0 (TUTORIAL)", mmX + 10, mmY + 20, new Color(0xfabc2a));
            int rx = mmX + mmW / 2 - 14;
            int ry = mmY + 29;
            g.setColor(new Color(0x38d7f2));
            g.fillRect(rx, ry, 28, 18);
            g.setColor(Color.WHITE);
            g.drawRect(rx, ry, 28, 18);
            g.setColor(Color.BLACK);
            g.drawString("0", rx + 11, ry + 14);

            String badge = "ROYAL TRAINING";
            int bw = g.getFontMetrics().stringWidth(badge);
            int bx = mmX + mmW - bw - 16;
            int by = mmY + mmH + 6;
            GothicUI.drawBeveledBadge(g, bx, by, bw + 16, 20, new Color(0x62db58), 1.0, null);
            text(g, badge, bx + 8, by + 14, new Color(0x62db58));
            return;
        }

        int stageBase = dungeon.getStageStartIndex(stageNum);
        int stageRooms = 0;
        for (int idx = 0; idx < dungeon.getRoomCount(); idx++) {
            if (dungeon.getRoom(idx).getStageNumber() == stageNum) stageRooms++;
        }

        g.setFont(FONT_SMALL);
        text(g, "STAGE " + stageNum + "  (" + stageNum + "-" + roomNum + ")", mmX + 10, mmY + 20, new Color(0xdce4f0));

        int rw = 20, rh = 18;
        int startX = mmX + (mmW - (stageRooms * 27 - 7)) / 2;
        for (int i = 0; i < stageRooms; i++) {
            int roomIdx = stageBase + i;
            if (roomIdx >= dungeon.getRoomCount()) break;
            int rx = startX + i * 27;
            int ry = mmY + 29;

            Room r = dungeon.getRoom(roomIdx);
            Color rc;
            if (roomIdx == curIdx) {
                rc = new Color(0x38d7f2);
            } else if (!dungeon.isVisited(roomIdx)) {
                rc = r.hasMerchant() ? new Color(0x634b18) : (r.isFinalRoom() ? new Color(0x5c1a24) : new Color(0x282333));
            } else if (r.hasMerchant()) {
                rc = new Color(0xfabc2a);
            } else if (r.isFinalRoom()) {
                rc = new Color(0xe62e3d);
            } else {
                rc = new Color(0x738299);
            }

            g.setColor(rc);
            g.fillRect(rx, ry, rw, rh);
            g.setColor(roomIdx == curIdx ? GothicUI.GOLD_HI : GothicUI.INK);
            g.drawRect(rx, ry, rw, rh);

            g.setFont(FONT_SMALL);
            String numStr = String.valueOf(i + 1);
            int nw = g.getFontMetrics().stringWidth(numStr);
            g.setColor(roomIdx == curIdx ? Color.BLACK : Color.WHITE);
            g.drawString(numStr, rx + (rw - nw) / 2, ry + 14);
        }

        // Wave Counter / Sanctuary Status Badge below Minimap
        Room cur = dungeon.getCurrentRoom();
        String badge;
        Color badgeCol;
        if (cur.isMerchantSanctuary()) {
            badge = "MERCHANT SANCTUARY";
            badgeCol = new Color(0xfabc2a);
        } else if (cur.isCleared()) {
            badge = "AREA CLEAR";
            badgeCol = new Color(0x62db58);
        } else {
            badge = "WAVE " + cur.getCurrentWaveNumber() + " / " + Math.max(1, cur.getTotalWaves());
            badgeCol = new Color(0xffea78);
        }
        g.setFont(FONT_SMALL);
        int bw = g.getFontMetrics().stringWidth(badge);
        int bx = mmX + mmW - bw - 16;
        int by = mmY + mmH + 6;
        GothicUI.drawBeveledBadge(g, bx, by, bw + 16, 20, badgeCol, 1.0, null);
        text(g, badge, bx + 8, by + 14, badgeCol);
    }

    private void renderBossHealthBar(Graphics2D g, String bossName, int hp, int maxHp, String reactionQuote) {
        int barW = 412, barH = 20;
        int barX = (Constants.UI_W - barW) / 2 + 24;
        int barY = 38;

        String mainName = bossName;
        String subTitle = "";
        int splitComma = bossName.indexOf(", ");
        int splitDash = bossName.indexOf(" — ");
        int splitBracket = bossName.indexOf(" [");
        if (splitComma > 0) {
            mainName = bossName.substring(0, splitComma);
            subTitle = bossName.substring(splitComma + 2);
        } else if (splitDash > 0) {
            mainName = bossName.substring(0, splitDash);
            subTitle = bossName.substring(splitDash + 3);
        } else if (splitBracket > 0) {
            mainName = bossName.substring(0, splitBracket);
            subTitle = bossName.substring(splitBracket + 1);
        }

        boolean phase2 = hp <= maxHp / 2;
        Color frameCol = phase2 ? new Color(0xd648f0) : new Color(0xc72838);
        GothicUI.drawBeveledPanel(g, barX - 12, barY - 30, barW + 24, barH + 38,
                GothicUI.PANEL_BG, frameCol, true);

        g.setFont(FONT_BODY);
        String head = "~ " + mainName.toUpperCase() + " ~";
        int lw = g.getFontMetrics().stringWidth(head);
        if (!subTitle.isEmpty()) {
            text(g, head, barX + (barW - lw) / 2, barY - 14, GothicUI.GOLD_BRIGHT);
            g.setFont(FONT_TINY);
            int sw = g.getFontMetrics().stringWidth(subTitle);
            text(g, subTitle, barX + (barW - sw) / 2, barY - 3, phase2 ? new Color(0xffb4a2) : new Color(0xc7d2e8));
        } else {
            text(g, head, barX + (barW - lw) / 2, barY - 7, GothicUI.GOLD_BRIGHT);
        }

        double pct = Math.max(0, (double) hp / maxHp);
        Color fillMain = phase2 ? new Color(0xa8288a) : new Color(0xc92233);
        Color fillHi   = phase2 ? new Color(0xff7aa8) : new Color(0xff6b78);
        Color fillDk   = phase2 ? new Color(0x4d0d42) : new Color(0x630d18);
        GothicUI.drawBeveledBar(g, barX, barY, barW, barH, pct, fillMain, fillHi, fillDk);

        // 50% Phase Notch marker
        g.setColor(GothicUI.GOLD_HI);
        g.fillRect(barX + barW / 2 - 1, barY - 1, 2, barH + 2);

        g.setFont(FONT_SMALL);
        String hpText = hp + " / " + maxHp;
        int hw = g.getFontMetrics().stringWidth(hpText);
        text(g, hpText, barX + (barW - hw) / 2, barY + 15, Color.WHITE);

        if (reactionQuote != null && !reactionQuote.isEmpty()) {
            g.setFont(FONT_MINI);
            String q = "\"" + reactionQuote + "\"";
            int qw = g.getFontMetrics().stringWidth(q) + 18;
            int qx = barX + (barW - qw) / 2;
            int qy = barY + barH + 10;
            g.setColor(COL_QUOTE_BG);
            g.fillRoundRect(qx, qy, qw, 18, 4, 4);
            g.setColor(GothicUI.GOLD_TARNISH);
            g.drawRoundRect(qx, qy, qw, 18, 4, 4);
            text(g, q, qx + 9, qy + 13, COL_QUOTE_TXT);
        }
    }

    private static void text(Graphics2D g, String s, int x, int y, Color c) {
        g.setColor(Color.BLACK);
        g.drawString(s, x + 2, y + 2);
        g.setColor(c);
        g.drawString(s, x, y);
    }
}
