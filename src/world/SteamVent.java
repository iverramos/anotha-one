package world;

import combat.DamageNumber;
import entities.Particle;
import entities.Player;
import audio.SoundManager;
import rendering.SpriteManager;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.util.List;

/**
 * Stage 5 (Brass Foundry) & Stage 8 Library Trap Steam Vents attached to pipe joints & vents:
 * - DAMAGING_RED: Clear pulsing RED warning indicator before erupting with scalding red-orange steam.
 * - SAFE_UPDRAFT: NO red indicator (clean white/silver air-current steam) launching the Hero upward
 *   to reach elevated standable pipes and cross wide Foundry chasms.
 */
public final class SteamVent {
    public enum Kind {
        DAMAGING_RED,
        SAFE_UPDRAFT
    }

    private final Kind kind;
    private final int x;
    private final int y;
    private final int jetHeight;
    private final int jetWidth;
    private double cycleTimer;
    private double damageCooldown;
    private double suppressedTimer;

    private static final double IDLE_END = 1.35;
    private static final double WARN_END = 2.30;
    private static final double CYCLE_TOTAL = 3.30;
    private static final BasicStroke STROKE_2 = new BasicStroke(2f);
    private static final BasicStroke STROKE_2_2 = new BasicStroke(2.2f);
    private final Rectangle jetBoundsCache = new Rectangle();

    public SteamVent(Kind kind, int x, int y, int jetHeight, double phaseOffset) {
        this.kind = kind;
        this.x = x;
        this.y = y;
        this.jetHeight = jetHeight;
        this.jetWidth = (kind == Kind.SAFE_UPDRAFT) ? 38 : 30;
        this.cycleTimer = ((phaseOffset % CYCLE_TOTAL) + CYCLE_TOTAL) % CYCLE_TOTAL;
    }

    public void silenceFor(double sec) {
        if (kind == Kind.DAMAGING_RED) {
            suppressedTimer = Math.max(suppressedTimer, sec);
        }
    }

    public void update(double dt) {
        if (damageCooldown > 0) damageCooldown = Math.max(0, damageCooldown - dt);
        if (suppressedTimer > 0) suppressedTimer = Math.max(0, suppressedTimer - dt);
        cycleTimer += dt;
        if (cycleTimer >= CYCLE_TOTAL) {
            cycleTimer -= CYCLE_TOTAL;
        }
    }

    public boolean isWarning() {
        return suppressedTimer <= 0 && kind == Kind.DAMAGING_RED && cycleTimer >= IDLE_END && cycleTimer < WARN_END;
    }

    public boolean isActiveJet() {
        if (kind == Kind.SAFE_UPDRAFT) return true;
        return suppressedTimer <= 0 && cycleTimer >= WARN_END;
    }

    public Rectangle getJetBounds() {
        jetBoundsCache.setBounds(x - jetWidth / 2, y - jetHeight, jetWidth, jetHeight);
        return jetBoundsCache;
    }

    public void affectPlayer(Player player, SpriteManager sprites, List<Particle> particles, List<DamageNumber> damageNumbers) {
        if (player == null || player.isDead()) return;
        Rectangle jet = getJetBounds();
        if (!player.getBounds().intersects(jet)) return;

        if (kind == Kind.SAFE_UPDRAFT) {
            player.applySteamUpdraft(-540.0);
        } else if (isActiveJet() && damageCooldown <= 0 && !player.isInvulnerable()
                && !utilities.PlaytestCheats.isGodMode()) {
            damageCooldown = 0.65;
            player.takeDamage(15);
            player.inflictScalding(2.0);
            player.setVelocity((player.getCenterX() >= x ? 1 : -1) * 180.0, -290.0);
            SoundManager.play(SoundManager.Sound.STEAM_BURST);
            if (sprites != null && particles != null) {
                particles.add(Particle.createImpact(sprites, player.getCenterX(), player.getCenterY(), Particle.Type.FIRE));
            }
            if (damageNumbers != null) {
                if (player.consumeShieldBlockedPop()) {
                    damageNumbers.add(new DamageNumber(player.getCenterX(), player.getY() - 6, "SHIELDED!", new Color(0xfabc2a), true));
                } else {
                    damageNumbers.add(new DamageNumber(player.getCenterX(), player.getY() - 6, "-15 STEAM!", new Color(0xff4a38), true));
                }
            }
        }
    }

    public void render(Graphics2D g, int camX, int camY, double animTime) {
        int rx = x - camX;
        if (rx < -64 || rx > utilities.Constants.VIEW_W + 64) return;
        int ry = y - camY;
        Stroke oldS = g.getStroke();

        if (kind == Kind.SAFE_UPDRAFT) {
            // NO RED INDICATOR! Clean silver-steel updraft grate & rising clean white steam plume
            g.setColor(new Color(0x52607a));
            g.fillRoundRect(rx - 18, ry - 8, 36, 10, 4, 4);
            g.setColor(new Color(0x181c28));
            g.drawRoundRect(rx - 18, ry - 8, 36, 10, 4, 4);
            g.setColor(new Color(0xb5d6eb));
            g.fillRect(rx - 12, ry - 6, 24, 3);

            // Clean white translucent updraft column + rising wind ribbons
            g.setColor(new Color(235, 248, 255, 42));
            g.fillRect(rx - jetWidth / 2, ry - jetHeight, jetWidth, jetHeight - 6);
            for (int i = 0; i < 6; i++) {
                double p = ((animTime * 1.45 + i * 0.16) % 1.0);
                int py = ry - 14 - (int) (p * (jetHeight - 16));
                int px = rx - 10 + (int) Math.round(Math.sin(animTime * 6.0 + i * 1.7) * 7.0);
                int alpha = (int) (185 * Math.sin(p * Math.PI));
                g.setColor(new Color(245, 252, 255, Math.max(0, Math.min(255, alpha))));
                g.fillOval(px, py - 8, 18, 14);
            }
            // Subtle upward arrow wisps inside clean air stream
            g.setColor(new Color(255, 255, 255, 110));
            g.setStroke(STROKE_2);
            for (int k = 0; k < 2; k++) {
                int ay = ry - 24 - (int) (((animTime * 95 + k * 56) % Math.max(30, jetHeight - 24)));
                g.drawLine(rx - 6, ay + 6, rx, ay);
                g.drawLine(rx + 6, ay + 6, rx, ay);
            }
        } else {
            // DAMAGING_RED: Clear RED warning indicator/glow on pipe joint before eruption
            boolean warning = isWarning();
            boolean erupting = isActiveJet();

            g.setColor(new Color(0x472826));
            g.fillRoundRect(rx - 16, ry - 8, 32, 10, 4, 4);
            g.setColor(warning || erupting ? new Color(0xff2e38) : new Color(0x783232));
            g.drawRoundRect(rx - 16, ry - 8, 32, 10, 4, 4);
            g.setColor(warning || erupting ? new Color(0xff4238) : new Color(0x522020));
            g.fillOval(rx - 6, ry - 11, 12, 7);

            if (warning) {
                double pulse = 0.55 + 0.45 * Math.sin(animTime * 22.0);
                int a = (int) (145 * pulse);
                g.setColor(new Color(255, 42, 42, a));
                g.fillOval(rx - 22, ry - 18, 44, 24);
                g.setColor(new Color(255, 70, 55, (int) (115 * pulse)));
                g.setStroke(STROKE_2_2);
                g.drawRect(rx - jetWidth / 2, ry - jetHeight, jetWidth, jetHeight - 6);
                g.fillRect(rx - 2, ry - jetHeight, 4, jetHeight - 8);
            } else if (erupting) {
                g.setColor(new Color(255, 82, 42, 155));
                g.fillRect(rx - jetWidth / 2 + 2, ry - jetHeight, jetWidth - 4, jetHeight - 6);
                g.setColor(new Color(255, 225, 195, 200));
                g.fillRect(rx - 7, ry - jetHeight + 4, 14, jetHeight - 10);
                for (int i = 0; i < 6; i++) {
                    double p = ((animTime * 3.2 + i * 0.16) % 1.0);
                    int py = ry - 10 - (int) (p * (jetHeight - 10));
                    int px = rx - 11 + (int) Math.round(Math.cos(animTime * 14 + i) * 6);
                    g.setColor(new Color(255, 120, 70, 190));
                    g.fillOval(px, py - 7, 22, 15);
                }
            }
        }
        g.setStroke(oldS);
    }

    public Kind getKind() { return kind; }
    public int getX() { return x; }
    public int getY() { return y; }
    public int getJetHeight() { return jetHeight; }
}
