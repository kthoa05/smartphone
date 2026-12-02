package fit.iuh.smartphone.service.khachhang.taikhoan;

import fit.iuh.smartphone.dto.khachhang.taikhoan.ThongKeThang;
import fit.iuh.smartphone.dto.khachhang.taikhoan.ThongKeView;
import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import fit.iuh.smartphone.entity.donhang.TrangThaiThanhToan;
import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;

/**
 * Thống kê cá nhân của khách. Chi tiêu tính giống hạng thành viên: đơn DA_GIAO đã thanh toán, theo ngay_giao,
 * trừ tiền hoàn. Đơn đã hoàn tiền hết thì tiền = 0. Đơn đặt và đơn hủy tính theo ngay_lap.
 */
@Service
@RequiredArgsConstructor
public class ThongKeService {

    public static final int SO_THANG_TOI_DA = 36;
    private static final DateTimeFormatter THANG = DateTimeFormatter.ofPattern("MM/yyyy");
    private static final DateTimeFormatter NHAN_TRUC = DateTimeFormatter.ofPattern("MM/yy");

    private final DonHangRepository donHangRepository;

    @Transactional(readOnly = true)
    public ThongKeView thongKe(Long khachHangId, LocalDate tu, LocalDate den) {
        var soDon = new HashMap<YearMonth, Integer>();
        var soHuy = new HashMap<YearMonth, Integer>();
        var tien = new HashMap<YearMonth, BigDecimal>();
        var tongDon = 0;
        var tongChi = BigDecimal.ZERO;

        for (var don : donHangRepository.findByKhachHangTaiKhoanId(khachHangId)) {
            var ngayLap = don.getNgayLap().toLocalDate();
            var datTrongKhoang = !ngayLap.isBefore(tu) && !ngayLap.isAfter(den);
            if (datTrongKhoang) {
                tongDon++;
                if (don.getTrangThai() == TrangThaiDonHang.DA_HUY) {
                    soHuy.merge(YearMonth.from(ngayLap), 1, Integer::sum);
                }
            }
            if (don.getTrangThai() != TrangThaiDonHang.DA_GIAO || don.getNgayGiao() == null
                    || don.getTrangThaiThanhToan() == TrangThaiThanhToan.CHUA_THANH_TOAN) {
                continue;
            }
            var ngayGiao = don.getNgayGiao().toLocalDate();
            if (ngayGiao.isBefore(tu) || ngayGiao.isAfter(den)) {
                continue;
            }
            var thang = YearMonth.from(ngayGiao);
            var soTien = don.getTongThanhToan().subtract(don.getTongTienHoan());
            soDon.merge(thang, 1, Integer::sum);
            tien.merge(thang, soTien, BigDecimal::add);
            tongChi = tongChi.add(soTien);
        }

        var cacThang = new ArrayList<ThongKeThang>();
        for (var t = YearMonth.from(tu); !t.isAfter(YearMonth.from(den)); t = t.plusMonths(1)) {
            cacThang.add(new ThongKeThang(t.format(THANG), t.format(NHAN_TRUC), soDon.getOrDefault(t, 0),
                    tien.getOrDefault(t, BigDecimal.ZERO), soHuy.getOrDefault(t, 0)));
        }
        var tongHuy = soHuy.values().stream().mapToInt(Integer::intValue).sum();
        var tongThanhCong = soDon.values().stream().mapToInt(Integer::intValue).sum();
        return new ThongKeView(tu, den, tongDon, tongThanhCong, tongHuy, tongChi, cacThang);
    }
}
