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

    public FightBot(BotSettings settings, Location location, List<UUID> playerIds, Fight fight) {
        this.settings = settings;
        this.npc = settings.createNPC(location);
        if (this.npc != null) {
            this.npc.setProtected(false);
            AITrait aiTrait = (AITrait) this.npc.getOrAddTrait(CombatVersion.current().getTraitClass());
            aiTrait.setTargets(playerIds);
            AbstractFight.setCurrentFight(aiTrait.getBotPlayer(), fight);
            NPCUtil.equipKit(this.npc, fight.getKit());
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
