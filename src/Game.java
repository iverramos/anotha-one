import audio.SoundManager;
import combat.Consumable;
import combat.DamageNumber;
import combat.PlayerClass;
import combat.Weapon;
import entities.*;
import input.InputHandler;
import input.InputHandler.Action;
import rendering.FontManager;
import rendering.Renderer;
import rendering.SpriteManager;
import ui.DialogueBox;
import ui.HUD;
import ui.PauseMenuOverlay;
import ui.WeaponShop;
import utilities.Constants;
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
import java.util.Iterator;
import java.util.List;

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

    public enum CutsceneMode {
        NONE,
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

    private Dungeon dungeon;
    private Player player;
    private final List<Projectile> projectiles = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();
    private final List<Pickup> pickups = new ArrayList<>();
    private final List<DamageNumber> damageNumbers = new ArrayList<>();
    private final List<TossedCoin> tossedCoins = new ArrayList<>();
    private final List<BeamEffect> beams = new ArrayList<>();

    private double camX, camY;
    private double cameraZoom = 1.0;
    private double letterboxPx = 0.0;
    private CutsceneMode cutsceneMode = CutsceneMode.NONE;
    private double cutsceneTimer = 0.0;
    private double cutsceneFocusX = 0.0;
    private double cutsceneFocusY = 0.0;
    private boolean cutsceneDialogueActive = false;
    private boolean stage7CutsceneDone = false;
    private boolean stage8IntroDone = false;
    private CourtyardBossEnemy defeatedCourtyardBoss = null;

    private boolean foregroundActive = false;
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
            weaponShop.setOpen(false);
        }
    }

    public synchronized void startNewRun(String heroName, PlayerClass playerClass) {
        dungeon = new Dungeon(sprites, renderer, 1);
        Room firstRoom = dungeon.getCurrentRoom();
        int floorY = (firstRoom.getMap().getRows() - 2) * Constants.TILE;
        player = new Player(sprites, 2 * Constants.TILE + 16, floorY - 28, heroName, playerClass);
        player.addGold(40);
        clearTransientState();
        camX = 0;
        camY = 0;
        stage7CutsceneDone = false;
        stage8IntroDone = false;
        victory = false;
        hitstopTimer = 0;
        impactFrameTimer = 0;
        transitionAlpha = 0.75;
        onEnterRoom(firstRoom);
    }

    private void clearTransientState() {
        projectiles.clear();
        particles.clear();
        pickups.clear();
        damageNumbers.clear();
        tossedCoins.clear();
        beams.clear();
        weaponShop.setOpen(false);
        pauseMenu.close();
        dialogueBox.close();
        cutsceneMode = CutsceneMode.NONE;
        cutsceneTimer = 0.0;
        cutsceneDialogueActive = false;
        cameraZoom = 1.0;
        letterboxPx = 0.0;
        defeatedCourtyardBoss = null;
    }

    /** Developer [TEST] Skip Room: clears waves immediately, stops battle BGM, advances or triggers post-boss state. */
    public synchronized void skipCurrentRoom() {
        Room current = dungeon.getCurrentRoom();
        if (current == null) return;
        cutsceneMode = CutsceneMode.NONE;
        cutsceneDialogueActive = false;
        dialogueBox.close();
        cameraZoom = 1.0;
        letterboxPx = 0.0;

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
        if (clamped == 7) stage7CutsceneDone = false;
        if (clamped == 8) stage8IntroDone = false;

        enterStage(dungeon.getStageStartIndex(clamped));
    }

    public CutsceneMode getCutsceneMode() { return cutsceneMode; }
    public double getCameraZoom() { return cameraZoom; }
    public double getLetterboxPx() { return letterboxPx; }
    public DialogueBox getDialogueBox() { return dialogueBox; }

    public synchronized void triggerStage7DoorCutscenePreview() {
        Room r = dungeon.getCurrentRoom();
        if (!r.isStage7BossRoom()) return;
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
        if (room.isFinalBossRoom()) {
            FinalCitadelBossEnemy fb = room.getFinalBoss();
            if (cutsceneMode == CutsceneMode.STAGE8_THRONE_INTRO || (fb != null && fb.isSeatedInCutscene())) {
                SoundManager.setBgmTheme(SoundManager.BgmTheme.AMBIENT);
            } else if (!room.isCleared()) {
                SoundManager.setBgmTheme(SoundManager.BgmTheme.FINAL_BOSS_METAL);
            } else {
                SoundManager.setBgmTheme(SoundManager.BgmTheme.TAVERN);
            }
            return;
        }
        if (room.hasActiveCombat()) {
            SoundManager.setBgmTheme(SoundManager.BgmTheme.BATTLE);
        } else if (room.isTutorialRoom() || room.isMerchantSanctuary() || room.getStageNumber() == 1) {
            SoundManager.setBgmTheme(SoundManager.BgmTheme.TAVERN);
        } else {
            SoundManager.setBgmTheme(SoundManager.BgmTheme.AMBIENT);
        }
    }

    public void setFps(int fps) { this.fps = fps; }
    public void setCameraX(double x) { this.camX = x; }
    public Dungeon getDungeon() { return dungeon; }
    public Player getPlayer() { return player; }
    public PauseMenuOverlay getPauseMenu() { return pauseMenu; }
    public boolean isWeaponShopOpen() { return weaponShop.isOpen(); }
    public void closeWeaponShop() { weaponShop.setOpen(false); }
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

        if (transitionAlpha > 0) {
            transitionAlpha = Math.max(0, transitionAlpha - dt * 1.9);
        }
        if (pauseMenu.isOpen()) {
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
            weaponShop.handleInput(
                    input.wasPressed(Action.UP),
                    input.wasPressed(Action.DOWN),
                    input.wasPressed(Action.LEFT),
                    input.wasPressed(Action.RIGHT),
                    input.wasPressed(Action.RESTART) || input.wasPressed(Action.INTERACT),
                    input.wasPressed(Action.PAUSE),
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
        cameraZoom += (1.0 - cameraZoom) * Math.min(1.0, dt * 8.0);
        letterboxPx = Math.max(0.0, letterboxPx - dt * 150.0);

        // Non-cutscene Post-Stage / NPC DialogueBox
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
            currentRoom.update(dt);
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
            player.takeDamage(15);
            player.setVelocity(player.getVx() * 0.5, -360);
            if (player.consumeShieldBlockedPop()) {
                damageNumbers.add(new DamageNumber(player.getCenterX(), player.getY() - 6, "SHIELDED!", new Color(0xfabc2a), true));
            } else {
                damageNumbers.add(new DamageNumber(player.getCenterX(), player.getY() - 4, "-15", Color.RED, false));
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

        Iterator<TossedCoin> coinIter = tossedCoins.iterator();
        while (coinIter.hasNext()) {
            TossedCoin c = coinIter.next();
            c.update(dt, map);
            if (!c.isActive()) coinIter.remove();
        }

        updateEnemies(dt, currentRoom, map, extraPlats, outdoor);
        updateProjectiles(dt, currentRoom, map, turret);
        updatePickups(dt, map);

        particles.removeIf(pt -> !pt.update(dt));
        damageNumbers.removeIf(dn -> !dn.update(dt));
        beams.removeIf(b -> !b.update(dt));

        // Transition logic: Stage 7-5 uses central Grand Castle Entrance Door; others use right-edge beam!
        if (currentRoom.isCleared() && !currentRoom.isFinalBossRoom()) {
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

        // 3. Floor-Restricted Merchant Outpost Shop
        if (currentRoom.hasMerchant()) {
            NPC m = currentRoom.getMerchantNpc();
            if (m != null && m.isPlayerNearby(player.getCenterX(), player.getCenterY())) {
                player.cancelBowCharge();
                weaponShop.setOpen(true);
                SoundManager.play(SoundManager.Sound.UI_CLICK);
                return;
            }
        }

        // 4. Interactive Post-Stage Lore NPC ([E] Talk)
        NPC postNpc = currentRoom.getPostStageNpc();
        if (postNpc != null && postNpc.isPlayerNearby(player.getCenterX(), player.getCenterY())) {
            player.cancelBowCharge();
            postNpc.startDialogue(dialogueBox, player.getHeroName(), null, null);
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

    private void updateEnemies(double dt, Room room, TileMap map, List<Rectangle> extraPlats, boolean outdoor) {
        Iterator<Enemy> enemyIter = room.getEnemies().iterator();
        while (enemyIter.hasNext()) {
            Enemy e = enemyIter.next();
            if (e.isDead()) {
                pickups.addAll(e.spawnDeathLoot());
                enemyIter.remove();

                if (e instanceof CourtyardBossEnemy && !stage7CutsceneDone && room.isStage7BossRoom()) {
                    stage7CutsceneDone = true;
                    defeatedCourtyardBoss = (CourtyardBossEnemy) e;
                    defeatedCourtyardBoss.setDefeatedKneeling(true);
                    startStage7PostBossCutscene(room);
                } else if (e instanceof FinalCitadelBossEnemy) {
                    room.setPrincessRescued(true);
                    startIsoldeRescueCutscene(room);
                }
                continue;
            }

            e.setRoomContext(map, extraPlats, outdoor);
            e.update(dt);
            e.updateAI(dt, player, projectiles, particles);
            map.resolveCollisions(e, dt, false, extraPlats, outdoor);
            map.clampEntityToPlayableBounds(e, outdoor);
            e.checkContactPlayer(player, damageNumbers);

            if (e instanceof FinalCitadelBossEnemy && ((FinalCitadelBossEnemy) e).consumePhase2TransitionPending()) {
                cutsceneMode = CutsceneMode.FINAL_PHASE2_TRANSITION;
                cutsceneTimer = 1.20;
                cutsceneFocusX = e.getCenterX();
                cutsceneFocusY = e.getCenterY();
            }
        }
    }

    private void startStage7PostBossCutscene(Room room) {
        projectiles.clear();
        cutsceneMode = CutsceneMode.STAGE7_BOSS_DEFEAT;
        cutsceneTimer = 0.0;
        cutsceneFocusX = defeatedCourtyardBoss.getCenterX();
        cutsceneFocusY = defeatedCourtyardBoss.getCenterY() - 8;
        cutsceneDialogueActive = true;

        List<DialogueBox.Line> lines = new ArrayList<>();
        Color bossCol = new Color(0xfabc2a);
        Color heroCol = new Color(0x3ad6f2);
        lines.add(new DialogueBox.Line("Seraph Warden Aurelius", bossCol, false,
                "Enough... Your conviction cuts deeper than solar steel, " + player.getHeroName() + "."));
        lines.add(new DialogueBox.Line(player.getHeroName(), heroCol, true,
                "Step aside, Aurelius. Sovereign Vaelgor holds Princess Isolde inside the Inner Citadel!"));
        lines.add(new DialogueBox.Line("Seraph Warden Aurelius", bossCol, false,
                "Then hear the Grand Castle Door unseal! Cross the Entrance Hall, brave the Royal Library, and claim her freedom!"));

        dialogueBox.start(lines, () -> {
            cutsceneDialogueActive = false;
            cutsceneMode = CutsceneMode.STAGE7_DOOR_OPEN;
            cutsceneTimer = 1.65;
            BuildingStructure door = room.getGrandCastleDoor();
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

        cutsceneMode = CutsceneMode.STAGE8_THRONE_INTRO;
        cutsceneTimer = 0.0;
        cutsceneFocusX = isoX;
        cutsceneFocusY = isoY;
        cutsceneDialogueActive = true;
        SoundManager.setBgmTheme(SoundManager.BgmTheme.AMBIENT);

        List<DialogueBox.Line> lines = new ArrayList<>();
        Color isoCol = new Color(0x96f2ff);
        Color vaelCol = new Color(0xe33042);
        Color heroCol = new Color(0xfabc2a);

        lines.add(new DialogueBox.Line("Princess Isolde", isoCol, false,
                player.getHeroName() + "! Be careful - Vaelgor commands the heart of The Abyss from that throne!"));
        lines.add(new DialogueBox.Line(player.getHeroName(), heroCol, true,
                "Hang on, Your Highness! Sovereign Vaelgor, release Princess Isolde at once!"));
        lines.add(new DialogueBox.Line("Sovereign Vaelgor", vaelCol, false,
                "A mortal challenger dares tread my Throne Room? Rise, steel of Eldoria - show me what defiance looks like!"));

        dialogueBox.start(lines, () -> {
            cutsceneDialogueActive = false;
            cutsceneMode = CutsceneMode.NONE;
            if (boss != null) {
                boss.riseFromThrone();
            }
            SoundManager.setBgmTheme(SoundManager.BgmTheme.FINAL_BOSS_METAL);
            renderer.addShake(0.50, 7);
        });
        // Smooth pan begins immediately toward boss during line 2-3 inside updateCutscene!
        cutsceneFocusX = isoX;
        cutsceneFocusY = isoY;
        if (boss != null) {
            cutsceneTimer = 0.0;
        }
        // Store boss coords neatly via focus progression
        this.throneCutsceneBossX = bossX;
        this.throneCutsceneBossY = bossY;
        this.throneCutsceneIsoldeX = isoX;
        this.throneCutsceneIsoldeY = isoY;
    }

    private double throneCutsceneIsoldeX, throneCutsceneIsoldeY, throneCutsceneBossX, throneCutsceneBossY;

    private void startIsoldeRescueCutscene(Room room) {
        projectiles.clear();
        cutsceneMode = CutsceneMode.ISOLDE_RESCUED;
        cutsceneTimer = 0.0;
        double isoX = room.getPrincessIsoldeX() > 0 ? room.getPrincessIsoldeX() + 16 : player.getCenterX();
        double isoY = room.getPrincessIsoldeY() > 0 ? room.getPrincessIsoldeY() - 8 : player.getCenterY();
        cutsceneFocusX = isoX;
        cutsceneFocusY = isoY;
        cutsceneDialogueActive = true;
        SoundManager.setBgmTheme(SoundManager.BgmTheme.TAVERN);

        List<DialogueBox.Line> lines = new ArrayList<>();
        lines.add(new DialogueBox.Line("Princess Isolde", new Color(0x96f2ff), false,
                "The Abyssal seals are mending... " + player.getHeroName() + ", you truly saved Eldoria!"));
        lines.add(new DialogueBox.Line(player.getHeroName(), new Color(0xfabc2a), true,
                "It is over, Princess Isolde. Let us return to King Aldric and restore the Kingdom!"));
        dialogueBox.start(lines, () -> {
            cutsceneDialogueActive = false;
            cutsceneMode = CutsceneMode.NONE;
            victory = true;
            SoundManager.play(SoundManager.Sound.ROOM_CLEAR);
        });
    }

    private void updateCutscene(double dt, Room currentRoom) {
        currentRoom.update(dt);
        particles.removeIf(pt -> !pt.update(dt));
        damageNumbers.removeIf(dn -> !dn.update(dt));
        beams.removeIf(b -> !b.update(dt));

        // Target cinematic black bars & smooth zoom
        double targetZoom = 1.42;
        double targetBars = 52.0;
        cameraZoom += (targetZoom - cameraZoom) * Math.min(1.0, dt * 4.5);
        letterboxPx += (targetBars - letterboxPx) * Math.min(1.0, dt * 6.5);

        if (cutsceneMode == CutsceneMode.STAGE7_BOSS_DEFEAT || cutsceneMode == CutsceneMode.ISOLDE_RESCUED) {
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
            // Start focused on Princess Isolde (Line 0), then pan onto Sovereign Vaelgor seated on his Abyssal Throne!
            if (dialogueBox.isOpen() && dialogueBox.getCurrentIndex() == 0) {
                cutsceneFocusX += (throneCutsceneIsoldeX - cutsceneFocusX) * Math.min(1.0, dt * 6.0);
                cutsceneFocusY += (throneCutsceneIsoldeY - cutsceneFocusY) * Math.min(1.0, dt * 6.0);
            } else {
                cutsceneFocusX += (throneCutsceneBossX - cutsceneFocusX) * Math.min(1.0, dt * 4.2);
                cutsceneFocusY += (throneCutsceneBossY - cutsceneFocusY) * Math.min(1.0, dt * 4.2);
            }
            dialogueBox.update(dt);
            if (cutsceneDialogueActive) {
                dialogueBox.handleInput(
                        false, false,
                        input.wasPressed(Action.RESTART) || input.wasPressed(Action.INTERACT) || input.wasPressed(Action.JUMP),
                        false, -1, input.getMouseX(), input.getMouseY(), input.wasLeftPressed()
                );
            }
        } else if (cutsceneMode == CutsceneMode.FINAL_PHASE2_TRANSITION) {
            cutsceneTimer -= dt;
            if (cutsceneTimer <= 0) {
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
        Iterator<Projectile> projIter = projectiles.iterator();
        while (projIter.hasNext()) {
            Projectile p = projIter.next();
            p.update(dt, currentRoom.getEnemies());
            if (!p.isActive()) {
                projIter.remove();
                continue;
            }

            if (p.getOwner() == Projectile.Owner.PLAYER && !tossedCoins.isEmpty()) {
                boolean coinSnapped = false;
                for (TossedCoin c : tossedCoins) {
                    if (c.isActive() && p.getBounds().intersects(c.getBounds())) {
                        c.deactivate();
                        Enemy target = findNearestEnemy(currentRoom.getEnemies(), c.getX(), c.getY());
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
                        projIter.remove();
                        coinSnapped = true;
                        break;
                    }
                }
                if (coinSnapped) continue;
            }

            int col = (int) (p.getX() / Constants.TILE);
            int row = (int) (p.getY() / Constants.TILE);
            if (TileMap.isSolid(map.getForeground(col, row))) {
                p.deactivate();
                projIter.remove();
                particles.add(Particle.createImpact(sprites, p.getX(), p.getY(), Particle.Type.SPARK));
                continue;
            }

            Rectangle pBox = p.getBounds();
            if (p.getOwner() == Projectile.Owner.PLAYER) {
                boolean hitEnemy = false;
                for (Enemy e : currentRoom.getEnemies()) {
                    if (!e.isDead() && e.getBounds().intersects(pBox)) {
                        boolean guarded = !p.isCrit() && e.blocksFrontalHit(p.getX(), p.getY());
                        int dealt = guarded ? Math.max(1, (int) Math.round(p.getDamage() * 0.20)) : p.getDamage();
                        e.takeDamage(dealt);
                        e.applyKnockback(p.getVx() * (guarded ? 0.12 : 0.28), p.getVy() * 0.2 - 30);
                        SoundManager.play(guarded ? SoundManager.Sound.PARRY_CLANG : SoundManager.Sound.HIT);
                        particles.add(Particle.createImpact(sprites, p.getX(), p.getY(),
                                guarded ? Particle.Type.SPARK : ((e instanceof SlimeEnemy) ? Particle.Type.SLIME : Particle.Type.BLOOD)));
                        damageNumbers.add(new DamageNumber(e.getCenterX(), e.getY() - 4,
                                guarded ? ("GUARD " + dealt) : (dealt + (p.isCrit() ? "!" : "")),
                                guarded ? new Color(0x9cb4cc) : (p.isCrit() ? new Color(0xfabc2a) : Color.YELLOW), !guarded && p.isCrit()));
                        p.deactivate();
                        projIter.remove();
                        hitEnemy = true;
                        break;
                    }
                }
                if (!hitEnemy && turret != null && turret.getBounds().intersects(pBox) && p.isCrit()) {
                    if (turret.onReflectedHit(particles, damageNumbers)) {
                        currentRoom.notifyTutorialParryReflect();
                    }
                    p.deactivate();
                    projIter.remove();
                    hitEnemy = true;
                }
                if (!hitEnemy) {
                    for (TrainingDummy td : currentRoom.getTrainingDummies()) {
                        if (td.getBounds().intersects(pBox)) {
                            td.onHit(p.getDamage(), p.getVx() >= 0, particles, damageNumbers);
                            currentRoom.notifyTutorialSwitchOrHit();
                            p.deactivate();
                            projIter.remove();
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
                    projIter.remove();
                }
            }
        }
    }

    private void updatePickups(double dt, TileMap map) {
        Iterator<Pickup> pickIter = pickups.iterator();
        while (pickIter.hasNext()) {
            Pickup pick = pickIter.next();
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
                    pickIter.remove();
                } else if (pick.getType() == Pickup.Type.HEART) {
                    player.heal(pick.getValue());
                    SoundManager.play(SoundManager.Sound.COIN);
                    damageNumbers.add(new DamageNumber(player.getCenterX(), player.getY() - 4,
                            "+" + pick.getValue() + " HP", new Color(0x62db58), false));
                    pick.collect();
                    pickIter.remove();
                } else if (pick.getType() == Pickup.Type.CONSUMABLE && pick.getConsumable() != null) {
                    // Auto-pick consumables if an empty/stackable Slot 3/4 is free; otherwise wait for [E] swap!
                    if (player.tryAddConsumable(pick.getConsumable())) {
                        SoundManager.play(SoundManager.Sound.PURCHASE);
                        damageNumbers.add(new DamageNumber(player.getCenterX(), player.getY() - 4,
                                "+1 " + pick.getConsumable().displayName, pick.getConsumable().color, false));
                        pick.collect();
                        pickIter.remove();
                    }
                }
                // WEAPON drops intentionally DO NOT auto-equip — require [E] press!
            }
        }
    }

    private Enemy findNearestEnemy(List<Enemy> enemies, double x, double y) {
        Enemy best = null;
        double bestDist = 640.0;
        for (Enemy e : enemies) {
            if (e.isDead()) continue;
            double d = Math.hypot(e.getCenterX() - x, e.getCenterY() - y);
            if (d < bestDist) { bestDist = d; best = e; }
        }
        return best;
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
        syncBgm(room);
        if (room.isFinalBossRoom() && !stage8IntroDone) {
            room.update(0.25); // spawn Vaelgor immediately seated on throne for live cutscene!
            startStage8ThroneIntroCutscene(room);
        }
    }

    public synchronized void render(Graphics2D g) {
        g.setColor(new Color(0x0e1017));
        g.fillRect(0, 0, Constants.UI_W, Constants.UI_H);

        int renderCamX = (int) Math.round(camX) + renderer.getShakeOffsetX();
        int renderCamY = (int) Math.round(camY) + renderer.getShakeOffsetY();
        Room room = dungeon.getCurrentRoom();

        AffineTransform oldTx = g.getTransform();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.scale(Constants.UI_SCALE * cameraZoom, Constants.UI_SCALE * cameraZoom);

        room.render(g, renderCamX, renderCamY, player.getCenterX(), player.getCenterY());
        if (defeatedCourtyardBoss != null) {
            defeatedCourtyardBoss.render(g, renderCamX, renderCamY);
        }
        for (Pickup pick : pickups) pick.render(g, renderCamX, renderCamY);
        for (TossedCoin coin : tossedCoins) coin.render(g, renderCamX, renderCamY);
        for (Enemy e : room.getEnemies()) e.render(g, renderCamX, renderCamY);
        player.render(g, renderCamX, renderCamY);
        for (Projectile p : projectiles) p.render(g, renderCamX, renderCamY);
        for (BeamEffect b : beams) b.render(g, renderCamX, renderCamY);
        for (Particle pt : particles) pt.render(g, renderCamX, renderCamY);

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
            g.setStroke(new BasicStroke(3.2f));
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

        for (DamageNumber dn : damageNumbers) dn.render(g, renderCamX, renderCamY);
        renderWorldInteractPrompts(g, room, renderCamX, renderCamY);

        if (cutsceneMode == CutsceneMode.FINAL_PHASE2_TRANSITION) {
            g.setFont(FONT_BANNER);
            String ph = "PHASE II - ABYSSAL APOTHEOSIS!";
            int px = (Constants.UI_W - g.getFontMetrics().stringWidth(ph)) / 2;
            text(g, ph, px, 118, new Color(0xe33042));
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
            hud.render(g, player, dungeon, input.getMouseX(), input.getMouseY());
        }

        weaponShop.render(g, player);
        dialogueBox.render(g);

        if (letterboxPx <= 1.0) {
            g.setFont(FONT_SMALL);
            text(g, room.getTitle() + "  |  FPS " + fps, 16, Constants.UI_H - 10, new Color(0x8a96ba));

            String controlsTip = "[1/2] Weapons  |  [3/4] Potions  |  [E] Swap/Talk  |  [ESC] Pause";
            int ctw = g.getFontMetrics().stringWidth(controlsTip);
            text(g, controlsTip, Constants.UI_W - ctw - 16, Constants.UI_H - 10, new Color(0xa8b6cc));
        }

        if (pauseMenu.isOpen()) {
            pauseMenu.render(g);
        } else if (player.isDead()) {
            drawOverlay(g, "YOU HAVE FALLEN", "Press [ENTER] to return to Eldoria Setup", new Color(0xe62e3d));
        } else if (victory) {
            drawOverlay(g, "PRINCESS ISOLDE RESCUED!",
                    player.getHeroName() + " the " + player.getPlayerClass().displayName
                            + " shattered Sovereign Vaelgor in the Inner Citadel! Press [ENTER] for Title",
                    new Color(0xfabc2a));
        }

        if (transitionAlpha > 0) {
            g.setColor(new Color(0, 0, 0, Math.min(255, (int) (transitionAlpha * 255))));
            g.fillRect(0, 0, Constants.UI_W, Constants.UI_H);
        }
    }

    private void renderWorldInteractPrompts(Graphics2D g, Room room, int camX, int camY) {
        if (weaponShop.isOpen() || pauseMenu.isOpen() || dialogueBox.isOpen() || cutsceneMode != CutsceneMode.NONE) return;
        g.setFont(FONT_PROMPT);

        Pickup nearest = findNearestInteractablePickup();
        if (nearest != null) {
            nearest.renderComparisonTooltip(g, camX, camY, player);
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

        Chest chest = room.getChest();
        if (chest != null && chest.isPlayerNearby(player.getCenterX(), player.getCenterY())) {
            int ux = (int) Math.round((chest.getX() + 16 - camX) * Constants.UI_SCALE);
            int uy = (int) Math.round((chest.getY() - camY - 8) * Constants.UI_SCALE);
            String p = "[E] OPEN CHEST";
            int pw = g.getFontMetrics().stringWidth(p);
            text(g, p, ux - pw / 2, uy, new Color(0xfabc2a));
        }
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

    private static void text(Graphics2D g, String s, int x, int y, Color c) {
        g.setColor(Color.BLACK);
        g.drawString(s, x + 2, y + 2);
        g.setColor(c);
        g.drawString(s, x, y);
    }
}
