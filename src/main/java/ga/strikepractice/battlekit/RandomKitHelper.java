package ga.strikepractice.battlekit;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.SPDebugger;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class RandomKitHelper {
    public static BattleKit selectRandomKit(BattleKit kit, boolean ranked, BattleKitType... kitTypes) {
        List<BattleKitType> requestedTypes = Arrays.asList(kitTypes);
        return selectRandomKit(kit, candidateKit -> candidateKit.isElo() == ranked
                && candidateKit.getKitTypes().stream().anyMatch(requestedTypes::contains));
    }

    public static BattleKit selectRandomKit(BattleKit kit, Predicate<BattleKit> predicate) {
        if (!kit.isRandomKit()) {
            SPDebugger.debug("Kit is not a random kit: " + kit.getName());
            return kit;
        }
        SPDebugger.debug("Kit " + kit.getName() + " has random kit enabled... selecting a random one");
        StrikePractice plugin = StrikePractice.getInstance();
        List<BattleKit> kits = plugin.kits.stream().filter(candidateKit -> candidateKit.getIcon() != null
                && !candidateKit.isRandomKit() && predicate.test(candidateKit)).collect(Collectors.toList());
        SPDebugger.debug("Choosing a random kit from " + kits.size() + " available kits for " + kit.getName()
                + ": " + kits.stream().map(BattleKit::getName).collect(Collectors.joining(", ")));
        if (kits.isEmpty()) {
            throw new IllegalArgumentException("No kits found for random kit: " + kit.getName());
        }
        return kits.get(StrikePractice.random.nextInt(kits.size()));
    }
}
