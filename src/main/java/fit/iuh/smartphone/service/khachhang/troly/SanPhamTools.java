package fit.iuh.smartphone.service.khachhang.troly;

import fit.iuh.smartphone.dto.khachhang.sanpham.LocSanPhamForm;
import fit.iuh.smartphone.dto.khachhang.sanpham.SanPhamCardView;
import fit.iuh.smartphone.repository.sanpham.PhienBanSanPhamRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamNoiDungRepository;
import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import fit.iuh.smartphone.service.khachhang.sanpham.CatalogService;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Tool cho trợ lý AI, chỉ đọc. Giá và tồn luôn lấy từ MariaDB qua service, không lấy từ vector. */
@Component
@RequiredArgsConstructor
public class SanPhamTools {

    private static final int SO_KET_QUA_TIM = 5;
    private static final int SO_SAN_PHAM_SO_SANH = 3;
    private static final int NGUONG_SAP_HET = 5;

    private final CatalogService catalogService;
    private final PhienBanSanPhamRepository phienBanRepository;
    private final SanPhamNoiDungRepository noiDungRepository;

    public record KetQuaTim(String ten, String hang, BigDecimal giaTu, boolean conHang) {
    }

    public record PhienBanGia(Long phienBanId, String phienBan, BigDecimal giaNiemYet, BigDecimal giaBan, String tinhTrang) {
    }

    public record GiaSanPham(String ten, List<PhienBanGia> phienBan) {
    }

    public record CotSoSanh(String ten, String hang, BigDecimal giaTu, Map<String, Object> thongSo) {
    }

    @Tool(description = "Tìm sản phẩm đang bán theo từ khóa trong tên, hãng và giá tối đa. Trả về tên, hãng, giá thấp nhất, còn hàng hay không.")
    public List<KetQuaTim> timSanPham(
            @ToolParam(required = false, description = "Từ khóa trong tên sản phẩm, ví dụ iPhone 17") String tuKhoa,
            @ToolParam(required = false, description = "Tên hãng, ví dụ Samsung") String hang,
            @ToolParam(required = false, description = "Giá tối đa, đơn vị triệu đồng") Double giaToiDaTrieu) {
        var loc = new LocSanPhamForm();
        loc.setKeyword(tuKhoa == null ? "" : tuKhoa);
        if (hang != null && !hang.isBlank()) {
            loc.setBrand(new ArrayList<>(List.of(hang)));
        }
        if (giaToiDaTrieu != null) {
            loc.setGiaDen(String.valueOf(giaToiDaTrieu));
        }
        return catalogService.timKiem(loc, SO_KET_QUA_TIM).trang().getContent().stream()
                .map(sp -> new KetQuaTim(sp.tenSanPham(), sp.tenThuongHieu(), sp.giaBanMin(), sp.tongTon() > 0))
                .toList();
    }

    @Tool(description = "Xem giá và tình trạng hàng của từng phiên bản theo tên sản phẩm. Dùng khi khách hỏi giá hoặc còn hàng không.")
    public List<GiaSanPham> xemGiaTon(@ToolParam(description = "Tên sản phẩm, ví dụ iPhone 17 Pro Max") String tenSanPham) {
        return timTheoTen(tenSanPham).stream().limit(SO_SAN_PHAM_SO_SANH).map(sp -> new GiaSanPham(sp.tenSanPham(),
                phienBanRepository.findBySanPhamIdOrderByGiaAsc(sp.id()).stream()
                        .filter(pb -> pb.isDangBan())
                        .map(pb -> new PhienBanGia(pb.getId(), GioHangService.nhanPhienBan(pb), pb.getGia(), pb.getGiaBan(),
                                tinhTrang(pb.getSoLuongTon())))
                        .toList()))
                .toList();
    }

    @Tool(description = "So sánh tối đa 3 sản phẩm theo tên: giá thấp nhất và thông số kỹ thuật.")
    public List<CotSoSanh> soSanh(@ToolParam(description = "Danh sách tên sản phẩm, tối đa 3") List<String> tenSanPham) {
        return tenSanPham.stream().limit(SO_SAN_PHAM_SO_SANH)
                .flatMap(ten -> timTheoTen(ten).stream().limit(1))
                .map(sp -> new CotSoSanh(sp.tenSanPham(), sp.tenThuongHieu(), sp.giaBanMin(),
                        noiDungRepository.findBySanPhamId(sp.id()).map(nd -> nd.getThongSoKyThuat()).orElse(Map.of())))
                .toList();
    }

    /** Khớp đúng tên xếp trước: "iPhone 17" ưu tiên iPhone 17, không phải iPhone 17 Pro. */
    private List<SanPhamCardView> timTheoTen(String ten) {
        var loc = new LocSanPhamForm();
        loc.setKeyword(ten);
        return catalogService.timKiem(loc, SO_KET_QUA_TIM).trang().getContent().stream()
                .sorted(Comparator.comparing(sp -> !sp.tenSanPham().equalsIgnoreCase(ten.strip())))
                .toList();
    }

    private static String tinhTrang(int ton) {
        if (ton <= 0) {
            return "Hết hàng";
        }
        return ton <= NGUONG_SAP_HET ? "Sắp hết hàng" : "Còn hàng";
    }
}
