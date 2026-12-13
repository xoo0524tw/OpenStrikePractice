package ga.strikepractice.hostedevents.juggernaut;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.events.PvPEventEndEvent;
import ga.strikepractice.events.PvPEventStartEvent;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.party.Party;
import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.utils.Countdown;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.Teleporter;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class Juggernaut implements PvPEvent {
    private final StrikePractice plugin;
    private boolean hasStarted;
    private final BattleKit kit;
    public static final String JUGGERNAUT_META = "StrikePracticeJuggernaut";
    private final BattleKit juggernautKit;
    private final Location spawnLocation;
    private String juggernautName;
    private long startTime;
    private int totalPlayers;

    public Juggernaut(String juggernautName, BattleKit juggernautKit, BattleKit kit,
            Location spawnLocation, StrikePractice plugin) {
        this.plugin = plugin;
        this.juggernautKit = juggernautKit;
        this.kit = kit;
        this.juggernautName = juggernautName;
        this.spawnLocation = spawnLocation;
    }

    @Override
    public void start() {
        PvPEventStartEvent event = new PvPEventStartEvent(this);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }

        this.startTime = System.currentTimeMillis();
        this.setHasStarted(true);
        Player player = Bukkit.getPlayer(this.juggernautName);
        if (player == null) {
            this.onJuggernautQuit();
        } else {
            Teleporter.teleport(player, this.spawnLocation);
            this.juggernautKit.giveKit(player);
            if (StrikePractice.getInstance().getTagManager().isColoredTagsEnabled()) {
                List<UUID> participantUUIDs = this.getParticipantUUIDs();
                this.plugin.getTagManager().setTagForUUIDs(player, "team2", participantUUIDs);
                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                    if (participantUUIDs.contains(onlinePlayer.getUniqueId())) {
                        this.plugin.getTagManager().setTagForUUIDs(onlinePlayer, "team1", participantUUIDs);
                    }
                }
            }
            Countdown.startCountdownByNames(
                    Collections.singletonList(player.getName()), this.juggernautKit.isStickSpawn());
            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                this.plugin.sendMessage(onlinePlayer, "player-is-juggernaut",
                        MapUtil.mapOf("<player>", player.getName()));
            }
            for (String command : JuggernautCommand.juggernautRandom) {
                Player targetPlayer = Bukkit.getPlayer(command);
                if (targetPlayer != null && Party.getParty(targetPlayer) == null
                        && AbstractFight.getCurrentFight(targetPlayer) == null
                        && !PvPEvent.isInEvent(targetPlayer)) {
                    this.addPlayer(targetPlayer);
                }
            }
        }
    }

    private List<UUID> getParticipantUUIDs() {
        ArrayList<UUID> participantIds = new ArrayList<>();
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (onlinePlayer.hasMetadata("StrikePracticeJuggernaut")) {
                participantIds.add(onlinePlayer.getUniqueId());
            }
        }
        return participantIds;
    }

    private List<Player> getParticipants() {
        ArrayList<Player> participants = new ArrayList<>();
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (onlinePlayer.hasMetadata("StrikePracticeJuggernaut")) {
                participants.add(onlinePlayer);
            }
        }
        return participants;
    }

    @Override
    public void stop() {
        PvPEventEndEvent event = new PvPEventEndEvent(this, null);
        Bukkit.getPluginManager().callEvent(event);
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (onlinePlayer.hasMetadata("StrikePracticeJuggernaut")) {
                this.plugin.clear(onlinePlayer, true, true);
                onlinePlayer.removeMetadata("StrikePracticeJuggernaut", this.plugin);
            }
        }
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            this.plugin.sendMessage(onlinePlayer, "event-stopped");
        }
        if (this.juggernautName != null) {
            Player player = Bukkit.getPlayer(this.juggernautName);
            this.juggernautName = "";
            if (player != null) {
                this.plugin.clear(player, true, true);
                if (StrikePractice.getInstance().getTagManager().isColoredTagsEnabled()) {
                    this.plugin.getTagManager().removeFromTeams(player);
                }
            }
        }
        JuggernautCommand.open = false;
        JuggernautCommand.juggernaut = null;
    }

    public void addPlayer(Player player) {
        if (this.plugin.getSpectatorHandler().isSpectator(player)) {
            this.plugin.getSpectatorHandler().removeSpectator(player, false);
        }
        this.plugin.clear(player, false, true);
        Teleporter.teleport(player, this.spawnLocation);
        player.setMetadata("StrikePracticeJuggernaut", new FixedMetadataValue(this.plugin, true));
        Player targetPlayer = Bukkit.getPlayer(this.juggernautName);
        if (targetPlayer == null) {
            this.onJuggernautQuit();
        } else {
            if (StrikePractice.getInstance().getTagManager().isColoredTagsEnabled()) {
                this.plugin.getTagManager().setTagForUUIDs(targetPlayer, "team2", this.getParticipantUUIDs());
                for (Player currentPlayer : this.getParticipants()) {
                    this.plugin.getTagManager().setTagForUUIDs(currentPlayer, "team1", this.getParticipantUUIDs());
                }
            }
            Countdown.startCountdownByNames(Collections.singletonList(player.getName()), this.kit.isStickSpawn());
            this.kit.giveKit(player);
            if (this.getPlayersLeft() > this.totalPlayers) {
                this.totalPlayers = this.getPlayersLeft();
            }
        }
    }

    public void onJuggernautKilled(String playerName) {
        Player player = Bukkit.getPlayer(this.juggernautName);
        if (player != null) {
            this.plugin.clear(player, true, true);
            if (StrikePractice.getInstance().getTagManager().isColoredTagsEnabled()) {
                this.plugin.getTagManager().removeFromTeams(player);
            }
        }
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (onlinePlayer.hasMetadata("StrikePracticeJuggernaut")) {
                this.plugin.clear(onlinePlayer, true, true);
                onlinePlayer.removeMetadata("StrikePracticeJuggernaut", this.plugin);
            }
        }
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            this.plugin.sendMessage(onlinePlayer, "juggernaut-eliminated",
                    MapUtil.mapOf("<player>", this.juggernautName, "<killer>", playerName));
        }
        JuggernautCommand.juggernaut = null;
        this.juggernautName = null;
        this.stop();
        Player targetPlayer = Bukkit.getPlayer(playerName);
        if (targetPlayer == null) {
            return;
        }

        DefaultPlayerStats stats = DefaultPlayerStats.getStats(targetPlayer.getUniqueId());
        stats.setJuggernautWins(stats.getJuggernautWins() + 1);
    }

    public void onJuggernautQuit() {
        Player player = Bukkit.getPlayer(this.juggernautName);
        if (player != null) {
            this.plugin.clear(player, true, true);
            if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                this.plugin.getTagManager().removeFromTeams(player);
            }
        }
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (onlinePlayer.hasMetadata("StrikePracticeJuggernaut")) {
                this.plugin.clear(onlinePlayer, true, true);
                onlinePlayer.removeMetadata("StrikePracticeJuggernaut", this.plugin);
            }
        }
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            this.plugin.sendMessage(onlinePlayer, "juggernaut-eliminated-logging-out");
        }
        this.stop();
        JuggernautCommand.juggernaut = null;
        this.juggernautName = null;
    }

    @Override
    public BattleKit getKit() {
        return this.kit;
    }

    public BattleKit getJuggernautKit() {
        return this.juggernautKit;
    }

    @Override
    public boolean hasStarted() {
        return this.hasStarted;
    }

    @Override
    public long getStartTime() {
        return this.startTime;
    }

    @Override
    public int getPlayersLeft() {
        return this.getParticipants().size();
    }

    @Override
    public int getTotalPlayers() {
        return this.totalPlayers;
    }

    public void setHasStarted(boolean hasStarted) {
        this.hasStarted = hasStarted;
    }

    public String getJuggernautName() {
        return this.juggernautName;
    }

    @Override
    public PvPEvent.EventWinner getType() {
        return PvPEvent.EventWinner.JUGGERNAUT;
    }
}
