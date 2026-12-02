package deathwish;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
import java.util.List;

import deathwish.BiomeVisuals.Biome;

public class GameRoomRenderer {

    public static void renderRoomLayer(
            Graphics2D g2,
            Image backgroundImage,
            int levelNumber,
            int screenWidth,
            int screenHeight,
            Rectangle groundFloor,
            List<Rectangle> floatingPlatforms) {

        Biome biome = Biome.fromLevel(levelNumber);

        // 1. Draw raw background artwork
        if (backgroundImage != null) {
            g2.drawImage(backgroundImage, 0, 0, screenWidth, screenHeight, null);
        } else {
            g2.setColor(new Color(16, 18, 24));
            g2.fillRect(0, 0, screenWidth, screenHeight);
        }

        // 2. Apply atmospheric depth wash & edge vignette to push background scenery back
        BiomeVisuals.renderAtmosphereWash(g2, biome, screenWidth, screenHeight);

        // 3. Render solid ground floor with horizon separation shadow
        if (groundFloor != null) {
            BiomeVisuals.renderPlatform(
                g2,
                biome,
                groundFloor.x,
                groundFloor.y,
                groundFloor.width,
                groundFloor.height,
                true
            );
        }

        // 4. Render all elevated platforms using biome-matched procedural tiles, rim lighting, and contact shadows
        if (floatingPlatforms != null) {
            for (Rectangle plat : floatingPlatforms) {
                BiomeVisuals.renderPlatform(
                    g2,
                    biome,
                    plat.x,
                    plat.y,
                    plat.width,
                    plat.height,
                    false
                );
            }
        }
    }
}
