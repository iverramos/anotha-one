package entities;

import audio.SoundManager;
import combat.DamageNumber;
import combat.SkillBalance;
import rendering.Renderer;
import rendering.SpriteManager;
import utilities.Constants;
import utilities.PlaytestCheats;
import world.TileMap;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * World-space persistent & multi-stage visual/combat effects for Class Active Skills
 * and Ultimates (Gravity Well, Astral Cataclysm, Thorn Snare, Wrath of the Wild,
 * and Fortune's End).
 */
public final class SkillEffect {
    public enum Kind {
        GRAVITY_WELL,       // Scholar Active
        ASTRAL_CATACLYSM,   // Scholar Ultimate
        THORN_SNARE,        // Ranger Active
        WRATH_OF_THE_WILD,  // Ranger Ultimate
        FORTUNES_END        // Mercenary Ultimate
    }

    private final Kind kind;
    private final Player owner;
    private final SpriteManager sprites;
    private double x, y;
    private double vx, vy;
    private final int dirSign;
    private final int bonusAttack;

    private double timer = 0.0;
    private double tickTimer = 0.0;
    private int stage = 0;
    private boolean triggered = false;
    private boolean active = true;

    // Fortune's End / Cataclysm / Wrath multi-hit & boss-cap tracking
    private final Map<Enemy, Integer> hitCounts = new HashMap<>();
    private final Map<Enemy, Integer> bossTotalDamage = new HashMap<>();
    private Enemy lastTarget = null;
    private double visualHighlightTimer = 0.0;
    private double highlightX = 0.0, highlightY = 0.0;

    private static final BasicStroke STROKE_2 = new BasicStroke(2.0f);
    private static final BasicStroke STROKE_3 = new BasicStroke(3.0f);

    private SkillEffect(Kind kind, Player owner, SpriteManager sprites, double x, double y,
                        double vx, double vy, int dirSign, int bonusAttack) {
        this.kind = kind;
        this.owner = owner;
        this.sprites = sprites;
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.dirSign = dirSign >= 0 ? 1 : -1;
        this.bonusAttack = bonusAttack;
    }

    public static SkillEffect createGravityWell(Player owner, SpriteManager sm, double x, double y, int bonusAtk) {
        return new SkillEffect(Kind.GRAVITY_WELL, owner, sm, x, y, 0, 0, 1, bonusAtk);
    }

    public static SkillEffect createAstralCataclysm(Player owner, SpriteManager sm, double x, double y, int bonusAtk) {
        return new SkillEffect(Kind.ASTRAL_CATACLYSM, owner, sm, x, y, 0, 0, 1, bonusAtk);
    }

    public static SkillEffect createThornSnare(Player owner, SpriteManager sm, double x, double y,
                                               double vx, double vy, int bonusAtk) {
        return new SkillEffect(Kind.THORN_SNARE, owner, sm, x, y, vx, vy, 1, bonusAtk);
    }

    public static SkillEffect createWrathOfTheWild(Player owner, SpriteManager sm, double x, double y,
                                                   int dirSign, int bonusAtk) {
        return new SkillEffect(Kind.WRATH_OF_THE_WILD, owner, sm, x, y, 0, 0, dirSign, bonusAtk);
    }

    public static SkillEffect createFortunesEnd(Player owner, SpriteManager sm, double x, double y, int bonusAtk) {
        return new SkillEffect(Kind.FORTUNES_END, owner, sm, x, y, 0, 0, 1, bonusAtk);
    }

    public boolean isActive() { return active; }
    public Kind getKind() { return kind; }

    public void update(double dt, TileMap map, List<Enemy> enemies, List<Particle> particles,
                       List<DamageNumber> damageNumbers, List<BeamEffect> beams, Renderer renderer) {
        if (!active) return;
        timer += dt;
        if (visualHighlightTimer > 0) visualHighlightTimer = Math.max(0, visualHighlightTimer - dt);

        switch (kind) {
            case GRAVITY_WELL:
                updateGravityWell(dt, map, enemies, particles, damageNumbers, beams, renderer);
                break;
            case ASTRAL_CATACLYSM:
                updateAstralCataclysm(dt, enemies, particles, damageNumbers, beams, renderer);
                break;
            case THORN_SNARE:
                updateThornSnare(dt, map, enemies, particles, damageNumbers, beams);
                break;
            case WRATH_OF_THE_WILD:
                updateWrathOfTheWild(dt, map, enemies, particles, damageNumbers, beams, renderer);
                break;
            case FORTUNES_END:
                updateFortunesEnd(dt, enemies, particles, damageNumbers, beams, renderer);
                break;
        }
    }

    private void updateGravityWell(double dt, TileMap map, List<Enemy> enemies, List<Particle> particles,
                                   List<DamageNumber> damageNumbers, List<BeamEffect> beams, Renderer renderer) {
        double dur = SkillBalance.SCHOLAR_WELL_DURATION;
        double rad = SkillBalance.SCHOLAR_WELL_RADIUS;
        if (enemies != null) {
            for (int i = 0; i < enemies.size(); i++) {
                Enemy e = enemies.get(i);
                if (e == null || e.isDead()) continue;
                double dx = x - e.getCenterX();
                double dy = y - e.getCenterY();
                double dist = Math.hypot(dx, dy);
                if (dist > 10.0 && dist <= rad) {
                    boolean isBoss = e.getBossBarTitle() != null;
                    double pull = SkillBalance.SCHOLAR_WELL_PULL_SPEED * (isBoss ? SkillBalance.SCHOLAR_WELL_BOSS_PULL_MULT : 1.0);
                    double nx = e.x + (dx / dist) * pull * dt;
                    double ny = e.y + (dy / dist) * (pull * 0.45) * dt;
                    if (map == null || isWalkablePoint(map, nx + e.width * 0.5, e.y + e.height * 0.5)) {
                        e.x = nx;
                    }
                    if (!isBoss && (map == null || isWalkablePoint(map, e.x + e.width * 0.5, ny + e.height * 0.5))) {
                        e.y = ny;
                    }
                }
            }
        }

        tickTimer += dt;
        if (tickTimer >= SkillBalance.SCHOLAR_WELL_TICK_INTERVAL) {
            tickTimer = 0.0;
            int dmg = SkillBalance.SCHOLAR_WELL_TICK_DMG + bonusAttack / 2;
            boolean any = false;
            if (enemies != null) {
                for (int i = 0; i < enemies.size(); i++) {
                    Enemy e = enemies.get(i);
                    if (e == null || e.isDead()) continue;
                    if (Math.hypot(e.getCenterX() - x, e.getCenterY() - y) <= rad) {
                        dealSkillDamage(e, dmg, new Color(0xad47f0), false, damageNumbers, particles);
                        any = true;
                    }
                }
            }
            if (any) SoundManager.play(SoundManager.Sound.ARCANE_ZAP);
        }

        if (timer >= dur) {
            // Collapse implosion burst
            int burst = SkillBalance.SCHOLAR_WELL_COLLAPSE_DMG + bonusAttack;
            if (beams != null) {
                beams.add(BeamEffect.createShockwave(x, y, rad, new Color(0xad47f0), new Color(0x96f2ff), 7.5f, 0.30));
            }
            if (enemies != null) {
                for (int i = 0; i < enemies.size(); i++) {
                    Enemy e = enemies.get(i);
                    if (e == null || e.isDead()) continue;
                    if (Math.hypot(e.getCenterX() - x, e.getCenterY() - y) <= rad) {
                        dealSkillDamage(e, burst, new Color(0x96f2ff), true, damageNumbers, particles);
                        e.applySkillStagger(0.45);
                    }
                }
            }
            SoundManager.play(SoundManager.Sound.ARCANE_BURST);
            if (renderer != null) renderer.addShake(0.16, 4);
            active = false;
        }
    }

    private void updateAstralCataclysm(double dt, List<Enemy> enemies, List<Particle> particles,
                                       List<DamageNumber> damageNumbers, List<BeamEffect> beams, Renderer renderer) {
        double rad = SkillBalance.SCHOLAR_ULT_RADIUS;
        if (!triggered) {
            // Channeling phase: emit 2 cosmic pulses + starlight buildup
            tickTimer += dt;
            if (tickTimer >= 0.22 && stage < 2) {
                tickTimer = 0.0;
                stage++;
                SoundManager.play(SoundManager.Sound.ARCANE_CHARGE_HIGH);
                if (beams != null) {
                    beams.add(BeamEffect.createShockwave(x, y, rad * (0.55 + stage * 0.18),
                            new Color(0xad47f0), Color.WHITE, 5.0f, 0.24));
                }
                if (enemies != null) {
                    for (int i = 0; i < enemies.size(); i++) {
                        Enemy e = enemies.get(i);
                        if (e == null || e.isDead()) continue;
                        double d = Math.hypot(e.getCenterX() - x, e.getCenterY() - y);
                        if (d <= rad) {
                            int pDmg = applyBossCap(e, SkillBalance.SCHOLAR_ULT_PULSE_DMG + bonusAttack,
                                    SkillBalance.SCHOLAR_ULT_BOSS_TOTAL_CAP_BASE + bonusAttack * 3);
                            if (pDmg > 0) {
                                dealSkillDamage(e, pDmg, new Color(0xd68cff), false, damageNumbers, particles);
                            }
                        }
                    }
                }
            }
            if (timer >= SkillBalance.SCHOLAR_ULT_CHANNEL_SEC) {
                triggered = true;
                SoundManager.play(SoundManager.Sound.ARCANE_BURST);
                SoundManager.play(SoundManager.Sound.EXPLOSION);
                if (renderer != null) renderer.addShake(0.45, 9);
                if (beams != null) {
                    beams.add(new BeamEffect(x, Math.max(10, y - 340), x, y + 14,
                            new Color(0xd866ff), Color.WHITE, 26.0f, 0.42));
                    beams.add(BeamEffect.createShockwave(x, y, rad, new Color(0xad47f0), new Color(0xffea78), 11.0f, 0.42));
                }
                if (particles != null && sprites != null) {
                    for (int k = 0; k < 14; k++) {
                        double ang = Math.PI * 2 * k / 14.0;
                        particles.add(Particle.createImpact(sprites, x + Math.cos(ang) * 44, y + Math.sin(ang) * 44, Particle.Type.SPARK));
                    }
                }
                if (enemies != null) {
                    for (int i = 0; i < enemies.size(); i++) {
                        Enemy e = enemies.get(i);
                        if (e == null || e.isDead()) continue;
                        double d = Math.hypot(e.getCenterX() - x, e.getCenterY() - y);
                        if (d <= rad) {
                            int blast = applyBossCap(e, SkillBalance.SCHOLAR_ULT_FINAL_BLAST_DMG + bonusAttack * 2,
                                    SkillBalance.SCHOLAR_ULT_BOSS_TOTAL_CAP_BASE + bonusAttack * 3);
                            if (blast > 0) {
                                dealSkillDamage(e, blast, new Color(0xffea78), true, damageNumbers, particles);
                                double dx = e.getCenterX() - x;
                                e.applyKnockback((dx >= 0 ? 1 : -1) * 280.0, -200.0);
                            }
                        }
                    }
                }
            }
        } else if (timer >= SkillBalance.SCHOLAR_ULT_CHANNEL_SEC + 0.48) {
            active = false;
        }
    }

    private void updateThornSnare(double dt, TileMap map, List<Enemy> enemies, List<Particle> particles,
                                  List<DamageNumber> damageNumbers, List<BeamEffect> beams) {
        if (!triggered) {
            // Fly/settle onto ground or platform
            if (Math.hypot(vx, vy) > 1.0) {
                vy += 880.0 * dt;
                double nx = x + vx * dt;
                double ny = y + vy * dt;
                if (map != null) {
                    int col = (int) (nx / Constants.TILE);
                    int row = (int) (ny / Constants.TILE);
                    if (TileMap.isSolid(map.getForeground(col, row))
                            || (vy > 0 && TileMap.isOneWayPlatform(map.getForeground(col, row)))) {
                        vx = 0;
                        vy = 0;
                        y = row * Constants.TILE;
                    } else {
                        x = nx;
                        y = ny;
                    }
                } else {
                    x = nx;
                    y = ny;
                    vx = 0;
                    vy = 0;
                }
            }
            // Check proximity trigger against enemies & bosses
            if (enemies != null) {
                for (int i = 0; i < enemies.size(); i++) {
                    Enemy e = enemies.get(i);
                    if (e == null || e.isDead()) continue;
                    if (Math.hypot(e.getCenterX() - x, e.getCenterY() - y) <= SkillBalance.RANGER_SNARE_RADIUS) {
                        triggered = true;
                        timer = 0.0;
                        tickTimer = 0.0;
                        SoundManager.play(SoundManager.Sound.SLASH);
                        if (beams != null) {
                            beams.add(BeamEffect.createShockwave(x, y, SkillBalance.RANGER_SNARE_RADIUS,
                                    new Color(0x3ab55c), new Color(0xb8ff9e), 6.0f, 0.28));
                        }
                        applyThornSnareSnapAndSlow(enemies, damageNumbers, particles);
                        break;
                    }
                }
            }
            if (!triggered && timer >= SkillBalance.RANGER_SNARE_ARMED_SEC) {
                active = false;
            }
        } else {
            // Active root snare field restraining/slowing and dealing thorn ticks
            if (enemies != null) {
                for (int i = 0; i < enemies.size(); i++) {
                    Enemy e = enemies.get(i);
                    if (e == null || e.isDead()) continue;
                    if (Math.hypot(e.getCenterX() - x, e.getCenterY() - y) <= SkillBalance.RANGER_SNARE_RADIUS * 1.08) {
                        boolean isBoss = e.getBossBarTitle() != null;
                        e.applyNatureSnare(0.35, isBoss ? SkillBalance.RANGER_SNARE_BOSS_SLOW_MULT : SkillBalance.RANGER_SNARE_MOB_SLOW_MULT);
                    }
                }
                tickTimer += dt;
                if (tickTimer >= SkillBalance.RANGER_SNARE_DOT_INTERVAL) {
                    tickTimer = 0.0;
                    int dot = SkillBalance.RANGER_SNARE_DOT_DMG + bonusAttack / 3;
                    for (int i = 0; i < enemies.size(); i++) {
                        Enemy e = enemies.get(i);
                        if (e == null || e.isDead()) continue;
                        if (Math.hypot(e.getCenterX() - x, e.getCenterY() - y) <= SkillBalance.RANGER_SNARE_RADIUS * 1.08) {
                            dealSkillDamage(e, dot, new Color(0x62db58), false, damageNumbers, particles);
                        }
                    }
                }
            }
            if (timer >= SkillBalance.RANGER_SNARE_ACTIVE_SEC) {
                active = false;
            }
        }
    }

    private void applyThornSnareSnapAndSlow(List<Enemy> enemies, List<DamageNumber> damageNumbers, List<Particle> particles) {
        if (enemies == null) return;
        int snap = SkillBalance.RANGER_SNARE_SNAP_DMG + bonusAttack;
        for (int i = 0; i < enemies.size(); i++) {
            Enemy e = enemies.get(i);
            if (e == null || e.isDead()) continue;
            if (Math.hypot(e.getCenterX() - x, e.getCenterY() - y) <= SkillBalance.RANGER_SNARE_RADIUS * 1.1) {
                boolean isBoss = e.getBossBarTitle() != null;
                e.applyNatureSnare(1.2, isBoss ? SkillBalance.RANGER_SNARE_BOSS_SLOW_MULT : SkillBalance.RANGER_SNARE_MOB_SLOW_MULT);
                dealSkillDamage(e, snap, new Color(0x62db58), true, damageNumbers, particles);
            }
        }
    }

    private void updateWrathOfTheWild(double dt, TileMap map, List<Enemy> enemies, List<Particle> particles,
                                        List<DamageNumber> damageNumbers, List<BeamEffect> beams, Renderer renderer) {
        if (timer < SkillBalance.RANGER_ULT_WINDUP_SEC) return;
        double waveTime = timer - SkillBalance.RANGER_ULT_WINDUP_SEC;
        int desiredStage = Math.min(SkillBalance.RANGER_ULT_WAVE_STAGES,
                (int) (waveTime / SkillBalance.RANGER_ULT_STAGE_STEP_SEC) + 1);
        while (stage < desiredStage) {
            stage++;
            double sx = x + dirSign * stage * SkillBalance.RANGER_ULT_STAGE_SPACING;
            if (map != null) {
                sx = Math.max(32, Math.min(map.getPixelWidth() - 32, sx));
            }
            SoundManager.play(SoundManager.Sound.SLASH);
            if (beams != null) {
                beams.add(new BeamEffect(sx, y + 12, sx, y - 82, new Color(0x3ab55c), new Color(0xd8ff58), 9.0f, 0.34));
            }
            if (particles != null && sprites != null) {
                particles.add(Particle.createDust(sprites, sx, y + 10));
                particles.add(Particle.createImpact(sprites, sx, y - 24, Particle.Type.SLIME));
            }
            if (enemies != null) {
                for (int i = 0; i < enemies.size(); i++) {
                    Enemy e = enemies.get(i);
                    if (e == null || e.isDead()) continue;
                    if (hitCounts.getOrDefault(e, 0) > 0) continue;
                    if (Math.hypot(e.getCenterX() - sx, e.getCenterY() - (y - 16)) <= SkillBalance.RANGER_ULT_STAGE_RADIUS) {
                        hitCounts.put(e, 1);
                        int waveDmg = SkillBalance.RANGER_ULT_WAVE_DMG + bonusAttack * 2;
                        dealSkillDamage(e, waveDmg, new Color(0x62db58), true, damageNumbers, particles);
                        e.applyKnockback(dirSign * 210.0, -210.0);
                        e.applyNatureSnare(1.6, e.getBossBarTitle() != null
                                ? SkillBalance.RANGER_SNARE_BOSS_SLOW_MULT : SkillBalance.RANGER_SNARE_MOB_SLOW_MULT);
                    }
                }
            }
            if (stage == SkillBalance.RANGER_ULT_WAVE_STAGES && !triggered) {
                triggered = true;
                SoundManager.play(SoundManager.Sound.EXPLOSION);
                if (renderer != null) renderer.addShake(0.36, 7);
                if (beams != null) {
                    beams.add(BeamEffect.createShockwave(sx, y - 12, SkillBalance.RANGER_ULT_FINALE_RADIUS,
                            new Color(0x62db58), new Color(0xfff188), 9.5f, 0.38));
                }
                if (enemies != null) {
                    for (int i = 0; i < enemies.size(); i++) {
                        Enemy e = enemies.get(i);
                        if (e == null || e.isDead()) continue;
                        if (Math.hypot(e.getCenterX() - sx, e.getCenterY() - (y - 12)) <= SkillBalance.RANGER_ULT_FINALE_RADIUS) {
                            int finDmg = SkillBalance.RANGER_ULT_FINALE_DMG + bonusAttack;
                            dealSkillDamage(e, finDmg, new Color(0xd8ff58), true, damageNumbers, particles);
                        }
                    }
                }
            }
        }
        if (waveTime >= SkillBalance.RANGER_ULT_WAVE_STAGES * SkillBalance.RANGER_ULT_STAGE_STEP_SEC + 0.55) {
            active = false;
        }
    }

    private void updateFortunesEnd(double dt, List<Enemy> enemies, List<Particle> particles,
                                   List<DamageNumber> damageNumbers, List<BeamEffect> beams, Renderer renderer) {
        if (!triggered) {
            // Dramatic coin hover-charge above Mercenary
            if (timer >= SkillBalance.MERC_ULT_CHARGE_SEC) {
                triggered = true;
                tickTimer = SkillBalance.MERC_ULT_BOUNCE_INTERVAL;
                SoundManager.play(SoundManager.Sound.COIN);
            }
            return;
        }

        tickTimer += dt;
        if (tickTimer < SkillBalance.MERC_ULT_BOUNCE_INTERVAL) return;
        tickTimer = 0.0;

        Enemy next = selectFortunesEndTarget(enemies);
        if (next == null || stage >= SkillBalance.MERC_ULT_MAX_BOUNCES) {
            finishFortunesEnd(enemies, particles, damageNumbers, beams, renderer);
            return;
        }

        double prevX = x;
        double prevY = y;
        x = next.getCenterX();
        y = next.getCenterY();
        lastTarget = next;

        int prevHitsOnBoss = hitCounts.getOrDefault(next, 0);
        hitCounts.put(next, prevHitsOnBoss + 1);

        int rawDmg = SkillBalance.MERC_ULT_BASE_HIT_DMG + stage * SkillBalance.MERC_ULT_HIT_GROWTH_DMG;
        rawDmg = Math.min(SkillBalance.MERC_ULT_MAX_HIT_DMG_CAP, rawDmg) + bonusAttack;

        boolean isBoss = (next.getBossBarTitle() != null);
        if (beams != null) {
            beams.add(new BeamEffect(prevX, prevY, x, y,
                    isBoss ? new Color(0xffea78) : new Color(0xfabc2a),
                    isBoss ? new Color(0xff5268) : Color.WHITE, isBoss ? 6.0f : 4.5f, 0.25));
        }
        if (isBoss) {
            visualHighlightTimer = 0.28;
            highlightX = x;
            highlightY = y;
        }
        dealSkillDamage(next, rawDmg, isBoss ? new Color(0xff7852) : new Color(0xfabc2a), true, damageNumbers, particles);
        SoundManager.play(SoundManager.Sound.COIN);
        SoundManager.play(SoundManager.Sound.HIT);
        stage++;

        if (stage >= SkillBalance.MERC_ULT_MAX_BOUNCES) {
            finishFortunesEnd(enemies, particles, damageNumbers, beams, renderer);
        }
    }

    private Enemy selectFortunesEndTarget(List<Enemy> enemies) {
        if (enemies == null || enemies.isEmpty()) return null;
        // Prefer any alive enemy not yet at boss-cap, prioritizing someone other than lastTarget if multiple exist
        Enemy best = null;
        double bestDist = Double.MAX_VALUE;
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < enemies.size(); i++) {
                Enemy e = enemies.get(i);
                if (e == null || e.isDead()) continue;
                int hits = hitCounts.getOrDefault(e, 0);
                if (e.getBossBarTitle() != null && hits >= SkillBalance.MERC_ULT_MAX_HITS_PER_BOSS) continue;
                if (pass == 0 && e == lastTarget) continue;
                double d = Math.hypot(e.getCenterX() - x, e.getCenterY() - y);
                if (d < bestDist) {
                    bestDist = d;
                    best = e;
                }
            }
            if (best != null) break;
        }
        return best;
    }

    private void finishFortunesEnd(List<Enemy> enemies, List<Particle> particles,
                                   List<DamageNumber> damageNumbers, List<BeamEffect> beams, Renderer renderer) {
        SoundManager.play(SoundManager.Sound.EXPLOSION);
        SoundManager.play(SoundManager.Sound.COIN);
        if (renderer != null) renderer.addShake(0.38, 8);
        if (beams != null) {
            beams.add(BeamEffect.createShockwave(x, y, SkillBalance.MERC_ULT_FINAL_AOE_RADIUS,
                    new Color(0xfabc2a), new Color(0xff5268), 9.0f, 0.36));
        }
        if (enemies != null) {
            for (int i = 0; i < enemies.size(); i++) {
                Enemy e = enemies.get(i);
                if (e == null || e.isDead()) continue;
                if (Math.hypot(e.getCenterX() - x, e.getCenterY() - y) <= SkillBalance.MERC_ULT_FINAL_AOE_RADIUS) {
                    dealSkillDamage(e, SkillBalance.MERC_ULT_FINAL_AOE_DMG + bonusAttack,
                            new Color(0xffea78), true, damageNumbers, particles);
                }
            }
        }
        active = false;
    }

    private int applyBossCap(Enemy e, int dmg, int cap) {
        if (e.getBossBarTitle() == null) return dmg;
        int used = bossTotalDamage.getOrDefault(e, 0);
        int rem = Math.max(0, cap - used);
        int clamped = Math.min(dmg, rem);
        bossTotalDamage.put(e, used + clamped);
        return clamped;
    }

    private void dealSkillDamage(Enemy e, int dmg, Color numCol, boolean crit,
                                 List<DamageNumber> damageNumbers, List<Particle> particles) {
        if (dmg <= 0) return;
        e.takeDamage(dmg);
        if (owner != null) {
            owner.addUltimateCharge(Math.min(SkillBalance.ULT_MAX_GAIN_PER_HIT * 0.4,
                    dmg * SkillBalance.ULT_PER_DAMAGE_POINT * 0.35));
        }
        if (damageNumbers != null) {
            int shown = PlaytestCheats.previewScaledDamage(dmg);
            damageNumbers.add(new DamageNumber(e.getCenterX(), e.getY() - 8,
                    shown + (crit ? "!" : ""), numCol, crit));
        }
        if (particles != null && sprites != null) {
            particles.add(Particle.createImpact(sprites, e.getCenterX(), e.getCenterY(), Particle.Type.SPARK));
        }
    }

    private static boolean isWalkablePoint(TileMap map, double wx, double wy) {
        int col = (int) (wx / Constants.TILE);
        int row = (int) (wy / Constants.TILE);
        return !TileMap.isSolid(map.getForeground(col, row));
    }

    public void render(Graphics2D g, int camX, int camY) {
        if (!active) return;
        int sx = (int) Math.round(x - camX);
        int sy = (int) Math.round(y - camY);
        Stroke oldS = g.getStroke();

        switch (kind) {
            case GRAVITY_WELL: {
                double pct = Math.min(1.0, timer / SkillBalance.SCHOLAR_WELL_DURATION);
                int r = (int) Math.round(SkillBalance.SCHOLAR_WELL_RADIUS * (0.85 + 0.15 * Math.sin(timer * 6)));
                g.setColor(new Color(90, 32, 165, 58));
                g.fillOval(sx - r, sy - r, r * 2, r * 2);
                g.setColor(new Color(173, 71, 240, 195));
                g.setStroke(STROKE_2);
                g.drawOval(sx - r, sy - r, r * 2, r * 2);
                int inner = (int) (26 + 10 * Math.cos(timer * 9));
                g.setColor(new Color(58, 214, 242, 185));
                g.drawOval(sx - inner, sy - inner, inner * 2, inner * 2);
                g.setColor(new Color(22, 10, 42, 230));
                g.fillOval(sx - 12, sy - 12, 24, 24);
                g.setColor(Color.WHITE);
                g.drawOval(sx - 12, sy - 12, 24, 24);
                for (int k = 0; k < 6; k++) {
                    double a = timer * 4.5 + k * (Math.PI / 3.0);
                    int ox = sx + (int) Math.round(Math.cos(a) * r * (1.0 - (pct * 0.3)));
                    int oy = sy + (int) Math.round(Math.sin(a) * r * (1.0 - (pct * 0.3)));
                    g.setColor(new Color(150, 242, 255, 190));
                    g.drawLine(ox, oy, sx + (int) Math.round(Math.cos(a) * 18), sy + (int) Math.round(Math.sin(a) * 18));
                }
                break;
            }
            case ASTRAL_CATACLYSM: {
                int r = (int) SkillBalance.SCHOLAR_ULT_RADIUS;
                double fade = triggered ? Math.max(0.0, 1.0 - (timer - SkillBalance.SCHOLAR_ULT_CHANNEL_SEC) / 0.48) : 1.0;
                int alpha = Math.max(0, Math.min(240, (int) (190 * fade)));
                g.setColor(new Color(138, 48, 230, Math.max(10, alpha / 3)));
                g.fillOval(sx - r, sy - r, r * 2, r * 2);
                g.setColor(new Color(216, 102, 255, alpha));
                g.setStroke(STROKE_3);
                g.drawOval(sx - r, sy - r, r * 2, r * 2);
                int r2 = (int) (r * 0.65);
                g.setColor(new Color(255, 234, 120, alpha));
                g.setStroke(STROKE_2);
                g.drawOval(sx - r2, sy - r2, r2 * 2, r2 * 2);
                for (int k = 0; k < 8; k++) {
                    double a = timer * 3.8 + k * (Math.PI / 4.0);
                    int px = sx + (int) Math.round(Math.cos(a) * r);
                    int py = sy + (int) Math.round(Math.sin(a) * r);
                    g.drawLine(sx, sy, px, py);
                }
                break;
            }
            case THORN_SNARE: {
                int r = (int) SkillBalance.RANGER_SNARE_RADIUS;
                if (!triggered) {
                    g.setColor(new Color(62, 219, 88, 70));
                    g.fillOval(sx - r / 3, sy - 6, (r * 2) / 3, 12);
                    g.setColor(new Color(140, 255, 130, 210));
                    g.drawOval(sx - 8, sy - 8, 16, 16);
                    g.fillOval(sx - 4, sy - 4, 8, 8);
                } else {
                    g.setColor(new Color(40, 140, 62, 75));
                    g.fillOval(sx - r, sy - 14, r * 2, 28);
                    g.setColor(new Color(98, 219, 88, 220));
                    g.setStroke(STROKE_2);
                    g.drawOval(sx - r, sy - 14, r * 2, 28);
                    for (int t = -3; t <= 3; t++) {
                        int bx = sx + t * (r / 4);
                        int h = 16 + ((t & 1) == 0 ? 10 : 4);
                        g.setColor(new Color(0x4b311e));
                        g.drawLine(bx, sy, bx + (t * 2), sy - h);
                        g.setColor(new Color(0x62db58));
                        g.drawLine(bx - 1, sy, bx + (t * 2) - 1, sy - h + 2);
                    }
                }
                break;
            }
            case WRATH_OF_THE_WILD: {
                for (int s = 1; s <= stage; s++) {
                    int px = (int) Math.round(x + dirSign * s * SkillBalance.RANGER_ULT_STAGE_SPACING - camX);
                    int py = sy;
                    g.setColor(new Color(0x4a2f1a));
                    g.fillPolygon(new int[]{px - 10, px, px + 10}, new int[]{py + 8, py - 68, py + 8}, 3);
                    g.setColor(new Color(0x62db58));
                    g.drawLine(px - 8, py + 6, px, py - 68);
                    g.drawLine(px + 8, py + 6, px, py - 68);
                    g.setColor(new Color(0xd8ff58));
                    g.fillOval(px - 4, py - 72, 8, 8);
                }
                break;
            }
            case FORTUNES_END: {
                // Empowered blazing crimson-gold coin
                int halfW = Math.max(3, (int) Math.round(Math.abs(Math.cos(timer * 32.0)) * 8.0));
                g.setColor(new Color(255, 82, 104, 145));
                g.fillOval(sx - 15, sy - 15, 30, 30);
                g.setColor(new Color(0xfabc2a));
                g.fillOval(sx - halfW, sy - 8, halfW * 2, 16);
                g.setColor(Color.WHITE);
                g.drawOval(sx - 12, sy - 12, 24, 24);
                if (visualHighlightTimer > 0) {
                    int hx = (int) Math.round(highlightX - camX);
                    int hy = (int) Math.round(highlightY - camY);
                    g.setColor(new Color(255, 214, 72, 220));
                    g.setStroke(STROKE_2);
                    g.drawOval(hx - 24, hy - 24, 48, 48);
                    g.drawLine(hx - 30, hy, hx + 30, hy);
                    g.drawLine(hx, hy - 30, hx, hy + 30);
                }
                break;
            }
        }
        g.setStroke(oldS);
    }
}
