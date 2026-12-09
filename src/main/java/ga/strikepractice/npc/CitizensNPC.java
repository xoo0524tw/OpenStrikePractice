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

    public CitizensNPC(String var1, String var2, final Location var3) {
        if (SPDebugger.getDEBUG()) {
            SPDebugger.debug("Creating a new bot. Existing: " + npcMap.size());
        }
        this.plugin = StrikePractice.getInstance();
        this.spawnLocation = var3;
        this.npc = NPCUtil.getNPCRegistry().createNPC(EntityType.PLAYER, var1);
        if (!this.plugin.getConfiguration().getBoolean("no-bot-skins")) {
            if (this.plugin.getConfiguration().getBoolean("always-same-skin")) {
                this.npc
                        .data()
                        .set(
                                "player-skin-name",
                                this.plugin.getConfiguration().getString("bot-skin"));
            } else {
                this.npc.data().set("player-skin-name", var2);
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
                        if (var3 != null && var3.getWorld() != null && var3.getChunk() != null) {
                            if (var3.getChunk().isLoaded()) {
                                CitizensNPC.this.npc.spawn(var3);
                                this.cancel();
                            } else {
                                var3.getChunk().load();
                            }
                        }
                    }
                })
                .runTaskTimer(this.plugin, 0L, 2L);
        npcMap.put(this.npc.getUniqueId(), this);
    }

    public static void onEnable() {
        final StrikePractice var0 = StrikePractice.getInstance();
        teleportFix = var0.getConfiguration().getBoolean("bot-teleport-error-fix");
        (new BukkitRunnable() {

                    public void run() {
                        try {
                            var0.citizens = true;
                            if (var0.getConfiguration().getBoolean("always-same-skin")) {
                                String var1 = var0.getConfiguration().getString("bot-skin");
                                Bukkit.getLogger()
                                        .info(
                                                "Spawning a test npc '"
                                                        + var1
                                                        + "' to fetch npcs' skin. The npc will be removed in 10 seconds.");
                                CitizensNPC var2 =
                                        new CitizensNPC(
                                                var1,
                                                var1,
                                                var0.practiceUtils
                                                        .getLobby()
                                                        .subtract(0.0, 100.0, 0.0));
                                Scheduler.runLater(
                                        () -> {
                                            if (!var2.isDestroyed()) {
                                                var2.destroy();
                                            }
                                        },
                                        100L);
                            }
                            PartyActionsManager.getPartyActionsManager().loadIcons(var0);
                            new BotSumoRunnable(var0);
                            Bukkit.getPluginManager().registerEvents(new CitizensListener(), var0);
                        } catch (Exception var3) {
                            var3.printStackTrace();
                            Bukkit.getLogger()
                                    .warning(
                                            "Citizens was not found (or not a working version). PvPBot and match playbacks are not available!");
                        }
                    }
                })
                .runTaskLater(var0, 20L);
    }

    public static double getDamage(ItemStack var0) {
        return VersionUtil.IS_13_PLUS ? getDamageNoId(var0) : getDamageId(var0);
    }

    public static double getDamageId(ItemStack var0) {
        double var1;
        switch (var0.getTypeId()) {
            case 256:
            case 271:
            case 274:
            case 286:
                var1 = 3.0;
                break;
            case 257:
            case 268:
            case 275:
            case 277:
            case 283:
                var1 = 4.0;
                break;
            case 258:
            case 272:
            case 278:
                var1 = 5.0;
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
                var1 = 1.0;
                break;
            case 267:
            case 279:
                var1 = 6.0;
                break;
            case 270:
            case 273:
            case 285:
                var1 = 2.0;
                break;
            case 276:
                var1 = 7.0;
        }
        return var1;
    }

    public static double getDamageNoId(ItemStack var0) {
        double var1;
        switch (var0.getType().toString()) {
            case "WOOD_SWORD":
            case "GOLD_SWORD":
            case "DIAMOND_SPADE":
            case "IRON_PICKAXE":
            case "STONE_AXE":
                var1 = 4.0;
                break;
            case "STONE_SWORD":
            case "DIAMOND_PICKAXE":
            case "IRON_AXE":
                var1 = 5.0;
                break;
            case "IRON_SWORD":
            case "DIAMOND_AXE":
                var1 = 6.0;
                break;
            case "DIAMOND_SWORD":
                var1 = 7.0;
                break;
            case "STONE_SPADE":
            case "WOOD_PICKAXE":
            case "GOLD_PICKAXE":
                var1 = 2.0;
                break;
            case "IRON_SPADE":
            case "STONE_PICKAXE":
            case "WOOD_AXE":
            case "GOLD_AXE":
                var1 = 3.0;
                break;
            default:
                var1 = 1.0;
        }
        return var1;
    }

    public boolean isSpawned() {
        return this.npc.isSpawned();
    }

    public void destroy(boolean var1) {
        if (!Bukkit.isPrimaryThread()) {
            Scheduler.runSync(() -> this.destroy(var1));
        }
        this.npc.despawn(DespawnReason.PLUGIN);
        if (!var1
                && !StrikePractice.getInstance()
                        .getConfiguration()
                        .getBoolean("bot-fast-destroy")) {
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
                if ((!StrikePractice.disabling
                                || !this.plugin
                                        .getConfiguration()
                                        .getBoolean("no-bot-kick-on-stop"))
                        && !this.plugin.getConfiguration().getBoolean("no-bot-kick")) {
                    this.getBukkitEntity().kickPlayer("kicking buggy bot");
                    Bukkit.getLogger()
                            .info(
                                    "Set no-bot-kick: true or no-bot-kick-on-stop: true to disable this (e.g if it causes issues)");
                }
            } catch (Exception var3) {
            }
        }
    }

    @Override
    public void destroy() {
        if (this.combatTask != null) {
            this.combatTask.destroyed = true;
        }
        if (!this.destroyed) {
            Location var1 =
                    this.getBukkitEntity() != null
                            ? this.getBukkitEntity().getLocation()
                            : this.plugin.practiceUtils.getLobby();
            this.teleport(var1.subtract(0.0, 100.0, 0.0));
            (new BukkitRunnable() {

                        public void run() {
                            if (CitizensNPC.this.npc != null) {
                                CitizensNPC.this.destroy(true);
                            }
                        }
                    })
                    .runTaskLater(this.plugin, 15L);
        }
    }

    @Override
    public boolean isLegacy() {
        return true;
    }

    public void swingMainArm() {
        if (this.getBukkitEntity() != null) {
            try {
                PlayerAnimation.ARM_SWING.play(this.getBukkitEntity());
            } catch (IllegalArgumentException var2) {
            }
            if (VersionUtil.IS_13_PLUS && !Bukkit.isPrimaryThread()) {
                Scheduler.runSync(
                        () ->
                                Bukkit.getPluginManager()
                                        .callEvent(
                                                new PlayerAnimationEvent(this.getBukkitEntity())));
            } else {
                Bukkit.getPluginManager()
                        .callEvent(new PlayerAnimationEvent(this.getBukkitEntity()));
            }
        }
    }

    public void hurt(Damage var1) {
        this.getBukkitEntity().playEffect(EntityEffect.HURT);
        for (Entity var3 : this.getBukkitEntity().getNearbyEntities(100.0, 100.0, 100.0)) {
            if (var3 instanceof Player) {
                SoundManager.playSoundForPlayer(
                        (Player) var3,
                        this.getBukkitEntity().getLocation(),
                        "HURT_FLESH",
                        0.7F,
                        1.0F);
            }
        }
        if (var1.isBurn()) {
            this.getBukkitEntity().setFireTicks(80);
        }
        try {
            Location var5 = this.getBukkitEntity().getLocation().add(0.0, 1.0, 0.0);
            StrikePractice.getInstance()
                    .getNMSProvider()
                    .getAccess()
                    .playDamageParticles(var1, var5);
        } catch (Error var4) {
        }
    }

    public void setVelocity(Vector var1) {
        if (this.npc != null && !this.destroyed) {
            this.getBukkitEntity().setVelocity(var1);
        }
    }

    public boolean teleport(Location var1) {
        if (var1 != null && this.getBukkitEntity() != null) {
            if (!teleportFix
                    || !this.errorTeleport(var1)
                            && !this.errorTeleport(this.getBukkitEntity().getLocation())) {
                if (!var1.getChunk().isLoaded()) {
                    var1.getChunk().load();
                }
                try {
                    try {
                        this.npc.getNavigator().setTarget((Location) null);
                        this.npc.getNavigator().setPaused(true);
                    } catch (Exception var3) {
                    }
                    this.npc.teleport(var1, TeleportCause.PLUGIN);
                    assumePose(this.getBukkitEntity(), var1.getYaw(), var1.getPitch());
                    return true;
                } catch (Exception var4) {
                    Bukkit.getLogger().warning("Failed to teleport a NPC");
                    return false;
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private boolean errorTeleport(Location var1) {
        double var2 = Double.MAX_VALUE;
        for (Player var5 : var1.getWorld().getPlayers()) {
            if (var5.getWorld() == var1.getWorld()) {
                double var6 = var5.getLocation().distanceSquared(var1);
                if (var2 > var6) {
                    var2 = var6;
                }
            }
        }
        return var2 > 40000.0;
    }

    public boolean isDestroyed() {
        return this.destroyed;
    }

    public void startCombatTask(List<UUID> var1, Fight var2, CitizensNPC.Difficulty var3) {
        this.combatTask = new CombatTask(this, var1, var2, var3);
    }

    public void startCombatTask(
            List<UUID> var1, Fight var2, CitizensNPC.Difficulty var3, BattleKit var4) {
        this.combatTask = new CombatTask(this, var1, var2, var3, var4);
    }

    public static void assumePose(Entity var0, float var1, float var2) {
        try {
            NMS.look(var0, var1, var2);
        } catch (Exception var4) {
            if (SPDebugger.getDEBUG()) {
                SPDebugger.debug("Failed to assume pose (bots)");
                var4.printStackTrace();
            }
        }
    }

    @APIClass
    public enum Difficulty {
        EASY,
        NORMAL,
        HARD,
        HACKER,
        CUSTOM;

        private final String displayName;

        private final ItemStack icon;

        private final double reach;

        Difficulty() {
            StrikePractice var3 = StrikePractice.getInstance();
            this.icon =
                    ItemFlagUtil.hideAllFlags(
                            (ItemStack)
                                    var3.getConfiguration()
                                            .getAs(
                                                    "bot-difficulty."
                                                            + this.name().toLowerCase()
                                                            + ".icon",
                                                    ItemStack.class));
            this.reach =
                    var3.getConfiguration()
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

        public static CitizensNPC.Difficulty of(String var0) {
            try {
                return valueOf(var0.toUpperCase(Locale.ENGLISH));
            } catch (Exception var2) {
                return CUSTOM;
            }
        }
    }
}
