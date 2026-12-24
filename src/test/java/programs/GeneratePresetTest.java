package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class GeneratePresetTest {
    private final GeneratePresetImpl generator = new GeneratePresetImpl();

    private Unit template(String type, int health, int attack, int cost) {
        return new Unit(type, type, health, attack, cost, "melee",
                Map.of("a", 1.5), Map.of("b", 0.5), -1, -1);
    }

    @Test
    void ranksByAttackThenHealthPerPointAndUsesRemainingBudget() {
        Unit weak = template("weak", 5, 3, 10);
        Unit strong = template("strong", 30, 6, 20);
        Unit efficient = template("efficient", 1, 4, 10);
        Army army = generator.generate(List.of(weak, strong, efficient), 140);
        List<Unit> units = army.getUnits();
        assertEquals(13, units.size());
        assertEquals(140, army.getPoints());
        assertEquals("efficient", units.get(0).getUnitType());
        assertEquals("strong", units.get(11).getUnitType());
        assertEquals("weak", units.get(12).getUnitType());
    }

    @Test
    void respectsLimitsAndCopiesEachUnitIndependently() {
        Unit archer = template("archer", 10, 11, 25);
        List<Unit> types = List.of(archer, archer, template("knight", 20, 10, 25),
                template("swordsman", 15, 9, 25), template("pikeman", 16, 8, 25));
        Army army = generator.generate(types, 1500);
        assertEquals(44, army.getUnits().size());
        assertEquals(1100, army.getPoints());
        Set<String> names = new HashSet<>();
        Set<Integer> positions = new HashSet<>();
        for (Unit unit : army.getUnits()) {
            assertTrue(unit.isAlive());
            assertTrue(names.add(unit.getName()));
            assertTrue(unit.getxCoordinate() >= 0 && unit.getxCoordinate() <= 2);
            assertTrue(unit.getyCoordinate() >= 0 && unit.getyCoordinate() < 21);
            assertTrue(positions.add(unit.getxCoordinate() * 21 + unit.getyCoordinate()));
        }
        for (Unit type : types) {
            assertEquals(11, army.getUnits().stream().filter(u -> u.getUnitType().equals(type.getUnitType())).count());
        }
        Unit first = army.getUnits().get(0);
        assertNotSame(archer, first);
        assertEquals(archer.getAttackType(), first.getAttackType());
        assertEquals(archer.getDefenceBonuses(), first.getDefenceBonuses());
        first.getAttackBonuses().clear();
        assertEquals(archer.getAttackBonuses(), army.getUnits().get(1).getAttackBonuses());
        assertEquals(-1, archer.getxCoordinate());
    }

    @Test
    void handlesEmptyInputSmallBudgetAndLargeNumbers() {
        Unit expensive = template("a", 100, 1_500_000_001, 1_500_000_000);
        Unit cheaper = template("b", 200, 1_000_000_000, 1_000_000_000);
        assertTrue(generator.generate(List.of(), 1500).getUnits().isEmpty());
        assertTrue(generator.generate(List.of(expensive), 0).getUnits().isEmpty());
        assertTrue(generator.generate(List.of(expensive), 1500).getUnits().isEmpty());
        Army army = generator.generate(List.of(cheaper, expensive), Integer.MAX_VALUE);
        assertEquals(1_500_000_000, army.getPoints());
        assertEquals("a", army.getUnits().get(0).getUnitType());
    }
}
