import input.InputHandler;
import rendering.Renderer;
import ui.IntroCutscenePanel;
import ui.LoadingScreenPanel;
import utilities.Constants;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.CardLayout;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.event.ActionEvent;

/**
 * Application entry orchestrating CardLayout flow:
 * 1. LoadingScreenPanel (60 FPS Timer + SwingWorker)
 * 2. IntroCutscenePanel (Story Lore -> Name & 5-Class Setup -> King Aldric Hail)
 * 3. GamePanel (5-Stage Action Gameplay + PauseMenuOverlay)
 */
public final class Main {
    private static JFrame frame;
    private static JPanel cardRoot;
    private static CardLayout cardLayout;
    private static GamePanel gamePanel;
    private static Game game;
    private static GameLoop gameLoop;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::createAndShow);
    }

    private static void createAndShow() {
        cardLayout = new CardLayout();
        cardRoot = new JPanel(cardLayout);

        LoadingScreenPanel loadingPanel = new LoadingScreenPanel();
        IntroCutscenePanel introPanel = new IntroCutscenePanel();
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

        frame = new JFrame(Constants.TITLE + " - Eldoria & The Abyss");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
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

    private static void toggleFullscreen() {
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
