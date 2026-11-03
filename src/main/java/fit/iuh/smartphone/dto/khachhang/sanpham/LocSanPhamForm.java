package fit.iuh.smartphone.dto.khachhang.sanpham;

import lombok.Getter;
import lombok.Setter;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Tham so tim kiem / loc san pham (GET /products?...). Guest + Customer dung chung.
 * Toan bo field la String/List<String>/Integer de tham so sai khong lam vo binding (se bi bo qua).
 * Gia nhap theo DON VI TRIEU dong (vd 15 = 15.000.000d).
 */
@Getter
@Setter
public class LocSanPhamForm {

    public static final String SORT_MAC_DINH = "mac-dinh";
    public static final Set<String> SORT_HOP_LE =
            Set.of(SORT_MAC_DINH, "moi", "gia-tang", "gia-giam", "rating", "giam-nhieu");

    private String keyword = "";
    private List<String> brand = new ArrayList<>();      // ten thuong hieu (Apple, Samsung...)
    private List<String> phanLoai = new ArrayList<>();   // ENTRY_LEVEL / MID_RANGE / FLAGSHIP
    private String ram = "";                              // vd "8GB"
    private String rom = "";                              // vd "256GB" (cot dung_luong)
    private String giaTu = "";                            // trieu dong
    private String giaDen = "";                           // trieu dong
    private boolean conHang;
    private boolean giamGia;
    private Integer dm;                                   // danh muc (cha hoac con)
    private String sort = SORT_MAC_DINH;
    private Integer page = 0;

    /** Lam sach du lieu nguoi dung gui len. Goi 1 lan ngay sau khi bind. */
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

    // ---------- Tien ich cho Thymeleaf ----------

    public boolean coBrand(String ten) {
        return brand.stream().anyMatch(b -> b.equalsIgnoreCase(ten));
    }

    public boolean coPhanLoai(String ma) {
        return phanLoai.stream().anyMatch(p -> p.equalsIgnoreCase(ma));
    }

    /** Co dieu kien loc / tim nao (khong tinh sap xep, trang). */
    public boolean coLoc() {
        return !keyword.isEmpty() || !brand.isEmpty() || !phanLoai.isEmpty() || !ram.isEmpty()
                || !rom.isEmpty() || !giaTu.isEmpty() || !giaDen.isEmpty() || conHang || giamGia || dm != null;
    }

    public boolean sortLaMacDinh() {
        return SORT_MAC_DINH.equals(sort);
    }

    /**
     * Query string (da encode, KHONG co page, KHONG co dau ? dau) de giu bo loc khi chuyen trang / bo 1 chip.
     * boLoai/boGiaTri: bo 1 dieu kien ra khoi query (null = giu het). boLoai: keyword, brand, phanLoai,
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