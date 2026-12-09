package com.infrastructure;

import java.util.Map;
import java.util.stream.Collectors;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

public class Logger {
    private String lgUrl;

    public Logger() {
        this.lgUrl = "app.log";
    }

    public Logger(String lgUrl) {
        this.lgUrl = lgUrl;
    }

    public enum EntrySeverity {
        INFO,
        WARN,
        ERROR
    }

    public void logEntry(EntrySeverity level, String event, Map<String, ?> fields) {
        Instant timestamp = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        String delimiter = " | ";
        String level_space = level + "";
        if(level_space.length() < 5) {
            level_space = level_space + " ";
        }
        String key_value = "";
        if(fields != null) {
            key_value = fields.entrySet().stream()
                .filter(entry -> entry.getKey() != null && !entry.getKey().toLowerCase().contains("password"))
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining(" "));
        }
        String entry = timestamp + delimiter + level_space + delimiter + event + delimiter + key_value + "\n";
        Path path = Path.of(lgUrl);
        Path parent = path.getParent();
        try {
            if(parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(path, entry, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch(IOException e) {
        }
    }

    public void info(String event, Map<String, ?> fields) {
        logEntry(EntrySeverity.INFO, event, fields);
    }

    public void warn(String event, Map<String, ?> fields) {
        logEntry(EntrySeverity.WARN, event, fields);
    }

    public void error(String event, Map<String, ?> fields) {
        logEntry(EntrySeverity.ERROR, event, fields);
    }
}
