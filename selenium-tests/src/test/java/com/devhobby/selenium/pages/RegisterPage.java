package com.devhobby.selenium.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class RegisterPage extends BasePage {

    private static final By USERNAME = By.id("username");
    private static final By PASSWORD = By.id("password");
    private static final By FULLNAME = By.id("fullname");
    private static final By EMAIL = By.id("email");
    private static final By PHONE = By.id("phone");
    private static final By SUBMIT = By.xpath("//button[normalize-space()='Đăng ký']");
    private static final By SUCCESS = By.cssSelector(".bg-emerald-50 span");
    private static final By ERROR = By.cssSelector(".bg-red-50 span");
    private static final By FORM_ERROR = By.xpath("//form//div[contains(@class,'bg-red-50')]");

    public RegisterPage(WebDriver driver, String baseUrl) {
        super(driver, baseUrl);
    }

    public RegisterPage open() {
        driver.get(baseUrl + "/auth/register");
        visible(USERNAME);
        return this;
    }

    public RegisterPage fill(String username, String password, String fullname,
                             String email, String phone) {
        type(USERNAME, username);
        type(PASSWORD, password);
        type(FULLNAME, fullname);
        type(EMAIL, email);
        type(PHONE, phone);
        return this;
    }

    public void submit() {
        click(SUBMIT);
    }

    public String successMessage() {
        return text(SUCCESS);
    }

    public String errorMessage() {
        return text(ERROR);
    }

    public String formError() {
        return text(FORM_ERROR);
    }

    public String fieldError(String fieldId) {
        return text(By.xpath("//*[@id='" + fieldId + "']/following-sibling::small"));
    }
}
