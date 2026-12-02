package deathwish;

import java.util.Map;

public class GenerationTest {
    public static void main(String[] args) {
        int seedsTested = 0;
        int fallbacksUsed = 0;
        for (int level = 1; level <= 4; level++) {
            for (long seed = 1001; seed < 1101; seed++) {
                LevelGenerator generator = new LevelGenerator(
                        seed,
                        World.WORLD_WIDTH,
                        World.WORLD_HEIGHT,
                        level);
                TileType[][] grid = generator.generate();
                if (!PathValidator.isValid(grid, World.WORLD_WIDTH, World.WORLD_HEIGHT)) {
                    fallbacksUsed++;
                }
                TileType[][] sameSeed = new LevelGenerator(
                        seed,
                        World.WORLD_WIDTH,
                        World.WORLD_HEIGHT,
                        level).generate();
                if (!sameGrid(grid, sameSeed)) {
                    throw new AssertionError("Generation is not deterministic for level "
                            + level + " and seed " + seed);
                }
                Map<Integer, Double> riskCosts = PathValidator.dijkstraRiskCosts(
                        grid,
                        World.WORLD_WIDTH,
                        World.WORLD_HEIGHT);
                if (riskCosts.isEmpty()) {
                    throw new AssertionError("Dijkstra did not evaluate any route costs");
                }
                seedsTested++;
            }
        }

        BossCora boss = new BossCora(100, 100);
        boss.takeDamage(49);
        if (boss.getHp() != 51 || boss.getPhase() != 1) {
            throw new AssertionError("Boss transitioned before reaching 50% health");
        }
        boss.takeDamage(1);
        if (boss.getHp() != 50 || boss.getPhase() != 2) {
            throw new AssertionError("Boss did not enter phase 2 at 50% health");
        }
        boss.takeDamage(50);
        if (!boss.isDead()) {
            throw new AssertionError("Boss could not be defeated");
        }

        World bossArena = new World(LevelConfig.forLevel(4), RoomType.GAME_ROOM, 1001L);
        Player playerAtExit = new Player(
                (World.WORLD_WIDTH - 3) * World.TILE_SIZE,
                5 * World.TILE_SIZE);
        bossArena.update(playerAtExit);
        if (bossArena.isExitReached()) {
            throw new AssertionError("Level 4 exit should remain locked until Cora is defeated");
        }

        System.out.println("GenerationTest: seeds=" + seedsTested
                + ", invalid layouts=" + fallbacksUsed
                + ", deterministic layouts verified"
                + ", boss phases and exit lock verified");
        if (fallbacksUsed > 0) {
            throw new AssertionError("Generated layouts failed reachability validation");
        }
    }

    private static boolean sameGrid(TileType[][] left, TileType[][] right) {
        if (left.length != right.length) {
            return false;
        }
        for (int row = 0; row < left.length; row++) {
            if (left[row].length != right[row].length) {
                return false;
            }
            for (int column = 0; column < left[row].length; column++) {
                if (left[row][column] != right[row][column]) {
                    return false;
                }
            }
        }
        return true;
    }
}
