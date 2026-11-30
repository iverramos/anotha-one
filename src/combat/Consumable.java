package combat;

import java.awt.Color;

/**
 * Consumables stored exclusively in Hotbar Slots 3 & 4 ([3] and [4]):
 * Health Potions, Mana Elixirs, Speed Tonics, and Rage Tonics.
 */
public enum Consumable {
    HEALTH_POTION(
            "Health Potion",
            0,
            30,
            "+45 HP instant heal",
            new Color(0xe33042)
    ),
    MANA_ELIXIR(
            "Mana Elixir",
            1,
            30,
            "+75 MP & +14 MP/s (8s)",
            new Color(0x3a92ff)
    ),
    SPEED_TONIC(
            "Speed Tonic",
            2,
            40,
            "+35% Speed & Fast Dash (12s)",
            new Color(0x62db58)
    ),
    RAGE_TONIC(
            "Rage Tonic",
            3,
            45,
            "+12 ATK & +25% Crit (12s)",
            new Color(0xff9a2e)
    );

    public final String displayName;
    public final int spriteIndex;
    public final int price;
    public final String description;
    public final Color color;

    Consumable(String displayName, int spriteIndex, int price, String description, Color color) {
        this.displayName = displayName;
        this.spriteIndex = spriteIndex;
        this.price = price;
        this.description = description;
        this.color = color;
    }

    public static Consumable randomDrop() {
        double r = Math.random();
        if (r < 0.36) return HEALTH_POTION;
        if (r < 0.64) return MANA_ELIXIR;
        if (r < 0.84) return SPEED_TONIC;
        return RAGE_TONIC;
    }
}
