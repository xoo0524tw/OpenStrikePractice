package ga.strikepractice.misc;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.bot.ai.AITrait;
import ga.strikepractice.bot.ai.CombatVersion;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.npc.CitizensNPC;
import ga.strikepractice.utils.NPCUtil;

import net.citizensnpcs.api.npc.NPC;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

public class BotSumoRunnable extends BukkitRunnable {

    private final StrikePractice plugin;

    public BotSumoRunnable(StrikePractice var1) {
        this.runTaskTimer(this.plugin = var1, 100L, 20L);
    }

    public void run() {
        if (this.plugin.getBotManager().isModernBotsEnabled()) {
            this.checkModernBots();
        } else {
            this.checkLegacyBots();
        }
    }

    private void checkLegacyBots() {
        for (CitizensNPC var2 : CitizensNPC.npcMap.values()) {
            if (var2.getBukkitEntity() != null) {
                Location var3 = var2.getBukkitEntity().getLocation();
                Material var4 = var3.getBlock().getType();
                if (!var2.getBukkitEntity().isDead()
                        && var4 != null
                        && var4.toString().contains("WATER")) {
                    Fight var5 = AbstractFight.getCurrentFight(var2.getBukkitEntity());
                    if (var5 != null
                            && var5.getKit() != null
                            && var5.getKit().getName().contains("sumo")) {
                        var2.getBukkitEntity().setHealth(0.0);
                    }
                }
            }
        }
    }

    private void checkModernBots() {
        for (NPC var2 : NPCUtil.getNPCRegistry()) {
            AITrait var3 = (AITrait) var2.getTraitNullable(CombatVersion.current().getTraitClass());
            if (var3 != null) {
                Player var4 = var3.getBotPlayer();
                if (var4 != null && !var4.isDead()) {
                    Fight var5 = AbstractFight.getCurrentFight(var4);
                    if (var5 != null
                            && !var5.hasEnded()
                            && var5.getKit() != null
                            && var5.getKit().getName().contains("sumo")) {
                        Location var6 = var4.getLocation();
                        Material var7 = var6.getBlock().getType();
                        if (var7 != null && var7.toString().contains("WATER")) {
                            var4.setHealth(0.0);
                        }
                    }
                }
            }
        }
    }
}
