package com.guatemala.challenge.workflow.support;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BotMetrics {

    private static final DateTimeFormatter TIMESTAMP_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private Instant executionStart;
    private Instant executionEnd;
    private String status = "UNKNOWN";

    private final List<StepRecord> steps = new ArrayList<>();
    private final Map<String, Integer> counters = new LinkedHashMap<>();

    private StepRecord currentStep;

    public void recordBotStart() {
        executionStart = Instant.now();
    }

    public void recordBotEnd(boolean success) {
        executionEnd = Instant.now();
        status = success ? "SUCCESS" : "FAILURE";
    }

    public void recordStepStart(String stepName) {
        currentStep = new StepRecord(stepName, Instant.now());
    }

    public void recordStepEnd(boolean succeeded) {
        recordStepEnd(succeeded, null);
    }

    public void recordStepEnd(boolean succeeded, String note) {
        if (currentStep != null) {
            currentStep.end  = Instant.now();
            currentStep.ok   = succeeded;
            currentStep.note = note;
            steps.add(currentStep);
            currentStep = null;
        }
    }

    public void failCurrentStep(String errorMessage) {
        recordStepEnd(false, errorMessage);
    }

    public void recordCount(String label, int value) {
        counters.put(label, value);
    }


    public String summary() {
        StringBuilder report = new StringBuilder();
        report.append("\n============================================================\n");
        report.append("              METRICAS DE EJECUCION RPA\n");
        report.append("============================================================\n");
        report.append(String.format("Estado final   : %s%n", status));
        if (executionStart != null) {
            report.append(String.format("Inicio         : %s%n", TIMESTAMP_FORMATTER.format(executionStart)));
        }
        if (executionEnd != null) {
            report.append(String.format("Fin            : %s%n", TIMESTAMP_FORMATTER.format(executionEnd)));
        }
        if (executionStart != null && executionEnd != null) {
            report.append(String.format("Duracion total : %s%n",
                    formatDuration(Duration.between(executionStart, executionEnd))));
        }

        if (!steps.isEmpty()) {
            report.append("\n--- Pasos ---\n");
            for (StepRecord step : steps) {
                String formattedDuration = (step.end != null)
                        ? formatDuration(Duration.between(step.start, step.end))
                        : "N/A";
                String result = step.ok ? "OK  " : "FAIL";
                report.append(String.format("  [%s]  %-42s  %s%s%n",
                        result, step.name, formattedDuration,
                        step.note != null ? "  | " + step.note : ""));
            }
        }

        if (!counters.isEmpty()) {
            report.append("\n--- Contadores ---\n");
            counters.forEach((label, value) ->
                    report.append(String.format("  %-38s: %d%n", label, value)));
        }

        report.append("============================================================\n");
        return report.toString();
    }

    public void saveToFile(Path metricsFile) throws IOException {
        Files.createDirectories(metricsFile.getParent());
        Files.writeString(metricsFile, summary(), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    private String formatDuration(Duration duration) {
        long totalMilliseconds = duration.toMillis();
        if (totalMilliseconds < 1000) return totalMilliseconds + " ms";
        return String.format("%.3f s", totalMilliseconds / 1000.0);
    }

    public static class StepRecord {
        final String  name;
        final Instant start;
        Instant end;
        boolean ok;
        String  note;

        StepRecord(String name, Instant start) {
            this.name  = name;
            this.start = start;
        }
    }
}
