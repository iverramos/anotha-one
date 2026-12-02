package config;

import combat.PlayerClass;
import ui.DialogueBox;

import java.awt.Color;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Centralized plain-text dialogue loader for THE ABYSSAL COVENANT narrative package.
 * Features:
 * - Automatic default generation & out/ mirroring
 * - Live disk reloading on file modification + classpath fallback
 * - Strict 4-field parsing: EVENT_ID | Speaker Name | portrait_filename.png | Dialogue text
 * - Filename + line number reporting for malformed entries
 * - Safe {PLAYER_NAME} / {PLAYER_CLASS} placeholder substitution
 * - Sequential prefix matching (_001, _002, ...), class-reactive NPC selection, & one-time event guards
 */
public final class DialogueRegistry {
    public static final Path DISK_DIR = Path.of("resources", "dialogues");
    private static final String CLASSPATH_PREFIX = "/resources/dialogues/";

    public static final class Entry {
        public final String eventId;
        public final String rawSpeaker;
        public final String portraitFile;
        public final String rawText;

        public Entry(String eventId, String rawSpeaker, String portraitFile, String rawText) {
            this.eventId = eventId;
            this.rawSpeaker = rawSpeaker;
            this.portraitFile = portraitFile;
            this.rawText = rawText;
        }
    }

    private static final String[] FILENAMES = {
            "stage0_intro.txt",
            "stage1_npc.txt",
            "stage2_npc.txt",
            "stage2_winston.txt",
            "stage3_npc.txt",
            "stage4_npc.txt",
            "stage5_npc.txt",
            "stage6_npc.txt",
            "stage7_npc.txt",
            "stage8_npc.txt",
            "bosses.txt",
            "merchant.txt",
            "lore_plaques.txt"
    };

    private static final Map<String, List<Entry>> CACHE = new LinkedHashMap<>();
    private static final Map<String, List<Entry>> FILE_ENTRIES = new LinkedHashMap<>();
    private static final Map<String, Long> FILE_MTIMES = new HashMap<>();
    private static final Set<String> TRIGGERED_EVENTS = new HashSet<>();
    private static volatile int malformedEntryCount = 0;
    private static volatile boolean initialized = false;

    private DialogueRegistry() {}

    public static synchronized void init() {
        ensureDefaultFilesOnDisk();
        reloadIfChanged(true);
        initialized = true;
    }

    public static synchronized void loadAllDialogues() {
        ensureDefaultFilesOnDisk();
        reloadIfChanged(true);
        initialized = true;
    }

    public static synchronized void ensureDefaultFilesOnDisk() {
        try {
            Files.createDirectories(DISK_DIR);
            for (String fname : FILENAMES) {
                Path diskFile = DISK_DIR.resolve(fname);
                if (!Files.exists(diskFile)) {
                    Files.writeString(diskFile, defaultContentFor(fname), StandardCharsets.UTF_8);
                }
            }
            Path outDir = Path.of("out", "resources", "dialogues");
            if (Files.exists(Path.of("out"))) {
                Files.createDirectories(outDir);
                for (String fname : FILENAMES) {
                    Path diskFile = DISK_DIR.resolve(fname);
                    Path outFile = outDir.resolve(fname);
                    if (Files.exists(diskFile)) {
                        boolean needCopy = !Files.exists(outFile)
                                || Files.size(outFile) != Files.size(diskFile)
                                || Files.getLastModifiedTime(diskFile).toMillis() > Files.getLastModifiedTime(outFile).toMillis();
                        if (needCopy) {
                            Files.copy(diskFile, outFile, StandardCopyOption.REPLACE_EXISTING);
                        }
                    }
                }
            }
        } catch (IOException ex) {
            System.err.println("[DialogueRegistry] Warning initializing dialogues directory: " + ex.getMessage());
        }
    }

    public static synchronized void loadDialogueFile(String fname) {
        if (fname == null || fname.trim().isEmpty()) return;
        List<String> rawLines = readLinesFromDiskOrClasspath(fname);
        List<Entry> list = new ArrayList<>();
        for (int i = 0; i < rawLines.size(); i++) {
            Entry e = parseEntry(rawLines.get(i), fname, i + 1);
            if (e != null) {
                list.add(e);
                CACHE.computeIfAbsent(e.eventId, k -> new ArrayList<>()).add(e);
            }
        }
        FILE_ENTRIES.put(fname, list);
    }

    private static synchronized void reloadIfChanged(boolean force) {
        boolean anyChanged = force;
        if (!force && Files.isDirectory(DISK_DIR)) {
            for (String fname : FILENAMES) {
                Path p = DISK_DIR.resolve(fname);
                if (Files.exists(p)) {
                    try {
                        long lm = Files.getLastModifiedTime(p).toMillis();
                        Long prev = FILE_MTIMES.get(fname);
                        if (prev == null || prev != lm) {
                            anyChanged = true;
                            break;
                        }
                    } catch (IOException ignored) {}
                }
            }
        }
        if (!anyChanged && !CACHE.isEmpty()) return;

        CACHE.clear();
        FILE_ENTRIES.clear();
        malformedEntryCount = 0;
        for (String fname : FILENAMES) {
            loadDialogueFile(fname);
        }
    }

    private static List<String> readLinesFromDiskOrClasspath(String fname) {
        Path diskFile = DISK_DIR.resolve(fname);
        if (Files.exists(diskFile)) {
            try {
                FILE_MTIMES.put(fname, Files.getLastModifiedTime(diskFile).toMillis());
                return Files.readAllLines(diskFile, StandardCharsets.UTF_8);
            } catch (IOException ex) {
                System.err.println("[DialogueRegistry] Failed reading " + diskFile + ": " + ex.getMessage());
            }
        }
        try (InputStream in = DialogueRegistry.class.getResourceAsStream(CLASSPATH_PREFIX + fname)) {
            if (in != null) {
                List<String> lines = new ArrayList<>();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                    String l;
                    while ((l = br.readLine()) != null) {
                        lines.add(l);
                    }
                }
                return lines;
            }
        } catch (IOException ignored) {}
        return List.of(defaultContentFor(fname).split("\\R"));
    }

    static Entry parseEntry(String raw, String filename, int lineNumber) {
        if (raw == null) return null;
        String trimmed = raw.trim();
        if (trimmed.isEmpty() || trimmed.startsWith("#")) return null;
        String[] parts = trimmed.split("\\s*\\|\\s*", 4);
        if (parts.length < 4) {
            malformedEntryCount++;
            System.err.println("[DialogueRegistry] Malformed entry in " + filename + ":" + lineNumber
                    + " (expected 4 '|' fields): " + trimmed);
            return null;
        }
        String eventId = parts[0].trim();
        String speaker = parts[1].trim();
        String portrait = parts[2].trim();
        String text = parts[3].trim();
        if (eventId.isEmpty() || speaker.isEmpty() || portrait.isEmpty()) {
            malformedEntryCount++;
            System.err.println("[DialogueRegistry] Empty required field in " + filename + ":" + lineNumber
                    + ": " + trimmed);
            return null;
        }
        return new Entry(eventId, speaker, portrait, text);
    }

    public static synchronized int getMalformedEntryCount() {
        if (!initialized) init();
        return malformedEntryCount;
    }

    public static synchronized boolean hasDialogue(String eventId) {
        if (eventId == null || eventId.trim().isEmpty()) return false;
        if (!initialized) init();
        else reloadIfChanged(false);
        return CACHE.containsKey(eventId.trim());
    }

    public static synchronized List<Entry> getDialogue(String eventId) {
        if (eventId == null || eventId.trim().isEmpty()) return Collections.emptyList();
        if (!initialized) init();
        else reloadIfChanged(false);
        return CACHE.getOrDefault(eventId.trim(), Collections.emptyList());
    }

    public static synchronized void resetTriggeredEvents() {
        TRIGGERED_EVENTS.clear();
    }

    public static synchronized void clearTriggeredEvent(String key) {
        if (key != null) TRIGGERED_EVENTS.remove(key);
    }

    public static synchronized boolean tryMarkTriggered(String eventKey) {
        if (eventKey == null || eventKey.isEmpty()) return true;
        return TRIGGERED_EVENTS.add(eventKey);
    }

    public static synchronized boolean isTriggered(String eventKey) {
        return eventKey != null && TRIGGERED_EVENTS.contains(eventKey);
    }

    /** Returns formatted DialogueBox.Line entries for an exact EVENT_ID or numbered prefix (e.g. "S0_INTRO"). */
    public static synchronized List<DialogueBox.Line> getLines(String eventIdOrPrefix, String playerName, PlayerClass playerClass) {
        if (eventIdOrPrefix == null || eventIdOrPrefix.trim().isEmpty()) {
            return Collections.emptyList();
        }
        if (!initialized) init();
        else reloadIfChanged(false);

        String key = resolveLegacyAlias(eventIdOrPrefix.trim());
        if ("WINSTON_BOSS_INTRO_FULL".equals(key)) {
            return getWinstonBossIntroLines(playerName, playerClass);
        }
        if (key.startsWith("STAGE") && key.endsWith("_NPC") && key.length() == 10 && Character.isDigit(key.charAt(5))) {
            int stageNum = Character.digit(key.charAt(5), 10);
            return getStageNpcConversation(stageNum, playerName, playerClass);
        }

        List<Entry> exact = CACHE.get(key);
        if (exact != null && !exact.isEmpty()) {
            return convertEntries(exact, playerName, playerClass);
        }

        // Numbered sequential expansion: MATCH <PREFIX>_<digits> in file insertion order
        String seqPrefix = key + "_";
        List<Entry> matched = new ArrayList<>();
        for (Map.Entry<String, List<Entry>> me : CACHE.entrySet()) {
            String k = me.getKey();
            if (k.startsWith(seqPrefix) && isAllDigits(k, seqPrefix.length())) {
                matched.addAll(me.getValue());
            }
        }
        if (!matched.isEmpty()) {
            return convertEntries(matched, playerName, playerClass);
        }
        return Collections.emptyList();
    }

    /** Concatenates multiple event prefixes / IDs in order into a single sequential DialogueBox conversation. */
    public static synchronized List<DialogueBox.Line> getSequenceLines(String[] eventIdsOrPrefixes,
                                                                       String playerName, PlayerClass playerClass) {
        List<DialogueBox.Line> out = new ArrayList<>();
        if (eventIdsOrPrefixes == null) return out;
        for (String id : eventIdsOrPrefixes) {
            out.addAll(getLines(id, playerName, playerClass));
        }
        return out;
    }

    /** Selects the single class-reactive dialogue line matching playerClass (e.g. "S1_NPC" + ROGUE -> S1_NPC_CLASS_ROGUE). */
    public static synchronized List<DialogueBox.Line> getClassDialogue(String basePrefix, String playerName, PlayerClass playerClass) {
        if (basePrefix == null || basePrefix.trim().isEmpty()) return Collections.emptyList();
        PlayerClass cls = (playerClass != null) ? playerClass : PlayerClass.KNIGHT;
        String exactId = basePrefix.trim() + "_CLASS_" + cls.name();
        return getLines(exactId, playerName, cls);
    }

    /** Returns the 4-line Winston Observatory intro plus the 1 matching class-specific line. */
    public static synchronized List<DialogueBox.Line> getWinstonBossIntroLines(String playerName, PlayerClass playerClass) {
        List<DialogueBox.Line> out = new ArrayList<>();
        out.addAll(getLines("WINSTON_BOSS_INTRO", playerName, playerClass));
        out.addAll(getClassDialogue("WINSTON_BOSS", playerName, playerClass));
        return out;
    }

    /**
     * Builds a Stage 1-8 friendly NPC conversation strictly in file order:
     * intro, identity, ONLY the single matching class-reactive line, remaining lore/story lines, and farewell.
     */
    public static synchronized List<DialogueBox.Line> getStageNpcConversation(int stageNum, String playerName, PlayerClass playerClass) {
        if (!initialized) init();
        else reloadIfChanged(false);

        String fname = "stage" + stageNum + "_npc.txt";
        List<Entry> fileList = FILE_ENTRIES.getOrDefault(fname, Collections.emptyList());
        if (fileList.isEmpty()) return Collections.emptyList();

        PlayerClass cls = (playerClass != null) ? playerClass : PlayerClass.KNIGHT;
        String wantedClassSuffix = "_CLASS_" + cls.name();
        List<Entry> filtered = new ArrayList<>(fileList.size());
        for (Entry e : fileList) {
            if (e.eventId.contains("_CLASS_")) {
                if (e.eventId.endsWith(wantedClassSuffix)) {
                    filtered.add(e);
                }
            } else {
                filtered.add(e);
            }
        }
        return convertEntries(filtered, playerName, cls);
    }

    public static synchronized String getFirstText(String eventId, String playerName, PlayerClass playerClass, String fallback) {
        List<DialogueBox.Line> lines = getLines(eventId, playerName, playerClass);
        if (!lines.isEmpty()) return lines.get(0).text;
        return replacePlaceholders(fallback, playerName, playerClass);
    }

    public static String replacePlaceholders(String text, String playerName, PlayerClass playerClass) {
        if (text == null) return "";
        String hero = safeHeroName(playerName);
        String clsName = safeClassName(playerClass);
        return text.replace("{PLAYER_NAME}", hero).replace("{PLAYER_CLASS}", clsName);
    }

    public static String[] getDialogueFilenames() {
        return FILENAMES.clone();
    }

    private static List<DialogueBox.Line> convertEntries(List<Entry> entries, String playerName, PlayerClass playerClass) {
        String hero = safeHeroName(playerName);
        String clsName = safeClassName(playerClass);
        List<DialogueBox.Line> out = new ArrayList<>(entries.size());
        for (Entry e : entries) {
            boolean isHero = e.rawSpeaker.contains("{PLAYER_NAME}")
                    || e.rawSpeaker.equalsIgnoreCase("HERO")
                    || e.portraitFile.equalsIgnoreCase("portrait_hero.png");
            String speaker = e.rawSpeaker.replace("{PLAYER_NAME}", hero).replace("{PLAYER_CLASS}", clsName);
            String text = e.rawText.replace("{PLAYER_NAME}", hero).replace("{PLAYER_CLASS}", clsName);
            Color col = resolveSpeakerColor(speaker, e.portraitFile, isHero, playerClass);
            out.add(new DialogueBox.Line(e.eventId, speaker, col, isHero, text, e.portraitFile, null));
        }
        return out;
    }

    private static String resolveLegacyAlias(String key) {
        switch (key) {
            case "STAGE0_INTRO":        return "S0_INTRO";
            case "STAGE7_BOSS_DEFEAT":  return "S7_BOSS_DEFEATED";
            case "STAGE8_THRONE_INTRO": return "S8_FINAL_CUTSCENE";
            case "ISOLDE_RESCUED":      return "S8_ISOLDE_ENDING";
            case "MERCHANT_GREET":      return "MERCHANT_GREETING";
            default:                    return key;
        }
    }

    private static boolean isAllDigits(String s, int startIdx) {
        if (startIdx >= s.length()) return false;
        for (int i = startIdx; i < s.length(); i++) {
            if (!Character.isDigit(s.charAt(i))) return false;
        }
        return true;
    }

    private static String safeHeroName(String playerName) {
        return (playerName == null || playerName.trim().isEmpty()) ? "Vanguard" : playerName.trim();
    }

    private static String safeClassName(PlayerClass playerClass) {
        return (playerClass != null) ? playerClass.displayName : PlayerClass.KNIGHT.displayName;
    }

    private static Color resolveSpeakerColor(String speaker, String portraitFile, boolean isHero, PlayerClass cls) {
        if (isHero) {
            return (cls != null && cls.accentColor != null) ? cls.accentColor : new Color(0x38d7f2);
        }
        String low = speaker.toLowerCase(Locale.ROOT);
        String pLow = (portraitFile == null) ? "" : portraitFile.toLowerCase(Locale.ROOT);
        if (low.contains("seraphel") || low.contains("garran") || low.contains("veyra")
                || pLow.contains("seraphel") || pLow.contains("garran") || pLow.contains("veyra")) {
            return new Color(0xe35264);
        }
        if (low.contains("isolde") || low.contains("liora") || low.contains("nymara") || pLow.contains("isolde")) {
            return new Color(0x96f2ff);
        }
        if (low.contains("elowen") || low.contains("mara")) {
            return new Color(0x76db78);
        }
        if (low.contains("ordrik") || low.contains("bram") || low.contains("merrick")) {
            return new Color(0xffa63b);
        }
        if (low.contains("caelan") || low.contains("theron") || low.contains("lucien") || low.contains("edric")) {
            return new Color(0xb8d4ff);
        }
        if (low.contains("winston")) {
            return new Color(0x78d4ff);
        }
        if (low.contains("archive") || low.contains("unknown voice")) {
            return new Color(0x96f2ff);
        }
        if (low.contains("narrator")) {
            return new Color(0xd8d2e6);
        }
        return new Color(0xfabc2a); // Aldric, Aureon & gold royalty
    }

    private static String defaultContentFor(String fname) {
        switch (fname) {
            case "stage0_intro.txt":
                return "S0_INTRO_001 | King Aldric | king_aldric.png | Welcome to Eldoria, young {PLAYER_CLASS}. Few who enter these gates understand the weight of the crown that watches over them.\n"
                        + "S0_INTRO_002 | King Aldric | king_aldric.png | For nine centuries, our kingdom has stood beneath the blessing of an ancient covenant. Our harvests have flourished, our cities have prospered, and our people have known peace.\n"
                        + "S0_INTRO_003 | King Aldric | king_aldric.png | But three nights ago, the earth trembled. The western roads collapsed, the old watchtowers fell, and something awakened beneath the kingdom.\n"
                        + "S0_INTRO_004 | King Aldric | king_aldric.png | My daughter, Princess Isolde, has vanished. The royal guard found traces of her near the sealed passage beneath the eastern chapel. I fear she has gone where no living soul should venture.\n"
                        + "S0_INTRO_005 | King Aldric | king_aldric.png | I ask you to journey beyond these walls, follow the shattered road, and discover what has become of her. Bring my daughter home, if there is still a road that leads home.\n"
                        + "S0_INTRO_006 | King Aldric | king_aldric.png | May the light of Eldoria guide your steps. And should you find the truth beneath this kingdom... have the courage to see it through.\n";

            case "stage2_winston.txt":
                return "WINSTON_HATCH_001 | Narrator | narrator.png | Something beneath the roots responds to your touch. A mechanical voice crackles through the ancient metal.\n"
                        + "WINSTON_HATCH_002 | Unknown Voice | archive_recording.png | Warning. Unauthorized access detected. Please identify yourself.\n"
                        + "WINSTON_HATCH_003 | Narrator | narrator.png | The hatch opens. A massive figure steps out, carrying a strange technological weapon.\n"
                        + "WINSTON_HATCH_004 | Winston | winston.png | Oh! Hello there. I wasn't expecting visitors. Especially not visitors who can find a door buried under several centuries of tree roots.\n"
                        + "WINSTON_HATCH_005 | Winston | winston.png | Wait... you're carrying a weapon. I suppose I should be concerned.\n"
                        + "WINSTON_ORIGIN_001 | Archive Voice | archive_recording.png | Personal research archive. Lunar Habitat. Subject: Winston. Genetic development program successfully produced an unusually intelligent gorilla.\n"
                        + "WINSTON_ORIGIN_002 | Winston | winston.png | I was born far away from this world. I grew up in a place where the stars were close enough to feel like neighbors.\n"
                        + "WINSTON_ORIGIN_003 | Winston | winston.png | There was a scientist who looked after me. He believed I was more than an experiment. He taught me to read, to think, and most importantly, to ask questions.\n"
                        + "WINSTON_ORIGIN_004 | Winston | winston.png | He even gave me his name. Winston. I suppose that's how I learned that being intelligent isn't nearly as important as what you choose to do with it.\n"
                        + "WINSTON_ORIGIN_005 | Archive Voice | archive_recording.png | WARNING. LUNAR HABITAT SECURITY BREACH. Experimental specimens have become hostile. Emergency evacuation protocols initiated.\n"
                        + "WINSTON_ORIGIN_006 | Winston | winston.png | Things changed. The colony became dangerous, and I had to leave. I escaped in an emergency vessel, carrying little more than my research and the lessons my mentor had taught me.\n"
                        + "WINSTON_ORIGIN_007 | Winston | winston.png | When I finally reached this world, I discovered something extraordinary. A world full of life, history, and mysteries that no laboratory could ever explain.\n"
                        + "WINSTON_ORIGIN_008 | Winston | winston.png | That's when I discovered this observatory.\n"
                        + "WINSTON_ORIGIN_009 | Winston | winston.png | The people who built it were studying something beneath your kingdom. They called it Aethyr. They believed it was an energy source that could power their entire civilization.\n"
                        + "WINSTON_ORIGIN_010 | Winston | winston.png | But their instruments detected something strange. Aethyr wasn't behaving like ordinary energy. It was responding to the world around it.\n"
                        + "WINSTON_ORIGIN_011 | Winston | winston.png | Almost as if it were alive.\n"
                        + "WINSTON_ORIGIN_012 | Winston | winston.png | I came here to investigate. But the forest began to change. Its roots turned black, its creatures became aggressive, and the readings from the observatory started matching the signals beneath the kingdom.\n"
                        + "WINSTON_ORIGIN_013 | Winston | winston.png | I believe someone has been taking energy from something that should never have been disturbed.\n"
                        + "WINSTON_ORIGIN_014 | Winston | winston.png | And if my calculations are correct... the corruption spreading through this forest is only the beginning.\n"
                        + "WINSTON_ORIGIN_015 | Narrator | narrator.png | The Moon Archive reveals an unsettling truth. The corruption is not simply spreading through the land. It is spreading from something beneath it.\n"
                        + "WINSTON_ORIGIN_016 | Winston | winston.png | You are searching for the source, aren't you? Then perhaps we have the same enemy.\n"
                        + "WINSTON_ORIGIN_LOGGED_001 | Winston | winston.png | You've already reviewed the Moon Archive recording. Mind the eastern Archive Core unless you're ready to test its automated defenses!\n"
                        + "WINSTON_BOSS_INTRO_001 | Winston | winston.png | Wait! Don't touch that!\n"
                        + "WINSTON_BOSS_INTRO_002 | Winston | winston.png | That core contains the only surviving record of what happened here. If it falls into the wrong hands, everything I've discovered could be lost.\n"
                        + "WINSTON_BOSS_INTRO_003 | Winston | winston.png | I really don't want to do this... but I can't let you destroy it.\n"
                        + "WINSTON_BOSS_INTRO_004 | Winston | winston.png | All right. Defensive protocol engaged!\n"
                        + "WINSTON_BOSS_CLASS_KNIGHT | Winston | winston.png | You understand the burden of protecting others. Then prove you can defend without destroying.\n"
                        + "WINSTON_BOSS_CLASS_MERCENARY | Winston | winston.png | I assume you're here for a reward. Trust me, the knowledge inside that archive is worth far more than gold.\n"
                        + "WINSTON_BOSS_CLASS_SCHOLAR | Winston | winston.png | Fascinating! Another researcher. Perhaps we can discuss the science after you stop trying to break my equipment.\n"
                        + "WINSTON_BOSS_CLASS_ROGUE | Winston | winston.png | You managed to sneak into an underground observatory. I should probably be more impressed than worried.\n"
                        + "WINSTON_BOSS_CLASS_RANGER | Winston | winston.png | The forest seems to trust you. Perhaps you can hear what my instruments have been trying to tell me.\n"
                        + "WINSTON_PHASE2_001 | Winston | winston.png | Uh-oh. That's not good. The energy readings are rising!\n"
                        + "WINSTON_PHASE2_002 | Winston | winston.png | The observatory is reacting to your presence. I need to shut down the core before it destabilizes!\n"
                        + "WINSTON_DEFEATED_001 | Winston | winston.png | All right... all right. You win. I think I've had enough excitement for one day.\n"
                        + "WINSTON_DEFEATED_002 | Winston | winston.png | You're not here to steal the research. You're trying to understand what's happening to this world.\n"
                        + "WINSTON_DEFEATED_003 | Winston | winston.png | Then take this. It's a copy of my research. I call it the Moon Archive.\n"
                        + "WINSTON_DEFEATED_004 | Narrator | narrator.png | Winston hands you a fragment of the observatory's original research.\n"
                        + "WINSTON_DEFEATED_005 | Winston | winston.png | There's something beneath this kingdom. Something ancient. The people who discovered it thought they had found an endless source of power.\n"
                        + "WINSTON_DEFEATED_006 | Winston | winston.png | But I think they found something that was never meant to be controlled.\n"
                        + "WINSTON_DEFEATED_007 | Winston | winston.png | If you're going to continue your journey, find out what happened to the Heart Beneath Creation.\n"
                        + "WINSTON_DEFEATED_008 | Winston | winston.png | And please... try not to destroy any more ancient machinery. I would appreciate that.\n"
                        + "WINSTON_POST_FIGHT_001 | Winston | winston.png | Keep that Moon Archive close, {PLAYER_NAME}. Its celestial readings point straight toward the living pulse beneath Eldoria's citadel.\n"
                        + "WINSTON_POST_FIGHT_002 | Winston | winston.png | I'll remain here repairing the observatory instrumentation. Do try not to break any more ancient machinery on your way down!\n"
                        + "MOON_ARCHIVE_STAGE4 | Archivist Caelan | archivist_caelan.png | Hold on... that Moon Archive you recovered from the Weeping Woods! Its waveforms prove the First Covenant didn't tap inert stone—Aethyr was answering them.\n"
                        + "MOON_ARCHIVE_STAGE5 | Master Bram Ordel | bram_ordel.png | Wait a second... those lunar observatory schematics match the pressure spikes in our lowest foundry boilers. They weren't mining fuel—they were bleeding a living heart.\n"
                        + "MOON_ARCHIVE_STAGE8 | Archivist Theron | archivist_theron.png | You carry the Last Lunar Scholar's Moon Archive... Then you already know what awaits behind those throne room doors: the suffering of the Heart Beneath Creation itself.\n";

            case "stage1_npc.txt":
                return "S1_NPC_INTRO | Captain Edric Vale | edric_vale.png | Halt. State your name and business. These roads are no longer safe for travelers.\n"
                        + "S1_NPC_RECOGNITION | Captain Edric Vale | edric_vale.png | A royal commission? Then the capital still stands. Gods be praised. I feared we had been forgotten.\n"
                        + "S1_NPC_PLAYER | Captain Edric Vale | edric_vale.png | {PLAYER_NAME}... I shall remember that name. There are not many left to remember anything.\n"
                        + "S1_NPC_CLASS_KNIGHT | Captain Edric Vale | edric_vale.png | A Knight. Good. Then you understand that an oath is not measured by how long one lives, but by what one refuses to abandon.\n"
                        + "S1_NPC_CLASS_MERCENARY | Captain Edric Vale | edric_vale.png | A Mercenary, eh? I will not pretend to understand your loyalties. But you have come this far. That is worth something.\n"
                        + "S1_NPC_CLASS_SCHOLAR | Captain Edric Vale | edric_vale.png | A Scholar? Then perhaps you can explain what happened here. Our weapons barely scratched those things.\n"
                        + "S1_NPC_CLASS_ROGUE | Captain Edric Vale | edric_vale.png | A Rogue. Sensible enough to survive where an entire regiment failed. Keep your eyes open. The ground itself has become treacherous.\n"
                        + "S1_NPC_CLASS_RANGER | Captain Edric Vale | edric_vale.png | A Ranger. Then you know how to read a battlefield. Look at the broken trees. Something came from beneath them.\n"
                        + "S1_NPC_TRUTH | Captain Edric Vale | edric_vale.png | We held the road for three days. We were promised reinforcements from the capital. They never came.\n"
                        + "S1_NPC_GUILT | Captain Edric Vale | edric_vale.png | My soldiers kept asking whether the princess had escaped. I told them she would be safe. I had no right to make that promise.\n"
                        + "S1_NPC_FAREWELL | Captain Edric Vale | edric_vale.png | Go on, {PLAYER_NAME}. Find the princess. I will remain here and give these fallen soldiers the burial their kingdom denied them.\n";

            case "stage2_npc.txt":
                return "S2_NPC_INTRO | Sister Elowen | sister_elowen.png | Be still, traveler. The trees are listening, and they have grown frightened of unfamiliar footsteps.\n"
                        + "S2_NPC_PLAYER | Sister Elowen | sister_elowen.png | {PLAYER_NAME}... I have heard that name carried upon the eastern wind. It seems the forest has been expecting you.\n"
                        + "S2_NPC_CLASS_KNIGHT | Sister Elowen | sister_elowen.png | A Knight who still walks among the trees. Tell me, does your oath leave room for mercy when the law itself has become cruel?\n"
                        + "S2_NPC_CLASS_MERCENARY | Sister Elowen | sister_elowen.png | A Mercenary. You have learned to survive by trusting your own judgment. Perhaps that is wiser than trusting kings.\n"
                        + "S2_NPC_CLASS_SCHOLAR | Sister Elowen | sister_elowen.png | A Scholar. Then listen carefully. The black sap is not poison. It is grief made visible.\n"
                        + "S2_NPC_CLASS_ROGUE | Sister Elowen | sister_elowen.png | A Rogue who has wandered into a sacred wood. You move quietly, but the roots beneath your feet remember every traveler.\n"
                        + "S2_NPC_CLASS_RANGER | Sister Elowen | sister_elowen.png | A Ranger. The forest recognizes you. It has not forgotten what the world was like before the machines began to drink.\n"
                        + "S2_NPC_FOREST | Sister Elowen | sister_elowen.png | Long before Eldoria, these woods were connected to something vast beneath the earth. The roots were its messengers. The leaves were its dreams.\n"
                        + "S2_NPC_REVELATION | Sister Elowen | sister_elowen.png | Now the roots tremble. Something ancient is waking, and its sorrow has seeped into every living thing.\n"
                        + "S2_NPC_ISOLDE | Sister Elowen | sister_elowen.png | The princess passed through here. She did not flee. She walked toward the darkness with a lantern in her hand.\n"
                        + "S2_NPC_FAREWELL | Sister Elowen | sister_elowen.png | Follow the old roots, {PLAYER_NAME}. They remember the path to the truth, even when kingdoms choose to forget.\n";

            case "stage3_npc.txt":
                return "S3_NPC_INTRO | Mara Thorn | mara_thorn.png | Another royal messenger? Wonderful. Tell me, does the capital finally remember that people live beyond its walls?\n"
                        + "S3_NPC_PLAYER | Mara Thorn | mara_thorn.png | {PLAYER_NAME}, is it? Remember this place. Remember the names of those who lived here before the kingdom decided we were expendable.\n"
                        + "S3_NPC_CLASS_KNIGHT | Mara Thorn | mara_thorn.png | A Knight. You wear the colors of the same crown that sealed its gates against us. I hope your honor is worth more than its promises.\n"
                        + "S3_NPC_CLASS_MERCENARY | Mara Thorn | mara_thorn.png | A Mercenary. At least you are honest about what you are. Honesty has become rather rare around here.\n"
                        + "S3_NPC_CLASS_SCHOLAR | Mara Thorn | mara_thorn.png | A Scholar? Then perhaps you can explain why the royal mines were built directly above something that was never meant to be disturbed.\n"
                        + "S3_NPC_CLASS_ROGUE | Mara Thorn | mara_thorn.png | A Rogue. Good. Perhaps you understand what happens when people in power hide things from everyone else.\n"
                        + "S3_NPC_CLASS_RANGER | Mara Thorn | mara_thorn.png | A Ranger. You know how to survive in places others abandon. That is more than the capital ever did for us.\n"
                        + "S3_NPC_TRUTH | Mara Thorn | mara_thorn.png | The tremor came from the mines. We heard the bells and ran toward the city gates. They were already closed.\n"
                        + "S3_NPC_ANGER | Mara Thorn | mara_thorn.png | The royal guards watched us from the walls. They had orders to protect the capital. Apparently, we were not part of it.\n"
                        + "S3_NPC_HEALER | Mara Thorn | mara_thorn.png | I spent my life treating miners, children, and travelers. I never asked whether their blood was royal. Why should the king?\n"
                        + "S3_NPC_ISOLDE | Mara Thorn | mara_thorn.png | The princess visited Oakhaven once. She listened when people spoke. I remember that. Perhaps she was the only one in that palace who did.\n"
                        + "S3_NPC_FAREWELL | Mara Thorn | mara_thorn.png | Find her, {PLAYER_NAME}. And if she still believes this kingdom can be saved, tell her Oakhaven deserves a place in its future.\n";

            case "stage4_npc.txt":
                return "S4_NPC_INTRO | Archivist Caelan | archivist_caelan.png | Remarkable... Absolutely remarkable. These inscriptions predate the founding of Eldoria by several centuries.\n"
                        + "S4_NPC_PLAYER | Archivist Caelan | archivist_caelan.png | {PLAYER_NAME}, correct? Forgive my excitement. We may be standing before the oldest surviving record of our civilization.\n"
                        + "S4_NPC_CLASS_KNIGHT | Archivist Caelan | archivist_caelan.png | A Knight. Interesting. You may find that the oldest royal oaths were written here, long before your order existed.\n"
                        + "S4_NPC_CLASS_MERCENARY | Archivist Caelan | archivist_caelan.png | A Mercenary. I imagine history is not your usual concern. Yet I suspect these discoveries will interest even someone who lives by practical matters.\n"
                        + "S4_NPC_CLASS_SCHOLAR | Archivist Caelan | archivist_caelan.png | A Scholar! At last, someone who understands the significance of this discovery. The inscriptions describe an entire civilization.\n"
                        + "S4_NPC_CLASS_ROGUE | Archivist Caelan | archivist_caelan.png | A Rogue. Your talent for finding hidden passages may prove more valuable than my entire collection of keys.\n"
                        + "S4_NPC_CLASS_RANGER | Archivist Caelan | archivist_caelan.png | A Ranger. I envy your ability to read the natural world. These ruins were swallowed by the earth long before modern maps were drawn.\n"
                        + "S4_NPC_DISCOVERY | Archivist Caelan | archivist_caelan.png | The Aurelian Dominion. That was the name of the civilization that built these structures.\n"
                        + "S4_NPC_MACHINES | Archivist Caelan | archivist_caelan.png | Their machines were powered by aether drawn from something they called the Heart Beneath Creation.\n"
                        + "S4_NPC_SEAL | Archivist Caelan | archivist_caelan.png | They imprisoned it beneath the earth. Their inscriptions describe a living intelligence, not a mineral deposit or an energy source.\n"
                        + "S4_NPC_COVENANT | Archivist Caelan | archivist_caelan.png | Eldoria did not create its Golden Age. It inherited the machinery, the seal, and the terrible bargain that sustained them.\n"
                        + "S4_NPC_FAREWELL | Archivist Caelan | archivist_caelan.png | I will preserve every inscription I can. Go deeper, {PLAYER_NAME}. Someone must learn the whole truth.\n";

            case "stage5_npc.txt":
                return "S5_NPC_INTRO | Master Bram Ordel | bram_ordel.png | Careful where you step! Half these machines are broken, and the other half are too stubborn to admit it.\n"
                        + "S5_NPC_PLAYER | Master Bram Ordel | bram_ordel.png | {PLAYER_NAME}, eh? Good. Another pair of hands. Though I suspect you came here for something considerably more important than repairing my workshop.\n"
                        + "S5_NPC_CLASS_KNIGHT | Master Bram Ordel | bram_ordel.png | A Knight. I once built armor for your order. Never thought the day would come when I wished I had built something that could stop a king.\n"
                        + "S5_NPC_CLASS_MERCENARY | Master Bram Ordel | bram_ordel.png | A Mercenary. Practical people, mercenaries. I could use a little practical thinking. The Foundry has entirely too much machinery and not enough common sense.\n"
                        + "S5_NPC_CLASS_SCHOLAR | Master Bram Ordel | bram_ordel.png | A Scholar! Excellent. You may understand the equations that have haunted my dreams for the past twenty years.\n"
                        + "S5_NPC_CLASS_ROGUE | Master Bram Ordel | bram_ordel.png | A Rogue. If you can find a way past those locked production chambers, I will owe you more than I can afford.\n"
                        + "S5_NPC_CLASS_RANGER | Master Bram Ordel | bram_ordel.png | A Ranger. Strange place for someone who prefers open skies and living things. Though I suppose the machines have made a mess of both.\n"
                        + "S5_NPC_CONFESSION | Master Bram Ordel | bram_ordel.png | I helped build this place. Every gear, every conduit, every guardian. I thought we were creating a better future.\n"
                        + "S5_NPC_GUILT | Master Bram Ordel | bram_ordel.png | The Foundry did not create energy. It extracted life. I knew something was wrong, but I chose not to ask what powered our prosperity.\n"
                        + "S5_NPC_ISOLDE | Master Bram Ordel | bram_ordel.png | The princess came here before the tremor. She asked how the machines could be stopped without destroying the world above.\n"
                        + "S5_NPC_REGRET | Master Bram Ordel | bram_ordel.png | I told her I did not know. That was the most honest thing I had said in years.\n"
                        + "S5_NPC_FAREWELL | Master Bram Ordel | bram_ordel.png | Find the source, {PLAYER_NAME}. If this kingdom is to have a future, it must learn to live without the machines I built.\n";

            case "stage6_npc.txt":
                return "S6_NPC_INTRO | Liora Fen | liora_fen.png | Do not follow the steam. It carries whispers from places where no living person should remain.\n"
                        + "S6_NPC_PLAYER | Liora Fen | liora_fen.png | {PLAYER_NAME}... I have waited a long time for someone to reach this place.\n"
                        + "S6_NPC_CLASS_KNIGHT | Liora Fen | liora_fen.png | A Knight. Then perhaps you will understand why the workers kept their posts even after the warning bells began to ring.\n"
                        + "S6_NPC_CLASS_MERCENARY | Liora Fen | liora_fen.png | A Mercenary. You have probably seen many places where people were treated as expendable. This was one of them.\n"
                        + "S6_NPC_CLASS_SCHOLAR | Liora Fen | liora_fen.png | A Scholar. The old pipes contain records of every extraction. The kingdom never intended for anyone to read them.\n"
                        + "S6_NPC_CLASS_ROGUE | Liora Fen | liora_fen.png | A Rogue. You may be able to reach the maintenance records hidden behind the sealed doors. They contain names the royal histories erased.\n"
                        + "S6_NPC_CLASS_RANGER | Liora Fen | liora_fen.png | A Ranger. You understand that every living thing needs balance. These waters have forgotten what balance means.\n"
                        + "S6_NPC_WORKERS | Liora Fen | liora_fen.png | My mother worked these aqueducts. So did her mother. We kept the water moving, the furnaces burning, and the city warm.\n"
                        + "S6_NPC_SECRET | Liora Fen | liora_fen.png | None of us knew what the conduits carried. We were told it was ancient heat. We were never allowed to ask where it came from.\n"
                        + "S6_NPC_NAMES | Liora Fen | liora_fen.png | I still remember their names. Elric. Sanna. Tomas. Mirelle. The royal archives remember none of them.\n"
                        + "S6_NPC_ISOLDE | Liora Fen | liora_fen.png | The princess came through here. She listened to the workers' names, one by one. She wept when I told her how many had been forgotten.\n"
                        + "S6_NPC_FAREWELL | Liora Fen | liora_fen.png | Go on, {PLAYER_NAME}. Let the truth reach the surface. Let their names mean something at last.\n";

            case "stage7_npc.txt":
                return "S7_NPC_INTRO | Sir Lucien Ashford | lucien_ashford.png | Beautiful, is it not? The gardens, the marble, the golden torches... I thought I would never see them again.\n"
                        + "S7_NPC_PLAYER | Sir Lucien Ashford | lucien_ashford.png | {PLAYER_NAME}. You have traveled far to reach this place. I wonder whether you still remember what you came here to save.\n"
                        + "S7_NPC_CLASS_KNIGHT | Sir Lucien Ashford | lucien_ashford.png | A Knight. Then perhaps you still believe that honor should protect the people, rather than the throne alone.\n"
                        + "S7_NPC_CLASS_MERCENARY | Sir Lucien Ashford | lucien_ashford.png | A Mercenary. You may find little value in memories, but I assure you, the past has a habit of collecting its debts.\n"
                        + "S7_NPC_CLASS_SCHOLAR | Sir Lucien Ashford | lucien_ashford.png | A Scholar. Then you will appreciate the cruelty of this place. Every detail is historically accurate. Every memory is carefully incomplete.\n"
                        + "S7_NPC_CLASS_ROGUE | Sir Lucien Ashford | lucien_ashford.png | A Rogue. You see the imperfections behind the beautiful curtains. Perhaps that is why you have survived this far.\n"
                        + "S7_NPC_CLASS_RANGER | Sir Lucien Ashford | lucien_ashford.png | A Ranger. You know that a garden cannot remain alive by refusing to change with the seasons.\n"
                        + "S7_NPC_GARDEN | Sir Lucien Ashford | lucien_ashford.png | This courtyard was once filled with music and laughter. The king would walk among the people, and the children would chase one another beneath the trees.\n"
                        + "S7_NPC_MEMORY | Sir Lucien Ashford | lucien_ashford.png | But memories can become prisons. The constructs tend these gardens because they have been ordered to preserve a perfect day that ended centuries ago.\n"
                        + "S7_NPC_TRUTH | Sir Lucien Ashford | lucien_ashford.png | A beautiful kingdom is not necessarily a good kingdom. I fear we spent too long confusing the two.\n"
                        + "S7_NPC_DOOR | Sir Lucien Ashford | lucien_ashford.png | Beyond that great door lies the Inner Citadel. No courtier was permitted to enter without the king's command.\n"
                        + "S7_NPC_FAREWELL | Sir Lucien Ashford | lucien_ashford.png | Whatever awaits you beyond those doors, {PLAYER_NAME}, remember that the people are more than the kingdom's history. They are its future.\n";

            case "stage8_npc.txt":
                return "S8_NPC_INTRO | Archivist Theron | archivist_theron.png | So... someone has finally reached the heart of the citadel. I had begun to fear that the truth would die with me.\n"
                        + "S8_NPC_PLAYER | Archivist Theron | archivist_theron.png | {PLAYER_NAME}. Come closer. There is something you must know before you stand before the throne.\n"
                        + "S8_NPC_CLASS_KNIGHT | Archivist Theron | archivist_theron.png | A Knight. Then you have spent your life protecting others. I wonder what you will do when you discover that the crown you served was built upon a terrible betrayal.\n"
                        + "S8_NPC_CLASS_MERCENARY | Archivist Theron | archivist_theron.png | A Mercenary. You have survived by recognizing the price of things. I fear no amount of gold could ever repay what this kingdom has taken.\n"
                        + "S8_NPC_CLASS_SCHOLAR | Archivist Theron | archivist_theron.png | A Scholar. Then listen carefully. These are the original records, written before the royal council altered the history of the covenant.\n"
                        + "S8_NPC_CLASS_ROGUE | Archivist Theron | archivist_theron.png | A Rogue. You understand that secrets are most dangerous when everyone believes they are safe. This secret has survived nine centuries.\n"
                        + "S8_NPC_CLASS_RANGER | Archivist Theron | archivist_theron.png | A Ranger. You know that the oldest roots reach far beyond the branches. So too does the truth reach far beyond the throne.\n"
                        + "S8_NPC_RECORD | Archivist Theron | archivist_theron.png | The first covenant did not demand a royal sacrifice. The founders created that condition themselves.\n"
                        + "S8_NPC_RECORD2 | Archivist Theron | archivist_theron.png | Aethyr never asked for the lives of our heirs. The seal required aether, but the royal family chose to supply it through blood.\n"
                        + "S8_NPC_ALDRIC | Archivist Theron | archivist_theron.png | King Aldric discovered the truth years ago. He searched for a way to end the covenant without destroying the kingdom.\n"
                        + "S8_NPC_ALDRIC2 | Archivist Theron | archivist_theron.png | But fear is a powerful jailer. He could not bring himself to release the seal, and he could not bring himself to sacrifice his daughter.\n"
                        + "S8_NPC_ISOLDE | Archivist Theron | archivist_theron.png | Princess Isolde found the original records. She descended willingly, hoping to free the primordial heart before the covenant claimed another life.\n"
                        + "S8_NPC_SERAPHEL | Archivist Theron | archivist_theron.png | The being who guards the throne is Seraphel, the First Warden. He was betrayed by the founders and bound to the seal itself.\n"
                        + "S8_NPC_FINAL | Archivist Theron | archivist_theron.png | He believes the kingdom must continue its old ways. Do not mistake his suffering for proof that he is right.\n"
                        + "S8_NPC_FAREWELL | Archivist Theron | archivist_theron.png | I have carried this truth for most of my life. At last, I can entrust it to someone who may yet change the ending. Go, {PLAYER_NAME}.\n";

            case "bosses.txt":
                return "# STAGE 1 — GARRAN, THE HOLLOW STANDARD\n"
                        + "S1_BOSS_INTRO_001 | Garran | garran_boss.png | Halt... The western road is forbidden.\n"
                        + "S1_BOSS_INTRO_002 | Garran | garran_boss.png | The vanguard stands. The standard remains. No enemy shall pass.\n"
                        + "S1_BOSS_INTRO_003 | Garran | garran_boss.png | Where... are my soldiers? I gave the order to hold the line. Why has no one returned?\n"
                        + "S1_BOSS_INTRO_004 | Garran | garran_boss.png | You carry the king's commission. Then you shall not pass. My oath has not yet been fulfilled.\n"
                        + "S1_BOSS_ENRAGE_001 | Garran | garran_boss.png | No! The line must hold! I will not let another soldier fall beneath my watch!\n"
                        + "S1_BOSS_ENRAGE_002 | Garran | garran_boss.png | Even if my body breaks, this standard shall never touch the ground!\n"
                        + "S1_BOSS_DEFEATED_001 | Garran | garran_boss.png | The earth... is quiet now. Perhaps my men did make it past the ridge...\n"
                        + "S1_BOSS_DEFEATED_002 | Garran | garran_boss.png | Go westward, {PLAYER_NAME}. Whatever trembles beneath those woods... the Crown knew it was waking.\n"
                        + "# STAGE 3 — MOTHER VEYRA, THE ASHEN MATRIARCH\n"
                        + "S3_BOSS_INTRO_001 | Mother Veyra | veyra_boss.png | Stay back, stranger. The children are sleeping.\n"
                        + "S3_BOSS_INTRO_002 | Mother Veyra | veyra_boss.png | The village is quiet now. No more crying. No more running. No more frightened little hands reaching for mine.\n"
                        + "S3_BOSS_INTRO_003 | Mother Veyra | veyra_boss.png | I begged the guards to open the gates. I begged until my voice was gone. They watched us from the walls.\n"
                        + "S3_BOSS_INTRO_004 | Mother Veyra | veyra_boss.png | You wear the colors of the kingdom. Tell me... have they finally come to take responsibility?\n"
                        + "S3_BOSS_ENRAGE_001 | Mother Veyra | veyra_boss.png | No! You cannot take them from me again! I will not lose another soul!\n"
                        + "S3_BOSS_ENRAGE_002 | Mother Veyra | veyra_boss.png | If this world has no mercy for the helpless, then let it drown in the grief it created!\n"
                        + "S3_BOSS_DEFEATED_001 | Mother Veyra | veyra_boss.png | The ash is settling... Can you hear them? Not screaming. Just resting at last.\n"
                        + "S3_BOSS_DEFEATED_002 | Mother Veyra | veyra_boss.png | Follow the sunken stairs, {PLAYER_NAME}. Beneath Oakhaven lies the older kingdom whose sins Eldoria inherited.\n"
                        + "# STAGE 5 — ORDRIK, THE BRASS PENITENT\n"
                        + "S5_BOSS_INTRO_001 | Ordrik | ordrik_boss.png | Ah... another visitor to my workshop. I am afraid the machinery is no longer accepting guests.\n"
                        + "S5_BOSS_INTRO_002 | Ordrik | ordrik_boss.png | I built every gear in this chamber. Every conduit. Every guardian. I thought I was giving the world a brighter future.\n"
                        + "S5_BOSS_INTRO_003 | Ordrik | ordrik_boss.png | The Foundry does not forge iron anymore. It forges suffering into something that can be sold as progress.\n"
                        + "S5_BOSS_INTRO_004 | Ordrik | ordrik_boss.png | I tried to stop the engines. They would not listen. Now I cannot even remember where my own hands end and the machinery begins.\n"
                        + "S5_BOSS_ENRAGE_001 | Ordrik | ordrik_boss.png | The pressure is rising! The conduits are failing! I cannot let the entire Foundry awaken!\n"
                        + "S5_BOSS_ENRAGE_002 | Ordrik | ordrik_boss.png | Forgive me, old heart. I should have listened when you first began to cry.\n"
                        + "S5_BOSS_DEFEATED_001 | Ordrik | ordrik_boss.png | The valves... are open. For the first time in twenty years, the pistons stop screaming.\n"
                        + "S5_BOSS_DEFEATED_002 | Ordrik | ordrik_boss.png | Shut down what lies beneath the Cisterns, {PLAYER_NAME}. The Heart Beneath Creation cannot endure another century of boilers.\n"
                        + "# STAGE 6 — NYMARA, THE DROWNED BELL\n"
                        + "S6_BOSS_INTRO_001 | Nymara | nymara_boss.png | Can you hear it? Beneath the rushing water... there are voices.\n"
                        + "S6_BOSS_INTRO_002 | Nymara | nymara_boss.png | They worked these pipes for generations. They kept the city warm. They kept the gardens blooming. No one ever learned their names.\n"
                        + "S6_BOSS_INTRO_003 | Nymara | nymara_boss.png | I sent warnings to the palace. I rang every bell in the cisterns. The king heard nothing, or chose not to listen.\n"
                        + "S6_BOSS_INTRO_004 | Nymara | nymara_boss.png | Now the waters remember everything. And they will not let the living forget.\n"
                        + "S6_BOSS_ENRAGE_001 | Nymara | nymara_boss.png | The bell is ringing again! Can you hear them? They are calling for the world above!\n"
                        + "S6_BOSS_ENRAGE_002 | Nymara | nymara_boss.png | I will not be silenced! Not while their names remain buried beneath these waters!\n"
                        + "S6_BOSS_DEFEATED_001 | Nymara | nymara_boss.png | The tide grows still... You listened. Even to those the palace erased.\n"
                        + "S6_BOSS_DEFEATED_002 | Nymara | nymara_boss.png | Ascend to the Sunlit Courtyard, {PLAYER_NAME}. Tear away its golden lie before the Heart wakes in wrath.\n"
                        + "# STAGE 7 — AUREON, THE LAST RADIANCE\n"
                        + "S7_BOSS_INTRO_001 | Aureon | aureon_boss.png | Welcome, honored guest. The courtyard is prepared. The torches are lit. The flowers are in bloom.\n"
                        + "S7_BOSS_INTRO_002 | Aureon | aureon_boss.png | The king will arrive shortly. The musicians are ready. The people are happy. Everything is exactly as it should be.\n"
                        + "S7_BOSS_INTRO_003 | Aureon | aureon_boss.png | You say the kingdom has fallen? Impossible. The sun still shines. The bells still ring. The Golden Age has not ended.\n"
                        + "S7_BOSS_INTRO_004 | Aureon | aureon_boss.png | I was entrusted with preserving this paradise. I cannot allow you to bring its memory to an end.\n"
                        + "S7_BOSS_ENRAGE_001 | Aureon | aureon_boss.png | Why does the light flicker? Why do the flowers wither? This cannot be the end of our perfect day!\n"
                        + "S7_BOSS_ENRAGE_002 | Aureon | aureon_boss.png | I remember their faces... I remember their laughter... Please, let me keep this one beautiful thing!\n"
                        + "S7_BOSS_DEFEATED_001 | Aureon | aureon_boss.png | The torches... are fading. I can finally see the sky beyond the marble.\n"
                        + "S7_BOSS_DEFEATED_002 | Aureon | aureon_boss.png | I remember now. There were people beyond these gardens. People who needed more than beautiful walls and golden sunlight.\n"
                        + "S7_BOSS_DEFEATED_003 | Aureon | aureon_boss.png | Forgive me. I guarded a memory so carefully that I forgot to protect the living.\n"
                        + "S7_BOSS_DOOR_001 | Aureon | aureon_boss.png | Beyond this door lies the truth the royal family buried. Do not let another generation inherit our silence.\n"
                        + "S7_BOSS_DOOR_002 | Aureon | aureon_boss.png | Go, {PLAYER_NAME}. The castle has waited nine centuries for someone brave enough to open its heart.\n"
                        + "S7_CASTLE_DOOR_001 | Narrator | narrator.png | A deep rumble echoes through the courtyard. The ancient locks begin to turn.\n"
                        + "S7_CASTLE_DOOR_002 | Narrator | narrator.png | Dust falls from the enormous central doors as the mechanism awakens for the first time in centuries.\n"
                        + "S7_CASTLE_DOOR_003 | Narrator | narrator.png | The gates of the Inner Citadel slowly swing open, revealing a staircase descending into the heart of Eldoria.\n"
                        + "# STAGE 8 — THRONE ROOM CAMERA-PAN CUTSCENE AND FINAL BOSS\n"
                        + "S8_FINAL_CUTSCENE_001 | Narrator | narrator.png | The enormous doors close behind you. The sound echoes through the chamber like the final note of a forgotten hymn.\n"
                        + "S8_FINAL_CUTSCENE_002 | Narrator | narrator.png | At the far end of the throne room, Princess Isolde stands before a colossal structure of ancient stone and silver machinery.\n"
                        + "S8_FINAL_CUTSCENE_003 | Isolde | isolde.png | {PLAYER_NAME}... You came.\n"
                        + "S8_FINAL_CUTSCENE_004 | Isolde | isolde.png | I am sorry. I wanted to spare you from seeing what this kingdom truly is. But I could not hold the seal much longer.\n"
                        + "S8_FINAL_CUTSCENE_005 | Narrator | narrator.png | The camera moves toward the throne. A solitary figure sits upon it, motionless beneath a crown of fractured silver.\n"
                        + "S8_FINAL_CUTSCENE_006 | Seraphel | seraphel_boss.png | So... the last of the king's champions has arrived.\n"
                        + "S8_FINAL_CUTSCENE_007 | Seraphel | seraphel_boss.png | Look upon this throne. Beneath it lies the heart of the world. Around it lie the bones of nine centuries of promises.\n"
                        + "S8_FINAL_CUTSCENE_008 | Seraphel | seraphel_boss.png | I was Seraphel, First Warden of the Covenant. I stood beside the founder when Eldoria was nothing more than a handful of frightened survivors.\n"
                        + "S8_FINAL_CUTSCENE_009 | Seraphel | seraphel_boss.png | We found something beneath the earth. Something ancient, vast, and alive. It gave us warmth, abundance, and wonders beyond our imagination.\n"
                        + "S8_FINAL_CUTSCENE_010 | Seraphel | seraphel_boss.png | I warned them that it was suffering. I begged them to stop. They answered by binding me to the very seal I had sworn to protect.\n"
                        + "S8_FINAL_CUTSCENE_011 | Seraphel | seraphel_boss.png | I have watched every generation pass. Every king has inherited the crown. Every heir has inherited the burden. Every sacrifice has been called necessary.\n"
                        + "S8_FINAL_CUTSCENE_012 | Seraphel | seraphel_boss.png | And now you stand before me, carrying the hopes of a kingdom that has never known the truth of its own foundation.\n"
                        + "S8_FINAL_CUTSCENE_013 | Aldric | king_aldric.png | Seraphel... old friend. I know what was done to you. I know what my ancestors made you endure.\n"
                        + "S8_FINAL_CUTSCENE_014 | Seraphel | seraphel_boss.png | Aldric. You knew. You knew what the covenant demanded, and still you wore its crown.\n"
                        + "S8_FINAL_CUTSCENE_015 | Aldric | king_aldric.png | I was afraid. Afraid of losing my kingdom. Afraid of losing my daughter. I mistook silence for mercy, and hesitation for wisdom.\n"
                        + "S8_FINAL_CUTSCENE_016 | Isolde | isolde.png | Father, enough. The truth is not yours to carry alone anymore.\n"
                        + "S8_FINAL_CUTSCENE_017 | Isolde | isolde.png | I read the original covenant. Aethyr never demanded our blood. The founders chose to make sacrifice the price of their power.\n"
                        + "S8_FINAL_CUTSCENE_018 | Seraphel | seraphel_boss.png | You speak of freedom as though it were without consequence. Release the heart, and the machines will die. The kingdom will lose the light that has sustained it for centuries.\n"
                        + "S8_FINAL_CUTSCENE_019 | Isolde | isolde.png | Then let the machines fall. Let the old lights fade. We will learn to live without them.\n"
                        + "S8_FINAL_CUTSCENE_020 | Seraphel | seraphel_boss.png | And when the cities grow cold? When the harvests fail? When the people curse the day you freed a creature they never knew?\n"
                        + "S8_FINAL_CUTSCENE_021 | Isolde | isolde.png | Then we will stand beside them. We will rebuild. We will make mistakes that belong to us, rather than inherit crimes committed before we were born.\n"
                        + "S8_FINAL_CUTSCENE_022 | Seraphel | seraphel_boss.png | You sound like him. Like the man who once stood beside me and promised that no soul would ever be sacrificed for a crown.\n"
                        + "S8_FINAL_CUTSCENE_023 | Seraphel | seraphel_boss.png | I have guarded this prison for nine hundred years. If I step aside, what remains of my suffering? What meaning did my endless watch possess?\n"
                        + "S8_FINAL_CUTSCENE_024 | Isolde | isolde.png | Your suffering needed no purpose. It was wrong. You deserved a life, Seraphel. Not an eternity of guarding someone else's crime.\n"
                        + "S8_FINAL_CUTSCENE_025 | Seraphel | seraphel_boss.png | Then prove to me that this world can survive without its chains.\n"
                        + "S8_FINAL_CUTSCENE_026 | Seraphel | seraphel_boss.png | Come, champion. Let the final covenant be written in our own hands.\n"
                        + "S8_BOSS_INTRO_001 | Seraphel | seraphel_boss.png | I was the first guardian. I shall be the last.\n"
                        + "S8_BOSS_INTRO_002 | Seraphel | seraphel_boss.png | Forgive me, Isolde. I cannot yet believe in the future you promise.\n"
                        + "S8_BOSS_INTRO_003 | Isolde | isolde.png | Then let us show you that it is possible.\n"
                        + "S8_BOSS_PHASE2_001 | Seraphel | seraphel_boss.png | No... The seal is breaking. I can feel the heart stirring beneath me.\n"
                        + "S8_BOSS_PHASE2_002 | Seraphel | seraphel_boss.png | Nine centuries of sacrifice... Nine centuries of silence... Was I truly guarding nothing but a lie?\n"
                        + "S8_BOSS_PHASE2_003 | Seraphel | seraphel_boss.png | The covenant will not end! If the seal falls, everything we built will fall with it!\n"
                        + "S8_BOSS_PHASE2_004 | Seraphel | seraphel_boss.png | I will not let the world I protected disappear into darkness!\n"
                        + "S8_BOSS_PHASE2_005 | Seraphel | seraphel_boss.png | Come then! Face the last Warden! Let the world decide whether it deserves to be free!\n"
                        + "S8_BOSS_DEFEATED_001 | Seraphel | seraphel_boss.png | The machinery... has grown quiet.\n"
                        + "S8_BOSS_DEFEATED_002 | Seraphel | seraphel_boss.png | I can hear it now. Not a cry of anger. Not a demand for vengeance. Only a heartbeat.\n"
                        + "S8_BOSS_DEFEATED_003 | Seraphel | seraphel_boss.png | All these centuries... I feared the end of the world. Yet the world was asking only to breathe.\n"
                        + "S8_BOSS_DEFEATED_004 | Seraphel | seraphel_boss.png | Aldric... Isolde... Forgive an old guardian for mistaking his prison for his purpose.\n"
                        + "S8_BOSS_DEFEATED_005 | Seraphel | seraphel_boss.png | Go now. Let the heart awaken. Let the dawn belong to those who have yet to see it.\n"
                        + "S8_ISOLDE_ENDING_001 | Isolde | isolde.png | It is over, {PLAYER_NAME}. The covenant is broken.\n"
                        + "S8_ISOLDE_ENDING_002 | Isolde | isolde.png | I thought I would feel triumphant. Instead, I feel the weight of every name we lost along the way.\n"
                        + "S8_ISOLDE_ENDING_003 | Isolde | isolde.png | We cannot bring them back. But we can make certain that no one is ever asked to pay this price again.\n"
                        + "S8_ISOLDE_ENDING_004 | Isolde | isolde.png | Thank you for walking this road with me. Whatever comes next, we will face it together as people who are finally free.\n";

            case "lore_plaques.txt":
                return "PLAQUE_STAGE1_001 | Carved Milestone | narrator.png | A splintered vanguard signpost bears the royal seal: \"HOLD THE WESTERN LINE AT ALL COSTS.\"\n"
                        + "PLAQUE_STAGE1_002 | Carved Milestone | narrator.png | Deep fissures split its base where violet roots of Aethyr first cracked the border stones.\n"
                        + "PLAQUE_STAGE2_001 | Weeping Bough | narrator.png | Pale rings are scarred into the bark—generations of druids measuring the subterranean pulse beneath the roots.\n"
                        + "PLAQUE_STAGE2_002 | Weeping Bough | narrator.png | An old hunter's note pinned beneath states: \"Seek the clean iron hatch where no black sap grows.\"\n"
                        + "PLAQUE_STAGE3_001 | Oakhaven Well-Stone | narrator.png | Ash covers a bronze plaque above the village well: \"TO OAKHAVEN'S MINERS—WARMTH FOR EVERY HEARTH.\"\n"
                        + "PLAQUE_STAGE3_002 | Oakhaven Well-Stone | narrator.png | Gouge marks beside the capital gate's seal reveal desperate fingernails from the night the tremor struck.\n"
                        + "PLAQUE_STAGE4_001 | Aurelian Boundary Obelisk | narrator.png | \"AURELIAN DOMINION SURVEY VII: The vein below does not sleep; it answers song, tremor, and grief alike.\"\n"
                        + "PLAQUE_STAGE4_002 | Aurelian Boundary Obelisk | narrator.png | Beneath the glyph is a warning chiseled in haste: \"Do not cage what breathes beneath the stone.\"\n"
                        + "PLAQUE_STAGE5_001 | Foundry Brass Ledger | narrator.png | \"CONDUIT OUTPUT LOG: Cycle 902 — Hearth pressure exceeds Aurelian tolerance. Relief valves welded shut by Crown Decree.\"\n"
                        + "PLAQUE_STAGE5_002 | Foundry Brass Ledger | narrator.png | Smudged beside the stamp in soot-stained chalk: \"Forgive me, old heart. — O.\"\n"
                        + "PLAQUE_STAGE6_001 | Aqueduct Roll-Call Tablet | narrator.png | Brass tallies hang in neat rows above the boiling canal: Elric, Sanna, Tomas, Mirelle, and forty-two more.\n"
                        + "PLAQUE_STAGE6_002 | Aqueduct Roll-Call Tablet | narrator.png | At the bottom rests a cracked bronze chime engraved: \"THE WATER REMEMBERS WHO KEPT THE CITY WARM.\"\n"
                        + "PLAQUE_STAGE7_001 | Royal Courtyard Edict | narrator.png | \"BY ORDER OF THE FIRST COVENANT: The torches of the High Terrace shall never cool, nor its marble ever dim.\"\n"
                        + "PLAQUE_STAGE7_002 | Royal Courtyard Edict | narrator.png | Through hairline cracks in the gilding, cold moonlight bleeds up from the Citadel foundations below.\n"
                        + "PLAQUE_STAGE8_001 | Covenant Archive Slab | narrator.png | Carved beneath the original silver seal: \"AETHYR ASKED FOR PEACE. OUR FEAR DEMANDED CHAINS.\"\n"
                        + "PLAQUE_STAGE8_002 | Covenant Archive Slab | narrator.png | Fresh footsteps in dust beside the altar belong to Princess Isolde, leading straight toward the Throne Room.\n";

            case "merchant.txt":
            default:
                return "MERCHANT_GREETING_001 | Merrick | merrick.png | Well, well! Another traveler who has survived the road. Come closer, friend. The fire is warm, and my prices are almost reasonable.\n"
                        + "MERCHANT_GREETING_002 | Merrick | merrick.png | Welcome back, {PLAYER_NAME}. I was beginning to think the Abyss had swallowed you whole.\n"
                        + "MERCHANT_GREETING_003 | Merrick | merrick.png | Rest a moment. Even heroes need to sit down occasionally. Especially heroes who insist on fighting everything they meet.\n"
                        + "MERCHANT_GREETING_004 | Merrick | merrick.png | Strange times, these. The roads are broken, the old machines are waking, and yet somehow my little business continues.\n"
                        + "MERCHANT_GREETING_005 | Merrick | merrick.png | A merchant's greatest treasure is not gold, my friend. It is finding someone alive who still has enough sense to spend it.\n"
                        + "MERCHANT_CLASS_KNIGHT | Merrick | merrick.png | A Knight! A dependable sort, I hope. Though I recommend replacing your armor before the next encounter. Those dents are beginning to look personal.\n"
                        + "MERCHANT_CLASS_MERCENARY | Merrick | merrick.png | Ah, a Mercenary! We understand one another. You provide the courage, I provide the merchandise, and the coins make sure everyone remains friends.\n"
                        + "MERCHANT_CLASS_SCHOLAR | Merrick | merrick.png | A Scholar! Excellent. I have several fascinating artifacts. Some are ancient, some are mysterious, and some I have absolutely no idea how to use.\n"
                        + "MERCHANT_CLASS_ROGUE | Merrick | merrick.png | A Rogue! Keep those clever fingers away from my coin purse, please. I have a very sentimental attachment to it.\n"
                        + "MERCHANT_CLASS_RANGER | Merrick | merrick.png | A Ranger. You look like someone who appreciates a good trail and a reliable supply pack. Fortunately, I have both.\n"
                        + "MERCHANT_MERCENARY_BUY_001 | Merrick | merrick.png | Now that is a familiar sound. A Mercenary with coins to spend! Let us make a sensible investment.\n"
                        + "MERCHANT_MERCENARY_BUY_002 | Merrick | merrick.png | You fight for a living, I trade for one. I dare say we are the two most practical people in this kingdom.\n"
                        + "MERCHANT_MERCENARY_BUY_003 | Merrick | merrick.png | Remember, friend. Gold is only useful when it buys you another tomorrow.\n"
                        + "MERCHANT_BUY_001 | Merrick | merrick.png | An excellent choice. May it serve you well.\n"
                        + "MERCHANT_BUY_002 | Merrick | merrick.png | A fine purchase. I can tell you have an eye for quality.\n"
                        + "MERCHANT_BUY_003 | Merrick | merrick.png | Pleasure doing business with you. Do try not to break it before the next checkpoint.\n"
                        + "MERCHANT_SOLD_OUT_001 | Merrick | merrick.png | Ah, my apologies. That particular item has found a new owner.\n"
                        + "MERCHANT_SOLD_OUT_002 | Merrick | merrick.png | Sold out, I'm afraid. Even a merchant's inventory has its limits.\n"
                        + "MERCHANT_SOLD_OUT_003 | Merrick | merrick.png | Nothing left of that one, friend. I shall see if I can acquire another.\n"
                        + "MERCHANT_POOR_001 | Merrick | merrick.png | Not quite enough coin, I'm afraid. I would offer you credit, but my last debtor became a rather unpleasant story.\n"
                        + "MERCHANT_POOR_002 | Merrick | merrick.png | Keep your coins close. The road ahead has a habit of demanding payment.\n"
                        + "MERCHANT_FAREWELL_001 | Merrick | merrick.png | Safe travels, {PLAYER_NAME}. Try to return with the same number of limbs you left with.\n"
                        + "MERCHANT_FAREWELL_002 | Merrick | merrick.png | Until next time, friend. May fortune find you before trouble does.\n"
                        + "MERCHANT_FAREWELL_003 | Merrick | merrick.png | Remember, even in the darkest places, someone is always willing to sell you a lantern.\n";
        }
    }
}
