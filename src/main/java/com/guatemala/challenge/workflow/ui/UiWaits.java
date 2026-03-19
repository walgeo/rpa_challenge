package com.guatemala.challenge.workflow.ui;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.time.Duration;
import java.util.List;

public class UiWaits {
    private final WebDriver driver;
    private final long timeoutMs;
    private final long pollMs;

    public UiWaits(WebDriver driver, Duration timeout) {
        this(driver, timeout, Duration.ofMillis(250));
    }

    public UiWaits(WebDriver driver, Duration timeout, Duration polling) {
        this.driver = driver;
        this.timeoutMs = timeout.toMillis();
        this.pollMs = polling.toMillis();
    }

    public WebElement visible(By... locators) {
        long start = System.currentTimeMillis();
        RuntimeException last = null;

        while (System.currentTimeMillis() - start < timeoutMs) {
            for (By locator : locators) {
                try {
                    List<WebElement> elements = driver.findElements(locator);
                    for (WebElement element : elements) {
                        if (element.isDisplayed()) {
                            return element;
                        }
                    }
                } catch (RuntimeException ex) {
                    last = ex;
                }
            }
            sleep();
        }

        throw new IllegalStateException("No se encontro elemento visible", last);
    }

    public boolean anyPresent(By... locators) {
        for (By locator : locators) {
            try {
                List<WebElement> elements = driver.findElements(locator);
                for (WebElement element : elements) {
                    if (element.isDisplayed()) {
                        return true;
                    }
                }
            } catch (RuntimeException ignored) {
            }
        }
        return false;
    }

    public int visibleCount(By locator) {
        int visible = 0;
        for (WebElement element : driver.findElements(locator)) {
            if (element.isDisplayed()) {
                visible++;
            }
        }
        return visible;
    }

    private void sleep() {
        try {
            Thread.sleep(pollMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}


