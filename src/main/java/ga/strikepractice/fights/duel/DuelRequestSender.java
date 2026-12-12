package ga.strikepractice.fights.duel;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.DefaultArena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.BattleKitType;
import ga.strikepractice.battlekit.RandomKitHelper;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.arenaselector.ArenaSelector;
import ga.strikepractice.fights.requests.DuelRequest;
import ga.strikepractice.fights.requests.FightRequest;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.menu.impl.duel.DuelMenu;
import ga.strikepractice.party.Party;
import ga.strikepractice.playerkits.kiteditor.KitEditorManager;
import ga.strikepractice.playersettings.PlayerSettings;
import ga.strikepractice.preview.KitPreview;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.signgui.SignGUI;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.UUID;

public class DuelRequestSender implements CommandExecutor, Listener {
    private final StrikePractice plugin;
    public static final String cooldown = "StrikePracticeDuelCooldown";

    public DuelRequestSender(StrikePractice plugin) {
        this.plugin = plugin;
    }

    private boolean checkRequestCooldown(Player player) {
        long requestCooldown = this.plugin.getConfiguration().getLong("request-cooldown");
        if (player.hasMetadata("StrikePracticeDuelCooldown")) {
            MetadataValue metadataValue = this.plugin.getMetadata(player, "StrikePracticeDuelCooldown");
            if (metadataValue != null && metadataValue.value() != null
                    && metadataValue.asLong() + requestCooldown > System.currentTimeMillis()) {
                return false;
            }
        }
        player.setMetadata("StrikePracticeDuelCooldown",
                new FixedMetadataValue(this.plugin, System.currentTimeMillis()));
        return true;
    }

    private int getCooldownLeft(Player player) {
        long requestCooldown = this.plugin.getConfiguration().getLong("request-cooldown");
        if (player.hasMetadata("StrikePracticeDuelCooldown")) {
            MetadataValue metadataValue = this.plugin.getMetadata(player, "StrikePracticeDuelCooldown");
            if (metadataValue != null && metadataValue.value() != null
                    && metadataValue.asLong() + requestCooldown > System.currentTimeMillis()) {
                return (int) ((metadataValue.asLong() + requestCooldown - System.currentTimeMillis()) / 1000L);
            }
        }
        return 0;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }

        if (event.getClickedInventory() == null) {
            return;
        }

        Player whoClicked = (Player) event.getWhoClicked();
        if (event.getView().getTitle().equals(CommonUtil.translateColors(this.plugin.getConfiguration()
                .getString("duel-inventory-pending")))) {
            if (event.getClickedInventory() == null
                    || event.getClickedInventory().equals(whoClicked.getInventory())) {
                return;
            }
            if (ItemStackUtil.isValid(event.getCurrentItem())) {
                event.setCancelled(true);
                if (event.getCurrentItem().getItemMeta().hasDisplayName()
                        && event.getSlot() != event.getInventory().getSize() - 1) {
                    String playerName = ChatColor.stripColor(event.getCurrentItem().getItemMeta().getDisplayName());
                    if (playerName.length() > 0) {
                        if (whoClicked.getName().equals(playerName)) {
                            return;
                        }
                        Player player = Bukkit.getPlayer(playerName);
                        if (player == null) {
                            this.plugin.sendMessage(whoClicked, "not-online");
                            return;
                        }
                        if (PvPEvent.isInEvent(player) || AbstractFight.isInFight(player)
                                || PvPEvent.isInEvent(whoClicked) || AbstractFight.isInFight(whoClicked)
                                || KitEditorManager.isEditing(whoClicked) || KitEditorManager.isEditing(player)) {
                            this.plugin.sendMessage(whoClicked, "can-not-duel-that-player");
                            return;
                        }
                        Collection<DuelRequest> duelRequestsForPlayer = FightRequest.getDuelRequestsForPlayer(whoClicked);
                        for (DuelRequest duelRequest : (Iterable<DuelRequest>) (duelRequestsForPlayer)) {
                            if (!duelRequest.hasExpired() && duelRequest.getDueled().equals(whoClicked.getName())) {
                                Duel duel = (Duel) duelRequest.getFight();
                                if (duel.getP1().equals(player.getName())
                                        && duel.getP2().equals(whoClicked.getName()) && duel.getKit() != null) {
                                    if (this.plugin.getSpectatorHandler().isSpectator(whoClicked)) {
                                        this.plugin.getSpectatorHandler().removeSpectator(whoClicked, false);
                                    }
                                    if (this.plugin.getSpectatorHandler().isSpectator(player)) {
                                        this.plugin.getSpectatorHandler().removeSpectator(player, false);
                                    }
                                    duel.handleStart();
                                    if (duel.canStart()) {
                                        duelRequestsForPlayer.remove(duelRequest);
                                        duel.start();
                                        return;
                                    }
                                    DefaultArena.sendNoArenasMessage(whoClicked);
                                    return;
                                }
                            }
                        }
                    }
                }
            }
        }
        if (event.getView().getTitle().equals(CommonUtil.translateColors(this.plugin.getConfiguration()
                .getString("duel-inventory-title")))) {
            if (event.getClickedInventory() != null
                    && event.getClickedInventory().equals(whoClicked.getInventory())) {
                return;
            }
            if (ItemStackUtil.isValid(event.getCurrentItem())) {
                event.setCancelled(true);
            }
            if (event.getSlot() == 10) {
                Inventory inventory = Bukkit.createInventory(null, 27, CommonUtil.translateColors(this.plugin
                        .getConfiguration().getString("duel-inventory-pending")));
                Collection<DuelRequest> requests = FightRequest.getDuelRequestsForPlayer(whoClicked);
                ArrayList<String> seenSlots = new ArrayList<>();
                for (DuelRequest duelRequest : (Iterable<DuelRequest>) (requests)) {
                    if (!duelRequest.hasExpired() && duelRequest.getDueled().equals(whoClicked.getName())
                            && !seenSlots.contains(duelRequest.getDueler())
                            && this.isAvailableForDuel(duelRequest.getPlayerDueled())) {
                        Duel duel = (Duel) duelRequest.getFight();
                        seenSlots.add(duelRequest.getDueler());
                        ItemStack item = ItemStackUtil.createPlayerSkull(ChatColor.GOLD + duelRequest.getDueler());
                        ArrayList<String> filteredRequests = new ArrayList<>();
                        filteredRequests.add(ChatColor.YELLOW + "Kit: " + duel.getKit());
                        inventory.addItem(new ItemStack[] {item});
                    }
                }
                inventory.setItem(inventory.getSize() - 1, KitPreview.createBackButton(whoClicked));
                whoClicked.openInventory(inventory);
            } else if (event.getSlot() == 13) {
                SignGUI.open(whoClicked, this.plugin.translateMessageLines(whoClicked, "type-name", false, null),
                        parts -> {
                    if (parts != null && parts.length > 0) {
                        String playerName = parts[0].replace(" ", "");
                        Player player = Bukkit.getPlayer(playerName);
                        if (player != null) {
                            if (whoClicked.getName().equals(player.getName())) {
                                whoClicked.sendMessage("You cannot duel yourself.");
                                return;
                            }
                            if (AbstractFight.isInFight(player)) {
                                this.plugin.sendMessage(whoClicked, "can-not-duel-that-player");
                            } else if (PlayerSettings.getPlayerSettings(player).isDuelRequestsDisabled()) {
                                this.plugin.sendMessage(whoClicked, "has-requests-disabled",
                                        MapUtil.mapOf("<player>", player.getName()));
                            } else {
                                Duel duel = new Duel(this.plugin, whoClicked, player);
                                this.plugin.practiceUtils.openKitSelector(whoClicked,
                                        new DuelArenaHolder(whoClicked, duel), BattleKitType.DUEL);
                            }
                        } else {
                            this.plugin.sendMessage(whoClicked, "not-online");
                        }
                    }
                });
            } else if (event.getSlot() == 16) {
                if (PlayerSettings.getPlayerSettings(whoClicked).isDuelRequestsDisabled()) {
                    PlayerSettings.getPlayerSettings(whoClicked).setDuelRequestsDisabled(false);
                    this.plugin.sendMessage(whoClicked, "duel-requests-on");
                } else {
                    PlayerSettings.getPlayerSettings(whoClicked).setDuelRequestsDisabled(true);
                    this.plugin.sendMessage(whoClicked, "duel-requests-off");
                }
                this.updateToggleItem(whoClicked, event.getInventory());
            }
        } else if (event.getInventory().getHolder() instanceof DuelArenaHolder
                && ((DuelArenaHolder) event.getInventory().getHolder()).getPlayerUuid()
                .equals(whoClicked.getUniqueId()) && event.getView().getTitle()
                .equals(CommonUtil.translateColors(this.plugin.getConfiguration().getString("inventory-title")))) {
            if (event.getClickedInventory().equals(whoClicked.getInventory())) {
                return;
            }
            if (!ItemStackUtil.isValid(event.getCurrentItem())) {
                return;
            }

            event.setCancelled(true);
            if (event.getCurrentItem().getItemMeta().hasDisplayName()
                    && event.getSlot() == event.getInventory().getSize() - 1
                    && this.plugin.getConfiguration().getBoolean("kit-editor-in-kit-selector")) {
                this.plugin.getPlayerKitsHandler().openKitEditor(whoClicked);
                return;
            }
            BattleKit kit = BattleKit.getKit(whoClicked, event.getCurrentItem(), false);
            BattleKit customKit = this.plugin.getPlayerKitsHandler().getPlayerKits(whoClicked).getCustomKit();
            if (customKit != null && event.getCurrentItem().equals(customKit.getIcon())) {
                kit = customKit;
            }
            if (kit == null) {
                whoClicked.sendMessage(ChatColor.RED
                        + "Error: invalid kit.. please try another kit and contact admins!");
                return;
            }
            if ((event.getClick() == ClickType.SHIFT_LEFT || event.getClick() == ClickType.SHIFT_RIGHT)
                    && this.plugin.getConfiguration().getBoolean("preview.shift-click-preview")) {
                KitPreview.openPreview(whoClicked, kit, this.plugin);
                return;
            }
            DuelArenaHolder duelArenaHolder = (DuelArenaHolder) event.getInventory().getHolder();
            Duel duel = duelArenaHolder.getDuel();
            BattleKit selectedKit =
                    RandomKitHelper.selectRandomKit(kit, false, BattleKitType.ANY, BattleKitType.DUEL);
            duel.setKit(selectedKit);
            this.openArenaSelector(whoClicked, duel);
        }
    }

    private void openArenaSelector(Player player, Duel duel) {
        ArenaSelector.open(player, duel.getKit(), arena -> {
            Player targetPlayer = Bukkit.getPlayer(duel.getP2());
            if (!duel.getP1().equals(player.getName()) && !duel.getP2().equals(player.getName())) {
                player.closeInventory();
            } else if (targetPlayer == null) {
                this.plugin.sendMessage(player, "not-online");
                player.closeInventory();
            } else if (Party.getParty(player) != null) {
                this.plugin.sendMessage(player, "can-not-do-while-in-party");
                player.closeInventory();
            } else if (Party.getParty(targetPlayer) != null) {
                this.plugin.sendMessage(player, "can-not-do-while-in-party-other-player");
                player.closeInventory();
            } else if (this.checkRequestCooldown(player)) {
                duel.setArena(arena);
                FightRequest.addDuelRequest(targetPlayer, new DuelRequest(player, targetPlayer, duel));
                sendDuelRequestMessages(player, targetPlayer, duel.getKit(), arena);
                player.closeInventory();
            } else {
                this.plugin.sendMessage(player, "cooldown-message",
                        MapUtil.mapOf("<time>", this.getCooldownLeft(player)));
            }
        });
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player) {
            Player player = (Player) sender;
            if ("dueltoggle".equalsIgnoreCase(label) || "strikepractice:dueltoggle".equalsIgnoreCase(label)) {
                this.toggleDuelRequests(player);
                return true;
            }
            if (PvPEvent.isInEvent(player) || AbstractFight.isInFight(player)) {
                this.plugin.sendMessage(player, "you-can-not-duel-now");
                return true;
            }
            if (Party.getParty(player) != null) {
                this.plugin.sendMessage(player, "can-not-do-while-in-party");
            } else if (args.length == 0) {
                if (this.plugin.getConfiguration().getBoolean("duel-inventory")) {
                    openDuelInventory(player, this.plugin);
                } else {
                    player.sendMessage(ChatColor.YELLOW
                            + "/duel <player> [rounds] || /duel accept <player> || /duel deny <player> || /duel toggle || /duel requests ");
                }
            } else if (args[0].equals("toggle")) {
                this.toggleDuelRequests(player);
            } else if (!args[0].equals("requests") && !args[0].equals("settings")) {
                if (args[0].equalsIgnoreCase("deny") && args.length >= 2) {
                    if (player.getName().equals(args[1])) {
                        return true;
                    }
                    Player targetPlayer = Bukkit.getPlayer(args[1]);
                    if (targetPlayer == null) {
                        this.plugin.sendMessage(player, "not-online");
                        return true;
                    }
                    Collection<DuelRequest> duelRequestsForPlayer = FightRequest.getDuelRequestsForPlayer(player);
                    for (DuelRequest duelRequest : (Iterable<DuelRequest>) (duelRequestsForPlayer)) {
                        if (!duelRequest.hasExpired() && duelRequest.getDueled().equals(player.getName())
                                && duelRequest.getDueler().equals(targetPlayer.getName())) {
                            duelRequestsForPlayer.remove(duelRequest);
                            this.plugin.sendMessage(player, "duel-request-denied.receiver",
                                    MapUtil.mapOf("<player>", targetPlayer.getName()));
                            this.plugin.sendMessage(targetPlayer, "duel-request-denied.sender",
                                    MapUtil.mapOf("<player>", player.getName()));
                            return true;
                        }
                    }
                    this.plugin.sendMessage(player, "has-not-dueled");
                    return true;
                }
                Player targetPlayer = Bukkit.getPlayer(args[0]);
                if (targetPlayer != null) {
                    if (player.getName().equals(targetPlayer.getName())) {
                        return true;
                    }
                    if (AbstractFight.isInFight(targetPlayer) || Party.getParty(targetPlayer) != null) {
                        this.plugin.sendMessage(player, "can-not-duel-that-player");
                    } else if (PlayerSettings.getPlayerSettings(targetPlayer).isDuelRequestsDisabled()) {
                        this.plugin.sendMessage(player, "has-requests-disabled",
                                MapUtil.mapOf("<player>", targetPlayer.getName()));
                    } else {
                        int rounds = 0;
                        try {
                            rounds = args.length > 1 ? Integer.parseInt(args[1]) : 0;
                        } catch (Exception ignored) {
                        }
                        int duelMaxRounds = this.plugin.getConfiguration().getInt("duel-max-rounds");
                        if (rounds <= duelMaxRounds && rounds >= 0) {
                            if (this.plugin.getConfiguration().getBoolean("modern-kit-guis")) {
                                new DuelMenu(player, targetPlayer, rounds).openAsync();
                                return true;
                            }
                            Duel duel = new Duel(this.plugin, player, targetPlayer);
                            duel.setBestOf(new BestOf(rounds));
                            if (args.length > 2) {
                                BattleKit kit = StrikePractice.getAPI().getKit(args[2]);
                                if (kit != null && !kit.isElo() && (kit.getKitTypes().contains(BattleKitType.DUEL)
                                        || kit.getKitTypes().contains(BattleKitType.ANY))) {
                                    BattleKit selectedKit = RandomKitHelper.selectRandomKit(kit,
                                        false, BattleKitType.DUEL, BattleKitType.ANY);
                                    duel.setKit(selectedKit);
                                    this.openArenaSelector(player, duel);
                                    return true;
                                }
                                player.sendMessage(ChatColor.RED + "Invalid kit!");
                            }
                            this.plugin.practiceUtils.openKitSelector(
                                    player, new DuelArenaHolder(player, duel), BattleKitType.DUEL);
                        } else {
                            player.sendMessage(ChatColor.YELLOW + "/duel <player> [rounds (1-"
                                    + duelMaxRounds + ")] [kit]");
                        }
                    }
                } else if (!args[0].equalsIgnoreCase("accept")) {
                    this.plugin.sendMessage(player, "not-online");
                }
            } else {
                openDuelInventory(player, this.plugin);
            }
            if (args.length >= 2 && args[0].equalsIgnoreCase("accept")) {
                if (player.getName().equals(args[1])) {
                    return true;
                }
                Player targetPlayer = Bukkit.getPlayer(args[1]);
                if (targetPlayer == null) {
                    this.plugin.sendMessage(player, "not-online");
                    return true;
                }
                if (Party.getParty(player) != null) {
                    this.plugin.sendMessage(player, "can-not-do-while-in-party");
                    player.closeInventory();
                    return true;
                }
                if (!this.isAvailableForDuel(targetPlayer)) {
                    this.plugin.sendMessage(player, "can-not-duel-that-player");
                    return true;
                }
                Collection<DuelRequest> duelRequestsForPlayer = FightRequest.getDuelRequestsForPlayer(player);
                for (DuelRequest duelRequest : (Iterable<DuelRequest>) (duelRequestsForPlayer)) {
                    if (!duelRequest.hasExpired() && duelRequest.getDueled().equals(player.getName())
                            && duelRequest.getDueler().equals(targetPlayer.getName())) {
                        Duel duel = (Duel) duelRequest.getFight();
                        if (this.plugin.getSpectatorHandler().isSpectator(player)) {
                            this.plugin.getSpectatorHandler().removeSpectator(player, false);
                        }
                        if (this.plugin.getSpectatorHandler().isSpectator(targetPlayer)) {
                            this.plugin.getSpectatorHandler().removeSpectator(targetPlayer, false);
                        }
                        duel.handleStart();
                        if (duel.getBestOf().getRounds() <= 1) {
                            duel.setBestOf(new BestOf(duel.getKit().getBestOf()));
                        }
                        if (duel.canStart()) {
                            duelRequestsForPlayer.remove(duelRequest);
                            duel.start();
                            return true;
                        }
                        DefaultArena.sendNoArenasMessage(player);
                        return true;
                    }
                }
                this.plugin.sendMessage(player, "has-not-dueled");
            }
        }
        return true;
    }

    private void toggleDuelRequests(Player player) {
        if (PlayerSettings.getPlayerSettings(player).isDuelRequestsDisabled()) {
            PlayerSettings.getPlayerSettings(player).setDuelRequestsDisabled(false);
            this.plugin.sendMessage(player, "duel-requests-on");
        } else {
            PlayerSettings.getPlayerSettings(player).setDuelRequestsDisabled(true);
            this.plugin.sendMessage(player, "duel-requests-off");
        }
    }

    private boolean isAvailableForDuel(Player player) {
        return !PvPEvent.isInEvent(player) && !AbstractFight.isInFight(player)
                && !KitEditorManager.isEditing(player);
    }

    public static void openDuelInventory(Player player, StrikePractice plugin) {
        Inventory inventory = Bukkit.createInventory(null, 27,
                CommonUtil.translateColors(plugin.getConfiguration().getString("duel-inventory-title")));
        inventory.setItem(10, ItemStackUtil.createItem(Material.BOOK,
                CommonUtil.translateColors(plugin.getConfiguration().getString("duel-inventory-pending"))));
        inventory.setItem(13, ItemStackUtil.createItem(Material.SIGN,
                CommonUtil.translateColors(plugin.getConfiguration().getString("duel-inventory-duel"))));
        if (PlayerSettings.getPlayerSettings(player).isDuelRequestsDisabled()) {
            inventory.setItem(16, ItemStackUtil.createItem(Material.REDSTONE_TORCH_ON, CommonUtil.translateColors(
                    plugin.getConfiguration().getString("duel-inventory-toggle-disabled"))));
        } else {
            inventory.setItem(16, ItemStackUtil.createItem(Material.TORCH, CommonUtil.translateColors(
                    plugin.getConfiguration().getString("duel-inventory-toggle-enabled"))));
        }
        inventory.setItem(inventory.getSize() - 1, KitPreview.createBackButton(player));
        player.openInventory(inventory);
    }

    private void updateToggleItem(Player player, Inventory inventory) {
        if (PlayerSettings.getPlayerSettings(player).isDuelRequestsDisabled()) {
            inventory.setItem(16, ItemStackUtil.createItem(Material.REDSTONE_TORCH_ON, CommonUtil.translateColors(
                    this.plugin.getConfiguration().getString("duel-inventory-toggle-disabled"))));
        } else {
            inventory.setItem(16, ItemStackUtil.createItem(Material.TORCH, CommonUtil.translateColors(this.plugin
                    .getConfiguration().getString("duel-inventory-toggle-enabled"))));
        }
    }

    public static boolean sendDuelRequestMessages(Player challenger, Player opponent, BattleKit kit, Arena arena) {
        if (!(challenger != null && opponent != null && kit != null)) {
            return false;
        }

        StrikePractice plugin = StrikePractice.getInstance();
        plugin.sendMessage(challenger, "request-sent", MapUtil.mapOf("<player>", challenger.getName(), "<target>",
                opponent.getName(), "<sender>", challenger.getName(), "<kit>", kit.getFancyName(), "<arena>",
                arena == null ? "random" : arena.getDisplayName(), "<combo>", kit.isCombo(),
                "<horse>", kit.isHorse(), "<bow>", kit.isOnlyBow()));
        BattleKit customKit = plugin.getPlayerKitsHandler().getPlayerKits(challenger).getCustomKit();
        if (customKit != null && customKit.getName().equals(kit.getName())) {
            UUID playerId = KitPreview.registerTempKit(customKit);
            plugin.sendMessage(opponent, "wants-duel-with-custom-kit", MapUtil.mapOf("<player>",
                    challenger.getName(), "<sender>", challenger.getName(),
                    "<target>", opponent.getName(), "<kit>", kit.getFancyName(), "<arena>",
                    arena == null ? "random" : arena.getDisplayName(), "<combo>", kit.isCombo(),
                    "<horse>", kit.isHorse(), "<bow>", kit.isOnlyBow(), "<inventoryid>", playerId));
        } else {
            plugin.sendMessage(opponent, "wants-duel", MapUtil.mapOf("<player>", challenger.getName(), "<sender>",
                    challenger.getName(), "<target>", opponent.getName(), "<kit>", kit.getFancyName(), "<arena>",
                    arena == null ? "random" : arena.getDisplayName(), "<combo>",
                    kit.isCombo(), "<horse>", kit.isHorse(), "<bow>", kit.isOnlyBow()));
        }
        int duelRounds = getDuelRounds(opponent, challenger, kit);
        if (duelRounds > 1) {
            plugin.sendMessage(opponent, "bestof-duel-request", MapUtil.mapOf("<rounds>", duelRounds));
            plugin.sendMessage(challenger, "bestof-duel-request", MapUtil.mapOf("<rounds>", duelRounds));
        }
        return true;
    }

    private static int getDuelRounds(Player challenger, Player opponent, BattleKit kit) {
        Duel duel = findPendingDuel(challenger, opponent);
        return duel != null && duel.getBestOf() != null ? duel.getBestOf().getRounds() : kit.getBestOf();
    }

    private static Duel findPendingDuel(Player challenger, Player opponent) {
        for (DuelRequest duelRequest : FightRequest.getDuelRequestsForPlayer(challenger)) {
            if (!duelRequest.hasExpired() && duelRequest.getDueled().equals(challenger.getName())) {
                Duel duel = (Duel) duelRequest.getFight();
                if (duel.getP1().equals(opponent.getName()) && duel.getP2().equals(challenger.getName())
                        && duel.getKit() != null) {
                    return duel;
                }
            }
        }
        return null;
    }
}
