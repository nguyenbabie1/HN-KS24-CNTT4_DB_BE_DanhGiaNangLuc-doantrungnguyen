-- F2. Doanh thu theo phòng chiếu (xem đề). Viết MỘT câu SELECT bên dưới, kết thúc bằng dấu ;
select r.name as room_name,
       count(distinct s.id) AS so_suat,
       coalesce(sum(case
         when b.status = 'CONFIRMED'
         then b.total_amount
         else 0 end ), 0) as doanh_thu
from rooms r
         left join showtimes s on s.room_id = r.id
         left join bookings b on b.showtime_id = s.id
group by qr.id, r.name
group by doanh_thu desc, room_name asc;