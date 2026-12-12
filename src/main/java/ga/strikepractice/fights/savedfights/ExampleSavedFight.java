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

    public static LegacySavedFight createWithInventory(ItemStack[] items) {
        LegacySavedFight legacySavedFight = new LegacySavedFight();
        UUID playerId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        legacySavedFight.getWinners().put(playerId, "exampleWinner");
        legacySavedFight.getLosers().put(targetId, "exampleLoser");
        legacySavedFight.setArena("Arena Name");
        legacySavedFight.setKit("kit name");
        legacySavedFight.setCombo(true);
        legacySavedFight.setElo(true);
        legacySavedFight.setBuild(true);
        legacySavedFight.setHorse(true);
        legacySavedFight.setOnlyBow(true);
        FightInventory fightInventory = new FightInventory(StrikePractice.getInstance());
        fightInventory.setStatistics(new FightStatistics());
        fightInventory.setBoots(ItemStackUtil.createItem(Material.DIAMOND_BOOTS, null, (byte) 37));
        fightInventory.setChestplate(ItemStackUtil.createItem(Material.DIAMOND_CHESTPLATE, null, (byte) 37));
        fightInventory.setLeggings(ItemStackUtil.createItem(Material.DIAMOND_LEGGINGS, null, (byte) 37));
        fightInventory.setHelmet(ItemStackUtil.createItem(Material.DIAMOND_HELMET, null, (byte) 37));
        fightInventory.setDead(true);
        fightInventory.setFood(16);
        fightInventory.setEffects(Collections.singletonList(
                new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 150, 0)));
        fightInventory.setHealth(0.0);
        fightInventory.setOwner("exampleLoser");
        fightInventory.setUUID(UUID.randomUUID());
        fightInventory.setOwnerUUID(targetId);
        fightInventory.setMainInv(items);
        FightInventory loserInventory = new FightInventory(StrikePractice.getInstance());
        loserInventory.setStatistics(new FightStatistics());
        loserInventory.setBoots(new ItemStack(Material.DIAMOND_BOOTS));
        loserInventory.setChestplate(new ItemStack(Material.DIAMOND_CHESTPLATE));
        loserInventory.setLeggings(new ItemStack(Material.DIAMOND_LEGGINGS));
        loserInventory.setHelmet(new ItemStack(Material.DIAMOND_HELMET));
        loserInventory.setDead(false);
        loserInventory.setFood(20);
        loserInventory.setEffects(Arrays.asList(new PotionEffect(PotionEffectType.SPEED, 30, 1),
                new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 150, 0)));
        loserInventory.setHealth(20.0);
        loserInventory.setOwner("exampleWinner");
        loserInventory.setUUID(UUID.randomUUID());
        loserInventory.setOwnerUUID(playerId);
        loserInventory.setMainInv(items);
        legacySavedFight.setLosersInventories(Collections.singletonList(fightInventory));
        legacySavedFight.setWinnersInventories(Collections.singletonList(loserInventory));
        int loserElo = 1010;
        Integer winnerElo = 1000;
        int change = 7;
        legacySavedFight.getLosersNewElo().add(loserElo - change);
        legacySavedFight.getLosersOldElo().add(loserElo);
        legacySavedFight.getWinnersNewElo().add(winnerElo + change);
        legacySavedFight.getWinnersOldElo().add(winnerElo);
        legacySavedFight.setStarted((long) (System.currentTimeMillis() - 210000.0));
        legacySavedFight.setEnded(System.currentTimeMillis());
        legacySavedFight.setPlaybackUUID(UUID.randomUUID());
        legacySavedFight.getHits().add(68);
        legacySavedFight.getLongestCombo().add(6);
        legacySavedFight.getPotionsThrown().add(13);
        legacySavedFight.getPotionsMissed().add(2);
        legacySavedFight.getPotionAccuracy().add(35);
        legacySavedFight.getHits().add(37);
        legacySavedFight.getLongestCombo().add(4);
        legacySavedFight.getPotionsThrown().add(21);
        legacySavedFight.getPotionsMissed().add(4);
        legacySavedFight.getPotionAccuracy().add(40);
        return legacySavedFight;
    }
}
