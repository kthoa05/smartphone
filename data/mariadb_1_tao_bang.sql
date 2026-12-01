-- =====================================================================
-- Schema MariaDB 11.7+  -  He thong ban dien thoai truc tuyen
-- Sinh tu erd_mariadb.dbml. Chay truoc mariadb_2_du_lieu_mau.sql
-- =====================================================================
CREATE DATABASE IF NOT EXISTS `dien_thoai_shop` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE `dien_thoai_shop`;
SET NAMES utf8mb4;

CREATE TABLE `tai_khoan` (
  `id` bigint PRIMARY KEY AUTO_INCREMENT,
  `email` varchar(150) UNIQUE NOT NULL,
  `so_dien_thoai` varchar(20) UNIQUE NOT NULL,
  `mat_khau_hash` varchar(255) NOT NULL COMMENT 'BCrypt/Argon2, khong bao gio xuat ra',
  `ho_ten` varchar(150) NOT NULL,
  `vai_tro` ENUM ('CUSTOMER', 'ADMIN') NOT NULL,
  `trang_thai` ENUM ('HOAT_DONG', 'BI_KHOA') NOT NULL DEFAULT 'HOAT_DONG',
  `da_kich_hoat` boolean NOT NULL DEFAULT false COMMENT 'Chi dang nhap duoc sau khi bam link email',
  `ly_do_khoa` varchar(500),
  `ngay_khoa` datetime,
  `nguoi_khoa_id` bigint COMMENT 'Admin da khoa; chi duoc khoa tai khoan CUSTOMER',
  `ngay_tao` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `ngay_cap_nhat` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `quan_tri_vien` (
  `tai_khoan_id` bigint PRIMARY KEY,
  `ma_admin` varchar(30) UNIQUE NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `khach_hang` (
  `tai_khoan_id` bigint PRIMARY KEY,
  `ma_khach_hang` varchar(30) UNIQUE NOT NULL,
  `hang_id` int NOT NULL COMMENT 'Hang hien tai; tinh lai moi ngay + khi giao thanh cong',
  `tong_tien_12_thang` decimal(15,0) NOT NULL DEFAULT 0 COMMENT 'Cache; da tru tien hoan, bo don huy',
  `ngay_tinh_hang` datetime,
  `la_sinh_vien` boolean NOT NULL DEFAULT false,
  `email_sinh_vien` varchar(150),
  `ngay_xac_minh_sinh_vien` datetime,
  `nguoi_xac_minh_id` bigint COMMENT 'Admin xac minh (theo dac ta 2.4.5)'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `dia_chi_giao_hang` (
  `id` bigint PRIMARY KEY AUTO_INCREMENT,
  `khach_hang_id` bigint NOT NULL,
  `ten_nguoi_nhan` varchar(150) NOT NULL,
  `so_dien_thoai` varchar(20) NOT NULL,
  `dia_chi_cu_the` varchar(255) NOT NULL COMMENT 'So nha, duong',
  `phuong_xa` varchar(100) NOT NULL,
  `tinh_thanh` varchar(100) NOT NULL,
  `loai_dia_chi` ENUM ('NHA_RIENG', 'VAN_PHONG', 'KHAC') NOT NULL DEFAULT 'NHA_RIENG',
  `la_mac_dinh` boolean NOT NULL DEFAULT false,
  `mac_dinh_key` bigint GENERATED ALWAYS AS (IF(`la_mac_dinh`, `khach_hang_id`, NULL)) VIRTUAL COMMENT 'Moi khach chi 1 dia chi mac dinh (UNIQUE)'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `hang_thanh_vien` (
  `id` int PRIMARY KEY AUTO_INCREMENT,
  `ma_hang` varchar(20) UNIQUE NOT NULL COMMENT 'DONG, BAC, VANG, KIM_CUONG',
  `ten_hang` varchar(50) NOT NULL,
  `thu_tu` int UNIQUE NOT NULL COMMENT 'Khoang cua hang = [tong_tien_toi_thieu, tong_tien_toi_thieu cua hang ke tiep)',
  `tong_tien_toi_thieu` decimal(15,0) NOT NULL,
  `mo_ta_quyen_loi` varchar(1000)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `thuong_hieu` (
  `id` int PRIMARY KEY AUTO_INCREMENT,
  `ten_thuong_hieu` varchar(100) UNIQUE NOT NULL,
  `logo_url` varchar(500)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `danh_muc` (
  `id` int PRIMARY KEY AUTO_INCREMENT,
  `danh_muc_cha_id` int,
  `ten_danh_muc` varchar(150) NOT NULL,
  `mo_ta` varchar(1000),
  `hien_thi` boolean NOT NULL DEFAULT true,
  `ngay_tao` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `ngay_cap_nhat` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `san_pham` (
  `id` bigint PRIMARY KEY AUTO_INCREMENT,
  `ma_san_pham` varchar(30) UNIQUE NOT NULL,
  `ten_san_pham` varchar(255) NOT NULL,
  `thuong_hieu_id` int NOT NULL,
  `danh_muc_id` int NOT NULL,
  `phan_loai` ENUM ('ENTRY_LEVEL', 'MID_RANGE', 'FLAGSHIP') COMMENT 'NULL voi phu kien',
  `trang_thai` ENUM ('NHAP', 'DANG_BAN', 'DA_AN') NOT NULL DEFAULT 'NHAP' COMMENT 'San pham da ban chi duoc an (DA_AN), khong xoa',
  `diem_danh_gia_tb` decimal(3,2) NOT NULL DEFAULT 0,
  `so_danh_gia` int NOT NULL DEFAULT 0,
  `noi_dung_id` varchar(24) COMMENT 'ObjectId cua document san_pham_noi_dung (MongoDB): mo ta, thong so, hinh anh',
  `ngay_tao` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `ngay_cap_nhat` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `phien_ban_san_pham` (
  `id` bigint PRIMARY KEY AUTO_INCREMENT,
  `san_pham_id` bigint NOT NULL,
  `sku` varchar(50) UNIQUE NOT NULL,
  `mau_sac` varchar(50) NOT NULL,
  `ram` varchar(20) COMMENT 'NULL voi phu kien',
  `dung_luong` varchar(20) COMMENT 'NULL voi phu kien',
  `gia` decimal(15,0) NOT NULL,
  `gia_giam` decimal(15,0) COMMENT 'Gia khuyen mai cua phien ban (khac voucher)',
  `so_luong_ton` int NOT NULL DEFAULT 0 COMMENT 'CHECK >= 0',
  `dang_ban` boolean NOT NULL DEFAULT true,
  `version` int NOT NULL DEFAULT 0 COMMENT 'Optimistic lock khi tru/cong ton'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `khuyen_mai` (
  `id` bigint PRIMARY KEY AUTO_INCREMENT,
  `ma_khuyen_mai` varchar(50) UNIQUE NOT NULL,
  `ten_khuyen_mai` varchar(200) NOT NULL,
  `mo_ta` varchar(1000),
  `loai_giam` ENUM ('PHAN_TRAM', 'SO_TIEN') NOT NULL,
  `gia_tri_giam` decimal(15,2) NOT NULL,
  `giam_toi_da` decimal(15,0),
  `don_toi_thieu` decimal(15,0) NOT NULL DEFAULT 0,
  `so_luot_toi_da` int NOT NULL,
  `so_luot_moi_khach` int NOT NULL DEFAULT 1,
  `so_luot_da_dung` int NOT NULL DEFAULT 0,
  `hang_toi_thieu_id` int COMMENT 'Hang thanh vien toi thieu duoc dung (NULL = moi hang)',
  `chi_cho_sinh_vien` boolean NOT NULL DEFAULT false,
  `chi_don_dau_tien` boolean NOT NULL DEFAULT false,
  `trang_thai` ENUM ('DANG_CHAY', 'TAM_NGUNG', 'HET_HAN') NOT NULL DEFAULT 'DANG_CHAY',
  `ngay_bat_dau` datetime NOT NULL,
  `ngay_ket_thuc` datetime NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `khuyen_mai_san_pham` (
  `khuyen_mai_id` bigint NOT NULL,
  `san_pham_id` bigint NOT NULL,
  PRIMARY KEY (`khuyen_mai_id`, `san_pham_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `don_hang` (
  `id` bigint PRIMARY KEY AUTO_INCREMENT,
  `ma_don_hang` varchar(30) UNIQUE NOT NULL,
  `khach_hang_id` bigint NOT NULL,
  `khuyen_mai_id` bigint COMMENT 'Toi da 1 ma / don',
  `nguon_dat` ENUM ('WEB', 'CHATBOT') NOT NULL DEFAULT 'WEB',
  `ngay_lap` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `ten_nguoi_nhan` varchar(150) NOT NULL COMMENT 'Snapshot dia chi luc dat',
  `so_dien_thoai_nhan` varchar(20) NOT NULL,
  `dia_chi_giao` varchar(500) NOT NULL,
  `ghi_chu` varchar(500),
  `phuong_thuc_thanh_toan` ENUM ('COD', 'VNPAY') NOT NULL,
  `trang_thai` ENUM ('CHO_XAC_NHAN', 'DA_XAC_NHAN', 'DANG_VAN_CHUYEN', 'DA_GIAO', 'DA_HUY') NOT NULL DEFAULT 'CHO_XAC_NHAN',
  `trang_thai_thanh_toan` ENUM ('CHUA_THANH_TOAN', 'DA_THANH_TOAN', 'DA_HOAN_TIEN', 'HOAN_MOT_PHAN') NOT NULL DEFAULT 'CHUA_THANH_TOAN',
  `tong_tien_hang` decimal(15,0) NOT NULL,
  `tien_giam` decimal(15,0) NOT NULL DEFAULT 0,
  `phi_van_chuyen` decimal(15,0) NOT NULL DEFAULT 0,
  `tong_thanh_toan` decimal(15,0) NOT NULL,
  `tien_at_pay` decimal(15,0) NOT NULL DEFAULT 0 COMMENT 'Phan AT Pay tru vao tong_thanh_toan; khach chi tra phan con lai',
  `tong_tien_hoan` decimal(15,0) NOT NULL DEFAULT 0 COMMENT 'Tru vao doanh thu va tong chi tieu 12 thang',
  `han_thanh_toan` datetime COMMENT 'VNPAY: ngay_lap + 15 phut; qua han -> tu huy + hoan ton',
  `ngay_giao` datetime COMMENT 'Ngay giao thanh cong = ngay nhan hang (moc 7 ngay doi/tra)',
  `ly_do_huy` varchar(500),
  `nguoi_huy_id` bigint,
  `ngay_huy` datetime
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `chi_tiet_don_hang` (
  `id` bigint PRIMARY KEY AUTO_INCREMENT,
  `don_hang_id` bigint NOT NULL,
  `phien_ban_id` bigint NOT NULL COMMENT 'NOT NULL: san pham da ban khong bi xoa',
  `ten_san_pham` varchar(255) NOT NULL COMMENT 'Snapshot',
  `nhan_phien_ban` varchar(150) NOT NULL COMMENT 'Snapshot, vd: Den / 8GB / 256GB',
  `so_luong` int NOT NULL,
  `don_gia` decimal(15,0) NOT NULL COMMENT 'Snapshot gia luc dat',
  `giam_gia` decimal(15,0) NOT NULL DEFAULT 0 COMMENT 'Phan voucher phan bo cho dong nay (dung khi tra hang)',
  `thanh_tien` decimal(15,0) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `lich_su_trang_thai_don_hang` (
  `id` bigint PRIMARY KEY AUTO_INCREMENT,
  `don_hang_id` bigint NOT NULL,
  `trang_thai` ENUM ('CHO_XAC_NHAN', 'DA_XAC_NHAN', 'DANG_VAN_CHUYEN', 'DA_GIAO', 'DA_HUY') NOT NULL,
  `ghi_chu` varchar(500),
  `nguoi_cap_nhat_id` bigint COMMENT 'NULL = he thong (tu dong huy)',
  `thoi_gian` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `thanh_toan` (
  `id` bigint PRIMARY KEY AUTO_INCREMENT,
  `don_hang_id` bigint NOT NULL COMMENT '1 don co the nhieu lan thanh toan (VNPay thu lai)',
  `ma_thanh_toan` varchar(40) UNIQUE NOT NULL,
  `ma_tham_chieu` varchar(60) UNIQUE NOT NULL COMMENT 'vnp_TxnRef',
  `ma_giao_dich` varchar(60) COMMENT 'Ma giao dich cong VNPay',
  `so_tien` decimal(15,0) NOT NULL,
  `trang_thai` ENUM ('DANG_CHO', 'THANH_CONG', 'THAT_BAI', 'DA_HOAN_TIEN', 'HOAN_MOT_PHAN') NOT NULL DEFAULT 'DANG_CHO',
  `so_tien_da_hoan` decimal(15,0) NOT NULL DEFAULT 0,
  `ngay_tao` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `ngay_thanh_toan` datetime,
  `ngay_hoan` datetime
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `yeu_cau_doi_tra` (
  `id` bigint PRIMARY KEY AUTO_INCREMENT,
  `ma_yeu_cau` varchar(30) UNIQUE NOT NULL,
  `loai` ENUM ('DOI', 'TRA') NOT NULL,
  `khach_hang_id` bigint NOT NULL,
  `chi_tiet_don_hang_id` bigint NOT NULL,
  `so_luong` int NOT NULL COMMENT 'Tong so luong yeu cau cua 1 dong <= so luong da mua (rang buoc o service)',
  `ly_do` varchar(500) NOT NULL,
  `mo_ta_tinh_trang` varchar(1000),
  `trang_thai` ENUM ('CHO_DUYET', 'DA_DUYET', 'TU_CHOI', 'HOAN_TAT') NOT NULL DEFAULT 'CHO_DUYET',
  `ghi_chu_admin` varchar(500) COMMENT 'Bat buoc khi TU_CHOI',
  `admin_duyet_id` bigint,
  `ngay_gui` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `ngay_duyet` datetime,
  `da_nhan_lai_hang` boolean NOT NULL DEFAULT false,
  `ngay_nhan_lai_hang` datetime,
  `ngay_hoan_tat` datetime,
  `phien_ban_moi_id` bigint,
  `chenh_lech_gia` decimal(15,0),
  `don_hang_thay_the_id` bigint,
  `so_tien_hoan` decimal(15,0),
  `ngay_hoan_tien` datetime
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `yeu_cau_hinh_anh` (
  `id` bigint PRIMARY KEY AUTO_INCREMENT,
  `yeu_cau_id` bigint NOT NULL,
  `url` varchar(500) NOT NULL COMMENT 'Anh minh chung luu o S3/MinIO',
  `thu_tu` int NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `danh_gia` (
  `id` bigint PRIMARY KEY AUTO_INCREMENT,
  `chi_tiet_don_hang_id` bigint UNIQUE NOT NULL COMMENT 'Moi dong don chi danh gia 1 lan',
  `khach_hang_id` bigint NOT NULL,
  `san_pham_id` bigint NOT NULL COMMENT 'Denormalize de truy van nhanh',
  `so_sao` tinyint NOT NULL COMMENT 'CHECK 1..5',
  `binh_luan` varchar(2000),
  `ngay_tao` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `hien_thi` boolean NOT NULL DEFAULT true,
  `ly_do_an` varchar(500),
  `admin_an_id` bigint,
  `ngay_an` datetime
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- AT Pay: vi so du hoan tien tra hang. Moi khach 1 vi, so_du khong am (khong rut ra duoc)
CREATE TABLE `vi_at_pay` (
  `khach_hang_id` bigint PRIMARY KEY,
  `so_du` decimal(15,0) NOT NULL DEFAULT 0,
  `ngay_cap_nhat` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT `chk_vi_at_pay_so_du` CHECK (`so_du` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- So giao dich AT Pay (chi them dong, khong sua/xoa). so_tien luon > 0, chieu tien theo `loai`
CREATE TABLE `giao_dich_at_pay` (
  `id` bigint PRIMARY KEY AUTO_INCREMENT,
  `khach_hang_id` bigint NOT NULL,
  `loai` ENUM ('CONG_TU_TRA_HANG', 'TRU_VAO_DON_HANG', 'HOAN_TU_HUY_DON') NOT NULL,
  `so_tien` decimal(15,0) NOT NULL,
  `so_du_sau` decimal(15,0) NOT NULL COMMENT 'So du ngay sau giao dich nay',
  `yeu_cau_doi_tra_id` bigint COMMENT 'CONG_TU_TRA_HANG: yeu cau tra hang sinh ra khoan tien',
  `don_hang_id` bigint COMMENT 'TRU_VAO_DON_HANG / HOAN_TU_HUY_DON: don lien quan',
  `ghi_chu` varchar(255),
  `ngay_tao` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT `chk_giao_dich_at_pay_so_tien` CHECK (`so_tien` > 0),
  UNIQUE KEY `uq_gd_at_pay_yeu_cau` (`yeu_cau_doi_tra_id`, `loai`),
  UNIQUE KEY `uq_gd_at_pay_don` (`don_hang_id`, `loai`),
  KEY `idx_gd_at_pay_khach_ngay` (`khach_hang_id`, `ngay_tao`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `thong_ke_ngay` (
  `ngay` date PRIMARY KEY,
  `so_don_tao` int NOT NULL DEFAULT 0,
  `so_don_giao_thanh_cong` int NOT NULL DEFAULT 0,
  `so_don_huy` int NOT NULL DEFAULT 0,
  `doanh_thu` decimal(15,0) NOT NULL DEFAULT 0 COMMENT 'Chi don DA_GIAO, da tru tien hoan',
  `so_yeu_cau_doi` int NOT NULL DEFAULT 0,
  `so_yeu_cau_tra` int NOT NULL DEFAULT 0,
  `so_khach_moi` int NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE `outbox_event` (
  `id` bigint PRIMARY KEY AUTO_INCREMENT,
  `aggregate_type` varchar(40) NOT NULL COMMENT 'SAN_PHAM | DON_HANG | DANH_GIA ...',
  `aggregate_id` bigint NOT NULL,
  `event_type` varchar(60) NOT NULL,
  `payload` json NOT NULL,
  `ngay_tao` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `ngay_xu_ly` datetime,
  `so_lan_thu` int NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX `dia_chi_giao_hang_index_0` ON `dia_chi_giao_hang` (`khach_hang_id`);

CREATE UNIQUE INDEX `dia_chi_giao_hang_index_1` ON `dia_chi_giao_hang` (`mac_dinh_key`);

CREATE INDEX `san_pham_index_2` ON `san_pham` (`thuong_hieu_id`, `trang_thai`);

CREATE INDEX `san_pham_index_3` ON `san_pham` (`danh_muc_id`, `trang_thai`);

CREATE INDEX `san_pham_index_4` ON `san_pham` (`ten_san_pham`);

CREATE INDEX `phien_ban_san_pham_index_5` ON `phien_ban_san_pham` (`san_pham_id`);

CREATE INDEX `khuyen_mai_index_6` ON `khuyen_mai` (`trang_thai`, `ngay_bat_dau`, `ngay_ket_thuc`);

CREATE INDEX `don_hang_index_7` ON `don_hang` (`khach_hang_id`, `ngay_lap`);

CREATE INDEX `don_hang_index_8` ON `don_hang` (`trang_thai`, `ngay_lap`);

CREATE INDEX `don_hang_index_9` ON `don_hang` (`trang_thai`, `han_thanh_toan`);

CREATE INDEX `don_hang_index_10` ON `don_hang` (`ngay_giao`);

CREATE INDEX `chi_tiet_don_hang_index_11` ON `chi_tiet_don_hang` (`don_hang_id`);

CREATE INDEX `chi_tiet_don_hang_index_12` ON `chi_tiet_don_hang` (`phien_ban_id`);

CREATE INDEX `lich_su_trang_thai_don_hang_index_13` ON `lich_su_trang_thai_don_hang` (`don_hang_id`, `thoi_gian`);

CREATE INDEX `thanh_toan_index_14` ON `thanh_toan` (`don_hang_id`);

CREATE INDEX `yeu_cau_doi_tra_index_15` ON `yeu_cau_doi_tra` (`trang_thai`, `ngay_gui`);

CREATE INDEX `yeu_cau_doi_tra_index_16` ON `yeu_cau_doi_tra` (`chi_tiet_don_hang_id`);

CREATE INDEX `yeu_cau_doi_tra_index_17` ON `yeu_cau_doi_tra` (`khach_hang_id`);

CREATE INDEX `danh_gia_index_18` ON `danh_gia` (`san_pham_id`, `hien_thi`, `ngay_tao`);

CREATE INDEX `danh_gia_index_19` ON `danh_gia` (`khach_hang_id`);

CREATE INDEX `outbox_event_index_20` ON `outbox_event` (`ngay_xu_ly`, `id`);

ALTER TABLE `tai_khoan` COMMENT = 'Dem dang nhap sai + khoa 15 phut -> Redis (auth:fail / auth:lock). Token kich hoat -> Redis.';

ALTER TABLE `khach_hang` COMMENT = 'Gio hang khong luu o day.';

ALTER TABLE `khuyen_mai_san_pham` COMMENT = 'Khong co dong nao = ap dung toan bo san pham';

ALTER TABLE `thanh_toan` COMMENT = 'Phuong thuc nam o don_hang (bo trung lap). Payload IPN tho -> MongoDB payment_gateway_log.';

ALTER TABLE `thong_ke_ngay` COMMENT = 'Job dem khuya tong hop (MariaDB khong co materialized view)';

ALTER TABLE `outbox_event` COMMENT = 'Ghi cung transaction voi du lieu goc; worker day sang Elasticsearch / vector_store / cache';

ALTER TABLE `quan_tri_vien` ADD FOREIGN KEY (`tai_khoan_id`) REFERENCES `tai_khoan` (`id`);

ALTER TABLE `khach_hang` ADD FOREIGN KEY (`tai_khoan_id`) REFERENCES `tai_khoan` (`id`);

ALTER TABLE `tai_khoan` ADD FOREIGN KEY (`nguoi_khoa_id`) REFERENCES `quan_tri_vien` (`tai_khoan_id`);

ALTER TABLE `khach_hang` ADD FOREIGN KEY (`hang_id`) REFERENCES `hang_thanh_vien` (`id`);

ALTER TABLE `khach_hang` ADD FOREIGN KEY (`nguoi_xac_minh_id`) REFERENCES `quan_tri_vien` (`tai_khoan_id`);

ALTER TABLE `dia_chi_giao_hang` ADD FOREIGN KEY (`khach_hang_id`) REFERENCES `khach_hang` (`tai_khoan_id`) ON DELETE CASCADE;

ALTER TABLE `danh_muc` ADD FOREIGN KEY (`danh_muc_cha_id`) REFERENCES `danh_muc` (`id`);

ALTER TABLE `san_pham` ADD FOREIGN KEY (`thuong_hieu_id`) REFERENCES `thuong_hieu` (`id`);

ALTER TABLE `san_pham` ADD FOREIGN KEY (`danh_muc_id`) REFERENCES `danh_muc` (`id`);

ALTER TABLE `phien_ban_san_pham` ADD FOREIGN KEY (`san_pham_id`) REFERENCES `san_pham` (`id`);

ALTER TABLE `khuyen_mai` ADD FOREIGN KEY (`hang_toi_thieu_id`) REFERENCES `hang_thanh_vien` (`id`);

ALTER TABLE `khuyen_mai_san_pham` ADD FOREIGN KEY (`khuyen_mai_id`) REFERENCES `khuyen_mai` (`id`) ON DELETE CASCADE;

ALTER TABLE `khuyen_mai_san_pham` ADD FOREIGN KEY (`san_pham_id`) REFERENCES `san_pham` (`id`);

ALTER TABLE `don_hang` ADD FOREIGN KEY (`khach_hang_id`) REFERENCES `khach_hang` (`tai_khoan_id`);

ALTER TABLE `don_hang` ADD FOREIGN KEY (`khuyen_mai_id`) REFERENCES `khuyen_mai` (`id`);

ALTER TABLE `don_hang` ADD FOREIGN KEY (`nguoi_huy_id`) REFERENCES `tai_khoan` (`id`);

ALTER TABLE `chi_tiet_don_hang` ADD FOREIGN KEY (`don_hang_id`) REFERENCES `don_hang` (`id`) ON DELETE CASCADE;

ALTER TABLE `chi_tiet_don_hang` ADD FOREIGN KEY (`phien_ban_id`) REFERENCES `phien_ban_san_pham` (`id`);

ALTER TABLE `lich_su_trang_thai_don_hang` ADD FOREIGN KEY (`don_hang_id`) REFERENCES `don_hang` (`id`) ON DELETE CASCADE;

ALTER TABLE `lich_su_trang_thai_don_hang` ADD FOREIGN KEY (`nguoi_cap_nhat_id`) REFERENCES `tai_khoan` (`id`);

ALTER TABLE `thanh_toan` ADD FOREIGN KEY (`don_hang_id`) REFERENCES `don_hang` (`id`);

ALTER TABLE `yeu_cau_doi_tra` ADD FOREIGN KEY (`khach_hang_id`) REFERENCES `khach_hang` (`tai_khoan_id`);

ALTER TABLE `yeu_cau_doi_tra` ADD FOREIGN KEY (`chi_tiet_don_hang_id`) REFERENCES `chi_tiet_don_hang` (`id`);

ALTER TABLE `yeu_cau_doi_tra` ADD FOREIGN KEY (`admin_duyet_id`) REFERENCES `quan_tri_vien` (`tai_khoan_id`);

ALTER TABLE `yeu_cau_doi_tra` ADD FOREIGN KEY (`phien_ban_moi_id`) REFERENCES `phien_ban_san_pham` (`id`);

ALTER TABLE `yeu_cau_doi_tra` ADD FOREIGN KEY (`don_hang_thay_the_id`) REFERENCES `don_hang` (`id`);

ALTER TABLE `yeu_cau_hinh_anh` ADD FOREIGN KEY (`yeu_cau_id`) REFERENCES `yeu_cau_doi_tra` (`id`) ON DELETE CASCADE;

ALTER TABLE `danh_gia` ADD FOREIGN KEY (`chi_tiet_don_hang_id`) REFERENCES `chi_tiet_don_hang` (`id`);

ALTER TABLE `danh_gia` ADD FOREIGN KEY (`khach_hang_id`) REFERENCES `khach_hang` (`tai_khoan_id`);

ALTER TABLE `danh_gia` ADD FOREIGN KEY (`san_pham_id`) REFERENCES `san_pham` (`id`);

ALTER TABLE `danh_gia` ADD FOREIGN KEY (`admin_an_id`) REFERENCES `quan_tri_vien` (`tai_khoan_id`);

ALTER TABLE `vi_at_pay` ADD FOREIGN KEY (`khach_hang_id`) REFERENCES `khach_hang` (`tai_khoan_id`);

ALTER TABLE `giao_dich_at_pay` ADD FOREIGN KEY (`khach_hang_id`) REFERENCES `khach_hang` (`tai_khoan_id`);

ALTER TABLE `giao_dich_at_pay` ADD FOREIGN KEY (`yeu_cau_doi_tra_id`) REFERENCES `yeu_cau_doi_tra` (`id`);

ALTER TABLE `giao_dich_at_pay` ADD FOREIGN KEY (`don_hang_id`) REFERENCES `don_hang` (`id`);

-- ---------- CHECK constraints ----------
ALTER TABLE `phien_ban_san_pham` ADD CONSTRAINT `ck_pb_ton` CHECK (`so_luong_ton` >= 0), ADD CONSTRAINT `ck_pb_gia` CHECK (`gia` > 0);
ALTER TABLE `danh_gia` ADD CONSTRAINT `ck_dg_sao` CHECK (`so_sao` BETWEEN 1 AND 5);
ALTER TABLE `chi_tiet_don_hang` ADD CONSTRAINT `ck_ctdh_sl` CHECK (`so_luong` > 0);
ALTER TABLE `yeu_cau_doi_tra` ADD CONSTRAINT `ck_yc_sl` CHECK (`so_luong` > 0);
ALTER TABLE `khuyen_mai` ADD CONSTRAINT `ck_km_ngay` CHECK (`ngay_ket_thuc` > `ngay_bat_dau`);
ALTER TABLE `don_hang` ADD CONSTRAINT `ck_dh_tien` CHECK (`tong_thanh_toan` >= 0 AND `tien_giam` >= 0 AND `tong_tien_hoan` >= 0);

-- ---------- Bang vector cho Spring AI (RAG, pha 2) ----------
-- Spring AI MariaDBVectorStore co the tu tao bang (initialize-schema). Neu tu tao, thay N bang so chieu cua embedding model:
-- CREATE TABLE `vector_store` (
--   `id` uuid PRIMARY KEY, `content` text NOT NULL, `metadata` json,
--   `embedding` VECTOR(N) NOT NULL, VECTOR INDEX (`embedding`) DISTANCE=cosine
-- ) ENGINE=InnoDB;
