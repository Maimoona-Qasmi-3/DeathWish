package deathwish;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class LevelGenerator {
    private final Random random;
    private final int width;
    private final int height;
    private final int levelNumber;

    public LevelGenerator(long seed, int width, int height, int levelNumber) {
        this.random = new Random(seed);
        this.width = width;
        this.height = height;
        this.levelNumber = levelNumber;
    }

    public TileType[][] generate() {
        for (int attempt = 0; attempt < 24; attempt++) {
            TileType[][] candidate = generateCandidate();
            if (PathValidator.isValid(candidate, width, height)) {
                return candidate;
            }
        }
        return fallbackLayout();
    }

    private TileType[][] generateCandidate() {
        TileType[][] tiles = emptyGrid();

        for (int column = 0; column < width; column++) {
            tiles[height - 1][column] = TileType.SOLID;
        }

        int floorTop = height - 2;
        for (int column = 7; column < width - 6;) {
            int gap = random.nextInt(3) + 2;
            column += gap;
            if (column >= width - 6) {
                break;
            }
            int platformWidth = random.nextInt(4) + 3;
            int row = random.nextInt(5) + 7;
            row = Math.min(row, floorTop - 1);
            for (int x = column; x < Math.min(width - 1, column + platformWidth); x++) {
                tiles[row][x] = TileType.PLATFORM;
            }

            if (levelNumber >= 2 && random.nextInt(4) == 0) {
                int wallRow = row - 1;
                if (wallRow > 3) {
                    tiles[wallRow][column] = TileType.WALL;
                }
            }
        }

        int firstHazard = 8 + random.nextInt(4);
        int secondHazard = 21 + random.nextInt(5);
        placeHazardStrip(tiles, firstHazard, 4);
        placeHazardStrip(tiles, secondHazard, 5);

        int spawnCount = Math.min(levelNumber + 1, 4);
        for (int i = 0; i < spawnCount; i++) {
            int column = 5 + random.nextInt(width - 12);
            int row = findStandingRowBelow(tiles, column);
            if (row > 1) {
                tiles[row - 1][column] = TileType.FAIRY_SPAWN;
            }
        }

        tiles[10][1] = TileType.DOOR;
        tiles[10][2] = TileType.DOOR;
        tiles[5][width - 3] = TileType.DOOR;
        tiles[6][width - 3] = TileType.DOOR;
        return tiles;
    }

    private void placeHazardStrip(TileType[][] tiles, int start, int length) {
        for (int column = start; column < Math.min(width - 1, start + length); column++) {
            if (tiles[height - 2][column] == TileType.EMPTY) {
                tiles[height - 2][column] = TileType.DAMAGE;
            }
        }
    }

    private int findStandingRowBelow(TileType[][] tiles, int column) {
        for (int row = height - 2; row >= 3; row--) {
            if (tiles[row][column] == TileType.PLATFORM) {
                return row;
            }
        }
        return height - 1;
    }

    private TileType[][] emptyGrid() {
        TileType[][] tiles = new TileType[height][width];
        for (int row = 0; row < height; row++) {
            for (int column = 0; column < width; column++) {
                tiles[row][column] = TileType.EMPTY;
            }
        }
        return tiles;
    }

    private TileType[][] fallbackLayout() {
        TileType[][] tiles = emptyGrid();
        for (int column = 0; column < width; column++) {
            tiles[height - 1][column] = TileType.SOLID;
        }
        int[][] platforms = {
            {0, 12, 5}, {6, 10, 5}, {13, 9, 5},
            {20, 10, 5}, {27, 8, 5}, {34, 7, 6}
        };
        for (int[] platform : platforms) {
            for (int x = platform[0]; x < platform[0] + platform[2] && x < width; x++) {
                tiles[platform[1]][x] = TileType.PLATFORM;
            }
        }
        for (int column = 8; column <= 13; column++) {
            tiles[height - 2][column] = TileType.DAMAGE;
        }
        for (int column = 22; column <= 26; column++) {
            tiles[height - 2][column] = TileType.DAMAGE;
        }
        tiles[10][1] = TileType.DOOR;
        tiles[10][2] = TileType.DOOR;
        tiles[5][width - 3] = TileType.DOOR;
        tiles[6][width - 3] = TileType.DOOR;
        return tiles;
    }

    public List<int[]> getFairySpawnPositions(TileType[][] tiles) {
        List<int[]> positions = new ArrayList<>();
        for (int row = 0; row < height; row++) {
            for (int column = 0; column < width; column++) {
                if (tiles[row][column] == TileType.FAIRY_SPAWN) {
                    positions.add(new int[]{column, row});
                }
            }
        }
        return positions;
    }
}
