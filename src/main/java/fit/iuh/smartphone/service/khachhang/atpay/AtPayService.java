package fit.iuh.smartphone.service.khachhang.atpay;

import fit.iuh.smartphone.dto.khachhang.atpay.AtPayView;
import fit.iuh.smartphone.entity.atpay.GiaoDichAtPay;
import fit.iuh.smartphone.entity.atpay.LoaiGiaoDichAtPay;
import fit.iuh.smartphone.entity.doitra.YeuCauDoiTra;
import fit.iuh.smartphone.entity.donhang.DonHang;
import fit.iuh.smartphone.repository.atpay.GiaoDichAtPayRepository;
import fit.iuh.smartphone.repository.atpay.ViAtPayRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * Ví AT Pay: tiền hoàn từ đơn trả hàng, không rút ra được, tự động trừ vào đơn đặt sau.
 * MariaDB là nguồn sự thật: số dư đổi bằng UPDATE có điều kiện + 1 dòng giao_dich_at_pay trong CÙNG transaction
 * của nghiệp vụ gọi (đặt hàng / hoàn tất trả hàng / hủy đơn).
 */
@Service
@RequiredArgsConstructor
public class AtPayService {

    public static final int SO_DONG_MOI_TRANG = 10;
    public static final String LOC_TIEN_VAO = "vao";
    public static final String LOC_TIEN_RA = "ra";

    private final ViAtPayRepository viRepository;
    private final GiaoDichAtPayRepository giaoDichRepository;

    /** Số dư ví AT Pay của khách; chưa có ví thì 0. */
    @Transactional(readOnly = true)
    public BigDecimal laySoDu(Long khachHangId) {
        return viRepository.laySoDu(khachHangId).orElse(BigDecimal.ZERO);
    }

    /** Số tiền AT Pay sẽ trừ vào đơn = min(số dư, tổng thanh toán của đơn). */
    @Transactional(readOnly = true)
    public BigDecimal tinhTienApDung(Long khachHangId, BigDecimal tongThanhToan) {
        return laySoDu(khachHangId).min(tongThanhToan).max(BigDecimal.ZERO);
    }

    /** Trang AT Pay: số dư, 3 con số tổng quan + danh sách giao dịch đã lọc (tab, khoảng ngày) có phân trang. */
    @Transactional(readOnly = true)
    public AtPayView xem(Long khachHangId, String loc, LocalDate tu, LocalDate den, int trang) {
        if (tu != null && den != null && tu.isAfter(den)) {
            throw new NghiepVuException("Ngày bắt đầu không được sau ngày kết thúc");
        }
        var tuLuc = (tu == null ? LocalDate.of(2000, 1, 1) : tu).atStartOfDay();
        var denLuc = (den == null ? LocalDate.of(2100, 1, 1) : den.plusDays(1)).atStartOfDay();
        var page = giaoDichRepository.loc(khachHangId, cacLoaiTheoTab(loc), tuLuc, denLuc,
                PageRequest.of(Math.max(trang, 0), SO_DONG_MOI_TRANG));

        var tongDaNhan = giaoDichRepository.tongTheoLoai(khachHangId, LoaiGiaoDichAtPay.CONG_TU_TRA_HANG);
        var tongDaDung = giaoDichRepository.tongTheoLoai(khachHangId, LoaiGiaoDichAtPay.TRU_VAO_DON_HANG)
                .subtract(giaoDichRepository.tongTheoLoai(khachHangId, LoaiGiaoDichAtPay.HOAN_TU_HUY_DON));
        return new AtPayView(laySoDu(khachHangId), tongDaNhan, tongDaDung,
                giaoDichRepository.countByKhachHangId(khachHangId), page);
    }

    /** Gọi từ admin khi HOAN_TAT yêu cầu TRẢ: cộng số tiền hoàn vào ví. Mỗi yêu cầu chỉ cộng 1 lần. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void congTuTraHang(YeuCauDoiTra yc, BigDecimal soTien, LocalDateTime now) {
        if (soTien.signum() <= 0
                || giaoDichRepository.existsByYeuCauDoiTraIdAndLoai(yc.getId(), LoaiGiaoDichAtPay.CONG_TU_TRA_HANG)) {
            return;
        }
        var g = ghiGiaoDich(yc.getKhachHangId(), LoaiGiaoDichAtPay.CONG_TU_TRA_HANG, soTien, now,
                "Hoàn tiền trả hàng " + yc.getMaYeuCau() + " vào AT Pay");
        g.setYeuCauDoiTra(yc);
    }

    /** Gọi lúc đặt hàng: trừ vào ví. Không đủ số dư (vừa bị dùng ở đơn khác) -> NghiepVuException, rollback cả đơn. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void truVaoDonHang(Long khachHangId, DonHang don, BigDecimal soTien, LocalDateTime now) {
        if (soTien.signum() <= 0) {
            return;
        }
        if (viRepository.truSoDu(khachHangId, soTien, now) == 0) {
            throw new NghiepVuException("Số dư AT Pay vừa thay đổi, vui lòng kiểm tra lại đơn hàng");
        }
        var g = new GiaoDichAtPay();
        g.setKhachHangId(khachHangId);
        g.setLoai(LoaiGiaoDichAtPay.TRU_VAO_DON_HANG);
        g.setSoTien(soTien);
        g.setSoDuSau(laySoDu(khachHangId));
        g.setDonHang(don);
        g.setGhiChu("Thanh toán đơn hàng " + don.getMaDonHang());
        g.setNgayTao(now);
        giaoDichRepository.save(g);
    }

    /** Hủy đơn đã dùng AT Pay: trả lại đúng phần đã trừ. Mỗi đơn chỉ hoàn 1 lần. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void hoanTuHuyDon(DonHang don, LocalDateTime now) {
        var soTien = don.getTienAtPay();
        if (soTien == null || soTien.signum() <= 0
                || giaoDichRepository.existsByDonHangIdAndLoai(don.getId(), LoaiGiaoDichAtPay.HOAN_TU_HUY_DON)) {
            return;
        }
        var g = ghiGiaoDich(don.getKhachHang().getTaiKhoanId(), LoaiGiaoDichAtPay.HOAN_TU_HUY_DON, soTien, now,
                "Hoàn AT Pay do hủy đơn " + don.getMaDonHang());
        g.setDonHang(don);
    }

    /** Cộng ví + ghi 1 dòng sổ giao dịch (so_du_sau đọc lại sau khi cộng). */
    private GiaoDichAtPay ghiGiaoDich(Long khachHangId, LoaiGiaoDichAtPay loai, BigDecimal soTien,
                                      LocalDateTime now, String ghiChu) {
        viRepository.congSoDu(khachHangId, soTien, now);
        var g = new GiaoDichAtPay();
        g.setKhachHangId(khachHangId);
        g.setLoai(loai);
        g.setSoTien(soTien);
        g.setSoDuSau(laySoDu(khachHangId));
        g.setGhiChu(ghiChu);
        g.setNgayTao(now);
        return giaoDichRepository.save(g);
    }

    /** Các loại giao dịch ứng với tab lọc ở trang ví: tiền vào, tiền ra, hoặc tất cả. */
    private static List<LoaiGiaoDichAtPay> cacLoaiTheoTab(String loc) {
        if (LOC_TIEN_VAO.equals(loc)) {
            return Arrays.stream(LoaiGiaoDichAtPay.values()).filter(LoaiGiaoDichAtPay::isTienVao).toList();
        }
        if (LOC_TIEN_RA.equals(loc)) {
            return Arrays.stream(LoaiGiaoDichAtPay.values()).filter(l -> !l.isTienVao()).toList();
        }
        return List.of(LoaiGiaoDichAtPay.values());
    }
}
