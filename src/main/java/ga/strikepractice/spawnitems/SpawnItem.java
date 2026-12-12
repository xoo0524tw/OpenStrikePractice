package ga.strikepractice.spawnitems;

import ga.strikepractice.utils.CommonUtil;

import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.configuration.serialization.SerializableAs;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@SerializableAs("SpawnItem")
public class SpawnItem implements ConfigurationSerializable {
    private ItemStack item;
    private String command;
    private String name;
    private String permission;
    private int slot;
    private boolean party;
    private boolean partyOwnerOnly;
    private boolean queue;

    public SpawnItem(Player player, String name, String command) {
        this.item = player.getItemInHand();
        this.slot = player.getInventory().getHeldItemSlot();
        this.name = name;
        if (!command.startsWith("/")) {
            this.command = "/" + command;
        } else {
            this.command = command;
        }
    }

    public SpawnItem(Map<String, Object> map) {
        if ((map != null) && (!map.isEmpty())) {
            if (map.containsKey("name") && map.get("name") instanceof String) {
                this.name = ((String) map.get("name")).replace(" ", "");
            }
            if (map.containsKey("permission") && map.get("permission") instanceof String) {
                this.permission = (String) map.get("permission");
            }
            if (map.containsKey("slot") && map.get("slot") instanceof Integer) {
                this.slot = (Integer) map.get("slot");
            }
            if (map.containsKey("item") && map.get("item") instanceof ItemStack) {
                this.item = (ItemStack) map.get("item");
                if (this.item.hasItemMeta()) {
                    ItemMeta meta = this.item.getItemMeta();
                    if (meta.hasDisplayName()) {
                        meta.setDisplayName(CommonUtil.translateColors(meta.getDisplayName()));
                    }
                    if (meta.hasLore()) {
                        meta.setLore(meta.getLore().stream().map(CommonUtil::translateColors)
                                .collect(Collectors.toList()));
                    }
                    this.item.setItemMeta(meta);
                }
            }
            if (map.containsKey("command") && map.get("command") instanceof String) {
                this.command = (String) map.get("command");
            }
            if (map.containsKey("party") && map.get("party") instanceof Boolean) {
                this.party = (Boolean) map.get("party");
            }
            if (map.containsKey("party-owner-only") && map.get("party-owner-only") instanceof Boolean) {
                this.partyOwnerOnly = (Boolean) map.get("party-owner-only");
            }
            if (map.containsKey("queue") && map.get("queue") instanceof Boolean) {
                this.queue = (Boolean) map.get("queue");
            }
            if (this.name == null) {
                assert this.command != null : "SpawnItem command and name for spawnitem " + this.item + " is null!";
                this.name = this.command.replace("/", "").replace(" ", "");
            }
        }
    }

    public Map<String, Object> serialize() {
        HashMap<String, Object> serialized = new HashMap<>();
        serialized.put("name", this.name);
        serialized.put("item", this.item);
        serialized.put("slot", this.slot);
        serialized.put("command", this.command);
        if (this.permission != null) {
            serialized.put("permission", this.permission);
        }
        if (this.party) {
            serialized.put("party", this.party);
        }
        if (this.partyOwnerOnly) {
            serialized.put("party-owner-only", this.partyOwnerOnly);
        }
        if (this.queue) {
            serialized.put("queue", this.queue);
        }
        return serialized;
    }

    public String getName() {
        return this.name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean hasPermission() {
        return this.permission != null;
    }

    public String getPermission() {
        return this.permission;
    }

    public void setPermission(String permission) {
        this.permission = permission;
    }

    public boolean isQueue() {
        return this.queue;
    }

    public void setQueue(boolean queue) {
        this.queue = queue;
    }

    public boolean isPartyOwnerOnly() {
        return this.partyOwnerOnly;
    }

    public void setPartyOwnerOnly(boolean partyOwnerOnly) {
        this.partyOwnerOnly = partyOwnerOnly;
    }

    public ItemStack getItem() {
        return this.item;
    }

    public void setItem(ItemStack item) {
        this.item = item;
    }

    public boolean isParty() {
        return this.party;
    }

    public void setParty(boolean party) {
        this.party = party;
    }

    public String getCommand() {
        return this.command;
    }

    public void setCommand(String command) {
        this.command = command;
    }

    public int getSlot() {
        return this.slot;
    }

    public void setSlot(int slot) {
        this.slot = slot;
    }
}
