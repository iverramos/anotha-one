package entities;

import audio.SoundManager;
import combat.Consumable;
import combat.PlayerClass;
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
 * Stage 8-4 Throne Room 2-Phase Final Boss:
 * - Phase 1 (> 50% HP): "Seraphel, the First Warden"
 * - Phase 2 (<= 50% HP): "Seraphel, the Bound Sovereign" (continuous single 3800 HP pool, no HP reset!)
 * Features class-reactive final tests & exact dialogue beats from Part 3.6.
 */
public final class FinalCitadelBossEnemy extends Enemy {
    public static final String PHASE1_NAME = "Seraphel, the First Warden";
    public static final String PHASE2_NAME = "Seraphel, the Bound Sovereign";
    public static final String BOSS_NAME = PHASE1_NAME;

    private static final Color COL_FEINT_SILVER = new Color(210, 232, 255, 195);
    private static final Color COL_SAFE_SEAL    = new Color(150, 242, 255, 115);
    private static final Color COL_RUNE_RING    = new Color(173, 71, 240, 175);
    private static final Color COL_PILLAR_WARN  = new Color(227, 48, 66, 130);
    private static final Color COL_PILLAR_RIM   = new Color(255, 110, 90, 180);
    private static final Color COL_PILLAR_FILL  = new Color(173, 71, 240, 165);
    private static final Color COL_PILLAR_CORE  = new Color(255, 225, 245, 220);
    private static final BasicStroke STROKE_2   = new BasicStroke(2f);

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
    private double stateTimer = 1.05;
    private int attackPattern = 0; // 0: Stalk, 1: Parriable Sword Rush, 2: Throne Leap Slam, 3: Magic Volley, 4: Seal Pulse Pillars & Spiral
    private int currentAnimFrame = 0;
    private boolean summon75Triggered = false;
    private boolean phase2Triggered = false;
    private boolean phase2TransitionPending = false;
    private double arenaShapeCooldown = 3.8;
    private double feintTellTimer = 0.0;
    private double safeSealLaneX = 640.0;
    private double sealPreviewTimer = 0.0;
    private PlayerClass observedClass = PlayerClass.KNIGHT;
    private int comboLeft = 0;
    private double comboTimer = 0;
    private double parryStunTimer = 0;
    private double spiralOffset = 0;
    private final List<AbyssPillar> pillars = new ArrayList<>();

    public FinalCitadelBossEnemy(SpriteManager sprites, Renderer renderer, double x, double y) {
        super(sprites, x, y, 52, 60, 3800, 30, 500);
        this.renderer = renderer;
        this.facingRight = false;
        this.safeSealLaneX = x - 180.0;
    }

    @Override
    public String getBossBarTitle() {
        return seatedInCutscene ? null : (phase2Triggered ? PHASE2_NAME : PHASE1_NAME);
    }

    @Override
    public String getEnrageDialogueEventId() {
        return "S8_BOSS_PHASE2";
    }

    @Override
    protected void onEnrageThresholdCrossed() {
        phase2Triggered = true;
        phase2TransitionPending = true;
        attackPattern = 0;
        stateTimer = 0.72;
        SoundManager.play(SoundManager.Sound.BOSS_ROAR);
        if (renderer != null) {
            renderer.addShake(0.68, 9);
        }
        if (roomRef != null) {
            roomRef.spawnBossSummonWave(getCenterX(), 2);
            roomRef.spawnBossArenaWall(getCenterX() - 120, 2);
            roomRef.spawnBossArenaPlatform(getCenterX() - 160, y - 72, 128, 2);
            roomRef.spawnBossArenaPlatform(getCenterX() + 120, y - 72, 128, 2);
            roomRef.spawnBossFloorHazard(getCenterX() - 90, 220, 0.55, 0.50, 24);
        }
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
        return !seatedInCutscene && attackPattern == 1 && feintTellTimer <= 0.0;
    }

    @Override
    public void stunFromParry() {
        boolean knightBonus = (observedClass == PlayerClass.KNIGHT);
        attackPattern = 0;
        comboLeft = 0;
        feintTellTimer = 0.0;
        classPunishWindow = true;
        stateTimer = knightBonus ? 1.95 : 1.55;
        parryStunTimer = knightBonus ? 1.55 : 1.20;
        vx = (facingRight ? -1 : 1) * 190.0;
        hitFlashTimer = 0.25;
        if (knightBonus) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.KNIGHT));
        }
    }

    public String getClassReactionQuoteFor(PlayerClass cls) {
        if (cls == null) return null;
        switch (cls) {
            case KNIGHT:
                return "You carry the old ideal of the shield. Tell me, Knight... whom does your oath protect when the crown itself is wrong?";
            case MERCENARY:
                return "You count the cost of every opening. Perhaps you understand better than kings that every choice has a price.";
            case SCHOLAR:
                return "You read the language of the seal. Then read this: no written law can make an injustice righteous.";
            case ROGUE:
                return "You refuse the path laid before you. I once tried to do the same. The founders taught me what disobedience costs.";
            case RANGER:
                return "You watch the whole field. I watched one seal for nine centuries and forgot there was a world beyond it.";
            default:
                return null;
        }
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        updatePillars(dt, player, particles);

        if (player != null) {
            observedClass = player.getPlayerClass();
            lastAttackerClass = observedClass;
        }

        if (seatedInCutscene) {
            vx = 0;
            vy = 0;
            currentAnimFrame = 0;
            facingRight = player.getCenterX() > getCenterX();
            return;
        }

        animTimer += dt * 4.5;
        stateTimer -= dt;
        if (feintTellTimer > 0) feintTellTimer = Math.max(0, feintTellTimer - dt);
        if (sealPreviewTimer > 0) sealPreviewTimer = Math.max(0, sealPreviewTimer - dt);

        double dx = player.getCenterX() - getCenterX();
        double dy = player.getCenterY() - getCenterY();
        double dist = Math.hypot(dx, dy);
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

        if (observedClass == PlayerClass.KNIGHT && player.getHolyShieldHits() > 0 && attackPattern == 1) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.KNIGHT));
        }
        if (observedClass == PlayerClass.ROGUE && player.isDashing() && dist > 90 && attackPattern == 2) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.ROGUE));
        }
        if (observedClass == PlayerClass.RANGER && dist > 190 && !pillars.isEmpty()) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.RANGER));
        }

        if (!summon75Triggered && health <= (maxHealth * 3) / 4) {
            summon75Triggered = true;
            if (roomRef != null) {
                roomRef.spawnBossSummonWave(getCenterX(), 2);
                roomRef.spawnBossArenaPlatform(player.getCenterX(), y - 68, 130, 2);
            }
        }

        arenaShapeCooldown -= dt;
        if (arenaShapeCooldown <= 0 && roomRef != null) {
            arenaShapeCooldown = phase2Triggered ? 4.2 : 5.8;
            roomRef.spawnBossArenaWall(player.getCenterX() + (facingRight ? 105 : -105), 2);
            roomRef.spawnBossArenaPlatform((getCenterX() + player.getCenterX()) * 0.5, y - 74, 126, 2);
        }

        double cd = phase2Triggered ? 0.50 : 0.78;
        if (attackPattern == 0) {
            currentAnimFrame = phase2Triggered ? 3 : 1;
            vx = (facingRight ? 1 : -1) * (phase2Triggered ? 175.0 : 126.0);
            if (classPunishWindow && hitFlashTimer > 0 && observedClass == PlayerClass.MERCENARY) {
                triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.MERCENARY));
            }
            if (stateTimer <= 0) {
                classPunishWindow = false;
                attackPattern = (int) (Math.random() * 4) + 1;
                if (attackPattern == 1) {
                    comboLeft = phase2Triggered ? 3 : 1;
                    comboTimer = 0.34;
                    feintTellTimer = 0.28; // deliberate silver feint before cleave
                    stateTimer = phase2Triggered ? 1.55 : 1.05;
                    currentAnimFrame = 2;
                    SoundManager.play(SoundManager.Sound.SLASH);
                } else if (attackPattern == 2) {
                    stateTimer = 1.55;
                    vy = -530;
                    vx = (facingRight ? 1 : -1) * 205;
                    onGround = false;
                    currentAnimFrame = 2;
                    SoundManager.play(SoundManager.Sound.JUMP);
                } else if (attackPattern == 3) {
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
                    stateTimer = 1.35;
                    currentAnimFrame = 3;
                    SoundManager.play(SoundManager.Sound.BOSS_ROAR);
                    sealPreviewTimer = (observedClass == PlayerClass.SCHOLAR || observedClass == PlayerClass.RANGER) ? 1.20 : 0.75;
                    safeSealLaneX = (getCenterX() + player.getCenterX()) * 0.5;
                    if (observedClass == PlayerClass.SCHOLAR) {
                        triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.SCHOLAR));
                    }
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
                vx = (facingRight ? 1 : -1) * (phase2Triggered ? 375.0 : 315.0);
                SoundManager.play(SoundManager.Sound.SLASH);
                particles.add(Particle.createSlash(sprites, getCenterX() + (facingRight ? 50 : -50),
                        getCenterY(), facingRight ? 0 : Math.PI, 1.55));
            }
            if (stateTimer <= 0 && comboLeft <= 0) {
                attackPattern = 0;
                classPunishWindow = true;
                stateTimer = cd;
            }
        } else if (attackPattern == 2) {
            if (onGround && vy >= 0) {
                currentAnimFrame = phase2Triggered ? 3 : 2;
                renderer.addShake(0.5, 6);
                SoundManager.play(SoundManager.Sound.EXPLOSION);
                particles.add(Particle.createShockwave(sprites, getCenterX() + 34, y + height - 8, 400));
                particles.add(Particle.createShockwave(sprites, getCenterX() - 34, y + height - 8, -400));
                if (roomRef != null) {
                    roomRef.spawnBossFloorHazard(player.getCenterX(), phase2Triggered ? 220 : 165, 0.48, 0.48, 24);
                }
                int arcCount = phase2Triggered ? 7 : 5;
                for (int i = 0; i < arcCount; i++) {
                    double a = -Math.PI * 0.85 + (Math.PI * 0.70) * (i / (double) Math.max(1, arcCount - 1));
                    projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), a, 290.0,
                            Projectile.Type.FIREBALL, Projectile.Owner.ENEMY, 18));
                }
                attackPattern = 0;
                classPunishWindow = true;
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
                classPunishWindow = true;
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
                classPunishWindow = true;
                stateTimer = cd;
            }
        }
    }

    private void spawnArenaPillarWave(double focusX, int count) {
        double minX = 4 * Constants.TILE;
        double maxX = (roomMap != null) ? (roomMap.getPixelWidth() - 4 * Constants.TILE) : 1400;
        double span = Math.max(240.0, maxX - minX);
        double start = Math.max(minX, Math.min(maxX - 320, focusX - 240));
        double warnSec = (observedClass == PlayerClass.SCHOLAR || observedClass == PlayerClass.RANGER) ? 1.05 : 0.80;
        for (int i = 0; i < count; i++) {
            double px = (i == 0) ? focusX : (minX + (span * (i + 0.5) / count));
            px = Math.max(minX, Math.min(maxX, (i < 2) ? (start + i * 165) : px));
            pillars.add(new AbyssPillar(px, warnSec, 0.45));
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
                g.setColor(COL_PILLAR_WARN);
                g.fillRect(px - 16, floorY - 12, 32, 12);
                g.setColor(COL_PILLAR_RIM);
                g.setStroke(STROKE_2);
                g.drawLine(px, 48 - camY, px, floorY);
            } else {
                g.setColor(COL_PILLAR_FILL);
                g.fillRect(px - 18, 48 - camY, 36, floorY - (48 - camY));
                g.setColor(COL_PILLAR_CORE);
                g.fillRect(px - 6, 48 - camY, 12, floorY - (48 - camY));
            }
        }
        g.setStroke(oldS);

        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);
        if (sealPreviewTimer > 0 && (observedClass == PlayerClass.SCHOLAR || observedClass == PlayerClass.RANGER)) {
            int sx = (int) Math.round(safeSealLaneX - camX);
            g.setColor(COL_SAFE_SEAL);
            g.fillRect(sx - 56, floorY - 10, 112, 10);
            g.setColor(COL_RUNE_RING);
            g.drawOval(rx + width / 2 - 14, ry - 26, 28, 12);
        }
        if (feintTellTimer > 0) {
            g.setColor(COL_FEINT_SILVER);
            g.drawOval(rx - 4, ry - 12, width + 8, 18);
        }
        if (phase2Triggered && !seatedInCutscene) {
            drawBossEnrageAura(g, rx, ry, new Color(0xe33042));
        }
        BufferedImage[] frames = sprites.sprite("boss_sovereign");
        int f = Math.min(frames.length - 1, Math.max(0, currentAnimFrame));
        boolean flip = !seatedInCutscene && !facingRight;
        drawSpriteWithFlash(g, frames[f], rx - 6, ry - 4, 64, 64, flip);
    }
}
