package ga.strikepractice.battlekit;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.Callback;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.Scheduler;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class KitEngine {

    private static final String DATABASE_NAME = "kitdatabase";

    private static int lastIndex;

    private static String lastQuery;

    private final List<BattleKit> kits = new ArrayList<>();

    private static final String[] TWO_POS_KIT_KEYWORDS =
            new String[] {"skywars", "sumo", "bridge", "bedwars", "sky"};

    public void loadDatabase(Callback<Integer> var1) {
        Scheduler.runAsync(
                () -> {
                    try {
                        YamlConfiguration var2 =
                                YamlConfiguration.loadConfiguration(
                                        new InputStreamReader(
                                                StrikePractice.getInstance()
                                                        .getResource("kitdatabase.dat"),
                                                StandardCharsets.UTF_8));
                        for (Object var4 : var2.getList("kits")) {
                            if (var4 instanceof BattleKit) {
                                this.kits.add((BattleKit) var4);
                            }
                        }
                        Scheduler.runSync(
                                () -> {
                                    try {
                                        var1.run(this.kits.size());
                                    } catch (Exception var3) {
                                    }
                                });
                    } catch (Exception var5) {
                    }
                });
    }

    public BattleKit findKit(String var1) {
        try {
            if (lastQuery != null && !var1.equals(lastQuery)) {
                lastIndex = 0;
            }
            lastQuery = var1;
            ArrayList var2 = new ArrayList();
            for (BattleKit var4 : this.kits) {
                if (var4.getName().equalsIgnoreCase(var1)) {
                    var4.setElo(var1.contains("ranked") || var1.contains("elo"));
                    if (!var2.contains(var4)) {
                        var2.add(var4);
                    }
                }
                this.matchKitByName(var1, var2, var4);
            }
            for (BattleKit var10 : this.kits) {
                var1 = var1.replace("1v1elo", "").replace("elo", "").replace("ranked", "");
                String var5 =
                        var10.getName()
                                .replace("1v1elo", "")
                                .replace("elo", "")
                                .replace("ranked", "");
                if (var5.equalsIgnoreCase(var1)) {
                    var10.setElo(var1.contains("ranked") || var1.contains("elo"));
                    if (!var2.contains(var10)) {
                        var2.add(var10);
                    }
                }
            }
            for (BattleKit var11 : this.kits) {
                this.matchKitByName(var1, var2, var11);
            }
            if (var2.size() > 1) {
                if (var2.size() <= lastIndex) {
                    lastIndex = 0;
                }
                BattleKit var9 = (BattleKit) var2.get(lastIndex);
                lastIndex++;
                return var9;
            } else {
                return !var2.isEmpty() ? (BattleKit) var2.get(0) : null;
            }
        } catch (Exception var6) {
            return null;
        }
    }

    private void matchKitByName(String var1, List<BattleKit> var2, BattleKit var3) {
        String var4 = var3.getName().replace("1v1elo", "").replace("elo", "").replace("ranked", "");
        if (var4.contains(var1) || var1.contains(var4)) {
            var3.setElo(var1.contains("ranked") || var1.contains("elo"));
            if (!var2.contains(var3)) {
                var2.add(var3);
            }
        }
    }

    public BattleKit createNamedCopy(String var1, BattleKit var2) {
        try {
            String var3 =
                    var1.length() > 1
                            ? var1.substring(0, 1).toUpperCase() + var1.substring(1)
                            : var1.toUpperCase();
            var2.setIcon(
                    ItemStackUtil.createItem(
                            ItemStackUtil.isValid(var2.getIcon())
                                    ? var2.getIcon().getType()
                                    : Material.DIAMOND_SWORD,
                            ChatColor.BLUE + "" + ChatColor.BOLD + var3));
            if (!var2.isElo()) {
                var2.setMergedEditor(null);
            }
            if (var2.isEditable()) {
                var2.setMergedEditor(null);
            }
            Map var4 = var2.serialize();
            var4.put("name", var1);
            return new DefaultBattleKit(var4);
        } catch (Exception var5) {
            return var2;
        }
    }

    public static boolean isTwoPosKit(String var0) {
        for (String var4 : TWO_POS_KIT_KEYWORDS) {
            if (var0.toLowerCase().contains(var4.toLowerCase())) {
                return true;
            }
        }
        return false;
    }
}
