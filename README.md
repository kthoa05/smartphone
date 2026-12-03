# AT Mobile — Website thương mại điện tử bán điện thoại

Đồ án môn **Lập trình WWW (Java)** — Spring Boot MVC + Thymeleaf (server-side rendering).

- **Actor:** Guest (khách vãng lai) · Customer (khách đã đăng nhập) · Admin (quản trị)
- **3 cơ sở dữ liệu:** MariaDB (nguồn sự thật: tài khoản, sản phẩm, đơn, tồn kho) · MongoDB (nội dung sản phẩm, log) · Redis (giỏ hàng, phiên, TTL)
- **Trợ lý AI** (tùy chọn): Spring AI + Gemini + pgvector

## Công nghệ

| Thành phần | Phiên bản |
|---|---|
| Java | 17 |
| Spring Boot | 3.5.x (Web MVC, Data JPA, Data MongoDB, Data Redis, Security 6, Validation, Mail) |
| View | Thymeleaf + Tailwind CSS (CDN) |
| Bảo mật | Spring Security + JWT trong cookie HttpOnly `ACCESS_TOKEN`, CSRF bật |
| CSDL | MariaDB 11.8 · MongoDB 8 · Redis 7 · PostgreSQL 17 + pgvector |
| Tài liệu API | springdoc-openapi (Swagger UI) |
| Build | Maven Wrapper (`./mvnw`, không cần cài Maven) |

## Yêu cầu cài sẵn

- **JDK 17** (`java -version`)
- **Docker Desktop** (có Docker Compose) — để chạy toàn bộ CSDL, không cần cài MariaDB/Mongo/Redis thủ công

## Chạy nhanh

```bash
# 1. Clone
git clone https://github.com/kthoa05/smartphone.git
cd smartphone

# 2. Khởi động CSDL (lần đầu tự tạo bảng + nạp dữ liệu mẫu từ thư mục data/)
docker compose up -d --wait

# 3. Chạy app LẦN ĐẦU với profile seed-dev (đặt mật khẩu cho tài khoản demo, xem bên dưới)
./mvnw spring-boot:run -Dspring-boot.run.profiles=seed-dev
#    Windows: mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=seed-dev

# 4. Các lần sau chạy bình thường
./mvnw spring-boot:run
```

Mở trình duyệt: **http://localhost:8086**

> Lần đầu `docker compose up` sẽ tải image (~2GB) và nạp dữ liệu mẫu, mất vài phút.
> `--wait` chờ tới khi cả 4 container báo *healthy* mới trả về.

### Tài khoản demo

Dữ liệu mẫu chỉ lưu hash BCrypt, nên lần chạy đầu với profile `seed-dev` sẽ đặt lại mật khẩu 2 tài khoản sau:

| Vai trò | Email | Mật khẩu | Trang đăng nhập |
|---|---|---|---|
| Admin | `admin@dienthoai.vn` | `Password@123` | http://localhost:8086/admin/login |
| Customer | `linh.vu@example.com` | `Password@123` | http://localhost:8086/login |

Có thể tự đăng ký tài khoản khách mới tại `/register`. Tài khoản mới **phải kích hoạt qua email** trước khi đăng nhập (đặc tả 2.2):

- Đã cấu hình `MAIL_USERNAME` → email kích hoạt gửi tới hộp thư đăng ký (link hết hạn sau 24 giờ, dùng 1 lần).
- Chưa cấu hình mail → link kích hoạt được **in ra console** của app (dòng `[DEV] ... Link kich hoat ...`), copy dán vào trình duyệt.
- Mất link → trang đăng nhập có nút *Gửi lại email kích hoạt*.

## Thanh toán VNPay

Mặc định chạy **cổng VNPay giả lập** (`VNPAY_MOCK=true`): chọn *Thanh toán online qua VNPay* ở trang đặt hàng → trang giả lập có 2 nút
*Thanh toán thành công* / *Hủy giao dịch*. Chữ ký HMAC-SHA512, kiểm số tiền, chống ghi nhận 2 lần vẫn chạy như thật; không cần tài khoản VNPay.

Dùng **VNPay Sandbox thật**:

1. Đăng ký merchant test tại https://sandbox.vnpayment.vn/devreg → email có `vnp_TmnCode`, `vnp_HashSecret`.
2. Thêm vào `.env` (không commit):
   ```properties
   VNPAY_MOCK=false
   VNPAY_TMN_CODE=<vnp_TmnCode>
   VNPAY_HASH_SECRET=<vnp_HashSecret>
   # chỉ cần khi email ghi vnp_Url khác mặc định (sandbox.vnpaytest.vn)
   # VNPAY_PAY_URL=<vnp_Url>
   ```
3. Chạy app, đặt hàng chọn VNPay, thanh toán bằng thẻ test NCB mà VNPay công bố trong tài liệu sandbox.
4. (Tùy chọn) Thử IPN: `ngrok http 8086` rồi khai báo `https://<ngrok-domain>/thanh-toan/vnpay/ipn` trong trang quản trị merchant.
   Chạy localhost không có IPN thì đơn vẫn cập nhật qua Return URL `/checkout/vnpay-return`.

Đơn VNPay chưa thanh toán sau **15 phút** tự hủy (job chạy mỗi phút), hoàn tồn kho, lượt mã giảm giá và AT Pay.
Thử nhanh: `UPDATE don_hang SET han_thanh_toan = NOW() - INTERVAL 1 MINUTE WHERE ma_don_hang = 'DH...';`

## Tài liệu API (Swagger)

- Swagger UI: **http://localhost:8086/swagger-ui.html**
- OpenAPI JSON: http://localhost:8086/v3/api-docs/1-api-json · http://localhost:8086/v3/api-docs/2-web-mvc

Có 2 nhóm (chọn ở ô *Select a definition* góc trên phải):

| Nhóm | Nội dung |
|---|---|
| **1-api-json** | Endpoint trả JSON: trợ lý AI `/chat/**`, theo dõi hành vi `/tracking/su-kien`, AJAX lưu nội dung sản phẩm (admin) |
| **2-web-mvc** | Toàn bộ endpoint trang web Thymeleaf (GET trả HTML, form POST → redirect) |

Lưu ý khi thử API: đăng nhập trên trình duyệt trước để có cookie `ACCESS_TOKEN`; mọi request POST cần tham số CSRF `_csrf` (Spring Security bật CSRF).

## Chạy test

```bash
./mvnw test
```

- Unit test tầng Service (JUnit 5 + Mockito, không cần CSDL) — vd `KhuyenMaiServiceTest`
- Test tầng Controller (`@WebMvcTest` + MockMvc + Spring Security Test) — vd `AuthControllerTest`
- `SmartphoneApplicationTests` (context load) cần CSDL đang chạy (`docker compose up -d`)

## Cấu hình (tùy chọn)

Mặc định app và `docker-compose.yml` dùng cùng giá trị, **không cần sửa gì**. Muốn đổi cổng/mật khẩu hoặc bật trợ lý AI / gửi email:

```bash
cp .env.example .env   # rồi sửa .env
```

| Biến | Mặc định | Ý nghĩa |
|---|---|---|
| `DB_PORT`, `DB_PASSWORD` | `3306`, `sapassword` | MariaDB (user `root`, database `dien_thoai_shop`) |
| `MONGO_PORT` · `REDIS_PORT` · `PGVECTOR_PORT` | `27017` · `6379` · `5433` | Cổng các CSDL còn lại |
| `GEMINI_API_KEY` | _(trống)_ | Bật trợ lý AI. Không có thì khung chat báo "đang bận", web vẫn chạy bình thường |
| `VNPAY_MOCK`, `VNPAY_TMN_CODE`, `VNPAY_HASH_SECRET` | `true`, _(trống)_, _(trống)_ | Cổng VNPay giả lập hoặc sandbox thật (xem mục *Thanh toán VNPay*) |
| `MAIL_USERNAME`, `MAIL_APP_PASSWORD` | _(trống)_ | Gmail App Password để gửi email kích hoạt tài khoản, xác nhận đơn, đổi/trả |

Cả `docker compose` và Spring Boot đều đọc file `.env`.

## Cấu trúc thư mục

```
smartphone/
├── data/                       # Script CSDL (docker tự nạp lần đầu)
│   ├── mariadb_1_tao_bang.sql      #   MariaDB: tạo database + bảng (chạy trước)
│   ├── mariadb_2_du_lieu_mau.sql   #   MariaDB: dữ liệu mẫu (chạy sau)
│   └── mongodb_du_lieu_mau.js      #   MongoDB: tạo collection + dữ liệu mẫu
├── docker/pgvector-init.sql    # bảng vector cho trợ lý AI
├── docker-compose.yml          # MariaDB + MongoDB + Redis + pgvector
├── src/main/java/fit/iuh/smartphone/
│   ├── entity/  repository/    # JPA entity + repository (MariaDB), document (MongoDB)
│   ├── service/                # nghiệp vụ, chia theo khachhang/ quantri/ chung/
│   ├── controller/             # @Controller: khachhang/ (Guest+Customer), quantri/ (Admin)
│   ├── security/               # SecurityConfig, JwtService, JwtAuthenticationFilter
│   └── config/                 # cấu hình: OpenAPI, upload, seed-dev, scheduling...
├── src/main/resources/
│   ├── application.properties
│   └── templates/              # Thymeleaf: shop/ account/ checkout/ auth/ admin/ fragments/
└── src/test/java/              # unit test service + test controller
```

## Không dùng Docker?

Cài MariaDB 11.7+, MongoDB, Redis rồi nạp dữ liệu thủ công (mật khẩu root MariaDB phải khớp `DB_PASSWORD`):

```bash
mysql -uroot -psapassword < data/mariadb_1_tao_bang.sql
mysql -uroot -psapassword dien_thoai_shop < data/mariadb_2_du_lieu_mau.sql
mongosh "mongodb://localhost:27017" data/mongodb_du_lieu_mau.js
```

pgvector chỉ cần cho trợ lý AI.

## Xử lý sự cố

| Lỗi | Cách xử lý |
|---|---|
| `port is already allocated` khi `docker compose up` | Máy đã có MySQL/Mongo/Redis chạy sẵn. Tắt chúng đi, hoặc đổi cổng trong `.env` (vd `DB_PORT=13306`) |
| Muốn nạp lại dữ liệu mẫu từ đầu | `docker compose down -v && docker compose up -d --wait` (xóa volume → script `data/` chạy lại) |
| Đăng nhập tài khoản demo báo sai mật khẩu | Chưa chạy lần nào với `-Dspring-boot.run.profiles=seed-dev` (bước 3) |
| `./mvnw: Permission denied` | `chmod +x mvnw` |
