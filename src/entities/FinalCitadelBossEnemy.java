package entities;

import audio.SoundManager;
import combat.Consumable;
import combat.DamageNumber;
import combat.Weapon;
import rendering.Renderer;
import rendering.SpriteManager;
import utilities.Constants;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Stage 8-4 Throne Room 2-Phase Final Boss: "VAELGOR - SOVEREIGN OF THE ABYSS"
 * - Starts seated on the Abyssal Throne (Frame 0) during the live Throne Room intro cutscene.
 * - Phase 1 (> 50% HP): Regal greatsword sweeps, throne-room magic volleys & telegraphed parriable charges.
 * - Phase 2 (<= 50% HP): Triggers live mid-fight camera zoom/roar transition, faster 3-dash combos,
 *   arena-wide telegraphed Abyssal floor/pillar eruptions & dense spiral barrages.
 */
public final class FinalCitadelBossEnemy extends Enemy {
    public static final String BOSS_NAME = "VAELGOR - SOVEREIGN OF THE ABYSS";

    private static final class AbyssPillar {
        final double x;
        double warnTimer;
        double activeTimer;
        boolean struckPlayer;

        AbyssPillar(double x, double warnTimer, double activeTimer) {
            this.x = x;
            this.warnTimer = warnTimer;
            this.activeTimer = activeTimer;
        }
    }

    private final Renderer renderer;
    private boolean seatedInCutscene = true;
    private double stateTimer = 1.6;
    private int attackPattern = 0; // 0: Stalk, 1: Parriable Sword Rush, 2: Throne Leap Slam, 3: Magic Volley, 4: Phase-2 Floor Eruptions & Spiral
    private int currentAnimFrame = 0;
    private boolean phase2Triggered = false;
    private boolean phase2TransitionPending = false;
    private int comboLeft = 0;
    private double comboTimer = 0;
    private double parryStunTimer = 0;
    private double spiralOffset = 0;
    private final List<AbyssPillar> pillars = new ArrayList<>();

    public FinalCitadelBossEnemy(SpriteManager sprites, Renderer renderer, double x, double y) {
        super(sprites, x, y, 52, 60, 3800, 30, 500);
        this.renderer = renderer;
        this.facingRight = false;
    }

    @Override
    public String getBossBarTitle() {
        return seatedInCutscene ? null : BOSS_NAME + (phase2Triggered ? " [PHASE II]" : "");
    }

    public boolean isSeatedInCutscene() { return seatedInCutscene; }

    public void riseFromThrone() {
        this.seatedInCutscene = false;
        this.currentAnimFrame = 1;
        this.stateTimer = 1.25;
        SoundManager.play(SoundManager.Sound.BOSS_ROAR);
    }

    public boolean isPhase2() { return phase2Triggered; }

    public boolean consumePhase2TransitionPending() {
        if (phase2TransitionPending) {
            phase2TransitionPending = false;
            return true;
        }
        return false;
    }

    @Override
    public void takeDamage(int amount) {
        if (seatedInCutscene) return;
        super.takeDamage(amount);
    }

    @Override
    public boolean isParryableAttack() {
        return !seatedInCutscene && attackPattern == 1;
    }

    @Override
    public void stunFromParry() {
        attackPattern = 0;
        comboLeft = 0;
        stateTimer = 1.55;
        parryStunTimer = 1.20;
        vx = (facingRight ? -1 : 1) * 190.0;
        hitFlashTimer = 0.25;
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        // Always update active Abyssal floor pillars even between patterns
        updatePillars(dt, player, particles);

        if (seatedInCutscene) {
            vx = 0;
            vy = 0;
            currentAnimFrame = 0;
            facingRight = player.getCenterX() > getCenterX();
            return;
        }

        animTimer += dt * 4.5;
        stateTimer -= dt;
        double dx = player.getCenterX() - getCenterX();
        double dy = player.getCenterY() - getCenterY();
        facingRight = dx >= 0;

        if (!onGround) {
            vy += 1250 * dt;
        }

        if (parryStunTimer > 0) {
            parryStunTimer -= dt;
            vx *= 0.88;
            currentAnimFrame = 1;
            return;
        }

        // Phase 2 trigger at 50% HP
        if (!phase2Triggered && health <= maxHealth / 2) {
            phase2Triggered = true;
            phase2TransitionPending = true;
            attackPattern = 0;
            stateTimer = 1.05;
            SoundManager.play(SoundManager.Sound.BOSS_ROAR);
            renderer.addShake(0.65, 8);
            for (int i = 0; i < 16; i++) {
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.FIRE));
            }
            spawnArenaPillarWave(player.getCenterX(), 5);
        }

        double cd = phase2Triggered ? 0.82 : 1.45;
        if (attackPattern == 0) {
            currentAnimFrame = phase2Triggered ? 3 : 1;
            vx = (facingRight ? 1 : -1) * (phase2Triggered ? 148.0 : 102.0);
            if (stateTimer <= 0) {
                attackPattern = (int) (Math.random() * 4) + 1;
                if (attackPattern == 1) {
                    // Regal Sword Sweep Rush (Phase 2 chains 3 dashes!)
                    comboLeft = phase2Triggered ? 3 : 1;
                    comboTimer = 0.28;
                    stateTimer = phase2Triggered ? 1.45 : 0.95;
                    currentAnimFrame = 2;
                    SoundManager.play(SoundManager.Sound.SLASH);
                } else if (attackPattern == 2) {
                    // Leap Slam + Ceiling Projectiles
                    stateTimer = 1.55;
                    vy = -530;
                    vx = (facingRight ? 1 : -1) * 205;
                    onGround = false;
                    currentAnimFrame = 2;
                    SoundManager.play(SoundManager.Sound.JUMP);
                } else if (attackPattern == 3) {
                    // Magic Volleys (or Wall-Safe Ambush + Volleys in Phase 2)
                    stateTimer = 1.25;
                    currentAnimFrame = phase2Triggered ? 3 : 1;
                    comboLeft = phase2Triggered ? 3 : 2;
                    comboTimer = 0.14;
                    if (phase2Triggered && roomMap != null) {
                        double desX = player.getCenterX() + (player.getVx() >= 0 ? -130 : 130);
                        Point2D.Double safe = roomMap.findSafeTeleportPos(desX, y, width, height, x, y, roomExtraPlatforms, roomOutdoor);
                        setPosition(safe.x, safe.y);
                        SoundManager.play(SoundManager.Sound.DASH);
                    }
                } else {
                    // Pattern 4: Abyssal Pillar Eruptions + Spiral Barrage
                    stateTimer = 1.35;
                    currentAnimFrame = 3;
                    SoundManager.play(SoundManager.Sound.BOSS_ROAR);
                    spawnArenaPillarWave(player.getCenterX(), phase2Triggered ? 6 : 4);
                }
            }
        } else if (attackPattern == 1) {
            comboTimer -= dt;
            if (comboTimer <= 0 && comboLeft > 0) {
                comboLeft--;
                comboTimer = 0.34;
                facingRight = player.getCenterX() >= getCenterX();
                currentAnimFrame = phase2Triggered ? 3 : 2;
                vx = (facingRight ? 1 : -1) * (phase2Triggered ? 385.0 : 320.0);
                SoundManager.play(SoundManager.Sound.SLASH);
                particles.add(Particle.createSlash(sprites, getCenterX() + (facingRight ? 50 : -50),
                        getCenterY(), facingRight ? 0 : Math.PI, 1.55));
            }
            if (stateTimer <= 0 && comboLeft <= 0) {
                attackPattern = 0;
                stateTimer = cd;
            }
        } else if (attackPattern == 2) {
            if (onGround && vy >= 0) {
                currentAnimFrame = phase2Triggered ? 3 : 2;
                renderer.addShake(0.5, 6);
                SoundManager.play(SoundManager.Sound.EXPLOSION);
                particles.add(Particle.createShockwave(sprites, getCenterX() + 34, y + height - 8, 400));
                particles.add(Particle.createShockwave(sprites, getCenterX() - 34, y + height - 8, -400));
                int arcCount = phase2Triggered ? 7 : 5;
                for (int i = 0; i < arcCount; i++) {
                    double a = -Math.PI * 0.85 + (Math.PI * 0.70) * (i / (double) Math.max(1, arcCount - 1));
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), a, 290.0,
                            Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 18));
                }
                attackPattern = 0;
                stateTimer = cd;
            }
        } else if (attackPattern == 3) {
            vx = 0;
            comboTimer -= dt;
            if (comboTimer <= 0 && comboLeft > 0) {
                comboLeft--;
                comboTimer = 0.28;
                double base = Math.atan2(dy, dx);
                int spread = phase2Triggered ? 2 : 1;
                for (int i = -spread; i <= spread; i++) {
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), base + i * 0.22,
                            phase2Triggered ? 310.0 : 275.0, Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 17));
                }
                SoundManager.play(SoundManager.Sound.MAGIC_CAST);
            }
            if (stateTimer <= 0 && comboLeft <= 0) {
                attackPattern = 0;
                stateTimer = cd;
            }
        } else if (attackPattern == 4) {
            vx = 0;
            if (stateTimer <= 0.72 && stateTimer > 0.50) {
                spiralOffset += 0.25;
                int count = phase2Triggered ? 18 : 12;
                for (int i = 0; i < count; i++) {
                    double ang = spiralOffset + (Math.PI * 2.0 / count) * i;
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), ang, 240.0,
                            Projectile.Type.DARK_ORB, Projectile.Owner.ENEMY, 17));
                }
                SoundManager.play(SoundManager.Sound.MAGIC_CAST);
            }
            if (stateTimer <= 0) {
                attackPattern = 0;
                stateTimer = cd;
            }
        }
    }

    private void spawnArenaPillarWave(double focusX, int count) {
        double minX = 4 * Constants.TILE;
        double maxX = (roomMap != null) ? (roomMap.getPixelWidth() - 4 * Constants.TILE) : 1400;
        double span = Math.max(240.0, maxX - minX);
        double start = Math.max(minX, Math.min(maxX - 320, focusX - 240));
        for (int i = 0; i < count; i++) {
            double px = (i == 0) ? focusX : (minX + (span * (i + 0.5) / count));
            px = Math.max(minX, Math.min(maxX, (i < 2) ? (start + i * 165) : px));
            pillars.add(new AbyssPillar(px, 0.80, 0.45));
        }
    }

    private void updatePillars(double dt, Player player, List<Particle> particles) {
        int floorY = (roomMap != null) ? (roomMap.getRows() - 2) * Constants.TILE : 15 * Constants.TILE;
        Iterator<AbyssPillar> it = pillars.iterator();
        while (it.hasNext()) {
            AbyssPillar p = it.next();
            if (p.warnTimer > 0) {
                p.warnTimer -= dt;
                if (p.warnTimer <= 0) {
                    SoundManager.play(SoundManager.Sound.ARCANE_BURST);
                    particles.add(Particle.createImpact(sprites, p.x, floorY - 14, Particle.Type.FIRE));
                }
            } else {
                p.activeTimer -= dt;
                if (!p.struckPlayer && !player.isDead() && !player.isInvulnerable()) {
                    Rectangle colRect = new Rectangle((int) (p.x - 16), 48, 32, floorY - 48);
                    if (player.getBounds().intersects(colRect)) {
                        p.struckPlayer = true;
                        player.takeDamage(20);
                        player.setVelocity((player.getCenterX() >= p.x ? 1 : -1) * 180.0, -300.0);
                    }
                }
                if (p.activeTimer <= 0) {
                    it.remove();
                }
            }
        }
    }

    @Override
    public List<Pickup> spawnDeathLoot() {
        List<Pickup> loot = new ArrayList<>();
        SoundManager.play(SoundManager.Sound.BOSS_ROAR);
        SoundManager.play(SoundManager.Sound.EXPLOSION);
        renderer.addShake(1.1, 10);
        for (int i = 0; i < 40; i++) {
            loot.add(Pickup.createCoin(sprites, x + (i % 8) * 8, y + 14, 5));
        }
        loot.add(Pickup.createHeart(sprites, x + 20, y, 60));
        loot.add(Pickup.createConsumable(sprites, x + 36, y - 10, Consumable.HEALTH_POTION));
        return loot;
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int floorY = ((roomMap != null ? roomMap.getRows() : 17) - 2) * Constants.TILE - camY;
        Stroke oldS = g.getStroke();
        for (AbyssPillar p : pillars) {
            int px = (int) Math.round(p.x - camX);
            if (p.warnTimer > 0) {
                double pulse = 0.5 + 0.5 * Math.sin(p.warnTimer * 24.0);
                g.setColor(new Color(227, 48, 66, (int) (130 * pulse)));
                g.fillRect(px - 16, floorY - 12, 32, 12);
                g.setColor(new Color(255, 110, 90, 180));
                g.setStroke(new BasicStroke(2f));
                g.drawLine(px, 48 - camY, px, floorY);
            } else {
                g.setColor(new Color(173, 71, 240, 165));
                g.fillRect(px - 18, 48 - camY, 36, floorY - (48 - camY));
                g.setColor(new Color(255, 225, 245, 220));
                g.fillRect(px - 6, 48 - camY, 12, floorY - (48 - camY));
            }
        }
        g.setStroke(oldS);

        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);
        BufferedImage[] frames = sprites.sprite("boss_sovereign");
        int f = Math.min(frames.length - 1, Math.max(0, currentAnimFrame));
        boolean flip = !seatedInCutscene && !facingRight;
        drawSpriteWithFlash(g, frames[f], rx - 6, ry - 4, 64, 64, flip);
    }
}
