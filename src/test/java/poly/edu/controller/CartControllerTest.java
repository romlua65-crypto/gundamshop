package poly.edu.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import poly.edu.dto.CartItemDto;
import poly.edu.entity.Product;
import poly.edu.entity.Staff;
import poly.edu.repository.ProductRepository;
import poly.edu.repository.StaffRepository;
import poly.edu.service.CartService;
import poly.edu.service.StaffService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CartControllerTest extends ControllerTestSupport {

    private ProductRepository productRepository;
    private StaffRepository staffRepository;
    private CartService cartService;
    private MockMvc mockMvc;

    private final Staff staff1 = staff(1, "Lê Thanh Hải");

    @BeforeEach
    void setUp() {
        productRepository = mock(ProductRepository.class);
        staffRepository = mock(StaffRepository.class);
        cartService = new CartService(productRepository, staffRepository);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new CartController(cartService, mock(StaffService.class)))
                .build();
        session.setAttribute(CartService.CART_SESSION_KEY, new ArrayList<CartItemDto>());
        when(staffRepository.findByActiveTrue()).thenReturn(List.of(staff1));
        when(staffRepository.findById(1)).thenReturn(Optional.of(staff1));
    }

    private Product product3() {
        return product(3, "RG 1/144 Star Build Strike Gundam", 890000, 20,
                "/images/rg-star-build-strike.webp", null);
    }

    private CartItemDto existingItem() {
        return new CartItemDto(3, "RG 1/144 Star Build Strike Gundam",
                "/images/rg-star-build-strike.webp", 890000.0, 1, 1, "Lê Thanh Hải",
                LocalDate.now().plusDays(2), "09:00 - 11:00");
    }

    @SuppressWarnings("unchecked")
    private List<CartItemDto> cart() {
        return (List<CartItemDto>) session.getAttribute(CartService.CART_SESSION_KEY);
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_CART_001 - Thêm sản phẩm mới")
    void add_newProduct_storesItem() throws Exception {
        when(productRepository.findById(3)).thenReturn(Optional.of(product3()));

        mockMvc.perform(post("/cart/add").session(session)
                        .param("productId", "3").param("quantity", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart"))
                .andExpect(flash().attribute("successMsg", "Đã thêm sản phẩm vào giỏ hàng."));

        assertEquals(1, cart().size());
        CartItemDto item = cart().get(0);
        assertEquals(3, item.getProductId());
        assertEquals(2, item.getQuantity());
        assertEquals(890000.0, item.getPrice());
        assertEquals(1, item.getStaffId());
        assertEquals("Lê Thanh Hải", item.getStaffName());
        assertEquals(LocalDate.now().plusDays(2), item.getDeliveryDate());
        assertEquals("09:00 - 11:00", item.getDeliverySlot());
    }

    @Test
    @DisplayName("TC_CART_002 - Cộng dồn sản phẩm đã có")
    void add_existingProduct_mergesQuantity() throws Exception {
        CartItemDto item = existingItem();
        item.setPrice(800000.0);
        session.setAttribute(CartService.CART_SESSION_KEY, cartWith(item));
        when(productRepository.findById(3)).thenReturn(Optional.of(product3()));

        mockMvc.perform(post("/cart/add").session(session)
                        .param("productId", "3").param("quantity", "2"))
                .andExpect(flash().attribute("successMsg", "Đã thêm sản phẩm vào giỏ hàng."));

        assertEquals(1, cart().size());
        assertEquals(3, cart().get(0).getQuantity());
        assertEquals(890000.0, cart().get(0).getPrice());
    }

    @Test
    @DisplayName("TC_CART_003 - Quantity 0 thành 1")
    void add_quantityZero_coercedToOne() throws Exception {
        when(productRepository.findById(3)).thenReturn(Optional.of(product3()));

        mockMvc.perform(post("/cart/add").session(session)
                        .param("productId", "3").param("quantity", "0"))
                .andExpect(flash().attribute("successMsg", "Đã thêm sản phẩm vào giỏ hàng."));

        assertEquals(1, cart().get(0).getQuantity());
    }

    @Test
    @DisplayName("TC_CART_004 - Quantity âm thành 1")
    void add_negativeQuantity_coercedToOne() throws Exception {
        when(productRepository.findById(3)).thenReturn(Optional.of(product3()));

        mockMvc.perform(post("/cart/add").session(session)
                        .param("productId", "3").param("quantity", "-5"))
                .andExpect(flash().attribute("successMsg", "Đã thêm sản phẩm vào giỏ hàng."));

        assertEquals(1, cart().get(0).getQuantity());
    }

    @Test
    @DisplayName("TC_CART_005 - Sản phẩm không tồn tại")
    void add_productNotFound_showsError() throws Exception {
        when(productRepository.findById(999)).thenReturn(Optional.empty());

        mockMvc.perform(post("/cart/add").session(session)
                        .param("productId", "999").param("quantity", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart"))
                .andExpect(flash().attribute("errorMsg",
                        "Không tìm thấy sản phẩm ID: 999"));

        assertTrue(cart().isEmpty());
    }

    @Test
    @DisplayName("TC_CART_006 - Thêm sản phẩm thứ hai")
    void add_secondProduct_appendsItem() throws Exception {
        session.setAttribute(CartService.CART_SESSION_KEY, cartWith(existingItem()));
        Product second = product(4, "HGIBO 1/144 Gundam Barbatos Lupus", 420000, 25,
                "/images/hg-barbatos-lupus.jpg", null);
        when(productRepository.findById(4)).thenReturn(Optional.of(second));

        mockMvc.perform(post("/cart/add").session(session)
                        .param("productId", "4").param("quantity", "1"))
                .andExpect(flash().attribute("successMsg", "Đã thêm sản phẩm vào giỏ hàng."));

        assertEquals(2, cart().size());
        assertEquals(3, cart().get(0).getProductId());
        assertEquals(4, cart().get(1).getProductId());
        assertEquals(1, cart().get(1).getQuantity());
        assertEquals(420000.0, cart().get(1).getPrice());
    }

    @Test
    @DisplayName("TC_CART_007 - Không có nhân viên active")
    void add_noActiveStaff_usesFallbackName() throws Exception {
        when(staffRepository.findByActiveTrue()).thenReturn(List.of());
        when(productRepository.findById(3)).thenReturn(Optional.of(product3()));

        mockMvc.perform(post("/cart/add").session(session)
                        .param("productId", "3").param("quantity", "1"))
                .andExpect(flash().attribute("successMsg", "Đã thêm sản phẩm vào giỏ hàng."));

        assertNull(cart().get(0).getStaffId());
        assertEquals("Nhân viên DEV HOBBY", cart().get(0).getStaffName());
    }

    @Test
    @DisplayName("TC_CART_008 - Thiếu productId")
    void add_missingProductId_badRequest() throws Exception {
        mockMvc.perform(post("/cart/add").session(session).param("quantity", "1"))
                .andExpect(status().isBadRequest());
        assertTrue(cart().isEmpty());
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_CART_009 - Cập nhật số lượng thành công")
    void update_quantity_success() throws Exception {
        session.setAttribute(CartService.CART_SESSION_KEY, cartWith(existingItem()));
        when(productRepository.findById(3)).thenReturn(Optional.of(product3()));
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        mockMvc.perform(post("/cart/update").session(session)
                        .param("productId", "3").param("quantity", "3")
                        .param("staffId", "1")
                        .param("deliveryDate", tomorrow.toString())
                        .param("deliverySlot", "14:00 - 16:00"))
                .andExpect(flash().attribute("successMsg",
                        "Đã cập nhật thông tin trong giỏ hàng."));

        CartItemDto item = cart().get(0);
        assertEquals(3, item.getQuantity());
        assertEquals(1, item.getStaffId());
        assertEquals(tomorrow, item.getDeliveryDate());
        assertEquals("14:00 - 16:00", item.getDeliverySlot());
    }

    @Test
    @DisplayName("TC_CART_010 - Quantity 100")
    void update_quantity100_showsRangeError() throws Exception {
        session.setAttribute(CartService.CART_SESSION_KEY, cartWith(existingItem()));

        mockMvc.perform(post("/cart/update").session(session)
                        .param("productId", "3").param("quantity", "100")
                        .param("staffId", "1")
                        .param("deliveryDate", LocalDate.now().plusDays(1).toString())
                        .param("deliverySlot", "09:00 - 11:00"))
                .andExpect(flash().attribute("errorMsg", "Số lượng phải từ 0 đến 99."));

        assertEquals(1, cart().get(0).getQuantity());
    }

    @Test
    @DisplayName("TC_CART_011 - Quantity -1")
    void update_negativeQuantity_showsRangeError() throws Exception {
        session.setAttribute(CartService.CART_SESSION_KEY, cartWith(existingItem()));

        mockMvc.perform(post("/cart/update").session(session)
                        .param("productId", "3").param("quantity", "-1")
                        .param("staffId", "1")
                        .param("deliveryDate", LocalDate.now().plusDays(1).toString())
                        .param("deliverySlot", "09:00 - 11:00"))
                .andExpect(flash().attribute("errorMsg", "Số lượng phải từ 0 đến 99."));

        assertEquals(1, cart().get(0).getQuantity());
    }

    @Test
    @DisplayName("TC_CART_012 - Ngày giao trong quá khứ")
    void update_pastDeliveryDate_showsError() throws Exception {
        session.setAttribute(CartService.CART_SESSION_KEY, cartWith(existingItem()));

        mockMvc.perform(post("/cart/update").session(session)
                        .param("productId", "3").param("quantity", "2")
                        .param("staffId", "1")
                        .param("deliveryDate", LocalDate.now().minusDays(1).toString())
                        .param("deliverySlot", "09:00 - 11:00"))
                .andExpect(flash().attribute("errorMsg",
                        "Ngày giao không được ở quá khứ."));

        assertEquals(LocalDate.now().plusDays(2), cart().get(0).getDeliveryDate());
    }

    @Test
    @DisplayName("TC_CART_013 - Khung giờ 21 ký tự")
    void update_slot21_showsSlotError() throws Exception {
        session.setAttribute(CartService.CART_SESSION_KEY, cartWith(existingItem()));

        mockMvc.perform(post("/cart/update").session(session)
                        .param("productId", "3").param("quantity", "2")
                        .param("staffId", "1")
                        .param("deliveryDate", LocalDate.now().plusDays(1).toString())
                        .param("deliverySlot", "09:00 - 11:00 - 12:00"))
                .andExpect(flash().attribute("errorMsg", "Khung giờ không hợp lệ."));

        assertEquals("09:00 - 11:00", cart().get(0).getDeliverySlot());
    }

    @Test
    @DisplayName("TC_CART_014 - Quantity 0 xóa dòng")
    void update_quantityZero_removesItem() throws Exception {
        session.setAttribute(CartService.CART_SESSION_KEY, cartWith(existingItem()));

        mockMvc.perform(post("/cart/update").session(session)
                        .param("productId", "3").param("quantity", "0"))
                .andExpect(flash().attribute("successMsg",
                        "Đã cập nhật thông tin trong giỏ hàng."));

        assertTrue(cart().isEmpty());
    }

    @Test
    @DisplayName("TC_CART_015 - Vượt tồn kho")
    void update_quantityOverStock_showsStockError() throws Exception {
        session.setAttribute(CartService.CART_SESSION_KEY, cartWith(existingItem()));
        when(productRepository.findById(3)).thenReturn(Optional.of(product3()));

        mockMvc.perform(post("/cart/update").session(session)
                        .param("productId", "3").param("quantity", "21")
                        .param("staffId", "1")
                        .param("deliveryDate", LocalDate.now().plusDays(1).toString())
                        .param("deliverySlot", "09:00 - 11:00"))
                .andExpect(flash().attribute("errorMsg", "Kho chỉ còn 20 sản phẩm."));

        assertEquals(1, cart().get(0).getQuantity());
    }

    @Test
    @DisplayName("TC_CART_016 - ProductId không có trong giỏ")
    void update_unknownProduct_noChange() throws Exception {
        session.setAttribute(CartService.CART_SESSION_KEY, cartWith(existingItem()));

        mockMvc.perform(post("/cart/update").session(session)
                        .param("productId", "99").param("quantity", "2")
                        .param("staffId", "1")
                        .param("deliveryDate", LocalDate.now().plusDays(1).toString())
                        .param("deliverySlot", "09:00 - 11:00"))
                .andExpect(flash().attribute("successMsg",
                        "Đã cập nhật thông tin trong giỏ hàng."));

        assertEquals(1, cart().size());
        assertEquals(1, cart().get(0).getQuantity());
    }
}
