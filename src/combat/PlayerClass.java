package combat;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Five playable classes selectable during Hero Setup, combining Dungreed platforming
 * and Ultrakill-style parries, coin ricochets, and hyper-velocity firearms.
 */
public enum PlayerClass {
    KNIGHT(
            "Knight",
            "Sun-Forged Vanguard",
            130, 250.0, 2, 1.45, 0, 1.5, 60, 10.0, SkillBalance.KNIGHT_ACTIVE_CD,
            "Shieldbreaker",
            "Last Bastion",
            new Color(0xfabc2a),
            "Sun-Forged Broadsword + Flintlock Revolver",
            "[C] Shieldbreaker (5s CD) | [V] Ult: Last Bastion | Wide [F] Parry"
    ),
    MERCENARY(
            "Mercenary",
            "Gilded Gunslinger",
            100, 285.0, 3, 0.52, 4, 1.0, 60, 10.0, SkillBalance.MERC_ACTIVE_CD,
            "Coin Toss",
            "Fortune's End",
            new Color(0xe33042),
            "Heavy Cutlass + Marksman Revolver",
            "[C] Coin Toss (0-CD Ricochet) | [V] Ult: Fortune's End | Fast Dash"
    ),
    SCHOLAR(
            "Scholar",
            "Abyssal Arcanist",
            95, 260.0, 2, 1.45, 0, 1.0, 180, 21.0, SkillBalance.SCHOLAR_ACTIVE_CD,
            "Gravity Well",
            "Astral Cataclysm",
            new Color(0xad47f0),
            "Broken Staff (Parry) + Void Grimoire",
            "[C] Gravity Well (6.5s CD) | [V] Ult: Astral Cataclysm | 21 MP/s"
    ),
    ROGUE(
            "Rogue",
            "Shadow Skirmisher",
            95, 300.0, 3, 0.50, 0, 1.0, 70, 12.0, SkillBalance.ROGUE_ACTIVE_CD,
            "Shadowstep",
            "Death's Invitation",
            new Color(0x62db58),
            "Twin Daggers + Sawed-Off Scattergun",
            "[C] Shadowstep (4s CD) | [V] Ult: Death's Invitation | Fast Dash"
    ),
    RANGER(
            "Ranger",
            "Horizon Marksman",
            105, 275.0, 2, 1.45, 0, 1.0, 70, 12.0, SkillBalance.RANGER_ACTIVE_CD,
            "Thorn Snare",
            "Wrath of the Wild",
            new Color(0x3ad6f2),
            "Small Dagger (Parry) + Enchanted Longbow",
            "[C] Thorn Snare (5.5s CD) | [V] Ult: Wrath of the Wild | Charged Bow"
    );

    public final String displayName;
    public final String title;
    public final int maxHp;
    public final double moveSpeed;
    public final int maxDashes;
    public final double dashRechargeTime;
    public final int maxCoins;
    public final double parryRangeMult;
    public final int maxMana;
    public final double manaRegen;
    public final double signatureCooldownSec;
    public final String signatureName;
    public final String ultimateName;
    public final Color accentColor;
    public final String loadoutText;
    public final String perkText;

    PlayerClass(String displayName, String title, int maxHp, double moveSpeed,
                int maxDashes, double dashRechargeTime, int maxCoins, double parryRangeMult,
                int maxMana, double manaRegen, double signatureCooldownSec,
                String signatureName, String ultimateName,
                Color accentColor, String loadoutText, String perkText) {
        this.displayName = displayName;
        this.title = title;
        this.maxHp = maxHp;
        this.moveSpeed = moveSpeed;
        this.maxDashes = maxDashes;
        this.dashRechargeTime = dashRechargeTime;
        this.maxCoins = maxCoins;
        this.parryRangeMult = parryRangeMult;
        this.maxMana = maxMana;
        this.manaRegen = manaRegen;
        this.signatureCooldownSec = signatureCooldownSec;
        this.signatureName = signatureName;
        this.ultimateName = ultimateName;
        this.accentColor = accentColor;
        this.loadoutText = loadoutText;
        this.perkText = perkText;
    }

    public List<Weapon> createStartingWeapons() {
        List<Weapon> list = new ArrayList<>();
        switch (this) {
            case KNIGHT:
                list.add(Weapon.createSunBroadsword());
                list.add(Weapon.createPistol());
                break;
            case MERCENARY:
                list.add(Weapon.createHeavyCutlass());
                list.add(Weapon.createMarksmanRevolver());
                break;
            case SCHOLAR:
                list.add(Weapon.createBrokenStaff());
                list.add(Weapon.createVoidGrimoire());
                break;
            case ROGUE:
                list.add(Weapon.createShadowDaggers());
                list.add(Weapon.createScattergun());
                break;
            case RANGER:
                list.add(Weapon.createSmallDagger());
                list.add(Weapon.createBow());
                break;
        }
        return list;
    }
}
