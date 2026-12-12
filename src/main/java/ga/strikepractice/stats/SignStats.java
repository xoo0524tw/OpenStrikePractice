package ga.strikepractice.stats;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.SerializableLocation;
import ga.strikepractice.utils.signgui.SignGUI;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Sign;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;

import java.util.UUID;

public class SignStats implements Listener {
    private final StrikePractice plugin;

    public SignStats(StrikePractice plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCreateSign(SignChangeEvent event) {
        String[] parts = event.getLines();
        if (parts.length == 0) {
            return;
        }

        if (!PermissionsManager.hasPermission(event.getPlayer(), Permission.ADMIN)) {
            return;
        }

        if (!parts[0].toLowerCase().contains("[stats]")) {
            return;
        }

        event.setLine(0, CommonUtil.translateColors(this.plugin.getConfiguration().getString("sign-stats.line-1")));
        if (parts.length == 1) {
            event.setLine(1,
                    CommonUtil.translateColors(this.plugin.getConfiguration().getString("sign-stats.line-2")));
            return;
        }
        if (parts[1].toLowerCase().contains("kills")) {
            this.plugin.getConfiguration().set("sign-stats.locations.kills",
                    new SerializableLocation(event.getBlock().getLocation()).toString());
            event.setLine(1,
                    CommonUtil.translateColors(this.plugin.getConfiguration().getString("sign-stats.kills-line")));
            this.plugin.saveConfig();
            return;
        }
        if (parts[1].toLowerCase().contains("deaths")) {
            this.plugin.getConfiguration().set("sign-stats.locations.deaths",
                    new SerializableLocation(event.getBlock().getLocation()).toString());
            event.setLine(1,
                    CommonUtil.translateColors(this.plugin.getConfiguration().getString("sign-stats.deaths-line")));
            this.plugin.saveConfig();
            return;
        }
        if (parts[1].toLowerCase().contains("lms")) {
            this.plugin.getConfiguration().set("sign-stats.locations.lms",
                    new SerializableLocation(event.getBlock().getLocation()).toString());
            event.setLine(1,
                    CommonUtil.translateColors(this.plugin.getConfiguration().getString("sign-stats.lms-line")));
            this.plugin.saveConfig();
            return;
        }
        if (parts[1].toLowerCase().contains("party")) {
            this.plugin.getConfiguration().set("sign-stats.locations.party-wins",
                    new SerializableLocation(event.getBlock().getLocation()).toString());
            event.setLine(1, CommonUtil.translateColors(this.plugin.getConfiguration()
                    .getString("sign-stats.party-wins-line")));
            this.plugin.saveConfig();
            return;
        }
        if (parts[1].toLowerCase().contains("brackets")) {
            this.plugin.getConfiguration().set("sign-stats.locations.brackets",
                    new SerializableLocation(event.getBlock().getLocation()).toString());
            event.setLine(1, CommonUtil.translateColors(
                    this.plugin.getConfiguration().getString("sign-stats.brackets-line")));
            this.plugin.saveConfig();
            return;
        }
        if (parts[1].toLowerCase().contains("global")) {
            this.plugin.getConfiguration().set("sign-stats.locations.global-elo",
                    new SerializableLocation(event.getBlock().getLocation()).toString());
            event.setLine(1, CommonUtil.translateColors(this.plugin.getConfiguration()
                    .getString("sign-stats.global-elo-line")));
            this.plugin.saveConfig();
            return;
        }
        if (parts.length > 2) {
            if (!parts[1].toLowerCase().contains("elo")) {
                return;
            }

            BattleKit kit = BattleKit.getKit(ChatColor.stripColor(parts[2]));
            if (kit == null) {
                event.getPlayer().sendMessage(ChatColor.RED + "Kit not found.");
            } else {
                this.plugin.getConfiguration().set("sign-stats.locations.elo."
                        + ChatColor.stripColor(parts[2].toLowerCase()),
                        new SerializableLocation(event.getBlock().getLocation()).toString());
                event.setLine(1, CommonUtil.translateColors(this.plugin.getConfiguration()
                        .getString("sign-stats.elo-line")).replace("<kit>", kit.getFancyName()));
                this.plugin.saveConfig();
            }
        } else {
            event.getPlayer().sendMessage(ChatColor.RED + "Line 3 must be the name of the kit!");
        }
    }

    @EventHandler
    public void onRightClick(PlayerInteractEvent event) {
        if (!(event.getAction() == Action.RIGHT_CLICK_BLOCK
                && event.getClickedBlock().getState() instanceof Sign)) {
            return;
        }

        Sign sign = (Sign) event.getClickedBlock().getState();
        if (!sign.getLine(0).equals(CommonUtil.translateColors(
                this.plugin.getConfiguration().getString("sign-stats.line-1")))) {
            return;
        }

        Player player = event.getPlayer();
        String[] parts = this.plugin.translateMessageLines(player, "type-name", false, null)[0].split("/");
        SignGUI.open(player, parts, candidateParts -> {
            if (candidateParts.length > 0 && candidateParts[0] != null) {
                String playerName = candidateParts[0].replace(" ", "");
                if (playerName != null && !playerName.equals("")) {
                    Player targetPlayer = Bukkit.getPlayer(playerName);
                    if (targetPlayer != null) {
                        this.showStats(player, targetPlayer.getUniqueId(), targetPlayer.getName());
                    } else {
                        this.showOfflineStats(player, candidateParts[0]);
                    }
                }
            }
        });
    }

    private void showOfflineStats(Player player, String playerName) {
        Scheduler.runAsync(() -> {
            OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(playerName);
            if (!offlinePlayer.hasPlayedBefore()) {
                this.plugin.sendMessage(player, "has-not-played");
            } else {
                UUID playerId = offlinePlayer.getUniqueId();
                Scheduler.runSync(() -> this.showStats(player, playerId, offlinePlayer.getName()));
            }
        });
    }

    private void showStats(Player player, UUID playerId, String playerName) {
        this.plugin.sendMessage(player, "showing-stats", MapUtil.mapOf("<player>", playerName));
        if (this.plugin.getConfiguration().getString("sign-stats.locations.kills") != null) {
            Location location = SerializableLocation.fromString(this.plugin.getConfiguration()
                    .getString("sign-stats.locations.kills")).toLocation();
            if (location != null && (location.getBlock().getType().equals(Material.SIGN)
                    || location.getBlock().getType().equals(Material.SIGN_POST)
                    || location.getBlock().getType().equals(Material.WALL_SIGN))) {
                int kills = DefaultPlayerStats.getStats(playerId).getKills();
                String[] parts = new String[] {
                    CommonUtil.translateColors(this.plugin.getConfiguration().getString("sign-stats.line-1")),
                            CommonUtil.translateColors(this.plugin.getConfiguration()
                            .getString("sign-stats.player-line")).replace("<player>", playerName),
                            CommonUtil.translateColors(this.plugin.getConfiguration()
                            .getString("sign-stats.kills-line")), CommonUtil.translateColors(this.plugin
                            .getConfiguration().getString("sign-stats.value").replace("<value>", kills + ""))
                };
                player.sendSignChange(location, parts);
            }
        }
        if (this.plugin.getConfiguration().getString("sign-stats.locations.deaths") != null) {
            Location location = SerializableLocation.fromString(this.plugin.getConfiguration()
                    .getString("sign-stats.locations.deaths")).toLocation();
            if (location != null && (location.getBlock().getType().equals(Material.SIGN)
                    || location.getBlock().getType().equals(Material.SIGN_POST)
                    || location.getBlock().getType().equals(Material.WALL_SIGN))) {
                int deaths = DefaultPlayerStats.getStats(playerId).getDeaths();
                String[] parts = new String[] {
                    CommonUtil.translateColors(this.plugin.getConfiguration().getString("sign-stats.line-1")),
                            CommonUtil.translateColors(this.plugin.getConfiguration()
                            .getString("sign-stats.player-line")).replace("<player>", playerName),
                            CommonUtil.translateColors(this.plugin.getConfiguration()
                            .getString("sign-stats.deaths-line")), CommonUtil.translateColors(this.plugin
                            .getConfiguration().getString("sign-stats.value").replace("<value>", deaths + ""))
                };
                player.sendSignChange(location, parts);
            }
        }
        if (this.plugin.getConfiguration().getString("sign-stats.locations.brackets") != null) {
            Location location = SerializableLocation.fromString(this.plugin.getConfiguration()
                    .getString("sign-stats.locations.brackets")).toLocation();
            if (location != null && (location.getBlock().getType().equals(Material.SIGN)
                    || location.getBlock().getType().equals(Material.SIGN_POST)
                    || location.getBlock().getType().equals(Material.WALL_SIGN))) {
                int bracketsWins = DefaultPlayerStats.getStats(playerId).getBracketsWins();
                String[] parts = new String[] {
                    CommonUtil.translateColors(this.plugin.getConfiguration().getString("sign-stats.line-1")),
                            CommonUtil.translateColors(this.plugin.getConfiguration()
                            .getString("sign-stats.player-line")).replace("<player>", playerName),
                            CommonUtil.translateColors(this.plugin.getConfiguration()
                            .getString("sign-stats.brackets-line")), CommonUtil.translateColors(this.plugin
                            .getConfiguration().getString("sign-stats.value").replace("<value>", bracketsWins + ""))
                };
                player.sendSignChange(location, parts);
            }
        }
        if (this.plugin.getConfiguration().getString("sign-stats.locations.lms") != null) {
            Location location = SerializableLocation.fromString(this.plugin.getConfiguration()
                    .getString("sign-stats.locations.lms")).toLocation();
            if (location != null && (location.getBlock().getType().equals(Material.SIGN)
                    || location.getBlock().getType().equals(Material.SIGN_POST)
                    || location.getBlock().getType().equals(Material.WALL_SIGN))) {
                int lmsWins = DefaultPlayerStats.getStats(playerId).getLMSWins();
                String[] parts = new String[] {
                    CommonUtil.translateColors(this.plugin.getConfiguration().getString("sign-stats.line-1")),
                            CommonUtil.translateColors(this.plugin.getConfiguration()
                            .getString("sign-stats.player-line")).replace("<player>", playerName),
                            CommonUtil.translateColors(this.plugin.getConfiguration()
                            .getString("sign-stats.lms-line")), CommonUtil.translateColors(this.plugin
                            .getConfiguration().getString("sign-stats.value").replace("<value>", lmsWins + ""))
                };
                player.sendSignChange(location, parts);
            }
        }
        if (this.plugin.getConfiguration().getString("sign-stats.locations.party-wins") != null) {
            Location location = SerializableLocation.fromString(this.plugin.getConfiguration()
                    .getString("sign-stats.locations.party-wins")).toLocation();
            if (location != null && (location.getBlock().getType().equals(Material.SIGN)
                    || location.getBlock().getType().equals(Material.SIGN_POST)
                    || location.getBlock().getType().equals(Material.WALL_SIGN))) {
                int partyVsPartyWins = DefaultPlayerStats.getStats(playerId).getPartyVsPartyWins();
                String[] parts = new String[] {
                    CommonUtil.translateColors(this.plugin.getConfiguration().getString("sign-stats.line-1")),
                            CommonUtil.translateColors(this.plugin.getConfiguration()
                            .getString("sign-stats.player-line")).replace("<player>", playerName),
                            CommonUtil.translateColors(this.plugin.getConfiguration()
                            .getString("sign-stats.party-wins-line")),
                            CommonUtil.translateColors(this.plugin.getConfiguration()
                            .getString("sign-stats.value").replace("<value>", partyVsPartyWins + ""))
                };
                player.sendSignChange(location, parts);
            }
        }
        if (this.plugin.getConfiguration().getString("sign-stats.locations.global-elo") != null) {
            Location location = SerializableLocation.fromString(this.plugin.getConfiguration()
                    .getString("sign-stats.locations.global-elo")).toLocation();
            if (location != null && (location.getBlock().getType().equals(Material.SIGN)
                    || location.getBlock().getType().equals(Material.SIGN_POST)
                    || location.getBlock().getType().equals(Material.WALL_SIGN))) {
                int globalElo = DefaultPlayerStats.getStats(playerId).getGlobalElo();
                String[] parts = new String[] {
                    CommonUtil.translateColors(this.plugin.getConfiguration().getString("sign-stats.line-1")),
                            CommonUtil.translateColors(this.plugin.getConfiguration()
                            .getString("sign-stats.player-line")).replace("<player>", playerName),
                            CommonUtil.translateColors(this.plugin.getConfiguration()
                            .getString("sign-stats.global-elo-line")), CommonUtil.translateColors(this.plugin
                            .getConfiguration().getString("sign-stats.value").replace("<value>", globalElo + ""))
                };
                player.sendSignChange(location, parts);
            }
        }
        for (BattleKit kit : this.plugin.kits) {
            if (kit.isElo() && this.plugin.getConfiguration()
                    .getString("sign-stats.locations.elo." + kit.getName().toLowerCase()) != null) {
                Location location = SerializableLocation.fromString(this.plugin.getConfiguration()
                        .getString("sign-stats.locations.elo." + kit.getName())).toLocation();
                if (location != null && (location.getBlock().getType().equals(Material.SIGN)
                        || location.getBlock().getType().equals(Material.SIGN_POST)
                        || location.getBlock().getType().equals(Material.WALL_SIGN))) {
                    int elo = DefaultPlayerStats.getStats(playerId).getElo(kit);
                    String[] parts = new String[] {
                        CommonUtil.translateColors(this.plugin.getConfiguration().getString("sign-stats.line-1")),
                                CommonUtil.translateColors(this.plugin.getConfiguration()
                                .getString("sign-stats.player-line")).replace("<player>", playerName),
                                CommonUtil.translateColors(this.plugin.getConfiguration()
                                .getString("sign-stats.elo-line").replace("<kit>", kit.getFancyName())),
                        CommonUtil.translateColors(this.plugin.getConfiguration()
                                .getString("sign-stats.value").replace("<value>", elo + ""))
                    };
                    player.sendSignChange(location, parts);
                }
            }
        }
    }
}
