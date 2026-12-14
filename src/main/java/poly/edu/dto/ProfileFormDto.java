package poly.edu.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class ProfileFormDto {
    @NotBlank(message = "Họ và tên không được để trống")
    @Size(max = 100, message = "Họ tên tối đa 100 ký tự")
    private String fullname;

    @NotBlank(message = "Email không được để trống")
    @Email(regexp = "^$|^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$", message = "Email không hợp lệ")
    @Size(max = 100, message = "Email tối đa 100 ký tự")
    private String email;

    @Pattern(regexp = "^$|^(0|\\+84)(3|5|7|8|9)[0-9]{8}$", message = "Số điện thoại không hợp lệ (VD: 0912345678)")
    private String phone;

    // để trống nếu không đổi mật khẩu
    @Pattern(regexp = "^$|^\\S{6,64}$", message = "Mật khẩu mới từ 6 đến 64 ký tự, không có khoảng trắng")
    private String newPassword;
}
