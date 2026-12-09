package ga.strikepractice.fights.party.partyfights.partyqueue;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.arena.DefaultArena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.BattleKitType;
import ga.strikepractice.battlekit.RandomKitHelper;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.party.partyfights.PartyVsParty;
import ga.strikepractice.fights.queue.QueueRunnable;
import ga.strikepractice.fights.queue.QueueRunner;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.party.Party;
import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.PlayerInventory;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.scheduler.BukkitRunnable;

@APIClass
public class PartyQueueRunnable implements QueueRunnable {

    public static final String RANKED_QUEUE = "StrikePractice2v2RankedQueue";

    private final StrikePractice plugin;

    private final int currentElo;

    private int range;

    private boolean anyone;

    private int counter;

    private final BattleKit kit;

    private final Party party;

    public PartyQueueRunnable(StrikePractice var1, Party var2, BattleKit var3) {
        this.party = var2;
        this.plugin = var1;
        this.kit = var3;
        int var4 = 0;
        for (Player var6 : var2.getPlayers()) {
            var4 += DefaultPlayerStats.getStats(var6.getUniqueId()).getElo(var3);
            var6.setMetadata("StrikePractice2v2RankedQueue", new FixedMetadataValue(var1, this));
        }
        var4 /= var2.getMembersNames().size();
        this.currentElo = var4;
        this.range = this.range + var1.getConfiguration().getInt("ranked.elo-range-increase");
    }

    @Override
    public void run() {
        this.counter++;
        if (this.counter >= this.plugin.getConfiguration().getInt("ranked.anyone-after")) {
            if (!this.anyone) {
                for (Player var2 : this.party.getPlayers()) {
                    this.plugin.sendMessage(var2, "ranked-anyone");
                }
            }
            this.anyone = true;
        } else {
            this.counter++;
            if (this.counter % this.plugin.getConfiguration().getInt("ranked.elo-range-time")
                    == 0) {
                this.range =
                        this.range
                                + this.plugin
                                        .getConfiguration()
                                        .getInt("ranked.elo-range-increase");
                for (Player var5 : this.party.getPlayers()) {
                    this.plugin.sendMessage(
                            var5,
                            "ranked-range",
                            MapUtil.mapOf(
                                    "<range1>",
                                    this.getFromRange(),
                                    "<range2>",
                                    this.getToRange()));
                }
            }
        }
        PartyQueueRunnable var4 = this.getOpponent();
        if (var4 != null) {
            QueueRunner.removeFromQueue(var4);
            QueueRunner.removeFromQueue(this);
        }
    }

    private PartyQueueRunnable getOpponent() {
        for (PartyQueueRunnable var2 : PartyQueueManager.rankedQueue.get(this.kit)) {
            if (!var2.equals(this)) {
                final Party var3 = var2.getParty();
                if (var3 != null && var2.getKit().equals(this.kit)) {
                    boolean var4 =
                            this.anyone
                                    || Math.abs(var2.getCurrentElo() - this.getCurrentElo())
                                            <= this.range;
                    boolean var5 =
                            var2.anyone
                                    || Math.abs(var2.getCurrentElo() - this.getCurrentElo())
                                            <= var2.range;
                    if (var4 && var5 && var2.isValidQueue() && this.isValidQueue()) {
                        for (Player var7 : this.party.getPlayers()) {
                            var7.removeMetadata("StrikePracticeWaiting2v2Queue", this.plugin);
                            PlayerInventory.closeInventorySafe(var7);
                        }
                        for (Player var9 : var3.getPlayers()) {
                            var9.removeMetadata("StrikePracticeWaiting2v2Queue", this.plugin);
                            PlayerInventory.closeInventorySafe(var9);
                        }
                        (new BukkitRunnable() {

                                    public void run() {
                                        BattleKit var1 =
                                                RandomKitHelper.selectRandomKit(
                                                        PartyQueueRunnable.this.kit,
                                                        true,
                                                        BattleKitType.PARTY_QUEUE,
                                                        BattleKitType.ANY);
                                        PartyVsParty var2x =
                                                new PartyVsParty(
                                                        PartyQueueRunnable.this.plugin,
                                                        PartyQueueRunnable.this.party,
                                                        var3,
                                                        var1);
                                        if (PartyQueueRunnable.this.party.getMembersNames().size()
                                                != 2) {
                                            for (Player var13 :
                                                    PartyQueueRunnable.this.party.getPlayers()) {
                                                var13.sendMessage(
                                                        ChatColor.RED
                                                                + "Your party must have 2 players.");
                                            }
                                            for (Player var14 : var3.getPlayers()) {
                                                var14.sendMessage(
                                                        ChatColor.RED
                                                                + "Fight cancelled, opposite party tried to abuse :(");
                                            }
                                        } else if (var3.getMembersNames().size() != 2) {
                                            for (Player var11 : var3.getPlayers()) {
                                                var11.sendMessage(
                                                        ChatColor.RED
                                                                + "Your party must have 2 players.");
                                            }
                                            for (Player var12 :
                                                    PartyQueueRunnable.this.party.getPlayers()) {
                                                var12.sendMessage(
                                                        ChatColor.RED
                                                                + "Fight cancelled, opposite party tried to abuse :(");
                                            }
                                        } else {
                                            if (var2x.canStart()) {
                                                var2x.setQueue(true);
                                                var2x.start();
                                            } else {
                                                for (Player var4x :
                                                        PartyQueueRunnable.this.party
                                                                .getPlayers()) {
                                                    DefaultArena.sendNoArenasMessage(var4x);
                                                    PartyQueueRunnable.this.plugin.practiceUtils
                                                            .giveSpawnItems(var4x);
                                                }
                                                for (Player var10 :
                                                        PartyQueueRunnable.this.party
                                                                .getPlayers()) {
                                                    DefaultArena.sendNoArenasMessage(var10);
                                                    PartyQueueRunnable.this.plugin.practiceUtils
                                                            .giveSpawnItems(var10);
                                                }
                                            }
                                        }
                                    }
                                })
                                .runTask(this.plugin);
                        return var2;
                    }
                }
            }
        }
        return null;
    }

    public static PartyQueueRunnable getRanked(Player var0) {
        MetadataValue var1 =
                StrikePractice.getInstance().getMetadata(var0, "StrikePractice2v2RankedQueue");
        return var1 != null && var1.value() instanceof PartyQueueRunnable
                ? (PartyQueueRunnable) var1.value()
                : null;
    }

    @Override
    public boolean isValidQueue() {
        if (this.party != null
                && this.party.getMembersNames().size() == 2
                && !this.party.isInFight()
                && !this.party.getPlayers().stream()
                        .anyMatch(
                                var0 ->
                                        AbstractFight.isInFight(var0)
                                                || PvPEvent.isInEvent(var0))) {
            Player var1 = this.party.getOwnerPlayer();
            return var1 != null && getRanked(var1) == this;
        } else {
            return false;
        }
    }

    @Override
    public int getFromRange() {
        return Math.max(0, this.currentElo - this.range);
    }

    @Override
    public int getToRange() {
        return this.currentElo + this.range;
    }

    @Override
    public int getCurrentElo() {
        return this.currentElo;
    }

    @Override
    public int getRange() {
        return this.range;
    }

    @Override
    public BattleKit getKit() {
        return this.kit;
    }

    @Override
    public void setRange(int var1) {
        this.range = var1;
    }

    @Override
    public boolean isAnyone() {
        return this.anyone;
    }

    @Override
    public void setAnyone(boolean var1) {
        this.anyone = var1;
    }

    @Override
    public int getCounter() {
        return this.counter;
    }

    @Override
    public void setCounter(int var1) {
        this.counter = var1;
    }

    public Party getParty() {
        return this.party;
    }
}
