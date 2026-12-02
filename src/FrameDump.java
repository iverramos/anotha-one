import input.InputHandler;
import rendering.Renderer;
import rendering.SpriteManager;
import ui.IntroCutscenePanel;
import ui.LoadingScreenPanel;
import utilities.Constants;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;

/** Headless verification utility: captures live Game cutscenes + Intro/Loading UI panel snapshots. */
public final class FrameDump {
    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        Path outDir = Path.of(args.length > 0 ? args[0] : ".");
        java.nio.file.Files.createDirectories(outDir);
        Renderer r = new Renderer();
        SpriteManager sm = new SpriteManager(Path.of(Constants.ASSET_DIR));
        Game game = new Game(new InputHandler(), sm, r);
        game.setForegroundActive(true);
        double camX = args.length > 1 ? Double.parseDouble(args[1]) : 0;
        game.setCameraX(camX);
        for (int i = 0; i < 20; i++) game.update(Constants.DT);
        game.render(r.begin());
        r.end();
        ImageIO.write(r.snapshot(), "png", outDir.resolve("frame.png").toFile());

        // Capture Stage 0 Live King Aldric Cutscene (letterbox + zoom + Gothic Framed Portrait + Skip >> [TAB])
        game.warpToStage(0);
        for (int i = 0; i < 42; i++) game.update(0.02);
        game.render(r.begin());
        r.end();
        ImageIO.write(r.snapshot(), "png", outDir.resolve("stage_0_king_cutscene.png").toFile());

        // Capture Debug Telemetry & SlopeRamp/Hitbox Overlay preview on Stage 8-1 Grand Staircase
        utilities.PlaytestCheats.setGodMode(true);
        utilities.PlaytestCheats.setInfiniteResources(true);
        utilities.PlaytestCheats.setDebugOverlay(true);
        game.setFps(60);
        game.warpToStage(8);
        for (int i = 0; i < 6; i++) game.update(0.02);
        game.render(r.begin());
        r.end();
        ImageIO.write(r.snapshot(), "png", outDir.resolve("debug_overlay_preview.png").toFile());
        utilities.PlaytestCheats.resetAll();

        // Capture live Stage 7-5 Post-Boss Dialogue (Aureon Portrait) & Grand Castle Door Cutscene!
        game.warpToStage(7);
        for (int i = 0; i < 4; i++) game.skipCurrentRoom(); // 7-1 -> 7-2 -> 7-3 -> 7-4 -> 7-5
        for (int i = 0; i < 50; i++) game.update(0.02); // advance past wave telegraph so Aureon spawns
        if (game.getDialogueBox().isOpen()) game.getDialogueBox().close();
        if (game.getDungeon().getCurrentRoom().getCourtyardBoss() != null) {
            game.getDungeon().getCurrentRoom().getCourtyardBoss().takeDamage(99999);
            for (int i = 0; i < 36; i++) game.update(0.02);
            game.render(r.begin());
            r.end();
            ImageIO.write(r.snapshot(), "png", outDir.resolve("stage_7_5_boss_dialogue.png").toFile());
        }
        game.triggerStage7DoorCutscenePreview();
        for (int i = 0; i < 18; i++) game.update(0.02);
        game.render(r.begin());
        r.end();
        ImageIO.write(r.snapshot(), "png", outDir.resolve("stage_7_5_door_cutscene.png").toFile());

        // Capture live Stage 8-4 Throne Room Letterbox + Zoom Cutscene (Princess Isolde Gothic Portrait -> Seated Vaelgor)!
        game.warpToStage(8);
        for (int i = 0; i < 3; i++) game.skipCurrentRoom(); // 8-1 -> 8-2 -> 8-3 -> 8-4 (auto-starts Throne Intro Cutscene!)
        for (int i = 0; i < 40; i++) game.update(0.02); // let typewriter & camera zoom frame Princess Isolde cleanly
        game.render(r.begin());
        r.end();
        ImageIO.write(r.snapshot(), "png", outDir.resolve("stage_8_4_throne_cutscene.png").toFile());

        // LoadingScreenPanel & IntroCutscenePanel (Princess Isolde Slide III + Rogue King Hail)
        LoadingScreenPanel lp = new LoadingScreenPanel();
        lp.setSize(Constants.WINDOW_W, Constants.WINDOW_H);
        BufferedImage li = new BufferedImage(Constants.WINDOW_W, Constants.WINDOW_H, BufferedImage.TYPE_INT_RGB);
        Graphics2D lg = li.createGraphics();
        lp.printAll(lg);
        lg.dispose();
        ImageIO.write(li, "png", outDir.resolve("loading_preview.png").toFile());

        IntroCutscenePanel ip = new IntroCutscenePanel();
        ip.setSprites(sm);
        ip.setSize(Constants.WINDOW_W, Constants.WINDOW_H);

        // Lore Slide I (Eldoria Kingdom Gates) & Slide III (Princess Isolde abducted!)
        ip.setPreviewState(IntroCutscenePanel.Phase.LORE_SLIDES, 0, 1.2);
        BufferedImage iLore0 = new BufferedImage(Constants.WINDOW_W, Constants.WINDOW_H, BufferedImage.TYPE_INT_RGB);
        Graphics2D lg0 = iLore0.createGraphics();
        ip.printAll(lg0);
        lg0.dispose();
        ImageIO.write(iLore0, "png", outDir.resolve("intro_lore0_preview.png").toFile());

        ip.setPreviewState(IntroCutscenePanel.Phase.LORE_SLIDES, 2, 1.4);
        BufferedImage iLore = new BufferedImage(Constants.WINDOW_W, Constants.WINDOW_H, BufferedImage.TYPE_INT_RGB);
        Graphics2D lg2 = iLore.createGraphics();
        ip.printAll(lg2);
        lg2.dispose();
        ImageIO.write(iLore, "png", outDir.resolve("intro_lore_preview.png").toFile());

        // Hero Setup screen (War-Table 5 classes + weapons)
        ip.reset(true);
        BufferedImage ii = new BufferedImage(Constants.WINDOW_W, Constants.WINDOW_H, BufferedImage.TYPE_INT_RGB);
        Graphics2D ig = ii.createGraphics();
        ip.printAll(ig);
        ig.dispose();
        ImageIO.write(ii, "png", outDir.resolve("intro_setup_preview.png").toFile());

        // King Aldric Hail cutscene (Citadel Gate + Guards + Bust Portrait)
        ip.setPreviewState(IntroCutscenePanel.Phase.KING_HAIL, 0, 1.2);
        BufferedImage iKing = new BufferedImage(Constants.WINDOW_W, Constants.WINDOW_H, BufferedImage.TYPE_INT_RGB);
        Graphics2D kg = iKing.createGraphics();
        ip.printAll(kg);
        kg.dispose();
        ImageIO.write(iKing, "png", outDir.resolve("intro_king_preview.png").toFile());

        ip.stopTimer();

        System.out.println("wrote frame + cutscenes + intro/loading previews");
        System.exit(0);
    }
}
