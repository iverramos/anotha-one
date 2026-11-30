package tools;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Imports, composites, and adapts the high-detail pixel art from
 * "New Sprites" (GandalfHardcore Character & Platformer Asset Packs) into
 * the game's assets/ directory.
 */
public final class GandalfAssetImporter {
    private static final Path PACK_ROOT = Path.of("New Sprites");
    private static final Path CHAR_DIR  = PACK_ROOT.resolve("GandalfHardcore Character Asset Pack");
    private static final Path PLAT_DIR  = PACK_ROOT.resolve("GandalfHardcore FREE Platformer Assets");

    private GandalfAssetImporter() {}

    public static boolean isAvailable() {
        return Files.exists(CHAR_DIR) && Files.exists(PLAT_DIR);
    }

    public static void importAll(Path assetRoot) throws IOException {
        if (!isAvailable()) return;

        importHeroSheet(assetRoot.resolve("sprites/player/player.png"));
        importTorchSheet(assetRoot.resolve("sprites/items/torch.png"));
        importFoodCartSheet(assetRoot.resolve("sprites/items/food_cart.png"));
        importPortalSheet(assetRoot.resolve("sprites/items/portal.png"));
        importParallaxBackgrounds(assetRoot);
    }

    /**
     * Composites Male Skin + Blue Pants + Blue Shirt + Boots + Male Hair (each 800x448, 80x64 cells)
     * into a 10-frame 480x48 horizontal strip matching Player's animation indices:
     * 0..5 = Run cycle, 6 = Idle, 7 = Jump, 8 = Fall, 9 = Dash (with cyan after-trail).
     */
    private static void importHeroSheet(Path out) throws IOException {
        BufferedImage skin  = ImageIO.read(CHAR_DIR.resolve("Character skin colors/Male Skin1.png").toFile());
        BufferedImage pants = ImageIO.read(CHAR_DIR.resolve("Male Clothing/Blue Pants.png").toFile());
        BufferedImage shirt = ImageIO.read(CHAR_DIR.resolve("Male Clothing/Blue Shirt v2.png").toFile());
        BufferedImage boots = ImageIO.read(CHAR_DIR.resolve("Male Clothing/Boots.png").toFile());
        BufferedImage hair  = ImageIO.read(CHAR_DIR.resolve("Male Hair/Male Hair1.png").toFile());

        BufferedImage composite = new BufferedImage(800, 448, BufferedImage.TYPE_INT_ARGB);
        Graphics2D cg = composite.createGraphics();
        cg.drawImage(skin, 0, 0, null);
        cg.drawImage(pants, 0, 0, null);
        cg.drawImage(boots, 0, 0, null);
        cg.drawImage(shirt, 0, 0, null);
        cg.drawImage(hair, 0, 0, null);
        cg.dispose();

        // Output: 10 frames of 48x48 (crop [16, 16, 48, 48] from each 80x64 cell)
        BufferedImage strip = new BufferedImage(480, 48, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = strip.createGraphics();

        // 0..5: Run cycle (Row 2, cols 0..5)
        for (int f = 0; f < 6; f++) {
            copyCell(composite, f, 2, g, f * 48);
        }
        // 6: Idle (Row 0, col 0)
        copyCell(composite, 0, 0, g, 6 * 48);
        // 7: Jump (Row 3, col 1)
        copyCell(composite, 1, 3, g, 7 * 48);
        // 8: Fall (Row 4, col 1)
        copyCell(composite, 1, 4, g, 8 * 48);
        // 9: Dash (Row 2, col 4 with cyan motion-blur aura)
        copyCell(composite, 4, 2, g, 9 * 48);
        g.dispose();

        // Add subtle cyan dash streaks on frame 9
        int ox = 9 * 48;
        for (int y = 12; y < 44; y += 3) {
            for (int x = 2; x < 16; x++) {
                if ((x + y) % 2 == 0 && strip.getRGB(ox + x, y) == 0) {
                    strip.setRGB(ox + x, y, (x < 8) ? 0x881897b8 : 0xCC96f2ff);
                }
            }
        }

        ImageIO.write(strip, "png", out.toFile());
    }

    private static void copyCell(BufferedImage src, int col, int row, Graphics2D dst, int dstX) {
        int sx = col * 80 + 16;
        int sy = row * 64 + 16;
        dst.drawImage(src, dstX, 0, dstX + 48, 48, sx, sy, sx + 48, sy + 48, null);
    }

    /** Extracts Row 2 (6 frames of 32x32 wall-bracketed lit torches) from Torch.png (192x128). */
    private static void importTorchSheet(Path out) throws IOException {
        BufferedImage torchSheet = ImageIO.read(PLAT_DIR.resolve("Torch.png").toFile());
        BufferedImage outImg = new BufferedImage(192, 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = outImg.createGraphics();
        g.drawImage(torchSheet, 0, 0, 192, 32, 0, 64, 192, 96, null);
        g.dispose();
        ImageIO.write(outImg, "png", out.toFile());
    }

    /** Copies animated 12-frame Cooking area.png (768x64) for Han's Diner. */
    private static void importFoodCartSheet(Path out) throws IOException {
        BufferedImage cook = ImageIO.read(PLAT_DIR.resolve("Cooking area.png").toFile());
        ImageIO.write(cook, "png", out.toFile());
    }

    /** Copies animated 10-frame Portal sheet (640x64). */
    private static void importPortalSheet(Path out) throws IOException {
        BufferedImage portal = ImageIO.read(PLAT_DIR.resolve("Animated Sprites/GandalfHardcore Portal sheet.png").toFile());
        ImageIO.write(portal, "png", out.toFile());
    }

    /**
     * Patches real GandalfHardcore 16x16 tiles (grass/dirt/autumn/ice & wooden platforms)
     * into the standardized 256x32 biome tileset slots so autotiling works seamlessly.
     */
    public static void patchBiomeTileset(BufferedImage tileset, String biomeName) {
        if (!isAvailable()) return;
        try {
            BufferedImage floor2 = ImageIO.read(PLAT_DIR.resolve("Floor Tiles2.png").toFile());
            BufferedImage other2 = ImageIO.read(PLAT_DIR.resolve("Other Tiles2.png").toFile());

            Graphics2D g = tileset.createGraphics();

            if (!"DUNGEON".equals(biomeName) && !"CASTLE".equals(biomeName)) {
                int rowOffset = 0; // 0 = green/forest/village, 12*16 = autumn/ruins, 24*16 = winter/ice
                if ("RUINS".equals(biomeName)) rowOffset = 12 * 16;
                else if ("UNDERGROUND".equals(biomeName)) rowOffset = 24 * 16;

                // Forest / Village / Ruins / Underground surface & earth blocks from Floor Tiles2.png
                drawSub(g, floor2, 16, rowOffset, 1 * 16, 0);       // 1: Surface Floor A
                drawSub(g, floor2, 32, rowOffset, 10 * 16, 0);      // 10: Surface Floor B
                drawSub(g, floor2, 48, rowOffset, 11 * 16, 0);      // 11: Surface Floor C
                drawSub(g, floor2, 0, rowOffset, 12 * 16, 0);       // 12: Left corner
                drawSub(g, floor2, 80, rowOffset, 13 * 16, 0);      // 13: Right corner
                drawSub(g, floor2, 16, rowOffset + 16, 0, 0);       // 0: Wall A
                drawSub(g, floor2, 32, rowOffset + 16, 14 * 16, 0); // 14: Wall B
                drawSub(g, floor2, 16, rowOffset + 32, 2 * 16, 0);  // 2: Subsurface A
                drawSub(g, floor2, 32, rowOffset + 32, 15 * 16, 0); // 15: Subsurface B
            }

            // Tile 3: Single crisp wooden one-way platform plank (top 8px of Other Tiles2 (32, 192))
            g.setComposite(java.awt.AlphaComposite.Src);
            g.setColor(new Color(0, true));
            g.fillRect(3 * 16, 0, 16, 16);
            g.setComposite(java.awt.AlphaComposite.SrcOver);
            g.drawImage(other2, 3 * 16, 0, 3 * 16 + 16, 8, 32, 192, 48, 200, null);

            g.dispose();
        } catch (IOException ignored) {
        }
    }

    private static void drawSub(Graphics2D g, BufferedImage src, int sx, int sy, int dx, int dy) {
        if (sx + 16 <= src.getWidth() && sy + 16 <= src.getHeight()) {
            g.drawImage(src, dx, dy, dx + 16, dy + 16, sx, sy, sx + 16, sy + 16, null);
        }
    }

    /** Composites layered GandalfHardcore parallax backgrounds into 480x540 (far=top, near=bottom). */
    private static void importParallaxBackgrounds(Path assetRoot) throws IOException {
        Path normDir = PLAT_DIR.resolve("GandalfHardcore Background layers/Normal BG");
        Path autDir  = PLAT_DIR.resolve("GandalfHardcore Background layers/Autumn BG");
        Path winDir  = PLAT_DIR.resolve("GandalfHardcore Background layers/Winter BG");

        if (Files.exists(normDir)) {
            buildParallaxPair(normDir, "GandalfHardcore Background layers_layer 5.png",
                    "GandalfHardcore Background layers_layer 3.png",
                    assetRoot.resolve("backgrounds/town/parallax.png"));
            buildParallaxPair(normDir, "GandalfHardcore Background layers_layer 4.png",
                    "GandalfHardcore Background layers_layer 2.png",
                    assetRoot.resolve("backgrounds/forest/parallax.png"));
        }
        if (Files.exists(winDir)) {
            buildParallaxPair(winDir, "GandalfHardcore Background layers_layer 5.png",
                    "GandalfHardcore Background layers_layer 3.png",
                    assetRoot.resolve("backgrounds/dungeon/parallax.png"));
        } else if (Files.exists(autDir)) {
            buildParallaxPair(autDir, "GandalfHardcore Background layers_layer 5.png",
                    "GandalfHardcore Background layers_layer 3.png",
                    assetRoot.resolve("backgrounds/dungeon/parallax.png"));
        }
    }

    private static void buildParallaxPair(Path dir, String farFile, String nearFile, Path out) throws IOException {
        Path farP = dir.resolve(farFile);
        Path nearP = dir.resolve(nearFile);
        if (!Files.exists(farP) || !Files.exists(nearP)) return;

        BufferedImage far = ImageIO.read(farP.toFile());
        BufferedImage near = ImageIO.read(nearP.toFile());
        BufferedImage res = new BufferedImage(480, 540, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = res.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(far, 0, 0, 480, 270, 0, 76, 480, 346, null);
        g.drawImage(near, 0, 270, 480, 540, 0, 76, 480, 346, null);
        g.dispose();
        ImageIO.write(res, "png", out.toFile());
    }
}
