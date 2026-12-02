package deathwish;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.RoundRectangle2D;
import java.util.Random;

public class BiomeVisuals {

    public enum Biome {
        OPEN_FIELDS(1),
        CITYSCAPE(2),
        NUCLEAR_FACILITY(3),
        HELL(4);

        public final int levelIndex;

        Biome(int levelIndex) {
            this.levelIndex = levelIndex;
        }

        public static Biome fromLevel(int level) {
            switch (level) {
                case 1: return OPEN_FIELDS;
                case 2: return CITYSCAPE;
                case 3: return NUCLEAR_FACILITY;
                case 4: return HELL;
                default: return OPEN_FIELDS;
            }
        }
    }

    public static void renderAtmosphereWash(Graphics2D g2, Biome biome, int width, int height) {
        Color topWash;
        Color bottomWash;
        Color vignetteColor;

        switch (biome) {
            case OPEN_FIELDS:
                topWash = new Color(210, 232, 215, 34);
                bottomWash = new Color(26, 44, 30, 56);
                vignetteColor = new Color(14, 24, 16, 75);
                break;
            case CITYSCAPE:
                topWash = new Color(18, 28, 48, 68);
                bottomWash = new Color(10, 14, 26, 86);
                vignetteColor = new Color(6, 9, 18, 110);
                break;
            case NUCLEAR_FACILITY:
                topWash = new Color(16, 36, 22, 54);
                bottomWash = new Color(8, 18, 12, 82);
                vignetteColor = new Color(4, 12, 8, 105);
                break;
            case HELL:
            default:
                topWash = new Color(56, 12, 10, 62);
                bottomWash = new Color(22, 4, 4, 92);
                vignetteColor = new Color(18, 2, 2, 120);
                break;
        }

        Paint oldPaint = g2.getPaint();
        g2.setPaint(new GradientPaint(0, 0, topWash, 0, height, bottomWash));
        g2.fillRect(0, 0, width, height);

        int edgeSize = Math.max(60, width / 10);
        g2.setPaint(new GradientPaint(0, 0, vignetteColor, edgeSize, 0, new Color(0, 0, 0, 0)));
        g2.fillRect(0, 0, edgeSize, height);

        g2.setPaint(new GradientPaint(width - edgeSize, 0, new Color(0, 0, 0, 0), width, 0, vignetteColor));
        g2.fillRect(width - edgeSize, 0, edgeSize, height);

        g2.setPaint(oldPaint);
    }

    public static void renderPlatform(Graphics2D g2, Biome biome, int x, int y, int width, int height, boolean isFloor) {
        int renderHeight = isFloor ? Math.max(height, 44) : Math.max(height, 22);
        renderContactShadow(g2, x, y, width, renderHeight, isFloor);

        switch (biome) {
            case OPEN_FIELDS:
                renderOpenFieldsPlatform(g2, x, y, width, renderHeight, isFloor);
                break;
            case CITYSCAPE:
                renderCityscapePlatform(g2, x, y, width, renderHeight, isFloor);
                break;
            case NUCLEAR_FACILITY:
                renderNuclearPlatform(g2, x, y, width, renderHeight, isFloor);
                break;
            case HELL:
                renderHellPlatform(g2, x, y, width, renderHeight, isFloor);
                break;
        }
    }

    private static void renderContactShadow(Graphics2D g2, int x, int y, int width, int height, boolean isFloor) {
        if (isFloor) {
            g2.setColor(new Color(0, 0, 0, 145));
            g2.fillRect(x, y - 4, width, 6);
            return;
        }
        Paint oldPaint = g2.getPaint();
        int shadowDepth = 16;
        g2.setPaint(new GradientPaint(
            x, y + height - 2, new Color(0, 0, 0, 150),
            x, y + height + shadowDepth, new Color(0, 0, 0, 0)
        ));
        g2.fillRect(x + 4, y + height - 2, Math.max(1, width - 8), shadowDepth);
        g2.setPaint(oldPaint);
    }

    private static void renderOpenFieldsPlatform(Graphics2D g2, int x, int y, int width, int height, boolean isFloor) {
        Random rng = new Random((long) x * 31L + y * 17L + width);

        // Beveled mossy stone body
        Paint oldPaint = g2.getPaint();
        g2.setPaint(new GradientPaint(x, y, new Color(76, 82, 72), x, y + height, new Color(36, 42, 35)));
        g2.fillRoundRect(x, y + 3, width, height - 3, 6, 6);
        g2.setPaint(oldPaint);

        // Stone block seams and cracks
        g2.setColor(new Color(26, 31, 26, 180));
        int blockW = 28;
        for (int bx = x + blockW; bx < x + width - 8; bx += blockW) {
            g2.drawLine(bx, y + 6, bx, y + height - 3);
            if (rng.nextBoolean()) {
                g2.drawLine(bx, y + 10, bx - 4, y + 14);
            }
        }
        if (height > 26) {
            g2.drawLine(x + 3, y + height / 2, x + width - 4, y + height / 2);
        }

        // Bottom stone bevel shadow
        g2.setColor(new Color(20, 26, 20, 220));
        g2.fillRect(x + 2, y + height - 4, Math.max(1, width - 4), 4);

        // Thick turf cap with overhanging grass tufts
        g2.setColor(new Color(58, 118, 48));
        g2.fillRoundRect(x - 1, y, width + 2, 7, 4, 4);

        // Crisp 2px sunlight rim highlight
        g2.setColor(new Color(156, 224, 112));
        g2.fillRect(x + 1, y, Math.max(1, width - 2), 2);

        // Overhanging grass blades & pixel vines
        for (int gx = x + 4; gx < x + width - 6; gx += 10) {
            int tuftH = 3 + rng.nextInt(4);
            g2.setColor(new Color(44, 96, 38));
            g2.fillRect(gx, y + 6, 4, tuftH);
            if (!isFloor && rng.nextInt(5) == 0) {
                int vineLen = 8 + rng.nextInt(12);
                g2.setColor(new Color(52, 110, 44, 210));
                g2.fillRect(gx + 1, y + height - 2, 2, vineLen);
                g2.setColor(new Color(108, 178, 78, 210));
                g2.fillRect(gx + 1, y + height - 2 + vineLen, 2, 2);
            }
        }

        // Outer silhouette border
        g2.setColor(new Color(16, 22, 16));
        g2.drawRoundRect(x, y, width, height, 6, 6);
    }

    private static void renderCityscapePlatform(Graphics2D g2, int x, int y, int width, int height, boolean isFloor) {
        // Heavy dark-steel I-beam / girder
        Paint oldPaint = g2.getPaint();
        g2.setPaint(new GradientPaint(x, y, new Color(58, 66, 82), x, y + height, new Color(24, 28, 38)));
        g2.fillRect(x, y, width, height);
        g2.setPaint(oldPaint);

        // Top deck plate & crisp moonlight rim
        g2.setColor(new Color(86, 98, 120));
        g2.fillRect(x, y, width, 5);
        g2.setColor(new Color(168, 202, 245));
        g2.fillRect(x, y, width, 2);

        // Hazard stripe trim along upper flange
        int stripeY = y + 5;
        int stripeH = 4;
        g2.setColor(new Color(28, 30, 34));
        g2.fillRect(x + 2, stripeY, Math.max(1, width - 4), stripeH);
        g2.setColor(new Color(214, 166, 44, 210));
        for (int sx = x + 4; sx < x + width - 8; sx += 14) {
            g2.fillPolygon(
                new int[]{sx, sx + 6, sx + 3, sx - 3},
                new int[]{stripeY, stripeY, stripeY + stripeH, stripeY + stripeH},
                4
            );
        }

        // Recessed girder web & vertical stiffener ribs with rivets
        g2.setColor(new Color(18, 21, 30));
        g2.fillRect(x + 4, y + 10, Math.max(1, width - 8), Math.max(2, height - 14));
        for (int rx = x + 16; rx < x + width - 12; rx += 32) {
            g2.setColor(new Color(64, 73, 92));
            g2.fillRect(rx, y + 10, 4, Math.max(2, height - 14));
            g2.setColor(new Color(138, 156, 186));
            g2.fillRect(rx + 1, y + 12, 2, 2);
            if (height > 20) {
                g2.fillRect(rx + 1, y + height - 7, 2, 2);
            }
        }

        // Bottom flange & cool neon under-bounce
        g2.setColor(new Color(44, 52, 66));
        g2.fillRect(x, y + height - 4, width, 4);
        g2.setColor(new Color(72, 138, 215, 110));
        g2.fillRect(x + 2, y + height - 1, Math.max(1, width - 4), 1);

        g2.setColor(new Color(10, 12, 18));
        g2.drawRect(x, y, width, height);
    }

    private static void renderNuclearPlatform(Graphics2D g2, int x, int y, int width, int height, boolean isFloor) {
        // Dark industrial alloy catwalk
        Paint oldPaint = g2.getPaint();
        g2.setPaint(new GradientPaint(x, y, new Color(52, 64, 54), x, y + height, new Color(22, 28, 24)));
        g2.fillRect(x, y, width, height);
        g2.setPaint(oldPaint);

        // Top walkway rim (radioactive specular edge)
        g2.setColor(new Color(152, 226, 132));
        g2.fillRect(x, y, width, 2);

        // Caution stripe band
        g2.setColor(new Color(22, 26, 22));
        g2.fillRect(x + 1, y + 3, Math.max(1, width - 2), 4);
        g2.setColor(new Color(224, 186, 36));
        for (int sx = x + 3; sx < x + width - 6; sx += 12) {
            g2.fillRect(sx, y + 3, 6, 4);
        }

        // Grated catwalk trusses
        g2.setColor(new Color(34, 44, 36));
        for (int gx = x + 8; gx < x + width - 8; gx += 16) {
            g2.drawLine(gx, y + 8, gx + 8, y + height - 4);
            g2.drawLine(gx + 8, y + 8, gx, y + height - 4);
        }

        // Blinking status LEDs along beam
        long pulse = (System.currentTimeMillis() / 450L) % 2L;
        for (int lx = x + 14; lx < x + width - 14; lx += 56) {
            g2.setColor(pulse == 0 ? new Color(110, 255, 95) : new Color(46, 120, 42));
            g2.fillRect(lx, y + height - 6, 4, 2);
        }

        g2.setColor(new Color(10, 16, 12));
        g2.drawRect(x, y, width, height);
    }

    private static void renderHellPlatform(Graphics2D g2, int x, int y, int width, int height, boolean isFloor) {
        Random rng = new Random((long) x * 43L + y * 29L + width);

        // Scorched obsidian/basalt slab
        Paint oldPaint = g2.getPaint();
        g2.setPaint(new GradientPaint(x, y, new Color(56, 30, 32), x, y + height, new Color(22, 10, 12)));
        g2.fillRoundRect(x, y, width, height, 4, 4);
        g2.setPaint(oldPaint);

        // Hot ember top rim highlight so platforms stand out cleanly against dark crimson background
        g2.setColor(new Color(255, 134, 64));
        g2.fillRect(x + 1, y, Math.max(1, width - 2), 2);
        g2.setColor(new Color(180, 58, 34));
        g2.fillRect(x + 1, y + 2, Math.max(1, width - 2), 2);

        // Glowing magma veins running through obsidian cracks
        Stroke oldStroke = g2.getStroke();
        g2.setStroke(new BasicStroke(1.5f));
        for (int vx = x + 14; vx < x + width - 16; vx += 34) {
            int midY = y + Math.max(7, height / 2);
            g2.setColor(new Color(235, 76, 24, 210));
            g2.drawLine(vx, y + 4, vx + 6, midY);
            g2.drawLine(vx + 6, midY, vx + 2, y + height - 3);
            g2.setColor(new Color(255, 205, 92, 220));
            g2.fillRect(vx + 5, midY - 1, 2, 2);
        }
        g2.setStroke(oldStroke);

        // Jagged basalt underside & ember drips
        if (!isFloor) {
            for (int jx = x + 6; jx < x + width - 10; jx += 14) {
                int toothH = 2 + rng.nextInt(4);
                g2.setColor(new Color(28, 12, 14));
                g2.fillPolygon(
                    new int[]{jx, jx + 8, jx + 4},
                    new int[]{y + height, y + height, y + height + toothH},
                    3
                );
                if (rng.nextInt(4) == 0) {
                    g2.setColor(new Color(255, 110, 38, 220));
                    g2.fillRect(jx + 3, y + height + toothH, 2, 2);
                }
            }
        }

        g2.setColor(new Color(14, 5, 6));
        g2.drawRoundRect(x, y, width, height, 4, 4);
    }

    public static void renderSanctuaryAura(Graphics2D g2, Biome biome, int centerX, int floorY) {
        Color coreColor;
        Color outerGlow;

        switch (biome) {
            case OPEN_FIELDS:
                coreColor = new Color(115, 255, 145, 175);
                outerGlow = new Color(65, 220, 105, 0);
                break;
            case CITYSCAPE:
                coreColor = new Color(90, 215, 255, 180);
                outerGlow = new Color(40, 155, 240, 0);
                break;
            case NUCLEAR_FACILITY:
                coreColor = new Color(155, 255, 85, 180);
                outerGlow = new Color(95, 215, 45, 0);
                break;
            case HELL:
            default:
                coreColor = new Color(255, 125, 65, 180);
                outerGlow = new Color(220, 55, 25, 0);
                break;
        }

        Paint oldPaint = g2.getPaint();
        int beamW = 84;
        int beamH = 74;
        g2.setPaint(new GradientPaint(
            centerX, floorY, coreColor,
            centerX, floorY - beamH, outerGlow
        ));
        g2.fillRect(centerX - beamW / 2, floorY - beamH, beamW, beamH);

        // Rising sanctuary motes synced with the background shrine pad
        long t = System.currentTimeMillis();
        for (int i = 0; i < 8; i++) {
            double cycle = ((t + i * 240L) % 1800L) / 1800.0;
            int px = centerX - 30 + ((i * 19) % 60);
            int py = (int) (floorY - 6 - cycle * 64);
            int alpha = (int) ((1.0 - cycle) * 210);
            g2.setColor(new Color(coreColor.getRed(), coreColor.getGreen(), coreColor.getBlue(), Math.max(0, alpha)));
            g2.fillRect(px, py, 3, 3);
        }
        g2.setPaint(oldPaint);
    }
}
