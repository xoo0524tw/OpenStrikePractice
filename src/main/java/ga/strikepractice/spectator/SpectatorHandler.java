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
            var0 -> PermissionsManager.hasPermission(var0, Permission.STAFF);

    Map<UUID, Long> stayAwayAlertCooldowns = new HashMap<>();

    private final Map<UUID, Fight> spectatingFights = new HashMap<>();

    private boolean stayAwayEnabled;

    boolean hideOtherSpectators;

    private final StrikePractice plugin;

    private boolean enabled;

    private BukkitRunnable task;

    public SpectatorHandler(StrikePractice var1) {
        this.plugin = var1;
    }

    public void startTask() {
        this.stayAwayEnabled = this.plugin.getConfiguration().getBoolean("spectator-stay-away");
        this.hideOtherSpectators =
                this.plugin.getConfiguration().getBoolean("hide-other-spectators");
        long var1 = this.plugin.getConfiguration().getLong("spectator-timer-period");
        if (var1 < 30L && StrikePractice.performanceMode) {
            var1 = 30L;
        }
        if (var1 < 1L) {
            var1 = 40L;
            Bukkit.getLogger()
                    .warning(
                            "Spectator task period was set to 40 because it was under 1 in the config!");
        }
        this.enabled = true;
        this.task =
                new BukkitRunnable() {

                    int tickCounter = 0;

                    public void run() {
                        if (SpectatorHandler.this.isEnabled()) {
                            this.tickCounter++;
                            if (!StrikePractice.performanceMode || this.tickCounter == 10) {
                                this.tickCounter = 0;
                            }
                            for (final Player var2 : Bukkit.getOnlinePlayers()) {
                                if (var2.hasMetadata("StrikePracticeSpectator")) {
                                    var2.setHealth(var2.getMaxHealth());
                                    var2.setFoodLevel(20);
                                    var2.setFireTicks(0);
                                    for (Player var4 : Bukkit.getOnlinePlayers()) {
                                        if ((AbstractFight.isInFight(var4)
                                                        || PvPEvent.isInEvent(var4)
                                                                && (!SpectatorHandler.this
                                                                                .isSpectator(var4)
                                                                        || SpectatorHandler.this
                                                                                .hideOtherSpectators)
                                                        || SpectatorHandler.this.isSpectator(var4)
                                                                && SpectatorHandler.this
                                                                        .hideOtherSpectators)
                                                && var4.canSee(var2)) {
                                            Scheduler.runSync(() -> var4.hidePlayer(var2));
                                        }
                                    }
                                    Fight var26 = SpectatorHandler.this.getSpectatedFight(var2);
                                    if (var26 != null
                                            && SpectatorHandler.this
                                                    .plugin
                                                    .getConfiguration()
                                                    .getBoolean("spectator-keep-inside-arena")) {
                                        Arena var27 = var26.getArena();
                                        if (!LocationUtil.isInsideArena(var27, var2)) {
                                            Scheduler.runSync(
                                                    () ->
                                                            Teleporter.teleport(
                                                                    var2, var27.getCenter()));
                                        }
                                    }
                                    if (SpectatorHandler.this.stayAwayEnabled
                                            && (!StrikePractice.performanceMode
                                                    || this.tickCounter % 3 == 0)) {
                                        for (Entity var5 : var2.getNearbyEntities(5.0, 5.0, 5.0)) {
                                            if (var5 instanceof Player) {
                                                final Player var6 = (Player) var5;
                                                if (var2.canSee(var6)
                                                        && !var2.getUniqueId()
                                                                .equals(var6.getUniqueId())
                                                        && (AbstractFight.isInFight(var6)
                                                                || PvPEvent.isInEvent(var6)
                                                                        && !SpectatorHandler.this
                                                                                .isSpectator(
                                                                                        var6))) {
                                                    double var7 = var2.getLocation().getX();
                                                    double var9 = var2.getLocation().getY();
                                                    double var11 = var2.getLocation().getZ();
                                                    double var13 = var6.getLocation().getX();
                                                    double var15 = var6.getLocation().getY();
                                                    double var17 = var6.getLocation().getZ();
                                                    double var19 = var7 - var13;
                                                    double var21 = var9 - var15;
                                                    double var23 = var11 - var17;
                                                    final Vector var25 =
                                                            new Vector(var19, var21, var23)
                                                                    .normalize()
                                                                    .multiply(1)
                                                                    .setY(0.3);
                                                    (new BukkitRunnable() {

                                                                public void run() {
                                                                    try {
                                                                        var2.setVelocity(var25);
                                                                    } catch (
                                                                            IllegalArgumentException
                                                                                    var2x) {
                                                                        if (SPDebugger.getTRACE()) {
                                                                            var2x.printStackTrace();
                                                                        }
                                                                    }
                                                                    if (var2.getWorld()
                                                                                    == var6
                                                                                            .getWorld()
                                                                            && var2.getLocation()
                                                                                            .distanceSquared(
                                                                                                    var6
                                                                                                            .getLocation())
                                                                                    < 9.0) {
                                                                        Teleporter.teleport(
                                                                                var2,
                                                                                var2.getLocation()
                                                                                        .add(
                                                                                                0.0,
                                                                                                4.0,
                                                                                                0.0));
                                                                    }
                                                                    UUID var1 = var2.getUniqueId();
                                                                    if (SpectatorHandler.this
                                                                            .stayAwayAlertCooldowns
                                                                            .containsKey(var1)) {
                                                                        if (SpectatorHandler.this
                                                                                                .stayAwayAlertCooldowns
                                                                                                .get(
                                                                                                        var1)
                                                                                        + 3000L
                                                                                < System
                                                                                        .currentTimeMillis()) {
                                                                            SpectatorHandler.this
                                                                                    .stayAwayAlertCooldowns
                                                                                    .put(
                                                                                            var1,
                                                                                            System
                                                                                                    .currentTimeMillis());
                                                                            SpectatorHandler.this
                                                                                    .plugin
                                                                                    .sendMessage(
                                                                                            var2,
                                                                                            "stay-away-from-other-players");
                                                                        }
                                                                    } else {
                                                                        SpectatorHandler.this
                                                                                .stayAwayAlertCooldowns
                                                                                .put(
                                                                                        var1,
                                                                                        System
                                                                                                .currentTimeMillis());
                                                                    }
                                                                }
                                                            })
                                                            .runTask(SpectatorHandler.this.plugin);
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                };
        if (StrikePractice.ASYNC_EVERYTHING && !VersionUtil.IS_13_PLUS) {
            this.task.runTaskTimerAsynchronously(this.plugin, 0L, var1);
        } else {
            this.task.runTaskTimer(this.plugin, 0L, var1);
        }
    }

    public static ItemStack createFightItem(Fight var0, Player var1) {
        Object var2 = var0.getClass().getSimpleName();
        if (var0 instanceof BotDuel) {
            var2 = "Bot 1vs1 (" + var1.getName() + ")";
        } else if (var0 instanceof Duel) {
            var2 = "1vs1 (" + ((Duel) var0).getP1() + " vs " + ((Duel) var0).getP2() + ")";
        } else if (!(var0 instanceof PartyVsParty)) {
            Party var3 = Party.getParty(var1);
            if (var3 != null) {
                if (var0 instanceof PartyFFA) {
                    var2 = "Party FFA";
                } else if (var0 instanceof PartySplit) {
                    var2 = "Party Split";
                } else if (var0 instanceof PartyVsBots) {
                    var2 = "Party Vs Bots";
                }
                var2 = var2 + " (" + var3.getOwner() + "'s party)";
            }
        } else if (var0 instanceof PartyVsParty) {
            PartyVsParty var5 = (PartyVsParty) var0;
            var2 =
                    "Party Vs Party ("
                            + var5.getParty1().getOwner()
                            + "'s party vs "
                            + var5.getParty2().getOwner()
                            + "'s party)";
        }
        if (var0.getKit() != null && var0.getKit().getIcon() != null) {
            ItemStack var7 = var0.getKit().getIcon().clone();
            ItemMeta var8 = var7.getItemMeta();
            var8.setDisplayName(ChatColor.AQUA + String.valueOf(var2));
            var8.setLore(createFightLore(var0));
            var7.setItemMeta(var8);
            return var7;
        } else {
            ItemStack var6 = ItemStackUtil.createPlayerSkull((String) var2);
            SkullMeta var4 = (SkullMeta) var6.getItemMeta();
            var4.setDisplayName(ChatColor.AQUA + String.valueOf(var2));
            var4.setLore(createFightLore(var0));
            var6.setItemMeta(var4);
            return var6;
        }
    }

    private static List<String> createFightLore(Fight var0) {
        StrikePractice var1 = StrikePractice.getInstance();
        String var2 =
                CommonUtil.translateColors(var1.getConfiguration().getString("spectator-menu-kit"))
                        .replace("<kit>", var0.getKit().getFancyName());
        String var3 =
                CommonUtil.translateColors(
                                var1.getConfiguration().getString("spectator-menu-arena"))
                        .replace("<arena>", var0.getArena().getDisplayName());
        String var4 = new SimpleDateFormat("mm:ss").format(new Date(var0.getDuration()));
        String var5 =
                CommonUtil.translateColors(
                                var1.getConfiguration().getString("spectator-menu-duration"))
                        .replace("<duration>", var4);
        return Arrays.asList(var2, var3, var5);
    }

    public void addSpectator(Player var1) {
        this.addSpectator(var1, (Player) null);
    }

    public void addSpectator(Player var1, Player var2) {
        this.addSpectator(var1, var2 == null ? null : AbstractFight.getCurrentFight(var2));
    }

    public void addSpectator(Player var1, Fight var2) {
        this.addSpectator(var1, var2, true);
    }

    public void addSpectator(final Player var1, Fight var2, final boolean var3) {
        if (SPDebugger.getDEBUG()) {
            SPDebugger.debug(
                    var1.getName()
                            + " set as a spectator (fight: "
                            + (var2 == null
                                    ? "null"
                                    : var2.getClass().getSimpleName() + " / " + var2 + ")"));
        }
        PlayerStartSpectatingEvent var4 = new PlayerStartSpectatingEvent(var1, var2);
        Bukkit.getPluginManager().callEvent(var4);
        if (!var4.isCancelled()) {
            if (var2 != null) {
                this.spectatingFights.put(var1.getUniqueId(), var2);
                for (Player var6 : Bukkit.getOnlinePlayers()) {
                    Fight var7 = AbstractFight.getCurrentFight(var6);
                    if (var7 == var2) {
                        var1.showPlayer(var6);
                    }
                }
            } else {
                for (Player var15 : Bukkit.getOnlinePlayers()) {
                    var1.showPlayer(var15);
                }
            }
            String var14 =
                    this.plugin.getConfiguration().getString("spectator-gamemode").toUpperCase();
            try {
                GameMode var16 = GameMode.valueOf(var14);
                var1.setGameMode(var16);
            } catch (IllegalArgumentException var12) {
                SPDebugger.debug(
                        "Invalid game mode " + var14 + " in config; defaulting to SURVIVAL");
            }
            (new BukkitRunnable() {

                        public void run() {
                            if (var1 != null && SpectatorHandler.this.isSpectator(var1)) {
                                PlayerInventory.clearInventoryOnly(var1);
                                if (var1.isOnGround()) {
                                    var1.setVelocity(new Vector(0, 1, 0));
                                }
                                var1.setAllowFlight(true);
                                var1.setFlying(true);
                                var1.setFireTicks(0);
                                for (Player var2x : Bukkit.getOnlinePlayers()) {
                                    if (!AbstractFight.isInFight(var2x)
                                            && (!PvPEvent.isInEvent(var2x)
                                                    || SpectatorHandler.this.isSpectator(var2x)
                                                            && !SpectatorHandler.this
                                                                    .hideOtherSpectators)
                                            && (!SpectatorHandler.this.isSpectator(var2x)
                                                    || !SpectatorHandler.this
                                                            .hideOtherSpectators)) {
                                        var2x.showPlayer(var1);
                                        var1.showPlayer(var2x);
                                    } else {
                                        var2x.hidePlayer(var1);
                                    }
                                }
                                if (var3) {
                                    String var15 =
                                            SpectatorHandler.this
                                                    .plugin
                                                    .getConfiguration()
                                                    .getString("spectator-teleport-item");
                                    String var16 =
                                            var15.contains(":") ? var15.split(":")[0] : var15;
                                    String var3x = var15.contains(":") ? var15.split(":")[1] : null;
                                    Material var4x = Material.getMaterial(var16);
                                    ItemStack var5 =
                                            new ItemStack(var4x == null ? Material.AIR : var4x);
                                    if (var3x != null) {
                                        try {
                                            var5.setDurability(Short.parseShort(var3x));
                                        } catch (IllegalArgumentException var14x) {
                                        }
                                    }
                                    if (ItemStackUtil.isValid(var5)) {
                                        ItemMeta var6 = var5.getItemMeta();
                                        if (var6 != null) {
                                            var6.setDisplayName(
                                                    CommonUtil.translateColors(
                                                            SpectatorHandler.this
                                                                    .plugin
                                                                    .getConfiguration()
                                                                    .getString(
                                                                            "spectator-teleport-name")));
                                            var5.setItemMeta(var6);
                                            PlayerInventory.runIfModEnabled(
                                                    () -> var1.getInventory().setItem(4, var5));
                                        }
                                    }
                                    if (!PvPEvent.isInEvent(var1)) {
                                        String var17 =
                                                SpectatorHandler.this
                                                        .plugin
                                                        .getConfiguration()
                                                        .getString("spectator-leave-item");
                                        String var7 =
                                                var17.contains(":") ? var17.split(":")[0] : var17;
                                        String var8 =
                                                var17.contains(":") ? var17.split(":")[1] : null;
                                        Material var9 = Material.getMaterial(var7);
                                        ItemStack var10 =
                                                new ItemStack(var9 == null ? Material.AIR : var9);
                                        if (var8 != null) {
                                            try {
                                                var10.setDurability(Short.parseShort(var8));
                                            } catch (IllegalArgumentException var13) {
                                            }
                                        }
                                        ItemMeta var11 = var10.getItemMeta();
                                        String var12 =
                                                SpectatorHandler.this
                                                        .plugin
                                                        .getConfiguration()
                                                        .getString("spectator-leave-name");
                                        if (var12 != null && var11 != null) {
                                            var11.setDisplayName(CommonUtil.translateColors(var12));
                                            var10.setItemMeta(var11);
                                        }
                                        PlayerInventory.runIfModEnabled(
                                                () -> var1.getInventory().setItem(8, var10));
                                    }
                                }
                                var1.updateInventory();
                                ScoreboardUpdater.addUpdateNextTick(var1.getUniqueId());
                            }
                        }
                    })
                    .runTaskLater(this.plugin, 3L);
            this.plugin.clear(var1, false, false);
            if (var1.isOnGround()) {
                var1.setVelocity(new Vector(0, 1, 0));
            }
            var1.setAllowFlight(true);
            var1.setFlying(true);
            var1.setMetadata("StrikePracticeSpectator", new FixedMetadataValue(this.plugin, true));
            if (!StrikePractice.performanceMode) {
                for (Player var19 : Bukkit.getOnlinePlayers()) {
                    if (!AbstractFight.isInFight(var19)
                            && (!PvPEvent.isInEvent(var19)
                                    || this.isSpectator(var19) && !this.hideOtherSpectators)
                            && (!this.isSpectator(var19) || !this.hideOtherSpectators)) {
                        var19.showPlayer(var1);
                        var1.showPlayer(var19);
                    } else {
                        var19.hidePlayer(var1);
                    }
                }
            }
            if (this.canSpectate(var1, var2)) {
                boolean var18 = isStaffPredicate.apply(var1);
                for (Player var8 : Bukkit.getOnlinePlayers()) {
                    if (var8 != var1 && (!var18 || isStaffPredicate.apply(var8))) {
                        Fight var9 = AbstractFight.getCurrentFight(var8);
                        if (var9 == null) {
                            var9 = this.spectatingFights.get(var8.getUniqueId());
                        }
                        String var10 = var18 ? "[SILENT]" : "";
                        if (var9 != null && var9 == var2 && !var2.hasEnded()) {
                            String var11 =
                                    var10
                                            + this.plugin
                                                    .translateMessageLines(
                                                            var8,
                                                            "started-spectating",
                                                            !var18,
                                                            MapUtil.mapOf(
                                                                    "<player>", var1.getName()))[0];
                            if (!var11.endsWith("false")) {
                                var8.sendMessage(var11);
                            }
                        }
                    }
                }
                if (var18) {
                    var1.sendMessage(ChatColor.GRAY + "Started spectating the fight silently.");
                }
            }
        }
    }

    private boolean canSpectate(Player var1, Fight var2) {
        return AbstractFight.getCurrentFight(var1) == var2
                ? false
                : var2 != null && !var2.hasEnded() && !var2.getArena().isEventArena();
    }

    public boolean isSpectator(Player var1) {
        return var1.hasMetadata("StrikePracticeSpectator");
    }

    public Fight getSpectatedFight(Player var1) {
        return this.spectatingFights.get(var1.getUniqueId());
    }

    public List<UUID> getSpectating(Fight var1) {
        ArrayList var2 = new ArrayList(2);
        for (Entry var4 : this.spectatingFights.entrySet()) {
            if (var4.getValue() == var1) {
                var2.add((UUID) var4.getKey());
            }
        }
        return var2;
    }

    public void removeSpectator(Player var1, boolean var2) {
        if (SPDebugger.getDEBUG()) {
            SPDebugger.debug(var1.getName() + " left as a spectator, debug: ");
            SPDebugger.stacktrace();
        }
        Fight var3 = this.spectatingFights.getOrDefault(var1.getUniqueId(), null);
        PlayerStopSpectatingEvent var4 = new PlayerStopSpectatingEvent(var1, var3);
        Bukkit.getPluginManager().callEvent(var4);
        if (var4.isCancelled()) {
            SPDebugger.debug("PlayerStopSpectatingEvent cancelled");
        } else {
            if (var1.getGameMode() != GameMode.SURVIVAL) {
                var1.setGameMode(GameMode.SURVIVAL);
            }
            var1.setAllowFlight(false);
            var1.setFlying(false);
            var1.removeMetadata("StrikePracticeSpectator", this.plugin);
            PlayerInventory.clearInventoryOnly(var1);
            if (var2) {
                this.plugin.clear(var1, true, true);
            }
            for (Player var6 : Bukkit.getOnlinePlayers()) {
                var6.showPlayer(var1);
            }
            ReplayFight.removeSpectator(var1);
            var1.updateInventory();
            this.spectatingFights.remove(var1.getUniqueId());
            if (LMSCommand.lms != null) {
                LMSCommand.lms.spectators.remove(var1.getUniqueId());
            }
            if (BracketsCommand.brackets != null) {
                BracketsCommand.brackets.spectators.remove(var1.getUniqueId());
            }
            if (SumoCommand.sumo != null) {
                SumoCommand.sumo.spectators.remove(var1.getUniqueId());
            }
            if (this.canSpectate(var1, var3)) {
                boolean var11 = isStaffPredicate.apply(var1);
                for (Player var7 : Bukkit.getOnlinePlayers()) {
                    if (var7 != var1 && (!var11 || isStaffPredicate.apply(var7))) {
                        Fight var8 = AbstractFight.getCurrentFight(var7);
                        if (var8 == null) {
                            var8 = this.spectatingFights.get(var7.getUniqueId());
                        }
                        String var9 = var11 ? "[SILENT]" : "";
                        if (var8 != null && var8 == var3 && !var3.hasEnded()) {
                            String var10 =
                                    var9
                                            + this.plugin
                                                    .translateMessageLines(
                                                            var7,
                                                            "stopped-spectating",
                                                            !var11,
                                                            MapUtil.mapOf(
                                                                    "<player>", var1.getName()))[0];
                            if (!var10.endsWith("false")) {
                                var7.sendMessage(var10);
                            }
                        }
                    }
                }
                if (var11) {
                    var1.sendMessage(ChatColor.GRAY + "Stopped spectating the fight silently.");
                }
            }
            ScoreboardUpdater.addUpdateNextTick(var1.getUniqueId());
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
        Inventory var1 =
                Bukkit.createInventory(
                        null,
                        54,
                        CommonUtil.translateColors(
                                this.plugin.getConfiguration().getString("spectator-menu")));
        int var2 = 0;
        ArrayList var3 = new ArrayList();
        for (Player var5 : Bukkit.getOnlinePlayers()) {
            Fight var6 = AbstractFight.getCurrentFight(var5);
            if (var6 != null && var3.size() < 54 && !var3.contains(var6)) {
                var3.add(var6);
            }
        }
        var3.sort(Comparator.comparingLong(Fight::getDuration));
        for (Fight var11 : (Iterable<Fight>) (var3)) {
            Player var12 = null;
            if (var11 != null) {
                for (Player var8 : Bukkit.getOnlinePlayers()) {
                    Fight var9 = AbstractFight.getCurrentFight(var8);
                    if (var9 != null && var9 == var11) {
                        var12 = var8;
                    }
                }
                if (var12 != null) {
                    var1.setItem(var2, createFightItem(var11, var12));
                    var2++;
                }
            }
        }
        while (var2 < 54) {
            var1.setItem(var2, new ItemStack(Material.AIR));
            var2++;
        }
        return var1;
    }
}
