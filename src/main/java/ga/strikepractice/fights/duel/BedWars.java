package ga.strikepractice.fights.duel;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.api.StrikePracticeAPI;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.Fight;
import ga.strikepractice.fights.botduel.BotDuel;
import ga.strikepractice.fights.party.partyfights.PartyFFA;
import ga.strikepractice.fights.party.partyfights.PartySplit;
import ga.strikepractice.fights.party.partyfights.PartyVsBots;
import ga.strikepractice.fights.party.partyfights.PartyVsParty;
import ga.strikepractice.playerkits.kiteditor.KitEditorGUI;
import ga.strikepractice.utils.Countdown;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;
import ga.strikepractice.utils.SerializableLocation;
import ga.strikepractice.utils.SoundManager;
import ga.strikepractice.utils.Teleporter;
import ga.strikepractice.utils.VersionUtil;

import kotlin.Pair;
import kotlin.collections.ArraysKt;
import kotlin.collections.SetsKt;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.StringsKt;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Damageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.player.PlayerBedEnterEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.metadata.Metadatable;
import org.bukkit.plugin.Plugin;
import org.bukkit.projectiles.ProjectileSource;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

public final class BedWars implements Listener {
    public static final BedWars.Companion Companion = new BedWars.Companion();
    private static final Material[] COLORABLE_MATERIALS;

    private final void checkReloadArrows(Player var1) {
        StrikePractice var2 = StrikePractice.getInstance();
        SPDebugger.Companion var3 = SPDebugger.Companion;
        boolean var4 = false;
        SPDebugger.debug("Checking if " + var1.getName() + " needs arrows in /battlekit bedwars");
        Boolean var33 = var2.getConfiguration().getBoolean("bedwars-reload-arrows");
        if (var33) {
            BattleKit var16 = BattleKit.getCurrentKit((Metadatable) var1);
            if ((var16 != null ? var16.isBedwars() : false)
                    || (var16 != null ? var16.isBridges() : false)) {
                ItemStack[] var34 = var1.getInventory().getContents();
                Object[] var18 = var34;
                int var7 = 0;
                boolean var35;
                label83:
                {
                    for (int var8 = var18.length; var7 < var8; var7++) {
                        Object var9 = var18[var7];
                        ItemStack var10 = (ItemStack) var9;
                        if ((var10 != null ? var10.getType() : null) == Material.BOW) {
                            var35 = true;
                            break label83;
                        }
                    }
                    var35 = false;
                }
                var4 = var35;
                ItemStack[] var36 = var1.getInventory().getContents();
                Object[] var20 = var36;
                int var25 = 0;
                boolean var37;
                label72:
                {
                    for (int var27 = var20.length; var25 < var27; var25++) {
                        Object var28 = var20[var25];
                        ItemStack var29 = (ItemStack) var28;
                        if ((var29 != null ? var29.getType() : null) == Material.ARROW) {
                            var37 = true;
                            break label72;
                        }
                    }
                    var37 = false;
                }
                boolean var19 = var37;
                SPDebugger.debug(var1.getName() + " hasBow=" + var4 + ", hasArrow=" + var19 + 32);
                if (var4 && !var19) {
                    PlayerInventory var39 = var1.getInventory();
                    ItemStack[] var22 = new ItemStack[] {new ItemStack(Material.ARROW)};
                    var39.addItem(var22);
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public final void onEntityShootBow(EntityShootBowEvent e) {
        if (e.getProjectile() instanceof Projectile) {
            Entity var10000 = e.getProjectile();
            Intrinsics.checkNotNull(
                    var10000, "null cannot be cast to non-null type org.bukkit.entity.Projectile");
            ProjectileSource var2 = ((Projectile) var10000).getShooter();
            if (var2 instanceof Player) {
                Scheduler.runLater(() -> BedWars.reloadArrowsIfOnline(var2, this), 100L);
            }
        }
    }

    @EventHandler
    public final void onBlockBreak(BlockBreakEvent e) {
        SPDebugger.Companion var2 = SPDebugger.Companion;
        SPDebugger.trace(
                e.getPlayer().getName()
                        + " broke "
                        + e.getBlock().getType().name()
                        + 47
                        + ItemStackUtil.getBlockTypeName(e.getBlock()));
        if (!StringsKt.contains(ItemStackUtil.getBlockTypeName(e.getBlock()), "BED", false)) {
            Block var78 = e.getBlock();
            if ((var78 != null ? var78.getType() : null) != Material.DRAGON_EGG) {
                return;
            }
        }
        SPDebugger.debug(e.getPlayer().getName() + " broke bed/dragon egg");
        Player var28 = e.getPlayer();
        if (!StrikePractice.getInstance().getSpectatorHandler().isSpectator(var28)) {
            AbstractFight var30 = (AbstractFight) AbstractFight.getCurrentFight(var28);
            if (var30 == null) {
                SPDebugger.debug(
                        "No fight found for " + var28.getName() + " but they broke a bed??");
            } else {
                BattleKit var80 = var30.getKit();
                if (var80 != null ? !var80.isBedwars() : true) {
                    var80 = var30.getKit();
                    if (var80 != null ? !var80.isBridges() : true) {
                        return;
                    }
                }
                if (!var30.hasStarted()) {
                    SPDebugger.debug(
                            var28.getName()
                                    + " broke bed but fight has not started yet, cancelling");
                    e.setCancelled(true);
                } else {
                    if (var30.getKit().isBridges()) {
                        e.setCancelled(true);
                        BedWars.Companion var82 = Companion;
                        Location var10001 = e.getBlock().getLocation();
                        var82.tryScoreAtOpponentBase(var10001, var28);
                    } else {
                        SPDebugger.debug(e.getPlayer().getName() + " broke bed in *real* bedwars");
                        BedWars.Companion var84 = Companion;
                        int var33 = var84.getTeamNumber(var28, var30);
                        Pair var36 = Companion.getSpawnPair(var28, var30);
                        Location var39 = (Location) var36.component1();
                        Location var7 = (Location) var36.component2();
                        Location var8 = e.getBlock().getLocation();
                        if (var8.distanceSquared(var39) < var8.distanceSquared(var7)) {
                            SPDebugger.debug(
                                    e.getPlayer().getName() + " broke their own bed in bedwars");
                            e.setCancelled(true);
                            return;
                        }
                        if (var33 == 1) {
                            if (var30.isBed2Broken()) {
                                return;
                            }
                            var30.setBed2Broken(true);
                            SPDebugger.debug(e.getPlayer().getName() + " broke bed2");
                        } else {
                            if (var30.isBed1Broken()) {
                                return;
                            }
                            var30.setBed1Broken(true);
                            SPDebugger.debug(e.getPlayer().getName() + " broke bed1");
                        }
                        SPDebugger.debug(
                                e.getPlayer().getName()
                                        + " broke bed for first time in this fight");
                        SoundManager.playSound(var28, "bedwars-bed-break");
                        StrikePractice var44 = StrikePractice.getInstance();
                        List var48 =
                                var44.getConfiguration()
                                        .getStringList("bedwars-bed-break-commands");
                        List var88 = var30.getOpponents(var28);
                        Iterable var52 = var88;
                        for (Object var14 : var52) {
                            String var15 = (String) var14;
                            Player var17 = Bukkit.getPlayer(var15);
                            if (var17 != null) {
                                SoundManager.playSound(var17, "bedwars-bed-break");
                                var44.sendTitle(
                                        (CommandSender) var17,
                                        "bed-broken-title",
                                        "bed-broken-subtitle");
                            }
                            if (var48 != null && !var48.isEmpty()) {
                                Iterable var18 = var48;
                                for (Object var21 : var18) {
                                    String var22 = (String) var21;
                                    CommandSender var89 = (CommandSender) Bukkit.getConsoleSender();
                                    String var93 =
                                            StringsKt.replace(var22, "<target>", var15, false);
                                    String var10003 = var28.getName();
                                    Bukkit.dispatchCommand(
                                            var89,
                                            StringsKt.replace(var93, "<player>", var10003, false));
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @EventHandler
    public final void onItemSpawn(ItemSpawnEvent e) {
        if (!ga.strikepractice.utils.PlayerInventory.Companion.isInventoryModDisabled()) {
            if (ItemStackUtil.isBed(e.getEntity().getItemStack())) {
                SPDebugger.debug("Cancelled bed item spawn");
                e.setCancelled(true);
            }
        }
    }

    @EventHandler
    public final void onPlayerPortal(PlayerPortalEvent e) {
        Player var2 = e.getPlayer();
        Fight var3 = AbstractFight.getCurrentFight(var2);
        SPDebugger.Companion var4 = SPDebugger.Companion;
        boolean var5 = false;
        SPDebugger.debug(var2.getName() + " entered portal");
        if (var3 != null || StrikePractice.getInstance().getSpectatorHandler().isSpectator(var2)) {
            e.setCancelled(true);
        }
        boolean var29;
        label40:
        {
            if (var3 != null) {
                BattleKit var28 = var3.getKit();
                if (var28 != null) {
                    var29 = var28.isBridges();
                    break label40;
                }
            }
            var29 = false;
        }
        if (var29) {
            var4 = SPDebugger.Companion;
            var5 = false;
            SPDebugger.debug(var2.getName() + " entered portal in the bridge");
            BedWars.Companion var31 = Companion;
            Location var10001 = var2.getLocation();
            if (!var31.tryScoreAtOpponentBase(var10001, var2)) {
                var4 = SPDebugger.Companion;
                var5 = false;
                SPDebugger.debug(
                        var2.getName()
                                + " bridges portal win failed to handle (See above), Respawning..");
                Companion.respawn(var2, var3);
            } else {
                var4 = SPDebugger.Companion;
                var5 = false;
                SPDebugger.debug(var2.getName() + " handle win handled");
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public final void onEntityExplode(EntityExplodeEvent e) {
        e.blockList().removeIf(var0 -> var0 != null && var0.getType() == Material.BED_BLOCK);
    }

    @EventHandler(ignoreCancelled = true)
    public final void onDamage(EntityDamageEvent e) {
        if (e.getEntity() instanceof Damageable) {
            Entity var10000 = e.getEntity();
            Intrinsics.checkNotNull(
                    var10000, "null cannot be cast to non-null type org.bukkit.entity.Damageable");
            double var2 = ((Damageable) var10000).getHealth();
            if (e.getFinalDamage() >= var2 && e.getEntity() instanceof Player) {
                var10000 = e.getEntity();
                Intrinsics.checkNotNull(
                        var10000, "null cannot be cast to non-null type org.bukkit.entity.Player");
                Player var4 = (Player) var10000;
                Fight var5 = StrikePractice.getAPI().getFight(var4);
                if (var5 != null
                        && !var5.hasEnded()
                        && var5.getKit() != null
                        && (var5.getKit().isBedwars() || var5.getKit().isBridges())) {
                    SPDebugger.debug(
                            var4.getName()
                                    + " would have died finalDamage="
                                    + e.getFinalDamage()
                                    + " health="
                                    + var2
                                    + " but kit has bedwars enabled");
                    if (!Companion.handleDeath(var4, null)) {
                        e.setCancelled(true);
                    }
                }
            }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public final void onPlayerBedEnter(PlayerBedEnterEvent e) {
        BattleKit var2 = StrikePractice.getAPI().getKit(e.getPlayer());
        if ((var2 != null ? var2.isBedwars() : false)
                || (var2 != null ? var2.isBridges() : false)) {
            e.setCancelled(true);
            SPDebugger.debug("StrikePractice cancelled sleeping in bed with the kit.");
        }
    }

    private static final void reloadArrowsIfOnline(ProjectileSource var0, BedWars this$0) {
        if (((Player) var0).isOnline()) {
            this$0.checkReloadArrows((Player) var0);
        }
    }

    private static final boolean handleDeath(Function1 $tmp0, Object var1) {
        return (Boolean) $tmp0.invoke(var1);
    }

    public static final ChatColor getTeamColor(Player var0) {
        return Companion.getTeamColor(var0);
    }

    public static final ChatColor getOpponentColor(Player var0) {
        return Companion.getOpponentColor(var0);
    }

    public static final void colorArmorAndItems(Player var0) {
        Companion.colorArmorAndItems(var0);
    }

    public static final boolean handleDeath(Player var0, Fight var1) {
        return Companion.handleDeath(var0, var1);
    }

    public static final void respawn(Player var0, Fight var1) {
        Companion.respawn(var0, var1);
    }

    public static final Location getOwnSpawn(Player var0, Fight var1) {
        return Companion.getOwnSpawn(var0, var1);
    }

    public static final int getTeamNumber(Player var0, Fight var1) {
        return Companion.getTeamNumber(var0, var1);
    }

    public static final boolean handleDeathDefault(Player var0) {
        return Companion.handleDeathDefault(var0);
    }

    public static final void respawnDefault(Player var0) {
        Companion.respawnDefault(var0);
    }

    static {
        Material[] var0 = new Material[] {Material.WOOL, Material.STAINED_CLAY};
        COLORABLE_MATERIALS = var0;
    }

    public static final class Companion {
        private Companion() {}

        public final ChatColor getTeamColor(Player p) {
            boolean var2 = this.getTeamNumber(p, AbstractFight.getCurrentFight(p)) == 1;
            return var2 ? ChatColor.BLUE : ChatColor.RED;
        }

        public final ChatColor getOpponentColor(Player p) {
            boolean var2 = this.getTeamNumber(p, AbstractFight.getCurrentFight(p)) == 1;
            return !var2 ? ChatColor.BLUE : ChatColor.RED;
        }

        public final void colorArmorAndItems(Player p) {
            Fight var10000 = AbstractFight.getCurrentFight(p);
            if (var10000 != null) {
                Fight var2 = var10000;
                boolean var3 = this.getTeamNumber(p, var2) == 1;
                Color var4 = var3 ? Color.BLUE : Color.RED;
                int var5 = var3 ? 11 : 14;
                StrikePractice var6 = StrikePractice.getInstance();
                PlayerInventory var7 = p.getInventory();
                PlayerInventory var8 = var7;
                ItemStack[] var53 = var8.getArmorContents();
                Object[] var10 = var53;
                int var12 = 0;
                for (int var13 = var10.length; var12 < var13; var12++) {
                    Object var14 = var10[var12];
                    ItemStack var15 = (ItemStack) var14;
                    if ((var15 != null ? var15.getItemMeta() : null) instanceof LeatherArmorMeta) {
                        ItemMeta var54 = var15.getItemMeta();
                        Intrinsics.checkNotNull(
                                var54,
                                "null cannot be cast to non-null type org.bukkit.inventory.meta.LeatherArmorMeta");
                        LeatherArmorMeta var17 = (LeatherArmorMeta) var54;
                        LeatherArmorMeta var18 = var17;
                        LeatherArmorMeta var19 = var18;
                        ItemStack var20 = var15;
                        var19.setColor(var4);
                        var20.setItemMeta((ItemMeta) var18);
                    }
                }
                boolean var26 =
                        VersionUtil.IS_13_PLUS
                                && !var6.getConfiguration()
                                        .getBoolean("disable-colored-items-hack");
                ItemStack[] var55 = var8.getContents();
                Object[] var27 = var55;
                boolean var30 = false;
                Object[] var33 = var27;
                ArrayList var36 = new ArrayList();
                int var41 = 0;
                for (int var43 = var33.length; var41 < var43; var41++) {
                    Object var45 = var33[var41];
                    ItemStack var47 = (ItemStack) var45;
                    if (ArraysKt.contains(
                            BedWars.COLORABLE_MATERIALS, var47 != null ? var47.getType() : null)) {
                        var36.add(var45);
                    }
                }
                List var28 = var36;
                var30 = false;
                for (Object var37 : var28) {
                    ItemStack var40 = (ItemStack) var37;
                    SPDebugger.Companion var44 = SPDebugger.Companion;
                    if (var44.getDEBUG()) {
                        StringBuilder var48;
                        Logger var50;
                        StringBuilder var57;
                        String var59;
                        label88:
                        {
                            Logger var56 = Bukkit.getLogger();
                            var48 = new StringBuilder().append("[SP DEBUG] ");
                            var50 = var56;
                            var57 = new StringBuilder().append("colorable item detected: ");
                            if (var40 != null) {
                                Material var10001 = var40.getType();
                                if (var10001 != null) {
                                    var59 = var10001.name();
                                    break label88;
                                }
                            }
                            var59 = null;
                        }
                        String var22 =
                                var57.append(var59)
                                        .append(" (")
                                        .append(var40 != null ? var40.getDurability() : null)
                                        .append(')')
                                        .toString();
                        var50.info(var48.append(var22).toString());
                    }
                    if (var26) {
                        applyTeamColor(var4, var40);
                    } else {
                        var40.setDurability((short) var5);
                    }
                }
                if (var26) {
                    ItemStack var29 = var6.getNMSProvider().getAccess().getItemInOffHand(p);
                    if (var29 != null
                            && ArraysKt.contains(BedWars.COLORABLE_MATERIALS, var29.getType())) {
                        SPDebugger.debug(
                                "colorable item detected in offhand: "
                                        + var29.getType().name()
                                        + " ("
                                        + var29.getDurability()
                                        + 41);
                        var6.getNMSProvider()
                                .getAccess()
                                .setItemInOffHand(p, applyTeamColor(var4, var29));
                    }
                }
                p.updateInventory();
            }
        }

        public final boolean handleDeath(Player p, Fight var2) {
            int var3 = this.getTeamNumber(p, var2);
            if (var2 != null && ((AbstractFight) var2).getKit() != null) {
                if (((AbstractFight) var2).getKit().isBridges()) {
                    this.respawn(p, var2);
                } else if (((AbstractFight) var2).getKit().isBedwars()) {
                    if (var3 == 1 && ((AbstractFight) var2).isBed1Broken()) {
                        return true;
                    }
                    if (var3 == 2 && ((AbstractFight) var2).isBed2Broken()) {
                        return true;
                    }
                    SPDebugger.debug(
                            p.getName()
                                    + " died in bedwars but bed is not broken. ownSpawn="
                                    + var3
                                    + ", fight="
                                    + var2);
                    this.respawn(p, var2);
                }
            }
            return false;
        }

        public final void respawn(Player p, Fight var2) {
            if (var2 != null && var2.getKit() != null) {
                StrikePractice var3 = StrikePractice.getInstance();
                SPDebugger.Companion var4 = SPDebugger.Companion;
                SPDebugger.debug("#respawn " + p.getName() + " called (bedwars or similar)");
                if (var3.getSpectatorHandler().isSpectator(p)) {
                    SPDebugger.debug(
                            "Almost respawned spectator in bedwars (or similar)? Fight="
                                    + var2
                                    + ", name="
                                    + p.getName());
                    return;
                }
                KitEditorGUI.KitEditorSession var10 =
                        KitEditorGUI.selectedKits.get(p.getUniqueId());
                BattleKit var12 = var2.getKit();
                if (var12 != null) {
                    if (var2.hasEnded()) {
                        var3.getSpectatorHandler().removeSpectator(p, false);
                        var3.clear(p, true, true);
                        return;
                    }
                    Bukkit.getScheduler()
                            .runTaskLater(
                                    (Plugin) var3,
                                    () -> respawnPlayer(var2, p, var12, var3, var10),
                                    2L);
                }
            }
        }

        private final boolean tryScoreAtOpponentBase(Location var1, Player var2) {
            StrikePracticeAPI var3 = StrikePractice.getAPI();
            Fight var4 = var3.getFight(var2);
            if (var4 != null) {
                if (var4 instanceof PartyFFA) {
                    var3.forceWinRound(var2);
                    return true;
                }
                Pair var5 = this.getSpawnPair(var2, var4);
                Location var6 = (Location) var5.component1();
                Location var7 = (Location) var5.component2();
                if (var1.distanceSquared(var6) > var1.distanceSquared(var7)) {
                    var3.forceWinRound(var2);
                    return true;
                }
                SPDebugger.debug(
                        var2.getName()
                                + " broke their own bed/jumped in their own portal? ownLoc = "
                                + new SerializableLocation(var6).toReadableString()
                                + "opponent = "
                                + new SerializableLocation(var7).toReadableString());
            }
            return false;
        }

        private final Pair<Location, Location> getSpawnPair(Player var1, Fight var2) {
            Location var3 = this.getOwnSpawn(var1, var2);
            Location var4 = var2.getArena().getLoc1();
            if (var3.distanceSquared(var2.getArena().getLoc1()) < 1.0) {
                var4 = var2.getArena().getLoc2();
            }
            if (Intrinsics.areEqual(var3, var4)) {
                Bukkit.getLogger()
                        .warning(
                                "pos1 pos2 locations in bedwars/briges are the same?? fight="
                                        + var2
                                        + ", arena="
                                        + var2.getArena());
            }
            return new Pair(var3, var4);
        }

        public final Location getOwnSpawn(Player p, Fight fight) {
            Location var10000;
            switch (this.getTeamNumber(p, fight)) {
                case 1:
                    var10000 = fight.getArena().getLoc1();
                    break;
                case 2:
                    var10000 = fight.getArena().getLoc2();
                    break;
                default:
                    throw new IllegalArgumentException(
                            p.getName() + " invalid spawnpoint number " + fight);
            }
            var10000 = var10000.clone();
            return var10000;
        }

        public final int getTeamNumber(Player p, Fight var2) {
            int var10000;
            if (var2 instanceof Duel) {
                if (Intrinsics.areEqual(((Duel) var2).getP1(), p.getName())) {
                    var10000 = 1;
                } else {
                    if (!Intrinsics.areEqual(((Duel) var2).getP2(), p.getName())) {
                        throw new IllegalArgumentException(
                                p.getName() + " is not in the fight " + var2);
                    }
                    var10000 = 2;
                }
            } else {
                var10000 =
                        var2 instanceof PartySplit
                                ? (((PartySplit) var2).getAlive1().contains(p.getName()) ? 1 : 2)
                                : (var2 instanceof PartyVsParty
                                        ? (((PartyVsParty) var2)
                                                        .getPartyAlive1()
                                                        .contains(p.getName())
                                                ? 1
                                                : 2)
                                        : (Bukkit.getPlayer(p.getUniqueId()) == null
                                                ? 2
                                                : (var2 instanceof BotDuel
                                                        ? 1
                                                        : (var2 instanceof PartyVsBots
                                                                ? 1
                                                                : (StrikePractice.random
                                                                                .nextBoolean()
                                                                        ? 1
                                                                        : 2)))));
            }
            return var10000;
        }

        public final boolean handleDeathDefault(Player p) {
            return this.handleDeath(p, null);
        }

        public final void respawnDefault(Player p) {
            this.respawn(p, null);
        }

        private static final ItemStack applyTeamColor(Color var0, ItemStack var1) {
            Color var2 = var0;
            if (Intrinsics.areEqual(var2, Color.BLUE)) {
                ItemStackUtil.setType(
                        var1,
                        StringsKt.contains(var1.getType().name(), "WOOL", false)
                                ? "BLUE_WOOL"
                                : "BLUE_TERRACOTTA");
            } else if (Intrinsics.areEqual(var2, Color.RED)) {
                ItemStackUtil.setType(
                        var1,
                        StringsKt.contains(var1.getType().name(), "WOOL", false)
                                ? "RED_WOOL"
                                : "RED_TERRACOTTA");
            }
            return var1;
        }

        private static final void updateInventory(Player $p) {
            $p.updateInventory();
        }

        private static final void respawnWithKit(
                Player var0,
                Location var1,
                BattleKit var2,
                KitEditorGUI.KitEditorSession var3,
                Fight var4,
                StrikePractice var5) {
            var0.setFallDistance(0.0F);
            Teleporter.teleport(var0, var1, false);
            BattleKit var6 = null;
            if ((var2.isEditable() || var2.getMergedEditor() != null)
                    && var3 != null
                    && var3.getFight() == var4) {
                var6 =
                        var5.getPlayerKitsHandler()
                                .getPlayerKits(var0)
                                .getEditedKit(var3.getKitName());
            }
            if (var6 == null) {
                var6 = var2;
            }
            var2.giveKitStuff(var0, var6);
            Bukkit.getScheduler().runTaskLater((Plugin) var5, () -> updateInventory(var0), 2L);
        }

        private static final void finishRespawn(
                Player $p,
                StrikePractice var1,
                Fight var2,
                Location $to,
                BattleKit var4,
                KitEditorGUI.KitEditorSession var5) {
            if ($p.isOnline()) {
                var1.getSpectatorHandler().removeSpectator($p, false);
                if (!var2.hasEnded()) {
                    respawnWithKit($p, $to, var4, var5, var2, var1);
                }
            }
        }

        private static final void respawnPlayer(
                Fight var0,
                Player $p,
                BattleKit var2,
                StrikePractice var3,
                KitEditorGUI.KitEditorSession var4) {
            if (!var0.hasEnded()) {
                Location var5 = BedWars.Companion.getOwnSpawn($p, var0);
                Block var6 = var5.clone().subtract(0.0, 1.0, 0.0).getBlock();
                if (var6.getType() != null && var6.getType().isSolid()) {
                    var5.add(0.0, 1.0, 0.0);
                }
                for (int var7 = 0; var7 < 3; var7++) {
                    if (var5.getBlock().getType().isSolid()) {
                        var5.add(0.0, 1.0, 0.0);
                    }
                }
                if (!var2.isNoDeathCountdown()) {
                    if (var2.isBridges()) {
                        Countdown.startCountdown(SetsKt.setOf($p), var2.isStickSpawn(), true);
                        respawnWithKit($p, var5, var2, var4, var0, var3);
                    } else if (var2.isBedwars()) {
                        SPDebugger.debug($p.getName() + ", starting bedwars countdown...");
                        var3.getSpectatorHandler().addSpectator($p, var0, false);
                        Location var10001 = var0.getArena().getCenter();
                        Teleporter.teleport($p, var10001, false);
                        Countdown.startCountdown(
                                SetsKt.setOf($p),
                                false,
                                true,
                                () -> finishRespawn($p, var3, var0, var5, var2, var4));
                    } else {
                        Countdown.startCountdown(SetsKt.setOf($p), var2.isStickSpawn(), true);
                        respawnWithKit($p, var5, var2, var4, var0, var3);
                    }
                } else {
                    respawnWithKit($p, var5, var2, var4, var0, var3);
                }
            }
        }
    }
}
