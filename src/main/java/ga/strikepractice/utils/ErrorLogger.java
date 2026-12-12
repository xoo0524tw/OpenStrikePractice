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
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private ErrorLogger() {}

    public static void log(String message, Throwable throwable) {
        try {
            Path path = getLogPath();
            String logLine = "[" + LocalDateTime.now().format(TIME_FORMAT) + "] " + message
                    + (throwable != null ? " :: " + throwable.getMessage() : "") + System.lineSeparator();
            Files.write(path, logLine.getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
            if (throwable != null) {
                String stackTrace = formatStackTrace(throwable);
                Files.write(path, stackTrace.getBytes(StandardCharsets.UTF_8), StandardOpenOption.APPEND);
            }
        } catch (IOException ignored) {
        }
    }

    public static void log(String message) {
        log(message, null);
    }

    private static Path getLogPath() throws IOException {
        Path path = StrikePractice.getInstance().getDataFolder().toPath();
        Files.createDirectories(path);
        return path.resolve("errors.log");
    }

    private static String formatStackTrace(Throwable throwable) {
        StringBuilder builder = new StringBuilder();
        for (StackTraceElement stackTraceElement : throwable.getStackTrace()) {
            builder.append("    at ").append(stackTraceElement).append(System.lineSeparator());
        }
        return builder.toString();
    }
}
