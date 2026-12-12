package ga.strikepractice.bot.profile;

import ga.strikepractice.utils.NPCUtil;

import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.trait.SkinTrait;
import net.md_5.bungee.api.ChatColor;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;

public class BotProfile {
    private final String name;
    private final String skinTextures;
    private final String skinSignature;

    public BotProfile(ConfigurationSection configurationSection) {
        this.name = configurationSection.getString("name");
        if (configurationSection.contains("skin.textures") && configurationSection.contains("skin.signature")) {
            this.skinTextures = configurationSection.getString("skin.textures");
            this.skinSignature = configurationSection.getString("skin.signature");
        } else {
            this.skinTextures = null;
            this.skinSignature = null;
        }
    }

    public NPC spawnNPC(String name) {
        if (!this.isValid()) {
            return null;
        }
        ChatColor chatColor;
        try {
            chatColor = ChatColor.valueOf(name);
        } catch (Exception ignored) {
            chatColor = ChatColor.RESET;
        }
        NPC npc = NPCUtil.getNPCRegistry().createNPC(EntityType.PLAYER, chatColor + this.name);
        ((SkinTrait) npc.getOrAddTrait(SkinTrait.class))
                .setSkinPersistent(this.name, this.skinSignature, this.skinTextures);
        return npc;
    }

    public boolean isValid() {
        return this.name != null && !this.name.isEmpty() && this.skinTextures != null
                && !this.skinTextures.isEmpty() && this.skinSignature != null && !this.skinSignature.isEmpty();
    }
}
