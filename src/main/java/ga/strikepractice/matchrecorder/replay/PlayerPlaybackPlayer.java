package ga.strikepractice.matchrecorder.replay;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.Arena;
import ga.strikepractice.arena.DefaultCachedBlockChange;
import ga.strikepractice.arena.reset.RollbackListener;
import ga.strikepractice.matchrecorder.RecordedPlayer;
import ga.strikepractice.npc.CitizensNPC;
import ga.strikepractice.utils.SerializableProjectile;
import ga.strikepractice.utils.SimpleItem;
import ga.strikepractice.utils.SoundUtil;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.Map;
import java.util.Map.Entry;

public class PlayerPlaybackPlayer {
    private final StrikePractice plugin;
    private final RecordedPlayer player;
    private CitizensNPC npc;
    private boolean playing;
    private Location center;
    private final ReplayFight replayFight;
    private final int killcamSeconds;

    int tick = 0;

    int stepSoundCooldown = 5;

    public PlayerPlaybackPlayer(
            RecordedPlayer player, CitizensNPC npc, ReplayFight replayFight, int killcamSeconds) {
        this.player = player;
        this.npc = npc;
        this.killcamSeconds = killcamSeconds;
        this.replayFight = replayFight;
        this.plugin = StrikePractice.getInstance();
    }

    public void start() {
        this.convertLocationsRelative(this.replayFight.getArena());
        if (!this.playing) {
            this.playing = true;
            new PlayerPlaybackPlayer.PlaybackTask().runTaskTimer(this.plugin, 1L, 1L);
        }
    }

    private void convertLocationsRelative(Arena arena) {
        this.center = arena.getCenter().clone();
        for (Location location : this.player.getLocations()) {
            location.setWorld(this.center.getWorld());
            location.add(this.center);
        }
    }

    public void stop() {
        if (this.playing) {
            this.playing = false;
            this.replayFight.handleRecordEnd(this);
        }
        if (this.npc != null) {
            this.npc.destroy();
        }
        this.npc = null;
    }

    private void tickPlayback(BukkitRunnable bukkitRunnable) {
        try {
            if (!this.playing || this.player == null || this.npc == null || this.npc.isDestroyed()
                    || this.tick == this.player.getLocations().size()) {
                bukkitRunnable.cancel();
                this.stop();
                return;
            }
            if (this.npc.getBukkitEntity() != null) {
                if (this.tick != 0 && this.player.getDeath() == this.tick) {
                    this.npc.getBukkitEntity().getInventory().setArmorContents(new ItemStack[] {
                        new ItemStack(Material.AIR), new ItemStack(Material.AIR),
                                new ItemStack(Material.AIR), new ItemStack(Material.AIR)
                    });
                    this.npc.getBukkitEntity().getInventory().clear();
                    this.npc.getBukkitEntity().setHealth(0.0);
                    this.npc.destroy();
                    bukkitRunnable.cancel();
                    this.stop();
                } else if (this.npc.getBukkitEntity() != null) {
                    if (this.player.getLocations().size() > this.tick) {
                        Location locations = this.player.getLocations().get(this.tick);
                        this.npc.teleport(locations);
                    }
                    if (this.player.getVelocities().size() > this.tick) {
                        Vector velocities = this.player.getVelocities().get(this.tick);
                        this.npc.setVelocity(velocities);
                    }
                    if (this.player.getBlocksPlaced().containsKey(this.tick)) {
                        for (Entry entry : this.player.getBlocksPlaced().get(this.tick).entrySet()) {
                            Location location = ((Location) entry.getKey()).clone();
                            location.setWorld(this.center.getWorld());
                            location.add(this.center);
                            Material material = ((SimpleItem) entry.getValue()).getMaterial();
                            if (this.replayFight != null) {
                                if (!this.replayFight.addBlockChange(new DefaultCachedBlockChange(
                                        location, location.getBlock()))) {
                                    return;
                                }
                                Block block = location.clone().subtract(0.0, 1.0, 0.0).getBlock();
                                if (RollbackListener.isSoilBlock(block) && !this.replayFight.addBlockChange(
                                        new DefaultCachedBlockChange(block.getLocation(), block))) {
                                    return;
                                }
                                location.getBlock().setType(material);
                                location.getBlock().setData((byte) ((SimpleItem) entry.getValue()).getDurability());
                                location.getBlock().getState().update();
                                location.getBlock().setMetadata("StrikePracticePlacedInFight",
                                        new FixedMetadataValue(this.plugin, this.replayFight));
                            }
                            if (material == Material.LAVA || material == Material.STATIONARY_LAVA
                                    || material == Material.WATER || material == Material.STATIONARY_WATER) {
                                Bukkit.getPluginManager().callEvent(new PlayerBucketEmptyEvent(
                                        this.npc.getBukkitEntity(), location.getBlock(),
                                        location.getBlock().getFace(location.getBlock().getRelative(0, 0, 0)),
                                        material, this.npc.getBukkitEntity().getItemInHand()));
                            }
                            for (Entity entity : this.npc.getBukkitEntity().getNearbyEntities(32.0, 32.0, 32.0)) {
                                if (entity instanceof Player) {
                                    Player player = (Player) entity;
                                    SoundUtil.playBreakSound(player, location, material);
                                }
                            }
                        }
                    }
                    if (this.player.getSneaks().containsKey(this.tick)) {
                        this.npc.getBukkitEntity().setSneaking(this.player.getSneaks().get(this.tick));
                    }
                    if (this.player.getSprints().containsKey(this.tick)) {
                        this.npc.getBukkitEntity().setSprinting(this.player.getSprints().get(this.tick));
                    }
                    if (!this.player.getSneaks().containsKey(this.tick)
                            && this.npc.getBukkitEntity().isOnGround()) {
                        if (this.stepSoundCooldown == 0) {
                            for (Entity entity : this.npc.getBukkitEntity().getNearbyEntities(32.0, 32.0, 32.0)) {
                                if (entity instanceof Player) {
                                    Player player = (Player) entity;
                                    SoundUtil.playStepSound(player, this.npc.getBukkitEntity().getLocation(),
                                        this.npc.getBukkitEntity().getLocation()
                                        .subtract(0.0, 1.0, 0.0).getBlock().getType());
                                }
                            }
                        } else {
                            this.stepSoundCooldown = this.npc.getBukkitEntity().isSprinting() ? 3 : 5;
                        }
                    }
                    if (this.player.getSwung().contains(this.tick)) {
                        this.npc.swingMainArm();
                    }
                    if (this.player.getTookDamage().containsKey(this.tick)) {
                        this.npc.hurt(this.player.getTookDamage().get(this.tick));
                    }
                    ItemStack item = this.getLatestItem(this.player.getItemsInHand(), this.tick);
                    this.npc.getBukkitEntity().setItemInHand(item);
                    ItemStack otherItem = this.getLatestItem(this.player.getHelmets(), this.tick);
                    this.npc.getBukkitEntity().getInventory().setHelmet(otherItem);
                    ItemStack currentItem = this.getLatestItem(this.player.getChestplates(), this.tick);
                    this.npc.getBukkitEntity().getInventory().setChestplate(currentItem);
                    ItemStack candidateItem = this.getLatestItem(this.player.getLeggings(), this.tick);
                    this.npc.getBukkitEntity().getInventory().setLeggings(candidateItem);
                    ItemStack boots = this.getLatestItem(this.player.getBoots(), this.tick);
                    this.npc.getBukkitEntity().getInventory().setBoots(boots);
                    if (this.player.getProjectiles().containsKey(this.tick)) {
                        SerializableProjectile serializableProjectile = this.player.getProjectiles().get(this.tick);
                        serializableProjectile.launch(this.npc.getBukkitEntity());
                    }
                    if (this.player.getBlocksBroken().containsKey(this.tick)) {
                        final Entry entry = this.player.getBlocksBroken().get(this.tick);
                        Location location = ((Location) entry.getKey()).clone();
                        location.setWorld(this.center.getWorld());
                        Block block = location.add(this.center).getBlock();
                        if (!block.isLiquid()) {
                            this.plugin.getNMSProvider().getAccess()
                                    .breakBlockWithAnimation(block, (Integer) entry.getValue());
                        } else {
                            block.setType(Material.AIR);
                        }
                        if ((Integer) entry.getValue() > 0) {
                            (new BukkitRunnable() {
                                int counter;

                                public void run() {
                                    if (PlayerPlaybackPlayer.this.npc != null) {
                                        PlayerPlaybackPlayer.this.npc.swingMainArm();
                                    }
                                    this.counter++;
                                    if (this.counter >= (Integer) entry.getValue()) {
                                        this.cancel();
                                    }
                                }
                            }).runTaskTimer(this.plugin, 0L, 1L);
                        } else {
                            this.npc.swingMainArm();
                        }
                    }
                }
            }
        } catch (Exception failure) {
            bukkitRunnable.cancel();
            this.stop();
            Bukkit.getLogger().warning("Player playback was stopped because an error occurred!");
            failure.printStackTrace();
        }
    }

    private ItemStack getLatestItem(Map<Integer, SimpleItem> map, int tick) {
        if (!map.isEmpty()) {
            for (int index = tick; index > 0; index--) {
                if (map.containsKey(index)) {
                    return ((SimpleItem) map.get(index)).toItemStack();
                }
            }
        }
        return new ItemStack(Material.AIR);
    }

    public RecordedPlayer getPlayer() {
        return this.player;
    }

    public CitizensNPC getNPC() {
        return this.npc;
    }

    public boolean isPlaying() {
        return this.playing;
    }

    private class PlaybackTask extends BukkitRunnable {
        int fastForwardUntilTick = PlayerPlaybackPlayer.this.killcamSeconds > 0
                ? PlayerPlaybackPlayer.this.player.getDeath() - PlayerPlaybackPlayer.this.killcamSeconds * 20 : 0;

        private PlaybackTask() {}

        public void run() {
            PlayerPlaybackPlayer.this.tickPlayback(this);
            PlayerPlaybackPlayer.this.tick++;
            if (this.fastForwardUntilTick > PlayerPlaybackPlayer.this.tick) {
                for (int index = 0; index < 9; index++) {
                    PlayerPlaybackPlayer.this.tickPlayback(this);
                    PlayerPlaybackPlayer.this.tick++;
                }
            } else if (this.fastForwardUntilTick / 1.5 > PlayerPlaybackPlayer.this.tick) {
                for (int index = 0; index < 4; index++) {
                    PlayerPlaybackPlayer.this.tickPlayback(this);
                    PlayerPlaybackPlayer.this.tick++;
                }
            }
        }
    }
}
