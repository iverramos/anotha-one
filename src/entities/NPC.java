package entities;

import rendering.SpriteManager;
import ui.DialogueBox;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Interactive Non-Player Character (NPC) standing in shops and cleared Post-Stage boss chambers.
 * Initiates interactive DialogueBox conversations with Princess Isolde lore, warnings, and shop access.
 */
public final class NPC {
    public enum Role {
        INSTRUCTOR_GARETH,
        FORGER_VORN,
        STAGE1_CAPTAIN_RODERICK,
        STAGE2_RANGER_KAELEN,
        STAGE3_SCOUT_ELENA,
        STAGE4_ARCHIVIST_THERON,
        STAGE5_ENGINEER_BAELEN,
        STAGE6_DAME_VALERIE,
        STAGE7_SIR_CAELUM,
        STAGE8_PRINCESS_ISOLDE
    }

    private final SpriteManager sprites;
    private final int spriteIndex;
    private final String name;
    private final Role role;
    private final double x;
    private final double y;
    private final int width = 20;
    private final int height = 28;
    private double bobTimer;
    private boolean facingRight = true;

    public NPC(SpriteManager sprites, int spriteIndex, String name, Role role, double x, double y) {
        this.sprites = sprites;
        this.spriteIndex = spriteIndex;
        this.name = name;
        this.role = role;
        this.x = x;
        this.y = y;
    }

    public static NPC createGareth(SpriteManager sprites, double x, double y) {
        return new NPC(sprites, 0, "Instructor Gareth", Role.INSTRUCTOR_GARETH, x, y);
    }

    public static NPC createVorn(SpriteManager sprites, double x, double y) {
        return new NPC(sprites, 2, "Master Forger Vorn", Role.FORGER_VORN, x, y);
    }

    public static NPC createPostStageNpc(SpriteManager sprites, int stageNumber, double x, double y) {
        switch (stageNumber) {
            case 1:
                return new NPC(sprites, 0, "Captain Roderick", Role.STAGE1_CAPTAIN_RODERICK, x, y);
            case 2:
                return new NPC(sprites, 1, "Ranger Kaelen", Role.STAGE2_RANGER_KAELEN, x, y);
            case 3:
                return new NPC(sprites, 1, "Scout Elena", Role.STAGE3_SCOUT_ELENA, x, y);
            case 4:
                return new NPC(sprites, 2, "Archivist Theron", Role.STAGE4_ARCHIVIST_THERON, x, y);
            case 5:
                return new NPC(sprites, 2, "Chief Engineer Baelen", Role.STAGE5_ENGINEER_BAELEN, x, y);
            case 6:
                return new NPC(sprites, 1, "Dame Valerie (Royal Guard)", Role.STAGE6_DAME_VALERIE, x, y);
            case 7:
                return new NPC(sprites, 0, "Sir Caelum", Role.STAGE7_SIR_CAELUM, x, y);
            case 8:
                return new NPC(sprites, 0, "Princess Isolde", Role.STAGE8_PRINCESS_ISOLDE, x, y);
            default:
                return new NPC(sprites, 1, "Scout Elena", Role.STAGE3_SCOUT_ELENA, x, y);
        }
    }

    public void update(double dt, double playerCenterX) {
        bobTimer += dt * 3.0;
        facingRight = playerCenterX >= getCenterX();
    }

    public boolean isPlayerNearby(double playerX, double playerY) {
        return Math.hypot(playerX - getCenterX(), playerY - getCenterY()) < 72.0;
    }

    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);

        BufferedImage img;
        if (role == Role.STAGE8_PRINCESS_ISOLDE) {
            BufferedImage[] isoFrames = sprites.sprite("princess_isolde");
            int idx = ((int) (bobTimer * 1.3)) % Math.max(1, isoFrames.length);
            img = isoFrames[idx];
        } else {
            BufferedImage[] npcFrames = sprites.sprite("npcs");
            int idx = Math.min(npcFrames.length - 1, Math.max(0, spriteIndex));
            img = npcFrames[idx];
        }

        int drawX = rx - 6;
        int drawY = ry - 4;
        if (!facingRight) {
            g.drawImage(img, drawX + 32, drawY, -32, 32, null);
        } else {
            g.drawImage(img, drawX, drawY, 32, 32, null);
        }
    }

    public void startDialogue(DialogueBox box, String heroName, Runnable onTalkedAction, Runnable openShopAction) {
        List<DialogueBox.Line> lines = new ArrayList<>();
        Color heroColor = new Color(0x38d7f2);
        String hero = (heroName == null || heroName.isEmpty()) ? "Hero" : heroName;

        switch (role) {
            case INSTRUCTOR_GARETH: {
                Color npcColor = new Color(0xfabc2a);
                lines.add(new DialogueBox.Line(name, npcColor, false,
                        "Hail, " + hero + "! Remember: Slot [1] holds your Melee parry blade, Slot [2] your Ranged arm, and [3]/[4] carry Consumables."));
                box.start(lines, onTalkedAction);
                break;
            }
            case FORGER_VORN: {
                Color npcColor = new Color(0xff9e38);
                lines.add(new DialogueBox.Line(name, npcColor, false,
                        "Clang and cinder! Need sharper steel, rare firearms, or potions before the next gauntlet?"));
                List<DialogueBox.Choice> choices = new ArrayList<>();
                choices.add(new DialogueBox.Choice("Browse Weapons & Consumables", -1, openShopAction));
                choices.add(new DialogueBox.Choice("Check Loadout Advice", 2, null));
                choices.add(new DialogueBox.Choice("Maybe later.", -1, null));
                lines.add(new DialogueBox.Line(name, npcColor, false,
                        "Remember: Slots [1] Melee, [2] Ranged, and [3]-[4] Consumables keep you alive down here!", choices));
                lines.add(new DialogueBox.Line(name, npcColor, false,
                        "Dropped weapons stay on the ground so you can compare stats first. Press [E] near any drop to swap it into Slot 1 or 2!"));
                box.start(lines, null);
                break;
            }
            case STAGE1_CAPTAIN_RODERICK: {
                Color npcColor = new Color(0xfabc2a);
                lines.add(new DialogueBox.Line(name, npcColor, false,
                        "Belial fell by your blade, " + hero + "! Thank the Sun - our vanguard spotted raiders dragging Princess Isolde past The Weeping Woods."));
                lines.add(new DialogueBox.Line(hero, heroColor, true,
                        "Then Princess Isolde is still alive?"));
                lines.add(new DialogueBox.Line(name, npcColor, false,
                        "Aye! Look out for tree-canopy ambushes in Stage 2, and steel yourself before Oakhaven in Ashes. Her locket was found pointed straight east."));
                box.start(lines, onTalkedAction);
                break;
            }
            case STAGE2_RANGER_KAELEN: {
                Color npcColor = new Color(0x62db58);
                lines.add(new DialogueBox.Line(name, npcColor, false,
                        "Steady aim, " + hero + "! You broke through The Weeping Woods' canopy ambushes without faltering."));
                lines.add(new DialogueBox.Line(hero, heroColor, true,
                        "Where do the tracks lead beyond the treeline?"));
                lines.add(new DialogueBox.Line(name, npcColor, false,
                        "Into Oakhaven in Ashes (Stage 3)! Master Forger Vorn holds an outpost midway there to rearm, and Void Archon Malakor commands the burned square!"));
                box.start(lines, onTalkedAction);
                break;
            }
            case STAGE3_SCOUT_ELENA: {
                Color npcColor = new Color(0x62db58);
                lines.add(new DialogueBox.Line(name, npcColor, false,
                        "Incredible... you banished Malakor right amidst Oakhaven's ashes! Even the Abyssal Vanguard is retreating underground."));
                lines.add(new DialogueBox.Line(hero, heroColor, true,
                        "Where did they take Princess Isolde below the town?"));
                lines.add(new DialogueBox.Line(name, npcColor, false,
                        "Into The Sunken Threshold (Stage 4)! Mind the spiked chasm traps down there - double-jump and dash across, then visit Vorn if you stocked gold."));
                box.start(lines, onTalkedAction);
                break;
            }
            case STAGE4_ARCHIVIST_THERON: {
                Color npcColor = new Color(0x96f2ff);
                lines.add(new DialogueBox.Line(name, npcColor, false,
                        "Well fought, " + hero + ". These obsidian runes prove Sovereign Vaelgor himself broke the ancient seals from inside the Citadel!"));
                lines.add(new DialogueBox.Line(hero, heroColor, true,
                        "What awaits beyond this threshold?"));
                lines.add(new DialogueBox.Line(name, npcColor, false,
                        "The Brass Foundry! Watch the steam pipes closely: RED warning vents scald on eruption, while clean white steam updrafts launch you safely upward across wide chasms!"));
                box.start(lines, onTalkedAction);
                break;
            }
            case STAGE5_ENGINEER_BAELEN: {
                Color npcColor = new Color(0xff9a2e);
                lines.add(new DialogueBox.Line(name, npcColor, false,
                        "You actually toppled Overlord Vulkar! Princess Isolde was carried further east through the hydro-works only minutes ago."));
                lines.add(new DialogueBox.Line(hero, heroColor, true,
                        "The Scalding Cisterns... are the floodgates still boiling?"));
                lines.add(new DialogueBox.Line(name, npcColor, false,
                        "Boiling hot! Never linger in the cistern water below the aqueducts - it scalds with burning agony over time before kicking you back upward!"));
                box.start(lines, onTalkedAction);
                break;
            }
            case STAGE6_DAME_VALERIE: {
                Color npcColor = new Color(0xd68cff);
                lines.add(new DialogueBox.Line(name, npcColor, false,
                        hero + "...! I was Princess Isolde's sworn shield when the earthquake struck. Her Grace was taken up to the Inner Citadel Throne Room!"));
                lines.add(new DialogueBox.Line(hero, heroColor, true,
                        "Only the Courtyard stands between us and the castle gates then?"));
                lines.add(new DialogueBox.Line(name, npcColor, false,
                        "Do NOT let The Sunlit Courtyard fool you! Behind those ivied arches and flowers lurk Aurelius's gilded sentinels and ruthless seraph constructs."));
                box.start(lines, onTalkedAction);
                break;
            }
            case STAGE7_SIR_CAELUM: {
                Color npcColor = new Color(0xfabc2a);
                lines.add(new DialogueBox.Line(name, npcColor, false,
                        "By the Crown, the Grand Castle Entrance Door stands wide open! Aurelius yielded the citadel seal to you."));
                lines.add(new DialogueBox.Line(hero, heroColor, true,
                        "Where is Princess Isolde now?"));
                lines.add(new DialogueBox.Line(name, npcColor, false,
                        "Through the central Grand Door into the Inner Citadel: cross the Entrance Hall, climb the Library traps, race the Dining Corridor, and strike down Vaelgor on his throne!"));
                box.start(lines, onTalkedAction);
                break;
            }
            case STAGE8_PRINCESS_ISOLDE: {
                Color npcColor = new Color(0x96f2ff);
                List<DialogueBox.Choice> choices = new ArrayList<>();
                choices.add(new DialogueBox.Choice("Return to King Aldric (Victory Screen)", -1, onTalkedAction));
                choices.add(new DialogueBox.Choice("Stay & Explore the Throne Room", -1, null));
                lines.add(new DialogueBox.Line(name, npcColor, false,
                        hero + "! With Vaelgor defeated and the Abyssal Throne shattered, Eldoria can breathe freely once more.", choices));
                box.start(lines, null);
                break;
            }
        }
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getCenterX() { return x + width / 2.0; }
    public double getCenterY() { return y + height / 2.0; }
    public String getName() { return name; }
    public Role getRole() { return role; }
}
