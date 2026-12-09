package ga.strikepractice.battlekit;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.SPDebugger;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class RandomKitHelper {

    public static BattleKit selectRandomKit(BattleKit var0, boolean var1, BattleKitType... var2) {
        List var3 = Arrays.asList(var2);
        return selectRandomKit(
                var0,
                var2x ->
                        var2x.isElo() == var1
                                && var2x.getKitTypes().stream().anyMatch(var3::contains));
    }

    public static BattleKit selectRandomKit(BattleKit var0, Predicate<BattleKit> var1) {
        if (!var0.isRandomKit()) {
            SPDebugger.debug("Kit is not a random kit: " + var0.getName());
            return var0;
        } else {
            SPDebugger.debug(
                    "Kit " + var0.getName() + " has random kit enabled... selecting a random one");
            StrikePractice var2 = StrikePractice.getInstance();
            List<BattleKit> var3 =
                    var2.kits.stream()
                            .filter(
                                    var1x ->
                                            var1x.getIcon() != null
                                                    && !var1x.isRandomKit()
                                                    && var1.test(var1x))
                            .collect(Collectors.toList());
            SPDebugger.debug(
                    "Choosing a random kit from "
                            + var3.size()
                            + " available kits for "
                            + var0.getName()
                            + ": "
                            + var3.stream()
                                    .map(BattleKit::getName)
                                    .collect(Collectors.joining(", ")));
            if (var3.isEmpty()) {
                throw new IllegalArgumentException(
                        "No kits found for random kit: " + var0.getName());
            } else {
                return (BattleKit) var3.get(StrikePractice.random.nextInt(var3.size()));
            }
        }
    }
}
