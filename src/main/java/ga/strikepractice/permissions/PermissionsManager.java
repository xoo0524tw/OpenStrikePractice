package ga.strikepractice.permissions;

import org.bukkit.command.CommandSender;

public class PermissionsManager {
    public static boolean hasPermission(CommandSender sender, Permission permission) {
        return sender.isOp() || sender.hasPermission(Permission.ADMIN.toString())
                || sender.hasPermission(permission.toString()) || sender.hasPermission("strikepractice.*")
                || permission.toString().startsWith("strikepractice.hostevent.")
                && sender.hasPermission("strikepractice.hostevent.*");
    }
}
