package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class GeneratePresetImpl implements GeneratePreset {
    private static final int TYPE_LIMIT = 11;
    private static final int COLUMNS = 3;
    private static final int HEIGHT = 21;

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        List<Unit> candidates = new ArrayList<>();
        for (Unit unit : unitList) {
            if (unit.getCost() > 0 && unit.getCost() <= maxPoints) {
                candidates.add(unit);
            }
        }
        candidates.sort(GeneratePresetImpl::compareEfficiency);

        Army army = new Army();
        Set<String> usedTypes = new HashSet<>();
        for (Unit template : candidates) {
            if (!usedTypes.add(template.getUnitType())) {
                continue;
            }
            int remaining = maxPoints - army.getPoints();
            int count = Math.min(TYPE_LIMIT, remaining / template.getCost());
            for (int i = 1; i <= count; i++) {
                int slot = army.getUnits().size();
                if (slot == COLUMNS * HEIGHT) {
                    return army;
                }
                int x = COLUMNS - 1 - slot / HEIGHT;
                int y = slot % HEIGHT;
                String type = template.getUnitType();
                Unit unit = new Unit(type + " " + i, type, template.getHealth(), template.getBaseAttack(),
                        template.getCost(), template.getAttackType(), copy(template.getAttackBonuses()),
                        copy(template.getDefenceBonuses()), x, y);
                army.getUnits().add(unit);
                army.setPoints(army.getPoints() + unit.getCost());
            }
        }
        return army;
    }

    private static int compareEfficiency(Unit a, Unit b) {
        // Сравниваем дроби без округления. Произведение двух int помещается в long.
        int attack = Long.compare((long) b.getBaseAttack() * a.getCost(), (long) a.getBaseAttack() * b.getCost());
        return attack != 0 ? attack
                : Long.compare((long) b.getHealth() * a.getCost(), (long) a.getHealth() * b.getCost());
    }

    private static Map<String, Double> copy(Map<String, Double> bonuses) {
        return bonuses == null ? new HashMap<>() : new HashMap<>(bonuses);
    }
}
