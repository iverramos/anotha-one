package ui;

import audio.SoundManager;
import combat.Consumable;
import combat.PlayerClass;
import combat.Weapon;
import entities.Player;
import rendering.SpriteManager;
import utilities.Constants;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Combined Merchant Outpost Armory & Apothecary overlay rendered at 960x540 UI resolution:
 * sells Melee Weapons (Slot 1), Ranged/Magic Weapons (Slot 2), Consumables (Slots 3-4),
 * Mercenary-exclusive Coin Pouch expansions, and Stat Upgrades.
 */
public final class WeaponShop {
    private static final Font FONT_HEADER = rendering.FontManager.bold(19f);
    private static final Font FONT_TITLE  = rendering.FontManager.bold(16f);
    private static final Font FONT_DESC   = rendering.FontManager.regular(12f);
    private static final Font FONT_BADGE  = rendering.FontManager.bold(13f);
    private static final Font FONT_INFO   = rendering.FontManager.bold(16f);
    private static final Font FONT_TIP    = rendering.FontManager.regular(13f);

    private static final int VISIBLE_ROWS = 5;

    private enum EntryKind { WEAPON, CONSUMABLE, UPGRADE_HP, UPGRADE_CLASS }

    private static final class ShopEntry {
        final EntryKind kind;
        final Weapon weapon;
        final Consumable consumable;

        ShopEntry(Weapon weapon) {
            this.kind = EntryKind.WEAPON;
            this.weapon = weapon;
            this.consumable = null;
        }

        ShopEntry(Consumable consumable) {
            this.kind = EntryKind.CONSUMABLE;
            this.weapon = null;
            this.consumable = consumable;
        }

        ShopEntry(EntryKind kind) {
            this.kind = kind;
            this.weapon = null;
            this.consumable = null;
        }
    }

    private volatile boolean open;
    private final SpriteManager sprites;
    private final List<ShopEntry> entries = new ArrayList<>();
    private int selectedIndex = 0;
    private int topRow = 0;

    // Merrick narrative dialogue integration (merchant.txt)
    private String merrickLine = "";
    private String lastMerchantEventId = "";
    private int visitCount = 0;
    private int buyIdx = 0;
    private int mercBuyIdx = 0;
    private int soldIdx = 0;
    private int poorIdx = 0;
    private int farewellIdx = 0;
    private boolean initializedForOpen = false;

    public WeaponShop(SpriteManager sprites) {
        this.sprites = sprites;
        for (Weapon w : Weapon.getMerchantWeapons()) {
            entries.add(new ShopEntry(w));
        }
        for (Consumable c : Consumable.values()) {
            entries.add(new ShopEntry(c));
        }
        entries.add(new ShopEntry(EntryKind.UPGRADE_HP));
        entries.add(new ShopEntry(EntryKind.UPGRADE_CLASS));
    }

    public boolean isOpen() { return open; }

    public void setOpen(boolean open) {
        this.open = open;
        if (open) {
            selectedIndex = 0;
            topRow = 0;
            initializedForOpen = false;
        }
    }

    public void openForPlayer(Player player) {
        setOpen(true);
        refreshOpenDialogue(player);
    }

    public String getCurrentMerrickLine() { return merrickLine; }
    public String getLastMerchantEventId() { return lastMerchantEventId; }

    public String closeWithFarewell(Player player) {
        setOpen(false);
        String eventId = "MERCHANT_FAREWELL_00" + ((farewellIdx % 3) + 1);
        farewellIdx++;
        lastMerchantEventId = eventId;
        if (player != null) {
            merrickLine = config.DialogueRegistry.getFirstText(eventId, player.getHeroName(), player.getPlayerClass(),
                    "Safe travels, " + player.getHeroName() + ".");
        }
        return eventId;
    }

    private void refreshOpenDialogue(Player player) {
        if (initializedForOpen || player == null) return;
        initializedForOpen = true;
        String eventId;
        if (visitCount == 0) {
            eventId = "MERCHANT_CLASS_" + player.getPlayerClass().name();
        } else if (visitCount == 1) {
            eventId = "MERCHANT_GREETING_002";
        } else {
            int idx = 3 + ((visitCount - 2) % 3);
            eventId = "MERCHANT_GREETING_00" + idx;
        }
        visitCount++;
        setMerchantDialogue(eventId, player);
    }

    private void setMerchantDialogue(String eventId, Player player) {
        lastMerchantEventId = eventId;
        String hero = (player != null) ? player.getHeroName() : "Vanguard";
        PlayerClass cls = (player != null) ? player.getPlayerClass() : PlayerClass.KNIGHT;
        merrickLine = config.DialogueRegistry.getFirstText(eventId, hero, cls, "Care to browse my wares?");
    }

    private void triggerBuyLine(Player player) {
        if (player != null && player.getPlayerClass() == PlayerClass.MERCENARY) {
            String eventId = "MERCHANT_MERCENARY_BUY_00" + ((mercBuyIdx % 3) + 1);
            mercBuyIdx++;
            setMerchantDialogue(eventId, player);
        } else {
            String eventId = "MERCHANT_BUY_00" + ((buyIdx % 3) + 1);
            buyIdx++;
            setMerchantDialogue(eventId, player);
        }
    }

    private void triggerSoldOutLine(Player player) {
        String eventId = "MERCHANT_SOLD_OUT_00" + ((soldIdx % 3) + 1);
        soldIdx++;
        setMerchantDialogue(eventId, player);
    }

    private void triggerPoorLine(Player player) {
        String eventId = "MERCHANT_POOR_00" + ((poorIdx % 2) + 1);
        poorIdx++;
        setMerchantDialogue(eventId, player);
    }
    public void toggle() { setOpen(!open); }

    public void handleWheel(int delta) {
        if (!open || delta == 0) return;
        int totalRows = (entries.size() + 1) / 2;
        int maxTop = Math.max(0, totalRows - VISIBLE_ROWS);
        topRow = Math.max(0, Math.min(maxTop, topRow + (delta > 0 ? 1 : -1)));
    }

    public void handleInput(boolean upPressed, boolean downPressed, boolean leftPressed, boolean rightPressed,
                            boolean enterPressed, boolean escPressed,
                            int mouseX, int mouseY, boolean mouseClicked, Player player) {
        if (!open) return;

        if (escPressed) {
            setOpen(false);
            SoundManager.play(SoundManager.Sound.UI_CLICK);
            return;
        }

        int totalItems = entries.size();
        int totalRows = (totalItems + 1) / 2;

        if (leftPressed || rightPressed) {
            selectedIndex = (selectedIndex % 2 == 0)
                    ? Math.min(totalItems - 1, selectedIndex + 1)
                    : Math.max(0, selectedIndex - 1);
            SoundManager.play(SoundManager.Sound.UI_CLICK);
        }
        if (upPressed) {
            selectedIndex = (selectedIndex - 2 + totalItems) % totalItems;
            SoundManager.play(SoundManager.Sound.UI_CLICK);
        }
        if (downPressed) {
            selectedIndex = (selectedIndex + 2) % totalItems;
            SoundManager.play(SoundManager.Sound.UI_CLICK);
        }

        int selRow = selectedIndex / 2;
        if (selRow < topRow) topRow = selRow;
        if (selRow >= topRow + VISIBLE_ROWS) topRow = Math.min(Math.max(0, totalRows - VISIBLE_ROWS), selRow - VISIBLE_ROWS + 1);

        if (enterPressed && selectedIndex >= 0 && selectedIndex < totalItems) {
            interactWithEntry(entries.get(selectedIndex), player);
            return;
        }

        int menuW = 860, menuH = 508;
        int menuX = (Constants.UI_W - menuW) / 2;
        int menuY = (Constants.UI_H - menuH) / 2;
        int cardW = 406, cardH = 66;

        int startIdx = topRow * 2;
        int endIdx = Math.min(totalItems, startIdx + VISIBLE_ROWS * 2);
        for (int i = startIdx; i < endIdx; i++) {
            int col = i % 2;
            int visRow = (i / 2) - topRow;
            int cx = menuX + 18 + col * (cardW + 12);
            int cy = menuY + 102 + visRow * (cardH + 10);

            Rectangle cardRect = new Rectangle(cx, cy, cardW, cardH);
            if (cardRect.contains(mouseX, mouseY)) {
                if (selectedIndex != i) {
                    selectedIndex = i;
                }
                if (mouseClicked) {
                    interactWithEntry(entries.get(i), player);
                    return;
                }
            }
        }
    }

    private void interactWithEntry(ShopEntry entry, Player player) {
        refreshOpenDialogue(player);
        if (entry.kind == EntryKind.WEAPON && entry.weapon != null) {
            interactWithWeapon(entry.weapon, player);
        } else if (entry.kind == EntryKind.CONSUMABLE && entry.consumable != null) {
            Consumable c = entry.consumable;
            if (player.getGold() >= c.price) {
                if (player.tryAddConsumable(c)) {
                    player.spendGold(c.price);
                    SoundManager.play(SoundManager.Sound.PURCHASE);
                } else {
                    // Replace slot 3 with purchased consumable if full
                    player.spendGold(c.price);
                    player.swapConsumable(c);
                    SoundManager.play(SoundManager.Sound.PURCHASE);
                }
                triggerBuyLine(player);
            } else {
                triggerPoorLine(player);
                SoundManager.play(SoundManager.Sound.UI_CLICK);
            }
        } else if (entry.kind == EntryKind.UPGRADE_HP) {
            if (!player.canBuyHpUpgrade()) {
                triggerSoldOutLine(player);
                SoundManager.play(SoundManager.Sound.UI_CLICK);
            } else if (player.getGold() >= 45) {
                player.spendGold(45);
                player.increaseMaxHp(30);
                player.recordHpUpgradePurchase();
                SoundManager.play(SoundManager.Sound.PURCHASE);
                triggerBuyLine(player);
            } else {
                triggerPoorLine(player);
                SoundManager.play(SoundManager.Sound.UI_CLICK);
            }
        } else if (entry.kind == EntryKind.UPGRADE_CLASS) {
            if (!player.canBuyClassUpgrade()) {
                triggerSoldOutLine(player);
                SoundManager.play(SoundManager.Sound.UI_CLICK);
            } else if (player.getPlayerClass() == PlayerClass.MERCENARY) {
                if (player.getGold() >= 40) {
                    player.spendGold(40);
                    player.restockAndExpandCoins(4, 1);
                    player.recordClassUpgradePurchase();
                    SoundManager.play(SoundManager.Sound.COIN);
                    triggerBuyLine(player);
                } else {
                    triggerPoorLine(player);
                    SoundManager.play(SoundManager.Sound.UI_CLICK);
                }
            } else {
                if (player.getGold() >= 60) {
                    player.spendGold(60);
                    player.addBonusAttack(5);
                    player.increaseMaxMana(20);
                    player.recordClassUpgradePurchase();
                    SoundManager.play(SoundManager.Sound.PURCHASE);
                    triggerBuyLine(player);
                } else {
                    triggerPoorLine(player);
                    SoundManager.play(SoundManager.Sound.UI_CLICK);
                }
            }
        }
    }

    private void interactWithWeapon(Weapon w, Player player) {
        Weapon melee = player.getMeleeWeapon();
        Weapon ranged = player.getRangedWeapon();
        boolean isEquipped = (melee != null && melee.getId() == w.getId())
                || (ranged != null && ranged.getId() == w.getId());
        if (isEquipped) return;

        if (player.ownsWeapon(w.getId())) {
            player.equipWeapon(copyFreshWeapon(w));
            SoundManager.play(SoundManager.Sound.UI_CLICK);
            triggerBuyLine(player);
        } else if (player.getGold() >= w.getPrice()) {
            player.spendGold(w.getPrice());
            player.unlockWeapon(w.getId());
            player.equipWeapon(copyFreshWeapon(w));
            SoundManager.play(SoundManager.Sound.PURCHASE);
            triggerBuyLine(player);
        } else {
            triggerPoorLine(player);
            SoundManager.play(SoundManager.Sound.UI_CLICK);
        }
    }

    private static Weapon copyFreshWeapon(Weapon template) {
        for (Weapon w : Weapon.getAllWeapons()) {
            if (w.getId() == template.getId()) return w;
        }
        return template;
    }

    public void render(Graphics2D g, Player player) {
        if (!open) return;
        refreshOpenDialogue(player);

        g.setColor(new Color(12, 10, 18, 220));
        g.fillRect(0, 0, Constants.UI_W, Constants.UI_H);

        int menuW = 860, menuH = 508;
        int menuX = (Constants.UI_W - menuW) / 2;
        int menuY = (Constants.UI_H - menuH) / 2;

        GothicUI.drawBeveledPanel(g, menuX, menuY, menuW, menuH, new Color(0x1f1b2b), GothicUI.GOLD_BRIGHT, true);

        g.setFont(FONT_HEADER);
        g.setColor(GothicUI.GOLD_BRIGHT);
        g.drawString("MERRICK'S OUTPOST - ARMORY & APOTHECARY", menuX + 26, menuY + 34);

        int totalRows = (entries.size() + 1) / 2;
        g.setFont(FONT_INFO);
        g.setColor(Color.WHITE);
        String goldStr = "Gold: " + player.getGold() + " G   |   Rows " + (topRow + 1) + "-"
                + Math.min(totalRows, topRow + VISIBLE_ROWS) + "/" + totalRows;
        int gw = g.getFontMetrics().stringWidth(goldStr);
        g.drawString(goldStr, menuX + menuW - gw - 28, menuY + 34);

        GothicUI.drawDividerRule(g, menuX + 18, menuY + 46, menuW - 36);

        // Merrick live dialogue banner
        GothicUI.drawBeveledPanel(g, menuX + 18, menuY + 52, menuW - 36, 40, new Color(0x161321), GothicUI.GOLD_TARNISH, false);
        g.setFont(FONT_BADGE);
        g.setColor(new Color(0xffa63b));
        g.drawString("MERRICK:", menuX + 30, menuY + 76);
        g.setFont(FONT_DESC);
        g.setColor(new Color(0xf0e9dc));
        String quote = (merrickLine == null || merrickLine.isEmpty()) ? "Care to browse my wares?" : merrickLine;
        if (quote.length() > 106) quote = quote.substring(0, 104) + "..";
        g.drawString("\"" + quote + "\"", menuX + 104, menuY + 76);

        BufferedImage[] wImgs = sprites.sprite("weapons");
        BufferedImage[] cImgs = sprites.sprite("consumables");
        int cardW = 406, cardH = 66;
        int startIdx = topRow * 2;
        int endIdx = Math.min(entries.size(), startIdx + VISIBLE_ROWS * 2);

        for (int i = startIdx; i < endIdx; i++) {
            ShopEntry entry = entries.get(i);
            int col = i % 2;
            int visRow = (i / 2) - topRow;
            int cx = menuX + 18 + col * (cardW + 12);
            int cy = menuY + 102 + visRow * (cardH + 10);
            boolean isSelected = (i == selectedIndex);

            if (entry.kind == EntryKind.WEAPON && entry.weapon != null) {
                renderWeaponCard(g, entry.weapon, player, wImgs, cx, cy, cardW, cardH, isSelected);
            } else if (entry.kind == EntryKind.CONSUMABLE && entry.consumable != null) {
                renderConsumableCard(g, entry.consumable, player, cImgs, cx, cy, cardW, cardH, isSelected);
            } else {
                renderUpgradeCard(g, entry.kind, player, cx, cy, cardW, cardH, isSelected);
            }
        }

        g.setFont(FONT_TIP);
        String tip = "[UP/DOWN/WHEEL] Scroll  |  Click or [ENTER] Buy / Swap  |  [ESC] Close";
        int tw = g.getFontMetrics().stringWidth(tip);
        g.setColor(new Color(0xa8b6cc));
        g.drawString(tip, menuX + (menuW - tw) / 2, menuY + menuH - 14);
    }

    private void renderWeaponCard(Graphics2D g, Weapon w, Player player, BufferedImage[] wImgs,
                                  int cx, int cy, int cardW, int cardH, boolean isSelected) {
        Weapon melee = player.getMeleeWeapon();
        Weapon ranged = player.getRangedWeapon();
        boolean isEquipped = (melee != null && melee.getId() == w.getId())
                || (ranged != null && ranged.getId() == w.getId());
        boolean isOwned = player.ownsWeapon(w.getId());
        boolean canAfford = player.getGold() >= w.getPrice();

        Color cardBg = isEquipped ? new Color(0x213242) : (isSelected ? new Color(0x342d47) : new Color(0x181522));
        Color cardTrim = isEquipped ? new Color(0x38d7f2) : (isSelected ? GothicUI.GOLD_BRIGHT : GothicUI.IRON_MID);
        GothicUI.drawBeveledPanel(g, cx, cy, cardW, cardH, cardBg, cardTrim, false);

        GothicUI.drawBeveledSlot(g, cx + 10, cy + 11, 44, isSelected, w.getRarity().color);
        int imgIdx = w.getId() < wImgs.length ? w.getId() : 0;
        g.drawImage(wImgs[imgIdx], cx + 16, cy + 17, 32, 32, null);

        g.setFont(FONT_TITLE);
        g.setColor(w.getRarity().color);
        g.drawString(w.getName(), cx + 64, cy + 22);

        g.setFont(FONT_DESC);
        g.setColor(new Color(0xd0dced));
        String slotTag = (w.getType() == Weapon.Type.MELEE) ? "Slot 1 (Melee)" : "Slot 2 (Ranged)";
        g.drawString("ATK " + w.getBaseDamage() + "  |  " + slotTag, cx + 64, cy + 40);

        g.setColor(new Color(0x98a6c0));
        String desc = w.getDescription();
        if (desc.length() > 38) desc = desc.substring(0, 36) + "..";
        g.drawString(desc, cx + 64, cy + 56);

        drawPriceBadge(g, cx + cardW - 104, cy + (cardH - 30) / 2, isEquipped, isOwned, canAfford, w.getPrice() + " G");
    }

    private void renderConsumableCard(Graphics2D g, Consumable c, Player player, BufferedImage[] cImgs,
                                      int cx, int cy, int cardW, int cardH, boolean isSelected) {
        boolean canAfford = player.getGold() >= c.price;
        GothicUI.drawBeveledPanel(g, cx, cy, cardW, cardH,
                isSelected ? new Color(0x342d47) : new Color(0x181522),
                isSelected ? GothicUI.GOLD_BRIGHT : GothicUI.IRON_MID, false);

        GothicUI.drawBeveledSlot(g, cx + 10, cy + 11, 44, isSelected, c.color);
        int idx = Math.min(cImgs.length - 1, Math.max(0, c.spriteIndex));
        g.drawImage(cImgs[idx], cx + 16, cy + 17, 32, 32, null);

        g.setFont(FONT_TITLE);
        g.setColor(c.color);
        g.drawString(c.displayName, cx + 64, cy + 22);

        g.setFont(FONT_DESC);
        g.setColor(new Color(0xd0dced));
        g.drawString("Consumable  |  Slots 3 & 4", cx + 64, cy + 40);
        g.setColor(new Color(0x98a6c0));
        g.drawString(c.description, cx + 64, cy + 56);

        drawPriceBadge(g, cx + cardW - 104, cy + (cardH - 30) / 2, false, false, canAfford, c.price + " G");
    }

    private void renderUpgradeCard(Graphics2D g, EntryKind kind, Player player,
                                   int cx, int cy, int cardW, int cardH, boolean isSelected) {
        boolean isHp = (kind == EntryKind.UPGRADE_HP);
        boolean isMerc = (player.getPlayerClass() == PlayerClass.MERCENARY);
        int bought = isHp ? player.getHpUpgradesBought() : player.getClassUpgradesBought();
        boolean soldOut = bought >= Player.MAX_STAT_UPGRADES;

        String baseName = isHp ? "Sun-Forged Cuirass" : (isMerc ? "Gilded Sovereign Pouch" : "Aether Kinetic Core");
        String name = baseName + " [" + bought + "/" + Player.MAX_STAT_UPGRADES + "]";
        String desc = soldOut
                ? "Purchase limit reached (" + bought + "/" + Player.MAX_STAT_UPGRADES + ")"
                : (isHp ? "+30 Max HP & Full Heal"
                : (isMerc ? "Restock +4 Coins & +1 Pouch (Mercenary only)" : "+5 Bonus ATK & +20 Max Mana"));
        int price = isHp ? 45 : (isMerc ? 40 : 60);
        boolean canAfford = !soldOut && player.getGold() >= price;

        GothicUI.drawBeveledPanel(g, cx, cy, cardW, cardH,
                soldOut ? new Color(0x14121b) : (isSelected ? new Color(0x342d47) : new Color(0x181522)),
                soldOut ? GothicUI.IRON_DARK : (isSelected ? GothicUI.GOLD_BRIGHT : GothicUI.IRON_MID), false);

        GothicUI.drawBeveledSlot(g, cx + 10, cy + 11, 44, isSelected && !soldOut, soldOut ? null : (isHp ? new Color(0xe33042) : GothicUI.GOLD_BRIGHT));
        g.setColor(soldOut ? new Color(0x4c4a58) : (isHp ? new Color(0xe33042) : new Color(0xfabc2a)));
        g.fillOval(cx + 18, cy + 19, 28, 28);
        g.setFont(FONT_TITLE);
        g.setColor(soldOut ? Color.GRAY : (isHp ? new Color(0xff9aa6) : new Color(0xfabc2a)));
        g.drawString(name, cx + 64, cy + 26);
        g.setFont(FONT_DESC);
        g.setColor(soldOut ? new Color(0x707484) : new Color(0xd0dced));
        g.drawString(desc, cx + 64, cy + 48);

        if (soldOut) {
            int bx = cx + cardW - 104, by = cy + (cardH - 30) / 2;
            g.setColor(new Color(0x25232e));
            g.fillRect(bx, by, 94, 30);
            g.setColor(new Color(0x525060));
            g.drawRect(bx, by, 94, 30);
            g.setFont(FONT_BADGE);
            g.setColor(new Color(0x888696));
            String soldTxt = config.DialogueRegistry.getFirstText("MERCHANT_SOLDOUT",
                    player.getHeroName(), player.getPlayerClass(), "SOLD OUT");
            centerText(g, soldTxt, bx, by, 94, 30);
        } else {
            drawPriceBadge(g, cx + cardW - 104, cy + (cardH - 30) / 2, false, false, canAfford, price + " G");
        }
    }

    private static void drawPriceBadge(Graphics2D g, int bx, int by, boolean equipped, boolean owned, boolean canAfford, String priceText) {
        int badgeW = 94, badgeH = 30;
        if (equipped) {
            g.setColor(new Color(0x0e5a6e));
            g.fillRect(bx, by, badgeW, badgeH);
            g.setColor(new Color(0x38d7f2));
            g.drawRect(bx, by, badgeW, badgeH);
            g.setFont(FONT_BADGE);
            g.setColor(new Color(0x96f2ff));
            centerText(g, "EQUIPPED", bx, by, badgeW, badgeH);
        } else if (owned) {
            g.setColor(new Color(0x1e5e26));
            g.fillRect(bx, by, badgeW, badgeH);
            g.setColor(new Color(0x62db58));
            g.drawRect(bx, by, badgeW, badgeH);
            g.setFont(FONT_BADGE);
            g.setColor(new Color(0xa8ff85));
            centerText(g, "SWAP IN", bx, by, badgeW, badgeH);
        } else {
            g.setColor(canAfford ? new Color(0x523910) : new Color(0x282333));
            g.fillRect(bx, by, badgeW, badgeH);
            g.setColor(canAfford ? new Color(0xfabc2a) : new Color(0x555060));
            g.drawRect(bx, by, badgeW, badgeH);
            g.setFont(FONT_BADGE);
            g.setColor(canAfford ? new Color(0xffea78) : Color.GRAY);
            centerText(g, priceText, bx, by, badgeW, badgeH);
        }
    }

    private static void centerText(Graphics2D g, String text, int x, int y, int w, int h) {
        int tw = g.getFontMetrics().stringWidth(text);
        int th = g.getFontMetrics().getAscent();
        g.drawString(text, x + (w - tw) / 2, y + (h + th) / 2 - 2);
    }
}
