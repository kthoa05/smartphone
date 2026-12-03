package fit.iuh.smartphone.service.khachhang.donhang;

import fit.iuh.smartphone.config.tep.DoiTraProperties;
import fit.iuh.smartphone.dto.khachhang.doitra.DieuKienDoiTra;
import fit.iuh.smartphone.dto.khachhang.donhang.DonHangChiTietView;
import fit.iuh.smartphone.dto.khachhang.donhang.DonHangTomTat;
import fit.iuh.smartphone.entity.danhgia.DanhGia;
import fit.iuh.smartphone.entity.doitra.YeuCauDoiTra;
import fit.iuh.smartphone.entity.donhang.ChiTietDonHang;
import fit.iuh.smartphone.entity.donhang.DonHang;
import fit.iuh.smartphone.entity.donhang.LichSuTrangThaiDonHang;
import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import fit.iuh.smartphone.entity.donhang.TrangThaiGiaoDich;
import fit.iuh.smartphone.entity.donhang.TrangThaiThanhToan;
import fit.iuh.smartphone.entity.sanpham.SanPhamNoiDung;
import fit.iuh.smartphone.event.hethong.AuditEvent;
import fit.iuh.smartphone.repository.danhgia.DanhGiaRepository;
import fit.iuh.smartphone.repository.doitra.YeuCauDoiTraRepository;
import fit.iuh.smartphone.repository.donhang.ChiTietDonHangRepository;
import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import fit.iuh.smartphone.repository.donhang.LichSuTrangThaiDonHangRepository;
import fit.iuh.smartphone.repository.donhang.ThanhToanRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamNoiDungRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.atpay.AtPayService;
import fit.iuh.smartphone.service.khachhang.dathang.DatHangService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Lịch sử đơn hàng của khách (đặc tả 2.3.3): danh sách, chi tiết + lịch sử trạng thái, hủy đơn.
 * Khách chỉ thấy / thao tác đơn của chính mình (khachHangId lấy từ JWT).
 */
@Service
@RequiredArgsConstructor
public class LichSuDonHangService {

    private static final Logger log = LoggerFactory.getLogger(LichSuDonHangService.class);

    public static final int SO_DON_MOI_TRANG = 10;

    /** Ly do huy cho khach chon (bat buoc chon 1). "Khác" thi phai ghi ro. */
    public static final List<String> LY_DO_HUY = List.of(
            "Muốn thay đổi địa chỉ / thông tin nhận hàng",
            "Muốn đổi sản phẩm, phiên bản hoặc số lượng",
            "Muốn dùng mã giảm giá khác",
            "Tìm được giá tốt hơn ở nơi khác",
            "Đổi ý, không muốn mua nữa",
            "Khác");

    private final DonHangRepository donHangRepository;
    private final ChiTietDonHangRepository chiTietRepository;
    private final DanhGiaRepository danhGiaRepository;
    private final LichSuTrangThaiDonHangRepository lichSuRepository;
    private final ThanhToanRepository thanhToanRepository;
    private final SanPhamNoiDungRepository noiDungRepository;
    private final DatHangService datHangService;
    private final AtPayService atPayService;
    private final ApplicationEventPublisher eventPublisher;
    private final YeuCauDoiTraRepository yeuCauRepository;
    private final DoiTraProperties doiTraProperties;

    /**
     * Danh sách đơn của 1 khách (mới nhất trước), có thể lọc theo trạng thái, 10 đơn / trang.
     * Chi tiết, đánh giá, ảnh của cả trang được nạp bằng vài truy vấn gom theo danh sách id (tránh N+1).
     */
    @Transactional(readOnly = true)
    public Page<DonHangTomTat> danhSach(Long khachHangId, TrangThaiDonHang loc, int trang) {
        var pageable = PageRequest.of(Math.max(trang, 0), SO_DON_MOI_TRANG);
        var page = loc == null
                ? donHangRepository.findByKhachHangTaiKhoanIdOrderByNgayLapDesc(khachHangId, pageable)
                : donHangRepository.findByKhachHangTaiKhoanIdAndTrangThaiOrderByNgayLapDesc(khachHangId, loc, pageable);

        // Nạp chi tiết + đánh giá + ảnh cho CẢ TRANG (3 query, không N+1)
        var donIds = page.getContent().stream().map(DonHang::getId).toList();
        var ctTheoDon = donIds.isEmpty() ? Map.<Long, List<ChiTietDonHang>>of()
                : chiTietRepository.findByDonHangIdInOrderByIdAsc(donIds).stream()
                .collect(Collectors.groupingBy(ct -> ct.getDonHang().getId(), LinkedHashMap::new, Collectors.toList()));
        var tatCaCt = ctTheoDon.values().stream().flatMap(List::stream).toList();
        var daDanhGia = tatCaCt.isEmpty() ? java.util.Set.<Long>of()
                : danhGiaRepository.findByChiTietDonHangIdIn(tatCaCt.stream().map(ChiTietDonHang::getId).toList())
                .stream().map(DanhGia::getChiTietDonHangId).collect(Collectors.toSet());
        var anh = layAnh(tatCaCt);
        var ycTheoDon = tatCaCt.isEmpty() ? Map.<Long, List<YeuCauDoiTra>>of()
                : yeuCauRepository.findByChiTietDonHangIdInOrderByNgayGuiDesc(tatCaCt.stream().map(ChiTietDonHang::getId).toList())
                .stream().collect(Collectors.groupingBy(y -> y.getChiTietDonHang().getDonHang().getId()));

        var now = LocalDateTime.now();
        return page.map(don -> {
            var cts = ctTheoDon.getOrDefault(don.getId(), List.of());
            var chuaDanhGia = don.getTrangThai() == TrangThaiDonHang.DA_GIAO
                    ? (int) cts.stream().filter(ct -> !daDanhGia.contains(ct.getId())).count() : 0;
            return new DonHangTomTat(don, cts, anh, chuaDanhGia, choPhepHuy(don),
                    DieuKienDoiTra.tinh(don, doiTraProperties.getSoNgayDoiTra(), now),
                    ycTheoDon.getOrDefault(don.getId(), List.of()));
        });
    }

    /** Số đơn theo từng trạng thái (cho tab lọc). */
    @Transactional(readOnly = true)
    public Map<TrangThaiDonHang, Long> demTheoTrangThai(Long khachHangId) {
        var ketQua = new EnumMap<TrangThaiDonHang, Long>(TrangThaiDonHang.class);
        for (var tt : TrangThaiDonHang.values()) {
            ketQua.put(tt, 0L);
        }
        for (var dong : donHangRepository.demTheoTrangThai(khachHangId)) {
            ketQua.put((TrangThaiDonHang) dong[0], (Long) dong[1]);
        }
        return ketQua;
    }

    /** Dữ liệu cho trang chi tiết đơn: các dòng, đánh giá của từng dòng, yêu cầu đổi/trả, lịch sử trạng thái, ảnh. */
    @Transactional(readOnly = true)
    public DonHangChiTietView chiTiet(String maDonHang, Long khachHangId) {
        var don = layDon(maDonHang, khachHangId);
        var cts = chiTietRepository.findByDonHangIdInOrderByIdAsc(List.of(don.getId()));
        var danhGia = cts.isEmpty() ? Map.<Long, DanhGia>of()
                : danhGiaRepository.findByChiTietDonHangIdIn(cts.stream().map(ChiTietDonHang::getId).toList()).stream()
                .collect(Collectors.toMap(DanhGia::getChiTietDonHangId, Function.identity()));
        var yeuCau = cts.isEmpty() ? Map.<Long, List<YeuCauDoiTra>>of()
                : yeuCauRepository.findByChiTietDonHangIdInOrderByNgayGuiDesc(cts.stream().map(ChiTietDonHang::getId).toList())
                .stream().collect(Collectors.groupingBy(y -> y.getChiTietDonHang().getId()));
        var now = LocalDateTime.now();
        return new DonHangChiTietView(don, cts, layAnh(cts), danhGia,
                lichSuRepository.findByDonHangIdOrderByThoiGianAscIdAsc(don.getId()),
                thanhToanRepository.findFirstByDonHangIdOrderByIdDesc(don.getId()).orElse(null),
                choPhepHuy(don),
                DieuKienDoiTra.tinh(don, doiTraProperties.getSoNgayDoiTra(), now), yeuCau);
    }

    /**
     * Khách hủy đơn (đặc tả 2.3.3): chỉ đơn của mình, đang CHO_XAC_NHAN / DA_XAC_NHAN, bắt buộc lý do.
     * Hoàn tồn, hoàn lượt mã; đã thanh toán -> ghi nhận hoàn tiền + outbox REFUND_REQUESTED.
     */
    @Transactional
    public DonHang huyDon(String maDonHang, Long khachHangId, String lyDo, String ip) {
        var id = layDon(maDonHang, khachHangId).getId();
        // Khóa dòng đơn: tránh đụng độ với admin đổi trạng thái cùng lúc
        var don = donHangRepository.khoaTheoId(id).orElseThrow();
        if (!choPhepHuy(don)) {
            throw new NghiepVuException(switch (don.getTrangThai()) {
                case DANG_VAN_CHUYEN -> "Đơn đang vận chuyển, không thể hủy";
                case DA_GIAO -> "Đơn đã giao, vui lòng dùng chức năng đổi / trả hàng";
                case DA_HUY -> "Đơn đã được hủy trước đó";
                default -> "Đơn không thể hủy ở trạng thái hiện tại";
            });
        }
        var now = LocalDateTime.now();
        var trangThaiCu = don.getTrangThai();

        datHangService.hoanTonVaLuotMa(don);
        atPayService.hoanTuHuyDon(don, now); // đơn đã trừ AT Pay -> trả lại vào ví
        for (var tt : thanhToanRepository.findByDonHangIdAndTrangThai(don.getId(), TrangThaiGiaoDich.DANG_CHO)) {
            tt.setTrangThai(TrangThaiGiaoDich.THAT_BAI);
        }
        if (don.getTrangThaiThanhToan() == TrangThaiThanhToan.DA_THANH_TOAN) {
            // Đơn đã trả tiền: ghi nhận hoàn tiền; việc hoàn thật do admin xử lý từ outbox
            for (var tt : thanhToanRepository.findByDonHangIdAndTrangThai(don.getId(), TrangThaiGiaoDich.THANH_CONG)) {
                tt.setTrangThai(TrangThaiGiaoDich.DA_HOAN_TIEN);
                tt.setSoTienDaHoan(tt.getSoTien());
                tt.setNgayHoan(now);
            }
            don.setTrangThaiThanhToan(TrangThaiThanhToan.DA_HOAN_TIEN);
            don.setTongTienHoan(don.getTongThanhToan());
            datHangService.ghiOutbox(don, "REFUND_REQUESTED", now);
        }

        don.setTrangThai(TrangThaiDonHang.DA_HUY);
        don.setLyDoHuy(lyDo);
        don.setNguoiHuyId(khachHangId);
        don.setNgayHuy(now);
        lichSuRepository.save(new LichSuTrangThaiDonHang(don.getId(), TrangThaiDonHang.DA_HUY,
                "Khách hủy đơn: " + lyDo, khachHangId, now));
        datHangService.ghiOutbox(don, "ORDER_CANCELLED", now);
        eventPublisher.publishEvent(new AuditEvent(khachHangId, "CUSTOMER", "ORDER_CANCEL", "DON_HANG", don.getId(),
                Map.of("trangThai", trangThaiCu.name()),
                Map.of("trangThai", TrangThaiDonHang.DA_HUY.name(), "lyDoHuy", lyDo), ip));
        log.info("Khach {} huy don {}", khachHangId, maDonHang);
        return don;
    }

    /** Tìm đơn theo mã + id khách. Đơn của người khác cũng báo "không tìm thấy" (không lộ là đơn có tồn tại). */
    public DonHang layDon(String maDonHang, Long khachHangId) {
        return donHangRepository.findByMaDonHangAndKhachHangTaiKhoanId(maDonHang, khachHangId)
                .orElseThrow(() -> new NghiepVuException("Không tìm thấy đơn hàng " + maDonHang));
    }

    /** Khách chỉ được hủy khi đơn còn Chờ xác nhận hoặc Đã xác nhận (chưa giao cho vận chuyển). */
    static boolean choPhepHuy(DonHang don) {
        return don.getTrangThai() == TrangThaiDonHang.CHO_XAC_NHAN || don.getTrangThai() == TrangThaiDonHang.DA_XAC_NHAN;
    }

    /** Ảnh đại diện (MongoDB) theo dòng đơn: chiTietId -> url. */
    public Map<Long, String> layAnh(Collection<ChiTietDonHang> cts) {
        if (cts.isEmpty()) {
            return Map.of();
        }
        var spIds = cts.stream().map(ct -> ct.getPhienBan().getSanPham().getId()).distinct().toList();
        var anhTheoSp = noiDungRepository.findBySanPhamIdIn(spIds).stream()
                .filter(nd -> nd.anhDaiDien() != null)
                .collect(Collectors.toMap(SanPhamNoiDung::getSanPhamId, SanPhamNoiDung::anhDaiDien, (a, b) -> a));
        var ketQua = new LinkedHashMap<Long, String>();
        for (var ct : cts) {
            var url = anhTheoSp.get(ct.getPhienBan().getSanPham().getId());
            if (url != null) {
                ketQua.put(ct.getId(), url);
            }
        }
        return ketQua;
    }
}
