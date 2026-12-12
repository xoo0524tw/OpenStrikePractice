package ga.strikepractice.npc;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.APIClass;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.bot.PracticeBot;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.party.actions.PartyActionsManager;
import ga.strikepractice.matchrecorder.Damage;
import ga.strikepractice.misc.BotSumoRunnable;
import ga.strikepractice.misc.FirstOfApril;
import ga.strikepractice.utils.ItemFlagUtil;
import ga.strikepractice.utils.NPCUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.SoundManager;
import ga.strikepractice.utils.VersionUtil;

import net.citizensnpcs.api.event.DespawnReason;
import net.citizensnpcs.util.NMS;
import net.citizensnpcs.util.PlayerAnimation;

import org.bukkit.Bukkit;
import org.bukkit.EntityEffect;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@APIClass
public class CitizensNPC extends PracticeBot {
    private final StrikePractice plugin;

    public static final Map<UUID, CitizensNPC> npcMap = new ConcurrentHashMap<>();

    private static boolean teleportFix;
    final Location spawnLocation;
    public CombatTask combatTask;
    private boolean destroyed;

    public CitizensNPC(String name, String skinName, final Location spawnLocation) {
        if (SPDebugger.getDEBUG()) {
            SPDebugger.debug("Creating a new bot. Existing: " + npcMap.size());
        }
        this.plugin = StrikePractice.getInstance();
        this.spawnLocation = spawnLocation;
        this.npc = NPCUtil.getNPCRegistry().createNPC(EntityType.PLAYER, name);
        if (!this.plugin.getConfiguration().getBoolean("no-bot-skins")) {
            if (this.plugin.getConfiguration().getBoolean("always-same-skin")) {
                this.npc.data().set("player-skin-name", this.plugin.getConfiguration().getString("bot-skin"));
            } else {
                this.npc.data().set("player-skin-name", skinName);
            }
        }
        FirstOfApril.applyChickenSkin(this.npc);
        if (this.npc.isSpawned()) {
            this.npc.despawn();
        }
        (new BukkitRunnable() {
            int attempts = 0;

            public void run() {
                if (this.attempts++ == 100) {
                    this.cancel();
                }
                if (!(spawnLocation != null && spawnLocation.getWorld() != null
                        && spawnLocation.getChunk() != null)) {
                    return;
                }

                if (spawnLocation.getChunk().isLoaded()) {
                    CitizensNPC.this.npc.spawn(spawnLocation);
                    this.cancel();
                } else {
                    spawnLocation.getChunk().load();
                }
            }
        }).runTaskTimer(this.plugin, 0L, 2L);
        npcMap.put(this.npc.getUniqueId(), this);
    }

    public static void onEnable() {
        final StrikePractice plugin = StrikePractice.getInstance();
        teleportFix = plugin.getConfiguration().getBoolean("bot-teleport-error-fix");
        (new BukkitRunnable() {
            public void run() {
                try {
                    plugin.citizens = true;
                    if (plugin.getConfiguration().getBoolean("always-same-skin")) {
                        String botSkin = plugin.getConfiguration().getString("bot-skin");
                        Bukkit.getLogger().info("Spawning a test npc '" + botSkin
                                + "' to fetch npcs' skin. The npc will be removed in 10 seconds.");
                        CitizensNPC citizensNPC = new CitizensNPC(botSkin,
                                botSkin, plugin.practiceUtils.getLobby().subtract(0.0, 100.0, 0.0));
                        Scheduler.runLater(() -> {
                            if (!citizensNPC.isDestroyed()) {
                                citizensNPC.destroy();
                            }
                        },
                        100L);
                    }
                    PartyActionsManager.getPartyActionsManager().loadIcons(plugin);
                    new BotSumoRunnable(plugin);
                    Bukkit.getPluginManager().registerEvents(new CitizensListener(), plugin);
                } catch (Exception failure) {
                    failure.printStackTrace();
                    Bukkit.getLogger().warning(
                            "Citizens was not found (or not a working version). PvPBot and match playbacks are not available!");
                }
            }
        }).runTaskLater(plugin, 20L);
    }

    public static double getDamage(ItemStack item) {
        return VersionUtil.IS_13_PLUS ? getDamageNoId(item) : getDamageId(item);
    }

    public static double getDamageId(ItemStack item) {
        double damage;
        switch (item.getTypeId()) {
            case 256:
            case 271:
            case 274:
            case 286:
                damage = 3.0;
                break;
            case 257:
            case 268:
            case 275:
            case 277:
            case 283:
                damage = 4.0;
                break;
            case 258:
            case 272:
            case 278:
                damage = 5.0;
                break;
            case 259:
            case 260:
            case 261:
            case 262:
            case 263:
            case 264:
            case 265:
            case 266:
            case 269:
            case 280:
            case 281:
            case 282:
            case 284:
            default:
                damage = 1.0;
                break;
            case 267:
            case 279:
                damage = 6.0;
                break;
            case 270:
            case 273:
            case 285:
                damage = 2.0;
                break;
            case 276:
                damage = 7.0;
        }
        return damage;
    }

    public static double getDamageNoId(ItemStack item) {
        double damage;
        switch (item.getType().toString()) {
            case "WOOD_SWORD":
            case "GOLD_SWORD":
            case "DIAMOND_SPADE":
            case "IRON_PICKAXE":
            case "STONE_AXE":
                damage = 4.0;
                break;
            case "STONE_SWORD":
            case "DIAMOND_PICKAXE":
            case "IRON_AXE":
                damage = 5.0;
                break;
            case "IRON_SWORD":
            case "DIAMOND_AXE":
                damage = 6.0;
                break;
            case "DIAMOND_SWORD":
                damage = 7.0;
                break;
            case "STONE_SPADE":
            case "WOOD_PICKAXE":
            case "GOLD_PICKAXE":
                damage = 2.0;
                break;
            case "IRON_SPADE":
            case "STONE_PICKAXE":
            case "WOOD_AXE":
            case "GOLD_AXE":
                damage = 3.0;
                break;
            default:
                damage = 1.0;
        }
        return damage;
    }

    public boolean isSpawned() {
        return this.npc.isSpawned();
    }

    public void destroy(boolean skipRemoval) {
        if (!Bukkit.isPrimaryThread()) {
            Scheduler.runSync(() -> this.destroy(skipRemoval));
        }
        this.npc.despawn(DespawnReason.PLUGIN);
        if (!skipRemoval && !StrikePractice.getInstance().getConfiguration().getBoolean("bot-fast-destroy")) {
            this.destroy();
        } else {
            if (this.getBukkitEntity() != null) {
                this.getBukkitEntity().setHealth(20.0);
            }
            this.npc.destroy();
            this.destroyed = true;
            if (this.npc != null) {
                npcMap.remove(this.npc.getUniqueId());
            }
            this.npc = null;
            try {
                if ((!StrikePractice.disabling || !this.plugin.getConfiguration().getBoolean("no-bot-kick-on-stop"))
                        && !this.plugin.getConfiguration().getBoolean("no-bot-kick")) {
                    this.getBukkitEntity().kickPlayer("kicking buggy bot");
                    Bukkit.getLogger().info(
                            "Set no-bot-kick: true or no-bot-kick-on-stop: true to disable this (e.g if it causes issues)");
                }
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    public void destroy() {
        if (this.combatTask != null) {
            this.combatTask.destroyed = true;
        }
        if (this.destroyed) {
            return;
        }

        Location lobby = this.getBukkitEntity() != null ? this.getBukkitEntity().getLocation()
                : this.plugin.practiceUtils.getLobby();
        this.teleport(lobby.subtract(0.0, 100.0, 0.0));
        (new BukkitRunnable() {
            public void run() {
                if (CitizensNPC.this.npc != null) {
                    CitizensNPC.this.destroy(true);
                }
            }
        }).runTaskLater(this.plugin, 15L);
    }

    @Override
    public boolean isLegacy() {
        return true;
    }

    public void swingMainArm() {
        if (this.getBukkitEntity() == null) {
            return;
        }

        try {
            PlayerAnimation.ARM_SWING.play(this.getBukkitEntity());
        } catch (IllegalArgumentException ignored) {
        }
        if (VersionUtil.IS_13_PLUS && !Bukkit.isPrimaryThread()) {
            Scheduler.runSync(() -> Bukkit.getPluginManager()
                    .callEvent(new PlayerAnimationEvent(this.getBukkitEntity())));
        } else {
            Bukkit.getPluginManager().callEvent(new PlayerAnimationEvent(this.getBukkitEntity()));
        }
    }

    public void hurt(Damage damage) {
        this.getBukkitEntity().playEffect(EntityEffect.HURT);
        for (Entity entity : this.getBukkitEntity().getNearbyEntities(100.0, 100.0, 100.0)) {
            if (entity instanceof Player) {
                SoundManager.playSoundForPlayer((Player) entity, this.getBukkitEntity().getLocation(),
                        "HURT_FLESH", 0.7F, 1.0F);
            }
        }
        if (damage.isBurn()) {
            this.getBukkitEntity().setFireTicks(80);
        }
        try {
            Location location = this.getBukkitEntity().getLocation().add(0.0, 1.0, 0.0);
            StrikePractice.getInstance().getNMSProvider().getAccess().playDamageParticles(damage, location);
        } catch (Error ignored) {
        }
    }

    public void setVelocity(Vector vector) {
        if (this.npc != null && !this.destroyed) {
            this.getBukkitEntity().setVelocity(vector);
        }
    }

    public boolean teleport(Location location) {
        if (!(location != null && this.getBukkitEntity() != null)) {
            return false;
        }

        if (!(!teleportFix || !this.errorTeleport(location)
                && !this.errorTeleport(this.getBukkitEntity().getLocation()))) {
            return false;
        }

        if (!location.getChunk().isLoaded()) {
            location.getChunk().load();
        }
        try {
            try {
                this.npc.getNavigator().setTarget((Location) null);
                this.npc.getNavigator().setPaused(true);
            } catch (Exception ignored) {
            }
            this.npc.teleport(location, TeleportCause.PLUGIN);
            assumePose(this.getBukkitEntity(), location.getYaw(), location.getPitch());
            return true;
        } catch (Exception ignored) {
            Bukkit.getLogger().warning("Failed to teleport a NPC");
            return false;
        }
    }

    private boolean errorTeleport(Location location) {
        double nearestDistance = Double.MAX_VALUE;
        for (Player player : location.getWorld().getPlayers()) {
            if (player.getWorld() == location.getWorld()) {
                double distanceSquared = player.getLocation().distanceSquared(location);
                if (nearestDistance > distanceSquared) {
                    nearestDistance = distanceSquared;
                }
            }
        }
        return nearestDistance > 40000.0;
    }

    public boolean isDestroyed() {
        return this.destroyed;
    }

    public void startCombatTask(List<UUID> playerIds, Fight fight, CitizensNPC.Difficulty difficulty) {
        this.combatTask = new CombatTask(this, playerIds, fight, difficulty);
    }

    public void startCombatTask(
            List<UUID> playerIds, Fight fight, CitizensNPC.Difficulty difficulty, BattleKit kit) {
        this.combatTask = new CombatTask(this, playerIds, fight, difficulty, kit);
    }

    public static void assumePose(Entity entity, float yaw, float pitch) {
        try {
            NMS.look(entity, yaw, pitch);
        } catch (Exception failure) {
            if (SPDebugger.getDEBUG()) {
                SPDebugger.debug("Failed to assume pose (bots)");
                failure.printStackTrace();
            }
        }
    }

    @APIClass
    public enum Difficulty {
        EASY, NORMAL, HARD, HACKER, CUSTOM;

        private final String displayName;
        private final ItemStack icon;
        private final double reach;

        Difficulty() {
            StrikePractice plugin = StrikePractice.getInstance();
            this.icon = ItemFlagUtil.hideAllFlags((ItemStack) plugin.getConfiguration()
                    .getAs("bot-difficulty." + this.name().toLowerCase() + ".icon", ItemStack.class));
            this.reach = plugin.getConfiguration()
                    .getDouble("bot-difficulty." + this.name().toLowerCase() + ".reach");
            if (this.icon != null) {
                if (this.icon.hasItemMeta() && this.icon.getItemMeta().hasDisplayName()) {
                    this.displayName = this.icon.getItemMeta().getDisplayName();
                } else {
                    this.displayName = this.name();
                }
            } else {
                this.displayName = this.name();
            }
        }

        public String getDisplayName() {
            return this.displayName != null ? this.displayName : this.toString();
        }

        public double getReach() {
            return this.reach;
        }

        public ItemStack getIcon() {
            return this.icon;
        }

        public static CitizensNPC.Difficulty of(String name) {
            try {
                return valueOf(name.toUpperCase(Locale.ENGLISH));
            } catch (Exception ignored) {
                return CUSTOM;
            }
        }
    }
}
