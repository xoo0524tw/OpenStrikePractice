package ga.strikepractice.bot;

import ga.strikepractice.api.APIClass;

import net.citizensnpcs.api.npc.NPC;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

@APIClass
public abstract class PracticeBot {
    protected NPC npc;

    public NPC getNPC() {
        return this.npc;
    }

    public Player getBukkitEntity() {
        Entity var1 = this.npc != null ? this.npc.getEntity() : null;
        return var1 != null ? (Player) var1 : null;
    }

    public abstract void destroy();

    public abstract boolean isLegacy();
}
