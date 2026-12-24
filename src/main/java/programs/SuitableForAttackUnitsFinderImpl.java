package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;

import java.util.ArrayList;
import java.util.List;

public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {
    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        // Библиотека группирует юнитов по x. На каждой горизонтали виден ближайший к атакующему.
        Unit[] front = new Unit[21];
        for (List<Unit> row : unitsByRow) {
            for (Unit unit : row) {
                if (!unit.isAlive()) {
                    continue;
                }
                int y = unit.getyCoordinate();
                Unit current = front[y];
                if (current == null || (isLeftArmyTarget
                        ? unit.getxCoordinate() > current.getxCoordinate()
                        : unit.getxCoordinate() < current.getxCoordinate())) {
                    front[y] = unit;
                }
            }
        }
        List<Unit> targets = new ArrayList<>();
        for (Unit unit : front) {
            if (unit != null) {
                targets.add(unit);
            }
        }
        return targets;
    }
}
