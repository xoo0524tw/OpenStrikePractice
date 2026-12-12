package ga.strikepractice.battlekit;

import ga.strikepractice.api.APIClass;

import java.util.Arrays;
import java.util.Optional;

@APIClass
public enum BattleKitType {
    ANY, DUEL, BOT_FIGHT, QUEUE, PARTY_VS_PARTY, PARTY_FFA, PARTY_SPLIT, PREMIUM_QUEUE,
            PARTY_QUEUE, BRACKETS, LMS, NONE;

    public static BattleKitType byName(String kitName) {
        Optional<BattleKitType> matchingType = Arrays.stream(values())
                .filter(battleKitType -> battleKitType.toString().equalsIgnoreCase(kitName)).findFirst();
        if (matchingType.isPresent()) {
            return matchingType.get();
        }
        if (kitName.contains("any")) {
            return ANY;
        }
        if (kitName.contains("ffa")) {
            return PARTY_FFA;
        }
        if (kitName.contains("split")) {
            return PARTY_SPLIT;
        }
        if (kitName.contains("party")) {
            return PARTY_VS_PARTY;
        }
        if (!(!kitName.contains("2v2") && (!kitName.contains("party") || !kitName.contains("queue")))) {
            return PARTY_QUEUE;
        }

        if (kitName.contains("duel")) {
            return DUEL;
        }
        if (kitName.contains("bot")) {
            return BOT_FIGHT;
        }
        if (kitName.contains("queue")) {
            return QUEUE;
        }
        if (kitName.contains("premium")) {
            return PREMIUM_QUEUE;
        }
        return kitName.contains("none") ? NONE : null;
    }
}
