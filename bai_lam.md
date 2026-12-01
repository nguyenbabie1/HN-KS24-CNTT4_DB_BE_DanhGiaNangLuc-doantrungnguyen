# Bài làm CinemaBox – Database + Backend

Họ tên: Đoàn Trung Nguyên

Mã sinh viên: PTIT-HN-015

Lớp: HN-KS24-CNT4

## Pha 1 (không dùng AI)

Tự đánh dấu phần đã xong trước mốc 1 (chỉ để GV tham khảo, không thay cho kết quả chấm):

- [x] I1
- [x] I2
- [x] I3
- [ ] Endpoint GET /api/bookings/{id}
- [ ] F1
- [ ] F2
- [ ] F3
- [x] API khách hàng (tạo, xem, danh sách, validate, lỗi)

## Pha 2 (được dùng AI)

### Cách chống bán vượt số ghế khi nhiều người đặt cùng lúc

Em dùng khóa bi quan `PESSIMISTIC_WRITE` khi đọc một suất chiếu để tạo booking. Từ lúc kiểm tra ghế, gọi cổng thanh toán, trừ ghế đến lúc lưu booking đều nằm trong cùng một transaction; các request cho cùng suất chiếu vì vậy được xử lý tuần tự và request sau luôn đọc số ghế mới nhất. Em chọn cách này vì yêu cầu chỉ được trả 409 khi thật sự hết ghế, đồng thời cách khóa theo từng suất vẫn cho phép các suất chiếu khác nhau xử lý song song. Em kiểm chứng bằng test 8 luồng cùng tranh 5 ghế: đúng 5 request thành công, 3 request trả 409, số ghế không âm và tổng vé CONFIRMED mới bằng 5.

### Cách hoàn tác khi thanh toán lỗi

Phần giảm `available_seats`, gọi `PaymentGateway.charge` và lưu booking cùng ở trong phương thức `@Transactional`. `PaymentFailedException` là runtime exception và được cho truyền ra khỏi service nên Spring rollback transaction: thay đổi số ghế không được commit và booking cũng không được lưu. `GlobalExceptionHandler` chỉ chuyển exception đó thành HTTP 402 `PAYMENT_FAILED` sau khi transaction đã rollback. Test dùng suất chiếu giá 250.000 đồng, đặt 5 vé để vượt hạn mức 1.000.000 đồng, sau đó kiểm tra số ghế vẫn là 40 và số booking không đổi.

### Test đã viết

Lớp `BookingApiTest` trong `src/test/java/vn/rikkei/cinemabox`:

- `paymentRejectedRollsBackSeatsAndBooking`: kiểm tra thanh toán bị từ chối trả 402, ghế giữ nguyên và không có booking mới.
- `concurrentBookingsNeverOversell`: gửi 8 request đồng thời vào suất chỉ có 5 ghế; kiểm tra số response 201/409, ghế còn lại, tổng vé đã bán và `payment_ref`.

Toàn bộ test, gồm cả `TuKiemTraTest`, được kiểm chứng bằng `./gradlew test` và chạy xanh.

### Nhật ký dùng AI

| # | Bạn hỏi AI điều gì | AI gợi ý gì | Bạn giữ / sửa / bỏ, vì sao |
|---|---|---|---|
| 1 | Làm API khách hàng và đặt vé đúng đặc tả, nhất là khi nhiều request cùng đặt một suất | Tổ chức controller → service → repository, dùng DTO validation và khóa bi quan trên hàng showtime | Giữ. Cách tổ chức khớp API mẫu; khóa theo từng showtime dễ chứng minh bất biến ghế và không khóa các suất khác nhau. |
| 2 | Làm sao hoàn tác khi FakePaymentGateway từ chối | Đặt thao tác trừ ghế, thanh toán và lưu booking trong một transaction; không bắt rồi nuốt `PaymentFailedException` ở service | Giữ. Đã kiểm chứng bằng test `paymentRejectedRollsBackSeatsAndBooking`: ghế và số booking trước/sau giống nhau. |
| 3 | Nên kiểm tra đồng thời thế nào | Dùng nhiều task chạy thật qua MockMvc vào cùng endpoint, sau đó kiểm tra cả HTTP status và dữ liệu DB | Giữ nhưng bổ sung kiểm tra mọi booking mới đều có `payment_ref`, vì đây là một bất biến riêng trong đề. Test chạy xanh với 8 luồng tranh 5 ghế. |
