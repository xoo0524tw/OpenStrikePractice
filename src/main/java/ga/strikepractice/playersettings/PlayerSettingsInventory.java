package ga.strikepractice.playersettings;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fights.duel.DuelRequestSender;
import ga.strikepractice.language.LanguageManager;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.permissions.PermissionsManager;
import ga.strikepractice.scoreboard.ScoreboardUpdater;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.SoundManager;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class PlayerSettingsInventory {
    public static PlayerSettingsInventory settingsInventory;

    private static final Set<PlayerSettingItem> settingItems = new HashSet<>();

    final Map<UUID, Long> clickCooldowns = new HashMap<>();

    private final String title;

    public PlayerSettingsInventory(final StrikePractice plugin) {
        this.title = CommonUtil.translateColors(plugin.getConfiguration().getString("player-settings.title"));
        settingItems.add(new PlayerSettingItem() {
                    @Override
            public void onClick(Player player) {
                PlayerSettings.getPlayerSettings(player)
                        .setAdminScoreboard(!PlayerSettings.getPlayerSettings(player).isAdminScoreboard());
                ScoreboardUpdater.addUpdateNextTick(player.getUniqueId());
            }

                    @Override
            public int getSlot() {
                return StrikePractice.getInstance().getConfiguration().getInt("player-settings.inventory-size") - 1;
            }

                    @Override
            public ItemStack getItem(Player player) {
                return ItemStackUtil.createItem(Material.PAPER, ChatColor.RED + "Admin Scoreboard", (byte) 0,
                        player == null ? Collections.singletonList("") : PlayerSettingsInventory.this.getLore(
                        PlayerSettings.getPlayerSettings(player).isAdminScoreboard()));
            }

                    @Override
            public boolean isAdminOnly() {
                return true;
            }
        });
        if (plugin.getPlayerHider() != null) {
            settingItems.add(new PlayerSettingItem() {
                        @Override
                public void onClick(Player player) {
                    PlayerSettings.getPlayerSettings(player)
                            .setHideOtherPlayers(!PlayerSettings.getPlayerSettings(player).isHideOtherPlayers());
                    plugin.getPlayerHider().updateVisibility(player);
                }

                        @Override
                public int getSlot() {
                    return plugin.getConfiguration().getInt("player-settings.hide-players-slot");
                }

                        @Override
                public ItemStack getItem(Player player) {
                    return ItemStackUtil.createItem(Material.getMaterial(plugin.getConfiguration()
                            .getString("player-settings.hide-players-item")), CommonUtil.translateColors(
                            plugin.getConfiguration().getString("player-settings.hide-players-name")), (byte) 0,
                            player == null ? Collections.singletonList("") : PlayerSettingsInventory.this.getLore(
                            PlayerSettings.getPlayerSettings(player).isHideOtherPlayers()));
                }

                        @Override
                public boolean isAdminOnly() {
                    return false;
                }
            });
        }
        settingItems.add(new PlayerSettingItem() {
            final ItemStack languageItem = ItemStackUtil.createItem(Material.getMaterial(plugin.getConfiguration()
                    .getString("player-settings.language-item")), CommonUtil.translateColors(
                    plugin.getConfiguration().getString("player-settings.language-name")));

                    @Override
            public void onClick(Player player) {
                LanguageManager.open(player, plugin);
            }

                    @Override
            public int getSlot() {
                return plugin.getConfiguration().getInt("player-settings.language-slot");
            }

                    @Override
            public ItemStack getItem(Player player) {
                return this.languageItem;
            }

                    @Override
            public boolean isAdminOnly() {
                return false;
            }
        });
        settingItems.add(new PlayerSettingItem() {
            final ItemStack duelRequestsItem = ItemStackUtil.createItem(Material.getMaterial(
                    plugin.getConfiguration().getString("player-settings.duel-requests-item")),
                    CommonUtil.translateColors(plugin.getConfiguration()
                    .getString("player-settings.duel-requests-name")));

                    @Override
            public void onClick(Player player) {
                DuelRequestSender.openDuelInventory(player, plugin);
            }

                    @Override
            public int getSlot() {
                return plugin.getConfiguration().getInt("player-settings.duel-requests-slot");
            }

                    @Override
            public ItemStack getItem(Player player) {
                return this.duelRequestsItem;
            }

                    @Override
            public boolean isAdminOnly() {
                return false;
            }
        });
        settingItems.add(new PlayerSettingItem() {
                    @Override
            public void onClick(Player player) {
                PlayerSettings settings = PlayerSettings.getPlayerSettings(player);
                settings.setScoreboardDisabled(!settings.isScoreboardDisabled());
                ScoreboardUpdater.addUpdateNextTick(player.getUniqueId());
            }

                    @Override
            public int getSlot() {
                return plugin.getConfiguration().getInt("player-settings.scoreboard-slot");
            }

                    @Override
            public ItemStack getItem(Player player) {
                return ItemStackUtil.createItem(Material.getMaterial(plugin.getConfiguration()
                        .getString("player-settings.scoreboard-item")), CommonUtil.translateColors(
                        plugin.getConfiguration().getString("player-settings.scoreboard-name")), (byte) 0,
                        player == null ? Collections.singletonList("") : PlayerSettingsInventory.this.getLore(
                        !PlayerSettings.getPlayerSettings(player).isScoreboardDisabled()));
            }

                    @Override
            public boolean isAdminOnly() {
                return false;
            }
        });
    }

    private List<String> getLore(boolean enabled) {
        String enabledText = enabled ? ChatColor.GREEN + "" + ChatColor.BOLD + "→Enabled"
                : ChatColor.GREEN + "Enabled";
        String disabledText = !enabled ? ChatColor.RED + "" + ChatColor.BOLD + "→Disabled"
                : ChatColor.RED + "Disabled";
        return Arrays.asList(enabledText, disabledText);
    }

    public String getTitle() {
        return this.title;
    }

    public int getItemIndex(PlayerSettingItem playerSettingItem) {
        int count = 0;
        for (PlayerSettingItem currentPlayerSettingItem : settingItems) {
            if (currentPlayerSettingItem.equals(playerSettingItem)) {
                return count;
            }
            count++;
        }
        return 0;
    }

    public boolean executeClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player && ItemStackUtil.isValid(event.getCurrentItem())
                && event.getView().getTitle().equals(this.getTitle())) {
            long lastClick = this.clickCooldowns.getOrDefault(event.getWhoClicked().getUniqueId(), 0L);
            event.setCancelled(true);
            if (System.currentTimeMillis() - lastClick > 500L) {
                PlayerSettingItem playerSettingItem =
                        this.findItem(event.getCurrentItem().getType(), event.getSlot());
                if (playerSettingItem != null) {
                    this.clickCooldowns.put(event.getWhoClicked().getUniqueId(), System.currentTimeMillis());
                    SoundManager.playSoundForPlayer((Player) event.getWhoClicked(),
                            event.getWhoClicked().getLocation(), "CHICKEN_EGG_POP", 1.0F, 0.7F);
                    playerSettingItem.onClick((Player) event.getWhoClicked());
                    event.getInventory().setItem(event.getSlot(),
                            playerSettingItem.getItem((Player) event.getWhoClicked()));
                    return true;
                }
            }
        }
        return false;
    }

    public void openInventory(Player player) {
        Inventory inventory = Bukkit.createInventory(null, this.getSize(), this.title);
        for (PlayerSettingItem playerSettingItem : settingItems) {
            if (playerSettingItem.getSlot() < 54 && (!playerSettingItem.isAdminOnly()
                    || PermissionsManager.hasPermission(player, Permission.ADMIN))) {
                inventory.setItem(playerSettingItem.getSlot(), playerSettingItem.getItem(player));
            }
        }
        player.openInventory(inventory);
    }

    private int getSize() {
        int size = 9;
        for (PlayerSettingItem playerSettingItem : settingItems) {
            if (playerSettingItem.getSlot() > size) {
                if (playerSettingItem.getSlot() >= 9) {
                    size = 18;
                }
                if (playerSettingItem.getSlot() >= 18) {
                    size = 27;
                }
                if (playerSettingItem.getSlot() >= 27) {
                    size = 36;
                }
                if (playerSettingItem.getSlot() >= 36) {
                    size = 45;
                }
                if (playerSettingItem.getSlot() >= 45) {
                    size = 54;
                }
            }
        }
        int playerSettingsInventorySize = StrikePractice.getInstance().getConfiguration()
                .getInt("player-settings.inventory-size");
        return Math.max(size, playerSettingsInventorySize);
    }

    private PlayerSettingItem findItem(Material material, int data) {
        for (PlayerSettingItem playerSettingItem : settingItems) {
            if (playerSettingItem.getItem(null).getType() == material && data == playerSettingItem.getSlot()) {
                return playerSettingItem;
            }
        }
        return null;
    }
}
