package fit.iuh.smartphone.service.khachhang.hangthanhvien;

import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import fit.iuh.smartphone.entity.donhang.TrangThaiThanhToan;
import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import fit.iuh.smartphone.repository.taikhoan.HangThanhVienRepository;
import fit.iuh.smartphone.repository.taikhoan.KhachHangRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Tinh hang thanh vien (dac ta 2.3.6): tong chi tieu 12 thang = don DA_GIAO da thanh toan, tru tien da hoan.
 * Tinh lai moi ngay (TinhHangThanhVienJob) va ngay khi don giao thanh cong: luong doi trang thai don
 * sang DA_GIAO goi tinhLaiHang() sau khi commit.
 */
@Service
@RequiredArgsConstructor
public class HangThanhVienService {

    private static final int SO_THANG_TINH_HANG = 12;

    private final KhachHangRepository khachHangRepository;
    private final HangThanhVienRepository hangRepository;
    private final DonHangRepository donHangRepository;

    @Transactional(readOnly = true)
    public List<Long> layTatCaKhachHangId() {
        return khachHangRepository.layTatCaId();
    }

    /** Hang co the len hoac xuong vi chi tinh 12 thang gan nhat. */
    @Transactional
    public void tinhLaiHang(Long khachHangId) {
        var khach = khachHangRepository.findById(khachHangId)
                .orElseThrow(() -> new NghiepVuException("Không tìm thấy hồ sơ khách hàng"));
        var now = LocalDateTime.now();
        var tongTien = donHangRepository.tinhTongChiTieu(khachHangId, TrangThaiDonHang.DA_GIAO,
                TrangThaiThanhToan.CHUA_THANH_TOAN, now.minusMonths(SO_THANG_TINH_HANG)).max(BigDecimal.ZERO);
        var hang = hangRepository.findFirstByTongTienToiThieuLessThanEqualOrderByThuTuDesc(tongTien)
                .orElseThrow(() -> new NghiepVuException("Chưa cấu hình hạng thành viên phù hợp"));

        khach.setTongTien12Thang(tongTien);
        khach.setHang(hang);
        khach.setNgayTinhHang(now);
    }
}
