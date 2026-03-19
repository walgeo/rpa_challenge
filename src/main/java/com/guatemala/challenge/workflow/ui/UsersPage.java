package com.guatemala.challenge.workflow.ui;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

public class UsersPage {
    private static final By DOWNLOAD_CSV_BUTTON = By.xpath("//button[contains(normalize-space(.),'Download CSV')]");
    private static final By DOWNLOAD_FALLBACK = By.xpath("//button[contains(normalize-space(.),'Download')]");
    private static final By EXPORT_FILTERED_BUTTON = By.xpath("//button[contains(normalize-space(.),'Export Filtered CSV')]");
    private static final By EXPORT_FALLBACK = By.xpath("//button[contains(normalize-space(.),'Export')]");
    private static final By USERS_HEADER = By.xpath("//h1[contains(normalize-space(.),'Users')]");
    private static final By ROLE_FILTER_BY_ID = By.id("roleFilter");
    private static final By ROLE_FILTER_BY_NAME = By.name("role");
    private static final By ROLE_FILTER_SELECT = By.cssSelector("select");
    private static final By TABLE_ROWS = By.cssSelector("table tbody tr");
    private static final By LOGOUT_BUTTON = By.xpath("//button[contains(normalize-space(.),'Logout')]");
    private static final By LOGOUT_FALLBACK = By.xpath("//*[contains(normalize-space(.),'Logout')]");

    private final UiWaits ui;

    public UsersPage(UiWaits ui) {
        this.ui = ui;
    }

    public boolean isDisplayed() {
        return ui.anyPresent(DOWNLOAD_CSV_BUTTON, USERS_HEADER);
    }

    public void clickDownloadCsv() {
        ui.visible(DOWNLOAD_CSV_BUTTON, DOWNLOAD_FALLBACK).click();
    }

    public void filterByRole(String role) {
        WebElement roleFilter = ui.visible(ROLE_FILTER_BY_ID, ROLE_FILTER_BY_NAME, ROLE_FILTER_SELECT);
        if ("select".equalsIgnoreCase(roleFilter.getTagName())) {
            new Select(roleFilter).selectByVisibleText(role);
            return;
        }

        roleFilter.click();
        ui.visible(By.xpath("//*[contains(normalize-space(.),'" + role + "')]" )).click();
    }

    public int visibleUserRows() {
        return ui.visibleCount(TABLE_ROWS);
    }

    public void clickExportFilteredCsv() {
        ui.visible(EXPORT_FILTERED_BUTTON, EXPORT_FALLBACK).click();
    }

    public void logout() {
        ui.visible(LOGOUT_BUTTON, LOGOUT_FALLBACK).click();
    }
}



