# Hướng dẫn test Customer bằng Postman

## 1. Chuẩn bị
- Bật MySQL, MongoDB, Redis rồi chạy `./mvnw spring-boot:run` (cổng **8086**).
- Import 2 file trong thư mục `poshman`:
  - `Smartphone-Customer.postman_collection.json`
  - `Smartphone-Customer.local.postman_environment.json`
- Chọn environment **Smartphone Customer Local** (góc trên bên phải).
- Settings → bật *Automatically follow redirects*.

## 2. Thứ tự chạy
1. `00 - Auth & Session` → `POST /login` (tài khoản demo `linh.vu@example.com` / `Password@123`).
2. `01 - Home & Products` → `GET /` (tự lấy `sanPhamId`).
3. Điền `phienBanId` trong Environment (xem `pbJson` ở trang chi tiết sản phẩm).
4. `02 - Cart` → thêm giỏ → `POST /cart/chon-tat-ca` (`chon=true`).
5. `03 - Checkout` → `POST /checkout` (`hanhDong=dat-hang`).
6. `06 - Orders & Reviews` → `GET /tai-khoan/don-hang` (tự lấy `maDonHang`).

## 3. Lưu ý
- CSRF: pre-request của collection tự lấy token từ `/login` và gắn header `X-CSRF-TOKEN` cho request ghi.
- Giỏ hàng nằm trong session, nên chạy cùng một cookie jar (không đổi cookie giữa chừng).
- Biến tự cập nhật: `sanPhamId`, `diaChiId`, `maDonHang`, `maYeuCau`. Biến điền tay: `phienBanId`, `chiTietId`.
- Request ghi thật (có ⚠️): đổi mật khẩu, xóa địa chỉ, hủy đơn, xác nhận đơn nháp AI.
- Request upload (thẻ SV, đánh giá, đổi/trả): chọn file ở tab Body.

## 4. Lỗi thường gặp
| Hiện tượng | Cách xử lý |
|---|---|
| 403 khi POST | Kiểm tra `baseUrl`; xem Console có cảnh báo không tìm thấy `_csrf` |
| Bị đẩy về `/login` | Chưa đăng nhập hoặc đã logout → chạy lại `POST /login` |
| `/register` trả 403 | Đang đăng nhập → `POST /logout` trước |
| `/chat/tin-nhan` trả 503 | Trợ lý AI chưa cấu hình (kiểm tra `.env`) |
