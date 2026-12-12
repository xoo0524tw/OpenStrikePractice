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

@CommandCompleter(firstArgument = {
    "help", "create", "join", "kick", "fight", "list", "settings",
    "ffa", "bots", "replay", "split", "leave", "info", "chat",
    "invite", "promote", "disband", "force", "admin"
})
public class PartyCommand implements CommandExecutor {
    public static final String PARTY_CHAT_META = "StrikePracticePartyChat";
    private static final String INVITE_COOLDOWN_META = "StrikePracticePartyInviteCooldown";
    private final StrikePractice plugin;

    public PartyCommand(StrikePractice plugin) {
        this.plugin = plugin;
    }

    private boolean canInviteAgain(Player player) {
        long partyInviteCooldown = this.plugin.getConfiguration().getLong("party-invite-cooldown");
        if (player.hasMetadata("StrikePracticePartyInviteCooldown")) {
            MetadataValue metadataValue = this.plugin.getMetadata(player, "StrikePracticePartyInviteCooldown");
            if (metadataValue != null && metadataValue.value() != null
                    && metadataValue.asLong() + partyInviteCooldown > System.currentTimeMillis()) {
                return false;
            }
        }
        player.setMetadata("StrikePracticePartyInviteCooldown",
                new FixedMetadataValue(this.plugin, System.currentTimeMillis()));
        return true;
    }

    private String getInviteTime(Player player) {
        long partyInviteCooldown = this.plugin.getConfiguration().getLong("party-invite-cooldown");
        if (player.hasMetadata("StrikePracticePartyInviteCooldown")) {
            MetadataValue metadataValue = this.plugin.getMetadata(player, "StrikePracticePartyInviteCooldown");
            if (metadataValue != null && metadataValue.value() != null) {
                int secondsRemaining = (int) ((metadataValue.asLong()
                        + partyInviteCooldown - System.currentTimeMillis()) / 1000L);
                return secondsRemaining + "s ";
            }
        }
        return "0s";
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            return true;
        }
        Player player = (Player) sender;
        if (args.length == 0 || args[0].equalsIgnoreCase("help") || args[0].equalsIgnoreCase("?")) {
            this.plugin.sendMessage(player, "party-help", false);
            return true;
        }
        if (handlePartyAction(player, args)) {
            return true;
        }
        if (args[0].equalsIgnoreCase("create")) {
            if (Party.getParty(player) != null) {
                this.plugin.sendMessage(player, "in-party");
                return true;
            }
            if (AbstractFight.isInFight(player) || PvPEvent.isInEvent(player)
                    || player.hasMetadata("StrikePracticeWaitingQueue")) {
                this.plugin.sendMessage(player, "can-not-do-party-commands");
                return true;
            }
            if (this.plugin.getEconomyManager() != null
                    && this.plugin.getConfiguration().getBoolean("party.create.costs")) {
                double partyCreateAmount = this.plugin.getConfiguration().getDouble("party.create.amount");
                if (this.plugin.getEconomyManager().hasMoney(player, partyCreateAmount)) {
                    this.plugin.getEconomyManager().withdrawMoney(player, partyCreateAmount);
                    this.createParty(player);
                } else {
                    this.plugin.sendMessage(player, "no-enough-money",
                            MapUtil.mapOf("<needed>", partyCreateAmount + ""));
                }
            } else {
                this.createParty(player);
            }
        } else if (!args[0].equalsIgnoreCase("match") && !args[0].equalsIgnoreCase("duel")
                && !args[0].equalsIgnoreCase("fight")) {
            if (args[0].equalsIgnoreCase("join") && args.length > 1) {
                if (Party.getParty(player) != null) {
                    this.plugin.sendMessage(player, "in-party");
                    return true;
                }
                if (Bukkit.getPlayer(args[1]) == null) {
                    this.plugin.sendMessage(player, "not-online");
                    return true;
                }
                if (AbstractFight.isInFight(player) || PvPEvent.isInEvent(player)
                        || player.hasMetadata("StrikePracticeWaitingQueue")) {
                    this.plugin.sendMessage(player, "can-not-do-party-commands");
                    return true;
                }
                QueueManager.leaveQueue(player, true);
                Player targetPlayer = Bukkit.getPlayer(args[1]);
                Party party = Party.getParty(targetPlayer);
                if (party == null) {
                    this.plugin.sendMessage(player, "does-not-have-party");
                    return true;
                }
                if (!party.getInvitedNames().contains(player.getName()) && !party.getSettings().isOpenParty()
                        && !party.getSettings().isPublicParty()) {
                    this.plugin.sendMessage(player, "has-not-invited");
                } else if (party.getSettings().getMaxPlayerLimit() > party.getMembersNames().size()) {
                    party.getInvitedNames().remove(player.getName());
                    PartyJoinEvent event = new PartyJoinEvent(player, party, false);
                    this.plugin.getServer().getPluginManager().callEvent(event);
                    if (event.isCancelled()) {
                        return true;
                    }
                    party.getMembersNames().add(player.getName());
                    player.setMetadata("StrikePracticeParty", new FixedMetadataValue(this.plugin, party));
                    for (String playerName : party.getMembersNames()) {
                        Player otherPlayer = Bukkit.getPlayer(playerName);
                        this.plugin.sendMessage(otherPlayer, "party-joined",
                                MapUtil.mapOf("<player>", player.getName()));
                    }
                    this.plugin.practiceUtils.giveSpawnItems(player);
                    party.getPlayers().forEach(candidatePlayer ->
                            PartyQueueManager.leaveQueue(candidatePlayer, false));
                    if (party.getFight() != null) {
                        this.plugin.getSpectatorHandler().addSpectator(player, party.getFight());
                        Teleporter.teleport(player, party.getFight().getArena().getCenter());
                    }
                    this.openPartyFightMenu(party);
                } else {
                    this.plugin.sendMessage(player, "party-full");
                }
            } else if (args[0].equalsIgnoreCase("kick") && args.length > 1) {
                Party party = Party.getParty(player);
                if (party != null && party.getOwner().equals(player.getName())) {
                    final Player targetPlayer = Bukkit.getPlayer(args[1]);
                    if (targetPlayer != null) {
                        if (!party.getMembersNames().contains(targetPlayer.getName())) {
                            this.plugin.sendMessage(player, "not-in-your-party");
                            return true;
                        }
                        if (targetPlayer.getName().equals(player.getName())) {
                            return true;
                        }
                        for (String playerName : party.getMembersNames()) {
                            Player otherPlayer = Bukkit.getPlayer(playerName);
                            if (otherPlayer != null) {
                                this.plugin.sendMessage(otherPlayer, "was-kicked",
                                        MapUtil.mapOf("<player>", targetPlayer.getName()));
                            }
                        }
                        if (party.isInFight()) {
                            Fight fight = AbstractFight.getCurrentFight(targetPlayer);
                            if (fight != null) {
                                fight.handleDeath(targetPlayer);
                                this.plugin.practiceUtils.lobby(targetPlayer);
                            }
                        }
                        party.getPlayers().forEach(candidatePlayer ->
                                PartyQueueManager.leaveQueue(candidatePlayer, true));
                        party.getMembersNames().remove(targetPlayer.getName());
                        targetPlayer.removeMetadata("StrikePracticeParty", this.plugin);
                        PartyLeaveEvent event = new PartyLeaveEvent(player, party);
                        this.plugin.getServer().getPluginManager().callEvent(event);
                        if (AbstractFight.getCurrentFight(targetPlayer) == null
                                && !this.plugin.getSpectatorHandler().isSpectator(targetPlayer)) {
                            this.plugin.practiceUtils.lobby(targetPlayer);
                        } else {
                            (new BukkitRunnable() {
                                public void run() {
                                    if (targetPlayer == null) {
                                        return;
                                    }

                                    PartyCommand.this.plugin.getSpectatorHandler()
                                        .removeSpectator(targetPlayer, true);
                                    PartyCommand.this.plugin.practiceUtils.lobby(targetPlayer);
                                }
                            }).runTaskLater(this.plugin, 5L);
                        }
                        PartyQueueManager.isInQueue(party);
                        this.openPartyFightMenu(party);
                    } else {
                        this.plugin.sendMessage(player, "not-online");
                    }
                } else {
                    this.plugin.sendMessage(player, "not-own-party");
                }
            } else if (args[0].equalsIgnoreCase("disband")) {
                Party party = Party.getParty(player);
                if (party != null && party.getOwner().equals(player.getName())) {
                    for (String playerName : party.getMembersNames()) {
                        Player targetPlayer = Bukkit.getPlayer(playerName);
                        if (targetPlayer != null) {
                            this.plugin.sendMessage(targetPlayer, "party-was-deleted");
                        }
                    }
                    party.disbandParty();
                } else {
                    this.plugin.sendMessage(player, "not-own-party");
                }
            }
        } else {
            if (AbstractFight.isInFight(player) || PvPEvent.isInEvent(player)
                    || player.hasMetadata("StrikePracticeWaitingQueue")) {
                this.plugin.sendMessage(player, "can-not-do-party-commands");
                return true;
            }
            PartyRequestSender.handlePartyDuelCommand(player, args, this.plugin);
        }
        return true;
    }

    private void openPartyFightMenu(Party party) {
        if (this.plugin.getPlayerHider() != null) {
            party.getPlayers().forEach(this.plugin.getPlayerHider()::updateVisibility);
        }
    }

    private void createParty(Player player) {
        QueueManager.leaveQueue(player, true);
        new DefaultParty(player, this.plugin);
        this.plugin.sendMessage(player, "party-created");
    }

    private void startPartyFightWithKit(Player player, Party party, String kitName, BattleKitType battleKitType) {
        BattleKit kit = StrikePractice.getAPI().getKit(kitName);
        if (kit != null && !kit.isElo() && (kit.getKitTypes().contains(battleKitType)
                || kit.getKitTypes().contains(BattleKitType.ANY))) {
            if (party.getMembersNames().size() < 2) {
                this.plugin.sendMessage(player, "not-enough-players");
            } else {
                BattleKit selectedKit =
                        RandomKitHelper.selectRandomKit(kit, false, battleKitType, BattleKitType.ANY);
                if (battleKitType == BattleKitType.PARTY_FFA) {
                    PartyFFA partyFFA = new PartyFFA(this.plugin, party, selectedKit);
                    ArenaSelector.open(player, selectedKit, arena -> {
                        partyFFA.setArena(arena);
                        if (partyFFA.canStart()) {
                            partyFFA.start();
                        } else {
                            DefaultArena.sendNoArenasMessage(player);
                        }
                    });
                } else if (battleKitType == BattleKitType.PARTY_SPLIT) {
                    ArenaSelector.open(player, selectedKit, arena -> {
                        PartySplit partySplit = new PartySplit(this.plugin, party, selectedKit);
                        partySplit.setArena(arena);
                        if (partySplit.canStart()) {
                            partySplit.start();
                        } else {
                            DefaultArena.sendNoArenasMessage(player);
                        }
                    });
                }
            }
        } else {
            player.sendMessage(ChatColor.RED + "Invalid kit!");
        }
    }

    private void handleInvite(Player inviter, Player invitee, Party party) {
        PartyInviteEvent event = new PartyInviteEvent(invitee, inviter, party);
        this.plugin.getServer().getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }

        party.getInvitedNames().add(inviter.getName());
        this.plugin.sendMessage(inviter, "want-to-invite", MapUtil.mapOf("<player>", invitee.getName()));
        if (!this.plugin.getConfiguration().getBoolean("clickable-messages")) {
            return;
        }

        ClickableMessage.sendMessage(inviter, CommonUtil.translateColors(
                this.plugin.getConfiguration().getString("clickable-message")), "/party join " + invitee.getName());
    }

    private boolean showPartyAdmin(Player player, String[] args) {
        if (!PermissionsManager.hasPermission(player, Permission.ADMIN)) {
            return true;
        }
        Party party = Party.getParty(player);
        if (party != null) {
            Player targetPlayer = Bukkit.getPlayer(party.getOwner());
            party.setOwner(player.getName());
            for (String playerName : party.getMembersNames()) {
                Player otherPlayer = Bukkit.getPlayer(playerName);
                if (otherPlayer != null) {
                    this.plugin.sendMessage(otherPlayer, "party-promoted",
                            MapUtil.mapOf("<player>", player.getName()));
                }
            }
            if (AbstractFight.getCurrentFight(targetPlayer) == null) {
                this.plugin.practiceUtils.giveSpawnItems(targetPlayer);
            }
            if (AbstractFight.getCurrentFight(player) == null) {
                this.plugin.practiceUtils.giveSpawnItems(player);
            }
        } else {
            this.plugin.sendMessage(player, "not-own-party");
        }
        return false;
    }

    private boolean listParties(Player player, String[] args) {
        if (Party.getParty(player) != null) {
            this.plugin.sendMessage(player, "can-not-do-while-in-party");
            player.closeInventory();
            return true;
        }
        if (AbstractFight.isInFight(player) || PvPEvent.isInEvent(player)
                || player.hasMetadata("StrikePracticeWaitingQueue")) {
            this.plugin.sendMessage(player, "can-not-do-party-commands");
            return true;
        }
        Inventory inventory = Bukkit.createInventory(null, 54, ChatColor.GREEN + "Open Parties");
        String partyInMatchParty =
                CommonUtil.translateColors(this.plugin.getConfiguration().getString("party.in-match-party"));
        String partyNotInMatchParty =
                CommonUtil.translateColors(this.plugin.getConfiguration().getString("party.not-in-match-party"));
        String partyMember = this.plugin.getConfiguration().getString("party.member");
        String title = partyMember == null ? null : CommonUtil.translateColors(partyMember);
        int partyShowMembersLimit = this.plugin.getConfiguration().getInt("party.show-members-limit");
        ArrayList<Party> usedSlots = new ArrayList<>();
        int count = 0;
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            Party party = Party.getParty(onlinePlayer);
            if (party != null && !usedSlots.contains(party)
                    && (party.getSettings().isPublicParty() || party.getSettings().isOpenParty())) {
                ItemStack item = new ItemStack(Material.SKULL_ITEM);
                ItemMeta meta = item.getItemMeta();
                ArrayList<String> lore = new ArrayList<>();
                usedSlots.add(party);
                if (title != null) {
                    int memberCount = 0;
                    for (String playerName : party.getMembersNames()) {
                        Player targetPlayer = Bukkit.getPlayer(playerName);
                        if (targetPlayer != null) {
                            memberCount++;
                            lore.add(title.replace("<name>", targetPlayer.getName()));
                            if (memberCount == partyShowMembersLimit
                                    && party.getMembersNames().size() - 1 > memberCount) {
                                String partyShowMembersLimitReached = this.plugin.getConfiguration()
                                        .getString("party.show-members-limit-reached");
                                if (partyShowMembersLimitReached != null) {
                                    lore.add(CommonUtil.translateColors(partyShowMembersLimitReached.replace(
                                        "<more_members>", party.getMembersNames().size() - memberCount + "")));
                                }
                                break;
                            }
                        }
                    }
                }
                meta.setLore(lore);
                if (party.isInFight()) {
                    item.setDurability((short) 0);
                    meta.setDisplayName(partyInMatchParty.replace("<name>", onlinePlayer.getName()));
                } else {
                    item.setDurability((short) 3);
                    meta.setDisplayName(partyNotInMatchParty.replace("<name>", onlinePlayer.getName()));
                }
                item.setItemMeta(meta);
                inventory.addItem(new ItemStack[] {item});
                if (++count == 53) {
                    break;
                }
            }
        }
        player.openInventory(inventory);
        return false;
    }

    private boolean startPartyFfa(Player player, String[] args) {
        Party party = Party.getParty(player);
        if (party == null) {
            this.plugin.sendMessage(player, "not-own-party");
        } else if (party.getOwnerPlayer() == player) {
            if (party.isInFight()) {
                this.plugin.sendMessage(player, "can-not-do-party-commands");
            } else if (args.length > 1) {
                this.startPartyFightWithKit(player, party, args[1], BattleKitType.PARTY_FFA);
            } else {
                PartyActionsManager.getPartyActionsManager().byName("partyffa").execute(party);
            }
        }
        return false;
    }

    private boolean startBotFight(Player player, String[] args) {
        Party party = Party.getParty(player);
        if (party == null) {
            this.plugin.sendMessage(player, "not-own-party");
        } else if (party.getOwnerPlayer() == player) {
            if (party.isInFight()) {
                this.plugin.sendMessage(player, "can-not-do-party-commands");
            } else {
                PartyActionsManager.getPartyActionsManager().byName("partybots").execute(party);
            }
        }
        return false;
    }

    private boolean startPlayback(Player player, String[] args) {
        Party party = Party.getParty(player);
        if (party == null) {
            this.plugin.sendMessage(player, "not-own-party");
        } else if (party.getOwnerPlayer() == player) {
            if (party.isInFight()) {
                this.plugin.sendMessage(player, "can-not-do-party-commands");
            } else {
                PartyActionsManager.getPartyActionsManager().byName("partyplayback").execute(party);
            }
        }
        return false;
    }

    private boolean startTeamFight(Player player, String[] args) {
        Party party = Party.getParty(player);
        if (party == null) {
            this.plugin.sendMessage(player, "not-own-party");
        } else if (party.getOwnerPlayer() == player) {
            if (party.isInFight()) {
                this.plugin.sendMessage(player, "can-not-do-party-commands");
            } else if (args.length > 1) {
                this.startPartyFightWithKit(player, party, args[1], BattleKitType.PARTY_SPLIT);
            } else {
                PartyActionsManager.getPartyActionsManager().byName("partysplit").execute(party);
            }
        }
        return false;
    }

    private boolean forceJoin(Player player, String[] args) {
        if (!PermissionsManager.hasPermission(player, Permission.ADMIN)) {
            return true;
        }
        if (Party.getParty(player) != null) {
            this.plugin.sendMessage(player, "in-party");
            return true;
        }
        if (Bukkit.getPlayer(args[1]) == null) {
            this.plugin.sendMessage(player, "not-online");
            return true;
        }
        QueueManager.leaveQueue(player, true);
        Player targetPlayer = Bukkit.getPlayer(args[1]);
        if (Party.getParty(targetPlayer) == null) {
            this.plugin.sendMessage(player, "does-not-have-party");
            return true;
        }
        Party party = Party.getParty(targetPlayer);
        if (party == null) {
            this.plugin.sendMessage(player, "does-not-have-party");
            return true;
        }
        PartyJoinEvent event = new PartyJoinEvent(player, party, true);
        this.plugin.getServer().getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return true;
        }
        party.getMembersNames().add(player.getName());
        player.setMetadata("StrikePracticeParty", new FixedMetadataValue(this.plugin, party));
        for (String playerName : party.getMembersNames()) {
            Player otherPlayer = Bukkit.getPlayer(playerName);
            this.plugin.sendMessage(otherPlayer, "party-joined", MapUtil.mapOf("<player>", player.getName()));
        }
        return false;
    }

    private boolean handlePartyAction(Player player, String[] args) {
        if (args[0].equalsIgnoreCase("admin")) {
            return showPartyAdmin(player, args);
        }
        if (args[0].equalsIgnoreCase("list")) {
            return listParties(player, args);
        }
        if (args[0].equalsIgnoreCase("ffa")) {
            return startPartyFfa(player, args);
        }
        if (args[0].toLowerCase().contains("bots")) {
            return startBotFight(player, args);
        }
        if (args[0].toLowerCase().contains("playback") || args[0].toLowerCase().contains("replay")) {
            return startPlayback(player, args);
        }
        if (args[0].equalsIgnoreCase("tdm") || args[0].equalsIgnoreCase("split")
                || args[0].equalsIgnoreCase("partysplit")) {
            return startTeamFight(player, args);
        }
        if (args[0].equalsIgnoreCase("force")) {
            return forceJoin(player, args);
        }
        if (args[0].equalsIgnoreCase("leave")) {
            Party party = Party.getParty(player);
            if (party != null) {
                if (party.getOwner().equals(player.getName())) {
                    this.plugin.sendMessage(player, "disband-to-leave");
                    return true;
                }
                if (party.isInFight()) {
                    Fight fight = AbstractFight.getCurrentFight(player);
                    if (fight != null) {
                        fight.handleDeath(player);
                        this.plugin.practiceUtils.lobby(player);
                    }
                }
                if (AbstractFight.getCurrentFight(player) == null
                        && !this.plugin.getSpectatorHandler().isSpectator(player)) {
                    for (String playerName : party.getMembersNames()) {
                        Player targetPlayer = Bukkit.getPlayer(playerName);
                        if (targetPlayer != null) {
                            this.plugin.sendMessage(targetPlayer, "left-party",
                                    MapUtil.mapOf("<player>", player.getName()));
                        }
                    }
                    party.getPlayers().forEach(candidatePlayer ->
                            PartyQueueManager.leaveQueue(candidatePlayer, false));
                    party.getMembersNames().remove(player.getName());
                    player.removeMetadata("StrikePracticeParty", this.plugin);
                    PartyLeaveEvent event = new PartyLeaveEvent(player, party);
                    this.plugin.getServer().getPluginManager().callEvent(event);
                    this.plugin.practiceUtils.lobby(player);
                    PartyQueueManager.isInQueue(party);
                    this.openPartyFightMenu(party);
                } else {
                    player.sendMessage(ChatColor.RED + "You must first leave the fight or spectator mode.");
                }
            }
            return true;
        }
        if (!args[0].equalsIgnoreCase("settings") && !args[0].equalsIgnoreCase("public")
                && !args[0].equalsIgnoreCase("private") && !args[0].equalsIgnoreCase("limit")) {
            if (args[0].equalsIgnoreCase("info")) {
                if (args.length == 2) {
                    Player targetPlayer = Bukkit.getPlayer(args[1]);
                    if (targetPlayer == null) {
                        this.plugin.sendMessage(player, "not-online");
                        return true;
                    }
                    if (Party.getParty(targetPlayer) == null) {
                        this.plugin.sendMessage(player, "does-not-have-party");
                        return true;
                    }
                    Party party = Party.getParty(targetPlayer);
                    if (party == null) {
                        this.plugin.sendMessage(player, "does-not-have-party");
                        return true;
                    }
                    String memberCount = Integer.toString(party.getMembersNames().size());
                    String owner = party.getOwner();
                    StringBuilder builder = new StringBuilder();
                    String separator = "";
                    for (String memberName : party.getMembersNames()) {
                        builder.append(separator).append(memberName);
                        separator = ", ";
                    }
                    for (String currentCommand :
                            this.plugin.getConfiguration().getStringList("party.info-command")) {
                        player.sendMessage(CommonUtil.translateColors(currentCommand)
                                .replace("<size>", memberCount).replace("<members>", builder.toString())
                                .replace("<leader>", owner).replace("<owner>", owner));
                    }
                    return true;
                }
                Party party = Party.getParty(player);
                if (party == null) {
                    this.plugin.sendMessage(player, "does-not-have-party");
                    return true;
                }
                if (party.getMembersNames() == null && party.getMembersNames().isEmpty()) {
                    return true;
                }
                String memberCount = Integer.toString(party.getMembersNames().size());
                String owner = party.getOwner();
                StringBuilder builder = new StringBuilder();
                String separator = "";
                for (String memberName : party.getMembersNames()) {
                    builder.append(separator).append(memberName);
                    separator = ", ";
                }
                for (String currentCommand : this.plugin.getConfiguration().getStringList("party.info-command")) {
                    player.sendMessage(CommonUtil.translateColors(currentCommand)
                            .replace("<size>", memberCount).replace("<members>", builder.toString())
                            .replace("<leader>", owner).replace("<owner>", owner));
                }
                return true;
            }
            if (args[0].equalsIgnoreCase("chat")) {
                if (Party.getParty(player) != null) {
                    if (player.hasMetadata("StrikePracticePartyChat")) {
                        player.removeMetadata("StrikePracticePartyChat", this.plugin);
                        this.plugin.sendMessage(player, "party-chat-leave");
                    } else {
                        player.setMetadata("StrikePracticePartyChat", new FixedMetadataValue(this.plugin, true));
                        this.plugin.sendMessage(player, "party-chat-join");
                    }
                }
            } else if (args[0].equalsIgnoreCase("invite") && args.length > 1) {
                Party party = Party.getParty(player);
                if (party != null && party.getOwner().equals(player.getName())) {
                    Player targetPlayer = Bukkit.getPlayer(args[1]);
                    if (targetPlayer != null) {
                        if (targetPlayer.getName().equals(player.getName())) {
                            return true;
                        }
                        if (party.getMembersNames().contains(targetPlayer.getName())) {
                            this.plugin.sendMessage(player, "alread-invited");
                        } else if (this.canInviteAgain(player)) {
                            this.plugin.sendMessage(player, "sent-invite");
                            this.handleInvite(targetPlayer, player, party);
                        } else {
                            this.plugin.sendMessage(player, "cooldown-message",
                                    MapUtil.mapOf("<time>", this.getInviteTime(player)));
                        }
                    }
                } else {
                    this.plugin.sendMessage(player, "not-own-party");
                }
            } else if (args[0].equalsIgnoreCase("promote") && args.length > 1) {
                Party party = Party.getParty(player);
                if (party != null && party.getOwner().equals(player.getName())) {
                    Player targetPlayer = Bukkit.getPlayer(args[1]);
                    if (targetPlayer != null) {
                        if (!party.getMembersNames().contains(targetPlayer.getName())) {
                            this.plugin.sendMessage(player, "not-in-your-party");
                            return true;
                        }
                        if (player.getName().equals(targetPlayer.getName())) {
                            return true;
                        }
                        party.setOwner(targetPlayer.getName());
                        for (String playerName : party.getMembersNames()) {
                            Player otherPlayer = Bukkit.getPlayer(playerName);
                            if (otherPlayer != null) {
                                this.plugin.sendMessage(otherPlayer, "party-promoted",
                                        MapUtil.mapOf("<player>", targetPlayer.getName()));
                            }
                        }
                        if (!AbstractFight.isInFight(targetPlayer)) {
                            this.plugin.practiceUtils.giveSpawnItems(targetPlayer);
                        }
                        if (AbstractFight.getCurrentFight(player) == null) {
                            this.plugin.practiceUtils.giveSpawnItems(player);
                        }
                    } else {
                        this.plugin.sendMessage(player, "not-online");
                    }
                } else {
                    this.plugin.sendMessage(player, "not-own-party");
                }
            }
        } else {
            Party party = Party.getParty(player);
            if (party == null) {
                return true;
            }
            if (!party.getOwner().equals(player.getName())) {
                this.plugin.sendMessage(player, "not-own-party");
                return true;
            }
            player.openInventory(party.getSettings().getSettingsMenu());
        }
        return false;
    }
}
