package com.guatemala.challenge.config;

import java.nio.file.Path;
import java.nio.file.Paths;

public record BotConfig(
        String baseUrl,
        String username,
        String password,
        String browser,
        int uiTimeoutSec,
        int downloadStartTimeoutSec,
        int downloadTimeoutSec,
        int downloadRetries,
        Path outputDir,
        Path usersCsv,
        Path filteredUsersCsv,
        Path adminUsersCsv,
        Path consolidatedUsersCsv,
        Path logFile,
        Path metricsFile
) {
    public static BotConfig defaultConfig() {
        Path root = Paths.get("").toAbsolutePath();
        Path output = root.resolve("output");
        return build(
                "https://rpa-test-ivory.vercel.app",
                "admin",
                "admin123",
                "chrome",
                20,
                3,
                5,
                3,
                output
        );
    }

    public static BotConfig fromSystemProperties() {
        BotConfig defaults = defaultConfig();
        String outputDirValue = System.getProperty("outputDir", defaults.outputDir().toString());
        Path output = Paths.get(outputDirValue).toAbsolutePath().normalize();

        return build(
                System.getProperty("baseUrl", defaults.baseUrl()),
                System.getProperty("username", defaults.username()),
                System.getProperty("password", defaults.password()),
                System.getProperty("browser", defaults.browser()),
                Integer.getInteger("uiTimeoutSec", defaults.uiTimeoutSec()),
                Integer.getInteger("downloadStartTimeoutSec", defaults.downloadStartTimeoutSec()),
                Integer.getInteger("downloadTimeoutSec", defaults.downloadTimeoutSec()),
                Integer.getInteger("downloadRetries", defaults.downloadRetries()),
                output
        );
    }

    private static BotConfig build(
            String baseUrl,
            String username,
            String password,
            String browser,
            int uiTimeoutSec,
            int downloadStartTimeoutSec,
            int downloadTimeoutSec,
            int downloadRetries,
            Path outputDir
    ) {
        return new BotConfig(
                baseUrl,
                username,
                password,
                browser,
                uiTimeoutSec,
                downloadStartTimeoutSec,
                downloadTimeoutSec,
                downloadRetries,
                outputDir,
                outputDir.resolve("users.csv"),
                outputDir.resolve("filtered_users.csv"),
                outputDir.resolve("users_administrador.csv"),
                outputDir.resolve("consolidated_users.csv"),
                outputDir.resolve("rpa_log.txt"),
                outputDir.resolve("metrics.txt")
        );
    }
}


