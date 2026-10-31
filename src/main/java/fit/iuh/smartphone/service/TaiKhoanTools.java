package fit.iuh.smartphone.service;

import fit.iuh.smartphone.entity.DonHang;
import fit.iuh.smartphone.repository.DonHangRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Tool can biet khach la ai. khachHangId lay tu JWT va di qua ToolContext, model khong thay va khong truyen duoc,
 * nen khong the tra du lieu nguoi khac. Khong tra dia chi, so dien thoai, email cho model.
 */
@Component
@RequiredArgsConstructor
public class TaiKhoanTools {

    public static final String KHOA_KHACH_HANG = "khachHangId";
    private static final String CAN_DANG_NHAP = "Khách chưa đăng nhập, hãy mời khách đăng nhập để xem thông tin này.";
    private static final int SO_DON_GAN_DAY = 3;

    private final KhuyenMaiService khuyenMaiService;
    private final DatHangService datHangService;
    private final DonHangRepository donHangRepository;

    public record MaGiam(String ma, String ten, String moTa, LocalDateTime hetHan) {
    }

    public record SanPhamTrongDon(String ten, String phienBan, int soLuong) {
    }

    public record DonTomTat(String maDon, LocalDateTime ngayDat, String trangThai, String thanhToan, BigDecimal tongTien,
                            List<SanPhamTrongDon> sanPham) {
    }

    @Tool(description = "Xem các mã giảm giá khách đang đăng nhập còn dùng được.")
    public Object xemVoucher(ToolContext ngCanh) {
        var khachHangId = layKhach(ngCanh);
        if (khachHangId == null) {
            return CAN_DANG_NHAP;
        }
        return khuyenMaiService.voucherCuaTaiKhoan(datHangService.layKhach(khachHangId)).stream()
                .map(km -> new MaGiam(km.getMaKhuyenMai(), km.getTenKhuyenMai(), km.getMoTa(), km.getNgayKetThuc()))
                .toList();
    }

    @Tool(description = "Tra cứu đơn hàng của chính khách đang đăng nhập. Có mã đơn thì xem đơn đó, không có mã thì xem 3 đơn gần nhất.")
    public Object traCuuDon(@ToolParam(required = false, description = "Mã đơn hàng, ví dụ DH261030001") String maDon,
                            ToolContext ngCanh) {
        var khachHangId = layKhach(ngCanh);
        if (khachHangId == null) {
            return CAN_DANG_NHAP;
        }
        if (maDon != null && !maDon.isBlank()) {
            try {
                return List.of(tomTat(datHangService.layDonCuaKhach(maDon.strip().toUpperCase(), khachHangId)));
            } catch (NghiepVuException e) {
                return "Không tìm thấy đơn " + maDon + " trong tài khoản của khách.";
            }
        }
        return donHangRepository.findByKhachHangTaiKhoanIdOrderByNgayLapDesc(khachHangId, PageRequest.of(0, SO_DON_GAN_DAY))
                .stream().map(TaiKhoanTools::tomTat).toList();
    }

    private static DonTomTat tomTat(DonHang don) {
        return new DonTomTat(don.getMaDonHang(), don.getNgayLap(), don.getTrangThai().getNhan(),
                don.getTrangThaiThanhToan().getNhan(), don.getTongThanhToan(),
                don.getChiTiets().stream()
                        .map(ct -> new SanPhamTrongDon(ct.getTenSanPham(), ct.getNhanPhienBan(), ct.getSoLuong())).toList());
    }

    private static Long layKhach(ToolContext ngCanh) {
        Map<String, Object> duLieu = ngCanh == null ? Map.of() : ngCanh.getContext();
        return duLieu.get(KHOA_KHACH_HANG) instanceof Long id ? id : null;
    }
}
