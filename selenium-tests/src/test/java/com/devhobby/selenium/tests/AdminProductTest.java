package com.devhobby.selenium.tests;

import com.devhobby.selenium.config.Config;
import com.devhobby.selenium.core.BaseTest;
import com.devhobby.selenium.core.DbCleaner;
import com.devhobby.selenium.pages.AdminProductPage;
import com.devhobby.selenium.pages.LoginPage;
import org.openqa.selenium.By;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

public class AdminProductTest extends BaseTest {

    private static final String ADMIN = Config.get("admin.user", "admin");
    private static final String ADMIN_PASS = Config.get("admin.pass", "123456");
    private static final String NAME_151 = "N".repeat(151);
    private static final String DESC_501 = "D".repeat(501);

    @BeforeClass(alwaysRun = true)
    public void resetProducts() {
        DbCleaner.resetSeedProducts();
    }

    @AfterClass(alwaysRun = true)
    public void restoreProducts() {
        DbCleaner.resetSeedProducts();
    }

    @BeforeMethod(alwaysRun = true)
    public void loginAsAdmin() {
        new LoginPage(driver, baseUrl).open()
                .loginAndWait(ADMIN, ADMIN_PASS, "/admin/reports");
    }

    @Test(priority = 1, groups = {"smoke"}, description = "UI_PRD_001 - Tạo sản phẩm thành công")
    public void create_success() {
        AdminProductPage page = new AdminProductPage(driver, baseUrl).open();
        page.fill("UI Test HG Aerial", "BANDAI", "350000", "12",
                "Sản phẩm tạo bởi UI test", true).save();

        Assert.assertEquals(page.successMessage(), "Đã lưu sản phẩm: UI Test HG Aerial");
        String row = page.rowByName("UI Test HG Aerial").getText();
        Assert.assertTrue(row.contains("350.000đ"));
        Assert.assertTrue(row.contains("12"));
    }

    @Test(priority = 2, groups = {"regression"}, description = "UI_PRD_002 - Bỏ trống tên sản phẩm")
    public void create_blankName_showsError() {
        AdminProductPage page = new AdminProductPage(driver, baseUrl).open();
        page.fill("", "BANDAI", "100000", "1", "", true).save();

        Assert.assertEquals(page.errorMessage(),
                "Dữ liệu sản phẩm chưa hợp lệ, vui lòng kiểm tra lại.");
        Assert.assertEquals(page.formError(), "Vui lòng kiểm tra các trường báo lỗi.");
        Assert.assertEquals(page.fieldError("name"), "Tên sản phẩm không được để trống");
        Assert.assertTrue(page.currentUrl().contains("/admin/products/save"));
    }

    @Test(priority = 3, groups = {"regression"}, description = "UI_PRD_003 - Giá âm")
    public void create_negativePrice_showsError() {
        AdminProductPage page = new AdminProductPage(driver, baseUrl).open();
        page.fill("UI Test Price", "BANDAI", "-1000", "1", "", true).save();

        Assert.assertEquals(page.errorMessage(),
                "Dữ liệu sản phẩm chưa hợp lệ, vui lòng kiểm tra lại.");
        Assert.assertEquals(page.fieldError("price"), "Giá sản phẩm phải >= 0");
    }

    @Test(priority = 4, groups = {"regression"}, description = "UI_PRD_004 - Tồn kho âm")
    public void create_negativeStock_showsError() {
        AdminProductPage page = new AdminProductPage(driver, baseUrl).open();
        page.fill("UI Test Stock", "BANDAI", "100000", "-1", "", true).save();

        Assert.assertEquals(page.errorMessage(),
                "Dữ liệu sản phẩm chưa hợp lệ, vui lòng kiểm tra lại.");
        Assert.assertEquals(page.fieldError("stockQuantity"), "Tồn kho tối thiểu là 0");
    }

    @Test(priority = 5, groups = {"regression"}, description = "UI_PRD_005 - Chưa chọn loại")
    public void create_blankCategory_showsError() {
        AdminProductPage page = new AdminProductPage(driver, baseUrl).open();
        page.fill("UI Test Category", "", "100000", "1", "", true).save();

        Assert.assertEquals(page.errorMessage(),
                "Dữ liệu sản phẩm chưa hợp lệ, vui lòng kiểm tra lại.");
        Assert.assertEquals(page.fieldError("categoryId"), "Vui lòng chọn loại sản phẩm");
    }

    @Test(priority = 6, groups = {"regression"}, description = "UI_PRD_006 - Tên dài 151 ký tự")
    public void create_name151_showsError() {
        AdminProductPage page = new AdminProductPage(driver, baseUrl).open();
        page.fill(NAME_151, "BANDAI", "100000", "1", "", true).save();

        Assert.assertEquals(page.errorMessage(),
                "Dữ liệu sản phẩm chưa hợp lệ, vui lòng kiểm tra lại.");
        Assert.assertEquals(page.fieldError("name"), "Tên sản phẩm tối đa 150 ký tự");
    }

    @Test(priority = 7, groups = {"regression"}, description = "UI_PRD_007 - Mô tả dài 501 ký tự")
    public void create_description501_showsError() {
        AdminProductPage page = new AdminProductPage(driver, baseUrl).open();
        page.fill("UI Test Description", "BANDAI", "100000", "1", DESC_501, true).save();

        Assert.assertEquals(page.errorMessage(),
                "Dữ liệu sản phẩm chưa hợp lệ, vui lòng kiểm tra lại.");
        Assert.assertEquals(page.formError(), "Vui lòng kiểm tra các trường báo lỗi.");
        Assert.assertTrue(driver.findElements(
                By.xpath("//*[@id='description']/following-sibling::small")).isEmpty());
    }

    @Test(priority = 8, groups = {"regression"}, description = "UI_PRD_008 - Giá bằng 0")
    public void create_zeroPrice_success() {
        AdminProductPage page = new AdminProductPage(driver, baseUrl).open();
        page.fill("UI Test Free Kit", "TOOLS", "0", "1", "Kit giá 0", true).save();

        Assert.assertEquals(page.successMessage(), "Đã lưu sản phẩm: UI Test Free Kit");
        Assert.assertTrue(page.rowByName("UI Test Free Kit").getText().contains("0đ"));
    }

    @Test(priority = 9, groups = {"smoke"}, description = "UI_PRD_009 - Sửa tên và giá")
    public void update_nameAndPrice_success() {
        AdminProductPage page = new AdminProductPage(driver, baseUrl).open();
        page.edit(4);
        page.fill("HGIBO 1/144 Gundam Barbatos Lupus Custom", "BANDAI",
                "450000", "25", "High Grade Iron-Blooded Orphans bản cập nhật", true).save();

        Assert.assertEquals(page.successMessage(),
                "Đã lưu sản phẩm: HGIBO 1/144 Gundam Barbatos Lupus Custom");
        Assert.assertEquals(page.cell(4, 3), "HGIBO 1/144 Gundam Barbatos Lupus Custom");
        Assert.assertEquals(page.cell(4, 5), "450.000đ");
    }

    @Test(priority = 10, groups = {"regression"}, description = "UI_PRD_010 - Sửa tên rỗng")
    public void update_blankName_showsError() {
        AdminProductPage page = new AdminProductPage(driver, baseUrl).open();
        page.edit(4);
        page.fill("", "BANDAI", "420000", "25", "", true).save();

        Assert.assertEquals(page.errorMessage(),
                "Dữ liệu sản phẩm chưa hợp lệ, vui lòng kiểm tra lại.");
        Assert.assertEquals(page.fieldError("name"), "Tên sản phẩm không được để trống");
        Assert.assertTrue(page.hasRow(4));
    }

    @Test(priority = 11, groups = {"regression"}, description = "UI_PRD_011 - Đổi loại sản phẩm")
    public void update_category_success() {
        AdminProductPage page = new AdminProductPage(driver, baseUrl).open();
        page.edit(7);
        page.fill("MG 1/100 Strike Freedom Gundam", "TOKUSATSU",
                "1380000", "12", "Master Grade tỉ lệ 1/100 với hệ thống cánh Super DRAGOON.", true).save();

        Assert.assertEquals(page.successMessage(),
                "Đã lưu sản phẩm: MG 1/100 Strike Freedom Gundam");
        Assert.assertEquals(page.cell(7, 4), "Tokusatsu & Collectibles");
    }

    @Test(priority = 12, groups = {"regression"}, description = "UI_PRD_012 - Đưa tồn kho về 0")
    public void update_zeroStock_success() {
        AdminProductPage page = new AdminProductPage(driver, baseUrl).open();
        page.edit(5);
        page.fill("Tamiya Basic File Set & Nipper", "TOOLS", "550000", "0",
                "Bộ dụng cụ cắt và mài ba via hỗ trợ lắp ráp sạch sẽ.", true).save();

        Assert.assertEquals(page.successMessage(),
                "Đã lưu sản phẩm: Tamiya Basic File Set & Nipper");
        Assert.assertEquals(page.cell(5, 6), "0");
    }

    @Test(priority = 13, groups = {"smoke"}, description = "UI_PRD_013 - Xóa sản phẩm thành công")
    public void delete_success() {
        AdminProductPage page = new AdminProductPage(driver, baseUrl).open();
        page.delete(7);

        Assert.assertEquals(page.successMessage(), "Đã xóa sản phẩm #7");
        Assert.assertFalse(page.hasRow(7));
    }

    @Test(priority = 14, groups = {"regression"}, description = "UI_PRD_014 - Xóa sản phẩm đã có trong hóa đơn")
    public void delete_productInInvoice_showsError() {
        AdminProductPage page = new AdminProductPage(driver, baseUrl).open();
        page.delete(3);

        Assert.assertEquals(page.errorMessage(),
                "Không thể xóa sản phẩm đã xuất hiện trong hóa đơn.");
        Assert.assertTrue(page.hasRow(3));
    }
}
