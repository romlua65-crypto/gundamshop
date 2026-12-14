package com.devhobby.selenium.pages;

import com.devhobby.selenium.config.Config;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class CartPage extends BasePage {
    // cart.empty, cart.clear, cart.checkout, cart.total
    private static final By EMPTY_MSG    = By.xpath("//*[contains(normalize-space(),'Giỏ hàng của bạn hiện đang trống')]");
    private static final By BTN_CLEAR    = By.xpath("//button[contains(normalize-space(),'Xóa toàn bộ giỏ')] | //a[contains(normalize-space(),'Xóa toàn bộ giỏ')]");
    private static final By BTN_CHECKOUT = By.xpath("//button[contains(normalize-space(),'Tiến hành đặt mua')] | //a[contains(normalize-space(),'Tiến hành đặt mua')]");
    private static final By TOTAL        = By.xpath("//*[contains(normalize-space(),'Tổng tiền tạm tính')]");

    public CartPage(WebDriver driver) { super(driver); }

    public CartPage open() {
        open(Config.url("path.cart"));
        return this;
    }

    public boolean isEmpty()           { return isPresent(EMPTY_MSG); }
    public boolean checkoutAvailable() { return isPresent(BTN_CHECKOUT); }
    public boolean totalShown()        { return isPresent(TOTAL); }

    public CartPage clearCart() {
        click(BTN_CLEAR);
        return this;
    }

    public boolean waitUntilEmpty() {
        try {
            return wait.until(d -> !d.findElements(EMPTY_MSG).isEmpty());
        } catch (Exception e) {
            return false;
        }
    }
}
