package com.guatemala.challenge.workflow.service;

import com.guatemala.challenge.workflow.support.RpaLogger;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

import java.nio.file.Files;
import java.nio.file.Path;

public class ScreenshotEvidenceService {
    private final Path outputDir;
    private final RpaLogger logger;

    public ScreenshotEvidenceService(Path outputDir, RpaLogger logger) {
        this.outputDir = outputDir;
        this.logger = logger;
    }

    public void capture(WebDriver driver) {
        try {
            byte[] bytes = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            Path screenshot = outputDir.resolve("error_screenshot.png");
            Files.write(screenshot, bytes);
            logger.error("Screenshot de error guardado en " + screenshot);
        } catch (Exception ignored) {
            logger.error("No se pudo guardar screenshot de error");
        }
    }
}

