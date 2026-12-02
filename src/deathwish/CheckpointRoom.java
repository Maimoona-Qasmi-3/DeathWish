package deathwish;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import deathwish.BiomeVisuals.Biome;

public class CheckpointRoom {

    private final int levelNumber;
    private final Biome biome;
    private final int roomWidth;
    private final int roomHeight;
    private final int floorY;

    private final int sanctuaryCenterX;
    private final Rectangle sanctuaryTriggerZone;
    private final Rectangle goldenExitDoor;
    private final List<Rectangle> solidPlatforms;

    private boolean checkpointActivated;
    private float activationBannerTimer;

    public CheckpointRoom(int levelNumber, int roomWidth, int roomHeight) {
        this.levelNumber = levelNumber;
        this.biome = Biome.fromLevel(levelNumber);
        this.roomWidth = roomWidth;
        this.roomHeight = roomHeight;
        this.floorY = roomHeight - 68;

        // Align spawn & checkpoint shrine directly with the background sanctuary pad in the center
        this.sanctuaryCenterX = roomWidth / 2;
        this.sanctuaryTriggerZone = new Rectangle(sanctuaryCenterX - 52, floorY - 56, 104, 56);

        // Golden exit door on the far right leading into the main Game Room
        this.goldenExitDoor = new Rectangle(roomWidth - 118, floorY - 78, 42, 78);

        // Only the continuous ground floor is solid—no left pod, no floating middle platform blocking the shrine
        this.solidPlatforms = new ArrayList<>();
        this.solidPlatforms.add(new Rectangle(0, floorY, roomWidth, roomHeight - floorY));

        this.checkpointActivated = true;
        this.activationBannerTimer = 3.0f;
    }

    public int getSpawnX(int playerWidth) {
        return sanctuaryCenterX - (playerWidth / 2);
    }

    public int getSpawnY(int playerHeight) {
        return floorY - playerHeight;
    }

    public int getFloorY() {
        return floorY;
    }

    public Rectangle getSanctuaryTriggerZone() {
        return sanctuaryTriggerZone;
    }

    public Rectangle getGoldenExitDoor() {
        return goldenExitDoor;
    }

    public List<Rectangle> getSolidPlatforms() {
        return solidPlatforms;
    }

    public void update(double dt, Rectangle playerBounds) {
        if (activationBannerTimer > 0f) {
            activationBannerTimer = Math.max(0f, activationBannerTimer - (float) dt);
        }
        if (playerBounds != null && sanctuaryTriggerZone.intersects(playerBounds)) {
            checkpointActivated = true;
        }
    }

    public boolean isPlayerAtExitDoor(Rectangle playerBounds) {
        return playerBounds != null && goldenExitDoor.intersects(playerBounds);
    }

    public void render(Graphics2D g2) {
        // 1. Atmospheric separation wash so background architecture sits cleanly behind foreground entities
        BiomeVisuals.renderAtmosphereWash(g2, biome, roomWidth, roomHeight);

        // 2. Sanctuary light column & rising motes aligned with the central shrine artwork
        BiomeVisuals.renderSanctuaryAura(g2, biome, sanctuaryCenterX, floorY);

        // 3. Solid procedural ground floor aligned with the visual horizon
        for (Rectangle floor : solidPlatforms) {
            BiomeVisuals.renderPlatform(g2, biome, floor.x, floor.y, floor.width, floor.height, true);
        }

        // 4. Golden exit door on the right
        renderGoldenDoor(g2);

        // 5. Subtle diegetic shrine label over the central pad
        g2.setFont(new Font("Monospaced", Font.BOLD, 12));
        String label = checkpointActivated ? "[ CHECKPOINT SAVED ]" : "[ SANCTUARY SHRINE ]";
        int textW = g2.getFontMetrics().stringWidth(label);
        g2.setColor(new Color(0, 0, 0, 165));
        g2.fillRoundRect(sanctuaryCenterX - textW / 2 - 8, floorY - 98, textW + 16, 20, 6, 6);
        g2.setColor(new Color(195, 255, 190));
        g2.drawString(label, sanctuaryCenterX - textW / 2, floorY - 84);
    }

    private void renderGoldenDoor(Graphics2D g2) {
        int dx = goldenExitDoor.x;
        int dy = goldenExitDoor.y;
        int dw = goldenExitDoor.width;
        int dh = goldenExitDoor.height;

        g2.setColor(new Color(255, 215, 75, 55));
        g2.fillRoundRect(dx - 6, dy - 6, dw + 12, dh + 8, 8, 8);

        g2.setColor(new Color(148, 114, 34, 215));
        g2.fillRect(dx, dy, dw, dh);

        g2.setColor(new Color(245, 208, 88));
        g2.drawRect(dx, dy, dw, dh);
        g2.drawRect(dx + 3, dy + 3, dw - 6, dh - 6);
    }
}
