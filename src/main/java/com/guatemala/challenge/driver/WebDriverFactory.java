package com.guatemala.challenge.driver;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;

import java.nio.file.Path;
import java.util.Locale;
import java.util.HashMap;
import java.util.Map;

public final class WebDriverFactory {
    private WebDriverFactory() {
    }

    public static WebDriver create(String browser, Path downloadDir) {
        String target = browser == null ? "chrome" : browser.trim().toLowerCase(Locale.ROOT);
        return switch (target) {
            case "edge" -> createEdge(downloadDir);
            case "chrome" -> createChrome(downloadDir);
            default -> throw new IllegalArgumentException("Browser no soportado: " + browser);
        };
    }

    private static WebDriver createChrome(Path downloadDir) {
        WebDriverManager.chromedriver().setup();
        ChromeOptions options = new ChromeOptions();
        Map<String, Object> prefs = new HashMap<>();
        prefs.put("download.default_directory", downloadDir.toAbsolutePath().toString());
        prefs.put("download.prompt_for_download", false);
        prefs.put("download.directory_upgrade", true);
        prefs.put("safebrowsing.enabled", true);
        options.setExperimentalOption("prefs", prefs);
        options.addArguments("--start-maximized");
        return new ChromeDriver(options);
    }

    private static WebDriver createEdge(Path downloadDir) {
        WebDriverManager.edgedriver().setup();
        EdgeOptions options = new EdgeOptions();
        Map<String, Object> prefs = new HashMap<>();
        prefs.put("download.default_directory", downloadDir.toAbsolutePath().toString());
        prefs.put("download.prompt_for_download", false);
        options.setExperimentalOption("prefs", prefs);
        options.addArguments("--start-maximized");
        return new EdgeDriver(options);
    }
}


