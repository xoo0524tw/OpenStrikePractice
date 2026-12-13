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

    private final Map<String, BotSettings> settings = Collections.synchronizedMap(new LinkedHashMap<>());

    public BotManager() {
        CitizensNPC.onEnable();
        if (this.isModernBotsEnabled()) {
            this.traitInfo = TraitInfo.create(CombatVersion.current().getTraitClass());
            CitizensAPI.getTraitFactory().registerTrait(this.traitInfo);
            File file = new File(this.plugin.getDataFolder(), "bots.yml");
            if (!file.exists()) {
                String configPath;
                switch (CombatVersion.current()) {
                    case MODERN:
                        configPath = "version-specific/bots/modern-bot-settings.yml";
                        break;
                    case LEGACY:
                    default:
                        configPath = "version-specific/bots/legacy-bot-settings.yml";
                }
                try {
                    InputStream inputStream = this.plugin.getResource(configPath);
                    try {
                        Files.copy(inputStream, file.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    } catch (Throwable failure) {
                        if (inputStream != null) {
                            try {
                                inputStream.close();
                            } catch (Throwable throwable) {
                                if (throwable != failure) {
                                    failure.addSuppressed(throwable);
                                }
                            }
                        }
                        throw failure;
                    }
                    if (inputStream != null) {
                        inputStream.close();
                    }
                } catch (Exception ignored) {
                    Bukkit.getLogger().warning("Failed to save default bots config.");
                }
            }
            YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
            for (String difficultyName : config.getConfigurationSection("bot-settings").getKeys(false)) {
                ConfigurationSection botSettings = config.getConfigurationSection("bot-settings." + difficultyName);
                this.settings.put(difficultyName, new BotSettings(botSettings));
            }
        }
    }

    public boolean isModernBotsEnabled() {
        return this.plugin.getConfiguration().getBoolean("use-modern-bots")
                && (CombatVersion.current() == CombatVersion.LEGACY || NPCUtil.supportsModernCombat());
    }

    public PracticeBot spawnModernBot(String name, Location location, List<UUID> targets, Fight fight) {
        BotSettings botSettings = this.settings.get(name);
        return botSettings == null ? null : new FightBot(botSettings, location, targets, fight);
    }

    public PracticeBot spawnLegacyBot(String name, String skinName, Location location,
            Fight fight, List<UUID> targets, CitizensNPC.Difficulty difficulty) {
        CitizensNPC citizensNPC = new CitizensNPC(name, skinName, location);
        citizensNPC.startCombatTask(targets, fight, difficulty);
        return citizensNPC;
    }

    public Map<String, BotSettings> getSettings() {
        return this.settings;
    }

    public void shutdown() {
        try {
            CitizensAPI.getTraitFactory().deregisterTrait(this.traitInfo);
        } catch (Throwable ignored) {
        }
    }
}
