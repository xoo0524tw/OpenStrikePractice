package ga.strikepractice.bot;

import ga.strikepractice.api.APIClass;
import ga.strikepractice.bot.ai.AITrait;
import ga.strikepractice.bot.ai.CombatVersion;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.utils.NPCUtil;

import org.bukkit.Location;

import java.util.List;
import java.util.UUID;

@APIClass
public class FightBot extends PracticeBot {

    private final BotSettings settings;

    public FightBot(BotSettings var1, Location var2, List<UUID> var3, Fight var4) {
        this.settings = var1;
        this.npc = var1.createNPC(var2);
        if (this.npc != null) {
            this.npc.setProtected(false);
            AITrait var5 =
                    (AITrait) this.npc.getOrAddTrait(CombatVersion.current().getTraitClass());
            var5.setTargets(var3);
            AbstractFight.setCurrentFight(var5.getBotPlayer(), var4);
            NPCUtil.equipKit(this.npc, var4.getKit());
        }
    }

    public BotSettings getSettings() {
        return this.settings;
    }

    @Override
    public void destroy() {
        if (this.npc.isSpawned()) {
            this.npc.despawn();
            this.npc.destroy();
        }
    }

    @Override
    public boolean isLegacy() {
        return false;
    }
}
