package ga.strikepractice.spectator;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.events.PlayerStartSpectatingEvent;
import ga.strikepractice.events.PlayerStopSpectatingEvent;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.botduel.BotDuel;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.fights.party.partyfights.PartyFFA;
import ga.strikepractice.fights.party.partyfights.PartySplit;
import ga.strikepractice.fights.party.partyfights.PartyVsBots;
import ga.strikepractice.fights.party.partyfights.PartyVsParty;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.hostedevents.brackets.BracketsCommand;
import ga.strikepractice.hostedevents.lms.LMSCommand;
import ga.strikepractice.hostedevents.sumo.SumoCommand;
import ga.strikepractice.matchrecorder.replay.ReplayFight;
import ga.strikepractice.party.Party;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.scoreboard.ScoreboardUpdater;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.LocationUtil;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.PlayerInventory;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.Teleporter;
import ga.strikepractice.utils.VersionUtil;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;
import java.util.function.Function;

public class SpectatorHandler {
    public static final String SPECTATOR_META = "StrikePracticeSpectator";

    private static final Function<Player, Boolean> isStaffPredicate =
            player -> PermissionsManager.hasPermission(player, Permission.STAFF);

    Map<UUID, Long> stayAwayAlertCooldowns = new HashMap<>();

    private final Map<UUID, Fight> spectatingFights = new HashMap<>();

    private boolean stayAwayEnabled;

    boolean hideOtherSpectators;

    private final StrikePractice plugin;
    private boolean enabled;
    private BukkitRunnable task;

    public SpectatorHandler(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public void startTask() {
        this.stayAwayEnabled = this.plugin.getConfiguration().getBoolean("spectator-stay-away");
        this.hideOtherSpectators = this.plugin.getConfiguration().getBoolean("hide-other-spectators");
        long spectatorTimerPeriod = this.plugin.getConfiguration().getLong("spectator-timer-period");
        if (spectatorTimerPeriod < 30L && StrikePractice.performanceMode) {
            spectatorTimerPeriod = 30L;
        }
        if (spectatorTimerPeriod < 1L) {
            spectatorTimerPeriod = 40L;
            Bukkit.getLogger().warning("Spectator task period was set to 40 because it was under 1 in the config!");
        }
        this.enabled = true;
        this.task = new BukkitRunnable() {
            int tickCounter = 0;

            public void run() {
                if (!SpectatorHandler.this.isEnabled()) {
                    return;
                }

                this.tickCounter++;
                if (!StrikePractice.performanceMode || this.tickCounter == 10) {
                    this.tickCounter = 0;
                }
                for (final Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                    if (onlinePlayer.hasMetadata("StrikePracticeSpectator")) {
                        onlinePlayer.setHealth(onlinePlayer.getMaxHealth());
                        onlinePlayer.setFoodLevel(20);
                        onlinePlayer.setFireTicks(0);
                        for (Player currentOnlinePlayer : Bukkit.getOnlinePlayers()) {
                            if ((AbstractFight.isInFight(currentOnlinePlayer)
                                    || PvPEvent.isInEvent(currentOnlinePlayer)
                                    && (!SpectatorHandler.this.isSpectator(currentOnlinePlayer)
                                    || SpectatorHandler.this.hideOtherSpectators)
                                    || SpectatorHandler.this.isSpectator(currentOnlinePlayer)
                                    && SpectatorHandler.this.hideOtherSpectators)
                                    && currentOnlinePlayer.canSee(onlinePlayer)) {
                                Scheduler.runSync(() -> currentOnlinePlayer.hidePlayer(onlinePlayer));
                            }
                        }
                        Fight fight = SpectatorHandler.this.getSpectatedFight(onlinePlayer);
                        if (fight != null && SpectatorHandler.this.plugin.getConfiguration()
                                .getBoolean("spectator-keep-inside-arena")) {
                            Arena arena = fight.getArena();
                            if (!LocationUtil.isInsideArena(arena, onlinePlayer)) {
                                Scheduler.runSync(() -> Teleporter.teleport(onlinePlayer, arena.getCenter()));
                            }
                        }
                        if (SpectatorHandler.this.stayAwayEnabled && (!StrikePractice.performanceMode
                                || this.tickCounter % 3 == 0)) {
                            for (Entity entity : onlinePlayer.getNearbyEntities(5.0, 5.0, 5.0)) {
                                if (entity instanceof Player) {
                                    final Player player = (Player) entity;
                                    if (onlinePlayer.canSee(player) && !onlinePlayer.getUniqueId()
                                        .equals(player.getUniqueId())
                                        && (AbstractFight.isInFight(player) || PvPEvent.isInEvent(player)
                                        && !SpectatorHandler.this.isSpectator(player))) {
                                        moveSpectatorAway(onlinePlayer, player);
                                    }
                                }
                            }
                        }
                    }
                }
            }

            private void moveSpectatorAway(Player onlinePlayer, Player player) {
                double x = onlinePlayer.getLocation().getX();
                double y = onlinePlayer.getLocation().getY();
                double z = onlinePlayer.getLocation().getZ();
                double nearbyX = player.getLocation().getX();
                double nearbyY = player.getLocation().getY();
                double nearbyZ = player.getLocation().getZ();
                double deltaX = x - nearbyX;
                double deltaY = y - nearbyY;
                double deltaZ = z - nearbyZ;
                final Vector vector = new Vector(deltaX, deltaY, deltaZ).normalize().multiply(1).setY(0.3);
                (new BukkitRunnable() {
                    public void run() {
                        applySeparation(onlinePlayer, vector, player);
                    }
                }).runTask(SpectatorHandler.this.plugin);
            }
        };
        if (StrikePractice.ASYNC_EVERYTHING && !VersionUtil.IS_13_PLUS) {
            this.task.runTaskTimerAsynchronously(this.plugin, 0L, spectatorTimerPeriod);
        } else {
            this.task.runTaskTimer(this.plugin, 0L, spectatorTimerPeriod);
        }
    }

    public static ItemStack createFightItem(Fight fight, Player player) {
        Object simpleName = fight.getClass().getSimpleName();
        if (fight instanceof BotDuel) {
            simpleName = "Bot 1vs1 (" + player.getName() + ")";
        } else if (fight instanceof Duel) {
            simpleName = "1vs1 (" + ((Duel) fight).getP1() + " vs " + ((Duel) fight).getP2() + ")";
        } else if (!(fight instanceof PartyVsParty)) {
            Party party = Party.getParty(player);
            if (party != null) {
                if (fight instanceof PartyFFA) {
                    simpleName = "Party FFA";
                } else if (fight instanceof PartySplit) {
                    simpleName = "Party Split";
                } else if (fight instanceof PartyVsBots) {
                    simpleName = "Party Vs Bots";
                }
                simpleName = simpleName + " (" + party.getOwner() + "'s party)";
            }
        } else if (fight instanceof PartyVsParty) {
            PartyVsParty partyVsParty = (PartyVsParty) fight;
            simpleName = "Party Vs Party (" + partyVsParty.getParty1().getOwner()
                    + "'s party vs " + partyVsParty.getParty2().getOwner() + "'s party)";
        }
        if (fight.getKit() != null && fight.getKit().getIcon() != null) {
            ItemStack icon = fight.getKit().getIcon().clone();
            ItemMeta meta = icon.getItemMeta();
            meta.setDisplayName(ChatColor.AQUA + String.valueOf(simpleName));
            meta.setLore(createFightLore(fight));
            icon.setItemMeta(meta);
            return icon;
        }
        ItemStack item = ItemStackUtil.createPlayerSkull((String) simpleName);
        SkullMeta skullMeta = (SkullMeta) item.getItemMeta();
        skullMeta.setDisplayName(ChatColor.AQUA + String.valueOf(simpleName));
        skullMeta.setLore(createFightLore(fight));
        item.setItemMeta(skullMeta);
        return item;
    }

    private static List<String> createFightLore(Fight fight) {
        StrikePractice plugin = StrikePractice.getInstance();
        String spectatorMenuKit =
                CommonUtil.translateColors(plugin.getConfiguration().getString("spectator-menu-kit"))
                .replace("<kit>", fight.getKit().getFancyName());
        String spectatorMenuArena =
                CommonUtil.translateColors(plugin.getConfiguration().getString("spectator-menu-arena"))
                .replace("<arena>", fight.getArena().getDisplayName());
        String duration = new SimpleDateFormat("mm:ss").format(new Date(fight.getDuration()));
        String spectatorMenuDuration = CommonUtil.translateColors(
                plugin.getConfiguration().getString("spectator-menu-duration")).replace("<duration>", duration);
        return Arrays.asList(spectatorMenuKit, spectatorMenuArena, spectatorMenuDuration);
    }

    public void addSpectator(Player player) {
        this.addSpectator(player, (Player) null);
    }

    public void addSpectator(Player spectator, Player target) {
        this.addSpectator(spectator, target == null ? null : AbstractFight.getCurrentFight(target));
    }

    public void addSpectator(Player player, Fight fight) {
        this.addSpectator(player, fight, true);
    }

    public void addSpectator(final Player player, Fight fight, final boolean giveTeleportItem) {
        if (SPDebugger.getDEBUG()) {
            SPDebugger.debug(player.getName() + " set as a spectator (fight: "
                    + (fight == null ? "null" : fight.getClass().getSimpleName() + " / " + fight + ")"));
        }
        PlayerStartSpectatingEvent event = new PlayerStartSpectatingEvent(player, fight);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }

        if (fight != null) {
            this.spectatingFights.put(player.getUniqueId(), fight);
            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                Fight currentFight = AbstractFight.getCurrentFight(onlinePlayer);
                if (currentFight == fight) {
                    player.showPlayer(onlinePlayer);
                }
            }
        } else {
            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                player.showPlayer(onlinePlayer);
            }
        }
        String spectatorGamemode = this.plugin.getConfiguration().getString("spectator-gamemode").toUpperCase();
        try {
            GameMode gameMode = GameMode.valueOf(spectatorGamemode);
            player.setGameMode(gameMode);
        } catch (IllegalArgumentException ignored) {
            SPDebugger.debug("Invalid game mode " + spectatorGamemode + " in config; defaulting to SURVIVAL");
        }
        (new BukkitRunnable() {
            public void run() {
                if (!(player != null && SpectatorHandler.this.isSpectator(player))) {
                    return;
                }

                PlayerInventory.clearInventoryOnly(player);
                if (player.isOnGround()) {
                    player.setVelocity(new Vector(0, 1, 0));
                }
                player.setAllowFlight(true);
                player.setFlying(true);
                player.setFireTicks(0);
                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                    if (!AbstractFight.isInFight(onlinePlayer) && (!PvPEvent.isInEvent(onlinePlayer)
                            || SpectatorHandler.this.isSpectator(onlinePlayer)
                            && !SpectatorHandler.this.hideOtherSpectators)
                            && (!SpectatorHandler.this.isSpectator(onlinePlayer)
                            || !SpectatorHandler.this.hideOtherSpectators)) {
                        onlinePlayer.showPlayer(player);
                        player.showPlayer(onlinePlayer);
                    } else {
                        onlinePlayer.hidePlayer(player);
                    }
                }
                if (giveTeleportItem) {
                    String spectatorTeleportItem = SpectatorHandler.this.plugin.getConfiguration()
                            .getString("spectator-teleport-item");
                    String materialName = spectatorTeleportItem.contains(":")
                            ? spectatorTeleportItem.split(":")[0] : spectatorTeleportItem;
                    String data = spectatorTeleportItem.contains(":") ? spectatorTeleportItem.split(":")[1] : null;
                    Material material = Material.getMaterial(materialName);
                    ItemStack item = new ItemStack(material == null ? Material.AIR : material);
                    if (data != null) {
                        try {
                            item.setDurability(Short.parseShort(data));
                        } catch (IllegalArgumentException ignored) {
                        }
                    }
                    if (ItemStackUtil.isValid(item)) {
                        ItemMeta meta = item.getItemMeta();
                        if (meta != null) {
                            meta.setDisplayName(CommonUtil.translateColors(SpectatorHandler.this
                                    .plugin.getConfiguration().getString("spectator-teleport-name")));
                            item.setItemMeta(meta);
                            PlayerInventory.runIfModEnabled(() -> player.getInventory().setItem(4, item));
                        }
                    }
                    if (!PvPEvent.isInEvent(player)) {
                        String spectatorLeaveItem = SpectatorHandler.this.plugin.getConfiguration()
                                .getString("spectator-leave-item");
                        String secondMaterialName = spectatorLeaveItem.contains(":")
                                ? spectatorLeaveItem.split(":")[0] : spectatorLeaveItem;
                        String secondData =
                                spectatorLeaveItem.contains(":") ? spectatorLeaveItem.split(":")[1] : null;
                        Material secondMaterial = Material.getMaterial(secondMaterialName);
                        ItemStack otherItem = new ItemStack(secondMaterial == null ? Material.AIR : secondMaterial);
                        if (secondData != null) {
                            try {
                                otherItem.setDurability(Short.parseShort(secondData));
                            } catch (IllegalArgumentException ignored) {
                            }
                        }
                        ItemMeta meta = otherItem.getItemMeta();
                        String spectatorLeaveName = SpectatorHandler.this.plugin.getConfiguration()
                                .getString("spectator-leave-name");
                        if (spectatorLeaveName != null && meta != null) {
                            meta.setDisplayName(CommonUtil.translateColors(spectatorLeaveName));
                            otherItem.setItemMeta(meta);
                        }
                        PlayerInventory.runIfModEnabled(() -> player.getInventory().setItem(8, otherItem));
                    }
                }
                player.updateInventory();
                ScoreboardUpdater.addUpdateNextTick(player.getUniqueId());
            }
        }).runTaskLater(this.plugin, 3L);
        this.plugin.clear(player, false, false);
        if (player.isOnGround()) {
            player.setVelocity(new Vector(0, 1, 0));
        }
        player.setAllowFlight(true);
        player.setFlying(true);
        player.setMetadata("StrikePracticeSpectator", new FixedMetadataValue(this.plugin, true));
        if (!StrikePractice.performanceMode) {
            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                if (!AbstractFight.isInFight(onlinePlayer) && (!PvPEvent.isInEvent(onlinePlayer)
                        || this.isSpectator(onlinePlayer) && !this.hideOtherSpectators)
                        && (!this.isSpectator(onlinePlayer) || !this.hideOtherSpectators)) {
                    onlinePlayer.showPlayer(player);
                    player.showPlayer(onlinePlayer);
                } else {
                    onlinePlayer.hidePlayer(player);
                }
            }
        }
        if (!this.canSpectate(player, fight)) {
            return;
        }

        boolean staff = isStaffPredicate.apply(player);
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (onlinePlayer != player && (!staff || isStaffPredicate.apply(onlinePlayer))) {
                Fight activeFight = AbstractFight.getCurrentFight(onlinePlayer);
                if (activeFight == null) {
                    activeFight = this.spectatingFights.get(onlinePlayer.getUniqueId());
                }
                String silentPrefix = staff ? "[SILENT]" : "";
                if (activeFight != null && activeFight == fight && !fight.hasEnded()) {
                    String message = silentPrefix + this.plugin.translateMessageLines(onlinePlayer,
                            "started-spectating", !staff, MapUtil.mapOf("<player>", player.getName()))[0];
                    if (!message.endsWith("false")) {
                        onlinePlayer.sendMessage(message);
                    }
                }
            }
        }
        if (staff) {
            player.sendMessage(ChatColor.GRAY + "Started spectating the fight silently.");
        }
    }

    private boolean canSpectate(Player player, Fight fight) {
        return AbstractFight.getCurrentFight(player) == fight ? false
                : fight != null && !fight.hasEnded() && !fight.getArena().isEventArena();
    }

    public boolean isSpectator(Player player) {
        return player.hasMetadata("StrikePracticeSpectator");
    }

    public Fight getSpectatedFight(Player player) {
        return this.spectatingFights.get(player.getUniqueId());
    }

    public List<UUID> getSpectating(Fight fight) {
        ArrayList<UUID> players = new ArrayList<>(2);
        for (Entry<UUID, Fight> entry : this.spectatingFights.entrySet()) {
            if (entry.getValue() == fight) {
                players.add(entry.getKey());
            }
        }
        return players;
    }

    public void removeSpectator(Player player, boolean resetPlayer) {
        if (SPDebugger.getDEBUG()) {
            SPDebugger.debug(player.getName() + " left as a spectator, debug: ");
            SPDebugger.stacktrace();
        }
        Fight fight = this.spectatingFights.getOrDefault(player.getUniqueId(), null);
        PlayerStopSpectatingEvent event = new PlayerStopSpectatingEvent(player, fight);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            SPDebugger.debug("PlayerStopSpectatingEvent cancelled");
        } else {
            if (player.getGameMode() != GameMode.SURVIVAL) {
                player.setGameMode(GameMode.SURVIVAL);
            }
            player.setAllowFlight(false);
            player.setFlying(false);
            player.removeMetadata("StrikePracticeSpectator", this.plugin);
            PlayerInventory.clearInventoryOnly(player);
            if (resetPlayer) {
                this.plugin.clear(player, true, true);
            }
            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                onlinePlayer.showPlayer(player);
            }
            ReplayFight.removeSpectator(player);
            player.updateInventory();
            this.spectatingFights.remove(player.getUniqueId());
            if (LMSCommand.lms != null) {
                LMSCommand.lms.spectators.remove(player.getUniqueId());
            }
            if (BracketsCommand.brackets != null) {
                BracketsCommand.brackets.spectators.remove(player.getUniqueId());
            }
            if (SumoCommand.sumo != null) {
                SumoCommand.sumo.spectators.remove(player.getUniqueId());
            }
            if (this.canSpectate(player, fight)) {
                boolean staff = isStaffPredicate.apply(player);
                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                    if (onlinePlayer != player && (!staff || isStaffPredicate.apply(onlinePlayer))) {
                        Fight activeFight = AbstractFight.getCurrentFight(onlinePlayer);
                        if (activeFight == null) {
                            activeFight = this.spectatingFights.get(onlinePlayer.getUniqueId());
                        }
                        String silentPrefix = staff ? "[SILENT]" : "";
                        if (activeFight != null && activeFight == fight && !fight.hasEnded()) {
                            String message = silentPrefix + this.plugin.translateMessageLines(onlinePlayer,
                                    "stopped-spectating", !staff, MapUtil.mapOf("<player>", player.getName()))[0];
                            if (!message.endsWith("false")) {
                                onlinePlayer.sendMessage(message);
                            }
                        }
                    }
                }
                if (staff) {
                    player.sendMessage(ChatColor.GRAY + "Stopped spectating the fight silently.");
                }
            }
            ScoreboardUpdater.addUpdateNextTick(player.getUniqueId());
        }
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public Map<UUID, Fight> getSpectatingMap() {
        return this.spectatingFights;
    }

    public void stop() {
        this.enabled = false;
        this.task.cancel();
    }

    public Inventory getSpecateMatchesInventory() {
        Inventory inventory = Bukkit.createInventory(null, 54,
                CommonUtil.translateColors(this.plugin.getConfiguration().getString("spectator-menu")));
        int index = 0;
        ArrayList<Fight> matches = new ArrayList<>();
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            Fight fight = AbstractFight.getCurrentFight(onlinePlayer);
            if (fight != null && matches.size() < 54 && !matches.contains(fight)) {
                matches.add(fight);
            }
        }
        matches.sort(Comparator.comparingLong(Fight::getDuration));
        for (Fight fight : (Iterable<Fight>) (matches)) {
            Player player = null;
            if (fight != null) {
                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                    Fight candidateFight = AbstractFight.getCurrentFight(onlinePlayer);
                    if (candidateFight != null && candidateFight == fight) {
                        player = onlinePlayer;
                    }
                }
                if (player != null) {
                    inventory.setItem(index, createFightItem(fight, player));
                    index++;
                }
            }
        }
        while (index < 54) {
            inventory.setItem(index, new ItemStack(Material.AIR));
            index++;
        }
        return inventory;
    }

    private void applySeparation(Player onlinePlayer, Vector vector, Player player) {
        try {
            onlinePlayer.setVelocity(vector);
        } catch (IllegalArgumentException illegalArgumentException) {
            if (SPDebugger.getTRACE()) {
                illegalArgumentException.printStackTrace();
            }
        }
        if (onlinePlayer.getWorld() == player.getWorld() && onlinePlayer.getLocation()
                .distanceSquared(player.getLocation()) < 9.0) {
            Teleporter.teleport(onlinePlayer, onlinePlayer.getLocation().add(0.0, 4.0, 0.0));
        }
        UUID playerId = onlinePlayer.getUniqueId();
        boolean previouslyAlerted = stayAwayAlertCooldowns.containsKey(playerId);
        if (previouslyAlerted && stayAwayAlertCooldowns.get(playerId) + 3000L >= System.currentTimeMillis()) {
            return;
        }
        stayAwayAlertCooldowns.put(playerId, System.currentTimeMillis());
        if (previouslyAlerted) {
            plugin.sendMessage(onlinePlayer, "stay-away-from-other-players");
        }
    }
}
