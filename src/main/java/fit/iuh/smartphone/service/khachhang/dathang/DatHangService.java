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
 * Đặt hàng (đặc tả 2.3.2). MariaDB là nguồn sự thật: giá/tồn luôn đọc lại, trừ tồn + lượt mã trong
 * CÙNG transaction với tạo đơn. Việc sau commit (email xác nhận...) đi qua outbox_event.
 */
@Service
@RequiredArgsConstructor
public class DatHangService {

    private static final Logger log = LoggerFactory.getLogger(DatHangService.class);
    /** Đặc tả 2.3.2: đơn VNPay chưa thanh toán sau 15 phút thì tự hủy. */
    public static final int HAN_THANH_TOAN_VNPAY_PHUT = 15;

    /** Đơn từ 3 triệu miễn phí vận chuyển, dưới mức này 30.000đ (khớp dữ liệu seed). */
    static final BigDecimal NGUONG_MIEN_PHI_SHIP = BigDecimal.valueOf(3_000_000);
    static final BigDecimal PHI_SHIP = BigDecimal.valueOf(1000);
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

    /** Hồ sơ khách theo id lấy từ JWT (khach_hang.tai_khoan_id = tai_khoan.id). Không có thì báo lỗi. */
    public KhachHang layKhach(Long khachHangId) {
        return khachHangRepository.findById(khachHangId)
                .orElseThrow(() -> new NghiepVuException("Không tìm thấy hồ sơ khách hàng"));
    }

    /**
     * Tính tiền đơn từ các dòng giỏ, dùng cho cả trang đặt hàng (xem trước) lẫn lúc đặt thật.
     * tạm tính = tổng (giá bán x số lượng); trừ tiền giảm của mã; cộng phí ship (0đ nếu tạm tính >= 3 triệu).
     * Mã không hợp lệ thì KHÔNG ném lỗi mà trả về loiKhuyenMai để trang hiện thông báo.
     */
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
     * Tạo đơn "Chờ xác nhận" từ giỏ hàng. Toàn bộ trong 1 transaction: lỗi ở bất kỳ bước nào
     * (hết hàng, hết lượt mã...) thì rollback, không trừ tồn.
     */
    @Transactional
    public DonHang datHang(Long khachHangId, DatHangForm form, Map<Long, Integer> gio) {
        return datHang(khachHangId, form, gio, NguonDat.WEB);
    }
    /**
     * Tạo đơn thật. Tất cả các bước dưới chạy trong 1 transaction MariaDB (@Transactional):
     * bước nào ném NghiepVuException thì mọi thứ đã ghi trước đó bị rollback (không có đơn, không trừ tồn).
     *
     * @param khachHangId id khách lấy từ JWT (@AuthenticationPrincipal), KHÔNG lấy từ form
     * @param gio         phienBanId -> số lượng (chỉ id + số lượng, giá luôn đọc lại từ DB)
     * @param nguonDat    WEB hoặc CHATBOT (khách bấm xác nhận trong khung chat)
     */
    @Transactional
    public DonHang datHang(Long khachHangId, DatHangForm form, Map<Long, Integer> gio, NguonDat nguonDat) {
        var khach = layKhach(khachHangId);
        if (khach.getTaiKhoan().getTrangThai() != TrangThaiTaiKhoan.HOAT_DONG) {
            throw new NghiepVuException("Tài khoản đang bị khóa, không thể đặt hàng");
        }

        // 1. Tính lại giá theo giá hiện tại + kiểm tra tồn.
        //    taoDong đọc phiên bản từ MariaDB -> mỗi dòng có giá, tồn kho, còn bán hay không.
        //    Đây là kiểm tra SỚM để báo lỗi dễ hiểu; chặn thật sự nằm ở bước 5 (truTon).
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

        // 2. Mã giảm giá: đặt hàng thật thì mã lỗi phải báo, không âm thầm bỏ qua
        var tomTat = tinhTomTat(khach, dongs, form.getMaKhuyenMai());
        if (tomTat.loiKhuyenMai() != null) {
            throw new NghiepVuException(tomTat.loiKhuyenMai());
        }

        // 3. Địa chỉ giao: chép (snapshot) tên, SĐT, địa chỉ vào đơn. Sau này khách sửa sổ địa chỉ thì đơn cũ không đổi.
        var diaChi = chonDiaChi(khach, form);

        // 4. Tạo đơn (trạng thái mặc định CHO_XAC_NHAN). Tiền lấy từ tomTat do server tính, không lấy từ form.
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
        // AT Pay tự động áp dụng: trừ tối đa bằng số dư, khách chỉ trả phần còn lại
        var tienAtPay = atPayService.tinhTienApDung(khachHangId, tomTat.tongThanhToan());
        don.setTienAtPay(tienAtPay);
        // VNPay chỉ thu phần còn lại sau AT Pay; AT Pay đã trả đủ thì không còn gì để thanh toán online -> COD
        var phuongThuc = form.getPhuongThucThanhToan() == PhuongThucThanhToan.VNPAY
                && don.getTienCanThu().signum() > 0 ? PhuongThucThanhToan.VNPAY : PhuongThucThanhToan.COD;
        don.setPhuongThucThanhToan(phuongThuc);
        if (phuongThuc == PhuongThucThanhToan.VNPAY) {
            don.setHanThanhToan(now.plusMinutes(HAN_THANH_TOAN_VNPAY_PHUT));
        }

        // Mỗi dòng giỏ -> 1 dòng chi_tiet_don_hang. Chép tên + đơn giá lúc đặt (snapshot) để giá đổi về sau không làm sai đơn.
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
        // Lưu đơn. DonHang.chiTiets có cascade = ALL nên các dòng chi tiết được lưu theo.
        don = donHangRepository.save(don);

        // 5. Trừ tồn bằng UPDATE có điều kiện (PhienBanSanPhamRepository.truTon):
        //    "... WHERE soLuongTon >= :soLuong" -> trả về số dòng bị cập nhật.
        //    0 = không đủ hàng (vd người khác vừa mua mất) -> ném lỗi -> rollback cả đơn.
        //    UPDATE khóa dòng trong DB nên 2 đơn cùng lúc phải chạy lần lượt, không bán vượt tồn.
        for (var d : dongs) {
            if (phienBanRepository.truTon(d.phienBanId(), d.soLuong()) == 0) {
                throw new NghiepVuException(d.tenSanPham() + " (" + d.nhanPhienBan() + ") vừa hết hàng, vui lòng giảm số lượng");
            }
        }

        // 6. Trừ lượt mã: KhuyenMaiRepository.tangLuotDung, cùng kiểu UPDATE có điều kiện
        //    ("... WHERE soLuotDaDung < soLuotToiDa"); trả 0 = mã vừa hết lượt -> rollback.
        if (tomTat.khuyenMai() != null && khuyenMaiRepository.tangLuotDung(tomTat.khuyenMai().getId()) == 0) {
            throw new NghiepVuException("Mã " + tomTat.khuyenMai().getMaKhuyenMai() + " vừa hết lượt sử dụng");
        }

        // 6b. Trừ số dư AT Pay (UPDATE có điều kiện; thất bại -> ném lỗi -> rollback cả đơn)
        atPayService.truVaoDonHang(khachHangId, don, tienAtPay, now);

        // 7a. Lịch sử: thêm 1 dòng vào bảng lich_su_trang_thai_don_hang (đơn vừa vào CHO_XAC_NHAN, ai làm, lúc nào).
        //     Mỗi lần đơn đổi trạng thái (admin xác nhận, giao, hủy...) đều thêm 1 dòng -> trang chi tiết đơn hiện dòng thời gian.
        // 7b. Outbox: thêm 1 dòng vào bảng outbox_event ("việc cần làm sau"), KHÔNG gửi email ở đây.
        //     Dòng này nằm cùng transaction: đơn rollback thì dòng outbox cũng mất -> không gửi mail cho đơn không tồn tại.
        //     Sau commit, GuiEmailJob (chạy mỗi 60 giây) tìm dòng chưa xử lý (ngay_xu_ly IS NULL), gửi email
        //     mẫu email/don-hang rồi ghi ngay_xu_ly; gửi lỗi thì tăng so_lan_thu để lượt sau thử lại.
        lichSuRepository.save(new LichSuTrangThaiDonHang(don.getId(), TrangThaiDonHang.CHO_XAC_NHAN,
                nguonDat == NguonDat.CHATBOT ? "Khách đặt hàng qua trợ lý AI" : "Khách đặt hàng trên website", khachHangId, now));
        // Email xác nhận: COD gửi ngay; VNPay chưa gửi vì khách chưa trả tiền -> gửi khi VNPay báo thành công
        // (VnPayService ghi PAYMENT_SUCCEEDED). Quá hạn không trả thì job hủy đơn ghi ORDER_CANCELLED -> email báo hủy.
        if (phuongThuc == PhuongThucThanhToan.COD) {
            ghiOutbox(don, "ORDER_CREATED", now);
        }
        return don;
    }

    /** Đơn của đúng khách đang đăng nhập (chống xem đơn người khác). */
    @Transactional(readOnly = true)
    public DonHang layDonCuaKhach(String maDonHang, Long khachHangId) {
        var don = donHangRepository.findByMaDonHangAndKhachHangTaiKhoanId(maDonHang, khachHangId)
                .orElseThrow(() -> new NghiepVuException("Không tìm thấy đơn hàng " + maDonHang));
        don.getChiTiets().size(); // nạp chi tiết cho view
        return don;
    }

    /** Ảnh đại diện (MongoDB) theo chi tiết đơn: chiTietId -> url. */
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

    /** Id các đơn VNPay quá hạn 15 phút mà chưa thanh toán (job tự hủy quét mỗi phút). */
    @Transactional(readOnly = true)
    public List<Long> timDonQuaHan() {
        return donHangRepository.timDonQuaHan(TrangThaiDonHang.CHO_XAC_NHAN, PhuongThucThanhToan.VNPAY,
                TrangThaiThanhToan.CHUA_THANH_TOAN, LocalDateTime.now());
    }

    /**
     * Tự hủy đơn VNPay chưa thanh toán sau 15 phút (đặc tả 2.3.2): hoàn tồn, hoàn lượt mã, trả AT Pay,
     * đánh dấu các lần thanh toán đang chờ là thất bại. Khóa dòng đơn trước để không đụng độ với IPN VNPay.
     */
    @Transactional
    public void huyDonQuaHan(Long donHangId) {
        var don = donHangRepository.khoaTheoId(donHangId).orElse(null);
        var now = LocalDateTime.now();
        // Kiểm tra lại sau khi khóa: IPN có thể vừa ghi nhận thanh toán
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

    /** Hủy đơn: cộng lại tồn kho từng dòng + hoàn lượt mã giảm giá (khách hủy, admin hủy, tự hủy). */
    public void hoanTonVaLuotMa(DonHang don) {
        for (var ct : don.getChiTiets()) {
            phienBanRepository.congTon(ct.getPhienBan().getId(), ct.getSoLuong());
        }
        if (don.getKhuyenMai() != null) {
            khuyenMaiRepository.hoanLuotDung(don.getKhuyenMai().getId());
        }
    }

    /**
     * Ghi 1 dòng outbox_event (aggregate DON_HANG, eventType vd ORDER_CREATED) với payload JSON
     * {donHangId, maDonHang, khachHangId, tongThanhToan}. Phải gọi BÊN TRONG transaction của nghiệp vụ
     * để dòng outbox commit / rollback cùng đơn. Việc gửi email do GuiEmailJob đọc bảng này làm sau.
     */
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

    /**
     * Lấy địa chỉ giao: chọn từ sổ địa chỉ (chỉ địa chỉ CỦA khách này, tránh dùng id của người khác)
     * hoặc địa chỉ mới nhập trên form (có thể lưu vào sổ nếu khách tích "lưu" và sổ chưa đầy).
     */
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
        // Đủ tối đa thì vẫn đặt được, chỉ không lưu thêm vào sổ
        if (form.isLuuDiaChi() && diaChiRepository.countByKhachHangId(khachId) < DiaChiService.SO_DIA_CHI_TOI_DA) {
            // Sổ địa chỉ đang trống thì địa chỉ đầu tiên là mặc định
            dc.setLaMacDinh(!diaChiRepository.existsByKhachHangId(khachId));
            diaChiRepository.save(dc);
        }
        return dc;
    }

    /** Ghép "số nhà, phường/xã, tỉnh/thành" thành 1 chuỗi để lưu vào don_hang.dia_chi_giao. */
    private static String diaChiDayDu(DiaChiGiaoHang dc) {
        return dc.getDiaChiCuThe() + ", " + dc.getPhuongXa() + ", " + dc.getTinhThanh();
    }

    /** Mã đơn theo định dạng seed: DH + yyMMdd + số thứ tự 3 chữ số trong ngày (vd DH261029001). */
    private String sinhMaDon(LocalDateTime now) {
        var tienTo = "DH" + now.format(NGAY_MA_DON);
        var maLonNhat = donHangRepository.timMaLonNhat(tienTo);
        var stt = maLonNhat == null ? 1 : Integer.parseInt(maLonNhat.substring(tienTo.length())) + 1;
        return tienTo + String.format("%03d", stt);
    }
}