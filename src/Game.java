import audio.SoundManager;
import combat.Consumable;
import combat.DamageNumber;
import combat.PlayerClass;
import combat.Weapon;
import config.CampaignSaveState;
import config.DialogueRegistry;
import entities.*;
import input.InputHandler;
import input.InputHandler.Action;
import rendering.FontManager;
import rendering.Renderer;
import rendering.SpriteManager;
import ui.DialogueBox;
import ui.GothicUI;
import ui.HUD;
import ui.LoreJournalOverlay;
import ui.PauseMenuOverlay;
import ui.PlaytestMenuOverlay;
import ui.WeaponShop;
import utilities.Constants;
import utilities.PlaytestCheats;
import world.BuildingStructure;
import world.Dungeon;
import world.Room;
import world.TileMap;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Orchestrates the 8-Stage Eldoria & Inner Citadel action roguelite:
 * - Strict 4-slot hotbar [Melee, Ranged, Consumable x2] & choice-based [E] floor swaps
 * - Stage 5 steam vents/pipes, Stage 6 boiling water DoT, Stage 7 Sunlit Courtyard + Grand Castle Door
 * - Stage 8 Inner Citadel gauntlet & 2-phase Throne Room Final Boss
 * - Live in-game letterbox + smooth camera zoom cutscenes & RPG DialogueBox
 * - Developer [TEST] Skip Room & Stage Warp inside PauseMenuOverlay
 */
public final class Game {
    private static final Font FONT_TITLE  = FontManager.bold(34f);
    private static final Font FONT_BODY   = FontManager.bold(18f);
    private static final Font FONT_SMALL  = FontManager.bold(14f);
    private static final Font FONT_PROMPT = FontManager.bold(15f);
    private static final Font FONT_BANNER = FontManager.bold(24f);
    private static final Font FONT_DEBUG  = FontManager.bold(11f);

    private static final Color COL_BG_CLEAR   = new Color(0x0e1017);
    private static final Color COL_DBG_BG     = new Color(10, 12, 22, 200);
    private static final Color COL_DBG_BORDER = new Color(0x3ad6f2);
    private static final Color COL_DBG_SOLID  = new Color(255, 76, 76, 125);
    private static final Color COL_DBG_PLAT   = new Color(90, 235, 130, 165);
    private static final Color COL_DBG_SPIKE  = new Color(255, 165, 36, 175);
    private static final Color COL_DBG_RAMP   = new Color(235, 95, 255, 220);
    private static final BasicStroke STROKE_IMPACT = new BasicStroke(3.2f);
    private static final BasicStroke STROKE_DEBUG  = new BasicStroke(1.5f);
    private static final BasicStroke STROKE_RAMP   = new BasicStroke(2.2f);

    private static final Color COL_DAWN_TOP    = new Color(0x282942);
    private static final Color COL_DAWN_HORIZ  = new Color(0xd68452);
    private static final Color COL_DAWN_GLOW   = new Color(255, 224, 138, 120);
    private static final Color COL_STONE_DARK  = new Color(0x25242e);
    private static final Color COL_STONE_LIGHT = new Color(0x454354);
    private static final Color COL_FLOWER_STEM = new Color(0x62db58);
    private static final Color COL_FLOWER_PET  = new Color(0xfff1a8);
    private static final Color COL_FLOWER_CORE = new Color(0xfabc2a);

    private static final int MAX_PARTICLES = 180;
    private static final int MAX_PROJECTILES = 160;
    private static final int MAX_DAMAGE_NUMBERS = 48;
    private static final Rectangle SKIP_BTN_RECT = new Rectangle(Constants.UI_W - 132, 11, 116, 26);

    public enum CutsceneMode {
        NONE,
        STAGE0_KING_INTRO,
        STAGE7_BOSS_DEFEAT,
        STAGE7_DOOR_OPEN,
        STAGE8_THRONE_INTRO,
        FINAL_PHASE2_TRANSITION,
        ISOLDE_RESCUED
    }

    private final InputHandler input;
    private final SpriteManager sprites;
    private final Renderer renderer;
    private final HUD hud;
    private final WeaponShop weaponShop;
    private final DialogueBox dialogueBox = new DialogueBox();
    private final PauseMenuOverlay pauseMenu = new PauseMenuOverlay();
    private final PlaytestMenuOverlay playtestMenu = new PlaytestMenuOverlay();
    private final LoreJournalOverlay loreJournalOverlay = new LoreJournalOverlay();
    private double moonArchiveBannerTimer = 0.0;
    private final AtomicBoolean pendingRoomSkip = new AtomicBoolean(false);
    private final AtomicInteger pendingStageWarp = new AtomicInteger(-1);
    private final AtomicInteger pendingBossWarp = new AtomicInteger(-1);
    private final AtomicInteger pendingGoldGrant = new AtomicInteger(0);
    private final AtomicBoolean pendingFullRestore = new AtomicBoolean(false);
    private final ConcurrentLinkedQueue<Integer> pendingSpawnItems = new ConcurrentLinkedQueue<>();

    private Dungeon dungeon;
    private Player player;
    private final List<Projectile> projectiles = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();
    private final List<Pickup> pickups = new ArrayList<>();
    private final List<DamageNumber> damageNumbers = new ArrayList<>();
    private final List<TossedCoin> tossedCoins = new ArrayList<>();
    private final List<BeamEffect> beams = new ArrayList<>();

    // Reusable scratch cleanup buffers (eliminates iterator & GC churn inside 60 FPS loop)
    private final List<Enemy> enemiesToRemove = new ArrayList<>();
    private final List<Projectile> projectilesToRemove = new ArrayList<>();
    private final List<Pickup> pickupsToRemove = new ArrayList<>();
    private final List<Pickup> pendingPickupsToAdd = new ArrayList<>();
    private final List<TossedCoin> coinsToRemove = new ArrayList<>();
    private final List<Particle> particlesToRemove = new ArrayList<>();
    private final List<DamageNumber> damageNumsToRemove = new ArrayList<>();
    private final List<BeamEffect> beamsToRemove = new ArrayList<>();

    private double camX, camY;
    private double cameraZoom = 1.0;
    private double letterboxPx = 0.0;
    private volatile CutsceneMode cutsceneMode = CutsceneMode.NONE;
    private double cutsceneTimer = 0.0;
    private double cutsceneFocusX = 0.0;
    private double cutsceneFocusY = 0.0;
    private boolean cutsceneDialogueActive = false;
    private boolean stage0CutsceneDone = false;
    private boolean stage7CutsceneDone = false;
    private boolean stage8IntroDone = false;
    private CourtyardBossEnemy defeatedCourtyardBoss = null;
    private boolean showDetailedItemTooltip = false;
    private Pickup lastInspectedPickup = null;

    private volatile boolean foregroundActive = false;
    private boolean victory = false;
    private double hitstopTimer = 0;
    private double impactFrameTimer = 0;
    private double impactX = 0;
    private double impactY = 0;
    private double transitionAlpha = 0;
    private volatile int fps;

    private Runnable onReturnToTitle;
    private Runnable onQuit;

    public Game(InputHandler input, SpriteManager sprites) {
        this(input, sprites, new Renderer());
    }

    public Game(InputHandler input, SpriteManager sprites, Renderer renderer) {
        this.input = input;
        this.sprites = sprites;
        this.renderer = renderer;
        this.hud = new HUD(sprites);
        this.weaponShop = new WeaponShop(sprites);
        startNewRun("Vanguard", PlayerClass.KNIGHT);
    }

    public void setLifecycleCallbacks(Runnable onReturnToTitle, Runnable onQuit) {
        this.onReturnToTitle = onReturnToTitle;
        this.onQuit = onQuit;
    }

    public void setForegroundActive(boolean active) {
        this.foregroundActive = active;
        if (!active) {
            input.releaseAll();
            pauseMenu.close();
            playtestMenu.close();
            weaponShop.setOpen(false);
        }
    }

    public synchronized void startNewRun(String heroName, PlayerClass playerClass) {
        DialogueRegistry.resetTriggeredEvents();
        CampaignSaveState.resetForNewRun();
        dungeon = new Dungeon(sprites, renderer, 1);
        Room firstRoom = dungeon.getCurrentRoom();
        int floorY = (firstRoom.getMap().getRows() - 2) * Constants.TILE;
        player = new Player(sprites, 2 * Constants.TILE + 16, floorY - 28, heroName, playerClass);
        player.addGold(40);
        clearTransientState();
        camX = 0;
        camY = 0;
        stage0CutsceneDone = false;
        stage7CutsceneDone = false;
        stage8IntroDone = false;
        moonArchiveBannerTimer = 0.0;
        victory = false;
        transitionAlpha = 0.75;
        onEnterRoom(firstRoom);
    }

    private void resetLocksAndCutscenes() {
        cutsceneMode = CutsceneMode.NONE;
        cutsceneTimer = 0.0;
        cutsceneDialogueActive = false;
        cameraZoom = 1.0;
        letterboxPx = 0.0;
        hitstopTimer = 0.0;
        impactFrameTimer = 0.0;
        dialogueBox.cancel();
        weaponShop.setOpen(false);
        pauseMenu.close();
        playtestMenu.close();
        loreJournalOverlay.close();
        input.releaseAll();
        if (dungeon != null && dungeon.getCurrentRoom() != null && dungeon.getCurrentRoom().getKingAldricNpc() != null) {
            dungeon.getCurrentRoom().getKingAldricNpc().setBladeRaised(false);
        }
    }

    private void clearTransientState() {
        projectiles.clear();
        particles.clear();
        pickups.clear();
        damageNumbers.clear();
        tossedCoins.clear();
        beams.clear();
        enemiesToRemove.clear();
        projectilesToRemove.clear();
        pickupsToRemove.clear();
        pendingPickupsToAdd.clear();
        coinsToRemove.clear();
        particlesToRemove.clear();
        damageNumsToRemove.clear();
        beamsToRemove.clear();
        resetLocksAndCutscenes();
        defeatedCourtyardBoss = null;
    }

    /** Lock-free EDT request: queued and executed safely at the start of Game.update(). */
    public void requestSkipRoom() {
        pendingRoomSkip.set(true);
    }

    /** Lock-free EDT request: queued and executed safely at the start of Game.update(). */
    public void requestWarpToStage(int targetStage) {
        pendingStageWarp.set(targetStage);
    }

    /** Lock-free EDT request: jumps straight to Stage Boss chamber and spawns the Boss immediately. */
    public void requestWarpToBoss(int bossStage) {
        pendingBossWarp.set(bossStage);
    }

    /** Lock-free EDT request: grants Gold safely on the game update thread. */
    public void requestGrantGold(int amount) {
        if (amount > 0) pendingGoldGrant.addAndGet(amount);
    }

    /** Lock-free EDT request: restores full HP, MP, dashes & ammo on the game update thread. */
    public void requestFullRestore() {
        pendingFullRestore.set(true);
    }

    /** Lock-free EDT request: drops a Weapon/Consumable Pickup beside the player next update tick. */
    public void requestSpawnItem(int catalogIdx) {
        pendingSpawnItems.add(catalogIdx);
    }

    /** Developer [TEST] Skip Room: clears waves immediately, stops battle BGM, advances or triggers post-boss state. */
    public synchronized void skipCurrentRoom() {
        Room current = dungeon.getCurrentRoom();
        if (current == null) return;
        resetLocksAndCutscenes();

        if (!current.isCleared() && current.isStageEndRoom() && !current.isFinalBossRoom()) {
            // Skipping inside a Stage End Boss room clears the waves/boss, stops combat music & spawns the Post-Stage NPC!
            current.forceClearAllWavesForSkip();
            if (current.getCourtyardBoss() != null) {
                defeatedCourtyardBoss = current.getCourtyardBoss();
                defeatedCourtyardBoss.setDefeatedKneeling(true);
                stage7CutsceneDone = true;
            }
            projectiles.clear();
            syncBgm(current);
            SoundManager.play(SoundManager.Sound.ROOM_CLEAR);
            return;
        }

        if (current.isFinalBossRoom()) {
            current.forceClearAllWavesForSkip();
            projectiles.clear();
            victory = true;
            SoundManager.setBgmTheme(SoundManager.BgmTheme.TAVERN);
            SoundManager.play(SoundManager.Sound.ROOM_CLEAR);
            return;
        }

        current.forceClearAllWavesForSkip();
        int nextIdx = dungeon.getCurrentRoomIndex() + 1;
        if (nextIdx < dungeon.getRoomCount()) {
            enterStage(nextIdx);
        }
    }

    /** Developer [TEST] Warp to Stage (0..8) with scaled baseline gold & equipment. */
    public synchronized void warpToStage(int targetStage) {
        resetLocksAndCutscenes();
        int clamped = Math.max(0, Math.min(Dungeon.TOTAL_STAGES, targetStage));
        victory = false;
        if (clamped >= 3 && player.getGold() < clamped * 45) {
            player.addGold(clamped * 45 - player.getGold());
        }
        if (clamped >= 4 && player.getConsumable(1) == null) {
            player.tryAddConsumable(Consumable.RAGE_TONIC);
        }
        if (clamped >= 5) {
            if (player.getMaxHealth() < 140) player.increaseMaxHp(30);
            player.heal(player.getMaxHealth());
            player.addBonusAttack(4);
            if (clamped >= 7 && player.getMeleeWeapon() != null && player.getMeleeWeapon().getBaseDamage() < 28) {
                player.swapWeapon(Weapon.createConsecratedHalberd());
            }
        }
        if (clamped == 0) {
            stage0CutsceneDone = false;
            DialogueRegistry.clearTriggeredEvent("S0_INTRO");
        }
        if (clamped == 1) {
            DialogueRegistry.clearTriggeredEvent("S1_BOSS_INTRO");
            DialogueRegistry.clearTriggeredEvent("S1_BOSS_ENRAGE");
        }
        if (clamped == 3) {
            DialogueRegistry.clearTriggeredEvent("S3_BOSS_INTRO");
            DialogueRegistry.clearTriggeredEvent("S3_BOSS_ENRAGE");
        }
        if (clamped == 5) {
            DialogueRegistry.clearTriggeredEvent("S5_BOSS_INTRO");
            DialogueRegistry.clearTriggeredEvent("S5_BOSS_ENRAGE");
        }
        if (clamped == 6) {
            DialogueRegistry.clearTriggeredEvent("S6_BOSS_INTRO");
            DialogueRegistry.clearTriggeredEvent("S6_BOSS_ENRAGE");
        }
        if (clamped == 7) {
            stage7CutsceneDone = false;
            DialogueRegistry.clearTriggeredEvent("S7_BOSS_INTRO");
            DialogueRegistry.clearTriggeredEvent("S7_BOSS_ENRAGE");
        }
        if (clamped == 8) {
            stage8IntroDone = false;
            DialogueRegistry.clearTriggeredEvent("S8_BOSS_PHASE2");
        }

        enterStage(dungeon.getStageStartIndex(clamped));
    }

    /** Developer Jump to Stage Boss (Stages 1, 2-Observatory, 3, 5, 6, 7 & Stage 8-4 Final Boss). */
    public synchronized void warpToBoss(int targetStage) {
        resetLocksAndCutscenes();
        if (targetStage == 2) {
            victory = false;
            CampaignSaveState.resetForNewRun();
            CampaignSaveState.markHatchDiscovered();
            DialogueRegistry.clearTriggeredEvent("WINSTON_BOSS_INTRO_FULL");
            DialogueRegistry.clearTriggeredEvent("WINSTON_PHASE2");
            player.fullRestoreCheat();
            int st2Idx = dungeon.getStageStartIndex(2);
            enterStage(st2Idx);
            Room st2Room = dungeon.getCurrentRoom();
            if (st2Room.getLunarHatch() != null) st2Room.getLunarHatch().setDoorOpenProgress(1.0);
            enterForgottenObservatory(st2Room);
            activateObservatorySecurityBoss(dungeon.getCurrentRoom());
            return;
        }
        int st = (targetStage <= 1) ? 1 : ((targetStage >= 8) ? 8 : targetStage);
        if (st == 4) st++;
        victory = false;
        if (st >= 3 && player.getGold() < st * 45) {
            player.addGold(st * 45 - player.getGold());
        }
        if (st >= 5 && player.getMaxHealth() < 150) {
            player.increaseMaxHp(30);
        }
        player.fullRestoreCheat();
        if (st >= 7 && player.getMeleeWeapon() != null && player.getMeleeWeapon().getBaseDamage() < 28) {
            player.swapWeapon(Weapon.createConsecratedHalberd());
        }
        stage7CutsceneDone = false;
        stage8IntroDone = false;
        DialogueRegistry.clearTriggeredEvent("S" + st + "_BOSS_INTRO");
        DialogueRegistry.clearTriggeredEvent("S" + st + "_BOSS_ENRAGE");
        DialogueRegistry.clearTriggeredEvent("S8_BOSS_PHASE2");

        int bossRoomIdx = dungeon.getStageStartIndex(st);
        for (int i = 0; i < dungeon.getRoomCount(); i++) {
            Room r = dungeon.getRoom(i);
            if (r.getStageNumber() == st && r.isStageEndRoom()) {
                bossRoomIdx = i;
                break;
            }
        }
        enterStage(bossRoomIdx);
        Room bossRm = dungeon.getCurrentRoom();
        if (bossRm != null && !bossRm.isCleared()) {
            bossRm.skipPreBossWavesToBoss();
            syncBgm(bossRm);
        }
    }

    public CutsceneMode getCutsceneMode() { return cutsceneMode; }
    public double getCameraZoom() { return cameraZoom; }
    public double getLetterboxPx() { return letterboxPx; }
    public DialogueBox getDialogueBox() { return dialogueBox; }

    public synchronized void triggerStage7DoorCutscenePreview() {
        Room r = dungeon.getCurrentRoom();
        if (!r.isStage7BossRoom()) return;
        dialogueBox.cancel();
        cutsceneDialogueActive = false;
        CourtyardBossEnemy cb = r.getCourtyardBoss();
        if (cb != null) {
            cb.setDefeatedKneeling(true);
            defeatedCourtyardBoss = cb;
        }
        BuildingStructure door = r.getGrandCastleDoor();
        cutsceneMode = CutsceneMode.STAGE7_DOOR_OPEN;
        cutsceneTimer = 0.85;
        cutsceneFocusX = (door != null) ? (door.getX() + 125) : ((cb != null) ? cb.getCenterX() : player.getCenterX());
        cutsceneFocusY = (door != null) ? (door.getGroundY() - 62) : ((cb != null) ? cb.getCenterY() : player.getCenterY());
        cameraZoom = 1.38;
        letterboxPx = 50.0;
    }

    private void syncBgm(Room room) {
        if (room == null) return;
        if (room.isObservatoryRoom()) {
            SoundManager.setBgmTheme(room.hasActiveWinstonBoss() ? SoundManager.BgmTheme.BATTLE : SoundManager.BgmTheme.AMBIENT);
            return;
        }
        boolean isFinal = room.isFinalBossRoom();
        FinalCitadelBossEnemy fb = room.getFinalBoss();
        boolean inCut = (cutsceneMode == CutsceneMode.STAGE8_THRONE_INTRO || (fb != null && fb.isSeatedInCutscene()));
        boolean isStageBoss = (!isFinal && room.getRoomNumber() == 5
                && (room.getStageNumber() == 1 || room.getStageNumber() == 3
                || room.getStageNumber() == 5 || room.getStageNumber() == 6
                || room.getStageNumber() == 7));
        SoundManager.BgmTheme theme = SoundManager.themeForStage(
                room.getStageNumber(), isStageBoss, isFinal, inCut, room.isCleared());
        SoundManager.setBgmTheme(theme);
    }

    public void setFps(int fps) { this.fps = fps; }
    public void setCameraX(double x) { this.camX = x; }
    public Dungeon getDungeon() { return dungeon; }
    public Player getPlayer() { return player; }
    public PauseMenuOverlay getPauseMenu() { return pauseMenu; }
    public PlaytestMenuOverlay getPlaytestMenu() { return playtestMenu; }
    public LoreJournalOverlay getLoreJournalOverlay() { return loreJournalOverlay; }
    public boolean isWeaponShopOpen() { return weaponShop.isOpen(); }
    public void closeWeaponShop() {
        String farewellId = weaponShop.closeWithFarewell(player);
        emitMerchantFarewellToast(farewellId);
    }

    private void emitMerchantFarewellToast(String farewellId) {
        if (player == null || farewellId == null) return;
        Room rm = (dungeon != null) ? dungeon.getCurrentRoom() : null;
        NPC m = (rm != null) ? rm.getMerchantNpc() : null;
        double tx = (m != null) ? m.getCenterX() : player.getCenterX();
        double ty = (m != null) ? (m.getY() - 16) : (player.getY() - 16);
        String line = DialogueRegistry.getFirstText(farewellId, player.getHeroName(), player.getPlayerClass(),
                "Safe travels, " + player.getHeroName() + ".");
        if (line.length() > 54) line = line.substring(0, 52) + "..";
        damageNumbers.add(new DamageNumber(tx, ty, "\"" + line + "\"", new Color(0xffa63b), false));
    }
    public boolean isNonCutsceneDialogueOpen() { return cutsceneMode == CutsceneMode.NONE && dialogueBox.isOpen(); }
    public void closeDialogue() { dialogueBox.close(); }

    public void requestReturnToTitle() {
        pauseMenu.close();
        weaponShop.setOpen(false);
        dialogueBox.close();
        if (onReturnToTitle != null) {
            onReturnToTitle.run();
        }
    }

    public void requestQuit() {
        if (onQuit != null) onQuit.run();
        else System.exit(0);
    }

    public synchronized void update(double dt) {
        if (!foregroundActive) return;
        input.poll();

        int grantG = pendingGoldGrant.getAndSet(0);
        if (grantG > 0 && player != null) {
            player.addGold(grantG);
            damageNumbers.add(new DamageNumber(player.getCenterX(), player.getY() - 10, "+" + grantG + " G", new Color(0xfabc2a), true));
            SoundManager.play(SoundManager.Sound.COIN);
        }
        if (pendingFullRestore.getAndSet(false) && player != null) {
            player.fullRestoreCheat();
            damageNumbers.add(new DamageNumber(player.getCenterX(), player.getY() - 10, "FULL RESTORE!", new Color(0x62db58), true));
            SoundManager.play(SoundManager.Sound.POTION_DRINK);
        }
        Integer spawnIdx;
        while ((spawnIdx = pendingSpawnItems.poll()) != null) {
            spawnCatalogItemBesidePlayer(spawnIdx);
        }

        int bossTarget = pendingBossWarp.getAndSet(-1);
        if (bossTarget >= 0) {
            warpToBoss(bossTarget);
            return;
        }
        int warpTarget = pendingStageWarp.getAndSet(-1);
        if (warpTarget >= 0) {
            warpToStage(warpTarget);
            return;
        }
        if (pendingRoomSkip.getAndSet(false)) {
            skipCurrentRoom();
            return;
        }

        if (transitionAlpha > 0) {
            transitionAlpha = Math.max(0, transitionAlpha - dt * 1.9);
        }
        if (moonArchiveBannerTimer > 0 && !dialogueBox.isOpen()) {
            moonArchiveBannerTimer = Math.max(0.0, moonArchiveBannerTimer - dt);
        }
        if (pauseMenu.isOpen() || playtestMenu.isOpen() || loreJournalOverlay.isOpen()) {
            return;
        }
        if (player.isDead() || victory) {
            if (input.wasPressed(Action.RESTART)) {
                requestReturnToTitle();
            }
            return;
        }

        Room currentRoom = dungeon.getCurrentRoom();

        // Merchant Shop Overlay (Weapons + Consumables)
        if (weaponShop.isOpen()) {
            weaponShop.handleWheel(input.getWheelDelta());
            boolean escShop = input.wasPressed(Action.PAUSE);
            if (escShop) {
                closeWeaponShop();
                return;
            }
            weaponShop.handleInput(
                    input.wasPressed(Action.UP),
                    input.wasPressed(Action.DOWN),
                    input.wasPressed(Action.LEFT),
                    input.wasPressed(Action.RIGHT),
                    input.wasPressed(Action.RESTART) || input.wasPressed(Action.INTERACT),
                    false,
                    input.getMouseX(), input.getMouseY(), input.wasLeftPressed(),
                    player
            );
            // Spawn any weapon displaced by shop swaps cleanly onto the floor
            for (Weapon dropped : player.pollDroppedWeapons()) {
                pickups.add(Pickup.createWeapon(sprites, player.getCenterX() + 18, player.getY(), dropped));
            }
            return;
        }

        // Handle live in-game letterbox cutscenes & zoom controller
        if (cutsceneMode != CutsceneMode.NONE) {
            updateCutscene(dt, currentRoom);
            return;
        }

        // Smoothly retract any residual zoom / letterbox bars outside cutscenes
        if (Math.abs(1.0 - cameraZoom) < 0.002) {
            cameraZoom = 1.0;
        } else {
            cameraZoom += (1.0 - cameraZoom) * Math.min(1.0, dt * 8.0);
        }
        letterboxPx = Math.max(0.0, letterboxPx - dt * 150.0);

        // Non-cutscene Post-Stage / Boss / NPC DialogueBox (suspends combat & hazards while active)
        if (dialogueBox.isOpen()) {
            dialogueBox.update(dt);
            int slotNum = input.wasPressed(Action.SLOT_1) ? 1 : (input.wasPressed(Action.SLOT_2) ? 2 : (input.wasPressed(Action.SLOT_3) ? 3 : -1));
            dialogueBox.handleInput(
                    input.wasPressed(Action.UP),
                    input.wasPressed(Action.DOWN),
                    input.wasPressed(Action.RESTART) || input.wasPressed(Action.INTERACT) || input.wasPressed(Action.JUMP),
                    input.wasPressed(Action.PAUSE),
                    slotNum,
                    input.getMouseX(), input.getMouseY(), input.wasLeftPressed()
            );
            currentRoom.updateVisualsOnly(dt);
            return;
        }

        if (hitstopTimer > 0) {
            hitstopTimer = Math.max(0, hitstopTimer - dt);
            impactFrameTimer = Math.max(0, impactFrameTimer - dt);
            renderer.updateShake(dt);
            return;
        }
        impactFrameTimer = Math.max(0, impactFrameTimer - dt);
        renderer.updateShake(dt);

        // Strict 4-Slot Hotbar: [1] Melee, [2] Ranged, [Q/Wheel] toggle Melee<->Ranged, [3]/[4] Use Consumables
        if (input.wasPressed(Action.SWITCH_WEAPON) || input.getWheelDelta() != 0) player.switchWeapon(1);
        if (input.wasPressed(Action.SLOT_1)) player.setWeaponSlot(0);
        if (input.wasPressed(Action.SLOT_2)) player.setWeaponSlot(1);
        if (input.wasPressed(Action.SLOT_3)) player.useConsumableSlot(0, particles, damageNumbers);
        if (input.wasPressed(Action.SLOT_4)) player.useConsumableSlot(1, particles, damageNumbers);

        // [E] Interact -> Grand Castle Door (7-5) -> Choice-Based Weapon/Consumable Swap -> Merchant -> Post-Stage NPC -> Chest
        if (input.wasPressed(Action.INTERACT)) {
            handleInteract(currentRoom);
        }

        // [I] Toggle detailed weapon/item comparison window (auto-hides when walking away or changing item)
        Pickup nearPickup = findNearestInteractablePickup();
        if (nearPickup == null || nearPickup != lastInspectedPickup) {
            showDetailedItemTooltip = false;
            lastInspectedPickup = nearPickup;
        } else if (input.wasPressed(Action.INSPECT)) {
            showDetailedItemTooltip = !showDetailedItemTooltip;
            SoundManager.play(SoundManager.Sound.UI_CLICK);
        }

        currentRoom.update(dt);
        currentRoom.updateEnvironmentHazards(dt, player, particles, damageNumbers);
        for (TrainingDummy td : currentRoom.getTrainingDummies()) td.update(dt);
        TrainingTurret turret = currentRoom.getTrainingTurret();
        if (turret != null) turret.update(dt, player, projectiles, particles);
        syncBgm(currentRoom);

        TileMap map = currentRoom.getMap();
        List<Rectangle> extraPlats = currentRoom.getStructurePlatforms();
        boolean outdoor = currentRoom.isOutdoor();

        int mouseWorldX = input.getWorldMouseX() + (int) Math.round(camX);
        int mouseWorldY = input.getWorldMouseY() + (int) Math.round(camY);

        boolean leftDown = input.isDown(Action.LEFT);
        boolean rightDown = input.isDown(Action.RIGHT);
        boolean jumpPressed = input.wasPressed(Action.JUMP) || input.wasPressed(Action.UP);
        boolean dashPressed = input.wasRightPressed();

        if (leftDown || rightDown || jumpPressed || dashPressed) {
            currentRoom.notifyTutorialMoveOrDash();
        }

        player.update(dt,
                leftDown, rightDown,
                input.isDown(Action.JUMP) || input.isDown(Action.UP),
                jumpPressed,
                input.isDown(Action.DOWN),
                dashPressed,
                mouseWorldX, mouseWorldY,
                projectiles, particles, currentRoom.getEnemies(), damageNumbers);

        map.resolveCollisions(player, dt, player.isDroppingThroughPlatform(), extraPlats, outdoor);

        // Class Signature (Supports Scholar Press vs Hold Charge!)
        if (player.handleSignatureInput(input.wasSignaturePressed(), input.isSignatureDown(), dt,
                map, extraPlats, currentRoom.getEnemies(), tossedCoins, projectiles, particles, damageNumbers, beams, renderer)) {
            currentRoom.notifyTutorialSignature();
        }
        if (input.wasReloadPressed()) {
            player.tryReload();
        }
        if (input.wasPressed(Action.PARRY)) {
            player.tryParry(projectiles, currentRoom.getEnemies(), particles, damageNumbers, renderer);
        }

        player.checkActiveParry(projectiles, currentRoom.getEnemies(), particles, damageNumbers, renderer);
        if (player.consumeParrySuccessFlag()) {
            currentRoom.notifyTutorialParryReflect();
        }
        if (player.consumeParryImpactTriggered()) {
            hitstopTimer = 0.065;
            impactFrameTimer = 0.065;
            impactX = player.getLastParryX();
            impactY = player.getLastParryY();
        }

        if (map.checkHazard(player.getBounds()) && !player.isInvulnerable()) {
            player.setVelocity(player.getVx() * 0.5, -360);
            if (!PlaytestCheats.isGodMode()) {
                player.takeDamage(15);
                if (player.consumeShieldBlockedPop()) {
                    damageNumbers.add(new DamageNumber(player.getCenterX(), player.getY() - 6, "SHIELDED!", new Color(0xfabc2a), true));
                } else {
                    damageNumbers.add(new DamageNumber(player.getCenterX(), player.getY() - 4, "-15", Color.RED, false));
                }
            }
        }

        TrainingDummy nearestDummy = null;
        double bestDummyDist = Double.MAX_VALUE;
        for (TrainingDummy td : currentRoom.getTrainingDummies()) {
            double d = Math.hypot(td.getCenterX() - player.getCenterX(), td.getCenterY() - player.getCenterY());
            if (d < bestDummyDist) { bestDummyDist = d; nearestDummy = td; }
        }
        int preHits = (nearestDummy != null) ? nearestDummy.getHitCount() : 0;
        player.handleAttackInput(input.isLeftDown(), dt, map, projectiles, particles,
                currentRoom.getEnemies(), damageNumbers, tossedCoins, beams, renderer, nearestDummy, null);
        if (nearestDummy != null && nearestDummy.getHitCount() > preHits) {
            currentRoom.notifyTutorialSwitchOrHit();
        }

        coinsToRemove.clear();
        for (int i = 0; i < tossedCoins.size(); i++) {
            TossedCoin c = tossedCoins.get(i);
            c.update(dt, map);
            if (!c.isActive()) coinsToRemove.add(c);
        }
        if (!coinsToRemove.isEmpty()) tossedCoins.removeAll(coinsToRemove);

        updateEnemies(dt, currentRoom, map, extraPlats, outdoor);
        updateProjectiles(dt, currentRoom, map, turret);
        updatePickups(dt, map);

        if (currentRoom.isObservatoryRoom() && !CampaignSaveState.isWinstonDefeated()
                && !currentRoom.hasActiveWinstonBoss() && !dialogueBox.isOpen()
                && player.getCenterX() >= 36 * Constants.TILE) {
            activateObservatorySecurityBoss(currentRoom);
        }

        updateEffectsAndTrim(dt);
        enforceEntityCaps();

        // Transition logic: Stage 7-5 uses central Grand Castle Entrance Door; others use right-edge beam!
        if (currentRoom.isCleared() && !currentRoom.isFinalBossRoom() && !currentRoom.isObservatoryRoom()) {
            boolean shouldAdvance = false;
            if (currentRoom.isStage7BossRoom()) {
                BuildingStructure door = currentRoom.getGrandCastleDoor();
                if (door != null && door.getDoorOpenProgress() >= 0.90
                        && player.getBounds().intersects(currentRoom.getGrandCastleDoorEntryZone())) {
                    shouldAdvance = true;
                }
            } else if (player.getBounds().intersects(currentRoom.getRightExitZone())) {
                shouldAdvance = true;
            }
            if (shouldAdvance) {
                int nextIdx = dungeon.getCurrentRoomIndex() + 1;
                if (nextIdx < dungeon.getRoomCount()) {
                    enterStage(nextIdx);
                    return;
                }
            }
        }

        // Smooth Camera Lerp
        double targetCamX = player.getCenterX() - Constants.VIEW_W / 2.0 + Math.cos(player.getAimAngle()) * 42.0;
        double targetCamY = player.getCenterY() - Constants.VIEW_H / 2.0 + Math.sin(player.getAimAngle()) * 24.0;
        updateCameraClamped(map, targetCamX, targetCamY, dt, 10.0);
    }

    private void handleInteract(Room currentRoom) {
        // 1. Open Central Grand Castle Door transition in Stage 7-5
        if (currentRoom.isStage7BossRoom() && currentRoom.isCleared() && currentRoom.getGrandCastleDoor() != null
                && currentRoom.getGrandCastleDoor().getDoorOpenProgress() >= 0.90
                && currentRoom.getGrandCastleDoorEntryZone().contains(player.getCenterX(), player.getCenterY())) {
            int nextIdx = dungeon.getCurrentRoomIndex() + 1;
            if (nextIdx < dungeon.getRoomCount()) enterStage(nextIdx);
            return;
        }

        // 1b. Stage 2 Optional Buried Lunar Hatch & Forgotten Observatory Interactions
        if (currentRoom.getLunarHatch() != null
                && currentRoom.isNearLunarHatch(player.getCenterX(), player.getCenterY())) {
            player.cancelBowCharge();
            if (!CampaignSaveState.isWinstonHatchDiscovered()) {
                CampaignSaveState.markHatchDiscovered();
                currentRoom.getLunarHatch().setDoorOpenProgress(1.0);
                SoundManager.play(SoundManager.Sound.DOOR_UNLOCK);
                List<DialogueBox.Line> hLines = DialogueRegistry.getLines("WINSTON_HATCH", player.getHeroName(), player.getPlayerClass());
                dialogueBox.start(hLines, () -> enterForgottenObservatory(currentRoom));
            } else {
                enterForgottenObservatory(currentRoom);
            }
            return;
        }
        if (currentRoom.isObservatoryRoom()) {
            // Priority A: Disable nearby Phase 2 Observatory Pylon via [E]
            java.util.List<Enemy> __el792 = currentRoom.getEnemies(); for (int __ei792 = 0; __ei792 < __el792.size(); __ei792++) { Enemy e = __el792.get(__ei792); if (e == null) continue;
                if (e instanceof ObservatoryPylonEnemy) {
                    ObservatoryPylonEnemy py = (ObservatoryPylonEnemy) e;
                    if (py.isPlayerNearbyForShutdown(player.getCenterX(), player.getCenterY())) {
                        py.disableByInteract(particles, damageNumbers);
                        return;
                    }
                }
            }
            // Priority B: Moon Archive Console (WINSTON_ORIGIN recording)
            if (!currentRoom.hasActiveWinstonBoss()
                    && currentRoom.isNearMoonArchiveConsole(player.getCenterX(), player.getCenterY())
                    && currentRoom.getObservatoryWinstonNpc() != null) {
                player.cancelBowCharge();
                currentRoom.getObservatoryWinstonNpc().startDialogue(dialogueBox, player.getHeroName(), player.getPlayerClass(), null, null);
                return;
            }
            // Priority C: Archive Core security trigger
            if (!currentRoom.hasActiveWinstonBoss() && !CampaignSaveState.isWinstonDefeated()
                    && currentRoom.isNearObservatoryCore(player.getCenterX(), player.getCenterY())) {
                player.cancelBowCharge();
                activateObservatorySecurityBoss(currentRoom);
                return;
            }
            // Priority D: Climb back up West Ladder to Weeping Woods (allowed any time, even mid-fight!)
            if (currentRoom.isNearObservatoryExitLadder(player.getCenterX(), player.getCenterY())) {
                player.cancelBowCharge();
                exitForgottenObservatory(currentRoom);
                return;
            }
        }

        // 2. Choice-Based [E] Pickup Swap for Weapons & Overflow Consumables
        Pickup nearestDrop = findNearestInteractablePickup();
        if (nearestDrop != null) {
            if (nearestDrop.getType() == Pickup.Type.WEAPON && nearestDrop.getWeapon() != null) {
                Weapon incoming = nearestDrop.getWeapon();
                Weapon displaced = player.swapWeapon(incoming);
                nearestDrop.collect();
                pickups.remove(nearestDrop);
                SoundManager.play(SoundManager.Sound.CHEST_OPEN);
                damageNumbers.add(new DamageNumber(player.getCenterX(), player.getY() - 8,
                        "EQUIPPED " + incoming.getName(), incoming.getRarity().color, true));
                if (displaced != null) {
                    pickups.add(Pickup.createWeapon(sprites, nearestDrop.getX(), nearestDrop.getY(), displaced));
                }
                return;
            } else if (nearestDrop.getType() == Pickup.Type.CONSUMABLE && nearestDrop.getConsumable() != null) {
                Consumable displaced = player.swapConsumable(nearestDrop.getConsumable());
                nearestDrop.collect();
                pickups.remove(nearestDrop);
                SoundManager.play(SoundManager.Sound.PURCHASE);
                damageNumbers.add(new DamageNumber(player.getCenterX(), player.getY() - 8,
                        "+ " + nearestDrop.getConsumable().displayName, nearestDrop.getConsumable().color, false));
                if (displaced != null) {
                    pickups.add(Pickup.createConsumable(sprites, nearestDrop.getX(), nearestDrop.getY(), displaced));
                }
                return;
            }
        }

        // 3. Floor-Restricted Merchant Outpost Shop (Merrick class-reactive greeting -> shop)
        if (currentRoom.hasMerchant()) {
            NPC m = currentRoom.getMerchantNpc();
            if (m != null && m.isPlayerNearby(player.getCenterX(), player.getCenterY())) {
                player.cancelBowCharge();
                m.startDialogue(dialogueBox, player.getHeroName(), player.getPlayerClass(), null,
                        () -> weaponShop.openForPlayer(player));
                return;
            }
        }

        // 4. Interactive Post-Stage Lore NPC ([E] Talk)
        NPC postNpc = currentRoom.getPostStageNpc();
        if (postNpc != null && postNpc.isPlayerNearby(player.getCenterX(), player.getCenterY())) {
            player.cancelBowCharge();
            Runnable onTalked = (postNpc.getRole() == NPC.Role.STAGE8_PRINCESS_ISOLDE)
                    ? () -> {
                        victory = true;
                        SoundManager.play(SoundManager.Sound.ROOM_CLEAR);
                    }
                    : null;
            postNpc.startDialogue(dialogueBox, player.getHeroName(), player.getPlayerClass(), onTalked, null);
            return;
        }

        // 4b. Other Stage NPCs (King Aldric, Instructor Gareth in Stage 0)
        for (NPC npc : currentRoom.getNpcs()) {
            if (npc != currentRoom.getMerchantNpc() && npc != postNpc
                    && npc.isPlayerNearby(player.getCenterX(), player.getCenterY())) {
                player.cancelBowCharge();
                npc.startDialogue(dialogueBox, player.getHeroName(), player.getPlayerClass(), null, null);
                return;
            }
        }

        // 4c. Stage Interactive Props & Lore Plaques ([E] Inspect / Activate)
        String propEvent = currentRoom.tryInteractStageProp(player, particles, damageNumbers);
        if (propEvent != null) {
            if (!propEvent.isEmpty()) {
                player.cancelBowCharge();
                List<DialogueBox.Line> plaqueLines = DialogueRegistry.getLines(propEvent, player.getHeroName(), player.getPlayerClass());
                if (!plaqueLines.isEmpty()) {
                    dialogueBox.start(plaqueLines, null);
                }
            }
            return;
        }

        // 5. Chest (leaves dropped Weapon on the ground for stat comparison — NO auto-equip!)
        if (currentRoom.getChest() != null) {
            pickups.addAll(currentRoom.getChest().tryOpen(player.getCenterX(), player.getCenterY()));
        }
    }

    private Pickup findNearestInteractablePickup() {
        Pickup best = null;
        double bestDist = Double.MAX_VALUE;
        for (Pickup p : pickups) {
            if ((p.getType() == Pickup.Type.WEAPON || p.getType() == Pickup.Type.CONSUMABLE)
                    && p.isPlayerNearForInteract(player.getCenterX(), player.getCenterY())) {
                double d = Math.hypot(p.getX() - player.getCenterX(), p.getY() - player.getCenterY());
                if (d < bestDist) {
                    bestDist = d;
                    best = p;
                }
            }
        }
        return best;
    }

    private void removeEnemyProjectiles() {
        for (int i = projectiles.size() - 1; i >= 0; i--) {
            if (projectiles.get(i).getOwner() == Projectile.Owner.ENEMY) {
                projectiles.remove(i);
            }
        }
    }

    private void updateEnemies(double dt, Room room, TileMap map, List<Rectangle> extraPlats, boolean outdoor) {
        List<Enemy> roomEnemies = room.getEnemies();
        enemiesToRemove.clear();
        boolean triggerStage7 = false;
        CourtyardBossEnemy stage7Boss = null;
        boolean triggerIsoldeRescue = false;
        String pendingBossIntroId = null;
        String pendingBossEnrageId = null;
        String pendingBossDefeatId = null;
        Enemy pendingBossActor = null;
        FinalCitadelBossEnemy pendingPhase2Boss = null;
        boolean pendingWinstonDefeated = false;

        for (int i = 0; i < roomEnemies.size(); i++) {
            Enemy e = roomEnemies.get(i);
            if (e.isDead()) {
                pickups.addAll(e.spawnDeathLoot());
                enemiesToRemove.add(e);
                if (e.getBossBarTitle() != null) {
                    room.clearBossArenaEffects();
                }

                if (e instanceof CourtyardBossEnemy && !stage7CutsceneDone && room.isStage7BossRoom()) {
                    stage7CutsceneDone = true;
                    stage7Boss = (CourtyardBossEnemy) e;
                    triggerStage7 = true;
                } else if (e instanceof FinalCitadelBossEnemy) {
                    room.setPrincessRescued(true);
                    triggerIsoldeRescue = true;
                } else if (foregroundActive && e.getDefeatDialogueEventId() != null) {
                    String did = e.getDefeatDialogueEventId();
                    if (DialogueRegistry.tryMarkTriggered(did)) {
                        pendingBossDefeatId = did;
                        pendingBossActor = e;
                    }
                }
                continue;
            }

            e.setRoomContext(map, extraPlats, outdoor);
            e.setRoomAllies(roomEnemies, room);
            e.update(dt);
            e.updateAI(dt, player, projectiles, particles);
            map.resolveCollisions(e, dt, false, extraPlats, outdoor);
            map.clampEntityToPlayableBounds(e, outdoor);
            e.checkContactPlayer(player, damageNumbers);

            if (e instanceof WinstonBossEnemy) {
                WinstonBossEnemy wb = (WinstonBossEnemy) e;
                if (wb.consumeDefeatTransitionPending()) {
                    pendingWinstonDefeated = true;
                }
            }

            if (e instanceof FinalCitadelBossEnemy) {
                FinalCitadelBossEnemy fb = (FinalCitadelBossEnemy) e;
                fb.consumeEnrageDialoguePending();
                if (fb.consumePhase2TransitionPending()) {
                    pendingPhase2Boss = fb;
                }
            } else if (e.getBossBarTitle() != null) {
                if (e.tryConsumeIntroDialogue()) {
                    String iid = e.getIntroDialogueEventId();
                    if (iid != null && DialogueRegistry.tryMarkTriggered(iid)) {
                        pendingBossIntroId = iid;
                        pendingBossActor = e;
                    }
                }
                if (e.consumeEnrageDialoguePending()) {
                    String eid = e.getEnrageDialogueEventId();
                    if (eid != null && DialogueRegistry.tryMarkTriggered(eid)) {
                        pendingBossEnrageId = eid;
                        pendingBossActor = e;
                    }
                }
            }
        }
        if (!enemiesToRemove.isEmpty()) {
            roomEnemies.removeAll(enemiesToRemove);
        }
        if (pendingWinstonDefeated) {
            handleWinstonNonLethalDefeat(room);
        } else if (triggerStage7 && stage7Boss != null) {
            dialogueBox.cancel();
            defeatedCourtyardBoss = stage7Boss;
            defeatedCourtyardBoss.setDefeatedKneeling(true);
            startStage7PostBossCutscene(room);
        } else if (triggerIsoldeRescue) {
            dialogueBox.cancel();
            startIsoldeRescueCutscene(room);
        } else if (pendingPhase2Boss != null && DialogueRegistry.tryMarkTriggered("S8_BOSS_PHASE2")) {
            startStage8Phase2Cutscene(room, pendingPhase2Boss);
        } else if (pendingBossDefeatId != null && !dialogueBox.isOpen()) {
            triggerBossCombatDialogue(pendingBossDefeatId, pendingBossActor);
        } else if (pendingBossEnrageId != null && !dialogueBox.isOpen()) {
            triggerBossCombatDialogue(pendingBossEnrageId, pendingBossActor);
        } else if (pendingBossIntroId != null && !dialogueBox.isOpen()) {
            triggerBossCombatDialogue(pendingBossIntroId, pendingBossActor);
        }
    }

    private void triggerBossCombatDialogue(String eventId, Enemy boss) {
        removeEnemyProjectiles();
        List<DialogueBox.Line> lines = DialogueRegistry.getLines(eventId, player.getHeroName(), player.getPlayerClass());
        if (lines.isEmpty()) return;
        if (boss != null) {
            cutsceneFocusX = boss.getCenterX();
            cutsceneFocusY = boss.getCenterY() - 8;
        }
        dialogueBox.start(lines, () -> {
            player.grantPostCutsceneGrace(0.40);
            SoundManager.play(SoundManager.Sound.UI_CLICK);
        });
    }

    private void startStage8Phase2Cutscene(Room room, FinalCitadelBossEnemy boss) {
        removeEnemyProjectiles();
        cutsceneMode = CutsceneMode.FINAL_PHASE2_TRANSITION;
        cutsceneTimer = 0.0;
        cutsceneFocusX = boss.getCenterX();
        cutsceneFocusY = boss.getCenterY() - 10;
        cutsceneDialogueActive = true;

        List<DialogueBox.Line> lines = DialogueRegistry.getLines("S8_BOSS_PHASE2", player.getHeroName(), player.getPlayerClass());
        if (lines.isEmpty()) {
            lines.add(new DialogueBox.Line("S8_BOSS_PHASE2_001", "Seraphel", new Color(0xe35264), false,
                    "No... The seal is breaking. I can feel the heart stirring beneath me.", "seraphel_boss.png", null));
        }
        dialogueBox.start(lines, () -> {
            cutsceneDialogueActive = false;
            cutsceneMode = CutsceneMode.NONE;
            player.grantPostCutsceneGrace(0.45);
            SoundManager.play(SoundManager.Sound.UI_CLICK);
        });
    }

    private void startStage0KingIntroCutscene(Room room) {
        if (stage0CutsceneDone || !DialogueRegistry.tryMarkTriggered("S0_INTRO")) return;
        stage0CutsceneDone = true;
        projectiles.clear();
        NPC king = room.getKingAldricNpc();
        if (king != null) {
            king.setBladeRaised(true);
        }
        cutsceneMode = CutsceneMode.STAGE0_KING_INTRO;
        cutsceneTimer = 0.0;
        cutsceneFocusX = (king != null) ? king.getCenterX() : player.getCenterX();
        cutsceneFocusY = (king != null) ? (king.getCenterY() - 10) : (player.getCenterY() - 10);
        cutsceneDialogueActive = true;
        SoundManager.setBgmTheme(SoundManager.BgmTheme.TAVERN);

        List<DialogueBox.Line> lines = DialogueRegistry.getLines("S0_INTRO", player.getHeroName(), player.getPlayerClass());
        if (lines.isEmpty()) {
            Color kingCol = new Color(0xfabc2a);
            lines.add(new DialogueBox.Line("S0_INTRO_001", "King Aldric", kingCol, false,
                    "Welcome to Eldoria, young " + player.getPlayerClass().displayName + ".", "king_aldric.png", null));
        }

        dialogueBox.start(lines, () -> {
            cutsceneDialogueActive = false;
            cutsceneMode = CutsceneMode.NONE;
            if (king != null) {
                king.setBladeRaised(false);
            }
            SoundManager.play(SoundManager.Sound.UI_CLICK);
        });
    }

    private void startStage7PostBossCutscene(Room room) {
        projectiles.clear();
        BuildingStructure door = room.getGrandCastleDoor();
        if (door != null) {
            door.setDoorOpenProgress(0.0);
        }
        cutsceneMode = CutsceneMode.STAGE7_BOSS_DEFEAT;
        cutsceneTimer = 0.0;
        cutsceneFocusX = defeatedCourtyardBoss.getCenterX();
        cutsceneFocusY = defeatedCourtyardBoss.getCenterY() - 8;
        cutsceneDialogueActive = true;

        List<DialogueBox.Line> lines = DialogueRegistry.getSequenceLines(
                new String[]{"S7_BOSS_DEFEATED", "S7_BOSS_DOOR", "S7_CASTLE_DOOR"},
                player.getHeroName(), player.getPlayerClass());
        if (lines.isEmpty()) {
            lines.add(new DialogueBox.Line("S7_BOSS_DEFEATED_001", "Aureon", new Color(0xfabc2a), false,
                    "Beyond this door lies the truth the royal family buried.", "aureon_boss.png", null));
        }

        dialogueBox.start(lines, () -> {
            cutsceneDialogueActive = false;
            cutsceneMode = CutsceneMode.STAGE7_DOOR_OPEN;
            cutsceneTimer = 1.65;
            if (door != null) {
                cutsceneFocusX = door.getX() + 96;
                cutsceneFocusY = door.getGroundY() - 78;
            }
            SoundManager.play(SoundManager.Sound.DOOR_UNLOCK);
            renderer.addShake(0.45, 5);
        });
    }

    private void startStage8ThroneIntroCutscene(Room room) {
        if (stage8IntroDone) return;
        stage8IntroDone = true;
        projectiles.clear();
        FinalCitadelBossEnemy boss = room.getFinalBoss();
        double isoX = room.getPrincessIsoldeX() > 0 ? room.getPrincessIsoldeX() + 16 : 35 * Constants.TILE;
        double isoY = room.getPrincessIsoldeY() > 0 ? room.getPrincessIsoldeY() - 8 : 13 * Constants.TILE;
        double bossX = (boss != null) ? boss.getCenterX() : 42 * Constants.TILE;
        double bossY = (boss != null) ? boss.getCenterY() : 12 * Constants.TILE;
        double aldricX = 31 * Constants.TILE;
        double aldricY = isoY;

        cutsceneMode = CutsceneMode.STAGE8_THRONE_INTRO;
        cutsceneTimer = 0.0;
        cutsceneFocusX = isoX;
        cutsceneFocusY = isoY;
        cutsceneDialogueActive = true;
        stage8BossIntroQueued = true;
        SoundManager.setBgmTheme(SoundManager.BgmTheme.AMBIENT);

        List<DialogueBox.Line> lines = DialogueRegistry.getLines("S8_FINAL_CUTSCENE", player.getHeroName(), player.getPlayerClass());
        if (lines.isEmpty()) {
            lines.add(new DialogueBox.Line("S8_FINAL_CUTSCENE_003", "Isolde", new Color(0x96f2ff), false,
                    player.getHeroName() + "... You came.", "isolde.png", null));
        }

        dialogueBox.start(lines, () -> {
            room.setThroneAldricVisible(false);
            if (!stage8BossIntroQueued) {
                cutsceneDialogueActive = false;
                cutsceneMode = CutsceneMode.NONE;
                if (boss != null) boss.riseFromThrone();
                SoundManager.setBgmTheme(SoundManager.BgmTheme.FINAL_BOSS_METAL);
                return;
            }
            stage8BossIntroQueued = false;
            if (boss != null) {
                boss.riseFromThrone();
                cutsceneFocusX = boss.getCenterX();
                cutsceneFocusY = boss.getCenterY();
            }
            SoundManager.setBgmTheme(SoundManager.BgmTheme.FINAL_BOSS_METAL);
            renderer.addShake(0.50, 7);

            List<DialogueBox.Line> introLines = DialogueRegistry.getLines("S8_BOSS_INTRO", player.getHeroName(), player.getPlayerClass());
            if (!introLines.isEmpty()) {
                cutsceneDialogueActive = true;
                dialogueBox.start(introLines, () -> {
                    cutsceneDialogueActive = false;
                    cutsceneMode = CutsceneMode.NONE;
                    player.grantPostCutsceneGrace(0.45);
                });
            } else {
                cutsceneDialogueActive = false;
                cutsceneMode = CutsceneMode.NONE;
                player.grantPostCutsceneGrace(0.45);
            }
        });
        this.throneCutsceneBossX = bossX;
        this.throneCutsceneBossY = bossY;
        this.throneCutsceneIsoldeX = isoX;
        this.throneCutsceneIsoldeY = isoY;
        this.throneCutsceneAldricX = aldricX;
        this.throneCutsceneAldricY = aldricY;
    }

    private double throneCutsceneIsoldeX, throneCutsceneIsoldeY, throneCutsceneBossX, throneCutsceneBossY;
    private double throneCutsceneAldricX, throneCutsceneAldricY;
    private boolean stage8BossIntroQueued = false;

    private void startIsoldeRescueCutscene(Room room) {
        projectiles.clear();
        cutsceneMode = CutsceneMode.ISOLDE_RESCUED;
        cutsceneTimer = 0.0;
        double isoX = room.getPrincessIsoldeX() > 0 ? room.getPrincessIsoldeX() + 16 : player.getCenterX();
        double isoY = room.getPrincessIsoldeY() > 0 ? room.getPrincessIsoldeY() - 8 : player.getCenterY();
        this.throneCutsceneIsoldeX = isoX;
        this.throneCutsceneIsoldeY = isoY;
        cutsceneFocusX = isoX;
        cutsceneFocusY = isoY;
        cutsceneDialogueActive = true;
        SoundManager.setBgmTheme(SoundManager.BgmTheme.TAVERN);

        List<DialogueBox.Line> lines = DialogueRegistry.getSequenceLines(
                new String[]{"S8_BOSS_DEFEATED", "S8_ISOLDE_ENDING"},
                player.getHeroName(), player.getPlayerClass());
        if (lines.isEmpty()) {
            lines.add(new DialogueBox.Line("S8_ISOLDE_ENDING_001", "Isolde", new Color(0x96f2ff), false,
                    "It is over, " + player.getHeroName() + ". The covenant is broken.", "isolde.png", null));
        }
        dialogueBox.start(lines, () -> {
            cutsceneDialogueActive = false;
            cutsceneMode = CutsceneMode.NONE;
            room.spawnPostStageNpcIfNeeded();
            SoundManager.play(SoundManager.Sound.ROOM_CLEAR);
        });
    }

    private void spawnCatalogItemBesidePlayer(int catalogIdx) {
        if (player == null || catalogIdx < 0) return;
        List<Weapon> allWeapons = Weapon.getAllWeapons();
        double sx = Math.max(48.0, player.getCenterX() + ((catalogIdx % 2 == 0) ? 28.0 : -28.0));
        double sy = player.getY() - 4.0;
        if (catalogIdx < allWeapons.size()) {
            Weapon w = allWeapons.get(catalogIdx);
            pickups.add(Pickup.createWeapon(sprites, sx, sy, w));
            damageNumbers.add(new DamageNumber(sx, sy - 10, "+ " + w.getName(), w.getRarity().color, true));
        } else {
            int cIdx = catalogIdx - allWeapons.size();
            Consumable[] cons = Consumable.values();
            if (cIdx >= 0 && cIdx < cons.length) {
                Consumable c = cons[cIdx];
                pickups.add(Pickup.createConsumable(sprites, sx, sy, c));
                damageNumbers.add(new DamageNumber(sx, sy - 10, "+ " + c.displayName, c.color, false));
            }
        }
        SoundManager.play(SoundManager.Sound.CHEST_OPEN);
    }

    private void updateEffectsAndTrim(double dt) {
        particlesToRemove.clear();
        for (int i = 0; i < particles.size(); i++) {
            Particle pt = particles.get(i);
            if (!pt.update(dt)) particlesToRemove.add(pt);
        }
        if (!particlesToRemove.isEmpty()) particles.removeAll(particlesToRemove);

        damageNumsToRemove.clear();
        for (int i = 0; i < damageNumbers.size(); i++) {
            DamageNumber dn = damageNumbers.get(i);
            if (!dn.update(dt)) damageNumsToRemove.add(dn);
        }
        if (!damageNumsToRemove.isEmpty()) damageNumbers.removeAll(damageNumsToRemove);

        beamsToRemove.clear();
        for (int i = 0; i < beams.size(); i++) {
            BeamEffect b = beams.get(i);
            if (!b.update(dt)) beamsToRemove.add(b);
        }
        if (!beamsToRemove.isEmpty()) beams.removeAll(beamsToRemove);
    }

    private void enforceEntityCaps() {
        while (particles.size() > MAX_PARTICLES) {
            particles.remove(0);
        }
        while (projectiles.size() > MAX_PROJECTILES) {
            projectiles.remove(0);
        }
        while (damageNumbers.size() > MAX_DAMAGE_NUMBERS) {
            damageNumbers.remove(0);
        }
    }

    private void skipActiveCutscene(Room currentRoom) {
        CutsceneMode ended = cutsceneMode;
        dialogueBox.cancel();
        cutsceneDialogueActive = false;
        cutsceneMode = CutsceneMode.NONE;
        cutsceneTimer = 0.0;
        stage8BossIntroQueued = false;
        currentRoom.setThroneAldricVisible(false);

        if (ended == CutsceneMode.STAGE0_KING_INTRO) {
            if (currentRoom.getKingAldricNpc() != null) {
                currentRoom.getKingAldricNpc().setBladeRaised(false);
            }
        } else if (ended == CutsceneMode.STAGE7_BOSS_DEFEAT || ended == CutsceneMode.STAGE7_DOOR_OPEN) {
            BuildingStructure door = currentRoom.getGrandCastleDoor();
            if (door != null) {
                door.setDoorOpenProgress(1.0);
            }
            currentRoom.spawnPostStageNpcIfNeeded();
        } else if (ended == CutsceneMode.STAGE8_THRONE_INTRO) {
            FinalCitadelBossEnemy boss = currentRoom.getFinalBoss();
            if (boss != null) {
                boss.riseFromThrone();
            }
            SoundManager.setBgmTheme(SoundManager.BgmTheme.FINAL_BOSS_METAL);
            renderer.addShake(0.35, 5);
        } else if (ended == CutsceneMode.ISOLDE_RESCUED) {
            currentRoom.spawnPostStageNpcIfNeeded();
            SoundManager.play(SoundManager.Sound.ROOM_CLEAR);
        }
        SoundManager.play(SoundManager.Sound.UI_CLICK);
    }

    private void updateCutscene(double dt, Room currentRoom) {
        currentRoom.updateVisualsOnly(dt);
        updateEffectsAndTrim(dt);
        enforceEntityCaps();

        if (input.wasPressed(Action.SKIP_CUTSCENE)
                || (input.wasLeftPressed() && SKIP_BTN_RECT.contains(input.getMouseX(), input.getMouseY()))) {
            skipActiveCutscene(currentRoom);
            return;
        }

        // Target cinematic black bars & smooth zoom
        double targetZoom = 1.42;
        double targetBars = 52.0;
        cameraZoom += (targetZoom - cameraZoom) * Math.min(1.0, dt * 4.5);
        letterboxPx += (targetBars - letterboxPx) * Math.min(1.0, dt * 6.5);

        if (cutsceneMode == CutsceneMode.STAGE0_KING_INTRO) {
            dialogueBox.update(dt);
            if (cutsceneDialogueActive) {
                dialogueBox.handleInput(
                        false, false,
                        input.wasPressed(Action.RESTART) || input.wasPressed(Action.INTERACT) || input.wasPressed(Action.JUMP),
                        false, -1, input.getMouseX(), input.getMouseY(), input.wasLeftPressed()
                );
            }
        } else if (cutsceneMode == CutsceneMode.STAGE7_BOSS_DEFEAT) {
            String ev = dialogueBox.getCurrentEventId();
            if (ev.startsWith("S7_CASTLE_DOOR")) {
                BuildingStructure door = currentRoom.getGrandCastleDoor();
                if (door != null) {
                    cutsceneFocusX += ((door.getX() + 96) - cutsceneFocusX) * Math.min(1.0, dt * 5.0);
                    cutsceneFocusY += ((door.getGroundY() - 78) - cutsceneFocusY) * Math.min(1.0, dt * 5.0);
                }
            }
            dialogueBox.update(dt);
            if (cutsceneDialogueActive) {
                dialogueBox.handleInput(
                        false, false,
                        input.wasPressed(Action.RESTART) || input.wasPressed(Action.INTERACT) || input.wasPressed(Action.JUMP),
                        false, -1, input.getMouseX(), input.getMouseY(), input.wasLeftPressed()
                );
            }
        } else if (cutsceneMode == CutsceneMode.ISOLDE_RESCUED) {
            String ev = dialogueBox.getCurrentEventId();
            if (ev.startsWith("S8_ISOLDE_ENDING")) {
                cutsceneFocusX += (throneCutsceneIsoldeX - cutsceneFocusX) * Math.min(1.0, dt * 4.5);
                cutsceneFocusY += (throneCutsceneIsoldeY - cutsceneFocusY) * Math.min(1.0, dt * 4.5);
            }
            dialogueBox.update(dt);
            if (cutsceneDialogueActive) {
                dialogueBox.handleInput(
                        false, false,
                        input.wasPressed(Action.RESTART) || input.wasPressed(Action.INTERACT) || input.wasPressed(Action.JUMP),
                        false, -1, input.getMouseX(), input.getMouseY(), input.wasLeftPressed()
                );
            }
        } else if (cutsceneMode == CutsceneMode.STAGE7_DOOR_OPEN) {
            cutsceneTimer -= dt;
            BuildingStructure door = currentRoom.getGrandCastleDoor();
            if (door != null) {
                double p = Math.min(1.0, 1.0 - (cutsceneTimer / 1.45));
                door.setDoorOpenProgress(p);
            }
            if (cutsceneTimer <= 0) {
                cutsceneMode = CutsceneMode.NONE;
                currentRoom.spawnPostStageNpcIfNeeded();
            }
        } else if (cutsceneMode == CutsceneMode.STAGE8_THRONE_INTRO) {
            cutsceneTimer += dt;
            String ev = dialogueBox.getCurrentEventId();
            boolean aldricBeat = ev.equals("S8_FINAL_CUTSCENE_013") || ev.equals("S8_FINAL_CUTSCENE_014")
                    || ev.equals("S8_FINAL_CUTSCENE_015");
            currentRoom.setThroneAldricVisible(aldricBeat || ev.equals("S8_FINAL_CUTSCENE_016"));
            double goalX = throneCutsceneBossX;
            double goalY = throneCutsceneBossY;
            if (ev.equals("S8_FINAL_CUTSCENE_001") || ev.equals("S8_FINAL_CUTSCENE_002")
                    || ev.equals("S8_FINAL_CUTSCENE_003") || ev.equals("S8_FINAL_CUTSCENE_004")) {
                goalX = throneCutsceneIsoldeX;
                goalY = throneCutsceneIsoldeY;
            } else if (aldricBeat) {
                goalX = (throneCutsceneAldricX + throneCutsceneBossX) * 0.5;
                goalY = throneCutsceneAldricY;
            } else if (ev.startsWith("S8_FINAL_CUTSCENE_016") || ev.equals("S8_FINAL_CUTSCENE_017")
                    || ev.equals("S8_FINAL_CUTSCENE_019") || ev.equals("S8_FINAL_CUTSCENE_021")
                    || ev.equals("S8_FINAL_CUTSCENE_024")) {
                goalX = (throneCutsceneIsoldeX + throneCutsceneBossX) * 0.5;
                goalY = throneCutsceneIsoldeY;
            }
            cutsceneFocusX += (goalX - cutsceneFocusX) * Math.min(1.0, dt * 4.5);
            cutsceneFocusY += (goalY - cutsceneFocusY) * Math.min(1.0, dt * 4.5);

            dialogueBox.update(dt);
            if (cutsceneDialogueActive) {
                dialogueBox.handleInput(
                        false, false,
                        input.wasPressed(Action.RESTART) || input.wasPressed(Action.INTERACT) || input.wasPressed(Action.JUMP),
                        false, -1, input.getMouseX(), input.getMouseY(), input.wasLeftPressed()
                );
            }
        } else if (cutsceneMode == CutsceneMode.FINAL_PHASE2_TRANSITION) {
            dialogueBox.update(dt);
            if (cutsceneDialogueActive) {
                dialogueBox.handleInput(
                        false, false,
                        input.wasPressed(Action.RESTART) || input.wasPressed(Action.INTERACT) || input.wasPressed(Action.JUMP),
                        false, -1, input.getMouseX(), input.getMouseY(), input.wasLeftPressed()
                );
            }
            if (!dialogueBox.isOpen()) {
                cutsceneMode = CutsceneMode.NONE;
            }
        }

        double visW = Constants.VIEW_W / Math.max(1.0, cameraZoom);
        double visH = (Constants.VIEW_H - letterboxPx) / Math.max(1.0, cameraZoom);
        double targetCamX = cutsceneFocusX - visW * 0.50;
        double targetCamY = cutsceneFocusY - visH * 0.45;
        updateCameraClamped(currentRoom.getMap(), targetCamX, targetCamY, dt, 6.0);
    }

    private void updateCameraClamped(TileMap map, double targetCamX, double targetCamY, double dt, double speed) {
        double visW = Constants.VIEW_W / Math.max(1.0, cameraZoom);
        double visH = (Constants.VIEW_H - letterboxPx) / Math.max(1.0, cameraZoom);
        double maxCamX = Math.max(0, map.getPixelWidth() - visW);
        double maxCamY = Math.max(0, map.getPixelHeight() - visH);
        targetCamX = Math.max(0, Math.min(maxCamX, targetCamX));
        targetCamY = Math.max(0, Math.min(maxCamY, targetCamY));
        camX += (targetCamX - camX) * Math.min(1.0, speed * dt);
        camY += (targetCamY - camY) * Math.min(1.0, speed * dt);
        if (Math.abs(targetCamX - camX) < 0.05) camX = targetCamX;
        if (Math.abs(targetCamY - camY) < 0.05) camY = targetCamY;
    }

    private void updateProjectiles(double dt, Room currentRoom, TileMap map, TrainingTurret turret) {
        int mapW = map.getPixelWidth();
        int mapH = map.getPixelHeight();
        List<Enemy> roomEnemies = currentRoom.getEnemies();
        List<TrainingDummy> dummies = currentRoom.getTrainingDummies();
        projectilesToRemove.clear();

        for (int i = 0; i < projectiles.size(); i++) {
            Projectile p = projectiles.get(i);
            p.update(dt, roomEnemies, player);
            if (!p.isActive()
                    || p.getX() < -120 || p.getX() > mapW + 120
                    || p.getY() < -160 || p.getY() > mapH + 120
                    || (p.getType() == Projectile.Type.FEATHER
                        && (p.getX() < camX - 96 || p.getX() > camX + Constants.VIEW_W + 96
                            || p.getY() < camY - 96 || p.getY() > camY + Constants.VIEW_H + 96))) {
                p.deactivate();
                projectilesToRemove.add(p);
                continue;
            }

            // Dynamic Boss Arena Walls block non-piercing projectiles
            boolean blockedByArenaWall = false;
            Rectangle pBoxPre = p.getBounds();
            if (!p.isPiercingProjectile()) {
                for (Room.ArenaWall aw : currentRoom.getArenaWalls()) {
                    if (aw.isSolidNow() && aw.rect.intersects(pBoxPre)) {
                        if (p.getType() == Projectile.Type.BLIGHT_FLASK) {
                            currentRoom.spawnAcidPool(p.getX(), p.getY());
                        }
                        p.deactivate();
                        projectilesToRemove.add(p);
                        particles.add(Particle.createImpact(sprites, p.getX(), p.getY(), Particle.Type.SPARK));
                        blockedByArenaWall = true;
                        break;
                    }
                }
            }
            if (blockedByArenaWall) continue;

            if (p.getOwner() == Projectile.Owner.PLAYER && !tossedCoins.isEmpty()) {
                boolean coinSnapped = false;
                for (int ci = 0; ci < tossedCoins.size(); ci++) {
                    TossedCoin c = tossedCoins.get(ci);
                    if (c.isActive() && p.getBounds().intersects(c.getBounds())) {
                        c.deactivate();
                        Enemy target = findNearestEnemy(roomEnemies, c.getX(), c.getY());
                        int rDmg = (int) Math.round(Math.max(30, p.getDamage() * 2.0));
                        if (target != null) {
                            beams.add(new BeamEffect(c.getX(), c.getY(), target.getCenterX(), target.getCenterY(),
                                    new Color(0xfabc2a), Color.WHITE, 4.5f, 0.24));
                            target.takeDamage(rDmg);
                            damageNumbers.add(new DamageNumber(target.getCenterX(), target.getY() - 6,
                                    "RICOCHET " + rDmg + "!", new Color(0xffea78), true));
                        }
                        SoundManager.play(SoundManager.Sound.COIN);
                        renderer.addShake(0.16, 4);
                        p.deactivate();
                        projectilesToRemove.add(p);
                        coinSnapped = true;
                        break;
                    }
                }
                if (coinSnapped) continue;
            }

            int col = (int) (p.getX() / Constants.TILE);
            int row = (int) (p.getY() / Constants.TILE);
            boolean hitSolid = TileMap.isSolid(map.getForeground(col, row));
            boolean flaskPlatHit = (p.getType() == Projectile.Type.BLIGHT_FLASK && p.getVy() > 0
                    && TileMap.isOneWayPlatform(map.getForeground(col, row)));
            if (hitSolid || flaskPlatHit) {
                if (p.getType() == Projectile.Type.BLIGHT_FLASK) {
                    currentRoom.spawnAcidPool(p.getX(), row * Constants.TILE);
                    SoundManager.play(SoundManager.Sound.STEAM_BURST);
                    particles.add(Particle.createImpact(sprites, p.getX(), p.getY(), Particle.Type.SLIME));
                } else {
                    particles.add(Particle.createImpact(sprites, p.getX(), p.getY(), Particle.Type.SPARK));
                }
                p.deactivate();
                projectilesToRemove.add(p);
                continue;
            }

            Rectangle pBox = p.getBounds();
            if (p.getOwner() == Projectile.Owner.PLAYER) {
                boolean hitEnemy = false;
                for (int ei = 0; ei < roomEnemies.size(); ei++) {
                    Enemy e = roomEnemies.get(ei);
                    if (!e.isDead() && !p.hasHitEnemy(e) && e.getBounds().intersects(pBox)) {
                        boolean guarded = !p.isCrit() && !p.isPiercingProjectile() && e.blocksFrontalHit(p.getX(), p.getY());
                        int dealt = guarded ? Math.max(1, (int) Math.round(p.getDamage() * 0.20)) : p.getDamage();
                        e.takeDamage(dealt);
                        e.applyKnockback(p.getVx() * (guarded ? 0.12 : 0.28), p.getVy() * 0.2 - 30);
                        SoundManager.play(guarded ? SoundManager.Sound.PARRY_CLANG
                                : (p.getType() == Projectile.Type.HOMING_VOID ? SoundManager.Sound.ARCANE_ZAP : SoundManager.Sound.HIT));
                        particles.add(Particle.createImpact(sprites, p.getX(), p.getY(),
                                guarded ? Particle.Type.SPARK : ((e instanceof SlimeEnemy) ? Particle.Type.SLIME : Particle.Type.BLOOD)));
                        int shownDmg = PlaytestCheats.previewScaledDamage(dealt);
                        damageNumbers.add(new DamageNumber(e.getCenterX(), e.getY() - 4,
                                guarded ? ("GUARD " + shownDmg) : (shownDmg + (p.isCrit() ? "!" : "")),
                                guarded ? new Color(0x9cb4cc) : (p.isCrit() ? new Color(0xfabc2a) : Color.YELLOW), !guarded && p.isCrit()));
                        if (p.isPiercingProjectile()) {
                            p.markEnemyHit(e);
                        } else {
                            p.deactivate();
                            projectilesToRemove.add(p);
                            hitEnemy = true;
                            break;
                        }
                    }
                }
                if (!hitEnemy && turret != null && turret.getBounds().intersects(pBox) && p.isCrit()) {
                    if (turret.onReflectedHit(particles, damageNumbers)) {
                        currentRoom.notifyTutorialParryReflect();
                    }
                    p.deactivate();
                    projectilesToRemove.add(p);
                    hitEnemy = true;
                }
                if (!hitEnemy) {
                    for (int di = 0; di < dummies.size(); di++) {
                        TrainingDummy td = dummies.get(di);
                        if (td.getBounds().intersects(pBox)) {
                            td.onHit(p.getDamage(), p.getVx() >= 0, particles, damageNumbers);
                            currentRoom.notifyTutorialSwitchOrHit();
                            p.deactivate();
                            projectilesToRemove.add(p);
                            break;
                        }
                    }
                }
            } else {
                if (!player.isInvulnerable() && player.getBounds().intersects(pBox)) {
                    player.takeDamage(p.getDamage());
                    if (player.consumeShieldBlockedPop()) {
                        damageNumbers.add(new DamageNumber(player.getCenterX(), player.getY() - 6,
                                "SHIELDED!", new Color(0xfabc2a), true));
                    } else {
                        damageNumbers.add(new DamageNumber(player.getCenterX(), player.getY() - 4,
                                "-" + p.getDamage(), Color.RED, false));
                    }
                    p.deactivate();
                    projectilesToRemove.add(p);
                }
            }
        }
        if (!projectilesToRemove.isEmpty()) {
            projectiles.removeAll(projectilesToRemove);
        }
    }

    private void updatePickups(double dt, TileMap map) {
        pickupsToRemove.clear();
        for (int i = 0; i < pickups.size(); i++) {
            Pickup pick = pickups.get(i);
            pick.update(dt, player.getCenterX(), player.getCenterY());

            int pCol = (int) (pick.getX() / Constants.TILE);
            int pRow = (int) ((pick.getY() + 10) / Constants.TILE);
            if (TileMap.isSolid(map.getForeground(pCol, pRow))
                    || TileMap.isOneWayPlatform(map.getForeground(pCol, pRow))
                    || map.isPlatformOverlay(pCol, pRow)) {
                pick.setOnGround(true);
            }

            if (pick.getBounds().intersects(player.getBounds())) {
                if (pick.getType() == Pickup.Type.COIN) {
                    player.addGold(pick.getValue());
                    SoundManager.play(SoundManager.Sound.COIN);
                    particles.add(Particle.createImpact(sprites, pick.getX(), pick.getY(), Particle.Type.SPARK));
                    pick.collect();
                    pickupsToRemove.add(pick);
                } else if (pick.getType() == Pickup.Type.HEART) {
                    player.heal(pick.getValue());
                    SoundManager.play(SoundManager.Sound.COIN);
                    damageNumbers.add(new DamageNumber(player.getCenterX(), player.getY() - 4,
                            "+" + pick.getValue() + " HP", new Color(0x62db58), false));
                    pick.collect();
                    pickupsToRemove.add(pick);
                } else if (pick.getType() == Pickup.Type.CONSUMABLE && pick.getConsumable() != null) {
                    // Auto-pick consumables if an empty/stackable Slot 3/4 is free; otherwise wait for [E] swap!
                    if (player.tryAddConsumable(pick.getConsumable())) {
                        SoundManager.play(SoundManager.Sound.PURCHASE);
                        damageNumbers.add(new DamageNumber(player.getCenterX(), player.getY() - 4,
                                "+1 " + pick.getConsumable().displayName, pick.getConsumable().color, false));
                        pick.collect();
                        pickupsToRemove.add(pick);
                    }
                }
                // WEAPON drops intentionally DO NOT auto-equip — require [E] press!
            }
        }
        if (!pickupsToRemove.isEmpty()) {
            pickups.removeAll(pickupsToRemove);
        }
    }

    private Enemy findNearestEnemy(List<Enemy> enemies, double x, double y) {
        Enemy best = null;
        double bestDist = 640.0;
        java.util.List<Enemy> __el1632 = enemies; for (int __ei1632 = 0; __ei1632 < __el1632.size(); __ei1632++) { Enemy e = __el1632.get(__ei1632); if (e == null) continue;
            if (e.isDead()) continue;
            double d = Math.hypot(e.getCenterX() - x, e.getCenterY() - y);
            if (d < bestDist) { bestDist = d; best = e; }
        }
        return best;
    }

    public synchronized void enterForgottenObservatory(Room fromRoom) {
        clearTransientState();
        int retIdx = dungeon.getCurrentRoomIndex();
        double retX = (fromRoom != null && fromRoom.getLunarHatch() != null)
                ? (fromRoom.getLunarHatch().getX() + 10) : player.getX();
        double retY = player.getY();
        dungeon.enterSecretObservatory(retIdx, retX, retY);
        Room obs = dungeon.getCurrentRoom();
        obs.syncObservatoryStateFromSave(renderer);
        int floorY = (obs.getMap().getRows() - 2) * Constants.TILE;
        player.setPosition(5 * Constants.TILE, floorY - 28);
        camX = 0;
        camY = Math.max(0, obs.getMap().getPixelHeight() - Constants.VIEW_H);
        transitionAlpha = 0.65;
        onEnterRoom(obs);
    }

    public synchronized void exitForgottenObservatory(Room obsRoom) {
        if (obsRoom != null) {
            obsRoom.resetObservatoryIfRetreated();
        }
        clearTransientState();
        dungeon.exitSecretObservatory();
        Room back = dungeon.getCurrentRoom();
        player.setPosition(dungeon.getObservatoryReturnX(), dungeon.getObservatoryReturnY());
        camX = Math.max(0, player.getCenterX() - Constants.VIEW_W / 2.0);
        camY = Math.max(0, back.getMap().getPixelHeight() - Constants.VIEW_H);
        transitionAlpha = 0.65;
        onEnterRoom(back);
    }

    public synchronized void activateObservatorySecurityBoss(Room obsRoom) {
        if (obsRoom == null || !obsRoom.isObservatoryRoom()
                || CampaignSaveState.isWinstonDefeated() || obsRoom.hasActiveWinstonBoss()) {
            return;
        }
        obsRoom.triggerObservatorySecurityBoss(renderer);
        syncBgm(obsRoom);
        WinstonBossEnemy wb = obsRoom.getWinstonBoss();
        if (wb != null && wb.tryConsumeIntroDialogue() && DialogueRegistry.tryMarkTriggered("WINSTON_BOSS_INTRO_FULL")) {
            triggerBossCombatDialogue("WINSTON_BOSS_INTRO_FULL", wb);
        }
    }

    private void handleWinstonNonLethalDefeat(Room obsRoom) {
        obsRoom.completeWinstonNonLethalDefeat();
        removeEnemyProjectiles();
        syncBgm(obsRoom);
        boolean firstSaveReward = CampaignSaveState.markWinstonDefeatedAndRewarded();
        boolean firstPlayerUnlock = player.unlockMoonArchive();
        if (firstSaveReward && firstPlayerUnlock) {
            player.addGold(180);
            damageNumbers.add(new DamageNumber(player.getCenterX(), player.getY() - 18,
                    "+MOON ARCHIVE!", new Color(0x96f2ff), true));
        }
        SoundManager.play(SoundManager.Sound.ROOM_CLEAR);
        List<DialogueBox.Line> defLines = DialogueRegistry.getLines("WINSTON_DEFEATED", player.getHeroName(), player.getPlayerClass());
        if (!defLines.isEmpty()) {
            dialogueBox.start(defLines, () -> {
                player.grantPostCutsceneGrace(0.45);
                if (firstSaveReward) {
                    moonArchiveBannerTimer = 6.5;
                }
                SoundManager.play(SoundManager.Sound.UI_CLICK);
            });
        } else if (firstSaveReward) {
            moonArchiveBannerTimer = 6.5;
        }
    }

    private void enterStage(int index) {
        dungeon.moveToRoom(index);
        clearTransientState();
        Room nextRoom = dungeon.getCurrentRoom();
        int floorY = (nextRoom.getMap().getRows() - 2) * Constants.TILE;
        player.setPosition(3 * Constants.TILE, floorY - 28);
        camX = 0;
        camY = Math.max(0, nextRoom.getMap().getPixelHeight() - Constants.VIEW_H);
        transitionAlpha = 0.85;
        onEnterRoom(nextRoom);
    }

    private void onEnterRoom(Room room) {
        dialogueBox.setSprites(sprites);
        dialogueBox.setHeroClass(player.getPlayerClass());
        syncBgm(room);
        if (room.isTutorialRoom() && !stage0CutsceneDone) {
            startStage0KingIntroCutscene(room);
        } else if (room.isFinalBossRoom() && !stage8IntroDone) {
            room.update(0.25); // spawn Vaelgor immediately seated on throne for live cutscene!
            startStage8ThroneIntroCutscene(room);
        }
    }

    public synchronized void render(Graphics2D g) {
        g.setColor(COL_BG_CLEAR);
        g.fillRect(0, 0, Constants.UI_W, Constants.UI_H);

        int renderCamX = (int) Math.round(camX) + renderer.getShakeOffsetX();
        int renderCamY = (int) Math.round(camY) + renderer.getShakeOffsetY();
        Room room = dungeon.getCurrentRoom();

        double invZoom = 1.0 / Math.max(1.0, cameraZoom);
        double cullLeft   = renderCamX - 96.0;
        double cullRight  = renderCamX + Constants.VIEW_W * invZoom + 96.0;
        double cullTop    = renderCamY - 96.0;
        double cullBottom = renderCamY + Constants.VIEW_H * invZoom + 96.0;

        AffineTransform oldTx = g.getTransform();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        double totalScale = Constants.UI_SCALE * cameraZoom;
        if (Math.abs(totalScale - 1.0) > 0.001) {
            g.scale(totalScale, totalScale);
        }

        room.setSuppressTutorialPrompts(cutsceneMode != CutsceneMode.NONE);
        room.render(g, renderCamX, renderCamY, player.getCenterX(), player.getCenterY());
        if (defeatedCourtyardBoss != null) {
            defeatedCourtyardBoss.render(g, renderCamX, renderCamY);
        }
        for (int i = 0, n = pickups.size(); i < n; i++) {
            Pickup pick = pickups.get(i);
            if (pick.getX() >= cullLeft && pick.getX() <= cullRight) {
                pick.render(g, renderCamX, renderCamY);
            }
        }
        for (int i = 0, n = tossedCoins.size(); i < n; i++) {
            TossedCoin coin = tossedCoins.get(i);
            if (coin.getX() >= cullLeft && coin.getX() <= cullRight) {
                coin.render(g, renderCamX, renderCamY);
            }
        }
        List<Enemy> roomEnemies = room.getEnemies();
        for (int i = 0, n = roomEnemies.size(); i < n; i++) {
            Enemy e = roomEnemies.get(i);
            double ex = e.getX();
            if (ex + e.getWidth() >= cullLeft && ex <= cullRight) {
                e.render(g, renderCamX, renderCamY);
            }
        }
        player.render(g, renderCamX, renderCamY);
        for (int i = 0, n = projectiles.size(); i < n; i++) {
            Projectile p = projectiles.get(i);
            if (p.getX() >= cullLeft && p.getX() <= cullRight && p.getY() >= cullTop && p.getY() <= cullBottom) {
                p.render(g, renderCamX, renderCamY);
            }
        }
        for (int i = 0, n = beams.size(); i < n; i++) {
            beams.get(i).render(g, renderCamX, renderCamY);
        }
        for (int i = 0, n = particles.size(); i < n; i++) {
            Particle pt = particles.get(i);
            if (pt.getX() >= cullLeft && pt.getX() <= cullRight && pt.getY() >= cullTop && pt.getY() <= cullBottom) {
                pt.render(g, renderCamX, renderCamY);
            }
        }

        if (PlaytestCheats.isDebugOverlay()) {
            renderDebugWorldHitboxes(g, room, renderCamX, renderCamY, cullLeft, cullRight);
        }

        g.setTransform(oldTx);

        // Ultrakill-style High-Contrast Monochrome Parry Impact Frame
        if (impactFrameTimer > 0) {
            double intensity = Math.min(1.0, impactFrameTimer / 0.065);
            g.setColor(new Color(10, 10, 14, (int) (175 * intensity)));
            g.fillRect(0, 0, Constants.UI_W, Constants.UI_H);

            int ix = (int) Math.round((impactX - renderCamX) * Constants.UI_SCALE);
            int iy = (int) Math.round((impactY - renderCamY) * Constants.UI_SCALE);
            Stroke oldS = g.getStroke();
            g.setColor(Color.WHITE);
            g.setStroke(STROKE_IMPACT);
            int rad = (int) (34 + 68 * (1.0 - intensity));
            g.drawOval(ix - rad, iy - rad, rad * 2, rad * 2);
            for (int rIdx = 0; rIdx < 8; rIdx++) {
                double ang = rIdx * Math.PI / 4.0 + 0.18;
                g.drawLine(ix + (int) (Math.cos(ang) * 14), iy + (int) (Math.sin(ang) * 14),
                        ix + (int) (Math.cos(ang) * (rad + 36)), iy + (int) (Math.sin(ang) * (rad + 36)));
            }
            g.fillOval(ix - 12, iy - 12, 24, 24);
            g.setColor(Color.BLACK);
            g.fillOval(ix - 5, iy - 5, 10, 10);
            g.setStroke(oldS);
        }

        for (int i = 0, n = damageNumbers.size(); i < n; i++) {
            damageNumbers.get(i).render(g, renderCamX, renderCamY);
        }

        if (cutsceneMode == CutsceneMode.FINAL_PHASE2_TRANSITION && !dialogueBox.isOpen()) {
            g.setFont(FONT_BANNER);
            String ph = "PHASE II — SERAPHEL, THE BOUND SOVEREIGN";
            int px = (Constants.UI_W - g.getFontMetrics().stringWidth(ph)) / 2;
            text(g, ph, px, 118, new Color(0xe33042));
        } else if (moonArchiveBannerTimer > 0 && !dialogueBox.isOpen() && !loreJournalOverlay.isOpen()) {
            g.setFont(FONT_BANNER);
            String banner = "MOON ARCHIVE OBTAINED — JOURNAL: THE HEART IS ALIVE [L]";
            int bx = (Constants.UI_W - g.getFontMetrics().stringWidth(banner)) / 2;
            text(g, banner, bx, 118, new Color(0x96f2ff));
        } else if (room.isFinalBossRoom() && room.isCleared() && !victory
                && cutsceneMode == CutsceneMode.NONE && !dialogueBox.isOpen()) {
            g.setFont(FONT_BANNER);
            String banner = "PRINCESS ISOLDE RESCUED - SPEAK WITH HER [E]!";
            int bx = (Constants.UI_W - g.getFontMetrics().stringWidth(banner)) / 2;
            text(g, banner, bx, 128, new Color(0x96f2ff));
        } else if (room.isClearBannerActive()) {
            g.setFont(FONT_BANNER);
            String banner = room.isStage7BossRoom() ? "GRAND CASTLE DOOR UNSEALED!" : "AREA SECURED - HEAD EAST!";
            int bx = (Constants.UI_W - g.getFontMetrics().stringWidth(banner)) / 2;
            text(g, banner, bx, 128, new Color(0xfabc2a));
        }

        // Cinematic Letterbox Black Bars (top & bottom during live cutscenes inside GamePanel)
        if (letterboxPx > 1.0) {
            int barH = (int) Math.round(letterboxPx);
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, Constants.UI_W, barH);
            g.fillRect(0, Constants.UI_H - barH, Constants.UI_W, barH);
        } else {
            boolean hideBottomHud = dialogueBox.isOpen() || cutsceneMode != CutsceneMode.NONE;
            hud.render(g, player, dungeon, input.getMouseX(), input.getMouseY(), hideBottomHud);
        }

        renderWorldInteractPrompts(g, room, renderCamX, renderCamY);
        weaponShop.render(g, player);
        dialogueBox.render(g);

        if (cutsceneMode != CutsceneMode.NONE && !pauseMenu.isOpen() && !playtestMenu.isOpen()) {
            drawSkipCutsceneButton(g);
        }

        if (PlaytestCheats.isDebugOverlay()) {
            renderDebugTelemetryPanel(g, room);
        }

        if (letterboxPx <= 1.0 && !dialogueBox.isOpen()) {
            g.setFont(FONT_SMALL);
            String controlsTip = room.getTitle() + "  |  FPS " + fps + "  |  [1/2] Wpn  [E] Interact  [F1] Cheats  [ESC] Pause";
            int ctw = g.getFontMetrics().stringWidth(controlsTip);
            text(g, controlsTip, Constants.UI_W - ctw - 12, Constants.UI_H - 9, new Color(0xa8b6cc));
        }

        if (playtestMenu.isOpen()) {
            playtestMenu.render(g);
        } else if (loreJournalOverlay.isOpen()) {
            loreJournalOverlay.render(g, player.hasMoonArchive());
        } else if (pauseMenu.isOpen()) {
            pauseMenu.render(g);
        } else if (player.isDead()) {
            drawOverlay(g, "YOU HAVE FALLEN", "Press [ENTER] to return to Eldoria Setup", new Color(0xe62e3d));
        } else if (victory) {
            drawDawnEndingOverlay(g);
        }

        if (transitionAlpha > 0) {
            g.setColor(new Color(0, 0, 0, Math.min(255, (int) (transitionAlpha * 255))));
            g.fillRect(0, 0, Constants.UI_W, Constants.UI_H);
        }
    }

    private void renderDebugWorldHitboxes(Graphics2D g, Room room, int camX, int camY, double cullLeft, double cullRight) {
        Stroke oldS = g.getStroke();
        g.setStroke(STROKE_DEBUG);

        TileMap map = room.getMap();
        int t = Constants.TILE;
        int c0 = Math.max(0, (int) Math.floor(cullLeft / t));
        int c1 = Math.min(map.getCols() - 1, (int) Math.ceil(cullRight / t));
        for (int r = 0; r < map.getRows(); r++) {
            for (int c = c0; c <= c1; c++) {
                int tile = map.getForeground(c, r);
                if (TileMap.isSolid(tile)) {
                    g.setColor(COL_DBG_SOLID);
                    g.drawRect(c * t - camX, r * t - camY, t, t);
                } else if (TileMap.isOneWayPlatform(tile)) {
                    g.setColor(COL_DBG_PLAT);
                    g.drawRect(c * t - camX, r * t - camY, t, 8);
                } else if (TileMap.isHazard(tile)) {
                    g.setColor(COL_DBG_SPIKE);
                    g.drawRect(c * t + 4 - camX, r * t + 16 - camY, t - 8, t - 16);
                }
            }
        }

        // BuildingStructure & Arena one-way platforms
        g.setColor(COL_DBG_PLAT);
        List<Rectangle> plats = room.getStructurePlatforms();
        for (int i = 0, n = plats.size(); i < n; i++) {
            Rectangle pr = plats.get(i);
            if (pr.x + pr.width >= cullLeft && pr.x <= cullRight) {
                g.drawRect(pr.x - camX, pr.y - camY, pr.width, pr.height);
            }
        }

        // Staircase SlopeRamps
        g.setStroke(STROKE_RAMP);
        g.setColor(COL_DBG_RAMP);
        List<TileMap.SlopeRamp> ramps = map.getSlopeRamps();
        for (int i = 0, n = ramps.size(); i < n; i++) {
            TileMap.SlopeRamp rm = ramps.get(i);
            g.drawLine((int) Math.round(rm.x0) - camX, (int) Math.round(rm.y0) - camY,
                    (int) Math.round(rm.x1) - camX, (int) Math.round(rm.y1) - camY);
        }

        // Player, Enemies & Projectiles collision rectangles
        g.setStroke(STROKE_DEBUG);
        Rectangle pb = player.getBounds();
        g.setColor(COL_DBG_BORDER);
        g.drawRect(pb.x - camX, pb.y - camY, pb.width, pb.height);

        g.setColor(Color.RED);
        List<Enemy> enemies = room.getEnemies();
        for (int i = 0, n = enemies.size(); i < n; i++) {
            Enemy e = enemies.get(i);
            if (!e.isDead() && e.getX() + e.getWidth() >= cullLeft && e.getX() <= cullRight) {
                Rectangle eb = e.getBounds();
                g.drawRect(eb.x - camX, eb.y - camY, eb.width, eb.height);
            }
        }

        g.setColor(Color.YELLOW);
        for (int i = 0, n = projectiles.size(); i < n; i++) {
            Projectile prj = projectiles.get(i);
            if (prj.getX() >= cullLeft && prj.getX() <= cullRight) {
                Rectangle jb = prj.getBounds();
                g.drawRect(jb.x - camX, jb.y - camY, jb.width, jb.height);
            }
        }
        g.setStroke(oldS);
    }

    private void renderDebugTelemetryPanel(Graphics2D g, Room room) {
        int pw = 212;
        int ph = 78;
        int px = Constants.UI_W - pw - 10;
        int py = 96;
        GothicUI.drawBeveledPanel(g, px, py, pw, ph, COL_DBG_BG, COL_DBG_BORDER, false);
        g.setFont(FONT_DEBUG);
        text(g, String.format("FPS: %d  |  Stage %d-%d  |  W %d/%d",
                fps, room.getStageNumber(), room.getRoomNumber(), room.getCurrentWaveNumber(), Math.max(1, room.getTotalWaves())),
                px + 8, py + 15, COL_DBG_BORDER);
        text(g, String.format("Pos: (%.0f, %.0f)  Vel: (%.0f, %.0f)",
                player.getX(), player.getY(), player.getVx(), player.getVy()),
                px + 8, py + 31, Color.WHITE);
        text(g, String.format("Enm: %d | Prj: %d | Prt: %d | Pick: %d",
                room.getEnemies().size(), projectiles.size(), particles.size(), pickups.size()),
                px + 8, py + 47, new Color(0xdce4f0));
        String flags = "GOD:" + (PlaytestCheats.isGodMode() ? "ON" : "OFF")
                + "  INF:" + (PlaytestCheats.isInfiniteResources() ? "ON" : "OFF")
                + "  DMG:" + PlaytestCheats.getDamageMode().label;
        text(g, flags, px + 8, py + 64, new Color(0xfabc2a));
    }

    private void renderWorldInteractPrompts(Graphics2D g, Room room, int camX, int camY) {
        if (weaponShop.isOpen() || pauseMenu.isOpen() || playtestMenu.isOpen() || loreJournalOverlay.isOpen()
                || dialogueBox.isOpen() || cutsceneMode != CutsceneMode.NONE) return;
        g.setFont(FONT_PROMPT);

        if (room.getLunarHatch() != null && room.isNearLunarHatch(player.getCenterX(), player.getCenterY())) {
            int ux = (int) Math.round((room.getLunarHatch().getX() + 20 - camX) * Constants.UI_SCALE);
            int uy = (int) Math.round((room.getLunarHatch().getGroundY() - 36 - camY) * Constants.UI_SCALE);
            String p = CampaignSaveState.isWinstonHatchDiscovered()
                    ? "[E] ENTER FORGOTTEN OBSERVATORY"
                    : "[E] INSPECT STRANGE HATCH";
            int pw = g.getFontMetrics().stringWidth(p);
            int drawX = Math.max(12, Math.min(Constants.UI_W - pw - 12, ux - pw / 2));
            text(g, p, drawX, uy, new Color(0x96f2ff));
        }

        if (room.isObservatoryRoom()) {
            java.util.List<Enemy> __el2012 = room.getEnemies(); for (int __ei2012 = 0; __ei2012 < __el2012.size(); __ei2012++) { Enemy e = __el2012.get(__ei2012); if (e == null) continue;
                if (e instanceof ObservatoryPylonEnemy && ((ObservatoryPylonEnemy) e).isPlayerNearbyForShutdown(player.getCenterX(), player.getCenterY())) {
                    int ux = (int) Math.round((e.getCenterX() - camX) * Constants.UI_SCALE);
                    int uy = (int) Math.round((e.getY() - camY - 14) * Constants.UI_SCALE);
                    String p = "[E] SHUT DOWN PYLON";
                    int pw = g.getFontMetrics().stringWidth(p);
                    int drawX = Math.max(12, Math.min(Constants.UI_W - pw - 12, ux - pw / 2));
                    text(g, p, drawX, uy, new Color(0x96f2ff));
                    break;
                }
            }
            if (room.isNearObservatoryExitLadder(player.getCenterX(), player.getCenterY())) {
                int ux = (int) Math.round((3.5 * Constants.TILE - camX) * Constants.UI_SCALE);
                int uy = (int) Math.round((11.5 * Constants.TILE - camY) * Constants.UI_SCALE);
                String p = "[E] RETURN TO WEEPING WOODS";
                int pw = g.getFontMetrics().stringWidth(p);
                int drawX = Math.max(12, Math.min(Constants.UI_W - pw - 12, ux - pw / 2));
                text(g, p, drawX, uy, new Color(0x62db58));
            } else if (!room.hasActiveWinstonBoss() && room.isNearMoonArchiveConsole(player.getCenterX(), player.getCenterY())) {
                int ux = (int) Math.round((room.getMoonArchiveConsole().getX() + 34 - camX) * Constants.UI_SCALE);
                int uy = (int) Math.round((room.getMoonArchiveConsole().getGroundY() - 62 - camY) * Constants.UI_SCALE);
                String p = "[E] MOON ARCHIVE CONSOLE";
                int pw = g.getFontMetrics().stringWidth(p);
                int drawX = Math.max(12, Math.min(Constants.UI_W - pw - 12, ux - pw / 2));
                text(g, p, drawX, uy, new Color(0x96f2ff));
            } else if (!room.hasActiveWinstonBoss() && !CampaignSaveState.isWinstonDefeated()
                    && room.isNearObservatoryCore(player.getCenterX(), player.getCenterY())) {
                int ux = (int) Math.round((room.getObservatoryCore().getX() + 36 - camX) * Constants.UI_SCALE);
                int uy = (int) Math.round((room.getObservatoryCore().getGroundY() - 110 - camY) * Constants.UI_SCALE);
                String p = "[E] INSPECT ARCHIVE CORE";
                int pw = g.getFontMetrics().stringWidth(p);
                int drawX = Math.max(12, Math.min(Constants.UI_W - pw - 12, ux - pw / 2));
                text(g, p, drawX, uy, new Color(0xfabc2a));
            }
        }

        Pickup nearest = findNearestInteractablePickup();
        if (nearest != null) {
            nearest.renderComparisonTooltip(g, camX, camY, player, showDetailedItemTooltip);
        }

        if (room.hasMerchant()) {
            NPC m = room.getMerchantNpc();
            if (m != null && m.isPlayerNearby(player.getCenterX(), player.getCenterY())) {
                int ux = (int) Math.round((m.getCenterX() - camX) * Constants.UI_SCALE);
                int uy = (int) Math.round((m.getY() - camY - 12) * Constants.UI_SCALE);
                String p = "[E] MERCHANT SHOP (Weapons & Consumables)";
                int pw = g.getFontMetrics().stringWidth(p);
                text(g, p, ux - pw / 2, uy, new Color(0xfabc2a));
            }
        }

        NPC postNpc = room.getPostStageNpc();
        if (postNpc != null && postNpc.isPlayerNearby(player.getCenterX(), player.getCenterY())) {
            int ux = (int) Math.round((postNpc.getCenterX() - camX) * Constants.UI_SCALE);
            int uy = (int) Math.round((postNpc.getY() - camY - 12) * Constants.UI_SCALE);
            String p = "[E] TALK (" + postNpc.getName() + ")";
            int pw = g.getFontMetrics().stringWidth(p);
            text(g, p, ux - pw / 2, uy, new Color(0x96f2ff));
        }

        for (NPC npc : room.getNpcs()) {
            if (npc != room.getMerchantNpc() && npc != postNpc
                    && npc.isPlayerNearby(player.getCenterX(), player.getCenterY())) {
                int ux = (int) Math.round((npc.getCenterX() - camX) * Constants.UI_SCALE);
                int uy = (int) Math.round((npc.getY() - camY - 12) * Constants.UI_SCALE);
                String p = "[E] TALK (" + npc.getName() + ")";
                int pw = g.getFontMetrics().stringWidth(p);
                text(g, p, ux - pw / 2, uy, new Color(0xfabc2a));
            }
        }

        Chest chest = room.getChest();
        if (chest != null && chest.isPlayerNearby(player.getCenterX(), player.getCenterY())) {
            int ux = (int) Math.round((chest.getX() + 16 - camX) * Constants.UI_SCALE);
            int uy = (int) Math.round((chest.getY() - camY - 8) * Constants.UI_SCALE);
            String p = "[E] OPEN CHEST";
            int pw = g.getFontMetrics().stringWidth(p);
            text(g, p, ux - pw / 2, uy, new Color(0xfabc2a));
        }
    }

    private void drawDawnEndingOverlay(Graphics2D g) {
        g.setPaint(new java.awt.GradientPaint(0, 0, COL_DAWN_TOP, 0, Constants.UI_H, COL_DAWN_HORIZ));
        g.fillRect(0, 0, Constants.UI_W, Constants.UI_H);
        // Natural sunrise orb over the horizon
        g.setColor(COL_DAWN_GLOW);
        g.fillOval(Constants.UI_W / 2 - 140, Constants.UI_H - 210, 280, 280);
        // Cracked castle flagstones at the base + small blooming wildflower through the stone
        g.setColor(COL_STONE_DARK);
        g.fillRect(0, Constants.UI_H - 94, Constants.UI_W, 94);
        g.setColor(COL_STONE_LIGHT);
        g.fillRect(0, Constants.UI_H - 94, Constants.UI_W, 6);
        int fx = Constants.UI_W / 2;
        int fy = Constants.UI_H - 94;
        g.setColor(COL_FLOWER_STEM);
        g.fillRect(fx - 2, fy - 24, 4, 24);
        g.fillRect(fx - 8, fy - 14, 6, 4);
        g.fillRect(fx + 2, fy - 16, 6, 4);
        g.setColor(COL_FLOWER_PET);
        g.fillOval(fx - 8, fy - 32, 8, 8);
        g.fillOval(fx, fy - 32, 8, 8);
        g.fillOval(fx - 4, fy - 36, 8, 8);
        g.setColor(COL_FLOWER_CORE);
        g.fillOval(fx - 3, fy - 31, 6, 6);

        g.setFont(FONT_TITLE);
        String ttl = "THE COVENANT IS BROKEN — A NATURAL DAWN";
        int tw = g.getFontMetrics().stringWidth(ttl);
        text(g, ttl, (Constants.UI_W - tw) / 2, 110, COL_FLOWER_CORE);

        g.setFont(FONT_BODY);
        String[] isoldeLines = {
                "\"They told us the light would disappear if we stopped feeding it.\"",
                "\"Perhaps they were right.\"",
                "\"But look...\"",
                "\"The dawn has come anyway.\"  — Princess Isolde"
        };
        for (int i = 0; i < isoldeLines.length; i++) {
            int lw = g.getFontMetrics().stringWidth(isoldeLines[i]);
            text(g, isoldeLines[i], (Constants.UI_W - lw) / 2, 185 + i * 32,
                    i == 3 ? new Color(0x96f2ff) : Color.WHITE);
        }

        g.setFont(FONT_SMALL);
        String sub = player.getHeroName() + " the " + player.getPlayerClass().displayName
                + " freed Aethyr and ended nine centuries of silent sacrifice.   [ENTER] Return to Title";
        int sw = g.getFontMetrics().stringWidth(sub);
        text(g, sub, (Constants.UI_W - sw) / 2, Constants.UI_H - 120, COL_FLOWER_PET);
    }

    private void drawOverlay(Graphics2D g, String title, String sub, Color titleColor) {
        g.setColor(new Color(15, 12, 22, 200));
        g.fillRect(0, 0, Constants.UI_W, Constants.UI_H);

        g.setFont(FONT_TITLE);
        int tw = g.getFontMetrics().stringWidth(title);
        text(g, title, (Constants.UI_W - tw) / 2, Constants.UI_H / 2 - 18, titleColor);

        g.setFont(FONT_BODY);
        int sw = g.getFontMetrics().stringWidth(sub);
        text(g, sub, (Constants.UI_W - sw) / 2, Constants.UI_H / 2 + 24, Color.WHITE);
    }

    private void drawSkipCutsceneButton(Graphics2D g) {
        boolean hovered = SKIP_BTN_RECT.contains(input.getMouseX(), input.getMouseY());
        g.setColor(hovered ? new Color(46, 22, 30, 235) : new Color(22, 16, 26, 215));
        g.fillRoundRect(SKIP_BTN_RECT.x, SKIP_BTN_RECT.y, SKIP_BTN_RECT.width, SKIP_BTN_RECT.height, 4, 4);
        g.setColor(hovered ? new Color(0xffdf7a) : new Color(0xcfa146));
        g.drawRoundRect(SKIP_BTN_RECT.x, SKIP_BTN_RECT.y, SKIP_BTN_RECT.width, SKIP_BTN_RECT.height, 4, 4);
        g.setFont(FONT_SMALL);
        String label = "Skip >> [TAB]";
        int lw = g.getFontMetrics().stringWidth(label);
        text(g, label, SKIP_BTN_RECT.x + (SKIP_BTN_RECT.width - lw) / 2, SKIP_BTN_RECT.y + 18,
                hovered ? Color.WHITE : new Color(0xf5e2a8));
    }

    private static void text(Graphics2D g, String s, int x, int y, Color c) {
        g.setColor(Color.BLACK);
        g.drawString(s, x + 2, y + 2);
        g.setColor(c);
        g.drawString(s, x, y);
    }
}
