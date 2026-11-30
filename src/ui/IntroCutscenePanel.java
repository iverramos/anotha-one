package ui;

import audio.SoundManager;
import combat.PlayerClass;
import combat.Weapon;
import rendering.FontManager;
import rendering.SpriteManager;
import utilities.Constants;

import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Random;
import java.util.function.BiConsumer;

/**
 * Animated 3-part pixel-art opening sequence:
 * Part 1: Story Lore Slides (Parallax skies, earthquake quake-shake & shattering Abyss, monster silhouettes abducting Princess Isolde)
 * Part 2: Custom Name & Class Selection (Royal War Room with flickering hearth, banners, & 5 playable classes)
 * Part 3: King Aldric Hails the Hero (King Aldric raises blade + chosen hero steps forward, draws weapon & marches to Stage 0)
 * Includes a corner "Skip >>" button throughout.
 */
public final class IntroCutscenePanel extends JPanel {
    public enum Phase { LORE_SLIDES, HERO_SETUP, KING_HAIL }

    private static final String[] LORE_TITLES = {
            "I. THE REALM OF ELDORIA",
            "II. THE SHATTERING OF THE ABYSS",
            "III. PRINCESS ISOLDE ABDUCTED"
    };
    private static final String[] LORE_TEXT = {
            "For centuries, the Kingdom of Eldoria prospered in sunlight above ancient subterranean seals holding back The Abyss.",
            "Then came the Great Quake. The seals cracked open, unleashing biomechanical Husks, hovering Strays, and towering Juggernauts.",
            "Before the royal guard could rally, Abyssal raiders stormed Oakhaven and dragged Princess Isolde toward the Inner Citadel."
    };

    private static final Font FONT_HDR   = FontManager.bold(28f);
    private static final Font FONT_SUB   = FontManager.bold(18f);
    private static final Font FONT_BODY  = FontManager.regular(17f);
    private static final Font FONT_CARD  = FontManager.bold(15f);
    private static final Font FONT_SMALL = FontManager.regular(13f);

    private Phase phase = Phase.LORE_SLIDES;
    private int loreIndex = 0;
    private double typeChars = 0;
    private double animTime = 0;
    private double slideTime = 0;
    private double kingHailTime = 0;
    private boolean heroMarching = false;
    private double marchTimer = 0;

    private final double[][] embers = new double[36][4];
    private SpriteManager sprites;

    private StringBuilder username = new StringBuilder("Vanguard");
    private int selectedClassIdx = 0;
    private boolean launched = false;

    private final Timer timer;
    private BiConsumer<String, PlayerClass> onComplete;

    public IntroCutscenePanel() {
        setPreferredSize(new Dimension(Constants.WINDOW_W, Constants.WINDOW_H));
        setBackground(new Color(0x0d0b16));
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);

        Random rng = new Random(2026);
        for (int i = 0; i < embers.length; i++) {
            embers[i][0] = rng.nextDouble();
            embers[i][1] = rng.nextDouble();
            embers[i][2] = 0.04 + rng.nextDouble() * 0.12;
            embers[i][3] = 2 + rng.nextInt(3);
        }

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                if (phase != Phase.HERO_SETUP) return;
                char ch = e.getKeyChar();
                if ((Character.isLetterOrDigit(ch) || ch == ' ' || ch == '_' || ch == '-') && username.length() < 16) {
                    username.append(ch);
                    repaint();
                }
            }

            @Override
            public void keyPressed(KeyEvent e) {
                handleKeyPress(e.getKeyCode());
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                handleMouseClick(e.getX(), e.getY());
            }
        });

        timer = new Timer(16, e -> {
            animTime += 0.016;
            slideTime += 0.016;
            for (double[] pt : embers) {
                pt[1] -= pt[2] * 0.016;
                pt[0] += Math.sin(animTime * 2.0 + pt[1] * 8.0) * 0.0005;
                if (pt[1] < -0.02) {
                    pt[1] = 1.02;
                }
            }
            if (phase == Phase.LORE_SLIDES) {
                typeChars = Math.min(LORE_TEXT[loreIndex].length(), typeChars + 0.85);
            } else if (phase == Phase.KING_HAIL) {
                kingHailTime += 0.016;
                typeChars = Math.min(getKingSpeech().length(), typeChars + 1.0);
                if (heroMarching) {
                    marchTimer += 0.016;
                    if (marchTimer >= 0.85) {
                        launchGame();
                    }
                }
            }
            repaint();
        });
    }

    public void setSprites(SpriteManager sprites) {
        this.sprites = sprites;
    }

    public void setPreviewState(Phase p, int loreIdx, double elapsed) {
        this.phase = p;
        this.loreIndex = Math.max(0, Math.min(LORE_TITLES.length - 1, loreIdx));
        this.animTime = elapsed;
        this.slideTime = elapsed;
        this.kingHailTime = elapsed;
        if (p == Phase.LORE_SLIDES) {
            this.typeChars = LORE_TEXT[this.loreIndex].length();
        } else if (p == Phase.KING_HAIL) {
            this.typeChars = getKingSpeech().length();
        }
    }

    public void start(BiConsumer<String, PlayerClass> onComplete) {
        this.onComplete = onComplete;
        reset(false);
    }

    public void reset(boolean toHeroSetup) {
        launched = false;
        heroMarching = false;
        marchTimer = 0;
        phase = toHeroSetup ? Phase.HERO_SETUP : Phase.LORE_SLIDES;
        loreIndex = 0;
        typeChars = 0;
        slideTime = 0;
        kingHailTime = 0;
        SoundManager.setBgmTheme(SoundManager.BgmTheme.TAVERN);
        if (!timer.isRunning()) timer.start();
        requestFocusInWindow();
        repaint();
    }

    public void stopTimer() {
        if (timer.isRunning()) timer.stop();
    }

    private Rectangle getSkipRect(int w) {
        return new Rectangle(w - 134, 22, 108, 34);
    }

    private Rectangle getNextBtnRect(int w, int h) {
        return new Rectangle(w / 2 - 150, h - 74, 300, 44);
    }

    private void handleKeyPress(int code) {
        if (phase == Phase.LORE_SLIDES) {
            if (code == KeyEvent.VK_ENTER || code == KeyEvent.VK_SPACE || code == KeyEvent.VK_RIGHT) {
                advanceLore();
            }
        } else if (phase == Phase.HERO_SETUP) {
            if (code == KeyEvent.VK_BACK_SPACE && username.length() > 0) {
                username.deleteCharAt(username.length() - 1);
                SoundManager.play(SoundManager.Sound.UI_CLICK);
            } else if (code == KeyEvent.VK_LEFT || code == KeyEvent.VK_UP) {
                selectedClassIdx = (selectedClassIdx + PlayerClass.values().length - 1) % PlayerClass.values().length;
                SoundManager.play(SoundManager.Sound.UI_CLICK);
            } else if (code == KeyEvent.VK_RIGHT || code == KeyEvent.VK_DOWN) {
                selectedClassIdx = (selectedClassIdx + 1) % PlayerClass.values().length;
                SoundManager.play(SoundManager.Sound.UI_CLICK);
            } else if (code == KeyEvent.VK_ENTER) {
                enterKingHail();
            }
        } else if (phase == Phase.KING_HAIL) {
            if (code == KeyEvent.VK_ENTER || code == KeyEvent.VK_SPACE) {
                if (typeChars < getKingSpeech().length()) {
                    typeChars = getKingSpeech().length();
                } else {
                    heroMarching = true;
                }
            }
        }
        repaint();
    }

    private void handleMouseClick(int mx, int my) {
        int w = getWidth();
        int h = getHeight();

        if (getSkipRect(w).contains(mx, my)) {
            SoundManager.play(SoundManager.Sound.UI_CLICK);
            if (phase == Phase.LORE_SLIDES) {
                phase = Phase.HERO_SETUP;
                typeChars = 0;
                slideTime = 0;
            } else {
                launchGame();
            }
            return;
        }

        if (phase == Phase.LORE_SLIDES) {
            advanceLore();
        } else if (phase == Phase.HERO_SETUP) {
            int cardW = Math.min(220, (w - 140) / 5);
            int gap = 14;
            int totalW = cardW * 5 + gap * 4;
            int startX = (w - totalW) / 2;
            int cardY = 232;
            for (int i = 0; i < 5; i++) {
                Rectangle r = new Rectangle(startX + i * (cardW + gap), cardY, cardW, 250);
                if (r.contains(mx, my)) {
                    selectedClassIdx = i;
                    SoundManager.play(SoundManager.Sound.UI_CLICK);
                    return;
                }
            }
            if (getNextBtnRect(w, h).contains(mx, my)) {
                enterKingHail();
            }
        } else if (phase == Phase.KING_HAIL) {
            if (typeChars < getKingSpeech().length()) {
                typeChars = getKingSpeech().length();
            } else {
                heroMarching = true;
            }
        }
    }

    private void advanceLore() {
        if (typeChars < LORE_TEXT[loreIndex].length()) {
            typeChars = LORE_TEXT[loreIndex].length();
            return;
        }
        SoundManager.play(SoundManager.Sound.UI_CLICK);
        loreIndex++;
        typeChars = 0;
        slideTime = 0;
        if (loreIndex >= LORE_TEXT.length) {
            phase = Phase.HERO_SETUP;
        }
    }

    private void enterKingHail() {
        SoundManager.play(SoundManager.Sound.PURCHASE);
        phase = Phase.KING_HAIL;
        kingHailTime = 0;
        heroMarching = false;
        marchTimer = 0;
        typeChars = 0;
    }

    private void launchGame() {
        if (launched) return;
        launched = true;
        stopTimer();
        SoundManager.play(SoundManager.Sound.ROOM_CLEAR);
        String name = username.toString().trim();
        if (name.isEmpty()) name = "Vanguard";
        PlayerClass chosen = PlayerClass.values()[selectedClassIdx];
        if (onComplete != null) {
            onComplete.accept(name, chosen);
        }
    }

    private String getKingSpeech() {
        String hero = username.toString().trim();
        if (hero.isEmpty()) hero = "Vanguard";
        PlayerClass pc = PlayerClass.values()[selectedClassIdx];
        return "\"Hail, " + hero + ", proud " + pc.displayName + " of Eldoria! The Abyss grows bolder by the hour. "
                + "March through Oakhaven, brave the Brass Foundry and Scalding Cisterns, breach the Sunlit Courtyard into the Inner Citadel, "
                + "and bring Princess Isolde safely home!\"";
    }

    @Override
    protected void paintComponent(Graphics raw) {
        super.paintComponent(raw);
        Graphics2D g = (Graphics2D) raw.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        g.setPaint(new GradientPaint(0, 0, new Color(0x0d0b16), 0, h, new Color(0x1b1628)));
        g.fillRect(0, 0, w, h);

        if (phase == Phase.LORE_SLIDES) {
            paintLoreSlides(g, w, h);
        } else if (phase == Phase.HERO_SETUP) {
            paintHeroSetup(g, w, h);
        } else {
            paintKingHail(g, w, h);
        }

        // Top-right Skip >> Button
        Rectangle skip = getSkipRect(w);
        g.setColor(new Color(32, 26, 46, 220));
        g.fillRoundRect(skip.x, skip.y, skip.width, skip.height, 8, 8);
        g.setColor(new Color(0xfabc2a));
        g.drawRoundRect(skip.x, skip.y, skip.width, skip.height, 8, 8);
        g.setFont(FONT_CARD);
        String sk = "Skip >>";
        int sw = g.getFontMetrics().stringWidth(sk);
        g.drawString(sk, skip.x + (skip.width - sw) / 2, skip.y + 23);

        g.dispose();
    }

    private void paintLoreSlides(Graphics2D g, int w, int h) {
        int frameW = Math.min(840, w - 120);
        int frameH = Math.max(240, h / 2 - 20);
        int fx = (w - frameW) / 2;
        int fy = 80;

        // Earthquake screen-shake when The Abyssal Seal shatters (Lore Slide 1)
        int shakeX = 0, shakeY = 0;
        if (loreIndex == 1) {
            double quakePulse = Math.max(0.0, Math.sin(animTime * 2.8));
            shakeX = (int) Math.round(Math.sin(animTime * 48.0) * 5.0 * quakePulse);
            shakeY = (int) Math.round(Math.cos(animTime * 42.0) * 4.0 * quakePulse);
        }

        Graphics2D fg = (Graphics2D) g.create();
        fg.translate(shakeX, shakeY);
        fg.setClip(fx, fy, frameW, frameH);

        if (loreIndex == 0) {
            // Slide I: Smooth horizontal parallax pan over sunlit Eldoria hills & castle spires
            fg.setPaint(new GradientPaint(fx, fy, new Color(0x285484), fx, fy + frameH, new Color(0x7cb6e6)));
            fg.fillRect(fx, fy, frameW, frameH);
            fg.setColor(new Color(0xffdf78));
            fg.fillOval(fx + frameW / 2 - 44 + (int) (slideTime * 8), fy + 34, 88, 88);

            // Volumetric diagonal sunbeams
            fg.setColor(new Color(255, 245, 190, 32));
            for (int i = 0; i < 4; i++) {
                int bx = fx + 90 + i * 210;
                fg.fillPolygon(new int[]{bx, bx + 54, bx + 140, bx + 86}, new int[]{fy, fy, fy + frameH, fy + frameH}, 4);
            }

            // Drifting clouds (slow parallax)
            int cOff = (int) (slideTime * 26) % frameW;
            fg.setColor(new Color(245, 248, 255, 190));
            for (int r = -1; r <= 1; r++) {
                int cx = fx + 120 + r * frameW - cOff;
                fg.fillOval(cx, fy + 44, 96, 30);
                fg.fillOval(cx + 340, fy + 64, 118, 34);
            }

            // Distant royal castle silhouette
            int kPan = (int) (slideTime * 14) % frameW;
            fg.setColor(new Color(0x2e3b52));
            int cx = fx + frameW / 2 - (kPan / 4);
            fg.fillRect(cx - 75, fy + frameH - 160, 150, 92);
            fg.fillRect(cx - 95, fy + frameH - 195, 32, 127);
            fg.fillRect(cx + 63, fy + frameH - 195, 32, 127);
            fg.fillPolygon(new int[]{cx - 98, cx - 79, cx - 60}, new int[]{fy + frameH - 195, fy + frameH - 222, fy + frameH - 195}, 3);
            fg.fillPolygon(new int[]{cx + 60, cx + 79, cx + 98}, new int[]{fy + frameH - 195, fy + frameH - 222, fy + frameH - 195}, 3);

            // Sunlit rolling meadow foreground
            int gPan = (int) (slideTime * 36) % frameW;
            fg.setColor(new Color(0x2d5e34));
            for (int r = 0; r <= 1; r++) {
                int hx = fx - gPan + r * frameW;
                fg.fillOval(hx - 40, fy + frameH - 84, frameW / 2 + 80, 90);
                fg.fillOval(hx + frameW / 2 - 40, fy + frameH - 76, frameW / 2 + 80, 90);
            }
            fg.setColor(new Color(0x244a2a));
            fg.fillRect(fx, fy + frameH - 54, frameW, 54);
        } else if (loreIndex == 1) {
            // Slide II: Earthquake shatter + glowing Abyssal fissure + emerging Husk/Stray/Juggernaut silhouettes
            fg.setPaint(new GradientPaint(fx, fy, new Color(0x1b0b18), fx, fy + frameH, new Color(0x3a1826)));
            fg.fillRect(fx, fy, frameW, frameH);

            int midX = fx + frameW / 2;
            Stroke oldS = fg.getStroke();
            // Shattering turquoise Abyssal lightning fissures
            fg.setColor(new Color(0x3ad6f2));
            fg.setStroke(new BasicStroke(4f));
            int jag = (int) Math.round(Math.sin(animTime * 18) * 6);
            fg.drawPolyline(new int[]{midX - 210, midX - 90, midX - 20 + jag, midX + 55, midX + 190},
                    new int[]{fy + frameH - 18, fy + frameH - 115, fy + frameH - 65, fy + frameH - 135, fy + frameH - 18}, 5);
            fg.setColor(new Color(227, 48, 66, 175));
            fg.fillOval(midX - 52, fy + frameH - 110, 104, 80);
            fg.setStroke(oldS);

            // Emerging monster silhouettes: Husk (L), Towering Juggernaut (Center), Hovering Stray (R)
            double rise = Math.min(1.0, slideTime * 0.7);
            int yRise = (int) Math.round((1.0 - rise) * 46);
            fg.setColor(new Color(0x140d18));
            fg.fillRect(midX - 30, fy + 64 + yRise, 60, 88); // Juggernaut silhouette
            fg.fillRect(midX - 42, fy + 76 + yRise, 84, 24); // pauldrons
            fg.setColor(new Color(0xff5240));
            fg.fillRect(midX - 16, fy + 74 + yRise, 32, 5); // visor eye glow
            fg.setColor(new Color(0x181020));
            fg.fillRect(midX - 150, fy + frameH - 102 + yRise, 26, 48); // Husk silhouette
            int hoverY = (int) Math.round(Math.sin(animTime * 5) * 7);
            fg.fillOval(midX + 120, fy + 78 + hoverY + yRise, 30, 32); // Stray silhouette
            fg.setColor(new Color(0xfabc2a));
            fg.fillRect(midX + 130, fy + 90 + hoverY + yRise, 10, 5);
        } else {
            // Slide III: Burning Oakhaven skyline, drifting embers & Abyssal raiders abducting Princess Isolde
            fg.setPaint(new GradientPaint(fx, fy, new Color(0x141020), fx, fy + frameH, new Color(0x3a1c1a)));
            fg.fillRect(fx, fy, frameW, frameH);

            // Burning distant ruins & foundry spire on right
            fg.setColor(new Color(0x211926));
            fg.fillRect(fx + 60, fy + frameH - 110, 90, 90);
            fg.fillPolygon(new int[]{fx + 52, fx + 105, fx + 158}, new int[]{fy + frameH - 110, fy + frameH - 150, fy + frameH - 110}, 3);
            fg.fillRect(fx + frameW - 150, fy + 48, 120, frameH - 48);

            // Animated abduction silhouettes walking across floor
            int abdX = fx + 130 + (int) ((slideTime * 46) % Math.max(120, frameW - 260));
            int bob = (int) Math.round(Math.sin(animTime * 6) * 5);
            // Escort husks + hovering Stray
            fg.setColor(new Color(0x120c14));
            fg.fillRect(abdX - 54, fy + frameH - 72, 24, 52);
            fg.fillRect(abdX + 68, fy + frameH - 72, 24, 52);
            fg.fillOval(abdX + 10, fy + 58 + bob, 26, 28);
            // Floating turquoise cage with Princess Isolde crown glint
            fg.setColor(new Color(0x3ad6f2));
            fg.drawRect(abdX - 8, fy + 94 + bob, 48, 56);
            fg.setColor(new Color(0x6da4f5));
            fg.fillOval(abdX + 4, fy + 108 + bob, 24, 34);
            fg.setColor(new Color(0xfabc2a));
            fg.fillRect(abdX + 8, fy + 100 + bob, 16, 6);
        }

        // Drifting embers/motes inside Lore canvas
        fg.setColor(loreIndex == 0 ? new Color(255, 240, 160, 140) : new Color(255, 130, 40, 185));
        for (double[] pt : embers) {
            int ex = fx + (int) (pt[0] * frameW);
            int ey = fy + (int) (pt[1] * frameH);
            int es = (int) pt[3];
            fg.fillRect(ex, ey, es, es);
        }
        fg.dispose();

        g.setColor(new Color(0xfabc2a));
        g.drawRoundRect(fx, fy, frameW, frameH, 12, 12);

        g.setFont(FONT_HDR);
        String t = LORE_TITLES[loreIndex];
        int tw = g.getFontMetrics().stringWidth(t);
        g.drawString(t, (w - tw) / 2, fy + frameH + 46);

        String full = LORE_TEXT[loreIndex];
        int len = Math.max(0, Math.min(full.length(), (int) typeChars));
        drawWrappedText(g, full.substring(0, len), fx + 24, fy + frameH + 82, frameW - 48, Color.WHITE);

        g.setFont(FONT_SMALL);
        String prompt = "[CLICK or ENTER] Continue Lore Slide (" + (loreIndex + 1) + "/3)";
        int pw = g.getFontMetrics().stringWidth(prompt);
        g.setColor(new Color(0xa8b6cc));
        g.drawString(prompt, (w - pw) / 2, h - 34);
    }

    private void paintHeroSetup(Graphics2D g, int w, int h) {
        // Lively Royal War-Room ambiance (flickering hearth fire, stained-glass moonbeams, embers)
        int flicker = (int) (Math.sin(animTime * 15) * 14);
        g.setColor(new Color(180, 82, 24, 24));
        g.fillOval(30, h / 2 - 120, 260 + flicker, 260);
        g.fillOval(w - 290, h / 2 - 120, 260 - flicker, 260);
        g.setColor(new Color(140, 195, 255, 20));
        g.fillPolygon(new int[]{w / 4, w / 4 + 75, w / 4 + 190, w / 4 + 115}, new int[]{0, 0, h, h}, 4);
        g.fillPolygon(new int[]{w * 3 / 4 - 60, w * 3 / 4 + 15, w * 3 / 4 + 130, w * 3 / 4 + 55}, new int[]{0, 0, h, h}, 4);

        // Gently swaying crimson royal banners at window columns
        int sway = (int) Math.round(Math.sin(animTime * 2.4) * 6);
        g.setColor(new Color(120, 22, 34, 150));
        g.fillPolygon(new int[]{56, 98, 98 + sway, 77 + sway, 56 + sway}, new int[]{42, 42, 210, 232, 210}, 5);
        g.fillPolygon(new int[]{w - 98, w - 56, w - 56 + sway, w - 77 + sway, w - 98 + sway}, new int[]{42, 42, 210, 232, 210}, 5);

        g.setFont(FONT_HDR);
        String title = "ROYAL WAR-TABLE: NAME & CLASS SELECTION";
        int tw = g.getFontMetrics().stringWidth(title);
        g.setColor(new Color(0xfabc2a));
        g.drawString(title, (w - tw) / 2, 60);

        // Username field
        int boxW = 420;
        int boxH = 44;
        int bx = (w - boxW) / 2;
        int by = 112;

        g.setFont(FONT_CARD);
        g.setColor(new Color(0xd0dced));
        String lbl = "Enter Hero Name (Type on Keyboard):";
        int lw = g.getFontMetrics().stringWidth(lbl);
        g.drawString(lbl, (w - lw) / 2, 98);

        g.setColor(new Color(0x191624));
        g.fillRoundRect(bx, by, boxW, boxH, 8, 8);
        g.setColor(new Color(0x3ad6f2));
        g.drawRoundRect(bx, by, boxW, boxH, 8, 8);

        g.setFont(FONT_SUB);
        String caret = ((int) (animTime * 3) % 2 == 0) ? "|" : "";
        String uText = username.toString() + caret;
        g.setColor(Color.WHITE);
        g.drawString(uText, bx + 16, by + 29);

        // 5 Playable Class Cards
        g.setFont(FONT_CARD);
        String chooseLbl = "Select Your Class ([LEFT/RIGHT] or Click Card):";
        int clw = g.getFontMetrics().stringWidth(chooseLbl);
        g.setColor(new Color(0xd0dced));
        g.drawString(chooseLbl, (w - clw) / 2, 206);

        PlayerClass[] classes = PlayerClass.values();
        int cardW = Math.min(220, (w - 140) / 5);
        int gap = 14;
        int totalW = cardW * 5 + gap * 4;
        int startX = (w - totalW) / 2;
        int cardY = 232;
        int cardH = 250;

        for (int i = 0; i < classes.length; i++) {
            PlayerClass pc = classes[i];
            int cx = startX + i * (cardW + gap);
            boolean sel = (i == selectedClassIdx);

            g.setColor(sel ? new Color(0x2a243d) : new Color(0x161422));
            g.fillRoundRect(cx, cardY, cardW, cardH, 10, 10);
            g.setColor(sel ? pc.accentColor : new Color(0x3d445c));
            g.setStroke(new BasicStroke(sel ? 2.5f : 1.2f));
            g.drawRoundRect(cx, cardY, cardW, cardH, 10, 10);
            g.setStroke(new BasicStroke(1f));

            // Class Crest Circle
            g.setColor(pc.accentColor);
            g.fillOval(cx + cardW / 2 - 18, cardY + 14, 36, 36);
            g.setFont(FONT_CARD);
            g.setColor(Color.BLACK);
            String initial = pc.displayName.substring(0, 1);
            int iw = g.getFontMetrics().stringWidth(initial);
            g.drawString(initial, cx + cardW / 2 - iw / 2, cardY + 38);

            g.setFont(FONT_CARD);
            g.setColor(sel ? pc.accentColor : Color.WHITE);
            int nw = g.getFontMetrics().stringWidth(pc.displayName);
            g.drawString(pc.displayName, cx + (cardW - nw) / 2, cardY + 72);

            g.setFont(FONT_SMALL);
            g.setColor(new Color(0xa8b6cc));
            int ttw = g.getFontMetrics().stringWidth(pc.title);
            g.drawString(pc.title, cx + (cardW - ttw) / 2, cardY + 90);

            g.setColor(Color.WHITE);
            g.drawString("HP: " + pc.maxHp + "   SPD: " + (int) pc.moveSpeed, cx + 12, cardY + 114);
            String thirdLine = "MP: " + pc.maxMana + "  |  "
                    + (pc.dashRechargeTime < 0.8 ? "Fast Dash" : "Std Dash");
            g.drawString(thirdLine, cx + 12, cardY + 132);

            drawWrappedText(g, pc.loadoutText, cx + 12, cardY + 154, cardW - 24, new Color(0xfabc2a));
            drawWrappedText(g, pc.perkText, cx + 12, cardY + 202, cardW - 24, new Color(0x96f2ff));
        }

        Rectangle nextBtn = getNextBtnRect(w, h);
        g.setColor(new Color(0x4a2f12));
        g.fillRoundRect(nextBtn.x, nextBtn.y, nextBtn.width, nextBtn.height, 8, 8);
        g.setColor(new Color(0xfabc2a));
        g.drawRoundRect(nextBtn.x, nextBtn.y, nextBtn.width, nextBtn.height, 8, 8);
        g.setFont(FONT_CARD);
        String btnTxt = "MEET KING ALDRIC  [ENTER]";
        int btw = g.getFontMetrics().stringWidth(btnTxt);
        g.drawString(btnTxt, nextBtn.x + (nextBtn.width - btw) / 2, nextBtn.y + 28);
    }

    private void paintKingHail(Graphics2D g, int w, int h) {
        int stageW = Math.min(860, w - 120);
        int stageH = Math.max(250, h / 2 - 10);
        int sx = (w - stageW) / 2;
        int sy = 74;

        Graphics2D sg = (Graphics2D) g.create();
        sg.setClip(sx, sy, stageW, stageH);

        // Lively Animated Royal Throne Room
        sg.setPaint(new GradientPaint(sx, sy, new Color(0x1c1524), sx, sy + stageH, new Color(0x281e30)));
        sg.fillRect(sx, sy, stageW, stageH);

        // Stained-glass royal windows & diagonal moonbeams
        for (int wx = sx + 120; wx < sx + stageW - 120; wx += 190) {
            sg.setColor(new Color(0x3a64a8));
            sg.fillArc(wx, sy + 20, 56, 56, 0, 180);
            sg.fillRect(wx, sy + 48, 56, 74);
            sg.setColor(new Color(145, 200, 255, 28));
            sg.fillPolygon(new int[]{wx, wx + 56, wx + 130, wx + 55},
                    new int[]{sy + 80, sy + 80, sy + stageH, sy + stageH}, 4);
        }

        // Swaying Royal Crimson Banners
        int sway = (int) Math.round(Math.sin(animTime * 2.8) * 5);
        sg.setColor(new Color(0x8c1828));
        sg.fillPolygon(new int[]{sx + 66, sx + 96, sx + 96 + sway, sx + 81 + sway, sx + 66 + sway},
                new int[]{sy + 26, sy + 26, sy + 132, sy + 146, sy + 132}, 5);
        sg.fillPolygon(new int[]{sx + stageW - 96, sx + stageW - 66, sx + stageW - 66 + sway, sx + stageW - 81 + sway, sx + stageW - 96 + sway},
                new int[]{sy + 26, sy + 26, sy + 132, sy + 146, sy + 132}, 5);

        // Flickering Warm Hearth Fireplace on left wall
        int hx = sx + 22;
        int hy = sy + stageH - 118;
        sg.setColor(new Color(0x3b3d4f));
        sg.fillRect(hx, hy, 56, 66);
        sg.setColor(new Color(0x16121a));
        sg.fillArc(hx + 10, hy + 20, 36, 50, 0, 180);
        sg.fillRect(hx + 10, hy + 42, 36, 24);
        int fl = (int) (Math.sin(animTime * 16) * 4);
        sg.setColor(new Color(255, 130, 30, 210));
        sg.fillOval(hx + 14, hy + 36 - Math.max(0, fl), 28, 28);
        sg.setColor(new Color(255, 224, 90));
        sg.fillOval(hx + 20, hy + 44, 16, 18);

        // Right-side Exit Gate glowing sunlit archway (for hero walk-off!)
        sg.setColor(new Color(255, 232, 130, heroMarching ? 90 : 45));
        sg.fillRect(sx + stageW - 64, sy + stageH - 134, 52, 80);

        // Crimson Carpet Floor
        sg.setColor(new Color(0x781422));
        sg.fillRect(sx + 8, sy + stageH - 54, stageW - 16, 48);

        // King Aldric stepping forward & raising royal blade to hail the hero
        double kingStepT = Math.min(1.0, kingHailTime / 0.70);
        int kx = sx + stageW / 2 + 54 - (int) Math.round(kingStepT * 26);
        int ky = sy + stageH - 134;
        sg.setColor(new Color(0x966e1a));
        sg.fillRect(kx + 18, ky - 24, 62, 88); // throne dais behind King
        sg.setColor(new Color(0xc72838));
        sg.fillRect(kx, ky + 12, 40, 56); // royal crimson cloak
        sg.setColor(new Color(0xf0ccb0));
        sg.fillOval(kx + 7, ky - 14, 26, 26);
        sg.setColor(Color.WHITE);
        sg.fillPolygon(new int[]{kx + 8, kx + 32, kx + 20}, new int[]{ky + 6, ky + 6, ky + 24}, 3);
        sg.setColor(new Color(0xfabc2a));
        Polygon crown = new Polygon(
                new int[]{kx + 6, kx + 10, kx + 15, kx + 20, kx + 25, kx + 30, kx + 34, kx + 34, kx + 6},
                new int[]{ky - 12, ky - 26, ky - 16, ky - 28, ky - 16, ky - 26, ky - 12, ky - 8, ky - 8}, 9);
        sg.fillPolygon(crown);
        // King Aldric raised salute blade!
        double bladeLift = Math.min(1.0, kingHailTime / 0.85);
        int bx1 = kx - 10;
        int by1 = ky + 24 - (int) Math.round(bladeLift * 28);
        sg.setColor(new Color(0xfabc2a));
        sg.fillRect(kx - 12, ky + 22, 16, 6);
        sg.setStroke(new BasicStroke(4f));
        sg.setColor(new Color(0xdce6f2));
        sg.drawLine(bx1, ky + 24, bx1 - 12, by1 - 24);
        sg.setStroke(new BasicStroke(1f));

        // Chosen Hero stepping forward, drawing weapon, and marching out on confirmation
        PlayerClass chosen = PlayerClass.values()[selectedClassIdx];
        double approachT = Math.min(1.0, kingHailTime / 0.85);
        int baseHeroX = sx + 130 + (int) Math.round(approachT * (stageW / 2 - 210));
        int marchExtraX = heroMarching ? (int) Math.round((marchTimer / 0.85) * (stageW / 2 + 120)) : 0;
        int heroX = baseHeroX + marchExtraX;
        int heroY = sy + stageH - 116;

        if (sprites != null) {
            sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            BufferedImage[] hFrames = sprites.sprite(chosen == PlayerClass.ROGUE ? "hero_rogue" : "hero");
            boolean walking = (approachT < 1.0) || heroMarching;
            int fIdx = walking ? (((int) (animTime * 10)) % 6) : 6;
            sg.drawImage(hFrames[Math.min(fIdx, hFrames.length - 1)], heroX, heroY, 64, 64, null);

            List<Weapon> startW = chosen.createStartingWeapons();
            if (!startW.isEmpty()) {
                Weapon drawW = startW.get(0);
                BufferedImage[] wFrames = sprites.sprite("weapons");
                int wIdx = Math.min(wFrames.length - 1, drawW.getId());
                double drawProg = Math.min(1.0, Math.max(0.0, (kingHailTime - 0.55) / 0.4));
                if (drawProg > 0.05) {
                    AffineTransform oldTx = sg.getTransform();
                    sg.translate(heroX + 38, heroY + 34);
                    sg.rotate(-0.6 + drawProg * 0.45);
                    sg.drawImage(wFrames[wIdx], 0, -28, 48, 48, null);
                    sg.setTransform(oldTx);
                }
            }
        } else {
            sg.setColor(chosen.accentColor);
            sg.fillRect(heroX + 16, heroY + 18, 30, 42);
            sg.setColor(Color.WHITE);
            sg.fillOval(heroX + 20, heroY + 2, 22, 22);
        }

        // Drifting golden hearth motes inside throne room
        sg.setColor(new Color(255, 220, 120, 145));
        for (double[] pt : embers) {
            int ex = sx + (int) (pt[0] * stageW);
            int ey = sy + (int) (pt[1] * stageH);
            int es = (int) pt[3];
            sg.fillRect(ex, ey, es, es);
        }

        sg.dispose();

        g.setColor(new Color(0xfabc2a));
        g.drawRoundRect(sx, sy, stageW, stageH, 12, 12);

        // Typewriter Dialogue Box below throne
        int dbY = sy + stageH + 22;
        int dbH = h - dbY - 38;
        g.setColor(new Color(0x161422));
        g.fillRoundRect(sx, dbY, stageW, dbH, 10, 10);
        g.setColor(new Color(0xfabc2a));
        g.drawRoundRect(sx, dbY, stageW, dbH, 10, 10);

        g.setFont(FONT_SUB);
        g.drawString("KING ALDRIC OF ELDORIA", sx + 22, dbY + 32);

        String speech = getKingSpeech();
        int len = Math.max(0, Math.min(speech.length(), (int) typeChars));
        g.setFont(FONT_BODY);
        drawWrappedText(g, speech.substring(0, len), sx + 22, dbY + 66, stageW - 44, Color.WHITE);

        g.setFont(FONT_SMALL);
        String hint = heroMarching ? "Deploying to Royal Training Grounds..." : "[ENTER or CLICK] March to Royal Training Grounds (Stage 0)";
        int hw = g.getFontMetrics().stringWidth(hint);
        g.setColor(new Color(0x3ad6f2));
        g.drawString(hint, (w - hw) / 2, h - 14);
    }

    private void drawWrappedText(Graphics2D g, String text, int x, int y, int maxW, Color color) {
        g.setColor(color);
        var fm = g.getFontMetrics();
        int lineH = fm.getHeight();
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        int cy = y;
        for (String word : words) {
            String test = (line.length() == 0) ? word : line + " " + word;
            if (fm.stringWidth(test) > maxW && line.length() > 0) {
                g.drawString(line.toString(), x, cy);
                line = new StringBuilder(word);
                cy += lineH;
            } else {
                line = new StringBuilder(test);
            }
        }
        if (line.length() > 0) {
            g.drawString(line.toString(), x, cy);
        }
    }
}
