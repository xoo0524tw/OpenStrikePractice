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

    public BotSumoRunnable(StrikePractice plugin) {
        this.runTaskTimer(this.plugin = plugin, 100L, 20L);
    }

    public void run() {
        if (this.plugin.getBotManager().isModernBotsEnabled()) {
            this.checkModernBots();
        } else {
            this.checkLegacyBots();
        }
    }

    private void checkLegacyBots() {
        for (CitizensNPC citizensNPC : CitizensNPC.npcMap.values()) {
            if (citizensNPC.getBukkitEntity() != null) {
                Location location = citizensNPC.getBukkitEntity().getLocation();
                Material type = location.getBlock().getType();
                if (!citizensNPC.getBukkitEntity().isDead() && type != null && type.toString().contains("WATER")) {
                    Fight fight = AbstractFight.getCurrentFight(citizensNPC.getBukkitEntity());
                    if (fight != null && fight.getKit() != null && fight.getKit().getName().contains("sumo")) {
                        citizensNPC.getBukkitEntity().setHealth(0.0);
                    }
                }
            }
        }
    }

    private void checkModernBots() {
        for (NPC npc : NPCUtil.getNPCRegistry()) {
            AITrait aiTrait = (AITrait) npc.getTraitNullable(CombatVersion.current().getTraitClass());
            if (aiTrait != null) {
                Player botPlayer = aiTrait.getBotPlayer();
                if (botPlayer != null && !botPlayer.isDead()) {
                    Fight fight = AbstractFight.getCurrentFight(botPlayer);
                    if (fight != null && !fight.hasEnded() && fight.getKit() != null
                            && fight.getKit().getName().contains("sumo")) {
                        Location location = botPlayer.getLocation();
                        Material type = location.getBlock().getType();
                        if (type != null && type.toString().contains("WATER")) {
                            botPlayer.setHealth(0.0);
                        }
                    }
                }
            }
        }
    }
}
