package tools;

import combat.PlayerClass;
import combat.Weapon;
import entities.Enemy;
import entities.Pickup;
import entities.Player;
import rendering.Renderer;
import rendering.SpriteManager;
import ui.HUD;
import ui.PauseMenuOverlay;
import ui.WeaponShop;
import utilities.Constants;
import world.Dungeon;
import world.Room;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;

/**
 * Headless visual verifier across Stages 0..8:
 * captures Stage 0 Eldoria Harbor City, Stage 2 Weeping Woods mushrooms/willows/brambles,
 * Stage 5 pipes & vents, Stage 6 cisterns, Stage 7 Courtyard w/ Angel Statue,
 * Stage 8-1 Continuous Ramp, Stage 8-2..8-3, WeaponShop [3/3] SOLD OUT, and PauseMenuOverlay.
 */
public final class RoomDump {
    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        Path outDir = Path.of(args.length > 0 ? args[0] : ".");
        java.nio.file.Files.createDirectories(outDir);
        SpriteManager sprites = new SpriteManager(Path.of(Constants.ASSET_DIR));

        int[] indices = {0, 0, 1, 2, 3, 4, 6, 11, 16, 21, 26, 31, 36, 37, 38};
        String[] outNames = {
                "stage_0_eldoria_harbor.png",
                "stage_0_eldoria_promenade.png",
                "stage_1_outskirts.png",
                "stage_1_room2_ascent.png",
                "stage_1_room3_gauntlet.png",
                "stage_1_room4_gallery.png",
                "stage_2_weeping_woods.png",
                "stage_3_oakhaven.png",
                "stage_4_caverns.png",
                "stage_5_foundry_pipes.png",
                "stage_6_cisterns.png",
                "stage_7_courtyard.png",
                "stage_8_1_entrance.png",
                "stage_8_2_library.png",
                "stage_8_3_banquet_corridor.png"
        };
        PlayerClass[] classes = {
                PlayerClass.KNIGHT,
                PlayerClass.ROGUE,
                PlayerClass.KNIGHT,
                PlayerClass.RANGER,
                PlayerClass.ROGUE,
                PlayerClass.KNIGHT,
                PlayerClass.RANGER,
                PlayerClass.MERCENARY,
                PlayerClass.SCHOLAR,
                PlayerClass.ROGUE,
                PlayerClass.SCHOLAR,
                PlayerClass.KNIGHT,
                PlayerClass.MERCENARY,
                PlayerClass.RANGER,
                PlayerClass.ROGUE
        };

        for (int k = 0; k < indices.length; k++) {
            int roomIdx = indices[k];
            Renderer r = new Renderer();
            Dungeon d = new Dungeon(sprites, r);
            d.moveToRoom(roomIdx);
            Room room = d.getCurrentRoom();

            // Advance past wave telegraph so enemies appear and vents enter warning state (~1.6s)
            for (int step = 0; step < 82; step++) {
                room.update(0.02);
                for (world.SteamVent v : room.getSteamVents()) v.update(0.02);
            }

            int px;
            if (roomIdx == 0 && k == 0) px = 11 * Constants.TILE;
            else if (roomIdx == 0 && k == 1) px = 34 * Constants.TILE;
            else if (roomIdx == 21) px = 10 * Constants.TILE;
            else if (roomIdx == 26) px = 15 * Constants.TILE;
            else if (roomIdx == 36) px = 42 * Constants.TILE;
            else if (roomIdx == 38) px = 22 * Constants.TILE;
            else px = 18 * Constants.TILE;

            int py = (room.getMap().getRows() - 3) * Constants.TILE - 28;
            if (roomIdx == 26) py = (room.getMap().getRows() - 2) * Constants.TILE - 134; // atop aqueduct
            if (roomIdx == 36) py = 20 * Constants.TILE - 28; // atop Landing 2 of extended Grand Ascending Staircase!

            Player p = new Player(sprites, px, py, "IsoldesBane", classes[k]);
            if (roomIdx == 26) {
                p.inflictScalding(3.4);
            }

            Pickup dropPreview = null;
            if (roomIdx == 21) {
                dropPreview = Pickup.createWeapon(sprites, px + 36, (room.getMap().getRows() - 2) * Constants.TILE - 12, Weapon.createSunBroadsword());
                dropPreview.setOnGround(true);
            }

            for (int t = 0; t < 16; t++) {
                room.update(0.016);
                room.getMap().resolveCollisions(p, 0.016, false, room.getStructurePlatforms(), room.isOutdoor());
                for (Enemy e : room.getEnemies()) {
                    e.setRoomContext(room.getMap(), room.getStructurePlatforms(), room.isOutdoor());
                    e.update(0.016);
                    room.getMap().resolveCollisions(e, 0.016, false, room.getStructurePlatforms(), room.isOutdoor());
                }
            }

            Graphics2D g = r.begin();
            g.setColor(new Color(0x0e1017));
            g.fillRect(0, 0, Constants.UI_W, Constants.UI_H);

            int camX = Math.max(0, Math.min(room.getMap().getPixelWidth() - Constants.VIEW_W, px - 220));
            int camY = (roomIdx == 36)
                    ? Math.max(0, Math.min(room.getMap().getPixelHeight() - Constants.VIEW_H, (int) p.getY() - 260))
                    : Math.max(0, room.getMap().getPixelHeight() - Constants.VIEW_H);
            room.render(g, camX, camY, p.getCenterX(), p.getCenterY());
            for (Enemy e : room.getEnemies()) e.render(g, camX, camY);
            if (dropPreview != null) {
                dropPreview.render(g, camX, camY);
            }
            p.render(g, camX, camY);
            HUD hud = new HUD(sprites);
            hud.render(g, p, d, Constants.UI_W / 2, Constants.UI_H / 2);
            if (dropPreview != null) {
                dropPreview.renderComparisonTooltip(g, camX, camY, p, false);
            }
            r.end();

            BufferedImage out = r.snapshot();
            ImageIO.write(out, "png", outDir.resolve(outNames[k]).toFile());
            System.out.println("Generated " + outNames[k]);

            // Also capture toggled [I] Detailed Weapon Info popup on Stage 5 drop preview
            if (dropPreview != null) {
                Graphics2D gDet = r.begin();
                gDet.setColor(new Color(0x0e1017));
                gDet.fillRect(0, 0, Constants.UI_W, Constants.UI_H);
                room.render(gDet, camX, camY, p.getCenterX(), p.getCenterY());
                for (Enemy e : room.getEnemies()) e.render(gDet, camX, camY);
                dropPreview.render(gDet, camX, camY);
                p.render(gDet, camX, camY);
                hud.render(gDet, p, d, Constants.UI_W / 2, Constants.UI_H / 2);
                dropPreview.renderComparisonTooltip(gDet, camX, camY, p, true);
                r.end();
                ImageIO.write(r.snapshot(), "png", outDir.resolve("weapon_tooltip_detailed.png").toFile());
                System.out.println("Generated weapon_tooltip_detailed.png");
            }
        }

        // Capture WeaponShop with [3/3] SOLD OUT upgrade cards
        {
            Renderer rShop = new Renderer();
            Dungeon dShop = new Dungeon(sprites, rShop);
            dShop.moveToRoom(13); // Merchant sanctuary (Stage 3-3)
            Room shopRoom = dShop.getCurrentRoom();
            shopRoom.update(0.02);
            Player buyer = new Player(sprites, 22 * Constants.TILE, 14 * Constants.TILE, "Vanguard", PlayerClass.KNIGHT);
            buyer.addGold(999);
            WeaponShop shop = new WeaponShop(sprites);
            shop.setOpen(true);
            int upgradeRow = (Weapon.getMerchantWeapons().size() + combat.Consumable.values().length) / 2;
            for (int i = 0; i < upgradeRow; i++) shop.handleInput(false, true, false, false, false, false, 0, 0, false, buyer);
            for (int a = 0; a < 3; a++) shop.handleInput(false, false, false, false, true, false, 0, 0, false, buyer);
            shop.handleInput(false, false, false, true, false, false, 0, 0, false, buyer);
            for (int a = 0; a < 3; a++) shop.handleInput(false, false, false, false, true, false, 0, 0, false, buyer);

            Graphics2D gs = rShop.begin();
            shopRoom.render(gs, 200, 0, buyer.getCenterX(), buyer.getCenterY());
            buyer.render(gs, 200, 0);
            shop.render(gs, buyer);
            rShop.end();
            ImageIO.write(rShop.snapshot(), "png", outDir.resolve("weapon_shop_capped.png").toFile());
            System.out.println("Generated weapon_shop_capped.png");
        }

        // Capture 9-row PauseMenuOverlay check on Stage 1-1 with [TEST] Warp to Stage: Stage 8
        Renderer r = new Renderer();
        Dungeon d = new Dungeon(sprites, r);
        d.moveToRoom(1);
        Room room0 = d.getCurrentRoom();
        for (int step = 0; step < 50; step++) room0.update(0.02);
        room0.getEnemies().clear();
        for (int step = 0; step < 50; step++) room0.update(0.02);
        Player p = new Player(sprites, room0.getMap().getPixelWidth() - 180, 13 * Constants.TILE, "Vanguard", PlayerClass.ROGUE);
        int camX = room0.getMap().getPixelWidth() - Constants.VIEW_W;

        Graphics2D g = r.begin();
        room0.render(g, camX, 0, p.getCenterX(), p.getCenterY());
        p.render(g, camX, 0);
        new HUD(sprites).render(g, p, d, 480, 270);
        PauseMenuOverlay pause = new PauseMenuOverlay();
        pause.open();
        for (int m = 0; m < 6; m++) pause.moveDown(); // index 6 = [TEST] Warp to Stage
        pause.adjustLeft(); // wraps 0 -> 8 (Stage 8 Inner Citadel)
        pause.render(g);
        r.end();
        ImageIO.write(r.snapshot(), "png", outDir.resolve("stage_beacon_pause_check.png").toFile());
        System.out.println("Generated stage_beacon_pause_check.png");

        // Capture PlaytestMenuOverlay ([F1]) & Compact Bottom-Left HUD
        utilities.PlaytestCheats.setGodMode(true);
        utilities.PlaytestCheats.setDamageMode(utilities.PlaytestCheats.DamageMode.BOOST_5X);
        Graphics2D gpt = r.begin();
        room0.render(gpt, camX, 0, p.getCenterX(), p.getCenterY());
        p.render(gpt, camX, 0);
        new HUD(sprites).render(gpt, p, d, 480, 270);
        ui.PlaytestMenuOverlay ptOverlay = new ui.PlaytestMenuOverlay();
        ptOverlay.open();
        ptOverlay.setSpawnCatalogIndex(20); // [M] Moonlight Greatsword
        for (int m = 0; m < 5; m++) ptOverlay.moveDown();
        ptOverlay.render(gpt);
        r.end();
        ImageIO.write(r.snapshot(), "png", outDir.resolve("playtest_cheats_menu.png").toFile());
        System.out.println("Generated playtest_cheats_menu.png");
        utilities.PlaytestCheats.resetAll();
    }
}
