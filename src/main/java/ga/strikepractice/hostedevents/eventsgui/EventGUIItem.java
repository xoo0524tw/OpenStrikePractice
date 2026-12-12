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

    public EventGUIItem(ItemStack item, String command, int slot) {
        this.item = item;
        this.command = command;
        this.slot = slot;
    }

    public EventGUIItem(Map<String, Object> itemData) {
        if ((itemData != null) && (!itemData.isEmpty())) {
            if (itemData.containsKey("slot") && itemData.get("slot") instanceof Integer) {
                this.slot = (Integer) itemData.get("slot");
            }
            if (itemData.containsKey("item") && itemData.get("item") instanceof ItemStack) {
                this.item = (ItemStack) itemData.get("item");
            }
            if (itemData.containsKey("command") && itemData.get("command") instanceof String) {
                this.command = (String) itemData.get("command");
            }
        }
    }

    public Map<String, Object> serialize() {
        HashMap<String, Object> serialized = new HashMap<>();
        serialized.put("item", this.item);
        serialized.put("slot", this.slot);
        serialized.put("command", this.command);
        return serialized;
    }

    public void execute(Player player) {
        if (!this.command.startsWith("/")) {
            this.command = "/" + this.command;
        }
        player.chat(this.command);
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

    public void setCommand(String command) {
        this.command = command;
    }

    public void setItem(ItemStack item) {
        this.item = item;
    }

    public void setSlot(int slot) {
        this.slot = slot;
    }
}
