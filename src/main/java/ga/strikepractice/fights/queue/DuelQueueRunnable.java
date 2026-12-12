package ga.strikepractice.fights.queue;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.arena.DefaultArena;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.battlekit.RandomKitHelper;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.duel.Duel;
import ga.strikepractice.stats.DefaultPlayerStats;
import ga.strikepractice.utils.MapUtil;
import ga.strikepractice.utils.SPDebugger;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.scheduler.BukkitRunnable;

import java.lang.ref.WeakReference;
import java.util.Objects;
import java.util.UUID;

@APIClass
public class DuelQueueRunnable implements QueueRunnable {
    public static final String RANKED_QUEUE = "StrikePracticeRankedQueue";
    private final StrikePractice plugin;
    private final int currentElo;
    private boolean anyone;
    private final boolean premium;
    private int counter;
    private final BattleKit kit;
    private final UUID uuid;
    private WeakReference<Player> player;
    private int range;
    private final int anyoneAfter;
    private final int eloRangeTime;
    private final int rangeIncrease;

    public DuelQueueRunnable(StrikePractice plugin, Player player, BattleKit kit, boolean premium) {
        this.uuid = player.getUniqueId();
        this.plugin = plugin;
        this.kit = kit;
        this.premium = premium;
        this.currentElo = DefaultPlayerStats.getStats(this.uuid).getElo(kit);
        this.player = new WeakReference<>(player);
        player.setMetadata("StrikePracticeRankedQueue", new FixedMetadataValue(plugin, this));
        this.range = plugin.getConfiguration().getInt("ranked.elo-range-increase");
        this.anyoneAfter = this.plugin.getConfiguration().getInt("ranked.anyone-after");
        this.eloRangeTime = this.plugin.getConfiguration().getInt("ranked.elo-range-time");
        this.rangeIncrease = this.plugin.getConfiguration().getInt("ranked.elo-range-increase");
    }

    @Override
    public void run() {
        Player player = this.getPlayer();
        this.counter++;
        if (this.counter >= this.anyoneAfter) {
            if (!this.anyone) {
                this.plugin.sendMessage(player, "ranked-anyone");
            }
            this.anyone = true;
        } else {
            DuelQueueRunnable duelQueueRunnable = this.checkQueue();
            if (duelQueueRunnable != null) {
                QueueRunner.removeFromQueue(duelQueueRunnable);
                QueueRunner.removeFromQueue(this);
                QueueManager.updateInventories();
            } else if (this.counter % this.eloRangeTime == 0) {
                this.range = this.range + this.rangeIncrease;
                this.plugin.sendMessage(player, "ranked-range",
                        MapUtil.mapOf("<range1>", this.getFromRange(), "<range2>", this.getToRange()));
            }
        }
    }

    private DuelQueueRunnable checkQueue() {
        final Player player = this.getPlayer();
        for (DuelQueueRunnable duelQueueRunnable : QueueManager.unrankedQueue.get(this.kit)) {
            if (duelQueueRunnable != this) {
                final Player targetPlayer = duelQueueRunnable.getPlayer();
                if (targetPlayer != null) {
                    if (Objects.equals(duelQueueRunnable.getKit().getName(), this.kit.getName())
                            && duelQueueRunnable.premium == this.premium) {
                        boolean acceptsOpponent = this.anyone || Math.abs(duelQueueRunnable.getCurrentElo()
                                - this.getCurrentElo()) <= this.range;
                        boolean acceptsChallenger =
                                duelQueueRunnable.anyone || Math.abs(duelQueueRunnable.getCurrentElo()
                                - this.getCurrentElo()) <= duelQueueRunnable.range;
                        SPDebugger.debug(() -> "DuelQueueRunnable: " + player.getName()
                                + " checking " + targetPlayer.getName() + " | weAcceptThem=" + acceptsOpponent
                                + " theyAcceptUs=" + acceptsChallenger + " | ourElo=" + this.getCurrentElo()
                                + " theirElo=" + duelQueueRunnable.getCurrentElo() + " | ourRange="
                                + this.range + " theirRange=" + duelQueueRunnable.range + " | ourAnyone="
                                + this.anyone + " theirAnyone=" + duelQueueRunnable.anyone + " | ourIsValid="
                                + this.isValidQueue() + " theirIsValid=" + duelQueueRunnable.isValidQueue());
                        if (acceptsOpponent && acceptsChallenger && duelQueueRunnable.isValidQueue()
                                && this.isValidQueue()) {
                            targetPlayer.removeMetadata("StrikePracticeRankedQueue", this.plugin);
                            player.removeMetadata("StrikePracticeRankedQueue", this.plugin);
                            targetPlayer.removeMetadata("StrikePracticeWaitingQueue", this.plugin);
                            player.removeMetadata("StrikePracticeWaitingQueue", this.plugin);
                            (new BukkitRunnable() {
                                public void run() {
                                    player.closeInventory();
                                    targetPlayer.closeInventory();
                                    BattleKit kit = RandomKitHelper.selectRandomKit(DuelQueueRunnable.this.kit,
                                        candidateKit ->
                                        candidateKit.isElo() && QueueManager.isQueueKit(candidateKit));
                                    Duel duel = new Duel(DuelQueueRunnable.this.plugin, player, targetPlayer, kit);
                                    if (duel.canStart()) {
                                        duel.setQueue(true);
                                        duel.setPremiumQueue(DuelQueueRunnable.this.premium);
                                        duel.start();
                                    } else {
                                        DuelQueueRunnable.this.plugin.practiceUtils.giveSpawnItems(player);
                                        DuelQueueRunnable.this.plugin.practiceUtils.giveSpawnItems(targetPlayer);
                                        DefaultArena.sendNoArenasMessage(targetPlayer);
                                        DefaultArena.sendNoArenasMessage(player);
                                    }
                                }
                            }).runTaskLater(this.plugin, 5L);
                            return duelQueueRunnable;
                        }
                    } else {
                        SPDebugger.debug(() -> "DuelQueueRunnable: " + player.getName()
                                + " checking " + targetPlayer.getName() + " | kit or premium mismatch ("
                                + this.kit.getName() + "/" + duelQueueRunnable.getKit().getName()
                                + " and premium: " + this.premium + "/" + duelQueueRunnable.premium + ")");
                    }
                }
            }
        }
        return null;
    }

    public static DuelQueueRunnable getRanked(Player player) {
        MetadataValue metadataValue = StrikePractice.getInstance().getMetadata(player, "StrikePracticeRankedQueue");
        return metadataValue != null && metadataValue.value() instanceof DuelQueueRunnable
                ? (DuelQueueRunnable) metadataValue.value() : null;
    }

    public Player getPlayer() {
        if (this.player == null) {
            this.player = new WeakReference<>(Bukkit.getPlayer(this.getUUID()));
        }
        return this.player.get();
    }

    @Override
    public boolean isValidQueue() {
        return this.getPlayer() != null && getRanked(this.getPlayer()) == this
                && AbstractFight.getCurrentFight(this.getPlayer()) == null;
    }

    @Override
    public int getCurrentElo() {
        return this.currentElo;
    }

    public boolean isPremium() {
        return this.premium;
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

    @Override
    public int getFromRange() {
        return Math.max(0, this.currentElo - this.range);
    }

    @Override
    public int getToRange() {
        return this.currentElo + this.range;
    }

    public UUID getUUID() {
        return this.uuid;
    }
}
