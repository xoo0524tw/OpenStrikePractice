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
        Set var10001 = section.getConfigurationSection("profiles").getKeys(false);
        Iterable var2 = var10001;
        BotSettings var11 = this;
        Iterable var4 = var2;
        ArrayList var5 = new ArrayList(CollectionsKt.collectionSizeOrDefault(var2, 10));
        for (Object var8 : var4) {
            String var9 = (String) var8;
            ArrayList var12 = var5;
            var12.add(new BotProfile(section.getConfigurationSection("profiles." + var9)));
        }
        this.profiles = var5;
        this.icon = section.getItemStack("icon");
        String var10000 = section.getString("pathfinder", "CITIZENS");
        var10000 = var10000.toUpperCase(Locale.ROOT);
        String var16 = var10000;
        PathfinderType var17;
        try {
            var17 = PathfinderType.valueOf(var16);
        } catch (IllegalArgumentException var13) {
            var10000 = section.getCurrentPath();
            String var23 = var10000;
            String[] var18 = new String[] {"."};
            var23 = (String) CollectionsKt.lastOrNull(StringsKt.split(var23, var18, false, 0));
            if (var23 == null) {
                var23 = "unknown";
            }
            String var19 = var23;
            Bukkit.getLogger()
                    .warning(
                            "Invalid pathfinder type '"
                                    + var16
                                    + "' for bot '"
                                    + var19
                                    + "' in bots.yml. Valid values: "
                                    + PathfinderType.values()
                                    + " Falling back to CITIZENS.");
            var17 = PathfinderType.dP;
        }
        this.pathfinderType = var17;
        this.cps = section.getInt("cps", 10);
        this.reach = section.getDouble("reach");
        this.attackDelay = section.getInt("attack-delay");
        String var25 = section.getString("tag-color", "RED");
        Intrinsics.checkNotNull(var25);
        this.tagColor = var25;
        this.pathUpdateRate = section.getInt("path-update-rate");
        this.potMissChance = section.getDouble("miss-chance.potion");
        this.hitMissChance = section.getDouble("miss-chance.attack");
        String var26 = section.getString("search-range", "200");
        this.searchRange = Float.parseFloat(var26);
        String var27 = section.getString("speed-modifier", "1.0");
        this.speedModifier = Float.parseFloat(var27);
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
        NPC var10000 =
                this.profiles
                        .get(new Random().nextInt(this.profiles.size()))
                        .spawnNPC(this.tagColor);
        if (var10000 == null) {
            return null;
        }
        NPC var2 = var10000;
        AITrait var3 = (AITrait) var2.getOrAddTrait(CombatVersion.current().getTraitClass());
        var3.applySettings(this);
        if (!location.getChunk().isLoaded()) {
            location.getChunk().load();
        }
        var2.spawn(location);
        this.applyToNPC(var2);
        return var2;
    }

    public final void applyToNPC(NPC npc) {
        NavigatorParameters var2 = npc.getNavigator().getLocalParameters();
        var2.attackRange(this.reach);
        var2.range(this.searchRange);
        var2.speedModifier(this.speedModifier);
        var2.updatePathRate(this.pathUpdateRate);
        switch (this.pathfinderType) {
            case dO:
                var2.useNewPathfinder(false);
                break;
            case dQ:
            case dP:
                var2.useNewPathfinder(true);
        }
        if (CombatVersion.current() == CombatVersion.dX) {
            var2.attackDelayTicks(this.attackDelay);
        } else if (npc.isSpawned() && npc.getEntity() instanceof Player) {
            Entity var10000 = npc.getEntity();
            Intrinsics.checkNotNull(
                    var10000, "null cannot be cast to non-null type org.bukkit.entity.Player");
            Player var3 = (Player) var10000;
            if (var3.isValid()) {
                ;
            }
        }
    }
}
