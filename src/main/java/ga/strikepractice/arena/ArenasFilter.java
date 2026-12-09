package ga.strikepractice.arena;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

public class ArenasFilter {
    private String name;
    private BattleKit kit;
    private BattleKit customKit;
    private boolean ffa;
    private boolean build;
    private boolean onlyCopies;
    private boolean onlyEnabled = true;
    private boolean onlyAvailable = true;
    private Player debugPlayer;
    private static final String ROLLBACK_ALERTS_META = "StrikePracticeRollbackRateAlerts";

    public static ArenasFilter.Builder builder() {
        return new ArenasFilter.Builder();
    }

    public String getName() {
        return this.name;
    }

    public BattleKit getKit() {
        return this.kit;
    }

    public boolean isFFA() {
        return this.ffa;
    }

    public boolean isBuild() {
        return this.build;
    }

    public boolean isOnlyCopies() {
        return this.onlyCopies;
    }

    public boolean isOnlyAvailable() {
        return this.onlyAvailable;
    }

    public boolean isOnlyEnabled() {
        return this.onlyEnabled;
    }

    public Player getDebugPlayer() {
        return this.debugPlayer;
    }

    private void debugRejection(Arena var1, String var2) {
        if (this.debugPlayer != null
                && this.debugPlayer.hasMetadata("StrikePracticeRollbackRateAlerts")) {
            this.debugPlayer.sendMessage(
                    ChatColor.YELLOW
                            + "[Debug] Arena "
                            + ChatColor.GOLD
                            + var1.getOriginalName()
                            + ChatColor.YELLOW
                            + " did not match: "
                            + ChatColor.GOLD
                            + var2);
        }
    }

    public boolean matches(Arena var1) {
        return this.matches(var1, false);
    }

    public boolean matches(Arena var1, boolean var2) {
        if (this.name != null
                && !var1.getName().equals(this.name)
                && !var1.getOriginalName().equalsIgnoreCase(this.name)) {
            this.debugRejection(
                    var1,
                    "name filter is '"
                            + this.name
                            + "' but arena name is '"
                            + var1.getOriginalName()
                            + "'");
            return false;
        }
        if (this.ffa && !var1.isFFA()) {
            this.debugRejection(var1, "filter requires FFA but arena is not FFA");
            return false;
        }
        if (this.onlyCopies && var1.isBuild() && !var1.isCopy()) {
            this.debugRejection(
                    var1, "filter requires copies only but arena is a build arena and not a copy");
            return false;
        }
        List var3 = var1.getKits() == null ? Collections.emptyList() : var1.getKits();
        if (this.kit != null) {
            if (this.kit.isBuild() != var1.isBuild()) {
                return false;
            }
            boolean var4 = var3.contains("customkit") && this.kit.equals(this.customKit);
            if (var2) {
                if (!var4
                        && (var3.isEmpty()
                                || var3.stream()
                                        .noneMatch(
                                                var1x ->
                                                        ((String) var1x)
                                                                .equalsIgnoreCase(
                                                                        this.kit.getName())))) {
                    this.debugRejection(
                            var1,
                            "special arena mode: arena kits "
                                    + var3
                                    + " do not contain kit '"
                                    + this.kit.getName()
                                    + "' and no custom kit match");
                    return false;
                }
            } else if (!var3.isEmpty()) {
                this.debugRejection(
                        var1,
                        "non-special arena mode: arena has kits "
                                + var3
                                + " but filter expects a generic (kit-less) arena");
                return false;
            }
        } else {
            if (this.build && !var1.isBuild()) {
                return false;
            }
            if (!this.build && var1.isBuild()) {
                return false;
            }
        }
        if (this.onlyAvailable) {
            if (var1.isUsing()) {
                this.debugRejection(var1, "arena is currently in use");
                return false;
            }
            if (var1.needsRollback()) {
                this.debugRejection(var1, "arena needs a rollback");
                return false;
            }
            if (var1.isFFA()) {
                return false;
            }
            if (var1.isEventArena()) {
                return false;
            }
            if (var1.getCenter() == null || var1.getLoc1() == null || var1.getLoc2() == null) {
                this.debugRejection(var1, "arena is missing center/loc1/loc2 position(s)");
                return false;
            }
            if (var1.getCenter().getWorld() == null) {
                this.debugRejection(var1, "arena's center world is null (world may be unloaded)");
                return false;
            }
            if (this.build && !var1.canRollback()) {
                this.debugRejection(var1, "filter requires build arena but arena cannot rollback");
                return false;
            }
        }
        if (this.onlyEnabled && !var1.isEnabled()) {
            this.debugRejection(var1, "arena is disabled");
            return false;
        } else {
            return true;
        }
    }

    public static class Builder {
        private final ArenasFilter filter = new ArenasFilter();

        public ArenasFilter.Builder withName(String var1) {
            this.filter.name = var1;
            return this;
        }

        public ArenasFilter.Builder withKit(BattleKit var1) {
            this.filter.kit = var1;
            this.filter.build = var1.isBuild();
            return this;
        }

        public ArenasFilter.Builder kitForPlayer(BattleKit var1, Player var2) {
            this.filter.customKit =
                    StrikePractice.getInstance()
                            .getPlayerKitsHandler()
                            .getPlayerKits(var2)
                            .getCustomKit();
            this.filter.kit = var1;
            this.filter.build = var1.isBuild();
            if (var2.hasMetadata("StrikePracticeRollbackRateAlerts")) {
                this.filter.debugPlayer = var2;
            }
            return this;
        }

        public ArenasFilter.Builder ffa(boolean var1) {
            this.filter.ffa = var1;
            return this;
        }

        public ArenasFilter.Builder build(boolean var1) {
            this.filter.build = var1;
            return this;
        }

        public ArenasFilter.Builder onlyCopies(boolean var1) {
            this.filter.onlyCopies = var1;
            return this;
        }

        public ArenasFilter.Builder onlyAvailable(boolean var1) {
            this.filter.onlyAvailable = var1;
            return this;
        }

        public ArenasFilter.Builder onlyEnabled(boolean var1) {
            this.filter.onlyEnabled = var1;
            return this;
        }

        public ArenasFilter buildFilter() {
            return this.filter;
        }
    }
}
