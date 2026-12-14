package com.devhobby.selenium.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.List;

public class AdminProductPage extends BasePage {

    private static final By NAME = By.id("name");
    private static final By CATEGORY = By.id("categoryId");
    private static final By PRICE = By.id("price");
    private static final By STOCK = By.id("stockQuantity");
    private static final By DESCRIPTION = By.id("description");
    private static final By ACTIVE = By.id("prodActive");
    private static final By SAVE = By.xpath("//button[normalize-space()='Lưu sản phẩm']");
    private static final By SUCCESS = By.cssSelector(".bg-emerald-50 span");
    private static final By ERROR = By.cssSelector(".bg-red-50 span");
    private static final By FORM_ERROR = By.xpath("//form//div[contains(@class,'bg-red-50')]");
    private static final By ROWS = By.cssSelector("table tbody tr");

    public AdminProductPage(WebDriver driver, String baseUrl) {
        super(driver, baseUrl);
    }

    public AdminProductPage open() {
        driver.get(baseUrl + "/admin/products");
        visible(NAME);
        return this;
    }

    public AdminProductPage fill(String name, String categoryValue, String price,
                                  String stock, String description, boolean active) {
        type(NAME, name);
        selectByValue(CATEGORY, categoryValue);
        type(PRICE, price);
        type(STOCK, stock);
        type(DESCRIPTION, description);
        setChecked(ACTIVE, active);
        return this;
    }

    public void save() {
        click(SAVE);
    }

    public void edit(int id) {
        click(By.xpath("//table//tr[td[1][normalize-space()='" + id + "']]//a[normalize-space()='Sửa']"));
        waitUrlContains("editId=" + id);
        visible(NAME);
    }

    public void delete(int id) {
        click(By.xpath("//table//tr[td[1][normalize-space()='" + id + "']]//button[normalize-space()='Xóa']"));
    }

    public WebElement rowById(int id) {
        wait.until(driver -> !driver.findElements(rowXpath(id)).isEmpty());
        return driver.findElement(rowXpath(id));
    }

    public WebElement rowByName(String name) {
        wait.until(driver -> driver.findElements(ROWS).stream()
                .anyMatch(row -> row.getText().contains(name)));
        return driver.findElements(ROWS).stream()
                .filter(row -> row.getText().contains(name))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Không có dòng sản phẩm: " + name));
    }

    public String cell(int id, int column) {
        List<WebElement> cells = rowById(id).findElements(By.tagName("td"));
        return cells.get(column - 1).getText().trim();
    }

    public boolean hasRow(int id) {
        return !driver.findElements(rowXpath(id)).isEmpty();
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

    private By rowXpath(int id) {
        return By.xpath("//table//tr[td[1][normalize-space()='" + id + "']]");
    }
}
