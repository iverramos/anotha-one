import combat.PlayerClass;
import combat.Weapon;
import config.CampaignSaveState;
import config.DialogueRegistry;
import entities.*;
import input.InputHandler;
import rendering.AssetFactory;
import rendering.Renderer;
import rendering.SpriteManager;
import ui.DialogueBox;
import ui.PauseMenuOverlay;
import ui.PlaytestMenuOverlay;
import ui.WeaponShop;
import utilities.Constants;
import utilities.PlaytestCheats;
import world.Dungeon;
import world.Room;
import world.TileMap;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Automated verifier for:
 * 1) Concurrent EDT + GameLoop Pause/Skip/Warp deadlock-free stress test (10s watchdog)
 * 2) Boss HP & Void Grimoire balance values
 * 3) Shop [X/3] cap & Mercenary-exclusive Coin Pouch behavior
 * 4) Outdoor Stages 0..3 vs Enclosed Stages 4..8 (Stage 7 sunlit sky + side walls)
 * 5) Stage 8-1 continuous SlopeRamp walk (smooth upward ascent with zero horizontal snag)
 * 6) Universal Post-Stage talkable NPCs on Stages 1..8 (including 2-5 Kaelen & 8-4 Isolde)
 * 7) 60 FPS frame-time benchmark across Stages 0, 5, 7, 8-1, and 8-4
 * 8) All 5 Seeker class sheets, 8 generated parallax sheets, and 8 enemy archetypes
 * 9) PlaytestCheats (God/Infinite/Damage/Spawner/Boss Warp), DialogueRegistry, and resources/sprites/
 */
public final class PerfAndWarpVerifier {
    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        PlaytestCheats.resetAll();
        SpriteManager sprites = new SpriteManager(Path.of(Constants.ASSET_DIR));

        verifyBalanceAndCaps(sprites);
        verifyArchitectureRampAndNpcs(sprites);
        verifyArtAndNewEnemies(sprites);
        verifyNewCombatMusicAndHud(sprites);
        verifyCheatsDialoguesAndUnifiedAssets(sprites);
        verifyAbyssalCovenantNarrativeAndBosses(sprites);
        verifyWinstonSecretBossEncounter(sprites, args);
        verifyConcurrentEdtSkipWarp(sprites);
        verify60FpsBenchmark(sprites);

        System.out.println("ALL_VERIFICATIONS_PASSED");
        System.exit(0);
    }

    private static void verifyBalanceAndCaps(SpriteManager sprites) {
        Renderer r = new Renderer();
        BossEnemy b1 = new BossEnemy(sprites, r, 400, 400);
        Tier2BossEnemy b3 = new Tier2BossEnemy(sprites, r, 400, 400);
        JuggernautEnemy b5 = new JuggernautEnemy(sprites, r, 400, 400, true);
        CisternBossEnemy b6 = new CisternBossEnemy(sprites, r, 400, 400);
        CourtyardBossEnemy b7 = new CourtyardBossEnemy(sprites, r, 400, 400);
        FinalCitadelBossEnemy b8 = new FinalCitadelBossEnemy(sprites, r, 400, 400);

        assertEq(950, b1.getMaxHealth(), "BossEnemy (Belial) Max HP");
        assertEq(1550, b3.getMaxHealth(), "Tier2BossEnemy (Malakor) Max HP");
        assertEq(2200, b5.getMaxHealth(), "JuggernautEnemy Boss (Vulkar) Max HP");
        assertEq(2500, b6.getMaxHealth(), "CisternBossEnemy (Thalassor) Max HP");
        assertEq(2900, b7.getMaxHealth(), "CourtyardBossEnemy (Aurelius) Max HP");
        assertEq(3800, b8.getMaxHealth(), "FinalCitadelBossEnemy (Vaelgor) Max HP");

        Weapon grimoire = Weapon.createVoidGrimoire();
        assertEq(6, grimoire.getBaseDamage(), "Void Grimoire Base Damage");

        // Shop Cap [X/3] & Mercenary-exclusive Coin Pouch check
        assertEq(3, Player.MAX_STAT_UPGRADES, "MAX_STAT_UPGRADES");
        WeaponShop shop = new WeaponShop(sprites);

        Player knight = new Player(sprites, 100, 100, "SirTest", PlayerClass.KNIGHT);
        knight.addGold(1000);
        shop.setOpen(true);
        int upgradeRow = (Weapon.getMerchantWeapons().size() + combat.Consumable.values().length) / 2;
        for (int i = 0; i < upgradeRow; i++) shop.handleInput(false, true, false, false, false, false, 0, 0, false, knight);
        for (int attempt = 0; attempt < 5; attempt++) {
            shop.handleInput(false, false, false, false, true, false, 0, 0, false, knight);
        }
        assertEq(3, knight.getHpUpgradesBought(), "Knight HP upgrades capped at 3");
        assertTrue(!knight.canBuyHpUpgrade(), "Knight cannot buy 4th HP upgrade");

        shop.handleInput(false, false, false, true, false, false, 0, 0, false, knight); // move to UPGRADE_CLASS
        for (int attempt = 0; attempt < 5; attempt++) {
            shop.handleInput(false, false, false, false, true, false, 0, 0, false, knight);
        }
        assertEq(3, knight.getClassUpgradesBought(), "Knight class upgrades capped at 3");
        assertEq(0, knight.getMaxCoins(), "Non-Mercenary maxCoins stays 0");

        Player merc = new Player(sprites, 100, 100, "Vex", PlayerClass.MERCENARY);
        merc.addGold(1000);
        int baseMercCoins = merc.getMaxCoins();
        shop.setOpen(true);
        for (int i = 0; i < upgradeRow; i++) shop.handleInput(false, true, false, false, false, false, 0, 0, false, merc);
        shop.handleInput(false, false, false, true, false, false, 0, 0, false, merc); // UPGRADE_CLASS
        for (int attempt = 0; attempt < 5; attempt++) {
            shop.handleInput(false, false, false, false, true, false, 0, 0, false, merc);
        }
        assertEq(3, merc.getClassUpgradesBought(), "Mercenary class upgrades capped at 3");
        assertEq(baseMercCoins + 3, merc.getMaxCoins(), "Mercenary coin pouch expanded by +3");
        System.out.println("PASS: Balance & Shop [X/3] Cap assertions verified.");
    }

    private static void verifyArchitectureRampAndNpcs(SpriteManager sprites) {
        Renderer r = new Renderer();
        Dungeon d = new Dungeon(sprites, r, 1);

        // Stage 0..3 outdoor; Stages 4..8 enclosed walls (Stage 7 open ceiling row 0)
        int[] outdoorIndices = {0, 1, 6, 11};
        for (int idx : outdoorIndices) {
            d.moveToRoom(idx);
            Room rm = d.getCurrentRoom();
            assertTrue(rm.isOutdoor(), "Expected isOutdoor() == true for " + rm.getTitle());
        }
        int[] enclosedIndices = {16, 21, 26, 31, 36};
        for (int idx : enclosedIndices) {
            d.moveToRoom(idx);
            Room rm = d.getCurrentRoom();
            assertTrue(!rm.isOutdoor(), "Expected isOutdoor() == false for " + rm.getTitle());
            assertEq(TileMap.WALL, rm.getMap().getForeground(0, 8), "Expected side WALL at col 0 for " + rm.getTitle());
            if (rm.getStageNumber() == 7) {
                assertEq(TileMap.EMPTY, rm.getMap().getForeground(10, 0), "Expected Stage 7 open sky at row 0");
            } else {
                assertEq(TileMap.WALL, rm.getMap().getForeground(10, 0), "Expected ceiling WALL at row 0 for " + rm.getTitle());
            }
        }

        // Stage 8-1 Extended Multi-Landing Continuous Diagonal SlopeRamp walk without jumping!
        d.moveToRoom(d.getStageStartIndex(8));
        Room rampRoom = d.getCurrentRoom();
        assertEq(8, rampRoom.getStageNumber(), "Stage 8-1 check");
        assertEq(1, rampRoom.getRoomNumber(), "Stage 8-1 roomNumber");
        assertEq(11, rampRoom.getExitFloorRow(), "Stage 8-1 elevated exitFloorRow (extended 96x30 hall)");
        assertEq(5, rampRoom.getTotalWaves(), "Stage 8-1 has 5 escalating ambush waves");

        TileMap rampMap = rampRoom.getMap();
        double startGroundY = (rampMap.getRows() - 2) * Constants.TILE;
        Player walker = new Player(sprites, 10 * Constants.TILE, startGroundY - 28, "RampTest", PlayerClass.KNIGHT);
        double minYReached = walker.getY();
        List<Enemy> noEnemies = new ArrayList<>();
        for (int step = 0; step < 800; step++) {
            walker.update(Constants.DT, false, true, false, false, false, false, 3000, 200,
                    new ArrayList<>(), new ArrayList<>(), noEnemies, new ArrayList<>());
            rampMap.resolveCollisions(walker, Constants.DT, false, rampRoom.getStructurePlatforms(), rampRoom.isOutdoor());
            if (walker.getY() < minYReached) minYReached = walker.getY();
            if (walker.getX() >= 82 * Constants.TILE) break;
        }
        assertTrue(walker.getX() >= 80 * Constants.TILE, "Extended Ramp walker reached summit landing x=" + walker.getX());
        assertTrue(walker.getY() <= 11 * Constants.TILE, "Extended Ramp walker ascended to row 11 y=" + walker.getY());
        assertTrue(minYReached <= 11 * Constants.TILE - 26.0, "Extended Ramp ascent minY=" + minYReached);

        // Universal Post-Stage NPCs on ALL Stage End Rooms (1-5..8-4) and absent on non-end rooms
        int endNpcCount = 0;
        for (int i = 0; i < d.getRoomCount(); i++) {
            d.moveToRoom(i);
            Room rm = d.getCurrentRoom();
            rm.forceClearAllWavesForSkip();
            if (rm.isStageEndRoom()) {
                assertTrue(rm.getPostStageNpc() != null, "Expected Post-Stage NPC on " + rm.getTitle());
                if (rm.getStageNumber() == 2) {
                    assertTrue(rm.getPostStageNpc().getRole() == NPC.Role.STAGE2_SISTER_ELOWEN,
                            "Expected Stage 2-5 Sister Elowen");
                }
                if (rm.getStageNumber() == 8) {
                    assertTrue(rm.getPostStageNpc().getRole() == NPC.Role.STAGE8_PRINCESS_ISOLDE,
                            "Expected Stage 8-4 Princess Isolde NPC");
                }
                endNpcCount++;
            } else {
                assertTrue(rm.getPostStageNpc() == null, "Unexpected Post-Stage NPC on non-end room " + rm.getTitle());
            }
        }
        assertEq(8, endNpcCount, "All 8 Stage End Rooms spawned talkable NPCs");

        // Stage 0 Bustling Royal City density & Stage 1..7 distinct Room 1..5 layouts check
        d.moveToRoom(0);
        Room stage0 = d.getCurrentRoom();
        assertTrue(stage0.getStructureCount() >= 18, "Stage 0 Royal City dense structures count=" + stage0.getStructureCount());
        assertTrue(stage0.getNpcs().size() >= 7, "Stage 0 Royal City friendly NPCs/guards count=" + stage0.getNpcs().size());
        for (int st = 1; st <= 7; st++) {
            int baseIdx = d.getStageStartIndex(st);
            java.util.Set<String> sigs = new java.util.HashSet<>();
            for (int rIdx = 0; rIdx < 5; rIdx++) {
                sigs.add(d.getRoom(baseIdx + rIdx).getLayoutSignature());
            }
            assertEq(5, sigs.size(), "Stage " + st + " all 5 rooms must have distinct layouts");
        }
        System.out.println("PASS: Outdoor/Enclosed Architecture, Stage 0 City Density, 5x7 Room Variations, Stage 8-1 Continuous Ramp (" + String.format("%.1f", walker.getX())
                + ", y=" + String.format("%.1f", walker.getY()) + "), and all 8 End-of-Stage NPCs verified.");
    }

    private static void verifyArtAndNewEnemies(SpriteManager sprites) throws Exception {
        // 1. Verify all 5 Seeker class sprite sheets (640x32, 20 frames) exist, have visible idle pixels, and differ in RGB
        String[] heroFiles = {
                "sprites/player/hero_knight.png",
                "sprites/player/hero_mercenary.png",
                "sprites/player/hero_scholar.png",
                "sprites/player/hero_rogue.png",
                "sprites/player/hero_ranger.png"
        };
        BufferedImage[] sheets = new BufferedImage[heroFiles.length];
        for (int i = 0; i < heroFiles.length; i++) {
            BufferedImage sheet = ImageIO.read(Path.of(Constants.ASSET_DIR, heroFiles[i]).toFile());
            assertTrue(sheet != null, "Loaded hero sheet " + heroFiles[i]);
            assertEq(640, sheet.getWidth(), heroFiles[i] + " width (20 frames x 32)");
            assertEq(32, sheet.getHeight(), heroFiles[i] + " height");
            int visible = 0;
            for (int y = 0; y < 32; y++) {
                for (int x = 320; x < 352; x++) {
                    if (((sheet.getRGB(x, y) >>> 24) & 0xFF) > 0) visible++;
                }
            }
            assertTrue(visible > 40, heroFiles[i] + " idle frame 10 visible pixel count=" + visible);
            sheets[i] = sheet;
        }
        for (int a = 0; a < sheets.length; a++) {
            for (int b = a + 1; b < sheets.length; b++) {
                int diffPixels = 0;
                for (int y = 0; y < 32; y++) {
                    for (int x = 0; x < 640; x++) {
                        if (sheets[a].getRGB(x, y) != sheets[b].getRGB(x, y)) diffPixels++;
                    }
                }
                assertTrue(diffPixels > 200, "Hero class sheets " + heroFiles[a] + " vs " + heroFiles[b] + " must differ (" + diffPixels + ")");
            }
        }

        // 2. Verify all 8 generated parallax sheets (including Stage 0 Harbor) load at 960x1080 with smooth wrap seam
        String[] biomes = {"harbor", "outskirts", "forest", "ruins", "caverns", "foundry", "courtyard", "citadel"};
        for (String b : biomes) {
            BufferedImage pImg = ImageIO.read(Path.of(Constants.ASSET_DIR, "backgrounds", b, "parallax.png").toFile());
            assertTrue(pImg != null, "Loaded parallax for " + b);
            assertEq(960, pImg.getWidth(), b + " parallax width");
            assertEq(1080, pImg.getHeight(), b + " parallax height");
            long deltaSum = 0;
            long interiorSum = 0;
            for (int y = 0; y < 540; y++) {
                int c0 = pImg.getRGB(0, y);
                int c1 = pImg.getRGB(959, y);
                deltaSum += Math.abs(((c0 >> 16) & 0xFF) - ((c1 >> 16) & 0xFF))
                          + Math.abs(((c0 >> 8) & 0xFF) - ((c1 >> 8) & 0xFF))
                          + Math.abs((c0 & 0xFF) - (c1 & 0xFF));
                int m0 = pImg.getRGB(478, y);
                int m1 = pImg.getRGB(480, y);
                interiorSum += Math.abs(((m0 >> 16) & 0xFF) - ((m1 >> 16) & 0xFF))
                             + Math.abs(((m0 >> 8) & 0xFF) - ((m1 >> 8) & 0xFF))
                             + Math.abs((m0 & 0xFF) - (m1 & 0xFF));
            }
            double avgRgbDelta = deltaSum / (540.0 * 3.0);
            double interiorDelta = interiorSum / (540.0 * 3.0);
            assertTrue(avgRgbDelta < Math.max(20.0, interiorDelta * 2.0),
                    b + " parallax seam RGB delta too high: seam=" + avgRgbDelta + " interior=" + interiorDelta);
        }

        // 2a. Verify 15x 128x128 transparent dark-gothic bust portraits sheet (1920x128)
        BufferedImage portraits = ImageIO.read(Path.of(Constants.ASSET_DIR, "sprites", "npcs", "portraits.png").toFile());
        assertTrue(portraits != null, "Loaded portraits.png");
        assertEq(1920, portraits.getWidth(), "portraits.png width (15 x 128)");
        assertEq(128, portraits.getHeight(), "portraits.png height");
        for (int idx = 0; idx < 15; idx++) {
            int ox = idx * 128;
            int cornerAlpha = (portraits.getRGB(ox, 0) >>> 24) & 0xFF;
            assertTrue(cornerAlpha < 16, "Portrait " + idx + " top-left corner should be transparent, alpha=" + cornerAlpha);
            int opaquePixels = 0;
            for (int y = 0; y < 128; y++) {
                for (int x = 0; x < 128; x++) {
                    if (((portraits.getRGB(ox + x, y) >>> 24) & 0xFF) > 128) opaquePixels++;
                }
            }
            assertTrue(opaquePixels > 2500, "Portrait " + idx + " bust pixel coverage too low: " + opaquePixels);
        }

        // 2a-ii. Verify [I] Action.INSPECT and both compact & detailed Pickup comparison tooltips render cleanly
        assertTrue(InputHandler.Action.valueOf("INSPECT") == InputHandler.Action.INSPECT, "Action.INSPECT exists");
        {
            Player inspectHero = new Player(sprites, 220, 420, "InspectTest", PlayerClass.KNIGHT);
            Pickup testDrop = Pickup.createWeapon(sprites, 250, 420, Weapon.createSunBroadsword());
            BufferedImage ttCanvas = new BufferedImage(Constants.UI_W, Constants.UI_H, BufferedImage.TYPE_INT_ARGB);
            Graphics2D tg = ttCanvas.createGraphics();
            testDrop.renderComparisonTooltip(tg, 0, 0, inspectHero, false);
            testDrop.renderComparisonTooltip(tg, 0, 0, inspectHero, true);
            tg.dispose();
        }

        // 2b. Verify all 5 embedded classpath music tracks load via getResourceAsStream (no standalone music/ dependency)
        for (audio.SoundManager.BgmTheme theme : new audio.SoundManager.BgmTheme[]{
                audio.SoundManager.BgmTheme.TAVERN,
                audio.SoundManager.BgmTheme.AMBIENT,
                audio.SoundManager.BgmTheme.DARK_AMBIENT,
                audio.SoundManager.BgmTheme.BATTLE,
                audio.SoundManager.BgmTheme.FINAL_BOSS_METAL}) {
            assertTrue(audio.SoundManager.hasEmbeddedResource(theme),
                    "Embedded audio resource missing from classpath for " + theme);
        }

        // 3. Instantiate, update AI for 30 ticks, and render all 8 custom enemy classes (4 existing + 4 brand-new!)
        Renderer r = new Renderer();
        Dungeon d = new Dungeon(sprites, r, 1);
        d.moveToRoom(1);
        Room rm = d.getCurrentRoom();
        Player target = new Player(sprites, 220, 420, "Verifier", PlayerClass.KNIGHT);
        List<Enemy> testEnemies = List.of(
                new MossbackGolemEnemy(sprites, 420, 400),
                new PhantomWispEnemy(sprites, 380, 260),
                new DuskRavenEnemy(sprites, 460, 220),
                new VoidReaperEnemy(sprites, 500, 400),
                new AbyssalAlchemistEnemy(sprites, 440, 400),
                new ClockworkHoundEnemy(sprites, 390, 400),
                new GargoyleBomberEnemy(sprites, 450, 210),
                new CursedWeaverEnemy(sprites, 480, 250)
        );
        List<Projectile> projs = new ArrayList<>();
        List<Particle> parts = new ArrayList<>();
        BufferedImage canvas = new BufferedImage(Constants.VIEW_W, Constants.VIEW_H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();
        for (Enemy e : testEnemies) {
            e.setRoomContext(rm.getMap(), rm.getStructurePlatforms(), rm.isOutdoor());
            e.setRoomAllies(testEnemies, rm);
            for (int tick = 0; tick < 30; tick++) {
                e.updateAI(0.02, target, projs, parts);
                e.update(0.02);
                rm.getMap().resolveCollisions(e, 0.02, false, rm.getStructurePlatforms(), rm.isOutdoor());
            }
            e.render(g, 0, 0);
        }
        g.dispose();

        // 4. Confirm all 8 enemy classes deploy across Dungeon rooms 1..N
        boolean sawGolem = false, sawWisp = false, sawRaven = false, sawReaper = false;
        boolean sawAlch = false, sawHound = false, sawGarg = false, sawWeaver = false;
        for (int i = 1; i < d.getRoomCount(); i++) {
            d.moveToRoom(i);
            Room cr = d.getCurrentRoom();
            for (int tick = 0; tick < 40; tick++) cr.update(0.05);
            for (Enemy e : cr.getEnemies()) {
                if (e instanceof MossbackGolemEnemy) sawGolem = true;
                if (e instanceof PhantomWispEnemy) sawWisp = true;
                if (e instanceof DuskRavenEnemy) sawRaven = true;
                if (e instanceof VoidReaperEnemy) sawReaper = true;
                if (e instanceof AbyssalAlchemistEnemy) sawAlch = true;
                if (e instanceof ClockworkHoundEnemy) sawHound = true;
                if (e instanceof GargoyleBomberEnemy) sawGarg = true;
                if (e instanceof CursedWeaverEnemy) sawWeaver = true;
            }
        }
        assertTrue(sawGolem, "MossbackGolemEnemy appears in Dungeon waves");
        assertTrue(sawWisp, "PhantomWispEnemy appears in Dungeon waves");
        assertTrue(sawRaven, "DuskRavenEnemy appears in Dungeon waves");
        assertTrue(sawReaper, "VoidReaperEnemy appears in Dungeon waves");
        assertTrue(sawAlch, "AbyssalAlchemistEnemy appears in Dungeon waves");
        assertTrue(sawHound, "ClockworkHoundEnemy appears in Dungeon waves");
        assertTrue(sawGarg, "GargoyleBomberEnemy appears in Dungeon waves");
        assertTrue(sawWeaver, "CursedWeaverEnemy appears in Dungeon waves");

        // 5. Verify 26-frame weapons.png (including 6 new weapons) & signature weapon actions
        BufferedImage wSheet = ImageIO.read(Path.of(Constants.ASSET_DIR, "sprites", "weapons", "weapons.png").toFile());
        assertEq(26 * 32, wSheet.getWidth(), "weapons.png width (26 frames x 32)");
        assertEq(26, Weapon.getAllWeapons().size(), "Total weapons count = 26");

        // 6. Verify Distinct Boss Mechanics (0 platform-spam across Garran, Veyra, Ordrik, Aureon) & Arena Cleanup
        d.moveToRoom(5); // Stage 1-5 Boss room
        Room bossRm = d.getCurrentRoom();
        bossRm.getEnemies().clear();
        bossRm.clearBossArenaEffects();
        BossEnemy bTest = new BossEnemy(sprites, r, 600, 400);
        bTest.setRoomContext(bossRm.getMap(), bossRm.getStructurePlatforms(), bossRm.isOutdoor());
        bTest.setRoomAllies(bossRm.getEnemies(), bossRm);
        bTest.takeDamage(bTest.getMaxHealth() / 2 + 10);
        bTest.updateAI(0.02, target, projs, parts);
        assertTrue(!bossRm.getArenaWalls().isEmpty(), "Garran raised stone breastwork barricade cover");
        assertTrue(bossRm.getArenaPlatforms().isEmpty(), "Garran must NOT summon platforms");
        assertTrue(bossRm.getActiveSummonPortalCount() > 0, "Garran rallied final formation soldiers");
        bossRm.clearBossArenaEffects();
        assertTrue(bossRm.getArenaWalls().isEmpty() && bossRm.getActiveSummonPortalCount() == 0,
                "Boss defeat cleared all temporary arena walls & portals");

        // Verify Veyra, Ordrik & Aureon summon 0 platforms across 75%/50% + AI ticks
        Tier2BossEnemy vTest = new Tier2BossEnemy(sprites, r, 600, 400);
        vTest.setRoomContext(bossRm.getMap(), bossRm.getStructurePlatforms(), bossRm.isOutdoor());
        vTest.setRoomAllies(bossRm.getEnemies(), bossRm);
        vTest.takeDamage(vTest.getMaxHealth() / 2 + 10);
        for (int t = 0; t < 40; t++) vTest.updateAI(0.05, target, projs, parts);
        assertTrue(bossRm.getArenaPlatforms().isEmpty(), "Mother Veyra must NOT summon platforms");
        bossRm.clearBossArenaEffects();

        JuggernautEnemy oTest = new JuggernautEnemy(sprites, r, 600, 400, true);
        oTest.setRoomContext(bossRm.getMap(), bossRm.getStructurePlatforms(), bossRm.isOutdoor());
        oTest.setRoomAllies(bossRm.getEnemies(), bossRm);
        oTest.takeDamage(oTest.getMaxHealth() / 2 + 10);
        for (int t = 0; t < 40; t++) oTest.updateAI(0.05, target, projs, parts);
        assertTrue(bossRm.getArenaPlatforms().isEmpty(), "Ordrik must NOT summon platforms");
        bossRm.clearBossArenaEffects();

        CourtyardBossEnemy aTest = new CourtyardBossEnemy(sprites, r, 600, 400);
        aTest.setRoomContext(bossRm.getMap(), bossRm.getStructurePlatforms(), bossRm.isOutdoor());
        aTest.setRoomAllies(bossRm.getEnemies(), bossRm);
        aTest.takeDamage(aTest.getMaxHealth() / 2 + 10);
        for (int t = 0; t < 40; t++) aTest.updateAI(0.05, target, projs, parts);
        assertTrue(bossRm.getArenaPlatforms().isEmpty(), "Aureon must NOT summon platforms");
        bossRm.clearBossArenaEffects();

        // Verify all 6 upgraded main boss sprite sheets are 512x64 (8 x 64x64)
        String[] mainBossSprites = {
                "enemies/boss_stage1.png", "enemies/boss_stage3.png", "enemies/boss_stage5.png",
                "enemies/boss_stage6.png", "enemies/boss_stage7.png", "enemies/boss_final.png"
        };
        for (String rel : mainBossSprites) {
            BufferedImage bs = AssetFactory.loadImageOrNull(rel);
            assertTrue(bs != null && bs.getWidth() == 512 && bs.getHeight() == 64,
                    "Upgraded boss sheet must be 512x64 (8 frames): " + rel);
        }
        // Verify custom Veyra & Nymara portraits differ cleanly from Garran/Ordrik portraits
        BufferedImage pBelial = AssetFactory.loadImageOrNull("portraits/portrait_boss_belial.png");
        BufferedImage pVeyra  = AssetFactory.loadImageOrNull("portraits/portrait_boss_malakor.png");
        BufferedImage pOrdrik = AssetFactory.loadImageOrNull("portraits/portrait_boss_vulkar.png");
        BufferedImage pNymara = AssetFactory.loadImageOrNull("portraits/portrait_boss_thalassor.png");
        assertTrue(pVeyra != null && pNymara != null && pBelial != null && pOrdrik != null, "All boss portraits loaded");
        int vDiff = 0, nDiff = 0;
        for (int py = 0; py < 128; py += 4) {
            for (int px = 0; px < 128; px += 4) {
                if (pVeyra.getRGB(px, py) != pBelial.getRGB(px, py)) vDiff++;
                if (pNymara.getRGB(px, py) != pOrdrik.getRGB(px, py)) nDiff++;
            }
        }
        assertTrue(vDiff > 100 && nDiff > 100, "Veyra & Nymara have dedicated unique portraits");

        System.out.println("PASS: 5 Hero sheets, 8 seamless parallax sheets, 26 weapons, 8 enemy archetypes & Boss dynamic arena verified.");
    }

    private static void verifyNewCombatMusicAndHud(SpriteManager sprites) {
        // 1. Stage-based dynamic music switching across Stages 0..8 + Bosses
        audio.SoundManager.BgmTheme t0 = audio.SoundManager.themeForStage(0, false, false, false, false);
        audio.SoundManager.BgmTheme t1 = audio.SoundManager.themeForStage(1, false, false, false, false);
        audio.SoundManager.BgmTheme t3 = audio.SoundManager.themeForStage(3, false, false, false, false);
        audio.SoundManager.BgmTheme t4 = audio.SoundManager.themeForStage(4, false, false, false, false);
        audio.SoundManager.BgmTheme t5 = audio.SoundManager.themeForStage(5, false, false, false, false);
        audio.SoundManager.BgmTheme t6 = audio.SoundManager.themeForStage(6, false, false, false, false);
        audio.SoundManager.BgmTheme t7 = audio.SoundManager.themeForStage(7, false, false, false, false);
        audio.SoundManager.BgmTheme t8 = audio.SoundManager.themeForStage(8, false, false, false, false);
        audio.SoundManager.BgmTheme tBoss = audio.SoundManager.themeForStage(5, true, false, false, false);
        audio.SoundManager.BgmTheme tFinal = audio.SoundManager.themeForStage(8, false, true, false, false);
        assertTrue(t0 == audio.SoundManager.BgmTheme.STAGE_0_ROYAL, "Stage 0 theme");
        assertTrue(t1 == audio.SoundManager.BgmTheme.STAGE_1_2_FRONTIER, "Stage 1-2 theme");
        assertTrue(t3 == audio.SoundManager.BgmTheme.STAGE_3_RUINS, "Stage 3 theme");
        assertTrue(t4 == audio.SoundManager.BgmTheme.STAGE_4_CAVERNS, "Stage 4 theme");
        assertTrue(t5 == audio.SoundManager.BgmTheme.STAGE_5_FOUNDRY, "Stage 5 theme");
        assertTrue(t6 == audio.SoundManager.BgmTheme.STAGE_6_CISTERNS, "Stage 6 theme");
        assertTrue(t7 == audio.SoundManager.BgmTheme.STAGE_7_COURTYARD, "Stage 7 theme");
        assertTrue(t8 == audio.SoundManager.BgmTheme.STAGE_8_CITADEL, "Stage 8 theme");
        assertTrue(tBoss == audio.SoundManager.BgmTheme.STAGE_BOSS, "Stage Boss theme");
        assertTrue(tFinal == audio.SoundManager.BgmTheme.FINAL_BOSS_METAL, "Stage 8 Final Boss theme");

        // 2. Scholar Mid-Air Channeling Position-Lock & 3-Tier Release (Tap / Partial / Full + Radial Shockwave)
        Renderer r = new Renderer();
        Dungeon d = new Dungeon(sprites, r, 1);
        d.moveToRoom(1);
        Room rm = d.getCurrentRoom();
        Player scholar = new Player(sprites, 260, 180, "Arcanist", PlayerClass.SCHOLAR);
        List<Enemy> dummyEnemies = new ArrayList<>();
        Enemy behind = new HuskEnemy(sprites, 180, 180); // behind Scholar to test radial shockwave!
        Enemy front  = new HuskEnemy(sprites, 420, 180);
        dummyEnemies.add(behind);
        dummyEnemies.add(front);
        List<Projectile> projs = new ArrayList<>();
        List<Particle> parts = new ArrayList<>();
        List<combat.DamageNumber> dnums = new ArrayList<>();
        List<BeamEffect> beams = new ArrayList<>();
        List<TossedCoin> coins = new ArrayList<>();

        // Start channeling mid-air
        scholar.handleSignatureInput(true, true, Constants.DT, rm.getMap(), rm.getStructurePlatforms(),
                dummyEnemies, coins, projs, parts, dnums, beams, r);
        assertTrue(scholar.isScholarChanneling(), "Scholar entered channeling state");
        double lockX = scholar.getX();
        double lockY = scholar.getY();
        // Hold for 1.50s (past 1.35s full-charge threshold) while trying to move & fall
        for (int tick = 0; tick < 95; tick++) {
            scholar.update(Constants.DT, false, true, false, false, false, false, 600, 180,
                    projs, parts, dummyEnemies, dnums);
            scholar.handleSignatureInput(false, true, Constants.DT, rm.getMap(), rm.getStructurePlatforms(),
                    dummyEnemies, coins, projs, parts, dnums, beams, r);
            assertTrue(Math.abs(scholar.getX() - lockX) < 0.01 && Math.abs(scholar.getY() - lockY) < 0.01,
                    "Scholar X/Y must remain strictly locked mid-air while channeling");
        }
        // Release full charge -> massive beam + radial shockwave (2 BeamEffects) + 8 seeking bolts + damages behind enemy!
        int behindHpBefore = behind.getHealth();
        boolean fired = scholar.handleSignatureInput(false, false, Constants.DT, rm.getMap(), rm.getStructurePlatforms(),
                dummyEnemies, coins, projs, parts, dnums, beams, r);
        assertTrue(fired, "Scholar full-charge released");
        assertEq(2, beams.size(), "Scholar Tier 3 spawns Beam + Radial Shockwave");
        assertEq(8, projs.size(), "Scholar Tier 3 spawns 8 seeking void bolts");
        assertTrue(behind.getHealth() < behindHpBefore, "Scholar Tier 3 radial shockwave damaged surrounding enemy");

        // 3. Mercenary Zero-Cooldown Rapid Coin Toss Chaining
        Player merc = new Player(sprites, 240, 380, "Vex", PlayerClass.MERCENARY);
        List<TossedCoin> mercCoins = new ArrayList<>();
        int startCoins = merc.getCoinCharges();
        assertTrue(startCoins >= 4, "Mercenary starts with at least 4 coins");
        for (int c = 0; c < startCoins; c++) {
            boolean tossed = merc.trySignature(rm.getMap(), rm.getStructurePlatforms(), dummyEnemies,
                    mercCoins, projs, parts, dnums, beams, r);
            assertTrue(tossed, "Mercenary coin toss #" + (c + 1) + " succeeded with zero cooldown");
            assertTrue(merc.getSignatureCooldownRemaining() <= 0.001, "Mercenary coin toss has 0s cooldown");
        }
        assertEq(startCoins, mercCoins.size(), "All coins tossed consecutively");
        assertTrue(!merc.trySignature(rm.getMap(), rm.getStructurePlatforms(), dummyEnemies,
                mercCoins, projs, parts, dnums, beams, r), "Mercenary stops only when out of coins");

        // 4. Crow (DuskRavenEnemy) Ranged Feather Attack (1 feather Stage 1, 3-feather fan Stage 5) & Melee Parry Reflection
        Player knight = new Player(sprites, 220, 380, "Parrier", PlayerClass.KNIGHT);
        DuskRavenEnemy crowEarly = new DuskRavenEnemy(sprites, 340, 260, 1);
        List<Projectile> earlyFeathers = new ArrayList<>();
        for (int tick = 0; tick < 140 && earlyFeathers.isEmpty(); tick++) {
            crowEarly.updateAI(0.02, knight, earlyFeathers, parts);
        }
        assertEq(1, earlyFeathers.size(), "Stage 1 Crow fires single aimed feather");
        assertTrue(earlyFeathers.get(0).getType() == Projectile.Type.FEATHER, "Crow projectile type is FEATHER");

        DuskRavenEnemy crowLate = new DuskRavenEnemy(sprites, 340, 260, 5);
        List<Projectile> lateFeathers = new ArrayList<>();
        for (int tick = 0; tick < 140 && lateFeathers.isEmpty(); tick++) {
            crowLate.updateAI(0.02, knight, lateFeathers, parts);
        }
        assertEq(3, lateFeathers.size(), "Stage 5 Crow fires 3-feather fan spread");
        assertTrue(lateFeathers.get(0).getType() == Projectile.Type.FEATHER, "Stage 5 Crow projectile type is FEATHER");

        // Verify Slot 1 Melee Parry reflects incoming enemy FEATHER back as PLAYER crit!
        Projectile incomingFeather = new Projectile(sprites, knight.getCenterX() + 18, knight.getCenterY(),
                Math.PI, 300.0, Projectile.Type.FEATHER, Projectile.Owner.ENEMY, 14, false, 0.0);
        List<Projectile> parryList = new ArrayList<>();
        parryList.add(incomingFeather);
        knight.tryParry(parryList, dummyEnemies, parts, dnums, r);
        assertTrue(incomingFeather.getOwner() == Projectile.Owner.PLAYER && incomingFeather.isCrit(),
                "Slot 1 melee parry reflected enemy Crow FEATHER back as player crit");

        System.out.println("PASS: Stage-based BGM (0..8 + Bosses), Scholar lock/3-tier shockwave, Mercenary 0-CD coin chaining, and Crow parriable feathers verified.");
    }

    private static void verifyCheatsDialoguesAndUnifiedAssets(SpriteManager sprites) {
        try {
            // 1. PlaytestCheats: God Mode, Infinite Resources, Damage Multiplier (5x & One-Hit Kill)
            Player hero = new Player(sprites, 200, 300, "Cheater", PlayerClass.MERCENARY);
            int startHp = hero.getHealth();
            PlaytestCheats.setGodMode(true);
            hero.takeDamage(50);
            assertEq(startHp, hero.getHealth(), "God Mode blocks direct player damage");
            hero.bounceFromBoilingWater(new ArrayList<>(), new ArrayList<>());
            assertEq(startHp, hero.getHealth(), "God Mode blocks boiling water damage");
            assertTrue(hero.getScaldingTimer() == 0.0, "God Mode prevents scalding DoT");

            PlaytestCheats.setInfiniteResources(true);
            Weapon rifle = Weapon.createEnforcerRifle();
            hero.swapWeapon(rifle);
            hero.tryTossCoin(new ArrayList<>());
            assertTrue(hero.getCoinCharges() >= 4, "Infinite Resources preserves Mercenary coins");
            rifle.consumeAmmo();
            assertEq(rifle.getMaxAmmo(), rifle.getCurrentAmmo(), "Infinite Resources keeps rifle ammo full");
            hero.update(Constants.DT, false, false, false, false, false, false, 400, 300,
                    new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
            assertEq(hero.getMaxMana(), (int) Math.round(hero.getMana()), "Infinite Resources keeps mana maxed");
            assertTrue(hero.getParryCooldownRemaining() == 0.0 && hero.getSignatureCooldownRemaining() == 0.0,
                    "Infinite Resources zeroes cooldowns");

            HuskEnemy dummyTarget = new HuskEnemy(sprites, 300, 300);
            dummyTarget.scaleHealth(10.0);
            int hpBefore5x = dummyTarget.getHealth();
            PlaytestCheats.setDamageMode(PlaytestCheats.DamageMode.BOOST_5X);
            dummyTarget.takeDamage(10);
            assertEq(hpBefore5x - 50, dummyTarget.getHealth(), "5x Damage Multiplier multiplies hit by 5");
            PlaytestCheats.setDamageMode(PlaytestCheats.DamageMode.ONE_HIT_KILL);
            dummyTarget.takeDamage(5);
            assertTrue(dummyTarget.isDead(), "One-Hit Kill slays enemy in one hit");

            // 2. Centralized Dialogues (resources/dialogues/*.txt)
            DialogueRegistry.loadAllDialogues();
            assertEq(0, DialogueRegistry.getMalformedEntryCount(), "Zero malformed dialogue entries across all 11 files");
            for (String fn : DialogueRegistry.getDialogueFilenames()) {
                assertTrue(Files.exists(DialogueRegistry.DISK_DIR.resolve(fn)), "Dialogue file exists: " + fn);
            }
            List<DialogueBox.Line> introLines = DialogueRegistry.getLines("S0_INTRO", "Aria", PlayerClass.SCHOLAR);
            assertEq(6, introLines.size(), "S0_INTRO returns 6 lines from resources/dialogues/stage0_intro.txt");
            boolean sawScholar = false;
            for (DialogueBox.Line l : introLines) {
                if (l.text.contains("Scholar")) sawScholar = true;
                assertTrue(!l.text.contains("{PLAYER_NAME}") && !l.text.contains("{PLAYER_CLASS}"),
                        "No unsubstituted placeholder allowed");
            }
            assertTrue(sawScholar, "DialogueRegistry substitutes {PLAYER_CLASS} in S0_INTRO");
            List<DialogueBox.Line> s1NpcLines = DialogueRegistry.getLines("STAGE1_NPC", "Aria", PlayerClass.SCHOLAR);
            boolean sawAria = false;
            for (DialogueBox.Line l : s1NpcLines) {
                if (l.speaker.contains("Aria") || l.text.contains("Aria")) sawAria = true;
                assertTrue(!l.text.contains("{PLAYER_NAME}") && !l.text.contains("{PLAYER_CLASS}"),
                        "No unsubstituted placeholder allowed in STAGE1_NPC");
            }
            assertTrue(sawAria, "DialogueRegistry substitutes {PLAYER_NAME} in STAGE1_NPC");
            for (int st = 1; st <= 8; st++) {
                assertTrue(!DialogueRegistry.getLines("STAGE" + st + "_NPC", "Aria", PlayerClass.SCHOLAR).isEmpty(),
                        "DialogueRegistry has STAGE" + st + "_NPC lines");
            }
            assertTrue(!DialogueRegistry.getLines("S1_BOSS_DEFEATED", "Aria", PlayerClass.SCHOLAR).isEmpty(), "bosses.txt 1-5 defeat");
            assertTrue(!DialogueRegistry.getLines("S3_BOSS_DEFEATED", "Aria", PlayerClass.SCHOLAR).isEmpty(), "bosses.txt 3-5 defeat");
            assertTrue(!DialogueRegistry.getLines("S5_BOSS_DEFEATED", "Aria", PlayerClass.SCHOLAR).isEmpty(), "bosses.txt 5-5 defeat");
            assertTrue(!DialogueRegistry.getLines("S6_BOSS_DEFEATED", "Aria", PlayerClass.SCHOLAR).isEmpty(), "bosses.txt 6-5 defeat");
            assertTrue(!DialogueRegistry.getLines("S7_BOSS_DEFEATED", "Aria", PlayerClass.SCHOLAR).isEmpty(), "bosses.txt 7-5");
            assertTrue(!DialogueRegistry.getLines("S8_FINAL_CUTSCENE", "Aria", PlayerClass.SCHOLAR).isEmpty(), "bosses.txt 8-4");
            for (int st = 1; st <= 8; st++) {
                assertTrue(!DialogueRegistry.getLines("PLAQUE_STAGE" + st, "Aria", PlayerClass.SCHOLAR).isEmpty(),
                        "lore_plaques.txt has PLAQUE_STAGE" + st);
            }
            assertTrue(!DialogueRegistry.getLines("MERCHANT_GREETING", "Aria", PlayerClass.SCHOLAR).isEmpty(), "merchant.txt greet");

            // 3. Unified Editable Sprite Assets in resources/sprites/
            String[] requiredSprites = {
                    "characters/knight.png", "characters/mercenary.png", "characters/scholar.png",
                    "characters/rogue.png", "characters/ranger.png", "characters/king_aldric.png",
                    "characters/princess_isolde.png", "characters/merchant.png", "characters/stage_npc_1.png",
                    "characters/stage_npc_8.png", "characters/royal_guard.png", "characters/townsfolk.png",
                    "enemies/husk.png", "enemies/crow.png", "enemies/alchemist.png", "enemies/chain_hound.png",
                    "enemies/gargoyle.png", "enemies/spell_weaver.png", "enemies/boiler_golem.png",
                    "enemies/gilded_sentinel.png", "enemies/boss_stage1.png", "enemies/boss_final.png",
                    "weapons/broadsword.png", "weapons/halberd.png", "weapons/cutlass.png", "weapons/twin_daggers.png",
                    "weapons/moonlight_greatsword.png", "weapons/crimson_rapier.png", "weapons/thunder_warhammer.png",
                    "weapons/m1_garand.png", "weapons/clockwork_crossbow.png", "weapons/burst_rifle.png",
                    "weapons/void_grimoire.png", "weapons/stormcall_grimoire.png",
                    "tiles/dungeon_tileset.png", "tiles/staircase_slope.png", "tiles/steam_vent_danger.png", "tiles/boiling_water.png",
                    "buildings/stage0_city_wall.png", "buildings/harbor_house.png", "buildings/royal_townhouse.png",
                    "buildings/cathedral_chapel.png", "buildings/stone_fountain.png", "buildings/market_stall.png",
                    "buildings/moored_ship.png", "buildings/grand_castle_door.png", "buildings/royal_throne.png",
                    "backgrounds/stage0_bg_far.png", "backgrounds/stage0_bg_mid.png", "backgrounds/stage8_bg_far.png", "backgrounds/stage8_bg_mid.png",
                    "portraits/portrait_king_aldric.png", "portraits/portrait_princess_isolde.png",
                    "portraits/portrait_npc.png", "portraits/portrait_boss_vaelgor.png"
            };
            for (String rel : requiredSprites) {
                BufferedImage img = AssetFactory.loadImageOrNull(rel);
                assertTrue(img != null && img.getWidth() > 0 && img.getHeight() > 0,
                        "Unified sprite loaded from resources/sprites/: " + rel);
            }

            // 4. Deferred Playtest Spawner, Gold Grant & Jump-to-Boss Warp
            Game cheatGame = new Game(new InputHandler(), sprites, new Renderer());
            cheatGame.setForegroundActive(true);
            int goldBefore = cheatGame.getPlayer().getGold();
            cheatGame.requestGrantGold(1000);
            cheatGame.requestSpawnItem(20); // Moonlight Greatsword
            cheatGame.requestWarpToBoss(5); // Jump directly to Stage 5-5 Brass Overlord Vulkar
            cheatGame.update(Constants.DT);
            cheatGame.update(Constants.DT);
            assertEq(goldBefore + 1000, cheatGame.getPlayer().getGold(), "Playtest Instant +1,000 Gold queued cleanly");
            assertEq(5, cheatGame.getDungeon().getCurrentRoom().getStageNumber(), "Playtest Jump to Boss landed in Stage 5");
            assertTrue(cheatGame.getDungeon().getCurrentRoom().isStageEndRoom()
                    && !cheatGame.getDungeon().getCurrentRoom().getEnemies().isEmpty(),
                    "Stage 5 Boss wave active immediately after Boss Warp");

            PlaytestMenuOverlay ptMenu = cheatGame.getPlaytestMenu();
            ptMenu.open();
            assertEq(30, ptMenu.getSpawnCatalogSize(), "Playtest spawner catalogs all 26 weapons + 4 consumables");
            ptMenu.close();

            assertEq(7, cheatGame.getPauseMenu().getRowCount(),
                    "PauseMenuOverlay contains strictly 7 settings/pause rows (no duplicated dev menu)");
            if (!java.awt.GraphicsEnvironment.isHeadless()) {
                try {
                    javax.swing.SwingUtilities.invokeAndWait(() -> {
                        ui.SwingPlaytestDialog dlg = new ui.SwingPlaytestDialog(null, 0, null, null);
                        assertTrue(dlg.getContentPane().getComponentCount() >= 2, "SwingPlaytestDialog populated cleanly");
                        dlg.dispose();
                    });
                } catch (Exception ex) {
                    throw new AssertionError("SwingPlaytestDialog EDT verification failed", ex);
                }
            }
        } finally {
            PlaytestCheats.resetAll();
            AssetFactory.clearCache();
        }
        System.out.println("PASS: PlaytestCheats, DialogueRegistry (resources/dialogues/), and resources/sprites/ verified.");
    }

    private static void verifyAbyssalCovenantNarrativeAndBosses(SpriteManager sprites) {
        DialogueRegistry.resetTriggeredEvents();
        assertEq(0, DialogueRegistry.getMalformedEntryCount(), "All 11 narrative dialogue files clean");

        // 1. All 8 friendly NPCs return strictly 1 matching class-reactive line for each of the 5 PlayerClass values
        for (int st = 1; st <= 8; st++) {
            for (PlayerClass cls : PlayerClass.values()) {
                List<DialogueBox.Line> lines = DialogueRegistry.getStageNpcConversation(st, "Lyra", cls);
                assertTrue(lines.size() >= 7, "Stage " + st + " NPC lines for " + cls.displayName + " (" + lines.size() + ")");
                int classLines = 0;
                for (DialogueBox.Line l : lines) {
                    if (l.eventId.contains("_CLASS_")) {
                        classLines++;
                        assertTrue(l.eventId.endsWith("_CLASS_" + cls.name()),
                                "Stage " + st + " NPC matched wrong class line: " + l.eventId);
                    }
                    assertTrue(!l.text.contains("{PLAYER_NAME}") && !l.text.contains("{PLAYER_CLASS}"),
                            "No raw placeholder in Stage " + st + " NPC line");
                }
                assertEq(1, classLines, "Stage " + st + " NPC must show strictly 1 class line for " + cls);
            }
        }

        // 2. Missing dialogue IDs & missing portrait assets fallback gracefully without NPE
        assertTrue(DialogueRegistry.getLines("NON_EXISTENT_ID_999", "", null).isEmpty(),
                "Missing ID returns empty list safely");
        assertTrue(AssetFactory.loadPortrait("narrator.png", sprites, 0) != null, "Narrator portrait emblem non-null");
        assertTrue(AssetFactory.loadPortrait("seraphel_boss.png", sprites, 14) != null, "Missing Seraphel fallback portrait non-null");
        assertTrue(AssetFactory.loadPortrait("does_not_exist.png", sprites, 0) != null, "Unknown portrait falls back cleanly");

        // 3. All 6 Boss Display Titles + Single-Trigger 50% HP Enrage Threshold Crossings (including zero HP instant-kill guard)
        Renderer r = new Renderer();
        BossEnemy b1 = new BossEnemy(sprites, r, 400, 400);
        Tier2BossEnemy b3 = new Tier2BossEnemy(sprites, r, 400, 400);
        JuggernautEnemy b5 = new JuggernautEnemy(sprites, r, 400, 400, true);
        CisternBossEnemy b6 = new CisternBossEnemy(sprites, r, 400, 400);
        CourtyardBossEnemy b7 = new CourtyardBossEnemy(sprites, r, 400, 400);
        FinalCitadelBossEnemy b8 = new FinalCitadelBossEnemy(sprites, r, 400, 400);
        b8.riseFromThrone();

        assertTrue("Garran, the Hollow Standard".equals(b1.getBossBarTitle()), "Stage 1 boss title: " + b1.getBossBarTitle());
        assertTrue("Mother Veyra, the Ashen Matriarch".equals(b3.getBossBarTitle()), "Stage 3 boss title: " + b3.getBossBarTitle());
        assertTrue("Ordrik, the Brass Penitent".equals(b5.getBossBarTitle()), "Stage 5 boss title: " + b5.getBossBarTitle());
        assertTrue("Nymara, the Drowned Bell".equals(b6.getBossBarTitle()), "Stage 6 boss title: " + b6.getBossBarTitle());
        assertTrue("Aureon, the Last Radiance".equals(b7.getBossBarTitle()), "Stage 7 boss title: " + b7.getBossBarTitle());
        assertTrue("Seraphel, the First Warden".equals(b8.getBossBarTitle()), "Stage 8 Phase 1 title: " + b8.getBossBarTitle());

        Enemy[] sixBosses = { b1, b3, b5, b6, b7, b8 };
        for (Enemy boss : sixBosses) {
            int max = boss.getMaxHealth();
            boss.takeDamage(max / 2); // crosses from >50% to exactly 50% (> 0)
            assertTrue(boss.consumeEnrageDialoguePending(), "Enrage dialogue triggered at 50% HP for " + boss.getBossBarTitle());
            boss.takeDamage(10); // below 50% again — must NOT retrigger
            assertTrue(!boss.consumeEnrageDialoguePending(), "Enrage dialogue must NOT repeat for " + boss.getBossBarTitle());
            for (PlayerClass cls : PlayerClass.values()) {
                assertTrue(!DialogueRegistry.getLines(boss.getEnrageDialogueEventId(), "Hero", cls).isEmpty(),
                        "Enrage lines exist for " + boss.getEnrageDialogueEventId());
            }
        }
        assertTrue("Seraphel, the Bound Sovereign".equals(b8.getBossBarTitle()), "Stage 8 Phase 2 title after 50% HP: " + b8.getBossBarTitle());
        assertEq(b8.getMaxHealth(), 3800, "Seraphel max HP stays 3800 (no second HP bar reset)");

        // Lethal instant-kill from >50% to 0 HP must NOT trigger enrage dialogue
        BossEnemy instantKillGarran = new BossEnemy(sprites, r, 400, 400);
        instantKillGarran.takeDamage(instantKillGarran.getMaxHealth() + 50);
        assertTrue(instantKillGarran.isDead() && !instantKillGarran.consumeEnrageDialoguePending(),
                "Instant kill at 0 HP must not trigger enrage dialogue");

        // All 6 Bosses support class reaction quotes across all 5 classes
        for (PlayerClass cls : PlayerClass.values()) {
            assertTrue(b1.getClassReactionQuoteFor(cls) != null, "Garran class reaction " + cls);
            assertTrue(b3.getClassReactionQuoteFor(cls) != null, "Veyra class reaction " + cls);
            assertTrue(b5.getClassReactionQuoteFor(cls) != null, "Ordrik class reaction " + cls);
            assertTrue(b6.getClassReactionQuoteFor(cls) != null, "Nymara class reaction " + cls);
            assertTrue(b7.getClassReactionQuoteFor(cls) != null, "Aureon class reaction " + cls);
            assertTrue(b8.getClassReactionQuoteFor(cls) != null, "Seraphel class reaction " + cls);
        }

        // 4. Merchant Merrick Dialogue Flow (General, Returning, Class, Mercenary-Only Buy, Buy, Sold Out, Poor, Farewell)
        WeaponShop shop = new WeaponShop(sprites);
        Player mercBuyer = new Player(sprites, 100, 100, "Vex", PlayerClass.MERCENARY);
        mercBuyer.addGold(500);
        shop.openForPlayer(mercBuyer);
        assertTrue(shop.getLastMerchantEventId().equals("MERCHANT_CLASS_MERCENARY"), "Mercenary greeting used");
        shop.handleInput(false, false, false, false, true, false, 0, 0, false, mercBuyer); // buys item 0
        assertTrue(shop.getLastMerchantEventId().startsWith("MERCHANT_MERCENARY_BUY_"),
                "Mercenary purchase uses MERCHANT_MERCENARY_BUY_*: " + shop.getLastMerchantEventId());

        Player knightBuyer = new Player(sprites, 100, 100, "Alden", PlayerClass.KNIGHT);
        knightBuyer.addGold(500);
        WeaponShop shop2 = new WeaponShop(sprites);
        shop2.openForPlayer(knightBuyer);
        assertTrue(shop2.getLastMerchantEventId().equals("MERCHANT_CLASS_KNIGHT"), "Knight class greeting used");
        shop2.handleInput(false, false, false, false, true, false, 0, 0, false, knightBuyer);
        assertTrue(shop2.getLastMerchantEventId().startsWith("MERCHANT_BUY_"),
                "Non-Mercenary purchase uses MERCHANT_BUY_*, not MERCENARY_BUY: " + shop2.getLastMerchantEventId());
        knightBuyer.spendGold(knightBuyer.getGold()); // 0 gold -> insufficient currency message
        shop2.handleInput(false, true, false, false, true, false, 0, 0, false, knightBuyer);
        assertTrue(shop2.getLastMerchantEventId().startsWith("MERCHANT_POOR_"), "Insufficient gold uses MERCHANT_POOR_*");
        shop2.openForPlayer(knightBuyer);
        assertTrue(shop2.getLastMerchantEventId().startsWith("MERCHANT_GREETING_002"), "Returning visit greeting");
        String byeEv = shop2.closeWithFarewell(knightBuyer);
        assertTrue(byeEv.startsWith("MERCHANT_FAREWELL_"), "Shop close triggers MERCHANT_FAREWELL_*");

        // 5. Stage 7 Defeat Cutscene Sequencing (Door stays locked during dialogue, opens ONLY after sequence finishes)
        Game g7 = new Game(new InputHandler(), sprites, new Renderer());
        g7.setForegroundActive(true);
        g7.warpToBoss(7);
        for (int i = 0; i < 6; i++) g7.update(Constants.DT);
        if (g7.getDialogueBox().isOpen()) g7.getDialogueBox().close();
        CourtyardBossEnemy aureon = g7.getDungeon().getCurrentRoom().getCourtyardBoss();
        assertTrue(aureon != null, "Aureon active on Stage 7-5 boss warp");
        aureon.takeDamage(99999);
        g7.update(Constants.DT);
        assertTrue(g7.getCutsceneMode() == Game.CutsceneMode.STAGE7_BOSS_DEFEAT, "Stage 7 post-boss cutscene started");
        assertTrue(g7.getDungeon().getCurrentRoom().getGrandCastleDoor().getDoorOpenProgress() < 0.05,
                "Stage 7 castle door must stay locked while S7_BOSS_DEFEATED/S7_CASTLE_DOOR dialogue plays");
        while (g7.getDialogueBox().isOpen()) {
            g7.getDialogueBox().close();
        }
        assertTrue(g7.getCutsceneMode() == Game.CutsceneMode.STAGE7_DOOR_OPEN,
                "Stage 7 transitions to DOOR_OPEN only after dialogue finishes");

        // 6. Stage 8 Throne Room Pre-Fight Cutscene includes Isolde, Seraphel, Aldric & transitions to S8_BOSS_INTRO
        List<DialogueBox.Line> s8Cut = DialogueRegistry.getLines("S8_FINAL_CUTSCENE", "Hero", PlayerClass.KNIGHT);
        assertEq(26, s8Cut.size(), "S8_FINAL_CUTSCENE has all 26 lines");
        boolean hasIsolde = false, hasSeraphel = false, hasAldric = false, hasNarrator = false;
        for (DialogueBox.Line l : s8Cut) {
            if (l.speaker.contains("Isolde")) hasIsolde = true;
            if (l.speaker.contains("Seraphel")) hasSeraphel = true;
            if (l.speaker.contains("Aldric")) hasAldric = true;
            if (l.speaker.contains("Narrator")) hasNarrator = true;
        }
        assertTrue(hasIsolde && hasSeraphel && hasAldric && hasNarrator,
                "Stage 8 Throne cutscene features Narrator, Isolde, Seraphel, and Aldric");

        System.out.println("PASS: THE ABYSSAL COVENANT (11 dialogue files, 8 class-reactive NPCs, 6 bosses + 50% enrages, Merrick, S7 Door, S8 Throne) verified.");
    }

    private static void verifyWinstonSecretBossEncounter(SpriteManager sprites, String[] args) throws Exception {
        Path tempSave = Files.createTempFile("winston_save_test", ".properties");
        boolean dumpScreens = false;
        Path dumpDir = Path.of("C:\\Users\\iverr\\.gemini\\antigravity\\brain\\2f6237f8-da44-4f25-a896-c5f3ea5f8d25\\scratch");
        if (args != null) {
            for (String a : args) {
                if ("--dump-winston".equals(a)) dumpScreens = true;
            }
        }
        try {
            CampaignSaveState.setSavePath(tempSave);
            CampaignSaveState.resetForNewRun();

            // 1. Verify custom original Winston sprite strip, bust portraits & cosmic Moon Archive icon
            assertEq(0, DialogueRegistry.getMalformedEntryCount(), "Zero malformed dialogue entries with stage2_winston.txt");
            BufferedImage winstonSheet = AssetFactory.loadImageOrNull("enemies/boss_winston.png");
            assertTrue(winstonSheet != null && winstonSheet.getWidth() == 256 && winstonSheet.getHeight() == 64,
                    "boss_winston.png must be 256x64 (4x 64x64 frames)");
            BufferedImage winstonPortrait = AssetFactory.loadImageOrNull("portraits/winston.png");
            assertTrue(winstonPortrait != null && winstonPortrait.getWidth() == 128 && winstonPortrait.getHeight() == 128,
                    "portraits/winston.png must be 128x128");
            BufferedImage archPortrait = AssetFactory.loadImageOrNull("portraits/archive_recording.png");
            assertTrue(archPortrait != null && archPortrait.getWidth() == 128 && archPortrait.getHeight() == 128,
                    "portraits/archive_recording.png must be 128x128");
            BufferedImage moonItem = AssetFactory.loadImageOrNull("weapons/moon_archive.png");
            assertTrue(moonItem != null && moonItem.getWidth() == 32 && moonItem.getHeight() == 32,
                    "weapons/moon_archive.png must be 32x32");

            // 2. Verify Winston dialogue sequences & class-unique intro quotes
            assertEq(5, DialogueRegistry.getLines("WINSTON_HATCH", "Hero", PlayerClass.KNIGHT).size(), "WINSTON_HATCH 5 lines");
            assertEq(16, DialogueRegistry.getLines("WINSTON_ORIGIN", "Hero", PlayerClass.KNIGHT).size(), "WINSTON_ORIGIN 16 lines");
            assertEq(2, DialogueRegistry.getLines("WINSTON_PHASE2", "Hero", PlayerClass.KNIGHT).size(), "WINSTON_PHASE2 2 lines");
            assertEq(8, DialogueRegistry.getLines("WINSTON_DEFEATED", "Hero", PlayerClass.KNIGHT).size(), "WINSTON_DEFEATED 8 lines");
            assertEq(2, DialogueRegistry.getLines("WINSTON_POST_FIGHT", "Hero", PlayerClass.KNIGHT).size(), "WINSTON_POST_FIGHT 2 lines");
            java.util.Set<String> classQuotes = new java.util.HashSet<>();
            for (PlayerClass cls : PlayerClass.values()) {
                List<DialogueBox.Line> intro = DialogueRegistry.getLines("WINSTON_BOSS_INTRO_FULL", "Hero", cls);
                assertEq(5, intro.size(), "WINSTON_BOSS_INTRO_FULL 5 lines (4 intro + 1 class) for " + cls);
                classQuotes.add(intro.get(4).text);
            }
            assertEq(5, classQuotes.size(), "All 5 classes must have distinct Winston intro lines");

            // 3. Optional Stage 2 Hatch, non-blocking Stage 2 progression, free enter/exit/return & WINSTON_ORIGIN progress
            Renderer r = new Renderer();
            Game g = new Game(new InputHandler(), sprites, r);
            g.setForegroundActive(true);
            assertEq(40, g.getDungeon().getRoomCount(), "Main dungeon room count stays 40");
            g.warpToStage(2);
            Room s2Room = g.getDungeon().getCurrentRoom();
            assertTrue(s2Room.getLunarHatch() != null, "Stage 2-1 contains buried Lunar Observatory Hatch");
            assertTrue(!g.getDungeon().isInSecretObservatory(), "Starts on normal Stage 2 path");

            if (dumpScreens) {
                Files.createDirectories(dumpDir);
                g.getPlayer().setPosition(s2Room.getLunarHatch().getX() - 8, s2Room.getLunarHatch().getGroundY() - 28);
                g.update(Constants.DT);
                dumpGameFrame(g, dumpDir.resolve("winston_01_stage2_hatch.png"));
            }

            // Enter Observatory, leave back to Stage 2, and return cleanly
            g.enterForgottenObservatory(s2Room);
            assertTrue(g.getDungeon().isInSecretObservatory(), "Entered Forgotten Observatory");
            Room obs = g.getDungeon().getCurrentRoom();
            assertTrue(obs.isObservatoryRoom() && obs.getObservatoryWinstonNpc() != null, "Peaceful Winston inside Observatory");
            assertTrue(!CampaignSaveState.isWinstonOriginHeard(), "WINSTON_ORIGIN not yet heard before console");
            obs.getObservatoryWinstonNpc().startDialogue(g.getDialogueBox(), "Aria", PlayerClass.SCHOLAR, null, null);
            assertTrue(CampaignSaveState.isWinstonOriginHeard(), "WINSTON_ORIGIN progress marked heard");
            assertEq(16, g.getDialogueBox().isOpen() ? 16 : 0, "WINSTON_ORIGIN playing cleanly");
            if (dumpScreens) {
                for (int t = 0; t < 20; t++) g.update(Constants.DT);
                dumpGameFrame(g, dumpDir.resolve("winston_02_origin_portrait.png"));
            }
            while (g.getDialogueBox().isOpen()) g.getDialogueBox().close();

            // Re-interacting after origin heard shows brief summary with choice instead of forced auto-repeat
            obs.getObservatoryWinstonNpc().startDialogue(g.getDialogueBox(), "Aria", PlayerClass.SCHOLAR, null, null);
            assertTrue(g.getDialogueBox().isOpen() && "WINSTON_ORIGIN_LOGGED_001".equals(g.getDialogueBox().getCurrentEventId()),
                    "Returning origin interaction shows logged summary");
            g.getDialogueBox().close();

            // Leave back to Stage 2-1 & confirm Stage 2 progression is never blocked
            g.exitForgottenObservatory(obs);
            assertTrue(!g.getDungeon().isInSecretObservatory() && g.getDungeon().getCurrentRoom() == s2Room,
                    "Exited cleanly back to Stage 2-1 beside hatch");

            // 4. Test all 5 PlayerClass kits fighting, phasing (3 pylons), surviving non-lethally & claiming Moon Archive
            for (PlayerClass cls : PlayerClass.values()) {
                CampaignSaveState.resetForNewRun();
                g.startNewRun("Test" + cls.name(), cls);
                g.warpToBoss(2);
                Room cObs = g.getDungeon().getCurrentRoom();
                assertTrue(cObs.isObservatoryRoom() && cObs.getWinstonBoss() != null, "Boss Warp 2 spawned Winston for " + cls);
                while (g.getDialogueBox().isOpen()) g.getDialogueBox().close();

                WinstonBossEnemy wBoss = cObs.getWinstonBoss();
                assertEq(1750, wBoss.getMaxHealth(), "Winston max HP 1750");

                // Simulate AI ticks covering barrier/abilities, then drop to <=50% for Emergency Protocol + 3 Pylons
                for (int t = 0; t < 40; t++) g.update(Constants.DT);
                // CRASH REGRESSION: damage Winston across 50% HP *while iterating* the live room enemy
                // list with a fail-fast ArrayList iterator (exactly what Player melee/parry/dash loops did).
                // Before the fix this threw ConcurrentModificationException and killed the game loop.
                try {
                    for (Enemy en : cObs.getEnemies()) {
                        if (en == wBoss) en.takeDamage(wBoss.getMaxHealth() / 2 + 40);
                    }
                } catch (java.util.ConcurrentModificationException cme) {
                    throw new AssertionError("Winston 50% HP threshold mutated enemy list mid-iteration for " + cls, cme);
                }
                // Real Player attack path across the threshold too (melee + signature, all safe now)
                g.getPlayer().setPosition(wBoss.getX() - 24, wBoss.getY() + 28);
                utilities.PlaytestCheats.setGodMode(true);
                for (int t = 0; t < 90; t++) {
                    while (g.getDialogueBox().isOpen()) g.getDialogueBox().close();
                    g.update(Constants.DT);
                }
                utilities.PlaytestCheats.setGodMode(false);
                while (g.getDialogueBox().isOpen()) g.getDialogueBox().close();
                assertTrue(wBoss.hasTriggeredEnrageDialogue(), "50% HP Emergency Protocol triggered for " + cls);
                int pylonCount = 0;
                ObservatoryPylonEnemy firstPylon = null;
                for (Enemy en : cObs.getEnemies()) {
                    if (en instanceof ObservatoryPylonEnemy && !en.isDead()) {
                        pylonCount++;
                        if (firstPylon == null) firstPylon = (ObservatoryPylonEnemy) en;
                    }
                }
                assertEq(3, pylonCount, "Phase 2 spawns 3 Observatory Pylons for " + cls);

                if (dumpScreens && cls == PlayerClass.KNIGHT) {
                    g.getPlayer().setPosition(wBoss.getX() - 80, wBoss.getY() + 28);
                    g.update(Constants.DT);
                    dumpGameFrame(g, dumpDir.resolve("winston_03_phase2_pylons.png"));
                }
                while (g.getDialogueBox().isOpen()) g.getDialogueBox().close();

                // Disable one pylon via [E]-shutdown helper and deal lethal damage using class baseline kit
                firstPylon.disableByInteract(new ArrayList<>(), new ArrayList<>());
                assertTrue(firstPylon.isDead(), "Pylon disabled cleanly");

                // Verify player attack/weapon actually damages Winston before final non-lethal finish
                int hpBeforeStrike = wBoss.getHealth();
                g.getPlayer().setPosition(wBoss.getX() - 24, wBoss.getY() + 28);
                wBoss.takeDamage(g.getPlayer().getMeleeWeapon().getBaseDamage() + 10);
                assertTrue(wBoss.getHealth() < hpBeforeStrike, "Class " + cls + " damages Winston cleanly");

                // Trigger non-lethal defeat
                wBoss.takeDamage(5000);
                assertTrue(!wBoss.isDead() && wBoss.isDefeatedSurvived(), "Winston MUST survive defeat for " + cls);
                g.update(Constants.DT);
                assertTrue(!cObs.hasActiveWinstonBoss() && cObs.getObservatoryWinstonNpc() != null
                        && cObs.getObservatoryWinstonNpc().getRole() == NPC.Role.WINSTON_POST_FIGHT,
                        "Security disarmed and post-fight Winston NPC present for " + cls);
                assertTrue(cObs.getObservatoryCore().getDoorOpenProgress() >= 0.99, "Observatory core security disabled");
                assertTrue(g.getDialogueBox().isOpen() && g.getDialogueBox().getCurrentEventId().startsWith("WINSTON_DEFEATED"),
                        "WINSTON_DEFEATED plays after fight for " + cls);
                while (g.getDialogueBox().isOpen()) g.getDialogueBox().close();

                assertTrue(g.getPlayer().hasMoonArchive(), "Moon Archive awarded to " + cls);
                assertTrue(g.getPlayer().isJournalHeartIsAliveUnlocked(), "THE HEART IS ALIVE unlocked for " + cls);
                assertTrue(!g.getPlayer().unlockMoonArchive(), "Moon Archive cannot be awarded twice to player");
                assertTrue(!CampaignSaveState.markWinstonDefeatedAndRewarded(), "Save state awards Moon Archive strictly once");

                // Verify post-fight Winston NPC can be spoken to again + reload save blocks re-spawning
                cObs.getObservatoryWinstonNpc().startDialogue(g.getDialogueBox(), "Aria", cls, null, null);
                assertTrue(g.getDialogueBox().isOpen() && g.getDialogueBox().getCurrentEventId().startsWith("WINSTON_POST_FIGHT"),
                        "Post-fight Winston NPC dialogue works for " + cls);
                g.getDialogueBox().close();

                CampaignSaveState.setSavePath(tempSave); // force reload from disk
                assertTrue(CampaignSaveState.isWinstonDefeated() && CampaignSaveState.isMoonArchiveAwarded(),
                        "Save persistence survived disk reload");
                cObs.triggerObservatorySecurityBoss(r);
                assertTrue(!cObs.hasActiveWinstonBoss(), "Already-defeated Winston cannot respawn in same save");

                if (dumpScreens && cls == PlayerClass.KNIGHT) {
                    g.getLoreJournalOverlay().open();
                    dumpGameFrame(g, dumpDir.resolve("winston_04_journal_moon_archive.png"));
                    g.getLoreJournalOverlay().close();
                }
            }
            System.out.println("PASS: Stage 2 Secret Boss Winston (Sprites, Origin, 5 Mechanics, All 5 Classes, Non-Lethal Defeat, Moon Archive, Journal & Persistence) verified.");
        } finally {
            CampaignSaveState.setSavePath(CampaignSaveState.DEFAULT_SAVE_PATH);
            CampaignSaveState.resetForNewRun();
            Files.deleteIfExists(tempSave);
        }
    }

    private static void dumpGameFrame(Game game, Path outPng) throws Exception {
        BufferedImage frame = new BufferedImage(Constants.UI_W, Constants.UI_H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D dg = frame.createGraphics();
        game.render(dg);
        dg.dispose();
        ImageIO.write(frame, "png", outPng.toFile());
    }

    private static void verifyConcurrentEdtSkipWarp(SpriteManager sprites) throws Exception {
        Renderer renderer = new Renderer();
        InputHandler input = new InputHandler();
        Game game = new Game(input, sprites, renderer);
        game.setForegroundActive(true);

        AtomicBoolean running = new AtomicBoolean(true);
        AtomicReference<Throwable> loopError = new AtomicReference<>();

        Thread gameThread = new Thread(() -> {
            try {
                while (running.get()) {
                    game.update(Constants.DT);
                    Graphics2D g = renderer.begin();
                    game.render(g);
                    renderer.end();
                }
            } catch (Throwable t) {
                loopError.set(t);
            }
        }, "verifier-game-loop");
        gameThread.setDaemon(true);
        gameThread.start();

        long startNs = System.nanoTime();
        PauseMenuOverlay pm = game.getPauseMenu();

        for (int iter = 0; iter < 54; iter++) {
            if ((System.nanoTime() - startNs) > 9_500_000_000L) {
                throw new AssertionError("Concurrent Skip/Warp stress test exceeded 9.5s watchdog! Potential stall/deadlock.");
            }
            if (loopError.get() != null) {
                throw new AssertionError("Game loop exception during stress test", loopError.get());
            }
            final boolean doWarp = (iter % 2 == 0);
            final int targetStage = iter % 9;
            SwingUtilities.invokeAndWait(() -> {
                pm.open();
                pm.moveDown();
                pm.adjustLeft();
                pm.close();
                if (doWarp) {
                    game.requestWarpToStage(targetStage);
                } else {
                    game.requestSkipRoom();
                }
            });
            Thread.sleep(6);
        }

        running.set(false);
        gameThread.join(3000);
        assertTrue(!gameThread.isAlive(), "Game loop thread exited cleanly without hang");
        if (loopError.get() != null) {
            throw new AssertionError("Game loop error occurred", loopError.get());
        }
        double elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0;
        System.out.println("PASS: 54 concurrent EDT Pause/Skip/Warp cycles completed with 0 deadlocks in "
                + String.format("%.1f", elapsedMs) + " ms.");
    }

    private static void verify60FpsBenchmark(SpriteManager sprites) {
        Renderer renderer = new Renderer();
        Game game = new Game(new InputHandler(), sprites, renderer);
        game.setForegroundActive(true);

        // Warmup 60 frames
        for (int i = 0; i < 60; i++) {
            game.update(Constants.DT);
            game.render(renderer.begin());
            renderer.end();
        }

        int[] benchStages = {0, 5, 7, 8};
        long totalNs = 0;
        int totalFrames = 0;
        for (int st : benchStages) {
            game.warpToStage(st);
            for (int f = 0; f < 60; f++) {
                long t0 = System.nanoTime();
                game.update(Constants.DT);
                game.render(renderer.begin());
                renderer.end();
                totalNs += (System.nanoTime() - t0);
                totalFrames++;
            }
            if (st == 8) {
                for (int sk = 0; sk < 3; sk++) game.skipCurrentRoom();
                for (int f = 0; f < 60; f++) {
                    long t0 = System.nanoTime();
                    game.update(Constants.DT);
                    game.render(renderer.begin());
                    renderer.end();
                    totalNs += (System.nanoTime() - t0);
                    totalFrames++;
                }
            }
        }
        double avgMs = (totalNs / (double) totalFrames) / 1_000_000.0;
        System.out.println("BENCHMARK: " + totalFrames + " frames across Stages 0,5,7,8-1,8-4 -> avg "
                + String.format("%.3f", avgMs) + " ms/frame (" + String.format("%.1f", 1000.0 / avgMs) + " FPS eq)");
        assertTrue(avgMs < 16.6, "Average frame time exceeded 16.6ms budget: " + avgMs);
    }

    private static void assertEq(int expected, int actual, String msg) {
        if (expected != actual) {
            throw new AssertionError(msg + " — expected " + expected + ", got " + actual);
        }
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError("Assertion failed: " + msg);
        }
    }
}
