package poly.edu.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import poly.edu.config.AppProperties;
import poly.edu.dto.CartItemDto;
import poly.edu.entity.Account;
import poly.edu.entity.Invoice;
import poly.edu.service.CartService;
import poly.edu.service.InvoiceService;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class OrderCheckoutControllerTest extends ControllerTestSupport {

    private CartService cartService;
    private InvoiceService invoiceService;
    private AppProperties appProperties;
    private MockMvc mockMvc;
    private CartItemDto item;

    @BeforeEach
    void setUp() {
        cartService = mock(CartService.class);
        invoiceService = mock(InvoiceService.class);
        appProperties = mock(AppProperties.class);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new OrderCheckoutController(cartService, invoiceService, appProperties))
                .build();
        item = new CartItemDto(3, "RG 1/144 Star Build Strike Gundam",
                "/images/rg-star-build-strike.webp", 890000.0, 1,
                1, "Lê Thanh Hải", LocalDate.now().plusDays(2), "09:00 - 11:00");
        when(cartService.getItems(session)).thenReturn(List.of(item));
        when(cartService.getTotalAmount(session)).thenReturn(890000.0);
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder form(
            String phone, String address, String note) {
        return post("/checkout").session(session)
                .param("receiverName", "Nguyễn Văn Builder")
                .param("receiverPhone", phone)
                .param("receiverEmail", "")
                .param("shippingAddress", address)
                .param("note", note)
                .param("voucherCode", "")
                .param("paymentMethod", "COD");
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_ORD_001 - Đặt hàng COD thành công")
    void checkout_cod_success() throws Exception {
        Invoice invoice = invoice(55, "NEW");
        when(invoiceService.createFromCart(any(Account.class), anyList(),
                anyString(), anyString(), eq(false))).thenReturn(invoice);

        var request = post("/checkout").session(session)
                .param("receiverName", "Nguyễn Văn Builder")
                .param("receiverPhone", "0912345678")
                .param("receiverEmail", "")
                .param("shippingAddress", "12 Nguyễn Huệ, Quy Nhơn")
                .param("note", "Giao giờ hành chính")
                .param("voucherCode", "")
                .param("paymentMethod", "COD");

        mockMvc.perform(request)
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders/55"))
                .andExpect(flash().attribute("successMsg",
                        "Đặt hàng thành công! Mã hóa đơn #55"));

        ArgumentCaptor<String> note = ArgumentCaptor.forClass(String.class);
        verify(invoiceService).createFromCart(eq(customer), anyList(),
                eq("12 Nguyễn Huệ, Quy Nhơn"), note.capture(), eq(false));
        assertEquals("Người nhận: Nguyễn Văn Builder | SĐT: 0912345678 | Ghi chú: Giao giờ hành chính",
                note.getValue());
        verify(cartService).clear(session);
    }

    @Test
    @DisplayName("TC_ORD_002 - Đặt hàng VIETQR kèm voucher")
    void checkout_vietqrWithVoucher_success() throws Exception {
        when(cartService.getTotalAmount(session)).thenReturn(1000000.0);
        Invoice invoice = invoice(56, "NEW");
        when(invoiceService.createFromCart(any(Account.class), anyList(),
                anyString(), anyString(), eq(true))).thenReturn(invoice);

        var request = post("/checkout").session(session)
                .param("receiverName", "Nguyễn Văn Builder")
                .param("receiverPhone", "0912345678")
                .param("receiverEmail", "")
                .param("shippingAddress", "12 Nguyễn Huệ, Quy Nhơn")
                .param("note", "")
                .param("voucherCode", "FLASH-RGHINU")
                .param("paymentMethod", "VIETQR_BIDV");

        mockMvc.perform(request)
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders/56"));

        ArgumentCaptor<String> note = ArgumentCaptor.forClass(String.class);
        verify(invoiceService).createFromCart(eq(customer), anyList(),
                anyString(), note.capture(), eq(true));
        assertEquals("Người nhận: Nguyễn Văn Builder | SĐT: 0912345678 | Voucher FLASH-RGHINU (-130000đ)",
                note.getValue());
    }

    @Test
    @DisplayName("TC_ORD_003 - Giỏ hàng trống")
    void checkout_emptyCart_redirectsCatalog() throws Exception {
        when(cartService.getItems(session)).thenReturn(List.of());

        var request = form("0912345678", "12 Nguyễn Huệ, Quy Nhơn", "");

        mockMvc.perform(request)
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/catalog"))
                .andExpect(flash().attribute("errorMsg", "Giỏ hàng đang trống."));

        verify(invoiceService, never()).createFromCart(any(), anyList(), anyString(), anyString(), anyBoolean());
    }

    @Test
    @DisplayName("TC_ORD_004 - Số điện thoại sai đầu số")
    void checkout_invalidPhone_showsFieldError() throws Exception {
        var request = form("0123456789", "12 Nguyễn Huệ, Quy Nhơn", "");

        MvcResult result = mockMvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attributeHasFieldErrors("checkoutForm", "receiverPhone"))
                .andReturn();

        assertEquals("Số điện thoại Việt Nam không hợp lệ (VD: 0912345678)",
                fieldError(result, "checkoutForm", "receiverPhone"));
        assertViewName(result, "booking/checkout");
        verify(invoiceService, never()).createFromCart(any(), anyList(), anyString(), anyString(), anyBoolean());
    }

    @Test
    @DisplayName("TC_ORD_005 - Địa chỉ chỉ chứa khoảng trắng")
    void checkout_blankAddress_showsFieldError() throws Exception {
        var request = form("0912345678", "   ", "");

        MvcResult result = mockMvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attributeHasFieldErrors("checkoutForm", "shippingAddress"))
                .andReturn();

        assertEquals("Địa chỉ nhận hàng không được để trống",
                fieldError(result, "checkoutForm", "shippingAddress"));
        verify(invoiceService, never()).createFromCart(any(), anyList(), anyString(), anyString(), anyBoolean());
    }

    @Test
    @DisplayName("TC_ORD_006 - Ghi chú 256 ký tự")
    void checkout_note256_showsSizeError() throws Exception {
        var request = form("0912345678", "12 Nguyễn Huệ, Quy Nhơn", "G".repeat(256));

        MvcResult result = mockMvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attributeHasFieldErrors("checkoutForm", "note"))
                .andReturn();

        assertEquals("Ghi chú tối đa 255 ký tự",
                fieldError(result, "checkoutForm", "note"));
        verify(invoiceService, never()).createFromCart(any(), anyList(), anyString(), anyString(), anyBoolean());
    }

    @Test
    @DisplayName("TC_ORD_007 - Sản phẩm không đủ tồn kho")
    void checkout_insufficientStock_showsError() throws Exception {
        when(invoiceService.createFromCart(any(Account.class), anyList(),
                anyString(), anyString(), eq(false)))
                .thenThrow(new IllegalArgumentException(
                        "Sản phẩm \"PG Unleashed RX-78-2 Gundam\" không đủ tồn kho."));

        var request = form("0912345678", "12 Nguyễn Huệ, Quy Nhơn", "");

        MvcResult result = mockMvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attribute("errorMsg",
                        "Sản phẩm \"PG Unleashed RX-78-2 Gundam\" không đủ tồn kho."))
                .andReturn();

        assertViewName(result, "booking/checkout");
        verify(cartService, never()).clear(session);
    }

    @Test
    @DisplayName("TC_ORD_008 - Ngày giao trong giỏ đã qua")
    void checkout_pastDeliveryDate_showsError() throws Exception {
        when(invoiceService.createFromCart(any(Account.class), anyList(),
                anyString(), anyString(), eq(false)))
                .thenThrow(new IllegalStateException("Ngày giao trong giỏ đã qua, vui lòng chọn lại."));

        var request = form("0912345678", "12 Nguyễn Huệ, Quy Nhơn", "");

        MvcResult result = mockMvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attribute("errorMsg",
                        "Ngày giao trong giỏ đã qua, vui lòng chọn lại."))
                .andReturn();

        assertViewName(result, "booking/checkout");
        verify(cartService, never()).clear(session);
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_ORD_009 - Chủ đơn hủy thành công")
    void cancelOrder_owner_success() throws Exception {
        mockMvc.perform(post("/orders/12/cancel").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/orders"))
                .andExpect(flash().attribute("successMsg",
                        "Đã hủy hóa đơn #12 và hoàn lại tồn kho."));
        verify(invoiceService).cancelInvoice(12L, customer);
    }

    @Test
    @DisplayName("TC_ORD_010 - Admin hủy đơn")
    void cancelOrder_admin_success() throws Exception {
        Account admin = account(1, "admin", "Quản trị DEV HOBBY",
                "admin@devhobby.vn", "0584477051", "ADMIN", true, "123456");
        session.setAttribute("CURRENT_ACCOUNT", admin);

        mockMvc.perform(post("/orders/12/cancel").session(session))
                .andExpect(flash().attribute("successMsg",
                        "Đã hủy hóa đơn #12 và hoàn lại tồn kho."));
        verify(invoiceService).cancelInvoice(12L, admin);
    }

    @Test
    @DisplayName("TC_ORD_011 - Không có quyền hủy")
    void cancelOrder_notOwner_showsPermissionError() throws Exception {
        doThrow(new SecurityException("Bạn không có quyền hủy hóa đơn này."))
                .when(invoiceService).cancelInvoice(12L, customer);

        mockMvc.perform(post("/orders/12/cancel").session(session))
                .andExpect(flash().attribute("errorMsg",
                        "Bạn không có quyền hủy hóa đơn này."));
    }

    @Test
    @DisplayName("TC_ORD_012 - Đơn DONE không hủy được")
    void cancelOrder_doneStatus_showsStateError() throws Exception {
        doThrow(new IllegalStateException("Không thể hủy hóa đơn ở trạng thái DONE"))
                .when(invoiceService).cancelInvoice(12L, customer);

        mockMvc.perform(post("/orders/12/cancel").session(session))
                .andExpect(flash().attribute("errorMsg",
                        "Không thể hủy hóa đơn ở trạng thái DONE"));
    }

    @Test
    @DisplayName("TC_ORD_013 - Đơn CANCELLED không hủy được")
    void cancelOrder_cancelledStatus_showsStateError() throws Exception {
        doThrow(new IllegalStateException("Không thể hủy hóa đơn ở trạng thái CANCELLED"))
                .when(invoiceService).cancelInvoice(12L, customer);

        mockMvc.perform(post("/orders/12/cancel").session(session))
                .andExpect(flash().attribute("errorMsg",
                        "Không thể hủy hóa đơn ở trạng thái CANCELLED"));
    }

    @Test
    @DisplayName("TC_ORD_014 - Hóa đơn không tồn tại")
    void cancelOrder_notFound_showsError() throws Exception {
        doThrow(new IllegalArgumentException("Không tìm thấy hóa đơn #999"))
                .when(invoiceService).cancelInvoice(999L, customer);

        mockMvc.perform(post("/orders/999/cancel").session(session))
                .andExpect(flash().attribute("errorMsg", "Không tìm thấy hóa đơn #999"));
    }

    @Test
    @DisplayName("TC_ORD_015 - Hủy id 0")
    void cancelOrder_idZero_success() throws Exception {
        mockMvc.perform(post("/orders/0/cancel").session(session))
                .andExpect(flash().attribute("successMsg",
                        "Đã hủy hóa đơn #0 và hoàn lại tồn kho."));
        verify(invoiceService).cancelInvoice(0L, customer);
    }

    @Test
    @DisplayName("TC_ORD_016 - Hủy id -1")
    void cancelOrder_negativeId_success() throws Exception {
        mockMvc.perform(post("/orders/-1/cancel").session(session))
                .andExpect(flash().attribute("successMsg",
                        "Đã hủy hóa đơn #-1 và hoàn lại tồn kho."));
        verify(invoiceService).cancelInvoice(-1L, customer);
    }
}
