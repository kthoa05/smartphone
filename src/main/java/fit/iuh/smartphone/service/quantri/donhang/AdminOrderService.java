package fit.iuh.smartphone.service.quantri.donhang;

import fit.iuh.smartphone.dto.quantri.doitra.AdminYeuCauChiTietView;
import fit.iuh.smartphone.dto.quantri.donhang.AdminDonHangChiTietView;
import fit.iuh.smartphone.entity.doitra.LoaiYeuCau;
import fit.iuh.smartphone.entity.doitra.TrangThaiYeuCau;
import fit.iuh.smartphone.entity.doitra.YeuCauDoiTra;
import fit.iuh.smartphone.entity.donhang.ChiTietDonHang;
import fit.iuh.smartphone.entity.donhang.DonHang;
import fit.iuh.smartphone.entity.donhang.LichSuTrangThaiDonHang;
import fit.iuh.smartphone.entity.donhang.PhuongThucThanhToan;
import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import fit.iuh.smartphone.entity.donhang.TrangThaiGiaoDich;
import fit.iuh.smartphone.entity.donhang.TrangThaiThanhToan;
import fit.iuh.smartphone.entity.hethong.OutboxEvent;
import fit.iuh.smartphone.event.hethong.OutboxDaGhiEvent;
import fit.iuh.smartphone.repository.doitra.YeuCauDoiTraRepository;
import fit.iuh.smartphone.repository.doitra.YeuCauHinhAnhRepository;
import fit.iuh.smartphone.repository.donhang.ChiTietDonHangRepository;
import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import fit.iuh.smartphone.repository.donhang.LichSuTrangThaiDonHangRepository;
import fit.iuh.smartphone.repository.donhang.ThanhToanRepository;
import fit.iuh.smartphone.repository.hethong.OutboxEventRepository;
import fit.iuh.smartphone.repository.sanpham.PhienBanSanPhamRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.atpay.AtPayService;
import fit.iuh.smartphone.service.khachhang.hangthanhvien.HangThanhVienService;
import fit.iuh.smartphone.service.khachhang.dathang.DatHangService;
import fit.iuh.smartphone.service.khachhang.doitra.DoiTraService;
import fit.iuh.smartphone.service.khachhang.donhang.LichSuDonHangService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Nghiệp vụ admin cho đơn hàng và duyệt đổi/trả. */
@Service
@RequiredArgsConstructor
public class AdminOrderService {

    public static final int SO_DONG_MOI_TRANG = 12;
    private static final DateTimeFormatter NGAY_MA_DON = DateTimeFormatter.ofPattern("yyMMdd");

    private final DonHangRepository donHangRepository;
    private final ChiTietDonHangRepository chiTietRepository;
    private final LichSuTrangThaiDonHangRepository lichSuRepository;
    private final ThanhToanRepository thanhToanRepository;
    private final YeuCauDoiTraRepository yeuCauRepository;
    private final YeuCauHinhAnhRepository hinhAnhRepository;
    private final PhienBanSanPhamRepository phienBanRepository;
    private final OutboxEventRepository outboxRepository;
    private final DatHangService datHangService;
    private final DoiTraService doiTraService;
    private final LichSuDonHangService lichSuDonHangService;
    private final AtPayService atPayService;
    private final HangThanhVienService hangThanhVienService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public Page<DonHang> danhSachDon(TrangThaiDonHang trangThai, int trang) {
        var pageable = PageRequest.of(Math.max(trang, 0), SO_DONG_MOI_TRANG);
        return trangThai == null
                ? donHangRepository.findAllByOrderByNgayLapDesc(pageable)
                : donHangRepository.findByTrangThaiOrderByNgayLapDesc(trangThai, pageable);
    }

    @Transactional(readOnly = true)
    public Page<DonHang> locDon(TrangThaiDonHang trangThai,int trang,String q,java.time.LocalDate tu,java.time.LocalDate den){
        var start=tu==null?java.time.LocalDate.of(2000,1,1):tu;
        var end=den==null?java.time.LocalDate.of(2100,1,1):den.plusDays(1);
        if(!start.isBefore(end))throw new NghiepVuException("Khoảng ngày lọc không hợp lệ.");
        return donHangRepository.locDonHang(trangThai,start.atStartOfDay(),end.atStartOfDay(),
            q==null?"":q.strip(),PageRequest.of(Math.max(0,trang),SO_DONG_MOI_TRANG));
    }

    @Transactional(readOnly = true)
    public AdminDonHangChiTietView chiTietDon(String maDonHang) {
        var don = donHangRepository.findWithKhachHangByMaDonHang(maDonHang)
                .orElseThrow(() -> new NghiepVuException("Khong tim thay don hang " + maDonHang));
        var cts = chiTietRepository.findByDonHangIdInOrderByIdAsc(List.of(don.getId()));
        var ycTheoCt = cts.isEmpty() ? Map.<Long, List<YeuCauDoiTra>>of()
                : yeuCauRepository.findByChiTietDonHangIdInOrderByNgayGuiDesc(cts.stream().map(ChiTietDonHang::getId).toList())
                .stream().collect(Collectors.groupingBy(y -> y.getChiTietDonHang().getId()));
        return new AdminDonHangChiTietView(don, cts, lichSuDonHangService.layAnh(cts),
                lichSuRepository.findByDonHangIdOrderByThoiGianAscIdAsc(don.getId()),
                thanhToanRepository.findFirstByDonHangIdOrderByIdDesc(don.getId()).orElse(null), ycTheoCt);
    }

    @Transactional
    public DonHang doiTrangThaiDon(String maDonHang, TrangThaiDonHang trangThaiMoi, Long adminId, String ghiChu) {
        var donId = donHangRepository.findByMaDonHang(maDonHang)
                .orElseThrow(() -> new NghiepVuException("Khong tim thay don hang " + maDonHang)).getId();
        var don = donHangRepository.khoaTheoId(donId).orElseThrow();
        var trangThaiCu = don.getTrangThai();
        if (!chuyenTrangThaiHopLe(trangThaiCu, trangThaiMoi)) {
            throw new NghiepVuException("Khong the chuyen don tu " + trangThaiCu.getNhan() + " sang " + trangThaiMoi.getNhan());
        }
        // Đơn VNPay chưa thanh toán: chỉ được hủy (hoặc chờ khách trả / job tự hủy sau 15 phút), không xác nhận
        if (trangThaiMoi != TrangThaiDonHang.DA_HUY && don.getPhuongThucThanhToan() == PhuongThucThanhToan.VNPAY
                && don.getTrangThaiThanhToan() == TrangThaiThanhToan.CHUA_THANH_TOAN) {
            throw new NghiepVuException("Đơn VNPay chưa thanh toán, chưa thể xác nhận. Đơn sẽ tự hủy nếu quá hạn 15 phút.");
        }

        var now = LocalDateTime.now();
        if (trangThaiMoi == TrangThaiDonHang.DA_HUY) {
            datHangService.hoanTonVaLuotMa(don);
            atPayService.hoanTuHuyDon(don, now);
            for (var tt : thanhToanRepository.findByDonHangIdAndTrangThai(don.getId(), TrangThaiGiaoDich.DANG_CHO)) {
                tt.setTrangThai(TrangThaiGiaoDich.THAT_BAI);
            }
            if (don.getTrangThaiThanhToan() == TrangThaiThanhToan.DA_THANH_TOAN) {
                hoanThanhToan(don, don.getTongThanhToan(), now);
            }
            don.setLyDoHuy(blankToNull(ghiChu) == null ? "Cửa hàng hủy đơn" : ghiChu.trim()); // hiện trong email báo hủy gửi khách
            don.setNguoiHuyId(adminId);
            don.setNgayHuy(now);
            datHangService.ghiOutbox(don, "ORDER_CANCELLED", now);
        }

        if (trangThaiMoi == TrangThaiDonHang.DA_GIAO) {
            don.setNgayGiao(now);
            if (don.getPhuongThucThanhToan() == PhuongThucThanhToan.COD) {
                don.setTrangThaiThanhToan(TrangThaiThanhToan.DA_THANH_TOAN);
            }
        }

        don.setTrangThai(trangThaiMoi);
        if (trangThaiMoi == TrangThaiDonHang.DA_GIAO) {
            // Trạng thái đơn, ngày giao và thanh toán đã được cập nhật trong transaction hiện tại.
            hangThanhVienService.tinhLaiHang(don.getKhachHang().getTaiKhoanId());
        }
        lichSuRepository.save(new LichSuTrangThaiDonHang(don.getId(), trangThaiMoi,
                blankToNull(ghiChu) == null ? "Admin cap nhat trang thai" : ghiChu.trim(), adminId, now));
        datHangService.ghiOutbox(don, "ORDER_STATUS_CHANGED", now);
        return don;
    }

    @Transactional(readOnly = true)
    public Page<YeuCauDoiTra> danhSachYeuCau(TrangThaiYeuCau trangThai, int trang) {
        var pageable = PageRequest.of(Math.max(trang, 0), SO_DONG_MOI_TRANG);
        return trangThai == null
                ? yeuCauRepository.findAllByOrderByNgayGuiDesc(pageable)
                : yeuCauRepository.findByTrangThaiOrderByNgayGuiDesc(trangThai, pageable);
    }

    @Transactional(readOnly = true)
    public AdminYeuCauChiTietView chiTietYeuCau(String maYeuCau) {
        var yc = yeuCauRepository.findByMaYeuCau(maYeuCau)
                .orElseThrow(() -> new NghiepVuException("Khong tim thay yeu cau " + maYeuCau));
        var ct = yc.getChiTietDonHang();
        var anh = lichSuDonHangService.layAnh(List.of(ct)).get(ct.getId());
        return new AdminYeuCauChiTietView(yc, hinhAnhRepository.findByYeuCauIdOrderByThuTuAsc(yc.getId()),
                anh, DoiTraService.tienThucTra(ct, yc.getSoLuong()));
    }

    @Transactional
    public YeuCauDoiTra duyetYeuCau(String maYeuCau, Long adminId, String ghiChu) {
        var yc = layYeuCauDeXuLy(maYeuCau);
        if (yc.getTrangThai() != TrangThaiYeuCau.CHO_DUYET) {
            throw new NghiepVuException("Chi duoc duyet yeu cau dang cho duyet");
        }
        var now = LocalDateTime.now();
        yc.setTrangThai(TrangThaiYeuCau.DA_DUYET);
        yc.setAdminDuyetId(adminId);
        yc.setNgayDuyet(now);
        yc.setGhiChuAdmin(blankToNull(ghiChu));
        ghiOutboxYeuCau(yc, "RETURN_APPROVED", now);
        return yc;
    }

    @Transactional
    public YeuCauDoiTra tuChoiYeuCau(String maYeuCau, Long adminId, String lyDo) {
        var yc = layYeuCauDeXuLy(maYeuCau);
        if (yc.getTrangThai() != TrangThaiYeuCau.CHO_DUYET) {
            throw new NghiepVuException("Chi duoc tu choi yeu cau dang cho duyet");
        }
        var note = blankToNull(lyDo);
        if (note == null) {
            throw new NghiepVuException("Vui long nhap ly do tu choi");
        }
        var now = LocalDateTime.now();
        yc.setTrangThai(TrangThaiYeuCau.TU_CHOI);
        yc.setAdminDuyetId(adminId);
        yc.setNgayDuyet(now);
        yc.setGhiChuAdmin(note);
        ghiOutboxYeuCau(yc, "RETURN_REJECTED", now);
        return yc;
    }

    @Transactional
    public YeuCauDoiTra nhanLaiHang(String maYeuCau, Long adminId, String ghiChu) {
        var yc = layYeuCauDeXuLy(maYeuCau);
        if (yc.getTrangThai() != TrangThaiYeuCau.DA_DUYET || yc.isDaNhanLaiHang()) {
            throw new NghiepVuException("Yeu cau khong o trang thai cho nhan lai hang");
        }
        var now = LocalDateTime.now();
        yc.setDaNhanLaiHang(true);
        yc.setNgayNhanLaiHang(now);
        yc.setGhiChuAdmin(blankToNull(ghiChu) == null ? yc.getGhiChuAdmin() : ghiChu.trim());
        ghiOutboxYeuCau(yc, "RETURN_RECEIVED", now);
        return yc;
    }

    @Transactional
    public YeuCauDoiTra hoanTatYeuCau(String maYeuCau, Long adminId, String ghiChu) {
        var yc = layYeuCauDeXuLy(maYeuCau);
        if (yc.getTrangThai() != TrangThaiYeuCau.DA_DUYET || !yc.isDaNhanLaiHang()) {
            throw new NghiepVuException("Can duyet va nhan lai hang truoc khi hoan tat");
        }
        var now = LocalDateTime.now();
        if (yc.getLoai() == LoaiYeuCau.TRA) {
            var soTienHoan = DoiTraService.tienThucTra(yc.getChiTietDonHang(), yc.getSoLuong());
            yc.setSoTienHoan(soTienHoan);
            yc.setNgayHoanTien(now);
            hoanThanhToan(yc.getChiTietDonHang().getDonHang(), soTienHoan, now);
            atPayService.congTuTraHang(yc, soTienHoan, now);   // <-- THÊM DÒNG NÀY
            phienBanRepository.congTon(yc.getChiTietDonHang().getPhienBan().getId(), yc.getSoLuong());
        } else {
            yc.setDonHangThayThe(taoDonThayThe(yc, adminId, now));
        }
        yc.setTrangThai(TrangThaiYeuCau.HOAN_TAT);
        yc.setNgayHoanTat(now);
        yc.setGhiChuAdmin(blankToNull(ghiChu) == null ? yc.getGhiChuAdmin() : ghiChu.trim());
        ghiOutboxYeuCau(yc, "RETURN_COMPLETED", now);
        return yc;
    }

    private YeuCauDoiTra layYeuCauDeXuLy(String maYeuCau) {
        var yc = yeuCauRepository.findByMaYeuCau(maYeuCau)
                .orElseThrow(() -> new NghiepVuException("Khong tim thay yeu cau " + maYeuCau));
        donHangRepository.khoaTheoId(yc.getChiTietDonHang().getDonHang().getId());
        return yc;
    }

    private DonHang taoDonThayThe(YeuCauDoiTra yc, Long adminId, LocalDateTime now) {
        var pbMoi = yc.getPhienBanMoi();
        if (pbMoi == null) {
            throw new NghiepVuException("Yeu cau doi hang chua co phien ban moi");
        }
        if (phienBanRepository.truTon(pbMoi.getId(), yc.getSoLuong()) == 0) {
            throw new NghiepVuException("Phien ban doi sang khong du ton kho");
        }

        var donGoc = yc.getChiTietDonHang().getDonHang();
        var tongTienHang = pbMoi.getGiaBan().multiply(BigDecimal.valueOf(yc.getSoLuong()));
        var canThuThem = yc.getChenhLechGia() != null && yc.getChenhLechGia().signum() > 0
                ? yc.getChenhLechGia() : BigDecimal.ZERO;

        var don = new DonHang();
        don.setMaDonHang(sinhMaDon(now));
        don.setKhachHang(donGoc.getKhachHang());
        don.setNguonDat(donGoc.getNguonDat());
        don.setNgayLap(now);
        don.setTenNguoiNhan(donGoc.getTenNguoiNhan());
        don.setSoDienThoaiNhan(donGoc.getSoDienThoaiNhan());
        don.setDiaChiGiao(donGoc.getDiaChiGiao());
        don.setGhiChu("Don thay the cho yeu cau " + yc.getMaYeuCau());
        don.setPhuongThucThanhToan(PhuongThucThanhToan.COD);
        don.setTrangThai(TrangThaiDonHang.DA_XAC_NHAN);
        don.setTrangThaiThanhToan(canThuThem.signum() > 0 ? TrangThaiThanhToan.CHUA_THANH_TOAN : TrangThaiThanhToan.DA_THANH_TOAN);
        don.setTongTienHang(tongTienHang);
        don.setTienGiam(tongTienHang.subtract(canThuThem));
        don.setPhiVanChuyen(BigDecimal.ZERO);
        don.setTongThanhToan(canThuThem);

        var ct = new ChiTietDonHang();
        ct.setPhienBan(pbMoi);
        ct.setTenSanPham(pbMoi.getSanPham().getTenSanPham());
        ct.setNhanPhienBan(nhanPhienBan(pbMoi.getMauSac(), pbMoi.getRam(), pbMoi.getDungLuong()));
        ct.setSoLuong(yc.getSoLuong());
        ct.setDonGia(pbMoi.getGiaBan());
        ct.setGiamGia(tongTienHang.subtract(canThuThem));
        ct.setThanhTien(canThuThem);
        don.themChiTiet(ct);
        don = donHangRepository.save(don);
        lichSuRepository.save(new LichSuTrangThaiDonHang(don.getId(), TrangThaiDonHang.DA_XAC_NHAN,
                "Admin tao don thay the cho yeu cau " + yc.getMaYeuCau(), adminId, now));
        datHangService.ghiOutbox(don, "EXCHANGE_ORDER_CREATED", now);
        return don;
    }

    private void hoanThanhToan(DonHang don, BigDecimal soTienHoan, LocalDateTime now) {
        var daHoan = don.getTongTienHoan().add(soTienHoan);
        don.setTongTienHoan(daHoan);
        don.setTrangThaiThanhToan(daHoan.compareTo(don.getTongThanhToan()) >= 0
                ? TrangThaiThanhToan.DA_HOAN_TIEN : TrangThaiThanhToan.HOAN_MOT_PHAN);
        for (var tt : thanhToanRepository.findByDonHangIdAndTrangThai(don.getId(), TrangThaiGiaoDich.THANH_CONG)) {
            tt.setSoTienDaHoan(tt.getSoTienDaHoan().add(soTienHoan).min(tt.getSoTien()));
            tt.setNgayHoan(now);
            tt.setTrangThai(tt.getSoTienDaHoan().compareTo(tt.getSoTien()) >= 0
                    ? TrangThaiGiaoDich.DA_HOAN_TIEN : TrangThaiGiaoDich.HOAN_MOT_PHAN);
            break;
        }
        datHangService.ghiOutbox(don, "REFUND_REQUESTED", now);
    }

    private boolean chuyenTrangThaiHopLe(TrangThaiDonHang cu, TrangThaiDonHang moi) {
        return switch (moi) {
            case DA_XAC_NHAN -> cu == TrangThaiDonHang.CHO_XAC_NHAN;
            case DANG_VAN_CHUYEN -> cu == TrangThaiDonHang.DA_XAC_NHAN;
            case DA_GIAO -> cu == TrangThaiDonHang.DANG_VAN_CHUYEN;
            case DA_HUY -> cu == TrangThaiDonHang.CHO_XAC_NHAN || cu == TrangThaiDonHang.DA_XAC_NHAN;
            case CHO_XAC_NHAN -> false;
        };
    }

    private String sinhMaDon(LocalDateTime now) {
        var tienTo = "DH" + now.format(NGAY_MA_DON);
        var maLonNhat = donHangRepository.timMaLonNhat(tienTo);
        var stt = maLonNhat == null ? 1 : Integer.parseInt(maLonNhat.substring(tienTo.length())) + 1;
        return tienTo + String.format("%03d", stt);
    }

    private String nhanPhienBan(String mauSac, String ram, String dungLuong) {
        var parts = new java.util.ArrayList<String>();
        parts.add(mauSac);
        if (ram != null && !ram.isBlank()) {
            parts.add(ram);
        }
        if (dungLuong != null && !dungLuong.isBlank()) {
            parts.add(dungLuong);
        }
        return String.join(" / ", parts);
    }

    private void ghiOutboxYeuCau(YeuCauDoiTra yc, String eventType, LocalDateTime now) {
        var payload = new LinkedHashMap<String, Object>();
        payload.put("yeuCauId", yc.getId());
        payload.put("maYeuCau", yc.getMaYeuCau());
        payload.put("trangThai", yc.getTrangThai().name());
        try {
            var suKien = outboxRepository.save(new OutboxEvent("YEU_CAU_DOI_TRA", yc.getId(), eventType,
                    new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(payload), now));
            eventPublisher.publishEvent(new OutboxDaGhiEvent(suKien.getId(), eventType));
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("Khong serialize duoc payload outbox", e);
        }
    }

    private String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
