package ga.strikepractice.fights.savedfights;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fightinventory.FightInventory;
import ga.strikepractice.fights.FightStatistics;
import ga.strikepractice.utils.ItemStackUtil;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;

public final class ExampleSavedFight {

    private ExampleSavedFight() {}

    public static LegacySavedFight createDefault() {
        return createWithInventory(StrikePractice.getInstance().kits.get(0).getInv());
    }

    public static LegacySavedFight createWithInventory(ItemStack[] var0) {
        LegacySavedFight var1 = new LegacySavedFight();
        UUID var2 = UUID.randomUUID();
        UUID var3 = UUID.randomUUID();
        var1.getWinners().put(var2, "exampleWinner");
        var1.getLosers().put(var3, "exampleLoser");
        var1.setArena("Arena Name");
        var1.setKit("kit name");
        var1.setCombo(true);
        var1.setElo(true);
        var1.setBuild(true);
        var1.setHorse(true);
        var1.setOnlyBow(true);
        FightInventory var4 = new FightInventory(StrikePractice.getInstance());
        var4.setStatistics(new FightStatistics());
        var4.setBoots(ItemStackUtil.createItem(Material.DIAMOND_BOOTS, null, (byte) 37));
        var4.setChestplate(ItemStackUtil.createItem(Material.DIAMOND_CHESTPLATE, null, (byte) 37));
        var4.setLeggings(ItemStackUtil.createItem(Material.DIAMOND_LEGGINGS, null, (byte) 37));
        var4.setHelmet(ItemStackUtil.createItem(Material.DIAMOND_HELMET, null, (byte) 37));
        var4.setDead(true);
        var4.setFood(16);
        var4.setEffects(
                Collections.singletonList(
                        new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 150, 0)));
        var4.setHealth(0.0);
        var4.setOwner("exampleLoser");
        var4.setUUID(UUID.randomUUID());
        var4.setOwnerUUID(var3);
        var4.setMainInv(var0);
        FightInventory var5 = new FightInventory(StrikePractice.getInstance());
        var5.setStatistics(new FightStatistics());
        var5.setBoots(new ItemStack(Material.DIAMOND_BOOTS));
        var5.setChestplate(new ItemStack(Material.DIAMOND_CHESTPLATE));
        var5.setLeggings(new ItemStack(Material.DIAMOND_LEGGINGS));
        var5.setHelmet(new ItemStack(Material.DIAMOND_HELMET));
        var5.setDead(false);
        var5.setFood(20);
        var5.setEffects(
                Arrays.asList(
                        new PotionEffect(PotionEffectType.SPEED, 30, 1),
                        new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 150, 0)));
        var5.setHealth(20.0);
        var5.setOwner("exampleWinner");
        var5.setUUID(UUID.randomUUID());
        var5.setOwnerUUID(var2);
        var5.setMainInv(var0);
        var1.setLosersInventories(Collections.singletonList(var4));
        var1.setWinnersInventories(Collections.singletonList(var5));
        int var6 = 1010;
        Integer var7 = 1000;
        int var8 = 7;
        var1.getLosersNewElo().add(var6 - var8);
        var1.getLosersOldElo().add(var6);
        var1.getWinnersNewElo().add(var7 + var8);
        var1.getWinnersOldElo().add(var7);
        var1.setStarted((long) (System.currentTimeMillis() - 210000.0));
        var1.setEnded(System.currentTimeMillis());
        var1.setPlaybackUUID(UUID.randomUUID());
        var1.getHits().add(68);
        var1.getLongestCombo().add(6);
        var1.getPotionsThrown().add(13);
        var1.getPotionsMissed().add(2);
        var1.getPotionAccuracy().add(35);
        var1.getHits().add(37);
        var1.getLongestCombo().add(4);
        var1.getPotionsThrown().add(21);
        var1.getPotionsMissed().add(4);
        var1.getPotionAccuracy().add(40);
        return var1;
    }
}
