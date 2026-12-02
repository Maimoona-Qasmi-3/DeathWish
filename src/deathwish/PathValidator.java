package deathwish;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Queue;

public final class PathValidator {
    private PathValidator() {}

    public static boolean isValid(TileType[][] tiles, int width, int height) {
        int start = findEntry(tiles, width, height);
        int exit = findExit(tiles, width, height);
        if (start < 0 || exit < 0) {
            return false;
        }
        Map<Integer, Integer> standing = buildStandingNodes(tiles, width, height);
        if (!standing.containsKey(start) || !standing.containsKey(exit)) {
            return false;
        }
        return bfsReachable(start, exit, standing.keySet().toArray(new Integer[0]), tiles, width, height);
    }

    private static int findEntry(TileType[][] tiles, int width, int height) {
        for (int row = height - 1; row >= 0; row--) {
            for (int column = 0; column < width; column++) {
                if (tiles[row][column] == TileType.DOOR) {
                    if (column <= 3) {
                        return row * width + column;
                    }
                }
            }
        }
        return 10 * width + 1;
    }

    private static int findExit(TileType[][] tiles, int width, int height) {
        for (int row = 0; row < height; row++) {
            for (int column = width - 6; column < width; column++) {
                if (tiles[row][column] == TileType.DOOR) {
                    return row * width + column;
                }
            }
        }
        return 5 * width + width - 3;
    }

    private static Map<Integer, Integer> buildStandingNodes(TileType[][] tiles, int width, int height) {
        Map<Integer, Integer> nodes = new HashMap<>();
        for (int row = 0; row < height - 1; row++) {
            for (int column = 0; column < width; column++) {
                if (tiles[row][column] == TileType.EMPTY
                        || tiles[row][column] == TileType.FAIRY_SPAWN
                        || tiles[row][column] == TileType.DOOR) {
                    TileType below = tiles[row + 1][column];
                    if (below.isSolid()) {
                        nodes.put(row * width + column, 1);
                    }
                }
            }
        }
        nodes.put(10 * width + 1, 1);
        nodes.put(10 * width + 2, 1);
        nodes.put((height - 2) * width + 1, 1);
        nodes.put(5 * width + width - 3, 1);
        return nodes;
    }

    private static boolean bfsReachable(int start, int exit, Integer[] nodes,
                                        TileType[][] tiles, int width, int height) {
        Map<Integer, Boolean> nodeSet = new HashMap<>();
        for (Integer node : nodes) {
            nodeSet.put(node, true);
        }

        Queue<Integer> queue = new ArrayDeque<>();
        queue.add(start);
        Map<Integer, Boolean> visited = new HashMap<>();
        visited.put(start, true);

        while (!queue.isEmpty()) {
            int current = queue.remove();
            if (current == exit) {
                return true;
            }
            int row = current / width;
            int column = current % width;

            int[] offsets = {-1, 1};
            for (int offset : offsets) {
                int nextColumn = column + offset;
                if (nextColumn < 0 || nextColumn >= width) {
                    continue;
                }
                int next = row * width + nextColumn;
                if (nodeSet.containsKey(next) && !visited.containsKey(next)
                        && tiles[row][nextColumn] != TileType.DAMAGE) {
                    visited.put(next, true);
                    queue.add(next);
                }
            }

            for (int jumpColumn = column - 8; jumpColumn <= column + 8; jumpColumn++) {
                if (jumpColumn < 0 || jumpColumn >= width) {
                    continue;
                }
                for (int jumpRow = row - 5; jumpRow <= row + 2; jumpRow++) {
                    if (jumpRow < 0 || jumpRow >= height) {
                        continue;
                    }
                    int next = jumpRow * width + jumpColumn;
                    if (nodeSet.containsKey(next) && !visited.containsKey(next)) {
                        visited.put(next, true);
                        queue.add(next);
                    }
                }
            }
        }
        return false;
    }

    public static Map<Integer, Double> dijkstraRiskCosts(TileType[][] tiles, int width, int height) {
        Map<Integer, Double> costs = new HashMap<>();
        PriorityQueue<NodeCost> queue = new PriorityQueue<>((a, b) -> Double.compare(a.cost, b.cost));
        int start = 10 * width + 1;
        costs.put(start, 0.0);
        queue.add(new NodeCost(start, 0.0));

        while (!queue.isEmpty()) {
            NodeCost current = queue.remove();
            if (current.cost > costs.getOrDefault(current.node, Double.POSITIVE_INFINITY)) {
                continue;
            }
            int row = current.node / width;
            int column = current.node % width;
            int[] dc = {-1, 1};
            for (int offset : dc) {
                int nextColumn = column + offset;
                if (nextColumn < 0 || nextColumn >= width) {
                    continue;
                }
                int nextRow = row;
                if (nextRow > 0 && nextRow + 1 < height
                        && !tiles[nextRow + 1][nextColumn].isSolid()
                        && tiles[nextRow][nextColumn] == TileType.EMPTY) {
                    nextRow++;
                }
                if (nextRow < 0 || nextRow >= height) {
                    continue;
                }
                int next = nextRow * width + nextColumn;
                double edgeCost = 1.0;
                if (tiles[nextRow][nextColumn] == TileType.DAMAGE) {
                    edgeCost += 50.0;
                }
                if (tiles[nextRow][nextColumn] == TileType.FAIRY_SPAWN) {
                    edgeCost += 20.0;
                }
                double candidate = current.cost + edgeCost;
                if (candidate < costs.getOrDefault(next, Double.POSITIVE_INFINITY)) {
                    costs.put(next, candidate);
                    queue.add(new NodeCost(next, candidate));
                }
            }
        }
        return costs;
    }

    private static final class NodeCost {
        final int node;
        final double cost;
        NodeCost(int node, double cost) {
            this.node = node;
            this.cost = cost;
        }
    }
}
