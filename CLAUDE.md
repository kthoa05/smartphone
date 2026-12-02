# CLAUDE.md — Hướng dẫn cho agent làm việc trên dự án này

> File này để **agent AI (và người) mở dự án lần sau hiểu ngay cần làm gì**. Đọc hết trước khi code.
> Cập nhật file này khi cấu trúc / quyết định lớn thay đổi.

---

## 0. TL;DR — Đây là dự án gì

Website **thương mại điện tử bán điện thoại** (đồ án môn Lập trình Web / WWW), viết bằng
**Spring Boot (MVC + Thymeleaf server-side rendering)**, không phải SPA/React.

- **Actor:** Guest (khách vãng lai) · Customer (khách đã đăng nhập) · Admin (quản trị).
- **3 database:** MariaDB/MySQL (nguồn sự thật) + MongoDB (nội dung sản phẩm, log) + Redis (giỏ hàng, khóa đăng nhập, TTL).
- **Trạng thái hiện tại:** đã dựng **base code** cho *đăng nhập / đăng xuất / đăng ký / trang chủ* của 2 nhóm actor (Guest+Customer và Admin). Phần còn lại (giỏ hàng, đặt hàng, đổi/trả, admin CRUD, thống kê...) **chưa làm** — xem mục 8.

> ⚠️ **Quan trọng:** Đây là dự án **Spring Boot thuần**. 
> Ở đây theo chuẩn Spring: `@Controller`/`@Service`/`@Repository`, JPA, Thymeleaf, Spring Security.

---

## 1. Stack & môi trường

| Thành phần | Giá trị |
|---|---|
| Java | **17** (máy có sẵn 17 + 21; dự án chốt 17) |
| Build | Maven (`./mvnw`) |
| Framework | **Spring Boot 3.5.x**, packaging **war** (có `ServletInitializer`) |
| View | Thymeleaf + Tailwind CSS (CDN) + Material Symbols |
| Security | Spring Security 6 + JWT trong **cookie HttpOnly** (theo PDF hướng dẫn) |
| SQL DB | MySQL 9.x / MariaDB — database `dien_thoai_shop`, port 3306, user `root` / pass `sapassword` |
| Doc DB | MongoDB 8.x — database `dien_thoai_shop`, `mongodb://localhost:27017` |
| Cache | Redis 7.x — `localhost:6379` |
| Group / package | `fit.iuh` / `fit.iuh.smartphone` |

Cách khuyến nghị (máy mới / giảng viên): `docker compose up -d --wait` — dựng MariaDB + MongoDB + Redis + pgvector và tự nạp `data/` lần đầu
(nạp lại: `docker compose down -v`). Cổng/mật khẩu đổi qua `.env` (mẫu `.env.example`). Hướng dẫn cho người: `README.md`.
Swagger UI: `/swagger-ui.html` (`config/hethong/OpenApiConfig`, nhóm `1-api-json` và `2-web-mvc`).

Máy dev hiện tại: các DB **đang chạy local** và **đã nạp seed** (xem `data/`). Nếu cần nạp lại thủ công:
```bash
mysql -uroot -psapassword < data/mariadb_1_tao_bang.sql      # tạo DB + bảng
mysql -uroot -psapassword dien_thoai_shop < data/mariadb_2_du_lieu_mau.sql
mongosh "mongodb://localhost:27017" data/mongodb_du_lieu_mau.js
```

### Chạy app
```bash
./mvnw spring-boot:run
# mở http://localhost:8086
```

---

## 2. Bản đồ thư mục

```
smartphone/
├── CLAUDE.md                      # file này
├── pom.xml
├── docs/                          # ⚠️ KHÔNG commit (chỉ có ở máy local)
│   ├── nghiepvu/Dac_ta_he_thong.txt     # ĐẶC TẢ NGHIỆP VỤ (đọc kỹ, nguồn chân lý về yêu cầu)
│   ├── nghiepvu/www.jpg, mo-hinh-use-case/   # sơ đồ use-case
│   ├── class-diagram/                   # class diagram
│   └── huong-dan-eshop-spring-boot-maven.pdf  # PDF hướng dẫn code eShop (tham khảo cách làm)
├── data/                          # docker compose tự nạp lần đầu
│   ├── mariadb_1_tao_bang.sql           # schema MariaDB — nguồn chân lý về CSDL
│   ├── mariadb_2_du_lieu_mau.sql        # seed MariaDB (dữ liệu mẫu, mốc 'hiện tại' = 2026-10-28)
│   └── mongodb_du_lieu_mau.js           # seed MongoDB (san_pham_noi_dung, audit_log, ...)
├── docker/pgvector-init.sql       # bảng vector_store (768 chiều) cho Spring AI + pgvector
├── docker-compose.yml, .env.example
├── postman/                       # collection + environment Postman theo actor (Admin/Guest/Customer)
└── src/main/
    ├── java/fit/iuh/smartphone/
    │   ├── SmartphoneApplication.java   # @SpringBootApplication
    │   ├── ServletInitializer.java      # cho war
    │   ├── entity/                      # JPA entity (map bảng MariaDB) + enum
    │   ├── repository/                  # Spring Data JPA repositories (+ Mongo)
    │   ├── service/                     # business logic
    │   ├── security/                    # SecurityConfig, JwtService, filter, UserDetails
    │   ├── controller/                  # @Controller cho web (storefront)
    │   ├── controller/admin/            # @Controller cho /admin/**
    │   └── config/                      # seed-dev runner, ...
    └── resources/
        ├── application.properties
        └── templates/                   # Thymeleaf
            ├── fragments/               # layout dùng chung (customer + admin)
            ├── shop/                    # trang khách: home, ...
            ├── auth/                    # login, admin-login, register
            ├── admin/                   # dashboard, ...
            └── error/403.html
```

---

## 3. Actor & phân quyền (từ đặc tả + use-case)

| URL | Guest | Customer | Admin |
|---|:--:|:--:|:--:|
| `/`, `/products/**` (xem, tìm, lọc, chi tiết, so sánh) | ✅ | ✅ | ✅ |
| `/cart/**` (giỏ — lưu Session/Redis, không lưu DB) | ✅ | ✅ | – |
| `/register` | ✅ | – | – |
| `/login` (customer) · `/admin/login` (admin) | ✅ | – | – |
| `/checkout`, `/orders/**`, hồ sơ, đổi/trả, đánh giá | ❌→login | ✅ | – |
| `/admin/**` (dashboard, CRUD sp/danh mục/đơn/voucher/hạng, thống kê) | ❌ | ❌ 403 | ✅ |

- `tai_khoan.vai_tro` ∈ {`CUSTOMER`, `ADMIN`} → authority `ROLE_CUSTOMER` / `ROLE_ADMIN`. Guest = anonymous `ROLE_GUEST`.
- Sau login: **ADMIN → `/admin`**, **CUSTOMER → `/`**.
- Đăng nhập dùng **email + mật khẩu** (không phải username).

Chức năng đầy đủ của từng actor: đọc `docs/nghiepvu/Dac_ta_he_thong.txt` mục 2.2 / 2.3 / 2.4.

---

## 4. Kiến trúc 3 DB — quy tắc BẮT BUỘC nhớ


- **MariaDB = nguồn sự thật** cho tiền, tồn kho, đơn, tài khoản, khuyến mãi. Chỉ MariaDB có `@Transactional`.
- **MongoDB** = nội dung sản phẩm (`san_pham_noi_dung`: mô tả, thông số, ảnh), log (audit, chat).
  Liên kết: `san_pham_noi_dung.sanPhamId = san_pham.id` (không có FK thật giữa 2 DB).
- **Redis** = dữ liệu tạm có TTL: `cart:{sessionId}` (giỏ), `auth:fail:{email}` / `auth:lock:{email}` (khóa 5-lần-sai),
  `activate:{token}` (kích hoạt email).
- **Thứ tự ghi:** MariaDB trước (trong transaction) → sau khi commit mới ghi Mongo/Redis
  (vd `@TransactionalEventListener(AFTER_COMMIT)` hoặc bảng `outbox_event`). Mongo/Redis KHÔNG rollback theo Maria.
- Gộp dữ liệu nhiều DB ở **tầng service** (vd `ProductDetailService`), không ở controller/repository.
- **Không tin giá/tồn từ Redis/cache** khi đặt hàng — luôn đọc lại MariaDB.
- **Không nhận `khach_hang_id` / `san_pham_id` từ request** — suy ra từ JWT và từ đơn hàng.
- **Không xóa cứng** sản phẩm đã bán / tài khoản / đơn — chỉ đổi trạng thái (`DA_AN`, `BI_KHOA`, `DA_HUY`).

---

## 5. Lược đồ dữ liệu (các bảng chính)

Nguồn chân lý: `data/mariadb_1_tao_bang.sql`. Tên bảng/cột **tiếng Việt không dấu**. Entity map 1-1 theo tên đó.

- `tai_khoan` (id, email UK, so_dien_thoai UK, mat_khau_hash, ho_ten, vai_tro, trang_thai, da_kich_hoat, ...)
  - `quan_tri_vien` (tai_khoan_id PK→tai_khoan, ma_admin) — hồ sơ Admin
  - `khach_hang` (tai_khoan_id PK→tai_khoan, ma_khach_hang, hang_id→hang_thanh_vien, tong_tien_12_thang, la_sinh_vien, ...) — hồ sơ Customer
  - `dia_chi_giao_hang` (khach_hang_id→khach_hang, ... , la_mac_dinh)
- `hang_thanh_vien` (DONG/BAC/VANG/KIM_CUONG theo `tong_tien_toi_thieu`)
- `thuong_hieu`, `danh_muc` (cây cha–con)
- `san_pham` (thuong_hieu_id, danh_muc_id, phan_loai ENTRY_LEVEL/MID_RANGE/FLAGSHIP, trang_thai NHAP/DANG_BAN/DA_AN, diem_danh_gia_tb, noi_dung_id→Mongo)
  - `phien_ban_san_pham` (san_pham_id, sku UK, mau_sac, ram, dung_luong, gia, gia_giam, so_luong_ton, version) — **giá & tồn ở đây**; "giá cơ bản" = min(gia) các phiên bản
- `khuyen_mai` + `khuyen_mai_san_pham`
- `don_hang` → `chi_tiet_don_hang` → `phien_ban_san_pham`; `lich_su_trang_thai_don_hang`; `thanh_toan`
- `yeu_cau_doi_tra` (+`yeu_cau_hinh_anh`), `danh_gia`
- `thong_ke_ngay`, `outbox_event`

MongoDB collections: `san_pham_noi_dung`, `audit_log`, `payment_gateway_log`, `chat_session`, `chat_message`, `bao_cao_xuat`.

---

## 6. Design system UI — "AT Mobile"

Tóm tắt token (đã nhúng vào Tailwind config; file DESIGN.md gốc từ Google Stitch không còn trong repo):

- **Màu:** `primary #006194`, `on-primary #fff`, nền `background/surface #f7f9fb`, card `surface-container-lowest #ffffff`,
  `surface-container-low #f2f4f6`, chữ `on-surface #191c1e` / `on-surface-variant #3f4850`, viền `outline-variant #bfc7d2`,
  nhấn vàng (Edu/VIP) `tertiary-fixed #ffddb8` + `tertiary #825100`, lỗi `error #ba1a1a`.
  Nút giao dịch chính dùng nền navy đậm `on-secondary-fixed #131b2e`.
- **Font:** tiêu đề **Plus Jakarta Sans**, body/số **Inter**. Số tiền/thông số dùng tabular.
- **Bo góc:** card `rounded-2xl` (1rem–1.5rem), nút/pill `rounded-full`, input `rounded-xl/lg`.
- **Icon:** Material Symbols Outlined.
- Layout khách: header (top-bar hotline + search + giỏ + đăng nhập) → nav danh mục → hero → lưới sản phẩm (sidebar filter trái) → footer.
- Layout admin: sidebar trái cố định `w-64` + topbar + nội dung; nhóm menu: Tổng quan / Quản lý bán hàng / Khách hàng & Hội viên / Khuyến mãi / Hệ thống.

- **Dark mode (feat 039):** màu Tailwind ở 2 layout khai báo `rgb(var(--c-<tên>) / <alpha-value>)`, giá trị sáng/tối nằm trong
  `static/css/dark-mode.css` (`:root` / `html.dark`). `static/js/theme.js` + nút `[data-theme-toggle]` (navbar khách, topbar admin)
  lưu `localStorage atm-theme`; chưa chọn thì theo máy. Thêm màu mới vào Tailwind config thì phải thêm biến `--c-...` cả 2 chế độ;
  lớp màu cố định (`bg-white`, `text-slate-*`, `bg-[#...]`) cần thêm luật ghi đè trong `dark-mode.css`.

Fragment layout dùng lại đặt ở `templates/fragments/` — thêm trang mới thì `th:replace` các fragment này.

---

## 7. Auth — base code đã dựng thế nào

- `TaiKhoan` implement nguồn cho `UserDetails` qua `CustomUserDetailsService` (tra theo **email**).
  authority = `ROLE_` + `vai_tro`. `enabled` = `da_kich_hoat && trang_thai == HOAT_DONG`.
- `JwtService` ký JWT (HS256), để trong cookie `ACCESS_TOKEN` (HttpOnly). `JwtAuthenticationFilter` đọc cookie/Bearer.
- `SecurityConfig`: permit `/`, `/products/**`, `/login`, `/admin/login`, `/register`, static; `/admin/**` = `ROLE_ADMIN`;
  còn lại theo bảng mục 3. Logout = POST `/logout` (xóa cookie + session).
- **Tài khoản demo** (chạy khi bật profile `seed-dev` — xem mục dưới): mật khẩu được đặt lại về giá trị đã biết.

> ⚠️ **Mật khẩu seed gốc không biết** (chỉ có hash BCrypt trong `mariadb_2_du_lieu_mau.sql`, không có plaintext).
> Để test login, chạy app **1 lần** với profile `seed-dev`:
> ```bash
> ./mvnw spring-boot:run -Dspring-boot.run.profiles=seed-dev
> ```
> Runner `DevSeedConfig` sẽ đặt lại mật khẩu cho 2 tài khoản demo bằng encoder của app:
> - Admin: `admin@dienthoai.vn`  — mật khẩu: `Password@123`
> - Customer: `linh.vu@example.com` — mật khẩu: `Password@123`
> Chạy xong tắt đi, chạy lại bình thường (không có profile) để dùng.

### Khác biệt base vs đặc tả (đã đơn giản hóa, cần bổ sung sau)
- **Đăng ký → email kích hoạt (đã làm):** tài khoản tạo với `da_kich_hoat = false`; sau khi transaction commit,
  `KichHoatTaiKhoanService` lưu `activate:{sha256(token)}` → taiKhoanId (TTL `app.kich-hoat.han-gio`, mặc định 24h) và gửi mail
  `email/kich-hoat`. GET `/kich-hoat?token=` bật kích hoạt (token dùng 1 lần); POST `/kich-hoat/gui-lai` gửi lại (60s/lần).
  Chưa có `MAIL_USERNAME` → in link ra log `[DEV]`.
- **Khóa 5-lần-sai (đã làm):** `GioiHanDangNhapService` — sai mật khẩu (`BadCredentialsException`) thì `INCR auth:fail:{email}`
  (TTL 15 phút); đủ 5 lần → `auth:lock:{email}` TTL 15 phút, xóa bộ đếm. Đang khóa thì `AuthController` không gọi xác thực.
  Đăng nhập đúng xóa bộ đếm. Áp dụng cho cả `/login` và `/admin/login`. Redis lỗi → bỏ qua giới hạn (fail-open).
  Cấu hình `app.dang-nhap.so-lan-sai-toi-da`, `app.dang-nhap.khoa-phut`.
- **Giỏ hàng sau đăng nhập:** giỏ là `cart:{sessionId}`; đăng nhập không đổi session nên giỏ giữ nguyên (đã thử).
- **Tài khoản `BI_KHOA`:** base chặn login + hiện lý do (đã có cột `ly_do_khoa`).

---

## 8. Việc đã làm & chưa làm (roadmap)

> 📋 **Checklist tiến độ:** artifact "Việc cần làm đồ án" (https://claude.ai/artifact/JPGAx9fsNuUAPST91nAA69) — 2 tab *Việc cần làm* / *Tính năng*.
> Làm xong việc nào thì thêm id việc vào mảng `DA_LAM` trong trang rồi republish.

### ✅ Đã có (base)
- Cấu hình pom + 3 DB + security.
- Entity/repo cho auth + catalog (tai_khoan, khach_hang, quan_tri_vien, hang_thanh_vien, thuong_hieu, danh_muc, san_pham, phien_ban_san_pham + nội dung Mongo).
- Login (customer + admin), logout, register.
- Trang chủ khách (lưới sản phẩm thật từ seed, header/footer AT Mobile).
- Trang dashboard admin (shell sidebar + vài KPI đọc từ DB).
- **Đặt hàng COD + VNPay** (`CheckoutController`, `DatHangService`, `KhuyenMaiService`, `GioHangService`):
  giỏ → `/checkout`, hoặc nút Mua ngay (`/cart/mua-ngay/{sanPhamId}`) → `/checkout/mua-ngay` (lưu riêng trong Session, không đụng giỏ)
  → sửa SL, sổ địa chỉ / địa chỉ mới, voucher → tạo đơn 1 transaction (tính lại giá, trừ tồn + lượt mã bằng UPDATE có điều kiện, lịch sử, outbox `ORDER_CREATED`).
  **VNPay (đặc tả 2.3.2, khôi phục ở feat 036):** `VnPayService` (ký/kiểm HMAC-SHA512, số tiền = `tienCanThu` sau AT Pay),
  `VnPayIpnController` (`/thanh-toan/vnpay/ipn`, permitAll), `/checkout/vnpay-return`, `/checkout/cho-thanh-toan/{ma}` (thanh toán lại),
  `HuyDonQuaHanJob` (mỗi phút hủy đơn VNPay quá `han_thanh_toan` 15 phút, hoàn tồn + mã + AT Pay). Mỗi lần thanh toán = 1 dòng
  `thanh_toan` (`ma_tham_chieu = DH...T{lần}`). `VNPAY_MOCK=true` (mặc định) dùng cổng giả lập `/checkout/vnpay-mock`;
  sandbox thật đặt `VNPAY_MOCK=false` + `VNPAY_TMN_CODE` + `VNPAY_HASH_SECRET` trong `.env`. Admin không xác nhận được đơn VNPay chưa trả.
- **Hạng thành viên** (`HangThanhVienService`, `TinhHangThanhVienJob`): tính lại lúc 00:05 mỗi ngày và khi khởi động. Luồng admin đổi đơn sang `DA_GIAO` phải đặt `DA_THANH_TOAN` + `ngay_giao` rồi gọi `tinhLaiHang()`.
- **Thống kê admin** (`AdminReportsController`, `AdminReportService`): 4 tab `/admin/thong-ke/{don-hang|doanh-thu|ban-chay|khach-hang}`.
  Tab `khach-hang` (feat 037): khách mới theo kỳ (`tai_khoan.ngay_tao`), khách theo hạng (gồm hạng 0 khách), yêu cầu đổi/trả theo
  loại/trạng thái + tiền đã hoàn. **Xuất báo cáo** `GET /admin/thong-ke/xuat?loai=...` (`XuatBaoCaoService`): CSV UTF-8 có BOM,
  loại `don-hang|doanh-thu|ban-chay|khach-hang|tong-hop`; ô bắt đầu bằng `= + - @` thêm `'` để chống chèn công thức Excel.

- **Chất lượng mã (feat 038):** `ApiExceptionHandler` (`@RestControllerAdvice` cho `@RestController`: 400/404/405/409/500, body
  `{thoiDiem, trangThai, loi, duongDan, chiTiet}`); trang `error/404.html`, `error/5xx.html`. Admin khuyến mãi / tài khoản / đánh giá:
  lọc + phân trang 20 dòng trong CSDL (`timChoAdmin`), trả DTO `dto/quantri/kinhdoanh/*View`; form `@Valid`
  (`KhuyenMaiForm`, `HangThanhVienForm`, `TaoTaiKhoanForm`, `PhienBanForm`, `DanhMucForm`). Postman có folder ca lỗi cho 3 actor.

- **Ẩn phụ kiện (feat 040):** đề tài là website *bán điện thoại* nên 9 sản phẩm phụ kiện (SP040–SP048) để `DA_AN` và 4 danh mục
  Phụ kiện / Sạc & cáp / Ốp lưng / Tai nghe (id 10–13) để `hien_thi = 0` trong `mariadb_2_du_lieu_mau.sql`. **Ẩn, không xóa**: 108 đơn cũ
  và các đánh giá vẫn tham chiếu tới chúng. Muốn bán lại: admin bật hiển thị danh mục + đổi trạng thái sản phẩm. Ảnh Cloudinary vẫn giữ.

- **Danh mục theo dòng máy (feat 043):** danh mục con của "Điện thoại" chia theo **dòng máy**, không theo hãng, để khác bảng `thuong_hieu`:
  Samsung → Galaxy S / Galaxy Z (máy gập) / Galaxy A; Xiaomi → Xiaomi / Redmi & POCO; OPPO → OPPO Find / OPPO Reno (id mới 14–17).
  Navbar chỉ có hàng **Danh mục** lấy từ `menuDanhMucs` (`CustomerMenuService`, sắp theo tên, lọc `?dm={id}`); lọc theo hãng nằm ở bộ lọc trang sản phẩm.

> Phần lớn chức năng Guest/Customer/Admin theo đặc tả đã có (giỏ, đặt hàng, đơn, đánh giá, đổi/trả, hạng, Edu, admin CRUD, thống kê).

### ⏳ Chưa làm (đối chiếu đặc tả, cập nhật 02/12/2026)
1. **Admin làm ngược đặc tả 2.4.2 / 2.3.6:** `AdminBusinessService.suaTaiKhoan` vẫn cho admin sửa họ tên, SĐT và chỉnh tay hạng khách → bỏ, chỉ giữ xác minh Edu.
2. **Admin 2.4.2:** trang chi tiết tài khoản khách (địa chỉ, hạng, chi tiêu 12 tháng, lịch sử đơn).
3. **Admin 2.4.1:** xóa hẳn sản phẩm chưa từng bán (hiện chỉ có Ẩn).
4. **Admin sản phẩm:** `AdminCatalogController.dsSanPham` còn `findAll()` + lọc trong bộ nhớ, gọi repository trực tiếp → chuyển sang service + phân trang như các trang admin khác.
5. Hồ sơ nộp: nhật ký AI, báo cáo tự đánh giá (xem checklist).

> Cách làm từng phần: tham khảo `docs/huong-dan-eshop-spring-boot-maven.pdf`
> (Phần 1 CRUD, Phần 2 giỏ hàng/thanh toán, Phần 3 Security+JWT) — nhưng **tuân theo schema & nghiệp vụ của dự án này**, không copy nguyên eShop (schema khác, tiếng Việt, 3 DB).

---

## 9. Quy ước code
- Package theo lớp: `entity/ repository/ service/ security/ controller/ controller.admin/ config/`.
- Entity + enum đặt tên **theo bảng trong `mariadb_1_tao_bang.sql`** (vd `TaiKhoan`, `PhienBanSanPham`, enum `VaiTro`).
- Biến local ưu tiên `var` (giữ explicit type cho field, tham số, kiểu trả về) — theo thói quen chủ dự án.
- Dùng `@Getter/@Setter` của Lombok cho entity (tránh `@Data` với quan hệ).
- Tiền: `DECIMAL(15,0)` (VND, không phần lẻ) → Java `BigDecimal`/`long`. Ngày: `LocalDateTime`.
- Không in/không export `mat_khau_hash` ra bất kỳ đâu.
