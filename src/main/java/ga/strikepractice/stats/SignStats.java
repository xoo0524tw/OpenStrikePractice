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

    public SignStats(StrikePractice var1) {
        this.plugin = var1;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCreateSign(SignChangeEvent var1) {
        String[] var2 = var1.getLines();
        if (var2.length != 0) {
            if (PermissionsManager.hasPermission(var1.getPlayer(), Permission.ADMIN)) {
                if (var2[0].toLowerCase().contains("[stats]")) {
                    var1.setLine(
                            0,
                            CommonUtil.translateColors(
                                    this.plugin.getConfiguration().getString("sign-stats.line-1")));
                    if (var2.length == 1) {
                        var1.setLine(
                                1,
                                CommonUtil.translateColors(
                                        this.plugin
                                                .getConfiguration()
                                                .getString("sign-stats.line-2")));
                        return;
                    }
                    if (var2[1].toLowerCase().contains("kills")) {
                        this.plugin
                                .getConfiguration()
                                .set(
                                        "sign-stats.locations.kills",
                                        new SerializableLocation(var1.getBlock().getLocation())
                                                .toString());
                        var1.setLine(
                                1,
                                CommonUtil.translateColors(
                                        this.plugin
                                                .getConfiguration()
                                                .getString("sign-stats.kills-line")));
                        this.plugin.saveConfig();
                        return;
                    }
                    if (var2[1].toLowerCase().contains("deaths")) {
                        this.plugin
                                .getConfiguration()
                                .set(
                                        "sign-stats.locations.deaths",
                                        new SerializableLocation(var1.getBlock().getLocation())
                                                .toString());
                        var1.setLine(
                                1,
                                CommonUtil.translateColors(
                                        this.plugin
                                                .getConfiguration()
                                                .getString("sign-stats.deaths-line")));
                        this.plugin.saveConfig();
                        return;
                    }
                    if (var2[1].toLowerCase().contains("lms")) {
                        this.plugin
                                .getConfiguration()
                                .set(
                                        "sign-stats.locations.lms",
                                        new SerializableLocation(var1.getBlock().getLocation())
                                                .toString());
                        var1.setLine(
                                1,
                                CommonUtil.translateColors(
                                        this.plugin
                                                .getConfiguration()
                                                .getString("sign-stats.lms-line")));
                        this.plugin.saveConfig();
                        return;
                    }
                    if (var2[1].toLowerCase().contains("party")) {
                        this.plugin
                                .getConfiguration()
                                .set(
                                        "sign-stats.locations.party-wins",
                                        new SerializableLocation(var1.getBlock().getLocation())
                                                .toString());
                        var1.setLine(
                                1,
                                CommonUtil.translateColors(
                                        this.plugin
                                                .getConfiguration()
                                                .getString("sign-stats.party-wins-line")));
                        this.plugin.saveConfig();
                        return;
                    }
                    if (var2[1].toLowerCase().contains("brackets")) {
                        this.plugin
                                .getConfiguration()
                                .set(
                                        "sign-stats.locations.brackets",
                                        new SerializableLocation(var1.getBlock().getLocation())
                                                .toString());
                        var1.setLine(
                                1,
                                CommonUtil.translateColors(
                                        this.plugin
                                                .getConfiguration()
                                                .getString("sign-stats.brackets-line")));
                        this.plugin.saveConfig();
                        return;
                    }
                    if (var2[1].toLowerCase().contains("global")) {
                        this.plugin
                                .getConfiguration()
                                .set(
                                        "sign-stats.locations.global-elo",
                                        new SerializableLocation(var1.getBlock().getLocation())
                                                .toString());
                        var1.setLine(
                                1,
                                CommonUtil.translateColors(
                                        this.plugin
                                                .getConfiguration()
                                                .getString("sign-stats.global-elo-line")));
                        this.plugin.saveConfig();
                        return;
                    }
                    if (var2.length > 2) {
                        if (var2[1].toLowerCase().contains("elo")) {
                            BattleKit var3 = BattleKit.getKit(ChatColor.stripColor(var2[2]));
                            if (var3 == null) {
                                var1.getPlayer().sendMessage(ChatColor.RED + "Kit not found.");
                            } else {
                                this.plugin
                                        .getConfiguration()
                                        .set(
                                                "sign-stats.locations.elo."
                                                        + ChatColor.stripColor(
                                                                var2[2].toLowerCase()),
                                                new SerializableLocation(
                                                                var1.getBlock().getLocation())
                                                        .toString());
                                var1.setLine(
                                        1,
                                        CommonUtil.translateColors(
                                                        this.plugin
                                                                .getConfiguration()
                                                                .getString("sign-stats.elo-line"))
                                                .replace("<kit>", var3.getFancyName()));
                                this.plugin.saveConfig();
                            }
                        }
                    } else {
                        var1.getPlayer()
                                .sendMessage(ChatColor.RED + "Line 3 must be the name of the kit!");
                    }
                }
            }
        }
    }

    @EventHandler
    public void onRightClick(PlayerInteractEvent var1) {
        if (var1.getAction() == Action.RIGHT_CLICK_BLOCK
                && var1.getClickedBlock().getState() instanceof Sign) {
            Sign var2 = (Sign) var1.getClickedBlock().getState();
            if (var2.getLine(0)
                    .equals(
                            CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("sign-stats.line-1")))) {
                Player var3 = var1.getPlayer();
                String[] var4 =
                        this.plugin.translateMessageLines(var3, "type-name", false, null)[0].split(
                                "/");
                SignGUI.open(
                        var3,
                        var4,
                        var2x -> {
                            if (var2x.length > 0 && var2x[0] != null) {
                                String var3x = var2x[0].replace(" ", "");
                                if (var3x != null && !var3x.equals("")) {
                                    Player var4x = Bukkit.getPlayer(var3x);
                                    if (var4x != null) {
                                        this.showStats(var3, var4x.getUniqueId(), var4x.getName());
                                    } else {
                                        this.showOfflineStats(var3, var2x[0]);
                                    }
                                }
                            }
                        });
            }
        }
    }

    private void showOfflineStats(Player var1, String var2) {
        Scheduler.runAsync(
                () -> {
                    OfflinePlayer var3 = Bukkit.getOfflinePlayer(var2);
                    if (!var3.hasPlayedBefore()) {
                        this.plugin.sendMessage(var1, "has-not-played");
                    } else {
                        UUID var4 = var3.getUniqueId();
                        Scheduler.runSync(() -> this.showStats(var1, var4, var3.getName()));
                    }
                });
    }

    private void showStats(Player var1, UUID var2, String var3) {
        this.plugin.sendMessage(var1, "showing-stats", MapUtil.mapOf("<player>", var3));
        if (this.plugin.getConfiguration().getString("sign-stats.locations.kills") != null) {
            Location var4 =
                    SerializableLocation.fromString(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("sign-stats.locations.kills"))
                            .toLocation();
            if (var4 != null
                    && (var4.getBlock().getType().equals(Material.SIGN)
                            || var4.getBlock().getType().equals(Material.SIGN_POST)
                            || var4.getBlock().getType().equals(Material.WALL_SIGN))) {
                int var5 = DefaultPlayerStats.getStats(var2).getKills();
                String[] var6 =
                        new String[] {
                            CommonUtil.translateColors(
                                    this.plugin.getConfiguration().getString("sign-stats.line-1")),
                            CommonUtil.translateColors(
                                            this.plugin
                                                    .getConfiguration()
                                                    .getString("sign-stats.player-line"))
                                    .replace("<player>", var3),
                            CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("sign-stats.kills-line")),
                            CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("sign-stats.value")
                                            .replace("<value>", var5 + ""))
                        };
                var1.sendSignChange(var4, var6);
            }
        }
        if (this.plugin.getConfiguration().getString("sign-stats.locations.deaths") != null) {
            Location var9 =
                    SerializableLocation.fromString(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("sign-stats.locations.deaths"))
                            .toLocation();
            if (var9 != null
                    && (var9.getBlock().getType().equals(Material.SIGN)
                            || var9.getBlock().getType().equals(Material.SIGN_POST)
                            || var9.getBlock().getType().equals(Material.WALL_SIGN))) {
                int var15 = DefaultPlayerStats.getStats(var2).getDeaths();
                String[] var21 =
                        new String[] {
                            CommonUtil.translateColors(
                                    this.plugin.getConfiguration().getString("sign-stats.line-1")),
                            CommonUtil.translateColors(
                                            this.plugin
                                                    .getConfiguration()
                                                    .getString("sign-stats.player-line"))
                                    .replace("<player>", var3),
                            CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("sign-stats.deaths-line")),
                            CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("sign-stats.value")
                                            .replace("<value>", var15 + ""))
                        };
                var1.sendSignChange(var9, var21);
            }
        }
        if (this.plugin.getConfiguration().getString("sign-stats.locations.brackets") != null) {
            Location var10 =
                    SerializableLocation.fromString(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("sign-stats.locations.brackets"))
                            .toLocation();
            if (var10 != null
                    && (var10.getBlock().getType().equals(Material.SIGN)
                            || var10.getBlock().getType().equals(Material.SIGN_POST)
                            || var10.getBlock().getType().equals(Material.WALL_SIGN))) {
                int var16 = DefaultPlayerStats.getStats(var2).getBracketsWins();
                String[] var22 =
                        new String[] {
                            CommonUtil.translateColors(
                                    this.plugin.getConfiguration().getString("sign-stats.line-1")),
                            CommonUtil.translateColors(
                                            this.plugin
                                                    .getConfiguration()
                                                    .getString("sign-stats.player-line"))
                                    .replace("<player>", var3),
                            CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("sign-stats.brackets-line")),
                            CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("sign-stats.value")
                                            .replace("<value>", var16 + ""))
                        };
                var1.sendSignChange(var10, var22);
            }
        }
        if (this.plugin.getConfiguration().getString("sign-stats.locations.lms") != null) {
            Location var11 =
                    SerializableLocation.fromString(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("sign-stats.locations.lms"))
                            .toLocation();
            if (var11 != null
                    && (var11.getBlock().getType().equals(Material.SIGN)
                            || var11.getBlock().getType().equals(Material.SIGN_POST)
                            || var11.getBlock().getType().equals(Material.WALL_SIGN))) {
                int var17 = DefaultPlayerStats.getStats(var2).getLMSWins();
                String[] var23 =
                        new String[] {
                            CommonUtil.translateColors(
                                    this.plugin.getConfiguration().getString("sign-stats.line-1")),
                            CommonUtil.translateColors(
                                            this.plugin
                                                    .getConfiguration()
                                                    .getString("sign-stats.player-line"))
                                    .replace("<player>", var3),
                            CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("sign-stats.lms-line")),
                            CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("sign-stats.value")
                                            .replace("<value>", var17 + ""))
                        };
                var1.sendSignChange(var11, var23);
            }
        }
        if (this.plugin.getConfiguration().getString("sign-stats.locations.party-wins") != null) {
            Location var12 =
                    SerializableLocation.fromString(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("sign-stats.locations.party-wins"))
                            .toLocation();
            if (var12 != null
                    && (var12.getBlock().getType().equals(Material.SIGN)
                            || var12.getBlock().getType().equals(Material.SIGN_POST)
                            || var12.getBlock().getType().equals(Material.WALL_SIGN))) {
                int var18 = DefaultPlayerStats.getStats(var2).getPartyVsPartyWins();
                String[] var24 =
                        new String[] {
                            CommonUtil.translateColors(
                                    this.plugin.getConfiguration().getString("sign-stats.line-1")),
                            CommonUtil.translateColors(
                                            this.plugin
                                                    .getConfiguration()
                                                    .getString("sign-stats.player-line"))
                                    .replace("<player>", var3),
                            CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("sign-stats.party-wins-line")),
                            CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("sign-stats.value")
                                            .replace("<value>", var18 + ""))
                        };
                var1.sendSignChange(var12, var24);
            }
        }
        if (this.plugin.getConfiguration().getString("sign-stats.locations.global-elo") != null) {
            Location var13 =
                    SerializableLocation.fromString(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("sign-stats.locations.global-elo"))
                            .toLocation();
            if (var13 != null
                    && (var13.getBlock().getType().equals(Material.SIGN)
                            || var13.getBlock().getType().equals(Material.SIGN_POST)
                            || var13.getBlock().getType().equals(Material.WALL_SIGN))) {
                int var19 = DefaultPlayerStats.getStats(var2).getGlobalElo();
                String[] var25 =
                        new String[] {
                            CommonUtil.translateColors(
                                    this.plugin.getConfiguration().getString("sign-stats.line-1")),
                            CommonUtil.translateColors(
                                            this.plugin
                                                    .getConfiguration()
                                                    .getString("sign-stats.player-line"))
                                    .replace("<player>", var3),
                            CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("sign-stats.global-elo-line")),
                            CommonUtil.translateColors(
                                    this.plugin
                                            .getConfiguration()
                                            .getString("sign-stats.value")
                                            .replace("<value>", var19 + ""))
                        };
                var1.sendSignChange(var13, var25);
            }
        }
        for (BattleKit var20 : this.plugin.kits) {
            if (var20.isElo()
                    && this.plugin
                                    .getConfiguration()
                                    .getString(
                                            "sign-stats.locations.elo."
                                                    + var20.getName().toLowerCase())
                            != null) {
                Location var26 =
                        SerializableLocation.fromString(
                                        this.plugin
                                                .getConfiguration()
                                                .getString(
                                                        "sign-stats.locations.elo."
                                                                + var20.getName()))
                                .toLocation();
                if (var26 != null
                        && (var26.getBlock().getType().equals(Material.SIGN)
                                || var26.getBlock().getType().equals(Material.SIGN_POST)
                                || var26.getBlock().getType().equals(Material.WALL_SIGN))) {
                    int var7 = DefaultPlayerStats.getStats(var2).getElo(var20);
                    String[] var8 =
                            new String[] {
                                CommonUtil.translateColors(
                                        this.plugin
                                                .getConfiguration()
                                                .getString("sign-stats.line-1")),
                                CommonUtil.translateColors(
                                                this.plugin
                                                        .getConfiguration()
                                                        .getString("sign-stats.player-line"))
                                        .replace("<player>", var3),
                                CommonUtil.translateColors(
                                        this.plugin
                                                .getConfiguration()
                                                .getString("sign-stats.elo-line")
                                                .replace("<kit>", var20.getFancyName())),
                                CommonUtil.translateColors(
                                        this.plugin
                                                .getConfiguration()
                                                .getString("sign-stats.value")
                                                .replace("<value>", var7 + ""))
                            };
                    var1.sendSignChange(var26, var8);
                }
            }
        }
    }
}
