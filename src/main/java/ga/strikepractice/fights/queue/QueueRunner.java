package ga.strikepractice.fights.queue;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.party.partyfights.partyqueue.PartyQueueManager;
import ga.strikepractice.fights.party.partyfights.partyqueue.PartyQueueRunnable;

import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Collection;

public class QueueRunner extends BukkitRunnable {
    public QueueRunner(StrikePractice plugin) {
        this.runTaskTimerAsynchronously(plugin, 20L, 20L);
    }

    public void run() {
        for (Collection<DuelQueueRunnable> queuedDuels : QueueManager.unrankedQueue.values()) {
            for (QueueRunnable queueRunnable : queuedDuels) {
                this.tickQueue(queueRunnable);
            }
        }
        for (Collection<PartyQueueRunnable> queuedParties : PartyQueueManager.rankedQueue.values()) {
            for (QueueRunnable queueRunnable : queuedParties) {
                this.tickQueue(queueRunnable);
            }
        }
    }

    private void tickQueue(QueueRunnable queueRunnable) {
        try {
            if (queueRunnable.isValidQueue()) {
                queueRunnable.run();
            } else {
                removeFromQueue(queueRunnable);
            }
        } catch (Exception failure) {
            Bukkit.getLogger().warning("An error occurred in queue. Cancelling the queue");
            failure.printStackTrace();
            removeFromQueue(queueRunnable);
        }
    }

    public static boolean removeFromQueue(QueueRunnable queueRunnable) {
        if (queueRunnable instanceof DuelQueueRunnable) {
            Collection<DuelQueueRunnable> queuedPlayers = QueueManager.unrankedQueue.get(queueRunnable.getKit());
            if (queuedPlayers != null) {
                return queuedPlayers.remove(queueRunnable);
            }
            QueueManager.updateInventories();
        } else if (queueRunnable instanceof PartyQueueRunnable) {
            Collection<PartyQueueRunnable> queuedParties = PartyQueueManager.rankedQueue.get(queueRunnable.getKit());
            if (queuedParties != null) {
                return queuedParties.remove(queueRunnable);
            }
            PartyQueueManager.updateInventories();
        }
        return false;
    }
}
