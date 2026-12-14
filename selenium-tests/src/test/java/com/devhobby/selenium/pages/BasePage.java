package com.devhobby.selenium.pages;

import com.devhobby.selenium.config.Config;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

public abstract class BasePage {

    protected final WebDriver driver;
    protected final String baseUrl;
    protected final WebDriverWait wait;

    protected BasePage(WebDriver driver, String baseUrl) {
        this.driver = driver;
        this.baseUrl = baseUrl;
        this.wait = new WebDriverWait(driver,
                Duration.ofSeconds(Config.getInt("timeout.seconds", 10)));
    }

    protected WebElement visible(By by) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(by));
    }

    protected void type(By by, String text) {
        WebElement element = visible(by);
        element.clear();
        if (text != null && !text.isEmpty()) {
            element.sendKeys(text);
        }
    }

    protected void click(By by) {
        wait.until(ExpectedConditions.elementToBeClickable(by)).click();
    }

    protected String text(By by) {
        return visible(by).getText().trim();
    }

    protected String value(By by) {
        return visible(by).getAttribute("value");
    }

    protected void selectByValue(By by, String value) {
        new Select(visible(by)).selectByValue(value);
    }

    protected void setChecked(By by, boolean checked) {
        WebElement element = visible(by);
        if (element.isSelected() != checked) {
            element.click();
        }
    }

    protected boolean isPresent(By by) {
        return !driver.findElements(by).isEmpty();
    }

    protected void waitUrlContains(String fragment) {
        wait.until(ExpectedConditions.urlContains(fragment));
    }

    protected void waitUrlToBe(String url) {
        wait.until(ExpectedConditions.urlToBe(url));
    }

    public String currentUrl() {
        return driver.getCurrentUrl();
    }
}
