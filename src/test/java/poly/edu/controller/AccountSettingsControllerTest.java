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

class AccountSettingsControllerTest extends ControllerTestSupport {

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
        when(accountService.findAll()).thenReturn(List.of(customer));
        when(accountService.findById(2)).thenReturn(java.util.Optional.of(customer));
        when(accountService.save(any(Account.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        session.setAttribute("CURRENT_ACCOUNT", customer);
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_ACCT_001 - Cập nhật hồ sơ thành công")
    void profile_updateSuccess_redirectsToProfile() throws Exception {
        mockMvc.perform(post("/account/profile").session(session)
                        .param("fullname", "  Nguyễn Văn Builder  ")
                        .param("email", "customer1@devhobby.vn")
                        .param("phone", "0912345678")
                        .param("newPassword", ""))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/account/profile"))
                .andExpect(flash().attribute("successMsg", "Đã cập nhật thông tin tài khoản."));

        ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
        verify(accountService).save(captor.capture());
        assertEquals("Nguyễn Văn Builder", captor.getValue().getFullname());
        assertEquals("customer1@devhobby.vn", captor.getValue().getEmail());
        assertEquals("0912345678", captor.getValue().getPhone());
        assertEquals(captor.getValue(), session.getAttribute("CURRENT_ACCOUNT"));
    }

    @Test
    @DisplayName("TC_ACCT_002 - Email trùng tài khoản khác")
    void profile_duplicateEmail_showsFieldError() throws Exception {
        Account other = account(3, "other", "Người khác", "other@devhobby.vn",
                "0912345678", "CUSTOMER", true, "123456");
        when(accountService.findAll()).thenReturn(List.of(customer, other));

        MvcResult result = mockMvc.perform(post("/account/profile").session(session)
                        .param("fullname", "Nguyễn Văn Builder")
                        .param("email", "OTHER@DEVHOBBY.VN")
                        .param("phone", "0912345678")
                        .param("newPassword", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attributeHasFieldErrors("profileForm", "email"))
                .andReturn();

        assertEquals("Email đã được tài khoản khác sử dụng",
                fieldError(result, "profileForm", "email"));
        assertViewName(result, "account/profile");
        verify(accountService, never()).save(any());
    }

    @Test
    @DisplayName("TC_ACCT_003 - Email sai định dạng")
    void profile_invalidEmail_showsFieldError() throws Exception {
        MvcResult result = mockMvc.perform(post("/account/profile").session(session)
                        .param("fullname", "Nguyễn Văn Builder")
                        .param("email", "abc@@gmail.com")
                        .param("phone", "0912345678")
                        .param("newPassword", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attributeHasFieldErrors("profileForm", "email"))
                .andReturn();

        assertEquals("Email không hợp lệ", fieldError(result, "profileForm", "email"));
        verify(accountService, never()).save(any());
    }

    @Test
    @DisplayName("TC_ACCT_004 - Fullname chỉ chứa khoảng trắng")
    void profile_blankFullname_showsRequiredError() throws Exception {
        MvcResult result = mockMvc.perform(post("/account/profile").session(session)
                        .param("fullname", "   ")
                        .param("email", "customer1@devhobby.vn")
                        .param("phone", "0912345678")
                        .param("newPassword", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attributeHasFieldErrors("profileForm", "fullname"))
                .andReturn();

        assertEquals("Họ và tên không được để trống",
                fieldError(result, "profileForm", "fullname"));
        verify(accountService, never()).save(any());
    }

    @Test
    @DisplayName("TC_ACCT_005 - Phone sai đầu số")
    void profile_invalidPhone_showsPatternError() throws Exception {
        MvcResult result = mockMvc.perform(post("/account/profile").session(session)
                        .param("fullname", "Nguyễn Văn Builder")
                        .param("email", "customer1@devhobby.vn")
                        .param("phone", "0123456789")
                        .param("newPassword", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attributeHasFieldErrors("profileForm", "phone"))
                .andReturn();

        assertEquals("Số điện thoại không hợp lệ (VD: 0912345678)",
                fieldError(result, "profileForm", "phone"));
        verify(accountService, never()).save(any());
    }

    @Test
    @DisplayName("TC_ACCT_006 - Mật khẩu mới 5 ký tự")
    void profile_shortNewPassword_showsPatternError() throws Exception {
        MvcResult result = mockMvc.perform(post("/account/profile").session(session)
                        .param("fullname", "Nguyễn Văn Builder")
                        .param("email", "customer1@devhobby.vn")
                        .param("phone", "0912345678")
                        .param("newPassword", "Abc12"))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attributeHasFieldErrors("profileForm", "newPassword"))
                .andReturn();

        assertEquals("Mật khẩu mới từ 6 đến 64 ký tự, không có khoảng trắng",
                fieldError(result, "profileForm", "newPassword"));
        verify(accountService, never()).save(any());
    }

    @Test
    @DisplayName("TC_ACCT_007 - Fullname 101 ký tự")
    void profile_fullname101_showsSizeError() throws Exception {
        MvcResult result = mockMvc.perform(post("/account/profile").session(session)
                        .param("fullname", "B".repeat(101))
                        .param("email", "customer1@devhobby.vn")
                        .param("phone", "0912345678")
                        .param("newPassword", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attributeHasFieldErrors("profileForm", "fullname"))
                .andReturn();

        assertEquals("Họ tên tối đa 100 ký tự",
                fieldError(result, "profileForm", "fullname"));
        verify(accountService, never()).save(any());
    }

    @Test
    @DisplayName("TC_ACCT_008 - Cập nhật mật khẩu qua hồ sơ")
    void profile_newPassword_updatesPassword() throws Exception {
        mockMvc.perform(post("/account/profile").session(session)
                        .param("fullname", "Nguyễn Văn Builder")
                        .param("email", "customer1@devhobby.vn")
                        .param("phone", "0912345678")
                        .param("newPassword", "Matkhau456"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/account/profile"))
                .andExpect(flash().attribute("successMsg", "Đã cập nhật thông tin tài khoản."));

        ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
        verify(accountService).save(captor.capture());
        assertEquals("Matkhau456", captor.getValue().getPassword());
    }

    @Test
    @Tag("smoke")
    @DisplayName("TC_ACCT_009 - Đổi mật khẩu thành công")
    void changePassword_success_redirects() throws Exception {
        mockMvc.perform(post("/account/change-password").session(session)
                        .param("currentPassword", "123456")
                        .param("newPassword", "Matkhau789")
                        .param("confirmPassword", "Matkhau789"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/account/change-password"))
                .andExpect(flash().attribute("successMsg",
                        "Đã đổi mật khẩu tài khoản thành công!"));

        ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
        verify(accountService).save(captor.capture());
        assertEquals("Matkhau789", captor.getValue().getPassword());
    }

    @Test
    @DisplayName("TC_ACCT_010 - Mật khẩu hiện tại sai")
    void changePassword_wrongCurrent_showsError() throws Exception {
        MvcResult result = mockMvc.perform(post("/account/change-password").session(session)
                        .param("currentPassword", "sai_mat_khau")
                        .param("newPassword", "Matkhau789")
                        .param("confirmPassword", "Matkhau789"))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attribute("errorMsg", "Mật khẩu hiện tại không chính xác."))
                .andReturn();

        assertViewName(result, "account/change-password");
        verify(accountService, never()).save(any());
    }

    @Test
    @DisplayName("TC_ACCT_011 - Xác nhận mật khẩu không khớp")
    void changePassword_confirmMismatch_showsError() throws Exception {
        MvcResult result = mockMvc.perform(post("/account/change-password").session(session)
                        .param("currentPassword", "123456")
                        .param("newPassword", "Matkhau789")
                        .param("confirmPassword", "Matkhau780"))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attribute("errorMsg", "Xác nhận mật khẩu mới không khớp."))
                .andReturn();

        assertViewName(result, "account/change-password");
        verify(accountService, never()).save(any());
    }

    @Test
    @DisplayName("TC_ACCT_012 - Mật khẩu mới 5 ký tự")
    void changePassword_newPassword5_showsSizeError() throws Exception {
        MvcResult result = mockMvc.perform(post("/account/change-password").session(session)
                        .param("currentPassword", "123456")
                        .param("newPassword", "Abc12")
                        .param("confirmPassword", "Abc12"))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attributeHasFieldErrors("changePasswordForm", "newPassword"))
                .andReturn();

        assertEquals("Mật khẩu mới từ 6 đến 64 ký tự",
                fieldError(result, "changePasswordForm", "newPassword"));
        verifyNoInteractions(accountService);
    }

    @Test
    @DisplayName("TC_ACCT_013 - Mật khẩu mới có khoảng trắng")
    void changePassword_newPasswordWithSpace_showsPatternError() throws Exception {
        MvcResult result = mockMvc.perform(post("/account/change-password").session(session)
                        .param("currentPassword", "123456")
                        .param("newPassword", "Mat khau1")
                        .param("confirmPassword", "Mat khau1"))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attributeHasFieldErrors("changePasswordForm", "newPassword"))
                .andReturn();

        assertEquals("Mật khẩu không được chứa khoảng trắng",
                fieldError(result, "changePasswordForm", "newPassword"));
        verifyNoInteractions(accountService);
    }

    @Test
    @DisplayName("TC_ACCT_014 - Bỏ trống mật khẩu hiện tại")
    void changePassword_blankCurrent_showsRequiredError() throws Exception {
        MvcResult result = mockMvc.perform(post("/account/change-password").session(session)
                        .param("currentPassword", "")
                        .param("newPassword", "Matkhau789")
                        .param("confirmPassword", "Matkhau789"))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attributeHasFieldErrors("changePasswordForm", "currentPassword"))
                .andReturn();

        assertEquals("Vui lòng nhập mật khẩu hiện tại",
                fieldError(result, "changePasswordForm", "currentPassword"));
        verifyNoInteractions(accountService);
    }

    @Test
    @DisplayName("TC_ACCT_015 - Bỏ trống xác nhận mật khẩu")
    void changePassword_blankConfirm_showsRequiredError() throws Exception {
        MvcResult result = mockMvc.perform(post("/account/change-password").session(session)
                        .param("currentPassword", "123456")
                        .param("newPassword", "Matkhau789")
                        .param("confirmPassword", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attributeHasFieldErrors("changePasswordForm", "confirmPassword"))
                .andReturn();

        assertEquals("Vui lòng xác nhận mật khẩu mới",
                fieldError(result, "changePasswordForm", "confirmPassword"));
        verifyNoInteractions(accountService);
    }

    @Test
    @DisplayName("TC_ACCT_016 - Mật khẩu mới 65 ký tự")
    void changePassword_newPassword65_showsSizeError() throws Exception {
        String password = "A".repeat(65);
        MvcResult result = mockMvc.perform(post("/account/change-password").session(session)
                        .param("currentPassword", "123456")
                        .param("newPassword", password)
                        .param("confirmPassword", password))
                .andExpect(status().isOk())
                .andExpect(view().name("layout/main"))
                .andExpect(model().attributeHasFieldErrors("changePasswordForm", "newPassword"))
                .andReturn();

        assertEquals("Mật khẩu mới từ 6 đến 64 ký tự",
                fieldError(result, "changePasswordForm", "newPassword"));
        verifyNoInteractions(accountService);
    }
}
