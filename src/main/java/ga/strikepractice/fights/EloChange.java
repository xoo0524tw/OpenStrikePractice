package ga.strikepractice.fights;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.battlekit.BattleKit;

@APIClass
public class EloChange {
    private final BattleKit kit;
    private final int eloChange;

    public EloChange(BattleKit kit, int eloChange) {
        this.kit = kit;
        this.eloChange = eloChange;
    }

    public int getEloChange() {
        return this.eloChange;
    }

    public BattleKit getKit() {
        return this.kit;
    }
}
