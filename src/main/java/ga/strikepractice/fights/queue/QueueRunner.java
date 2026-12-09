package ga.strikepractice.fights.queue;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.party.partyfights.partyqueue.PartyQueueManager;
import ga.strikepractice.fights.party.partyfights.partyqueue.PartyQueueRunnable;

import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Collection;

public class QueueRunner extends BukkitRunnable {

    public QueueRunner(StrikePractice var1) {
        this.runTaskTimerAsynchronously(var1, 20L, 20L);
    }

    public void run() {
        for (Collection var2 : QueueManager.unrankedQueue.values()) {
            for (QueueRunnable var4 : (Iterable<QueueRunnable>) (var2)) {
                this.tickQueue(var4);
            }
        }
        for (Collection var6 : PartyQueueManager.rankedQueue.values()) {
            for (QueueRunnable var8 : (Iterable<QueueRunnable>) (var6)) {
                this.tickQueue(var8);
            }
        }
    }

    private void tickQueue(QueueRunnable var1) {
        try {
            if (var1.isValidQueue()) {
                var1.run();
            } else {
                removeFromQueue(var1);
            }
        } catch (Exception var3) {
            Bukkit.getLogger().warning("An error occurred in queue. Cancelling the queue");
            var3.printStackTrace();
            removeFromQueue(var1);
        }
    }

    public static boolean removeFromQueue(QueueRunnable var0) {
        if (var0 instanceof DuelQueueRunnable) {
            Collection var1 = QueueManager.unrankedQueue.get(var0.getKit());
            if (var1 != null) {
                return var1.remove(var0);
            }
            QueueManager.updateInventories();
        } else if (var0 instanceof PartyQueueRunnable) {
            Collection var2 = PartyQueueManager.rankedQueue.get(var0.getKit());
            if (var2 != null) {
                return var2.remove(var0);
            }
            PartyQueueManager.updateInventories();
        }
        return false;
    }
}
