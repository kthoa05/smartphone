package fit.iuh.smartphone.service.khachhang.dathang;

import fit.iuh.smartphone.dto.khachhang.dathang.DatHangForm;
import fit.iuh.smartphone.dto.khachhang.dathang.TomTatDonHang;
import fit.iuh.smartphone.dto.khachhang.giohang.DongGioHang;
import fit.iuh.smartphone.entity.donhang.ChiTietDonHang;
import fit.iuh.smartphone.entity.donhang.DonHang;
import fit.iuh.smartphone.entity.donhang.LichSuTrangThaiDonHang;
import fit.iuh.smartphone.entity.donhang.NguonDat;
import fit.iuh.smartphone.entity.donhang.PhuongThucThanhToan;
import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import fit.iuh.smartphone.entity.donhang.TrangThaiGiaoDich;
import fit.iuh.smartphone.entity.donhang.TrangThaiThanhToan;
import fit.iuh.smartphone.entity.hethong.OutboxEvent;
import fit.iuh.smartphone.entity.sanpham.SanPhamNoiDung;
import fit.iuh.smartphone.entity.taikhoan.DiaChiGiaoHang;
import fit.iuh.smartphone.entity.taikhoan.KhachHang;
import fit.iuh.smartphone.entity.taikhoan.TrangThaiTaiKhoan;
import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import fit.iuh.smartphone.repository.donhang.LichSuTrangThaiDonHangRepository;
import fit.iuh.smartphone.repository.donhang.ThanhToanRepository;
import fit.iuh.smartphone.repository.hethong.OutboxEventRepository;
import fit.iuh.smartphone.repository.khuyenmai.KhuyenMaiRepository;
import fit.iuh.smartphone.repository.sanpham.PhienBanSanPhamRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamNoiDungRepository;
import fit.iuh.smartphone.repository.taikhoan.DiaChiGiaoHangRepository;
import fit.iuh.smartphone.repository.taikhoan.KhachHangRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.atpay.AtPayService;
import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import fit.iuh.smartphone.service.khachhang.taikhoan.DiaChiService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Dat hang (dac ta 2.3.2). MariaDB la nguon su that: gia/ton luon doc lai, tru ton + luot ma trong
 * CUNG transaction voi tao don. Viec sau commit (email xac nhan...) di qua outbox_event.
 */
@Service
@RequiredArgsConstructor
public class DatHangService {

    private static final Logger log = LoggerFactory.getLogger(DatHangService.class);
    /** Dac ta 2.3.2: don VNPay chua thanh toan sau 15 phut thi tu huy. */
    public static final int HAN_THANH_TOAN_VNPAY_PHUT = 15;

    /** Don tu 3 trieu mien phi van chuyen, duoi muc nay 30.000d (khop du lieu seed). */
    static final BigDecimal NGUONG_MIEN_PHI_SHIP = BigDecimal.valueOf(3_000_000);
    static final BigDecimal PHI_SHIP = BigDecimal.valueOf(30_000);
    private static final DateTimeFormatter NGAY_MA_DON = DateTimeFormatter.ofPattern("yyMMdd");

    private final KhachHangRepository khachHangRepository;
    private final DonHangRepository donHangRepository;
    private final PhienBanSanPhamRepository phienBanRepository;
    private final KhuyenMaiRepository khuyenMaiRepository;
    private final DiaChiGiaoHangRepository diaChiRepository;
    private final LichSuTrangThaiDonHangRepository lichSuRepository;
    private final ThanhToanRepository thanhToanRepository;
    private final OutboxEventRepository outboxRepository;
    private final SanPhamNoiDungRepository noiDungRepository;
    private final GioHangService gioHangService;
    private final KhuyenMaiService khuyenMaiService;
    private final AtPayService atPayService;
    private final ObjectMapper objectMapper;

    public KhachHang layKhach(Long khachHangId) {
        return khachHangRepository.findById(khachHangId)
                .orElseThrow(() -> new NghiepVuException("Không tìm thấy hồ sơ khách hàng"));
    }

    /** Tinh tien don tu cac dong gio (xem truoc). Ma loi khong nem loi ma tra ve loiKhuyenMai de hien. */
    public TomTatDonHang tinhTomTat(KhachHang khach, List<DongGioHang> dongs, String maKhuyenMai) {
        var tamTinh = dongs.stream().map(DongGioHang::thanhTien).reduce(BigDecimal.ZERO, BigDecimal::add);

        KhuyenMaiService.KetQuaGiam giam = null;
        String loi = null;
        if (maKhuyenMai != null && !maKhuyenMai.isBlank() && !dongs.isEmpty()) {
            try {
                giam = khuyenMaiService.apMa(maKhuyenMai, khach, dongs, tamTinh);
            } catch (NghiepVuException e) {
                loi = e.getMessage();
            }
        }
        var tienGiam = giam != null ? giam.tienGiam() : BigDecimal.ZERO;
        var phanBo = giam != null ? giam.phanBo() : Map.<Long, BigDecimal>of();
        var phiShip = dongs.isEmpty() || tamTinh.compareTo(NGUONG_MIEN_PHI_SHIP) >= 0 ? BigDecimal.ZERO : PHI_SHIP;
        var tong = tamTinh.subtract(tienGiam).add(phiShip);
        return new TomTatDonHang(dongs, tamTinh, giam != null ? giam.khuyenMai() : null, loi,
                tienGiam, phanBo, phiShip, tong);
    }

    /**
     * Tao don "Cho xac nhan" tu gio hang. Toan bo trong 1 transaction: loi o bat ky buoc nao
     * (het hang, het luot ma...) thi rollback, khong tru ton.
     */
    @Transactional
    public DonHang datHang(Long khachHangId, DatHangForm form, Map<Long, Integer> gio) {
        return datHang(khachHangId, form, gio, NguonDat.WEB);
    }
    /** 4 */
    /** nguonDat: WEB hoac CHATBOT (khach bam xac nhan trong khung chat). */
    @Transactional
    public DonHang datHang(Long khachHangId, DatHangForm form, Map<Long, Integer> gio, NguonDat nguonDat) {
        var khach = layKhach(khachHangId);
        if (khach.getTaiKhoan().getTrangThai() != TrangThaiTaiKhoan.HOAT_DONG) {
            throw new NghiepVuException("Tài khoản đang bị khóa, không thể đặt hàng");
        }

        // 1. Tinh lai gia theo gia hien tai + kiem tra ton
        var dongs = gioHangService.taoDong(gio);
        if (dongs.isEmpty()) {
            throw new NghiepVuException("Giỏ hàng trống");
        }
        for (var d : dongs) {
            if (!d.dangBan()) {
                throw new NghiepVuException(d.tenSanPham() + " (" + d.nhanPhienBan() + ") đã ngừng kinh doanh, vui lòng xóa khỏi giỏ");
            }
            if (d.soLuong() > d.tonKho()) {
                throw new NghiepVuException(d.tenSanPham() + " (" + d.nhanPhienBan() + ") chỉ còn " + d.tonKho() + " sản phẩm");
            }
        }

        // 2. Ma giam gia: dat hang that thi ma loi phai bao, khong am tham bo qua
        var tomTat = tinhTomTat(khach, dongs, form.getMaKhuyenMai());
        if (tomTat.loiKhuyenMai() != null) {
            throw new NghiepVuException(tomTat.loiKhuyenMai());
        }

        // 3. Dia chi giao (snapshot vao don)
        var diaChi = chonDiaChi(khach, form);

        // 4. Tao don
        var now = LocalDateTime.now();
        var don = new DonHang();
        don.setMaDonHang(sinhMaDon(now));
        don.setKhachHang(khach);
        don.setKhuyenMai(tomTat.khuyenMai());
        don.setNgayLap(now);
        don.setNguonDat(nguonDat);
        don.setTenNguoiNhan(diaChi.getTenNguoiNhan());
        don.setSoDienThoaiNhan(diaChi.getSoDienThoai());
        don.setDiaChiGiao(diaChiDayDu(diaChi));
        don.setGhiChu(form.getGhiChu() == null || form.getGhiChu().isBlank() ? null : form.getGhiChu().trim());
        don.setTongTienHang(tomTat.tamTinh());
        don.setTienGiam(tomTat.tienGiam());
        don.setPhiVanChuyen(tomTat.phiVanChuyen());
        don.setTongThanhToan(tomTat.tongThanhToan());
        // AT Pay tu dong ap dung: tru toi da bang so du, khach chi tra phan con lai
        var tienAtPay = atPayService.tinhTienApDung(khachHangId, tomTat.tongThanhToan());
        don.setTienAtPay(tienAtPay);
        // VNPay chi thu phan con lai sau AT Pay; AT Pay da tra du thi khong con gi de thanh toan online -> COD
        var phuongThuc = form.getPhuongThucThanhToan() == PhuongThucThanhToan.VNPAY
                && don.getTienCanThu().signum() > 0 ? PhuongThucThanhToan.VNPAY : PhuongThucThanhToan.COD;
        don.setPhuongThucThanhToan(phuongThuc);
        if (phuongThuc == PhuongThucThanhToan.VNPAY) {
            don.setHanThanhToan(now.plusMinutes(HAN_THANH_TOAN_VNPAY_PHUT));
        }

        for (var d : dongs) {
            var ct = new ChiTietDonHang();
            ct.setPhienBan(phienBanRepository.getReferenceById(d.phienBanId()));
            ct.setTenSanPham(d.tenSanPham());
            ct.setNhanPhienBan(d.nhanPhienBan());
            ct.setSoLuong(d.soLuong());
            ct.setDonGia(d.donGia());
            var giamDong = tomTat.phanBoGiam().getOrDefault(d.phienBanId(), BigDecimal.ZERO);
            ct.setGiamGia(giamDong);
            ct.setThanhTien(d.thanhTien().subtract(giamDong));
            don.themChiTiet(ct);
        }
        don = donHangRepository.save(don);

        // 5. Tru ton (UPDATE co dieu kien -> chong ban vuot ton khi dat dong thoi)
        for (var d : dongs) {
            if (phienBanRepository.truTon(d.phienBanId(), d.soLuong()) == 0) {
                throw new NghiepVuException(d.tenSanPham() + " (" + d.nhanPhienBan() + ") vừa hết hàng, vui lòng giảm số lượng");
            }
        }

        // 6. Tru luot ma
        if (tomTat.khuyenMai() != null && khuyenMaiRepository.tangLuotDung(tomTat.khuyenMai().getId()) == 0) {
            throw new NghiepVuException("Mã " + tomTat.khuyenMai().getMaKhuyenMai() + " vừa hết lượt sử dụng");
        }

        // 6b. Tru so du AT Pay (UPDATE co dieu kien; that bai -> nem loi -> rollback ca don)
        atPayService.truVaoDonHang(khachHangId, don, tienAtPay, now);

        // 7. Lich su trang thai + outbox (email xac nhan don do worker gui sau commit)
        lichSuRepository.save(new LichSuTrangThaiDonHang(don.getId(), TrangThaiDonHang.CHO_XAC_NHAN,
                nguonDat == NguonDat.CHATBOT ? "Khách đặt hàng qua trợ lý AI" : "Khách đặt hàng trên website", khachHangId, now));
        ghiOutbox(don, "ORDER_CREATED", now);
        return don;
    }

    /** Don cua dung khach dang dang nhap (chong xem don nguoi khac). */
    @Transactional(readOnly = true)
    public DonHang layDonCuaKhach(String maDonHang, Long khachHangId) {
        var don = donHangRepository.findByMaDonHangAndKhachHangTaiKhoanId(maDonHang, khachHangId)
                .orElseThrow(() -> new NghiepVuException("Không tìm thấy đơn hàng " + maDonHang));
        don.getChiTiets().size(); // nap chi tiet cho view
        return don;
    }

    /** Anh dai dien (MongoDB) theo chi tiet don: chiTietId -> url. */
    @Transactional(readOnly = true)
    public Map<Long, String> layAnhChiTiet(DonHang don) {
        var spTheoCt = don.getChiTiets().stream().collect(Collectors.toMap(
                ChiTietDonHang::getId, ct -> ct.getPhienBan().getSanPham().getId(), (a, b) -> a, LinkedHashMap::new));
        var anhTheoSp = noiDungRepository.findBySanPhamIdIn(spTheoCt.values().stream().distinct().toList()).stream()
                .filter(nd -> nd.anhDaiDien() != null)
                .collect(Collectors.toMap(SanPhamNoiDung::getSanPhamId, SanPhamNoiDung::anhDaiDien, (a, b) -> a));
        var ketQua = new LinkedHashMap<Long, String>();
        spTheoCt.forEach((ctId, spId) -> {
            if (anhTheoSp.containsKey(spId)) {
                ketQua.put(ctId, anhTheoSp.get(spId));
            }
        });
        return ketQua;
    }

    /** Id cac don VNPay qua han 15 phut ma chua thanh toan (job tu huy quet moi phut). */
    @Transactional(readOnly = true)
    public List<Long> timDonQuaHan() {
        return donHangRepository.timDonQuaHan(TrangThaiDonHang.CHO_XAC_NHAN, PhuongThucThanhToan.VNPAY,
                TrangThaiThanhToan.CHUA_THANH_TOAN, LocalDateTime.now());
    }

    /**
     * Tu huy don VNPay chua thanh toan sau 15 phut (dac ta 2.3.2): hoan ton, hoan luot ma, tra AT Pay,
     * danh dau cac lan thanh toan dang cho la that bai. Khoa dong don truoc de khong dung do voi IPN VNPay.
     */
    @Transactional
    public void huyDonQuaHan(Long donHangId) {
        var don = donHangRepository.khoaTheoId(donHangId).orElse(null);
        var now = LocalDateTime.now();
        // Kiem tra lai sau khi khoa: IPN co the vua ghi nhan thanh toan
        if (don == null || don.getTrangThai() != TrangThaiDonHang.CHO_XAC_NHAN
                || don.getTrangThaiThanhToan() != TrangThaiThanhToan.CHUA_THANH_TOAN
                || don.getHanThanhToan() == null || now.isBefore(don.getHanThanhToan())) {
            return;
        }
        hoanTonVaLuotMa(don);
        atPayService.hoanTuHuyDon(don, now);
        for (var tt : thanhToanRepository.findByDonHangIdAndTrangThai(don.getId(), TrangThaiGiaoDich.DANG_CHO)) {
            tt.setTrangThai(TrangThaiGiaoDich.THAT_BAI);
        }
        var lyDo = "Tự động hủy: quá hạn thanh toán VNPay " + HAN_THANH_TOAN_VNPAY_PHUT + " phút";
        don.setTrangThai(TrangThaiDonHang.DA_HUY);
        don.setLyDoHuy(lyDo);
        don.setNgayHuy(now);
        don.setNguoiHuyId(null);
        lichSuRepository.save(new LichSuTrangThaiDonHang(don.getId(), TrangThaiDonHang.DA_HUY, lyDo, null, now));
        ghiOutbox(don, "ORDER_CANCELLED", now);
        log.info("Da tu huy don qua han {}", don.getMaDonHang());
    }

    /** Huy don: cong lai ton kho tung dong + hoan luot ma giam gia (khach huy, admin huy, tu huy). */
    public void hoanTonVaLuotMa(DonHang don) {
        for (var ct : don.getChiTiets()) {
            phienBanRepository.congTon(ct.getPhienBan().getId(), ct.getSoLuong());
        }
        if (don.getKhuyenMai() != null) {
            khuyenMaiRepository.hoanLuotDung(don.getKhuyenMai().getId());
        }
    }

    public void ghiOutbox(DonHang don, String eventType, LocalDateTime now) {
        var payload = new LinkedHashMap<String, Object>();
        payload.put("donHangId", don.getId());
        payload.put("maDonHang", don.getMaDonHang());
        payload.put("khachHangId", don.getKhachHang().getTaiKhoanId());
        payload.put("tongThanhToan", don.getTongThanhToan());
        try {
            outboxRepository.save(new OutboxEvent("DON_HANG", don.getId(), eventType,
                    objectMapper.writeValueAsString(payload), now));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Khong serialize duoc payload outbox", e);
        }
    }

    private DiaChiGiaoHang chonDiaChi(KhachHang khach, DatHangForm form) {
        var khachId = khach.getTaiKhoanId();
        if (!form.dungDiaChiMoi()) {
            return diaChiRepository.findByIdAndKhachHangId(form.getDiaChiId(), khachId)
                    .orElseThrow(() -> new NghiepVuException("Địa chỉ giao hàng không hợp lệ"));
        }
        var dc = new DiaChiGiaoHang();
        dc.setKhachHangId(khachId);
        dc.setTenNguoiNhan(form.getTenNguoiNhan().trim());
        dc.setSoDienThoai(form.getSoDienThoaiNhan().trim());
        dc.setDiaChiCuThe(form.getDiaChiCuThe().trim());
        dc.setPhuongXa(form.getPhuongXa().trim());
        dc.setTinhThanh(form.getTinhThanh().trim());
        // Du toi da thi van dat duoc, chi khong luu them vao so
        if (form.isLuuDiaChi() && diaChiRepository.countByKhachHangId(khachId) < DiaChiService.SO_DIA_CHI_TOI_DA) {
            // So dia chi dang trong thi dia chi dau tien la mac dinh
            dc.setLaMacDinh(!diaChiRepository.existsByKhachHangId(khachId));
            diaChiRepository.save(dc);
        }
        return dc;
    }

    private static String diaChiDayDu(DiaChiGiaoHang dc) {
        return dc.getDiaChiCuThe() + ", " + dc.getPhuongXa() + ", " + dc.getTinhThanh();
    }

    /** Ma don theo dinh dang seed: DH + yyMMdd + so thu tu 3 chu so trong ngay (vd DH261029001). */
    private String sinhMaDon(LocalDateTime now) {
        var tienTo = "DH" + now.format(NGAY_MA_DON);
        var maLonNhat = donHangRepository.timMaLonNhat(tienTo);
        var stt = maLonNhat == null ? 1 : Integer.parseInt(maLonNhat.substring(tienTo.length())) + 1;
        return tienTo + String.format("%03d", stt);
    }
}