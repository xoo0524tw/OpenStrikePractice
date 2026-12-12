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

    private void debugRejection(Arena arena, String reason) {
        if (!(this.debugPlayer != null && this.debugPlayer.hasMetadata("StrikePracticeRollbackRateAlerts"))) {
            return;
        }

        this.debugPlayer.sendMessage(ChatColor.YELLOW + "[Debug] Arena " + ChatColor.GOLD
                + arena.getOriginalName() + ChatColor.YELLOW + " did not match: " + ChatColor.GOLD + reason);
    }

    public boolean matches(Arena arena) {
        return this.matches(arena, false);
    }

    public boolean matches(Arena arena, boolean checkName) {
        if (this.name != null && !arena.getName().equals(this.name)
                && !arena.getOriginalName().equalsIgnoreCase(this.name)) {
            this.debugRejection(arena, "name filter is '" + this.name + "' but arena name is '"
                    + arena.getOriginalName() + "'");
            return false;
        }
        if (this.ffa && !arena.isFFA()) {
            this.debugRejection(arena, "filter requires FFA but arena is not FFA");
            return false;
        }
        if (this.onlyCopies && arena.isBuild() && !arena.isCopy()) {
            this.debugRejection(arena, "filter requires copies only but arena is a build arena and not a copy");
            return false;
        }
        List kits = arena.getKits() == null ? Collections.emptyList() : arena.getKits();
        if (this.kit != null) {
            if (this.kit.isBuild() != arena.isBuild()) {
                return false;
            }
            boolean customkit = kits.contains("customkit") && this.kit.equals(this.customKit);
            if (checkName) {
                if (!customkit && (kits.isEmpty() || kits.stream().noneMatch(rawString ->
                        ((String) rawString).equalsIgnoreCase(this.kit.getName())))) {
                    this.debugRejection(arena, "special arena mode: arena kits " + kits
                            + " do not contain kit '" + this.kit.getName() + "' and no custom kit match");
                    return false;
                }
            } else if (!kits.isEmpty()) {
                this.debugRejection(arena, "non-special arena mode: arena has kits "
                        + kits + " but filter expects a generic (kit-less) arena");
                return false;
            }
        } else {
            if (this.build && !arena.isBuild()) {
                return false;
            }
            if (!this.build && arena.isBuild()) {
                return false;
            }
        }
        if (this.onlyAvailable) {
            if (arena.isUsing()) {
                this.debugRejection(arena, "arena is currently in use");
                return false;
            }
            if (arena.needsRollback()) {
                this.debugRejection(arena, "arena needs a rollback");
                return false;
            }
            if (arena.isFFA()) {
                return false;
            }
            if (arena.isEventArena()) {
                return false;
            }
            if (arena.getCenter() == null || arena.getLoc1() == null || arena.getLoc2() == null) {
                this.debugRejection(arena, "arena is missing center/loc1/loc2 position(s)");
                return false;
            }
            if (arena.getCenter().getWorld() == null) {
                this.debugRejection(arena, "arena's center world is null (world may be unloaded)");
                return false;
            }
            if (this.build && !arena.canRollback()) {
                this.debugRejection(arena, "filter requires build arena but arena cannot rollback");
                return false;
            }
        }
        if (this.onlyEnabled && !arena.isEnabled()) {
            this.debugRejection(arena, "arena is disabled");
            return false;
        }
        return true;
    }

    public static class Builder {
        private final ArenasFilter filter = new ArenasFilter();

        public ArenasFilter.Builder withName(String name) {
            this.filter.name = name;
            return this;
        }

        public ArenasFilter.Builder withKit(BattleKit kit) {
            this.filter.kit = kit;
            this.filter.build = kit.isBuild();
            return this;
        }

        public ArenasFilter.Builder kitForPlayer(BattleKit kit, Player player) {
            this.filter.customKit = StrikePractice.getInstance().getPlayerKitsHandler()
                    .getPlayerKits(player).getCustomKit();
            this.filter.kit = kit;
            this.filter.build = kit.isBuild();
            if (player.hasMetadata("StrikePracticeRollbackRateAlerts")) {
                this.filter.debugPlayer = player;
            }
            return this;
        }

        public ArenasFilter.Builder ffa(boolean ffa) {
            this.filter.ffa = ffa;
            return this;
        }

        public ArenasFilter.Builder build(boolean build) {
            this.filter.build = build;
            return this;
        }

        public ArenasFilter.Builder onlyCopies(boolean onlyCopies) {
            this.filter.onlyCopies = onlyCopies;
            return this;
        }

        public ArenasFilter.Builder onlyAvailable(boolean onlyAvailable) {
            this.filter.onlyAvailable = onlyAvailable;
            return this;
        }

        public ArenasFilter.Builder onlyEnabled(boolean onlyEnabled) {
            this.filter.onlyEnabled = onlyEnabled;
            return this;
        }

        public ArenasFilter buildFilter() {
            return this.filter;
        }
    }
}
