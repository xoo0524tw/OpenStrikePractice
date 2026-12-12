package ga.strikepractice.bot;

import ga.strikepractice.bot.ai.AITrait;
import ga.strikepractice.bot.ai.CombatVersion;
import ga.strikepractice.bot.profile.BotProfile;

import kotlin.collections.CollectionsKt;
import kotlin.jvm.internal.Intrinsics;
import kotlin.text.StringsKt;

import net.citizensnpcs.api.ai.NavigatorParameters;
import net.citizensnpcs.api.npc.NPC;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

public final class BotSettings {
    private final List<BotProfile> profiles;
    private final ItemStack icon;
    private final PathfinderType pathfinderType;
    private final int cps;
    private final double reach;
    private final int attackDelay;
    private final String tagColor;
    private final int pathUpdateRate;
    private final double potMissChance;
    private final double hitMissChance;
    private final float searchRange;
    private final float speedModifier;
    private final long inventoryArrangeDelay;
    private final boolean criticalHits;
    private final double criticalHitChance;
    private final int critRequiredCombo;
    private final boolean strafe;
    private final int strafeRequiredCombo;
    private final double strafeMinDistance;
    private final double strafeMaxDistance;
    private final boolean fastPot;
    private final boolean wTap;

    public BotSettings(ConfigurationSection section) {
        Set profileNames = section.getConfigurationSection("profiles").getKeys(false);
        Iterable pathfinders = profileNames;
        BotSettings botSettings = this;
        Iterable source = pathfinders;
        ArrayList profiles = new ArrayList(CollectionsKt.collectionSizeOrDefault(pathfinders, 10));
        for (Object rawString : source) {
            String pathfinderName = (String) rawString;
            ArrayList results = profiles;
            results.add(new BotProfile(section.getConfigurationSection("profiles." + pathfinderName)));
        }
        this.profiles = profiles;
        this.icon = section.getItemStack("icon");
        String pathfinder = section.getString("pathfinder", "CITIZENS");
        pathfinder = pathfinder.toUpperCase(Locale.ROOT);
        String pathfinderType = pathfinder;
        PathfinderType selectedPathfinderType;
        try {
            selectedPathfinderType = PathfinderType.valueOf(pathfinderType);
        } catch (IllegalArgumentException ignored) {
            pathfinder = section.getCurrentPath();
            String selectedType = pathfinder;
            String[] parts = new String[] {"."};
            selectedType = (String) CollectionsKt.lastOrNull(StringsKt.split(selectedType, parts, false, 0));
            if (selectedType == null) {
                selectedType = "unknown";
            }
            String invalidType = selectedType;
            Bukkit.getLogger().warning("Invalid pathfinder type '" + pathfinderType + "' for bot '" + invalidType
                    + "' in bots.yml. Valid values: " + PathfinderType.values() + " Falling back to CITIZENS.");
            selectedPathfinderType = PathfinderType.dP;
        }
        this.pathfinderType = selectedPathfinderType;
        this.cps = section.getInt("cps", 10);
        this.reach = section.getDouble("reach");
        this.attackDelay = section.getInt("attack-delay");
        String tagColor = section.getString("tag-color", "RED");
        Intrinsics.checkNotNull(tagColor);
        this.tagColor = tagColor;
        this.pathUpdateRate = section.getInt("path-update-rate");
        this.potMissChance = section.getDouble("miss-chance.potion");
        this.hitMissChance = section.getDouble("miss-chance.attack");
        String searchRange = section.getString("search-range", "200");
        this.searchRange = Float.parseFloat(searchRange);
        String speedModifier = section.getString("speed-modifier", "1.0");
        this.speedModifier = Float.parseFloat(speedModifier);
        this.inventoryArrangeDelay = section.getLong("inventory-arrange-delay", 2000L);
        this.criticalHits = section.getBoolean("critical-hits.enabled");
        this.criticalHitChance = section.getDouble("critical-hits.chance");
        this.critRequiredCombo = section.getInt("critical-hits.required-combo");
        this.strafe = section.getBoolean("strafe.enabled");
        this.strafeRequiredCombo = section.getInt("strafe.required-combo");
        this.strafeMinDistance = section.getDouble("strafe.move-distance.min");
        this.strafeMaxDistance = section.getDouble("strafe.move-distance.max");
        this.fastPot = section.getBoolean("fast-potions");
        this.wTap = section.getBoolean("w-tap.enabled");
    }

    public final ItemStack getIcon() {
        return this.icon;
    }

    public final PathfinderType getPathfinderType() {
        return this.pathfinderType;
    }

    public final int getCps() {
        return this.cps;
    }

    public final double getReach() {
        return this.reach;
    }

    public final int getAttackDelay() {
        return this.attackDelay;
    }

    public final String getTagColor() {
        return this.tagColor;
    }

    public final int getPathUpdateRate() {
        return this.pathUpdateRate;
    }

    public final double getPotMissChance() {
        return this.potMissChance;
    }

    public final double getHitMissChance() {
        return this.hitMissChance;
    }

    public final float getSearchRange() {
        return this.searchRange;
    }

    public final float getSpeedModifier() {
        return this.speedModifier;
    }

    public final long getInventoryArrangeDelay() {
        return this.inventoryArrangeDelay;
    }

    public final boolean getCriticalHits() {
        return this.criticalHits;
    }

    public final double getCriticalHitChance() {
        return this.criticalHitChance;
    }

    public final int getCritRequiredCombo() {
        return this.critRequiredCombo;
    }

    public final boolean getStrafe() {
        return this.strafe;
    }

    public final int getStrafeRequiredCombo() {
        return this.strafeRequiredCombo;
    }

    public final double getStrafeMinDistance() {
        return this.strafeMinDistance;
    }

    public final double getStrafeMaxDistance() {
        return this.strafeMaxDistance;
    }

    public final boolean getFastPot() {
        return this.fastPot;
    }

    public final boolean getWTap() {
        return this.wTap;
    }

    public final NPC createNPC(Location location) {
        NPC npc = this.profiles.get(new Random().nextInt(this.profiles.size())).spawnNPC(this.tagColor);
        if (npc == null) {
            return null;
        }
        NPC createdNpc = npc;
        AITrait aiTrait = (AITrait) createdNpc.getOrAddTrait(CombatVersion.current().getTraitClass());
        aiTrait.applySettings(this);
        if (!location.getChunk().isLoaded()) {
            location.getChunk().load();
        }
        createdNpc.spawn(location);
        this.applyToNPC(createdNpc);
        return createdNpc;
    }

    public final void applyToNPC(NPC npc) {
        NavigatorParameters navigatorParameters = npc.getNavigator().getLocalParameters();
        navigatorParameters.attackRange(this.reach);
        navigatorParameters.range(this.searchRange);
        navigatorParameters.speedModifier(this.speedModifier);
        navigatorParameters.updatePathRate(this.pathUpdateRate);
        switch (this.pathfinderType) {
            case dO:
                navigatorParameters.useNewPathfinder(false);
                break;
            case dQ:
            case dP:
                navigatorParameters.useNewPathfinder(true);
        }
        if (CombatVersion.current() == CombatVersion.dX) {
            navigatorParameters.attackDelayTicks(this.attackDelay);
        } else if (npc.isSpawned() && npc.getEntity() instanceof Player) {
            Entity entity = npc.getEntity();
            Intrinsics.checkNotNull(entity, "null cannot be cast to non-null type org.bukkit.entity.Player");
            Player player = (Player) entity;
            if (player.isValid()) {
                ;
            }
        }
    }
}
