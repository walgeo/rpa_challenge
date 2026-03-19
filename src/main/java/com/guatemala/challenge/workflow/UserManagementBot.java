package com.guatemala.challenge.workflow;

import com.guatemala.challenge.config.BotConfig;
import com.guatemala.challenge.driver.WebDriverFactory;
import com.guatemala.challenge.workflow.service.CsvArtifactService;
import com.guatemala.challenge.workflow.service.DownloadService;
import com.guatemala.challenge.workflow.service.ScreenshotEvidenceService;
import com.guatemala.challenge.workflow.support.BotMetrics;
import com.guatemala.challenge.workflow.support.CsvUtils;
import com.guatemala.challenge.workflow.support.RpaLogger;
import com.guatemala.challenge.workflow.ui.LoginPage;
import com.guatemala.challenge.workflow.ui.UiWaits;
import com.guatemala.challenge.workflow.ui.UsersPage;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.IOException;
import java.time.Duration;
import java.util.List;

public class UserManagementBot {
    private final BotConfig config;
    private final RpaLogger logger;
    private final CsvArtifactService csvArtifactService;
    private final DownloadService downloadService;
    private final ScreenshotEvidenceService screenshotEvidenceService;
    private final BotMetrics metrics;

    public UserManagementBot(BotConfig config) {
        this.config = config;
        this.logger = new RpaLogger(config.logFile());
        this.csvArtifactService = new CsvArtifactService(config, logger);
        this.downloadService = new DownloadService(config.outputDir(), logger);
        this.screenshotEvidenceService = new ScreenshotEvidenceService(config.outputDir(), logger);
        this.metrics = new BotMetrics();
    }

    public void run() throws Exception {
        metrics.recordBotStart();
        downloadService.prepareOutputDirectory();
        logger.init();
        logger.info("Inicio de ejecucion en browser=" + config.browser());

        WebDriver driver = null;
        boolean success = false;
        try {
            Duration uiTimeout = Duration.ofSeconds(config.uiTimeoutSec());
            Duration downloadStartTimeout = Duration.ofSeconds(config.downloadStartTimeoutSec());
            Duration downloadTimeout = Duration.ofSeconds(config.downloadTimeoutSec());

            driver = WebDriverFactory.create(config.browser(), config.outputDir());
            WebDriverWait wait = new WebDriverWait(driver, uiTimeout);
            UiWaits uiWaits = new UiWaits(driver, uiTimeout);
            LoginPage loginPage = new LoginPage(driver, uiWaits);
            UsersPage usersPage = new UsersPage(uiWaits);

            metrics.recordStepStart("Abrir aplicacion web");
            openApplicationInBrowser(loginPage);
            metrics.recordStepEnd(true);

            metrics.recordStepStart("Login y validacion pantalla Users");
            loginAndConfirmUsersPageLoaded(loginPage, usersPage, wait);
            metrics.recordStepEnd(true);

            metrics.recordStepStart("Descargar users.csv");
            downloadAllUsersFile(usersPage, wait, downloadStartTimeout, downloadTimeout);
            metrics.recordStepEnd(true);

            List<String[]> allUsers = csvArtifactService.readOriginalUsers();
            metrics.recordCount("users.csv filas", CsvUtils.countDataRows(allUsers));

            metrics.recordStepStart("Filtrar y guardar filtered_users.csv");
            List<String[]> nonAdminUsers = filterAndSaveNonAdminUsers(allUsers);
            metrics.recordStepEnd(true);
            metrics.recordCount("filtered_users.csv filas", CsvUtils.countDataRows(nonAdminUsers));

            metrics.recordStepStart("Filtrar Administrador en la web");
            applyAdminFilterOnWebPage(usersPage, wait);
            metrics.recordStepEnd(true);

            metrics.recordStepStart("Exportar users_administrador.csv");
            List<String[]> adminUsers = exportAdminUsersFile(usersPage, wait, downloadStartTimeout, downloadTimeout);
            metrics.recordStepEnd(true);
            metrics.recordCount("users_administrador.csv filas", CsvUtils.countDataRows(adminUsers));

            metrics.recordStepStart("Generar consolidated_users.csv");
            List<String[]> consolidatedUsers = generateConsolidatedFile(nonAdminUsers, adminUsers);
            metrics.recordStepEnd(true);
            metrics.recordCount("consolidated_users.csv filas", CsvUtils.countDataRows(consolidatedUsers));

            metrics.recordStepStart("Validar consolidado vs original");
            validateConsolidatedMatchesOriginalData(allUsers, consolidatedUsers);
            metrics.recordStepEnd(true);

            metrics.recordStepStart("Logout y validacion pantalla Login");
            logoutAndConfirmLoginPage(loginPage, usersPage, wait);
            metrics.recordStepEnd(true);

            logger.info("Ejecucion finalizada correctamente");
            success = true;
        } catch (Exception exception) {
            metrics.failCurrentStep(exception.getMessage());
            logger.error("Fallo en la ejecucion: " + exception.getMessage());
            if (driver != null) {
                screenshotEvidenceService.capture(driver);
            }
            throw exception;
        } finally {
            metrics.recordBotEnd(success);
            String executionSummary = metrics.summary();
            logger.info(executionSummary);
            try {
                metrics.saveToFile(config.metricsFile());
            } catch (IOException ioException) {
                logger.error("No se pudo guardar metrics.txt: " + ioException.getMessage());
            }
            if (driver != null) {
                driver.quit();
            }
        }
    }

    private void openApplicationInBrowser(LoginPage loginPage) {
        logger.info("Abriendo la aplicacion web");
        loginPage.open(config.baseUrl());
    }

    private void loginAndConfirmUsersPageLoaded(LoginPage loginPage, UsersPage usersPage, WebDriverWait wait) {
        logger.info("Iniciando sesion y verificando pantalla de usuarios");
        loginPage.login(config.username(), config.password());
        wait.until(d -> usersPage.isDisplayed());
    }

    private void downloadAllUsersFile(
            UsersPage usersPage,
            WebDriverWait wait,
            Duration downloadStartTimeout,
            Duration downloadTimeout
    ) throws IOException {
        logger.info("Descargando archivo users.csv y verificando existencia");
        int downloadAttempts = downloadService.downloadWithRetry(
                config.usersCsv(),
                downloadStartTimeout,
                downloadTimeout,
                config.downloadRetries(),
                usersPage::clickDownloadCsv
        );
        metrics.recordCount("users.csv reintentos de descarga", downloadAttempts);
        wait.until(d -> config.usersCsv().toFile().exists());
    }

    private List<String[]> filterAndSaveNonAdminUsers(List<String[]> allUsers) throws IOException {
        logger.info("Filtrando usuarios sin rol Administrador y guardando filtered_users.csv");
        return csvArtifactService.createFilteredUsers(allUsers);
    }

    private void applyAdminFilterOnWebPage(UsersPage usersPage, WebDriverWait wait) {
        logger.info("Aplicando filtro de rol Administrador en la pagina web y verificando 3 filas");
        usersPage.filterByRole("Administrador");
        wait.until(d -> usersPage.visibleUserRows() == 3);
    }

    private List<String[]> exportAdminUsersFile(
            UsersPage usersPage,
            WebDriverWait wait,
            Duration downloadStartTimeout,
            Duration downloadTimeout
    ) throws IOException {
        logger.info("Exportando users_administrador.csv y verificando 3 filas");
        int downloadAttempts = downloadService.downloadWithRetry(
                config.adminUsersCsv(),
                downloadStartTimeout,
                downloadTimeout,
                config.downloadRetries(),
                usersPage::clickExportFilteredCsv
        );
        metrics.recordCount("users_administrador.csv reintentos de descarga", downloadAttempts);
        wait.until(d -> config.adminUsersCsv().toFile().exists());
        return csvArtifactService.readAdminUsersExport();
    }

    private List<String[]> generateConsolidatedFile(List<String[]> nonAdminUsers, List<String[]> adminUsers) throws IOException {
        logger.info("Generando archivo consolidado de todos los usuarios");
        return csvArtifactService.createConsolidatedUsers(nonAdminUsers, adminUsers);
    }

    private void validateConsolidatedMatchesOriginalData(List<String[]> allUsers, List<String[]> consolidatedUsers) {
        logger.info("Validando que el consolidado coincida con users.csv original");
        csvArtifactService.validateConsolidatedMatchesOriginal(allUsers, consolidatedUsers);
    }

    private void logoutAndConfirmLoginPage(LoginPage loginPage, UsersPage usersPage, WebDriverWait wait) {
        logger.info("Cerrando sesion y verificando pantalla de login");
        usersPage.logout();
        wait.until(d -> loginPage.isDisplayed());
        logger.info("Sesion cerrada correctamente");
    }
}




