package com.guatemala.challenge.workflow.support;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class RpaLogger {
    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final Path logFile;

    public RpaLogger(Path logFile) {
        this.logFile = logFile;
    }

    public void init() throws IOException {
        Files.createDirectories(logFile.getParent());
        Files.writeString(logFile, "", StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    public synchronized void info(String message) {
        writeToLog("INFO", message);
    }

    public synchronized void error(String message) {
        writeToLog("ERROR", message);
    }

    private void writeToLog(String level, String message) {
        String logLine = "%s [%s] %s%n".formatted(LocalDateTime.now().format(TIMESTAMP_FORMATTER), level, message);
        try {
            Files.writeString(logFile, logLine, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ioException) {
            throw new RuntimeException("No se pudo escribir el log", ioException);
        }
        System.out.print(logLine);
    }
}
