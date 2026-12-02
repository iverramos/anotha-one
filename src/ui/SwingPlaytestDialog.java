package ui;

import combat.Consumable;
import combat.PlayerClass;
import combat.Weapon;
import utilities.PlaytestCheats;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;

/**
 * Dedicated Java Swing Developer / Playtesting & World Codex dialog.
 * Dev & cheat controls live exclusively in Java Swing (JMenuBar + this JDialog)
 * rather than being repeated in the canvas Settings pause overlay.
 */
public final class SwingPlaytestDialog extends JDialog {
    private static final Color BG_DARK   = new Color(0x14121d);
    private static final Color BG_PANEL  = new Color(0x1c1928);
    private static final Color FG_LIGHT  = new Color(0xf0e8d8);
    private static final Color FG_GOLD   = new Color(0xf2c94c);
    private static final Color FG_CYAN   = new Color(0x96f2ff);
    private static final Color ACCENT_BG = new Color(0x2c2540);

    private static final String[] STAGE_NAMES = {
            "Stage 0 — Royal City of Eldoria",
            "Stage 1 — Kingdom Outskirts",
            "Stage 2 — The Weeping Woods",
            "Stage 3 — Oakhaven Ruins",
            "Stage 4 — Sunken Threshold",
            "Stage 5 — Brass Foundry",
            "Stage 6 — Scalding Cisterns",
            "Stage 7 — Sunlit Courtyard",
            "Stage 8 — Inner Citadel"
    };

    private static final int[] BOSS_STAGES = { 1, 2, 3, 5, 6, 7, 8 };
    private static final String[] BOSS_NAMES = {
            "Stage 1-5: Garran, the Hollow Standard",
            "Stage 2 (Secret): Winston — Guardian of the Observatory",
            "Stage 3-5: Mother Veyra, the Ashen Matriarch",
            "Stage 5-5: Ordrik, the Brass Penitent",
            "Stage 6-5: Nymara, the Drowned Bell",
            "Stage 7-5: Aureon, the Last Radiance",
            "Stage 8-4: Seraphel (2-Phase Final Boss)"
    };

    public interface Callbacks {
        void onGrantGold(int amount);
        void onFullRestore();
        void onSpawnItem(int catalogIdx);
        void onSkipRoom();
        void onWarpStage(int stageIdx);
        void onWarpBoss(int bossStage);
        void onStartNewRun(String heroName, PlayerClass chosenClass);
    }

    private final JLabel statusLabel;

    public SwingPlaytestDialog(JFrame owner,
                               int initialTab,
                               Callbacks callbacks,
                               Runnable onCloseRestoreFocus) {
        super(owner, "Dungeons Descent — Playtesting & Dev Tools", true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(new Dimension(620, 520));
        setResizable(false);
        if (owner != null) setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(10, 10));
        root.setBackground(BG_DARK);
        root.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JLabel header = new JLabel("DEVELOPER PLAYTESTING & WORLD CODEX", SwingConstants.CENTER);
        header.setForeground(FG_CYAN);
        header.setFont(new Font(Font.SERIF, Font.BOLD, 17));
        root.add(header, BorderLayout.NORTH);

        statusLabel = new JLabel("Ready — changes apply immediately to gameplay.", SwingConstants.LEFT);
        statusLabel.setForeground(FG_GOLD);
        statusLabel.setFont(new Font(Font.SANS_SERIF, Font.ITALIC, 12));

        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(BG_PANEL);
        tabs.setForeground(FG_LIGHT);
        tabs.addTab("Cheats & Playtesting", buildCheatsTab(callbacks));
        tabs.addTab("Controls & Aethyr Codex", buildCodexTab());
        tabs.setSelectedIndex(Math.max(0, Math.min(1, initialTab)));
        root.add(tabs, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(10, 0));
        footer.setBackground(BG_DARK);
        footer.add(statusLabel, BorderLayout.CENTER);

        JButton closeBtn = styledButton("Resume Game");
        closeBtn.addActionListener(e -> dispose());
        footer.add(closeBtn, BorderLayout.EAST);
        root.add(footer, BorderLayout.SOUTH);

        setContentPane(root);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosed(java.awt.event.WindowEvent e) {
                if (onCloseRestoreFocus != null) onCloseRestoreFocus.run();
            }
        });
    }

    private JPanel buildCheatsTab(Callbacks cb) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(BG_PANEL);
        p.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(5, 5, 5, 5);
        gc.fill = GridBagConstraints.HORIZONTAL;

        // Row 0: Toggles
        JCheckBox godBox = styledCheckBox("God Mode / Invincibility", PlaytestCheats.isGodMode());
        godBox.addActionListener(e -> {
            PlaytestCheats.setGodMode(godBox.isSelected());
            statusLabel.setText("God Mode: " + (godBox.isSelected() ? "ON" : "OFF"));
        });
        JCheckBox infBox = styledCheckBox("Infinite MP, Ammo & Zero CD", PlaytestCheats.isInfiniteResources());
        infBox.addActionListener(e -> {
            PlaytestCheats.setInfiniteResources(infBox.isSelected());
            statusLabel.setText("Infinite Resources: " + (infBox.isSelected() ? "ON" : "OFF"));
        });
        JCheckBox debugBox = styledCheckBox("Debug Hitboxes & FPS", PlaytestCheats.isDebugOverlay());
        debugBox.addActionListener(e -> {
            PlaytestCheats.setDebugOverlay(debugBox.isSelected());
            statusLabel.setText("Debug Hitboxes & FPS: " + (debugBox.isSelected() ? "ON" : "OFF"));
        });

        gc.gridx = 0; gc.gridy = 0; gc.weightx = 0.5; p.add(godBox, gc);
        gc.gridx = 1; p.add(infBox, gc);
        gc.gridx = 0; gc.gridy = 1; p.add(debugBox, gc);

        // Row 1 right: Damage Multiplier
        JComboBox<PlaytestCheats.DamageMode> dmgBox = new JComboBox<>(PlaytestCheats.DamageMode.values());
        dmgBox.setSelectedItem(PlaytestCheats.getDamageMode());
        dmgBox.setBackground(ACCENT_BG);
        dmgBox.setForeground(FG_LIGHT);
        dmgBox.addActionListener(e -> {
            PlaytestCheats.DamageMode m = (PlaytestCheats.DamageMode) dmgBox.getSelectedItem();
            if (m != null) {
                PlaytestCheats.setDamageMode(m);
                statusLabel.setText("Damage Multiplier: " + m.label);
            }
        });
        gc.gridx = 1; gc.gridy = 1;
        p.add(dmgBox, gc);

        // Row 2: Quick Currency & Restore + Skip Room buttons
        JPanel quickRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        quickRow.setBackground(BG_PANEL);
        JButton goldBtn = styledButton("+1,000 Gold");
        goldBtn.addActionListener(e -> {
            if (cb != null) cb.onGrantGold(1000);
            statusLabel.setText("Queued +1,000 Gold.");
        });
        JButton healBtn = styledButton("Full HP & MP");
        healBtn.addActionListener(e -> {
            if (cb != null) cb.onFullRestore();
            statusLabel.setText("Full HP, MP & Ammo restored.");
        });
        JButton skipBtn = styledButton("Skip Current Room");
        skipBtn.addActionListener(e -> {
            if (cb != null) cb.onSkipRoom();
            dispose();
        });
        quickRow.add(goldBtn);
        quickRow.add(healBtn);
        quickRow.add(skipBtn);
        gc.gridx = 0; gc.gridy = 2; gc.gridwidth = 2;
        p.add(quickRow, gc);

        // Row 3: Spawn Weapon / Consumable
        List<String> catalog = new ArrayList<>();
        for (Weapon w : Weapon.getAllWeapons()) {
            String tag = (w.getType() == Weapon.Type.MELEE) ? "[M] " : (w.usesMana() ? "[MAG] " : "[R] ");
            catalog.add(tag + w.getName());
        }
        for (Consumable c : Consumable.values()) catalog.add("[POT] " + c.displayName);

        JComboBox<String> itemBox = new JComboBox<>(catalog.toArray(new String[0]));
        itemBox.setBackground(ACCENT_BG);
        itemBox.setForeground(FG_LIGHT);
        JButton spawnBtn = styledButton("Spawn Beside Hero");
        spawnBtn.addActionListener(e -> {
            int idx = itemBox.getSelectedIndex();
            if (cb != null && idx >= 0) cb.onSpawnItem(idx);
            statusLabel.setText("Spawned: " + itemBox.getSelectedItem());
        });
        gc.gridwidth = 1; gc.gridy = 3; gc.gridx = 0; gc.weightx = 0.65; p.add(itemBox, gc);
        gc.gridx = 1; gc.weightx = 0.35; p.add(spawnBtn, gc);

        // Row 4: Warp to Stage
        JComboBox<String> stageBox = new JComboBox<>(STAGE_NAMES);
        stageBox.setBackground(ACCENT_BG);
        stageBox.setForeground(FG_LIGHT);
        JButton warpBtn = styledButton("Warp to Stage");
        warpBtn.addActionListener(e -> {
            if (cb != null) cb.onWarpStage(stageBox.getSelectedIndex());
            dispose();
        });
        gc.gridy = 4; gc.gridx = 0; gc.weightx = 0.65; p.add(stageBox, gc);
        gc.gridx = 1; gc.weightx = 0.35; p.add(warpBtn, gc);

        // Row 5: Jump to Boss
        JComboBox<String> bossBox = new JComboBox<>(BOSS_NAMES);
        bossBox.setBackground(ACCENT_BG);
        bossBox.setForeground(FG_LIGHT);
        JButton bossBtn = styledButton("Jump to Boss");
        bossBtn.addActionListener(e -> {
            int idx = bossBox.getSelectedIndex();
            if (cb != null && idx >= 0 && idx < BOSS_STAGES.length) {
                cb.onWarpBoss(BOSS_STAGES[idx]);
                dispose();
            }
        });
        gc.gridy = 5; gc.gridx = 0; gc.weightx = 0.65; p.add(bossBox, gc);
        gc.gridx = 1; gc.weightx = 0.35; p.add(bossBtn, gc);

        // Row 6: Quick New Run / Switch Hero Class
        JPanel heroRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        heroRow.setBackground(BG_PANEL);
        JTextField nameField = new JTextField("Seeker", 10);
        nameField.setBackground(ACCENT_BG);
        nameField.setForeground(FG_LIGHT);
        nameField.setCaretColor(FG_GOLD);
        JComboBox<PlayerClass> clsBox = new JComboBox<>(PlayerClass.values());
        clsBox.setBackground(ACCENT_BG);
        clsBox.setForeground(FG_LIGHT);
        JButton newRunBtn = styledButton("Start New Run (Switch Class)");
        newRunBtn.addActionListener(e -> {
            String hero = nameField.getText().trim();
            if (hero.isEmpty()) hero = "Seeker";
            PlayerClass cls = (PlayerClass) clsBox.getSelectedItem();
            if (cb != null && cls != null) {
                cb.onStartNewRun(hero, cls);
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Game session is not ready yet.", "Notice", JOptionPane.INFORMATION_MESSAGE);
            }
        });
        heroRow.add(styledLabel("Name:"));
        heroRow.add(nameField);
        heroRow.add(clsBox);
        heroRow.add(newRunBtn);
        gc.gridy = 6; gc.gridx = 0; gc.gridwidth = 2;
        p.add(heroRow, gc);

        return p;
    }

    private JPanel buildCodexTab() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(BG_PANEL);
        p.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBackground(BG_DARK);
        area.setForeground(FG_LIGHT);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        area.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        area.setText(
                "=== CONTROLS ===\n" +
                "  A / D (or Left / Right) : Move\n" +
                "  W / Space               : Jump / Double Jump\n" +
                "  Shift / Right-Click     : Dash (invulnerability frames)\n" +
                "  Left-Click              : Primary Attack\n" +
                "  Q / 1-2 / Mouse Wheel   : Swap Melee / Ranged Weapon\n" +
                "  F                       : Kinetic Parry (reflects attacks & staggers bosses)\n" +
                "  R or C / Middle-Click   : Class Signature Ability / Toss Coin\n" +
                "  E                       : Talk / Open Chest / Valve / Inspect Plaque / Portal\n" +
                "  J or L                  : Open Lore Journal (Moon Archive: The Heart Is Alive)\n" +
                "  ESC                     : Game Pause & Audio/Display Settings\n" +
                "  F1                      : Developer Playtest & Cheats (Java Swing)\n" +
                "  F11                     : Toggle Fullscreen\n\n" +
                "=== AETHYR & THE FIRST COVENANT ===\n" +
                "Beneath Eldoria sleeps Aethyr, the living primordial consciousness known as the\n" +
                "Heart Beneath Creation. Follow the road from the Royal City through the Outskirts,\n" +
                "the Weeping Woods (seek the buried Aurelian hatch!), Oakhaven Ruins, the Sunken\n" +
                "Threshold, the Brass Foundry, the Scalding Cisterns, and the Sunlit Courtyard to\n" +
                "break the nine-century Covenant in the Inner Citadel."
        );
        area.setCaretPosition(0);

        JScrollPane sp = new JScrollPane(area);
        sp.setBorder(BorderFactory.createLineBorder(FG_GOLD, 1));
        p.add(sp, BorderLayout.CENTER);
        return p;
    }

    private static JLabel styledLabel(String text) {
        JLabel l = new JLabel(text);
        l.setForeground(FG_LIGHT);
        l.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        return l;
    }

    private static JCheckBox styledCheckBox(String text, boolean selected) {
        JCheckBox cb = new JCheckBox(text, selected);
        cb.setBackground(BG_PANEL);
        cb.setForeground(FG_LIGHT);
        cb.setFocusPainted(false);
        return cb;
    }

    private static JButton styledButton(String text) {
        JButton b = new JButton(text);
        b.setBackground(ACCENT_BG);
        b.setForeground(FG_GOLD);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(FG_GOLD, 1),
                BorderFactory.createEmptyBorder(5, 11, 5, 11)));
        return b;
    }
}
