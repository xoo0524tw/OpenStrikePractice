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

    public AutomaticEvent(StrikePractice plugin, String eventName, BattleKit kit) {
        this.plugin = plugin;
        this.kit = kit;
        String lowerCase = eventName.toLowerCase();
        if (lowerCase.equals("lms")) {
            this.type = AutomaticEventType.LMS;
        } else if (lowerCase.equals("brackets")) {
            this.type = AutomaticEventType.BRACKETS;
        } else if (lowerCase.equals("juggernaut")) {
            this.type = AutomaticEventType.JUGGERNAUT;
        } else if (lowerCase.equals("koth")) {
            this.type = AutomaticEventType.KOTH;
        } else if (lowerCase.equals("sumo")) {
            this.type = AutomaticEventType.SUMO;
        }
        if (this.canStart()) {
            this.startCountdown();
        }
    }

    public AutomaticEvent(StrikePractice plugin, String eventName) {
        this(plugin, eventName, (BattleKit) null);
    }

    public AutomaticEvent(StrikePractice plugin, String eventName, String juggernautPlayer) {
        this(plugin, eventName, (BattleKit) null);
        this.juggernautPlayer = juggernautPlayer;
    }

    private boolean canStart() {
        return this.type != null
                && !AutomaticEventTask.runningEvents.containsValue(this.type.toString().toLowerCase());
    }

    private BattleKit getKit() {
        return this.kit;
    }

    public AutomaticEventType getType() {
        return this.type;
    }

    public void setHoster(String hoster) {
        this.hoster = hoster;
    }

    private void startCountdown() {
        if (this.type == AutomaticEventType.LMS) {
            if (LMSCommand.open) {
                return;
            }
            LMSCommand.open = true;
        } else if (this.type == AutomaticEventType.BRACKETS) {
            if (BracketsCommand.brackets != null) {
                return;
            }
            BracketsCommand.brackets = new Brackets(this.plugin);
        } else if (this.type == AutomaticEventType.SUMO) {
            if (SumoCommand.sumo != null) {
                return;
            }
            SumoCommand.sumo = new Sumo(this.plugin);
        } else if (this.type == AutomaticEventType.JUGGERNAUT) {
            if (JuggernautCommand.open) {
                return;
            }
            JuggernautCommand.open = true;
        } else if (this.type == AutomaticEventType.KOTH) {
            if (KOTHCommand.open) {
                return;
            }
            KOTHCommand.open = true;
        }
        (new BukkitRunnable() {
            int counter = AutomaticEvent.this.plugin.getConfiguration().getInt("automatic-events.broadcast.times");

            public void run() {
                String hostName = AutomaticEvent.this.hoster == null ? "Server" : AutomaticEvent.this.hoster;
                String automaticEventsBroadcast = AutomaticEvent.this.plugin.getConfiguration().getString(
                        "automatic-events.broadcast." + AutomaticEvent.this.type.toString().toLowerCase());
                BattleKit kit = AutomaticEvent.this.kit != null ? AutomaticEvent.this.kit
                        : StrikePractice.getAPI().getKit(AutomaticEvent.this.getKitName());
                if (kit == null) {
                    Bukkit.getLogger().warning("Invalid kit in " + AutomaticEvent.this.type
                            + " event: " + AutomaticEvent.this.getKitName());
                    Bukkit.broadcast("Invalid kit in " + AutomaticEvent.this.type
                            + " event: " + AutomaticEvent.this.getKitName(), Permission.STAFF.getNode());
                    this.cancel();
                    if (KOTHCommand.koth != null) {
                        KOTHCommand.koth.stop();
                    }
                } else {
                    String message = AutomaticEvent.this.plugin.getPrefix()
                            + CommonUtil.translateColors(automaticEventsBroadcast.replace("<player>", hostName)
                            .replace("<host>", hostName).replace("<kit>", kit.getFancyName()));
                    if (this.counter <= 0) {
                        try {
                            (new BukkitRunnable() {
                                public void run() {
                                    AutomaticEvent.this.start();
                                }
                            }).runTask(AutomaticEvent.this.plugin);
                        } catch (Exception ignored) {
                            Bukkit.broadcastMessage(ChatColor.RED + "The " + AutomaticEvent.this.type.toString()
                                    .toLowerCase() + " event could not be started...");
                        }
                        this.cancel();
                    } else if (!AutomaticEvent.this.isAlreadyRunning()) {
                        if (!automaticEventsBroadcast.isEmpty()) {
                            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                                ClickableMessage.sendMessage(onlinePlayer, message,
                                        "/" + AutomaticEvent.this.type.toString().toLowerCase() + " join");
                            }
                        }
                    } else {
                        this.cancel();
                    }
                    this.counter--;
                }
            }
        }).runTaskTimerAsynchronously(this.plugin, 2L, 20L * this.plugin
                .getConfiguration().getInt("automatic-events.broadcast.delay").intValue());
    }

    private boolean isAlreadyRunning() {
        for (PvPEvent event : PvPEvent.getCurrentPvPEvents()) {
            if (this.type == AutomaticEventType.LMS && event instanceof LMS) {
                return true;
            }
            if (this.type == AutomaticEventType.BRACKETS && event instanceof Brackets) {
                return true;
            }
            if (this.type == AutomaticEventType.JUGGERNAUT && event instanceof Juggernaut) {
                return true;
            }
            if (this.type == AutomaticEventType.KOTH && event instanceof KOTH) {
                return true;
            }
            if (this.type == AutomaticEventType.SUMO && event instanceof Sumo) {
                return true;
            }
        }
        return false;
    }

    private void start() {
        String kitName = this.getKitName();
        if (this.type == AutomaticEventType.LMS) {
            this.started = LMSCommand.tryToStart(Bukkit.getConsoleSender(), new String[] {"start", kitName},
            this.plugin);
            AutomaticEventTask.runningEvents.remove(this);
            LMSCommand.open = false;
        } else if (this.type == AutomaticEventType.BRACKETS) {
            this.started = BracketsCommand.startBrackets(Bukkit.getConsoleSender(), kitName);
            AutomaticEventTask.runningEvents.remove(this);
        } else if (this.type == AutomaticEventType.SUMO) {
            this.started = SumoCommand.startSumo(Bukkit.getConsoleSender(), kitName);
            AutomaticEventTask.runningEvents.remove(this);
        } else if (this.type == AutomaticEventType.JUGGERNAUT) {
            this.started = JuggernautCommand.tryToStart(Bukkit.getConsoleSender(), new String[] {
                "start", this.juggernautPlayer != null ? this.juggernautPlayer : "-random",
                        this.plugin.getConfiguration().getString("automatic-events.juggernaut-kit"), kitName
            },
            this.plugin);
            AutomaticEventTask.runningEvents.remove(this);
        } else if (this.type == AutomaticEventType.KOTH) {
            this.started = KOTHCommand.tryToStart(Bukkit.getConsoleSender(), new String[] {kitName}, this.plugin);
            AutomaticEventTask.runningEvents.remove(this);
            KOTHCommand.open = StrikePractice.getInstance().getConfiguration().getBoolean("koth.anytime-join");
        } else {
            (new BukkitRunnable() {
                public void run() {
                    AutomaticEventTask.runningEvents.remove(AutomaticEvent.this);
                }
            }).runTaskLaterAsynchronously(this.plugin, 1200L);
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
            case LMS:
                return this.plugin.getConfiguration().getString("automatic-events.lms-kit");
            case BRACKETS:
                return this.plugin.getConfiguration().getString("automatic-events.brackets-kit");
            case SUMO:
                return this.plugin.getConfiguration().getString("automatic-events.sumo-kit");
            case JUGGERNAUT:
                return this.plugin.getConfiguration().getString("automatic-events.juggernaut-player-kit");
            case KOTH:
                return this.plugin.getConfiguration().getString("automatic-events.koth-kit");
            default:
                Bukkit.getLogger().warning("Invalid kit in " + this.type + " event! Check configured default kit");
                return null;
        }
    }

    public void setCallback(Callback<Integer> callback) {
        this.callback = callback;
    }
}
