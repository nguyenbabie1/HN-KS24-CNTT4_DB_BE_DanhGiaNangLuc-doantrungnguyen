package vn.rikkei.cinemabox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class BookingApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    @AfterEach
    void resetShowtime() {
        jdbc.update("DELETE FROM bookings WHERE id > 15");
        jdbc.update("UPDATE showtimes SET available_seats = 40 WHERE id = 14");
    }

    @Test
    void paymentRejectedRollsBackSeatsAndBooking() throws Exception {
        int bookingCountBefore = countBookings();

        // 5 * 250.000 = 1.250.000, vượt hạn mức của FakePaymentGateway.
        mvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId":2,"showtimeId":14,"quantity":5}
                                """))
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.error").value("PAYMENT_FAILED"));

        assertThat(availableSeats()).isEqualTo(40);
        assertThat(countBookings()).isEqualTo(bookingCountBefore);
    }

    @Test
    void concurrentBookingsNeverOversell() throws Exception {
        jdbc.update("UPDATE showtimes SET available_seats = 5 WHERE id = 14");
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Future<Integer>> calls = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                calls.add(pool.submit(() -> mvc.perform(post("/api/bookings")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"customerId":2,"showtimeId":14,"quantity":1}
                                        """))
                        .andReturn().getResponse().getStatus()));
            }

            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> call : calls) {
                statuses.add(call.get());
            }
            assertThat(statuses).filteredOn(code -> code == 201).hasSize(5);
            assertThat(statuses).filteredOn(code -> code == 409).hasSize(3);
            assertThat(availableSeats()).isZero();
            assertThat(jdbc.queryForObject(
                    "SELECT COALESCE(SUM(quantity), 0) FROM bookings "
                            + "WHERE id > 15 AND showtime_id = 14 AND status = 'CONFIRMED'", Long.class))
                    .isEqualTo(5L);
            assertThat(jdbc.queryForObject(
                    "SELECT COUNT(*) FROM bookings WHERE id > 15 AND payment_ref IS NULL", Integer.class))
                    .isZero();
        } finally {
            pool.shutdownNow();
        }
    }

    private int availableSeats() {
        return jdbc.queryForObject("SELECT available_seats FROM showtimes WHERE id = 14", Integer.class);
    }

    private int countBookings() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM bookings", Integer.class);
    }
}
