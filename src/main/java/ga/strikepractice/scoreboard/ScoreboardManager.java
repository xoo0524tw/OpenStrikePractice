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

    private final Map<PlaceholderMode, List<String>> scoreboardLines = new EnumMap<>(PlaceholderMode.class);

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
        team1Prefix = CommonUtil.translateColors(
                StrikePractice.getInstance().getConfiguration().getString("team1-prefix"));
        team2Prefix = CommonUtil.translateColors(
                StrikePractice.getInstance().getConfiguration().getString("team2-prefix"));
    }

    public ScoreboardManager(StrikePractice plugin) {
        this.plugin = plugin;
        instance = this;
        this.loadConfig();
        Bukkit.getPluginManager().registerEvents(this.listener = new ScoreboardListener(), plugin);
        (new BukkitRunnable() {
            public void run() {
                ScoreboardManager.this.updateAll();
            }
        }).runTaskLater(plugin, 10L);
    }

    private void loadConfig() {
        YamlConfiguration config = this.plugin.getFileManager().getScoreboardConfig();
        this.disabledWorlds.clear();
        config.getStringList("scoreboard.disabled-worlds")
                .forEach(name -> this.disabledWorlds.add(name.toLowerCase()));
        this.hasDisabledWorlds = !this.disabledWorlds.isEmpty();
        this.adminColor1 =
                CommonUtil.translateColors(this.plugin.getConfiguration().getString("admin-scoreboard-color1"));
        this.adminColor2 =
                CommonUtil.translateColors(this.plugin.getConfiguration().getString("admin-scoreboard-color2"));
        pearlOnlyInFight = config.getBoolean("scoreboard.enderpearl-cooldown-only-in-fight");
        this.scoreboardLines.clear();
        for (PlaceholderMode placeholderMode : PlaceholderMode.values()) {
            List<String> scoreboard = config.getStringList("scoreboard." + placeholderMode.toString());
            int count = 0;
            for (String line : (Iterable<String>) (scoreboard)) {
                String formattedLine = line;
                int maxLength = 46;
                for (String segment : formattedLine.split("<")) {
                    for (String currentSegment : segment.split(">")) {
                        if (!currentSegment.contains("[") && !currentSegment.contains("]")) {
                            for (formattedLine = formattedLine.replace("<" + currentSegment + ">", "true");
                            formattedLine.contains("[display=true]");
                            maxLength += 14) {
                                formattedLine = formattedLine.replace("[display=true]", "");
                            }
                            while (formattedLine.contains("[display=!true]")) {
                                formattedLine = formattedLine.replace("[display=!true]", "");
                                maxLength += 15;
                            }
                        }
                    }
                }
                for (String segment : formattedLine.split("%")) {
                    if (!segment.contains("[") && !segment.contains("]")) {
                        for (formattedLine = formattedLine.replace("%" + segment + "%", "true");
                        formattedLine.contains("[display=true]");
                        maxLength += 14) {
                            formattedLine = formattedLine.replace("[display=true]", "");
                        }
                        while (formattedLine.contains("[display=!true]")) {
                            formattedLine = formattedLine.replace("[display=!true]", "");
                            maxLength += 15;
                        }
                    }
                }
                StringBuilder builder = new StringBuilder(line);
                if (!line.trim().isEmpty()) {
                    builder.append(' ');
                }
                while (builder.length() <= maxLength) {
                    builder.append(ChatColor.values()[StrikePractice.random.nextInt(ChatColor.values().length)]
                            .toString());
                }
                line = builder.toString();
                scoreboard.set(count, formatLine(line));
                count++;
            }
            this.scoreboardLines.put(placeholderMode, scoreboard);
        }
        this.partyAddition.clear();
        for (String line : config.getStringList("scoreboard.party-addition")) {
            StringBuilder builder = new StringBuilder(line);
            if (!line.trim().isEmpty()) {
                builder.append(' ');
            }
            while (builder.length() <= 46) {
                builder.append(ChatColor.values()[StrikePractice.random.nextInt(ChatColor.values().length)]
                        .toString());
            }
            line = builder.toString();
            this.partyAddition.add(formatLine(line));
        }
        this.pearlAddition.clear();
        for (String line : config.getStringList("scoreboard.enderpearl-cooldown-addition")) {
            StringBuilder builder = new StringBuilder(line);
            if (!line.trim().isEmpty()) {
                builder.append(' ');
            }
            while (builder.length() <= 46) {
                builder.append(ChatColor.values()[StrikePractice.random.nextInt(ChatColor.values().length)]
                        .toString());
            }
            line = builder.toString();
            this.pearlAddition.add(formatLine(line));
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
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            this.removeScoreboard(onlinePlayer);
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

    public static void reload(StrikePractice plugin) {
        boolean scoreboardEnabled = plugin.getFileManager().getScoreboardConfig().getBoolean("scoreboard.enabled");
        if (!scoreboardEnabled) {
            if (instance != null) {
                instance.shutdown();
            }
        } else if (instance == null) {
            new ScoreboardManager(plugin);
        } else {
            instance.reloadConfig();
        }
    }

    public static String formatLine(String line) {
        for (int index = 0; index < line.length(); index++) {
            if (line.charAt(index) == '&' && index % 2 == 1 && line.charAt(index - 1) == ' ') {
                line = line.substring(0, index - 1) + line.substring(index, index + 2)
                        + " " + line.substring(index + 2);
            }
        }
        return CommonUtil.translateColors(line);
    }

    public static void addToTeam(String entry, String teamName, Collection<UUID> playerIds) {
        for (UUID playerId : playerIds) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null && !ScoreboardListener.tooEarly(player)) {
                Scoreboard scoreboard = player.getScoreboard();
                if (scoreboard != Bukkit.getScoreboardManager().getMainScoreboard()) {
                    Team team = scoreboard.getTeam(teamName);
                    if (team == null) {
                        team = scoreboard.registerNewTeam(teamName);
                    }
                    String prefix = team.getPrefix();
                    if (teamName.equals("team1") && !team1Prefix.equals(prefix)) {
                        team.setPrefix(team1Prefix);
                    } else if (teamName.equals("team2") && !team2Prefix.equals(prefix)) {
                        team.setPrefix(team2Prefix);
                    }
                    if (!team.hasEntry(entry)) {
                        team.addEntry(entry);
                    }
                }
            }
        }
    }

    public static void removeFromTeams(String entry) {
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            Scoreboard scoreboard = onlinePlayer.getScoreboard();
            if (scoreboard != Bukkit.getScoreboardManager().getMainScoreboard()
                    && !ScoreboardListener.tooEarly(onlinePlayer)) {
                Team team = scoreboard.getTeam("team1");
                Team secondTeam = scoreboard.getTeam("team2");
                if (team != null && team.getEntries().contains(entry)) {
                    team.removeEntry(entry);
                }
                if (secondTeam != null && secondTeam.getEntries().contains(entry)) {
                    secondTeam.removeEntry(entry);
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
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            this.updateBoard(onlinePlayer, PlaceholderMode.resolve(onlinePlayer));
        }
    }

    public PlaceholderMode updateScoreboard(Player player) {
        PlaceholderMode placeholderMode = null;
        try {
            if (ScoreboardUpdater.separateLobbyDelay) {
                placeholderMode = PlaceholderMode.resolve(player);
            }
            if (this.hasDisabledWorlds && this.boards.containsKey(player.getUniqueId())
                    && this.disabledWorlds.contains(player.getWorld().getName().toLowerCase())) {
                Scheduler.runSync(() -> this.removeScoreboard(player));
            } else {
                this.updateBoard(player, placeholderMode != null ? placeholderMode
                        : PlaceholderMode.resolve(player));
            }
        } catch (Exception failure) {
            failure.printStackTrace();
        }
        return placeholderMode;
    }

    public void removeScoreboard(Player player) {
        if (player == null) {
            return;
        }

        Board board = this.boards.get(player.getUniqueId());
        if (board != null) {
            board.removeAll();
            if (player.getScoreboard() == board.getScoreboard()) {
                player.setScoreboard(Bukkit.getScoreboardManager().getNewScoreboard());
            }
        }
        this.boards.remove(player.getUniqueId());
    }

    public void onTeleport(final PlayerTeleportEvent event) {
        if (!(this.hasDisabledWorlds && this.boards.containsKey(event.getPlayer().getUniqueId()))) {
            return;
        }

        World world = event.getTo().getWorld();
        if (!(world != null && world.getName() != null
                && this.disabledWorlds.contains(world.getName().toLowerCase()))) {
            return;
        }

        if (Bukkit.isPrimaryThread()) {
            this.removeScoreboard(event.getPlayer());
        } else {
            (new BukkitRunnable() {
                public void run() {
                    ScoreboardManager.this.removeScoreboard(event.getPlayer());
                }
            }).runTask(this.plugin);
        }
    }

    private void updateBoard(final Player player, PlaceholderMode placeholderMode) {
        try {
            if (ScoreboardListener.tooEarly(player)) {
                return;
            }
            Board board = this.boards.get(player.getUniqueId());
            if (PlayerSettings.getPlayerSettings(player).isScoreboardDisabled()) {
                if (board != null) {
                    board.removeAll();
                    this.boards.remove(player.getUniqueId());
                    Scheduler.runSync(() -> {
                        if (player.getScoreboard() != Bukkit.getScoreboardManager().getMainScoreboard()) {
                            player.setScoreboard(Bukkit.getScoreboardManager().getNewScoreboard());
                        }
                    });
                } else if (player.getScoreboard() == Bukkit.getScoreboardManager().getMainScoreboard()) {
                    Scheduler.runSync(() -> player.setScoreboard(Bukkit.getScoreboardManager().getNewScoreboard()));
                }
                return;
            }
            final Board activeBoard = board == null ? this.createBoard(player) : board;
            if (!activeBoard.initialized) {
                return;
            }
            activeBoard.addPlayer(player);
            final ArrayList<String> lines = new ArrayList<>(this.scoreboardLines.get(placeholderMode));
            if (Party.getParty(player) != null && placeholderMode == PlaceholderMode.DEFAULT) {
                activeBoard.party = true;
                lines.addAll(this.partyAddition);
            } else {
                activeBoard.party = false;
            }
            PearlListener pearlListener = this.plugin.getPearlListener();
            if (pearlListener != null && pearlListener.hasCooldown(player)
                    && (!pearlOnlyInFight || AbstractFight.isInFight(player))) {
                Long lastUse = pearlListener.getCooldown(player);
                if (lastUse != null) {
                    double cooldownMillis = PearlManager.getCooldown(player) * 1000.0;
                    double now = System.currentTimeMillis();
                    if (lastUse.longValue() + cooldownMillis > now) {
                        lines.addAll(this.pearlAddition);
                        activeBoard.enderpearl = true;
                    } else {
                        pearlListener.removeCooldown(player);
                        activeBoard.enderpearl = false;
                    }
                }
            } else if (activeBoard.enderpearl) {
                if (pearlListener != null) {
                    pearlListener.removeCooldown(player);
                }
                activeBoard.enderpearl = false;
            }
            if (!PlayerSettings.getPlayerSettings(player).isAdminScoreboard()) {
                activeBoard.adminScoreboard = false;
            } else {
                activeBoard.adminScoreboard = true;
                if (ReportHook.lastReport != null) {
                    lines.add(ChatColor.GOLD + "Last report: " + ChatColor.YELLOW + "<last_report>  ");
                }
                long lagMillis = SimpleLagMeter.getDelay() - 1000L;
                lines.add(this.adminColor1 + "Lag: " + this.adminColor2 + TPSUtil.get1MinTPSRounded(2)
                        + " tps (" + (lagMillis > 0L ? lagMillis : 0L) + " ms)  ");
                lines.add(this.adminColor1 + "Staff online:" + this.adminColor2 + " <online_staff>  ");
                lines.add(this.adminColor1 + "Players online:" + this.adminColor2 + " <players>/<max_players>  ");
                lines.add(this.adminColor1 + "Arenas:" + this.adminColor2 + " <free_arenas>/<arenas>  ");
                BattleKit lastMissingKit = this.plugin.getArenasManager().getLastMissingKit();
                if (lastMissingKit != null) {
                    lines.add(this.adminColor1 + "Needs arenas: " + this.adminColor2 + lastMissingKit.getName());
                }
                Fight fight = AbstractFight.getCurrentFight(player);
                if (fight != null) {
                    String name = fight.getArena().getName();
                    if (name.length() > 12) {
                        lines.add(this.adminColor1 + "Arena:");
                        lines.add(this.adminColor2 + name + "  ");
                    } else {
                        lines.add(this.adminColor1 + "Arena: " + this.adminColor2 + name + "  ");
                    }
                    lines.add(this.adminColor1 + "Kit: " + this.adminColor2 + fight.getKit().getName() + "  ");
                } else {
                    double threshold = 10000.0;
                    Arena arena = null;
                    Location location = player.getLocation();
                    for (Arena currentArena : this.plugin.getArenasManager().getArenas()) {
                        if (currentArena.getCorner1() != null && currentArena.getCorner2() != null
                                && LocationUtil.isInsideRegion(location, currentArena.getCorner1(),
                                currentArena.getCorner2())) {
                            String name = currentArena.getName();
                            if (name.length() > 12) {
                                lines.add(this.adminColor1 + "Arena:");
                                lines.add(this.adminColor2 + name + "  ");
                            } else {
                                lines.add(this.adminColor1 + "Arena:" + this.adminColor2 + name + "  ");
                            }
                        }
                        if (currentArena.getCenter() != null
                                && Objects.equals(currentArena.getCenter().getWorld(), location.getWorld())) {
                            double center = currentArena.getCenter().distanceSquared(location);
                            if (center < threshold) {
                                threshold = center;
                                arena = currentArena;
                            }
                        }
                    }
                    if (arena != null) {
                        lines.add(this.adminColor1 + "Arena:");
                        lines.add(this.adminColor2 + arena.getName() + " (" + (int) Math.sqrt(threshold)
                                + " blocks away)  ");
                    }
                }
                StaffModeHook.StaffPlugin staffPlugin = StaffModeHook.checkVanishState(player);
                if (staffPlugin != StaffModeHook.StaffPlugin.UNKNOWN) {
                    lines.add(this.adminColor1 + "Invisible: " + this.adminColor2
                            + (staffPlugin == StaffModeHook.StaffPlugin.VANISHED) + "  ");
                }
            }
            boolean placeholdersEnabled = activeBoard.getPlaceholderMode() != placeholderMode;
            activeBoard.setPlaceholderMode(placeholderMode);
            ListIterator<String> lineIterator = lines.listIterator();
            int modern = ScoreboardEntry.isModernScoreboard() ? 1024 : 48;
            while (lineIterator.hasNext()) {
                String line = lineIterator.next();
                line = this.plugin.getPlaceholders().replacePlaceholders(player, line, "", true);
                line = CommonUtil.translateColors(line);
                line = CommonUtil.stringDisplayFunc(line);
                if (line == null) {
                    lineIterator.remove();
                } else {
                    if (line.length() > modern) {
                        line = line.substring(0, modern);
                    }
                    if (!ScoreboardEntry.isModernScoreboard()) {
                        line = this.padLineLength(line);
                    }
                    if (line.length() % 2 != 0) {
                        line = line.substring(0, line.length() - 1);
                    }
                    lineIterator.set(line);
                }
            }
            if (activeBoard.lastSize != lines.size()) {
                placeholdersEnabled = true;
            }
            if (ScoreboardUpdater.syncSet) {
                final boolean modernFormatting = placeholdersEnabled;
                (new BukkitRunnable() {
                    public void run() {
                        if (player.isOnline()) {
                            ScoreboardManager.this.applyLines(activeBoard, lines, modernFormatting);
                        }
                    }
                }).runTask(this.plugin);
            } else {
                this.applyLines(activeBoard, lines, placeholdersEnabled);
            }
        } catch (Exception failure) {
            Bukkit.getLogger().warning("Failed to update scoreboard for " + player.getName());
            errorCount++;
            if (errorCount < 10) {
                failure.printStackTrace();
            }
        }
    }

    private String padLineLength(String line) {
        if (line.length() % 2 == 0) {
            return line;
        }
        int lastSpace = line.lastIndexOf(32);
        return lastSpace != -1 && (line.length() - lastSpace) % 2 != 0
                ? line.substring(0, lastSpace) + "  " + line.substring(lastSpace + 1) : line;
    }

    private void applyLines(Board board, List<String> lines, boolean legacyFormatting) {
        int lastSize = Math.min(lines.size(), 15);
        board.lastSize = lastSize;
        int count = 0;
        if (legacyFormatting && !VersionUtil.isOrOver(1, 13, 0)) {
            board.removeAll();
        }
        for (String line : lines) {
            board.setLine(lastSize - count, line);
            if (++count == 15) {
                break;
            }
        }
        if (!(lastSize < 15)) {
            return;
        }

        for (int index = lastSize + 1; index <= 15; index++) {
            ScoreboardEntry scoreboardEntry = board.getEntry(index);
            if (scoreboardEntry != null) {
                scoreboardEntry.remove();
            }
        }
    }

    private Board createBoard(Player player) {
        Board board = new Board(player, CommonUtil.translateColors(this.plugin.getFileManager()
                .getScoreboardConfig().getString("scoreboard.title")));
        this.boards.put(player.getUniqueId(), board);
        return board;
    }

    public Map<UUID, Board> getBoards() {
        return this.boards;
    }
}
