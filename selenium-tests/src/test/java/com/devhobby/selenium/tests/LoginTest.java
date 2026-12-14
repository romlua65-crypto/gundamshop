package com.devhobby.selenium.tests;

import com.devhobby.selenium.config.Config;
import com.devhobby.selenium.core.BaseTest;
import com.devhobby.selenium.pages.LoginPage;
import org.openqa.selenium.By;
import org.testng.Assert;
import org.testng.annotations.Test;

public class LoginTest extends BaseTest {

    private static final String USER = Config.get("test.user", "customer1");
    private static final String PASS = Config.get("test.pass", "123456");
    private static final String ADMIN = Config.get("admin.user", "admin");
    private static final String ADMIN_PASS = Config.get("admin.pass", "123456");

    @Test(groups = {"smoke"}, description = "UI_AUTH_009 - Đăng nhập customer thành công")
    public void login_customer_redirectsHome() {
        LoginPage page = new LoginPage(driver, baseUrl).open();
        page.login(USER, PASS);

        Assert.assertEquals(page.successMessage(),
                "Xin chào Nguyễn Văn Builder (CUSTOMER)");
        Assert.assertEquals(page.currentUrl(), baseUrl + "/");
    }

    @Test(groups = {"regression"}, description = "UI_AUTH_010 - Đăng nhập admin")
    public void login_admin_redirectsReports() {
        LoginPage page = new LoginPage(driver, baseUrl).open();
        page.loginAndWait(ADMIN, ADMIN_PASS, "/admin/reports");

        Assert.assertTrue(page.currentUrl().contains("/admin/reports"));
        Assert.assertTrue(page.successMessage().contains("(ADMIN)"));
    }

    @Test(groups = {"regression"}, description = "UI_AUTH_011 - Sai mật khẩu")
    public void login_wrongPassword_showsError() {
        LoginPage page = new LoginPage(driver, baseUrl).open();
        page.login(USER, "sai_mat_khau");

        Assert.assertEquals(page.errorMessage(), "Mật khẩu không chính xác.");
        Assert.assertTrue(page.navLoginVisible());
        Assert.assertTrue(page.currentUrl().contains("/auth/login"));
    }

    @Test(groups = {"regression"}, description = "UI_AUTH_012 - Tài khoản bị khóa")
    public void login_lockedAccount_showsError() {
        LoginPage page = new LoginPage(driver, baseUrl).open();
        page.login("locked_user", "123456");

        Assert.assertEquals(page.errorMessage(),
                "Tài khoản đang bị khóa hoặc chưa kích hoạt.");
        Assert.assertTrue(page.navLoginVisible());
    }

    @Test(groups = {"regression"}, description = "UI_AUTH_013 - Tài khoản không tồn tại")
    public void login_unknownAccount_showsError() {
        LoginPage page = new LoginPage(driver, baseUrl).open();
        page.login("khong_ton_tai", "123456");

        Assert.assertEquals(page.errorMessage(),
                "Tên đăng nhập hoặc email không tồn tại.");
        Assert.assertTrue(page.currentUrl().contains("/auth/login"));
    }

    @Test(groups = {"regression"}, description = "UI_AUTH_014 - Bỏ trống username")
    public void login_blankUsername_showsRequiredError() {
        LoginPage page = new LoginPage(driver, baseUrl).open();
        page.login("", "123456");

        Assert.assertEquals(page.fieldError("usernameOrEmail"),
                "Vui lòng nhập tên đăng nhập hoặc email");
        Assert.assertTrue(page.currentUrl().contains("/auth/login"));
    }

    @Test(groups = {"regression"}, description = "UI_AUTH_015 - Bỏ trống password")
    public void login_blankPassword_showsRequiredError() {
        LoginPage page = new LoginPage(driver, baseUrl).open();
        page.login(USER, "");

        Assert.assertEquals(page.fieldError("password"), "Vui lòng nhập mật khẩu");
        Assert.assertTrue(page.currentUrl().contains("/auth/login"));
    }

    @Test(groups = {"regression"}, description = "UI_AUTH_016 - Quay lại trang bảo vệ sau đăng nhập")
    public void login_protectedPage_returnsAfterLogin() {
        driver.get(baseUrl + "/account/profile");
        Assert.assertTrue(driver.getCurrentUrl().contains("/auth/login"));

        LoginPage page = new LoginPage(driver, baseUrl).open();
        page.loginAndWait(USER, PASS, "/account/profile");

        Assert.assertTrue(page.currentUrl().contains("/account/profile"));
        Assert.assertEquals(driver.findElement(By.id("fullname")).getAttribute("value"),
                "Nguyễn Văn Builder");
    }
}
