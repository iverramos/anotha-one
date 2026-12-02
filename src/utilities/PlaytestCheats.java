package utilities;

/**
 * Thread-safe global Playtesting & Developer Cheat state toggled via [F1] PlaytestMenuOverlay
 * or Pause Menu -> [DEV] Playtesting & Cheats.
 * Defaults to all cheats OFF (NORMAL_1X damage) so normal runs and balance tests stay untouched.
 */
public final class PlaytestCheats {
    public enum DamageMode {
        NORMAL_1X("1x"),
        BOOST_5X("5x"),
        ONE_HIT_KILL("ONE-HIT KILL");

        public final String label;
        DamageMode(String label) { this.label = label; }
    }

    private static volatile boolean godMode = false;
    private static volatile boolean infiniteResources = false;
    private static volatile DamageMode damageMode = DamageMode.NORMAL_1X;
    private static volatile boolean debugOverlay = false;

    private PlaytestCheats() {}

    public static boolean isGodMode() { return godMode; }
    public static void setGodMode(boolean enabled) { godMode = enabled; }
    public static void toggleGodMode() { godMode = !godMode; }

    public static boolean isInfiniteResources() { return infiniteResources; }
    public static void setInfiniteResources(boolean enabled) { infiniteResources = enabled; }
    public static void toggleInfiniteResources() { infiniteResources = !infiniteResources; }

    public static DamageMode getDamageMode() { return damageMode; }
    public static void setDamageMode(DamageMode mode) {
        damageMode = (mode != null) ? mode : DamageMode.NORMAL_1X;
    }

    public static void cycleDamageMode(int delta) {
        DamageMode[] vals = DamageMode.values();
        int idx = (damageMode.ordinal() + delta) % vals.length;
        if (idx < 0) idx += vals.length;
        damageMode = vals[idx];
    }

    public static boolean isDebugOverlay() { return debugOverlay; }
    public static void setDebugOverlay(boolean enabled) { debugOverlay = enabled; }
    public static void toggleDebugOverlay() { debugOverlay = !debugOverlay; }

    /** Resets all cheats back to default off-state. */
    public static void resetAll() {
        godMode = false;
        infiniteResources = false;
        damageMode = DamageMode.NORMAL_1X;
        debugOverlay = false;
    }

    /** Scales raw player attack/ability damage according to active DamageMode. */
    public static int applyPlayerDamageMultiplier(int rawDamage, int targetMaxHp) {
        DamageMode m = damageMode;
        if (m == DamageMode.NORMAL_1X || rawDamage <= 0) return rawDamage;
        if (m == DamageMode.BOOST_5X) return rawDamage * 5;
        return Math.max(rawDamage, Math.max(9999, targetMaxHp + 999));
    }

    /** Scales damage value for floating DamageNumber previews when Multiplier is active. */
    public static int previewScaledDamage(int rawDamage) {
        DamageMode m = damageMode;
        if (m == DamageMode.NORMAL_1X || rawDamage <= 0) return rawDamage;
        if (m == DamageMode.BOOST_5X) return rawDamage * 5;
        return 9999;
    }
}
