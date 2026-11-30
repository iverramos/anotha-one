package ui;

import combat.Weapon;
import entities.BossEnemy;
import entities.Enemy;
import entities.JuggernautEnemy;
import entities.Player;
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
    private static final Font FONT_SMALL = rendering.FontManager.bold(13f);
    private static final Font FONT_SLOT_TAG = rendering.FontManager.bold(11f);

    private static final Color COL_PANEL_BG   = new Color(15, 12, 22, 205);
    private static final Color COL_BADGE_BG   = new Color(15, 12, 22, 190);
    private static final Color COL_AB_BG      = new Color(16, 14, 24, 200);
    private static final Color COL_GOLD       = new Color(0xfabc2a);
    private static final Color COL_CYAN       = new Color(0x38d7f2);
    private static final Color COL_DIVIDER    = new Color(0x4a526e);
    private static final Color COL_EMPTY_TAG  = new Color(0x6e7894);
    private static final Color COL_INACT_TAG  = new Color(0xa8b6cc);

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
        // 0. Hero Username & Class Banner
        g.setFont(FONT_BODY);
        text(g, player.getHeroName() + " - " + player.getPlayerClass().displayName,
                16, 20, player.getPlayerClass().accentColor);

        // 1. Health Bar & Hearts (Top-Left)
        int hp = player.getHealth();
        int maxHp = player.getMaxHealth();
        int totalHearts = (maxHp + 19) / 20;
        int fullHearts = hp / 20;
        int partial = hp % 20;

        for (int i = 0; i < totalHearts; i++) {
            int hx = 16 + i * 26;
            int hy = 26;
            if (i < fullHearts || (i == fullHearts && partial > 10)) {
                g.drawImage(heartFull, hx, hy, 22, 22, null);
            } else {
                g.drawImage(heartEmpty, hx, hy, 22, 22, null);
            }
        }

        // HP numeric text
        g.setFont(FONT_BODY);
        text(g, hp + " / " + maxHp, 24 + totalHearts * 26, 43, Color.WHITE);

        // 2. Mana Pool Bar (just below hearts)
        int my = 52;
        int mBarW = 136, mBarH = 11;
        g.setColor(new Color(0x141222));
        g.fillRect(16, my, mBarW, mBarH);
        int mFill = (int) Math.round(mBarW * player.getManaRatio());
        Color manaCol = (player.getPlayerClass() == combat.PlayerClass.SCHOLAR)
                ? new Color(0xad47f0) : new Color(0x3a92ff);
        g.setColor(manaCol);
        g.fillRect(17, my + 1, Math.max(0, mFill - 2), mBarH - 2);
        g.setColor(new Color(0x6e85b8));
        g.drawRect(16, my, mBarW, mBarH);
        g.setFont(FONT_SMALL);
        text(g, "MP " + (int) Math.floor(player.getMana()) + "/" + player.getMaxMana(),
                160, my + 10, new Color(0x96d4ff));

        // 3. Dash Charges (+ recharge gauge), Boxed Parry & Class Signature Cooldown Timers
        int dy = 70;
        int maxDashes = player.getMaxDashes();
        int charges = player.getDashCharges();
        for (int i = 0; i < maxDashes; i++) {
            int dx = 16 + i * 28;
            if (i < charges) {
                g.drawImage(dashFull, dx, dy, 24, 24, null);
            } else {
                g.drawImage(dashEmpty, dx, dy, 24, 24, null);
            }
        }
        if (charges < maxDashes) {
            int dw = maxDashes * 26;
            g.setColor(new Color(0x141222));
            g.fillRect(16, dy + 25, dw, 4);
            g.setColor(COL_CYAN);
            g.fillRect(16, dy + 25, (int) Math.round(dw * player.getDashRechargeProgress()), 4);
        }
        text(g, "DASH", 22 + maxDashes * 28, dy + 17, COL_CYAN);

        // Cooldown Box: [F] PARRY
        int abX = 68 + maxDashes * 28;
        int pBoxW = 92;
        double pProg = player.getParryCooldownProgress();
        double pRem = player.getParryCooldownRemaining();
        boolean meleeHeld = player.isHoldingMeleeWeapon();
        g.setColor(COL_AB_BG);
        g.fillRoundRect(abX, dy + 3, pBoxW, 18, 4, 4);
        if (pProg > 0) {
            g.setColor(new Color(90, 96, 120, 120));
            g.fillRect(abX + 1, dy + 4, (int) Math.round((pBoxW - 2) * (1.0 - pProg)), 16);
        }
        Color pBorder = (pRem > 0.05) ? Color.GRAY : (meleeHeld ? new Color(0x96f2ff) : new Color(0xff9a2e));
        g.setColor(pBorder);
        g.drawRoundRect(abX, dy + 3, pBoxW, 18, 4, 4);
        String pTxt = (pRem > 0.05) ? String.format("PARRY %.1fs", pRem)
                : (meleeHeld ? "[F] PARRY" : "[F] MELEE!");
        text(g, pTxt, abX + 6, dy + 16, pBorder);

        // Cooldown Box: [C] SIGNATURE (+ Mercenary Coins)
        int sigX = abX + pBoxW + 8;
        int maxCoins = player.getMaxCoins();
        if (maxCoins > 0) {
            int curCoins = player.getCoinCharges();
            for (int i = 0; i < maxCoins; i++) {
                int cx = sigX + i * 18;
                if (i < curCoins) {
                    g.drawImage(coinIcon, cx, dy + 4, 16, 16, null);
                } else {
                    g.setColor(new Color(40, 36, 52, 190));
                    g.fillOval(cx, dy + 4, 16, 16);
                    g.setColor(new Color(0x656f8f));
                    g.drawOval(cx, dy + 4, 16, 16);
                }
            }
            sigX += maxCoins * 18 + 6;
        }
        double sProg = player.getSignatureCooldownProgress();
        double sRem = player.getSignatureCooldownRemaining();
        String sigTitle = (sRem > 0.05)
                ? String.format("%s %.1fs", player.getPlayerClass().signatureName.toUpperCase(), sRem)
                : "[C] " + player.getPlayerClass().signatureName.toUpperCase();
        int sBoxW = g.getFontMetrics().stringWidth(sigTitle) + 14;
        g.setColor(COL_AB_BG);
        g.fillRoundRect(sigX, dy + 3, sBoxW, 18, 4, 4);
        if (sProg > 0) {
            Color ac = player.getPlayerClass().accentColor;
            g.setColor(new Color(ac.getRed(), ac.getGreen(), ac.getBlue(), 75));
            g.fillRect(sigX + 1, dy + 4, (int) Math.round((sBoxW - 2) * (1.0 - sProg)), 16);
        }
        Color sBorder = (sRem > 0.05) ? Color.GRAY : player.getPlayerClass().accentColor;
        g.setColor(sBorder);
        g.drawRoundRect(sigX, dy + 3, sBoxW, 18, 4, 4);
        text(g, sigTitle, sigX + 7, dy + 16, sBorder);

        // 4. Gold Counter & Active Class Buff Badges
        int gy = 100;
        g.drawImage(coinIcon, 16, gy, 20, 20, null);
        g.setFont(FONT_BODY);
        text(g, player.getGold() + " G", 42, gy + 16, COL_GOLD);

        g.setFont(FONT_SMALL);
        int buffX = 114;
        if (player.getScaldingTimer() > 0) {
            String sc = String.format("SCALDING %.1fs", player.getScaldingTimer());
            text(g, sc, buffX, gy + 15, new Color(0xff6b28));
            buffX += g.getFontMetrics().stringWidth(sc) + 12;
        }
        if (player.getHolyShieldHits() > 0) {
            String sh = "SHIELD x" + player.getHolyShieldHits();
            text(g, sh, buffX, gy + 15, new Color(0xffea78));
            buffX += g.getFontMetrics().stringWidth(sh) + 12;
        }
        if (player.getHolyImbueTimer() > 0) {
            String hl = "HOLY LIGHT";
            text(g, hl, buffX, gy + 15, new Color(0xfabc2a));
            buffX += g.getFontMetrics().stringWidth(hl) + 12;
        }
        if (player.getQuickdrawShotsLeft() > 0) {
            String qd = "QUICKDRAW x" + player.getQuickdrawShotsLeft();
            text(g, qd, buffX, gy + 15, new Color(0x3ad6f2));
            buffX += g.getFontMetrics().stringWidth(qd) + 12;
        }
        if (player.getRageTonicTimer() > 0) {
            String rg = String.format("RAGE %.0fs", player.getRageTonicTimer());
            text(g, rg, buffX, gy + 15, new Color(0xff9a2e));
            buffX += g.getFontMetrics().stringWidth(rg) + 12;
        }
        if (player.getSpeedTonicTimer() > 0) {
            String sp = String.format("HASTE %.0fs", player.getSpeedTonicTimer());
            text(g, sp, buffX, gy + 15, new Color(0x62db58));
            buffX += g.getFontMetrics().stringWidth(sp) + 12;
        }
        if (player.getManaElixirTimer() > 0) {
            String mn = String.format("MANA REGEN %.0fs", player.getManaElixirTimer());
            text(g, mn, buffX, gy + 15, new Color(0x66b8ff));
        }

        // 5. Strict 4-Slot Hotbar (Slot 1: Melee, Slot 2: Ranged, Slot 3 & 4: Consumables)
        int activeIdx = player.getActiveWeaponIndex();
        BufferedImage[] wSprites = sprites.sprite("weapons");
        BufferedImage[] cSprites = sprites.sprite("consumables");

        int slotX = 16;
        int slotY = Constants.UI_H - 72;
        Weapon[] weaponSlots = { player.getMeleeWeapon(), player.getRangedWeapon() };
        String[] weaponTags = { "[1] MEL", "[2] RNG" };

        for (int i = 0; i < 2; i++) {
            int bx = slotX + i * 58;
            boolean active = (i == activeIdx);
            g.drawImage(slotFrame, bx, slotY, 44, 44, null);

            Weapon w = weaponSlots[i];
            if (w != null) {
                int wIdx = w.getId() < wSprites.length ? w.getId() : 0;
                g.drawImage(wSprites[wIdx], bx + 6, slotY + 6, 32, 32, null);
                double cd = w.getCooldownProgress();
                if (cd > 0) {
                    g.setColor(new Color(0, 0, 0, 145));
                    int fillH = (int) Math.round(40 * cd);
                    g.fillRect(bx + 2, slotY + 42 - fillH, 40, fillH);
                }
            }
            if (active) {
                g.setColor(COL_GOLD);
                g.drawRect(bx - 2, slotY - 2, 47, 47);
                g.drawRect(bx - 1, slotY - 1, 45, 45);
            }
            g.setFont(FONT_SLOT_TAG);
            int lw = g.getFontMetrics().stringWidth(weaponTags[i]);
            text(g, weaponTags[i], bx + (44 - lw) / 2, slotY - 5, active ? COL_GOLD : COL_INACT_TAG);
        }

        // Divider between Weapons [1-2] and Consumables [3-4]
        g.setColor(COL_DIVIDER);
        g.fillRect(slotX + 114, slotY + 2, 2, 40);

        for (int cIdx = 0; cIdx < 2; cIdx++) {
            int bx = slotX + 124 + cIdx * 56;
            g.drawImage(slotFrame, bx, slotY, 44, 44, null);
            combat.Consumable cons = player.getConsumable(cIdx);
            int cnt = player.getConsumableCount(cIdx);
            if (cons != null && cnt > 0) {
                int imgIdx = Math.min(cSprites.length - 1, Math.max(0, cons.spriteIndex));
                g.drawImage(cSprites[imgIdx], bx + 6, slotY + 6, 32, 32, null);
                g.setFont(FONT_SMALL);
                text(g, "x" + cnt, bx + 26, slotY + 40, Color.WHITE);
            }
            g.setFont(FONT_SLOT_TAG);
            String cTag = "[" + (cIdx + 3) + "]";
            int lw = g.getFontMetrics().stringWidth(cTag);
            text(g, cTag, bx + (44 - lw) / 2, slotY - 5, (cons != null && cnt > 0) ? cons.color : COL_EMPTY_TAG);
        }

        Weapon activeW = player.getActiveWeapon();
        if (activeW != null) {
            int infoX = 256;
            g.setFont(FONT_BODY);
            text(g, activeW.getName(), infoX, Constants.UI_H - 52, activeW.getRarity().color);
            int nameW = g.getFontMetrics().stringWidth(activeW.getName());
            if (activeW.usesAmmo()) {
                g.setFont(FONT_SMALL);
                int ax = infoX + nameW + 12;
                int ay = Constants.UI_H - 52;
                if (activeW.isReloading()) {
                    text(g, "RELOADING...", ax, ay, new Color(0xffb830));
                    int bx = ax + 88;
                    g.setColor(new Color(0x161220));
                    g.fillRect(bx, ay - 9, 68, 8);
                    g.setColor(new Color(0xffb830));
                    g.fillRect(bx + 1, ay - 8, (int) Math.round(66 * activeW.getReloadProgress()), 6);
                    g.setColor(Color.WHITE);
                    g.drawRect(bx, ay - 9, 68, 8);
                } else {
                    int cur = activeW.getCurrentAmmo();
                    int max = activeW.getMaxAmmo();
                    Color ammoCol = (cur == 0) ? new Color(0xe62e3d) : ((cur <= 1) ? new Color(0xfabc2a) : new Color(0x96f2ff));
                    text(g, "AMMO " + cur + "/" + max + "  [R]", ax, ay, ammoCol);
                }
            }
            g.setFont(FONT_SMALL);
            text(g, "ATK " + (activeW.getBaseDamage() + player.getEffectiveBonusAttack()) + "  |  " + activeW.getDescription(),
                    infoX, Constants.UI_H - 32, new Color(0xdce4f0));
        }

        // 6. Stage Minimap & Wave Badge (Top-Right)
        renderMinimap(g, dungeon);

        // 7. Boss Health Bar (Stages 1, 3, 5, 6, 7 & Final Boss 8-4)
        Room currentRoom = dungeon.getCurrentRoom();
        JuggernautEnemy jBoss = currentRoom.getStageBoss();
        if (jBoss != null && !jBoss.isDead() && currentRoom.getEnemies().contains(jBoss)) {
            renderBossHealthBar(g, jBoss.getDisplayTitle(), jBoss.getHealth(), jBoss.getMaxHealth());
        } else {
            for (Enemy e : currentRoom.getEnemies()) {
                if (!e.isDead()) {
                    String barTitle = e.getBossBarTitle();
                    if (barTitle != null) {
                        renderBossHealthBar(g, barTitle, e.getHealth(), e.getMaxHealth());
                        break;
                    } else if (e instanceof BossEnemy) {
                        renderBossHealthBar(g, BossEnemy.BOSS_NAME, e.getHealth(), e.getMaxHealth());
                        break;
                    } else if (e instanceof entities.Tier2BossEnemy) {
                        renderBossHealthBar(g, entities.Tier2BossEnemy.BOSS_NAME, e.getHealth(), e.getMaxHealth());
                        break;
                    }
                }
            }
        }

        // 8. Aim Crosshair
        BufferedImage crosshair = sprites.sprite("crosshair")[0];
        g.drawImage(crosshair, mouseX - 16, mouseY - 16, 32, 32, null);
    }

    private void renderMinimap(Graphics2D g, Dungeon dungeon) {
        int mmW = 158, mmH = 56;
        int mmX = Constants.UI_W - mmW - 14;
        int mmY = 12;

        g.setColor(new Color(15, 12, 22, 205));
        g.fillRect(mmX, mmY, mmW, mmH);
        g.setColor(new Color(0x434a63));
        g.drawRect(mmX, mmY, mmW, mmH);

        int stageNum = dungeon.getCurrentStageNumber();
        int roomNum = dungeon.getCurrentRoomInStage();
        int curIdx = dungeon.getCurrentRoomIndex();

        if (stageNum == 0) {
            g.setFont(FONT_SMALL);
            text(g, "STAGE 0 (TUTORIAL)", mmX + 8, mmY + 15, new Color(0xfabc2a));
            int rx = mmX + mmW / 2 - 14;
            int ry = mmY + 26;
            g.setColor(new Color(0x38d7f2));
            g.fillRect(rx, ry, 28, 18);
            g.setColor(Color.WHITE);
            g.drawRect(rx, ry, 28, 18);
            g.setColor(Color.BLACK);
            g.drawString("0", rx + 11, ry + 14);

            String badge = "ROYAL TRAINING";
            int bw = g.getFontMetrics().stringWidth(badge);
            int bx = mmX + mmW - bw - 6;
            int by = mmY + mmH + 17;
            g.setColor(new Color(15, 12, 22, 190));
            g.fillRoundRect(bx - 8, by - 13, bw + 16, 18, 5, 5);
            text(g, badge, bx, by, new Color(0x62db58));
            return;
        }

        int stageBase = dungeon.getStageStartIndex(stageNum);
        int stageRooms = 0;
        for (int idx = 0; idx < dungeon.getRoomCount(); idx++) {
            if (dungeon.getRoom(idx).getStageNumber() == stageNum) stageRooms++;
        }

        g.setFont(FONT_SMALL);
        text(g, "STAGE " + stageNum + "  (" + stageNum + "-" + roomNum + ")", mmX + 8, mmY + 15, new Color(0xdce4f0));

        int rw = 20, rh = 18;
        int startX = mmX + (mmW - (stageRooms * 27 - 7)) / 2;
        for (int i = 0; i < stageRooms; i++) {
            int roomIdx = stageBase + i;
            if (roomIdx >= dungeon.getRoomCount()) break;
            int rx = startX + i * 27;
            int ry = mmY + 26;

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
            g.setColor(roomIdx == curIdx ? Color.WHITE : Color.BLACK);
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
        int bx = mmX + mmW - bw - 6;
        int by = mmY + mmH + 17;
        g.setColor(new Color(15, 12, 22, 190));
        g.fillRoundRect(bx - 8, by - 13, bw + 16, 18, 5, 5);
        text(g, badge, bx, by, badgeCol);
    }

    private void renderBossHealthBar(Graphics2D g, String bossName, int hp, int maxHp) {
        int barW = 390, barH = 20;
        int barX = (Constants.UI_W - barW) / 2 + 24;
        int barY = 30;

        g.setColor(new Color(20, 14, 26, 225));
        g.fillRect(barX - 4, barY - 24, barW + 8, barH + 30);
        g.setColor(new Color(0x8f121e));
        g.drawRect(barX - 4, barY - 24, barW + 8, barH + 30);

        g.setFont(FONT_BODY);
        String label = "~ " + bossName + " ~";
        int lw = g.getFontMetrics().stringWidth(label);
        text(g, label, barX + (barW - lw) / 2, barY - 6, new Color(0xfabc2a));

        double pct = Math.max(0, (double) hp / maxHp);
        int fillW = (int) Math.round(barW * pct);
        g.setColor(new Color(0x2d3142));
        g.fillRect(barX, barY, barW, barH);
        g.setColor(new Color(0xe62e3d));
        g.fillRect(barX, barY, fillW, barH);

        g.setColor(Color.WHITE);
        g.drawRect(barX, barY, barW, barH);

        g.setFont(FONT_SMALL);
        String hpText = hp + " / " + maxHp;
        int hw = g.getFontMetrics().stringWidth(hpText);
        text(g, hpText, barX + (barW - hw) / 2, barY + 16, Color.WHITE);
    }

    private static void text(Graphics2D g, String s, int x, int y, Color c) {
        g.setColor(Color.BLACK);
        g.drawString(s, x + 2, y + 2);
        g.setColor(c);
        g.drawString(s, x, y);
    }
}
