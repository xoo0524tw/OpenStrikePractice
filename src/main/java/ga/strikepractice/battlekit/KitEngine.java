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

    public void loadDatabase(Callback<Integer> callback) {
        Scheduler.runAsync(() -> {
            try {
                YamlConfiguration config = YamlConfiguration.loadConfiguration(new InputStreamReader(
                        StrikePractice.getInstance().getResource("kitdatabase.dat"), StandardCharsets.UTF_8));
                for (Object configuredKit : config.getList("kits")) {
                    if (configuredKit instanceof BattleKit) {
                        this.kits.add((BattleKit) configuredKit);
                    }
                }
                Scheduler.runSync(() -> {
                    try {
                        callback.run(this.kits.size());
                    } catch (Exception ignored) {
                    }
                });
            } catch (Exception ignored) {
            }
        });
    }

    public BattleKit findKit(String kitName) {
        try {
            if (lastQuery != null && !kitName.equals(lastQuery)) {
                lastIndex = 0;
            }
            lastQuery = kitName;
            ArrayList<BattleKit> candidates = new ArrayList<>();
            for (BattleKit kit : this.kits) {
                if (kit.getName().equalsIgnoreCase(kitName)) {
                    kit.setElo(kitName.contains("ranked") || kitName.contains("elo"));
                    if (!candidates.contains(kit)) {
                        candidates.add(kit);
                    }
                }
                this.matchKitByName(kitName, candidates, kit);
            }
            for (BattleKit kit : this.kits) {
                kitName = kitName.replace("1v1elo", "").replace("elo", "").replace("ranked", "");
                String normalizedName = kit.getName().replace("1v1elo", "")
                        .replace("elo", "").replace("ranked", "");
                if (normalizedName.equalsIgnoreCase(kitName)) {
                    kit.setElo(kitName.contains("ranked") || kitName.contains("elo"));
                    if (!candidates.contains(kit)) {
                        candidates.add(kit);
                    }
                }
            }
            for (BattleKit kit : this.kits) {
                this.matchKitByName(kitName, candidates, kit);
            }
            if (!(candidates.size() > 1)) {
                return !candidates.isEmpty() ? candidates.get(0) : null;
            }

            if (candidates.size() <= lastIndex) {
                lastIndex = 0;
            }
            BattleKit kit = candidates.get(lastIndex);
            lastIndex++;
            return kit;
        } catch (Exception ignored) {
            return null;
        }
    }

    private void matchKitByName(String kitName, List<BattleKit> kits, BattleKit kit) {
        String normalizedName = kit.getName().replace("1v1elo", "").replace("elo", "").replace("ranked", "");
        if (!(normalizedName.contains(kitName) || kitName.contains(normalizedName))) {
            return;
        }

        kit.setElo(kitName.contains("ranked") || kitName.contains("elo"));
        if (!kits.contains(kit)) {
            kits.add(kit);
        }
    }

    public BattleKit createNamedCopy(String name, BattleKit kit) {
        try {
            String upperCase = name.length() > 1 ? name.substring(0, 1).toUpperCase() + name.substring(1)
                    : name.toUpperCase();
            kit.setIcon(ItemStackUtil.createItem(ItemStackUtil.isValid(kit.getIcon()) ? kit.getIcon().getType()
                    : Material.DIAMOND_SWORD, ChatColor.BLUE + "" + ChatColor.BOLD + upperCase));
            if (!kit.isElo()) {
                kit.setMergedEditor(null);
            }
            if (kit.isEditable()) {
                kit.setMergedEditor(null);
            }
            Map<String, Object> serializedKit = kit.serialize();
            serializedKit.put("name", name);
            return new DefaultBattleKit(serializedKit);
        } catch (Exception ignored) {
            return kit;
        }
    }

    public static boolean isTwoPosKit(String kitName) {
        for (String keyword : TWO_POS_KIT_KEYWORDS) {
            if (kitName.toLowerCase().contains(keyword.toLowerCase())) {
                return true;
            }
        }
        return false;
    }
}
