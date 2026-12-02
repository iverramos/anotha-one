package ui;

import audio.SoundManager;
import combat.PlayerClass;
import combat.Weapon;
import rendering.AssetFactory;
import rendering.FontManager;
import rendering.SpriteManager;
import utilities.Constants;
import world.BuildingStructure;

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
            "I. THE NINE-CENTURY COVENANT",
            "II. THE TREMOR BENEATH CREATION",
            "III. THE SEALED PASSAGE"
    };
    private static final String[] LORE_TEXT = {
            "For nine centuries, the Kingdom of Eldoria stood in golden prosperity beneath the blessing of an ancient covenant and clockwork aqueducts.",
            "Three nights ago, the earth trembled. Violet light flickered through the streets as the subterranean seal weakened and machinery awakened.",
            "Princess Isolde vanished near the sealed passage beneath the eastern chapel, descending toward the Inner Citadel to confront the truth."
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
    private BufferedImage cachedGateImg;
    private BufferedImage cachedCityWallImg;
    private BufferedImage cachedColonnadeImg;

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
        this.cachedGateImg = null;
        this.cachedCityWallImg = null;
        this.cachedColonnadeImg = null;
    }

    private BufferedImage bakeStructure(BuildingStructure.Kind kind, int w, int h, int ox, int oy) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D sg = img.createGraphics();
        sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        new BuildingStructure(kind, ox, oy, sprites).render(sg, 0, 0, 0.0);
        sg.dispose();
        return img;
    }

    private void ensureStructureCaches() {
        if (cachedGateImg == null) {
            cachedGateImg = bakeStructure(BuildingStructure.Kind.ELDORIA_GATE_TOWER, 220, 272, 12, 268);
        }
        if (cachedCityWallImg == null) {
            cachedCityWallImg = bakeStructure(BuildingStructure.Kind.CITY_FORTIFICATION_WALL, 240, 240, 8, 236);
        }
        if (cachedColonnadeImg == null) {
            cachedColonnadeImg = bakeStructure(BuildingStructure.Kind.IVY_COLONNADE, 148, 140, 0, 136);
        }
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
                launchGame();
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
                launchGame();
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
        String line5 = config.DialogueRegistry.getFirstText("S0_INTRO_005", hero, pc,
                "I ask you to journey beyond these walls, follow the shattered road, and discover what has become of her.");
        String line6 = config.DialogueRegistry.getFirstText("S0_INTRO_006", hero, pc,
                "May the light of Eldoria guide your steps. And should you find the truth beneath this kingdom... have the courage to see it through.");
        return "\"" + line5 + " " + line6 + "\"";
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
        int frameW = Math.min(860, w - 110);
        int frameH = Math.max(255, h / 2 - 14);
        int fx = (w - frameW) / 2;
        int fy = 74;

        // Earthquake screen-shake when The Abyssal Seal shatters (Lore Slide 1)
        int shakeX = 0, shakeY = 0;
        if (loreIndex == 1) {
            double quakePulse = Math.max(0.0, Math.sin(animTime * 2.8));
            shakeX = (int) Math.round(Math.sin(animTime * 48.0) * 5.0 * quakePulse);
            shakeY = (int) Math.round(Math.cos(animTime * 42.0) * 4.0 * quakePulse);
        }

        ensureStructureCaches();
        Graphics2D fg = (Graphics2D) g.create();
        fg.translate(shakeX, shakeY);
        fg.setClip(fx, fy, frameW, frameH);
        fg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        if (loreIndex == 0) {
            // Slide I: Smooth nearest-neighbor scrolling Eldoria Harbor sky + pixel-art Citadel Gates & Towers
            fg.setPaint(new GradientPaint(fx, fy, new Color(0x285484), fx, fy + frameH, new Color(0x7cb6e6)));
            fg.fillRect(fx, fy, frameW, frameH);
            BufferedImage farBg = AssetFactory.loadImageOrNull("backgrounds/stage0_bg_far.png");
            if (farBg != null) {
                int bgW = farBg.getWidth();
                int pan = (int) (slideTime * 22) % bgW;
                for (int dx = fx - pan; dx < fx + frameW; dx += bgW) {
                    fg.drawImage(farBg, dx, fy, dx + bgW, fy + frameH, 0, 0, bgW, farBg.getHeight(), null);
                }
            }
            // Volumetric golden sunbeams
            fg.setColor(new Color(255, 245, 190, 34));
            for (int i = 0; i < 4; i++) {
                int bx = fx + 80 + i * 215;
                fg.fillPolygon(new int[]{bx, bx + 54, bx + 144, bx + 90}, new int[]{fy, fy, fy + frameH, fy + frameH}, 4);
            }
            // Pixel-art Eldoria Fortification Walls & Citadel Gatehouse on cobbled quay
            int floorY = fy + frameH - 34;
            fg.setColor(new Color(0x272e3b));
            fg.fillRect(fx, floorY, frameW, 34);
            fg.setColor(new Color(0x4b556b));
            fg.fillRect(fx, floorY, frameW, 4);
            fg.drawImage(cachedCityWallImg, fx + 40, floorY - 190, 190, 190, null);
            fg.drawImage(cachedGateImg, fx + frameW / 2 - 110, floorY - 236, 190, 236, null);
            fg.drawImage(cachedCityWallImg, fx + frameW - 230, floorY - 190, 190, 190, null);
            // Royal City Guards & Knight saluting outside the sunlit citadel gates
            if (sprites != null) {
                BufferedImage[] npcs = sprites.sprite("npcs");
                BufferedImage guard = (npcs.length > 3) ? npcs[3] : npcs[0];
                fg.drawImage(guard, fx + frameW / 2 - 148, floorY - 56, 56, 56, null);
                fg.drawImage(guard, fx + frameW / 2 + 96, floorY - 56, -56, 56, null);
                BufferedImage[] knight = sprites.sprite("hero_knight");
                int kf = 10 + (((int) (animTime * 5)) % 6);
                fg.drawImage(knight[Math.min(kf, knight.length - 1)], fx + frameW / 2 - 28, floorY - 58, 58, 58, null);
            }
        } else if (loreIndex == 1) {
            // Slide II: Shattering Abyssal Seal masonry + turquoise lightning rift + emerging pixel-art monsters!
            fg.setPaint(new GradientPaint(fx, fy, new Color(0x160a14), fx, fy + frameH, new Color(0x361422)));
            fg.fillRect(fx, fy, frameW, frameH);
            int midX = fx + frameW / 2;
            int floorY = fy + frameH - 36;

            // Cracked dark dungeon ground blocks split around the Abyssal fissure
            fg.setColor(new Color(0x222738));
            fg.fillRect(fx, floorY, midX - fx - 44, 36);
            fg.fillRect(midX + 44, floorY, fx + frameW - (midX + 44), 36);
            fg.setColor(new Color(0x3ad6f2));
            fg.fillRect(midX - 44, floorY, 88, 36);

            Stroke oldS = fg.getStroke();
            fg.setColor(new Color(0x3ad6f2));
            fg.setStroke(new BasicStroke(4f));
            int jag = (int) Math.round(Math.sin(animTime * 18) * 5);
            fg.drawPolyline(new int[]{midX - 200, midX - 88, midX - 18 + jag, midX + 52, midX + 195},
                    new int[]{floorY + 18, floorY - 82, floorY - 34, floorY - 105, floorY + 18}, 5);
            fg.setColor(new Color(227, 48, 66, 175));
            fg.fillOval(midX - 58, floorY - 86, 116, 86);
            fg.setStroke(oldS);

            double rise = Math.min(1.0, slideTime * 0.75);
            int yRise = (int) Math.round((1.0 - rise) * 44);
            if (sprites != null) {
                BufferedImage[] jugg = sprites.sprite("juggernaut");
                BufferedImage[] husk = sprites.sprite("husk");
                BufferedImage[] stray = sprites.sprite("stray");
                int jf = ((int) (animTime * 4)) % jugg.length;
                int hf = ((int) (animTime * 6)) % husk.length;
                int sf = ((int) (animTime * 7)) % stray.length;
                int hoverY = (int) Math.round(Math.sin(animTime * 5) * 8);
                fg.drawImage(jugg[jf], midX - 60, floorY - 118 + yRise, 120, 120, null);
                fg.drawImage(husk[hf], midX - 175, floorY - 62 + yRise, 64, 64, null);
                fg.drawImage(husk[hf], midX + 175, floorY - 62 + yRise, -64, 64, null);
                fg.drawImage(stray[sf], midX + 115, fy + 64 + hoverY + yRise, -58, 58, null);
                fg.drawImage(stray[sf], midX - 170, fy + 74 - hoverY + yRise, 58, 58, null);
            }
        } else {
            // Slide III: Burning Oakhaven parallax backdrop + pixel-art raiders abducting Princess Isolde in rune cage
            fg.setPaint(new GradientPaint(fx, fy, new Color(0x141020), fx, fy + frameH, new Color(0x3a1c1a)));
            fg.fillRect(fx, fy, frameW, frameH);
            BufferedImage ruinBg = AssetFactory.loadImageOrNull("backgrounds/stage3_bg_far.png");
            if (ruinBg != null) {
                int bgW = ruinBg.getWidth();
                int pan = (int) (slideTime * 28) % bgW;
                for (int dx = fx - pan; dx < fx + frameW; dx += bgW) {
                    fg.drawImage(ruinBg, dx, fy, dx + bgW, fy + frameH, 0, 0, bgW, ruinBg.getHeight(), null);
                }
            }
            int floorY = fy + frameH - 34;
            fg.setColor(new Color(0x211926));
            fg.fillRect(fx, floorY, frameW, 34);
            fg.setColor(new Color(0x4d3c4e));
            fg.fillRect(fx, floorY, frameW, 3);

            int abdX = fx + 150 + (int) ((slideTime * 48) % Math.max(120, frameW - 300));
            int bob = (int) Math.round(Math.sin(animTime * 6) * 5);
            if (sprites != null) {
                BufferedImage[] husk = sprites.sprite("husk");
                BufferedImage[] stray = sprites.sprite("stray");
                BufferedImage[] isolde = sprites.sprite("princess_isolde");
                int hf = ((int) (animTime * 7)) % husk.length;
                int sf = ((int) (animTime * 7)) % stray.length;
                int pf = ((int) (animTime * 4)) % isolde.length;
                fg.drawImage(husk[hf], abdX - 88, floorY - 62, 62, 62, null);
                fg.drawImage(husk[hf], abdX + 68, floorY - 62, 62, 62, null);
                fg.drawImage(stray[sf], abdX - 10, fy + 38 + bob, 56, 56, null);
                fg.drawImage(isolde[pf], abdX - 8, fy + 94 + bob, 58, 58, null);
            }
            // Floating turquoise rune cage around Princess Isolde
            fg.setColor(new Color(58, 214, 242, 165));
            fg.drawRect(abdX - 10, fy + 92 + bob, 62, 62);
            fg.drawRect(abdX - 8, fy + 94 + bob, 58, 58);
            fg.setColor(new Color(58, 214, 242, 42));
            fg.fillRect(abdX - 10, fy + 92 + bob, 62, 62);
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

        GothicUI.drawBeveledPanel(g, fx - 2, fy - 2, frameW + 4, frameH + 4, new Color(0, 0, 0, 0), GothicUI.GOLD_BRIGHT, true);

        g.setFont(FONT_HDR);
        String t = LORE_TITLES[loreIndex];
        int tw = g.getFontMetrics().stringWidth(t);
        g.setColor(Color.BLACK);
        g.drawString(t, (w - tw) / 2 + 2, fy + frameH + 46 + 2);
        g.setColor(new Color(0xfabc2a));
        g.drawString(t, (w - tw) / 2, fy + frameH + 46);

        String full = LORE_TEXT[loreIndex];
        int len = Math.max(0, Math.min(full.length(), (int) typeChars));
        drawWrappedText(g, full.substring(0, len), fx + 24, fy + frameH + 80, frameW - 48, Color.WHITE);

        g.setFont(FONT_SMALL);
        String prompt = "[CLICK or ENTER] Continue Lore Slide (" + (loreIndex + 1) + "/3)";
        int pw = g.getFontMetrics().stringWidth(prompt);
        g.setColor(new Color(0xa8b6cc));
        g.drawString(prompt, (w - pw) / 2, h - 28);
    }

    private void paintHeroSetup(Graphics2D g, int w, int h) {
        ensureStructureCaches();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        // Royal War-Room stone arches, flickering hearth fire, stained-glass moonbeams & embers
        if (cachedColonnadeImg != null) {
            g.drawImage(cachedColonnadeImg, 24, h - 190, 160, 152, null);
            g.drawImage(cachedColonnadeImg, w - 184, h - 190, 160, 152, null);
        }
        int flicker = (int) (Math.sin(animTime * 15) * 14);
        g.setColor(new Color(180, 82, 24, 24));
        g.fillOval(30, h / 2 - 120, 260 + flicker, 260);
        g.fillOval(w - 290, h / 2 - 120, 260 - flicker, 260);
        g.setColor(new Color(140, 195, 255, 20));
        g.fillPolygon(new int[]{w / 4, w / 4 + 75, w / 4 + 190, w / 4 + 115}, new int[]{0, 0, h, h}, 4);
        g.fillPolygon(new int[]{w * 3 / 4 - 60, w * 3 / 4 + 15, w * 3 / 4 + 130, w * 3 / 4 + 55}, new int[]{0, 0, h, h}, 4);

        // Gently swaying royal-blue & crimson banners at window columns
        int sway = (int) Math.round(Math.sin(animTime * 2.4) * 6);
        g.setColor(new Color(38, 102, 220, 165));
        g.fillPolygon(new int[]{56, 98, 98 + sway, 77 + sway, 56 + sway}, new int[]{42, 42, 210, 232, 210}, 5);
        g.setColor(new Color(140, 26, 40, 165));
        g.fillPolygon(new int[]{w - 98, w - 56, w - 56 + sway, w - 77 + sway, w - 98 + sway}, new int[]{42, 42, 210, 232, 210}, 5);

        g.setFont(FONT_HDR);
        String title = "ROYAL WAR-TABLE: NAME & CLASS SELECTION";
        int tw = g.getFontMetrics().stringWidth(title);
        g.setColor(Color.BLACK);
        g.drawString(title, (w - tw) / 2 + 2, 60 + 2);
        g.setColor(new Color(0xfabc2a));
        g.drawString(title, (w - tw) / 2, 60);

        // Username field + framed dark-gothic bust portrait of currently selected class
        int boxW = 390;
        int boxH = 44;
        int bx = (w - boxW) / 2 - 36;
        int by = 112;

        g.setFont(FONT_CARD);
        g.setColor(new Color(0xd0dced));
        String lbl = "Enter Hero Name (Type on Keyboard):";
        g.drawString(lbl, bx, 98);

        g.setColor(new Color(0x191624));
        g.fillRoundRect(bx, by, boxW, boxH, 8, 8);
        g.setColor(new Color(0x3ad6f2));
        g.drawRoundRect(bx, by, boxW, boxH, 8, 8);

        g.setFont(FONT_SUB);
        String caret = ((int) (animTime * 3) % 2 == 0) ? "|" : "";
        String uText = username.toString() + caret;
        g.setColor(Color.WHITE);
        g.drawString(uText, bx + 16, by + 29);

        PlayerClass[] classes = PlayerClass.values();
        PlayerClass selCls = classes[selectedClassIdx];
        if (sprites != null) {
            int pBoxX = bx + boxW + 18;
            int pBoxY = by - 22;
            GothicUI.drawBeveledPanel(g, pBoxX, pBoxY, 72, 72, new Color(0x161422), selCls.accentColor, false);
            BufferedImage bust = AssetFactory.loadPortrait(getPortraitFilename(selCls), sprites, 2 + selCls.ordinal());
            if (bust != null) {
                g.drawImage(bust, pBoxX + 4, pBoxY + 4, 64, 64, null);
            }
        }

        // 5 Playable Class Cards
        g.setFont(FONT_CARD);
        String chooseLbl = "Select Your Class ([LEFT/RIGHT] or Click Card):";
        int clw = g.getFontMetrics().stringWidth(chooseLbl);
        g.setColor(new Color(0xd0dced));
        g.drawString(chooseLbl, (w - clw) / 2, 206);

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

            // Crisp 2x Nearest-Neighbor Animated Class Sprite holding Starting Weapon (Twin Daggers for Rogue!)
            g.setColor(new Color(pc.accentColor.getRed(), pc.accentColor.getGreen(), pc.accentColor.getBlue(), 45));
            g.fillOval(cx + cardW / 2 - 26, cardY + 8, 52, 52);
            g.setColor(pc.accentColor);
            g.drawOval(cx + cardW / 2 - 26, cardY + 8, 52, 52);
            if (sprites != null) {
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                BufferedImage[] cFrames = sprites.sprite(getHeroSheetKey(pc));
                int cf = 10 + (((int) (animTime * 6)) % 6);
                int hx = cx + cardW / 2 - 24;
                int hy = cardY + 8;
                g.drawImage(cFrames[Math.min(cf, cFrames.length - 1)], hx, hy, 48, 48, null);

                List<Weapon> startW = pc.createStartingWeapons();
                BufferedImage[] wFrames = sprites.sprite("weapons");
                if (!startW.isEmpty() && wFrames.length > 0) {
                    int wIdx = Math.min(wFrames.length - 1, startW.get(0).getId());
                    g.drawImage(wFrames[wIdx], hx + 24, hy + 16, 26, 26, null);
                    if (pc == PlayerClass.ROGUE) {
                        BufferedImage[] dag = sprites.sprite("rogue_dagger");
                        if (dag.length > 0) {
                            g.drawImage(dag[0], hx + 20, hy + 20, -24, 24, null);
                        }
                    }
                }
            }

            g.setFont(FONT_CARD);
            g.setColor(sel ? pc.accentColor : Color.WHITE);
            int nw = g.getFontMetrics().stringWidth(pc.displayName);
            g.drawString(pc.displayName, cx + (cardW - nw) / 2, cardY + 74);

            g.setFont(FONT_SMALL);
            g.setColor(new Color(0xa8b6cc));
            int ttw = g.getFontMetrics().stringWidth(pc.title);
            g.drawString(pc.title, cx + (cardW - ttw) / 2, cardY + 92);

            g.setColor(Color.WHITE);
            g.drawString("HP: " + pc.maxHp + "   SPD: " + (int) pc.moveSpeed, cx + 12, cardY + 114);
            String thirdLine = "MP: " + pc.maxMana + "  |  "
                    + (pc.dashRechargeTime < 0.8 ? "Fast Dash" : "Std Dash");
            g.drawString(thirdLine, cx + 12, cardY + 132);

            drawWrappedText(g, pc.loadoutText, cx + 12, cardY + 154, cardW - 24, new Color(0xfabc2a));
            drawWrappedText(g, pc.perkText, cx + 12, cardY + 202, cardW - 24, new Color(0x96f2ff));
        }

        Rectangle nextBtn = getNextBtnRect(w, h);
        GothicUI.drawBeveledPanel(g, nextBtn.x, nextBtn.y, nextBtn.width, nextBtn.height, new Color(0x4a2f12), GothicUI.GOLD_BRIGHT, false);
        g.setFont(FONT_CARD);
        g.setColor(GothicUI.GOLD_HI);
        String btnTxt = "MEET KING ALDRIC  [ENTER]";
        int btw = g.getFontMetrics().stringWidth(btnTxt);
        g.drawString(btnTxt, nextBtn.x + (nextBtn.width - btw) / 2, nextBtn.y + 28);
    }

    private static String getPortraitFilename(PlayerClass pc) {
        if (pc == null) return "portrait_knight.png";
        switch (pc) {
            case MERCENARY: return "portrait_mercenary.png";
            case SCHOLAR:   return "portrait_scholar.png";
            case ROGUE:     return "portrait_rogue.png";
            case RANGER:    return "portrait_ranger.png";
            case KNIGHT:
            default:        return "portrait_knight.png";
        }
    }

    private static String getHeroSheetKey(PlayerClass pc) {
        if (pc == null) return "hero_knight";
        switch (pc) {
            case MERCENARY: return "hero_mercenary";
            case SCHOLAR:   return "hero_scholar";
            case ROGUE:     return "hero_rogue";
            case RANGER:    return "hero_ranger";
            case KNIGHT:
            default:        return "hero_knight";
        }
    }

    private void paintKingHail(Graphics2D g, int w, int h) {
        int stageW = Math.min(860, w - 120);
        int stageH = Math.max(255, h / 2 - 10);
        int sx = (w - stageW) / 2;
        int sy = 70;

        ensureStructureCaches();
        Graphics2D sg = (Graphics2D) g.create();
        sg.setClip(sx, sy, stageW, stageH);
        sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        // Grand Citadel Gatehouse Courtyard & Sky Backdrop
        sg.setPaint(new GradientPaint(sx, sy, new Color(0x21446b), sx, sy + stageH, new Color(0x48769c)));
        sg.fillRect(sx, sy, stageW, stageH);
        BufferedImage farBg = AssetFactory.loadImageOrNull("backgrounds/stage0_bg_far.png");
        if (farBg != null) {
            sg.drawImage(farBg, sx, sy, sx + stageW, sy + stageH, 0, 0, farBg.getWidth(), farBg.getHeight(), null);
        }

        int floorY = sy + stageH - 46;
        // Cached Pixel-Art Fortification Walls + Centered Eldoria Gatehouse
        sg.drawImage(cachedCityWallImg, sx + 20, floorY - 210, 210, 210, null);
        sg.drawImage(cachedCityWallImg, sx + stageW - 230, floorY - 210, 210, 210, null);
        sg.drawImage(cachedGateImg, sx + stageW / 2 - 110, floorY - 248, 220, 248, null);

        // Right-side Exit Gate glowing sunlit archway (for hero walk-off!)
        sg.setColor(new Color(255, 232, 130, heroMarching ? 98 : 48));
        sg.fillRect(sx + stageW - 64, floorY - 96, 52, 96);

        // Flagstone courtyard floor & Royal Crimson-and-Gold Carpet Runner
        sg.setColor(new Color(0x272e3b));
        sg.fillRect(sx, floorY, stageW, 46);
        sg.setColor(new Color(0x781422));
        sg.fillRect(sx + 20, floorY + 2, stageW - 40, 36);
        sg.setColor(new Color(0xfabc2a));
        sg.drawRect(sx + 20, floorY + 2, stageW - 40, 36);

        // Two Royal City Guards standing at attention flanking the Citadel Gates
        if (sprites != null) {
            BufferedImage[] npcs = sprites.sprite("npcs");
            BufferedImage guard = (npcs.length > 3) ? npcs[3] : npcs[0];
            sg.drawImage(guard, sx + 56, floorY - 70, 72, 72, null);
            sg.drawImage(guard, sx + stageW - 72, floorY - 70, -72, 72, null);
        }

        // King Aldric sprite (96x96 nearest-neighbor: steps forward & raises royal greatsword in salute!)
        double kingStepT = Math.min(1.0, kingHailTime / 0.70);
        int kx = sx + stageW / 2 + 78 - (int) Math.round(kingStepT * 26);
        int ky = floorY - 90;
        if (sprites != null) {
            BufferedImage[] kFrames = sprites.sprite("king_aldric");
            int kf = (kingHailTime > 0.35 && kFrames.length > 1) ? 1 : 0;
            sg.drawImage(kFrames[kf], kx + 96, ky, -96, 96, null);
        }

        // Chosen Hero stepping forward, drawing starting weapon (twin daggers for Rogue!), and marching out
        PlayerClass chosen = PlayerClass.values()[selectedClassIdx];
        double approachT = Math.min(1.0, kingHailTime / 0.85);
        int baseHeroX = sx + 150 + (int) Math.round(approachT * (stageW / 2 - 210));
        int marchExtraX = heroMarching ? (int) Math.round((marchTimer / 0.85) * (stageW / 2 + 120)) : 0;
        int heroX = baseHeroX + marchExtraX;
        int heroY = floorY - 68;

        if (sprites != null) {
            BufferedImage[] hFrames = sprites.sprite(getHeroSheetKey(chosen));
            boolean walking = (approachT < 1.0) || heroMarching;
            int fIdx = walking ? (((int) (animTime * 14)) % 10) : (10 + (((int) (animTime * 6)) % 6));
            sg.drawImage(hFrames[Math.min(fIdx, hFrames.length - 1)], heroX, heroY, 72, 72, null);

            List<Weapon> startW = chosen.createStartingWeapons();
            if (!startW.isEmpty()) {
                Weapon drawW = startW.get(0);
                BufferedImage[] wFrames = sprites.sprite("weapons");
                int wIdx = Math.min(wFrames.length - 1, drawW.getId());
                double drawProg = Math.min(1.0, Math.max(0.0, (kingHailTime - 0.55) / 0.4));
                if (drawProg > 0.05) {
                    AffineTransform oldTx = sg.getTransform();
                    sg.translate(heroX + 42, heroY + 38);
                    sg.rotate(-0.6 + drawProg * 0.45);
                    sg.drawImage(wFrames[wIdx], 0, -28, 48, 48, null);
                    sg.setTransform(oldTx);
                    if (chosen == PlayerClass.ROGUE) {
                        BufferedImage[] dag = sprites.sprite("rogue_dagger");
                        if (dag.length > 0) {
                            AffineTransform oldTx2 = sg.getTransform();
                            sg.translate(heroX + 26, heroY + 42);
                            sg.rotate(2.6 - drawProg * 0.35);
                            sg.drawImage(dag[0], 0, -20, 38, 38, null);
                            sg.setTransform(oldTx2);
                        }
                    }
                }
            }
        }

        // Drifting golden embers/motes
        sg.setColor(new Color(255, 220, 120, 145));
        for (double[] pt : embers) {
            int ex = sx + (int) (pt[0] * stageW);
            int ey = sy + (int) (pt[1] * stageH);
            int es = (int) pt[3];
            sg.fillRect(ex, ey, es, es);
        }
        sg.dispose();

        GothicUI.drawBeveledPanel(g, sx - 2, sy - 2, stageW + 4, stageH + 4, new Color(0, 0, 0, 0), GothicUI.GOLD_BRIGHT, true);

        // Translucent Dark-Gothic Speech Box below gate + Overlapping King Aldric Portrait + Bobbing ▼
        int dbY = sy + stageH + 26;
        int dbH = h - dbY - 36;
        GothicUI.drawBeveledPanel(g, sx, dbY, stageW, dbH, new Color(18, 16, 22, 185), GothicUI.GOLD_BRIGHT, true);

        // Speaker Nameplate Badge
        g.setFont(FONT_SUB);
        String speaker = "KING ALDRIC OF ELDORIA";
        int tagW = g.getFontMetrics().stringWidth(speaker) + 28;
        GothicUI.drawBeveledPanel(g, sx + 18, dbY - 14, tagW, 28, new Color(0x231b2f), GothicUI.GOLD_BRIGHT, false);
        g.setColor(GothicUI.GOLD_HI);
        g.drawString(speaker, sx + 32, dbY + 6);

        // Overlapping King Aldric Bust Portrait on right side
        int bustReserve = 178;
        if (sprites != null) {
            BufferedImage kingBust = AssetFactory.loadPortrait("portrait_king_aldric.png", sprites, 0);
            if (kingBust != null) {
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                g.drawImage(kingBust, sx + stageW - 186, dbY + dbH - 184, 184, 184, null);
            }
        }

        String speech = getKingSpeech();
        int len = Math.max(0, Math.min(speech.length(), (int) typeChars));
        g.setFont(FONT_BODY);
        drawWrappedText(g, speech.substring(0, len), sx + 24, dbY + 40, stageW - bustReserve - 36, new Color(0xf0e9dc));

        // Bobbing golden downward advance triangle (▼)
        int triX = sx + stageW - bustReserve - 16;
        int bobTri = (int) Math.round(Math.sin(animTime * 6.0) * 3.0);
        int triY = dbY + dbH - 22 + bobTri;
        g.setColor(GothicUI.GOLD_BRIGHT);
        g.fillPolygon(new int[]{triX - 7, triX + 7, triX}, new int[]{triY, triY, triY + 9}, 3);

        g.setFont(FONT_SMALL);
        String hint = heroMarching ? "Deploying to the Royal City of Eldoria..." : "[ENTER or CLICK] March to Stage 0";
        int hw = g.getFontMetrics().stringWidth(hint);
        g.setColor(new Color(0x3ad6f2));
        g.drawString(hint, (w - hw) / 2, h - 12);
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
