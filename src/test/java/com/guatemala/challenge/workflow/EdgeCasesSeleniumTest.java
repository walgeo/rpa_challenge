package com.guatemala.challenge.workflow;

import com.guatemala.challenge.config.BotConfig;
import com.guatemala.challenge.driver.WebDriverFactory;
import com.guatemala.challenge.workflow.support.CsvUtils;
import com.guatemala.challenge.workflow.ui.LoginPage;
import com.guatemala.challenge.workflow.ui.UiWaits;
import com.guatemala.challenge.workflow.ui.UsersPage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoAlertPresentException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

@Tag("selenium")
class EdgeCasesSeleniumTest {

    private static final Duration UI_TIMEOUT   = Duration.ofSeconds(20);
    private static final Duration BRIEF_WAIT   = Duration.ofSeconds(2);
    private static final Duration FILE_TIMEOUT = Duration.ofSeconds(45);

    private WebDriver    driver;
    private WebDriverWait wait;
    private LoginPage    loginPage;
    private UsersPage    usersPage;
    private BotConfig    config;

    @BeforeEach
    void setUp() throws IOException {
        config    = BotConfig.defaultConfig();
        Files.createDirectories(config.outputDir());
        driver    = WebDriverFactory.create(config.browser(), config.outputDir());
        wait      = new WebDriverWait(driver, UI_TIMEOUT);
        UiWaits uiWaits = new UiWaits(driver, UI_TIMEOUT);
        loginPage = new LoginPage(driver, uiWaits);
        usersPage = new UsersPage(uiWaits);
        loginPage.open(config.baseUrl());
    }

    @AfterEach
    void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }

    @Test
    void invalidUsername_doesNotAllowLogin() {
        loginPage.login("usuario_que_no_existe", config.password());

        waitForEitherPageToLoad();

        assertTrue(loginPage.isDisplayed(), "Login page must remain visible after invalid username");
        assertFalse(usersPage.isDisplayed(), "Users page must NOT be accessible with invalid username");
    }

    @Test
    void invalidPassword_doesNotAllowLogin() {
        loginPage.login(config.username(), "contraseña_incorrecta");

        waitForEitherPageToLoad();

        assertTrue(loginPage.isDisplayed(), "Login page must remain visible after invalid password");
        assertFalse(usersPage.isDisplayed(), "Users page must NOT be accessible with invalid password");
    }

    @Test
    void emptyCredentials_doNotAllowLogin() {
        loginPage.login("", "");

        waitForEitherPageToLoad();

        assertTrue(loginPage.isDisplayed(), "Login page must remain visible after empty credentials");
        assertFalse(usersPage.isDisplayed(), "Users page must NOT be accessible with empty credentials");
    }

    @Test
    void spacesOnlyCredentials_doNotBypassLoginValidation() {
        loginPage.login("   ", "   ");

        waitForEitherPageToLoad();

        assertTrue(loginPage.isDisplayed(), "Login page must remain visible after spaces-only credentials");
        assertFalse(usersPage.isDisplayed(), "Users page must NOT be accessible with spaces-only credentials");
    }

    @Test
    void directNavigationToUsersUrl_afterLogout_doesNotRestoreSession() {
        loginPage.login(config.username(), config.password());
        wait.until(d -> usersPage.isDisplayed());

        String authenticatedUrl = driver.getCurrentUrl();

        usersPage.logout();
        wait.until(d -> loginPage.isDisplayed());

        driver.navigate().to(authenticatedUrl);
        waitForEitherPageToLoad();

        assertFalse(usersPage.isDisplayed(),
                "Authenticated content must NOT be accessible via direct URL after logout");
        assertTrue(loginPage.isDisplayed(),
                "Login page must be shown when navigating directly after logout");
    }

    @Test
    void xssPayloadsInLoginFields_doNotExecuteJavaScript() {
        loginPage.login("<script>alert('xss')</script>", "<img src=x onerror=alert(1)>");

        assertNoJavaScriptAlertWasTriggered();

        waitForEitherPageToLoad();

        assertTrue(loginPage.isDisplayed(),
                "Login page must remain visible after XSS payload attempt");
        assertFalse(usersPage.isDisplayed(),
                "Users page must NOT be accessible after XSS payload as credentials");
    }

    @Test
    void rapidDoubleClickOnDownloadButton_producesValidCsvFile() throws IOException {
        loginPage.login(config.username(), config.password());
        wait.until(d -> usersPage.isDisplayed());

        Path csvFile = config.usersCsv();
        Files.deleteIfExists(csvFile);

        triggerRapidDoubleDownload();
        boolean downloaded = waitForFileToExist(csvFile);
        if (!downloaded) {
            triggerRapidDoubleDownload();
            downloaded = waitForFileToExist(csvFile);
        }
        if (!downloaded) {
            fail("File did not appear within " + FILE_TIMEOUT.getSeconds() + " seconds: " + csvFile.getFileName());
        }

        List<String[]> downloadedRows = CsvUtils.readAll(csvFile);
        assertEquals(15, CsvUtils.countDataRows(downloadedRows),
                "Downloaded CSV must have exactly 15 data rows even after rapid double-click");
    }

    @Test
    void backButtonAfterLogout_doesNotRestoreAuthenticatedSession() {
        loginPage.login(config.username(), config.password());
        wait.until(d -> usersPage.isDisplayed());

        usersPage.logout();
        wait.until(d -> loginPage.isDisplayed());

        driver.navigate().back();
        waitBriefly();

        assertFalse(usersPage.isDisplayed(),
                "Authenticated session must NOT be restored via browser back button after logout");
    }

    private void assertNoJavaScriptAlertWasTriggered() {
        try {
            driver.switchTo().alert().dismiss();
            fail("A JavaScript alert was triggered — possible XSS vulnerability detected");
        } catch (NoAlertPresentException expected) {
        }
    }

    private void clickButtonIgnoringOverlays(By locator) {
        WebElement button = driver.findElement(locator);
        ((JavascriptExecutor) driver).executeScript("arguments[0].click();", button);
    }

    private void triggerRapidDoubleDownload() {
        clickButtonIgnoringOverlays(By.xpath("//button[contains(normalize-space(.),'Download CSV')]"));
        clickButtonIgnoringOverlays(By.xpath("//button[contains(normalize-space(.),'Download CSV')]"));
    }

    private void waitForEitherPageToLoad() {
        try {
            wait.until(d -> loginPage.isDisplayed() || usersPage.isDisplayed());
        } catch (Exception ignored) {
        }
    }

    private boolean waitForFileToExist(Path file) {
        long deadline = System.currentTimeMillis() + FILE_TIMEOUT.toMillis();
        while (System.currentTimeMillis() < deadline) {
            if (file.toFile().exists()) {
                waitBriefly();
                return true;
            }
            sleepMillis(250);
        }
        return false;
    }

    private void waitBriefly() {
        sleepMillis(BRIEF_WAIT.toMillis());
    }

    private void sleepMillis(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

