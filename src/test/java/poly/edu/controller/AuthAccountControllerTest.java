package poly.edu.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import poly.edu.entity.Account;
import poly.edu.service.AccountService;
import poly.edu.service.AuthService;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthAccountControllerTest extends ControllerTestSupport {

    private AuthService authService;
    private AccountService accountService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        authService = mock(AuthService.class);
        accountService = mock(AccountService.class);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new AuthAccountController(authService, accountService))
                .build();
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_AUTH_001 - Đăng ký hợp lệ chuyển tới trang đăng nhập")
    void register_success_redirectsToLogin() throws Exception {
        when(authService.registerCustomer(any(Account.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(post("/auth/register")
                        .param("username", "sv_test01")
                        .param("password", "Matkhau123")
                        .param("fullname", "  Nguyễn Văn Test  ")
                        .param("email", "sv_test01@fpt.edu.vn")
                        .param("phone", "0912345678"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/auth/login"))
                .andExpect(flash().attribute("successMsg",
                        "Đăng ký thành công! Bạn có thể đăng nhập ngay."));

        ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
        verify(authService).registerCustomer(captor.capture());
        assertEquals("sv_test01", captor.getValue().getUsername());
        assertEquals("Nguyễn Văn Test", captor.getValue().getFullname());
        assertEquals("sv_test01@fpt.edu.vn", captor.getValue().getEmail());
        assertEquals("0912345678", captor.getValue().getPhone());
    }

    @Test
    @DisplayName("TC_AUTH_002 - Username 2 ký tự")
    void register_usernameTwoCharacters_showsSizeError() throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/register")
                        .param("username", "ab")
                        .param("password", "Matkhau123")
                        .param("fullname", "Nguyễn Văn Test")
                        .param("email", "sv_test02@fpt.edu.vn")
                        .param("phone", "0912345678"))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attributeHasFieldErrors("registerForm", "username"))
                .andReturn();

        assertEquals("Username từ 3 đến 50 ký tự", fieldError(result, "registerForm", "username"));
        assertViewName(result, "auth/register");
        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("TC_AUTH_003 - Username 51 ký tự")
    void register_usernameFiftyOneCharacters_showsSizeError() throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/register")
                        .param("username", "a".repeat(51))
                        .param("password", "Matkhau123")
                        .param("fullname", "Nguyễn Văn Test")
                        .param("email", "sv_test03@fpt.edu.vn")
                        .param("phone", "0912345678"))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attributeHasFieldErrors("registerForm", "username"))
                .andReturn();

        assertEquals("Username từ 3 đến 50 ký tự", fieldError(result, "registerForm", "username"));
        assertViewName(result, "auth/register");
        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("TC_AUTH_004 - Password 5 ký tự")
    void register_passwordFiveCharacters_showsSizeError() throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/register")
                        .param("username", "sv_test04")
                        .param("password", "Abc12")
                        .param("fullname", "Nguyễn Văn Test")
                        .param("email", "sv_test04@fpt.edu.vn")
                        .param("phone", "0912345678"))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attributeHasFieldErrors("registerForm", "password"))
                .andReturn();

        assertEquals("Mật khẩu tối thiểu 6 ký tự", fieldError(result, "registerForm", "password"));
        assertViewName(result, "auth/register");
        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("TC_AUTH_005 - Email có hai ký tự @")
    void register_emailDoubleAt_showsFormatError() throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/register")
                        .param("username", "sv_test05")
                        .param("password", "Matkhau123")
                        .param("fullname", "Nguyễn Văn Test")
                        .param("email", "abc@@gmail.com")
                        .param("phone", "0912345678"))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attributeHasFieldErrors("registerForm", "email"))
                .andReturn();

        assertEquals("Email không hợp lệ", fieldError(result, "registerForm", "email"));
        assertViewName(result, "auth/register");
        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("TC_AUTH_006 - Username đã tồn tại")
    void register_duplicateUsername_showsServiceError() throws Exception {
        doThrow(new IllegalArgumentException("Username đã tồn tại."))
                .when(authService).registerCustomer(any(Account.class));

        MvcResult result = mockMvc.perform(post("/auth/register")
                        .param("username", "customer1")
                        .param("password", "Matkhau123")
                        .param("fullname", "Nguyễn Văn Test")
                        .param("email", "sv_test06@fpt.edu.vn")
                        .param("phone", "0912345678"))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attribute("errorMsg", "Username đã tồn tại."))
                .andReturn();

        assertViewName(result, "auth/register");
    }

    @Test
    @DisplayName("TC_AUTH_007 - Email đã tồn tại")
    void register_duplicateEmail_showsServiceError() throws Exception {
        doThrow(new IllegalArgumentException("Email đã được sử dụng."))
                .when(authService).registerCustomer(any(Account.class));

        MvcResult result = mockMvc.perform(post("/auth/register")
                        .param("username", "sv_test07")
                        .param("password", "Matkhau123")
                        .param("fullname", "Nguyễn Văn Test")
                        .param("email", "customer1@devhobby.vn")
                        .param("phone", "0912345678"))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attribute("errorMsg", "Email đã được sử dụng."))
                .andReturn();

        assertViewName(result, "auth/register");
    }

    @Test
    @DisplayName("TC_AUTH_008 - Fullname 101 ký tự")
    void register_fullname101_showsSizeError() throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/register")
                        .param("username", "sv_test08")
                        .param("password", "Matkhau123")
                        .param("fullname", "B".repeat(101))
                        .param("email", "sv_test08@fpt.edu.vn")
                        .param("phone", "0912345678"))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attributeHasFieldErrors("registerForm", "fullname"))
                .andReturn();

        assertEquals("Họ tên tối đa 100 ký tự", fieldError(result, "registerForm", "fullname"));
        assertViewName(result, "auth/register");
        verifyNoInteractions(authService);
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_AUTH_009 - Đăng nhập customer thành công")
    void login_customer_redirectsHome() throws Exception {
        when(authService.login("customer1", "123456")).thenReturn(customer);

        mockMvc.perform(post("/auth/login").session(session)
                        .param("usernameOrEmail", "customer1")
                        .param("password", "123456"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attribute("successMsg",
                        "Xin chào Nguyễn Văn Builder (CUSTOMER)"));

        assertEquals(customer, session.getAttribute("CURRENT_ACCOUNT"));
    }

    @Test
    @DisplayName("TC_AUTH_010 - Đăng nhập admin")
    void login_admin_redirectsAdminReports() throws Exception {
        Account admin = account(1, "admin", "Quản trị DEV HOBBY",
                "admin@devhobby.vn", "0584477051", "ADMIN", true, "123456");
        when(authService.login("admin", "123456")).thenReturn(admin);

        mockMvc.perform(post("/auth/login").session(session)
                        .param("usernameOrEmail", "admin")
                        .param("password", "123456"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/reports"))
                .andExpect(flash().attribute("successMsg",
                        "Xin chào Quản trị DEV HOBBY (ADMIN)"));
    }

    @Test
    @DisplayName("TC_AUTH_011 - Đăng nhập staff")
    void login_staff_redirectsStaffOrders() throws Exception {
        Account staff = account(3, "staff1", "Nhân viên DEV HOBBY",
                "staff1@devhobby.vn", "0912345678", "STAFF", true, "123456");
        when(authService.login("staff1", "123456")).thenReturn(staff);

        mockMvc.perform(post("/auth/login").session(session)
                        .param("usernameOrEmail", "staff1")
                        .param("password", "123456"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/staff/orders"));

        assertEquals(staff, session.getAttribute("CURRENT_ACCOUNT"));
    }

    @Test
    @DisplayName("TC_AUTH_012 - Bỏ trống username")
    void login_blankUsername_showsRequiredError() throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/login").session(session)
                        .param("usernameOrEmail", "   ")
                        .param("password", "123456"))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attributeHasFieldErrors("loginForm", "usernameOrEmail"))
                .andReturn();

        assertEquals("Vui lòng nhập tên đăng nhập hoặc email",
                fieldError(result, "loginForm", "usernameOrEmail"));
        assertViewName(result, "auth/login");
        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("TC_AUTH_013 - Sai mật khẩu")
    void login_wrongPassword_showsError() throws Exception {
        doThrow(new IllegalArgumentException("Mật khẩu không chính xác."))
                .when(authService).login("customer1", "sai_mat_khau");

        session.removeAttribute("CURRENT_ACCOUNT");
        MvcResult result = mockMvc.perform(post("/auth/login").session(session)
                        .param("usernameOrEmail", "customer1")
                        .param("password", "sai_mat_khau"))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attribute("errorMsg", "Mật khẩu không chính xác."))
                .andReturn();

        assertViewName(result, "auth/login");
        assertNull(session.getAttribute("CURRENT_ACCOUNT"));
    }

    @Test
    @DisplayName("TC_AUTH_014 - Tài khoản bị khóa")
    void login_lockedAccount_showsError() throws Exception {
        doThrow(new IllegalStateException("Tài khoản đang bị khóa hoặc chưa kích hoạt."))
                .when(authService).login("locked_user", "123456");

        session.removeAttribute("CURRENT_ACCOUNT");
        MvcResult result = mockMvc.perform(post("/auth/login").session(session)
                        .param("usernameOrEmail", "locked_user")
                        .param("password", "123456"))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attribute("errorMsg",
                        "Tài khoản đang bị khóa hoặc chưa kích hoạt."))
                .andReturn();

        assertViewName(result, "auth/login");
        assertNull(session.getAttribute("CURRENT_ACCOUNT"));
    }

    @Test
    @DisplayName("TC_AUTH_015 - Tài khoản không tồn tại")
    void login_unknownAccount_showsError() throws Exception {
        doThrow(new IllegalArgumentException("Tên đăng nhập hoặc email không tồn tại."))
                .when(authService).login("khong_ton_tai", "123456");

        session.removeAttribute("CURRENT_ACCOUNT");
        MvcResult result = mockMvc.perform(post("/auth/login").session(session)
                        .param("usernameOrEmail", "khong_ton_tai")
                        .param("password", "123456"))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attribute("errorMsg",
                        "Tên đăng nhập hoặc email không tồn tại."))
                .andReturn();

        assertViewName(result, "auth/login");
        assertNull(session.getAttribute("CURRENT_ACCOUNT"));
    }

    @Test
    @DisplayName("TC_AUTH_016 - Quay lại trang đích sau đăng nhập")
    void login_redirectAfterLogin_usesStoredTarget() throws Exception {
        when(authService.login("customer1", "123456")).thenReturn(customer);
        session.setAttribute("REDIRECT_AFTER_LOGIN", "/checkout");

        mockMvc.perform(post("/auth/login").session(session)
                        .param("usernameOrEmail", "customer1")
                        .param("password", "123456"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/checkout"));

        assertNull(session.getAttribute("REDIRECT_AFTER_LOGIN"));
    }
}
