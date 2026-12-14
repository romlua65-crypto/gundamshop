package com.devhobby.selenium.tests;

import com.devhobby.selenium.core.BaseTest;
import com.devhobby.selenium.core.DbCleaner;
import com.devhobby.selenium.pages.RegisterPage;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

public class RegisterTest extends BaseTest {

    private static final String PASSWORD = "Matkhau123";
    private static final String FULLNAME = "Nguyễn Văn UI";
    private static final String PHONE = "0912345678";

    @BeforeClass(alwaysRun = true)
    public void cleanTestAccounts() {
        DbCleaner.deleteAccountsLike("sv_ui%");
    }

    @AfterClass(alwaysRun = true)
    public void removeTestAccounts() {
        DbCleaner.deleteAccountsLike("sv_ui%");
    }

    @Test(groups = {"smoke"}, description = "UI_AUTH_001 - Đăng ký thành công")
    public void register_success_redirectsToLoginPage() {
        RegisterPage page = new RegisterPage(driver, baseUrl).open();
        page.fill("sv_ui01", PASSWORD, FULLNAME, "sv_ui01@fpt.edu.vn", PHONE).submit();

        Assert.assertEquals(page.successMessage(),
                "Đăng ký thành công! Bạn có thể đăng nhập ngay.");
        Assert.assertTrue(page.currentUrl().contains("/auth/login"));
    }

    @Test(groups = {"regression"}, description = "UI_AUTH_002 - Bỏ trống username")
    public void register_blankUsername_showsRequiredError() {
        RegisterPage page = new RegisterPage(driver, baseUrl).open();
        page.fill("", PASSWORD, FULLNAME, "sv_ui02@fpt.edu.vn", PHONE).submit();

        Assert.assertEquals(page.formError(), "Vui lòng kiểm tra lại các trường báo lỗi.");
        String error = page.fieldError("username");
        Assert.assertTrue(error.contains("Username không được để trống"));
        Assert.assertTrue(error.contains("Username từ 3 đến 50 ký tự"));
        Assert.assertTrue(page.currentUrl().contains("/auth/register"));
    }

    @Test(groups = {"regression"}, description = "UI_AUTH_003 - Bỏ trống password")
    public void register_blankPassword_showsRequiredError() {
        RegisterPage page = new RegisterPage(driver, baseUrl).open();
        page.fill("sv_ui03", "", FULLNAME, "sv_ui03@fpt.edu.vn", PHONE).submit();

        Assert.assertEquals(page.formError(), "Vui lòng kiểm tra lại các trường báo lỗi.");
        String error = page.fieldError("password");
        Assert.assertTrue(error.contains("Mật khẩu không được để trống"));
        Assert.assertTrue(error.contains("Mật khẩu tối thiểu 6 ký tự"));
        Assert.assertTrue(page.currentUrl().contains("/auth/register"));
    }

    @Test(groups = {"regression"}, description = "UI_AUTH_004 - Bỏ trống fullname")
    public void register_blankFullname_showsRequiredError() {
        RegisterPage page = new RegisterPage(driver, baseUrl).open();
        page.fill("sv_ui04", PASSWORD, "", "sv_ui04@fpt.edu.vn", PHONE).submit();

        Assert.assertEquals(page.formError(), "Vui lòng kiểm tra lại các trường báo lỗi.");
        Assert.assertEquals(page.fieldError("fullname"), "Họ tên không được để trống");
        Assert.assertTrue(page.currentUrl().contains("/auth/register"));
    }

    @Test(groups = {"regression"}, description = "UI_AUTH_005 - Bỏ trống email")
    public void register_blankEmail_showsRequiredError() {
        RegisterPage page = new RegisterPage(driver, baseUrl).open();
        page.fill("sv_ui05", PASSWORD, FULLNAME, "", PHONE).submit();

        Assert.assertEquals(page.formError(), "Vui lòng kiểm tra lại các trường báo lỗi.");
        Assert.assertEquals(page.fieldError("email"), "Email không được để trống");
        Assert.assertTrue(page.currentUrl().contains("/auth/register"));
    }

    @Test(groups = {"regression"}, description = "UI_AUTH_006 - Username đã tồn tại")
    public void register_duplicateUsername_showsServerError() {
        RegisterPage page = new RegisterPage(driver, baseUrl).open();
        page.fill("customer1", PASSWORD, FULLNAME, "sv_ui06@fpt.edu.vn", PHONE).submit();

        Assert.assertEquals(page.errorMessage(), "Username đã tồn tại.");
        Assert.assertTrue(page.currentUrl().contains("/auth/register"));
    }

    @Test(groups = {"regression"}, description = "UI_AUTH_007 - Email đã tồn tại")
    public void register_duplicateEmail_showsServerError() {
        RegisterPage page = new RegisterPage(driver, baseUrl).open();
        page.fill("sv_ui07", PASSWORD, FULLNAME, "customer1@devhobby.vn", PHONE).submit();

        Assert.assertEquals(page.errorMessage(), "Email đã được sử dụng.");
        Assert.assertTrue(page.currentUrl().contains("/auth/register"));
    }

    @Test(groups = {"regression"}, description = "UI_AUTH_008 - Phone vượt 20 ký tự")
    public void register_phone21_showsSizeError() {
        RegisterPage page = new RegisterPage(driver, baseUrl).open();
        page.fill("sv_ui08", PASSWORD, FULLNAME, "sv_ui08@fpt.edu.vn",
                "091234567890123456789").submit();

        Assert.assertEquals(page.formError(), "Vui lòng kiểm tra lại các trường báo lỗi.");
        Assert.assertEquals(page.fieldError("phone"), "Số điện thoại tối đa 20 ký tự");
        Assert.assertTrue(page.currentUrl().contains("/auth/register"));
    }
}
