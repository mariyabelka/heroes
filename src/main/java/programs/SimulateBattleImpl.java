package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SimulateBattleImpl implements SimulateBattle {
    private static final Comparator<Unit> BY_ATTACK = Comparator.comparingInt(Unit::getBaseAttack).reversed();
    private PrintBattleLog printBattleLog;

    public void setPrintBattleLog(PrintBattleLog printBattleLog) {
        this.printBattleLog = printBattleLog;
    }

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        List<Unit> players = new ArrayList<>(playerArmy.getUnits());
        List<Unit> computers = new ArrayList<>(computerArmy.getUnits());
        while (true) {
            players.removeIf(unit -> !unit.isAlive());
            computers.removeIf(unit -> !unit.isAlive());
            if (players.isEmpty() || computers.isEmpty()) {
                return;
            }
            players.sort(BY_ATTACK);
            computers.sort(BY_ATTACK);
            long healthBefore = health(players) + health(computers);
            boolean playerTurn = players.get(0).getBaseAttack() >= computers.get(0).getBaseAttack();
            int playerIndex = 0;
            int computerIndex = 0;
            int playersAlive = players.size();
            int computersAlive = computers.size();

            while (playersAlive > 0 && computersAlive > 0) {
                // Пропуск погибшего не расходует ход его армии.
                while (playerIndex < players.size() && !players.get(playerIndex).isAlive()) {
                    playerIndex++;
                }
                while (computerIndex < computers.size() && !computers.get(computerIndex).isAlive()) {
                    computerIndex++;
                }
                if (playerIndex == players.size() && computerIndex == computers.size()) {
                    break;
                }
                if (playerIndex == players.size()) {
                    playerTurn = false;
                } else if (computerIndex == computers.size()) {
                    playerTurn = true;
                }

                Unit attacker = playerTurn ? players.get(playerIndex++) : computers.get(computerIndex++);
                Unit target = attacker.getProgram().attack();
                if (printBattleLog != null) {
                    printBattleLog.printBattleLog(attacker, target);
                }
                if (target != null && !target.isAlive()) {
                    if (playerTurn) {
                        computersAlive--;
                    } else {
                        playersAlive--;
                    }
                }
                if (!attacker.isAlive()) {
                    if (playerTurn) {
                        playersAlive--;
                    } else {
                        computersAlive--;
                    }
                }
                playerTurn = !playerTurn;
            }
            // Без урона за полный раунд противники могут бесконечно пропускать ходы.
            if (health(players) + health(computers) == healthBefore) {
                return;
            }
        }
    }

    private static long health(List<Unit> units) {
        long total = 0;
        for (Unit unit : units) {
            if (unit.isAlive()) {
                total += unit.getHealth();
            }
        }
        return total;
    }
}
