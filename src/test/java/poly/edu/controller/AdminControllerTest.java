package poly.edu.controller;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import poly.edu.config.AppProperties;
import poly.edu.entity.Account;
import poly.edu.entity.Category;
import poly.edu.entity.Invoice;
import poly.edu.entity.Product;
import poly.edu.service.*;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AdminControllerTest extends ControllerTestSupport {

    private CategoryService categoryService;
    private ProductService productService;
    private AccountService accountService;
    private InvoiceService invoiceService;
    private AppProperties appProperties;
    private StoreContentService contentService;
    private MockMvc mockMvc;

    private final Category bandai = category("BANDAI", "Bandai Gunpla & Model Kit");

    @BeforeEach
    void setUp() {
        categoryService = mock(CategoryService.class);
        productService = mock(ProductService.class);
        accountService = mock(AccountService.class);
        invoiceService = mock(InvoiceService.class);
        appProperties = mock(AppProperties.class);
        contentService = mock(StoreContentService.class);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new AdminController(categoryService, productService,
                        accountService, invoiceService, appProperties, contentService))
                .build();
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_PRD_001 - Tạo sản phẩm thành công")
    void saveProduct_create_success() throws Exception {
        when(categoryService.findById("BANDAI")).thenReturn(Optional.of(bandai));
        when(productService.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(post("/admin/products/save")
                        .param("sort", "id,desc").param("page", "0")
                        .param("name", "  HG RX-78-2 Gundam  ")
                        .param("categoryId", "BANDAI")
                        .param("price", "450000")
                        .param("stockQuantity", "10")
                        .param("description", "Mô hình HG 1/144")
                        .param("active", "true")
                        .param("image", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/products?sort=id,desc&page=0"))
                .andExpect(flash().attribute("successMsg",
                        "Đã lưu sản phẩm: HG RX-78-2 Gundam"));

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productService).save(captor.capture());
        assertEquals("HG RX-78-2 Gundam", captor.getValue().getName());
        assertEquals("/images/logo.png", captor.getValue().getImage());
        assertTrue(captor.getValue().getActive());
        assertEquals("BANDAI", captor.getValue().getCategory().getId());
    }

    @Test
    @DisplayName("TC_PRD_002 - Cập nhật sản phẩm và ảnh")
    void saveProduct_updateWithImage_success() throws Exception {
        Product existing = product(5, "RG 1/144 Strike Freedom", 990000, 5,
                "/images/old.png", bandai);
        when(categoryService.findById("BANDAI")).thenReturn(Optional.of(bandai));
        when(productService.findById(5)).thenReturn(Optional.of(existing));
        when(productService.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(post("/admin/products/save")
                        .param("id", "5")
                        .param("sort", "id,desc").param("page", "0")
                        .param("name", "RG 1/144 Strike Freedom")
                        .param("categoryId", "BANDAI")
                        .param("price", "990000")
                        .param("stockQuantity", "5")
                        .param("description", "Bản cập nhật")
                        .param("active", "false")
                        .param("image", "/images/custom.png"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/products?sort=id,desc&page=0"));

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productService).save(captor.capture());
        assertEquals(5, captor.getValue().getId());
        assertEquals("/images/custom.png", captor.getValue().getImage());
        assertFalse(captor.getValue().getActive());
        assertEquals(990000.0, captor.getValue().getPrice());
    }

    @Test
    @DisplayName("TC_PRD_003 - Tên sản phẩm chỉ chứa khoảng trắng")
    void saveProduct_blankName_showsValidationError() throws Exception {
        when(productService.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        MvcResult result = mockMvc.perform(post("/admin/products/save")
                        .param("name", "   ")
                        .param("categoryId", "BANDAI")
                        .param("price", "100000")
                        .param("stockQuantity", "1")
                        .param("active", "true"))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attribute("errorMsg",
                        "Dữ liệu sản phẩm chưa hợp lệ, vui lòng kiểm tra lại."))
                .andReturn();

        assertEquals("Tên sản phẩm không được để trống",
                fieldError(result, "productForm", "name"));
        assertViewName(result, "admin/products");
        verify(productService, never()).save(any());
    }

    @Test
    @DisplayName("TC_PRD_004 - Tên sản phẩm 151 ký tự")
    void saveProduct_name151_showsSizeError() throws Exception {
        when(productService.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        MvcResult result = mockMvc.perform(post("/admin/products/save")
                        .param("name", "N".repeat(151))
                        .param("categoryId", "BANDAI")
                        .param("price", "100000")
                        .param("stockQuantity", "1")
                        .param("active", "true"))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andReturn();

        assertEquals("Tên sản phẩm tối đa 150 ký tự",
                fieldError(result, "productForm", "name"));
        verify(productService, never()).save(any());
    }

    @Test
    @DisplayName("TC_PRD_005 - Giá âm")
    void saveProduct_negativePrice_showsPositiveError() throws Exception {
        when(productService.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        MvcResult result = mockMvc.perform(post("/admin/products/save")
                        .param("name", "HG Gundam")
                        .param("categoryId", "BANDAI")
                        .param("price", "-1000")
                        .param("stockQuantity", "1")
                        .param("active", "true"))
                .andExpect(status().isOk())
                .andReturn();

        assertEquals("Giá sản phẩm phải >= 0",
                fieldError(result, "productForm", "price"));
        verify(productService, never()).save(any());
    }

    @Test
    @DisplayName("TC_PRD_006 - Tồn kho âm")
    void saveProduct_negativeStock_showsMinError() throws Exception {
        when(productService.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        MvcResult result = mockMvc.perform(post("/admin/products/save")
                        .param("name", "HG Gundam")
                        .param("categoryId", "BANDAI")
                        .param("price", "100000")
                        .param("stockQuantity", "-1")
                        .param("active", "true"))
                .andExpect(status().isOk())
                .andReturn();

        assertEquals("Tồn kho tối thiểu là 0",
                fieldError(result, "productForm", "stockQuantity"));
        verify(productService, never()).save(any());
    }

    @Test
    @DisplayName("TC_PRD_007 - Loại sản phẩm không tồn tại")
    void saveProduct_unknownCategory_throwsNotFound() {
        when(categoryService.findById("KHONGCO")).thenReturn(Optional.empty());

        assertThrows(ServletException.class, () -> mockMvc.perform(post("/admin/products/save")
                .param("name", "HG Gundam")
                .param("categoryId", "KHONGCO")
                .param("price", "100000")
                .param("stockQuantity", "1")
                .param("active", "true")));
        verify(productService, never()).save(any());
    }

    @Test
    @DisplayName("TC_PRD_008 - Chưa chọn loại sản phẩm")
    void saveProduct_blankCategory_showsRequiredError() throws Exception {
        when(productService.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        MvcResult result = mockMvc.perform(post("/admin/products/save")
                        .param("name", "HG Gundam")
                        .param("categoryId", "")
                        .param("price", "100000")
                        .param("stockQuantity", "1")
                        .param("active", "true"))
                .andExpect(status().isOk())
                .andReturn();

        assertEquals("Vui lòng chọn loại sản phẩm",
                fieldError(result, "productForm", "categoryId"));
        verify(productService, never()).save(any());
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_PRD_009 - Xóa sản phẩm thành công")
    void deleteProduct_success() throws Exception {
        mockMvc.perform(post("/admin/products/delete/7"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/products"))
                .andExpect(flash().attribute("successMsg", "Đã xóa sản phẩm #7"));
        verify(productService).deleteById(7);
    }

    @Test
    @DisplayName("TC_PRD_010 - Xóa sản phẩm đã có trong hóa đơn")
    void deleteProduct_fkViolation_showsFkError() throws Exception {
        doThrow(new DataIntegrityViolationException("FK"))
                .when(productService).deleteById(3);

        mockMvc.perform(post("/admin/products/delete/3"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/products"))
                .andExpect(flash().attribute("errorMsg",
                        "Không thể xóa sản phẩm đã xuất hiện trong hóa đơn."));
    }

    @Test
    @DisplayName("TC_PRD_011 - Lỗi bất ngờ khi xóa")
    void deleteProduct_runtimeError_showsCatchAllError() throws Exception {
        doThrow(new RuntimeException("DB down"))
                .when(productService).deleteById(4);

        mockMvc.perform(post("/admin/products/delete/4"))
                .andExpect(flash().attribute("errorMsg",
                        "Không thể xóa sản phẩm đã xuất hiện trong hóa đơn."));
    }

    @Test
    @DisplayName("TC_PRD_012 - Xóa id 0")
    void deleteProduct_idZero_success() throws Exception {
        mockMvc.perform(post("/admin/products/delete/0"))
                .andExpect(flash().attribute("successMsg", "Đã xóa sản phẩm #0"));
        verify(productService).deleteById(0);
    }

    @Test
    @DisplayName("TC_PRD_013 - Xóa id -1")
    void deleteProduct_negativeId_success() throws Exception {
        mockMvc.perform(post("/admin/products/delete/-1"))
                .andExpect(flash().attribute("successMsg", "Đã xóa sản phẩm #-1"));
        verify(productService).deleteById(-1);
    }

    @Test
    @DisplayName("TC_PRD_014 - Xóa id lớn nhất")
    void deleteProduct_maxId_success() throws Exception {
        mockMvc.perform(post("/admin/products/delete/2147483647"))
                .andExpect(flash().attribute("successMsg",
                        "Đã xóa sản phẩm #2147483647"));
        verify(productService).deleteById(2147483647);
    }

    @Test
    @DisplayName("TC_PRD_015 - Id không phải số")
    void deleteProduct_nonNumericId_badRequest() throws Exception {
        mockMvc.perform(post("/admin/products/delete/abc"))
                .andExpect(status().isBadRequest());
        verify(productService, never()).deleteById(anyInt());
    }

    @Test
    @DisplayName("TC_PRD_016 - Id có số 0 phía trước")
    void deleteProduct_leadingZeros_success() throws Exception {
        mockMvc.perform(post("/admin/products/delete/007"))
                .andExpect(flash().attribute("successMsg", "Đã xóa sản phẩm #7"));
        verify(productService).deleteById(7);
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_ADM_001 - Cập nhật vai trò STAFF")
    void accountUpdate_staffRole_success() throws Exception {
        Account staff = account(3, "staff1", "Nhân viên", "staff1@devhobby.vn",
                "0912345678", "CUSTOMER", true, "123456");
        when(accountService.findById(3)).thenReturn(Optional.of(staff));
        when(accountService.save(any(Account.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(post("/admin/accounts/3/update")
                        .param("role", "STAFF").param("active", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/accounts"))
                .andExpect(flash().attribute("successMsg",
                        "Đã cập nhật tài khoản staff1"));

        assertEquals("STAFF", staff.getRole());
        assertTrue(staff.getActive());
    }

    @Test
    @DisplayName("TC_ADM_002 - Role admin chữ thường")
    void accountUpdate_lowercaseAdmin_normalizes() throws Exception {
        Account staff = account(3, "staff1", "Nhân viên", "staff1@devhobby.vn",
                "0912345678", "CUSTOMER", true, "123456");
        when(accountService.findById(3)).thenReturn(Optional.of(staff));

        mockMvc.perform(post("/admin/accounts/3/update")
                        .param("role", "admin").param("active", "true"))
                .andExpect(flash().attribute("successMsg",
                        "Đã cập nhật tài khoản staff1"));
        assertEquals("ADMIN", staff.getRole());
    }

    @Test
    @DisplayName("TC_ADM_003 - Role CUSTOMER")
    void accountUpdate_customerRole_success() throws Exception {
        Account user = account(4, "customer2", "Khách", "customer2@devhobby.vn",
                "0912345678", "CUSTOMER", true, "123456");
        when(accountService.findById(4)).thenReturn(Optional.of(user));

        mockMvc.perform(post("/admin/accounts/4/update")
                        .param("role", "CUSTOMER").param("active", "true"))
                .andExpect(flash().attribute("successMsg",
                        "Đã cập nhật tài khoản customer2"));
        assertEquals("CUSTOMER", user.getRole());
    }

    @Test
    @DisplayName("TC_ADM_004 - Role không hợp lệ quy về CUSTOMER")
    void accountUpdate_invalidRole_fallsBackCustomer() throws Exception {
        Account user = account(5, "user5", "Khách", "user5@devhobby.vn",
                "0912345678", "CUSTOMER", true, "123456");
        when(accountService.findById(5)).thenReturn(Optional.of(user));

        mockMvc.perform(post("/admin/accounts/5/update")
                        .param("role", "SUPERUSER").param("active", "true"))
                .andExpect(flash().attribute("successMsg",
                        "Đã cập nhật tài khoản user5"));
        assertEquals("CUSTOMER", user.getRole());
    }

    @Test
    @DisplayName("TC_ADM_005 - Khóa tài khoản")
    void accountUpdate_deactivate_success() throws Exception {
        Account staff = account(3, "staff1", "Nhân viên", "staff1@devhobby.vn",
                "0912345678", "STAFF", true, "123456");
        when(accountService.findById(3)).thenReturn(Optional.of(staff));

        mockMvc.perform(post("/admin/accounts/3/update")
                        .param("role", "STAFF").param("active", "false"))
                .andExpect(flash().attribute("successMsg",
                        "Đã cập nhật tài khoản staff1"));
        assertFalse(staff.getActive());
    }

    @Test
    @DisplayName("TC_ADM_006 - Thiếu role")
    void accountUpdate_missingRole_badRequest() throws Exception {
        mockMvc.perform(post("/admin/accounts/3/update").param("active", "true"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(accountService);
    }

    @Test
    @DisplayName("TC_ADM_007 - Tài khoản không tồn tại")
    void accountUpdate_notFound_throws() {
        when(accountService.findById(999)).thenReturn(Optional.empty());

        assertThrows(ServletException.class, () -> mockMvc.perform(post("/admin/accounts/999/update")
                .param("role", "CUSTOMER").param("active", "true")));
        verify(accountService, never()).save(any());
    }

    @Test
    @DisplayName("TC_ADM_008 - Id tài khoản có số 0 phía trước")
    void accountUpdate_leadingZeros_success() throws Exception {
        Account staff = account(3, "staff1", "Nhân viên", "staff1@devhobby.vn",
                "0912345678", "CUSTOMER", true, "123456");
        when(accountService.findById(3)).thenReturn(Optional.of(staff));

        mockMvc.perform(post("/admin/accounts/003/update")
                        .param("role", "STAFF").param("active", "true"))
                .andExpect(flash().attribute("successMsg",
                        "Đã cập nhật tài khoản staff1"));
        verify(accountService).findById(3);
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_ADM_009 - Xác nhận hóa đơn")
    void invoiceStatus_confirm_success() throws Exception {
        Invoice invoice = invoice(1, "NEW");
        when(invoiceService.findById(1L)).thenReturn(Optional.of(invoice));

        mockMvc.perform(post("/admin/invoices/1/status").param("status", "confirmed"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/invoices"))
                .andExpect(flash().attribute("successMsg",
                        "Đã cập nhật trạng thái hóa đơn #1 -> CONFIRMED"));
        assertEquals("CONFIRMED", invoice.getStatus());
    }

    @Test
    @DisplayName("TC_ADM_010 - Chuẩn hóa trạng thái DONE")
    void invoiceStatus_doneWithSpaces_normalizes() throws Exception {
        Invoice invoice = invoice(2, "CONFIRMED");
        when(invoiceService.findById(2L)).thenReturn(Optional.of(invoice));

        mockMvc.perform(post("/admin/invoices/2/status").param("status", "  done  "))
                .andExpect(flash().attribute("successMsg",
                        "Đã cập nhật trạng thái hóa đơn #2 -> DONE"));
        assertEquals("DONE", invoice.getStatus());
    }

    @Test
    @DisplayName("TC_ADM_011 - Hủy hóa đơn")
    void invoiceStatus_cancel_success() throws Exception {
        Invoice invoice = invoice(3, "NEW");
        when(invoiceService.findById(3L)).thenReturn(Optional.of(invoice));

        mockMvc.perform(post("/admin/invoices/3/status").param("status", "cancelled"))
                .andExpect(flash().attribute("successMsg",
                        "Đã cập nhật trạng thái hóa đơn #3 -> CANCELLED"));
        assertEquals("CANCELLED", invoice.getStatus());
    }

    @Test
    @DisplayName("TC_ADM_012 - Trạng thái ngoài danh sách vẫn được lưu")
    void invoiceStatus_unknownValue_stored() throws Exception {
        Invoice invoice = invoice(4, "NEW");
        when(invoiceService.findById(4L)).thenReturn(Optional.of(invoice));

        mockMvc.perform(post("/admin/invoices/4/status").param("status", "FOO"))
                .andExpect(flash().attribute("successMsg",
                        "Đã cập nhật trạng thái hóa đơn #4 -> FOO"));
        assertEquals("FOO", invoice.getStatus());
    }

    @Test
    @DisplayName("TC_ADM_013 - Thiếu status")
    void invoiceStatus_missingStatus_badRequest() throws Exception {
        mockMvc.perform(post("/admin/invoices/1/status"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(invoiceService);
    }

    @Test
    @DisplayName("TC_ADM_014 - Hóa đơn không tồn tại")
    void invoiceStatus_notFound_throws() {
        when(invoiceService.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ServletException.class, () -> mockMvc.perform(
                post("/admin/invoices/999/status").param("status", "CONFIRMED")));
        verify(invoiceService, never()).save(any());
    }

    @Test
    @DisplayName("TC_ADM_015 - Id hóa đơn 0")
    void invoiceStatus_idZero_success() throws Exception {
        Invoice invoice = invoice(0, "NEW");
        when(invoiceService.findById(0L)).thenReturn(Optional.of(invoice));

        mockMvc.perform(post("/admin/invoices/0/status").param("status", "CONFIRMED"))
                .andExpect(flash().attribute("successMsg",
                        "Đã cập nhật trạng thái hóa đơn #0 -> CONFIRMED"));
    }

    @Test
    @DisplayName("TC_ADM_016 - Id hóa đơn -1")
    void invoiceStatus_negativeId_success() throws Exception {
        Invoice invoice = invoice(-1, "NEW");
        when(invoiceService.findById(-1L)).thenReturn(Optional.of(invoice));

        mockMvc.perform(post("/admin/invoices/-1/status").param("status", "CONFIRMED"))
                .andExpect(flash().attribute("successMsg",
                        "Đã cập nhật trạng thái hóa đơn #-1 -> CONFIRMED"));
    }
}
