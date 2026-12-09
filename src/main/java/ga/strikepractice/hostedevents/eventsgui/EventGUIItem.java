package ga.strikepractice.hostedevents.eventsgui;

import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.configuration.serialization.SerializableAs;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

@SerializableAs("GUIItem")
public class EventGUIItem implements ConfigurationSerializable {
    private ItemStack item;
    private String command;
    private int slot;

    public EventGUIItem(ItemStack var1, String var2, int var3) {
        this.item = var1;
        this.command = var2;
        this.slot = var3;
    }

    public EventGUIItem(Map<String, Object> var1) {
        if (var1 != null) {
            if (!var1.isEmpty()) {
                if (var1.containsKey("slot") && var1.get("slot") instanceof Integer) {
                    this.slot = (Integer) var1.get("slot");
                }
                if (var1.containsKey("item") && var1.get("item") instanceof ItemStack) {
                    this.item = (ItemStack) var1.get("item");
                }
                if (var1.containsKey("command") && var1.get("command") instanceof String) {
                    this.command = (String) var1.get("command");
                }
            }
        }
    }

    public Map<String, Object> serialize() {
        HashMap var1 = new HashMap();
        var1.put("item", this.item);
        var1.put("slot", this.slot);
        var1.put("command", this.command);
        return var1;
    }

    public void execute(Player var1) {
        if (!this.command.startsWith("/")) {
            this.command = "/" + this.command;
        }
        var1.chat(this.command);
    }

    public String getCommand() {
        return this.command;
    }

    public ItemStack getItem() {
        return this.item;
    }

    public int getSlot() {
        return this.slot;
    }

    public void setCommand(String var1) {
        this.command = var1;
    }

    public void setItem(ItemStack var1) {
        this.item = var1;
    }

    public void setSlot(int var1) {
        this.slot = var1;
    }
}
