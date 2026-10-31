-- =====================================================================
-- AT Pay: vi so du hoan tien tra hang. Chay SAU 01_schema.sql va 02_seed.sql
--   mysql -uroot -psapassword dien_thoai_shop < data/03_at_pay.sql
-- =====================================================================
USE `dien_thoai_shop`;
SET NAMES utf8mb4;

-- 1. Don hang: so tien AT Pay da tru vao don (khach chi tra tong_thanh_toan - tien_at_pay)
ALTER TABLE `don_hang`
  ADD COLUMN `tien_at_pay` decimal(15,0) NOT NULL DEFAULT 0
  COMMENT 'Phan AT Pay tru vao tong_thanh_toan; khach chi tra phan con lai'
  AFTER `tong_thanh_toan`;

-- 2. Vi AT Pay: moi khach 1 dong, so_du khong am (khong rut ra duoc)
CREATE TABLE `vi_at_pay` (
  `khach_hang_id` bigint PRIMARY KEY,
  `so_du` decimal(15,0) NOT NULL DEFAULT 0,
  `ngay_cap_nhat` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT `chk_vi_at_pay_so_du` CHECK (`so_du` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. So giao dich AT Pay (chi them dong, khong sua/xoa). so_tien luon > 0, chieu tien theo `loai`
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

ALTER TABLE `vi_at_pay` ADD FOREIGN KEY (`khach_hang_id`) REFERENCES `khach_hang` (`tai_khoan_id`);
ALTER TABLE `giao_dich_at_pay` ADD FOREIGN KEY (`khach_hang_id`) REFERENCES `khach_hang` (`tai_khoan_id`);
ALTER TABLE `giao_dich_at_pay` ADD FOREIGN KEY (`yeu_cau_doi_tra_id`) REFERENCES `yeu_cau_doi_tra` (`id`);
ALTER TABLE `giao_dich_at_pay` ADD FOREIGN KEY (`don_hang_id`) REFERENCES `don_hang` (`id`);

-- 4. (TUY CHON) Dua cac yeu cau TRA da HOAN_TAT trong seed vao AT Pay de co du lieu demo
INSERT INTO `giao_dich_at_pay`
  (`khach_hang_id`, `loai`, `so_tien`, `so_du_sau`, `yeu_cau_doi_tra_id`, `ghi_chu`, `ngay_tao`)
SELECT yc.`khach_hang_id`, 'CONG_TU_TRA_HANG', yc.`so_tien_hoan`,
       SUM(yc.`so_tien_hoan`) OVER (PARTITION BY yc.`khach_hang_id` ORDER BY yc.`ngay_hoan_tien`, yc.`id`),
       yc.`id`, 'Hoan tien tra hang vao AT Pay', yc.`ngay_hoan_tien`
FROM `yeu_cau_doi_tra` yc
WHERE yc.`loai` = 'TRA' AND yc.`trang_thai` = 'HOAN_TAT' AND yc.`so_tien_hoan` > 0;

INSERT INTO `vi_at_pay` (`khach_hang_id`, `so_du`)
SELECT `khach_hang_id`, SUM(`so_tien`) FROM `giao_dich_at_pay` GROUP BY `khach_hang_id`;
