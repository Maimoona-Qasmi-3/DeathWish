package deathwish;

import deathwish.BiomeVisuals.Biome;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Random;

public class World {
    public static final int TILE_SIZE = 32;
    public static final int WORLD_WIDTH = 40;
    public static final int WORLD_HEIGHT = 16;

    // Max's verified jump capabilities (Single jump = ~2.4 tiles, Double jump = ~5.7 tiles)
    private static final int MAX_JUMP_UP_TILES = 5;
    private static final int MAX_JUMP_GAP_TILES = 6;
    private static final int MAX_DROP_GAP_TILES = 8;
    private static final int MAX_GENERATION_ATTEMPTS = 60;

    private static class PropPlacement {
        final String assetPath;
        final int x;
        final int y;
        final int width;
        final int height;

        PropPlacement(String assetPath, int x, int y, int width, int height) {
            this.assetPath = assetPath;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }
    }

    private final TileType[][] tiles = new TileType[WORLD_HEIGHT][WORLD_WIDTH];
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Projectile> projectiles = new ArrayList<>();
    private final List<PropPlacement> backgroundProps = new ArrayList<>();
    private final LevelConfig levelConfig;
    private final RoomType roomType;
    private final long levelSeed;

    private int spawnX = 2 * TILE_SIZE;
    private int spawnY = 12 * TILE_SIZE;
    private Rectangle entryDoor = new Rectangle(TILE_SIZE, 11 * TILE_SIZE, TILE_SIZE, TILE_SIZE * 2);
    private Rectangle exitDoor = new Rectangle((WORLD_WIDTH - 3) * TILE_SIZE, 11 * TILE_SIZE, TILE_SIZE, TILE_SIZE * 2);
    private boolean exitReached;

    public World(LevelConfig levelConfig, RoomType roomType, long seed) {
        this.levelConfig = levelConfig;
        this.roomType = roomType;
        this.levelSeed = seed;
        buildRoom();
    }

    public int getWidth() {
        return WORLD_WIDTH * TILE_SIZE;
    }

    public int getHeight() {
        return WORLD_HEIGHT * TILE_SIZE;
    }

    public LevelConfig getLevelConfig() {
        return levelConfig;
    }

    public RoomType getRoomType() {
        return roomType;
    }

    public long getLevelSeed() {
        return levelSeed;
    }

    public int getSpawnX() {
        return spawnX;
    }

    public int getSpawnY() {
        return spawnY;
    }

    public List<Enemy> getEnemies() {
        return enemies;
    }

    public List<Projectile> getProjectiles() {
        return projectiles;
    }

    public boolean isExitReached() {
        return exitReached;
    }

    public void setExitReached(boolean reached) {
        this.exitReached = reached;
    }

    public boolean isPlayerNearExitDoor(Player player) {
        Rectangle expandedDoor = new Rectangle(exitDoor.x - 12, exitDoor.y - 12, exitDoor.width + 24, exitDoor.height + 24);
        return expandedDoor.intersects(player.getBounds());
    }

public void update(Player player) {
        if (exitReached || roomType == RoomType.SETPIECE_ROOM) {
            return;
        }

        if (touchesHazard(player.getBounds().x, player.getBounds().y, player.getWidth(), player.getHeight())) {
            player.triggerFatalDamage();
            return;
        }

        if (player.getY() > getHeight() + 64) {
            player.triggerFatalDamage();
            return;
        }

        for (Enemy enemy : enemies) {
            enemy.update(player, this);
        }

        for (Iterator<Projectile> iterator = projectiles.iterator(); iterator.hasNext();) {
            Projectile projectile = iterator.next();
            projectile.update(this);

            if (projectile.intersects(player)) {
                player.takeSleepHit(Player.FAIRY_HIT_SLEEP);
                iterator.remove();
                continue;
            }

            if (projectile.isExpired()
                    || projectile.getX() < -TILE_SIZE
                    || projectile.getX() > getWidth() + TILE_SIZE
                    || projectile.getY() < -TILE_SIZE
                    || projectile.getY() > getHeight() + TILE_SIZE) {
                iterator.remove();
            }
        }

        if ((roomType != RoomType.GAME_ROOM || levelConfig.getLevelNumber() != 4)
                && exitDoor.intersects(player.getBounds())) {
            exitReached = true;
        }
    }

    public void resetEntities(Player player) {
        projectiles.clear();
        for (Enemy enemy : enemies) {
            enemy.reset();
        }
        exitReached = false;
        player.setCheckpoint(spawnX, spawnY);
        player.respawnAtCheckpoint();
    }
    
    public void draw(Graphics2D graphics) {
        Graphics2D g2d = (Graphics2D) graphics.create();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        drawBackdrop(g2d);
        drawBackgroundProps(g2d);

        if (roomType == RoomType.GAME_ROOM) {
            drawTiles(g2d);
            drawExitDoor(g2d);
        } else if (roomType == RoomType.CHECKPOINT_ROOM) {
            drawCheckpointRoomForeground(g2d);
            drawExitDoor(g2d);
        } else {
            drawSubtleFloorBase(g2d);
        }

        g2d.dispose();
    }

    private void drawBackdrop(Graphics2D g2d) {
        int w = getWidth();
        int h = getHeight();
        Biome biome = Biome.fromLevel(levelConfig.getLevelNumber());

        g2d.setColor(levelConfig.getBackgroundColor());
        g2d.fillRect(0, 0, w, h);

        String assetPath;
        if (roomType == RoomType.CHECKPOINT_ROOM) {
            assetPath = levelConfig.getCheckpointRoomAsset();
        } else if (roomType == RoomType.SETPIECE_ROOM) {
            assetPath = levelConfig.getSetpieceRoomAsset();
        } else {
            assetPath = levelConfig.getBackgroundAsset();
        }

        BufferedImage bg = AssetLoader.getImage(assetPath);
        if (bg != null) {
            g2d.drawImage(bg, 0, 0, w, h, null);
        }

        // Phase 3A: Biome-tuned atmospheric depth wash & edge vignette to push background scenery back
        BiomeVisuals.renderAtmosphereWash(g2d, biome, w, h);
    }

    private void drawBackgroundProps(Graphics2D g2d) {
        for (PropPlacement prop : backgroundProps) {
            BufferedImage img = AssetLoader.getImage(prop.assetPath);
            if (img != null) {
                g2d.drawImage(img, prop.x, prop.y, prop.width, prop.height, null);
            }
        }
    }

    private void drawCheckpointRoomForeground(Graphics2D g2d) {
        Biome biome = Biome.fromLevel(levelConfig.getLevelNumber());
        int floorY = (WORLD_HEIGHT - 2) * TILE_SIZE;
        int sanctuaryCenterX = getWidth() / 2;

        // Render sanctuary light beam & rising motes aligned directly over the center shrine pad
        BiomeVisuals.renderSanctuaryAura(g2d, biome, sanctuaryCenterX, floorY);

        // Render solid procedural biome ground floor aligned cleanly with the visual horizon
        BiomeVisuals.renderPlatform(g2d, biome, 0, floorY, getWidth(), TILE_SIZE * 2, true);

        // Subtle diegetic shrine badge floating above the central spawn sanctuary
        g2d.setFont(new Font("Monospaced", Font.BOLD, 12));
        String label = "[ CHECKPOINT SANCTUARY ]";
        FontMetrics fm = g2d.getFontMetrics();
        int textW = fm.stringWidth(label);
        g2d.setColor(new Color(10, 12, 18, 170));
        g2d.fillRoundRect(sanctuaryCenterX - textW / 2 - 8, floorY - 96, textW + 16, 20, 6, 6);
        g2d.setColor(new Color(210, 255, 205));
        g2d.drawString(label, sanctuaryCenterX - textW / 2, floorY - 82);
    }

    private void drawSubtleFloorBase(Graphics2D g2d) {
        Biome biome = Biome.fromLevel(levelConfig.getLevelNumber());
        int floorY = (WORLD_HEIGHT - 2) * TILE_SIZE;
        BiomeVisuals.renderPlatform(g2d, biome, 0, floorY, getWidth(), TILE_SIZE * 2, true);
    }

    private void drawTiles(Graphics2D g2d) {
        int lvl = levelConfig.getLevelNumber();

        // 1. Render horizontal platforms and hazards row-by-row
        for (int row = 0; row < WORLD_HEIGHT; row++) {
            int col = 0;
            while (col < WORLD_WIDTH) {
                TileType tile = tiles[row][col];

                if (tile == TileType.SOLID || tile == TileType.PLATFORM) {
                    int runStart = col;
                    while (col < WORLD_WIDTH && (tiles[row][col] == TileType.SOLID || tiles[row][col] == TileType.PLATFORM)) {
                        col++;
                    }
                    int runLength = col - runStart;
                    drawPlatformRun(g2d, runStart, row, runLength);
                } else if (tile == TileType.DAMAGE) {
                    int runStart = col;
                    while (col < WORLD_WIDTH && tiles[row][col] == TileType.DAMAGE) {
                        col++;
                    }
                    int runLength = col - runStart;
                    drawHazardRun(g2d, runStart, row, runLength, lvl);
                } else if (tile == TileType.FAIRY_SPAWN) {
                    int px = col * TILE_SIZE;
                    int py = row * TILE_SIZE;
                    g2d.setColor(new Color(168, 85, 247, 45));
                    g2d.fillOval(px + 8, py + 8, TILE_SIZE - 16, TILE_SIZE - 16);
                    col++;
                } else {
                    col++;
                }
            }
        }

        // 2. Render vertical WALL columns as unified structures (top cap + repeating body + bottom base)
        for (int col = 0; col < WORLD_WIDTH; col++) {
            int row = 0;
            while (row < WORLD_HEIGHT) {
                if (tiles[row][col] == TileType.WALL) {
                    int runStart = row;
                    while (row < WORLD_HEIGHT && tiles[row][col] == TileType.WALL) {
                        row++;
                    }
                    drawWallRun(g2d, col, runStart, row - runStart, lvl);
                } else {
                    row++;
                }
            }
        }
    }

    /**
     * Renders a vertical wall column with a distinct top cap (grass/trim only at the top),
     * a repeating textured body in the middle, and a grounded base cap at the bottom.
     */
    private void drawWallRun(Graphics2D g2d, int col, int startRow, int heightTiles, int lvl) {
        int px = col * TILE_SIZE;
        int py = startRow * TILE_SIZE;
        int pw = TILE_SIZE;
        int ph = heightTiles * TILE_SIZE;
        Biome biome = Biome.fromLevel(lvl);

        Color bodyBase;
        Color mortarLine;
        Color highlightEdge;
        if (lvl == 1) {
            bodyBase = new Color(56, 52, 48);      // Earthy stone wall body (no grass inside)
            mortarLine = new Color(36, 33, 30);
            highlightEdge = new Color(82, 76, 70);
        } else if (lvl == 2) {
            bodyBase = new Color(42, 50, 68);      // Steel girder / concrete pillar body
            mortarLine = new Color(26, 32, 46);
            highlightEdge = new Color(74, 88, 116);
        } else if (lvl == 3) {
            bodyBase = new Color(46, 56, 50);      // Reinforced facility bulkhead
            mortarLine = new Color(28, 36, 32);
            highlightEdge = new Color(78, 94, 84);
        } else {
            bodyBase = new Color(58, 28, 32);      // Obsidian brick pillar
            mortarLine = new Color(34, 14, 18);
            highlightEdge = new Color(96, 44, 48);
        }

        g2d.setColor(bodyBase);
        g2d.fillRect(px, py, pw, ph);

        // Repeating block/panel seams per tile
        for (int i = 0; i < heightTiles; i++) {
            int tileY = py + i * TILE_SIZE;
            g2d.setColor(mortarLine);
            g2d.drawRect(px, tileY, pw - 1, TILE_SIZE - 1);
            int notchY = tileY + TILE_SIZE / 2;
            g2d.drawLine(px + 2, notchY, px + pw - 3, notchY);
            g2d.drawLine(px + (i % 2 == 0 ? 10 : 22), tileY + 2, px + (i % 2 == 0 ? 10 : 22), notchY);
        }

        // Vertical rim highlights for 3D depth
        g2d.setColor(highlightEdge);
        g2d.fillRect(px, py, 3, ph);
        g2d.setColor(new Color(0, 0, 0, 90));
        g2d.fillRect(px + pw - 3, py, 3, ph);

        // Top Cap ONLY on the topmost tile (grass overhang for Level 1, metallic/biome trim for others)
        boolean exposedTop = (startRow == 0) || !tiles[startRow - 1][col].isSolid();
        if (exposedTop) {
            BiomeVisuals.renderPlatform(g2d, biome, px, py, pw, 10, false);
        }

        // Bottom Base Cap on the lowest tile of the wall column
        int bottomRow = startRow + heightTiles - 1;
        g2d.setColor(mortarLine.darker());
        g2d.fillRect(px - 1, py + ph - 6, pw + 2, 6);
        g2d.setColor(highlightEdge);
        g2d.drawLine(px, py + ph - 6, px + pw - 1, py + ph - 6);
        if (bottomRow < WORLD_HEIGHT - 1 && !tiles[bottomRow + 1][col].isSolid()) {
            g2d.setColor(new Color(0, 0, 0, 120));
            g2d.fillRect(px + 2, py + ph, pw - 4, 4);
        }
    }

    private void drawPlatformRun(Graphics2D g2d, int startCol, int row, int lengthTiles) {
        int px = startCol * TILE_SIZE;
        int py = row * TILE_SIZE;
        int pw = lengthTiles * TILE_SIZE;
        int ph = TILE_SIZE;
        int lvl = levelConfig.getLevelNumber();
        Biome biome = Biome.fromLevel(lvl);
        boolean isBottomFloor = (row == WORLD_HEIGHT - 1);

        // Phase 3A: Always render rich beveled biome platform geometry with rim lighting & drop shadows
        BiomeVisuals.renderPlatform(g2d, biome, px, py, pw, ph, isBottomFloor);

        // Overlay crisp sprite details on top when appropriate without flattening the 3D slab depth
        BufferedImage sprite = selectPlatformSprite(lvl, lengthTiles, isBottomFloor);
        if (sprite != null && lvl != 1 && lvl != 4) {
            g2d.drawImage(sprite, px, py, pw, Math.min(ph, 24), null);
        }
    }

    private BufferedImage selectPlatformSprite(int levelNumber, int lengthTiles, boolean isBottomFloor) {
        if (levelNumber == 1) {
            if (isBottomFloor) {
                return AssetLoader.getImage("tiles_city/platform_grass_long.png");
            }
            if (lengthTiles >= 10) {
                return AssetLoader.getImage("tiles_city/platform_grass_railing.png");
            }
            if (lengthTiles >= 5) {
                return AssetLoader.getImage("tiles_city/platform_grass_medium.png");
            }
            return AssetLoader.getImage("tiles_city/platform_grass_small.png");
        } else if (levelNumber == 2) {
            return AssetLoader.getImage("tiles_city/platform_steel_hazard.png");
        } else if (levelNumber == 3) {
            if (isBottomFloor || lengthTiles >= 8) {
                return AssetLoader.getImage("tiles_nuclear/nuclear_platform_long.png");
            }
            if (lengthTiles >= 5) {
                return AssetLoader.getImage("tiles_nuclear/nuclear_platform_railing.png");
            }
            return AssetLoader.getImage("tiles_nuclear/nuclear_platform_short.png");
        } else {
            return null;
        }
    }

    private void drawHazardRun(Graphics2D g2d, int startCol, int row, int lengthTiles, int lvl) {
        int px = startCol * TILE_SIZE;
        int py = row * TILE_SIZE;
        int pw = lengthTiles * TILE_SIZE;
        int ph = TILE_SIZE;

        if (lvl == 1) {
            // Crimson warning aura + thorny bramble spikes so bushes stand out clearly against green grass/trees
            g2d.setColor(new Color(220, 38, 38, 55));
            g2d.fillRoundRect(px - 2, py + 2, pw + 4, TILE_SIZE - 2, 8, 8);

            BufferedImage bush = AssetLoader.getImage("props_nature/bush.png");
            for (int c = startCol; c < startCol + lengthTiles; c++) {
                int bx = c * TILE_SIZE;
                if (bush != null) {
                    g2d.drawImage(bush, bx - 4, py + 5, TILE_SIZE + 8, TILE_SIZE - 3, null);
                }
                g2d.setColor(new Color(185, 28, 28, 125));
                g2d.fillRoundRect(bx + 2, py + 10, TILE_SIZE - 4, TILE_SIZE - 10, 8, 8);

                g2d.setColor(new Color(248, 113, 113));
                int[] thornX1 = {bx + 5, bx + 9, bx + 13};
                int[] thornY1 = {py + 15, py + 6, py + 15};
                g2d.fillPolygon(thornX1, thornY1, 3);

                int[] thornX2 = {bx + 18, bx + 22, bx + 26};
                int[] thornY2 = {py + 14, py + 5, py + 14};
                g2d.fillPolygon(thornX2, thornY2, 3);
            }
            return;
        } else if (lvl == 2) {
            // Blue cityscape theme: exposed electrified steel conduits & cobalt-blue arc spikes
            g2d.setColor(new Color(56, 189, 248, 50));
            g2d.fillRect(px, py + 4, pw, TILE_SIZE - 4);

            for (int c = startCol; c < startCol + lengthTiles; c++) {
                int sx = c * TILE_SIZE;
                g2d.setColor(new Color(51, 65, 85));
                g2d.fillRect(sx, py + 24, TILE_SIZE, 8);

                for (int offset : new int[]{3, 17}) {
                    int[] xPts = {sx + offset, sx + offset + 6, sx + offset + 12};
                    int[] yPts = {py + 25, py + 7, py + 25};
                    g2d.setColor(new Color(37, 99, 235));
                    g2d.fillPolygon(xPts, yPts, 3);

                    g2d.setColor(new Color(125, 211, 252));
                    g2d.drawLine(sx + offset + 6, py + 7, sx + offset + 1, py + 24);
                }
            }
            return;
        } else if (lvl == 3) {
            BufferedImage vat = AssetLoader.getImage("hazards/nuclear_acid_vat.png");
            if (vat != null) {
                g2d.drawImage(vat, px, py + 4, pw, TILE_SIZE - 4, null);
                return;
            }
        } else if (lvl == 4) {
            BufferedImage lava = AssetLoader.getImage("hazards/lava_block_wide.png");
            if (lava != null) {
                g2d.drawImage(lava, px, py + 6, pw, TILE_SIZE - 6, null);
                return;
            }
        }

        g2d.setColor(levelConfig.getHazardColor());
        g2d.fillRect(px, py + 12, pw, ph - 12);
    }

    private void drawExitDoor(Graphics2D g2d) {
        BufferedImage doorSprite = AssetLoader.getImage("props_nuclear/nuclear_door.png");

        // Entry door only rendered in Game Rooms (Checkpoint Rooms spawn directly at the center sanctuary)
        if (roomType == RoomType.GAME_ROOM) {
            if (doorSprite != null) {
                g2d.drawImage(doorSprite, entryDoor.x - 4, entryDoor.y - 6, entryDoor.width + 8, entryDoor.height + 6, null);
            } else {
                g2d.setColor(new Color(95, 110, 125));
                g2d.fillRect(entryDoor.x, entryDoor.y, entryDoor.width, entryDoor.height);
            }
        }

        // Exit door with golden sanctuary/portal glow
        g2d.setColor(new Color(250, 204, 21, 55));
        g2d.fillRoundRect(exitDoor.x - 8, exitDoor.y - 10, exitDoor.width + 16, exitDoor.height + 12, 10, 10);

        if (doorSprite != null) {
            g2d.drawImage(doorSprite, exitDoor.x - 4, exitDoor.y - 6, exitDoor.width + 8, exitDoor.height + 6, null);
            g2d.setPaint(new GradientPaint(
                    exitDoor.x,
                    exitDoor.y,
                    new Color(250, 204, 21, 95),
                    exitDoor.x,
                    exitDoor.y + exitDoor.height,
                    new Color(234, 179, 8, 35)));
            g2d.fillRect(exitDoor.x, exitDoor.y, exitDoor.width, exitDoor.height);
        } else {
            g2d.setColor(new Color(234, 179, 8));
            g2d.fillRect(exitDoor.x, exitDoor.y, exitDoor.width, exitDoor.height);
        }
        g2d.setColor(new Color(254, 240, 138, 210));
        g2d.drawRect(exitDoor.x - 2, exitDoor.y - 4, exitDoor.width + 4, exitDoor.height + 4);
    }

    public void spawnProjectile(double x, double y, double dirX, double dirY, double speed) {
        projectiles.add(new Projectile(x, y, dirX, dirY, speed));
    }

    public boolean collides(int x, int y, int width, int height) {
        int firstColumn = Math.floorDiv(x, TILE_SIZE);
        int lastColumn = Math.floorDiv(x + width - 1, TILE_SIZE);
        int firstRow = Math.floorDiv(y, TILE_SIZE);
        int lastRow = Math.floorDiv(y + height - 1, TILE_SIZE);

        for (int row = firstRow; row <= lastRow; row++) {
            for (int column = firstColumn; column <= lastColumn; column++) {
                if (getTile(column, row).isSolid()) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean touchesHazard(int x, int y, int width, int height) {
        int firstColumn = Math.floorDiv(x, TILE_SIZE);
        int lastColumn = Math.floorDiv(x + width - 1, TILE_SIZE);
        int firstRow = Math.floorDiv(y, TILE_SIZE);
        int lastRow = Math.floorDiv(y + height - 1, TILE_SIZE);

        for (int row = firstRow; row <= lastRow; row++) {
            for (int column = firstColumn; column <= lastColumn; column++) {
                if (getTile(column, row) == TileType.DAMAGE) {
                    return true;
                }
            }
        }
        return false;
    }

    private void buildRoom() {
        enemies.clear();
        projectiles.clear();
        backgroundProps.clear();
        exitReached = false;

        clearGrid();

        if (roomType == RoomType.CHECKPOINT_ROOM) {
            buildCheckpointRoom();
        } else if (roomType == RoomType.GAME_ROOM) {
            buildProceduralGameRoom();
        } else {
            buildSetpieceRoom();
        }
    }

    private void clearGrid() {
        for (int row = 0; row < WORLD_HEIGHT; row++) {
            for (int column = 0; column < WORLD_WIDTH; column++) {
                tiles[row][column] = TileType.EMPTY;
            }
        }
    }

    private void buildCheckpointRoom() {
        for (int column = 0; column < WORLD_WIDTH; column++) {
            tiles[WORLD_HEIGHT - 2][column] = TileType.SOLID;
            tiles[WORLD_HEIGHT - 1][column] = TileType.SOLID;
        }

        // Phase 3A: Spawn Max directly on the central sanctuary pad aligned with the background shrine.
        spawnX = (getWidth() / 2) - (Player.WIDTH / 2);
        spawnY = (WORLD_HEIGHT - 2) * TILE_SIZE - Player.HEIGHT;
        entryDoor = new Rectangle(-200, -200, 0, 0);
        exitDoor = new Rectangle((WORLD_WIDTH - 5) * TILE_SIZE, (WORLD_HEIGHT - 4) * TILE_SIZE, TILE_SIZE, TILE_SIZE * 2);
    }

    /**
     * Generates a seeded platforming room with walls, hazard zones, elevated/grounded gate,
     * and increased fairy spawns, verified for reachability via Dijkstra's algorithm.
     */
    private void buildProceduralGameRoom() {
        int spawnCol = 2;
        int spawnStandRow = WORLD_HEIGHT - 2; // standing directly above solid ground row (15)

        for (int attempt = 0; attempt < MAX_GENERATION_ATTEMPTS; attempt++) {
            Random rng = new Random(levelSeed + attempt * 7919L);
            clearGrid();
            enemies.clear();
            backgroundProps.clear();

            // 1. Base ground & outer boundary walls
            for (int col = 0; col < WORLD_WIDTH; col++) {
                tiles[WORLD_HEIGHT - 1][col] = TileType.SOLID;
            }
            for (int row = 0; row < WORLD_HEIGHT - 1; row++) {
                tiles[row][0] = TileType.WALL;
                tiles[row][WORLD_WIDTH - 1] = TileType.WALL;
            }

            // 2. Exit gate placement (grounded OR elevated, always with >= +1 tile support underneath)
            boolean gateOnGround = rng.nextDouble() < 0.35;
            int gateCol = 32 + rng.nextInt(5); // cols 32..36 so gateCol + 1 <= 37 (inside right wall)
            int gateFloorRow;

            if (gateOnGround) {
                gateFloorRow = WORLD_HEIGHT - 1; // row 15 (already SOLID across bottom)
            } else {
                gateFloorRow = 6 + rng.nextInt(5); // rows 6..10
                int supportStart = Math.max(1, gateCol - 1);
                int supportEnd = Math.min(WORLD_WIDTH - 2, gateCol + 2); // guarantees gateCol and gateCol + 1 support
                placePlatform(supportStart, gateFloorRow, supportEnd - supportStart + 1);
            }
            int gateStandRow = gateFloorRow - 1;

            // Reserve 2-tile tall gate clearance
            tiles[gateStandRow][gateCol] = TileType.DOOR;
            tiles[gateStandRow - 1][gateCol] = TileType.DOOR;

            // 3. Interior vertical & hanging WALL dividers
            int wallCount = 2 + rng.nextInt(2); // 2 to 3 tactical wall dividers
            int[] wallZones = {11, 20, 28};
            for (int i = 0; i < wallCount; i++) {
                int wCol = wallZones[i] + rng.nextInt(3) - 1;
                if (Math.abs(wCol - spawnCol) <= 3 || Math.abs(wCol - gateCol) <= 2) {
                    continue;
                }

                boolean bottomWall = rng.nextBoolean();
                if (bottomWall) {
                    int wallHeight = 3 + rng.nextInt(3); // 3 to 5 tiles high
                    for (int h = 0; h < wallHeight; h++) {
                        int r = (WORLD_HEIGHT - 2) - h;
                        if (r > 3) {
                            tiles[r][wCol] = TileType.WALL;
                        }
                    }
                } else {
                    int hangDepth = 4 + rng.nextInt(4); // hangs down from ceiling
                    for (int r = 1; r <= hangDepth; r++) {
                        tiles[r][wCol] = TileType.WALL;
                    }
                }
            }

            // 4. Generate multi-tier stepping platforms across the room
            List<int[]> platforms = new ArrayList<>();
            int cursorCol = 4;
            int prevRow = WORLD_HEIGHT - 3;

            while (cursorCol < WORLD_WIDTH - 5) {
                int width = 3 + rng.nextInt(4); // 3 to 6 tiles wide
                if (cursorCol + width >= WORLD_WIDTH - 2) {
                    width = (WORLD_WIDTH - 2) - cursorCol;
                }
                if (width < 2) {
                    break;
                }

                int deltaRow = rng.nextInt(7) - 3; // -3 (up) to +3 (down)
                int row = Math.max(5, Math.min(WORLD_HEIGHT - 3, prevRow + deltaRow));

                boolean overlapsGate = !gateOnGround
                        && row >= gateFloorRow - 2
                        && row <= gateFloorRow + 1
                        && cursorCol + width >= gateCol - 1
                        && cursorCol <= gateCol + 2;

                if (!overlapsGate) {
                    placePlatform(cursorCol, row, width);
                    platforms.add(new int[]{cursorCol, row, width});
                    prevRow = row;
                }

                cursorCol += width + 1 + rng.nextInt(3);
            }

            // Secondary alternate route platforms
            int bonusPlatforms = 3 + levelConfig.getLevelNumber();
            for (int b = 0; b < bonusPlatforms; b++) {
                int bCol = 6 + rng.nextInt(WORLD_WIDTH - 12);
                int bRow = 4 + rng.nextInt(8);
                int bWidth = 3 + rng.nextInt(3);
                if (canPlacePlatformCleanly(bCol, bRow, bWidth, gateCol, gateFloorRow, gateOnGround)) {
                    placePlatform(bCol, bRow, bWidth);
                    platforms.add(new int[]{bCol, bRow, bWidth});
                }
            }

            // Populate Phase 3A background props before placing floor hazards so they don't overlap
            populateThemedProps(rng);

            // 5. Spawn dense DAMAGE zones (ground hazard pits + elevated platform traps)
            populateDamageAreas(rng, spawnCol, gateCol, gateOnGround, platforms);

            // 6. Verify level completability from spawn to gate using Dijkstra's algorithm
            if (isCompletableViaDijkstra(spawnCol, spawnStandRow, gateCol, gateStandRow)) {
                // 7. Spawn patrolling Fairies on valid platforms & ground stretches
                populateFairies(rng, spawnCol, gateCol, platforms);

                spawnX = spawnCol * TILE_SIZE;
                spawnY = (WORLD_HEIGHT - 1) * TILE_SIZE - Player.HEIGHT;
                entryDoor = new Rectangle(TILE_SIZE, (WORLD_HEIGHT - 3) * TILE_SIZE, TILE_SIZE, TILE_SIZE * 2);
                exitDoor = new Rectangle(gateCol * TILE_SIZE, (gateStandRow - 1) * TILE_SIZE, TILE_SIZE, TILE_SIZE * 2);
                return;
            }
        }

        // Guaranteed solvable fallback if all random seeds hit edge-case geometry
        buildGuaranteedFallbackRoom();
    }

    private boolean canPlacePlatformCleanly(
            int col, int row, int width, int gateCol, int gateFloorRow, boolean gateOnGround) {
        if (col < 4 || col + width >= WORLD_WIDTH - 2 || row < 4 || row > WORLD_HEIGHT - 3) {
            return false;
        }
        if (!gateOnGround
                && row >= gateFloorRow - 2
                && row <= gateFloorRow + 1
                && col + width >= gateCol - 1
                && col <= gateCol + 2) {
            return false;
        }
        for (int c = col; c < col + width; c++) {
            if (tiles[row][c] != TileType.EMPTY || tiles[row - 1][c] != TileType.EMPTY) {
                return false;
            }
        }
        return true;
    }

    private boolean hasPropAtColumn(int col) {
        int colLeft = col * TILE_SIZE;
        int colRight = colLeft + TILE_SIZE;
        for (PropPlacement prop : backgroundProps) {
            if (prop.x < colRight && prop.x + prop.width > colLeft) {
                return true;
            }
        }
        return false;
    }

    private void populateDamageAreas(
            Random rng, int spawnCol, int gateCol, boolean gateOnGround, List<int[]> platforms) {
        // A. Ground hazard clusters across the floor (leaving spawn, grounded gate, and props safe)
        int col = 5;
        while (col < WORLD_WIDTH - 3) {
            boolean nearSpawn = Math.abs(col - spawnCol) <= 3;
            boolean nearGroundedGate = gateOnGround && Math.abs(col - gateCol) <= 2;
            boolean blockedByWall = tiles[WORLD_HEIGHT - 2][col] != TileType.EMPTY;

            if (!nearSpawn && !nearGroundedGate && !blockedByWall && !hasPropAtColumn(col) && rng.nextDouble() < 0.62) {
                int stripLen = 2 + rng.nextInt(3);
                for (int k = 0; k < stripLen && col + k < WORLD_WIDTH - 2; k++) {
                    int targetCol = col + k;
                    if ((gateOnGround && Math.abs(targetCol - gateCol) <= 2) || hasPropAtColumn(targetCol)) {
                        break;
                    }
                    if (tiles[WORLD_HEIGHT - 2][targetCol] == TileType.EMPTY) {
                        tiles[WORLD_HEIGHT - 2][targetCol] = TileType.DAMAGE;
                    }
                }
                col += stripLen + 2;
            } else {
                col++;
            }
        }

        // B. Elevated platform hazard spikes on wider platforms (4+ tiles wide)
        for (int[] p : platforms) {
            int pCol = p[0];
            int pRow = p[1];
            int pWidth = p[2];
            if (pWidth >= 4 && pRow - 1 >= 2 && rng.nextDouble() < 0.45) {
                int trapCol = pCol + 1 + rng.nextInt(pWidth - 2);
                if (tiles[pRow - 1][trapCol] == TileType.EMPTY && tiles[pRow - 2][trapCol] == TileType.EMPTY) {
                    tiles[pRow - 1][trapCol] = TileType.DAMAGE;
                }
            }
        }
    }

    private void populateFairies(
            Random rng, int spawnCol, int gateCol, List<int[]> platforms) {
        List<int[]> patrolZones = new ArrayList<>();

        for (int[] p : platforms) {
            addSafePatrolSegments(patrolZones, p[0], p[0] + p[2] - 1, p[1] - 1, spawnCol, gateCol);
        }
        addSafePatrolSegments(patrolZones, 5, WORLD_WIDTH - 4, WORLD_HEIGHT - 2, spawnCol, gateCol);

        int targetFairies = Math.max(2, levelConfig.getMaxFairies() + 1);
        int spawned = 0;

        for (int i = patrolZones.size() - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            int[] tmp = patrolZones.get(i);
            patrolZones.set(i, patrolZones.get(j));
            patrolZones.set(j, tmp);
        }

        for (int[] zone : patrolZones) {
            if (spawned >= targetFairies) {
                break;
            }
            int startCol = zone[0];
            int endCol = zone[1];
            int standRow = zone[2];
            int span = endCol - startCol + 1;
            if (span < 2) {
                continue;
            }

            int spawnTileCol = startCol + rng.nextInt(span);
            if (tiles[standRow][spawnTileCol] == TileType.EMPTY) {
                tiles[standRow][spawnTileCol] = TileType.FAIRY_SPAWN;
            }

            int enemyX = spawnTileCol * TILE_SIZE;
            int enemyY = (standRow + 1) * TILE_SIZE - 24;
            enemies.add(new Enemy(enemyX, enemyY, startCol * TILE_SIZE, (endCol + 1) * TILE_SIZE));
            spawned++;
        }
    }

    private void addSafePatrolSegments(
            List<int[]> outZones, int fromCol, int toCol, int standRow, int spawnCol, int gateCol) {
        if (standRow < 1 || standRow >= WORLD_HEIGHT - 1) {
            return;
        }
        int segStart = -1;
        for (int c = fromCol; c <= toCol; c++) {
            boolean safeStand = tiles[standRow][c] == TileType.EMPTY || tiles[standRow][c] == TileType.FAIRY_SPAWN;
            boolean solidFloor = tiles[standRow + 1][c].isSolid();
            boolean awayFromSpawn = Math.abs(c - spawnCol) > 3;
            boolean awayFromGate = Math.abs(c - gateCol) > 2;

            if (safeStand && solidFloor && awayFromSpawn && awayFromGate) {
                if (segStart == -1) {
                    segStart = c;
                }
            } else {
                if (segStart != -1 && c - segStart >= 2) {
                    outZones.add(new int[]{segStart, c - 1, standRow});
                }
                segStart = -1;
            }
        }
        if (segStart != -1 && toCol - segStart + 1 >= 2) {
            outZones.add(new int[]{segStart, toCol, standRow});
        }
    }

    /**
     * Dijkstra's shortest-path verification over navigable standable tile nodes.
     * Ensures Max can physically traverse gaps, walls, and hazards from spawn to the exit gate.
     */
    private boolean isCompletableViaDijkstra(int startCol, int startRow, int goalCol, int goalRow) {
        int totalNodes = WORLD_WIDTH * WORLD_HEIGHT;
        int[] dist = new int[totalNodes];
        Arrays.fill(dist, Integer.MAX_VALUE);

        if (!isStandableNode(startCol, startRow) || !isStandableNode(goalCol, goalRow)) {
            return false;
        }

        int startId = startRow * WORLD_WIDTH + startCol;
        int goalId = goalRow * WORLD_WIDTH + goalCol;
        dist[startId] = 0;

        PriorityQueue<int[]> pq = new PriorityQueue<>(Comparator.comparingInt(a -> a[1]));
        pq.offer(new int[]{startId, 0});

        while (!pq.isEmpty()) {
            int[] current = pq.poll();
            int u = current[0];
            int d = current[1];

            if (d > dist[u]) {
                continue;
            }
            if (u == goalId) {
                return true;
            }

            int uRow = u / WORLD_WIDTH;
            int uCol = u % WORLD_WIDTH;

            // 1. Horizontal walk / step-up (+1 tile) / drop-down along adjacent columns
            for (int dir : new int[]{-1, 1}) {
                int nCol = uCol + dir;
                if (nCol <= 0 || nCol >= WORLD_WIDTH - 1) {
                    continue;
                }

                for (int stepRow : new int[]{uRow, uRow - 1}) {
                    if (isStandableNode(nCol, stepRow) && hasHeadroom(uCol, Math.min(uRow, stepRow))) {
                        relaxEdge(u, stepRow * WORLD_WIDTH + nCol, 1, dist, pq);
                    }
                }

                if (!tiles[uRow + 1][nCol].isSolid() && hasHeadroom(nCol, uRow)) {
                    for (int dropRow = uRow + 1; dropRow < WORLD_HEIGHT - 1; dropRow++) {
                        if (tiles[dropRow][nCol] == TileType.DAMAGE || tiles[dropRow][nCol] == TileType.WALL) {
                            break;
                        }
                        if (isStandableNode(nCol, dropRow)) {
                            relaxEdge(u, dropRow * WORLD_WIDTH + nCol, 1 + (dropRow - uRow), dist, pq);
                            break;
                        }
                    }
                }
            }

            // 2. Single & Double Jump arcs within Max's verified reach envelope
            for (int targetRow = Math.max(1, uRow - MAX_JUMP_UP_TILES); targetRow < WORLD_HEIGHT - 1; targetRow++) {
                int verticalDelta = uRow - targetRow;
                int maxHoriz = (verticalDelta >= 0)
                        ? Math.max(2, MAX_JUMP_GAP_TILES - (verticalDelta / 2))
                        : MAX_DROP_GAP_TILES;

                for (int dx = -maxHoriz; dx <= maxHoriz; dx++) {
                    if (dx == 0) {
                        continue;
                    }
                    int targetCol = uCol + dx;
                    if (targetCol <= 0 || targetCol >= WORLD_WIDTH - 1) {
                        continue;
                    }
                    if (!isStandableNode(targetCol, targetRow)) {
                        continue;
                    }
                    if (isJumpArcClear(uCol, uRow, targetCol, targetRow)) {
                        int moveCost = Math.abs(dx) + Math.max(0, verticalDelta) * 2;
                        relaxEdge(u, targetRow * WORLD_WIDTH + targetCol, moveCost, dist, pq);
                    }
                }
            }
        }

        return false;
    }

    private void relaxEdge(int u, int v, int weight, int[] dist, PriorityQueue<int[]> pq) {
        if (dist[u] + weight < dist[v]) {
            dist[v] = dist[u] + weight;
            pq.offer(new int[]{v, dist[v]});
        }
    }

    private boolean isStandableNode(int col, int row) {
        if (col <= 0 || col >= WORLD_WIDTH - 1 || row < 1 || row >= WORLD_HEIGHT - 1) {
            return false;
        }
        TileType feet = tiles[row][col];
        TileType head = tiles[row - 1][col];
        TileType floor = tiles[row + 1][col];

        boolean feetClear = !feet.isSolid() && feet != TileType.DAMAGE;
        boolean headClear = !head.isSolid() && head != TileType.DAMAGE;
        return feetClear && headClear && floor.isSolid();
    }

    private boolean hasHeadroom(int col, int row) {
        return row >= 1 && !tiles[row - 1][col].isSolid() && tiles[row - 1][col] != TileType.DAMAGE;
    }

    private boolean isJumpArcClear(int c1, int r1, int c2, int r2) {
        int apexRow = Math.max(1, Math.min(r1, r2) - 1);

        for (int r = r1; r >= apexRow; r--) {
            if (tiles[r][c1].isSolid()) {
                return false;
            }
        }

        int minC = Math.min(c1, c2);
        int maxC = Math.max(c1, c2);
        for (int c = minC; c <= maxC; c++) {
            if (tiles[apexRow][c].isSolid()) {
                return false;
            }
        }

        for (int r = apexRow; r <= r2; r++) {
            if (tiles[r][c2].isSolid()) {
                return false;
            }
        }

        return true;
    }

    private void buildGuaranteedFallbackRoom() {
        clearGrid();
        enemies.clear();
        backgroundProps.clear();

        for (int col = 0; col < WORLD_WIDTH; col++) {
            tiles[WORLD_HEIGHT - 1][col] = TileType.SOLID;
        }
        for (int row = 0; row < WORLD_HEIGHT - 1; row++) {
            tiles[row][0] = TileType.WALL;
            tiles[row][WORLD_WIDTH - 1] = TileType.WALL;
        }

        for (int col = 8; col <= 12; col++) {
            tiles[WORLD_HEIGHT - 2][col] = TileType.DAMAGE;
        }
        for (int r = WORLD_HEIGHT - 4; r <= WORLD_HEIGHT - 2; r++) {
            tiles[r][19] = TileType.WALL;
        }
        for (int col = 22; col <= 26; col++) {
            tiles[WORLD_HEIGHT - 2][col] = TileType.DAMAGE;
        }

        placePlatform(6, 12, 5);
        placePlatform(14, 10, 5);
        placePlatform(21, 9, 5);
        placePlatform(29, 8, 6); // supports gate at col 33 + overhang at col 34

        tiles[7][33] = TileType.DOOR;
        tiles[6][33] = TileType.DOOR;
        tiles[9][16] = TileType.FAIRY_SPAWN;
        tiles[8][23] = TileType.FAIRY_SPAWN;

        populateThemedProps(new Random(levelSeed));

        enemies.add(new Enemy(16 * TILE_SIZE, 10 * TILE_SIZE - 24, 14 * TILE_SIZE, 19 * TILE_SIZE));
        enemies.add(new Enemy(23 * TILE_SIZE, 9 * TILE_SIZE - 24, 21 * TILE_SIZE, 26 * TILE_SIZE));

        spawnX = 2 * TILE_SIZE;
        spawnY = (WORLD_HEIGHT - 1) * TILE_SIZE - Player.HEIGHT;
        entryDoor = new Rectangle(TILE_SIZE, (WORLD_HEIGHT - 3) * TILE_SIZE, TILE_SIZE, TILE_SIZE * 2);
        exitDoor = new Rectangle(33 * TILE_SIZE, 6 * TILE_SIZE, TILE_SIZE, TILE_SIZE * 2);
    }

    private void populateThemedProps(Random rng) {
        int lvl = levelConfig.getLevelNumber();
        int floorTopY = (WORLD_HEIGHT - 1) * TILE_SIZE;

        if (lvl == 1) {
            backgroundProps.add(new PropPlacement("props_nature/tree_large.png", 4 * TILE_SIZE, floorTopY - 128, 92, 128));
            backgroundProps.add(new PropPlacement("props_nature/tree_small.png", 16 * TILE_SIZE + rng.nextInt(24), floorTopY - 82, 64, 82));
            backgroundProps.add(new PropPlacement("props_nature/tree_large.png", 29 * TILE_SIZE, floorTopY - 128, 92, 128));
        } else if (lvl == 2) {
            backgroundProps.add(new PropPlacement("props_city/street_lamp.png", 5 * TILE_SIZE, floorTopY - 116, 38, 116));
            backgroundProps.add(new PropPlacement("props_city/sign_no_future.png", 15 * TILE_SIZE, floorTopY - 96, 64, 96));
            backgroundProps.add(new PropPlacement("props_city/barrel_red.png", 18 * TILE_SIZE, floorTopY - 42, 28, 42));
            backgroundProps.add(new PropPlacement("props_city/crate.png", 19 * TILE_SIZE, floorTopY - 36, 36, 36));
            backgroundProps.add(new PropPlacement("props_city/street_lamp.png", 29 * TILE_SIZE, floorTopY - 116, 38, 116));
        } else if (lvl == 3) {
            backgroundProps.add(new PropPlacement("props_nuclear/nuclear_terminal.png", 4 * TILE_SIZE, floorTopY - 56, 76, 56));
            backgroundProps.add(new PropPlacement("props_nuclear/nuclear_barrel.png", 15 * TILE_SIZE, floorTopY - 38, 26, 38));
            backgroundProps.add(new PropPlacement("props_nuclear/nuclear_crate.png", 16 * TILE_SIZE + 8, floorTopY - 40, 44, 40));
            backgroundProps.add(new PropPlacement("props_nuclear/nuclear_radiation_sign.png", 28 * TILE_SIZE, floorTopY - 36, 26, 36));
            backgroundProps.add(new PropPlacement("props_nuclear/nuclear_wall_lamp.png", 35 * TILE_SIZE, 4 * TILE_SIZE, 22, 38));
        } else if (lvl == 4) {
            backgroundProps.add(new PropPlacement("hazards/lava_pillar_tall.png", 16 * TILE_SIZE, floorTopY - 110, 44, 110));
            backgroundProps.add(new PropPlacement("hazards/lava_pillar_tall.png", 30 * TILE_SIZE, floorTopY - 110, 44, 110));
        }
    }

    private void buildSetpieceRoom() {
        for (int column = 0; column < WORLD_WIDTH; column++) {
            tiles[WORLD_HEIGHT - 2][column] = TileType.SOLID;
            tiles[WORLD_HEIGHT - 1][column] = TileType.SOLID;
        }
        spawnX = (WORLD_WIDTH / 2 - 2) * TILE_SIZE;
        spawnY = (WORLD_HEIGHT - 3) * TILE_SIZE;
    }

    private void placePlatform(int column, int row, int width) {
        for (int x = column; x < column + width && x < WORLD_WIDTH; x++) {
            if (row >= 0 && row < WORLD_HEIGHT) {
                tiles[row][x] = TileType.PLATFORM;
            }
        }
    }

    private TileType getTile(int column, int row) {
        if (row < 0 || row >= tiles.length || column < 0 || column >= tiles[row].length) {
            return TileType.SOLID;
        }
        return tiles[row][column];
    }
}