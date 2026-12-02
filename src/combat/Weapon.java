package combat;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Weapons in Dungreed style: Melee swords/halberds, Ranged bows/revolvers/crossbows, and Magic staves/wands.
 * Each weapon has distinct stats, price, and rarity.
 */
public final class Weapon {
    public enum Type { MELEE, RANGED, MAGIC }
    public enum Rarity {
        COMMON(new Color(0xb0b8c4)),
        RARE(new Color(0x38d7f2)),
        LEGENDARY(new Color(0xfabc2a));

        public final Color color;
        Rarity(Color color) { this.color = color; }
    }

    private final int id;
    private final String name;
    private final Type type;
    private final Rarity rarity;
    private final int baseDamage;
    private final double cooldownTime;
    private final double range;
    private final double projSpeed;
    private final int price;
    private final String description;

    private double cooldownTimer;
    private final int maxAmmo;
    private int currentAmmo;
    private final double reloadDuration;
    private double reloadTimer;
    private boolean reloading;
    private final boolean garandPing;
    private final int manaCost;

    public Weapon(int id, String name, Type type, Rarity rarity, int damage, double cooldown,
                  double range, double projSpeed, int price, String description) {
        this(id, name, type, rarity, damage, cooldown, range, projSpeed, price, description, 0, 0.0, false, 0);
    }

    public Weapon(int id, String name, Type type, Rarity rarity, int damage, double cooldown,
                  double range, double projSpeed, int price, String description, int manaCost) {
        this(id, name, type, rarity, damage, cooldown, range, projSpeed, price, description, 0, 0.0, false, manaCost);
    }

    public Weapon(int id, String name, Type type, Rarity rarity, int damage, double cooldown,
                  double range, double projSpeed, int price, String description,
                  int maxAmmo, double reloadDuration, boolean garandPing) {
        this(id, name, type, rarity, damage, cooldown, range, projSpeed, price, description, maxAmmo, reloadDuration, garandPing, 0);
    }

    public Weapon(int id, String name, Type type, Rarity rarity, int damage, double cooldown,
                  double range, double projSpeed, int price, String description,
                  int maxAmmo, double reloadDuration, boolean garandPing, int manaCost) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.rarity = rarity;
        this.baseDamage = damage;
        this.cooldownTime = cooldown;
        this.range = range;
        this.projSpeed = projSpeed;
        this.price = price;
        this.description = description;
        this.cooldownTimer = 0;
        this.maxAmmo = Math.max(0, maxAmmo);
        this.currentAmmo = this.maxAmmo;
        this.reloadDuration = Math.max(0.0, reloadDuration);
        this.reloadTimer = 0;
        this.reloading = false;
        this.garandPing = garandPing;
        this.manaCost = Math.max(0, manaCost);
    }

    public static Weapon createShortsword() {
        return new Weapon(0, "Iron Shortsword", Type.MELEE, Rarity.COMMON, 18, 0.28, 56, 0, 0, "A swift, well-balanced blade.");
    }

    public static Weapon createGreatsword() {
        return new Weapon(1, "Titan Greatsword", Type.MELEE, Rarity.LEGENDARY, 46, 0.60, 78, 0, 130, "Massive cleaver that unleashes sweeping shockwaves.");
    }

    public static Weapon createBow() {
        return new Weapon(2, "Enchanted Longbow", Type.RANGED, Rarity.COMMON, 24, 0.25, 0, 650, 0, "Hold to charge; full charge guarantees a Crit!");
    }

    public static Weapon createPistol() {
        return new Weapon(3, "Flintlock Revolver", Type.RANGED, Rarity.RARE, 18, 0.22, 0, 860, 55,
                "Reliable 6-shot sidearm with crisp reload.", 6, 1.00, false);
    }

    public static Weapon createFireStaff() {
        return new Weapon(4, "Staff of Embers", Type.MAGIC, Rarity.LEGENDARY, 38, 0.46, 0, 460, 90,
                "Conjures explosive fireballs (20 MP/shot).", 20);
    }

    public static Weapon createShadowDaggers() {
        return new Weapon(5, "Twin Daggers", Type.MELEE, Rarity.RARE, 17, 0.15, 50, 0, 70, "Twin obsidian blades with blinding attack speed.");
    }

    public static Weapon createArbalest() {
        return new Weapon(6, "Heavy Crossbow", Type.RANGED, Rarity.RARE, 40, 0.54, 0, 920, 85, "High-tension crossbow firing armor-piercing bolts.");
    }

    public static Weapon createFrostWand() {
        return new Weapon(7, "Glacial Wand", Type.MAGIC, Rarity.RARE, 26, 0.32, 0, 540, 100,
                "Hurls chilling glacial shards (12 MP/shot).", 12);
    }

    public static Weapon createConsecratedHalberd() {
        return new Weapon(8, "Consecrated Halberd", Type.MELEE, Rarity.LEGENDARY, 48, 0.56, 98, 0, 130,
                "Sacred polearm delivering a long-reach forward thrust.");
    }

    public static Weapon createThunderHalberd() {
        return createConsecratedHalberd();
    }

    public static Weapon createSunBroadsword() {
        return new Weapon(9, "Sun-Forged Broadsword", Type.MELEE, Rarity.LEGENDARY, 28, 0.34, 68, 0, 95,
                "Radiant Knight blade excelling at cleaving and parrying.");
    }

    public static Weapon createAetherMachinePistol() {
        return new Weapon(10, "Aether Machine-Pistol", Type.RANGED, Rarity.RARE, 11, 0.13, 0, 840, 75,
                "Fast-firing 16-round automatic pistol with snappy mag swap.", 16, 1.15, false);
    }

    public static Weapon createTrenchPistol() {
        return createAetherMachinePistol();
    }

    public static Weapon createMarksmanRevolver() {
        return new Weapon(11, "Marksman Revolver", Type.RANGED, Rarity.RARE, 25, 0.26, 0, 980, 85,
                "6-shot hitscan revolver; ricochets off tossed coins!", 6, 1.10, false);
    }

    public static Weapon createVoidGrimoire() {
        return new Weapon(12, "Void Grimoire", Type.MAGIC, Rarity.RARE, 6, 0.34, 0, 520, 80,
                "Abyssal tome firing homing void bolts (6 DMG, 14 MP).", 14);
    }

    public static Weapon createVoidBurst() {
        return createVoidGrimoire();
    }

    public static Weapon createRunePistol() {
        return new Weapon(13, "Rune Energy Pistol", Type.MAGIC, Rarity.RARE, 24, 0.24, 0, 940, 95,
                "8-cell rune pistol firing hyper-velocity arcane beams.", 8, 1.15, false);
    }

    public static Weapon createScattergun() {
        return new Weapon(14, "Sawed-Off Scattergun", Type.RANGED, Rarity.RARE, 11, 0.54, 0, 740, 95,
                "4-shell shotgun with 6 pellets and Ultrakill blast recoil!", 4, 1.35, false);
    }

    public static Weapon createEnforcerRifle() {
        return new Weapon(15, "Eldorian Enforcer Rifle", Type.RANGED, Rarity.LEGENDARY, 62, 0.48, 0, 1450, 150,
                "8-round M1 Garand-style precision rifle. Iconic metallic PING on empty!", 8, 1.45, true);
    }

    public static Weapon createRailRifle() {
        return createEnforcerRifle();
    }

    public static Weapon createAbyssalPiercer() {
        return new Weapon(16, "Abyssal Railcannon", Type.RANGED, Rarity.LEGENDARY, 80, 0.85, 0, 1520, 185,
                "4-cell brass railcannon with piercing beam and clip-eject ping.", 4, 1.65, true);
    }

    public static Weapon createHeavyCutlass() {
        return new Weapon(17, "Heavy Cutlass", Type.MELEE, Rarity.RARE, 44, 0.58, 72, 0, 80,
                "Slow heavy cleave blade with full parry capability.");
    }

    public static Weapon createBrokenStaff() {
        return new Weapon(18, "Broken Staff", Type.MELEE, Rarity.COMMON, 4, 0.26, 52, 0, 0,
                "Splintered stave dealing minimal damage; built purely for parrying.");
    }

    public static Weapon createSmallDagger() {
        return new Weapon(19, "Ranger's Small Dagger", Type.MELEE, Rarity.COMMON, 14, 0.19, 48, 0, 0,
                "Quick close-range backup blade for agile melee parrying.");
    }

    public static Weapon createMoonlightGreatsword() {
        return new Weapon(20, "Moonlight Greatsword", Type.MELEE, Rarity.LEGENDARY, 48, 0.58, 82, 520, 145,
                "Astral claymore launching a crescent wave every third swing.");
    }

    public static Weapon createCrimsonRapier() {
        return new Weapon(21, "Crimson Rapier", Type.MELEE, Rarity.RARE, 22, 0.17, 66, 0, 105,
                "Rapid thrusting dueling blade with generous parry window.");
    }

    public static Weapon createThunderWarHammer() {
        return new Weapon(22, "Thunder War-Hammer", Type.MELEE, Rarity.LEGENDARY, 56, 0.68, 76, 0, 155,
                "Heavy storm hammer triggering ground-slam shockwave knockback.");
    }

    public static Weapon createClockworkCrossbow() {
        return new Weapon(23, "Clockwork Crossbow", Type.RANGED, Rarity.RARE, 38, 0.42, 0, 1060, 115,
                "6-bolt repeating crossbow firing piercing steel bolts.", 6, 1.20, false);
    }

    public static Weapon createAbyssalBurstRifle() {
        return new Weapon(24, "Abyssal Burst-Rifle", Type.RANGED, Rarity.LEGENDARY, 17, 0.40, 0, 1120, 150,
                "18-round tactical carbine firing rapid 3-round bursts.", 18, 1.35, false);
    }

    public static Weapon createStormcallGrimoire() {
        return new Weapon(25, "Stormcall Grimoire", Type.MAGIC, Rarity.LEGENDARY, 52, 0.52, 0, 0, 165,
                "Storm tome calling instant vertical lightning bolts.", 28);
    }

    public boolean isHitscan() {
        return id == 11 || id == 13 || id == 15 || id == 16;
    }

    public boolean isPiercing() {
        return id == 15 || id == 16 || id == 23;
    }

    public boolean isThrustWeapon() {
        return id == 8 || id == 21;
    }

    public boolean hasGenerousParryWindow() {
        return id == 21;
    }

    public boolean isBurstRifle() {
        return id == 24;
    }

    public boolean isStormcallGrimoire() {
        return id == 25;
    }

    public boolean isHomingMagic() {
        return id == 12;
    }

    public boolean isShotgun() {
        return id == 14;
    }

    public boolean isRifle() {
        return id == 15 || id == 16 || id == 24;
    }

    public boolean usesAmmo() {
        return maxAmmo > 0;
    }

    /** Weapons sold at Merchant Outposts (Stage 3-3, Stage 5-3 & Stage 7-3). */
    public static List<Weapon> getMerchantWeapons() {
        List<Weapon> list = new ArrayList<>();
        list.add(createMoonlightGreatsword());
        list.add(createCrimsonRapier());
        list.add(createThunderWarHammer());
        list.add(createClockworkCrossbow());
        list.add(createAbyssalBurstRifle());
        list.add(createStormcallGrimoire());
        list.add(createConsecratedHalberd());
        list.add(createGreatsword());
        list.add(createSunBroadsword());
        list.add(createShadowDaggers());
        list.add(createHeavyCutlass());
        list.add(createEnforcerRifle());
        list.add(createAbyssalPiercer());
        list.add(createMarksmanRevolver());
        list.add(createScattergun());
        list.add(createAetherMachinePistol());
        list.add(createFireStaff());
        list.add(createVoidGrimoire());
        return list;
    }

    /** Returns all available weapons catalog in the game. */
    public static List<Weapon> getAllWeapons() {
        List<Weapon> list = new ArrayList<>();
        list.add(createShortsword());
        list.add(createBow());
        list.add(createPistol());
        list.add(createShadowDaggers());
        list.add(createArbalest());
        list.add(createFireStaff());
        list.add(createFrostWand());
        list.add(createGreatsword());
        list.add(createConsecratedHalberd());
        list.add(createSunBroadsword());
        list.add(createAetherMachinePistol());
        list.add(createMarksmanRevolver());
        list.add(createVoidGrimoire());
        list.add(createRunePistol());
        list.add(createScattergun());
        list.add(createEnforcerRifle());
        list.add(createAbyssalPiercer());
        list.add(createHeavyCutlass());
        list.add(createBrokenStaff());
        list.add(createSmallDagger());
        list.add(createMoonlightGreatsword());
        list.add(createCrimsonRapier());
        list.add(createThunderWarHammer());
        list.add(createClockworkCrossbow());
        list.add(createAbyssalBurstRifle());
        list.add(createStormcallGrimoire());
        return list;
    }

    public void update(double dt) {
        updateAndCheckReloadDone(dt);
    }

    public boolean updateAndCheckReloadDone(double dt) {
        if (cooldownTimer > 0) cooldownTimer -= dt;
        if (reloading) {
            reloadTimer -= dt;
            if (reloadTimer <= 0) {
                reloadTimer = 0;
                reloading = false;
                currentAmmo = maxAmmo;
                return true;
            }
        }
        return false;
    }

    public boolean canAttack() {
        boolean inf = utilities.PlaytestCheats.isInfiniteResources();
        if (inf) {
            if (maxAmmo > 0) currentAmmo = maxAmmo;
            reloading = false;
            reloadTimer = 0;
        }
        return cooldownTimer <= 0 && !reloading && (maxAmmo <= 0 || currentAmmo > 0);
    }

    public void refillAmmoFull() {
        if (maxAmmo > 0) currentAmmo = maxAmmo;
        reloading = false;
        reloadTimer = 0;
    }

    public void refillInstantIfInfinite() {
        if (utilities.PlaytestCheats.isInfiniteResources()) {
            refillAmmoFull();
        }
    }

    public boolean consumeAmmo() {
        if (maxAmmo <= 0) return true;
        if (utilities.PlaytestCheats.isInfiniteResources()) {
            currentAmmo = maxAmmo;
            reloading = false;
            return true;
        }
        if (reloading || currentAmmo <= 0) return false;
        currentAmmo--;
        return true;
    }

    public boolean startReload() {
        if (maxAmmo <= 0 || reloading || currentAmmo >= maxAmmo) return false;
        reloading = true;
        reloadTimer = reloadDuration;
        return true;
    }

    public void triggerCooldown() {
        cooldownTimer = cooldownTime;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public Type getType() { return type; }
    public Rarity getRarity() { return rarity; }
    public int getBaseDamage() { return baseDamage; }
    public double getCooldownTime() { return cooldownTime; }
    public double getRange() { return range; }
    public double getProjSpeed() { return projSpeed; }
    public int getPrice() { return price; }
    public String getDescription() { return description; }
    public double getCooldownProgress() { return Math.max(0, cooldownTimer / cooldownTime); }
    public int getMaxAmmo() { return maxAmmo; }
    public int getCurrentAmmo() { return currentAmmo; }
    public boolean isReloading() { return reloading; }
    public double getReloadDuration() { return reloadDuration; }
    public double getReloadProgress() {
        return (reloading && reloadDuration > 0)
                ? Math.max(0.0, Math.min(1.0, 1.0 - reloadTimer / reloadDuration))
                : 0.0;
    }
    public boolean hasGarandPing() { return garandPing; }
    public int getManaCost() { return manaCost; }
    public boolean usesMana() { return manaCost > 0; }
}
