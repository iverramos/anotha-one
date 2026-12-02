package entities;

import rendering.SpriteManager;

import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/**
 * Visual effects, slash animations, dash ghosts, and juicy impact particles.
 */
public final class Particle {
    public enum Type {
        SLASH, DASH_GHOST, BLOOD, SLIME, SPARK, DUST, SHOCKWAVE, FIRE
    }

    private static final AlphaComposite[] ALPHA_STEPS = new AlphaComposite[17];
    static {
        for (int i = 0; i < ALPHA_STEPS.length; i++) {
            ALPHA_STEPS[i] = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (i / 16.0f) * 0.6f);
        }
    }

    private double x, y;
    private double vx, vy;
    private final Type type;
    private double life;
    private final double maxLife;
    private final double angle;
    private final double scale;
    private final BufferedImage customImage;
    private final SpriteManager sprites;
    private final int drawW;
    private final int drawH;
    private final boolean flipH;
    private final boolean enemyDefeat;

    public Particle(SpriteManager sprites, double x, double y, double vx, double vy, double life, Type type, double angle, BufferedImage customImage) {
        this(sprites, x, y, vx, vy, life, type, angle, 1.0, customImage, 0, 0, false, false);
    }

    public Particle(SpriteManager sprites, double x, double y, double vx, double vy, double life, Type type, double angle, double scale, BufferedImage customImage) {
        this(sprites, x, y, vx, vy, life, type, angle, scale, customImage, 0, 0, false, false);
    }

    public Particle(SpriteManager sprites, double x, double y, double vx, double vy, double life, Type type, double angle,
                    double scale, BufferedImage customImage, int drawW, int drawH, boolean flipH, boolean enemyDefeat) {
        this.sprites = sprites;
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.life = 0;
        this.maxLife = life;
        this.type = type;
        this.angle = angle;
        this.scale = scale;
        this.customImage = customImage;
        this.drawW = drawW;
        this.drawH = drawH;
        this.flipH = flipH;
        this.enemyDefeat = enemyDefeat;
    }

    public static Particle createSlash(SpriteManager sm, double x, double y, double angle) {
        return new Particle(sm, x, y, 0, 0, 0.16, Type.SLASH, angle, 1.0, null);
    }

    public static Particle createSlash(SpriteManager sm, double x, double y, double angle, double scale) {
        return new Particle(sm, x, y, 0, 0, 0.18, Type.SLASH, angle, scale, null);
    }

    public static Particle createDashGhost(SpriteManager sm, double x, double y, BufferedImage heroFrame) {
        return new Particle(sm, x, y, 0, 0, 0.18, Type.DASH_GHOST, 0, heroFrame);
    }

    public static Particle createDashGhost(SpriteManager sm, double x, double y, BufferedImage heroFrame,
                                           int drawW, int drawH, boolean flipH) {
        return new Particle(sm, x, y, 0, 0, 0.20, Type.DASH_GHOST, 0, 1.0, heroFrame, drawW, drawH, flipH, false);
    }

    public static Particle createEnemyDefeat(SpriteManager sm, double x, double y, int drawW, int drawH,
                                             BufferedImage defeatFrame, boolean flipH) {
        return new Particle(sm, x, y, 0, 14.0, 0.38, Type.DASH_GHOST, 0, 1.0, defeatFrame, drawW, drawH, flipH, true);
    }

    public static Particle createImpact(SpriteManager sm, double x, double y, Type type) {
        double vx = (Math.random() - 0.5) * 145;
        double vy = -70 - Math.random() * 90;
        return new Particle(sm, x, y, vx, vy, 0.35, type, 0, null);
    }

    public static Particle createDust(SpriteManager sm, double x, double y) {
        double vx = (Math.random() - 0.5) * 55;
        double vy = -28 - Math.random() * 35;
        return new Particle(sm, x, y, vx, vy, 0.30, Type.DUST, 0, null);
    }

    public static Particle createShockwave(SpriteManager sm, double x, double y, double vx) {
        return new Particle(sm, x, y, vx, 0, 0.40, Type.SHOCKWAVE, 0, null);
    }

    public boolean update(double dt) {
        life += dt;
        x += vx * dt;
        y += vy * dt;
        if (type == Type.BLOOD || type == Type.SLIME || type == Type.SPARK) {
            vy += 380 * dt; // gravity
        }
        return life < maxLife;
    }

    public void render(Graphics2D g, int camX, int camY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);
        double progress = life / maxLife;

        if (type == Type.SLASH) {
            BufferedImage[] slashFrames = sprites.sprite("slash");
            int frameIdx = Math.min(slashFrames.length - 1, (int) (progress * slashFrames.length));
            BufferedImage img = slashFrames[frameIdx];

            AffineTransform old = g.getTransform();
            g.translate(rx, ry);
            g.rotate(angle);
            if (scale != 1.0) {
                g.scale(scale, scale);
            }
            g.drawImage(img, -16, -16, null);
            g.setTransform(old);
            return;
        }

        if (type == Type.DASH_GHOST && customImage != null) {
            Composite oldComp = g.getComposite();
            int step = Math.max(0, Math.min(16, (int) Math.round((1.0 - progress) * 16.0)));
            g.setComposite(ALPHA_STEPS[step]);
            int dw = (drawW > 0) ? drawW : customImage.getWidth();
            int dh = (drawH > 0) ? drawH : customImage.getHeight();
            int ySink = enemyDefeat ? (int) Math.round(progress * 5.0) : 0;
            if (flipH) {
                g.drawImage(customImage, rx + dw, ry + ySink, -dw, dh, null);
            } else {
                g.drawImage(customImage, rx, ry + ySink, dw, dh, null);
            }
            g.setComposite(oldComp);
            return;
        }

        // Particle sprite index from particles sheet (16x16)
        BufferedImage[] partFrames = sprites.sprite("particles");
        int idx = 0;
        switch (type) {
            case DUST: idx = 0; break;
            case BLOOD: idx = 1; break;
            case SLIME: idx = 2; break;
            case SPARK: idx = 3; break;
            case FIRE: idx = 5; break;
            case SHOCKWAVE: idx = 7; break;
            default: idx = 0; break;
        }
        if (idx < partFrames.length) {
            g.drawImage(partFrames[idx], rx - 8, ry - 8, null);
        }
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public Type getType() { return type; }
}
