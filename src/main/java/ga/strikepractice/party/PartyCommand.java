package ga.strikepractice.party;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.DefaultArena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.BattleKitType;
import ga.strikepractice.battlekit.RandomKitHelper;
import ga.strikepractice.events.PartyInviteEvent;
import ga.strikepractice.events.PartyJoinEvent;
import ga.strikepractice.events.PartyLeaveEvent;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.arenaselector.ArenaSelector;
import ga.strikepractice.fights.party.PartyRequestSender;
import ga.strikepractice.fights.party.actions.PartyActionsManager;
import ga.strikepractice.fights.party.partyfights.PartyFFA;
import ga.strikepractice.fights.party.partyfights.PartySplit;
import ga.strikepractice.fights.party.partyfights.partyqueue.PartyQueueManager;
import ga.strikepractice.fights.queue.QueueManager;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.utils.ClickableMessage;
import ga.strikepractice.utils.CommandCompleter;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.Teleporter;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;

@CommandCompleter(
        firstArgument = {
            "help",
            "create",
            "join",
            "kick",
            "fight",
            "list",
            "settings",
            "ffa",
            "bots",
            "replay",
            "split",
            "leave",
            "info",
            "chat",
            "invite",
            "promote",
            "disband",
            "force",
            "admin"
        })
public class PartyCommand implements CommandExecutor {

    public static final String PARTY_CHAT_META = "StrikePracticePartyChat";

    private static final String INVITE_COOLDOWN_META = "StrikePracticePartyInviteCooldown";

    private final StrikePractice plugin;

    public PartyCommand(StrikePractice var1) {
        this.plugin = var1;
    }

    private boolean canInviteAgain(Player var1) {
        long var2 = this.plugin.getConfiguration().getLong("party-invite-cooldown");
        if (var1.hasMetadata("StrikePracticePartyInviteCooldown")) {
            MetadataValue var4 = this.plugin.getMetadata(var1, "StrikePracticePartyInviteCooldown");
            if (var4 != null
                    && var4.value() != null
                    && var4.asLong() + var2 > System.currentTimeMillis()) {
                return false;
            }
        }
        var1.setMetadata(
                "StrikePracticePartyInviteCooldown",
                new FixedMetadataValue(this.plugin, System.currentTimeMillis()));
        return true;
    }

    private String getInviteTime(Player var1) {
        long var2 = this.plugin.getConfiguration().getLong("party-invite-cooldown");
        if (var1.hasMetadata("StrikePracticePartyInviteCooldown")) {
            MetadataValue var4 = this.plugin.getMetadata(var1, "StrikePracticePartyInviteCooldown");
            if (var4 != null && var4.value() != null) {
                int var5 = (int) ((var4.asLong() + var2 - System.currentTimeMillis()) / 1000L);
                return var5 + "s ";
            }
        }
        return "0s";
    }

    public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
        if (var1 instanceof Player) {
            Player var5 = (Player) var1;
            if (var4.length == 0
                    || var4[0].equalsIgnoreCase("help")
                    || var4[0].equalsIgnoreCase("?")) {
                this.plugin.sendMessage(var5, "party-help", false);
                return true;
            }
            if (var4[0].equalsIgnoreCase("admin")) {
                if (!PermissionsManager.hasPermission(var5, Permission.ADMIN)) {
                    return true;
                }
                Party var6 = Party.getParty(var5);
                if (var6 != null) {
                    Player var7 = Bukkit.getPlayer(var6.getOwner());
                    var6.setOwner(var5.getName());
                    for (String var9 : var6.getMembersNames()) {
                        Player var10 = Bukkit.getPlayer(var9);
                        if (var10 != null) {
                            this.plugin.sendMessage(
                                    var10,
                                    "party-promoted",
                                    MapUtil.mapOf("<player>", var5.getName()));
                        }
                    }
                    if (AbstractFight.getCurrentFight(var7) == null) {
                        this.plugin.practiceUtils.giveSpawnItems(var7);
                    }
                    if (AbstractFight.getCurrentFight(var5) == null) {
                        this.plugin.practiceUtils.giveSpawnItems(var5);
                    }
                } else {
                    this.plugin.sendMessage(var5, "not-own-party");
                }
            } else if (var4[0].equalsIgnoreCase("list")) {
                if (Party.getParty(var5) != null) {
                    this.plugin.sendMessage(var5, "can-not-do-while-in-party");
                    var5.closeInventory();
                    return true;
                }
                if (AbstractFight.isInFight(var5)
                        || PvPEvent.isInEvent(var5)
                        || var5.hasMetadata("StrikePracticeWaitingQueue")) {
                    this.plugin.sendMessage(var5, "can-not-do-party-commands");
                    return true;
                }
                Inventory var25 =
                        Bukkit.createInventory(null, 54, ChatColor.GREEN + "Open Parties");
                String var41 =
                        CommonUtil.translateColors(
                                this.plugin.getConfiguration().getString("party.in-match-party"));
                String var53 =
                        CommonUtil.translateColors(
                                this.plugin
                                        .getConfiguration()
                                        .getString("party.not-in-match-party"));
                String var64 = this.plugin.getConfiguration().getString("party.member");
                String var73 = var64 == null ? null : CommonUtil.translateColors(var64);
                int var11 = this.plugin.getConfiguration().getInt("party.show-members-limit");
                ArrayList var12 = new ArrayList();
                int var13 = 0;
                for (Player var15 : Bukkit.getOnlinePlayers()) {
                    Party var16 = Party.getParty(var15);
                    if (var16 != null
                            && !var12.contains(var16)
                            && (var16.getSettings().isPublicParty()
                                    || var16.getSettings().isOpenParty())) {
                        ItemStack var17 = new ItemStack(Material.SKULL_ITEM);
                        ItemMeta var18 = var17.getItemMeta();
                        ArrayList var19 = new ArrayList();
                        var12.add(var16);
                        if (var73 != null) {
                            int var20 = 0;
                            for (String var22 : var16.getMembersNames()) {
                                Player var23 = Bukkit.getPlayer(var22);
                                if (var23 != null) {
                                    var20++;
                                    var19.add(var73.replace("<name>", var23.getName()));
                                    if (var20 == var11
                                            && var16.getMembersNames().size() - 1 > var20) {
                                        String var24 =
                                                this.plugin
                                                        .getConfiguration()
                                                        .getString(
                                                                "party.show-members-limit-reached");
                                        if (var24 != null) {
                                            var19.add(
                                                    CommonUtil.translateColors(
                                                            var24.replace(
                                                                    "<more_members>",
                                                                    var16.getMembersNames().size()
                                                                            - var20
                                                                            + "")));
                                        }
                                        break;
                                    }
                                }
                            }
                        }
                        var18.setLore(var19);
                        if (var16.isInFight()) {
                            var17.setDurability((short) 0);
                            var18.setDisplayName(var41.replace("<name>", var15.getName()));
                        } else {
                            var17.setDurability((short) 3);
                            var18.setDisplayName(var53.replace("<name>", var15.getName()));
                        }
                        var17.setItemMeta(var18);
                        var25.addItem(new ItemStack[] {var17});
                        if (++var13 == 53) {
                            break;
                        }
                    }
                }
                var5.openInventory(var25);
            } else if (var4[0].equalsIgnoreCase("ffa")) {
                Party var26 = Party.getParty(var5);
                if (var26 == null) {
                    this.plugin.sendMessage(var5, "not-own-party");
                } else if (var26.getOwnerPlayer() == var5) {
                    if (var26.isInFight()) {
                        this.plugin.sendMessage(var5, "can-not-do-party-commands");
                    } else if (var4.length > 1) {
                        this.startPartyFightWithKit(var5, var26, var4[1], BattleKitType.PARTY_FFA);
                    } else {
                        PartyActionsManager.getPartyActionsManager()
                                .byName("partyffa")
                                .execute(var26);
                    }
                }
            } else if (var4[0].toLowerCase().contains("bots")) {
                Party var27 = Party.getParty(var5);
                if (var27 == null) {
                    this.plugin.sendMessage(var5, "not-own-party");
                } else if (var27.getOwnerPlayer() == var5) {
                    if (var27.isInFight()) {
                        this.plugin.sendMessage(var5, "can-not-do-party-commands");
                    } else {
                        PartyActionsManager.getPartyActionsManager()
                                .byName("partybots")
                                .execute(var27);
                    }
                }
            } else if (var4[0].toLowerCase().contains("playback")
                    || var4[0].toLowerCase().contains("replay")) {
                Party var36 = Party.getParty(var5);
                if (var36 == null) {
                    this.plugin.sendMessage(var5, "not-own-party");
                } else if (var36.getOwnerPlayer() == var5) {
                    if (var36.isInFight()) {
                        this.plugin.sendMessage(var5, "can-not-do-party-commands");
                    } else {
                        PartyActionsManager.getPartyActionsManager()
                                .byName("partyplayback")
                                .execute(var36);
                    }
                }
            } else if (var4[0].equalsIgnoreCase("tdm")
                    || var4[0].equalsIgnoreCase("split")
                    || var4[0].equalsIgnoreCase("partysplit")) {
                Party var35 = Party.getParty(var5);
                if (var35 == null) {
                    this.plugin.sendMessage(var5, "not-own-party");
                } else if (var35.getOwnerPlayer() == var5) {
                    if (var35.isInFight()) {
                        this.plugin.sendMessage(var5, "can-not-do-party-commands");
                    } else if (var4.length > 1) {
                        this.startPartyFightWithKit(
                                var5, var35, var4[1], BattleKitType.PARTY_SPLIT);
                    } else {
                        PartyActionsManager.getPartyActionsManager()
                                .byName("partysplit")
                                .execute(var35);
                    }
                }
            } else if (var4[0].equalsIgnoreCase("force")) {
                if (!PermissionsManager.hasPermission(var5, Permission.ADMIN)) {
                    return true;
                }
                if (Party.getParty(var5) != null) {
                    this.plugin.sendMessage(var5, "in-party");
                    return true;
                }
                if (Bukkit.getPlayer(var4[1]) == null) {
                    this.plugin.sendMessage(var5, "not-online");
                    return true;
                }
                QueueManager.leaveQueue(var5, true);
                Player var28 = Bukkit.getPlayer(var4[1]);
                if (Party.getParty(var28) == null) {
                    this.plugin.sendMessage(var5, "does-not-have-party");
                    return true;
                }
                Party var42 = Party.getParty(var28);
                if (var42 == null) {
                    this.plugin.sendMessage(var5, "does-not-have-party");
                    return true;
                }
                PartyJoinEvent var54 = new PartyJoinEvent(var5, var42, true);
                this.plugin.getServer().getPluginManager().callEvent(var54);
                if (var54.isCancelled()) {
                    return true;
                }
                var42.getMembersNames().add(var5.getName());
                var5.setMetadata("StrikePracticeParty", new FixedMetadataValue(this.plugin, var42));
                for (String var74 : var42.getMembersNames()) {
                    Player var80 = Bukkit.getPlayer(var74);
                    this.plugin.sendMessage(
                            var80, "party-joined", MapUtil.mapOf("<player>", var5.getName()));
                }
            } else {
                if (var4[0].equalsIgnoreCase("leave")) {
                    Party var34 = Party.getParty(var5);
                    if (var34 != null) {
                        if (var34.getOwner().equals(var5.getName())) {
                            this.plugin.sendMessage(var5, "disband-to-leave");
                            return true;
                        }
                        if (var34.isInFight()) {
                            Fight var47 = AbstractFight.getCurrentFight(var5);
                            if (var47 != null) {
                                var47.handleDeath(var5);
                                this.plugin.practiceUtils.lobby(var5);
                            }
                        }
                        if (AbstractFight.getCurrentFight(var5) == null
                                && !this.plugin.getSpectatorHandler().isSpectator(var5)) {
                            for (String var58 : var34.getMembersNames()) {
                                Player var69 = Bukkit.getPlayer(var58);
                                if (var69 != null) {
                                    this.plugin.sendMessage(
                                            var69,
                                            "left-party",
                                            MapUtil.mapOf("<player>", var5.getName()));
                                }
                            }
                            var34.getPlayers()
                                    .forEach(var0 -> PartyQueueManager.leaveQueue(var0, false));
                            var34.getMembersNames().remove(var5.getName());
                            var5.removeMetadata("StrikePracticeParty", this.plugin);
                            PartyLeaveEvent var49 = new PartyLeaveEvent(var5, var34);
                            this.plugin.getServer().getPluginManager().callEvent(var49);
                            this.plugin.practiceUtils.lobby(var5);
                            PartyQueueManager.isInQueue(var34);
                            this.openPartyFightMenu(var34);
                        } else {
                            var5.sendMessage(
                                    ChatColor.RED
                                            + "You must first leave the fight or spectator mode.");
                        }
                    }
                    return true;
                }
                if (!var4[0].equalsIgnoreCase("settings")
                        && !var4[0].equalsIgnoreCase("public")
                        && !var4[0].equalsIgnoreCase("private")
                        && !var4[0].equalsIgnoreCase("limit")) {
                    if (var4[0].equalsIgnoreCase("info")) {
                        if (var4.length == 2) {
                            Player var33 = Bukkit.getPlayer(var4[1]);
                            if (var33 == null) {
                                this.plugin.sendMessage(var5, "not-online");
                                return true;
                            }
                            if (Party.getParty(var33) == null) {
                                this.plugin.sendMessage(var5, "does-not-have-party");
                                return true;
                            }
                            Party var46 = Party.getParty(var33);
                            if (var46 == null) {
                                this.plugin.sendMessage(var5, "does-not-have-party");
                                return true;
                            }
                            String var57 = Integer.toString(var46.getMembersNames().size());
                            String var68 = var46.getOwner();
                            StringBuilder var77 = new StringBuilder();
                            String var83 = "";
                            for (String var89 : var46.getMembersNames()) {
                                var77.append(var83).append(var89);
                                var83 = ", ";
                            }
                            for (String var90 :
                                    this.plugin
                                            .getConfiguration()
                                            .getStringList("party.info-command")) {
                                var5.sendMessage(
                                        CommonUtil.translateColors(var90)
                                                .replace("<size>", var57)
                                                .replace("<members>", var77.toString())
                                                .replace("<leader>", var68)
                                                .replace("<owner>", var68));
                            }
                            return true;
                        }
                        Party var32 = Party.getParty(var5);
                        if (var32 == null) {
                            this.plugin.sendMessage(var5, "does-not-have-party");
                            return true;
                        }
                        if (var32.getMembersNames() == null && var32.getMembersNames().isEmpty()) {
                            return true;
                        }
                        String var45 = Integer.toString(var32.getMembersNames().size());
                        String var56 = var32.getOwner();
                        StringBuilder var67 = new StringBuilder();
                        String var76 = "";
                        for (String var85 : var32.getMembersNames()) {
                            var67.append(var76).append(var85);
                            var76 = ", ";
                        }
                        for (String var86 :
                                this.plugin
                                        .getConfiguration()
                                        .getStringList("party.info-command")) {
                            var5.sendMessage(
                                    CommonUtil.translateColors(var86)
                                            .replace("<size>", var45)
                                            .replace("<members>", var67.toString())
                                            .replace("<leader>", var56)
                                            .replace("<owner>", var56));
                        }
                        return true;
                    }
                    if (var4[0].equalsIgnoreCase("chat")) {
                        if (Party.getParty(var5) != null) {
                            if (var5.hasMetadata("StrikePracticePartyChat")) {
                                var5.removeMetadata("StrikePracticePartyChat", this.plugin);
                                this.plugin.sendMessage(var5, "party-chat-leave");
                            } else {
                                var5.setMetadata(
                                        "StrikePracticePartyChat",
                                        new FixedMetadataValue(this.plugin, true));
                                this.plugin.sendMessage(var5, "party-chat-join");
                            }
                        }
                    } else if (var4[0].equalsIgnoreCase("invite") && var4.length > 1) {
                        Party var31 = Party.getParty(var5);
                        if (var31 != null && var31.getOwner().equals(var5.getName())) {
                            Player var44 = Bukkit.getPlayer(var4[1]);
                            if (var44 != null) {
                                if (var44.getName().equals(var5.getName())) {
                                    return true;
                                }
                                if (var31.getMembersNames().contains(var44.getName())) {
                                    this.plugin.sendMessage(var5, "alread-invited");
                                } else if (this.canInviteAgain(var5)) {
                                    this.plugin.sendMessage(var5, "sent-invite");
                                    this.handleInvite(var44, var5, var31);
                                } else {
                                    this.plugin.sendMessage(
                                            var5,
                                            "cooldown-message",
                                            MapUtil.mapOf("<time>", this.getInviteTime(var5)));
                                }
                            }
                        } else {
                            this.plugin.sendMessage(var5, "not-own-party");
                        }
                    } else if (var4[0].equalsIgnoreCase("promote") && var4.length > 1) {
                        Party var30 = Party.getParty(var5);
                        if (var30 != null && var30.getOwner().equals(var5.getName())) {
                            Player var43 = Bukkit.getPlayer(var4[1]);
                            if (var43 != null) {
                                if (!var30.getMembersNames().contains(var43.getName())) {
                                    this.plugin.sendMessage(var5, "not-in-your-party");
                                    return true;
                                }
                                if (var5.getName().equals(var43.getName())) {
                                    return true;
                                }
                                var30.setOwner(var43.getName());
                                for (String var66 : var30.getMembersNames()) {
                                    Player var75 = Bukkit.getPlayer(var66);
                                    if (var75 != null) {
                                        this.plugin.sendMessage(
                                                var75,
                                                "party-promoted",
                                                MapUtil.mapOf("<player>", var43.getName()));
                                    }
                                }
                                if (!AbstractFight.isInFight(var43)) {
                                    this.plugin.practiceUtils.giveSpawnItems(var43);
                                }
                                if (AbstractFight.getCurrentFight(var5) == null) {
                                    this.plugin.practiceUtils.giveSpawnItems(var5);
                                }
                            } else {
                                this.plugin.sendMessage(var5, "not-online");
                            }
                        } else {
                            this.plugin.sendMessage(var5, "not-own-party");
                        }
                    }
                } else {
                    Party var29 = Party.getParty(var5);
                    if (var29 == null) {
                        return true;
                    }
                    if (!var29.getOwner().equals(var5.getName())) {
                        this.plugin.sendMessage(var5, "not-own-party");
                        return true;
                    }
                    var5.openInventory(var29.getSettings().getSettingsMenu());
                }
            }
            if (var4.length > 0) {
                if (var4[0].equalsIgnoreCase("create")) {
                    if (Party.getParty(var5) != null) {
                        this.plugin.sendMessage(var5, "in-party");
                        return true;
                    }
                    if (AbstractFight.isInFight(var5)
                            || PvPEvent.isInEvent(var5)
                            || var5.hasMetadata("StrikePracticeWaitingQueue")) {
                        this.plugin.sendMessage(var5, "can-not-do-party-commands");
                        return true;
                    }
                    if (this.plugin.getEconomyManager() != null
                            && this.plugin.getConfiguration().getBoolean("party.create.costs")) {
                        double var40 =
                                this.plugin.getConfiguration().getDouble("party.create.amount");
                        if (this.plugin.getEconomyManager().hasMoney(var5, var40)) {
                            this.plugin.getEconomyManager().withdrawMoney(var5, var40);
                            this.createParty(var5);
                        } else {
                            this.plugin.sendMessage(
                                    var5, "no-enough-money", MapUtil.mapOf("<needed>", var40 + ""));
                        }
                    } else {
                        this.createParty(var5);
                    }
                } else if (!var4[0].equalsIgnoreCase("match")
                        && !var4[0].equalsIgnoreCase("duel")
                        && !var4[0].equalsIgnoreCase("fight")) {
                    if (var4[0].equalsIgnoreCase("join") && var4.length > 1) {
                        if (Party.getParty(var5) != null) {
                            this.plugin.sendMessage(var5, "in-party");
                            return true;
                        }
                        if (Bukkit.getPlayer(var4[1]) == null) {
                            this.plugin.sendMessage(var5, "not-online");
                            return true;
                        }
                        if (AbstractFight.isInFight(var5)
                                || PvPEvent.isInEvent(var5)
                                || var5.hasMetadata("StrikePracticeWaitingQueue")) {
                            this.plugin.sendMessage(var5, "can-not-do-party-commands");
                            return true;
                        }
                        QueueManager.leaveQueue(var5, true);
                        Player var39 = Bukkit.getPlayer(var4[1]);
                        Party var52 = Party.getParty(var39);
                        if (var52 == null) {
                            this.plugin.sendMessage(var5, "does-not-have-party");
                            return true;
                        }
                        if (!var52.getInvitedNames().contains(var5.getName())
                                && !var52.getSettings().isOpenParty()
                                && !var52.getSettings().isPublicParty()) {
                            this.plugin.sendMessage(var5, "has-not-invited");
                        } else if (var52.getSettings().getMaxPlayerLimit()
                                > var52.getMembersNames().size()) {
                            var52.getInvitedNames().remove(var5.getName());
                            PartyJoinEvent var63 = new PartyJoinEvent(var5, var52, false);
                            this.plugin.getServer().getPluginManager().callEvent(var63);
                            if (var63.isCancelled()) {
                                return true;
                            }
                            var52.getMembersNames().add(var5.getName());
                            var5.setMetadata(
                                    "StrikePracticeParty",
                                    new FixedMetadataValue(this.plugin, var52));
                            for (String var79 : var52.getMembersNames()) {
                                Player var84 = Bukkit.getPlayer(var79);
                                this.plugin.sendMessage(
                                        var84,
                                        "party-joined",
                                        MapUtil.mapOf("<player>", var5.getName()));
                            }
                            this.plugin.practiceUtils.giveSpawnItems(var5);
                            var52.getPlayers()
                                    .forEach(var0 -> PartyQueueManager.leaveQueue(var0, false));
                            if (var52.getFight() != null) {
                                this.plugin
                                        .getSpectatorHandler()
                                        .addSpectator(var5, var52.getFight());
                                Teleporter.teleport(var5, var52.getFight().getArena().getCenter());
                            }
                            this.openPartyFightMenu(var52);
                        } else {
                            this.plugin.sendMessage(var5, "party-full");
                        }
                    } else if (var4[0].equalsIgnoreCase("kick") && var4.length > 1) {
                        Party var38 = Party.getParty(var5);
                        if (var38 != null && var38.getOwner().equals(var5.getName())) {
                            final Player var51 = Bukkit.getPlayer(var4[1]);
                            if (var51 != null) {
                                if (!var38.getMembersNames().contains(var51.getName())) {
                                    this.plugin.sendMessage(var5, "not-in-your-party");
                                    return true;
                                }
                                if (var51.getName().equals(var5.getName())) {
                                    return true;
                                }
                                for (String var71 : var38.getMembersNames()) {
                                    Player var78 = Bukkit.getPlayer(var71);
                                    if (var78 != null) {
                                        this.plugin.sendMessage(
                                                var78,
                                                "was-kicked",
                                                MapUtil.mapOf("<player>", var51.getName()));
                                    }
                                }
                                if (var38.isInFight()) {
                                    Fight var61 = AbstractFight.getCurrentFight(var51);
                                    if (var61 != null) {
                                        var61.handleDeath(var51);
                                        this.plugin.practiceUtils.lobby(var51);
                                    }
                                }
                                var38.getPlayers()
                                        .forEach(var0 -> PartyQueueManager.leaveQueue(var0, true));
                                var38.getMembersNames().remove(var51.getName());
                                var51.removeMetadata("StrikePracticeParty", this.plugin);
                                PartyLeaveEvent var62 = new PartyLeaveEvent(var5, var38);
                                this.plugin.getServer().getPluginManager().callEvent(var62);
                                if (AbstractFight.getCurrentFight(var51) == null
                                        && !this.plugin.getSpectatorHandler().isSpectator(var51)) {
                                    this.plugin.practiceUtils.lobby(var51);
                                } else {
                                    (new BukkitRunnable() {

                                                public void run() {
                                                    if (var51 != null) {
                                                        PartyCommand.this
                                                                .plugin
                                                                .getSpectatorHandler()
                                                                .removeSpectator(var51, true);
                                                        PartyCommand.this.plugin.practiceUtils
                                                                .lobby(var51);
                                                    }
                                                }
                                            })
                                            .runTaskLater(this.plugin, 5L);
                                }
                                PartyQueueManager.isInQueue(var38);
                                this.openPartyFightMenu(var38);
                            } else {
                                this.plugin.sendMessage(var5, "not-online");
                            }
                        } else {
                            this.plugin.sendMessage(var5, "not-own-party");
                        }
                    } else if (var4[0].equalsIgnoreCase("disband")) {
                        Party var37 = Party.getParty(var5);
                        if (var37 != null && var37.getOwner().equals(var5.getName())) {
                            for (String var59 : var37.getMembersNames()) {
                                Player var70 = Bukkit.getPlayer(var59);
                                if (var70 != null) {
                                    this.plugin.sendMessage(var70, "party-was-deleted");
                                }
                            }
                            var37.disbandParty();
                        } else {
                            this.plugin.sendMessage(var5, "not-own-party");
                        }
                    }
                } else {
                    if (AbstractFight.isInFight(var5)
                            || PvPEvent.isInEvent(var5)
                            || var5.hasMetadata("StrikePracticeWaitingQueue")) {
                        this.plugin.sendMessage(var5, "can-not-do-party-commands");
                        return true;
                    }
                    PartyRequestSender.handlePartyDuelCommand(var5, var4, this.plugin);
                }
            }
        }
        return true;
    }

    private void openPartyFightMenu(Party var1) {
        if (this.plugin.getPlayerHider() != null) {
            var1.getPlayers().forEach(this.plugin.getPlayerHider()::updateVisibility);
        }
    }

    private void createParty(Player var1) {
        QueueManager.leaveQueue(var1, true);
        new DefaultParty(var1, this.plugin);
        this.plugin.sendMessage(var1, "party-created");
    }

    private void startPartyFightWithKit(Player var1, Party var2, String var3, BattleKitType var4) {
        BattleKit var5 = StrikePractice.getAPI().getKit(var3);
        if (var5 != null
                && !var5.isElo()
                && (var5.getKitTypes().contains(var4)
                        || var5.getKitTypes().contains(BattleKitType.ANY))) {
            if (var2.getMembersNames().size() < 2) {
                this.plugin.sendMessage(var1, "not-enough-players");
            } else {
                BattleKit var6 =
                        RandomKitHelper.selectRandomKit(var5, false, var4, BattleKitType.ANY);
                if (var4 == BattleKitType.PARTY_FFA) {
                    PartyFFA var7 = new PartyFFA(this.plugin, var2, var6);
                    ArenaSelector.open(
                            var1,
                            var6,
                            var2x -> {
                                var7.setArena(var2x);
                                if (var7.canStart()) {
                                    var7.start();
                                } else {
                                    DefaultArena.sendNoArenasMessage(var1);
                                }
                            });
                } else if (var4 == BattleKitType.PARTY_SPLIT) {
                    ArenaSelector.open(
                            var1,
                            var6,
                            var4x -> {
                                PartySplit var5x = new PartySplit(this.plugin, var2, var6);
                                var5x.setArena(var4x);
                                if (var5x.canStart()) {
                                    var5x.start();
                                } else {
                                    DefaultArena.sendNoArenasMessage(var1);
                                }
                            });
                }
            }
        } else {
            var1.sendMessage(ChatColor.RED + "Invalid kit!");
        }
    }

    private void handleInvite(Player var1, Player var2, Party var3) {
        PartyInviteEvent var4 = new PartyInviteEvent(var2, var1, var3);
        this.plugin.getServer().getPluginManager().callEvent(var4);
        if (!var4.isCancelled()) {
            var3.getInvitedNames().add(var1.getName());
            this.plugin.sendMessage(
                    var1, "want-to-invite", MapUtil.mapOf("<player>", var2.getName()));
            if (this.plugin.getConfiguration().getBoolean("clickable-messages")) {
                ClickableMessage.sendMessage(
                        var1,
                        CommonUtil.translateColors(
                                this.plugin.getConfiguration().getString("clickable-message")),
                        "/party join " + var2.getName());
            }
        }
    }
}
