package fit.iuh.smartphone.service.khachhang.troly;

import fit.iuh.smartphone.entity.donhang.DonHang;
import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.dathang.DatHangService;
import fit.iuh.smartphone.service.khachhang.dathang.KhuyenMaiService;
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
 * Tool cần biết khách là ai. khachHangId lấy từ JWT và đi qua ToolContext, model không thấy và không truyền được,
 * nên không thể trả dữ liệu người khác. Không trả địa chỉ, số điện thoại, email cho model.
 */
@Component
@RequiredArgsConstructor
public class TaiKhoanTools {

    public static final String KHOA_KHACH_HANG = "khachHangId";
    public static final String KHOA_HOI_THOAI = "maHoiThoai";
    private static final String CAN_DANG_NHAP = "Khách chưa đăng nhập, hãy mời khách đăng nhập để xem thông tin này.";
    private static final int SO_DON_GAN_DAY = 3;

    private final KhuyenMaiService khuyenMaiService;
    private final DatHangService datHangService;
    private final DonNhapService donNhapService;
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

    @Tool(description = "Tạo đơn nháp cho khách đang đăng nhập, chỉ khi khách đã chọn rõ phiên bản và nói muốn mua. "
            + "Không phải đặt hàng thật: khách phải tự bấm nút Xác nhận trên khung chat. Lấy phienBanId từ công cụ xemGiaTon.")
    public String taoDonNhap(@ToolParam(description = "phienBanId từ xemGiaTon") Long phienBanId,
                             @ToolParam(description = "Số lượng, từ 1 đến 3") int soLuong, ToolContext ngCanh) {
        var khachHangId = layKhach(ngCanh);
        if (khachHangId == null) {
            return "Chưa tạo đơn nháp nào vì khách chưa đăng nhập. Hãy mời khách đăng nhập rồi đặt lại.";
        }
        try {
            var nhap = donNhapService.tao((String) ngCanh.getContext().get(KHOA_HOI_THOAI), khachHangId, phienBanId, soLuong);
            return "Đã tạo đơn nháp: " + nhap.soLuong() + " x " + nhap.tenSanPham() + " (" + nhap.phienBan() + "), tổng "
                    + nhap.tongThanhToan() + " đồng, thanh toán khi nhận hàng. Khung chat đang hiện thẻ xác nhận, "
                    + "hãy nhắc khách kiểm tra rồi bấm nút Xác nhận đặt hàng.";
        } catch (NghiepVuException e) {
            return "Không tạo được đơn nháp: " + e.getMessage();
        }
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
