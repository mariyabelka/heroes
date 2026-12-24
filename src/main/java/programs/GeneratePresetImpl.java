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
    private static final int HEIGHT = 21;
    private static final int COLUMNS = 3;
    private static final int FIELD_CAPACITY = COLUMNS * HEIGHT;

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        List<Unit> candidates = new ArrayList<>();
        int minCost = Integer.MAX_VALUE;
        for (Unit unit : unitList) {
            if (unit.getCost() > 0 && unit.getCost() <= maxPoints) {
                candidates.add(unit);
                minCost = Math.min(minCost, unit.getCost());
            }
        }
        if (candidates.isEmpty()) {
            return new Army();
        }

        int capacity = Math.min(FIELD_CAPACITY, maxPoints / minCost);
        Army army = new Army(new ArrayList<>(capacity));
        Set<String> usedTypes = new HashSet<>();
        if (candidates.size() <= capacity) {
            // Для обычного пресета на 1500 очков достаточно одной группы.
            candidates.sort(GeneratePresetImpl::compareEfficiency);
            for (Unit unit : candidates) {
                if (unit.getCost() <= maxPoints - army.getPoints() && usedTypes.add(unit.getUnitType())) {
                    recruit(army, unit, maxPoints);
                }
                if (army.getUnits().size() == capacity || maxPoints - army.getPoints() < minCost) {
                    break;
                }
            }
            return army;
        }

        // Из каждой отсортированной группы нужен только первый доступный шаблон.
        int[] heads = new int[1 + (candidates.size() - 1) / capacity];
        for (int group = 0; group < heads.length; group++) {
            int start = group * capacity;
            heads[group] = start;
            candidates.subList(start, Math.min(start + capacity, candidates.size()))
                    .sort(GeneratePresetImpl::compareEfficiency);
        }

        while (army.getUnits().size() < capacity && maxPoints - army.getPoints() >= minCost) {
            Unit template = bestAvailable(candidates, heads, capacity, maxPoints - army.getPoints(), usedTypes);
            if (template == null) {
                break;
            }
            usedTypes.add(template.getUnitType());
            recruit(army, template, maxPoints);
        }
        return army;
    }

    private static void recruit(Army army, Unit template, int maxPoints) {
        int free = FIELD_CAPACITY - army.getUnits().size();
        int affordable = (maxPoints - army.getPoints()) / template.getCost();
        int count = Math.min(TYPE_LIMIT, Math.min(free, affordable));
        String type = template.getUnitType();
        for (int i = 1; i <= count; i++) {
            int slot = army.getUnits().size();
            int x = COLUMNS - 1 - slot / HEIGHT;
            int y = slot % HEIGHT;
            army.getUnits().add(new Unit(type + " " + i, type, template.getHealth(), template.getBaseAttack(),
                    template.getCost(), template.getAttackType(), copy(template.getAttackBonuses()),
                    copy(template.getDefenceBonuses()), x, y));
        }
        army.setPoints(army.getPoints() + count * template.getCost());
    }

    private static Unit bestAvailable(List<Unit> candidates, int[] heads, int groupSize,
                                      int remaining, Set<String> usedTypes) {
        Unit best = null;
        for (int group = 0; group < heads.length; group++) {
            int end = Math.min((group + 1) * groupSize, candidates.size());
            while (heads[group] < end) {
                Unit unit = candidates.get(heads[group]);
                // Бюджет только уменьшается, к пропущенным шаблонам возвращаться не нужно.
                if (unit.getCost() > remaining || usedTypes.contains(unit.getUnitType())) {
                    heads[group]++;
                    continue;
                }
                if (best == null || compareEfficiency(unit, best) < 0) {
                    best = unit;
                }
                break;
            }
        }
        return best;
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
