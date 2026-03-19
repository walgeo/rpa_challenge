package com.guatemala.challenge.workflow.ui;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

public class LoginPage {
    private static final By USERNAME_BY_ID = By.id("username");
    private static final By USERNAME_BY_NAME = By.name("username");
    private static final By USERNAME_FALLBACK = By.cssSelector("input[type='text']");

    private static final By PASSWORD_BY_ID = By.id("password");
    private static final By PASSWORD_BY_NAME = By.name("password");
    private static final By PASSWORD_FALLBACK = By.cssSelector("input[type='password']");

    private static final By LOGIN_BUTTON_TEXT = By.xpath("//button[contains(normalize-space(.),'Login')]");
    private static final By LOGIN_BUTTON_SUBMIT = By.cssSelector("button[type='submit']");

    private final WebDriver driver;
    private final UiWaits ui;

    public LoginPage(WebDriver driver, UiWaits ui) {
        this.driver = driver;
        this.ui = ui;
    }

    public void open(String baseUrl) {
        driver.get(baseUrl);
    }

    public void login(String usernameValue, String passwordValue) {
        WebElement username = ui.visible(USERNAME_BY_ID, USERNAME_BY_NAME, USERNAME_FALLBACK);
        WebElement password = ui.visible(PASSWORD_BY_ID, PASSWORD_BY_NAME, PASSWORD_FALLBACK);
        WebElement loginButton = ui.visible(LOGIN_BUTTON_TEXT, LOGIN_BUTTON_SUBMIT);

        username.clear();
        username.sendKeys(usernameValue);
        password.clear();
        password.sendKeys(passwordValue);
        loginButton.click();
    }

    public boolean isDisplayed() {
        return ui.anyPresent(LOGIN_BUTTON_TEXT, LOGIN_BUTTON_SUBMIT)
                && ui.anyPresent(PASSWORD_FALLBACK, PASSWORD_BY_ID, PASSWORD_BY_NAME);
    }
}


