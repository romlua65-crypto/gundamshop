package com.devhobby.selenium.core;

import com.devhobby.selenium.config.Config;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.testng.ITestContext;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

public abstract class BaseTest {

    protected WebDriver driver;
    protected String baseUrl;

    @BeforeMethod(alwaysRun = true)
    public void setUp(ITestContext context) {
        String browser = Config.get("browser", "chrome");
        boolean headless = Config.getBoolean("headless", true);
        baseUrl = Config.get("base.url", "http://localhost:8080");

        driver = DriverFactory.create(browser, headless);
        driver.manage().window().setSize(new Dimension(1440, 900));
        driver.get(baseUrl);
        context.setAttribute("driver", driver);
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown(ITestContext context, ITestResult result) {
        if (result.getStatus() == ITestResult.FAILURE && driver != null) {
            try {
                Path dir = Paths.get("target", "extent-report", "screenshots");
                Files.createDirectories(dir);
                String name = result.getMethod().getMethodName() + "_" + System.currentTimeMillis() + ".png";
                Path file = dir.resolve(name);
                Files.copy(((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE).toPath(),
                        file, StandardCopyOption.REPLACE_EXISTING);
                result.setAttribute("screenshot", "screenshots/" + name);
            } catch (Exception ignored) {
                // Không chặn teardown nếu chụp ảnh thất bại.
            }
        }
        context.removeAttribute("driver");
        if (driver != null) {
            driver.quit();
        }
    }
}
