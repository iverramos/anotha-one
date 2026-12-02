package ui;

import audio.SoundManager;
import rendering.FontManager;
import rendering.SpriteManager;
import utilities.Constants;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

/**
 * Animated 60 FPS Swing loading screen driven by a Timer + SwingWorker initialization task.
 * Displays an ornate progress bar, drifting ember particles, and rotating Eldoria & Abyss lore tips.
 */
public final class LoadingScreenPanel extends JPanel {
    private static final String[] LORE_TIPS = {
            "Lore: Beneath the sun-lit plains of Eldoria lie the ancient seals of The Abyss.",
            "Tip: Toss gold coins [C or Middle Click] and shoot them to ricochet critical beams onto foes!",
            "Tip: Press [F] with a Melee weapon in Slot 1 to kinetic-parry incoming blasts back!",
            "Lore: King Aldric offers the Kingdom's finest relics to whoever rescues Princess Isolde.",
            "Tip: Merchants await at Stage 3-3 (Oakhaven), Stage 5-3 (Foundry), and Stage 7-3 (Courtyard)."
    };

    private static final class Ember {
        double x, y, vx, vy, size, alpha;
    }

    private static final Font FONT_TITLE  = FontManager.bold(44f);
    private static final Font FONT_SUB    = FontManager.bold(16f);
    private static final Font FONT_STATUS = FontManager.bold(15f);
    private static final Font FONT_TIP    = FontManager.regular(15f);

    private final List<Ember> embers = new ArrayList<>();
    private final Random rng = new Random();
    private Timer animTimer;
    private volatile double targetProgress = 0.05;
    private double displayProgress = 0.0;
    private volatile String statusText = "Waking the Forges of Eldoria...";
    private volatile SpriteManager loadedSprites;
    private int tipIndex = 0;
    private double tipTimer = 0;
    private double animTime = 0;
    private boolean finished = false;
    private Consumer<SpriteManager> onFinished;
    private final JProgressBar swingProgressBar;
    private final JLabel swingStatusLabel;

    public LoadingScreenPanel() {
        setPreferredSize(new Dimension(Constants.WINDOW_W, Constants.WINDOW_H));
        setBackground(new Color(0x0c0a14));
        setLayout(new BorderLayout());

        // Real Java Swing JProgressBar + JLabel footer synced with SwingWorker progress
        JPanel footer = new JPanel(new BorderLayout(0, 6));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(0, 180, 26, 180));

        swingStatusLabel = new JLabel(statusText, SwingConstants.CENTER);
        swingStatusLabel.setForeground(new Color(0xf2c94c));
        swingStatusLabel.setFont(FONT_STATUS);

        swingProgressBar = new JProgressBar(0, 100);
        swingProgressBar.setValue(5);
        swingProgressBar.setStringPainted(true);
        swingProgressBar.setForeground(new Color(0xd99b26));
        swingProgressBar.setBackground(new Color(0x1b1626));
        swingProgressBar.setBorder(BorderFactory.createLineBorder(new Color(0xf2c94c), 1));
        swingProgressBar.setPreferredSize(new Dimension(520, 22));

        footer.add(swingStatusLabel, BorderLayout.NORTH);
        footer.add(swingProgressBar, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);

        for (int i = 0; i < 48; i++) {
            embers.add(spawnEmber(true));
        }
    }

    private Ember spawnEmber(boolean randomY) {
        Ember e = new Ember();
        e.x = rng.nextDouble();
        e.y = randomY ? rng.nextDouble() : 1.04;
        e.vx = (rng.nextDouble() - 0.5) * 0.04;
        e.vy = -0.05 - rng.nextDouble() * 0.11;
        e.size = 2 + rng.nextInt(4);
        e.alpha = 0.4 + rng.nextDouble() * 0.55;
        return e;
    }

    public void startLoading(Consumer<SpriteManager> callback) {
        this.onFinished = callback;
        animTimer = new Timer(16, e -> tickAnimation());
        animTimer.start();

        SwingWorker<SpriteManager, Integer> worker = new SwingWorker<>() {
            @Override
            protected SpriteManager doInBackground() throws Exception {
                statusText = "Inscribing Cardo Royal Chronicles...";
                FontManager.bold(16f);
                publish(28);
                Thread.sleep(220);

                statusText = "Forging 32x32 Pixel Sprites & Architecture...";
                SpriteManager sm = new SpriteManager(Path.of(Constants.ASSET_DIR));
                publish(68);
                Thread.sleep(220);

                statusText = "Tuning Lutes & Abyssal War Drums...";
                SoundManager.init();
                publish(100);
                Thread.sleep(260);
                return sm;
            }

            @Override
            protected void process(List<Integer> chunks) {
                if (!chunks.isEmpty()) {
                    targetProgress = chunks.get(chunks.size() - 1) / 100.0;
                }
            }

            @Override
            protected void done() {
                try {
                    loadedSprites = get();
                    targetProgress = 1.0;
                    statusText = "Ready to Descend!";
                } catch (Exception ex) {
                    statusText = "Load Error: " + ex.getMessage();
                }
            }
        };
        worker.execute();
    }

    private void tickAnimation() {
        double dt = 0.016;
        animTime += dt;
        tipTimer += dt;
        if (tipTimer >= 2.4) {
            tipTimer = 0;
            tipIndex = (tipIndex + 1) % LORE_TIPS.length;
        }

        if (displayProgress < targetProgress) {
            displayProgress = Math.min(targetProgress, displayProgress + dt * 1.35);
        }
        int pct = Math.max(0, Math.min(100, (int) Math.round(displayProgress * 100.0)));
        swingProgressBar.setValue(pct);
        swingProgressBar.setString("Loading Eldoria... " + pct + "%");
        swingStatusLabel.setText(statusText);

        for (int i = 0; i < embers.size(); i++) {
            Ember em = embers.get(i);
            em.x += em.vx * dt;
            em.y += em.vy * dt;
            if (em.y < -0.05) {
                embers.set(i, spawnEmber(false));
            }
        }

        if (!finished && loadedSprites != null && displayProgress >= 0.995) {
            finished = true;
            animTimer.stop();
            if (onFinished != null) {
                onFinished.accept(loadedSprites);
            }
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics raw) {
        super.paintComponent(raw);
        Graphics2D g = (Graphics2D) raw.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        g.setPaint(new GradientPaint(0, 0, new Color(0x0c0a14), 0, h, new Color(0x1f1422)));
        g.fillRect(0, 0, w, h);

        // Distant Eldoria Citadel skyline silhouette along lower backdrop
        g.setColor(new Color(0x141020));
        int skyY = h - 76;
        g.fillRect(0, skyY + 26, w, 50);
        for (int tx = 36; tx < w - 36; tx += 112) {
            int th = 28 + ((tx * 17) % 34);
            g.fillRect(tx, skyY + 26 - th, 26, th);
            g.fillPolygon(new int[]{tx - 4, tx + 13, tx + 30},
                    new int[]{skyY + 26 - th, skyY + 6 - th, skyY + 26 - th}, 3);
        }

        // Crisp dark-gothic corner flourishes
        GothicUI.drawBeveledPanel(g, 18, 18, w - 36, h - 36, new Color(0, 0, 0, 0), new Color(0x523c1b), true);

        // Drifting Ember Particles
        for (Ember em : embers) {
            int ex = (int) (em.x * w);
            int ey = (int) (em.y * h);
            int alpha = Math.max(0, Math.min(255, (int) (em.alpha * 255)));
            g.setColor(new Color(250, 165, 45, alpha));
            g.fillOval(ex, ey, (int) em.size, (int) em.size);
        }

        // Eldoria Emblem & Title
        g.setFont(FONT_TITLE);
        String title = "ELDORIA & THE ABYSS";
        int tw = g.getFontMetrics().stringWidth(title);
        g.setColor(Color.BLACK);
        g.drawString(title, (w - tw) / 2 + 3, h / 2 - 76 + 3);
        g.setColor(new Color(0xfabc2a));
        g.drawString(title, (w - tw) / 2, h / 2 - 76);

        g.setFont(FONT_SUB);
        String sub = "A DUNGREED & ULTRAKILL INSPIRED DESCENT";
        int sw = g.getFontMetrics().stringWidth(sub);
        g.setColor(new Color(0x3ad6f2));
        g.drawString(sub, (w - sw) / 2, h / 2 - 44);

        // Custom-Painted Progress Bar
        int barW = Math.min(620, w - 120);
        int barH = 26;
        int barX = (w - barW) / 2;
        int barY = h / 2 + 8;

        g.setColor(new Color(0x191624));
        g.fillRoundRect(barX, barY, barW, barH, 8, 8);
        int fillW = (int) Math.round((barW - 6) * Math.max(0.0, Math.min(1.0, displayProgress)));
        if (fillW > 0) {
            g.setPaint(new GradientPaint(barX, barY, new Color(0xc74224), barX + fillW, barY, new Color(0xfabc2a)));
            g.fillRoundRect(barX + 3, barY + 3, fillW, barH - 6, 6, 6);
        }
        g.setColor(new Color(0xfabc2a));
        g.drawRoundRect(barX, barY, barW, barH, 8, 8);

        g.setFont(FONT_STATUS);
        int pct = (int) Math.round(displayProgress * 100);
        String pctStr = statusText + "  (" + pct + "%)";
        int pw = g.getFontMetrics().stringWidth(pctStr);
        g.setColor(Color.WHITE);
        g.drawString(pctStr, (w - pw) / 2, barY + 52);

        // Rotating Lore Tip Box
        g.setFont(FONT_TIP);
        String tip = LORE_TIPS[tipIndex];
        int ltw = g.getFontMetrics().stringWidth(tip);
        g.setColor(new Color(0xd0dced));
        g.drawString(tip, (w - ltw) / 2, h - 48);

        g.dispose();
    }
}
