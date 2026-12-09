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

    public SpawnItem(Player var1, String var2, String var3) {
        this.item = var1.getItemInHand();
        this.slot = var1.getInventory().getHeldItemSlot();
        this.name = var2;
        if (!var3.startsWith("/")) {
            this.command = "/" + var3;
        } else {
            this.command = var3;
        }
    }

    public SpawnItem(Map<String, Object> var1) {
        if (var1 != null) {
            if (!var1.isEmpty()) {
                if (var1.containsKey("name") && var1.get("name") instanceof String) {
                    this.name = ((String) var1.get("name")).replace(" ", "");
                }
                if (var1.containsKey("permission") && var1.get("permission") instanceof String) {
                    this.permission = (String) var1.get("permission");
                }
                if (var1.containsKey("slot") && var1.get("slot") instanceof Integer) {
                    this.slot = (Integer) var1.get("slot");
                }
                if (var1.containsKey("item") && var1.get("item") instanceof ItemStack) {
                    this.item = (ItemStack) var1.get("item");
                    if (this.item.hasItemMeta()) {
                        ItemMeta var2 = this.item.getItemMeta();
                        if (var2.hasDisplayName()) {
                            var2.setDisplayName(CommonUtil.translateColors(var2.getDisplayName()));
                        }
                        if (var2.hasLore()) {
                            var2.setLore(
                                    var2.getLore().stream()
                                            .map(CommonUtil::translateColors)
                                            .collect(Collectors.toList()));
                        }
                        this.item.setItemMeta(var2);
                    }
                }
                if (var1.containsKey("command") && var1.get("command") instanceof String) {
                    this.command = (String) var1.get("command");
                }
                if (var1.containsKey("party") && var1.get("party") instanceof Boolean) {
                    this.party = (Boolean) var1.get("party");
                }
                if (var1.containsKey("party-owner-only")
                        && var1.get("party-owner-only") instanceof Boolean) {
                    this.partyOwnerOnly = (Boolean) var1.get("party-owner-only");
                }
                if (var1.containsKey("queue") && var1.get("queue") instanceof Boolean) {
                    this.queue = (Boolean) var1.get("queue");
                }
                if (this.name == null) {
                    assert this.command != null
                            : "SpawnItem command and name for spawnitem " + this.item + " is null!";
                    this.name = this.command.replace("/", "").replace(" ", "");
                }
            }
        }
    }

    public Map<String, Object> serialize() {
        HashMap var1 = new HashMap();
        var1.put("name", this.name);
        var1.put("item", this.item);
        var1.put("slot", this.slot);
        var1.put("command", this.command);
        if (this.permission != null) {
            var1.put("permission", this.permission);
        }
        if (this.party) {
            var1.put("party", this.party);
        }
        if (this.partyOwnerOnly) {
            var1.put("party-owner-only", this.partyOwnerOnly);
        }
        if (this.queue) {
            var1.put("queue", this.queue);
        }
        return var1;
    }

    public String getName() {
        return this.name;
    }

    public void setName(String var1) {
        this.name = var1;
    }

    public boolean hasPermission() {
        return this.permission != null;
    }

    public String getPermission() {
        return this.permission;
    }

    public void setPermission(String var1) {
        this.permission = var1;
    }

    public boolean isQueue() {
        return this.queue;
    }

    public void setQueue(boolean var1) {
        this.queue = var1;
    }

    public boolean isPartyOwnerOnly() {
        return this.partyOwnerOnly;
    }

    public void setPartyOwnerOnly(boolean var1) {
        this.partyOwnerOnly = var1;
    }

    public ItemStack getItem() {
        return this.item;
    }

    public void setItem(ItemStack var1) {
        this.item = var1;
    }

    public boolean isParty() {
        return this.party;
    }

    public void setParty(boolean var1) {
        this.party = var1;
    }

    public String getCommand() {
        return this.command;
    }

    public void setCommand(String var1) {
        this.command = var1;
    }

    public int getSlot() {
        return this.slot;
    }

    public void setSlot(int var1) {
        this.slot = var1;
    }
}
