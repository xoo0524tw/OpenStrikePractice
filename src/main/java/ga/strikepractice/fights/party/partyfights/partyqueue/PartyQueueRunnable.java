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

    public PartyQueueRunnable(StrikePractice plugin, Party party, BattleKit kit) {
        this.party = party;
        this.plugin = plugin;
        this.kit = kit;
        int currentElo = 0;
        for (Player player : party.getPlayers()) {
            currentElo += DefaultPlayerStats.getStats(player.getUniqueId()).getElo(kit);
            player.setMetadata("StrikePractice2v2RankedQueue", new FixedMetadataValue(plugin, this));
        }
        currentElo /= party.getMembersNames().size();
        this.currentElo = currentElo;
        this.range = this.range + plugin.getConfiguration().getInt("ranked.elo-range-increase");
    }

    @Override
    public void run() {
        this.counter++;
        if (this.counter >= this.plugin.getConfiguration().getInt("ranked.anyone-after")) {
            if (!this.anyone) {
                for (Player player : this.party.getPlayers()) {
                    this.plugin.sendMessage(player, "ranked-anyone");
                }
            }
            this.anyone = true;
        } else {
            this.counter++;
            if (this.counter % this.plugin.getConfiguration().getInt("ranked.elo-range-time") == 0) {
                this.range = this.range + this.plugin.getConfiguration().getInt("ranked.elo-range-increase");
                for (Player player : this.party.getPlayers()) {
                    this.plugin.sendMessage(player, "ranked-range", MapUtil.mapOf("<range1>",
                            this.getFromRange(), "<range2>", this.getToRange()));
                }
            }
        }
        PartyQueueRunnable partyQueueRunnable = this.getOpponent();
        if (partyQueueRunnable != null) {
            QueueRunner.removeFromQueue(partyQueueRunnable);
            QueueRunner.removeFromQueue(this);
        }
    }

    private PartyQueueRunnable getOpponent() {
        for (PartyQueueRunnable partyQueueRunnable : PartyQueueManager.rankedQueue.get(this.kit)) {
            if (!partyQueueRunnable.equals(this)) {
                final Party party = partyQueueRunnable.getParty();
                if (party != null && partyQueueRunnable.getKit().equals(this.kit)) {
                    boolean acceptsOpponent = this.anyone
                            || Math.abs(partyQueueRunnable.getCurrentElo() - this.getCurrentElo()) <= this.range;
                    boolean acceptsChallenger = partyQueueRunnable.anyone || Math.abs(
                            partyQueueRunnable.getCurrentElo() - this.getCurrentElo()) <= partyQueueRunnable.range;
                    if (acceptsOpponent && acceptsChallenger && partyQueueRunnable.isValidQueue()
                            && this.isValidQueue()) {
                        for (Player player : this.party.getPlayers()) {
                            player.removeMetadata("StrikePracticeWaiting2v2Queue", this.plugin);
                            PlayerInventory.closeInventorySafe(player);
                        }
                        for (Player player : party.getPlayers()) {
                            player.removeMetadata("StrikePracticeWaiting2v2Queue", this.plugin);
                            PlayerInventory.closeInventorySafe(player);
                        }
                        (new BukkitRunnable() {
                            public void run() {
                                startPartyFight(party);
                            }
                        }).runTask(this.plugin);
                        return partyQueueRunnable;
                    }
                }
            }
        }
        return null;
    }

    public static PartyQueueRunnable getRanked(Player player) {
        MetadataValue metadataValue =
                StrikePractice.getInstance().getMetadata(player, "StrikePractice2v2RankedQueue");
        return metadataValue != null && metadataValue.value() instanceof PartyQueueRunnable
                ? (PartyQueueRunnable) metadataValue.value() : null;
    }

    @Override
    public boolean isValidQueue() {
        if (this.party != null && this.party.getMembersNames().size() == 2
                && !this.party.isInFight() && !this.party.getPlayers().stream().anyMatch(player ->
                AbstractFight.isInFight(player) || PvPEvent.isInEvent(player))) {
            Player owner = this.party.getOwnerPlayer();
            return owner != null && getRanked(owner) == this;
        }
        return false;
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
    public void setRange(int range) {
        this.range = range;
    }

    @Override
    public boolean isAnyone() {
        return this.anyone;
    }

    @Override
    public void setAnyone(boolean anyone) {
        this.anyone = anyone;
    }

    @Override
    public int getCounter() {
        return this.counter;
    }

    @Override
    public void setCounter(int counter) {
        this.counter = counter;
    }

    public Party getParty() {
        return this.party;
    }

    private void startPartyFight(Party party) {
        BattleKit kit = RandomKitHelper.selectRandomKit(this.kit,
                true, BattleKitType.PARTY_QUEUE, BattleKitType.ANY);
        PartyVsParty partyVsParty = new PartyVsParty(this.plugin, this.party, party, kit);
        if (this.party.getMembersNames().size() != 2) {
            for (Player player : this.party.getPlayers()) {
                player.sendMessage(ChatColor.RED + "Your party must have 2 players.");
            }
            for (Player player : party.getPlayers()) {
                player.sendMessage(ChatColor.RED + "Fight cancelled, opposite party tried to abuse :(");
            }
        } else if (party.getMembersNames().size() != 2) {
            for (Player player : party.getPlayers()) {
                player.sendMessage(ChatColor.RED + "Your party must have 2 players.");
            }
            for (Player player : this.party.getPlayers()) {
                player.sendMessage(ChatColor.RED + "Fight cancelled, opposite party tried to abuse :(");
            }
        } else if (partyVsParty.canStart()) {
            partyVsParty.setQueue(true);
            partyVsParty.start();
        } else {
            for (Player player : this.party.getPlayers()) {
                DefaultArena.sendNoArenasMessage(player);
                this.plugin.practiceUtils.giveSpawnItems(player);
            }
            for (Player player : this.party.getPlayers()) {
                DefaultArena.sendNoArenasMessage(player);
                this.plugin.practiceUtils.giveSpawnItems(player);
            }
        }

    }

}
