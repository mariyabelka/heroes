package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {
    private static final int WIDTH = 27;
    private static final int HEIGHT = 21;
    private static final int UNVISITED = -1;
    private static final int BLOCKED = -2;

    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        int start = index(attackUnit);
        int goal = index(targetUnit);
        int[] parent = new int[WIDTH * HEIGHT];
        Arrays.fill(parent, UNVISITED);
        for (Unit unit : existingUnitList) {
            if (unit.isAlive()) {
                parent[index(unit)] = BLOCKED;
            }
        }
        parent[goal] = UNVISITED;
        parent[start] = start;

        List<Edge> direct = directPath(attackUnit, targetUnit, parent);
        if (!direct.isEmpty()) {
            return direct;
        }

        int[] queue = new int[WIDTH * HEIGHT];
        int tail = 0;
        queue[tail++] = start;
        for (int head = 0; head < tail && parent[goal] == UNVISITED; head++) {
            int cell = queue[head];
            int x = cell % WIDTH;
            int y = cell / WIDTH;
            for (int ny = Math.max(0, y - 1); ny <= Math.min(HEIGHT - 1, y + 1); ny++) {
                for (int nx = Math.max(0, x - 1); nx <= Math.min(WIDTH - 1, x + 1); nx++) {
                    int next = ny * WIDTH + nx;
                    if (parent[next] == UNVISITED) {
                        parent[next] = cell;
                        queue[tail++] = next;
                    }
                }
            }
        }
        if (parent[goal] == UNVISITED) {
            return List.of();
        }

        List<Edge> path = new ArrayList<>();
        for (int cell = goal; cell != start; cell = parent[cell]) {
            path.add(new Edge(cell % WIDTH, cell / WIDTH));
        }
        path.add(new Edge(start % WIDTH, start / WIDTH));
        Collections.reverse(path);
        return path;
    }

    // Если каждый шаг сокращает расстояние Чебышёва, более короткого пути нет.
    private static List<Edge> directPath(Unit from, Unit to, int[] field) {
        int x = from.getxCoordinate();
        int y = from.getyCoordinate();
        List<Edge> path = new ArrayList<>();
        path.add(new Edge(x, y));
        while (x != to.getxCoordinate() || y != to.getyCoordinate()) {
            x += Integer.compare(to.getxCoordinate(), x);
            y += Integer.compare(to.getyCoordinate(), y);
            if (field[y * WIDTH + x] == BLOCKED) {
                return List.of();
            }
            path.add(new Edge(x, y));
        }
        return path;
    }

    private static int index(Unit unit) {
        return unit.getyCoordinate() * WIDTH + unit.getxCoordinate();
    }
}
