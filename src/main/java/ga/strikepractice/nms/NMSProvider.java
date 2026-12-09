package ga.strikepractice.nms;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.utils.SPDebugger;
import ga.strikepractice.utils.VersionUtil;

import org.bukkit.Bukkit;

public class NMSProvider {
    public final boolean isOver188 = VersionUtil.isOver(1, 8, 8);
    public static double pingMultiplier = 1.0;
    private NMSAccess access;
    private String version;

    public void setup() {
        pingMultiplier =
                StrikePractice.getInstance().getConfiguration().getDouble("ping-multiplier");
        try {
            this.version = VersionUtil.NMS;
            try {
                this.access =
                        (NMSAccess)
                                Class.forName(
                                                this.getClass().getPackage().getName()
                                                        + ".NMS_"
                                                        + this.version)
                                        .newInstance();
            } catch (InstantiationException
                    | IllegalAccessException
                    | ClassNotFoundException var2) {
                Bukkit.getLogger().warning(var2.getMessage());
                if (SPDebugger.getDEBUG()) {
                    var2.printStackTrace();
                }
            }
            if (this.access != null) {
                Bukkit.getLogger()
                        .info(
                                StrikePractice.getInstance().getName()
                                        + ">> Version supported! ("
                                        + this.version
                                        + ")");
            } else {
                Bukkit.getLogger()
                        .info(
                                "StrikePractice >> No version specific support found ("
                                        + this.version
                                        + ")! Using compatibility mode. This is not an issue or an error.");
                this.access = new CompatibilityModeNMS();
            }
        } catch (Exception var3) {
            Bukkit.getLogger()
                    .warning(
                            "StrikePractice >> Failed to setup NMS support (most likely 1.20.5+ server). Defaulting to modern compatibility mode.");
            this.version = "1.20.5+";
            this.access = new CompatibilityModeNMS();
            if (SPDebugger.getDEBUG()) {
                var3.printStackTrace();
            }
        }
    }

    public NMSAccess getAccess() {
        return this.access;
    }

    public String getVersion() {
        return this.version;
    }
}
