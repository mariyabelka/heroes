package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Program;
import com.battle.heroes.army.programs.computer.ComputerKnightProgram;
import com.battle.heroes.army.programs.user.UserSwordsmanProgram;
import com.battle.heroes.util.GameSpeedUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

@Timeout(5)
class SimulateBattleTest {
    private final SimulateBattleImpl battle = new SimulateBattleImpl();
    private final List<String> turns = new ArrayList<>();

    SimulateBattleTest() {
        battle.setPrintBattleLog((attacker, target) ->
                turns.add(attacker.getName() + " " + (target == null ? "-" : target.getName())));
    }

    private Unit fighter(String name, int attack) {
        Unit unit = new Unit(name, name, 10, attack, 1, "melee", Map.of(), Map.of(), 24, 0);
        onTurn(unit, () -> null);
        return unit;
    }

    private void onTurn(Unit actor, Supplier<Unit> action) {
        actor.setProgram(new Program(actor, null, null, null) {
            @Override
            public Unit attack() {
                return action.get();
            }
        });
    }

    private Unit kill(Unit unit) {
        unit.setAlive(false);
        return unit;
    }

    @Test
    void skipsDeadBeforeTheirTurnAndLetsLargerArmyFinish() throws InterruptedException {
        Unit first = fighter("A", 10);
        Unit second = fighter("B", 7);
        Unit third = fighter("C", 2);
        Unit victim = fighter("X", 9);
        Unit survivor = fighter("Y", 8);
        onTurn(first, () -> kill(victim));
        onTurn(third, () -> kill(survivor));
        Army players = new Army(List.of(third, first, second));
        battle.simulate(players, new Army(List.of(survivor, victim)));
        assertEquals(List.of("A X", "Y -", "B -", "C Y"), turns);
        assertEquals(List.of(third, first, second), players.getUnits());
    }

    @Test
    void sortsAgainEachRoundAndStopsAtLastDeath() throws InterruptedException {
        Unit a = fighter("A", 4);
        Unit b = fighter("B", 3);
        Unit c = fighter("C", 6);
        onTurn(c, () -> {
            b.setBaseAttack(7);
            a.setHealth(9);
            return a;
        });
        onTurn(b, () -> turns.size() == 3 ? kill(c) : null);
        battle.simulate(new Army(List.of(b, a)), new Army(List.of(c)));
        assertEquals(List.of("C A", "A -", "B -", "B C"), turns);
    }

    @Test
    void handlesSimultaneousDeaths() throws InterruptedException {
        Unit a = fighter("A", 8);
        Unit b = fighter("B", 7);
        Unit c = fighter("C", 6);
        onTurn(a, () -> {
            kill(a);
            return kill(b);
        });
        battle.simulate(new Army(List.of(a)), new Army(List.of(b, c)));
        assertEquals(List.of("A B"), turns);
    }

    @Test
    void skipsEmptyArmiesAndStopsAfterRoundWithoutDamage() throws InterruptedException {
        Army players = new Army(List.of(fighter("A", 1)));
        battle.simulate(players, new Army());
        battle.simulate(new Army(List.of(kill(fighter("X", 1)))), players);
        assertTrue(turns.isEmpty());
        battle.simulate(players, new Army(List.of(fighter("B", 1))));
        assertEquals(List.of("A -", "B -"), turns);
    }

    @Test
    void propagatesInterruption() {
        Unit a = fighter("A", 2);
        a.setProgram(new Program(a, null, null, null) {
            @Override
            public Unit attack() throws InterruptedException {
                throw new InterruptedException();
            }
        });
        assertThrows(InterruptedException.class, () ->
                battle.simulate(new Army(List.of(a)), new Army(List.of(fighter("B", 1)))));
        assertTrue(turns.isEmpty());
    }

    @Test
    void runsRealLibraryProgramsWithGeneratedArmy() throws InterruptedException {
        Unit user = fighter("user", 4);
        Unit template = fighter("knight", 6);
        Army players = new Army(List.of(user));
        Army computers = new GeneratePresetImpl().generate(List.of(template), 1);
        Unit knight = computers.getUnits().get(0);
        GameSpeedUtil speed = new GameSpeedUtil(0);
        var targets = new SuitableForAttackUnitsFinderImpl();
        var paths = new UnitTargetPathFinderImpl();
        user.setProgram(new UserSwordsmanProgram(user, players, computers, speed, targets, paths));
        knight.setProgram(new ComputerKnightProgram(knight, computers, players, speed, targets, paths));

        battle.simulate(players, computers);

        assertEquals(List.of("knight 1 user", "user knight 1", "knight 1 user"), turns);
        assertFalse(user.isAlive());
        assertEquals(6, knight.getHealth());
        assertEquals(24, user.getxCoordinate());
        assertEquals(2, knight.getxCoordinate());
    }

    @Test
    void completesLargeBattleWithoutRescanningAfterEveryDeath() throws InterruptedException {
        Army players = new Army();
        Army computers = new Army();
        int size = 10_000;
        for (int i = 0; i < size; i++) {
            Unit a = fighter("A", 2);
            Unit b = fighter("B", 1);
            onTurn(a, () -> kill(b));
            players.getUnits().add(a);
            computers.getUnits().add(b);
        }
        battle.simulate(players, computers);
        assertEquals(2 * size - 1, turns.size());
        assertTrue(computers.getUnits().stream().noneMatch(Unit::isAlive));
    }
}
