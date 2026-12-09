package ga.strikepractice.battlekit;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.arena.ArenaLeaveRunnable;
import ga.strikepractice.events.KitSelectEvent;
import ga.strikepractice.fights.AbstractFight;
import ga.strikepractice.fights.duel.BedWars;
import ga.strikepractice.fights.queue.QueueManager;
import ga.strikepractice.playerkits.kiteditor.KitEditorGUI;
import ga.strikepractice.scoreboard.HealthBar;
import ga.strikepractice.utils.Explosion;
import ga.strikepractice.utils.ItemFlagUtil;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.PlayerInventory;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.configuration.serialization.ConfigurationSerializable;
import org.bukkit.configuration.serialization.SerializableAs;
import org.bukkit.entity.Horse;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.Metadatable;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@SerializableAs("BattleKit")
public class DefaultBattleKit implements BattleKit, ConfigurationSerializable {

    public static final String ALL_MATERIALS = "ALL_MATERIALS";

    private String name;

    private boolean onlyBow;

    private boolean horse;

    private boolean combo;

    private boolean build;

    private boolean elo;

    private boolean editable;

    private boolean chestAccess;

    private boolean anticheatProtected;

    private boolean noHunger;

    private boolean stickSpawn;

    private boolean healthbar;

    private boolean bedwars;

    private boolean bridges;

    private boolean noDeathCountdown;

    private boolean noBestOfRollback;

    private boolean parkour;

    private boolean boxing;

    private boolean noDamage;

    private boolean noFallDamage;

    private boolean autoTNT;

    private boolean tntJumps;

    private boolean shootFireballs;

    private boolean fireballJumps;

    private boolean killRegen;

    private boolean craftingEnabled;

    private float saturation;

    private int pearlCooldown;

    private int bestOf = 1;

    private int blockDisappear;

    private Explosion bedExplosion;

    private List<ItemStack> inventory = new ArrayList<>(0);

    private String mergedEditor;

    private ItemStack helmet;

    private ItemStack chestplate;

    private ItemStack leggings;

    private ItemStack boots;

    private Collection<PotionEffect> potions = new ArrayList<>(0);

    private ItemStack icon;

    private Set<BattleKitType> kitTypes = new HashSet<>(0);

    private Set<String> extraMaterialNames = new HashSet<>(0);

    private boolean allMaterialsBreakable;

    private Set<String> breakableMaterials = Collections.emptySet();

    public DefaultBattleKit(String var1) {
        this.name = var1;
        this.kitTypes.add(BattleKitType.ANY);
        this.fillEmptySlotsWithAir();
    }

    public DefaultBattleKit(Map<String, Object> var1) {
        if (var1 != null) {
            if (!var1.isEmpty()) {
                Object var2 = var1.get("inventory");
                if (var2 instanceof List) {
                    this.inventory = (List<ItemStack>) var2;
                    for (ItemStack var4 : this.inventory) {
                        if (var4 != null && var4.getAmount() <= 0) {
                            var4.setAmount(1);
                        }
                    }
                    while (this.getInventory().size() < 36) {
                        this.getInventory().add(new ItemStack(Material.AIR));
                    }
                    this.breakableMaterials = this.collectBreakableMaterials();
                }
                Object var40 = var1.get("helmet");
                if (var40 instanceof ItemStack) {
                    if (((ItemStack) var40).getAmount() <= 0) {
                        ((ItemStack) var40).setAmount(1);
                    }
                    this.helmet = (ItemStack) var40;
                }
                Object var41 = var1.get("chestplate");
                if (var41 instanceof ItemStack) {
                    if (((ItemStack) var41).getAmount() <= 0) {
                        ((ItemStack) var41).setAmount(1);
                    }
                    this.chestplate = (ItemStack) var41;
                }
                Object var5 = var1.get("legs");
                if (var5 instanceof ItemStack) {
                    if (((ItemStack) var5).getAmount() <= 0) {
                        ((ItemStack) var5).setAmount(1);
                    }
                    this.leggings = (ItemStack) var5;
                }
                Object var6 = var1.get("leggings");
                if (var6 instanceof ItemStack) {
                    if (((ItemStack) var6).getAmount() <= 0) {
                        ((ItemStack) var6).setAmount(1);
                    }
                    this.leggings = (ItemStack) var6;
                }
                Object var7 = var1.get("boots");
                if (var7 instanceof ItemStack) {
                    if (((ItemStack) var7).getAmount() <= 0) {
                        ((ItemStack) var7).setAmount(1);
                    }
                    this.boots = (ItemStack) var7;
                }
                Object var8 = var1.get("types");
                if (var8 instanceof String) {
                    for (String var12 : ((String) var8).split(", ")) {
                        try {
                            this.kitTypes.add(BattleKitType.valueOf(var12));
                        } catch (Exception var39) {
                        }
                    }
                }
                Object var42 = var1.get("editable");
                if (var42 instanceof Boolean) {
                    this.editable = (Boolean) var42;
                }
                Object var43 = var1.get("best-of");
                if (var43 instanceof Integer) {
                    this.bestOf = (Integer) var43;
                }
                Object var44 = var1.get("block-disappear");
                if (var44 instanceof Integer) {
                    this.blockDisappear = (Integer) var44;
                }
                Object var45 = var1.get("pearl-cooldown");
                if (var45 instanceof Integer) {
                    this.pearlCooldown = (Integer) var45;
                }
                Object var13 = var1.get("build");
                if (var13 instanceof Boolean) {
                    this.build = (Boolean) var13;
                }
                Object var14 = var1.get("elo");
                if (var14 instanceof Boolean) {
                    this.elo = (Boolean) var14;
                }
                Object var15 = var1.get("horse");
                if (var15 instanceof Boolean) {
                    this.horse = (Boolean) var15;
                }
                Object var16 = var1.get("combo");
                if (var16 instanceof Boolean) {
                    this.combo = (Boolean) var16;
                }
                Object var17 = var1.get("stick-spawn");
                if (var17 instanceof Boolean) {
                    this.stickSpawn = (Boolean) var17;
                }
                Object var18 = var1.get("bedwars");
                if (var18 instanceof Boolean) {
                    this.bedwars = (Boolean) var18;
                }
                Object var19 = var1.get("parkour");
                if (var19 instanceof Boolean) {
                    this.parkour = (Boolean) var19;
                }
                Object var20 = var1.get("health-bar");
                if (var20 instanceof Boolean) {
                    this.healthbar = (Boolean) var20;
                }
                Object var21 = var1.get("only-bow");
                if (var21 instanceof Boolean) {
                    this.onlyBow = (Boolean) var21;
                }
                Object var22 = var1.get("no-hunger");
                if (var22 instanceof Boolean) {
                    this.noHunger = (Boolean) var22;
                }
                Object var23 = var1.get("chest-access");
                if (var23 instanceof Boolean) {
                    this.chestAccess = (Boolean) var23;
                }
                Object var24 = var1.get("anticheat-protected");
                if (var24 instanceof Boolean) {
                    this.anticheatProtected = (Boolean) var24;
                }
                if (var1.get("no-damage") instanceof Boolean) {
                    this.noDamage = (Boolean) var1.get("no-damage");
                }
                if (var1.get("no-fall-damage") instanceof Boolean) {
                    this.noFallDamage = (Boolean) var1.get("no-fall-damage");
                }
                if (var1.get("kill-regen") instanceof Boolean) {
                    this.killRegen = (Boolean) var1.get("kill-regen");
                }
                if (var1.get("auto-tnt") instanceof Boolean) {
                    this.autoTNT = (Boolean) var1.get("auto-tnt");
                }
                if (var1.get("shoot-fireballs") instanceof Boolean) {
                    this.shootFireballs = (Boolean) var1.get("shoot-fireballs");
                }
                if (var1.get("tnt-jumps") instanceof Boolean) {
                    this.tntJumps = (Boolean) var1.get("tnt-jumps");
                }
                if (var1.get("fireball-jumps") instanceof Boolean) {
                    this.fireballJumps = (Boolean) var1.get("fireball-jumps");
                }
                if (var1.get("crafting") instanceof Boolean) {
                    this.craftingEnabled = (Boolean) var1.get("crafting");
                }
                if (var1.get("bed-explosion") instanceof Explosion) {
                    this.bedExplosion = (Explosion) var1.get("bed-explosion");
                }
                Object var25 = var1.get("saturation");
                if (var25 instanceof Number) {
                    this.saturation = ((Number) var25).floatValue();
                }
                Object var26 = var1.get("name");
                if (var26 instanceof String) {
                    this.name = (String) var26;
                }
                if (!var1.containsKey("bridges")) {
                    this.bridges =
                            this.isBedwars() && this.getName().toLowerCase().contains("bridge");
                } else {
                    Object var27 = var1.get("bridges");
                    if (var27 instanceof Boolean) {
                        this.bridges = (Boolean) var27;
                    }
                }
                this.boxing = var1.containsKey("boxing") && (Boolean) var1.get("boxing");
                Object var46 = var1.get("no-death-countdown");
                if (var46 instanceof Boolean) {
                    this.noDeathCountdown = (Boolean) var46;
                } else {
                    this.noDeathCountdown =
                            this.name.contains("mlg") || this.name.contains("bridge");
                }
                Object var28 = var1.get("no-bestof-rollback");
                if (var28 instanceof Boolean) {
                    this.noBestOfRollback = (Boolean) var28;
                } else {
                    this.noBestOfRollback = this.name.contains("bridge");
                }
                Object var29 = var1.get("merged-editable-kit");
                if (var29 instanceof String) {
                    this.mergedEditor = (String) var29;
                }
                Object var30 = var1.get("potions");
                if (var30 instanceof Collection) {
                    ArrayList var31 = new ArrayList();
                    for (Object var33 : (Collection) var30) {
                        if (var33 instanceof PotionEffect) {
                            var31.add((PotionEffect) var33);
                        }
                    }
                    this.potions = var31;
                }
                Object var47 = var1.get("icon");
                if (var47 instanceof ItemStack) {
                    this.icon = (ItemStack) var47;
                    if (this.icon.getAmount() <= 0) {
                        this.icon.setAmount(1);
                    }
                }
                Object var48 = var1.get("extra-rollback-materials");
                if (var48 instanceof String) {
                    for (String var36 : ((String) var48).split(",")) {
                        try {
                            this.extraMaterialNames.add(var36.trim());
                        } catch (Exception var38) {
                            Bukkit.getLogger()
                                    .warning("Failed to load extra-rollback-materials:" + var14);
                        }
                    }
                    this.breakableMaterials = this.collectBreakableMaterials();
                    this.allMaterialsBreakable = this.extraMaterialNames.contains("ALL_MATERIALS");
                }
                ItemFlagUtil.hideAllFlags(this.icon);
            }
        }
    }

    public static BattleKit deserialize(Map<String, Object> var0) {
        return new DefaultBattleKit(var0);
    }

    public static BattleKit fromMap(Map<String, Object> var0) {
        return new DefaultBattleKit(var0);
    }

    public Map<String, Object> serialize() {
        HashMap var1 = new HashMap();
        var1.put("name", this.name);
        if (this.icon != null) {
            ItemMeta var2 = this.icon.getItemMeta();
            try {
                ItemMeta var3 = var2.clone();
                var3.getItemFlags().clear();
                this.icon.setItemMeta(var3);
            } catch (Throwable var5) {
            }
            var1.put("icon", this.icon.clone());
            this.icon.setItemMeta(var2);
        }
        if (this.editable) {
            var1.put("editable", this.editable);
        }
        if (this.combo) {
            var1.put("combo", this.combo);
        }
        if (this.elo) {
            var1.put("elo", this.elo);
        }
        if (this.horse) {
            var1.put("horse", this.horse);
        }
        if (this.onlyBow) {
            var1.put("only-bow", this.onlyBow);
        }
        if (this.build) {
            var1.put("build", this.build);
        }
        if (this.noHunger) {
            var1.put("no-hunger", this.noHunger);
        }
        if (this.chestAccess) {
            var1.put("chest-access", this.chestAccess);
        }
        if (this.anticheatProtected) {
            var1.put("anticheat-protected", this.anticheatProtected);
        }
        if (this.stickSpawn) {
            var1.put("stick-spawn", this.stickSpawn);
        }
        if (this.bedwars) {
            var1.put("bedwars", this.bedwars);
        }
        if (this.bridges) {
            var1.put("bridges", this.bridges);
        }
        if (this.parkour) {
            var1.put("parkour", this.parkour);
        }
        if (this.healthbar) {
            var1.put("health-bar", this.healthbar);
        }
        if (!this.potions.isEmpty()) {
            var1.put("potions", this.potions);
        }
        if (this.mergedEditor != null) {
            var1.put("merged-editable-kit", this.mergedEditor);
        }
        HashSet var6 = new HashSet();
        if (!this.kitTypes.isEmpty()) {
            for (BattleKitType var4 : this.kitTypes) {
                var6.add(var4.toString());
            }
            var1.put("types", var6.toString().replace("[", "").replace("]", ""));
        }
        if (!this.extraMaterialNames.isEmpty()) {
            var1.put("extra-rollback-materials", String.join(",", this.extraMaterialNames));
        }
        var1.put("no-bestof-rollback", this.noBestOfRollback);
        var1.put("no-death-countdown", this.noDeathCountdown);
        var1.put("helmet", this.helmet);
        var1.put("chestplate", this.chestplate);
        var1.put("leggings", this.leggings);
        var1.put("boots", this.boots);
        var1.put("inventory", this.inventory);
        var1.put("best-of", this.bestOf);
        var1.put("block-disappear", this.blockDisappear);
        var1.put("boxing", this.boxing);
        var1.put("pearl-cooldown", this.pearlCooldown);
        var1.put("no-damage", this.noDamage);
        var1.put("no-fall-damage", this.noFallDamage);
        var1.put("shoot-fireballs", this.shootFireballs);
        var1.put("auto-tnt", this.autoTNT);
        var1.put("tnt-jumps", this.tntJumps);
        var1.put("fireball-jumps", this.fireballJumps);
        var1.put("kill-regen", this.killRegen);
        var1.put("crafting", this.craftingEnabled);
        var1.put("saturation", this.saturation);
        if (this.bedExplosion != null) {
            var1.put("bed-explosion", this.bedExplosion);
        }
        return var1;
    }

    @Override
    public void saveForStrikePractice() {
        StrikePractice.getInstance().kits.add(this);
    }

    @Override
    public boolean removeFromStrikePractice() {
        StrikePractice var1 = StrikePractice.getInstance();
        if (var1.kits.contains(this)) {
            var1.kits.remove(this);
            return true;
        } else {
            return false;
        }
    }

    @Override
    public boolean isStrikePracticeKit() {
        return StrikePractice.getInstance().kits.contains(this);
    }

    @Override
    public void giveKitStuff(final Player var1, BattleKit var2) {
        if (StrikePractice.getInstance()
                .getConfiguration()
                .getStringList("custom-kit.replaces-kits")
                .contains(var2.getName())) {
            SPDebugger.debug(
                    "Giving custom kit to "
                            + var1.getName()
                            + " because it replaces a kit "
                            + this.getName());
            var2 =
                    StrikePractice.getInstance()
                            .getPlayerKitsHandler()
                            .getPlayerKits(var1)
                            .getCustomKit();
        }
        KitSelectEvent var3 = new KitSelectEvent(var1, this, var2);
        Bukkit.getPluginManager().callEvent(var3);
        if (!var3.isCancelled()) {
            QueueManager.leaveQueue(var1, true);
            final StrikePractice var4 = StrikePractice.getInstance();
            var4.clear(var1, false, true);
            for (ItemStack var8 : var2.getInv()) {
                if (var8 != null && var8.getAmount() <= 0) {
                    var8.setAmount(1);
                }
            }
            var1.setSaturation(var2.getSaturation());
            var1.getInventory().setContents(var2.getInv());
            var1.getInventory().setHelmet(var2.getHelmet());
            var1.getInventory().setChestplate(var2.getChestplate());
            var1.getInventory().setLeggings(var2.getLeggings());
            var1.getInventory().setBoots(var2.getBoots());
            if (!this.getPotions().isEmpty()) {
                Scheduler.runLater(
                        () -> {
                            for (PotionEffect var3x : this.getPotions()) {
                                var1.addPotionEffect(var3x);
                            }
                        },
                        2L);
            }
            var1.setMaximumNoDamageTicks(
                    this.isCombo()
                            ? BattleKit.InventorySlotPair.COMBO_NO_DAMAGE_TICKS
                            : BattleKit.InventorySlotPair.DEFAULT_NO_DAMAGE_TICKS);
            if (this.isBedwars() || var4.getConfiguration().getBoolean("any-kit-colored-armor")) {
                Scheduler.runLater(() -> BedWars.colorArmorAndItems(var1), 5L);
            }
            if (this.isHorse()) {
                (new BukkitRunnable() {

                            public void run() {
                                if (var1 != null) {
                                    if (!var1.getLocation().getChunk().isLoaded()) {
                                        var1.getLocation().getChunk().load();
                                    }
                                    Horse var1x =
                                            (Horse)
                                                    var1.getWorld()
                                                            .spawn(var1.getLocation(), Horse.class);
                                    var1x.setAdult();
                                    var1x.getInventory().setSaddle(new ItemStack(Material.SADDLE));
                                    var1x.getInventory()
                                            .setArmor(new ItemStack(Material.DIAMOND_BARDING));
                                    var1x.setTamed(true);
                                    var1x.setOwner(var1);
                                    var1x.setPassenger(var1);
                                    var1x.setMetadata(
                                            "StrikPracticeBattleKitHorse",
                                            new FixedMetadataValue(var4, var1.getName()));
                                }
                            }
                        })
                        .runTaskLater(var4, 20L);
            }
            if (var1.getGameMode() != GameMode.SURVIVAL) {
                var1.setGameMode(GameMode.SURVIVAL);
            }
            var1.setMetadata("StrikPracticeCurrentBattleKit", new FixedMetadataValue(var4, this));
            if (this.isHealthbar()) {
                (new BukkitRunnable() {

                            public void run() {
                                HealthBar.setupHealthBar(var1);
                            }
                        })
                        .runTaskLater(var4, StrikePractice.random.nextInt(20));
            }
            var1.updateInventory();
        }
    }

    @Override
    public void giveKitMeta(Metadatable var1) {
        var1.setMetadata(
                "StrikPracticeCurrentBattleKit",
                new FixedMetadataValue(StrikePractice.getInstance(), this));
    }

    @Override
    public void giveKit(Player var1) {
        SPDebugger.debug("giving kit " + this.getName() + " to " + var1.getName());
        var1.removeMetadata(ArenaLeaveRunnable.IN_STORM, StrikePractice.getInstance());
        BattleKit var2 = this;
        KitSelectEvent var3 = new KitSelectEvent(var1, var2);
        Bukkit.getPluginManager().callEvent(var3);
        if (!var3.isCancelled()) {
            if (StrikePractice.getInstance().getSpectatorHandler().isSpectator(var1)) {
                StrikePractice.getInstance().getSpectatorHandler().removeSpectator(var1, false);
            }
            var1.setFlying(false);
            var1.setAllowFlight(false);
            var2 = var3.getKit();
            if (var2 != null) {
                BattleKit var4 = var2;
                BattleKit var5 = null;
                if (this.editable) {
                    var5 = this;
                } else if (this.mergedEditor != null) {
                    BattleKit var6 = BattleKit.getKit(this.mergedEditor);
                    if (var6 != null && var6.isEditable()) {
                        var5 = var6;
                    }
                }
                this.giveKitMeta(var1);
                if (!PlayerInventory.isInventoryModDisabled()
                        || Bukkit.getPlayer(var1.getUniqueId()) == null) {
                    KitEditorGUI.selectedKits.remove(var1.getUniqueId());
                    if (var5 != null) {
                        boolean var14 = false;
                        List var7 =
                                StrikePractice.getInstance()
                                        .getConfiguration()
                                        .getStringList("auto-give-first-edited-kit");
                        boolean var8 = var7.contains("*") || var7.contains(var5.getName());
                        int var9 = 0;
                        for (int var10 = 0; var10 < 9; var10++) {
                            if (var10 % 2 == 0) {
                                String var11 = var5.getName() + "-" + ++var9;
                                BattleKit var12 =
                                        StrikePractice.getInstance()
                                                .getPlayerKitsHandler()
                                                .getPlayerKits(var1)
                                                .getEditedKit(var11);
                                if (var12 != null) {
                                    var14 = true;
                                    if (var8) {
                                        KitEditorGUI.selectedKits.put(
                                                var1.getUniqueId(),
                                                new KitEditorGUI.KitEditorSession(
                                                        AbstractFight.getCurrentFight(var1),
                                                        var12.getName()));
                                        this.giveKitStuff(var1, var12);
                                        return;
                                    }
                                    var1.getInventory()
                                            .setItem(
                                                    var10 == 8 ? 7 : var10,
                                                    ItemStackUtil.createItem(
                                                            Material.ENCHANTED_BOOK,
                                                            var12.getFancyName()));
                                }
                            }
                        }
                        if (var14) {
                            var1.getInventory()
                                    .setItem(
                                            8,
                                            ItemStackUtil.createItem(
                                                    Material.ENCHANTED_BOOK,
                                                    KitEditorGUI.getDefaultKitName(var5)));
                        } else if (StrikePractice.getInstance()
                                .getConfiguration()
                                .getBoolean("give-kit-automatically")) {
                            KitEditorGUI.selectedKits.put(
                                    var1.getUniqueId(),
                                    new KitEditorGUI.KitEditorSession(
                                            AbstractFight.getCurrentFight(var1), var4.getName()));
                            this.giveKitStuff(var1, var4);
                        }
                        return;
                    }
                    this.giveKitStuff(var1, var4);
                }
            }
        }
    }

    @Override
    public HashSet<Material> getBlocks() {
        return this.breakableMaterials.stream()
                .<Material>map(Material::getMaterial)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(HashSet::new));
    }

    private Set<String> collectBreakableMaterials() {
        HashSet var1 = new HashSet();
        boolean var2 = false;
        boolean var3 = false;
        for (ItemStack var7 : this.getInv()) {
            if (ItemStackUtil.isValid(var7)) {
                if (var7.getType().isBlock()) {
                    var1.add(var7.getType().name());
                } else if (var7.getType() == Material.WATER_BUCKET
                        || var7.getType() == Material.WATER) {
                    var1.add(Material.WATER.name());
                    var1.add(Material.STATIONARY_WATER.name());
                    if (var3) {
                        var1.add(Material.OBSIDIAN.name());
                        var1.add(Material.STONE.name());
                        var1.add(Material.COBBLESTONE.name());
                    }
                    var2 = true;
                } else if (var7.getType() == Material.LAVA_BUCKET
                        || var7.getType() == Material.LAVA) {
                    var1.add(Material.LAVA.name());
                    var1.add(Material.STATIONARY_LAVA.name());
                    if (var2) {
                        var1.add(Material.OBSIDIAN.name());
                        var1.add(Material.STONE.name());
                        var1.add(Material.COBBLESTONE.name());
                    }
                    var3 = true;
                } else if (var7.getType() == Material.FLINT_AND_STEEL
                        || var7.getType() == Material.FIREBALL) {
                    var1.add(Material.FIRE.name());
                } else if (var7.getType() == Material.BOAT) {
                    var1.add(Material.WOOD.name());
                }
            }
        }
        var1.addAll(this.extraMaterialNames);
        return var1;
    }

    @Override
    public Set<Material> getBlockMaterials() {
        return this.getBlocks();
    }

    public Set<String> getBreakableMaterialNames() {
        return this.collectBreakableMaterials();
    }

    @Override
    public void fillEmptySlotsWithAir() {
        while (this.getInventory().size() < 36) {
            this.getInventory().add(new ItemStack(Material.AIR));
        }
    }

    @Override
    public boolean canBreakBlock(Block var1) {
        if (this.allMaterialsBreakable) {
            return true;
        }
        String var2 = ItemStackUtil.getBlockTypeName(var1);
        String var3 = var2.replace("LEGACY_", "");
        Set var4 = this.getExtraMaterialNames();
        return !var4.contains(var2) && !var4.contains(var3)
                ? this.breakableMaterials.contains(var2) && !this.breakableMaterials.contains(var3)
                : true;
    }

    @Override
    public void setOnlyBow(boolean var1) {
        this.onlyBow = var1;
    }

    public boolean equalsKit(BattleKit var1) {
        if (!var1.getInventory().equals(this.getInventory())) {
            return false;
        }
        if ((var1.getHelmet() != null || this.getHelmet() == null)
                && (this.getHelmet() != null || var1.getHelmet() == null)) {
            if ((var1.getChestplate() != null || this.getChestplate() == null)
                    && (this.getChestplate() != null || var1.getChestplate() == null)) {
                if ((var1.getLeggings() != null || this.getLeggings() == null)
                        && (this.getLeggings() != null || var1.getLeggings() == null)) {
                    if ((var1.getBoots() != null || this.getBoots() == null)
                            && (this.getBoots() != null || var1.getBoots() == null)) {
                        if (!var1.getHelmet().equals(this.getHelmet())
                                || !var1.getChestplate().equals(this.getChestplate())
                                || !var1.getLeggings().equals(this.getLeggings())
                                || !var1.getBoots().equals(this.getBoots())) {
                            return false;
                        }
                        if (var1.getPotions().size() != this.getPotions().size()) {
                            return false;
                        }
                        if (var1.isNoDamage() == this.isNoDamage()
                                && var1.getPearlCooldown() == this.getPearlCooldown()
                                && var1.isAutoTNT() == this.isAutoTNT()
                                && var1.isShootFireballs() == this.isShootFireballs()
                                && var1.isNoFallDamage() == this.isNoFallDamage()
                                && var1.isKillRegen() == this.isKillRegen()) {
                            if (var1.isBoxing() == this.isBoxing()
                                    && var1.isNoBestOfRollback() == this.isNoBestOfRollback()
                                    && var1.isNoDeathCountdown() == this.isNoDeathCountdown()
                                    && var1.getBlockDisappear() == this.getBlockDisappear()) {
                                for (PotionEffect var3 : this.getPotions()) {
                                    boolean var4 = false;
                                    for (PotionEffect var6 : var1.getPotions()) {
                                        if (var3.equals(var6)) {
                                            var4 = true;
                                            break;
                                        }
                                    }
                                    if (!var4) {
                                        return false;
                                    }
                                }
                                return var1.isBuild() == this.isBuild()
                                        && var1.isCombo() == this.isCombo()
                                        && var1.isElo() == this.isElo()
                                        && var1.isNoHunger() == this.isNoHunger()
                                        && var1.isHorse() == this.isHorse()
                                        && var1.isOnlyBow() == this.isOnlyBow()
                                        && var1.isStickSpawn() == this.isStickSpawn()
                                        && var1.isParkour() == this.isParkour()
                                        && var1.isBedwars() == this.isBedwars()
                                        && var1.isHealthbar() == this.isHealthbar()
                                        && var1.isAnticheatProtected()
                                                == this.isAnticheatProtected()
                                        && var1.isChestAccess() == this.isChestAccess()
                                        && var1.isEditable() == this.isEditable();
                            } else {
                                return false;
                            }
                        } else {
                            return false;
                        }
                    } else {
                        return false;
                    }
                } else {
                    return false;
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    @Override
    public void setBoots(ItemStack var1) {
        this.boots = var1;
    }

    @Deprecated
    @Override
    public HashSet<BattleKitType> getTypes() {
        return (HashSet<BattleKitType>) this.kitTypes;
    }

    @Override
    public Set<BattleKitType> getKitTypes() {
        return this.kitTypes;
    }

    @Override
    public void setTypes(Set<BattleKitType> var1) {
        this.kitTypes = var1;
    }

    @Override
    public void setChestplate(ItemStack var1) {
        this.chestplate = var1;
    }

    @Override
    public void setHelmet(ItemStack var1) {
        this.helmet = var1;
    }

    @Override
    public void setLeggings(ItemStack var1) {
        this.leggings = var1;
    }

    @Override
    public boolean isChestAccess() {
        return this.chestAccess;
    }

    @Override
    public void setChestAccess(boolean var1) {
        this.chestAccess = var1;
    }

    @Override
    public String getMergedEditor() {
        return this.mergedEditor;
    }

    @Override
    public void setMergedEditor(String var1) {
        this.mergedEditor = var1;
    }

    @Override
    public void setInventory(List<ItemStack> var1) {
        this.inventory = var1;
        this.breakableMaterials = this.collectBreakableMaterials();
    }

    @Override
    public void setBestOf(int var1) {
        this.bestOf = var1;
    }

    @Override
    public int getBestOf() {
        return Math.max(this.bestOf, 1);
    }

    @Override
    public int getBlockDisappear() {
        return this.blockDisappear;
    }

    @Override
    public void setBlockDisappear(int var1) {
        this.blockDisappear = var1;
    }

    @Override
    public boolean isEditable() {
        return this.editable;
    }

    @Override
    public void setEditable(boolean var1) {
        this.editable = var1;
    }

    @Override
    public void setPotions(Collection<PotionEffect> var1) {
        this.potions = var1;
    }

    @Override
    public void setBuild(boolean var1) {
        this.build = var1;
    }

    @Override
    public void setName(String var1) {
        this.name = var1;
    }

    @Override
    public ItemStack getBoots() {
        return this.boots;
    }

    @Override
    public ItemStack getLeggings() {
        return this.leggings;
    }

    @Override
    public ItemStack getChestplate() {
        return this.chestplate;
    }

    @Override
    public ItemStack getHelmet() {
        return this.helmet;
    }

    @Override
    public List<ItemStack> getInventory() {
        return this.inventory;
    }

    @Override
    public ItemStack[] getInv() {
        return this.getInventory().toArray(new ItemStack[36]);
    }

    @Override
    public Collection<PotionEffect> getPotions() {
        return this.potions;
    }

    @Override
    public ItemStack getIcon() {
        return this.icon;
    }

    @Override
    public boolean isAnticheatProtected() {
        return this.anticheatProtected;
    }

    @Override
    public void setAnticheatProtected(boolean var1) {
        this.anticheatProtected = var1;
    }

    @Override
    public void setIcon(ItemStack var1) {
        this.icon = var1;
    }

    @Override
    public String getName() {
        return this.name;
    }

    @Override
    public boolean isOnlyBow() {
        return this.onlyBow;
    }

    @Override
    public void setCombo(boolean var1) {
        this.combo = var1;
    }

    @Override
    public void setElo(boolean var1) {
        this.elo = var1;
    }

    @Override
    public void setHorse(boolean var1) {
        this.horse = var1;
    }

    @Override
    public boolean isCombo() {
        return this.combo;
    }

    @Deprecated
    @Override
    public HashSet<Material> getRollbackExtraMaterials() {
        return this.extraMaterialNames.stream()
                .<Material>map(Material::valueOf)
                .collect(Collectors.toCollection(HashSet::new));
    }

    @Override
    public Set<Material> getExtraMaterials() {
        return this.extraMaterialNames.stream()
                .<Material>map(Material::valueOf)
                .collect(Collectors.toSet());
    }

    @Override
    public Set<String> getExtraMaterialNames() {
        return this.extraMaterialNames;
    }

    @Override
    public void addExtraRollbackMaterial(Material var1) {
        this.addExtraRollbackMaterial(var1.name());
    }

    @Override
    public void addExtraRollbackMaterial(String var1) {
        if (Objects.equals(var1, Material.WATER_BUCKET.name())
                || Objects.equals(var1, Material.WATER.name())) {
            this.extraMaterialNames.add(Material.WATER.name());
            this.extraMaterialNames.add(Material.STATIONARY_WATER.name());
        } else if (Objects.equals(var1, Material.LAVA_BUCKET.name())
                || Objects.equals(var1, Material.LAVA.name())) {
            this.extraMaterialNames.add(Material.LAVA.name());
            this.extraMaterialNames.add(Material.STATIONARY_LAVA.name());
        } else if (Objects.equals(var1, Material.FLINT_AND_STEEL.name())
                || Objects.equals(var1, Material.FIREBALL.name())) {
            this.extraMaterialNames.add(Material.FIRE.name());
        } else if (Objects.equals(var1, Material.BOAT.name())) {
            this.extraMaterialNames.add(Material.WOOD.name());
        }
        this.extraMaterialNames.add(var1.trim());
        this.breakableMaterials = this.collectBreakableMaterials();
        this.allMaterialsBreakable = this.extraMaterialNames.contains("ALL_MATERIALS");
    }

    @Override
    public void setRollbackExtraMaterials(Set<Material> var1) {
        this.extraMaterialNames = var1.stream().map(Enum::name).collect(Collectors.toSet());
        this.breakableMaterials = this.collectBreakableMaterials();
        this.allMaterialsBreakable = this.extraMaterialNames.contains("ALL_MATERIALS");
    }

    @Override
    public boolean isElo() {
        return this.elo;
    }

    @Override
    public boolean isHorse() {
        return this.horse;
    }

    @Override
    public void setNoHunger(boolean var1) {
        this.noHunger = var1;
    }

    @Override
    public boolean isNoHunger() {
        return this.noHunger;
    }

    @Override
    public boolean isBuild() {
        return this.build;
    }

    @Override
    public boolean isStickSpawn() {
        return this.stickSpawn;
    }

    @Override
    public boolean isBedwars() {
        return this.bedwars;
    }

    @Override
    public void setBedwars(boolean var1) {
        this.bedwars = var1;
    }

    @Override
    public boolean isBridges() {
        return this.bridges;
    }

    @Override
    public void setBridges(boolean var1) {
        this.bridges = var1;
    }

    @Override
    public boolean isParkour() {
        return this.parkour;
    }

    @Override
    public void setParkour(boolean var1) {
        this.parkour = var1;
    }

    @Override
    public boolean isHealthbar() {
        return this.healthbar;
    }

    @Override
    public void setHealthbar(boolean var1) {
        this.healthbar = var1;
    }

    @Override
    public void setStickSpawn(boolean var1) {
        this.stickSpawn = var1;
    }

    @Override
    public boolean isNoBestOfRollback() {
        return this.noBestOfRollback;
    }

    @Override
    public void setNoDeathCountdown(boolean var1) {
        this.noDeathCountdown = var1;
    }

    @Override
    public void setNoBestOfRollback(boolean var1) {
        this.noBestOfRollback = var1;
    }

    @Override
    public boolean isNoDeathCountdown() {
        return this.noDeathCountdown;
    }

    @Override
    public void setBoxing(boolean var1) {
        this.boxing = var1;
    }

    @Override
    public void setBedExplosion(Explosion var1) {
        this.bedExplosion = var1;
    }

    @Override
    public Explosion getBedExplosion() {
        return this.bedExplosion;
    }

    @Override
    public boolean isBoxing() {
        return this.boxing;
    }

    @Override
    public int getPearlCooldown() {
        return this.pearlCooldown;
    }

    @Override
    public void setPearlCooldown(int var1) {
        this.pearlCooldown = var1;
    }

    @Override
    public void setNoDamage(boolean var1) {
        this.noDamage = var1;
    }

    @Override
    public boolean isNoDamage() {
        return this.noDamage;
    }

    @Override
    public void setNoFallDamage(boolean var1) {
        this.noFallDamage = var1;
    }

    @Override
    public boolean isNoFallDamage() {
        return this.noFallDamage;
    }

    @Override
    public void setAutoTNT(boolean var1) {
        this.autoTNT = var1;
    }

    @Override
    public boolean isAutoTNT() {
        return this.autoTNT;
    }

    @Override
    public boolean isShootFireballs() {
        return this.shootFireballs;
    }

    @Override
    public void setShootFireballs(boolean var1) {
        this.shootFireballs = var1;
    }

    @Override
    public void setTNTJumps(boolean var1) {
        this.tntJumps = var1;
    }

    @Override
    public boolean isTNTJumps() {
        return this.tntJumps;
    }

    @Override
    public void setFireballJumps(boolean var1) {
        this.fireballJumps = var1;
    }

    @Override
    public boolean isFireballJumps() {
        return this.fireballJumps;
    }

    @Override
    public void setKillRegen(boolean var1) {
        this.killRegen = var1;
    }

    @Override
    public boolean isKillRegen() {
        return this.killRegen;
    }

    @Override
    public void setCraftingEnabled(boolean var1) {
        this.craftingEnabled = var1;
    }

    @Override
    public boolean isCraftingEnabled() {
        return this.craftingEnabled;
    }

    @Override
    public void setSaturation(float var1) {
        this.saturation = var1;
    }

    @Override
    public float getSaturation() {
        return this.saturation;
    }

    @Override
    public void sendFightInfo(Player var1) {
        StrikePractice var2 = StrikePractice.getInstance();
        if (this.isBuild()) {
            var2.sendMessage(var1, "fight-start-message.build");
        }
        if (this.isHorse()) {
            var2.sendMessage(var1, "fight-start-message.horse");
        }
        if (this.isCombo()) {
            var2.sendMessage(var1, "fight-start-message.combo");
        }
        if (this.isOnlyBow()) {
            var2.sendMessage(var1, "fight-start-message.only-bow");
        }
    }

    @Override
    public String getFancyName() {
        return this.icon != null
                        && this.icon.hasItemMeta()
                        && this.icon.getItemMeta().hasDisplayName()
                ? this.icon.getItemMeta().getDisplayName()
                : this.name;
    }
}
