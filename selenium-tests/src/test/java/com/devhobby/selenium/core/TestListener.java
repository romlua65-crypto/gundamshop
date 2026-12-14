package com.devhobby.selenium.core;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

public class TestListener implements ITestListener {

    private static ExtentReports extent;
    private static final Path REPORT_DIR = Paths.get("target", "extent-report");
    private static final Path SCREENSHOT_DIR = REPORT_DIR.resolve("screenshots");
    private static final ThreadLocal<ExtentTest> CURRENT = new ThreadLocal<>();

    @Override
    public void onStart(ITestContext context) {
        try {
            Files.createDirectories(SCREENSHOT_DIR);
            ExtentSparkReporter spark = new ExtentSparkReporter(REPORT_DIR.resolve("index.html").toString());
            spark.config().setDocumentTitle("GundamShop UI Test Report");
            spark.config().setReportName("Selenium UI – Đăng ký, Đăng nhập, CRUD sản phẩm");
            extent = new ExtentReports();
            extent.attachReporter(spark);
            extent.setSystemInfo("Application", "GundamShop – DEV HOBBY");
            extent.setSystemInfo("Base URL", System.getProperty("base.url", "http://localhost:8080"));
            extent.setSystemInfo("Browser", System.getProperty("browser", "chrome"));
        } catch (Exception e) {
            throw new IllegalStateException("Không tạo được Extent Report", e);
        }
    }

    @Override
    public void onTestStart(ITestResult result) {
        ExtentTest test = extent.createTest(
                result.getMethod().getMethodName(),
                result.getMethod().getDescription());
        CURRENT.set(test);
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        CURRENT.get().log(Status.PASS, "Test case đạt");
    }

    @Override
    public void onTestFailure(ITestResult result) {
        ExtentTest test = CURRENT.get();
        test.log(Status.FAIL, result.getThrowable());
        Object saved = result.getAttribute("screenshot");
        if (saved != null) {
            test.addScreenCaptureFromPath(saved.toString());
        } else {
            String path = capture(result);
            if (path != null) {
                test.addScreenCaptureFromPath(path);
            }
        }
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        CURRENT.get().log(Status.SKIP, "Test case bị bỏ qua");
    }

    @Override
    public void onFinish(ITestContext context) {
        if (extent != null) {
            extent.flush();
        }
    }

    private String capture(ITestResult result) {
        Object driverObject = result.getTestContext().getAttribute("driver");
        if (!(driverObject instanceof WebDriver driver)) {
            return null;
        }
        try {
            Files.createDirectories(SCREENSHOT_DIR);
            Path target = SCREENSHOT_DIR.resolve(
                    result.getMethod().getMethodName() + "_" + System.currentTimeMillis() + ".png");
            Path source = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE).toPath();
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            return "screenshots/" + target.getFileName();
        } catch (Exception e) {
            return null;
        }
    }
}
