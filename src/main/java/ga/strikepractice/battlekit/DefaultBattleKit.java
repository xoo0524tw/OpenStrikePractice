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

    public DefaultBattleKit(String name) {
        this.name = name;
        this.kitTypes.add(BattleKitType.ANY);
        this.fillEmptySlotsWithAir();
    }

    public DefaultBattleKit(Map<String, Object> kitData) {
        if ((kitData != null) && (!kitData.isEmpty())) {
            Object inventory = kitData.get("inventory");
            if (inventory instanceof List) {
                this.inventory = (List<ItemStack>) inventory;
                for (ItemStack item : this.inventory) {
                    if (item != null && item.getAmount() <= 0) {
                        item.setAmount(1);
                    }
                }
                while (this.getInventory().size() < 36) {
                    this.getInventory().add(new ItemStack(Material.AIR));
                }
                this.breakableMaterials = this.collectBreakableMaterials();
            }
            Object helmet = kitData.get("helmet");
            if (helmet instanceof ItemStack) {
                if (((ItemStack) helmet).getAmount() <= 0) {
                    ((ItemStack) helmet).setAmount(1);
                }
                this.helmet = (ItemStack) helmet;
            }
            Object chestplate = kitData.get("chestplate");
            if (chestplate instanceof ItemStack) {
                if (((ItemStack) chestplate).getAmount() <= 0) {
                    ((ItemStack) chestplate).setAmount(1);
                }
                this.chestplate = (ItemStack) chestplate;
            }
            Object legs = kitData.get("legs");
            if (legs instanceof ItemStack) {
                if (((ItemStack) legs).getAmount() <= 0) {
                    ((ItemStack) legs).setAmount(1);
                }
                this.leggings = (ItemStack) legs;
            }
            Object leggings = kitData.get("leggings");
            if (leggings instanceof ItemStack) {
                if (((ItemStack) leggings).getAmount() <= 0) {
                    ((ItemStack) leggings).setAmount(1);
                }
                this.leggings = (ItemStack) leggings;
            }
            Object boots = kitData.get("boots");
            if (boots instanceof ItemStack) {
                if (((ItemStack) boots).getAmount() <= 0) {
                    ((ItemStack) boots).setAmount(1);
                }
                this.boots = (ItemStack) boots;
            }
            Object types = kitData.get("types");
            if (types instanceof String) {
                for (String materialName : ((String) types).split(", ")) {
                    try {
                        this.kitTypes.add(BattleKitType.valueOf(materialName));
                    } catch (Exception ignored) {
                    }
                }
            }
            Object editable = kitData.get("editable");
            if (editable instanceof Boolean) {
                this.editable = (Boolean) editable;
            }
            Object bestOf = kitData.get("best-of");
            if (bestOf instanceof Integer) {
                this.bestOf = (Integer) bestOf;
            }
            Object blockDisappear = kitData.get("block-disappear");
            if (blockDisappear instanceof Integer) {
                this.blockDisappear = (Integer) blockDisappear;
            }
            Object pearlCooldown = kitData.get("pearl-cooldown");
            if (pearlCooldown instanceof Integer) {
                this.pearlCooldown = (Integer) pearlCooldown;
            }
            Object build = kitData.get("build");
            if (build instanceof Boolean) {
                this.build = (Boolean) build;
            }
            Object elo = kitData.get("elo");
            if (elo instanceof Boolean) {
                this.elo = (Boolean) elo;
            }
            Object horse = kitData.get("horse");
            if (horse instanceof Boolean) {
                this.horse = (Boolean) horse;
            }
            Object combo = kitData.get("combo");
            if (combo instanceof Boolean) {
                this.combo = (Boolean) combo;
            }
            Object stickSpawn = kitData.get("stick-spawn");
            if (stickSpawn instanceof Boolean) {
                this.stickSpawn = (Boolean) stickSpawn;
            }
            Object bedwars = kitData.get("bedwars");
            if (bedwars instanceof Boolean) {
                this.bedwars = (Boolean) bedwars;
            }
            Object parkour = kitData.get("parkour");
            if (parkour instanceof Boolean) {
                this.parkour = (Boolean) parkour;
            }
            Object healthBar = kitData.get("health-bar");
            if (healthBar instanceof Boolean) {
                this.healthbar = (Boolean) healthBar;
            }
            Object onlyBow = kitData.get("only-bow");
            if (onlyBow instanceof Boolean) {
                this.onlyBow = (Boolean) onlyBow;
            }
            Object noHunger = kitData.get("no-hunger");
            if (noHunger instanceof Boolean) {
                this.noHunger = (Boolean) noHunger;
            }
            Object chestAccess = kitData.get("chest-access");
            if (chestAccess instanceof Boolean) {
                this.chestAccess = (Boolean) chestAccess;
            }
            Object anticheatProtected = kitData.get("anticheat-protected");
            if (anticheatProtected instanceof Boolean) {
                this.anticheatProtected = (Boolean) anticheatProtected;
            }
            if (kitData.get("no-damage") instanceof Boolean) {
                this.noDamage = (Boolean) kitData.get("no-damage");
            }
            if (kitData.get("no-fall-damage") instanceof Boolean) {
                this.noFallDamage = (Boolean) kitData.get("no-fall-damage");
            }
            if (kitData.get("kill-regen") instanceof Boolean) {
                this.killRegen = (Boolean) kitData.get("kill-regen");
            }
            if (kitData.get("auto-tnt") instanceof Boolean) {
                this.autoTNT = (Boolean) kitData.get("auto-tnt");
            }
            if (kitData.get("shoot-fireballs") instanceof Boolean) {
                this.shootFireballs = (Boolean) kitData.get("shoot-fireballs");
            }
            if (kitData.get("tnt-jumps") instanceof Boolean) {
                this.tntJumps = (Boolean) kitData.get("tnt-jumps");
            }
            if (kitData.get("fireball-jumps") instanceof Boolean) {
                this.fireballJumps = (Boolean) kitData.get("fireball-jumps");
            }
            if (kitData.get("crafting") instanceof Boolean) {
                this.craftingEnabled = (Boolean) kitData.get("crafting");
            }
            if (kitData.get("bed-explosion") instanceof Explosion) {
                this.bedExplosion = (Explosion) kitData.get("bed-explosion");
            }
            Object saturation = kitData.get("saturation");
            if (saturation instanceof Number) {
                this.saturation = ((Number) saturation).floatValue();
            }
            Object name = kitData.get("name");
            if (name instanceof String) {
                this.name = (String) name;
            }
            if (!kitData.containsKey("bridges")) {
                this.bridges = this.isBedwars() && this.getName().toLowerCase().contains("bridge");
            } else {
                Object bridges = kitData.get("bridges");
                if (bridges instanceof Boolean) {
                    this.bridges = (Boolean) bridges;
                }
            }
            this.boxing = kitData.containsKey("boxing") && (Boolean) kitData.get("boxing");
            Object noDeathCountdown = kitData.get("no-death-countdown");
            if (noDeathCountdown instanceof Boolean) {
                this.noDeathCountdown = (Boolean) noDeathCountdown;
            } else {
                this.noDeathCountdown = this.name.contains("mlg") || this.name.contains("bridge");
            }
            Object noBestofRollback = kitData.get("no-bestof-rollback");
            if (noBestofRollback instanceof Boolean) {
                this.noBestOfRollback = (Boolean) noBestofRollback;
            } else {
                this.noBestOfRollback = this.name.contains("bridge");
            }
            Object mergedEditableKit = kitData.get("merged-editable-kit");
            if (mergedEditableKit instanceof String) {
                this.mergedEditor = (String) mergedEditableKit;
            }
            Object potions = kitData.get("potions");
            if (potions instanceof Collection) {
                ArrayList<PotionEffect> potionList = new ArrayList<>();
                for (Object effectData : (Collection) potions) {
                    if (effectData instanceof PotionEffect) {
                        potionList.add((PotionEffect) effectData);
                    }
                }
                this.potions = potionList;
            }
            Object icon = kitData.get("icon");
            if (icon instanceof ItemStack) {
                this.icon = (ItemStack) icon;
                if (this.icon.getAmount() <= 0) {
                    this.icon.setAmount(1);
                }
            }
            Object extraRollbackMaterials = kitData.get("extra-rollback-materials");
            if (extraRollbackMaterials instanceof String) {
                for (String setting : ((String) extraRollbackMaterials).split(",")) {
                    try {
                        this.extraMaterialNames.add(setting.trim());
                    } catch (Exception ignored) {
                        Bukkit.getLogger().warning("Failed to load extra-rollback-materials:" + elo);
                    }
                }
                this.breakableMaterials = this.collectBreakableMaterials();
                this.allMaterialsBreakable = this.extraMaterialNames.contains("ALL_MATERIALS");
            }
            ItemFlagUtil.hideAllFlags(this.icon);
        }
    }

    public static BattleKit deserialize(Map<String, Object> kitData) {
        return new DefaultBattleKit(kitData);
    }

    public static BattleKit fromMap(Map<String, Object> kitData) {
        return new DefaultBattleKit(kitData);
    }

    public Map<String, Object> serialize() {
        HashMap<String, Object> serialized = new HashMap<>();
        serialized.put("name", this.name);
        if (this.icon != null) {
            ItemMeta meta = this.icon.getItemMeta();
            try {
                ItemMeta clonedMeta = meta.clone();
                clonedMeta.getItemFlags().clear();
                this.icon.setItemMeta(clonedMeta);
            } catch (Throwable ignored) {
            }
            serialized.put("icon", this.icon.clone());
            this.icon.setItemMeta(meta);
        }
        if (this.editable) {
            serialized.put("editable", this.editable);
        }
        if (this.combo) {
            serialized.put("combo", this.combo);
        }
        if (this.elo) {
            serialized.put("elo", this.elo);
        }
        if (this.horse) {
            serialized.put("horse", this.horse);
        }
        if (this.onlyBow) {
            serialized.put("only-bow", this.onlyBow);
        }
        if (this.build) {
            serialized.put("build", this.build);
        }
        if (this.noHunger) {
            serialized.put("no-hunger", this.noHunger);
        }
        if (this.chestAccess) {
            serialized.put("chest-access", this.chestAccess);
        }
        if (this.anticheatProtected) {
            serialized.put("anticheat-protected", this.anticheatProtected);
        }
        if (this.stickSpawn) {
            serialized.put("stick-spawn", this.stickSpawn);
        }
        if (this.bedwars) {
            serialized.put("bedwars", this.bedwars);
        }
        if (this.bridges) {
            serialized.put("bridges", this.bridges);
        }
        if (this.parkour) {
            serialized.put("parkour", this.parkour);
        }
        if (this.healthbar) {
            serialized.put("health-bar", this.healthbar);
        }
        if (!this.potions.isEmpty()) {
            serialized.put("potions", this.potions);
        }
        if (this.mergedEditor != null) {
            serialized.put("merged-editable-kit", this.mergedEditor);
        }
        HashSet<String> materials = new HashSet<>();
        if (!this.kitTypes.isEmpty()) {
            for (BattleKitType battleKitType : this.kitTypes) {
                materials.add(battleKitType.toString());
            }
            serialized.put("types", materials.toString().replace("[", "").replace("]", ""));
        }
        if (!this.extraMaterialNames.isEmpty()) {
            serialized.put("extra-rollback-materials", String.join(",", this.extraMaterialNames));
        }
        serialized.put("no-bestof-rollback", this.noBestOfRollback);
        serialized.put("no-death-countdown", this.noDeathCountdown);
        serialized.put("helmet", this.helmet);
        serialized.put("chestplate", this.chestplate);
        serialized.put("leggings", this.leggings);
        serialized.put("boots", this.boots);
        serialized.put("inventory", this.inventory);
        serialized.put("best-of", this.bestOf);
        serialized.put("block-disappear", this.blockDisappear);
        serialized.put("boxing", this.boxing);
        serialized.put("pearl-cooldown", this.pearlCooldown);
        serialized.put("no-damage", this.noDamage);
        serialized.put("no-fall-damage", this.noFallDamage);
        serialized.put("shoot-fireballs", this.shootFireballs);
        serialized.put("auto-tnt", this.autoTNT);
        serialized.put("tnt-jumps", this.tntJumps);
        serialized.put("fireball-jumps", this.fireballJumps);
        serialized.put("kill-regen", this.killRegen);
        serialized.put("crafting", this.craftingEnabled);
        serialized.put("saturation", this.saturation);
        if (this.bedExplosion != null) {
            serialized.put("bed-explosion", this.bedExplosion);
        }
        return serialized;
    }

    @Override
    public void saveForStrikePractice() {
        StrikePractice.getInstance().kits.add(this);
    }

    @Override
    public boolean removeFromStrikePractice() {
        StrikePractice plugin = StrikePractice.getInstance();
        if (plugin.kits.contains(this)) {
            plugin.kits.remove(this);
            return true;
        }
        return false;
    }

    @Override
    public boolean isStrikePracticeKit() {
        return StrikePractice.getInstance().kits.contains(this);
    }

    @Override
    public void giveKitStuff(final Player player, BattleKit kit) {
        if (StrikePractice.getInstance().getConfiguration().getStringList("custom-kit.replaces-kits")
                .contains(kit.getName())) {
            SPDebugger.debug("Giving custom kit to " + player.getName()
                    + " because it replaces a kit " + this.getName());
            kit = StrikePractice.getInstance().getPlayerKitsHandler().getPlayerKits(player).getCustomKit();
        }
        KitSelectEvent event = new KitSelectEvent(player, this, kit);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }

        QueueManager.leaveQueue(player, true);
        final StrikePractice plugin = StrikePractice.getInstance();
        plugin.clear(player, false, true);
        for (ItemStack item : kit.getInv()) {
            if (item != null && item.getAmount() <= 0) {
                item.setAmount(1);
            }
        }
        player.setSaturation(kit.getSaturation());
        player.getInventory().setContents(kit.getInv());
        player.getInventory().setHelmet(kit.getHelmet());
        player.getInventory().setChestplate(kit.getChestplate());
        player.getInventory().setLeggings(kit.getLeggings());
        player.getInventory().setBoots(kit.getBoots());
        if (!this.getPotions().isEmpty()) {
            Scheduler.runLater(() -> {
                for (PotionEffect potionEffect : this.getPotions()) {
                    player.addPotionEffect(potionEffect);
                }
            },
            2L);
        }
        player.setMaximumNoDamageTicks(this.isCombo() ? BattleKit.InventorySlotPair.COMBO_NO_DAMAGE_TICKS
                : BattleKit.InventorySlotPair.DEFAULT_NO_DAMAGE_TICKS);
        if (this.isBedwars() || plugin.getConfiguration().getBoolean("any-kit-colored-armor")) {
            Scheduler.runLater(() -> BedWars.colorArmorAndItems(player), 5L);
        }
        if (this.isHorse()) {
            (new BukkitRunnable() {
                public void run() {
                    if (player == null) {
                        return;
                    }

                    if (!player.getLocation().getChunk().isLoaded()) {
                        player.getLocation().getChunk().load();
                    }
                    Horse horse = player.getWorld().spawn(player.getLocation(), Horse.class);
                    horse.setAdult();
                    horse.getInventory().setSaddle(new ItemStack(Material.SADDLE));
                    horse.getInventory().setArmor(new ItemStack(Material.DIAMOND_BARDING));
                    horse.setTamed(true);
                    horse.setOwner(player);
                    horse.setPassenger(player);
                    horse.setMetadata("StrikPracticeBattleKitHorse",
                            new FixedMetadataValue(plugin, player.getName()));
                }
            }).runTaskLater(plugin, 20L);
        }
        if (player.getGameMode() != GameMode.SURVIVAL) {
            player.setGameMode(GameMode.SURVIVAL);
        }
        player.setMetadata("StrikPracticeCurrentBattleKit", new FixedMetadataValue(plugin, this));
        if (this.isHealthbar()) {
            (new BukkitRunnable() {
                public void run() {
                    HealthBar.setupHealthBar(player);
                }
            }).runTaskLater(plugin, StrikePractice.random.nextInt(20));
        }
        player.updateInventory();
    }

    @Override
    public void giveKitMeta(Metadatable metadatable) {
        metadatable.setMetadata("StrikPracticeCurrentBattleKit",
                new FixedMetadataValue(StrikePractice.getInstance(), this));
    }

    @Override
    public void giveKit(Player player) {
        SPDebugger.debug("giving kit " + this.getName() + " to " + player.getName());
        player.removeMetadata(ArenaLeaveRunnable.IN_STORM, StrikePractice.getInstance());
        BattleKit kit = this;
        KitSelectEvent event = new KitSelectEvent(player, kit);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }

        if (StrikePractice.getInstance().getSpectatorHandler().isSpectator(player)) {
            StrikePractice.getInstance().getSpectatorHandler().removeSpectator(player, false);
        }
        player.setFlying(false);
        player.setAllowFlight(false);
        kit = event.getKit();
        if (kit == null) {
            return;
        }

        BattleKit selectedKit = kit;
        BattleKit otherKit = null;
        if (this.editable) {
            otherKit = this;
        } else if (this.mergedEditor != null) {
            BattleKit candidateKit = BattleKit.getKit(this.mergedEditor);
            if (candidateKit != null && candidateKit.isEditable()) {
                otherKit = candidateKit;
            }
        }
        this.giveKitMeta(player);
        if (!(!PlayerInventory.isInventoryModDisabled() || Bukkit.getPlayer(player.getUniqueId()) == null)) {
            return;
        }

        KitEditorGUI.selectedKits.remove(player.getUniqueId());
        if (otherKit != null) {
            boolean matchedKit = false;
            List<String> autoGiveFirstEditedKit = StrikePractice.getInstance().getConfiguration()
                    .getStringList("auto-give-first-edited-kit");
            boolean wildcard = autoGiveFirstEditedKit.contains("*")
                    || autoGiveFirstEditedKit.contains(otherKit.getName());
            int count = 0;
            for (int index = 0; index < 9; index++) {
                if (index % 2 == 0) {
                    String copyName = otherKit.getName() + "-" + ++count;
                    BattleKit candidateKit = StrikePractice.getInstance()
                            .getPlayerKitsHandler().getPlayerKits(player).getEditedKit(copyName);
                    if (candidateKit != null) {
                        matchedKit = true;
                        if (wildcard) {
                            KitEditorGUI.selectedKits.put(player.getUniqueId(), new KitEditorGUI.KitEditorSession(
                                    AbstractFight.getCurrentFight(player), candidateKit.getName()));
                            this.giveKitStuff(player, candidateKit);
                            return;
                        }
                        player.getInventory().setItem(index == 8 ? 7 : index,
                                ItemStackUtil.createItem(Material.ENCHANTED_BOOK, candidateKit.getFancyName()));
                    }
                }
            }
            if (matchedKit) {
                player.getInventory().setItem(8, ItemStackUtil.createItem(Material.ENCHANTED_BOOK,
                        KitEditorGUI.getDefaultKitName(otherKit)));
            } else if (StrikePractice.getInstance().getConfiguration().getBoolean("give-kit-automatically")) {
                KitEditorGUI.selectedKits.put(player.getUniqueId(), new KitEditorGUI.KitEditorSession(
                        AbstractFight.getCurrentFight(player), selectedKit.getName()));
                this.giveKitStuff(player, selectedKit);
            }
            return;
        }
        this.giveKitStuff(player, selectedKit);
    }

    @Override
    public HashSet<Material> getBlocks() {
        return this.breakableMaterials.stream().<Material>map(Material::getMaterial)
                .filter(Objects::nonNull).collect(Collectors.toCollection(HashSet::new));
    }

    private Set<String> collectBreakableMaterials() {
        HashSet<String> materials = new HashSet<>();
        boolean foundMaterial = false;
        boolean hasMaterial = false;
        for (ItemStack item : this.getInv()) {
            if (ItemStackUtil.isValid(item)) {
                if (item.getType().isBlock()) {
                    materials.add(item.getType().name());
                } else if (item.getType() == Material.WATER_BUCKET || item.getType() == Material.WATER) {
                    materials.add(Material.WATER.name());
                    materials.add(Material.STATIONARY_WATER.name());
                    if (hasMaterial) {
                        materials.add(Material.OBSIDIAN.name());
                        materials.add(Material.STONE.name());
                        materials.add(Material.COBBLESTONE.name());
                    }
                    foundMaterial = true;
                } else if (item.getType() == Material.LAVA_BUCKET || item.getType() == Material.LAVA) {
                    materials.add(Material.LAVA.name());
                    materials.add(Material.STATIONARY_LAVA.name());
                    if (foundMaterial) {
                        materials.add(Material.OBSIDIAN.name());
                        materials.add(Material.STONE.name());
                        materials.add(Material.COBBLESTONE.name());
                    }
                    hasMaterial = true;
                } else if (item.getType() == Material.FLINT_AND_STEEL || item.getType() == Material.FIREBALL) {
                    materials.add(Material.FIRE.name());
                } else if (item.getType() == Material.BOAT) {
                    materials.add(Material.WOOD.name());
                }
            }
        }
        materials.addAll(this.extraMaterialNames);
        return materials;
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
    public boolean canBreakBlock(Block block) {
        if (this.allMaterialsBreakable) {
            return true;
        }
        String blockTypeName = ItemStackUtil.getBlockTypeName(block);
        String normalizedType = blockTypeName.replace("LEGACY_", "");
        Set<String> extraMaterials = this.getExtraMaterialNames();
        return !extraMaterials.contains(blockTypeName) && !extraMaterials.contains(normalizedType)
                ? this.breakableMaterials.contains(blockTypeName)
                && !this.breakableMaterials.contains(normalizedType) : true;
    }

    @Override
    public void setOnlyBow(boolean onlyBow) {
        this.onlyBow = onlyBow;
    }

    public boolean equalsKit(BattleKit kit) {
        if (!kit.getInventory().equals(this.getInventory())) {
            return false;
        }
        if (!((kit.getHelmet() != null || this.getHelmet() == null)
                && (this.getHelmet() != null || kit.getHelmet() == null))) {
            return false;
        }

        if (!((kit.getChestplate() != null || this.getChestplate() == null)
                && (this.getChestplate() != null || kit.getChestplate() == null))) {
            return false;
        }

        if (!((kit.getLeggings() != null || this.getLeggings() == null)
                && (this.getLeggings() != null || kit.getLeggings() == null))) {
            return false;
        }

        if (!((kit.getBoots() != null || this.getBoots() == null)
                && (this.getBoots() != null || kit.getBoots() == null))) {
            return false;
        }

        if (!kit.getHelmet().equals(this.getHelmet()) || !kit.getChestplate().equals(this.getChestplate())
                || !kit.getLeggings().equals(this.getLeggings()) || !kit.getBoots().equals(this.getBoots())) {
            return false;
        }
        if (kit.getPotions().size() != this.getPotions().size()) {
            return false;
        }
        if (!(kit.isNoDamage() == this.isNoDamage() && kit.getPearlCooldown() == this.getPearlCooldown()
                && kit.isAutoTNT() == this.isAutoTNT() && kit.isShootFireballs() == this.isShootFireballs()
                && kit.isNoFallDamage() == this.isNoFallDamage() && kit.isKillRegen() == this.isKillRegen())) {
            return false;
        }

        if (!(kit.isBoxing() == this.isBoxing() && kit.isNoBestOfRollback() == this.isNoBestOfRollback()
                && kit.isNoDeathCountdown() == this.isNoDeathCountdown()
                && kit.getBlockDisappear() == this.getBlockDisappear())) {
            return false;
        }

        for (PotionEffect potionEffect : this.getPotions()) {
            boolean matches = false;
            for (PotionEffect currentPotionEffect : kit.getPotions()) {
                if (potionEffect.equals(currentPotionEffect)) {
                    matches = true;
                    break;
                }
            }
            if (!matches) {
                return false;
            }
        }
        return kit.isBuild() == this.isBuild() && kit.isCombo() == this.isCombo()
                && kit.isElo() == this.isElo() && kit.isNoHunger() == this.isNoHunger()
                && kit.isHorse() == this.isHorse() && kit.isOnlyBow() == this.isOnlyBow()
                && kit.isStickSpawn() == this.isStickSpawn() && kit.isParkour() == this.isParkour()
                && kit.isBedwars() == this.isBedwars() && kit.isHealthbar() == this.isHealthbar()
                && kit.isAnticheatProtected() == this.isAnticheatProtected()
                && kit.isChestAccess() == this.isChestAccess() && kit.isEditable() == this.isEditable();
    }

    @Override
    public void setBoots(ItemStack boots) {
        this.boots = boots;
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
    public void setTypes(Set<BattleKitType> kitTypes) {
        this.kitTypes = kitTypes;
    }

    @Override
    public void setChestplate(ItemStack chestplate) {
        this.chestplate = chestplate;
    }

    @Override
    public void setHelmet(ItemStack helmet) {
        this.helmet = helmet;
    }

    @Override
    public void setLeggings(ItemStack leggings) {
        this.leggings = leggings;
    }

    @Override
    public boolean isChestAccess() {
        return this.chestAccess;
    }

    @Override
    public void setChestAccess(boolean chestAccess) {
        this.chestAccess = chestAccess;
    }

    @Override
    public String getMergedEditor() {
        return this.mergedEditor;
    }

    @Override
    public void setMergedEditor(String mergedEditor) {
        this.mergedEditor = mergedEditor;
    }

    @Override
    public void setInventory(List<ItemStack> inventory) {
        this.inventory = inventory;
        this.breakableMaterials = this.collectBreakableMaterials();
    }

    @Override
    public void setBestOf(int bestOf) {
        this.bestOf = bestOf;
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
    public void setBlockDisappear(int blockDisappear) {
        this.blockDisappear = blockDisappear;
    }

    @Override
    public boolean isEditable() {
        return this.editable;
    }

    @Override
    public void setEditable(boolean editable) {
        this.editable = editable;
    }

    @Override
    public void setPotions(Collection<PotionEffect> potions) {
        this.potions = potions;
    }

    @Override
    public void setBuild(boolean build) {
        this.build = build;
    }

    @Override
    public void setName(String name) {
        this.name = name;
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
    public void setAnticheatProtected(boolean anticheatProtected) {
        this.anticheatProtected = anticheatProtected;
    }

    @Override
    public void setIcon(ItemStack icon) {
        this.icon = icon;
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
    public void setCombo(boolean combo) {
        this.combo = combo;
    }

    @Override
    public void setElo(boolean elo) {
        this.elo = elo;
    }

    @Override
    public void setHorse(boolean horse) {
        this.horse = horse;
    }

    @Override
    public boolean isCombo() {
        return this.combo;
    }

    @Deprecated
    @Override
    public HashSet<Material> getRollbackExtraMaterials() {
        return this.extraMaterialNames.stream().<Material>map(Material::valueOf)
                .collect(Collectors.toCollection(HashSet::new));
    }

    @Override
    public Set<Material> getExtraMaterials() {
        return this.extraMaterialNames.stream().<Material>map(Material::valueOf).collect(Collectors.toSet());
    }

    @Override
    public Set<String> getExtraMaterialNames() {
        return this.extraMaterialNames;
    }

    @Override
    public void addExtraRollbackMaterial(Material material) {
        this.addExtraRollbackMaterial(material.name());
    }

    @Override
    public void addExtraRollbackMaterial(String materialName) {
        if (Objects.equals(materialName, Material.WATER_BUCKET.name())
                || Objects.equals(materialName, Material.WATER.name())) {
            this.extraMaterialNames.add(Material.WATER.name());
            this.extraMaterialNames.add(Material.STATIONARY_WATER.name());
        } else if (Objects.equals(materialName, Material.LAVA_BUCKET.name())
                || Objects.equals(materialName, Material.LAVA.name())) {
            this.extraMaterialNames.add(Material.LAVA.name());
            this.extraMaterialNames.add(Material.STATIONARY_LAVA.name());
        } else if (Objects.equals(materialName, Material.FLINT_AND_STEEL.name())
                || Objects.equals(materialName, Material.FIREBALL.name())) {
            this.extraMaterialNames.add(Material.FIRE.name());
        } else if (Objects.equals(materialName, Material.BOAT.name())) {
            this.extraMaterialNames.add(Material.WOOD.name());
        }
        this.extraMaterialNames.add(materialName.trim());
        this.breakableMaterials = this.collectBreakableMaterials();
        this.allMaterialsBreakable = this.extraMaterialNames.contains("ALL_MATERIALS");
    }

    @Override
    public void setRollbackExtraMaterials(Set<Material> materials) {
        this.extraMaterialNames = materials.stream().map(Enum::name).collect(Collectors.toSet());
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
    public void setNoHunger(boolean noHunger) {
        this.noHunger = noHunger;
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
    public void setBedwars(boolean bedwars) {
        this.bedwars = bedwars;
    }

    @Override
    public boolean isBridges() {
        return this.bridges;
    }

    @Override
    public void setBridges(boolean bridges) {
        this.bridges = bridges;
    }

    @Override
    public boolean isParkour() {
        return this.parkour;
    }

    @Override
    public void setParkour(boolean parkour) {
        this.parkour = parkour;
    }

    @Override
    public boolean isHealthbar() {
        return this.healthbar;
    }

    @Override
    public void setHealthbar(boolean healthbar) {
        this.healthbar = healthbar;
    }

    @Override
    public void setStickSpawn(boolean stickSpawn) {
        this.stickSpawn = stickSpawn;
    }

    @Override
    public boolean isNoBestOfRollback() {
        return this.noBestOfRollback;
    }

    @Override
    public void setNoDeathCountdown(boolean noDeathCountdown) {
        this.noDeathCountdown = noDeathCountdown;
    }

    @Override
    public void setNoBestOfRollback(boolean noBestOfRollback) {
        this.noBestOfRollback = noBestOfRollback;
    }

    @Override
    public boolean isNoDeathCountdown() {
        return this.noDeathCountdown;
    }

    @Override
    public void setBoxing(boolean boxing) {
        this.boxing = boxing;
    }

    @Override
    public void setBedExplosion(Explosion bedExplosion) {
        this.bedExplosion = bedExplosion;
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
    public void setPearlCooldown(int pearlCooldown) {
        this.pearlCooldown = pearlCooldown;
    }

    @Override
    public void setNoDamage(boolean noDamage) {
        this.noDamage = noDamage;
    }

    @Override
    public boolean isNoDamage() {
        return this.noDamage;
    }

    @Override
    public void setNoFallDamage(boolean noFallDamage) {
        this.noFallDamage = noFallDamage;
    }

    @Override
    public boolean isNoFallDamage() {
        return this.noFallDamage;
    }

    @Override
    public void setAutoTNT(boolean autoTNT) {
        this.autoTNT = autoTNT;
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
    public void setShootFireballs(boolean shootFireballs) {
        this.shootFireballs = shootFireballs;
    }

    @Override
    public void setTNTJumps(boolean tntJumps) {
        this.tntJumps = tntJumps;
    }

    @Override
    public boolean isTNTJumps() {
        return this.tntJumps;
    }

    @Override
    public void setFireballJumps(boolean fireballJumps) {
        this.fireballJumps = fireballJumps;
    }

    @Override
    public boolean isFireballJumps() {
        return this.fireballJumps;
    }

    @Override
    public void setKillRegen(boolean killRegen) {
        this.killRegen = killRegen;
    }

    @Override
    public boolean isKillRegen() {
        return this.killRegen;
    }

    @Override
    public void setCraftingEnabled(boolean craftingEnabled) {
        this.craftingEnabled = craftingEnabled;
    }

    @Override
    public boolean isCraftingEnabled() {
        return this.craftingEnabled;
    }

    @Override
    public void setSaturation(float saturation) {
        this.saturation = saturation;
    }

    @Override
    public float getSaturation() {
        return this.saturation;
    }

    @Override
    public void sendFightInfo(Player player) {
        StrikePractice plugin = StrikePractice.getInstance();
        if (this.isBuild()) {
            plugin.sendMessage(player, "fight-start-message.build");
        }
        if (this.isHorse()) {
            plugin.sendMessage(player, "fight-start-message.horse");
        }
        if (this.isCombo()) {
            plugin.sendMessage(player, "fight-start-message.combo");
        }
        if (this.isOnlyBow()) {
            plugin.sendMessage(player, "fight-start-message.only-bow");
        }
    }

    @Override
    public String getFancyName() {
        return this.icon != null && this.icon.hasItemMeta() && this.icon.getItemMeta().hasDisplayName()
                ? this.icon.getItemMeta().getDisplayName() : this.name;
    }
}
