package ga.strikepractice.arena;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.utils.BlockDataUtil;
import ga.strikepractice.utils.ClickableMessage;
import ga.strikepractice.utils.CommonUtil;
import ga.strikepractice.utils.ContainsComparator;
import ga.strikepractice.utils.ItemStackUtil;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.SerializableLocation;
import ga.strikepractice.utils.StringUtil;
import ga.strikepractice.utils.Teleporter;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class ArenaCommand implements CommandExecutor, TabCompleter {
    private final StrikePractice plugin;

    private final Map<UUID, Long> lastTeleportTimestamps = new HashMap<>();

    public static String[] SPECIAL_ARENA_KEYWORDS = new String[] {"sumo", "skywars", "spleef", "parkour"};

    public ArenaCommand(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            return true;
        }
        final Player player = (Player) sender;
        if (args.length == 0) {
            sendArenaHelp(player);
            return true;
        }
        if (args[0].equalsIgnoreCase("all") || args[0].equalsIgnoreCase("list")) {
            if (this.plugin.getArenasManager().getArenas().isEmpty()) {
                player.sendMessage(ChatColor.RED + "No arenas found!");
                return true;
            }
            String arenaArgument = args.length > 1 ? args[1].toLowerCase() : null;
            sender.sendMessage(ChatColor.GOLD + "Arena List - Total Arenas: "
                    + this.plugin.getArenasManager().getArenas().size());
            for (Arena arena : this.plugin.getArenasManager().getArenas()) {
                if (arenaArgument == null && !arena.getName().contains(":") || arenaArgument != null
                        && (arenaArgument.equals("all") || arena.getName().contains(arenaArgument))) {
                    sender.sendMessage(ChatColor.YELLOW + "- " + arena.getName() + " (Displayname: "
                            + ChatColor.RESET + arena.getDisplayName() + ChatColor.YELLOW + ")");
                }
            }
        } else if (args[0].toLowerCase().contains("alerts")) {
            if (player.hasMetadata("StrikePracticeRollbackRateAlerts")) {
                player.removeMetadata("StrikePracticeRollbackRateAlerts", this.plugin);
                player.sendMessage(ChatColor.RED + "Rollback alerts turned off.");
                DefaultArena.rollbackAlerts = false;
            } else {
                player.setMetadata("StrikePracticeRollbackRateAlerts", new FixedMetadataValue(this.plugin, true));
                player.sendMessage(ChatColor.RED + "Rollback alerts turned on.");
                DefaultArena.rollbackAlerts = true;
            }
        }
        if (args.length < 2) {
            return true;
        }
        final Arena arena = this.findArena(args[1], player);
        switch (args[0].toLowerCase()) {
            case "create":
                return createArena(player, args, arena);
            case "delete":
            case "remove":
                return deleteArena(sender, player, args, arena);
            case "info":
            case "show":
                return showArena(player, arena);
            case "loc1":
            case "pos1":
                return setFirstPosition(sender, player, args, arena);
            case "displayname":
            case "name":
                return setDisplayName(sender, player, args, arena);
            case "toggle":
                return toggleArena(sender, player, args, arena);
            case "loc2":
            case "pos2":
                return setSecondPosition(sender, player, args, arena);
            case "copypaste":
                return copyPasteArena(sender, player, args, arena);
            case "corner1":
                return setFirstCorner(sender, player, args, arena);
            case "corner2":
                return setSecondCorner(sender, player, args, arena);
            case "centre":
            case "center":
                return setCenter(sender, player, args, arena);
            case "build":
            case "togglebuild":
                return toggleBuild(sender, player, args, arena);
            case "ffa":
                return configureFfa(sender, player, args, arena);
            case "kits":
                return setKits(sender, player, args, arena);
            case "clearkits":
                return clearKits(sender, player, args, arena);
            case "removekit":
                return removeKit(sender, player, args, arena);
            case "teleport":
            case "tp":
                return teleportToArena(sender, player, args, arena);
            case "icon":
            case "seticon":
                return setIcon(sender, player, args, arena);
        }
        return true;
    }

    private void sendSetupChecklist(Player player, Arena arena) {
        String message = ChatColor.RED + "Do not forget to set";
        int count = 0;
        if (arena.getCenter() == null) {
            message = message + " center";
            count++;
        }
        if (arena.getCorner1() == null) {
            message = message + (count > 0 ? " and corner1" : " corner1");
            count++;
        }
        if (arena.getCorner2() == null) {
            message = message + (count > 0 ? " and corner2" : " corner2");
            count++;
        }
        if (arena.getLoc1() == null) {
            message = message + (count > 0 ? (arena.getLoc2() != null ? " and pos1" : ", pos1") : " pos1");
            count++;
        }
        if (arena.getLoc2() == null) {
            message = message + (count > 0 ? " and pos2" : " pos2");
            count++;
        }
        if (count > 0) {
            message = message + "!";
            player.sendMessage(message);
        } else {
            player.sendMessage(ChatColor.GREEN + "Arena successfully created!");
            this.plugin.getArenasManager().saveArenas();
        }
    }

    private boolean validateArenaExists(Arena arena, String arenaName, CommandSender sender) {
        if (arena != null) {
            return true;
        }
        sender.sendMessage(ChatColor.RED + "That arena does not exist!");
        String lowerCase = arenaName.toLowerCase();
        int count = 0;
        for (Arena currentArena : this.plugin.getArenasManager().getArenas()) {
            if (this.isSimilarName(currentArena.getName().toLowerCase(), lowerCase)) {
                if (count == 0) {
                    sender.sendMessage(ChatColor.GOLD + "Arenas with similar name:");
                }
                if (++count < 10) {
                    sender.sendMessage(ChatColor.YELLOW + "- " + currentArena.getName());
                }
            }
        }
        return false;
    }

    private boolean isSimilarName(String name, String candidate) {
        return !name.contains(candidate) && !candidate.contains(name)
                ? StringUtil.similarity(name, candidate) > 0.8 : true;
    }

    private Arena findArena(String arenaName, CommandSender sender) {
        for (Arena arena : this.plugin.getArenasManager().getArenas()) {
            if (arena.getName().equalsIgnoreCase(arenaName)) {
                return arena;
            }
        }
        return null;
    }

    private boolean validateArenaLocation(Player player) {
        if (this.plugin.getConfiguration().getBoolean("no-arenas-in-default-world")
                && !player.getWorld().getName().equals(StrikePractice.stackArenasWorld)) {
            player.sendMessage(ChatColor.RED + "Arena creation is only available in the '"
                    + StrikePractice.stackArenasWorld
                    + "' world. If you wish to create arenas in other worlds change 'no-arenas-in-default-world' in the config.yml. You do it at your own risk!");
            return false;
        }
        int instaVoidYLevel = this.plugin.getConfiguration().getInt("insta-void-y-level", 0);
        if (!(player.getLocation().getY() < instaVoidYLevel)) {
            return true;
        }

        player.sendMessage(ChatColor.RED + "You cannot set the position below y="
                + instaVoidYLevel + " (insta-void-y-level in config.yml)");
        return false;
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 2) {
            List<String> lines = this.plugin.getArenasManager().getArenas().stream()
                    .map(Arena::getName).collect(Collectors.toList());
            lines.removeIf(suggestion -> !suggestion.toLowerCase().contains(args[1].toLowerCase()));
            lines.sort(new ContainsComparator(args[1]));
            return lines;
        }
        if (args.length != 1) {
            return null;
        }

        ArrayList<String> lines = new ArrayList<>(Arrays.asList("create",
                "delete", "pos1", "pos2", "center", "build", "corner1", "corner2", "kits", "ffa",
                "toggle", "removekit", "clearkits", "teleport", "info", "list", "copypaste",
                "displayname", "alerts", "seticon"));
        lines.sort(new ContainsComparator(args[0]));
        lines.removeIf(suggestion -> !suggestion.toLowerCase().contains(args[0].toLowerCase()));
        return lines;
    }

    private boolean ensureNotStackedCopy(Arena arena, CommandSender sender) {
        if (arena == null) {
            return false;
        }
        if (!this.isStackedCopy(arena)) {
            return true;
        }

        String originalName = arena.getParent() != null ? arena.getParent().getName() : arena.getOriginalName();
        sender.sendMessage(ChatColor.RED
                + "This arena is a stacked copy and cannot be edited directly. Edit the parent arena '"
                + originalName + "' instead; changes are mirrored to copies.");
        return false;
    }

    private boolean isStackedCopy(Arena arena) {
        if (arena == null) {
            return false;
        }
        return arena.isCopy() ? true : arena.getName().contains(":");
    }

    private boolean isCopyOf(Arena arena, Arena originalArena) {
        return arena != null && originalArena != null && !arena.equals(originalArena)
                && !arena.getName().equals(originalArena.getName())
                && arena.getOriginalName().equalsIgnoreCase(originalArena.getName()) && this.isStackedCopy(arena);
    }

    private void applyToCopies(Arena arena, Consumer<Arena> consumer) {
        if (!(arena != null && consumer != null)) {
            return;
        }

        for (Arena currentArena : this.plugin.getArenasManager().getArenas()) {
            if (this.isCopyOf(currentArena, arena)) {
                consumer.accept(currentArena);
            }
        }
    }

    private int removeStackedCopies(Arena arena) {
        int count = 0;
        Iterator<Arena> arenaIterator = this.plugin.getArenasManager().getArenas().iterator();
        while (arenaIterator.hasNext()) {
            Arena otherArena = arenaIterator.next();
            if (this.isCopyOf(otherArena, arena)) {
                arenaIterator.remove();
                count++;
            }
        }
        return count;
    }

    private Location withWorld(Location location, World world) {
        return location != null && world != null ? new Location(world, location.getX(),
                location.getY(), location.getZ(), location.getYaw(), location.getPitch()) : null;
    }

    private boolean createArena(final Player player, String[] args, final Arena arena) {
        if (arena != null) {
            player.sendMessage(ChatColor.RED + "That arena already exists!");
            return true;
        }
        if (!StringUtil.isAlphaNumeric(args[1])) {
            player.sendMessage(ChatColor.RED + "The name must be alphanumeric!");
            return true;
        }
        if (!player.getWorld().getName().equalsIgnoreCase(StrikePractice.stackArenasWorld)) {
            player.sendMessage(ChatColor.RED + "" + ChatColor.BOLD
                    + "WARNING: You are creating an arena outside the arenas world '"
                    + StrikePractice.stackArenasWorld + "'!");
            player.sendMessage(ChatColor.RED + "" + ChatColor.BOLD
                    + "Use /sprac arenasworld to go there and create arenas there. Copies/stacking may not work correctly otherwise.");
        }
        String lowerCase = args[1].toLowerCase();
        DefaultArena defaultArena = new DefaultArena(lowerCase);
        defaultArena.saveForStrikePractice();
        player.sendMessage(ChatColor.BLUE + "Created a new arena!");
        this.sendSetupChecklist(player, defaultArena);
        if (lowerCase.contains("build")) {
            player.sendMessage(ChatColor.RED
                    + "Arena name contains 'build'. Arena build enabled. You can change that with /arena build "
                    + lowerCase);
            defaultArena.setBuild(true);
        }
        if (!lowerCase.equals("sumoevent")) {
            for (String keyword : SPECIAL_ARENA_KEYWORDS) {
                if (lowerCase.contains(keyword)) {
                    for (BattleKit kit : this.plugin.kits) {
                        String name = kit.getName();
                        if (name != null && name.toLowerCase().contains(keyword)) {
                            ClickableMessage.sendMessage(player,
                                    ChatColor.RED + "Click here if you want to force '" + name
                                    + "' kit to use this arena. Otherwise all kits (that aren't set to other arenas) can use this arena.",
                                    "/arena kits " + lowerCase + " " + name);
                        }
                    }
                }
            }
        }

        return true;
    }

    private boolean deleteArena(CommandSender sender, final Player player, String[] args, final Arena arena) {
        if (this.validateArenaExists(arena, args[1], sender) && this.ensureNotStackedCopy(arena, sender)) {
            int removedCopies = this.removeStackedCopies(arena);
            if (arena.removeFromStrikePractice()) {
                player.sendMessage(ChatColor.RED + "Deleted the arena " + arena.getName() + ".");
            } else {
                player.sendMessage(ChatColor.RED + "Deleted the arena " + arena.getName()
                        + " (was not found anyways).");
            }
            if (removedCopies > 0) {
                player.sendMessage(ChatColor.GRAY + "Also removed " + removedCopies
                        + " stacked copies of " + arena.getName() + ".");
            }
        }

        return true;
    }

    private boolean showArena(final Player player, final Arena arena) {
        if (arena == null) {
            player.sendMessage(ChatColor.RED + "That arena does not exist!");
        } else {
            player.sendMessage(ChatColor.GOLD + "Arena Info: " + arena.getName());
            player.sendMessage(ChatColor.YELLOW + "Enabled: " + arena.isEnabled());
            player.sendMessage(ChatColor.YELLOW + "Display name: " + ChatColor.RESET + arena.getDisplayName());
            player.sendMessage(ChatColor.YELLOW + "Pos1: " + (arena.getLoc1() == null
                    ? null : new SerializableLocation(arena.getLoc1()).toReadableString()));
            player.sendMessage(ChatColor.YELLOW + "Pos2: " + (arena.getLoc2() == null
                    ? null : new SerializableLocation(arena.getLoc2()).toReadableString()));
            player.sendMessage(ChatColor.YELLOW + "Center: " + (arena.getCenter() == null
                    ? null : new SerializableLocation(arena.getCenter()).toReadableString()));
            player.sendMessage(ChatColor.YELLOW + "Corner1: " + (arena.getCorner1() == null
                    ? null : new SerializableLocation(arena.getCorner1()).toReadableString()));
            player.sendMessage(ChatColor.YELLOW + "Corner2: " + (arena.getCorner2() == null
                    ? null : new SerializableLocation(arena.getCorner2()).toReadableString()));
            player.sendMessage(ChatColor.YELLOW + "Kits: "
                    + arena.getKits().toString().replace("[", "").replace("]", ""));
            player.sendMessage(ChatColor.YELLOW + "Build: " + arena.isBuild());
            player.sendMessage(ChatColor.YELLOW + "FFA: " + arena.isFFA());
            player.sendMessage(ChatColor.YELLOW + "Copy: " + arena.isCopy());
            if (arena.isCopy() && arena.getParent() != null) {
                player.sendMessage(ChatColor.YELLOW + "Parent: " + arena.getParent().getName());
            }
            player.sendMessage(ChatColor.YELLOW + "Available: " + !arena.isUsing()
                    + (arena.isUsing() && arena.isBuild() && !this.plugin.getConfiguration()
                    .getBoolean("build-fights-in-main-arenas-world") && arena.getCenter()
                    .getWorld().getName().equals(StrikePractice.stackArenasWorld)
                    ? " (config.yml has build-fights-in-main-arenas-world: false)" : ""));
            player.sendMessage(ChatColor.YELLOW + "Needs rollback: " + arena.needsRollback());
            player.sendMessage(ChatColor.YELLOW + "Rollback rate: " + (arena.getCustomMaxChangesPerTick() <= 0
                    ? DefaultArena.maxBlockChangesPerTick : arena.getCustomMaxChangesPerTick()) + " blocks/tick");
        }

        return true;
    }

    private boolean setFirstPosition(CommandSender sender, final Player player, String[] args, final Arena arena) {
        if (this.validateArenaExists(arena, args[1], sender) && this.ensureNotStackedCopy(arena, sender)
                && this.validateArenaLocation(player)) {
            arena.setLoc1(player.getLocation());
            this.applyToCopies(arena, candidateArena -> candidateArena.setLoc1(this.withWorld(player.getLocation(),
                    candidateArena.getCenter() != null ? candidateArena.getCenter().getWorld()
                    : (candidateArena.getLoc1() != null ? candidateArena.getLoc1().getWorld() : null))));
            player.sendMessage(ChatColor.BLUE + "You have set the pos1 of the arena " + arena.getName() + ".");
            arena.sendPossibleWrongWorldInfo(player);
            this.sendSetupChecklist(player, arena);
        }

        return true;
    }

    private boolean setDisplayName(CommandSender sender, final Player player, String[] args, final Arena arena) {
        if (this.validateArenaExists(arena, args[1], sender) && this.ensureNotStackedCopy(arena, sender)) {
            if (args.length > 2) {
                arena.setDisplayName(CommonUtil.translateColors(args[2]));
                this.applyToCopies(arena, candidateArena -> candidateArena.setDisplayName(arena.getDisplayName()));
                player.sendMessage(ChatColor.BLUE + "You have set a new displayname: "
                        + ChatColor.RESET + arena.getDisplayName());
            } else {
                player.sendMessage(ChatColor.YELLOW + "/arena displayname <arena> <displayname>");
            }
        }

        return true;
    }

    private boolean toggleArena(CommandSender sender, final Player player, String[] args, final Arena arena) {
        if (this.validateArenaExists(arena, args[1], sender) && this.ensureNotStackedCopy(arena, sender)) {
            boolean isEnabled = args.length > 2 ? Boolean.parseBoolean(args[2]) : !arena.isEnabled();
            arena.setEnabled(isEnabled);
            this.applyToCopies(arena, candidateArena -> candidateArena.setEnabled(isEnabled));
            player.sendMessage(ChatColor.BLUE + "Arena " + arena.getName()
                    + " is now " + (isEnabled ? ChatColor.GREEN + "enabled" : ChatColor.RED + "disabled")
                    + ChatColor.BLUE + ".");
        }

        return true;
    }

    private boolean setSecondPosition(CommandSender sender, final Player player, String[] args, final Arena arena) {
        if (this.validateArenaExists(arena, args[1], sender) && this.ensureNotStackedCopy(arena, sender)) {
            if (this.plugin.getConfiguration().getBoolean("no-arenas-in-default-world")
                    && !player.getWorld().getName().equals(StrikePractice.stackArenasWorld)) {
                player.sendMessage(ChatColor.RED + "Arena creation is only available in the '"
                        + StrikePractice.stackArenasWorld
                        + "' world. If you wish to create arenas in other worlds change 'no-arenas-in-default-world' in the config.yml. You do it at your own risk!");
            } else if (this.validateArenaLocation(player)) {
                arena.setLoc2(player.getLocation());
                this.applyToCopies(arena, candidateArena ->
                        candidateArena.setLoc2(this.withWorld(player.getLocation(),
                        candidateArena.getCenter() != null ? candidateArena.getCenter().getWorld()
                        : (candidateArena.getLoc2() != null ? candidateArena.getLoc2().getWorld() : null))));
                player.sendMessage(ChatColor.BLUE + "You have set the pos2 of the arena " + args[1] + ".");
                arena.sendPossibleWrongWorldInfo(player);
                this.sendSetupChecklist(player, arena);
            }
        }

        return true;
    }

    private boolean copyPasteArena(CommandSender sender, final Player player, String[] args, final Arena arena) {
        if (!this.validateArenaExists(arena, args[1], sender)) {
            return true;
        }
        if (arena.getCorner1() == null) {
            player.sendMessage(ChatColor.RED + "The corner1 of the arena is missing!");
            return true;
        }
        if (arena.getCorner2() == null) {
            player.sendMessage(ChatColor.RED + "The corner2 of the arena is missing!");
            return true;
        }
        if (arena.getCenter() == null) {
            player.sendMessage(ChatColor.RED + "The center of the arena is missing!");
            return true;
        }
        if (!arena.getCenter().getWorld().getName().equals(player.getWorld().getName())) {
            player.sendMessage(ChatColor.RED + "You're not in the same world!");
            return true;
        }
        player.sendMessage(ChatColor.RED + "Copy pasting in 3 seconds. " + ChatColor.BOLD + "Move to cancel!");
        final Location pasteOrigin = player.getLocation();
        (new BukkitRunnable() {
            public void run() {
                pasteArena(player, pasteOrigin, arena);
            }
        }).runTaskLater(this.plugin, 60L);

        return true;
    }

    private boolean setFirstCorner(CommandSender sender, final Player player, String[] args, final Arena arena) {
        if (this.validateArenaExists(arena, args[1], sender) && this.ensureNotStackedCopy(arena, sender)) {
            if (this.plugin.getConfiguration().getBoolean("no-arenas-in-default-world")
                    && !player.getWorld().getName().equals(StrikePractice.stackArenasWorld)) {
                StrikePractice.getInstance();
                player.sendMessage(ChatColor.RED + "Arena creation is only available in the '"
                        + StrikePractice.stackArenasWorld
                        + "' world. If you wish to create arenas in other worlds change 'no-arenas-in-default-world' in the config.yml. You do it at your own risk!");
            } else {
                arena.setCorner1(player.getLocation());
                this.applyToCopies(arena, candidateArena ->
                        candidateArena.setCorner1(this.withWorld(player.getLocation(),
                        candidateArena.getCenter() != null ? candidateArena.getCenter().getWorld()
                        : (candidateArena.getCorner1() != null ? candidateArena.getCorner1().getWorld() : null))));
                player.sendMessage(ChatColor.BLUE + "You have set the corner1 of the arena " + arena.getName()
                        + ".");
                arena.sendPossibleWrongWorldInfo(player);
                this.sendSetupChecklist(player, arena);
            }
        }

        return true;
    }

    private boolean setSecondCorner(CommandSender sender, final Player player, String[] args, final Arena arena) {
        if (this.validateArenaExists(arena, args[1], sender) && this.ensureNotStackedCopy(arena, sender)) {
            if (this.plugin.getConfiguration().getBoolean("no-arenas-in-default-world")
                    && !player.getWorld().getName().equals(StrikePractice.stackArenasWorld)) {
                StrikePractice.getInstance();
                player.sendMessage(ChatColor.RED + "Arena creation is only available in the '"
                        + StrikePractice.stackArenasWorld
                        + "' world. If you wish to create arenas in other worlds change 'no-arenas-in-default-world' in the config.yml. You do it at your own risk!");
            } else {
                arena.setCorner2(player.getLocation());
                this.applyToCopies(arena, candidateArena ->
                        candidateArena.setCorner2(this.withWorld(player.getLocation(),
                        candidateArena.getCenter() != null ? candidateArena.getCenter().getWorld()
                        : (candidateArena.getCorner2() != null ? candidateArena.getCorner2().getWorld() : null))));
                player.sendMessage(ChatColor.BLUE + "You have set the corner2 of the arena " + args[1] + ".");
                arena.sendPossibleWrongWorldInfo(player);
                this.sendSetupChecklist(player, arena);
            }
        }

        return true;
    }

    private boolean setCenter(CommandSender sender, final Player player, String[] args, final Arena arena) {
        if (this.validateArenaExists(arena, args[1], sender) && this.ensureNotStackedCopy(arena, sender)
                && this.validateArenaLocation(player)) {
            arena.setCenter(player.getLocation());
            this.applyToCopies(arena, candidateArena -> candidateArena.setCenter(this.withWorld(
                    player.getLocation(), candidateArena.getCenter() != null ? candidateArena.getCenter().getWorld()
                    : (candidateArena.getLoc1() != null ? candidateArena.getLoc1().getWorld() : null))));
            player.sendMessage(ChatColor.BLUE + "You have set the center of the arena " + arena.getName() + ".");
            arena.sendPossibleWrongWorldInfo(player);
            this.sendSetupChecklist(player, arena);
        }

        return true;
    }

    private boolean toggleBuild(CommandSender sender, final Player player, String[] args, final Arena arena) {
        if (this.validateArenaExists(arena, args[1], sender) && this.ensureNotStackedCopy(arena, sender)) {
            arena.setBuild(!arena.isBuild());
            boolean isBuild = arena.isBuild();
            this.applyToCopies(arena, candidateArena -> candidateArena.setBuild(isBuild));
            if (arena.isBuild()) {
                player.sendMessage(ChatColor.BLUE + "The arena " + arena.getName() + " is now a build arena.");
                player.sendMessage(ChatColor.RED + "Only kits that have 'build: true' can use this arena.");
            } else {
                player.sendMessage(ChatColor.BLUE + "The arena " + arena.getName()
                        + " is no longer a build arena.");
                player.sendMessage(ChatColor.RED + "Only kits that have 'build: false' can use this arena.");
            }
        }

        return true;
    }

    private boolean configureFfa(CommandSender sender, final Player player, String[] args, final Arena arena) {
        if (this.validateArenaExists(arena, args[1], sender) && this.ensureNotStackedCopy(arena, sender)) {
            if (!arena.isFFA()) {
                if (arena.getCenter() == null || arena.getLoc1() == null || arena.getLoc2() == null
                        || arena.getKits().isEmpty()) {
                    player.sendMessage(ChatColor.RED + "This arena is not valid for FFA!");
                    player.sendMessage(ChatColor.RED
                            + "Make sure the arena has a center, pos1, pos2 and at least 1 kit!");
                    return true;
                }
                if (this.plugin.getFFAManager().useCopiedArenas && !arena.getCenter()
                        .getWorld().getName().equals(StrikePractice.stackArenasWorld)) {
                    player.sendMessage(ChatColor.RED + "This arena is not valid for FFA!");
                    player.sendMessage(ChatColor.RED + "Make sure the arena is in /sprac arenasworld");
                    return true;
                }
            }
            arena.setFFA(!arena.isFFA());
            if (arena.isFFA()) {
                player.sendMessage(ChatColor.BLUE + "The arena " + arena.getName() + " is now an ffa arena.");
                player.sendMessage(ChatColor.GREEN + "Join the arena with /" + arena.getName()
                        + ". Remember to restart the server first!");
                player.sendMessage(ChatColor.RED
                        + "Please note that this arena is no longer used for normal fights (queue, duel, party). Do the command again to cancel it.");
            } else {
                player.sendMessage(ChatColor.BLUE + "The arena " + arena.getName() + " is no longer an ffa arena.");
            }
            if (arena.isFFA() && arena.getKits().isEmpty()) {
                player.sendMessage(ChatColor.RED
                        + "Remember to add at least 1 kit with /arena kits <arena> <kit>!");
            }
            boolean isFFA = arena.isFFA();
            this.applyToCopies(arena, candidateArena -> candidateArena.setFFA(isFFA));
        }

        return true;
    }

    private boolean setKits(CommandSender sender, final Player player, String[] args, final Arena arena) {
        if (this.validateArenaExists(arena, args[1], sender) && this.ensureNotStackedCopy(arena, sender)) {
            if (args.length > 2) {
                if (!StringUtil.isAlphaNumeric(args[2])) {
                    player.sendMessage(ChatColor.RED + "The name must be alphanumeric!");
                    return true;
                }
                arena.getKits().add(args[2].toLowerCase());
                this.applyToCopies(arena, candidateArena -> candidateArena.getKits().add(args[2].toLowerCase()));
                player.sendMessage(ChatColor.BLUE + "Current specified kits of the arena '" + arena.getName()
                        + "': " + arena.getKits().toString().replace("[", "").replace("]", ""));
                BattleKit kit = BattleKit.getKit(args[2].toLowerCase());
                if (kit == null) {
                    player.sendMessage(ChatColor.RED + "Couldn't find that kit but it was still added.");
                } else if (kit.isBuild() && !arena.isBuild()) {
                    ClickableMessage.sendMessage(player, ChatColor.RED
                            + "The kit is build but the arena is not build. Click here or do /arena build "
                            + arena.getName() + " or /battlekit build " + kit.getName(),
                            "/arena build " + arena.getName());
                } else if (!kit.isBuild() && arena.isBuild()) {
                    ClickableMessage.sendMessage(player, ChatColor.RED
                            + "The arena is build but the kit is not build. Click here or do /battlekit build "
                            + arena.getName() + " or /arena build " + arena.getName(),
                            "/battlekit build " + kit.getName());
                }
            } else {
                player.sendMessage(ChatColor.BLUE + "/arena kits <name> <kit> - add a kit");
                player.sendMessage(ChatColor.BLUE + "Current specified kits of the arena '" + arena.getName()
                        + "': " + arena.getKits().toString().replace("[", "").replace("]", ""));
            }
        }

        return true;
    }

    private boolean clearKits(CommandSender sender, final Player player, String[] args, final Arena arena) {
        if (this.validateArenaExists(arena, args[1], sender) && this.ensureNotStackedCopy(arena, sender)) {
            arena.getKits().clear();
            this.applyToCopies(arena, candidateArena -> candidateArena.getKits().clear());
            player.sendMessage(ChatColor.BLUE + "The arena doesn't have specified kits anymore.");
        }

        return true;
    }

    private boolean removeKit(CommandSender sender, final Player player, String[] args, final Arena arena) {
        if (this.validateArenaExists(arena, args[1], sender) && this.ensureNotStackedCopy(arena, sender)) {
            if (args.length > 2) {
                arena.getKits().remove(args[2].toLowerCase());
                this.applyToCopies(arena, candidateArena -> candidateArena.getKits().remove(args[2].toLowerCase()));
            }
            player.sendMessage(ChatColor.BLUE + "Current specified kits of the arena '" + arena.getName()
                    + "': " + arena.getKits().toString().replace("[", "").replace("]", ""));
        }

        return true;
    }

    private boolean teleportToArena(CommandSender sender, final Player player, String[] args, final Arena arena) {
        if (this.validateArenaExists(arena, args[1], sender)) {
            UUID playerId = player.getUniqueId();
            if (this.lastTeleportTimestamps.getOrDefault(playerId, 0L) + 5000L > System.currentTimeMillis()) {
                player.sendMessage(ChatColor.GREEN
                        + "Trying to find a specific arena? Use /sprac findarena to find nearby arenas.");
            }
            this.lastTeleportTimestamps.put(playerId, System.currentTimeMillis());
            Location center = arena.getCenter();
            player.sendMessage("Teleporting...");
            if (center != null && center.getWorld() != null
                    && Bukkit.getWorld(center.getWorld().getName()) != null) {
                Teleporter.teleport(player, arena.getCenter());
            } else {
                player.sendMessage(ChatColor.RED + "Invalid location!");
            }
        }

        return true;
    }

    private boolean setIcon(CommandSender sender, final Player player, String[] args, final Arena arena) {
        if (this.validateArenaExists(arena, args[1], sender) && this.ensureNotStackedCopy(arena, sender)) {
            if (!ItemStackUtil.isValid(player.getItemInHand())) {
                player.sendMessage(ChatColor.RED + "Hold something in your hand.");
                return true;
            }
            ItemStack heldItem = player.getItemInHand().clone();
            if (!heldItem.getItemMeta().hasDisplayName()) {
                player.sendMessage(ChatColor.RED + "The item does not have a name. Using "
                        + arena.getDisplayName() + ChatColor.RESET + ChatColor.GRAY
                        + ". You can rename the icon with /sprac rename &6example_name");
            }
            arena.setIcon(heldItem);
            this.applyToCopies(arena, candidateArena -> candidateArena.setIcon(heldItem));
            player.sendMessage(ChatColor.BLUE + "Icon set.");
        }
        return true;
    }

    private void sendArenaHelp(Player player) {
        player.sendMessage(ChatColor.GOLD + "/arena create <arena>");
        player.sendMessage(ChatColor.GOLD + "/arena delete <arena>");
        player.sendMessage(ChatColor.GOLD + "/arena pos1 <arena>");
        player.sendMessage(ChatColor.GOLD + "/arena pos2 <arena>");
        player.sendMessage(ChatColor.GOLD + "/arena center <arena>");
        player.sendMessage(ChatColor.GOLD + "/arena corner1 <arena>");
        player.sendMessage(ChatColor.GOLD + "/arena corner2 <arena>");
        player.sendMessage(ChatColor.GOLD + "/arena build <arena>");
        player.sendMessage(ChatColor.GOLD + "/arena kits <arena> <kit>");
        player.sendMessage(ChatColor.GOLD + "/arena ffa <arena>");
        player.sendMessage(ChatColor.GOLD + "/arena clearkits <arena>");
        player.sendMessage(ChatColor.GOLD + "/arena removekit <arena> <kit>");
        player.sendMessage(ChatColor.GOLD + "/arena teleport <arena>");
        player.sendMessage(ChatColor.GOLD + "/arena info <arena>");
        player.sendMessage(ChatColor.GOLD + "/arena list [filter text]");
        player.sendMessage(ChatColor.GOLD + "/arena list all (shows copies too)");
        player.sendMessage(ChatColor.GOLD + "/arena toggle <arena> [true/false]");
        player.sendMessage(ChatColor.GOLD + "/arena alerts");
        player.sendMessage(ChatColor.GOLD + "/arena displayname <name> <displayname>");
        player.sendMessage(ChatColor.GOLD + "/arena copypaste <name>");
        player.sendMessage(ChatColor.RED + "NEW: /arena icon <name>" + ChatColor.GRAY
                + " (hold the icon in your hand)");
    }

    private void pasteArena(Player player, Location pasteOrigin, Arena arena) {
        if (player.getLocation().distanceSquared(pasteOrigin) > 0.5) {
            player.sendMessage(ChatColor.RED + "Cancelled because you moved!");
            return;
        }
        Location corner1 = arena.getCorner1();
        Location corner2 = arena.getCorner2();
        int maxX = Math.max(corner1.getBlockX(), corner2.getBlockX());
        int minX = Math.min(corner1.getBlockX(), corner2.getBlockX());
        int maxY = Math.max(corner1.getBlockY(), corner2.getBlockY());
        int minY = Math.min(corner1.getBlockY(), corner2.getBlockY());
        int maxZ = Math.max(corner1.getBlockZ(), corner2.getBlockZ());
        int minZ = Math.min(corner1.getBlockZ(), corner2.getBlockZ());
        World world = corner1.getWorld();
        if (!world.getName().equals(player.getWorld().getName())) {
            player.sendMessage(ChatColor.RED + "You're not in the same world!");
            return;
        }
        player.sendMessage(ChatColor.BLUE + "Copy pasting...");
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    copyBlock(arena, pasteOrigin, new Location(world, x, y, z));
                }
            }
        }
        player.sendMessage(ChatColor.BLUE + "Region pasted!");
        String copyName = null;
        for (int index = 0; index < 1000; index++) {
            copyName = arena.getName() + index;
            if (this.plugin.getArenasManager().getArena(copyName) == null) {
                break;
            }
        }
        DefaultArena defaultArena = new DefaultArena(copyName);
        defaultArena.saveForStrikePractice();
        player.sendMessage(ChatColor.BLUE + "Created a new arena '" + copyName + "'");
        defaultArena.setBuild(arena.isBuild());
        pasteOrigin.setDirection(arena.getCenter().getDirection());
        defaultArena.setCenter(pasteOrigin);
        Location originalLocation = new Location(arena.getCenter().getWorld(),
                arena.getCenter().getBlockX(), arena.getCenter().getBlockY(), arena.getCenter().getBlockZ());
        Location destination = new Location(pasteOrigin.getWorld(),
                pasteOrigin.getBlockX(), pasteOrigin.getBlockY(), pasteOrigin.getBlockZ());
        defaultArena.setLoc1(arena.getLoc1().clone().subtract(originalLocation).add(destination));
        defaultArena.setLoc2(arena.getLoc2().clone().subtract(originalLocation).add(destination));
        defaultArena.setCorner1(arena.getCorner1().clone().subtract(originalLocation).add(destination));
        defaultArena.setCorner2(arena.getCorner2().clone().subtract(originalLocation).add(destination));
        if (!arena.getDisplayName().equals(arena.getName())) {
            defaultArena.setDisplayName(arena.getDisplayName());
        }
        defaultArena.setKits(arena.getKits());
        player.sendMessage(ChatColor.BLUE + "Positions, names, correct build mode and kits set.");
        player.sendMessage(ChatColor.GOLD + "Everything done!");

    }

    private void copyBlock(Arena arena, Location pasteOrigin, Location blockLocation) {
        Location relativeLocation = blockLocation.clone().subtract(arena.getCenter()).add(pasteOrigin);
        if (relativeLocation.getBlockY() < 0 || blockLocation.getBlock() == null) {
            return;
        }
        if (blockLocation.getBlock().getType() != null) {
            relativeLocation.getBlock().setType(blockLocation.getBlock().getType());
            relativeLocation.getBlock().setData(blockLocation.getBlock().getData());
        }
        Object blockData = BlockDataUtil.getBlockData(blockLocation.getBlock());
        if (blockData != null) {
            BlockDataUtil.setBlockData(relativeLocation.getBlock(), blockData);
        }
        try {
            relativeLocation.getBlock().setBiome(blockLocation.getBlock().getBiome());
        } catch (Exception failure) {
            if (SPDebugger.getDEBUG()) {
                SPDebugger.debug("Failed to set biome " + blockLocation
                        .getBlock().getBiome() + " at " + relativeLocation);
            }
            if (SPDebugger.getTRACE()) {
                failure.printStackTrace();
            }
        }

    }

}
