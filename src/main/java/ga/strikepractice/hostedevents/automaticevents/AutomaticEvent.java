package ga.strikepractice.hostedevents.automaticevents;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.battlekit.BattleKit;
import ga.strikepractice.hostedevents.PvPEvent;
import ga.strikepractice.hostedevents.brackets.Brackets;
import ga.strikepractice.hostedevents.brackets.BracketsCommand;
import ga.strikepractice.hostedevents.juggernaut.Juggernaut;
import ga.strikepractice.hostedevents.juggernaut.JuggernautCommand;
import ga.strikepractice.hostedevents.koth.KOTH;
import ga.strikepractice.hostedevents.koth.KOTHCommand;
import ga.strikepractice.hostedevents.lms.LMS;
import ga.strikepractice.hostedevents.lms.LMSCommand;
import ga.strikepractice.hostedevents.sumo.Sumo;
import ga.strikepractice.hostedevents.sumo.SumoCommand;
import ga.strikepractice.permissions.Permission;
import ga.strikepractice.utils.Callback;
import ga.strikepractice.utils.ClickableMessage;
import ga.strikepractice.utils.CommonUtil;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

public class AutomaticEvent {

    private final StrikePractice plugin;

    private AutomaticEventType type;

    private final BattleKit kit;

    private String juggernautPlayer;

    private boolean started;

    private String hoster;

    private Callback<Integer> callback;

    public AutomaticEvent(StrikePractice var1, String var2, BattleKit var3) {
        this.plugin = var1;
        this.kit = var3;
        String var4 = var2.toLowerCase();
        if (var4.equals("lms")) {
            this.type = AutomaticEventType.ym;
        } else if (var4.equals("brackets")) {
            this.type = AutomaticEventType.yk;
        } else if (var4.equals("juggernaut")) {
            this.type = AutomaticEventType.yn;
        } else if (var4.equals("koth")) {
            this.type = AutomaticEventType.yl;
        } else if (var4.equals("sumo")) {
            this.type = AutomaticEventType.yo;
        }
        if (this.canStart()) {
            this.startCountdown();
        }
    }

    public AutomaticEvent(StrikePractice var1, String var2) {
        this(var1, var2, (BattleKit) null);
    }

    public AutomaticEvent(StrikePractice var1, String var2, String var3) {
        this(var1, var2, (BattleKit) null);
        this.juggernautPlayer = var3;
    }

    private boolean canStart() {
        return this.type != null
                && !AutomaticEventTask.runningEvents.containsValue(
                        this.type.toString().toLowerCase());
    }

    private BattleKit getKit() {
        return this.kit;
    }

    public AutomaticEventType getType() {
        return this.type;
    }

    public void setHoster(String var1) {
        this.hoster = var1;
    }

    private void startCountdown() {
        if (this.type == AutomaticEventType.ym) {
            if (LMSCommand.open) {
                return;
            }
            LMSCommand.open = true;
        } else if (this.type == AutomaticEventType.yk) {
            if (BracketsCommand.brackets != null) {
                return;
            }
            BracketsCommand.brackets = new Brackets(this.plugin);
        } else if (this.type == AutomaticEventType.yo) {
            if (SumoCommand.sumo != null) {
                return;
            }
            SumoCommand.sumo = new Sumo(this.plugin);
        } else if (this.type == AutomaticEventType.yn) {
            if (JuggernautCommand.open) {
                return;
            }
            JuggernautCommand.open = true;
        } else if (this.type == AutomaticEventType.yl) {
            if (KOTHCommand.open) {
                return;
            }
            KOTHCommand.open = true;
        }
        (new BukkitRunnable() {

                    int counter =
                            AutomaticEvent.this
                                    .plugin
                                    .getConfiguration()
                                    .getInt("automatic-events.broadcast.times");

                    public void run() {
                        String var1 =
                                AutomaticEvent.this.hoster == null
                                        ? "Server"
                                        : AutomaticEvent.this.hoster;
                        String var2 =
                                AutomaticEvent.this
                                        .plugin
                                        .getConfiguration()
                                        .getString(
                                                "automatic-events.broadcast."
                                                        + AutomaticEvent.this
                                                                .type
                                                                .toString()
                                                                .toLowerCase());
                        BattleKit var3 =
                                AutomaticEvent.this.kit != null
                                        ? AutomaticEvent.this.kit
                                        : StrikePractice.getAPI()
                                                .getKit(AutomaticEvent.this.getKitName());
                        if (var3 == null) {
                            Bukkit.getLogger()
                                    .warning(
                                            "Invalid kit in "
                                                    + AutomaticEvent.this.type
                                                    + " event: "
                                                    + AutomaticEvent.this.getKitName());
                            Bukkit.broadcast(
                                    "Invalid kit in "
                                            + AutomaticEvent.this.type
                                            + " event: "
                                            + AutomaticEvent.this.getKitName(),
                                    Permission.STAFF.getNode());
                            this.cancel();
                            if (KOTHCommand.koth != null) {
                                KOTHCommand.koth.stop();
                            }
                        } else {
                            String var4 =
                                    AutomaticEvent.this.plugin.getPrefix()
                                            + CommonUtil.translateColors(
                                                    var2.replace("<player>", var1)
                                                            .replace("<host>", var1)
                                                            .replace("<kit>", var3.getFancyName()));
                            if (this.counter <= 0) {
                                try {
                                    (new BukkitRunnable() {

                                                public void run() {
                                                    AutomaticEvent.this.start();
                                                }
                                            })
                                            .runTask(AutomaticEvent.this.plugin);
                                } catch (Exception var7) {
                                    Bukkit.broadcastMessage(
                                            ChatColor.RED
                                                    + "The "
                                                    + AutomaticEvent.this
                                                            .type
                                                            .toString()
                                                            .toLowerCase()
                                                    + " event could not be started...");
                                }
                                this.cancel();
                            } else if (!AutomaticEvent.this.isAlreadyRunning()) {
                                if (!var2.isEmpty()) {
                                    for (Player var6 : Bukkit.getOnlinePlayers()) {
                                        ClickableMessage.sendMessage(
                                                var6,
                                                var4,
                                                "/"
                                                        + AutomaticEvent.this
                                                                .type
                                                                .toString()
                                                                .toLowerCase()
                                                        + " join");
                                    }
                                }
                            } else {
                                this.cancel();
                            }
                            this.counter--;
                        }
                    }
                })
                .runTaskTimerAsynchronously(
                        this.plugin,
                        2L,
                        20L
                                * this.plugin
                                        .getConfiguration()
                                        .getInt("automatic-events.broadcast.delay")
                                        .intValue());
    }

    private boolean isAlreadyRunning() {
        for (PvPEvent var2 : PvPEvent.getCurrentPvPEvents()) {
            if (this.type == AutomaticEventType.ym && var2 instanceof LMS) {
                return true;
            }
            if (this.type == AutomaticEventType.yk && var2 instanceof Brackets) {
                return true;
            }
            if (this.type == AutomaticEventType.yn && var2 instanceof Juggernaut) {
                return true;
            }
            if (this.type == AutomaticEventType.yl && var2 instanceof KOTH) {
                return true;
            }
            if (this.type == AutomaticEventType.yo && var2 instanceof Sumo) {
                return true;
            }
        }
        return false;
    }

    private void start() {
        String var1 = this.getKitName();
        if (this.type == AutomaticEventType.ym) {
            this.started =
                    LMSCommand.tryToStart(
                            Bukkit.getConsoleSender(), new String[] {"start", var1}, this.plugin);
            AutomaticEventTask.runningEvents.remove(this);
            LMSCommand.open = false;
        } else if (this.type == AutomaticEventType.yk) {
            this.started = BracketsCommand.startBrackets(Bukkit.getConsoleSender(), var1);
            AutomaticEventTask.runningEvents.remove(this);
        } else if (this.type == AutomaticEventType.yo) {
            this.started = SumoCommand.startSumo(Bukkit.getConsoleSender(), var1);
            AutomaticEventTask.runningEvents.remove(this);
        } else if (this.type == AutomaticEventType.yn) {
            this.started =
                    JuggernautCommand.tryToStart(
                            Bukkit.getConsoleSender(),
                            new String[] {
                                "start",
                                this.juggernautPlayer != null ? this.juggernautPlayer : "-random",
                                this.plugin
                                        .getConfiguration()
                                        .getString("automatic-events.juggernaut-kit"),
                                var1
                            },
                            this.plugin);
            AutomaticEventTask.runningEvents.remove(this);
        } else if (this.type == AutomaticEventType.yl) {
            this.started =
                    KOTHCommand.tryToStart(
                            Bukkit.getConsoleSender(), new String[] {var1}, this.plugin);
            AutomaticEventTask.runningEvents.remove(this);
            KOTHCommand.open =
                    StrikePractice.getInstance().getConfiguration().getBoolean("koth.anytime-join");
        } else {
            (new BukkitRunnable() {

                        public void run() {
                            AutomaticEventTask.runningEvents.remove(AutomaticEvent.this);
                        }
                    })
                    .runTaskLaterAsynchronously(this.plugin, 1200L);
        }
        if (this.callback != null) {
            this.callback.run(this.started ? 1 : -1);
            this.callback = null;
        }
    }

    private String getKitName() {
        if (this.kit != null) {
            return this.kit.getName();
        }
        switch (this.type) {
            case ym:
                return this.plugin.getConfiguration().getString("automatic-events.lms-kit");
            case yk:
                return this.plugin.getConfiguration().getString("automatic-events.brackets-kit");
            case yo:
                return this.plugin.getConfiguration().getString("automatic-events.sumo-kit");
            case yn:
                return this.plugin
                        .getConfiguration()
                        .getString("automatic-events.juggernaut-player-kit");
            case yl:
                return this.plugin.getConfiguration().getString("automatic-events.koth-kit");
            default:
                Bukkit.getLogger()
                        .warning(
                                "Invalid kit in "
                                        + this.type
                                        + " event! Check configured default kit");
                return null;
        }
    }

    public void setCallback(Callback<Integer> var1) {
        this.callback = var1;
    }
}
