package vn.rikkei.cinemabox.customer;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CustomerRequest(
        @NotBlank(message = "Không được để trống")
        @Size(max = 100, message = "Tối đa 100 ký tự")
        String fullName,

        @NotBlank(message = "Không được để trống")
        @Email(message = "Email không đúng định dạng")
        @Size(max = 150, message = "Tối đa 150 ký tự")
        String email,

        @Pattern(regexp = "0[0-9]{9}", message = "Phải gồm đúng 10 chữ số và bắt đầu bằng 0")
        String phone,

        @Pattern(regexp = "STANDARD|GOLD", message = "Chỉ nhận STANDARD hoặc GOLD")
        String memberLevel) {
}
