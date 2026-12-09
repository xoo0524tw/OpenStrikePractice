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

    public BotProfile(ConfigurationSection var1) {
        this.name = var1.getString("name");
        if (var1.contains("skin.textures") && var1.contains("skin.signature")) {
            this.skinTextures = var1.getString("skin.textures");
            this.skinSignature = var1.getString("skin.signature");
        } else {
            this.skinTextures = null;
            this.skinSignature = null;
        }
    }

    public NPC spawnNPC(String var1) {
        if (!this.isValid()) {
            return null;
        }
        ChatColor var2;
        try {
            var2 = ChatColor.valueOf(var1);
        } catch (Exception var4) {
            var2 = ChatColor.RESET;
        }
        NPC var3 = NPCUtil.getNPCRegistry().createNPC(EntityType.PLAYER, var2 + this.name);
        ((SkinTrait) var3.getOrAddTrait(SkinTrait.class))
                .setSkinPersistent(this.name, this.skinSignature, this.skinTextures);
        return var3;
    }

    public boolean isValid() {
        return this.name != null
                && !this.name.isEmpty()
                && this.skinTextures != null
                && !this.skinTextures.isEmpty()
                && this.skinSignature != null
                && !this.skinSignature.isEmpty();
    }
}
