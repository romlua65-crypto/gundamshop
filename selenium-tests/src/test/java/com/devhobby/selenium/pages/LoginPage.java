package com.devhobby.selenium.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class LoginPage extends BasePage {

    private static final By USERNAME = By.id("usernameOrEmail");
    private static final By PASSWORD = By.id("password");
    private static final By SUBMIT = By.xpath("//button[normalize-space()='Đăng nhập']");
    private static final By SUCCESS = By.cssSelector(".bg-emerald-50 span");
    private static final By ERROR = By.cssSelector(".bg-red-50 span");
    private static final By NAV_LOGIN = By.xpath("//header//a[contains(normalize-space(.),'Đăng nhập')]");

    public LoginPage(WebDriver driver, String baseUrl) {
        super(driver, baseUrl);
    }

    public LoginPage open() {
        driver.get(baseUrl + "/auth/login");
        visible(USERNAME);
        return this;
    }

    public LoginPage login(String usernameOrEmail, String password) {
        type(USERNAME, usernameOrEmail);
        type(PASSWORD, password);
        click(SUBMIT);
        return this;
    }

    public LoginPage loginAndWait(String usernameOrEmail, String password, String urlFragment) {
        login(usernameOrEmail, password);
        waitUrlContains(urlFragment);
        return this;
    }

    public String successMessage() {
        return text(SUCCESS);
    }

    public String errorMessage() {
        return text(ERROR);
    }

    public String fieldError(String fieldId) {
        return text(By.xpath("//*[@id='" + fieldId + "']/following-sibling::*[1][self::p]"));
    }

    public boolean navLoginVisible() {
        return isPresent(NAV_LOGIN);
    }
}
