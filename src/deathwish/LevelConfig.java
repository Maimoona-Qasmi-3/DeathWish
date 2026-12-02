package deathwish;

import java.awt.Color;

public class LevelConfig {
    private final int levelNumber;
    private final String levelName;
    private final String hazardName;
    private final String setpieceDescription;
    private final int maxFairies;
    private final Color backgroundColor;
    private final Color platformColor;
    private final Color hazardColor;
    private final String backgroundAsset;
    private final String checkpointRoomAsset;
    private final String setpieceRoomAsset;

    public LevelConfig(
            int levelNumber,
            String levelName,
            String hazardName,
            String setpieceDescription,
            int maxFairies,
            Color backgroundColor,
            Color platformColor,
            Color hazardColor,
            String backgroundAsset,
            String checkpointRoomAsset,
            String setpieceRoomAsset) {
        this.levelNumber = levelNumber;
        this.levelName = levelName;
        this.hazardName = hazardName;
        this.setpieceDescription = setpieceDescription;
        this.maxFairies = maxFairies;
        this.backgroundColor = backgroundColor;
        this.platformColor = platformColor;
        this.hazardColor = hazardColor;
        this.backgroundAsset = backgroundAsset;
        this.checkpointRoomAsset = checkpointRoomAsset;
        this.setpieceRoomAsset = setpieceRoomAsset;
    }

    public static LevelConfig forLevel(int levelNumber) {
        switch (levelNumber) {
            case 1:
                return new LevelConfig(
                        1,
                        "Level 1: Open Fields",
                        "Sharp Rocks & Poison Bushes",
                        "Max triggers an ancient falling oak tree upon himself...",
                        3,
                        new Color(22, 32, 28),
                        new Color(74, 108, 78),
                        new Color(190, 62, 62),
                        "backgrounds/bg_open_fields.png",
                        "rooms/fields_checkpoint_room.png",
                        "rooms/fields_setpiece_room.png");
            case 2:
                return new LevelConfig(
                        2,
                        "Level 2: Cityscape",
                        "Electrified Steel Rods",
                        "Max leaps from the skyscraper ledge into the neon abyss...",
                        4,
                        new Color(20, 22, 36),
                        new Color(78, 86, 112),
                        new Color(56, 189, 248),
                        "backgrounds/bg_city.png",
                        "rooms/city_checkpoint_room.png",
                        "rooms/city_setpiece_room.png");
            case 3:
                return new LevelConfig(
                        3,
                        "Level 3: Nuclear Research Facility",
                        "Toxic Acid Vats",
                        "Max detonates the containment core at point-blank range...",
                        5,
                        new Color(20, 28, 22),
                        new Color(72, 84, 76),
                        new Color(132, 204, 22),
                        "backgrounds/bg_nuclear_facility.png",
                        "rooms/nuclear_checkpoint_room.png",
                        "rooms/nuclear_setpiece_room.png");
            case 4:
            default:
                return new LevelConfig(
                        4,
                        "Level 4: Hell",
                        "Molten Lava",
                        "Cora awaits at the obsidian altar to claim Max's soul.",
                        2,
                        new Color(34, 14, 18),
                        new Color(92, 43, 46),
                        new Color(239, 68, 68),
                        "backgrounds/bg_gates_of_hell.png",
                        "rooms/hell_checkpoint_room.png",
                        "rooms/hell_setpiece_room.png");
        }
    }

    public int getLevelNumber() {
        return levelNumber;
    }

    public String getLevelName() {
        return levelName;
    }

    public String getHazardName() {
        return hazardName;
    }

    public String getSetpieceDescription() {
        return setpieceDescription;
    }

    public int getMaxFairies() {
        return maxFairies;
    }

    public Color getBackgroundColor() {
        return backgroundColor;
    }

    public Color getPlatformColor() {
        return platformColor;
    }

    public Color getHazardColor() {
        return hazardColor;
    }

    public String getBackgroundAsset() {
        return backgroundAsset;
    }

    public String getCheckpointRoomAsset() {
        return checkpointRoomAsset;
    }

    public String getSetpieceRoomAsset() {
        return setpieceRoomAsset;
    }
}