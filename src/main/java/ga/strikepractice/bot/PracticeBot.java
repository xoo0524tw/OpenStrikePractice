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
        Entity entity = this.npc != null ? this.npc.getEntity() : null;
        return entity != null ? (Player) entity : null;
    }

    public abstract void destroy();

    public abstract boolean isLegacy();
}
