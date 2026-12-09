package ga.strikepractice.utils;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

public class EconomyManager {
    private Economy economy;

    public boolean setupEconomy() {
        RegisteredServiceProvider var1 =
                Bukkit.getServer().getServicesManager().getRegistration(Economy.class);
        if (var1 == null) {
            return false;
        }
        this.economy = (Economy) var1.getProvider();
        return this.economy != null;
    }

    public double getMoney(Player var1) {
        return this.isEnabled() ? this.economy.getBalance(var1, var1.getWorld().getName()) : 0.0;
    }

    public boolean hasMoney(Player var1, double var2) {
        return this.isEnabled() ? this.economy.has(var1, var1.getWorld().getName(), var2) : false;
    }

    public boolean addMoney(Player var1, double var2) {
        if (this.isEnabled()) {
            EconomyResponse var4 =
                    this.economy.depositPlayer(var1, var1.getWorld().getName(), var2);
            return var4.transactionSuccess();
        } else {
            return false;
        }
    }

    public boolean withdrawMoney(Player var1, double var2) {
        if (this.isEnabled()) {
            EconomyResponse var4 =
                    this.economy.withdrawPlayer(var1, var1.getWorld().getName(), var2);
            if (var4.transactionSuccess()) {
                return true;
            }
            var1.sendMessage(var4.errorMessage);
        }
        return false;
    }

    public boolean isEnabled() {
        return this.economy != null;
    }

    public Economy getEconomy() {
        return this.economy;
    }
}
