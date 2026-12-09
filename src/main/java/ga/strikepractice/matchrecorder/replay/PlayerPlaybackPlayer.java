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

    public PlayerPlaybackPlayer(RecordedPlayer var1, CitizensNPC var2, ReplayFight var3, int var4) {
        this.player = var1;
        this.npc = var2;
        this.killcamSeconds = var4;
        this.replayFight = var3;
        this.plugin = StrikePractice.getInstance();
    }

    public void start() {
        this.convertLocationsRelative(this.replayFight.getArena());
        if (!this.playing) {
            this.playing = true;
            new PlayerPlaybackPlayer.PlaybackTask().runTaskTimer(this.plugin, 1L, 1L);
        }
    }

    private void convertLocationsRelative(Arena var1) {
        this.center = var1.getCenter().clone();
        for (Location var3 : this.player.getLocations()) {
            var3.setWorld(this.center.getWorld());
            var3.add(this.center);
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

    private void tickPlayback(BukkitRunnable var1) {
        try {
            if (!this.playing
                    || this.player == null
                    || this.npc == null
                    || this.npc.isDestroyed()
                    || this.tick == this.player.getLocations().size()) {
                var1.cancel();
                this.stop();
                return;
            }
            if (this.npc.getBukkitEntity() != null) {
                if (this.tick != 0 && this.player.getDeath() == this.tick) {
                    this.npc
                            .getBukkitEntity()
                            .getInventory()
                            .setArmorContents(
                                    new ItemStack[] {
                                        new ItemStack(Material.AIR),
                                        new ItemStack(Material.AIR),
                                        new ItemStack(Material.AIR),
                                        new ItemStack(Material.AIR)
                                    });
                    this.npc.getBukkitEntity().getInventory().clear();
                    this.npc.getBukkitEntity().setHealth(0.0);
                    this.npc.destroy();
                    var1.cancel();
                    this.stop();
                } else if (this.npc.getBukkitEntity() != null) {
                    if (this.player.getLocations().size() > this.tick) {
                        Location var2 = this.player.getLocations().get(this.tick);
                        this.npc.teleport(var2);
                    }
                    if (this.player.getVelocities().size() > this.tick) {
                        Vector var11 = this.player.getVelocities().get(this.tick);
                        this.npc.setVelocity(var11);
                    }
                    if (this.player.getBlocksPlaced().containsKey(this.tick)) {
                        for (Entry var3 : this.player.getBlocksPlaced().get(this.tick).entrySet()) {
                            Location var4 = ((Location) var3.getKey()).clone();
                            var4.setWorld(this.center.getWorld());
                            var4.add(this.center);
                            Material var5 = ((SimpleItem) var3.getValue()).getMaterial();
                            if (this.replayFight != null) {
                                if (!this.replayFight.addBlockChange(
                                        new DefaultCachedBlockChange(var4, var4.getBlock()))) {
                                    return;
                                }
                                Block var6 = var4.clone().subtract(0.0, 1.0, 0.0).getBlock();
                                if (RollbackListener.isSoilBlock(var6)
                                        && !this.replayFight.addBlockChange(
                                                new DefaultCachedBlockChange(
                                                        var6.getLocation(), var6))) {
                                    return;
                                }
                                var4.getBlock().setType(var5);
                                var4.getBlock()
                                        .setData(
                                                (byte)
                                                        ((SimpleItem) var3.getValue())
                                                                .getDurability());
                                var4.getBlock().getState().update();
                                var4.getBlock()
                                        .setMetadata(
                                                "StrikePracticePlacedInFight",
                                                new FixedMetadataValue(
                                                        this.plugin, this.replayFight));
                            }
                            if (var5 == Material.LAVA
                                    || var5 == Material.STATIONARY_LAVA
                                    || var5 == Material.WATER
                                    || var5 == Material.STATIONARY_WATER) {
                                Bukkit.getPluginManager()
                                        .callEvent(
                                                new PlayerBucketEmptyEvent(
                                                        this.npc.getBukkitEntity(),
                                                        var4.getBlock(),
                                                        var4.getBlock()
                                                                .getFace(
                                                                        var4.getBlock()
                                                                                .getRelative(
                                                                                        0, 0, 0)),
                                                        var5,
                                                        this.npc
                                                                .getBukkitEntity()
                                                                .getItemInHand()));
                            }
                            for (Entity var7 :
                                    this.npc
                                            .getBukkitEntity()
                                            .getNearbyEntities(32.0, 32.0, 32.0)) {
                                if (var7 instanceof Player) {
                                    Player var8 = (Player) var7;
                                    SoundUtil.playBreakSound(var8, var4, var5);
                                }
                            }
                        }
                    }
                    if (this.player.getSneaks().containsKey(this.tick)) {
                        this.npc
                                .getBukkitEntity()
                                .setSneaking(this.player.getSneaks().get(this.tick));
                    }
                    if (this.player.getSprints().containsKey(this.tick)) {
                        this.npc
                                .getBukkitEntity()
                                .setSprinting(this.player.getSprints().get(this.tick));
                    }
                    if (!this.player.getSneaks().containsKey(this.tick)
                            && this.npc.getBukkitEntity().isOnGround()) {
                        if (this.stepSoundCooldown == 0) {
                            for (Entity var15 :
                                    this.npc
                                            .getBukkitEntity()
                                            .getNearbyEntities(32.0, 32.0, 32.0)) {
                                if (var15 instanceof Player) {
                                    Player var17 = (Player) var15;
                                    SoundUtil.playStepSound(
                                            var17,
                                            this.npc.getBukkitEntity().getLocation(),
                                            this.npc
                                                    .getBukkitEntity()
                                                    .getLocation()
                                                    .subtract(0.0, 1.0, 0.0)
                                                    .getBlock()
                                                    .getType());
                                }
                            }
                        } else {
                            this.stepSoundCooldown =
                                    this.npc.getBukkitEntity().isSprinting() ? 3 : 5;
                        }
                    }
                    if (this.player.getSwung().contains(this.tick)) {
                        this.npc.swingMainArm();
                    }
                    if (this.player.getTookDamage().containsKey(this.tick)) {
                        this.npc.hurt(this.player.getTookDamage().get(this.tick));
                    }
                    ItemStack var14 = this.getLatestItem(this.player.getItemsInHand(), this.tick);
                    this.npc.getBukkitEntity().setItemInHand(var14);
                    ItemStack var16 = this.getLatestItem(this.player.getHelmets(), this.tick);
                    this.npc.getBukkitEntity().getInventory().setHelmet(var16);
                    ItemStack var18 = this.getLatestItem(this.player.getChestplates(), this.tick);
                    this.npc.getBukkitEntity().getInventory().setChestplate(var18);
                    ItemStack var19 = this.getLatestItem(this.player.getLeggings(), this.tick);
                    this.npc.getBukkitEntity().getInventory().setLeggings(var19);
                    ItemStack var21 = this.getLatestItem(this.player.getBoots(), this.tick);
                    this.npc.getBukkitEntity().getInventory().setBoots(var21);
                    if (this.player.getProjectiles().containsKey(this.tick)) {
                        SerializableProjectile var22 = this.player.getProjectiles().get(this.tick);
                        var22.launch(this.npc.getBukkitEntity());
                    }
                    if (this.player.getBlocksBroken().containsKey(this.tick)) {
                        final Entry var23 = this.player.getBlocksBroken().get(this.tick);
                        Location var24 = ((Location) var23.getKey()).clone();
                        var24.setWorld(this.center.getWorld());
                        Block var9 = var24.add(this.center).getBlock();
                        if (!var9.isLiquid()) {
                            this.plugin
                                    .getNMSProvider()
                                    .getAccess()
                                    .breakBlockWithAnimation(var9, (Integer) var23.getValue());
                        } else {
                            var9.setType(Material.AIR);
                        }
                        if ((Integer) var23.getValue() > 0) {
                            (new BukkitRunnable() {

                                        int counter;

                                        public void run() {
                                            if (PlayerPlaybackPlayer.this.npc != null) {
                                                PlayerPlaybackPlayer.this.npc.swingMainArm();
                                            }
                                            this.counter++;
                                            if (this.counter >= (Integer) var23.getValue()) {
                                                this.cancel();
                                            }
                                        }
                                    })
                                    .runTaskTimer(this.plugin, 0L, 1L);
                        } else {
                            this.npc.swingMainArm();
                        }
                    }
                }
            }
        } catch (Exception var10) {
            var1.cancel();
            this.stop();
            Bukkit.getLogger().warning("Player playback was stopped because an error occurred!");
            var10.printStackTrace();
        }
    }

    private ItemStack getLatestItem(Map<Integer, SimpleItem> var1, int var2) {
        if (!var1.isEmpty()) {
            for (int var3 = var2; var3 > 0; var3--) {
                if (var1.containsKey(var3)) {
                    return ((SimpleItem) var1.get(var3)).toItemStack();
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

        int fastForwardUntilTick =
                PlayerPlaybackPlayer.this.killcamSeconds > 0
                        ? PlayerPlaybackPlayer.this.player.getDeath()
                                - PlayerPlaybackPlayer.this.killcamSeconds * 20
                        : 0;

        private PlaybackTask() {}

        public void run() {
            PlayerPlaybackPlayer.this.tickPlayback(this);
            PlayerPlaybackPlayer.this.tick++;
            if (this.fastForwardUntilTick > PlayerPlaybackPlayer.this.tick) {
                for (int var1 = 0; var1 < 9; var1++) {
                    PlayerPlaybackPlayer.this.tickPlayback(this);
                    PlayerPlaybackPlayer.this.tick++;
                }
            } else if (this.fastForwardUntilTick / 1.5 > PlayerPlaybackPlayer.this.tick) {
                for (int var2 = 0; var2 < 4; var2++) {
                    PlayerPlaybackPlayer.this.tickPlayback(this);
                    PlayerPlaybackPlayer.this.tick++;
                }
            }
        }
    }
}
