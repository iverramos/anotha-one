package entities;

import rendering.SpriteManager;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;

/**
 * Han's Dungeon Diner stall.
 * Allows buying delicious food buffs with gold.
 */
public final class FoodCart {
    private final double x, y;
    private final SpriteManager sprites;
    private double animTimer;

    public FoodCart(SpriteManager sprites, double x, double y) {
        this.sprites = sprites;
        this.x = x;
        this.y = y;
    }

    public boolean isPlayerNearby(double playerX, double playerY) {
        double dist = Math.hypot(playerX - (x + 32), playerY - (y + 32));
        return dist < 80;
    }

    public void update(double dt) {
        animTimer += dt * 8.0;
    }

    public void render(Graphics2D g, int camX, int camY, double playerX, double playerY) {
        int rx = (int) Math.round(x - camX);
        int ry = (int) Math.round(y - camY);

        BufferedImage[] frames = sprites.sprite("food_cart");
        int f = ((int) animTimer) % Math.max(1, frames.length);
        BufferedImage img = frames[f];
        g.drawImage(img, rx, ry, null);
    }

    public double getX() { return x; }
    public double getY() { return y; }

    public Rectangle getBounds() {
        return new Rectangle((int) x, (int) y, 64, 64);
    }
}
