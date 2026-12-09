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

    public PlayerSettingsInventory(final StrikePractice var1) {
        this.title =
                CommonUtil.translateColors(
                        var1.getConfiguration().getString("player-settings.title"));
        settingItems.add(
                new PlayerSettingItem() {

                    @Override
                    public void onClick(Player var1) {
                        PlayerSettings.getPlayerSettings(var1)
                                .setAdminScoreboard(
                                        !PlayerSettings.getPlayerSettings(var1)
                                                .isAdminScoreboard());
                        ScoreboardUpdater.addUpdateNextTick(var1.getUniqueId());
                    }

                    @Override
                    public int getSlot() {
                        return StrikePractice.getInstance()
                                        .getConfiguration()
                                        .getInt("player-settings.inventory-size")
                                - 1;
                    }

                    @Override
                    public ItemStack getItem(Player var1) {
                        return ItemStackUtil.createItem(
                                Material.PAPER,
                                ChatColor.RED + "Admin Scoreboard",
                                (byte) 0,
                                var1 == null
                                        ? Collections.singletonList("")
                                        : PlayerSettingsInventory.this.getLore(
                                                PlayerSettings.getPlayerSettings(var1)
                                                        .isAdminScoreboard()));
                    }

                    @Override
                    public boolean isAdminOnly() {
                        return true;
                    }
                });
        if (var1.getPlayerHider() != null) {
            settingItems.add(
                    new PlayerSettingItem() {

                        @Override
                        public void onClick(Player var1x) {
                            PlayerSettings.getPlayerSettings(var1x)
                                    .setHideOtherPlayers(
                                            !PlayerSettings.getPlayerSettings(var1x)
                                                    .isHideOtherPlayers());
                            var1.getPlayerHider().updateVisibility(var1x);
                        }

                        @Override
                        public int getSlot() {
                            return var1.getConfiguration()
                                    .getInt("player-settings.hide-players-slot");
                        }

                        @Override
                        public ItemStack getItem(Player var1x) {
                            return ItemStackUtil.createItem(
                                    Material.getMaterial(
                                            var1.getConfiguration()
                                                    .getString(
                                                            "player-settings.hide-players-item")),
                                    CommonUtil.translateColors(
                                            var1.getConfiguration()
                                                    .getString(
                                                            "player-settings.hide-players-name")),
                                    (byte) 0,
                                    var1x == null
                                            ? Collections.singletonList("")
                                            : PlayerSettingsInventory.this.getLore(
                                                    PlayerSettings.getPlayerSettings(var1x)
                                                            .isHideOtherPlayers()));
                        }

                        @Override
                        public boolean isAdminOnly() {
                            return false;
                        }
                    });
        }
        settingItems.add(
                new PlayerSettingItem() {

                    final ItemStack languageItem =
                            ItemStackUtil.createItem(
                                    Material.getMaterial(
                                            var1.getConfiguration()
                                                    .getString("player-settings.language-item")),
                                    CommonUtil.translateColors(
                                            var1.getConfiguration()
                                                    .getString("player-settings.language-name")));

                    @Override
                    public void onClick(Player var1x) {
                        LanguageManager.open(var1x, var1);
                    }

                    @Override
                    public int getSlot() {
                        return var1.getConfiguration().getInt("player-settings.language-slot");
                    }

                    @Override
                    public ItemStack getItem(Player var1x) {
                        return this.languageItem;
                    }

                    @Override
                    public boolean isAdminOnly() {
                        return false;
                    }
                });
        settingItems.add(
                new PlayerSettingItem() {

                    final ItemStack duelRequestsItem =
                            ItemStackUtil.createItem(
                                    Material.getMaterial(
                                            var1.getConfiguration()
                                                    .getString(
                                                            "player-settings.duel-requests-item")),
                                    CommonUtil.translateColors(
                                            var1.getConfiguration()
                                                    .getString(
                                                            "player-settings.duel-requests-name")));

                    @Override
                    public void onClick(Player var1x) {
                        DuelRequestSender.openDuelInventory(var1x, var1);
                    }

                    @Override
                    public int getSlot() {
                        return var1.getConfiguration().getInt("player-settings.duel-requests-slot");
                    }

                    @Override
                    public ItemStack getItem(Player var1x) {
                        return this.duelRequestsItem;
                    }

                    @Override
                    public boolean isAdminOnly() {
                        return false;
                    }
                });
        settingItems.add(
                new PlayerSettingItem() {

                    @Override
                    public void onClick(Player var1x) {
                        PlayerSettings var2 = PlayerSettings.getPlayerSettings(var1x);
                        var2.setScoreboardDisabled(!var2.isScoreboardDisabled());
                        ScoreboardUpdater.addUpdateNextTick(var1x.getUniqueId());
                    }

                    @Override
                    public int getSlot() {
                        return var1.getConfiguration().getInt("player-settings.scoreboard-slot");
                    }

                    @Override
                    public ItemStack getItem(Player var1x) {
                        return ItemStackUtil.createItem(
                                Material.getMaterial(
                                        var1.getConfiguration()
                                                .getString("player-settings.scoreboard-item")),
                                CommonUtil.translateColors(
                                        var1.getConfiguration()
                                                .getString("player-settings.scoreboard-name")),
                                (byte) 0,
                                var1x == null
                                        ? Collections.singletonList("")
                                        : PlayerSettingsInventory.this.getLore(
                                                !PlayerSettings.getPlayerSettings(var1x)
                                                        .isScoreboardDisabled()));
                    }

                    @Override
                    public boolean isAdminOnly() {
                        return false;
                    }
                });
    }

    private List<String> getLore(boolean var1) {
        String var2 =
                var1
                        ? ChatColor.GREEN + "" + ChatColor.BOLD + "→Enabled"
                        : ChatColor.GREEN + "Enabled";
        String var3 =
                !var1
                        ? ChatColor.RED + "" + ChatColor.BOLD + "→Disabled"
                        : ChatColor.RED + "Disabled";
        return Arrays.asList(var2, var3);
    }

    public String getTitle() {
        return this.title;
    }

    public int getItemIndex(PlayerSettingItem var1) {
        int var2 = 0;
        for (PlayerSettingItem var4 : settingItems) {
            if (var4.equals(var1)) {
                return var2;
            }
            var2++;
        }
        return 0;
    }

    public boolean executeClick(InventoryClickEvent var1) {
        if (var1.getWhoClicked() instanceof Player
                && ItemStackUtil.isValid(var1.getCurrentItem())
                && var1.getView().getTitle().equals(this.getTitle())) {
            long var2 = this.clickCooldowns.getOrDefault(var1.getWhoClicked().getUniqueId(), 0L);
            var1.setCancelled(true);
            if (System.currentTimeMillis() - var2 > 500L) {
                PlayerSettingItem var4 =
                        this.findItem(var1.getCurrentItem().getType(), var1.getSlot());
                if (var4 != null) {
                    this.clickCooldowns.put(
                            var1.getWhoClicked().getUniqueId(), System.currentTimeMillis());
                    SoundManager.playSoundForPlayer(
                            (Player) var1.getWhoClicked(),
                            var1.getWhoClicked().getLocation(),
                            "CHICKEN_EGG_POP",
                            1.0F,
                            0.7F);
                    var4.onClick((Player) var1.getWhoClicked());
                    var1.getInventory()
                            .setItem(var1.getSlot(), var4.getItem((Player) var1.getWhoClicked()));
                    return true;
                }
            }
        }
        return false;
    }

    public void openInventory(Player var1) {
        Inventory var2 = Bukkit.createInventory(null, this.getSize(), this.title);
        for (PlayerSettingItem var4 : settingItems) {
            if (var4.getSlot() < 54
                    && (!var4.isAdminOnly()
                            || PermissionsManager.hasPermission(var1, Permission.ADMIN))) {
                var2.setItem(var4.getSlot(), var4.getItem(var1));
            }
        }
        var1.openInventory(var2);
    }

    private int getSize() {
        int var1 = 9;
        for (PlayerSettingItem var3 : settingItems) {
            if (var3.getSlot() > var1) {
                if (var3.getSlot() >= 9) {
                    var1 = 18;
                }
                if (var3.getSlot() >= 18) {
                    var1 = 27;
                }
                if (var3.getSlot() >= 27) {
                    var1 = 36;
                }
                if (var3.getSlot() >= 36) {
                    var1 = 45;
                }
                if (var3.getSlot() >= 45) {
                    var1 = 54;
                }
            }
        }
        int var4 =
                StrikePractice.getInstance()
                        .getConfiguration()
                        .getInt("player-settings.inventory-size");
        return Math.max(var1, var4);
    }

    private PlayerSettingItem findItem(Material var1, int var2) {
        for (PlayerSettingItem var4 : settingItems) {
            if (var4.getItem(null).getType() == var1 && var2 == var4.getSlot()) {
                return var4;
            }
        }
        return null;
    }
}
