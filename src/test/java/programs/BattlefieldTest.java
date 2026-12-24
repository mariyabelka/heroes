package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BattlefieldTest {
    private final SuitableForAttackUnitsFinderImpl targets = new SuitableForAttackUnitsFinderImpl();
    private final UnitTargetPathFinderImpl paths = new UnitTargetPathFinderImpl();

    private Unit at(int x, int y) {
        return new Unit("unit", "knight", 10, 1, 1, "melee", Map.of(), Map.of(), x, y);
    }

    @Test
    void selectsExposedUnitsAcrossColumnsOnBothSides() {
        Unit rear = at(0, 5);
        Unit middle = at(1, 20);
        Unit front = at(2, 5);
        Unit dead = at(2, 20);
        dead.setAlive(false);
        var left = List.of(List.of(front, dead), List.of(rear), List.of(middle));
        List<Unit> result = targets.getSuitableUnits(left, true);
        assertEquals(List.of(front, middle), result);
        Collections.swap(result, 0, 1);

        Unit near = at(24, 0);
        Unit far = at(26, 0);
        Unit alone = at(26, 7);
        var right = List.of(List.of(near), List.<Unit>of(), List.of(far, alone));
        assertEquals(List.of(near, alone), targets.getSuitableUnits(right, false));
        near.setAlive(false);
        assertEquals(List.of(far, alone), targets.getSuitableUnits(right, false));
    }

    @Test
    void noLivingTargets() {
        Unit dead = at(0, 1);
        dead.setAlive(false);
        assertTrue(targets.getSuitableUnits(List.of(), true).isEmpty());
        assertTrue(targets.getSuitableUnits(List.of(List.of(), List.of(dead)), false).isEmpty());
    }

    @Test
    void emptyBoardUsesChebyshevDistanceAndIncludesEndpoints() {
        Unit start = at(1, 2);
        for (int x = 0; x < 27; x++) {
            for (int y = 0; y < 21; y++) {
                Unit goal = at(x, y);
                List<Edge> path = paths.getTargetPath(start, goal, List.of(start, goal));
                assertEquals(1 + Math.max(Math.abs(x - 1), Math.abs(y - 2)), path.size());
                assertPath(path, start, goal);
            }
        }
    }

    @Test
    void detourAroundSingleObstacleCanStillBeShortest() {
        Unit start = at(25, 10);
        Unit goal = at(1, 10);
        Unit obstacle = at(23, 10);
        List<Edge> path = paths.getTargetPath(start, goal, List.of(start, goal, obstacle));
        assertPath(path, start, goal);
        assertEquals(25, path.size());
        assertTrue(path.stream().noneMatch(edge -> edge.getX() == 23 && edge.getY() == 10));
    }

    @Test
    void wallBlocksPathUntilOneUnitDies() {
        Unit start = at(0, 0);
        Unit goal = at(4, 0);
        List<Unit> wall = new ArrayList<>();
        for (int y = 0; y < 21; y++) {
            wall.add(at(2, y));
        }
        assertTrue(paths.getTargetPath(start, goal, wall).isEmpty());
        wall.get(4).setAlive(false);
        List<Edge> path = paths.getTargetPath(start, goal, wall);
        assertEquals(9, path.size());
        assertPath(path, start, goal);
        for (Edge edge : path) {
            if (edge.getX() == 2) {
                assertEquals(4, edge.getY());
            }
        }
    }

    private void assertPath(List<Edge> path, Unit start, Unit goal) {
        assertEquals(start.getxCoordinate(), path.get(0).getX());
        assertEquals(start.getyCoordinate(), path.get(0).getY());
        assertEquals(goal.getxCoordinate(), path.get(path.size() - 1).getX());
        assertEquals(goal.getyCoordinate(), path.get(path.size() - 1).getY());
        for (int i = 1; i < path.size(); i++) {
            Edge point = path.get(i);
            Edge previous = path.get(i - 1);
            assertTrue(point.getX() >= 0 && point.getX() < 27);
            assertTrue(point.getY() >= 0 && point.getY() < 21);
            assertEquals(1, Math.max(Math.abs(point.getX() - previous.getX()), Math.abs(point.getY() - previous.getY())));
        }
    }
}
