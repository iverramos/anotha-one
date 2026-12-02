package entities;

import audio.SoundManager;
import combat.Consumable;
import combat.PlayerClass;
import combat.Weapon;
import rendering.FontManager;
import rendering.Renderer;
import rendering.SpriteManager;
import utilities.Constants;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Stage 6-5 Boss: "Nymara, the Drowned Bell"
 * Archetype: Acoustic Tide & Rising Flood Controller (Zero walls, zero minions!).
 * Mechanics:
 *  1) Toll of the Sunken Bell: Strikes her massive bell, expanding 2 concentric Sonic
 *     Resonance Rings (jump or dash through the thin rim) + rising echoing worker names.
 *  2) Rising Cistern Flood Surge + Buoyant Float-Walkways: Telegraphs bubbling surge water
 *     across the bottom grates and floats 2 bronze walkways ONLY during surges for vertical safety.
 *  3) Hydro-Trident Undertow (Parriable rush) & Pressurized Geyser Lances.
 */
public final class CisternBossEnemy extends Enemy {
    public static final String BOSS_NAME = "Nymara, the Drowned Bell";

    private static final String[] WORKER_NAMES = { "Elric", "Sanna", "Tomas", "Mirelle" };
    private static final Color COL_BELL_RING    = new Color(150, 242, 255, 200);
    private static final Color COL_BELL_GOLD    = new Color(250, 188, 42, 180);
    private static final Color COL_SURGE_WARN   = new Color(58, 214, 242, 115);
    private static final Color COL_SURGE_ACTIVE = new Color(255, 112, 42, 165);
    private static final Color COL_ECHO_NAME    = new Color(210, 248, 255, 170);
    private static final Color COL_PIP_CYAN     = new Color(0x96f2ff);
    private static final Font FONT_ECHO         = FontManager.bold(11f);
    private static final BasicStroke STROKE_2   = new BasicStroke(2f);
    private static final BasicStroke STROKE_3   = new BasicStroke(3f);

    private static final class SonicRing {
        final double cx, cy;
        double radius = 24.0;
        boolean hitPlayer = false;

        SonicRing(double cx, double cy) {
            this.cx = cx;
            this.cy = cy;
        }
    }

    private final Renderer renderer;
    private double stateTimer = 1.05;
    private int attackPattern = 0; // 0: Flow Glide, 1: Hydro-Trident Undertow (Parriable), 2: Toll of the Sunken Bell (Sonic Rings), 3: Geyser Lances, 4: Rising Cistern Flood Surge
    private int nextCycle = 1;
    private int currentAnimFrame = 0;
    private boolean surge75Triggered = false;
    private boolean phase2Triggered = false;

    private final List<SonicRing> sonicRings = new ArrayList<>();
    private double floodWarnTimer = 0.0;
    private double floodActiveTimer = 0.0;
    private double floodTickCd = 0.0;
    private double echoRiseOffset = 0.0;
    private int echoWorkerIdx = 0;
    private PlayerClass observedClass = PlayerClass.KNIGHT;
    private int burstShots = 0;
    private double burstTimer = 0;
    private double parryStunTimer = 0;

    public CisternBossEnemy(SpriteManager sprites, Renderer renderer, double x, double y) {
        super(sprites, x, y, 50, 58, 2500, 26, 220);
        this.renderer = renderer;
    }

    @Override
    public String getBossBarTitle() { return BOSS_NAME + (phase2Triggered ? " [RISING TIDE]" : ""); }

    @Override
    public String getIntroDialogueEventId() { return "S6_BOSS_INTRO"; }

    @Override
    public String getEnrageDialogueEventId() { return "S6_BOSS_ENRAGE"; }

    @Override
    public String getDefeatDialogueEventId() { return "S6_BOSS_DEFEATED"; }

    @Override
    public boolean isParryableAttack() { return attackPattern == 1; }

    @Override
    public void stunFromParry() {
        boolean knightBonus = (observedClass == PlayerClass.KNIGHT);
        attackPattern = 0;
        classPunishWindow = true;
        stateTimer = knightBonus ? 2.05 : 1.60;
        parryStunTimer = knightBonus ? 1.50 : 1.15;
        vx = (facingRight ? -1 : 1) * (knightBonus ? 120.0 : 185.0);
        hitFlashTimer = 0.25;
        if (knightBonus) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.KNIGHT));
        }
    }

    public String getClassReactionQuoteFor(PlayerClass cls) {
        if (cls == null) return null;
        switch (cls) {
            case KNIGHT:
                return "You stand firm against the tide. The workers did the same, though no one remembers their courage.";
            case MERCENARY:
                return "You wait for the tide to turn. A sensible fighter knows that not every moment is the moment to strike.";
            case SCHOLAR:
                return "You understand the pattern. Then perhaps their warnings will finally be heard.";
            case ROGUE:
                return "You slip between the currents. I tried to carry every warning through these pipes, and none reached the surface.";
            case RANGER:
                return "You watch the water as if it were a living thing. It is. It remembers every hand that worked beneath it.";
            default:
                return null;
        }
    }

    @Override
    public void updateAI(double dt, Player player, List<Projectile> projectiles, List<Particle> particles) {
        animTimer += dt * 4.5;
        stateTimer -= dt;
        echoRiseOffset = (echoRiseOffset + dt * 16.0) % 44.0;

        if (player != null) {
            observedClass = player.getPlayerClass();
            lastAttackerClass = observedClass;
        }

        double dx = player.getCenterX() - getCenterX();
        double dy = player.getCenterY() - getCenterY();
        facingRight = dx >= 0;

        if (!onGround) {
            vy += 1200 * dt;
        }

        // Expanding Sonic Resonance Rings (jump over rim or dash i-frame)
        for (int i = sonicRings.size() - 1; i >= 0; i--) {
            SonicRing ring = sonicRings.get(i);
            ring.radius += (phase2Triggered ? 260.0 : 225.0) * dt;
            if (!ring.hitPlayer && player != null && !player.isDead()
                    && !player.isInvulnerable() && !utilities.PlaytestCheats.isGodMode()) {
                double d = Math.hypot(player.getCenterX() - ring.cx, player.getCenterY() - ring.cy);
                if (Math.abs(d - ring.radius) < 13.0) {
                    ring.hitPlayer = true;
                    player.takeDamage(16);
                    player.setVelocity((player.getCenterX() >= ring.cx ? 1 : -1) * 165.0, -240.0);
                }
            }
            if (ring.radius > 440.0) sonicRings.remove(i);
        }

        // Rising Cistern Flood Surge along arena floor (only active during surge + floats walkways)
        if (floodWarnTimer > 0) {
            floodWarnTimer -= dt;
            if (floodWarnTimer <= 0) {
                floodActiveTimer = 3.0;
                SoundManager.play(SoundManager.Sound.STEAM_BURST);
            }
        } else if (floodActiveTimer > 0) {
            floodActiveTimer -= dt;
            if (floodTickCd > 0) floodTickCd -= dt;
            int floorY = (roomMap != null ? roomMap.getRows() - 2 : 15) * Constants.TILE;
            if (floodTickCd <= 0 && player != null && !player.isDead() && !player.isInvulnerable()
                    && !utilities.PlaytestCheats.isGodMode() && (player.getY() + player.getHeight()) >= floorY - 14) {
                floodTickCd = 0.55;
                player.takeDamage(14);
                player.setVelocity(player.getVx(), -340.0);
            }
        }

        if (parryStunTimer > 0) {
            parryStunTimer -= dt;
            vx *= 0.88;
            currentAnimFrame = 7;
            return;
        }

        if (observedClass == PlayerClass.KNIGHT && player.getHolyShieldHits() > 0 && !sonicRings.isEmpty()) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.KNIGHT));
        }
        if (observedClass == PlayerClass.ROGUE && player.isDashing() && !sonicRings.isEmpty()) {
            triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.ROGUE));
        }

        // 75% HP First Rising Surge + Buoyant Float Walkways
        if (!surge75Triggered && health <= (maxHealth * 3) / 4) {
            surge75Triggered = true;
            triggerFloodSurgeAndFloatWalkways(player);
        }

        // 50% HP Rising Tide Enrage (0 walls, 0 minions!)
        if (!phase2Triggered && health <= maxHealth / 2) {
            phase2Triggered = true;
            SoundManager.play(SoundManager.Sound.BOSS_ROAR);
            renderer.addShake(0.55, 7);
            for (int i = 0; i < 10; i++) {
                particles.add(Particle.createImpact(sprites, getCenterX(), getCenterY(), Particle.Type.SPARK));
            }
            triggerFloodSurgeAndFloatWalkways(player);
            sonicRings.add(new SonicRing(getCenterX(), getCenterY()));
        }

        double cd = phase2Triggered ? 0.58 : 0.88;
        if (attackPattern == 0) {
            currentAnimFrame = ((int) animTimer) % 2;
            vx = (facingRight ? 1 : -1) * (phase2Triggered ? 150.0 : 114.0);
            if (classPunishWindow && hitFlashTimer > 0 && observedClass == PlayerClass.MERCENARY) {
                triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.MERCENARY));
            }
            if (stateTimer <= 0) {
                classPunishWindow = false;
                attackPattern = nextCycle;
                nextCycle = (nextCycle % 4) + 1;

                if (attackPattern == 1) {
                    // Hydro-Trident Undertow Rush (Parriable)
                    stateTimer = 1.00;
                    currentAnimFrame = 4;
                    SoundManager.play(SoundManager.Sound.BOSS_ROAR);
                } else if (attackPattern == 2) {
                    // Toll of the Sunken Bell -> expanding sonic resonance rings
                    stateTimer = 1.15;
                    currentAnimFrame = 6;
                    echoWorkerIdx = (echoWorkerIdx + 1) % WORKER_NAMES.length;
                    sonicRings.add(new SonicRing(getCenterX(), getCenterY()));
                    if (phase2Triggered) sonicRings.add(new SonicRing(getCenterX(), getCenterY() - 28));
                    SoundManager.play(SoundManager.Sound.PARRY_CLANG);
                    if (observedClass == PlayerClass.SCHOLAR) {
                        triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.SCHOLAR));
                    } else if (observedClass == PlayerClass.RANGER) {
                        triggerClassReactionOnce(getClassReactionQuoteFor(PlayerClass.RANGER));
                    }
                } else if (attackPattern == 3) {
                    // Pressurized Geyser Lances
                    stateTimer = 1.10;
                    currentAnimFrame = 5;
                    burstShots = phase2Triggered ? 5 : 3;
                    burstTimer = 0.14;
                } else {
                    // Rising Cistern Flood Surge + Buoyant Float-Walkways
                    stateTimer = 1.15;
                    currentAnimFrame = 6;
                    if (floodWarnTimer <= 0 && floodActiveTimer <= 0) {
                        triggerFloodSurgeAndFloatWalkways(player);
                    }
                }
            }
        } else if (attackPattern == 1) {
            currentAnimFrame = (stateTimer > 0.34) ? 4 : 5;
            vx = (facingRight ? 1 : -1) * (phase2Triggered ? 320.0 : 275.0);
            if (stateTimer <= 0.32 && stateTimer > 0.10) {
                particles.add(Particle.createSlash(sprites, getCenterX() + (facingRight ? 42 : -42),
                        getCenterY(), facingRight ? 0 : Math.PI, 1.4));
            }
            if (stateTimer <= 0) {
                attackPattern = 0;
                classPunishWindow = true;
                stateTimer = cd;
            }
        } else if (attackPattern == 3) {
            vx = 0;
            currentAnimFrame = 5;
            burstTimer -= dt;
            if (burstTimer <= 0 && burstShots > 0) {
                burstTimer = 0.19;
                burstShots--;
                double aim = Math.atan2(dy, dx);
                projectiles.add(new Projectile(sprites, getCenterX(), getCenterY(), aim, 290.0,
                        Projectile.Type.ARCANE_SIGIL_BOLT, Projectile.Owner.ENEMY, 16, false, 0.0));
                SoundManager.play(SoundManager.Sound.MAGIC_CAST);
            }
            if (stateTimer <= 0) {
                attackPattern = 0;
                classPunishWindow = true;
                stateTimer = cd;
            }
        } else {
            vx = 0;
            currentAnimFrame = 6;
            if (stateTimer <= 0) {
                attackPattern = 0;
                classPunishWindow = true;
                stateTimer = cd;
            }
        }
    }

    private void triggerFloodSurgeAndFloatWalkways(Player player) {
        floodWarnTimer = (observedClass == PlayerClass.SCHOLAR || observedClass == PlayerClass.RANGER) ? 1.40 : 1.10;
        echoWorkerIdx = (echoWorkerIdx + 1) % WORKER_NAMES.length;
        SoundManager.play(SoundManager.Sound.PARRY_CLANG);
        if (roomRef != null) {
            double cx = (player != null) ? player.getCenterX() : getCenterX();
            // Buoyant aqueduct walkways bob up strictly to counter the rising flood tide
            roomRef.spawnBossArenaPlatform(cx - 115, y - 48, 126, 1);
            roomRef.spawnBossArenaPlatform(cx + 115, y - 62, 126, 1);
        }
    }

    @Override
    public List<Pickup> spawnDeathLoot() {
        List<Pickup> loot = new ArrayList<>();
        SoundManager.play(SoundManager.Sound.BOSS_ROAR);
        SoundManager.play(SoundManager.Sound.EXPLOSION);
        renderer.addShake(0.85, 8);
        for (int i = 0; i < 30; i++) {
            loot.add(Pickup.createCoin(sprites, x + (i % 6) * 8, y + 14, 5));
        }
        loot.add(Pickup.createHeart(sprites, x + 18, y, 45));
        loot.add(Pickup.createConsumable(sprites, x + 28, y - 8, Consumable.randomDrop()));
        loot.add(Pickup.createWeapon(sprites, x + 36, y - 10, Weapon.createAbyssalPiercer()));
        return loot;
    }

    @Override
    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);
        int floorScreenY = ((roomMap != null ? roomMap.getRows() : 17) - 2) * Constants.TILE - camY;

        // Rising Cistern Surge water band along arena floor
        if (floodWarnTimer > 0) {
            g.setColor(COL_SURGE_WARN);
            g.fillRect(0, floorScreenY - 10, Constants.VIEW_W, 10);
        } else if (floodActiveTimer > 0) {
            g.setColor(COL_SURGE_ACTIVE);
            g.fillRect(0, floorScreenY - 18, Constants.VIEW_W, 20);
            g.setColor(COL_PIP_CYAN);
            g.fillRect(0, floorScreenY - 20, Constants.VIEW_W, 3);
        }

        // Expanding Sonic Resonance Rings
        Stroke oldS = g.getStroke();
        for (SonicRing ring : sonicRings) {
            int cx = (int) Math.round(ring.cx - camX);
            int cy = (int) Math.round(ring.cy - camY);
            int rad = (int) Math.round(ring.radius);
            g.setStroke(STROKE_3);
            g.setColor(COL_BELL_RING);
            g.drawOval(cx - rad, cy - rad, rad * 2, rad * 2);
            g.setStroke(STROKE_2);
            g.setColor(COL_BELL_GOLD);
            g.drawOval(cx - rad + 3, cy - rad + 3, Math.max(2, rad * 2 - 6), Math.max(2, rad * 2 - 6));
        }
        g.setStroke(oldS);

        // Echoing names of forgotten aqueduct workers
        g.setFont(FONT_ECHO);
        g.setColor(COL_ECHO_NAME);
        g.drawString(WORKER_NAMES[echoWorkerIdx], rx - 24, (int) Math.round(ry - 10 - echoRiseOffset));

        if (phase2Triggered) {
            drawBossEnrageAura(g, rx, ry, new Color(0x3ad6f2));
        }
        BufferedImage[] frames = sprites.sprite("boss_cistern");
        int f = Math.min(frames.length - 1, Math.max(0, currentAnimFrame));
        drawSpriteWithFlash(g, frames[f], rx - 7, ry - 6, 64, 64, !facingRight);
    }
}
