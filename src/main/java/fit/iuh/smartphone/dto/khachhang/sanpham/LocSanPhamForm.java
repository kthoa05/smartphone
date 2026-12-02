package fit.iuh.smartphone.dto.khachhang.sanpham;

import lombok.Getter;
import lombok.Setter;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Tham số tìm kiếm / lọc sản phẩm (GET /products?...). Guest + Customer dùng chung.
 * Toàn bộ field là String/List<String>/Integer để tham số sai không làm vỡ binding (sẽ bị bỏ qua).
 * Giá nhập theo ĐƠN VỊ TRIỆU đồng (vd 15 = 15.000.000đ).
 */
@Getter
@Setter
public class LocSanPhamForm {

    public static final String SORT_MAC_DINH = "mac-dinh";
    public static final Set<String> SORT_HOP_LE =
            Set.of(SORT_MAC_DINH, "moi", "gia-tang", "gia-giam", "rating", "giam-nhieu");

    private String keyword = "";
    private List<String> brand = new ArrayList<>();      // tên thương hiệu (Apple, Samsung...)
    private List<String> phanLoai = new ArrayList<>();   // ENTRY_LEVEL / MID_RANGE / FLAGSHIP
    private String ram = "";                              // vd "8GB"
    private String rom = "";                              // vd "256GB" (cột dung_luong)
    private String giaTu = "";                            // triệu đồng
    private String giaDen = "";                           // triệu đồng
    private boolean conHang;
    private boolean giamGia;
    private Integer dm;                                   // danh mục (cha hoặc con)
    private String sort = SORT_MAC_DINH;
    private Integer page = 0;

    /** Làm sạch dữ liệu người dùng gửi lên. Gọi 1 lần ngay sau khi bind. */
    public void chuanHoa() {
        keyword = keyword == null ? "" : keyword.trim();
        if (keyword.length() > 100) {
            keyword = keyword.substring(0, 100);
        }
        brand = lamSach(brand);
        phanLoai = lamSach(phanLoai);
        ram = ram == null ? "" : ram.trim();
        rom = rom == null ? "" : rom.trim();
        giaTu = giaTu == null ? "" : giaTu.trim();
        giaDen = giaDen == null ? "" : giaDen.trim();
        if (sort == null || !SORT_HOP_LE.contains(sort)) {
            sort = SORT_MAC_DINH;
        }
        if (page == null || page < 0) {
            page = 0;
        }
    }

    private static List<String> lamSach(List<String> ds) {
        var kq = new ArrayList<String>();
        if (ds != null) {
            for (var x : ds) {
                if (x != null && !x.isBlank() && !kq.contains(x.trim())) {
                    kq.add(x.trim());
                }
            }
        }
        return kq;
    }

    // ---------- Tiện ích cho Thymeleaf ----------

    public boolean coBrand(String ten) {
        return brand.stream().anyMatch(b -> b.equalsIgnoreCase(ten));
    }

    public boolean coPhanLoai(String ma) {
        return phanLoai.stream().anyMatch(p -> p.equalsIgnoreCase(ma));
    }

    /** Có điều kiện lọc / tìm nào (không tính sắp xếp, trang). */
    public boolean coLoc() {
        return !keyword.isEmpty() || !brand.isEmpty() || !phanLoai.isEmpty() || !ram.isEmpty()
                || !rom.isEmpty() || !giaTu.isEmpty() || !giaDen.isEmpty() || conHang || giamGia || dm != null;
    }

    public boolean sortLaMacDinh() {
        return SORT_MAC_DINH.equals(sort);
    }

    /**
     * Query string (đã encode, KHÔNG có page, KHÔNG có dấu ? đầu) để giữ bộ lọc khi chuyển trang / bỏ 1 chip.
     * boLoai/boGiaTri: bỏ 1 điều kiện ra khỏi query (null = giữ hết). boLoai: keyword, brand, phanLoai,
     * ram, rom, gia, conHang, giamGia, dm.
     */
    public String queryString(String boLoai, String boGiaTri) {
        var sb = new StringBuilder();
        if (!"keyword".equals(boLoai)) add(sb, "keyword", keyword);
        for (var b : brand) {
            if (!("brand".equals(boLoai) && b.equalsIgnoreCase(boGiaTri))) add(sb, "brand", b);
        }
        for (var p : phanLoai) {
            if (!("phanLoai".equals(boLoai) && p.equalsIgnoreCase(boGiaTri))) add(sb, "phanLoai", p);
        }
        if (!"ram".equals(boLoai)) add(sb, "ram", ram);
        if (!"rom".equals(boLoai)) add(sb, "rom", rom);
        if (!"gia".equals(boLoai)) {
            add(sb, "giaTu", giaTu);
            add(sb, "giaDen", giaDen);
        }
        if (conHang && !"conHang".equals(boLoai)) add(sb, "conHang", "true");
        if (giamGia && !"giamGia".equals(boLoai)) add(sb, "giamGia", "true");
        if (dm != null && !"dm".equals(boLoai)) add(sb, "dm", String.valueOf(dm));
        if (!sortLaMacDinh()) add(sb, "sort", sort);
        return sb.toString();
    }

    private static void add(StringBuilder sb, String k, String v) {
        if (v == null || v.isEmpty()) return;
        if (sb.length() > 0) sb.append('&');
        sb.append(k).append('=').append(UriUtils.encode(v, StandardCharsets.UTF_8));
    }
}