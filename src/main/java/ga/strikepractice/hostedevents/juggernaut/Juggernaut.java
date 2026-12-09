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

    public Juggernaut(
            String var1, BattleKit var2, BattleKit var3, Location var4, StrikePractice var5) {
        this.plugin = var5;
        this.juggernautKit = var2;
        this.kit = var3;
        this.juggernautName = var1;
        this.spawnLocation = var4;
    }

    @Override
    public void start() {
        PvPEventStartEvent var1 = new PvPEventStartEvent(this);
        Bukkit.getPluginManager().callEvent(var1);
        if (!var1.isCancelled()) {
            this.startTime = System.currentTimeMillis();
            this.setHasStarted(true);
            Player var2 = Bukkit.getPlayer(this.juggernautName);
            if (var2 == null) {
                this.onJuggernautQuit();
            } else {
                Teleporter.teleport(var2, this.spawnLocation);
                this.juggernautKit.giveKit(var2);
                if (StrikePractice.getInstance().getTagManager().isColoredTagsEnabled()) {
                    List var3 = this.getParticipantUUIDs();
                    this.plugin.getTagManager().setTagForUUIDs(var2, "team2", var3);
                    for (Player var5 : Bukkit.getOnlinePlayers()) {
                        if (var3.contains(var5.getUniqueId())) {
                            this.plugin.getTagManager().setTagForUUIDs(var5, "team1", var3);
                        }
                    }
                }
                Countdown.startCountdownByNames(
                        Collections.singletonList(var2.getName()),
                        this.juggernautKit.isStickSpawn());
                for (Player var8 : Bukkit.getOnlinePlayers()) {
                    this.plugin.sendMessage(
                            var8,
                            "player-is-juggernaut",
                            MapUtil.mapOf("<player>", var2.getName()));
                }
                for (String var9 : JuggernautCommand.juggernautRandom) {
                    Player var10 = Bukkit.getPlayer(var9);
                    if (var10 != null
                            && Party.getParty(var10) == null
                            && AbstractFight.getCurrentFight(var10) == null
                            && !PvPEvent.isInEvent(var10)) {
                        this.addPlayer(var10);
                    }
                }
            }
        }
    }

    private List<UUID> getParticipantUUIDs() {
        ArrayList var1 = new ArrayList();
        for (Player var3 : Bukkit.getOnlinePlayers()) {
            if (var3.hasMetadata("StrikePracticeJuggernaut")) {
                var1.add(var3.getUniqueId());
            }
        }
        return var1;
    }

    private List<Player> getParticipants() {
        ArrayList var1 = new ArrayList();
        for (Player var3 : Bukkit.getOnlinePlayers()) {
            if (var3.hasMetadata("StrikePracticeJuggernaut")) {
                var1.add(var3);
            }
        }
        return var1;
    }

    @Override
    public void stop() {
        PvPEventEndEvent var1 = new PvPEventEndEvent(this, null);
        Bukkit.getPluginManager().callEvent(var1);
        for (Player var3 : Bukkit.getOnlinePlayers()) {
            if (var3.hasMetadata("StrikePracticeJuggernaut")) {
                this.plugin.clear(var3, true, true);
                var3.removeMetadata("StrikePracticeJuggernaut", this.plugin);
            }
        }
        for (Player var6 : Bukkit.getOnlinePlayers()) {
            this.plugin.sendMessage(var6, "event-stopped");
        }
        if (this.juggernautName != null) {
            Player var5 = Bukkit.getPlayer(this.juggernautName);
            this.juggernautName = "";
            if (var5 != null) {
                this.plugin.clear(var5, true, true);
                if (StrikePractice.getInstance().getTagManager().isColoredTagsEnabled()) {
                    this.plugin.getTagManager().removeFromTeams(var5);
                }
            }
        }
        JuggernautCommand.open = false;
        JuggernautCommand.juggernaut = null;
    }

    public void addPlayer(Player var1) {
        if (this.plugin.getSpectatorHandler().isSpectator(var1)) {
            this.plugin.getSpectatorHandler().removeSpectator(var1, false);
        }
        this.plugin.clear(var1, false, true);
        Teleporter.teleport(var1, this.spawnLocation);
        var1.setMetadata("StrikePracticeJuggernaut", new FixedMetadataValue(this.plugin, true));
        Player var2 = Bukkit.getPlayer(this.juggernautName);
        if (var2 == null) {
            this.onJuggernautQuit();
        } else {
            if (StrikePractice.getInstance().getTagManager().isColoredTagsEnabled()) {
                this.plugin
                        .getTagManager()
                        .setTagForUUIDs(var2, "team2", this.getParticipantUUIDs());
                for (Player var4 : this.getParticipants()) {
                    this.plugin
                            .getTagManager()
                            .setTagForUUIDs(var4, "team1", this.getParticipantUUIDs());
                }
            }
            Countdown.startCountdownByNames(
                    Collections.singletonList(var1.getName()), this.kit.isStickSpawn());
            this.kit.giveKit(var1);
            if (this.getPlayersLeft() > this.totalPlayers) {
                this.totalPlayers = this.getPlayersLeft();
            }
        }
    }

    public void onJuggernautKilled(String var1) {
        Player var2 = Bukkit.getPlayer(this.juggernautName);
        if (var2 != null) {
            this.plugin.clear(var2, true, true);
            if (StrikePractice.getInstance().getTagManager().isColoredTagsEnabled()) {
                this.plugin.getTagManager().removeFromTeams(var2);
            }
        }
        for (Player var4 : Bukkit.getOnlinePlayers()) {
            if (var4.hasMetadata("StrikePracticeJuggernaut")) {
                this.plugin.clear(var4, true, true);
                var4.removeMetadata("StrikePracticeJuggernaut", this.plugin);
            }
        }
        for (Player var7 : Bukkit.getOnlinePlayers()) {
            this.plugin.sendMessage(
                    var7,
                    "juggernaut-eliminated",
                    MapUtil.mapOf("<player>", this.juggernautName, "<killer>", var1));
        }
        JuggernautCommand.juggernaut = null;
        this.juggernautName = null;
        this.stop();
        Player var6 = Bukkit.getPlayer(var1);
        if (var6 != null) {
            DefaultPlayerStats var8 = DefaultPlayerStats.getStats(var6.getUniqueId());
            var8.setJuggernautWins(var8.getJuggernautWins() + 1);
        }
    }

    public void onJuggernautQuit() {
        Player var1 = Bukkit.getPlayer(this.juggernautName);
        if (var1 != null) {
            this.plugin.clear(var1, true, true);
            if (this.plugin.getTagManager().isColoredTagsEnabled()) {
                this.plugin.getTagManager().removeFromTeams(var1);
            }
        }
        for (Player var3 : Bukkit.getOnlinePlayers()) {
            if (var3.hasMetadata("StrikePracticeJuggernaut")) {
                this.plugin.clear(var3, true, true);
                var3.removeMetadata("StrikePracticeJuggernaut", this.plugin);
            }
        }
        for (Player var5 : Bukkit.getOnlinePlayers()) {
            this.plugin.sendMessage(var5, "juggernaut-eliminated-logging-out");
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

    public void setHasStarted(boolean var1) {
        this.hasStarted = var1;
    }

    public String getJuggernautName() {
        return this.juggernautName;
    }

    @Override
    public PvPEvent.EventWinner getType() {
        return PvPEvent.EventWinner.xV;
    }
}
