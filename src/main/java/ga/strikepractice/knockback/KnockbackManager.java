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

    public KnockbackManager(StrikePractice var1) {
        this.plugin = var1;
        Bukkit.getLogger().info("StrikePractice >> Loading knockback:");
        this.modes.add(this.defaultKnockback = new KnockbackValues(var1, "default"));
        this.modes.add(this.comboKnockback = new KnockbackValues(var1, "combo"));
        this.onlyCombo = var1.getConfiguration().getBoolean("knockback.only-combo");
        Bukkit.getLogger().info("only-combo: " + this.onlyCombo);
        Bukkit.getLogger().info("Loaded default profiles: default, combo");
        for (BattleKit var3 : var1.kits) {
            if (var1.getConfiguration().get("knockback." + var3.getName() + ".horizontal") != null
                    && !var3.getName().equals("default")
                    && !var3.getName().equals("combo")) {
                this.modes.add(new KnockbackValues(var1, var3.getName()));
                Bukkit.getLogger().info("Loaded kit knockback profile: " + var3.getName());
            }
        }
        Bukkit.getLogger().info("StrikePractice >> Knockback loaded");
    }

    public KnockbackValues getKnockback(BattleKit var1) {
        if (var1 != null) {
            for (KnockbackValues var3 : this.modes) {
                if (var3.getIdentifier().equals(var1.getName())) {
                    return var3;
                }
            }
            return var1.isCombo() ? this.comboKnockback : this.defaultKnockback;
        } else {
            return this.defaultKnockback;
        }
    }

    public KnockbackValues getKnockback(String var1) {
        if (var1 != null) {
            for (KnockbackValues var3 : this.modes) {
                if (var3.getIdentifier().equals(var1)) {
                    return var3;
                }
            }
            return var1.equals("combo") ? this.comboKnockback : this.defaultKnockback;
        } else {
            return this.defaultKnockback;
        }
    }

    public void setOnlyCombo(boolean var1) {
        this.onlyCombo = var1;
    }

    public boolean isOnlyCombo() {
        return this.onlyCombo;
    }

    public void save() {
        for (KnockbackValues var2 : this.modes) {
            var2.save();
        }
        this.plugin.getConfiguration().set("knockback.only-combo", this.onlyCombo);
        this.plugin.saveConfig();
    }
}
