package ga.strikepractice.utils;

import ga.strikepractice.StrikePractice;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class ErrorLogger {
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private ErrorLogger() {}

    public static void log(String var0, Throwable var1) {
        try {
            Path var2 = getLogPath();
            String var3 =
                    "["
                            + LocalDateTime.now().format(TIME_FORMAT)
                            + "] "
                            + var0
                            + (var1 != null ? " :: " + var1.getMessage() : "")
                            + System.lineSeparator();
            Files.write(
                    var2,
                    var3.getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
            if (var1 != null) {
                String var4 = formatStackTrace(var1);
                Files.write(var2, var4.getBytes(StandardCharsets.UTF_8), StandardOpenOption.APPEND);
            }
        } catch (IOException var5) {
        }
    }

    public static void log(String var0) {
        log(var0, null);
    }

    private static Path getLogPath() throws IOException {
        Path var0 = StrikePractice.getInstance().getDataFolder().toPath();
        Files.createDirectories(var0);
        return var0.resolve("errors.log");
    }

    private static String formatStackTrace(Throwable var0) {
        StringBuilder var1 = new StringBuilder();
        for (StackTraceElement var5 : var0.getStackTrace()) {
            var1.append("    at ").append(var5).append(System.lineSeparator());
        }
        return var1.toString();
    }
}
