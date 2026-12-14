package poly.edu.controller;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.validation.BindingResult;
import poly.edu.entity.Account;
import poly.edu.entity.Category;
import poly.edu.entity.Invoice;
import poly.edu.entity.Product;
import poly.edu.entity.Staff;
import poly.edu.interceptor.AuthInterceptor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

abstract class ControllerTestSupport {

    protected MockHttpSession session;
    protected Account customer;

    @BeforeEach
    void baseSetUp() {
        customer = account(2, "customer1", "Nguyễn Văn Builder",
                "customer1@devhobby.vn", "0877123456", "CUSTOMER", true, "123456");
        session = new MockHttpSession();
        session.setAttribute(AuthInterceptor.AUTH_SESSION_KEY, customer);
    }

    protected static Account account(int id, String username, String fullname, String email,
                                     String phone, String role, boolean active, String password) {
        Account account = new Account();
        account.setId(id);
        account.setUsername(username);
        account.setFullname(fullname);
        account.setEmail(email);
        account.setPhone(phone);
        account.setRole(role);
        account.setActive(active);
        account.setPassword(password);
        return account;
    }

    protected static Category category(String id, String name) {
        Category category = new Category();
        category.setId(id);
        category.setName(name);
        category.setDescription(name);
        return category;
    }

    protected static Product product(int id, String name, double price, int stock,
                                     String image, Category category) {
        Product product = new Product();
        product.setId(id);
        product.setName(name);
        product.setPrice(price);
        product.setStockQuantity(stock);
        product.setImage(image);
        product.setDescription("Mô tả " + name);
        product.setActive(true);
        product.setCategory(category);
        return product;
    }

    protected static Staff staff(int id, String fullname) {
        Staff staff = new Staff();
        staff.setId(id);
        staff.setFullName(fullname);
        staff.setEmail("staff" + id + "@devhobby.vn");
        staff.setSpecialty("Điều phối");
        staff.setActive(true);
        return staff;
    }

    protected static Invoice invoice(long id, String status) {
        Invoice invoice = new Invoice();
        invoice.setId(id);
        invoice.setStatus(status);
        invoice.setUsername("customer1");
        invoice.setInvoiceDate(LocalDate.now());
        return invoice;
    }

    protected static List<poly.edu.dto.CartItemDto> cartWith(poly.edu.dto.CartItemDto item) {
        List<poly.edu.dto.CartItemDto> items = new ArrayList<>();
        items.add(item);
        return items;
    }

    protected static String fieldError(MvcResult result, String attribute, String field) {
        BindingResult binding = binding(result, attribute);
        assertNotNull(binding.getFieldError(field), "Không có lỗi trường " + field);
        return binding.getFieldError(field).getDefaultMessage();
    }

    protected static List<String> fieldErrors(MvcResult result, String attribute, String field) {
        BindingResult binding = binding(result, attribute);
        return binding.getFieldErrors(field).stream()
                .map(error -> error.getDefaultMessage())
                .toList();
    }

    protected static BindingResult binding(MvcResult result, String attribute) {
        Object value = result.getModelAndView().getModel()
                .get(BindingResult.MODEL_KEY_PREFIX + attribute);
        assertNotNull(value, "Không có BindingResult cho " + attribute);
        return (BindingResult) value;
    }

    protected static void assertViewName(MvcResult result, String viewName) {
        assertEquals(viewName, result.getModelAndView().getModel().get("viewName"));
    }
}
