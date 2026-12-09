package ga.strikepractice.matchrecorder.recorder;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.bot.PracticeBot;
import ga.strikepractice.matchrecorder.RecordedPlayer;
import ga.strikepractice.utils.LocationUtil;
import ga.strikepractice.utils.SimpleItem;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;

public class PlayerRecorder extends BukkitRunnable {

    public static boolean recordVelocities;

    private final UUID uuid;

    private final String name;

    RecordedPlayer record;

    int tick;

    int maxTicks;

    Location relativeLocation;

    private PracticeBot bot;

    public PlayerRecorder(Player var1, Location var2) {
        this.uuid = var1.getUniqueId();
        this.name = var1.getName();
        this.relativeLocation = var2.clone();
        this.maxTicks =
                StrikePractice.getInstance().getConfiguration().getInt("max-recording-time") * 20;
        this.record = new RecordedPlayer(this.uuid, this.name);
        PlayerRecorderListener.activeRecorders.put(this.uuid, this);
        this.runTaskTimerAsynchronously(StrikePractice.getInstance(), 0L, 1L);
    }

    public void setBot(PracticeBot var1) {
        this.bot = var1;
    }

    public RecordedPlayer stopRecording() {
        this.cancel();
        PlayerRecorderListener.activeRecorders.remove(this.uuid);
        this.bot = null;
        return this.record;
    }

    public void run() {
        try {
            Player var1 =
                    this.bot != null ? this.bot.getBukkitEntity() : Bukkit.getPlayer(this.uuid);
            this.tick++;
            if (var1 == null || var1.isDead()) {
                if (this.record.getDeath() == 0) {
                    this.record.setDeath(this.tick);
                }
                this.cancel();
                return;
            }
            this.record
                    .getLocations()
                    .add(
                            LocationUtil.subtractCoordinates(
                                    var1.getLocation(), this.relativeLocation));
            if (recordVelocities) {
                this.record.getVelocities().add(var1.getVelocity());
            }
            SimpleItem var2 = new SimpleItem(var1.getItemInHand());
            if (!this.record.quickCache.get(RecordedPlayer.RecordState.HAND).isSimilar(var2)) {
                this.record.quickCache.put(RecordedPlayer.RecordState.HAND, var2);
                this.record.getItemsInHand().put(this.tick, var2);
            }
            SimpleItem var3 = new SimpleItem(var1.getInventory().getHelmet());
            if (!this.record.quickCache.get(RecordedPlayer.RecordState.HELMET).isSimilar(var3)
                    || this.tick == 0) {
                this.record.quickCache.put(RecordedPlayer.RecordState.HELMET, var3);
                this.record.getHelmets().put(this.tick, var3);
            }
            SimpleItem var4 = new SimpleItem(var1.getInventory().getChestplate());
            if (!this.record.quickCache.get(RecordedPlayer.RecordState.CHESTPLATE).isSimilar(var4)
                    || this.tick == 0) {
                this.record.quickCache.put(RecordedPlayer.RecordState.CHESTPLATE, var4);
                this.record.getChestplates().put(this.tick, var4);
            }
            SimpleItem var5 = new SimpleItem(var1.getInventory().getLeggings());
            if (!this.record.quickCache.get(RecordedPlayer.RecordState.LEGGINGS).isSimilar(var5)
                    || this.tick == 0) {
                this.record.quickCache.put(RecordedPlayer.RecordState.LEGGINGS, var5);
                this.record.getLeggings().put(this.tick, var5);
            }
            SimpleItem var6 = new SimpleItem(var1.getInventory().getBoots());
            if (!this.record.quickCache.get(RecordedPlayer.RecordState.BOOTS).isSimilar(var6)
                    || this.tick == 0) {
                this.record.quickCache.put(RecordedPlayer.RecordState.BOOTS, var6);
                this.record.getBoots().put(this.tick, var6);
            }
            if (this.tick > this.maxTicks) {
                this.stopRecording();
            }
        } catch (Exception var7) {
            this.stopRecording();
            Bukkit.getLogger().warning("Player recording was stopped because an error occurred!");
            var7.printStackTrace();
        }
    }

    Integer getLastSwung() {
        return !this.record.getSwung().isEmpty()
                ? this.record.getSwung().get(this.record.getSwung().size() - 1)
                : 0;
    }

    private SimpleItem getLastItem(Map<Integer, SimpleItem> var1) {
        SimpleItem var2 = null;
        for (Entry var4 : var1.entrySet()) {
            var2 = (SimpleItem) var4.getValue();
        }
        return var2;
    }
}
