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

    public DuelQueueRunnable(StrikePractice var1, Player var2, BattleKit var3, boolean var4) {
        this.uuid = var2.getUniqueId();
        this.plugin = var1;
        this.kit = var3;
        this.premium = var4;
        this.currentElo = DefaultPlayerStats.getStats(this.uuid).getElo(var3);
        this.player = new WeakReference<>(var2);
        var2.setMetadata("StrikePracticeRankedQueue", new FixedMetadataValue(var1, this));
        this.range = var1.getConfiguration().getInt("ranked.elo-range-increase");
        this.anyoneAfter = this.plugin.getConfiguration().getInt("ranked.anyone-after");
        this.eloRangeTime = this.plugin.getConfiguration().getInt("ranked.elo-range-time");
        this.rangeIncrease = this.plugin.getConfiguration().getInt("ranked.elo-range-increase");
    }

    @Override
    public void run() {
        Player var1 = this.getPlayer();
        this.counter++;
        if (this.counter >= this.anyoneAfter) {
            if (!this.anyone) {
                this.plugin.sendMessage(var1, "ranked-anyone");
            }
            this.anyone = true;
        } else {
            DuelQueueRunnable var2 = this.checkQueue();
            if (var2 != null) {
                QueueRunner.removeFromQueue(var2);
                QueueRunner.removeFromQueue(this);
                QueueManager.updateInventories();
            } else if (this.counter % this.eloRangeTime == 0) {
                this.range = this.range + this.rangeIncrease;
                this.plugin.sendMessage(
                        var1,
                        "ranked-range",
                        MapUtil.mapOf(
                                "<range1>", this.getFromRange(), "<range2>", this.getToRange()));
            }
        }
    }

    private DuelQueueRunnable checkQueue() {
        final Player var1 = this.getPlayer();
        for (DuelQueueRunnable var3 : QueueManager.unrankedQueue.get(this.kit)) {
            if (var3 != this) {
                final Player var4 = var3.getPlayer();
                if (var4 != null) {
                    if (Objects.equals(var3.getKit().getName(), this.kit.getName())
                            && var3.premium == this.premium) {
                        boolean var5 =
                                this.anyone
                                        || Math.abs(var3.getCurrentElo() - this.getCurrentElo())
                                                <= this.range;
                        boolean var6 =
                                var3.anyone
                                        || Math.abs(var3.getCurrentElo() - this.getCurrentElo())
                                                <= var3.range;
                        SPDebugger.debug(
                                () ->
                                        "DuelQueueRunnable: "
                                                + var1.getName()
                                                + " checking "
                                                + var4.getName()
                                                + " | weAcceptThem="
                                                + var5
                                                + " theyAcceptUs="
                                                + var6
                                                + " | ourElo="
                                                + this.getCurrentElo()
                                                + " theirElo="
                                                + var3.getCurrentElo()
                                                + " | ourRange="
                                                + this.range
                                                + " theirRange="
                                                + var3.range
                                                + " | ourAnyone="
                                                + this.anyone
                                                + " theirAnyone="
                                                + var3.anyone
                                                + " | ourIsValid="
                                                + this.isValidQueue()
                                                + " theirIsValid="
                                                + var3.isValidQueue());
                        if (var5 && var6 && var3.isValidQueue() && this.isValidQueue()) {
                            var4.removeMetadata("StrikePracticeRankedQueue", this.plugin);
                            var1.removeMetadata("StrikePracticeRankedQueue", this.plugin);
                            var4.removeMetadata("StrikePracticeWaitingQueue", this.plugin);
                            var1.removeMetadata("StrikePracticeWaitingQueue", this.plugin);
                            (new BukkitRunnable() {

                                        public void run() {
                                            var1.closeInventory();
                                            var4.closeInventory();
                                            BattleKit var1x =
                                                    RandomKitHelper.selectRandomKit(
                                                            DuelQueueRunnable.this.kit,
                                                            var0 ->
                                                                    var0.isElo()
                                                                            && QueueManager
                                                                                    .isQueueKit(
                                                                                            var0));
                                            Duel var2 =
                                                    new Duel(
                                                            DuelQueueRunnable.this.plugin,
                                                            var1,
                                                            var4,
                                                            var1x);
                                            if (var2.canStart()) {
                                                var2.setQueue(true);
                                                var2.setPremiumQueue(
                                                        DuelQueueRunnable.this.premium);
                                                var2.start();
                                            } else {
                                                DuelQueueRunnable.this.plugin.practiceUtils
                                                        .giveSpawnItems(var1);
                                                DuelQueueRunnable.this.plugin.practiceUtils
                                                        .giveSpawnItems(var4);
                                                DefaultArena.sendNoArenasMessage(var4);
                                                DefaultArena.sendNoArenasMessage(var1);
                                            }
                                        }
                                    })
                                    .runTaskLater(this.plugin, 5L);
                            return var3;
                        }
                    } else {
                        SPDebugger.debug(
                                () ->
                                        "DuelQueueRunnable: "
                                                + var1.getName()
                                                + " checking "
                                                + var4.getName()
                                                + " | kit or premium mismatch ("
                                                + this.kit.getName()
                                                + "/"
                                                + var3.getKit().getName()
                                                + " and premium: "
                                                + this.premium
                                                + "/"
                                                + var3.premium
                                                + ")");
                    }
                }
            }
        }
        return null;
    }

    public static DuelQueueRunnable getRanked(Player var0) {
        MetadataValue var1 =
                StrikePractice.getInstance().getMetadata(var0, "StrikePracticeRankedQueue");
        return var1 != null && var1.value() instanceof DuelQueueRunnable
                ? (DuelQueueRunnable) var1.value()
                : null;
    }

    public Player getPlayer() {
        if (this.player == null) {
            this.player = new WeakReference<>(Bukkit.getPlayer(this.getUUID()));
        }
        return this.player.get();
    }

    @Override
    public boolean isValidQueue() {
        return this.getPlayer() != null
                && getRanked(this.getPlayer()) == this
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
