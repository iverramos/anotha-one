package ui;

import audio.SoundManager;
import combat.PlayerClass;
import rendering.SpriteManager;
import utilities.Constants;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Interactive RPG Dialogue Box rendered at 960x540 UI resolution.
 * Supports multi-line conversations between NPCs and the Hero, typewriter reveal,
 * interactive branching choices, and clean closing without leaking input.
 */
public final class DialogueBox {
    public static final class Choice {
        public final String label;
        public final int nextIndex; // -1 ends dialogue
        public final Runnable action;

        public Choice(String label, int nextIndex, Runnable action) {
            this.label = label;
            this.nextIndex = nextIndex;
            this.action = action;
        }
    }

    public static final class Line {
        public final String eventId;
        public final String speaker;
        public final Color speakerColor;
        public final boolean isHero;
        public final String text;
        public final String portraitFile;
        public final List<Choice> choices;

        public Line(String speaker, Color speakerColor, boolean isHero, String text) {
            this("", speaker, speakerColor, isHero, text, null, null);
        }

        public Line(String speaker, Color speakerColor, boolean isHero, String text, List<Choice> choices) {
            this("", speaker, speakerColor, isHero, text, null, choices);
        }

        public Line(String speaker, Color speakerColor, boolean isHero, String text,
                    String portraitFile, List<Choice> choices) {
            this("", speaker, speakerColor, isHero, text, portraitFile, choices);
        }

        public Line(String eventId, String speaker, Color speakerColor, boolean isHero, String text,
                    String portraitFile, List<Choice> choices) {
            this.eventId = (eventId == null) ? "" : eventId;
            this.speaker = speaker;
            this.speakerColor = speakerColor;
            this.isHero = isHero;
            this.text = text;
            this.portraitFile = portraitFile;
            this.choices = choices;
        }
    }

    private static final Font FONT_SPEAKER    = rendering.FontManager.bold(16f);
    private static final Font FONT_TEXT       = rendering.FontManager.regular(16f);
    private static final Font FONT_TEXT_COMPACT = rendering.FontManager.regular(14f);
    private static final Font FONT_CHOICE     = rendering.FontManager.bold(14f);
    private static final Font FONT_PROMPT     = rendering.FontManager.bold(13f);

    private static final BasicStroke STROKE_FRAME_OUTER = new BasicStroke(2f);
    private static final BasicStroke STROKE_FRAME_INNER = new BasicStroke(1.2f);
    private static final BasicStroke STROKE_VINE = new BasicStroke(2.2f);

    private enum Motif { ROYAL, BOSS, HERO_OR_NPC }

    private volatile boolean open;
    private SpriteManager sprites;
    private PlayerClass heroClass = PlayerClass.KNIGHT;
    private List<Line> lines = new ArrayList<>();
    private int currentIndex = 0;
    private double revealedChars = 0;
    private int selectedChoice = 0;
    private double blinkTimer = 0;
    private Runnable onComplete;

    public void setSprites(SpriteManager sprites) { this.sprites = sprites; }
    public void setHeroClass(PlayerClass heroClass) {
        if (heroClass != null) this.heroClass = heroClass;
    }
    public boolean isOpen() { return open; }
    public int getCurrentIndex() { return currentIndex; }
    public String getCurrentEventId() {
        if (!open || lines.isEmpty() || currentIndex < 0 || currentIndex >= lines.size()) return "";
        return lines.get(currentIndex).eventId;
    }

    public void start(List<Line> conversation, Runnable onComplete) {
        if (conversation == null || conversation.isEmpty()) return;
        this.lines = conversation;
        this.currentIndex = 0;
        this.revealedChars = 0;
        this.selectedChoice = 0;
        this.blinkTimer = 0;
        this.onComplete = onComplete;
        this.open = true;
        SoundManager.play(SoundManager.Sound.UI_CLICK);
    }

    public void close() {
        if (!open) return;
        open = false;
        SoundManager.play(SoundManager.Sound.UI_CLICK);
        if (onComplete != null) {
            Runnable cb = onComplete;
            onComplete = null;
            cb.run();
        }
    }

    public void cancel() {
        open = false;
        onComplete = null;
    }

    public void update(double dt) {
        if (!open) return;
        blinkTimer += dt;
        Line line = lines.get(currentIndex);
        if (revealedChars < line.text.length()) {
            revealedChars = Math.min(line.text.length(), revealedChars + 55.0 * dt);
        }
    }

    public void handleInput(boolean upPressed, boolean downPressed, boolean advancePressed,
                            boolean escPressed, int slotPressed,
                            int mouseX, int mouseY, boolean mouseClicked) {
        if (!open) return;

        if (escPressed) {
            close();
            return;
        }

        Line line = lines.get(currentIndex);
        boolean fullyRevealed = revealedChars >= line.text.length();
        boolean hasChoices = (line.choices != null && !line.choices.isEmpty());

        if (hasChoices && fullyRevealed) {
            if (upPressed) {
                selectedChoice = (selectedChoice - 1 + line.choices.size()) % line.choices.size();
                SoundManager.play(SoundManager.Sound.UI_CLICK);
            } else if (downPressed) {
                selectedChoice = (selectedChoice + 1) % line.choices.size();
                SoundManager.play(SoundManager.Sound.UI_CLICK);
            }

            if (slotPressed >= 0 && slotPressed < line.choices.size()) {
                triggerChoice(line.choices.get(slotPressed));
                return;
            }

            // Mouse hover/click on choice buttons (aligned inside wide bottom speech box left of right bust)
            int boxW = 876, boxH = 128;
            int boxX = (Constants.UI_W - boxW) / 2;
            int boxY = Constants.UI_H - boxH - 10;
            int bustReserve = 188;
            int choiceW = 300;
            int choiceX = boxX + boxW - bustReserve - choiceW - 14;
            int choiceH = 26;
            int startY = boxY + boxH - 12 - line.choices.size() * (choiceH + 4);

            for (int i = 0; i < line.choices.size(); i++) {
                int cy = startY + i * (choiceH + 4);
                Rectangle rect = new Rectangle(choiceX, cy, choiceW, choiceH);
                if (rect.contains(mouseX, mouseY)) {
                    selectedChoice = i;
                    if (mouseClicked) {
                        triggerChoice(line.choices.get(i));
                        return;
                    }
                }
            }
        }

        if (advancePressed || mouseClicked) {
            if (!fullyRevealed) {
                revealedChars = line.text.length();
            } else if (hasChoices) {
                triggerChoice(line.choices.get(selectedChoice));
            } else {
                advanceLine();
            }
        }
    }

    private void triggerChoice(Choice c) {
        SoundManager.play(SoundManager.Sound.UI_CLICK);
        if (c.action != null) {
            c.action.run();
        }
        if (c.nextIndex < 0 || c.nextIndex >= lines.size()) {
            close();
        } else {
            currentIndex = c.nextIndex;
            revealedChars = 0;
            selectedChoice = 0;
        }
    }

    private void advanceLine() {
        SoundManager.play(SoundManager.Sound.UI_CLICK);
        if (currentIndex + 1 < lines.size()) {
            currentIndex++;
            revealedChars = 0;
            selectedChoice = 0;
        } else {
            close();
        }
    }

    public void render(Graphics2D g) {
        if (!open || lines.isEmpty()) return;

        Line line = lines.get(currentIndex);
        int boxW = 876, boxH = 128;
        int boxX = (Constants.UI_W - boxW) / 2;
        int boxY = Constants.UI_H - boxH - 10;
        int bustReserve = 188;
        boolean hasChoices = (line.choices != null && !line.choices.isEmpty());
        int choiceW = 300;

        // 1. Clean wide horizontal translucent dark-gothic beveled speech panel anchored along the bottom
        // Semi-transparent fill (alpha 180) keeps world/cutscene action subtly visible while border, text & bust stay sharp
        GothicUI.drawBeveledPanel(g, boxX, boxY, boxW, boxH, new Color(18, 16, 22, 180), GothicUI.GOLD_BRIGHT, true);

        // 2. Speaker Nameplate Badge perched along top-left edge of the speech panel
        g.setFont(FONT_SPEAKER);
        String speakerTag = line.isHero ? (line.speaker + "  (YOU)") : line.speaker;
        int tagW = g.getFontMetrics().stringWidth(speakerTag) + 28;
        int tagX = boxX + 20;
        int tagY = boxY - 15;
        GothicUI.drawBeveledPanel(g, tagX, tagY, tagW, 28, new Color(0x231b2f), line.speakerColor, false);
        g.setColor(Color.BLACK);
        g.drawString(speakerTag, tagX + 15, tagY + 20);
        g.setColor(line.speakerColor);
        g.drawString(speakerTag, tagX + 14, tagY + 19);

        // 3. Large expressive Half-Body / Bust pixel-art portrait on the RIGHT side,
        // overlapping cleanly ABOVE the upper-right edge of the speech panel (Ref Image 1!)
        renderHalfBodyBustPortrait(g, line, boxX + boxW - 206, boxY + boxH - 200, 200, 200);

        // 4. Crisp typewriter dialogue text cleanly framed on the left of the bust
        int textX = boxX + 26;
        int textRight = hasChoices
                ? (boxX + boxW - bustReserve - choiceW - 26)
                : (boxX + boxW - bustReserve - 20);
        int textMaxW = Math.max(220, textRight - textX);
        int visibleLen = (int) Math.floor(revealedChars);
        String shown = line.text.substring(0, Math.min(line.text.length(), visibleLen));

        boolean useCompact = (hasChoices && line.text.length() > 110) || line.text.length() > 185;
        g.setFont(useCompact ? FONT_TEXT_COMPACT : FONT_TEXT);
        int lineH = useCompact ? 19 : 22;
        g.setColor(new Color(0x0c0912));
        drawWrappedText(g, shown, textX + 1, boxY + 35, textMaxW, lineH);
        g.setColor(new Color(0xf0e9dc));
        drawWrappedText(g, shown, textX, boxY + 34, textMaxW, lineH);

        // 5. Interactive branching choices if revealed
        boolean fullyRevealed = visibleLen >= line.text.length();
        if (hasChoices && fullyRevealed) {
            int choiceX = boxX + boxW - bustReserve - choiceW - 14;
            int choiceH = 26;
            int startY = boxY + boxH - 12 - line.choices.size() * (choiceH + 4);

            g.setFont(FONT_CHOICE);
            for (int i = 0; i < line.choices.size(); i++) {
                int cy = startY + i * (choiceH + 4);
                boolean sel = (i == selectedChoice);
                GothicUI.drawBeveledBadge(g, choiceX, cy, choiceW, choiceH,
                        sel ? GothicUI.GOLD_BRIGHT : GothicUI.IRON_HI, 1.0, null);
                g.setColor(sel ? new Color(0x3a324d) : new Color(0x1f1b29));
                g.fillRect(choiceX + 2, cy + 2, choiceW - 4, choiceH - 4);
                g.setColor(sel ? new Color(0xffea78) : new Color(0xc4d0e3));
                g.drawString("[" + (i + 1) + "] " + line.choices.get(i).label, choiceX + 10, cy + 18);
            }
        }

        // 6. Bobbing downward advance triangle (▼) in the bottom-right corner of the speech area (Ref Image 1!)
        if (!hasChoices) {
            int triCenterX = boxX + boxW - bustReserve - 24;
            int bobY = (int) Math.round(Math.sin(blinkTimer * 6.0) * 3.0);
            int triTopY = boxY + boxH - 22 + bobY;
            int[] tx = { triCenterX - 7, triCenterX + 7, triCenterX };
            int[] ty = { triTopY, triTopY, triTopY + 9 };
            g.setColor(GothicUI.INK);
            g.fillPolygon(new int[]{tx[0] - 1, tx[1] + 1, tx[2]}, new int[]{ty[0] - 1, ty[1] - 1, ty[2] + 2}, 3);
            g.setColor(fullyRevealed ? GothicUI.GOLD_BRIGHT : new Color(0x9aa6bd));
            g.fillPolygon(tx, ty, 3);
            g.setColor(GothicUI.GOLD_HI);
            g.fillRect(triCenterX - 4, triTopY + 1, 8, 2);

            g.setFont(FONT_PROMPT);
            String hint = fullyRevealed ? "[SPACE / E]" : "[SPACE] Skip";
            int hw = g.getFontMetrics().stringWidth(hint);
            g.setColor(new Color(0xa8b4c9));
            g.drawString(hint, triCenterX - hw - 14, boxY + boxH - 13);
        }
    }

    private void renderHalfBodyBustPortrait(Graphics2D g, Line line, int px, int py, int pw, int ph) {
        if (sprites == null) return;
        int idx = resolvePortraitIndex(line);
        BufferedImage img = rendering.AssetFactory.loadPortrait(line.portraitFile, sprites, idx);
        if (img == null) return;

        Object oldHint = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        // Crisp half-body pixel-art bust rising cleanly over the upper-right edge of the speech panel
        g.drawImage(img, px, py, pw, ph, null);

        if (oldHint != null) {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, oldHint);
        }
    }

    private int resolvePortraitIndex(Line line) {
        if (line.isHero) {
            return 2 + heroClass.ordinal();
        }
        String s = (line.speaker == null) ? "" : line.speaker.toLowerCase();
        if (s.contains("aldric")) return 0;
        if (s.contains("isolde")) return 1;
        if (s.contains("gareth") || s.contains("edric") || s.contains("lucien") || s.contains("roderick") || s.contains("caelum")) return 7;
        if (s.contains("elowen") || s.contains("mara") || s.contains("kaelen") || s.contains("elena")) return 8;
        if (s.contains("bram") || s.contains("merrick") || s.contains("vorn") || s.contains("baelen")) return 9;
        if (s.contains("caelan") || s.contains("liora") || s.contains("theron") || s.contains("valerie")
                || s.contains("winston") || s.contains("archive") || s.contains("unknown voice")) return 10;
        if (s.contains("garran") || s.contains("veyra") || s.contains("belial") || s.contains("malakor")) return 11;
        if (s.contains("ordrik") || s.contains("nymara") || s.contains("vulkar") || s.contains("thalassor")) return 12;
        if (s.contains("aureon") || s.contains("aurelius")) return 13;
        if (s.contains("seraphel") || s.contains("vaelgor")) return 14;
        return 7;
    }

    private static Motif resolveMotif(Line line, int idx) {
        if (idx == 0 || idx == 1) return Motif.ROYAL;
        if (idx >= 11) return Motif.BOSS;
        return Motif.HERO_OR_NPC;
    }

    private static void drawWrappedText(Graphics2D g, String text, int x, int y, int maxWidth, int lineHeight) {
        FontMetrics fm = g.getFontMetrics();
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        int curY = y;

        for (String word : words) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (fm.stringWidth(candidate) > maxWidth && line.length() > 0) {
                g.drawString(line.toString(), x, curY);
                curY += lineHeight;
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (line.length() > 0) {
            g.drawString(line.toString(), x, curY);
        }
    }
}
