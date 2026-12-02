package config;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Persistent campaign & secret-encounter save state (resources/save/campaign_save.properties).
 * Guarantees Winston can only be defeated and award the Moon Archive once per save,
 * preserves WINSTON_ORIGIN playback progress, and tracks Lore Journal unlocks.
 */
public final class CampaignSaveState {
    public static final Path DEFAULT_SAVE_PATH = Path.of("resources", "save", "campaign_save.properties");

    public static final String ITEM_MOON_ARCHIVE_NAME = "MOON ARCHIVE";
    public static final String ITEM_MOON_ARCHIVE_SUB  = "Key Lore Item — An ancient research record containing early observations of Aethyr.";
    public static final String JOURNAL_HEART_TITLE    = "THE HEART IS ALIVE";
    public static final String JOURNAL_HEART_TEXT     =
            "The ancient observatory confirms that Aethyr possesses characteristics unlike any known energy source. "
            + "Its reactions suggest awareness, perhaps even consciousness. "
            + "The kingdom may have built its civilization upon something it does not understand.";

    private static Path activeSavePath = DEFAULT_SAVE_PATH;
    private static boolean loaded = false;

    private static boolean winstonHatchDiscovered = false;
    private static boolean winstonOriginHeard = false;
    private static boolean winstonDefeated = false;
    private static boolean moonArchiveAwarded = false;
    private static boolean journalHeartIsAliveUnlocked = false;

    private CampaignSaveState() {}

    private static void ensureLoaded() {
        if (!loaded) {
            loadFromDisk();
        }
    }

    public static synchronized void setSavePath(Path path) {
        activeSavePath = (path != null) ? path : DEFAULT_SAVE_PATH;
        loaded = false;
        loadFromDisk();
    }

    public static synchronized Path getSavePath() {
        return activeSavePath;
    }

    public static synchronized void resetForNewRun() {
        winstonHatchDiscovered = false;
        winstonOriginHeard = false;
        winstonDefeated = false;
        moonArchiveAwarded = false;
        journalHeartIsAliveUnlocked = false;
        loaded = true;
        saveToDisk();
    }

    public static synchronized void loadFromDisk() {
        loaded = true;
        if (!Files.exists(activeSavePath)) {
            return;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(activeSavePath)) {
            props.load(in);
            winstonHatchDiscovered = Boolean.parseBoolean(props.getProperty("winstonHatchDiscovered", "false"));
            winstonOriginHeard = Boolean.parseBoolean(props.getProperty("winstonOriginHeard", "false"));
            winstonDefeated = Boolean.parseBoolean(props.getProperty("winstonDefeated", "false"));
            moonArchiveAwarded = Boolean.parseBoolean(props.getProperty("moonArchiveAwarded", "false"));
            journalHeartIsAliveUnlocked = Boolean.parseBoolean(props.getProperty("journalHeartIsAliveUnlocked", "false"));
        } catch (IOException ex) {
            System.err.println("[CampaignSaveState] Failed loading save state: " + ex.getMessage());
        }
    }

    public static synchronized void saveToDisk() {
        try {
            Path parent = activeSavePath.getParent();
            if (parent != null) Files.createDirectories(parent);
            Properties props = new Properties();
            props.setProperty("winstonHatchDiscovered", Boolean.toString(winstonHatchDiscovered));
            props.setProperty("winstonOriginHeard", Boolean.toString(winstonOriginHeard));
            props.setProperty("winstonDefeated", Boolean.toString(winstonDefeated));
            props.setProperty("moonArchiveAwarded", Boolean.toString(moonArchiveAwarded));
            props.setProperty("journalHeartIsAliveUnlocked", Boolean.toString(journalHeartIsAliveUnlocked));
            try (OutputStream out = Files.newOutputStream(activeSavePath)) {
                props.store(out, "Eldoria Campaign Secret & Journal Save State");
            }
        } catch (IOException ex) {
            System.err.println("[CampaignSaveState] Failed saving save state: " + ex.getMessage());
        }
    }

    public static synchronized boolean isWinstonHatchDiscovered() {
        ensureLoaded();
        return winstonHatchDiscovered;
    }

    public static synchronized void markHatchDiscovered() {
        ensureLoaded();
        if (!winstonHatchDiscovered) {
            winstonHatchDiscovered = true;
            saveToDisk();
        }
    }

    public static synchronized boolean isWinstonOriginHeard() {
        ensureLoaded();
        return winstonOriginHeard;
    }

    public static synchronized void markOriginHeard() {
        ensureLoaded();
        if (!winstonOriginHeard) {
            winstonOriginHeard = true;
            saveToDisk();
        }
    }

    public static synchronized boolean isWinstonDefeated() {
        ensureLoaded();
        return winstonDefeated;
    }

    public static synchronized boolean isMoonArchiveAwarded() {
        ensureLoaded();
        return moonArchiveAwarded;
    }

    public static synchronized boolean isJournalHeartIsAliveUnlocked() {
        ensureLoaded();
        return journalHeartIsAliveUnlocked;
    }

    /** Marks Winston defeated and awards Moon Archive + THE HEART IS ALIVE strictly once per save. */
    public static synchronized boolean markWinstonDefeatedAndRewarded() {
        ensureLoaded();
        boolean firstReward = !moonArchiveAwarded;
        winstonHatchDiscovered = true;
        winstonDefeated = true;
        moonArchiveAwarded = true;
        journalHeartIsAliveUnlocked = true;
        saveToDisk();
        return firstReward;
    }
}
