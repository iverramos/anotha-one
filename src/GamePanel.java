import input.InputHandler;
import rendering.Renderer;
import ui.PauseMenuOverlay;
import ui.PlaytestMenuOverlay;
import utilities.Constants;

import javax.swing.AbstractAction;
import javax.swing.InputMap;
import javax.swing.ActionMap;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.image.BufferedImage;

/**
 * GamePanel renders the back buffer and forwards key/mouse events.
 * Pause menu arrow navigation is wired directly via Swing InputMap / ActionMap
 * (WHEN_IN_FOCUSED_WINDOW) so keyboard focus never drops.
 */
public final class GamePanel extends JPanel {
    private final Renderer renderer;
    private final InputHandler input;
    private Game boundGame;

    public GamePanel(Renderer renderer, InputHandler input) {
        this.renderer = renderer;
        this.input = input;

        setPreferredSize(new Dimension(Constants.WINDOW_W, Constants.WINDOW_H));
        setBackground(Color.BLACK);
        setOpaque(true);
        setDoubleBuffered(false);
        setFocusable(true);
        setFocusTraversalKeysEnabled(false);

        BufferedImage blankCursor = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Cursor customCursor = Toolkit.getDefaultToolkit().createCustomCursor(blankCursor, new Point(0, 0), "blank");
        setCursor(customCursor);

        addKeyListener(input.keyListener);
        addFocusListener(new FocusAdapter() {
            @Override public void focusLost(FocusEvent e) { input.releaseAll(); }
        });

        MouseAdapter ma = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) { updateMouse(e); }
            @Override public void mouseDragged(MouseEvent e) { updateMouse(e); }
            @Override public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                updateMouse(e);
                input.handleMousePress(e.getButton());
            }
            @Override public void mouseReleased(MouseEvent e) {
                updateMouse(e);
                input.handleMouseRelease(e.getButton());
            }
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                input.handleMouseWheel(e.getWheelRotation());
            }
            private void updateMouse(MouseEvent e) {
                Point p = Renderer.screenToUi(e.getX(), e.getY(), getWidth(), getHeight());
                input.updateMousePos(p.x, p.y);
            }
        };

        addMouseListener(ma);
        addMouseMotionListener(ma);
        addMouseWheelListener(ma);
    }

    public void bindGame(Game game) {
        this.boundGame = game;
        installPauseBindings();
    }

    private void installPauseBindings() {
        InputMap im = getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();

        im.put(KeyStroke.getKeyStroke("F1"), "playtest.f1");
        am.put("playtest.f1", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (!isShowing() || boundGame == null) return;
                boundGame.getPauseMenu().close();
                boundGame.getPlaytestMenu().close();
                input.releaseAll();
                javax.swing.SwingUtilities.invokeLater(() -> Main.openPlaytestDialog(0));
            }
        });

        im.put(KeyStroke.getKeyStroke("ESCAPE"), "pause.esc");
        am.put("pause.esc", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (!isShowing() || boundGame == null) return;
                if (boundGame.getPlaytestMenu().isOpen()) {
                    boundGame.getPlaytestMenu().close();
                    input.releaseAll();
                } else if (boundGame.getLoreJournalOverlay().isOpen()) {
                    boundGame.getLoreJournalOverlay().close();
                    input.releaseAll();
                } else if (boundGame.isWeaponShopOpen()) {
                    boundGame.closeWeaponShop();
                } else if (boundGame.isNonCutsceneDialogueOpen()) {
                    boundGame.closeDialogue();
                } else {
                    boundGame.getPauseMenu().toggle();
                    input.releaseAll();
                }
            }
        });

        im.put(KeyStroke.getKeyStroke("L"), "lore.journal");
        am.put("lore.journal", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (!isShowing() || boundGame == null) return;
                if (boundGame.isWeaponShopOpen() || boundGame.isNonCutsceneDialogueOpen()) return;
                boundGame.getPauseMenu().close();
                boundGame.getPlaytestMenu().close();
                boundGame.getLoreJournalOverlay().toggle();
                input.releaseAll();
            }
        });

        im.put(KeyStroke.getKeyStroke("UP"), "pause.up");
        am.put("pause.up", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (!isShowing() || boundGame == null) return;
                PlaytestMenuOverlay pt = boundGame.getPlaytestMenu();
                if (pt.isOpen()) { pt.moveUp(); return; }
                PauseMenuOverlay pm = boundGame.getPauseMenu();
                if (pm.isOpen()) pm.moveUp();
            }
        });

        im.put(KeyStroke.getKeyStroke("DOWN"), "pause.down");
        am.put("pause.down", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (!isShowing() || boundGame == null) return;
                PlaytestMenuOverlay pt = boundGame.getPlaytestMenu();
                if (pt.isOpen()) { pt.moveDown(); return; }
                PauseMenuOverlay pm = boundGame.getPauseMenu();
                if (pm.isOpen()) pm.moveDown();
            }
        });

        im.put(KeyStroke.getKeyStroke("LEFT"), "pause.left");
        am.put("pause.left", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (!isShowing() || boundGame == null) return;
                PlaytestMenuOverlay pt = boundGame.getPlaytestMenu();
                if (pt.isOpen()) { pt.adjustLeft(); return; }
                PauseMenuOverlay pm = boundGame.getPauseMenu();
                if (pm.isOpen()) pm.adjustLeft();
            }
        });

        im.put(KeyStroke.getKeyStroke("RIGHT"), "pause.right");
        am.put("pause.right", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (!isShowing() || boundGame == null) return;
                PlaytestMenuOverlay pt = boundGame.getPlaytestMenu();
                if (pt.isOpen()) { pt.adjustRight(); return; }
                PauseMenuOverlay pm = boundGame.getPauseMenu();
                if (pm.isOpen()) pm.adjustRight();
            }
        });

        im.put(KeyStroke.getKeyStroke("ENTER"), "pause.enter");
        am.put("pause.enter", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (!isShowing() || boundGame == null) return;
                PlaytestMenuOverlay pt = boundGame.getPlaytestMenu();
                if (pt.isOpen()) {
                    pt.confirm(boundGame::requestGrantGold, boundGame::requestFullRestore,
                            boundGame::requestSpawnItem, boundGame::requestSkipRoom,
                            boundGame::requestWarpToStage, boundGame::requestWarpToBoss);
                    input.releaseAll();
                    return;
                }
                PauseMenuOverlay pm = boundGame.getPauseMenu();
                if (pm.isOpen()) {
                    pm.confirm(boundGame::requestSkipRoom, boundGame::requestWarpToStage,
                            () -> { boundGame.getPlaytestMenu().open(); },
                            boundGame::requestReturnToTitle, boundGame::requestQuit);
                    input.releaseAll();
                }
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        renderer.paint((Graphics2D) g, getWidth(), getHeight());
    }
}
