package ga.strikepractice.utils;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

public class EconomyManager {
    private Economy economy;

    public boolean setupEconomy() {
        RegisteredServiceProvider registeredServiceProvider =
                Bukkit.getServer().getServicesManager().getRegistration(Economy.class);
        if (registeredServiceProvider == null) {
            return false;
        }
        this.economy = (Economy) registeredServiceProvider.getProvider();
        return this.economy != null;
    }

    public double getMoney(Player player) {
        return this.isEnabled() ? this.economy.getBalance(player, player.getWorld().getName()) : 0.0;
    }

    public boolean hasMoney(Player player, double amount) {
        return this.isEnabled() ? this.economy.has(player, player.getWorld().getName(), amount) : false;
    }

    public boolean addMoney(Player player, double amount) {
        if (!this.isEnabled()) {
            return false;
        }

        EconomyResponse economyResponse = this.economy.depositPlayer(player, player.getWorld().getName(), amount);
        return economyResponse.transactionSuccess();
    }

    public boolean withdrawMoney(Player player, double amount) {
        if (this.isEnabled()) {
            EconomyResponse economyResponse =
                    this.economy.withdrawPlayer(player, player.getWorld().getName(), amount);
            if (economyResponse.transactionSuccess()) {
                return true;
            }
            player.sendMessage(economyResponse.errorMessage);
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
