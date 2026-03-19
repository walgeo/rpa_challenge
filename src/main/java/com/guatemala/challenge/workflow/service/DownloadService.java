package com.guatemala.challenge.workflow.service;

import com.guatemala.challenge.workflow.support.RpaLogger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DownloadService {
    private static final Duration POLL_INTERVAL = Duration.ofMillis(250);

    private final Path outputDir;
    private final RpaLogger logger;

    public DownloadService(Path outputDir, RpaLogger logger) {
        this.outputDir = outputDir;
        this.logger = logger;
    }

    public void prepareOutputDirectory() throws IOException {
        Files.createDirectories(outputDir);
    }

    public int downloadWithRetry(
            Path expectedFile,
            Duration startTimeout,
            Duration completionTimeout,
            int maxAttempts,
            DownloadTrigger trigger
    ) throws IOException {
        Exception last = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            deletePreviousDownloadArtifacts(expectedFile);
            Set<Path> before = listDownloadArtifacts(outputDir);
            trigger.execute();

            try {
                DownloadState startedDownload = waitForDownloadToStart(expectedFile, before, startTimeout);
                Path downloaded = waitForDownloadToComplete(expectedFile, before, startedDownload, completionTimeout);
                if (!downloaded.equals(expectedFile)) {
                    Files.move(downloaded, expectedFile, StandardCopyOption.REPLACE_EXISTING);
                }
                logger.info("Descarga completada: " + expectedFile.getFileName() + " (intento " + attempt + ")");
                return attempt;
            } catch (Exception ex) {
                last = ex;
                logger.info("Reintento de descarga " + attempt + " fallido: " + ex.getMessage());
            }
        }

        throw new IllegalStateException(
                "No se pudo descargar " + expectedFile.getFileName() + " tras " + maxAttempts + " intentos",
                last
        );
    }

    private DownloadState waitForDownloadToStart(Path expectedFile, Set<Path> before, Duration timeout) throws IOException {
        long start = System.currentTimeMillis();
        long timeoutMs = timeout.toMillis();

        while (System.currentTimeMillis() - start < timeoutMs) {
            if (Files.exists(expectedFile) && !hasPartialCompanion(expectedFile)) {
                return DownloadState.completed(expectedFile);
            }

            Path expectedPartial = partialFileFor(expectedFile);
            if (Files.exists(expectedPartial)) {
                return DownloadState.started(expectedPartial, expectedFile);
            }

            for (Path artifact : listDownloadArtifacts(outputDir)) {
                if (before.contains(artifact)) {
                    continue;
                }

                if (isCompletedCsv(artifact)) {
                    return DownloadState.completed(artifact);
                }

                if (isPartialArtifact(artifact)) {
                    return DownloadState.started(artifact, resolveFinalPath(artifact));
                }
            }

            sleep(POLL_INTERVAL);
        }

        throw new IllegalStateException("La descarga no inicio: " + expectedFile.getFileName());
    }

    private Path waitForDownloadToComplete(
            Path expectedFile,
            Set<Path> before,
            DownloadState startedDownload,
            Duration timeout
    ) throws IOException {
        if (startedDownload.completed()) {
            return startedDownload.completedFile();
        }

        long start = System.currentTimeMillis();
        long timeoutMs = timeout.toMillis();

        while (System.currentTimeMillis() - start < timeoutMs) {
            if (Files.exists(expectedFile) && !hasPartialCompanion(expectedFile)) {
                return expectedFile;
            }

            Path finalPath = startedDownload.finalFile();
            if (Files.exists(finalPath) && !hasPartialCompanion(finalPath)) {
                return finalPath;
            }

            for (Path artifact : listDownloadArtifacts(outputDir)) {
                if (before.contains(artifact)) {
                    continue;
                }

                if (isCompletedCsv(artifact) && !hasPartialCompanion(artifact)) {
                    return artifact;
                }
            }

            sleep(POLL_INTERVAL);
        }

        throw new IllegalStateException("Timeout esperando fin de descarga: " + expectedFile.getFileName());
    }

    private Set<Path> listDownloadArtifacts(Path dir) throws IOException {
        Set<Path> files = new HashSet<>();
        if (!Files.exists(dir)) {
            return files;
        }

        try (var stream = Files.list(dir)) {
            stream.filter(Files::isRegularFile)
                    .filter(this::isDownloadArtifact)
                    .forEach(files::add);
        }
        return files;
    }

    private void deletePreviousDownloadArtifacts(Path expectedFile) throws IOException {
        Files.deleteIfExists(expectedFile);
        Files.deleteIfExists(partialFileFor(expectedFile));
        Files.deleteIfExists(tempFileFor(expectedFile));
    }

    private boolean isDownloadArtifact(Path file) {
        String name = file.getFileName().toString().toLowerCase();
        return name.endsWith(".csv") || name.endsWith(".crdownload") || name.endsWith(".tmp");
    }

    private boolean isPartialArtifact(Path file) {
        String name = file.getFileName().toString().toLowerCase();
        return name.endsWith(".crdownload") || name.endsWith(".tmp");
    }

    private boolean isCompletedCsv(Path file) {
        return file.getFileName().toString().toLowerCase().endsWith(".csv");
    }

    private boolean hasPartialCompanion(Path file) {
        return Files.exists(partialFileFor(file)) || Files.exists(tempFileFor(file));
    }

    private Path partialFileFor(Path file) {
        return file.resolveSibling(file.getFileName() + ".crdownload");
    }

    private Path tempFileFor(Path file) {
        return file.resolveSibling(file.getFileName() + ".tmp");
    }

    private Path resolveFinalPath(Path partialArtifact) {
        String fileName = partialArtifact.getFileName().toString();
        if (fileName.toLowerCase().endsWith(".crdownload")) {
            return partialArtifact.resolveSibling(fileName.substring(0, fileName.length() - ".crdownload".length()));
        }
        if (fileName.toLowerCase().endsWith(".tmp")) {
            return partialArtifact.resolveSibling(fileName.substring(0, fileName.length() - ".tmp".length()));
        }
        return partialArtifact;
    }

    private void sleep(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @FunctionalInterface
    public interface DownloadTrigger {
        void execute();
    }

    private record DownloadState(Path partialFile, Path finalFile, Path completedFile) {
        static DownloadState started(Path partialFile, Path finalFile) {
            return new DownloadState(partialFile, finalFile, null);
        }

        static DownloadState completed(Path completedFile) {
            return new DownloadState(null, completedFile, completedFile);
        }

        boolean completed() {
            return completedFile != null;
        }
    }
}


