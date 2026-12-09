package ga.strikepractice.bot;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.bot.ai.CombatVersion;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.npc.CitizensNPC;
import ga.strikepractice.utils.NPCUtil;

import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.trait.TraitInfo;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class BotManager {

    final StrikePractice plugin = StrikePractice.getInstance();

    private TraitInfo traitInfo;

    private final Map<String, BotSettings> settings =
            Collections.synchronizedMap(new LinkedHashMap<>());

    public BotManager() {
        CitizensNPC.onEnable();
        if (this.isModernBotsEnabled()) {
            this.traitInfo = TraitInfo.create(CombatVersion.current().getTraitClass());
            CitizensAPI.getTraitFactory().registerTrait(this.traitInfo);
            File var1 = new File(this.plugin.getDataFolder(), "bots.yml");
            if (!var1.exists()) {
                String var2;
                switch (CombatVersion.current()) {
                    case dY:
                        var2 = "version-specific/bots/modern-bot-settings.yml";
                        break;
                    case dX:
                    default:
                        var2 = "version-specific/bots/legacy-bot-settings.yml";
                }
                try {
                    InputStream var3 = this.plugin.getResource(var2);
                    try {
                        Files.copy(var3, var1.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    } catch (Throwable var7) {
                        if (var3 != null) {
                            try {
                                var3.close();
                            } catch (Throwable var6) {
                                var7.addSuppressed(var6);
                            }
                        }
                        throw var7;
                    }
                    if (var3 != null) {
                        var3.close();
                    }
                } catch (Exception var8) {
                    Bukkit.getLogger().warning("Failed to save default bots config.");
                }
            }
            YamlConfiguration var9 = YamlConfiguration.loadConfiguration(var1);
            for (String var4 : var9.getConfigurationSection("bot-settings").getKeys(false)) {
                ConfigurationSection var5 = var9.getConfigurationSection("bot-settings." + var4);
                this.settings.put(var4, new BotSettings(var5));
            }
        }
    }

    public boolean isModernBotsEnabled() {
        return this.plugin.getConfiguration().getBoolean("use-modern-bots")
                && (CombatVersion.current() == CombatVersion.dX || NPCUtil.supportsModernCombat());
    }

    public PracticeBot spawnModernBot(String var1, Location var2, List<UUID> var3, Fight var4) {
        BotSettings var5 = this.settings.get(var1);
        return var5 == null ? null : new FightBot(var5, var2, var3, var4);
    }

    public PracticeBot spawnLegacyBot(
            String var1,
            String var2,
            Location var3,
            Fight var4,
            List<UUID> var5,
            CitizensNPC.Difficulty var6) {
        CitizensNPC var7 = new CitizensNPC(var1, var2, var3);
        var7.startCombatTask(var5, var4, var6);
        return var7;
    }

    public Map<String, BotSettings> getSettings() {
        return this.settings;
    }

    public void shutdown() {
        try {
            CitizensAPI.getTraitFactory().deregisterTrait(this.traitInfo);
        } catch (Throwable var2) {
        }
    }
}
