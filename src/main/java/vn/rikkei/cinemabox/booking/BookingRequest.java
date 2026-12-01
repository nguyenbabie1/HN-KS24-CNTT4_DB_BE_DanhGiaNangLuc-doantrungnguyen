package vn.rikkei.cinemabox.booking;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record BookingRequest(
        @NotNull(message = "Không được để trống") Long customerId,
        @NotNull(message = "Không được để trống") Long showtimeId,
        @NotNull(message = "Không được để trống")
        @Min(value = 1, message = "Phải từ 1 đến 8")
        @Max(value = 8, message = "Phải từ 1 đến 8") Integer quantity) {
}
