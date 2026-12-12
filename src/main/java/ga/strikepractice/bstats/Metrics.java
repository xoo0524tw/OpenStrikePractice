package ga.strikepractice.bstats;

import ga.strikepractice.utils.Scheduler;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicePriority;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Timer;
import java.util.TimerTask;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.logging.Level;
import java.util.zip.GZIPOutputStream;

import javax.net.ssl.HttpsURLConnection;

public class Metrics {
    public static final int B_STATS_VERSION = 1;
    private static final String URL = "https://bStats.org/submitData/bukkit";
    private final boolean enabled;
    private static boolean logFailedRequests;
    private static boolean logSentData;
    private static boolean logResponseStatusText;
    private static String serverUUID;
    private final Plugin plugin;
    private final List<Metrics.CustomChart> charts = new ArrayList<>();

    public Metrics(Plugin plugin) {
        if (plugin == null) {
            throw new IllegalArgumentException("Plugin cannot be null!");
        }
        this.plugin = plugin;
        File file = new File(plugin.getDataFolder().getParentFile(), "bStats");
        File configFile = new File(file, "config.yml");
        YamlConfiguration config = YamlConfiguration.loadConfiguration(configFile);
        if (!config.isSet("serverUuid")) {
            config.addDefault("enabled", true);
            config.addDefault("serverUuid", UUID.randomUUID().toString());
            config.addDefault("logFailedRequests", false);
            config.addDefault("logSentData", false);
            config.addDefault("logResponseStatusText", false);
            config.options().header(
                    "bStats collects some data for plugin authors like how many servers are using their plugins.\nTo honor their work, you should not disable it.\nThis has nearly no effect on the server performance!\nCheck out https://bStats.org/ to learn more :)")
                    .copyDefaults(true);
            try {
                config.save(configFile);
            } catch (IOException ignored) {
            }
        }
        this.enabled = config.getBoolean("enabled", true);
        serverUUID = config.getString("serverUuid");
        logFailedRequests = config.getBoolean("logFailedRequests", false);
        logSentData = config.getBoolean("logSentData", false);
        logResponseStatusText = config.getBoolean("logResponseStatusText", false);
        if (this.enabled) {
            boolean registered = false;
            for (Class<?> type : Bukkit.getServicesManager().getKnownServices()) {
                try {
                    type.getField("B_STATS_VERSION");
                    registered = true;
                    break;
                } catch (NoSuchFieldException ignored) {
                }
            }
            Bukkit.getServicesManager().register(Metrics.class, this, plugin, ServicePriority.Normal);
            if (!registered) {
                this.startSubmitting();
            }
        }
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public void addCustomChart(Metrics.CustomChart customChart) {
        if (customChart == null) {
            throw new IllegalArgumentException("Chart cannot be null!");
        }
        this.charts.add(customChart);
    }

    private void startSubmitting() {
        final Timer timer = new Timer(true);
        timer.scheduleAtFixedRate(new TimerTask() {
                    @Override
            public void run() {
                if (!Metrics.this.plugin.isEnabled()) {
                    timer.cancel();
                } else {
                    Scheduler.runSync(() -> Metrics.this.submitData());
                }
            }
        },
        300000L, 1800000L);
    }

    public JSONObject getPluginData() {
        JSONObject json = new JSONObject();
        String name = this.plugin.getDescription().getName();
        String version = this.plugin.getDescription().getVersion();
        json.put("pluginName", name);
        json.put("pluginVersion", version);
        JSONArray jsonArray = new JSONArray();
        for (Metrics.CustomChart customChart : this.charts) {
            JSONObject chartJson = customChart.getRequestJsonObject();
            if (chartJson != null) {
                jsonArray.add(chartJson);
            }
        }
        json.put("customCharts", jsonArray);
        return json;
    }

    private JSONObject getServerData() {
        int playerCount;
        try {
            Method method = Class.forName("org.bukkit.Server").getMethod("getOnlinePlayers");
            playerCount = method.getReturnType().equals(Collection.class)
                    ? ((Collection) method.invoke(Bukkit.getServer())).size()
                    : ((Player[]) method.invoke(Bukkit.getServer())).length;
        } catch (Exception ignored) {
            playerCount = Bukkit.getOnlinePlayers().size();
        }
        int onlineMode = Bukkit.getOnlineMode() ? 1 : 0;
        String bukkitVersion = Bukkit.getVersion();
        String javaVersion = System.getProperty("java.version");
        String osName = System.getProperty("os.name");
        String osArch = System.getProperty("os.arch");
        String osVersion = System.getProperty("os.version");
        int coreCount = Runtime.getRuntime().availableProcessors();
        JSONObject json = new JSONObject();
        json.put("serverUUID", serverUUID);
        json.put("playerAmount", playerCount);
        json.put("onlineMode", onlineMode);
        json.put("bukkitVersion", bukkitVersion);
        json.put("javaVersion", javaVersion);
        json.put("osName", osName);
        json.put("osArch", osArch);
        json.put("osVersion", osVersion);
        json.put("coreCount", coreCount);
        return json;
    }

    private void submitData() {
        JSONObject json = this.getServerData();
        JSONArray jsonArray = new JSONArray();
        for (Class<?> type : Bukkit.getServicesManager().getKnownServices()) {
            try {
                type.getField("B_STATS_VERSION");
                for (RegisteredServiceProvider<?> registeredServiceProvider
                        : Bukkit.getServicesManager().getRegistrations(type)) {
                    try {
                        jsonArray.add(registeredServiceProvider.getService()
                                .getMethod("getPluginData").invoke(registeredServiceProvider.getProvider()));
                    } catch (NullPointerException | NoSuchMethodException
                            | IllegalAccessException | InvocationTargetException ignored) {
                    }
                }
            } catch (NoSuchFieldException ignored) {
            }
        }
        json.put("plugins", jsonArray);
        new Thread(() -> {
            try {
                sendData(this.plugin, json);
            } catch (Exception failure) {
                if (logFailedRequests) {
                    this.plugin.getLogger().log(Level.WARNING,
                            "Could not submit plugin stats of " + this.plugin.getName(), failure);
                }
            }
        }).start();
    }

    private static void sendData(Plugin plugin, JSONObject json) throws Exception {
        if (json == null) {
            throw new IllegalArgumentException("Data cannot be null!");
        }
        if (Bukkit.isPrimaryThread()) {
            throw new IllegalAccessException("This method must not be called from the main thread!");
        }
        if (logSentData) {
            plugin.getLogger().info("Sending data to bStats: " + json);
        }
        HttpsURLConnection httpsURLConnection =
                (HttpsURLConnection) new URL("https://bStats.org/submitData/bukkit").openConnection();
        byte[] bytes = compress(json.toString());
        httpsURLConnection.setRequestMethod("POST");
        httpsURLConnection.addRequestProperty("Accept", "application/json");
        httpsURLConnection.addRequestProperty("Connection", "close");
        httpsURLConnection.addRequestProperty("Content-Encoding", "gzip");
        httpsURLConnection.addRequestProperty("Content-Length", String.valueOf(bytes.length));
        httpsURLConnection.setRequestProperty("Content-Type", "application/json");
        httpsURLConnection.setRequestProperty("User-Agent", "MC-Server/1");
        httpsURLConnection.setDoOutput(true);
        DataOutputStream dataOutputStream = new DataOutputStream(httpsURLConnection.getOutputStream());
        dataOutputStream.write(bytes);
        dataOutputStream.flush();
        dataOutputStream.close();
        InputStream inputStream = httpsURLConnection.getInputStream();
        BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream));
        StringBuilder builder = new StringBuilder();
        String line;
        while ((line = bufferedReader.readLine()) != null) {
            builder.append(line);
        }
        bufferedReader.close();
        if (logResponseStatusText) {
            plugin.getLogger().info("Sent data to bStats and received response: " + builder);
        }
    }

    private static byte[] compress(String text) throws IOException {
        if (text == null) {
            return null;
        }
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        GZIPOutputStream gzipOutputStream = new GZIPOutputStream(byteArrayOutputStream);
        gzipOutputStream.write(text.getBytes(StandardCharsets.UTF_8));
        gzipOutputStream.close();
        return byteArrayOutputStream.toByteArray();
    }

    static {
        if (System.getProperty("bstats.relocatecheck") == null
                || !System.getProperty("bstats.relocatecheck").equals("false")) {
            String originalPackage = new String(new byte[] {
                111, 114, 103, 46, 98, 115, 116, 97, 116, 115, 46, 98, 117, 107, 107, 105, 116
            });
            String examplePackage = new String(new byte[] {121, 111, 117, 114, 46, 112, 97, 99, 107, 97, 103, 101});
            if (Metrics.class.getPackage().getName().equals(originalPackage)
                    || Metrics.class.getPackage().getName().equals(examplePackage)) {
                throw new IllegalStateException("bStats Metrics class has not been relocated correctly!");
            }
        }
    }

    public static class AdvancedBarChart extends Metrics.CustomChart {
        private final Callable<Map<String, int[]>> callable;

        public AdvancedBarChart(String chartId, Callable<Map<String, int[]>> callable) {
            super(chartId);
            this.callable = callable;
        }

        @Override
        protected JSONObject getChartData() throws Exception {
            JSONObject json = new JSONObject();
            JSONObject chartValues = new JSONObject();
            Map<String, int[]> chartData = this.callable.call();
            if (!(chartData != null && !chartData.isEmpty())) {
                return null;
            }

            boolean empty = true;
            for (Entry<String, int[]> entry : chartData.entrySet()) {
                if (entry.getValue().length != 0) {
                    empty = false;
                    JSONArray jsonArray = new JSONArray();
                    for (int sample : entry.getValue()) {
                        jsonArray.add(sample);
                    }
                    chartValues.put(entry.getKey(), jsonArray);
                }
            }
            if (empty) {
                return null;
            }
            json.put("values", chartValues);
            return json;
        }
    }

    public static class AdvancedPie extends Metrics.CustomChart {
        private final Callable<Map<String, Integer>> callable;

        public AdvancedPie(String chartId, Callable<Map<String, Integer>> callable) {
            super(chartId);
            this.callable = callable;
        }

        @Override
        protected JSONObject getChartData() throws Exception {
            JSONObject json = new JSONObject();
            JSONObject chartValues = new JSONObject();
            Map<String, Integer> chartData = this.callable.call();
            if (!(chartData != null && !chartData.isEmpty())) {
                return null;
            }

            boolean empty = true;
            for (Entry<String, Integer> entry : chartData.entrySet()) {
                if (entry.getValue() != 0) {
                    empty = false;
                    chartValues.put(entry.getKey(), entry.getValue());
                }
            }
            if (empty) {
                return null;
            }
            json.put("values", chartValues);
            return json;
        }
    }

    public abstract static class CustomChart {
        final String chartId;

        CustomChart(String chartId) {
            if (chartId != null && !chartId.isEmpty()) {
                this.chartId = chartId;
            } else {
                throw new IllegalArgumentException("ChartId cannot be null or empty!");
            }
        }

        private JSONObject getRequestJsonObject() {
            JSONObject json = new JSONObject();
            json.put("chartId", this.chartId);
            try {
                JSONObject chartData = this.getChartData();
                if (chartData == null) {
                    return null;
                }
                json.put("data", chartData);
                return json;
            } catch (Throwable failure) {
                if (Metrics.logFailedRequests) {
                    Bukkit.getLogger().log(Level.WARNING,
                            "Failed to get data for custom chart with id " + this.chartId, failure);
                }
                return null;
            }
        }

        protected abstract JSONObject getChartData() throws Exception;
    }

    public static class DrilldownPie extends Metrics.CustomChart {
        private final Callable<Map<String, Map<String, Integer>>> callable;

        public DrilldownPie(String chartId, Callable<Map<String, Map<String, Integer>>> callable) {
            super(chartId);
            this.callable = callable;
        }

        @Override
        public JSONObject getChartData() throws Exception {
            JSONObject json = new JSONObject();
            JSONObject chartValues = new JSONObject();
            Map<String, Map<String, Integer>> chartData = this.callable.call();
            if (!(chartData != null && !chartData.isEmpty())) {
                return null;
            }

            boolean empty = true;
            for (Entry<String, Map<String, Integer>> entry : chartData.entrySet()) {
                JSONObject groupValues = new JSONObject();
                boolean groupEmpty = true;
                for (Entry<String, Integer> categoryEntry : chartData.get(entry.getKey()).entrySet()) {
                    groupValues.put(categoryEntry.getKey(), categoryEntry.getValue());
                    groupEmpty = false;
                }
                if (!groupEmpty) {
                    empty = false;
                    chartValues.put(entry.getKey(), groupValues);
                }
            }
            if (empty) {
                return null;
            }
            json.put("values", chartValues);
            return json;
        }
    }

    public static class MultiLineChart extends Metrics.CustomChart {
        private final Callable<Map<String, Integer>> callable;

        public MultiLineChart(String chartId, Callable<Map<String, Integer>> callable) {
            super(chartId);
            this.callable = callable;
        }

        @Override
        protected JSONObject getChartData() throws Exception {
            JSONObject json = new JSONObject();
            JSONObject chartValues = new JSONObject();
            Map<String, Integer> chartData = this.callable.call();
            if (!(chartData != null && !chartData.isEmpty())) {
                return null;
            }

            boolean empty = true;
            for (Entry<String, Integer> entry : chartData.entrySet()) {
                if (entry.getValue() != 0) {
                    empty = false;
                    chartValues.put(entry.getKey(), entry.getValue());
                }
            }
            if (empty) {
                return null;
            }
            json.put("values", chartValues);
            return json;
        }
    }

    public static class SimpleBarChart extends Metrics.CustomChart {
        private final Callable<Map<String, Integer>> callable;

        public SimpleBarChart(String chartId, Callable<Map<String, Integer>> callable) {
            super(chartId);
            this.callable = callable;
        }

        @Override
        protected JSONObject getChartData() throws Exception {
            JSONObject json = new JSONObject();
            JSONObject chartValues = new JSONObject();
            Map<String, Integer> chartData = this.callable.call();
            if (!(chartData != null && !chartData.isEmpty())) {
                return null;
            }

            for (Entry<String, Integer> entry : chartData.entrySet()) {
                JSONArray jsonArray = new JSONArray();
                jsonArray.add(entry.getValue());
                chartValues.put(entry.getKey(), jsonArray);
            }
            json.put("values", chartValues);
            return json;
        }
    }

    public static class SimplePie extends Metrics.CustomChart {
        private final Callable<String> callable;

        public SimplePie(String chartId, Callable<String> callable) {
            super(chartId);
            this.callable = callable;
        }

        @Override
        protected JSONObject getChartData() throws Exception {
            JSONObject json = new JSONObject();
            String chartValue = this.callable.call();
            if (chartValue != null && !chartValue.isEmpty()) {
                json.put("value", chartValue);
                return json;
            }
            return null;
        }
    }

    public static class SingleLineChart extends Metrics.CustomChart {
        private final Callable<Integer> callable;

        public SingleLineChart(String chartId, Callable<Integer> callable) {
            super(chartId);
            this.callable = callable;
        }

        @Override
        protected JSONObject getChartData() throws Exception {
            JSONObject json = new JSONObject();
            int chartValue = this.callable.call();
            if (chartValue == 0) {
                return null;
            }
            json.put("value", chartValue);
            return json;
        }
    }
}
