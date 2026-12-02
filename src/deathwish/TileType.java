package deathwish;

public enum TileType {
    EMPTY,
    SOLID,
    PLATFORM,
    DAMAGE,
    WALL,
    FAIRY_SPAWN,
    DOOR;

    public boolean isSolid() {
        return this == SOLID || this == PLATFORM || this == WALL;
    }
}
