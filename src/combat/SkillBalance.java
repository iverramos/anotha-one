package combat;

/**
 * Centralized balance constants for all 5 Active Skills, all 5 Ultimate Abilities,
 * and shared Ultimate charge gain rates. Every class has strictly 1 Active Skill
 * and 1 Ultimate Ability.
 */
public final class SkillBalance {
    private SkillBalance() {}

    // ---- Shared Ultimate Charge System ----
    public static final double ULT_MAX = 100.0;
    public static final double ULT_PASSIVE_PER_SEC = 2.2;
    public static final double ULT_PER_DAMAGE_POINT = 0.075;
    public static final double ULT_MAX_GAIN_PER_HIT = 12.0;
    public static final double ULT_ON_PARRY_BONUS = 7.0;
    public static final double ULT_ON_KILL_BONUS = 5.0;

    // ---- Class 1: Knight ----
    // Active: Shieldbreaker
    public static final double KNIGHT_ACTIVE_CD = 5.0;
    public static final int KNIGHT_ACTIVE_MANA = 20;
    public static final double KNIGHT_SHIELD_LUNGE_SPEED = 520.0;
    public static final double KNIGHT_SHIELD_LUNGE_DUR = 0.20;
    public static final double KNIGHT_SHIELD_RANGE = 82.0;
    public static final int KNIGHT_SHIELD_DMG = 62;
    public static final double KNIGHT_SHIELD_STAGGER_SEC = 1.15;

    // Ultimate: Last Bastion
    public static final double KNIGHT_ULT_DURATION = 6.5;
    public static final double KNIGHT_ULT_DMG_REDUCTION = 0.65; // takes 35% of incoming damage
    public static final int KNIGHT_ULT_OPEN_DMG = 45;
    public static final double KNIGHT_ULT_OPEN_RADIUS = 125.0;
    public static final int KNIGHT_ULT_END_BASE_DMG = 95;
    public static final int KNIGHT_ULT_END_MAX_BONUS = 55;
    public static final double KNIGHT_ULT_END_RADIUS = 165.0;

    // ---- Class 2: Mercenary ----
    // Active: Coin Toss (preserves 0-CD + mid-air coin-shot chaining + direct ricochet)
    public static final double MERC_ACTIVE_CD = 0.0;
    public static final double MERC_COIN_RECHARGE_SEC = 1.9;
    public static final int MERC_DIRECT_BOUNCES_MAX = 4;
    public static final int MERC_DIRECT_BASE_DMG = 28;
    public static final int MERC_DIRECT_BOUNCE_STEP_DMG = 5;
    public static final double MERC_RICOCHET_RANGE = 235.0;
    public static final int MERC_SHOT_CHAIN_MAX_ENEMIES = 3;

    // Ultimate: Fortune's End
    public static final double MERC_ULT_CHARGE_SEC = 0.36;
    public static final double MERC_ULT_BOUNCE_INTERVAL = 0.085;
    public static final int MERC_ULT_MAX_BOUNCES = 8;
    public static final int MERC_ULT_MAX_HITS_PER_BOSS = 5;
    public static final int MERC_ULT_BASE_HIT_DMG = 38;
    public static final int MERC_ULT_HIT_GROWTH_DMG = 6;
    public static final int MERC_ULT_MAX_HIT_DMG_CAP = 68;
    public static final int MERC_ULT_FINAL_AOE_DMG = 52;
    public static final double MERC_ULT_FINAL_AOE_RADIUS = 110.0;

    // ---- Class 3: Scholar ----
    // Active: Gravity Well
    public static final double SCHOLAR_ACTIVE_CD = 6.5;
    public static final int SCHOLAR_ACTIVE_MANA = 28;
    public static final double SCHOLAR_WELL_CAST_RANGE = 300.0;
    public static final double SCHOLAR_WELL_RADIUS = 132.0;
    public static final double SCHOLAR_WELL_DURATION = 3.2;
    public static final double SCHOLAR_WELL_TICK_INTERVAL = 0.45;
    public static final int SCHOLAR_WELL_TICK_DMG = 15;
    public static final int SCHOLAR_WELL_COLLAPSE_DMG = 28;
    public static final double SCHOLAR_WELL_PULL_SPEED = 165.0;
    public static final double SCHOLAR_WELL_BOSS_PULL_MULT = 0.22;

    // Ultimate: Astral Cataclysm
    public static final double SCHOLAR_ULT_CHANNEL_SEC = 0.55;
    public static final double SCHOLAR_ULT_RADIUS = 175.0;
    public static final double SCHOLAR_ULT_CAST_RANGE = 280.0;
    public static final int SCHOLAR_ULT_PULSE_DMG = 32;
    public static final int SCHOLAR_ULT_FINAL_BLAST_DMG = 148;
    public static final int SCHOLAR_ULT_BOSS_TOTAL_CAP_BASE = 220;

    // ---- Class 4: Rogue ----
    // Active: Shadowstep
    public static final double ROGUE_ACTIVE_CD = 4.0;
    public static final int ROGUE_ACTIVE_MANA = 18;
    public static final double ROGUE_SHADOWSTEP_DIST = 205.0;
    public static final double ROGUE_SHADOWSTEP_HALF_W = 38.0;
    public static final int ROGUE_SHADOWSTEP_DMG = 52;
    public static final double ROGUE_SHADOWSTEP_IFRAMES = 0.30;

    // Ultimate: Death's Invitation
    public static final int ROGUE_ULT_STRIKE_COUNT = 6;
    public static final double ROGUE_ULT_STRIKE_INTERVAL = 0.12;
    public static final double ROGUE_ULT_SEARCH_RADIUS = 265.0;
    public static final int ROGUE_ULT_STRIKE_DMG = 36;
    public static final int ROGUE_ULT_MAX_STRIKES_PER_BOSS = 4;
    public static final int ROGUE_ULT_FINISHER_DMG = 84;
    public static final double ROGUE_ULT_FINISHER_RADIUS = 96.0;

    // ---- Class 5: Ranger ----
    // Active: Thorn Snare
    public static final double RANGER_ACTIVE_CD = 5.5;
    public static final int RANGER_ACTIVE_MANA = 22;
    public static final double RANGER_SNARE_THROW_RANGE = 290.0;
    public static final double RANGER_SNARE_RADIUS = 80.0;
    public static final double RANGER_SNARE_ARMED_SEC = 6.0;
    public static final double RANGER_SNARE_ACTIVE_SEC = 3.2;
    public static final int RANGER_SNARE_SNAP_DMG = 28;
    public static final double RANGER_SNARE_DOT_INTERVAL = 0.60;
    public static final int RANGER_SNARE_DOT_DMG = 12;
    public static final double RANGER_SNARE_MOB_SLOW_MULT = 0.15;
    public static final double RANGER_SNARE_BOSS_SLOW_MULT = 0.58;

    // Ultimate: Wrath of the Wild
    public static final double RANGER_ULT_WINDUP_SEC = 0.26;
    public static final int RANGER_ULT_WAVE_STAGES = 5;
    public static final double RANGER_ULT_STAGE_STEP_SEC = 0.11;
    public static final double RANGER_ULT_STAGE_SPACING = 62.0;
    public static final double RANGER_ULT_STAGE_RADIUS = 72.0;
    public static final int RANGER_ULT_WAVE_DMG = 108;
    public static final int RANGER_ULT_FINALE_DMG = 68;
    public static final double RANGER_ULT_FINALE_RADIUS = 150.0;
}
