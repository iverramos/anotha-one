package rendering;

import utilities.Constants;
import world.BuildingStructure;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;

/**
 * Unified Live-Modding Asset Loader & Exporter for resources/sprites/:
 * - Exports every character, NPC, enemy, boss, weapon, consumable, tile, hazard tile,
 *   building structure, parallax background layer, and portrait as clean individual PNGs.
 * - Loads local disk resources/sprites/... FIRST (never overwriting user edits),
 *   falling back to classpath /resources/sprites/..., then legacy assets/ or procedural fallback,
 *   always rendered with VALUE_INTERPOLATION_NEAREST_NEIGHBOR.
 */
public final class AssetFactory {
    public static final Path SPRITE_ROOT = Path.of("resources", "sprites");
    private static final String CLASSPATH_PREFIX = "/resources/sprites/";

    private static final Map<String, BufferedImage> IMAGE_CACHE = new HashMap<>();
    private static final Map<String, BufferedImage[]> SLICE_CACHE = new HashMap<>();
    private static BufferedImage[] cachedWeaponsArray;
    private static BufferedImage[] cachedConsumablesArray;

    // Weapon IDs 0..25 mapped cleanly to editable filenames in resources/sprites/weapons/
    public static final String[] WEAPON_FILENAMES = {
            "short_sword.png",          // 0
            "titan_greatsword.png",     // 1
            "longbow.png",              // 2
            "flintlock_revolver.png",   // 3
            "staff_of_embers.png",      // 4
            "twin_daggers.png",         // 5
            "heavy_crossbow.png",       // 6
            "glacial_wand.png",         // 7
            "halberd.png",              // 8
            "broadsword.png",           // 9
            "machine_pistol.png",       // 10
            "revolver.png",             // 11
            "void_grimoire.png",        // 12
            "rune_pistol.png",          // 13
            "shotgun.png",              // 14
            "m1_garand.png",            // 15
            "railcannon.png",           // 16
            "cutlass.png",              // 17
            "broken_staff.png",         // 18
            "small_dagger.png",         // 19
            "moonlight_greatsword.png", // 20
            "crimson_rapier.png",       // 21
            "thunder_warhammer.png",    // 22
            "clockwork_crossbow.png",   // 23
            "burst_rifle.png",          // 24
            "stormcall_grimoire.png"    // 25
    };

    private static final String[] CONSUMABLE_FILENAMES = {
            "health_potion.png",
            "mana_elixir.png",
            "speed_tonic.png",
            "rage_tonic.png"
    };

    private static final String[] PORTRAIT_FILENAMES = {
            "portrait_king_aldric.png",      // 0
            "portrait_princess_isolde.png",  // 1
            "portrait_knight.png",           // 2
            "portrait_mercenary.png",        // 3
            "portrait_scholar.png",          // 4
            "portrait_rogue.png",            // 5
            "portrait_ranger.png",           // 6
            "portrait_npc.png",              // 7 (Gareth / Roderick / Caelum)
            "portrait_npc_ranger.png",       // 8 (Kaelen / Elena)
            "portrait_merchant.png",         // 9 (Vorn / Baelen)
            "portrait_npc_scholar.png",      // 10 (Theron / Valerie)
            "portrait_boss_belial.png",      // 11
            "portrait_boss_vulkar.png",      // 12
            "portrait_boss_aurelius.png",    // 13
            "portrait_boss_vaelgor.png"      // 14
    };

    private AssetFactory() {}

    public static synchronized void clearCache() {
        IMAGE_CACHE.clear();
        SLICE_CACHE.clear();
        cachedWeaponsArray = null;
        cachedConsumablesArray = null;
    }

    /** Loads a PNG relative to resources/sprites/ (disk first -> classpath fallback), returning null if absent. */
    public static synchronized BufferedImage loadImageOrNull(String relPath) {
        if (relPath == null || relPath.isEmpty()) return null;
        String norm = relPath.replace('\\', '/');
        BufferedImage cached = IMAGE_CACHE.get(norm);
        if (cached != null) return cached;

        BufferedImage raw = null;
        Path diskFile = SPRITE_ROOT.resolve(norm);
        if (Files.exists(diskFile)) {
            try {
                raw = ImageIO.read(diskFile.toFile());
            } catch (IOException ignored) {}
        }
        if (raw == null) {
            try (InputStream in = AssetFactory.class.getResourceAsStream(CLASSPATH_PREFIX + norm)) {
                if (in != null) raw = ImageIO.read(in);
            } catch (IOException ignored) {}
        }
        if (raw == null) return null;

        BufferedImage argb = toNearestArgb(raw);
        IMAGE_CACHE.put(norm, argb);
        return argb;
    }

    /** Slices an editable strip from resources/sprites/ cleanly into isolated BufferedImage frames. */
    public static synchronized BufferedImage[] loadStripOrNull(String relPath, int fw, int fh) {
        String norm = relPath.replace('\\', '/') + "#" + fw + "x" + fh;
        BufferedImage[] cached = SLICE_CACHE.get(norm);
        if (cached != null) return cached;

        BufferedImage sheet = loadImageOrNull(relPath);
        if (sheet == null || fw <= 0 || fh <= 0 || sheet.getWidth() < fw || sheet.getHeight() < fh) {
            return null;
        }
        int cols = Math.max(1, sheet.getWidth() / fw);
        BufferedImage[] frames = new BufferedImage[cols];
        for (int i = 0; i < cols; i++) {
            BufferedImage f = new BufferedImage(fw, fh, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = f.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(sheet, 0, 0, fw, fh, i * fw, 0, (i + 1) * fw, fh, null);
            g.dispose();
            frames[i] = f;
        }
        SLICE_CACHE.put(norm, frames);
        return frames;
    }

    /** Assembles the 26 weapons directly from editable resources/sprites/weapons/*.png files. */
    public static synchronized BufferedImage[] loadWeaponsFromUnified(SpriteManager legacyFallback) {
        if (cachedWeaponsArray != null) return cachedWeaponsArray;
        BufferedImage[] out = new BufferedImage[WEAPON_FILENAMES.length];
        boolean anyUnified = false;
        BufferedImage[] legacy = null;

        for (int i = 0; i < WEAPON_FILENAMES.length; i++) {
            BufferedImage img = loadImageOrNull("weapons/" + WEAPON_FILENAMES[i]);
            if (img != null) {
                out[i] = img;
                anyUnified = true;
            } else {
                if (legacy == null && legacyFallback != null) {
                    legacy = legacyFallback.slice("assets/sprites/weapons/weapons.png", 32, 32);
                }
                if (legacy != null && i < legacy.length) {
                    out[i] = legacy[i];
                } else {
                    out[i] = SpriteManager.createFallbackImage(32, 32);
                }
            }
        }
        if (anyUnified) {
            cachedWeaponsArray = out;
            return out;
        }
        return null;
    }

    /** Loads the 4 consumables directly from editable resources/sprites/weapons/*.png files. */
    public static synchronized BufferedImage[] loadConsumablesFromUnified(SpriteManager legacyFallback) {
        if (cachedConsumablesArray != null) return cachedConsumablesArray;
        BufferedImage[] out = new BufferedImage[CONSUMABLE_FILENAMES.length];
        boolean anyUnified = false;
        BufferedImage[] legacy = null;
        for (int i = 0; i < CONSUMABLE_FILENAMES.length; i++) {
            BufferedImage img = loadImageOrNull("weapons/" + CONSUMABLE_FILENAMES[i]);
            if (img != null) {
                out[i] = img;
                anyUnified = true;
            } else {
                if (legacy == null && legacyFallback != null) {
                    legacy = legacyFallback.slice("assets/sprites/items/consumables.png", 32, 32);
                }
                out[i] = (legacy != null && i < legacy.length) ? legacy[i] : SpriteManager.createFallbackImage(32, 32);
            }
        }
        if (anyUnified) {
            cachedConsumablesArray = out;
            return out;
        }
        return null;
    }

    /** Loads a named dialogue portrait (e.g. "king_aldric.png" or "portrait_king_aldric.png") from resources/sprites/portraits/. */
    public static BufferedImage loadPortrait(String portraitFile, SpriteManager legacySprites, int fallbackIdx) {
        if (portraitFile != null && !portraitFile.isEmpty() && !"portrait_hero.png".equalsIgnoreCase(portraitFile)) {
            BufferedImage direct = loadImageOrNull("portraits/" + portraitFile);
            if (direct != null) return direct;
            if ("narrator.png".equalsIgnoreCase(portraitFile)) {
                return getOrBuildNarratorSealPortrait();
            }
            String mapped = resolveFallbackPortraitFile(portraitFile);
            if (mapped != null) {
                BufferedImage mappedImg = loadImageOrNull("portraits/" + mapped);
                if (mappedImg != null) return mappedImg;
            }
        }
        if (legacySprites != null) {
            BufferedImage[] sheet = legacySprites.sprite("portraits");
            if (sheet != null && sheet.length > 0) {
                int idx = Math.min(sheet.length - 1, Math.max(0, fallbackIdx));
                return sheet[idx];
            }
        }
        return SpriteManager.createFallbackImage(128, 128);
    }

    private static BufferedImage cachedNarratorSeal;

    private static synchronized BufferedImage getOrBuildNarratorSealPortrait() {
        if (cachedNarratorSeal != null) return cachedNarratorSeal;
        BufferedImage img = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        // Dark-gothic Abyssal Covenant Seal Crest (128x128 transparent bust slot)
        g.setColor(new Color(0x0c0a12));
        g.fillOval(22, 22, 84, 84);
        g.setColor(new Color(0x4a526e));
        g.fillOval(26, 26, 76, 76);
        g.setColor(new Color(0x161422));
        g.fillOval(34, 34, 60, 60);
        // Inner fractured silver seal ring & glowing primordial heart
        g.setColor(new Color(0x96f2ff));
        g.drawOval(34, 34, 60, 60);
        g.setColor(new Color(0xfabc2a));
        g.drawOval(26, 26, 76, 76);
        int[] rx = {64, 82, 64, 46};
        int[] ry = {38, 64, 90, 64};
        g.setColor(new Color(0xad47f0));
        g.fillPolygon(rx, ry, 4);
        g.setColor(new Color(0x96f2ff));
        g.fillOval(54, 54, 20, 20);
        g.setColor(Color.WHITE);
        g.fillOval(60, 58, 8, 8);
        g.dispose();
        cachedNarratorSeal = img;
        return img;
    }

    private static String resolveFallbackPortraitFile(String portraitFile) {
        if (portraitFile == null) return null;
        switch (portraitFile.toLowerCase()) {
            case "king_aldric.png":      return "portrait_king_aldric.png";
            case "isolde.png":           return "portrait_princess_isolde.png";
            case "edric_vale.png":
            case "lucien_ashford.png":   return "portrait_npc.png";
            case "sister_elowen.png":
            case "mara_thorn.png":       return "portrait_npc_ranger.png";
            case "bram_ordel.png":
            case "merrick.png":          return "portrait_merchant.png";
            case "archivist_caelan.png":
            case "liora_fen.png":
            case "archivist_theron.png": return "portrait_npc_scholar.png";
            case "garran_boss.png":      return "portrait_boss_belial.png";
            case "veyra_boss.png":       return "portrait_boss_malakor.png";
            case "ordrik_boss.png":      return "portrait_boss_vulkar.png";
            case "nymara_boss.png":      return "portrait_boss_thalassor.png";
            case "aureon_boss.png":      return "portrait_boss_aurelius.png";
            case "seraphel_boss.png":    return "portrait_boss_vaelgor.png";
            case "winston.png":          return "winston.png";
            case "unknown_voice.png":
            case "archive_recording.png":return "archive_recording.png";
            default:                     return null;
        }
    }

    /** Maps a SpriteManager spriteId cleanly to its editable resources/sprites/ path, or null if not mapped. */
    public static String mapSpriteIdToUnifiedPath(String spriteId) {
        if (spriteId == null) return null;
        switch (spriteId) {
            case "hero":
            case "hero_knight":       return "characters/knight.png";
            case "hero_mercenary":    return "characters/mercenary.png";
            case "hero_scholar":      return "characters/scholar.png";
            case "hero_rogue":        return "characters/rogue.png";
            case "hero_ranger":       return "characters/ranger.png";
            case "king_aldric":       return "characters/king_aldric.png";
            case "princess_isolde":
            case "princess_lyra":     return "characters/princess_isolde.png";
            case "rogue_dagger":      return "weapons/rogue_dagger.png";

            case "husk":              return "enemies/husk.png";
            case "stray":             return "enemies/stray.png";
            case "blink_stalker":     return "enemies/blink_stalker.png";
            case "dusk_raven":        return "enemies/crow.png";
            case "abyssal_alchemist": return "enemies/alchemist.png";
            case "clockwork_hound":   return "enemies/chain_hound.png";
            case "gargoyle_bomber":   return "enemies/gargoyle.png";
            case "cursed_weaver":     return "enemies/spell_weaver.png";
            case "mossback_golem":    return "enemies/boiler_golem.png";
            case "gilded_sentinel":   return "enemies/gilded_sentinel.png";
            case "aegis_sentinel":    return "enemies/aegis_sentinel.png";
            case "blight_drone":      return "enemies/blight_drone.png";
            case "phantom_wisp":      return "enemies/phantom_wisp.png";
            case "void_reaper":       return "enemies/void_reaper.png";
            case "seraph_construct":  return "enemies/seraph_construct.png";
            case "slime":             return "enemies/slime.png";
            case "bat":               return "enemies/bat.png";
            case "skeleton":          return "enemies/skeleton.png";
            case "mage":              return "enemies/mage.png";
            case "training_dummy":    return "enemies/training_dummy.png";
            case "training_turret":   return "enemies/training_turret.png";

            case "boss":
            case "boss_belial":       return "enemies/boss_stage1.png";
            case "boss_malakor":      return "enemies/boss_stage3.png";
            case "juggernaut":        return "enemies/boss_stage5.png";
            case "boss_cistern":      return "enemies/boss_stage6.png";
            case "boss_courtyard":    return "enemies/boss_stage7.png";
            case "boss_sovereign":    return "enemies/boss_final.png";
            case "boss_winston":      return "enemies/boss_winston.png";

            case "angel_statue":      return "buildings/angel_statue.png";
            case "weeping_willow":    return "buildings/weeping_willow.png";
            default:                  return null;
        }
    }

    /** Maps a tilesetId to its editable PNG inside resources/sprites/tiles/. */
    public static String mapTilesetIdToUnifiedPath(String tilesetId) {
        if (tilesetId == null) return null;
        switch (tilesetId) {
            case "village":     return "tiles/village_tileset.png";
            case "forest":      return "tiles/forest_tileset.png";
            case "ruins":       return "tiles/ruins_tileset.png";
            case "underground": return "tiles/underground_tileset.png";
            case "castle":      return "tiles/castle_tileset.png";
            case "dungeon":     return "tiles/dungeon_tileset.png";
            default:            return null;
        }
    }

    /**
     * Populates missing files in the unified resources/ directory (never overwriting existing files).
     */
    public static synchronized void ensureUnifiedResourcesExported(Path legacyAssetsRoot) {
        ensureUnifiedResourcesExported(legacyAssetsRoot, false);
    }

    /**
     * Exports assets into unified resources/sprites/ (overwriting when forceOverwrite is true).
     */
    public static synchronized void ensureUnifiedResourcesExported(Path legacyAssetsRoot, boolean forceOverwrite) {
        try {
            String[] dirs = {
                    "characters", "enemies", "weapons", "tiles", "buildings", "backgrounds", "portraits"
            };
            for (String d : dirs) {
                Files.createDirectories(SPRITE_ROOT.resolve(d));
            }
            Files.createDirectories(Path.of("resources", "audio"));
            mirrorAudioResources();

            // 1. Playable Classes & Friendly NPCs (resources/sprites/characters/)
            copyFile(legacyAssetsRoot.resolve("sprites/player/hero_knight.png"),     SPRITE_ROOT.resolve("characters/knight.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/player/hero_mercenary.png"),  SPRITE_ROOT.resolve("characters/mercenary.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/player/hero_scholar.png"),    SPRITE_ROOT.resolve("characters/scholar.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/player/hero_rogue.png"),      SPRITE_ROOT.resolve("characters/rogue.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/player/hero_ranger.png"),     SPRITE_ROOT.resolve("characters/ranger.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/npcs/king_aldric.png"),       SPRITE_ROOT.resolve("characters/king_aldric.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/npcs/isolde.png"),            SPRITE_ROOT.resolve("characters/princess_isolde.png"), forceOverwrite);

            // Slice npcs.png (0: Knight Ally, 1: Ranger Ally, 2: Forger/Scholar Ally, 3: Royal Guard, 4: Townsfolk)
            Path npcsSheetPath = legacyAssetsRoot.resolve("sprites/npcs/npcs.png");
            if (Files.exists(npcsSheetPath)) {
                BufferedImage npcsSheet = ImageIO.read(npcsSheetPath.toFile());
                if (npcsSheet != null && npcsSheet.getWidth() >= 96) {
                    BufferedImage n0 = cropFrame(npcsSheet, 0, 0, 32, 32);
                    BufferedImage n1 = cropFrame(npcsSheet, 32, 0, 32, 32);
                    BufferedImage n2 = cropFrame(npcsSheet, 64, 0, 32, 32);
                    writeImage(n2, SPRITE_ROOT.resolve("characters/merchant.png"), forceOverwrite);
                    writeImage(n0, SPRITE_ROOT.resolve("characters/instructor_gareth.png"), forceOverwrite);
                    writeImage(n0, SPRITE_ROOT.resolve("characters/stage_npc_1.png"), forceOverwrite);
                    writeImage(n1, SPRITE_ROOT.resolve("characters/stage_npc_2.png"), forceOverwrite);
                    writeImage(n1, SPRITE_ROOT.resolve("characters/stage_npc_3.png"), forceOverwrite);
                    writeImage(n2, SPRITE_ROOT.resolve("characters/stage_npc_4.png"), forceOverwrite);
                    writeImage(n2, SPRITE_ROOT.resolve("characters/stage_npc_5.png"), forceOverwrite);
                    writeImage(n1, SPRITE_ROOT.resolve("characters/stage_npc_6.png"), forceOverwrite);
                    writeImage(n0, SPRITE_ROOT.resolve("characters/stage_npc_7.png"), forceOverwrite);
                    if (npcsSheet.getWidth() >= 160) {
                        writeImage(cropFrame(npcsSheet, 96, 0, 32, 32), SPRITE_ROOT.resolve("characters/royal_guard.png"), forceOverwrite);
                        writeImage(cropFrame(npcsSheet, 128, 0, 32, 32), SPRITE_ROOT.resolve("characters/townsfolk.png"), forceOverwrite);
                    }
                }
            }
            Path isoldeSrc = legacyAssetsRoot.resolve("sprites/npcs/isolde.png");
            if (Files.exists(isoldeSrc) && (forceOverwrite || !Files.exists(SPRITE_ROOT.resolve("characters/stage_npc_8.png")))) {
                BufferedImage isoSheet = ImageIO.read(isoldeSrc.toFile());
                if (isoSheet != null && isoSheet.getWidth() >= 32 && isoSheet.getHeight() >= 32) {
                    writeImage(cropFrame(isoSheet, 0, 0, 32, 32), SPRITE_ROOT.resolve("characters/stage_npc_8.png"), forceOverwrite);
                }
            }

            // 2. Enemies & Bosses (resources/sprites/enemies/)
            copyFile(legacyAssetsRoot.resolve("sprites/enemies/husk.png"),              SPRITE_ROOT.resolve("enemies/husk.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/enemies/stray.png"),             SPRITE_ROOT.resolve("enemies/stray.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/enemies/blink_stalker.png"),     SPRITE_ROOT.resolve("enemies/blink_stalker.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/enemies/dusk_raven.png"),        SPRITE_ROOT.resolve("enemies/crow.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/enemies/abyssal_alchemist.png"), SPRITE_ROOT.resolve("enemies/alchemist.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/enemies/clockwork_hound.png"),   SPRITE_ROOT.resolve("enemies/chain_hound.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/enemies/gargoyle_bomber.png"),   SPRITE_ROOT.resolve("enemies/gargoyle.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/enemies/cursed_weaver.png"),     SPRITE_ROOT.resolve("enemies/spell_weaver.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/enemies/mossback_golem.png"),    SPRITE_ROOT.resolve("enemies/boiler_golem.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/enemies/gilded_sentinel.png"),   SPRITE_ROOT.resolve("enemies/gilded_sentinel.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/enemies/aegis_sentinel.png"),    SPRITE_ROOT.resolve("enemies/aegis_sentinel.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/enemies/blight_drone.png"),      SPRITE_ROOT.resolve("enemies/blight_drone.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/enemies/phantom_wisp.png"),      SPRITE_ROOT.resolve("enemies/phantom_wisp.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/enemies/void_reaper.png"),       SPRITE_ROOT.resolve("enemies/void_reaper.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/enemies/seraph_construct.png"),  SPRITE_ROOT.resolve("enemies/seraph_construct.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/enemies/slime.png"),             SPRITE_ROOT.resolve("enemies/slime.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/enemies/bat.png"),               SPRITE_ROOT.resolve("enemies/bat.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/enemies/skeleton.png"),          SPRITE_ROOT.resolve("enemies/skeleton.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/enemies/mage.png"),              SPRITE_ROOT.resolve("enemies/mage.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/enemies/dummy.png"),             SPRITE_ROOT.resolve("enemies/training_dummy.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/enemies/training_turret.png"),   SPRITE_ROOT.resolve("enemies/training_turret.png"), forceOverwrite);

            copyFile(legacyAssetsRoot.resolve("sprites/bosses/belial.png"),             SPRITE_ROOT.resolve("enemies/boss_stage1.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/bosses/malakor.png"),            SPRITE_ROOT.resolve("enemies/boss_stage3.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/bosses/juggernaut.png"),         SPRITE_ROOT.resolve("enemies/boss_stage5.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/bosses/cistern_boss.png"),       SPRITE_ROOT.resolve("enemies/boss_stage6.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/bosses/courtyard_boss.png"),     SPRITE_ROOT.resolve("enemies/boss_stage7.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/bosses/sovereign.png"),          SPRITE_ROOT.resolve("enemies/boss_final.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/bosses/winston.png"),            SPRITE_ROOT.resolve("enemies/boss_winston.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/npcs/winston_portrait.png"),     SPRITE_ROOT.resolve("portraits/winston.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/npcs/archive_recording.png"),    SPRITE_ROOT.resolve("portraits/archive_recording.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("sprites/items/moon_archive.png"),        SPRITE_ROOT.resolve("weapons/moon_archive.png"), forceOverwrite);

            // 3. Individual Weapons & Consumables (resources/sprites/weapons/)
            Path wSheetPath = legacyAssetsRoot.resolve("sprites/weapons/weapons.png");
            if (Files.exists(wSheetPath)) {
                BufferedImage wSheet = ImageIO.read(wSheetPath.toFile());
                if (wSheet != null) {
                    for (int i = 0; i < WEAPON_FILENAMES.length; i++) {
                        if ((i + 1) * 32 <= wSheet.getWidth()) {
                            writeImage(cropFrame(wSheet, i * 32, 0, 32, 32), SPRITE_ROOT.resolve("weapons/" + WEAPON_FILENAMES[i]), forceOverwrite);
                        }
                    }
                }
            }
            copyFile(legacyAssetsRoot.resolve("sprites/weapons/rogue_dagger.png"), SPRITE_ROOT.resolve("weapons/rogue_dagger.png"), forceOverwrite);
            Path cSheetPath = legacyAssetsRoot.resolve("sprites/items/consumables.png");
            if (Files.exists(cSheetPath)) {
                BufferedImage cSheet = ImageIO.read(cSheetPath.toFile());
                if (cSheet != null) {
                    for (int i = 0; i < CONSUMABLE_FILENAMES.length; i++) {
                        if ((i + 1) * 32 <= cSheet.getWidth()) {
                            writeImage(cropFrame(cSheet, i * 32, 0, 32, 32), SPRITE_ROOT.resolve("weapons/" + CONSUMABLE_FILENAMES[i]), forceOverwrite);
                        }
                    }
                }
            }

            // 4. Tiles & Hazard Icons (resources/sprites/tiles/)
            copyFile(legacyAssetsRoot.resolve("tilesets/village/tileset.png"),     SPRITE_ROOT.resolve("tiles/village_tileset.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("tilesets/forest/tileset.png"),      SPRITE_ROOT.resolve("tiles/forest_tileset.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("tilesets/ruins/tileset.png"),       SPRITE_ROOT.resolve("tiles/ruins_tileset.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("tilesets/underground/tileset.png"), SPRITE_ROOT.resolve("tiles/underground_tileset.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("tilesets/dungeon/tileset.png"),     SPRITE_ROOT.resolve("tiles/dungeon_tileset.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("tilesets/castle/tileset.png"),      SPRITE_ROOT.resolve("tiles/castle_tileset.png"), forceOverwrite);
            exportIndividualStageTiles(legacyAssetsRoot, forceOverwrite);

            // 5. Buildings & Props (resources/sprites/buildings/)
            copyFile(legacyAssetsRoot.resolve("buildings/medieval/angel_statue.png"),  SPRITE_ROOT.resolve("buildings/angel_statue.png"), forceOverwrite);
            copyFile(legacyAssetsRoot.resolve("buildings/medieval/weeping_willow.png"),SPRITE_ROOT.resolve("buildings/weeping_willow.png"), forceOverwrite);
            exportArchitecturalStructures(legacyAssetsRoot, forceOverwrite);

            // 6. Seamless Looping Parallax Layers for Stages 0..8 (resources/sprites/backgrounds/)
            String[] stageParallaxSrc = {
                    "backgrounds/harbor/parallax.png",    // Stage 0
                    "backgrounds/outskirts/parallax.png", // Stage 1
                    "backgrounds/forest/parallax.png",    // Stage 2
                    "backgrounds/ruins/parallax.png",     // Stage 3
                    "backgrounds/caverns/parallax.png",   // Stage 4
                    "backgrounds/foundry/parallax.png",   // Stage 5
                    "backgrounds/caverns/parallax.png",   // Stage 6
                    "backgrounds/courtyard/parallax.png", // Stage 7
                    "backgrounds/citadel/parallax.png"    // Stage 8
            };
            for (int st = 0; st < stageParallaxSrc.length; st++) {
                Path farOut = SPRITE_ROOT.resolve("backgrounds/stage" + st + "_bg_far.png");
                Path midOut = SPRITE_ROOT.resolve("backgrounds/stage" + st + "_bg_mid.png");
                if (forceOverwrite || !Files.exists(farOut) || !Files.exists(midOut)) {
                    Path src = legacyAssetsRoot.resolve(stageParallaxSrc[st]);
                    if (Files.exists(src)) {
                        BufferedImage p = ImageIO.read(src.toFile());
                        if (p != null && p.getWidth() >= Constants.VIEW_W && p.getHeight() >= Constants.VIEW_H * 2) {
                            writeImage(cropFrame(p, 0, 0, Constants.VIEW_W, Constants.VIEW_H), farOut, forceOverwrite);
                            writeImage(cropFrame(p, 0, Constants.VIEW_H, Constants.VIEW_W, Constants.VIEW_H), midOut, forceOverwrite);
                        }
                    }
                }
            }

            // 7. Individual 128x128 Portraits (resources/sprites/portraits/)
            Path pSheetPath = legacyAssetsRoot.resolve("sprites/npcs/portraits.png");
            if (Files.exists(pSheetPath)) {
                BufferedImage pSheet = ImageIO.read(pSheetPath.toFile());
                if (pSheet != null && pSheet.getWidth() >= 15 * 128) {
                    for (int i = 0; i < PORTRAIT_FILENAMES.length; i++) {
                        writeImage(cropFrame(pSheet, i * 128, 0, 128, 128), SPRITE_ROOT.resolve("portraits/" + PORTRAIT_FILENAMES[i]), forceOverwrite);
                    }
                    Path veyraP = legacyAssetsRoot.resolve("sprites/npcs/veyra_portrait.png");
                    if (Files.exists(veyraP)) {
                        copyFile(veyraP, SPRITE_ROOT.resolve("portraits/portrait_boss_malakor.png"), forceOverwrite);
                    } else {
                        copyFile(SPRITE_ROOT.resolve("portraits/portrait_boss_belial.png"), SPRITE_ROOT.resolve("portraits/portrait_boss_malakor.png"), forceOverwrite);
                    }
                    Path nymaraP = legacyAssetsRoot.resolve("sprites/npcs/nymara_portrait.png");
                    if (Files.exists(nymaraP)) {
                        copyFile(nymaraP, SPRITE_ROOT.resolve("portraits/portrait_boss_thalassor.png"), forceOverwrite);
                    } else {
                        copyFile(SPRITE_ROOT.resolve("portraits/portrait_boss_vulkar.png"), SPRITE_ROOT.resolve("portraits/portrait_boss_thalassor.png"), forceOverwrite);
                    }
                }
            }
        } catch (IOException ex) {
            System.err.println("[AssetFactory] Warning exporting unified sprites: " + ex.getMessage());
        }
    }

    private static void mirrorAudioResources() {
        Path srcAudio = Path.of("src", "resources", "audio");
        Path dstAudio = Path.of("resources", "audio");
        if (!Files.isDirectory(srcAudio)) return;
        try (java.nio.file.DirectoryStream<Path> stream = Files.newDirectoryStream(srcAudio)) {
            for (Path p : stream) {
                if (Files.isRegularFile(p)) {
                    copyIfMissing(p, dstAudio.resolve(p.getFileName()));
                }
            }
        } catch (IOException ignored) {}
    }

    private static void exportIndividualStageTiles(Path legacyAssetsRoot, boolean forceOverwrite) throws IOException {
        Path dunPath = legacyAssetsRoot.resolve("tilesets/dungeon/tileset.png");
        if (Files.exists(dunPath)) {
            BufferedImage ts = ImageIO.read(dunPath.toFile());
            if (ts != null && ts.getWidth() >= 512) {
                writeImage(cropFrame(ts, 1 * 32, 0, 32, 32), SPRITE_ROOT.resolve("tiles/ground_tile.png"), forceOverwrite);
                writeImage(cropFrame(ts, 3 * 32, 0, 32, 32), SPRITE_ROOT.resolve("tiles/platform_tile.png"), forceOverwrite);
                writeImage(cropFrame(ts, 4 * 32, 0, 32, 32), SPRITE_ROOT.resolve("tiles/spike_trap.png"), forceOverwrite);
            }
        }
        // Individual hazard / obstacle / slope reference sprites
        if (forceOverwrite || !Files.exists(SPRITE_ROOT.resolve("tiles/staircase_slope.png"))) {
            BufferedImage slope = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = slope.createGraphics();
            g.setColor(new Color(0x30263f));
            g.fillPolygon(new int[]{0, 31, 31}, new int[]{31, 31, 0}, 3);
            g.setColor(new Color(0x882436));
            g.drawLine(0, 29, 29, 0);
            g.setColor(new Color(0xfabc2a));
            g.drawLine(0, 31, 31, 0);
            g.dispose();
            writeImage(slope, SPRITE_ROOT.resolve("tiles/staircase_slope.png"), forceOverwrite);
        }
        if (forceOverwrite || !Files.exists(SPRITE_ROOT.resolve("tiles/foundry_pipe.png"))) {
            BufferedImage pipe = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = pipe.createGraphics();
            g.setColor(new Color(0x6b4e22));
            g.fillRect(0, 8, 32, 16);
            g.setColor(new Color(0xb58638));
            g.fillRect(0, 10, 32, 4);
            g.setColor(new Color(0x3e8c78));
            g.fillRect(2, 19, 6, 3);
            g.fillRect(22, 18, 5, 4);
            g.setColor(new Color(0xd49635));
            g.fillRect(12, 6, 8, 20);
            g.setColor(new Color(0x0c1015));
            g.drawRect(0, 8, 31, 16);
            g.dispose();
            writeImage(pipe, SPRITE_ROOT.resolve("tiles/foundry_pipe.png"), forceOverwrite);
        }
        if (forceOverwrite || !Files.exists(SPRITE_ROOT.resolve("tiles/steam_vent_danger.png"))) {
            BufferedImage redVent = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = redVent.createGraphics();
            g.setColor(new Color(0x472826));
            g.fillRoundRect(4, 20, 24, 10, 4, 4);
            g.setColor(new Color(0xff2e38));
            g.drawRoundRect(4, 20, 24, 10, 4, 4);
            g.setColor(new Color(255, 82, 42, 180));
            g.fillRect(8, 2, 16, 18);
            g.dispose();
            writeImage(redVent, SPRITE_ROOT.resolve("tiles/steam_vent_danger.png"), forceOverwrite);
        }
        if (forceOverwrite || !Files.exists(SPRITE_ROOT.resolve("tiles/steam_vent_updraft.png"))) {
            BufferedImage upVent = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = upVent.createGraphics();
            g.setColor(new Color(0x52607a));
            g.fillRoundRect(4, 20, 24, 10, 4, 4);
            g.setColor(new Color(235, 248, 255, 190));
            g.fillRect(7, 2, 18, 18);
            g.dispose();
            writeImage(upVent, SPRITE_ROOT.resolve("tiles/steam_vent_updraft.png"), forceOverwrite);
        }
        if (forceOverwrite || !Files.exists(SPRITE_ROOT.resolve("tiles/boiling_water.png"))) {
            BufferedImage bw = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = bw.createGraphics();
            g.setColor(new Color(14, 78, 108, 225));
            g.fillRect(0, 6, 32, 26);
            g.setColor(new Color(140, 240, 255, 210));
            g.fillOval(2, 4, 14, 5);
            g.fillOval(16, 5, 14, 5);
            g.dispose();
            writeImage(bw, SPRITE_ROOT.resolve("tiles/boiling_water.png"), forceOverwrite);
        }
    }

    private static void exportArchitecturalStructures(Path legacyAssetsRoot, boolean forceOverwrite) throws IOException {
        Object[][] specs = {
                { BuildingStructure.Kind.CITY_FORTIFICATION_WALL, "stage0_city_wall.png",      240, 240, 8,   236 },
                { BuildingStructure.Kind.ELDORIA_GATE_TOWER,      "portcullis_gate_tower.png", 220, 272, 12,  268 },
                { BuildingStructure.Kind.HARBOR_TIMBER_HOUSE,     "harbor_house.png",          216, 216, 16,  212 },
                { BuildingStructure.Kind.ROYAL_TOWNHOUSE_TALL,    "royal_townhouse.png",       172, 244, 12,  240 },
                { BuildingStructure.Kind.CATHEDRAL_CHAPEL,        "cathedral_chapel.png",      204, 286, 12,  282 },
                { BuildingStructure.Kind.STREET_LAMP,             "street_lamp.png",           48,  118, 16,  114 },
                { BuildingStructure.Kind.STONE_FOUNTAIN,          "stone_fountain.png",        132, 98,  4,   94  },
                { BuildingStructure.Kind.MARKET_STALL,            "market_stall.png",          128, 100, 4,   96  },
                { BuildingStructure.Kind.HARBOR_CARGO,            "harbor_cargo.png",          98,  62,  4,   58  },
                { BuildingStructure.Kind.MOORED_MERCHANT_SHIP,    "moored_ship.png",           232, 258, 16,  254 },
                { BuildingStructure.Kind.OUTSKIRTS_COTTAGE,       "outskirts_cottage.png",     192, 166, 18,  162 },
                { BuildingStructure.Kind.WATCHTOWER_BARN,         "watchtower.png",            130, 226, 0,   222 },
                { BuildingStructure.Kind.RANGER_SHRINE,           "ranger_shrine.png",         122, 104, 10,  100 },
                { BuildingStructure.Kind.RUINED_HOUSE,            "ruined_house.png",          126, 144, 0,   140 },
                { BuildingStructure.Kind.COLLAPSED_BELL_TOWER,    "collapsed_bell_tower.png",  108, 176, 0,   172 },
                { BuildingStructure.Kind.MERCHANT_OUTPOST,        "merchant_outpost.png",      170, 144, 2,   140 },
                { BuildingStructure.Kind.OBSIDIAN_GATEHOUSE,      "obsidian_gatehouse.png",    152, 126, 0,   122 },
                { BuildingStructure.Kind.RUNIC_MONOLITH,          "runic_monolith.png",        56,  132, 0,   128 },
                { BuildingStructure.Kind.ARCANE_BOILER,           "arcane_boiler.png",         104, 188, 0,   184 },
                { BuildingStructure.Kind.FOUNDRY_GANTRY,          "foundry_gantry.png",        160, 128, 4,   124 },
                { BuildingStructure.Kind.CISTERN_AQUEDUCT,        "cistern_aqueduct.png",      184, 140, 4,   136 },
                { BuildingStructure.Kind.COURTYARD_ARCH_BRIDGE,   "courtyard_arch_bridge.png", 184, 146, 0,   142 },
                { BuildingStructure.Kind.IVY_COLONNADE,           "ivy_colonnade.png",         148, 140, 0,   136 },
                { BuildingStructure.Kind.GRAND_CASTLE_DOOR,       "grand_castle_door.png",     240, 190, 24,  184 },
                { BuildingStructure.Kind.LIBRARY_BOOKSHELF,       "library_bookshelf.png",     148, 240, 8,   236 },
                { BuildingStructure.Kind.BANQUET_TABLE,           "banquet_table.png",         186, 102, 0,   98  },
                { BuildingStructure.Kind.ROYAL_THRONE_DAIS,       "royal_throne.png",          220, 208, 4,   204 }
        };
        for (Object[] sp : specs) {
            String fname = (String) sp[1];
            Path dst = SPRITE_ROOT.resolve("buildings/" + fname);
            if (!forceOverwrite && Files.exists(dst)) continue;
            BuildingStructure.Kind kind = (BuildingStructure.Kind) sp[0];
            int w = (Integer) sp[2];
            int h = (Integer) sp[3];
            int ox = (Integer) sp[4];
            int oy = (Integer) sp[5];
            BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            BuildingStructure bs = new BuildingStructure(kind, ox, oy, null);
            bs.render(g, 0, 0, 0.0);
            g.dispose();
            ImageIO.write(img, "png", dst.toFile());
        }
    }

    private static BufferedImage toNearestArgb(BufferedImage raw) {
        if (raw.getType() == BufferedImage.TYPE_INT_ARGB) return raw;
        BufferedImage img = new BufferedImage(raw.getWidth(), raw.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(raw, 0, 0, null);
        g.dispose();
        return img;
    }

    private static BufferedImage cropFrame(BufferedImage src, int x, int y, int w, int h) {
        BufferedImage copy = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = copy.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(src, 0, 0, w, h, x, y, x + w, y + h, null);
        g.dispose();
        return copy;
    }

    private static void writeImage(BufferedImage img, Path dst, boolean overwrite) throws IOException {
        if (img == null || (!overwrite && Files.exists(dst))) return;
        Files.createDirectories(dst.getParent());
        ImageIO.write(img, "png", dst.toFile());
    }

    private static void copyFile(Path src, Path dst, boolean overwrite) throws IOException {
        if ((!overwrite && Files.exists(dst)) || !Files.exists(src)) return;
        Files.createDirectories(dst.getParent());
        Files.copy(src, dst, StandardCopyOption.REPLACE_EXISTING);
    }

    private static void copyIfMissing(Path src, Path dst) throws IOException {
        copyFile(src, dst, false);
    }
}
