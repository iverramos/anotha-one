package entities;

import combat.PlayerClass;
import config.CampaignSaveState;
import config.DialogueRegistry;
import rendering.AssetFactory;
import rendering.SpriteManager;
import ui.DialogueBox;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Interactive Non-Player Character (NPC) standing in shops, Stage 0 Royal City,
 * Stage 8 Citadel, and cleared Post-Stage chambers.
 * Initiates class-reactive DialogueBox conversations from resources/dialogues/*.txt.
 */
public final class NPC {
    public enum Role {
        KING_ALDRIC,
        INSTRUCTOR_GARETH,
        FORGER_VORN,
        ROYAL_CITY_GUARD,
        ELDORIA_TOWNSFOLK,
        STAGE1_EDRIC_VALE,
        STAGE2_SISTER_ELOWEN,
        STAGE3_MARA_THORN,
        STAGE4_ARCHIVIST_CAELAN,
        STAGE5_BRAM_ORDEL,
        STAGE6_LIORA_FEN,
        STAGE7_LUCIEN_ASHFORD,
        STAGE8_ARCHIVIST_THERON,
        STAGE8_PRINCESS_ISOLDE,
        WINSTON_SCHOLAR,
        WINSTON_POST_FIGHT
    }

    private static final Color COL_HALO_FILL = new Color(120, 200, 255, 48);
    private static final Color COL_HALO_RIM  = new Color(230, 245, 255, 72);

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
    private boolean bladeRaised = false;
    private boolean merchantGreetedOnce = false;
    private BufferedImage cachedUnifiedImg;
    private boolean unifiedImgChecked = false;

    public void setBladeRaised(boolean raised) { this.bladeRaised = raised; }

    public NPC(SpriteManager sprites, int spriteIndex, String name, Role role, double x, double y) {
        this.sprites = sprites;
        this.spriteIndex = spriteIndex;
        this.name = name;
        this.role = role;
        this.x = x;
        this.y = y;
    }

    public static NPC createKingAldric(SpriteManager sprites, double x, double y) {
        return new NPC(sprites, 0, "King Aldric", Role.KING_ALDRIC, x, y);
    }

    public static NPC createGareth(SpriteManager sprites, double x, double y) {
        return new NPC(sprites, 0, "Instructor Gareth", Role.INSTRUCTOR_GARETH, x, y);
    }

    public static NPC createVorn(SpriteManager sprites, double x, double y) {
        return new NPC(sprites, 2, "Merrick", Role.FORGER_VORN, x, y);
    }

    public static NPC createTheron(SpriteManager sprites, double x, double y) {
        return new NPC(sprites, 2, "Archivist Theron", Role.STAGE8_ARCHIVIST_THERON, x, y);
    }

    public static NPC createWinstonScholar(SpriteManager sprites, double x, double y) {
        return new NPC(sprites, 2, "Winston — Lunar Scholar", Role.WINSTON_SCHOLAR, x, y);
    }

    public static NPC createWinstonPostFight(SpriteManager sprites, double x, double y) {
        return new NPC(sprites, 2, "Winston — Observatory Scholar", Role.WINSTON_POST_FIGHT, x, y);
    }

    public static NPC createRoyalGuard(SpriteManager sprites, double x, double y) {
        return new NPC(sprites, 3, "Royal City Guard", Role.ROYAL_CITY_GUARD, x, y);
    }

    public static NPC createTownsfolk(SpriteManager sprites, double x, double y, String title) {
        String label = (title == null || title.isEmpty()) ? "Eldorian Citizen" : title;
        return new NPC(sprites, 4, label, Role.ELDORIA_TOWNSFOLK, x, y);
    }

    public static NPC createPostStageNpc(SpriteManager sprites, int stageNumber, double x, double y) {
        switch (stageNumber) {
            case 1:
                return new NPC(sprites, 0, "Captain Edric Vale", Role.STAGE1_EDRIC_VALE, x, y);
            case 2:
                return new NPC(sprites, 1, "Sister Elowen", Role.STAGE2_SISTER_ELOWEN, x, y);
            case 3:
                return new NPC(sprites, 1, "Mara Thorn", Role.STAGE3_MARA_THORN, x, y);
            case 4:
                return new NPC(sprites, 2, "Archivist Caelan", Role.STAGE4_ARCHIVIST_CAELAN, x, y);
            case 5:
                return new NPC(sprites, 2, "Master Bram Ordel", Role.STAGE5_BRAM_ORDEL, x, y);
            case 6:
                return new NPC(sprites, 1, "Liora Fen", Role.STAGE6_LIORA_FEN, x, y);
            case 7:
                return new NPC(sprites, 0, "Sir Lucien Ashford", Role.STAGE7_LUCIEN_ASHFORD, x, y);
            case 8:
                return new NPC(sprites, 0, "Princess Isolde", Role.STAGE8_PRINCESS_ISOLDE, x, y);
            default:
                return new NPC(sprites, 1, "Mara Thorn", Role.STAGE3_MARA_THORN, x, y);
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

        if (role == Role.WINSTON_SCHOLAR || role == Role.WINSTON_POST_FIGHT) {
            BufferedImage[] wFrames = sprites.sprite("boss_winston");
            int idx = (role == Role.WINSTON_POST_FIGHT) ? Math.min(wFrames.length - 1, 3) : 0;
            BufferedImage wImg = wFrames[idx];
            int wDrawX = rx - 18;
            int wDrawY = ry - 28;
            g.setColor(COL_HALO_FILL);
            g.fillOval(rx - 14, ry - 10, 48, 40);
            g.setColor(COL_HALO_RIM);
            g.drawOval(rx - 13, ry - 8, 46, 36);
            if (!facingRight) {
                g.drawImage(wImg, wDrawX + 56, wDrawY, -56, 56, null);
            } else {
                g.drawImage(wImg, wDrawX, wDrawY, 56, 56, null);
            }
            return;
        }

        BufferedImage img = null;
        if (role == Role.KING_ALDRIC) {
            BufferedImage[] kingFrames = sprites.sprite("king_aldric");
            int idx = bladeRaised ? Math.min(kingFrames.length - 1, 1) : 0;
            img = kingFrames[idx];
        } else if (role == Role.STAGE8_PRINCESS_ISOLDE) {
            BufferedImage[] isoFrames = sprites.sprite("princess_isolde");
            int idx = ((int) (bobTimer * 1.3)) % Math.max(1, isoFrames.length);
            img = isoFrames[idx];
        } else {
            if (!unifiedImgChecked) {
                unifiedImgChecked = true;
                String charRel = mapRoleToCharacterSprite(role);
                if (charRel != null) {
                    cachedUnifiedImg = AssetFactory.loadImageOrNull(charRel);
                }
            }
            if (cachedUnifiedImg != null) {
                img = cachedUnifiedImg;
            } else {
                BufferedImage[] npcFrames = sprites.sprite("npcs");
                int idx = Math.min(npcFrames.length - 1, Math.max(0, spriteIndex));
                img = npcFrames[idx];
            }
        }

        int drawX = rx - 6;
        int drawY = ry - 4;

        // Luminous royal-blue & silver ally halo connecting all friendly NPCs visually to Eldoria
        g.setColor(COL_HALO_FILL);
        g.fillOval(rx - 4, ry + 2, width + 8, height);
        g.setColor(COL_HALO_RIM);
        g.drawOval(rx - 3, ry + 4, width + 6, height - 2);

        if (!facingRight) {
            g.drawImage(img, drawX + 32, drawY, -32, 32, null);
        } else {
            g.drawImage(img, drawX, drawY, 32, 32, null);
        }
    }

    private static String mapRoleToCharacterSprite(Role r) {
        if (r == null) return null;
        switch (r) {
            case INSTRUCTOR_GARETH:       return "characters/instructor_gareth.png";
            case FORGER_VORN:             return "characters/merchant.png";
            case ROYAL_CITY_GUARD:        return "characters/royal_guard.png";
            case ELDORIA_TOWNSFOLK:       return "characters/townsfolk.png";
            case STAGE1_EDRIC_VALE:       return "characters/stage_npc_1.png";
            case STAGE2_SISTER_ELOWEN:    return "characters/stage_npc_2.png";
            case STAGE3_MARA_THORN:       return "characters/stage_npc_3.png";
            case STAGE4_ARCHIVIST_CAELAN: return "characters/stage_npc_4.png";
            case STAGE5_BRAM_ORDEL:       return "characters/stage_npc_5.png";
            case STAGE6_LIORA_FEN:        return "characters/stage_npc_6.png";
            case STAGE7_LUCIEN_ASHFORD:   return "characters/stage_npc_7.png";
            case STAGE8_ARCHIVIST_THERON: return "characters/stage_npc_4.png";
            case STAGE8_PRINCESS_ISOLDE:  return "characters/princess_isolde.png";
            default:                      return null;
        }
    }

    public void startDialogue(DialogueBox box, String heroName, Runnable onTalkedAction, Runnable openShopAction) {
        startDialogue(box, heroName, PlayerClass.KNIGHT, onTalkedAction, openShopAction);
    }

    public void startDialogue(DialogueBox box, String heroName, PlayerClass heroClass,
                              Runnable onTalkedAction, Runnable openShopAction) {
        String hero = (heroName == null || heroName.isEmpty()) ? "Vanguard" : heroName;
        PlayerClass cls = (heroClass != null) ? heroClass : PlayerClass.KNIGHT;

        if (role == Role.FORGER_VORN) {
            startMerchantDialogue(box, hero, cls, openShopAction);
            return;
        }

        if (role == Role.STAGE8_PRINCESS_ISOLDE) {
            List<DialogueBox.Line> isoLines = DialogueRegistry.getLines("S8_ISOLDE_ENDING_004", hero, cls);
            Color npcColor = new Color(0x96f2ff);
            List<DialogueBox.Choice> choices = new ArrayList<>();
            choices.add(new DialogueBox.Choice("Witness the Natural Dawn (Ending)", -1, onTalkedAction));
            choices.add(new DialogueBox.Choice("Remain in the Throne Room", -1, null));
            DialogueBox.Line base = isoLines.isEmpty()
                    ? new DialogueBox.Line("S8_ISOLDE_ENDING_004", "Isolde", npcColor, false,
                    "Thank you for walking this road with me. Whatever comes next, we will face it together as people who are finally free.",
                    "isolde.png", null)
                    : isoLines.get(0);
            List<DialogueBox.Line> lines = new ArrayList<>();
            lines.add(new DialogueBox.Line(base.eventId, base.speaker, base.speakerColor, false, base.text, base.portraitFile, choices));
            box.start(lines, null);
            return;
        }

        if (role == Role.KING_ALDRIC) {
            List<DialogueBox.Line> kingLines = new ArrayList<>();
            kingLines.addAll(DialogueRegistry.getLines("S0_INTRO_005", hero, cls));
            kingLines.addAll(DialogueRegistry.getLines("S0_INTRO_006", hero, cls));
            if (!kingLines.isEmpty()) {
                box.start(kingLines, onTalkedAction);
            }
            return;
        }

        if (role == Role.INSTRUCTOR_GARETH) {
            List<DialogueBox.Line> lines = new ArrayList<>();
            lines.add(new DialogueBox.Line("Gareth_1", "Instructor Gareth", new Color(0xb8d4ff), false,
                    "Hail, " + hero + "! Remember: Slot [1] holds your Melee parry blade, Slot [2] your Ranged arm, and [3]/[4] carry Consumables.",
                    "portrait_npc.png", null));
            lines.add(new DialogueBox.Line("Gareth_2", "Instructor Gareth", new Color(0xb8d4ff), false,
                    "As a " + cls.displayName + ", use [F] on incoming shots and strikes, and channel [C] when the Abyssal vanguard presses in.",
                    "portrait_npc.png", null));
            box.start(lines, onTalkedAction);
            return;
        }

        if (role == Role.ROYAL_CITY_GUARD) {
            List<DialogueBox.Line> lines = new ArrayList<>();
            lines.add(new DialogueBox.Line("Guard_1", "Royal City Guard", new Color(0xb8d4ff), false,
                    "Hold fast, " + hero + ". Violet tremors have been flickering beneath the cobblestones since midnight.",
                    "portrait_npc.png", null));
            lines.add(new DialogueBox.Line("Guard_2", "Royal City Guard", new Color(0xb8d4ff), false,
                    "They say Princess Isolde descended near the eastern chapel before the quake. Our finest " + cls.displayName + " is our last hope.",
                    "portrait_npc.png", null));
            box.start(lines, onTalkedAction);
            return;
        }

        if (role == Role.ELDORIA_TOWNSFOLK) {
            List<DialogueBox.Line> lines = new ArrayList<>();
            lines.add(new DialogueBox.Line("Townsfolk_1", name, new Color(0xd8d2e6), false,
                    "Even the clockwork fountains trembled three nights ago, " + hero + ". People whisper that something ancient is waking beneath our feet.",
                    "portrait_npc.png", null));
            box.start(lines, onTalkedAction);
            return;
        }

        if (role == Role.WINSTON_SCHOLAR) {
            if (!CampaignSaveState.isWinstonOriginHeard()) {
                CampaignSaveState.markOriginHeard();
                List<DialogueBox.Line> originLines = DialogueRegistry.getLines("WINSTON_ORIGIN", hero, cls);
                if (!originLines.isEmpty()) {
                    box.start(originLines, onTalkedAction);
                    return;
                }
            }
            List<DialogueBox.Line> summary = DialogueRegistry.getLines("WINSTON_ORIGIN_LOGGED", hero, cls);
            List<DialogueBox.Line> originReplay = DialogueRegistry.getLines("WINSTON_ORIGIN", hero, cls);
            DialogueBox.Line first = summary.isEmpty()
                    ? new DialogueBox.Line("WINSTON_ORIGIN_LOGGED_001", "Winston", new Color(0x78d4ff), false,
                    "You've already reviewed the Moon Archive recording. Mind the eastern Archive Core unless you're ready to test its defenses!",
                    "winston.png", null)
                    : summary.get(0);
            List<DialogueBox.Choice> choices = new ArrayList<>();
            choices.add(new DialogueBox.Choice("Replay Moon Archive Recording", 1, null));
            choices.add(new DialogueBox.Choice("Step Back", -1, onTalkedAction));
            List<DialogueBox.Line> seq = new ArrayList<>();
            seq.add(new DialogueBox.Line(first.eventId, first.speaker, first.speakerColor, false,
                    first.text, first.portraitFile, choices));
            seq.addAll(originReplay);
            box.start(seq, onTalkedAction);
            return;
        }

        if (role == Role.WINSTON_POST_FIGHT) {
            List<DialogueBox.Line> postLines = DialogueRegistry.getLines("WINSTON_POST_FIGHT", hero, cls);
            if (!postLines.isEmpty()) {
                box.start(postLines, onTalkedAction);
            }
            return;
        }

        int stageNum = stageNumberForRole(role);
        if (stageNum >= 1 && stageNum <= 8) {
            List<DialogueBox.Line> lines = new ArrayList<>(DialogueRegistry.getStageNpcConversation(stageNum, hero, cls));
            if (CampaignSaveState.isMoonArchiveAwarded()) {
                if (role == Role.STAGE4_ARCHIVIST_CAELAN) {
                    lines.addAll(DialogueRegistry.getLines("MOON_ARCHIVE_STAGE4", hero, cls));
                } else if (role == Role.STAGE5_BRAM_ORDEL) {
                    lines.addAll(DialogueRegistry.getLines("MOON_ARCHIVE_STAGE5", hero, cls));
                } else if (role == Role.STAGE8_ARCHIVIST_THERON) {
                    lines.addAll(DialogueRegistry.getLines("MOON_ARCHIVE_STAGE8", hero, cls));
                }
            }
            if (!lines.isEmpty()) {
                box.start(lines, onTalkedAction);
            }
        }
    }

    private void startMerchantDialogue(DialogueBox box, String hero, PlayerClass cls, Runnable openShopAction) {
        Color merchCol = new Color(0xffa63b);
        List<DialogueBox.Line> greetPool = merchantGreetedOnce
                ? DialogueRegistry.getLines("MERCHANT_GREETING_002", hero, cls)
                : DialogueRegistry.getLines("MERCHANT_GREETING_001", hero, cls);
        List<DialogueBox.Line> classGreet = DialogueRegistry.getClassDialogue("MERCHANT", hero, cls);
        List<DialogueBox.Line> extraChat = DialogueRegistry.getLines("MERCHANT_GREETING_003", hero, cls);
        List<DialogueBox.Line> treasureChat = DialogueRegistry.getLines("MERCHANT_GREETING_005", hero, cls);
        List<DialogueBox.Line> farewell = DialogueRegistry.getLines("MERCHANT_FAREWELL_001", hero, cls);

        merchantGreetedOnce = true;

        DialogueBox.Line first = greetPool.isEmpty()
                ? new DialogueBox.Line("MERCHANT_GREETING_001", "Merrick", merchCol, false,
                "Well, well! Another traveler who has survived the road. Come closer, friend.", "merrick.png", null)
                : greetPool.get(0);

        List<DialogueBox.Choice> choices = new ArrayList<>();
        choices.add(new DialogueBox.Choice("Browse Merchandise (Shop)", -1, openShopAction));
        choices.add(new DialogueBox.Choice("Talk about the Road", 2, null));
        choices.add(new DialogueBox.Choice("Leave", 4, null));

        List<DialogueBox.Line> seq = new ArrayList<>();
        seq.add(new DialogueBox.Line(first.eventId, first.speaker, first.speakerColor, false, first.text, first.portraitFile, null));

        DialogueBox.Line secondRaw = classGreet.isEmpty() ? first : classGreet.get(0);
        seq.add(new DialogueBox.Line(secondRaw.eventId, secondRaw.speaker, secondRaw.speakerColor, false,
                secondRaw.text, secondRaw.portraitFile, choices));

        DialogueBox.Line third = extraChat.isEmpty() ? first : extraChat.get(0);
        seq.add(third);

        DialogueBox.Line fourth = treasureChat.isEmpty() ? third : treasureChat.get(0);
        seq.add(fourth);

        DialogueBox.Line bye = farewell.isEmpty()
                ? new DialogueBox.Line("MERCHANT_FAREWELL_001", "Merrick", merchCol, false,
                "Safe travels, " + hero + ". Try to return with the same number of limbs you left with.", "merrick.png", null)
                : farewell.get(0);
        seq.add(bye);

        box.start(seq, null);
    }

    private static int stageNumberForRole(Role r) {
        if (r == null) return -1;
        switch (r) {
            case STAGE1_EDRIC_VALE:       return 1;
            case STAGE2_SISTER_ELOWEN:    return 2;
            case STAGE3_MARA_THORN:       return 3;
            case STAGE4_ARCHIVIST_CAELAN: return 4;
            case STAGE5_BRAM_ORDEL:       return 5;
            case STAGE6_LIORA_FEN:        return 6;
            case STAGE7_LUCIEN_ASHFORD:   return 7;
            case STAGE8_ARCHIVIST_THERON: return 8;
            default:                      return -1;
        }
    }

    public boolean hasGreetedOnce() { return merchantGreetedOnce; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getCenterX() { return x + width / 2.0; }
    public double getCenterY() { return y + height / 2.0; }
    public String getName() { return name; }
    public Role getRole() { return role; }
}
