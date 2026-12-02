import input.InputHandler;
import rendering.Renderer;
import ui.IntroCutscenePanel;
import ui.LoadingScreenPanel;
import ui.SwingPlaytestDialog;
import utilities.Constants;
import utilities.PlaytestCheats;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.event.MenuEvent;
import javax.swing.event.MenuListener;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.event.ActionEvent;

/**
 * Application entry orchestrating CardLayout flow and Java Swing developer/playtesting UI:
 * 1. LoadingScreenPanel (60 FPS Timer + SwingWorker + JProgressBar)
 * 2. IntroCutscenePanel (Story Lore -> Name & 5-Class Setup -> King Aldric Hail)
 * 3. GamePanel (Gameplay + ESC Pause Settings + Java Swing JMenuBar & SwingPlaytestDialog)
 */
public final class Main {
    private static JFrame frame;
    private static JPanel cardRoot;
    private static CardLayout cardLayout;
    private static GamePanel gamePanel;
    private static IntroCutscenePanel introPanel;
    private static Game game;
    private static GameLoop gameLoop;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::createAndShow);
    }

    private static void createAndShow() {
        cardLayout = new CardLayout();
        cardRoot = new JPanel(cardLayout);

        LoadingScreenPanel loadingPanel = new LoadingScreenPanel();
        introPanel = new IntroCutscenePanel();
        InputHandler input = new InputHandler();
        Renderer renderer = new Renderer();
        gamePanel = new GamePanel(renderer, input);

        cardRoot.add(loadingPanel, "LOADING");
        cardRoot.add(introPanel, "INTRO");
        cardRoot.add(gamePanel, "GAME");

        cardRoot.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("F11"), "fullscreen");
        cardRoot.getActionMap().put("fullscreen", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { toggleFullscreen(); }
        });

        frame = new JFrame(Constants.TITLE + " - The Abyssal Covenant");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setJMenuBar(buildSwingMenuBar());
        frame.setContentPane(cardRoot);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        loadingPanel.startLoading(sprites -> {
            introPanel.setSprites(sprites);
            game = new Game(input, sprites, renderer);
            gamePanel.bindGame(game);
            game.setLifecycleCallbacks(
                    () -> SwingUtilities.invokeLater(() -> {
                        if (game != null) game.setForegroundActive(false);
                        cardLayout.show(cardRoot, "INTRO");
                        introPanel.reset(true);
                    }),
                    () -> System.exit(0)
            );

            gameLoop = new GameLoop(game, renderer, gamePanel::repaint);
            gameLoop.start();

            cardLayout.show(cardRoot, "INTRO");
            introPanel.start((heroName, chosenClass) -> {
                game.startNewRun(heroName, chosenClass);
                game.setForegroundActive(true);
                cardLayout.show(cardRoot, "GAME");
                gamePanel.requestFocusInWindow();
            });
        });
    }

    /**
     * Builds the Java Swing JMenuBar owning the Developer / Playtesting Cheats & Codex.
     * Audio/display settings live cleanly inside the ESC Pause Menu (zero duplicate menus).
     */
    private static JMenuBar buildSwingMenuBar() {
        Color barBg = new Color(0x14121d);
        Color barFg = new Color(0xf2c94c);

        JMenuBar bar = new JMenuBar();
        bar.setBackground(barBg);
        bar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0x3a2f4a)));

        // --- Game Menu ---
        JMenu gameMenu = styledMenu("Game", barFg);
        JMenuItem fullscreenItem = new JMenuItem("Toggle Fullscreen (F11)");
        fullscreenItem.addActionListener(e -> { toggleFullscreen(); restoreGameFocus(); });
        JMenuItem titleItem = new JMenuItem("Return to Title Screen");
        titleItem.addActionListener(e -> {
            if (game != null) game.requestReturnToTitle();
        });
        JMenuItem exitItem = new JMenuItem("Exit Game");
        exitItem.addActionListener(e -> {
            int res = JOptionPane.showConfirmDialog(frame,
                    "Exit Dungeons Descent?", "Confirm Exit", JOptionPane.YES_NO_OPTION);
            if (res == JOptionPane.YES_OPTION) System.exit(0);
            restoreGameFocus();
        });
        gameMenu.add(fullscreenItem);
        gameMenu.add(titleItem);
        gameMenu.addSeparator();
        gameMenu.add(exitItem);

        // --- Developer / Cheats Menu (exclusive home of dev cheats & playtesting) ---
        JMenu devMenu = styledMenu("Developer / Cheats", new Color(0x96f2ff));
        JMenuItem openPanelItem = new JMenuItem("Open Playtesting & Cheats Panel (F1)...");
        openPanelItem.addActionListener(e -> openPlaytestDialog(0));

        JCheckBoxMenuItem godModeItem = new JCheckBoxMenuItem("God Mode (Invincibility)");
        godModeItem.addActionListener(e -> {
            PlaytestCheats.setGodMode(godModeItem.isSelected());
            restoreGameFocus();
        });
        JCheckBoxMenuItem infResItem = new JCheckBoxMenuItem("Infinite Mana, Ammo & Zero CD");
        infResItem.addActionListener(e -> {
            PlaytestCheats.setInfiniteResources(infResItem.isSelected());
            restoreGameFocus();
        });
        JCheckBoxMenuItem debugItem = new JCheckBoxMenuItem("Debug Hitboxes & FPS Overlay");
        debugItem.addActionListener(e -> {
            PlaytestCheats.setDebugOverlay(debugItem.isSelected());
            restoreGameFocus();
        });

        JMenuItem goldItem = new JMenuItem("+1,000 Gold");
        goldItem.addActionListener(e -> {
            if (game != null) game.requestGrantGold(1000);
            restoreGameFocus();
        });
        JMenuItem healItem = new JMenuItem("Full HP, MP & Ammo Restore");
        healItem.addActionListener(e -> {
            if (game != null) game.requestFullRestore();
            restoreGameFocus();
        });
        JMenuItem skipRoomItem = new JMenuItem("Skip Current Room");
        skipRoomItem.addActionListener(e -> {
            if (game != null) game.requestSkipRoom();
            restoreGameFocus();
        });
        JMenuItem warpStageItem = new JMenuItem("Warp to Stage...");
        warpStageItem.addActionListener(e -> {
            if (game == null) return;
            String[] stages = {
                    "0 — Royal City of Eldoria", "1 — Kingdom Outskirts", "2 — The Weeping Woods",
                    "3 — Oakhaven Ruins", "4 — Sunken Threshold", "5 — Brass Foundry",
                    "6 — Scalding Cisterns", "7 — Sunlit Courtyard", "8 — Inner Citadel"
            };
            Object choice = JOptionPane.showInputDialog(frame, "Choose destination stage:",
                    "Warp to Stage", JOptionPane.PLAIN_MESSAGE, null, stages, stages[0]);
            if (choice != null) {
                int idx = Integer.parseInt(choice.toString().substring(0, 1));
                game.setForegroundActive(true);
                cardLayout.show(cardRoot, "GAME");
                game.requestWarpToStage(idx);
            }
            restoreGameFocus();
        });
        JMenuItem warpBossItem = new JMenuItem("Jump to Stage Boss...");
        warpBossItem.addActionListener(e -> {
            if (game == null) return;
            String[] bosses = {
                    "1 — Garran (Outskirts)",
                    "2 — Winston (Secret Observatory)",
                    "3 — Mother Veyra (Oakhaven)",
                    "5 — Ordrik (Brass Foundry)",
                    "6 — Nymara (Scalding Cisterns)",
                    "7 — Aureon (Sunlit Courtyard)",
                    "8 — Seraphel (Inner Citadel)"
            };
            Object choice = JOptionPane.showInputDialog(frame, "Choose boss encounter:",
                    "Jump to Boss", JOptionPane.PLAIN_MESSAGE, null, bosses, bosses[0]);
            if (choice != null) {
                int bs = Integer.parseInt(choice.toString().substring(0, 1));
                game.setForegroundActive(true);
                cardLayout.show(cardRoot, "GAME");
                game.requestWarpToBoss(bs);
            }
            restoreGameFocus();
        });

        devMenu.addMenuListener(new MenuListener() {
            @Override public void menuSelected(MenuEvent e) {
                godModeItem.setSelected(PlaytestCheats.isGodMode());
                infResItem.setSelected(PlaytestCheats.isInfiniteResources());
                debugItem.setSelected(PlaytestCheats.isDebugOverlay());
            }
            @Override public void menuDeselected(MenuEvent e) { restoreGameFocus(); }
            @Override public void menuCanceled(MenuEvent e) { restoreGameFocus(); }
        });

        devMenu.add(openPanelItem);
        devMenu.addSeparator();
        devMenu.add(godModeItem);
        devMenu.add(infResItem);
        devMenu.add(debugItem);
        devMenu.addSeparator();
        devMenu.add(goldItem);
        devMenu.add(healItem);
        devMenu.add(skipRoomItem);
        devMenu.add(warpStageItem);
        devMenu.add(warpBossItem);

        // --- Help Menu ---
        JMenu helpMenu = styledMenu("Help", barFg);
        JMenuItem controlsItem = new JMenuItem("Controls & Aethyr Codex...");
        controlsItem.addActionListener(e -> openPlaytestDialog(1));
        JMenuItem aboutItem = new JMenuItem("About Dungeons Descent");
        aboutItem.addActionListener(e -> {
            JOptionPane.showMessageDialog(frame,
                    "Dungeons Descent — The Abyssal Covenant\n" +
                    "2D JRPG-Inspired Action-Roguelike built with Java Swing & Graphics2D.\n" +
                    "5 Playable Classes • 9 Stages • 7 Unique Bosses (including Secret Stage 2 Boss Winston).",
                    "About", JOptionPane.INFORMATION_MESSAGE);
            restoreGameFocus();
        });
        helpMenu.add(controlsItem);
        helpMenu.add(aboutItem);

        bar.add(gameMenu);
        bar.add(devMenu);
        bar.add(helpMenu);
        return bar;
    }

    private static JMenu styledMenu(String title, Color fg) {
        JMenu m = new JMenu(title);
        m.setForeground(fg);
        return m;
    }

    /** Opens the Java Swing Playtesting & Dev Tools JDialog cleanly on the EDT. */
    public static void openPlaytestDialog(int tabIndex) {
        if (GraphicsEnvironment.isHeadless() || frame == null) return;
        SwingPlaytestDialog.Callbacks cb = new SwingPlaytestDialog.Callbacks() {
            @Override public void onGrantGold(int amount) {
                if (game != null) game.requestGrantGold(amount);
            }
            @Override public void onFullRestore() {
                if (game != null) game.requestFullRestore();
            }
            @Override public void onSpawnItem(int catalogIdx) {
                if (game != null) game.requestSpawnItem(catalogIdx);
            }
            @Override public void onSkipRoom() {
                if (game != null) {
                    game.setForegroundActive(true);
                    cardLayout.show(cardRoot, "GAME");
                    game.requestSkipRoom();
                }
            }
            @Override public void onWarpStage(int stageIdx) {
                if (game != null) {
                    game.setForegroundActive(true);
                    cardLayout.show(cardRoot, "GAME");
                    game.requestWarpToStage(stageIdx);
                }
            }
            @Override public void onWarpBoss(int bossStage) {
                if (game != null) {
                    game.setForegroundActive(true);
                    cardLayout.show(cardRoot, "GAME");
                    game.requestWarpToBoss(bossStage);
                }
            }
            @Override public void onStartNewRun(String hero, combat.PlayerClass cls) {
                if (game != null) {
                    game.startNewRun(hero, cls);
                    game.setForegroundActive(true);
                    cardLayout.show(cardRoot, "GAME");
                }
            }
        };
        SwingPlaytestDialog dlg = new SwingPlaytestDialog(frame, tabIndex, cb, Main::restoreGameFocus);
        dlg.setVisible(true);
    }

    private static void restoreGameFocus() {
        if (gamePanel != null && gamePanel.isShowing()) {
            gamePanel.requestFocusInWindow();
        }
    }

    private static void toggleFullscreen() {
        if (frame == null) return;
        GraphicsDevice dev = GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
        boolean goingFull = dev.getFullScreenWindow() != frame;
        if (goingFull) {
            frame.dispose();
            frame.setUndecorated(true);
            dev.setFullScreenWindow(frame);
        } else {
            dev.setFullScreenWindow(null);
            frame.dispose();
            frame.setUndecorated(false);
            frame.setVisible(true);
        }
    }
}
