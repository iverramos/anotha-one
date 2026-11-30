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
 * captures Stage 5 pipes & red/white vents + Rogue dual-wield + [E] tooltip,
 * Stage 6 boiling water + Scalding DoT, Stage 7 Sunlit Courtyard, Stage 8-1..8-3,
 * and 9-row PauseMenuOverlay with Developer Skip/Warp options.
 */
public final class RoomDump {
    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        SpriteManager sprites = new SpriteManager(Path.of(Constants.ASSET_DIR));

        int[] indices = {21, 26, 31, 36, 37, 38};
        String[] outNames = {
                "stage_5_foundry_pipes.png",
                "stage_6_cisterns.png",
                "stage_7_courtyard.png",
                "stage_8_1_entrance.png",
                "stage_8_2_library.png",
                "stage_8_3_banquet_corridor.png"
        };
        PlayerClass[] classes = {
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

            int px = (roomIdx == 21) ? 10 * Constants.TILE
                    : (roomIdx == 26 ? 15 * Constants.TILE
                    : (roomIdx == 38 ? 22 * Constants.TILE : 18 * Constants.TILE));
            int py = (room.getMap().getRows() - 3) * Constants.TILE - 28;
            if (roomIdx == 26) py = (room.getMap().getRows() - 2) * Constants.TILE - 134; // atop aqueduct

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
            int camY = Math.max(0, room.getMap().getPixelHeight() - Constants.VIEW_H);
            room.render(g, camX, camY, p.getCenterX(), p.getCenterY());
            for (Enemy e : room.getEnemies()) e.render(g, camX, camY);
            if (dropPreview != null) {
                dropPreview.render(g, camX, camY);
            }
            p.render(g, camX, camY);
            if (dropPreview != null) {
                dropPreview.renderComparisonTooltip(g, camX, camY, p);
            }

            HUD hud = new HUD(sprites);
            hud.render(g, p, d, Constants.UI_W / 2, Constants.UI_H / 2);
            r.end();

            BufferedImage out = r.snapshot();
            ImageIO.write(out, "png", new File(outNames[k]));
            System.out.println("Generated " + outNames[k]);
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
        ImageIO.write(r.snapshot(), "png", new File("stage_beacon_pause_check.png"));
        System.out.println("Generated stage_beacon_pause_check.png");
    }
}
