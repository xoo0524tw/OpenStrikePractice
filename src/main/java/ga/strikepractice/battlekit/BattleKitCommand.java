package ga.strikepractice.battlekit;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.ArenaCommand;
import ga.strikepractice.epearlcooldown.PearlManager;
import ga.strikepractice.playerkits.PlayerKits;
import ga.strikepractice.preview.KitPreview;
import ga.strikepractice.utils.ClickableMessage;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ContainsComparator;
import ga.strikepractice.utils.Explosion;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.StringUtil;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.logging.Level;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class BattleKitCommand implements CommandExecutor, TabCompleter {

    private static final String KIT_TYPES_JOINED =
            Arrays.stream(BattleKitType.values())
                    .map(Object::toString)
                    .collect(Collectors.joining("|"));

    private final StrikePractice plugin;

    public BattleKitCommand(StrikePractice var1) {
        this.plugin = var1;
    }

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (var4.length <= 1
                || !var4[0].equalsIgnoreCase("give") && !var4[0].equalsIgnoreCase("edit")) {
            if (var1 instanceof Player) {
                final Player var20 = (Player) var1;
                if (var4.length == 0) {
                    var20.sendMessage(
                            ChatColor.GRAY
                                    + "Remember to reload the plugin or restart the server to to take effect with queue system.");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit create <kit name>");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit delete <kit name>");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit setIcon <kit name>");
                    var20.sendMessage(
                            ChatColor.GOLD
                                    + "/Battlekit displayname <kit name> <new display name>");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit setinv <kit name>");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit bow <kit name>");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit elo <kit name>");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit horse <kit name>");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit combo <kit name>");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit nohunger <kit name>");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit editable <kit name>");
                    var20.sendMessage(
                            ChatColor.GOLD
                                    + "/Battlekit types <kit name> <"
                                    + KIT_TYPES_JOINED
                                    + ">");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit types <kit name> clear");
                    var20.sendMessage(
                            ChatColor.GOLD
                                    + "/Battlekit extramaterial <kit name> [material or \"all\"] - Add extra material players can break (hold in hand or type in the command)");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit extramaterial <kit name> clear");
                    var20.sendMessage(
                            ChatColor.GOLD
                                    + "/Battlekit removematerial <kit name> [material or \"all\"] - Remove extra material (hold in hand or type in the command)");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit info <kit name>");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit preview <kit name>");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit list");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit give <kit name> player");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit deleteeditedkits <kit name>");
                    var20.sendMessage(
                            ChatColor.GOLD
                                    + "/Battlekit mergeeditedkits <kit name> <editable kit>");
                    var20.sendMessage(
                            ChatColor.GOLD + "/Battlekit mergeeditedkits <kit name> clear");
                    var20.sendMessage(
                            ChatColor.GOLD
                                    + "/Battlekit chestaccess <kit name> (access chests in kit editor)");
                    var20.sendMessage(
                            ChatColor.GOLD + "/Battlekit copy <kit name> [1v1|premium|identifier]");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit moveup <kit name>");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit movedown <kit name>");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit stickspawn <kit name>");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit healthbar <kit name>");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit bridges <kit name>");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit bedwars <kit name>");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit parkour <kit name>");
                    var20.sendMessage(
                            ChatColor.GOLD + "/Battlekit bestof <kit name> <best of x rounds>");
                    var20.sendMessage(
                            ChatColor.GOLD
                                    + "/Battlekit deathcountdown <kit name> - (countdown when respawning)");
                    var20.sendMessage(
                            ChatColor.GOLD
                                    + "/Battlekit bestofreset <kit name> - (whether arenas reset between rounds)");
                    var20.sendMessage(
                            ChatColor.GOLD
                                    + "/Battlekit boxing <kit name> - (hit 100 times to kill)");
                    var20.sendMessage(
                            ChatColor.GOLD
                                    + "/Battlekit nodamage <kit name> - (hit but deal no damage, e.g. for sumo)");
                    var20.sendMessage(
                            ChatColor.GOLD
                                    + "/Battlekit pearlcooldown <kit name> <seconds | -1 | 0>");
                    var20.sendMessage(
                            ChatColor.GOLD
                                    + "/Battlekit blockdisappear <kit name> <seconds | 0> - (blocks disappear after x seconds)");
                    var20.sendMessage(
                            ChatColor.GOLD
                                    + "/Battlekit autotnt <kit name> (TNT ignites automatically)");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit tntjumps <kit name>");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit shootfireballs <kit name>");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit fireballjumps <kit name>");
                    var20.sendMessage(ChatColor.GOLD + "/Battlekit nofalldamage <kit name>");
                    var20.sendMessage(
                            ChatColor.GOLD
                                    + "/Battlekit killregen <kit name> (reset inventory and health on kill)");
                    var20.sendMessage(
                            ChatColor.GOLD
                                    + "/Battlekit crafting <kit name> (allow crafting in kit)");
                    var20.sendMessage(
                            ChatColor.RED + "NEW: /battlekit saturation <kit name> <level>");
                    var20.sendMessage(
                            ChatColor.RED
                                    + "NEW: Create a random queue kit by having 'randomkit' in the kit name");
                    if (ItemStackUtil.getAllowBedExplosion()) {
                        var20.sendMessage(
                                ChatColor.RED
                                        + "NEW: /Battlekit explosivebeds <kit name> <radius> <allow-fire>");
                    }
                } else if (var4.length > 1) {
                    if (var4[0].equalsIgnoreCase("redo")) {
                        String var21 = var4[1].toLowerCase();
                        BattleKit var7 = BattleKit.getKit(var21);
                        if (var7 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        this.plugin.kits.remove(var7);
                        if (BattleKit.getKit(var21) != null) {
                            var20.sendMessage(ChatColor.RED + "That kit already exists.");
                            return true;
                        }
                        if (!StringUtil.isAlphaNumeric(var4[1])) {
                            var20.sendMessage(ChatColor.RED + "The name must be alphanumeric!");
                            return true;
                        }
                        var20.sendMessage(ChatColor.BLUE + "Creating a new loadout: " + var4[1]);
                        KitEngine var8 = new KitEngine();
                        var8.loadDatabase(
                                var4x -> {
                                    BattleKit var5x = var8.findKit(var21);
                                    if (var5x != null) {
                                        this.createAutoKit(var20, var21, var8, var5x);
                                    }
                                });
                    } else if (var4[0].equalsIgnoreCase("create")) {
                        String var22 = var4[1].toLowerCase();
                        if (BattleKit.getKit(var22) != null) {
                            var20.sendMessage(ChatColor.RED + "That kit already exists.");
                            return true;
                        }
                        if (!StringUtil.isAlphaNumeric(var4[1])) {
                            var20.sendMessage(ChatColor.RED + "The name must be alphanumeric!");
                            return true;
                        }
                        var20.sendMessage(ChatColor.BLUE + "Creating a new kit: " + var4[1]);
                        KitEngine var70 = new KitEngine();
                        var70.loadDatabase(
                                var4x -> {
                                    BattleKit var5x = var70.findKit(var22);
                                    if (var5x != null) {
                                        this.createAutoKit(var20, var22, var70, var5x);
                                    }
                                });
                    } else if (var4[0].equalsIgnoreCase("mergeeditedkits")) {
                        if (var4.length > 2) {
                            if (var4[2].equalsIgnoreCase("clear")) {
                                BattleKit var24 = BattleKit.getKit(var4[1]);
                                if (var24 == null) {
                                    var20.sendMessage(ChatColor.RED + "Kit not found.");
                                    return true;
                                }
                                var24.setMergedEditor(null);
                                var20.sendMessage(ChatColor.BLUE + "Merged Kit editor cleared!");
                                return true;
                            }
                            BattleKit var23 = BattleKit.getKit(var4[1]);
                            if (var23 == null) {
                                var20.sendMessage(ChatColor.RED + "Kit not found.");
                                return true;
                            }
                            BattleKit var71 = BattleKit.getKit(var4[2]);
                            if (var71 == null) {
                                var20.sendMessage(ChatColor.RED + "Kit not found.");
                                return true;
                            }
                            var23.setMergedEditor(var71.getName());
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "Edited versions of '"
                                            + var71.getName()
                                            + "' will load when giving '"
                                            + var23.getName()
                                            + "'.");
                        } else {
                            var20.sendMessage(
                                    ChatColor.GOLD
                                            + "/Battlekit mergeeditedkits <kit name> <editable kit>");
                        }
                    } else if (var4[0].equalsIgnoreCase("deleteeditedkits")) {
                        final BattleKit var25 = BattleKit.getKit(var4[1]);
                        if (var25 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        var20.sendMessage(ChatColor.GOLD + "Starting to delete edited kits...");
                        Scheduler.runAsync(
                                new Runnable() {

                                    int counter = 0;

                                    final List<String> failedDeletions = new ArrayList<>();

                                    @Override
                                    public void run() {
                                        try {
                                            for (OfflinePlayer var4x : Bukkit.getOfflinePlayers()) {
                                                if (var4x != null) {
                                                    try {
                                                        PlayerKits var5 =
                                                                BattleKitCommand.this
                                                                        .plugin
                                                                        .getPlayerKitsHandler()
                                                                        .loadFromFile(
                                                                                var4x
                                                                                        .getUniqueId());
                                                        if (var5 != null
                                                                && var5.removeEditedKits(
                                                                        var25.getName())) {
                                                            var5.savePlayerKitsToFile();
                                                            SPDebugger.debug(
                                                                    "Deleted edited kit '"
                                                                            + var25.getName()
                                                                            + "' from "
                                                                            + var4x.getName()
                                                                            + "'s playerkits and saved it.");
                                                            UUID var10 = var5.getPlayer();
                                                            if (var10 != null) {
                                                                Player var7 =
                                                                        Bukkit.getPlayer(var10);
                                                                if (var7 != null) {
                                                                    BattleKitCommand.this
                                                                            .plugin
                                                                            .getPlayerKitsHandler()
                                                                            .setPlayerKits(
                                                                                    var7, var5);
                                                                }
                                                            }
                                                            this.counter++;
                                                        }
                                                    } catch (Exception var8) {
                                                        String var6 = var4x.getName();
                                                        this.failedDeletions.add(
                                                                var6
                                                                        + " ("
                                                                        + var4x.getUniqueId()
                                                                        + "): "
                                                                        + var8.getMessage());
                                                        BattleKitCommand.this
                                                                .plugin
                                                                .getLogger()
                                                                .log(
                                                                        Level.SEVERE,
                                                                        "Failed to delete edited kits for player '"
                                                                                + var6
                                                                                + "' ("
                                                                                + var4x
                                                                                        .getUniqueId()
                                                                                + ") in kit '"
                                                                                + var25.getName()
                                                                                + "'",
                                                                        var8);
                                                    }
                                                }
                                            }
                                            Scheduler.runSync(
                                                    () -> {
                                                        Bukkit.getLogger()
                                                                .info(
                                                                        ChatColor.GOLD
                                                                                + "Succesfully deleted "
                                                                                + this.counter
                                                                                + " edited kits!");
                                                        var20.sendMessage(
                                                                ChatColor.GOLD
                                                                        + "Succesfully deleted "
                                                                        + this.counter
                                                                        + " edited kits!");
                                                        if (!this.failedDeletions.isEmpty()) {
                                                            Bukkit.getLogger()
                                                                    .warning(
                                                                            "Failed to delete edited kits for "
                                                                                    + this
                                                                                            .failedDeletions
                                                                                            .size()
                                                                                    + " player(s): "
                                                                                    + this
                                                                                            .failedDeletions);
                                                            var20.sendMessage(
                                                                    ChatColor.RED
                                                                            + "Failed to delete edited kits for "
                                                                            + this.failedDeletions
                                                                                    .size()
                                                                            + " player(s). Check console for details.");
                                                        }
                                                    });
                                        } catch (Exception var9) {
                                            BattleKitCommand.this
                                                    .plugin
                                                    .getLogger()
                                                    .log(
                                                            Level.SEVERE,
                                                            "Failed to delete edited kits for '"
                                                                    + var25.getName()
                                                                    + "': "
                                                                    + var9.getMessage(),
                                                            var9);
                                            Scheduler.runSync(
                                                    () ->
                                                            var20.sendMessage(
                                                                    ChatColor.RED
                                                                            + "Failed to delete edited kits for '"
                                                                            + var25.getName()
                                                                            + "'. Check console for details."));
                                        }
                                    }
                                });
                    } else if (var4[0].equalsIgnoreCase("extramaterial")) {
                        BattleKit var26 = BattleKit.getKit(var4[1]);
                        if (var26 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        if (var4.length >= 3 && var4[2].equalsIgnoreCase("clear")) {
                            var26.setRollbackExtraMaterials(new HashSet<>());
                            var20.sendMessage(ChatColor.RED + "Extra materials cleared!");
                        } else if (var4.length >= 3 && var4[2].equalsIgnoreCase("all")) {
                            var26.getExtraMaterialNames().clear();
                            var26.addExtraRollbackMaterial("ALL_MATERIALS");
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "All current extra rollback materials of the kit: "
                                            + var26.getExtraMaterialNames()
                                                    .toString()
                                                    .replace("[", "")
                                                    .replace("]", ""));
                            var20.sendMessage(ChatColor.RED + "All blocks added!");
                            var20.sendMessage(
                                    ChatColor.RED
                                            + "Note this only added 1.8.8 items. Add newer ones manually!");
                        } else if (var4.length >= 3) {
                            Material var72 = Material.matchMaterial(var4[2].toUpperCase());
                            var26.addExtraRollbackMaterial(var4[2].toUpperCase());
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "The extra material '"
                                            + var4[2].toUpperCase()
                                            + "' has been added! Player's can now break this block and it will rollback.");
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "All current extra rollback materials of the kit: "
                                            + var26.getExtraMaterialNames()
                                                    .toString()
                                                    .replace("[", "")
                                                    .replace("]", ""));
                            if (var72 == null) {
                                var20.sendMessage(
                                        ChatColor.RED
                                                + "Note: the item was unknown for 1.8 materials! This may be expected if you added a newer item. Otherwise, use correct names.");
                            }
                        } else {
                            String var73 = ItemStackUtil.getItemTypeName(var20.getItemInHand());
                            SPDebugger.debug("Material in hand (raw): " + var73);
                            if (!var73.equals("AIR") && !var73.equals("LEGACY_AIR")) {
                                var26.addExtraRollbackMaterial(var73);
                                var20.sendMessage(
                                        ChatColor.BLUE
                                                + "The extra material '"
                                                + var73
                                                + "' has been added! Player's can now break this block and it will rollback.");
                                var20.sendMessage(
                                        ChatColor.BLUE
                                                + "All current extra rollback materials of the kit: "
                                                + var26.getExtraMaterialNames()
                                                        .toString()
                                                        .replace("[", "")
                                                        .replace("]", ""));
                            } else {
                                var20.sendMessage(ChatColor.RED + "Hold something in your hand");
                                var20.sendMessage(
                                        ChatColor.BLUE
                                                + "All current extra rollback materials of the kit: "
                                                + var26.getExtraMaterialNames()
                                                        .toString()
                                                        .replace("[", "")
                                                        .replace("]", ""));
                            }
                        }
                    } else if (var4[0].equalsIgnoreCase("removematerial")) {
                        BattleKit var27 = BattleKit.getKit(var4[1]);
                        if (var27 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        if (var4.length >= 3 && var4[2].equalsIgnoreCase("all")) {
                            var27.getExtraMaterialNames().clear();
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "Removed all materials from extra breakable materials.");
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "Remaining extra rollback materials: "
                                            + var27.getExtraMaterialNames()
                                                    .toString()
                                                    .replace("[", "")
                                                    .replace("]", ""));
                        } else if (var4.length >= 3) {
                            String var74 = var4[2].toUpperCase();
                            if (var27.getExtraMaterialNames().remove(var74)) {
                                var20.sendMessage(
                                        ChatColor.BLUE
                                                + "The extra material '"
                                                + var74
                                                + "' has been removed.");
                            } else {
                                var20.sendMessage(
                                        ChatColor.RED
                                                + "The material '"
                                                + var74
                                                + "' was not in the extra materials list.");
                            }
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "All current extra rollback materials of the kit: "
                                            + var27.getExtraMaterialNames()
                                                    .toString()
                                                    .replace("[", "")
                                                    .replace("]", ""));
                        } else {
                            String var75 = ItemStackUtil.getItemTypeName(var20.getItemInHand());
                            SPDebugger.debug("Material in hand (raw): " + var75);
                            if (!var75.equals("AIR") && !var75.equals("LEGACY_AIR")) {
                                if (var27.getExtraMaterialNames().remove(var75)) {
                                    var20.sendMessage(
                                            ChatColor.BLUE
                                                    + "The extra material '"
                                                    + var75
                                                    + "' has been removed.");
                                } else {
                                    var20.sendMessage(
                                            ChatColor.RED
                                                    + "The material '"
                                                    + var75
                                                    + "' was not in the extra materials list.");
                                }
                                var20.sendMessage(
                                        ChatColor.BLUE
                                                + "All current extra rollback materials of the kit: "
                                                + var27.getExtraMaterialNames()
                                                        .toString()
                                                        .replace("[", "")
                                                        .replace("]", ""));
                            } else {
                                var20.sendMessage(ChatColor.RED + "Hold something in your hand");
                            }
                        }
                    } else if (var4[0].equalsIgnoreCase("moveup")) {
                        BattleKit var28 = BattleKit.getKit(var4[1]);
                        if (var28 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        int var76 = this.plugin.kits.indexOf(var28);
                        int var94 = var76 - 1;
                        if (var76 >= 0
                                && var76 < this.plugin.kits.size()
                                && var94 >= 0
                                && var94 < this.plugin.kits.size()) {
                            Collections.swap(this.plugin.kits, var76, var94);
                            var20.sendMessage(
                                    ChatColor.GOLD
                                            + "Moved the kit from "
                                            + var76
                                            + " to "
                                            + var94
                                            + "!");
                        } else {
                            var20.sendMessage(
                                    ChatColor.RED
                                            + "Can not move the kit anymore, it already has the first position!");
                        }
                    } else if (var4[0].equalsIgnoreCase("movedown")) {
                        BattleKit var29 = BattleKit.getKit(var4[1]);
                        if (var29 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        int var77 = this.plugin.kits.indexOf(var29);
                        int var95 = var77 + 1;
                        if (var77 >= 0
                                && var77 < this.plugin.kits.size()
                                && var95 >= 0
                                && var95 < this.plugin.kits.size()) {
                            Collections.swap(this.plugin.kits, var77, var95);
                            var20.sendMessage(
                                    ChatColor.GOLD
                                            + "Moved the kit from "
                                            + var77
                                            + " to "
                                            + var95
                                            + "!");
                        } else {
                            var20.sendMessage(
                                    ChatColor.RED
                                            + "Can not move the kit anymore, it already has the last position!");
                        }
                    } else if (var4[0].equalsIgnoreCase("seticon")
                            || var4[0].equalsIgnoreCase("icon")) {
                        BattleKit var68 = BattleKit.getKit(var4[1]);
                        if (var68 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        if (!ItemStackUtil.isValid(var20.getItemInHand())) {
                            var20.sendMessage(ChatColor.RED + "Hold something in your hand.");
                            return true;
                        }
                        ItemStack var92 = var20.getItemInHand().clone();
                        ItemMeta var104 = var92.getItemMeta();
                        if (!var104.hasDisplayName()) {
                            var20.sendMessage(
                                    ChatColor.RED
                                            + "The item does not have a name. Using "
                                            + var68.getFancyName()
                                            + ChatColor.RESET
                                            + ChatColor.GRAY
                                            + ". You can rename the icon with /sprac rename &6example_name");
                        }
                        if (!var104.hasDisplayName()) {
                            String var109 = var68.getName();
                            if (var109.length() > 1) {
                                var109 = var109.substring(0, 1).toUpperCase() + var109.substring(1);
                            }
                            var109 =
                                    var109.replace("uhc", "UHC")
                                            .replace("_", " ")
                                            .replace("ranked", "Ranked");
                            var104.setDisplayName(ChatColor.GOLD + "" + ChatColor.BOLD + var109);
                            var20.sendMessage(
                                    ChatColor.RED
                                            + "The item doesn't have a displayname. Creating default: "
                                            + var104.getDisplayName());
                        }
                        var92.setItemMeta(var104);
                        var68.setIcon(var92);
                        var20.sendMessage(ChatColor.BLUE + "Icon set.");
                    } else if (var4[0].equalsIgnoreCase("displayname")) {
                        BattleKit var30 = BattleKit.getKit(var4[1]);
                        if (var30 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        if (var30.getIcon() == null) {
                            var20.sendMessage(
                                    ChatColor.RED
                                            + "The kit doesn't have an icon. Set one first with /battlekit seticon "
                                            + var30.getName());
                            return true;
                        }
                        if (var4.length < 3) {
                            var20.sendMessage(
                                    ChatColor.GOLD
                                            + "/Battlekit displayname <kit name> <new display name>");
                            return true;
                        }
                        StringBuilder var78 = new StringBuilder();
                        for (int var96 = 2; var96 < var4.length; var96++) {
                            if (var96 > 2) {
                                var78.append(" ");
                            }
                            var78.append(var4[var96]);
                        }
                        String var97 = var78.toString().replace("_", " ");
                        var97 = CommonUtil.translateColors(var97);
                        ItemStack var9 = var30.getIcon();
                        ItemMeta var10 = var9.getItemMeta();
                        var10.setDisplayName(var97);
                        var9.setItemMeta(var10);
                        var30.setIcon(var9);
                        var20.sendMessage(
                                ChatColor.BLUE + "Kit icon display name set to: " + var97);
                    } else if ((var4[0].equalsIgnoreCase("rankedcopy")
                                    || var4[0].equalsIgnoreCase("copy"))
                            && var4.length > 1) {
                        BattleKit var67 = BattleKit.getKit(var4[1]);
                        if (var67 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        if (var67.getIcon() == null) {
                            var20.sendMessage(ChatColor.RED + "The kit doesn't have an icon.");
                            return true;
                        }
                        String var91 = var4[0].equalsIgnoreCase("copy") ? "copy" : "elo";
                        if (var4.length > 2) {
                            var91 = var91 + var4[2];
                        }
                        String var103 = var67.getName() + var91;
                        if (BattleKit.getKit(var103) != null) {
                            var20.sendMessage(ChatColor.RED + "That kit already exists!");
                            return true;
                        }
                        DefaultBattleKit var108 = new DefaultBattleKit(var103);
                        var108.setInventory(new ArrayList<>(var67.getInventory()));
                        var108.setHelmet(
                                var67.getHelmet() == null ? null : var67.getHelmet().clone());
                        var108.setChestplate(
                                var67.getChestplate() == null
                                        ? null
                                        : var67.getChestplate().clone());
                        var108.setLeggings(
                                var67.getLeggings() == null ? null : var67.getLeggings().clone());
                        var108.setBoots(var67.getBoots() == null ? null : var67.getBoots().clone());
                        var108.setTypes(var67.getKitTypes());
                        var108.setBuild(var67.isBuild());
                        var108.setChestAccess(var67.isChestAccess());
                        var108.setCombo(var67.isCombo());
                        var108.setBedwars(var67.isBedwars());
                        var108.setBridges(var67.isBridges());
                        var108.setHorse(var67.isHorse());
                        var108.setOnlyBow(var67.isOnlyBow());
                        var108.setNoHunger(var67.isNoHunger());
                        var108.setElo(var4[0].toLowerCase().contains("ranked"));
                        var108.setBestOf(var67.getBestOf());
                        var108.setNoDamage(var67.isNoDamage());
                        var108.setShootFireballs(var67.isShootFireballs());
                        var108.setTNTJumps(var67.isTNTJumps());
                        var108.setFireballJumps(var67.isFireballJumps());
                        var108.setAutoTNT(var67.isAutoTNT());
                        var108.setNoFallDamage(var67.isNoFallDamage());
                        var108.setKillRegen(var67.isKillRegen());
                        var108.setPearlCooldown(var67.getPearlCooldown());
                        if (var67.isEditable()) {
                            var108.setMergedEditor(var67.getName());
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "Edited kits have been merged. Only "
                                            + var67.getName()
                                            + " is editable and the edited version will be given when giving "
                                            + var108.getName()
                                            + " (new copy).");
                        }
                        ItemStack var113 = var67.getIcon().clone();
                        ItemMeta var114 = var113.getItemMeta();
                        if (var114.hasDisplayName()) {
                            var114.setDisplayName(var67.getIcon().getItemMeta().getDisplayName());
                        } else {
                            var114.setDisplayName(var108.getFancyName());
                        }
                        var113.setItemMeta(var114);
                        var108.setIcon(var113);
                        var108.saveForStrikePractice();
                        boolean var115 = false;
                        for (Arena var14 : this.plugin.getArenasManager().getArenas()) {
                            if (var14.getKits().contains(var67.getName())) {
                                var14.getKits().add(var103);
                                var14.setKits(new ArrayList<>(new HashSet<>(var14.getKits())));
                                var115 = true;
                            }
                        }
                        if (var115) {
                            var20.sendMessage(
                                    ChatColor.GREEN
                                            + "Arena kits have been updated automatically!");
                        }
                        var20.sendMessage(
                                ChatColor.GREEN
                                        + "Successfully created a ranked copy of "
                                        + var67.getFancyName()
                                        + ChatColor.RESET
                                        + ChatColor.GREEN
                                        + "("
                                        + var67.getName()
                                        + ")");
                        if (var103.contains("premium")) {
                            var108.getKitTypes().add(BattleKitType.PREMIUM_QUEUE);
                            var20.sendMessage(
                                    ChatColor.RED + "Automatically made the kit premium kit");
                        }
                    } else if (var4[0].equalsIgnoreCase("preview")) {
                        BattleKit var31 = BattleKit.getKit(var4[1]);
                        if (var31 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        KitPreview.openPreview(var20, var31, this.plugin);
                    } else if (var4[0].equalsIgnoreCase("info")
                            || var4[0].equalsIgnoreCase("show")) {
                        BattleKit var66 = BattleKit.getKit(var4[1]);
                        if (var66 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        var20.sendMessage(ChatColor.GOLD + "BattleKit Info: " + var66.getName());
                        var20.sendMessage(
                                ChatColor.YELLOW
                                        + "Types: "
                                        + var66.getKitTypes()
                                                .toString()
                                                .replace("[", "")
                                                .replace("]", ""));
                        var20.sendMessage(
                                ChatColor.YELLOW + "Merged Editor: " + var66.getMergedEditor());
                        var20.sendMessage(ChatColor.YELLOW + "Build: " + var66.isBuild());
                        var20.sendMessage(ChatColor.YELLOW + "Combo: " + var66.isCombo());
                        var20.sendMessage(ChatColor.YELLOW + "Horse: " + var66.isHorse());
                        var20.sendMessage(ChatColor.YELLOW + "Bow Only: " + var66.isOnlyBow());
                        var20.sendMessage(ChatColor.YELLOW + "Elo: " + var66.isElo());
                        var20.sendMessage(
                                ChatColor.YELLOW + "Players can edit: " + var66.isEditable());
                        var20.sendMessage(
                                ChatColor.YELLOW + "Chest access: " + var66.isChestAccess());
                        var20.sendMessage(ChatColor.YELLOW + "No hunger: " + var66.isNoHunger());
                        var20.sendMessage(ChatColor.YELLOW + "Best of: " + var66.getBestOf());
                        var20.sendMessage(
                                ChatColor.YELLOW + "Stick spawn: " + var66.isStickSpawn());
                        var20.sendMessage(ChatColor.YELLOW + "Health bar: " + var66.isHealthbar());
                        var20.sendMessage(ChatColor.YELLOW + "Parkour: " + var66.isParkour());
                        var20.sendMessage(ChatColor.YELLOW + "Bedwars: " + var66.isBedwars());
                        var20.sendMessage(
                                ChatColor.YELLOW
                                        + "Respawn countdown: "
                                        + !var66.isNoDeathCountdown());
                        var20.sendMessage(ChatColor.YELLOW + "Bridges: " + var66.isBridges());
                        var20.sendMessage(
                                ChatColor.YELLOW + "No damage (e.g sumo): " + var66.isNoDamage());
                        var20.sendMessage(
                                ChatColor.YELLOW + "No fall damage: " + var66.isNoFallDamage());
                        var20.sendMessage(
                                ChatColor.YELLOW + "Auto Ignite TNT: " + var66.isAutoTNT());
                        var20.sendMessage(
                                ChatColor.YELLOW + "Shoot Fireballs: " + var66.isShootFireballs());
                        var20.sendMessage(
                                ChatColor.YELLOW
                                        + "Reset inventory and heal on kill: "
                                        + var66.isKillRegen());
                        var20.sendMessage(
                                ChatColor.YELLOW
                                        + "Pearl Cooldown: "
                                        + var66.getPearlCooldown()
                                        + "s "
                                        + ChatColor.GRAY
                                        + (var66.getPearlCooldown() == 0
                                                ? "(default "
                                                        + PearlManager.getCooldown()
                                                        + "s, -1 to disable)"
                                                : "(-1 to disable)"));
                        if (ItemStackUtil.getAllowBedExplosion()) {
                            boolean var89 = var66.getBedExplosion() != null;
                            var20.sendMessage(
                                    ChatColor.YELLOW
                                            + "Explosive Beds: "
                                            + var89
                                            + (var89 ? " (" + var66.getBedExplosion() + ")" : ""));
                        }
                        String var90 = var66.getBlockDisappear() == 0 ? "(disabled)" : "";
                        var20.sendMessage(
                                ChatColor.YELLOW
                                        + "Blocks disappear: "
                                        + var66.getBlockDisappear() / 20
                                        + "s "
                                        + var90);
                    } else if (var4[0].equalsIgnoreCase("setinv")) {
                        BattleKit var32 = BattleKit.getKit(var4[1]);
                        if (var32 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        var20.updateInventory();
                        boolean var79 =
                                var32.getInventory().stream().anyMatch(ItemStackUtil::isValid);
                        var32.setHelmet(var20.getInventory().getHelmet());
                        var32.setChestplate(var20.getInventory().getChestplate());
                        var32.setLeggings(var20.getInventory().getLeggings());
                        var32.setBoots(var20.getInventory().getBoots());
                        var32.getInventory().clear();
                        var32.setInventory(
                                new ArrayList<>(Arrays.asList(ItemStackUtil.getContents(var20))));
                        var32.setPotions(var20.getActivePotionEffects());
                        var20.sendMessage(
                                ChatColor.BLUE
                                        + "You have updated potion effects, armor and inventory contents of the kit.");
                        if (var79) {
                            var20.sendMessage(
                                    ChatColor.RED
                                            + "The kit was edited but player kits (kit editor kits) weren't affected. Use \"/battlekit deleteeditedkits "
                                            + var32.getName()
                                            + "\" to delete all player kits.");
                        }
                    } else if (var4[0].equalsIgnoreCase("delete")) {
                        BattleKit var33 = BattleKit.getKit(var4[1]);
                        if (var33 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        this.plugin.kits.remove(var33);
                        var20.sendMessage(ChatColor.BLUE + "Deleted a BattleKit.");
                    } else if (var4[0].equalsIgnoreCase("bestof")) {
                        BattleKit var34 = BattleKit.getKit(var4[1]);
                        if (var34 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        if (var4.length > 2) {
                            try {
                                int var80 = Integer.parseInt(var4[2]);
                                if (var80 < 1) {
                                    var20.sendMessage(
                                            ChatColor.RED + "The number should be greater than 0");
                                } else {
                                    var34.setBestOf(var80);
                                    var20.sendMessage(
                                            ChatColor.BLUE
                                                    + "The kit is now best of "
                                                    + var80
                                                    + " (best of only works in duels)");
                                }
                            } catch (Exception var19) {
                                var20.sendMessage(
                                        ChatColor.GRAY + "/battlekit bestof <kit name> <number>");
                            }
                        } else {
                            var20.sendMessage(
                                    ChatColor.GRAY + "/battlekit bestof <kit name> <number>");
                        }
                    } else if (var4[0].equalsIgnoreCase("blockdisappear")) {
                        BattleKit var35 = BattleKit.getKit(var4[1]);
                        if (var35 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        if (var4.length > 2) {
                            try {
                                int var81 = Integer.parseInt(var4[2]);
                                var35.setBlockDisappear(var81 * 20);
                                if (var81 > 0) {
                                    var20.sendMessage(
                                            ChatColor.BLUE
                                                    + "The blocks in the kit will disappear in "
                                                    + var81
                                                    + " seconds");
                                    if (!var35.isBuild()) {
                                        var20.sendMessage(
                                                ChatColor.RED
                                                        + "Note: use /battlekit build <kit> to enable build. Otherwise players won't be able to build with this kit.");
                                    }
                                } else {
                                    var20.sendMessage(
                                            ChatColor.BLUE
                                                    + "The blocks will no longer disappear.");
                                }
                            } catch (Exception var18) {
                                var20.sendMessage(
                                        ChatColor.GRAY
                                                + "/battlekit blockdisappear <kit name> <seconds | 0>");
                            }
                        } else {
                            var20.sendMessage(
                                    ChatColor.GRAY
                                            + "/battlekit blockdisappear <kit name> <seconds | 0>");
                        }
                    } else if (var4[0].equalsIgnoreCase("cooldown")
                            || var4[0].equalsIgnoreCase("pearlcooldown")) {
                        BattleKit var65 = BattleKit.getKit(var4[1]);
                        if (var65 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        if (var4.length > 2) {
                            try {
                                int var88 = Integer.parseInt(var4[2]);
                                var20.sendMessage(
                                        ChatColor.GRAY
                                                + "-1 to disable pearl cooldown for this kit");
                                var20.sendMessage(ChatColor.GRAY + "0 to use the default cooldown");
                                if (var88 < -1) {
                                    var20.sendMessage(
                                            ChatColor.RED
                                                    + "Invalid option: "
                                                    + var88
                                                    + " (must be -1 or greater)");
                                } else {
                                    var65.setPearlCooldown(var88);
                                    var20.sendMessage(
                                            ChatColor.BLUE + "Kit pearl cooldown set to " + var88);
                                }
                            } catch (Exception var17) {
                                var20.sendMessage(
                                        ChatColor.GRAY
                                                + "/battlekit pearlcooldown <kit name> <number>");
                            }
                        } else {
                            var20.sendMessage(
                                    ChatColor.GRAY
                                            + "/battlekit pearlcooldown <kit name> <number>");
                        }
                    } else if (var4[0].equalsIgnoreCase("saturation")) {
                        BattleKit var36 = BattleKit.getKit(var4[1]);
                        if (var36 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        if (var4.length > 2) {
                            try {
                                float var82 = Float.parseFloat(var4[2]);
                                if (var82 < 0.0F) {
                                    var20.sendMessage(
                                            ChatColor.RED
                                                    + "Invalid option: "
                                                    + var82
                                                    + " (must be 0 or greater)");
                                } else {
                                    var36.setSaturation(var82);
                                    var20.sendMessage(
                                            ChatColor.BLUE + "Kit saturation set to " + var82);
                                }
                            } catch (Exception var16) {
                                var20.sendMessage(
                                        ChatColor.GRAY
                                                + "/battlekit saturation <kit name> <level>");
                            }
                        } else {
                            var20.sendMessage(
                                    ChatColor.GRAY + "/battlekit saturation <kit name> <level>");
                        }
                    } else if (var4[0].equalsIgnoreCase("rename")) {
                        BattleKit var37 = BattleKit.getKit(var4[1]);
                        if (var37 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        String var83 = var37.getName();
                        var37.setName(var4[2].toLowerCase());
                        var20.sendMessage(
                                ChatColor.RED
                                        + "Kit "
                                        + var83
                                        + " was renamed: "
                                        + var37.getName());
                        int var99 = 0;
                        for (Arena var111 : this.plugin.getArenasManager().getArenas()) {
                            if (var111.getKits().remove(var83)) {
                                var111.getKits().add(var37.getName());
                                var99++;
                            }
                        }
                        this.plugin.getArenasManager().saveArenas();
                        if (var99 > 0) {
                            var20.sendMessage(
                                    ChatColor.GREEN + "Renamed the kit in " + var99 + " arena(s)!");
                        }
                        var20.sendMessage(
                                ChatColor.GRAY
                                        + "This may cause issues with player kits (if editable), merged kits (e.g ranked and unranked kits) and other configurations. (Anyway, restarting is recommended)");
                    } else if (var4[0].equalsIgnoreCase("types")) {
                        BattleKit var38 = BattleKit.getKit(var4[1]);
                        if (var38 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        Object var84 = null;
                        String var100 = null;
                        if (var4.length <= 2) {
                            var20.sendMessage(
                                    ChatColor.GRAY
                                            + "/battlekit types <kit name> <"
                                            + KIT_TYPES_JOINED
                                            + ">");
                            var20.sendMessage(ChatColor.GRAY + "/battlekit types <kit name> clear");
                            return true;
                        }
                        var100 = var4[2].toLowerCase();
                        if (var100.contains("clear")) {
                            var38.getKitTypes().clear();
                            var20.sendMessage(ChatColor.RED + "Kit types cleared!");
                            return true;
                        }
                        var84 = BattleKitType.byName(var100.replace("!", ""));
                        if (var84 == null) {
                            var20.sendMessage(ChatColor.RED + "Invalid type!");
                            var20.sendMessage(
                                    ChatColor.GRAY
                                            + "/battlekit types <kit name> <"
                                            + KIT_TYPES_JOINED
                                            + ">");
                            var20.sendMessage(ChatColor.GRAY + "/battlekit types <kit name> clear");
                        } else {
                            var38.getKitTypes().remove(BattleKitType.ANY);
                            if (!var100.startsWith("!")) {
                                var38.getKitTypes().add((BattleKitType) var84);
                                var20.sendMessage(
                                        ChatColor.BLUE
                                                + "Kit type added! All types: "
                                                + var38.getKitTypes()
                                                        .toString()
                                                        .replace("[", "")
                                                        .replace("]", ""));
                            } else {
                                for (BattleKitType var12 : BattleKitType.values()) {
                                    if (!var12.equals(var84)
                                            && !var12.equals(BattleKitType.ANY)
                                            && !var12.equals(BattleKitType.PREMIUM_QUEUE)
                                            && !var12.equals(BattleKitType.NONE)) {
                                        var38.getKitTypes().add(var12);
                                    }
                                }
                                var20.sendMessage(
                                        ChatColor.BLUE
                                                + "Kit types added! All types: "
                                                + var38.getKitTypes()
                                                        .toString()
                                                        .replace("[", "")
                                                        .replace("]", ""));
                            }
                            if (var84 == BattleKitType.PREMIUM_QUEUE && !var38.isElo()) {
                                var38.setElo(true);
                                var20.sendMessage(
                                        ChatColor.RED
                                                + "The kit is now an elo kit. Premium matches are always ranked!");
                            }
                        }
                    } else if (var4[0].equalsIgnoreCase("toggleeditable")
                            || var4[0].equalsIgnoreCase("editable")) {
                        BattleKit var64 = BattleKit.getKit(var4[1]);
                        if (var64 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        var64.setEditable(!var64.isEditable());
                        var20.sendMessage(
                                ChatColor.BLUE
                                        + "Kit "
                                        + var64.getName()
                                        + " is editable: "
                                        + var64.isEditable());
                    } else if (var4[0].equalsIgnoreCase("nodamage")
                            || var4[0].equalsIgnoreCase("damage")) {
                        BattleKit var63 = BattleKit.getKit(var4[1]);
                        if (var63 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        var63.setNoDamage(!var63.isNoDamage());
                        var20.sendMessage(
                                ChatColor.BLUE
                                        + "Kit "
                                        + var63.getName()
                                        + " no damage (but allow hits): "
                                        + var63.isNoDamage());
                    } else if (var4[0].equalsIgnoreCase("nofalldamage")
                            || var4[0].equalsIgnoreCase("falldamage")) {
                        BattleKit var62 = BattleKit.getKit(var4[1]);
                        if (var62 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        var62.setNoFallDamage(!var62.isNoFallDamage());
                        var20.sendMessage(
                                ChatColor.BLUE
                                        + "Kit "
                                        + var62.getName()
                                        + " no fall damage: "
                                        + var62.isNoFallDamage());
                    } else if (var4[0].equalsIgnoreCase("killregen")) {
                        BattleKit var39 = BattleKit.getKit(var4[1]);
                        if (var39 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        var39.setKillRegen(!var39.isKillRegen());
                        var20.sendMessage(
                                ChatColor.BLUE
                                        + "Kit "
                                        + var39.getName()
                                        + " reset inventory and heal on kill: "
                                        + var39.isKillRegen());
                    } else if (var4[0].equalsIgnoreCase("autotnt")) {
                        BattleKit var40 = BattleKit.getKit(var4[1]);
                        if (var40 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        var40.setAutoTNT(!var40.isAutoTNT());
                        var20.sendMessage(
                                ChatColor.BLUE
                                        + "Kit "
                                        + var40.getName()
                                        + " auto-TNT: "
                                        + var40.isAutoTNT());
                    } else if (var4[0].equalsIgnoreCase("tntjumps")) {
                        BattleKit var41 = BattleKit.getKit(var4[1]);
                        if (var41 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        var41.setTNTJumps(!var41.isTNTJumps());
                        var20.sendMessage(
                                ChatColor.BLUE
                                        + "Kit "
                                        + var41.getName()
                                        + " TNT Jumps: "
                                        + var41.isTNTJumps());
                    } else if (var4[0].equalsIgnoreCase("shootfireballs")) {
                        BattleKit var42 = BattleKit.getKit(var4[1]);
                        if (var42 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        var42.setShootFireballs(!var42.isShootFireballs());
                        var20.sendMessage(
                                ChatColor.BLUE
                                        + "Kit "
                                        + var42.getName()
                                        + " shoots fireballs: "
                                        + var42.isShootFireballs());
                    } else if (var4[0].equalsIgnoreCase("fireballjumps")) {
                        BattleKit var43 = BattleKit.getKit(var4[1]);
                        if (var43 == null) {
                            var20.sendMessage(ChatColor.RED + "Kit not found.");
                            return true;
                        }
                        var43.setFireballJumps(!var43.isFireballJumps());
                        var20.sendMessage(
                                ChatColor.BLUE
                                        + "Kit "
                                        + var43.getName()
                                        + " fireball jumps: "
                                        + var43.isFireballJumps());
                    } else {
                        if (ItemStackUtil.getAllowBedExplosion()
                                && var4[0].equalsIgnoreCase("explosivebeds")) {
                            BattleKit var61 = BattleKit.getKit(var4[1]);
                            if (var61 == null) {
                                var20.sendMessage(ChatColor.RED + "Kit not found.");
                                return true;
                            }
                            if (var4.length <= 3) {
                                Explosion var87 = var61.getBedExplosion();
                                if (var87 == null) {
                                    var20.sendMessage(
                                            ChatColor.RED
                                                    + "Usage: /Battlekit explosivebeds <kit name> <radius> <allow-fire>");
                                    var20.sendMessage(
                                            ChatColor.GRAY
                                                    + "Example: /Battlekit explosivebeds "
                                                    + var61.getName()
                                                    + " 5.5 true");
                                    var20.sendMessage(
                                            ChatColor.GRAY
                                                    + "To disable (It already is): /Battlekit explosivebeds "
                                                    + var61.getName());
                                } else {
                                    var61.setBedExplosion(null);
                                    var20.sendMessage(
                                            ChatColor.RED
                                                    + "Disabled explosive-beds for kit "
                                                    + var61.getName()
                                                    + " ("
                                                    + var87
                                                    + ")");
                                }
                                return true;
                            }
                            try {
                                float var86 = Float.parseFloat(var4[2]);
                                boolean var102 = Boolean.parseBoolean(var4[3]);
                                Explosion var107 = new Explosion(var86, var102);
                                var61.setBedExplosion(var107);
                                var20.sendMessage(
                                        ChatColor.BLUE
                                                + "Kit "
                                                + var61.getName()
                                                + " explosive-beds info: "
                                                + var107);
                            } catch (Throwable var15) {
                                var20.sendMessage(ChatColor.RED + "Invalid command values");
                                var20.sendMessage(
                                        ChatColor.RED
                                                + "Usage: /Battlekit explosivebeds <kit name> <radius> <allow-fire>");
                                var20.sendMessage(
                                        ChatColor.GRAY
                                                + "Example: /Battlekit explosivebeds "
                                                + var61.getName()
                                                + " 5.5 true");
                                var20.sendMessage(
                                        ChatColor.GRAY
                                                + "To disable: /Battlekit explosivebeds "
                                                + var61.getName());
                            }
                            return true;
                        }
                        if (var4[0].toLowerCase().contains("anticheat")
                                || var4[0].toLowerCase().contains("cheatbreaker")
                                || var4[0].toLowerCase().contains("strikecheat")) {
                            BattleKit var60 = BattleKit.getKit(var4[1]);
                            if (var60 == null) {
                                var20.sendMessage(ChatColor.RED + "Kit not found.");
                                return true;
                            }
                            var60.setAnticheatProtected(!var60.isAnticheatProtected());
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "(removed feature) Kit "
                                            + var60.getName()
                                            + " is StrikeCheat protected: "
                                            + var60.isAnticheatProtected());
                        } else if (var4[0].equalsIgnoreCase("stickspawn")
                                || var4[0].toLowerCase().contains("freeze")
                                || var4[0].equalsIgnoreCase("stickyspawn")) {
                            BattleKit var59 = BattleKit.getKit(var4[1]);
                            if (var59 == null) {
                                var20.sendMessage(ChatColor.RED + "Kit not found.");
                                return true;
                            }
                            var59.setStickSpawn(!var59.isStickSpawn());
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "Kit "
                                            + var59.getName()
                                            + " is sticky spawn: "
                                            + var59.isStickSpawn());
                        } else if (var4[0].equalsIgnoreCase("deathcountdown")
                                || var4[0].equalsIgnoreCase("respawncountdown")) {
                            BattleKit var58 = BattleKit.getKit(var4[1]);
                            if (var58 == null) {
                                var20.sendMessage(ChatColor.RED + "Kit not found.");
                                return true;
                            }
                            var58.setNoDeathCountdown(!var58.isNoDeathCountdown());
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "Kit "
                                            + var58.getName()
                                            + " is death countdown: "
                                            + !var58.isNoDeathCountdown());
                        } else if (var4[0].equalsIgnoreCase("bestofreset")) {
                            BattleKit var44 = BattleKit.getKit(var4[1]);
                            if (var44 == null) {
                                var20.sendMessage(ChatColor.RED + "Kit not found.");
                                return true;
                            }
                            var44.setNoBestOfRollback(!var44.isNoBestOfRollback());
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "Kit "
                                            + var44.getName()
                                            + " is reset between rounds: "
                                            + !var44.isNoBestOfRollback());
                        } else if (var4[0].equalsIgnoreCase("bridge")
                                || var4[0].equalsIgnoreCase("bridges")
                                || var4[0].equalsIgnoreCase("mlgrush")) {
                            BattleKit var57 = BattleKit.getKit(var4[1]);
                            if (var57 == null) {
                                var20.sendMessage(ChatColor.RED + "Kit not found.");
                                return true;
                            }
                            var57.setBridges(!var57.isBridges());
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "Kit "
                                            + var57.getName()
                                            + " is bridges: "
                                            + var57.isBridges());
                            var20.sendMessage(
                                    ChatColor.YELLOW + "Place portals near both spawn locations.");
                            var20.sendMessage(
                                    ChatColor.GRAY
                                            + "TIP: You can use /battlekit bestofreset <kit> to disable rollback between rounds.");
                        } else if (var4[0].equalsIgnoreCase("bedwars")) {
                            BattleKit var45 = BattleKit.getKit(var4[1]);
                            if (var45 == null) {
                                var20.sendMessage(ChatColor.RED + "Kit not found.");
                                return true;
                            }
                            var45.setBedwars(!var45.isBedwars());
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "Kit "
                                            + var45.getName()
                                            + " is bedwars: "
                                            + var45.isBedwars());
                            var20.sendMessage(
                                    ChatColor.YELLOW
                                            + "Place beds (or portals) near both spawn locations.");
                            ClickableMessage.sendMessage(
                                    var20,
                                    ChatColor.GRAY
                                            + "Click here to toggle whether there's countdown when you die",
                                    "/battlekit deathcountdown " + var45.getName());
                        } else if (var4[0].equalsIgnoreCase("parkour")) {
                            BattleKit var46 = BattleKit.getKit(var4[1]);
                            if (var46 == null) {
                                var20.sendMessage(ChatColor.RED + "Kit not found.");
                                return true;
                            }
                            var46.setParkour(!var46.isParkour());
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "Kit "
                                            + var46.getName()
                                            + " is parkour: "
                                            + var46.isParkour());
                            var20.sendMessage(
                                    ChatColor.YELLOW + "Place pressure plates in the finish line.");
                        } else if (var4[0].equalsIgnoreCase("boxing")) {
                            BattleKit var47 = BattleKit.getKit(var4[1]);
                            if (var47 == null) {
                                var20.sendMessage(ChatColor.RED + "Kit not found.");
                                return true;
                            }
                            var47.setBoxing(!var47.isBoxing());
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "Kit "
                                            + var47.getName()
                                            + " is boxing: "
                                            + var47.isBoxing());
                            var20.sendMessage(
                                    ChatColor.YELLOW
                                            + "If you hit someone 100 times they will die.");
                        } else if (var4[0].equalsIgnoreCase("healthbar")) {
                            BattleKit var48 = BattleKit.getKit(var4[1]);
                            if (var48 == null) {
                                var20.sendMessage(ChatColor.RED + "Kit not found.");
                            } else {
                                var48.setHealthbar(!var48.isHealthbar());
                                var20.sendMessage(
                                        ChatColor.BLUE
                                                + "Kit "
                                                + var48.getName()
                                                + " has health bar activated: "
                                                + var48.isHealthbar());
                            }
                        } else if (var4[0].equalsIgnoreCase("togglebow")
                                || var4[0].equalsIgnoreCase("bow")) {
                            BattleKit var56 = BattleKit.getKit(var4[1]);
                            if (var56 == null) {
                                var20.sendMessage(ChatColor.RED + "Kit not found.");
                                return true;
                            }
                            var56.setOnlyBow(!var56.isOnlyBow());
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "Kit "
                                            + var56.getName()
                                            + " is only bow: "
                                            + var56.isOnlyBow());
                        } else if (var4[0].equalsIgnoreCase("hunger")
                                || var4[0].equalsIgnoreCase("nohunger")) {
                            BattleKit var55 = BattleKit.getKit(var4[1]);
                            if (var55 == null) {
                                var20.sendMessage(ChatColor.RED + "Kit not found.");
                                return true;
                            }
                            var55.setNoHunger(!var55.isNoHunger());
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "Kit "
                                            + var55.getName()
                                            + " is no-hunger: "
                                            + var55.isNoHunger());
                        } else if (var4[0].equalsIgnoreCase("chestaccess")
                                || var4[0].equalsIgnoreCase("chest")) {
                            BattleKit var54 = BattleKit.getKit(var4[1]);
                            if (var54 == null) {
                                var20.sendMessage(ChatColor.RED + "Kit not found.");
                                return true;
                            }
                            var54.setChestAccess(!var54.isChestAccess());
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "Kit "
                                            + var54.getName()
                                            + " has chest access: "
                                            + var54.isChestAccess());
                        } else if (var4[0].equalsIgnoreCase("toggleelo")
                                || var4[0].equalsIgnoreCase("elo")) {
                            BattleKit var53 = BattleKit.getKit(var4[1]);
                            if (var53 == null) {
                                var20.sendMessage(ChatColor.RED + "Kit not found.");
                                return true;
                            }
                            var53.setElo(!var53.isElo());
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "Kit "
                                            + var53.getName()
                                            + " is elo: "
                                            + var53.isElo());
                            if (var53.isElo() && this.plugin.isMySQL) {
                                this.plugin.mySQL.addKitColumn(var53);
                                var20.sendMessage(
                                        ChatColor.RED
                                                + "Restart the server to make sure SQL database works.");
                                this.plugin.getDatabaseManager().warnRestartDatabase();
                            }
                        } else if (var4[0].equalsIgnoreCase("togglehorse")
                                || var4[0].equalsIgnoreCase("horse")) {
                            BattleKit var52 = BattleKit.getKit(var4[1]);
                            if (var52 == null) {
                                var20.sendMessage(ChatColor.RED + "Kit not found.");
                                return true;
                            }
                            var52.setHorse(!var52.isHorse());
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "Kit "
                                            + var52.getName()
                                            + " is horse: "
                                            + var52.isHorse());
                        } else if (var4[0].equalsIgnoreCase("togglecombo")
                                || var4[0].equalsIgnoreCase("combo")) {
                            BattleKit var51 = BattleKit.getKit(var4[1]);
                            if (var51 == null) {
                                var20.sendMessage(ChatColor.RED + "Kit not found.");
                                return true;
                            }
                            var51.setCombo(!var51.isCombo());
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "Kit "
                                            + var51.getName()
                                            + " is combo: "
                                            + var51.isCombo());
                        } else if (var4[0].equalsIgnoreCase("togglebuild")
                                || var4[0].equalsIgnoreCase("build")) {
                            BattleKit var50 = BattleKit.getKit(var4[1]);
                            if (var50 == null) {
                                var20.sendMessage(ChatColor.RED + "Kit not found.");
                                return true;
                            }
                            var50.setBuild(!var50.isBuild());
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "Kit "
                                            + var50.getName()
                                            + " is build: "
                                            + var50.isBuild());
                        } else if (var4[0].equalsIgnoreCase("togglecrafting")
                                || var4[0].equalsIgnoreCase("crafting")) {
                            BattleKit var49 = BattleKit.getKit(var4[1]);
                            if (var49 == null) {
                                var20.sendMessage(ChatColor.RED + "Kit not found.");
                                return true;
                            }
                            var49.setCraftingEnabled(!var49.isCraftingEnabled());
                            var20.sendMessage(
                                    ChatColor.BLUE
                                            + "Kit "
                                            + var49.getName()
                                            + " is crafting: "
                                            + var49.isCraftingEnabled());
                        }
                    }
                } else if (var4.length == 1 && var4[0].equalsIgnoreCase("list")) {
                    if (this.plugin.kits.size() == 0) {
                        var20.sendMessage(ChatColor.RED + "No kits found!");
                        return true;
                    }
                    var1.sendMessage(
                            ChatColor.GOLD
                                    + "BattleKit List - Total Kits: "
                                    + this.plugin.kits.size());
                    for (BattleKit var93 : this.plugin.kits) {
                        var1.sendMessage(
                                ChatColor.YELLOW
                                        + "- "
                                        + var93.getName()
                                        + ChatColor.RESET
                                        + "("
                                        + ChatColor.RESET
                                        + var93.getFancyName()
                                        + ChatColor.RESET
                                        + ")");
                    }
                }
            }
            return true;
        } else {
            BattleKit var5 = BattleKit.getKit(var4[1]);
            if (var5 == null) {
                var1.sendMessage(ChatColor.RED + "Kit not found.");
                return true;
            }
            Player var6 = var1 instanceof Player ? (Player) var1 : null;
            if (var4.length > 2) {
                var6 = Bukkit.getPlayer(var4[2]);
            }
            if (var6 == null) {
                var1.sendMessage(ChatColor.RED + "That player is not online");
                return true;
            }
            var1.sendMessage(ChatColor.RED + "Giving the kit to " + var6.getName() + ".");
            var5.giveKitStuff(var6, var5);
            if (var4[0].equalsIgnoreCase("edit")) {
                var1.sendMessage(
                        ChatColor.GREEN
                                + "Use /battlekit setinv "
                                + var5.getName()
                                + " to save the kit edits.");
            }
            return true;
        }
    }

    private void createAutoKit(Player var1, String var2, KitEngine var3, BattleKit var4) {
        DefaultBattleKit var5 = new DefaultBattleKit(var2);
        var5.setHelmet(var1.getInventory().getHelmet());
        var5.setChestplate(var1.getInventory().getChestplate());
        var5.setLeggings(var1.getInventory().getLeggings());
        var5.setBoots(var1.getInventory().getBoots());
        var5.getInventory().clear();
        var5.setInventory(new ArrayList<>(Arrays.asList(ItemStackUtil.getContents(var1))));
        var5.setPotions(var1.getActivePotionEffects());
        BattleKit var10 = var3.createNamedCopy(var2, var4);
        var10.giveKitStuff(var1, var10);
        var10.saveForStrikePractice();
        var1.updateInventory();
        var1.sendMessage(ChatColor.YELLOW + "--------------------------------");
        var1.sendMessage(
                ChatColor.GREEN
                        + "Automatically created a kit based on its name. You can edit it with /Battlekit commands.");
        var1.chat("/battlekit info " + var2);
        ClickableMessage.sendMessage(
                var1,
                ChatColor.RED + "" + ChatColor.BOLD + "Click here to get generate a new loadout",
                "/battlekit redo " + var2);
        var1.sendMessage("");
        ClickableMessage.sendMessage(
                var1,
                ChatColor.GOLD + "Click here to save the loadout.",
                "/battlekit setinv " + var2);
        var1.sendMessage("");
        if (!var10.isElo()) {
            ClickableMessage.sendMessage(
                    var1,
                    ChatColor.GOLD + "Or click here to create ranked version of the kit.",
                    "/battlekit rankedcopy " + var2);
        }
        if (var2.contains("build")) {
            var10.setBuild(true);
            var1.sendMessage(
                    ChatColor.RED
                            + "Automatically set 'build: true' because the kit name contains 'build'.");
        }
        if (var2.contains("bedwars")) {
            var10.setBedwars(true);
            var1.sendMessage(
                    ChatColor.RED
                            + "Automatically set 'bedwars: true' because the kit name contains 'bedwars'.");
        }
        if (var2.contains("parkour")) {
            var10.setParkour(true);
            var1.sendMessage(
                    ChatColor.RED
                            + "Automatically set 'parkour: true' because the kit name contains 'parkour'.");
        }
        if (var2.endsWith("bo3") || var2.contains("bestof")) {
            var10.setBestOf(3);
            var1.sendMessage(ChatColor.RED + "Automatically set the kit to be best of 3 rounds.");
        }
        if (var10.isElo() && this.plugin.isMySQL) {
            var1.sendMessage(ChatColor.RED + "Restart the server to make sure SQL database works.");
            this.plugin.getDatabaseManager().warnRestartDatabase();
        }
        for (String var9 : ArenaCommand.SPECIAL_ARENA_KEYWORDS) {
            if (var2.contains(var9)) {
                var1.sendMessage(
                        ChatColor.GREEN
                                + "Seems like this kit will need its own arenas. Do not forget to set /arena kits. Otherwise this kit may use any arena.");
                return;
            }
        }
    }

    public List<String> onTabComplete(
            CommandSender var1, Command var2, String var3, String[] var4) {
        if (var4.length == 2) {
            return this.plugin.kits.stream()
                    .map(BattleKit::getName)
                    .filter(var1x -> var1x.toLowerCase().contains(var4[1].toLowerCase()))
                    .sorted(new ContainsComparator(var4[1]))
                    .collect(Collectors.toList());
        } else {
            return var4.length == 1
                    ? Stream.of(
                                    "create",
                                    "delete",
                                    "seticon",
                                    "displayname",
                                    "setinv",
                                    "bow",
                                    "elo",
                                    "horse",
                                    "combo",
                                    "nohunger",
                                    "editable",
                                    "types",
                                    "extramaterial",
                                    "info",
                                    "preview",
                                    "list",
                                    "give",
                                    "deleteeditedkits",
                                    "chestaccess",
                                    "copy",
                                    "moveup",
                                    "movedown",
                                    "stickspawn",
                                    "removematerial",
                                    "healthbar",
                                    "bridges",
                                    "bedwars",
                                    "mergeeditedkits",
                                    "deathcountdown",
                                    "bestofreset",
                                    "pearlcooldown",
                                    "nodamage",
                                    "nofalldamage",
                                    "shootfireballs",
                                    "fireballjumps",
                                    "tntjumps",
                                    "autotnt",
                                    "blockdisappear",
                                    "killregen",
                                    "crafting",
                                    "build",
                                    "parkour")
                            .filter(var1x -> var1x.toLowerCase().contains(var4[0].toLowerCase()))
                            .sorted(new ContainsComparator(var4[0]))
                            .collect(Collectors.toList())
                    : null;
        }
    }
}
