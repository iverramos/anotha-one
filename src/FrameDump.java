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
        Renderer r = new Renderer();
        SpriteManager sm = new SpriteManager(Path.of(Constants.ASSET_DIR));
        Game game = new Game(new InputHandler(), sm, r);
        game.setForegroundActive(true);
        double camX = args.length > 1 ? Double.parseDouble(args[1]) : 0;
        game.setCameraX(camX);
        for (int i = 0; i < 20; i++) game.update(Constants.DT);
        game.render(r.begin());
        r.end();
        ImageIO.write(r.snapshot(), "png", new File(args.length > 0 ? args[0] : "frame.png"));

        // Capture live Stage 7-5 Post-Boss Letterbox + Centered Grand Castle Door Cutscene inside GamePanel!
        game.warpToStage(7);
        for (int i = 0; i < 4; i++) game.skipCurrentRoom(); // 7-1 -> 7-2 -> 7-3 -> 7-4 -> 7-5
        for (int i = 0; i < 50; i++) game.update(0.02); // advance past wave telegraph so Aurelius spawns
        game.triggerStage7DoorCutscenePreview();
        for (int i = 0; i < 18; i++) game.update(0.02);
        game.render(r.begin());
        r.end();
        ImageIO.write(r.snapshot(), "png", new File("stage_7_5_door_cutscene.png"));

        // Capture live Stage 8-4 Throne Room Letterbox + Zoom Cutscene (Princess Isolde -> Seated Vaelgor on Throne)!
        game.warpToStage(8);
        for (int i = 0; i < 3; i++) game.skipCurrentRoom(); // 8-1 -> 8-2 -> 8-3 -> 8-4 (auto-starts Throne Intro Cutscene!)
        for (int i = 0; i < 95; i++) game.update(0.02); // let typewriter & camera zoom frame cleanly
        game.render(r.begin());
        r.end();
        ImageIO.write(r.snapshot(), "png", new File("stage_8_4_throne_cutscene.png"));

        // LoadingScreenPanel & IntroCutscenePanel (Princess Isolde Slide III + Rogue King Hail)
        LoadingScreenPanel lp = new LoadingScreenPanel();
        lp.setSize(Constants.WINDOW_W, Constants.WINDOW_H);
        BufferedImage li = new BufferedImage(Constants.WINDOW_W, Constants.WINDOW_H, BufferedImage.TYPE_INT_RGB);
        Graphics2D lg = li.createGraphics();
        lp.printAll(lg);
        lg.dispose();
        ImageIO.write(li, "png", new File("loading_preview.png"));

        IntroCutscenePanel ip = new IntroCutscenePanel();
        ip.setSprites(sm);
        ip.setSize(Constants.WINDOW_W, Constants.WINDOW_H);

        // Lore Slide III (Princess Isolde abducted!)
        ip.setPreviewState(IntroCutscenePanel.Phase.LORE_SLIDES, 2, 1.4);
        BufferedImage iLore = new BufferedImage(Constants.WINDOW_W, Constants.WINDOW_H, BufferedImage.TYPE_INT_RGB);
        Graphics2D lg2 = iLore.createGraphics();
        ip.printAll(lg2);
        lg2.dispose();
        ImageIO.write(iLore, "png", new File("intro_lore_preview.png"));

        // Hero Setup screen (select Rogue = index 3 cleanly by simulating key/state or default card screen)
        ip.reset(true);
        BufferedImage ii = new BufferedImage(Constants.WINDOW_W, Constants.WINDOW_H, BufferedImage.TYPE_INT_RGB);
        Graphics2D ig = ii.createGraphics();
        ip.printAll(ig);
        ig.dispose();
        ImageIO.write(ii, "png", new File("intro_setup_preview.png"));

        // King Aldric Hail cutscene (Princess Isolde lore)
        ip.setPreviewState(IntroCutscenePanel.Phase.KING_HAIL, 0, 1.2);
        BufferedImage iKing = new BufferedImage(Constants.WINDOW_W, Constants.WINDOW_H, BufferedImage.TYPE_INT_RGB);
        Graphics2D kg = iKing.createGraphics();
        ip.printAll(kg);
        kg.dispose();
        ImageIO.write(iKing, "png", new File("intro_king_preview.png"));

        ip.stopTimer();

        System.out.println("wrote frame + cutscenes + intro/loading previews");
        System.exit(0);
    }
}
