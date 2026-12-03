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
 * Tính hạng thành viên (đặc tả 2.3.6): tổng chi tiêu 12 tháng = đơn DA_GIAO đã thanh toán, trừ tiền đã hoàn.
 * Tính lại mỗi ngày (TinhHangThanhVienJob) và ngay khi đơn giao thành công: luồng đổi trạng thái đơn
 * sang DA_GIAO gọi tinhLaiHang() sau khi commit.
 */
@Service
@RequiredArgsConstructor
public class HangThanhVienService {

    private static final int SO_THANG_TINH_HANG = 12;

    private final KhachHangRepository khachHangRepository;
    private final HangThanhVienRepository hangRepository;
    private final DonHangRepository donHangRepository;

    /** Id mọi khách hàng, để job hằng đêm tính lại hạng cho từng người. */
    @Transactional(readOnly = true)
    public List<Long> layTatCaKhachHangId() {
        return khachHangRepository.layTatCaId();
    }

    /** Hạng có thể lên hoặc xuống vì chỉ tính 12 tháng gần nhất. */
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
