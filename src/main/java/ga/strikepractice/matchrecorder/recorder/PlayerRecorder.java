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

    public PlayerRecorder(Player player, Location location) {
        this.uuid = player.getUniqueId();
        this.name = player.getName();
        this.relativeLocation = location.clone();
        this.maxTicks = StrikePractice.getInstance().getConfiguration().getInt("max-recording-time") * 20;
        this.record = new RecordedPlayer(this.uuid, this.name);
        PlayerRecorderListener.activeRecorders.put(this.uuid, this);
        this.runTaskTimerAsynchronously(StrikePractice.getInstance(), 0L, 1L);
    }

    public void setBot(PracticeBot bot) {
        this.bot = bot;
    }

    public RecordedPlayer stopRecording() {
        this.cancel();
        PlayerRecorderListener.activeRecorders.remove(this.uuid);
        this.bot = null;
        return this.record;
    }

    public void run() {
        try {
            Player player = this.bot != null ? this.bot.getBukkitEntity() : Bukkit.getPlayer(this.uuid);
            this.tick++;
            if (player == null || player.isDead()) {
                if (this.record.getDeath() == 0) {
                    this.record.setDeath(this.tick);
                }
                this.cancel();
                return;
            }
            this.record.getLocations()
                    .add(LocationUtil.subtractCoordinates(player.getLocation(), this.relativeLocation));
            if (recordVelocities) {
                this.record.getVelocities().add(player.getVelocity());
            }
            SimpleItem heldItem = new SimpleItem(player.getItemInHand());
            if (!this.record.quickCache.get(RecordedPlayer.RecordState.HAND).isSimilar(heldItem)) {
                this.record.quickCache.put(RecordedPlayer.RecordState.HAND, heldItem);
                this.record.getItemsInHand().put(this.tick, heldItem);
            }
            SimpleItem helmet = new SimpleItem(player.getInventory().getHelmet());
            if (!this.record.quickCache.get(RecordedPlayer.RecordState.HELMET).isSimilar(helmet)
                    || this.tick == 0) {
                this.record.quickCache.put(RecordedPlayer.RecordState.HELMET, helmet);
                this.record.getHelmets().put(this.tick, helmet);
            }
            SimpleItem chestplate = new SimpleItem(player.getInventory().getChestplate());
            if (!this.record.quickCache.get(RecordedPlayer.RecordState.CHESTPLATE)
                    .isSimilar(chestplate) || this.tick == 0) {
                this.record.quickCache.put(RecordedPlayer.RecordState.CHESTPLATE, chestplate);
                this.record.getChestplates().put(this.tick, chestplate);
            }
            SimpleItem leggings = new SimpleItem(player.getInventory().getLeggings());
            if (!this.record.quickCache.get(RecordedPlayer.RecordState.LEGGINGS).isSimilar(leggings)
                    || this.tick == 0) {
                this.record.quickCache.put(RecordedPlayer.RecordState.LEGGINGS, leggings);
                this.record.getLeggings().put(this.tick, leggings);
            }
            SimpleItem boots = new SimpleItem(player.getInventory().getBoots());
            if (!this.record.quickCache.get(RecordedPlayer.RecordState.BOOTS).isSimilar(boots) || this.tick == 0) {
                this.record.quickCache.put(RecordedPlayer.RecordState.BOOTS, boots);
                this.record.getBoots().put(this.tick, boots);
            }
            if (this.tick > this.maxTicks) {
                this.stopRecording();
            }
        } catch (Exception failure) {
            this.stopRecording();
            Bukkit.getLogger().warning("Player recording was stopped because an error occurred!");
            failure.printStackTrace();
        }
    }

    Integer getLastSwung() {
        return !this.record.getSwung().isEmpty() ? this.record.getSwung().get(this.record.getSwung().size() - 1)
                : 0;
    }

    private SimpleItem getLastItem(Map<Integer, SimpleItem> itemsByTick) {
        SimpleItem simpleItem = null;
        for (Entry<Integer, SimpleItem> entry : itemsByTick.entrySet()) {
            simpleItem = entry.getValue();
        }
        return simpleItem;
    }
}
