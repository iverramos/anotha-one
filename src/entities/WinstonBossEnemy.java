package entities;

import audio.SoundManager;
import combat.DamageNumber;
import combat.PlayerClass;
import rendering.Renderer;
import rendering.SpriteManager;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Stroke;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Stage 2 Optional Secret Boss: "Winston — Guardian of the Observatory" (The Last Lunar Scholar).
 * Features 5 technological mechanics, all-5-class accessibility, and non-lethal post-fight survival.
 */
public final class WinstonBossEnemy extends Enemy {
    public static final String BOSS_NAME = "Winston — Guardian of the Observatory";
    public static final double BARRIER_RADIUS = 86.0;

    private static final Color COL_BARRIER_FILL = new Color(56, 168, 255, 58);
    private static final Color COL_BARRIER_RIM  = new Color(163, 244, 255, 210);
    private static final Color COL_TESLA_ARC    = new Color(130, 240, 255, 225);
    private static final Color COL_LEAP_RETICLE = new Color(255, 214, 92, 195);
    private static final Color COL_ENRAGE_AURA  = new Color(0x38a8ff);
    private static final BasicStroke STROKE_2   = new BasicStroke(2f);
    private static final BasicStroke STROKE_3   = new BasicStroke(3f);

    private final Renderer renderer;
    private double stateTimer = 1.05;
    private int attackPattern = 0; // 0: Stalk, 1: Tesla Discharge (Parriable), 2: Primal Impact, 3: Observatory Overload, 4: Barrier Projector
    private int nextPatternCycle = 1;
    private int currentAnimFrame = 0;

    private boolean phase2Triggered = false;
    private boolean defeatedSurvived = false;
    private boolean defeatTransitionPending = false;

    private double parryStunTimer = 0.0;
    private int teslaBurstsLeft = 0;
    private double teslaBurstTimer = 0.0;
    private boolean leapLaunched = false;
    private double leapTargetX = 0.0;

    private double barrierTimer = 0.0;
    private double barrierCooldown = 5.5;
    private double barrierX = 0.0;
    private double barrierY = 0.0;
    private double lastPlayerDistToBarrier = 0.0;

    private double teslaArcVisualTimer = 0.0;
    private double teslaTargetX = 0.0;
    private double teslaTargetY = 0.0;
    private double overloadCooldown = 0.0;
    private PlayerClass observedClass = PlayerClass.KNIGHT;

    public WinstonBossEnemy(SpriteManager sprites, Renderer renderer, double x, double y) {
        super(sprites, x, y, 48, 56, 1750, 18, 180);
        this.renderer = renderer;
        this.barrierX = getCenterX();
        this.barrierY = getCenterY();
    }

    @Override
    public String getBossBarTitle() {
        if (defeatedSurvived) return null;
        return BOSS_NAME + (phase2Triggered ? " [EMERGENCY PROTOCOL]" : "");
    }

    @Override
    public String getIntroDialogueEventId() {
        return "WINSTON_BOSS_INTRO_FULL";
    }

    @Override
    public String getEnrageDialogueEventId() {
        return "WINSTON_PHASE2";
    }

    public boolean isDefeatedSurvived() {
        return defeatedSurvived;
    }

    public boolean consumeDefeatTransitionPending() {
        if (defeatTransitionPending) {
            defeatTransitionPending = false;
            return true;
        }
        return false;
    }

    public boolean hasActiveBarrier() {
        return !defeatedSurvived && barrierTimer > 0;
    }

    public double getBarrierX() { return barrierX; }
    public double getBarrierY() { return barrierY; }

    @Override
    public boolean isParryableAttack() {
        return !defeatedSurvived && attackPattern == 1 && teslaBurstsLeft > 0;
    }

    @Override
    public void stunFromParry() {
        if (defeatedSurvived) return;
        boolean knightBonus = (observedClass == PlayerClass.KNIGHT);
        attackPattern = 0;
        teslaBurstsLeft = 0;
        classPunishWindow = true;
        stateTimer = knightBonus ? 1.85 : 1.50;
        parryStunTimer = knightBonus ? 1.50 : 1.20;
        vx = (facingRight ? -1 : 1) * 165.0;
        hitFlashTimer = 0.22;
    }

    @Override
    protected void onEnrageThresholdCrossed() {
        if (defeatedSurvived) return;
        phase2Triggered = true;
        SoundManager.play(SoundManager.Sound.BOSS_ROAR);
        if (renderer != null) renderer.addShake(0.50, 6);
        if (roomRef != null) {
            roomRef.spawnObservatoryPylons();
        }
    }

    @Override
    public void takeDamage(int amount) {
        if (defeatedSurvived || dead) return;
        int adjusted = amount;
        if (barrierTimer > 0 && lastPlayerDistToBarrier > BARRIER_RADIUS
                && utilities.PlaytestCheats.getDamageMode() != utilities.PlaytestCheats.DamageMode.ONE_HIT_KILL) {
            adjusted = Math.max(1, (int) Math.round(amount * 0.45));
            barrierTimer = Math.max(0.0, barrierTimer - 0.30);
        }
        super.takeDamage(adjusted);
        if (this.health <= 0 || this.dead) {
            // Non-lethal defeat: observatory security shuts down, Winston survives
            this.health = 1;
            this.dead = false;
            this.defeatedSurvived = true;
            this.defeatTransitionPending = true;
            this.barrierTimer = 0.0;
            this.attackPattern = 0;
            this.teslaBurstsLeft = 0;
            this.leapLaunched = false;
            this.vx = 0.0;
            this.vy = 0.0;
            this.hitFlashTimer = 0.0;
            this.currentAnimFrame = 3;
        }
    }

    @Override
    public void checkContactPlayer(Player player, List<DamageNumber> damageNumbers) {
        if (defeatedSurvived) return;
        super.checkContactPlayer(player, damageNumbers);
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        if (defeatedSurvived) {
            vx = 0;
            if (!onGround) vy += 1200 * dt;
            currentAnimFrame = 3;
            return;
        }

        animTimer += dt * 4.6;
        stateTimer -= dt;
        if (barrierTimer > 0) barrierTimer = Math.max(0.0, barrierTimer - dt);
        if (barrierCooldown > 0) barrierCooldown = Math.max(0.0, barrierCooldown - dt);
        if (teslaArcVisualTimer > 0) teslaArcVisualTimer = Math.max(0.0, teslaArcVisualTimer - dt);
        if (overloadCooldown > 0) overloadCooldown = Math.max(0.0, overloadCooldown - dt);

        if (player != null) {
            observedClass = player.getPlayerClass();
            lastAttackerClass = observedClass;
            lastPlayerDistToBarrier = Math.hypot(player.getCenterX() - barrierX, player.getCenterY() - barrierY);
            facingRight = player.getCenterX() >= getCenterX();
        }

        if (!onGround) {
            vy += 1240.0 * dt;
        }

        if (parryStunTimer > 0) {
            parryStunTimer -= dt;
            vx *= 0.85;
            currentAnimFrame = 0;
            return;
        }

        double idleCd = phase2Triggered ? 0.56 : 0.88;

        if (attackPattern == 0) {
            currentAnimFrame = ((int) animTimer) % 2;
            double stalkSpeed = phase2Triggered ? 148.0 : 112.0;
            if (player != null) {
                double dist = Math.abs(player.getCenterX() - getCenterX());
                vx = (dist > 64) ? (facingRight ? stalkSpeed : -stalkSpeed) : 0.0;
            }
            if (stateTimer <= 0) {
                classPunishWindow = false;
                if (barrierTimer <= 0 && barrierCooldown <= 0) {
                    activateBarrierProjector(particles);
                }
                attackPattern = nextPatternCycle;
                nextPatternCycle = (nextPatternCycle % 3) + 1;
                if (attackPattern == 1) {
                    // 1. Tesla Discharge (Parriable electrical pulse chain)
                    teslaBurstsLeft = phase2Triggered ? 4 : 3;
                    teslaBurstTimer = 0.44;
                    stateTimer = phase2Triggered ? 1.55 : 1.40;
                    currentAnimFrame = 3;
                    SoundManager.play(SoundManager.Sound.ARCANE_CHARGE_MID);
                } else if (attackPattern == 2) {
                    // 2. Primal Impact (Jetpack leap + heavy ground shockwave)
                    leapLaunched = true;
                    double targetX = (player != null) ? player.getCenterX() : getCenterX();
                    if (roomMap != null) {
                        Point2D.Double safe = roomMap.findSafeTeleportPos(targetX, y, width, height, x, y, roomExtraPlatforms, roomOutdoor);
                        leapTargetX = safe.x + width * 0.5;
                    } else {
                        leapTargetX = targetX;
                    }
                    double span = leapTargetX - getCenterX();
                    vy = -535.0;
                    vx = Math.max(-280.0, Math.min(280.0, span * 1.15));
                    onGround = false;
                    stateTimer = 1.65;
                    currentAnimFrame = 2;
                    SoundManager.play(SoundManager.Sound.JUMP);
                } else {
                    // 3. Observatory Overload (Arena floor hazard zones + catwalk platforms)
                    triggerObservatoryOverload(player);
                    stateTimer = 0.95;
                    currentAnimFrame = 3;
                }
            }
        } else if (attackPattern == 1) {
            vx *= 0.78;
            currentAnimFrame = 3;
            teslaBurstTimer -= dt;
            if (teslaBurstTimer <= 0 && teslaBurstsLeft > 0 && player != null) {
                teslaBurstsLeft--;
                teslaBurstTimer = phase2Triggered ? 0.24 : 0.30;
                facingRight = player.getCenterX() >= getCenterX();
                double barrelX = getCenterX() + (facingRight ? 24 : -24);
                double barrelY = getCenterY() + 2;
                double ang = Math.atan2(player.getCenterY() - barrelY, player.getCenterX() - barrelX);
                teslaTargetX = player.getCenterX();
                teslaTargetY = player.getCenterY();
                teslaArcVisualTimer = 0.16;

                int dmg = phase2Triggered ? 17 : 15;
                projectiles.add(new Projectile(sprites, barrelX, barrelY, ang, 315.0,
                        Projectile.Type.ARCANE_SIGIL_BOLT, Projectile.Owner.ENEMY, dmg, false, 0.0));
                if (phase2Triggered) {
                    projectiles.add(new Projectile(sprites, barrelX, barrelY, ang + 0.16, 295.0,
                            Projectile.Type.ARCANE_SIGIL_BOLT, Projectile.Owner.ENEMY, 14, false, 0.0));
                }
                particles.add(Particle.createImpact(sprites, barrelX, barrelY, Particle.Type.SPARK));
                SoundManager.play(SoundManager.Sound.ARCANE_ZAP);
            }
            if (stateTimer <= 0 && teslaBurstsLeft <= 0) {
                attackPattern = 0;
                classPunishWindow = true;
                stateTimer = idleCd;
            }
        } else if (attackPattern == 2) {
            currentAnimFrame = onGround ? 3 : 2;
            if (leapLaunched && onGround && vy >= 0) {
                leapLaunched = false;
                vx = 0;
                if (renderer != null) renderer.addShake(0.45, 6);
                SoundManager.play(SoundManager.Sound.EXPLOSION);
                particles.add(Particle.createShockwave(sprites, getCenterX() + 24, y + height - 8, 360));
                particles.add(Particle.createShockwave(sprites, getCenterX() - 24, y + height - 8, -360));
                if (roomRef != null) {
                    roomRef.spawnBossFloorHazard(getCenterX(), phase2Triggered ? 190 : 150, 0.36, 0.45, 18);
                }
                attackPattern = 0;
                classPunishWindow = true;
                stateTimer = idleCd;
            } else if (stateTimer <= 0) {
                leapLaunched = false;
                attackPattern = 0;
                stateTimer = idleCd;
            }
        } else {
            vx *= 0.72;
            currentAnimFrame = 3;
            if (stateTimer <= 0) {
                attackPattern = 0;
                classPunishWindow = true;
                stateTimer = idleCd;
            }
        }
    }

    private void activateBarrierProjector(List<Particle> particles) {
        barrierX = getCenterX();
        barrierY = getCenterY() + 2;
        barrierTimer = phase2Triggered ? 3.8 : 3.2;
        barrierCooldown = phase2Triggered ? 6.4 : 7.8;
        SoundManager.play(SoundManager.Sound.DOOR_UNLOCK);
        for (int i = 0; i < 6; i++) {
            double ang = i * (Math.PI / 3.0);
            particles.add(Particle.createImpact(sprites,
                    barrierX + Math.cos(ang) * 32, barrierY + Math.sin(ang) * 32, Particle.Type.SPARK));
        }
    }

    private void triggerObservatoryOverload(Player player) {
        SoundManager.play(SoundManager.Sound.WAVE_SPAWN);
        if (roomRef == null) return;
        double px = (player != null) ? player.getCenterX() : getCenterX();
        int widthZone = phase2Triggered ? 132 : 114;
        roomRef.spawnBossFloorHazard(px, widthZone, 0.65, 0.55, 17);
        roomRef.spawnBossFloorHazard(getCenterX() + (facingRight ? 185 : -185), widthZone, 0.65, 0.55, 17);
        if (phase2Triggered) {
            roomRef.spawnBossFloorHazard(getCenterX() + (facingRight ? -160 : 160), 106, 0.72, 0.55, 16);
        }
        // Provide elevated catwalk platforms so every class can reposition safely
        if (overloadCooldown <= 0) {
            overloadCooldown = 7.5;
            roomRef.spawnBossArenaPlatform(px, y - 66, 116, 2);
            roomRef.spawnBossArenaPlatform(getCenterX(), y - 78, 122, 2);
        }
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);

        if (phase2Triggered && !defeatedSurvived) {
            drawBossEnrageAura(g, rx, ry, COL_ENRAGE_AURA);
        }

        // Primal Impact landing reticle while airborne
        if (attackPattern == 2 && leapLaunched && !onGround) {
            int lx = (int) Math.round(leapTargetX - camX);
            int ly = (int) Math.round(y + height - camY);
            Stroke oldS = g.getStroke();
            g.setStroke(STROKE_2);
            g.setColor(COL_LEAP_RETICLE);
            g.drawOval(lx - 32, ly - 8, 64, 16);
            g.setStroke(oldS);
        }

        BufferedImage[] frames = sprites.sprite("boss_winston");
        int idx = Math.min(frames.length - 1, Math.max(0, currentAnimFrame));
        drawSpriteWithFlash(g, frames[idx], rx - 8, ry - 8, 64, 64, !facingRight);

        // Tesla Discharge muzzle crackle / short chain telegraph
        if (teslaArcVisualTimer > 0 && !defeatedSurvived) {
            int bx = rx + (facingRight ? width + 6 : -6);
            int by = ry + height / 2 + 2;
            int tx = (int) Math.round(teslaTargetX - camX);
            int ty = (int) Math.round(teslaTargetY - camY);
            int mx = (bx + tx) / 2;
            int my = (by + ty) / 2 - 12;
            Stroke oldS = g.getStroke();
            g.setStroke(STROKE_2);
            g.setColor(COL_TESLA_ARC);
            g.drawLine(bx, by, mx, my);
            g.drawLine(mx, my, tx, ty);
            g.setStroke(oldS);
        }

        // Barrier Projector spherical cyan dome overlay
        if (barrierTimer > 0 && !defeatedSurvived) {
            int cx = (int) Math.round(barrierX - camX);
            int cy = (int) Math.round(barrierY - camY);
            int r = (int) Math.round(BARRIER_RADIUS);
            g.setColor(COL_BARRIER_FILL);
            g.fillOval(cx - r, cy - r, r * 2, r * 2);
            Stroke oldS = g.getStroke();
            g.setStroke(STROKE_3);
            g.setColor(COL_BARRIER_RIM);
            g.drawOval(cx - r, cy - r, r * 2, r * 2);
            // Hexagonal geodesic sheen lines inside dome
            g.setStroke(STROKE_2);
            g.drawArc(cx - r + 14, cy - r + 10, (r - 14) * 2, (r - 10) * 2, 20, 140);
            g.setStroke(oldS);
        }
    }
}
