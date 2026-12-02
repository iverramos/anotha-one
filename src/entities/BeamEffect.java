package entities;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;

/**
 * Instant hitscan / coin-ricochet laser tracer beam and radial arcane shockwave rings
 * rendered over the world layer.
 */
public final class BeamEffect {
    private final double x1, y1, x2, y2;
    private final Color outerColor;
    private final Color coreColor;
    private final float thickness;
    private final boolean shockwave;
    private final double maxRadius;
    private double life;
    private final double maxLife;

    public BeamEffect(double x1, double y1, double x2, double y2, Color outerColor, Color coreColor, float thickness, double maxLife) {
        this(x1, y1, x2, y2, outerColor, coreColor, thickness, maxLife, false, 0.0);
    }

    private BeamEffect(double x1, double y1, double x2, double y2, Color outerColor, Color coreColor,
                       float thickness, double maxLife, boolean shockwave, double maxRadius) {
        this.x1 = x1;
        this.y1 = y1;
        this.x2 = x2;
        this.y2 = y2;
        this.outerColor = outerColor;
        this.coreColor = coreColor;
        this.thickness = thickness;
        this.maxLife = maxLife;
        this.shockwave = shockwave;
        this.maxRadius = maxRadius;
    }

    public static BeamEffect createShockwave(double cx, double cy, double maxRadius,
                                             Color outerColor, Color coreColor, float thickness, double maxLife) {
        return new BeamEffect(cx, cy, cx, cy, outerColor, coreColor, thickness, maxLife, true, maxRadius);
    }

    public boolean update(double dt) {
        life += dt;
        return life < maxLife;
    }

    public void render(Graphics2D g, int camX, int camY) {
        double pct = Math.max(0.0, 1.0 - (life / maxLife));
        int alpha = Math.max(0, Math.min(255, (int) Math.round(pct * 245)));
        int ix1 = (int) Math.round(x1 - camX);
        int iy1 = (int) Math.round(y1 - camY);

        Stroke old = g.getStroke();
        if (shockwave) {
            double progress = Math.min(1.0, life / maxLife);
            double eased = 1.0 - Math.pow(1.0 - progress, 2.2);
            int rad = Math.max(8, (int) Math.round(maxRadius * eased));
            int innerRad = Math.max(4, rad - 10);

            g.setColor(new Color(outerColor.getRed(), outerColor.getGreen(), outerColor.getBlue(), Math.max(0, alpha / 4)));
            g.fillOval(ix1 - rad, iy1 - rad, rad * 2, rad * 2);

            g.setColor(new Color(outerColor.getRed(), outerColor.getGreen(), outerColor.getBlue(), alpha));
            g.setStroke(new BasicStroke(Math.max(2.0f, (float) (thickness * pct))));
            g.drawOval(ix1 - rad, iy1 - rad, rad * 2, rad * 2);

            g.setColor(new Color(coreColor.getRed(), coreColor.getGreen(), coreColor.getBlue(), alpha));
            g.setStroke(new BasicStroke(Math.max(1.2f, (float) (thickness * 0.42 * pct))));
            g.drawOval(ix1 - innerRad, iy1 - innerRad, innerRad * 2, innerRad * 2);
            g.setStroke(old);
            return;
        }

        int ix2 = (int) Math.round(x2 - camX);
        int iy2 = (int) Math.round(y2 - camY);

        g.setColor(new Color(outerColor.getRed(), outerColor.getGreen(), outerColor.getBlue(), alpha));
        g.setStroke(new BasicStroke(Math.max(1.5f, (float) (thickness * pct)), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(ix1, iy1, ix2, iy2);

        g.setColor(new Color(coreColor.getRed(), coreColor.getGreen(), coreColor.getBlue(), alpha));
        g.setStroke(new BasicStroke(Math.max(1.0f, (float) (thickness * 0.45 * pct)), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(ix1, iy1, ix2, iy2);
        g.setStroke(old);
    }
}
