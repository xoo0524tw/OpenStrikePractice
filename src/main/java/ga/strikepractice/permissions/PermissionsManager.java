package ga.strikepractice.permissions;

import org.bukkit.command.CommandSender;

public class PermissionsManager {
    public static boolean hasPermission(CommandSender var0, Permission var1) {
        return var0.isOp()
                || var0.hasPermission(Permission.ADMIN.toString())
                || var0.hasPermission(var1.toString())
                || var0.hasPermission("strikepractice.*")
                || var1.toString().startsWith("strikepractice.hostevent.")
                        && var0.hasPermission("strikepractice.hostevent.*");
    }
}
