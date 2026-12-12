package ga.strikepractice.knockback;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;

import org.bukkit.Bukkit;

import java.util.HashSet;

public class KnockbackManager {
    private final HashSet<KnockbackValues> modes = new HashSet<>();
    private final StrikePractice plugin;
    private final KnockbackValues defaultKnockback;
    private final KnockbackValues comboKnockback;
    private boolean onlyCombo;

    public KnockbackManager(StrikePractice plugin) {
        this.plugin = plugin;
        Bukkit.getLogger().info("StrikePractice >> Loading knockback:");
        this.modes.add(this.defaultKnockback = new KnockbackValues(plugin, "default"));
        this.modes.add(this.comboKnockback = new KnockbackValues(plugin, "combo"));
        this.onlyCombo = plugin.getConfiguration().getBoolean("knockback.only-combo");
        Bukkit.getLogger().info("only-combo: " + this.onlyCombo);
        Bukkit.getLogger().info("Loaded default profiles: default, combo");
        for (BattleKit kit : plugin.kits) {
            if (plugin.getConfiguration().get("knockback." + kit.getName() + ".horizontal") != null
                    && !kit.getName().equals("default") && !kit.getName().equals("combo")) {
                this.modes.add(new KnockbackValues(plugin, kit.getName()));
                Bukkit.getLogger().info("Loaded kit knockback profile: " + kit.getName());
            }
        }
        Bukkit.getLogger().info("StrikePractice >> Knockback loaded");
    }

    public KnockbackValues getKnockback(BattleKit kit) {
        if (kit == null) {
            return this.defaultKnockback;
        }

        for (KnockbackValues knockbackValues : this.modes) {
            if (knockbackValues.getIdentifier().equals(kit.getName())) {
                return knockbackValues;
            }
        }
        return kit.isCombo() ? this.comboKnockback : this.defaultKnockback;
    }

    public KnockbackValues getKnockback(String identifier) {
        if (identifier == null) {
            return this.defaultKnockback;
        }

        for (KnockbackValues knockbackValues : this.modes) {
            if (knockbackValues.getIdentifier().equals(identifier)) {
                return knockbackValues;
            }
        }
        return identifier.equals("combo") ? this.comboKnockback : this.defaultKnockback;
    }

    public void setOnlyCombo(boolean onlyCombo) {
        this.onlyCombo = onlyCombo;
    }

    public boolean isOnlyCombo() {
        return this.onlyCombo;
    }

    public void save() {
        for (KnockbackValues knockbackValues : this.modes) {
            knockbackValues.save();
        }
        this.plugin.getConfiguration().set("knockback.only-combo", this.onlyCombo);
        this.plugin.saveConfig();
    }
}
