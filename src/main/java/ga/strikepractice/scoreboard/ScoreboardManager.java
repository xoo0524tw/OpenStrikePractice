package ga.strikepractice.scoreboard;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.epearlcooldown.PearlListener;
import ga.strikepractice.epearlcooldown.PearlManager;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.misc.ReportHook;
import ga.strikepractice.misc.StaffModeHook;
import ga.strikepractice.party.Party;
import ga.strikepractice.placeholders.PlaceholderMode;
import ga.strikepractice.playersettings.PlayerSettings;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.LocationUtil;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.SimpleLagMeter;
import ga.strikepractice.utils.TPSUtil;
import ga.strikepractice.utils.VersionUtil;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class ScoreboardManager {

    private static boolean pearlOnlyInFight;

    private static int errorCount;

    private static ScoreboardManager instance;

    public static String team1Prefix;

    public static String team2Prefix;

    private final StrikePractice plugin;

    private final Map<PlaceholderMode, List<String>> scoreboardLines =
            new EnumMap<>(PlaceholderMode.class);

    private final List<String> partyAddition = new ArrayList<>();

    private final List<String> pearlAddition = new ArrayList<>();

    private final Map<UUID, Board> boards = new HashMap<>();

    private final List<String> disabledWorlds = new ArrayList<>();

    private boolean hasDisabledWorlds;

    private ScoreboardUpdater updater;

    private ScoreboardListener listener;

    private String adminColor1;

    private String adminColor2;

    public static void loadTeamPrefixes() {
        team1Prefix =
                CommonUtil.translateColors(
                        StrikePractice.getInstance().getConfiguration().getString("team1-prefix"));
        team2Prefix =
                CommonUtil.translateColors(
                        StrikePractice.getInstance().getConfiguration().getString("team2-prefix"));
    }

    public ScoreboardManager(StrikePractice var1) {
        this.plugin = var1;
        instance = this;
        this.loadConfig();
        Bukkit.getPluginManager().registerEvents(this.listener = new ScoreboardListener(), var1);
        (new BukkitRunnable() {

                    public void run() {
                        ScoreboardManager.this.updateAll();
                    }
                })
                .runTaskLater(var1, 10L);
    }

    private void loadConfig() {
        YamlConfiguration var1 = this.plugin.getFileManager().getScoreboardConfig();
        this.disabledWorlds.clear();
        var1.getStringList("scoreboard.disabled-worlds")
                .forEach(var1x -> this.disabledWorlds.add(var1x.toLowerCase()));
        this.hasDisabledWorlds = !this.disabledWorlds.isEmpty();
        this.adminColor1 =
                CommonUtil.translateColors(
                        this.plugin.getConfiguration().getString("admin-scoreboard-color1"));
        this.adminColor2 =
                CommonUtil.translateColors(
                        this.plugin.getConfiguration().getString("admin-scoreboard-color2"));
        pearlOnlyInFight = var1.getBoolean("scoreboard.enderpearl-cooldown-only-in-fight");
        this.scoreboardLines.clear();
        for (PlaceholderMode var5 : PlaceholderMode.values()) {
            List var6 = var1.getStringList("scoreboard." + var5.toString());
            int var7 = 0;
            for (String var9 : (Iterable<String>) (var6)) {
                String var10 = var9;
                int var11 = 46;
                for (String var15 : var10.split("<")) {
                    for (String var19 : var15.split(">")) {
                        if (!var19.contains("[") && !var19.contains("]")) {
                            for (var10 = var10.replace("<" + var19 + ">", "true");
                                    var10.contains("[display=true]");
                                    var11 += 14) {
                                var10 = var10.replace("[display=true]", "");
                            }
                            while (var10.contains("[display=!true]")) {
                                var10 = var10.replace("[display=!true]", "");
                                var11 += 15;
                            }
                        }
                    }
                }
                for (String var33 : var10.split("%")) {
                    if (!var33.contains("[") && !var33.contains("]")) {
                        for (var10 = var10.replace("%" + var33 + "%", "true");
                                var10.contains("[display=true]");
                                var11 += 14) {
                            var10 = var10.replace("[display=true]", "");
                        }
                        while (var10.contains("[display=!true]")) {
                            var10 = var10.replace("[display=!true]", "");
                            var11 += 15;
                        }
                    }
                }
                StringBuilder var30 = new StringBuilder(var9);
                if (!var9.trim().isEmpty()) {
                    var30.append(' ');
                }
                while (var30.length() <= var11) {
                    var30.append(
                            ChatColor.values()[
                                    StrikePractice.random.nextInt(ChatColor.values().length)]
                                    .toString());
                }
                var9 = var30.toString();
                var6.set(var7, formatLine(var9));
                var7++;
            }
            this.scoreboardLines.put(var5, var6);
        }
        this.partyAddition.clear();
        for (String var22 : var1.getStringList("scoreboard.party-addition")) {
            StringBuilder var26 = new StringBuilder(var22);
            if (!var22.trim().isEmpty()) {
                var26.append(' ');
            }
            while (var26.length() <= 46) {
                var26.append(
                        ChatColor.values()[StrikePractice.random.nextInt(ChatColor.values().length)]
                                .toString());
            }
            var22 = var26.toString();
            this.partyAddition.add(formatLine(var22));
        }
        this.pearlAddition.clear();
        for (String var24 : var1.getStringList("scoreboard.enderpearl-cooldown-addition")) {
            StringBuilder var27 = new StringBuilder(var24);
            if (!var24.trim().isEmpty()) {
                var27.append(' ');
            }
            while (var27.length() <= 46) {
                var27.append(
                        ChatColor.values()[StrikePractice.random.nextInt(ChatColor.values().length)]
                                .toString());
            }
            var24 = var27.toString();
            this.pearlAddition.add(formatLine(var24));
        }
        this.startUpdater();
    }

    private void startUpdater() {
        if (ScoreboardUpdater.task != null) {
            ScoreboardUpdater.task.cancel();
            ScoreboardUpdater.task = null;
        }
        if (this.updater != null) {
            this.updater.cancel();
        }
        this.updater = new ScoreboardUpdater(this.plugin);
    }

    public void reloadConfig() {
        this.loadConfig();
        this.updateAll();
        this.listener.reloadConfig();
    }

    public void shutdown() {
        for (Player var2 : Bukkit.getOnlinePlayers()) {
            this.removeScoreboard(var2);
        }
        if (this.updater != null) {
            this.updater.cancel();
        }
        if (ScoreboardUpdater.task != null) {
            ScoreboardUpdater.task.cancel();
            ScoreboardUpdater.task = null;
        }
        instance = null;
    }

    public static void reload(StrikePractice var0) {
        boolean var1 = var0.getFileManager().getScoreboardConfig().getBoolean("scoreboard.enabled");
        if (!var1) {
            if (instance != null) {
                instance.shutdown();
            }
        } else if (instance == null) {
            new ScoreboardManager(var0);
        } else {
            instance.reloadConfig();
        }
    }

    public static String formatLine(String var0) {
        for (int var1 = 0; var1 < var0.length(); var1++) {
            if (var0.charAt(var1) == '&' && var1 % 2 == 1 && var0.charAt(var1 - 1) == ' ') {
                var0 =
                        var0.substring(0, var1 - 1)
                                + var0.substring(var1, var1 + 2)
                                + " "
                                + var0.substring(var1 + 2);
            }
        }
        return CommonUtil.translateColors(var0);
    }

    public static void addToTeam(String var0, String var1, Collection<UUID> var2) {
        for (UUID var4 : var2) {
            Player var5 = Bukkit.getPlayer(var4);
            if (var5 != null && !ScoreboardListener.tooEarly(var5)) {
                Scoreboard var6 = var5.getScoreboard();
                if (var6 != Bukkit.getScoreboardManager().getMainScoreboard()) {
                    Team var7 = var6.getTeam(var1);
                    if (var7 == null) {
                        var7 = var6.registerNewTeam(var1);
                    }
                    String var8 = var7.getPrefix();
                    if (var1.equals("team1") && !team1Prefix.equals(var8)) {
                        var7.setPrefix(team1Prefix);
                    } else if (var1.equals("team2") && !team2Prefix.equals(var8)) {
                        var7.setPrefix(team2Prefix);
                    }
                    if (!var7.hasEntry(var0)) {
                        var7.addEntry(var0);
                    }
                }
            }
        }
    }

    public static void removeFromTeams(String var0) {
        for (Player var2 : Bukkit.getOnlinePlayers()) {
            Scoreboard var3 = var2.getScoreboard();
            if (var3 != Bukkit.getScoreboardManager().getMainScoreboard()
                    && !ScoreboardListener.tooEarly(var2)) {
                Team var4 = var3.getTeam("team1");
                Team var5 = var3.getTeam("team2");
                if (var4 != null && var4.getEntries().contains(var0)) {
                    var4.removeEntry(var0);
                }
                if (var5 != null && var5.getEntries().contains(var0)) {
                    var5.removeEntry(var0);
                }
            }
        }
    }

    public static ScoreboardManager getScoreboardManager() {
        return instance;
    }

    public static boolean isEnabled() {
        return instance != null;
    }

    private void updateAll() {
        for (Player var2 : Bukkit.getOnlinePlayers()) {
            this.updateBoard(var2, PlaceholderMode.resolve(var2));
        }
    }

    public PlaceholderMode updateScoreboard(Player var1) {
        PlaceholderMode var2 = null;
        try {
            if (ScoreboardUpdater.separateLobbyDelay) {
                var2 = PlaceholderMode.resolve(var1);
            }
            if (this.hasDisabledWorlds
                    && this.boards.containsKey(var1.getUniqueId())
                    && this.disabledWorlds.contains(var1.getWorld().getName().toLowerCase())) {
                Scheduler.runSync(() -> this.removeScoreboard(var1));
            } else {
                this.updateBoard(var1, var2 != null ? var2 : PlaceholderMode.resolve(var1));
            }
        } catch (Exception var4) {
            var4.printStackTrace();
        }
        return var2;
    }

    public void removeScoreboard(Player var1) {
        if (var1 != null) {
            Board var2 = this.boards.get(var1.getUniqueId());
            if (var2 != null) {
                var2.removeAll();
                if (var1.getScoreboard() == var2.getScoreboard()) {
                    var1.setScoreboard(Bukkit.getScoreboardManager().getNewScoreboard());
                }
            }
            this.boards.remove(var1.getUniqueId());
        }
    }

    public void onTeleport(final PlayerTeleportEvent var1) {
        if (this.hasDisabledWorlds && this.boards.containsKey(var1.getPlayer().getUniqueId())) {
            World var2 = var1.getTo().getWorld();
            if (var2 != null
                    && var2.getName() != null
                    && this.disabledWorlds.contains(var2.getName().toLowerCase())) {
                if (Bukkit.isPrimaryThread()) {
                    this.removeScoreboard(var1.getPlayer());
                } else {
                    (new BukkitRunnable() {

                                public void run() {
                                    ScoreboardManager.this.removeScoreboard(var1.getPlayer());
                                }
                            })
                            .runTask(this.plugin);
                }
            }
        }
    }

    private void updateBoard(final Player var1, PlaceholderMode var2) {
        try {
            if (ScoreboardListener.tooEarly(var1)) {
                return;
            }
            Board var3 = this.boards.get(var1.getUniqueId());
            if (PlayerSettings.getPlayerSettings(var1).isScoreboardDisabled()) {
                if (var3 != null) {
                    var3.removeAll();
                    this.boards.remove(var1.getUniqueId());
                    Scheduler.runSync(
                            () -> {
                                if (var1.getScoreboard()
                                        != Bukkit.getScoreboardManager().getMainScoreboard()) {
                                    var1.setScoreboard(
                                            Bukkit.getScoreboardManager().getNewScoreboard());
                                }
                            });
                } else if (var1.getScoreboard()
                        == Bukkit.getScoreboardManager().getMainScoreboard()) {
                    Scheduler.runSync(
                            () ->
                                    var1.setScoreboard(
                                            Bukkit.getScoreboardManager().getNewScoreboard()));
                }
                return;
            }
            final Board var4 = var3 == null ? this.createBoard(var1) : var3;
            if (!var4.initialized) {
                return;
            }
            var4.addPlayer(var1);
            final ArrayList var5 = new ArrayList<>(this.scoreboardLines.get(var2));
            if (Party.getParty(var1) != null && var2 == PlaceholderMode.DEFAULT) {
                var4.party = true;
                var5.addAll(this.partyAddition);
            } else {
                var4.party = false;
            }
            PearlListener var6 = this.plugin.getPearlListener();
            if (var6 != null
                    && var6.hasCooldown(var1)
                    && (!pearlOnlyInFight || AbstractFight.isInFight(var1))) {
                Long var7 = var6.getCooldown(var1);
                if (var7 != null) {
                    double var8 = PearlManager.getCooldown(var1) * 1000.0;
                    double var10 = System.currentTimeMillis();
                    if (var7.longValue() + var8 > var10) {
                        var5.addAll(this.pearlAddition);
                        var4.enderpearl = true;
                    } else {
                        var6.removeCooldown(var1);
                        var4.enderpearl = false;
                    }
                }
            } else if (var4.enderpearl) {
                if (var6 != null) {
                    var6.removeCooldown(var1);
                }
                var4.enderpearl = false;
            }
            if (!PlayerSettings.getPlayerSettings(var1).isAdminScoreboard()) {
                var4.adminScoreboard = false;
            } else {
                var4.adminScoreboard = true;
                if (ReportHook.lastReport != null) {
                    var5.add(
                            ChatColor.GOLD
                                    + "Last report: "
                                    + ChatColor.YELLOW
                                    + "<last_report>  ");
                }
                long var20 = SimpleLagMeter.getDelay() - 1000L;
                var5.add(
                        this.adminColor1
                                + "Lag: "
                                + this.adminColor2
                                + TPSUtil.get1MinTPSRounded(2)
                                + " tps ("
                                + (var20 > 0L ? var20 : 0L)
                                + " ms)  ");
                var5.add(
                        this.adminColor1
                                + "Staff online:"
                                + this.adminColor2
                                + " <online_staff>  ");
                var5.add(
                        this.adminColor1
                                + "Players online:"
                                + this.adminColor2
                                + " <players>/<max_players>  ");
                var5.add(
                        this.adminColor1
                                + "Arenas:"
                                + this.adminColor2
                                + " <free_arenas>/<arenas>  ");
                BattleKit var9 = this.plugin.getArenasManager().getLastMissingKit();
                if (var9 != null) {
                    var5.add(
                            this.adminColor1
                                    + "Needs arenas: "
                                    + this.adminColor2
                                    + var9.getName());
                }
                Fight var24 = AbstractFight.getCurrentFight(var1);
                if (var24 != null) {
                    String var11 = var24.getArena().getName();
                    if (var11.length() > 12) {
                        var5.add(this.adminColor1 + "Arena:");
                        var5.add(this.adminColor2 + var11 + "  ");
                    } else {
                        var5.add(this.adminColor1 + "Arena: " + this.adminColor2 + var11 + "  ");
                    }
                    var5.add(
                            this.adminColor1
                                    + "Kit: "
                                    + this.adminColor2
                                    + var24.getKit().getName()
                                    + "  ");
                } else {
                    double var30 = 10000.0;
                    Arena var13 = null;
                    Location var14 = var1.getLocation();
                    for (Arena var16 : this.plugin.getArenasManager().getArenas()) {
                        if (var16.getCorner1() != null
                                && var16.getCorner2() != null
                                && LocationUtil.isInsideRegion(
                                        var14, var16.getCorner1(), var16.getCorner2())) {
                            String var17 = var16.getName();
                            if (var17.length() > 12) {
                                var5.add(this.adminColor1 + "Arena:");
                                var5.add(this.adminColor2 + var17 + "  ");
                            } else {
                                var5.add(
                                        this.adminColor1
                                                + "Arena:"
                                                + this.adminColor2
                                                + var17
                                                + "  ");
                            }
                        }
                        if (var16.getCenter() != null
                                && Objects.equals(var16.getCenter().getWorld(), var14.getWorld())) {
                            double var32 = var16.getCenter().distanceSquared(var14);
                            if (var32 < var30) {
                                var30 = var32;
                                var13 = var16;
                            }
                        }
                    }
                    if (var13 != null) {
                        var5.add(this.adminColor1 + "Arena:");
                        var5.add(
                                this.adminColor2
                                        + var13.getName()
                                        + " ("
                                        + (int) Math.sqrt(var30)
                                        + " blocks away)  ");
                    }
                }
                StaffModeHook.StaffPlugin var31 = StaffModeHook.checkVanishState(var1);
                if (var31 != StaffModeHook.StaffPlugin.UNKNOWN) {
                    var5.add(
                            this.adminColor1
                                    + "Invisible: "
                                    + this.adminColor2
                                    + (var31 == StaffModeHook.StaffPlugin.VANISHED)
                                    + "  ");
                }
            }
            boolean var21 = var4.getPlaceholderMode() != var2;
            var4.setPlaceholderMode(var2);
            ListIterator var22 = var5.listIterator();
            int var23 = ScoreboardEntry.isModernScoreboard() ? 1024 : 48;
            while (var22.hasNext()) {
                String var25 = (String) var22.next();
                var25 = this.plugin.getPlaceholders().replacePlaceholders(var1, var25, "", true);
                var25 = CommonUtil.translateColors(var25);
                var25 = CommonUtil.stringDisplayFunc(var25);
                if (var25 == null) {
                    var22.remove();
                } else {
                    if (var25.length() > var23) {
                        var25 = var25.substring(0, var23);
                    }
                    if (!ScoreboardEntry.isModernScoreboard()) {
                        var25 = this.padLineLength(var25);
                    }
                    if (var25.length() % 2 != 0) {
                        var25 = var25.substring(0, var25.length() - 1);
                    }
                    var22.set(var25);
                }
            }
            if (var4.lastSize != var5.size()) {
                var21 = true;
            }
            if (ScoreboardUpdater.syncSet) {
                final boolean var29 = var21;
                (new BukkitRunnable() {

                            public void run() {
                                if (var1.isOnline()) {
                                    ScoreboardManager.this.applyLines(var4, var5, var29);
                                }
                            }
                        })
                        .runTask(this.plugin);
            } else {
                this.applyLines(var4, var5, var21);
            }
        } catch (Exception var19) {
            Bukkit.getLogger().warning("Failed to update scoreboard for " + var1.getName());
            errorCount++;
            if (errorCount < 10) {
                var19.printStackTrace();
            }
        }
    }

    private String padLineLength(String var1) {
        if (var1.length() % 2 == 0) {
            return var1;
        }
        int var2 = var1.lastIndexOf(32);
        return var2 != -1 && (var1.length() - var2) % 2 != 0
                ? var1.substring(0, var2) + "  " + var1.substring(var2 + 1)
                : var1;
    }

    private void applyLines(Board var1, List<String> var2, boolean var3) {
        int var4 = Math.min(var2.size(), 15);
        var1.lastSize = var4;
        int var5 = 0;
        if (var3 && !VersionUtil.isOrOver(1, 13, 0)) {
            var1.removeAll();
        }
        for (String var7 : var2) {
            var1.setLine(var4 - var5, var7);
            if (++var5 == 15) {
                break;
            }
        }
        if (var4 < 15) {
            for (int var8 = var4 + 1; var8 <= 15; var8++) {
                ScoreboardEntry var9 = var1.getEntry(var8);
                if (var9 != null) {
                    var9.remove();
                }
            }
        }
    }

    private Board createBoard(Player var1) {
        Board var2 =
                new Board(
                        var1,
                        CommonUtil.translateColors(
                                this.plugin
                                        .getFileManager()
                                        .getScoreboardConfig()
                                        .getString("scoreboard.title")));
        this.boards.put(var1.getUniqueId(), var2);
        return var2;
    }

    public Map<UUID, Board> getBoards() {
        return this.boards;
    }
}
