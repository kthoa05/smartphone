package fit.iuh.smartphone.service.khachhang.sanpham;

import fit.iuh.smartphone.dto.khachhang.sanpham.KetQuaLoc;
import fit.iuh.smartphone.dto.khachhang.sanpham.LocSanPhamForm;
import fit.iuh.smartphone.dto.khachhang.sanpham.MucDem;
import fit.iuh.smartphone.dto.khachhang.sanpham.SanPhamCardView;
import fit.iuh.smartphone.entity.sanpham.DanhMuc;
import fit.iuh.smartphone.entity.sanpham.PhanLoaiSanPham;
import fit.iuh.smartphone.entity.sanpham.PhienBanSanPham;
import fit.iuh.smartphone.entity.sanpham.SanPham;
import fit.iuh.smartphone.entity.sanpham.ThuongHieu;
import fit.iuh.smartphone.entity.sanpham.TrangThaiSanPham;
import fit.iuh.smartphone.repository.sanpham.DanhMucRepository;
import fit.iuh.smartphone.repository.sanpham.GiaCoBanProjection;
import fit.iuh.smartphone.repository.sanpham.PhienBanSanPhamRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamNoiDungRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamRepository;
import fit.iuh.smartphone.repository.sanpham.ThuongHieuRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Gộp dữ liệu sản phẩm cho trang khách (home / danh sách):
 * MariaDB (san_pham + giá/tồn từ phien_ban) + MongoDB (ảnh đại diện).
 * Đây là tầng gộp dữ liệu nhiều DB (đặc tả mục 3 Spring Boot).
 */
@Service
@RequiredArgsConstructor
public class CatalogService {

    private final SanPhamRepository sanPhamRepository;
    private final PhienBanSanPhamRepository phienBanSanPhamRepository;
    private final SanPhamNoiDungRepository sanPhamNoiDungRepository;
    private final DanhMucRepository danhMucRepository;
    private final ThuongHieuRepository thuongHieuRepository;

    /** Trang gợi ý sản phẩm: cùng chính sách hiển thị với /products. */
    @Transactional(readOnly = true)
    public Page<SanPhamCardView> trangSanPhamDangBan(int page, int size) {
        int pageSize = Math.max(1, size);
        var pageable = PageRequest.of(Math.max(page, 0), pageSize, Sort.by("id").ascending());
        var active = sanPhamRepository.findAllByTrangThai(TrangThaiSanPham.DANG_BAN).stream()
                .filter(sp -> danhMucDangHienThi(sp.getDanhMuc()))
                .sorted(Comparator.comparing(SanPham::getId))
                .toList();

        var allIds = active.stream().map(SanPham::getId).toList();
        Map<Long, GiaCoBanProjection> priceMap = new HashMap<>();
        if (!allIds.isEmpty()) {
            for (var g : phienBanSanPhamRepository.timGiaCoBan(allIds)) {
                priceMap.put(g.getSanPhamId(), g);
            }
        }
        var available = active.stream().filter(sp -> priceMap.containsKey(sp.getId())).toList();
        int total = available.size();
        int from = Math.min(pageable.getPageNumber() * pageSize, total);
        int to = Math.min(from + pageSize, total);
        var selected = available.subList(from, to);
        var ids = selected.stream().map(SanPham::getId).toList();
        Map<Long, String> images = new HashMap<>();
        if (!ids.isEmpty()) {
            sanPhamNoiDungRepository.findBySanPhamIdIn(ids)
                    .forEach(nd -> images.put(nd.getSanPhamId(), nd.anhDaiDien()));
        }
        var cards = selected.stream().map(sp -> {
            var g = priceMap.get(sp.getId());
            return toCard(sp, g.getGiaMin(), g.getGiaBanMin(), images.get(sp.getId()),
                    g.getTongTon() == null ? 0L : g.getTongTon());
        }).toList();
        return new PageImpl<>(cards, pageable, total);
    }

    /** Thẻ sản phẩm đang bán theo đúng thứ tự ids (dùng cho gợi ý); id không còn bán thì bỏ qua. */
    public List<SanPhamCardView> theoDanhSachId(List<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        var spMap = new HashMap<Long, SanPham>();
        sanPhamRepository.findByIdInAndTrangThai(ids, TrangThaiSanPham.DANG_BAN).forEach(sp -> spMap.put(sp.getId(), sp));
        var giaMap = new HashMap<Long, GiaCoBanProjection>();
        phienBanSanPhamRepository.timGiaCoBan(ids).forEach(g -> giaMap.put(g.getSanPhamId(), g));
        var anhMap = new HashMap<Long, String>();
        sanPhamNoiDungRepository.findBySanPhamIdIn(ids).forEach(nd -> anhMap.put(nd.getSanPhamId(), nd.anhDaiDien()));

        return ids.stream().filter(spMap::containsKey).map(id -> {
            var g = giaMap.get(id);
            return toCard(spMap.get(id), g != null ? g.getGiaMin() : null, g != null ? g.getGiaBanMin() : null,
                    anhMap.get(id), g != null && g.getTongTon() != null ? g.getTongTon() : 0L);
        }).toList();
    }

    private SanPhamCardView toCard(SanPham sp, BigDecimal giaMin, BigDecimal giaBanMin,
                                   String anh, long tongTon) {
        return new SanPhamCardView(
                sp.getId(),
                sp.getMaSanPham(),
                sp.getTenSanPham(),
                sp.getThuongHieu() != null ? sp.getThuongHieu().getTenThuongHieu() : "",
                sp.getDanhMuc() != null ? sp.getDanhMuc().getTenDanhMuc() : "",
                sp.getPhanLoai() != null ? sp.getPhanLoai().name() : null,
                giaMin,
                giaBanMin,
                sp.getDiemDanhGiaTb(),
                sp.getSoDanhGia(),
                anh,
                tongTon
        );
    }

    // =====================================================================
    //  TÌM KIẾM + LỌC (Guest + Customer)
    //  Dữ liệu catalog nhỏ (vài chục - vài trăm máy) nên nạp 1 lần rồi lọc/sắp xếp/phân trang
    //  trên bộ nhớ: hỗ trợ tìm không dấu, nhiều từ khóa, lọc theo từng phiên bản (giá/RAM/ROM).
    //  Khi catalog lớn (hàng nghìn sản phẩm) thì đổi sang truy vấn SQL có phân trang.
    // =====================================================================

    /** Kết quả tính sẵn cho 1 sản phẩm sau khi lọc: chỉ tính trên các phiên bản KHỚP bộ lọc. */
    private record SpKhop(SanPham sp, BigDecimal giaMin, BigDecimal giaBanMin, long tongTon, BigDecimal giamMax) {
    }

    /** Bước 1: sản phẩm khách được thấy + toàn bộ phiên bản đang bán (gom theo id sản phẩm). */
    private record DuLieuDangBan(List<SanPham> sanPhams, Map<Long, List<PhienBanSanPham>> pbTheoSp) {
    }

    /** Bước 2: điều kiện lọc đã chuẩn hóa để so sánh (từ khóa / tên hãng bỏ dấu, giá "15" triệu -> 15.000.000đ). */
    private record DieuKienLoc(List<String> tuKhoa, Set<String> hang, Set<String> phanLoai, Integer dm,
                               BigDecimal giaTu, BigDecimal giaDen, String ram, String rom,
                               boolean conHang, boolean giamGia) {

        static DieuKienLoc tu(LocSanPhamForm loc) {
            return new DieuKienLoc(
                    tachTuKhoa(loc.getKeyword()),
                    loc.getBrand().stream().map(CatalogService::boDau).collect(Collectors.toSet()),
                    loc.getPhanLoai().stream().map(String::toUpperCase).collect(Collectors.toSet()),
                    loc.getDm(),
                    trieuRaDong(loc.getGiaTu()),
                    trieuRaDong(loc.getGiaDen()),
                    loc.getRam(),
                    loc.getRom(),
                    loc.isConHang(),
                    loc.isGiamGia());
        }

        /** Có điều kiện nào thuộc phiên bản (giá / RAM / ROM / còn hàng / giảm giá) không. */
        boolean locTheoPhienBan() {
            return giaTu != null || giaDen != null || !ram.isEmpty() || !rom.isEmpty() || conHang || giamGia;
        }
    }

    /**
     * Tìm kiếm + lọc + sắp xếp + phân trang cho trang danh sách sản phẩm. Mỗi bước là một hàm riêng bên dưới.
     * Lưu ý: số liệu sidebar (bước 6) đếm trên TOÀN BỘ sản phẩm đang bán, không phụ thuộc điều kiện đang lọc.
     */
    @Transactional(readOnly = true)
    public KetQuaLoc timKiem(LocSanPhamForm loc, int size) {
        var duLieu = taiSanPhamDangBan();                     // 1. tải sản phẩm + phiên bản đang bán
        var dieuKien = DieuKienLoc.tu(loc);                   // 2. chuẩn hóa điều kiện lọc
        var khop = locSanPham(duLieu, dieuKien);              // 3. lọc từng sản phẩm
        khop.sort(boSoSanh(loc.getSort()));                   // 4. sắp xếp
        var trang = phanTrang(khop, loc.getPage(), size);     // 5. cắt trang + ghép ảnh MongoDB
        return new KetQuaLoc(trang,                           // 6. số liệu cho sidebar
                demTheoHang(duLieu.sanPhams()),
                demTheoPhanLoai(duLieu.sanPhams()),
                cacMucDungLuong(duLieu, PhienBanSanPham::getRam),
                cacMucDungLuong(duLieu, PhienBanSanPham::getDungLuong),
                tenDanhMuc(loc.getDm()));
    }

    /**
     * Bước 1. Sản phẩm phải: đang bán, danh mục (và mọi danh mục cha) đang hiển thị, có ít nhất 1 phiên bản đang bán.
     * pbTheoSp giữ toàn bộ phiên bản đang bán (dùng lại ở bước 3 và để liệt kê RAM/ROM ở bước 6).
     */
    private DuLieuDangBan taiSanPhamDangBan() {
        var pbTheoSp = phienBanSanPhamRepository
                .findByDangBanTrueAndSanPhamTrangThai(TrangThaiSanPham.DANG_BAN).stream()
                .collect(Collectors.groupingBy(pb -> pb.getSanPham().getId()));
        var sanPhams = sanPhamRepository.findAllByTrangThai(TrangThaiSanPham.DANG_BAN).stream()
                .filter(sp -> danhMucDangHienThi(sp.getDanhMuc()))
                .filter(sp -> pbTheoSp.containsKey(sp.getId()))
                .toList();
        return new DuLieuDangBan(sanPhams, pbTheoSp);
    }

    /**
     * Bước 3. Mỗi sản phẩm qua 3 tầng lọc:
     * (a) cấp sản phẩm: hãng / phân khúc / danh mục;
     * (b) cấp phiên bản: giá, RAM, ROM, còn hàng, giảm giá phải đúng trên CÙNG 1 phiên bản;
     * (c) từ khóa.
     */
    private List<SpKhop> locSanPham(DuLieuDangBan duLieu, DieuKienLoc dk) {
        var khop = new ArrayList<SpKhop>();
        for (var sp : duLieu.sanPhams()) {
            if (!khopCapSanPham(sp, dk)) continue;
            var pbs = locPhienBan(duLieu.pbTheoSp().getOrDefault(sp.getId(), List.of()), dk);
            if (dk.locTheoPhienBan() && pbs.isEmpty()) continue;
            if (!khopTuKhoa(sp, pbs, dk.tuKhoa())) continue;
            khop.add(tinhKhop(sp, pbs));
        }
        return khop;
    }

    /** Bước 3a. Lọc theo hãng (so sánh không dấu), phân khúc, danh mục (danh mục cha gồm cả danh mục con). */
    private static boolean khopCapSanPham(SanPham sp, DieuKienLoc dk) {
        if (!dk.hang().isEmpty() && !dk.hang().contains(boDau(sp.getThuongHieu().getTenThuongHieu()))) return false;
        if (!dk.phanLoai().isEmpty()
                && (sp.getPhanLoai() == null || !dk.phanLoai().contains(sp.getPhanLoai().name()))) return false;
        return dk.dm() == null || thuocDanhMuc(sp.getDanhMuc(), dk.dm());
    }

    /** Bước 3b. Giữ các phiên bản thỏa MỌI điều kiện cấp phiên bản; giá so với giá bán (đã trừ giá giảm). */
    private static List<PhienBanSanPham> locPhienBan(List<PhienBanSanPham> pbs, DieuKienLoc dk) {
        return pbs.stream()
                .filter(pb -> dk.giaTu() == null || pb.getGiaBan().compareTo(dk.giaTu()) >= 0)
                .filter(pb -> dk.giaDen() == null || pb.getGiaBan().compareTo(dk.giaDen()) <= 0)
                .filter(pb -> dk.ram().isEmpty() || dk.ram().equalsIgnoreCase(pb.getRam()))
                .filter(pb -> dk.rom().isEmpty() || dk.rom().equalsIgnoreCase(pb.getDungLuong()))
                .filter(pb -> !dk.conHang() || pb.getSoLuongTon() > 0)
                .filter(pb -> !dk.giamGia() || pb.getGiaGiam() != null)
                .toList();
    }

    /**
     * Bước 3c. Ghép tên, mã, hãng, danh mục và RAM / ROM / màu của các phiên bản khớp thành 1 chuỗi không dấu;
     * mọi từ khóa đều phải xuất hiện trong chuỗi đó.
     */
    private static boolean khopTuKhoa(SanPham sp, List<PhienBanSanPham> pbs, List<String> tuKhoa) {
        if (tuKhoa.isEmpty()) return true;
        var sb = new StringBuilder();
        sb.append(sp.getTenSanPham()).append(' ').append(sp.getMaSanPham()).append(' ')
                .append(sp.getThuongHieu().getTenThuongHieu()).append(' ')
                .append(sp.getDanhMuc().getTenDanhMuc());
        for (var pb : pbs) {
            sb.append(' ').append(pb.getRam()).append(' ').append(pb.getDungLuong())
                    .append(' ').append(pb.getMauSac());
        }
        var kho = boDau(sb.toString());
        return tuKhoa.stream().allMatch(kho::contains);
    }

    /**
     * Bước 5. Cắt đúng trang cần hiện (trang vượt quá thì về trang cuối), rồi mới lấy ảnh MongoDB cho các sản phẩm
     * của trang đó trong 1 truy vấn (tránh truy vấn cho mọi sản phẩm / mỗi sản phẩm 1 lần).
     */
    private Page<SanPhamCardView> phanTrang(List<SpKhop> khop, int trangYeuCau, int size) {
        int tong = khop.size();
        int tongTrang = (int) Math.ceil(tong / (double) size);
        int trangHienTai = Math.min(Math.max(trangYeuCau, 0), Math.max(tongTrang - 1, 0));
        var cacTrang = khop.subList(Math.min(trangHienTai * size, tong), Math.min((trangHienTai + 1) * size, tong));

        var ids = cacTrang.stream().map(k -> k.sp().getId()).toList();
        Map<Long, String> anhMap = new HashMap<>();
        if (!ids.isEmpty()) {
            sanPhamNoiDungRepository.findBySanPhamIdIn(ids)
                    .forEach(nd -> anhMap.put(nd.getSanPhamId(), nd.anhDaiDien()));
        }
        var cards = cacTrang.stream()
                .map(k -> toCard(k.sp(), k.giaMin(), k.giaBanMin(), anhMap.get(k.sp().getId()), k.tongTon()))
                .toList();
        return new PageImpl<>(cards, PageRequest.of(trangHienTai, size), tong);
    }

    /**
     * Bước 6. Danh sách hãng lấy từ bảng thuong_hieu (hãng mới chưa có sản phẩm vẫn hiện, số lượng = 0),
     * bỏ các hãng chỉ còn sản phẩm bị ẩn (vd Anker khi ẩn danh mục Phụ kiện).
     */
    private List<MucDem> demTheoHang(List<SanPham> sanPhams) {
        var demHang = sanPhams.stream()
                .collect(Collectors.groupingBy(sp -> sp.getThuongHieu().getTenThuongHieu(), Collectors.counting()));
        var hangAn = hangBiAn();
        return thuongHieuRepository.findAllByOrderByTenThuongHieuAsc().stream()
                .filter(h -> !hangAn.contains(h.getTenThuongHieu()))
                .map(h -> new MucDem(h.getTenThuongHieu(), h.getTenThuongHieu(),
                        demHang.getOrDefault(h.getTenThuongHieu(), 0L)))
                .toList();
    }

    /** Bước 6. Số sản phẩm theo từng phân khúc (đủ 3 phân khúc, kể cả phân khúc 0 sản phẩm). */
    private static List<MucDem> demTheoPhanLoai(List<SanPham> sanPhams) {
        var dem = sanPhams.stream().filter(sp -> sp.getPhanLoai() != null)
                .collect(Collectors.groupingBy(SanPham::getPhanLoai, Collectors.counting()));
        var kq = new ArrayList<MucDem>();
        for (var pl : PhanLoaiSanPham.values()) {
            kq.add(new MucDem(pl.name(), nhanPhanLoai(pl), dem.getOrDefault(pl, 0L)));
        }
        return kq;
    }

    /** Bước 6. Các mức RAM hoặc ROM đang có, không trùng, sắp tăng dần theo dung lượng thật (8GB < 12GB < 1TB). */
    private static List<String> cacMucDungLuong(DuLieuDangBan duLieu, Function<PhienBanSanPham, String> layGiaTri) {
        return duLieu.pbTheoSp().values().stream().flatMap(List::stream)
                .map(layGiaTri)
                .filter(x -> x != null && !x.isBlank())
                .distinct()
                .sorted(Comparator.comparingLong(CatalogService::dungLuongRaMB))
                .toList();
    }

    /** Bước 6. Tên danh mục đang lọc, để hiện trên chip "Danh mục: ...". */
    private String tenDanhMuc(Integer dm) {
        return dm == null ? null : danhMucRepository.findById(dm).map(DanhMuc::getTenDanhMuc).orElse(null);
    }

    private static final Set<String> HANG_AN_THU_CONG = Set.of("anker");

    /**
     * Hãng không hiện trong menu / bộ lọc cho khách:
     *  - hãng CÓ sản phẩm nhưng không còn sản phẩm nào hiện ra (ngừng bán hoặc danh mục bị ẩn), và
     *  - hãng nằm trong HANG_AN_THU_CONG (vd Anker).
     * Hãng mới chưa có sản phẩm nào vẫn hiện (không nằm trong tập này).
     */
    @Transactional(readOnly = true)
    public Set<String> hangBiAn() {
        var hienRa = sanPhamRepository.findAllByTrangThai(TrangThaiSanPham.DANG_BAN).stream()
                .filter(sp -> danhMucDangHienThi(sp.getDanhMuc()))
                .map(CatalogService::tenHang)
                .collect(Collectors.toSet());
        var an = sanPhamRepository.findAll().stream()
                .map(CatalogService::tenHang)
                .filter(ten -> !ten.isEmpty() && !hienRa.contains(ten))
                .collect(Collectors.toCollection(HashSet::new));
        thuongHieuRepository.findAll().stream()
                .map(ThuongHieu::getTenThuongHieu)
                .filter(ten -> ten != null && HANG_AN_THU_CONG.contains(ten.trim().toLowerCase(Locale.ROOT)))
                .forEach(an::add);
        return an;
    }

    private static String tenHang(SanPham sp) {
        return sp.getThuongHieu() == null ? "" : sp.getThuongHieu().getTenThuongHieu();
    }

    public static String nhanPhanLoai(PhanLoaiSanPham pl) {
        return switch (pl) {
            case ENTRY_LEVEL -> "Phổ thông / Entry-level";
            case MID_RANGE -> "Tầm trung / Mid-range";
            case FLAGSHIP -> "Cao cấp / Flagship";
        };
    }

    private SpKhop tinhKhop(SanPham sp, List<PhienBanSanPham> pbs) {
        if (pbs.isEmpty()) {
            return new SpKhop(sp, null, null, 0L, null);
        }
        var giaMin = pbs.stream().map(PhienBanSanPham::getGia).min(Comparator.naturalOrder()).orElse(null);
        var giaBanMin = pbs.stream().map(PhienBanSanPham::getGiaBan).min(Comparator.naturalOrder()).orElse(null);
        long tongTon = pbs.stream().mapToLong(PhienBanSanPham::getSoLuongTon).sum();
        var giamMax = pbs.stream().map(pb -> pb.getGia().subtract(pb.getGiaBan()))
                .max(Comparator.naturalOrder()).orElse(BigDecimal.ZERO);
        return new SpKhop(sp, giaMin, giaBanMin, tongTon, giamMax);
    }

    private Comparator<SpKhop> boSoSanh(String sort) {
        Comparator<SpKhop> theoId = Comparator.comparing(k -> k.sp().getId());
        Comparator<BigDecimal> tang = Comparator.nullsLast(Comparator.<BigDecimal>naturalOrder());
        Comparator<BigDecimal> giam = Comparator.nullsLast(Comparator.<BigDecimal>reverseOrder());
        return switch (sort) {
            case "gia-tang" -> Comparator.comparing(SpKhop::giaBanMin, tang).thenComparing(theoId);
            case "gia-giam" -> Comparator.comparing(SpKhop::giaBanMin, giam).thenComparing(theoId);
            case "giam-nhieu" -> Comparator.comparing(SpKhop::giamMax, giam).thenComparing(theoId);
            case "rating" -> Comparator.<SpKhop, BigDecimal>comparing(k -> k.sp().getDiemDanhGiaTb(), giam)
                    .thenComparing(Comparator.<SpKhop>comparingInt(k -> k.sp().getSoDanhGia()).reversed())
                    .thenComparing(theoId);
            case "moi" -> Comparator.<SpKhop, java.time.LocalDateTime>comparing(k -> k.sp().getNgayTao(),
                    Comparator.nullsLast(Comparator.<java.time.LocalDateTime>reverseOrder())).thenComparing(theoId);
            default -> theoId;
        };
    }

    /** Nhóm danh mục có thể lồng nhiều cấp, không chỉ 1 cấp cha-con. */
    private static boolean thuocDanhMuc(DanhMuc dm, Integer id) {
        var seen = new HashSet<Integer>();
        for (var current = dm; current != null && seen.add(current.getId()); current = current.getDanhMucCha()) {
            if (id.equals(current.getId())) return true;
        }
        return false;
    }

    /** Danh mục bị ẩn (hoặc có cha bị ẩn) không được xuất hiện bên Customer. */
    private static boolean danhMucDangHienThi(DanhMuc dm) {
        var seen = new HashSet<Integer>();
        for (var current = dm; current != null; current = current.getDanhMucCha()) {
            if (!seen.add(current.getId()) || !current.isHienThi()) return false;
        }
        return dm != null;
    }

    /** "15" / "15,5" (triệu) -> VND; rỗng / sai định dạng / âm -> null (bỏ qua điều kiện). */
    private static BigDecimal trieuRaDong(String trieu) {
        if (trieu == null || trieu.isBlank()) return null;
        try {
            var v = new BigDecimal(trieu.trim().replace(',', '.'));
            return v.signum() < 0 ? null : v.multiply(BigDecimal.valueOf(1_000_000));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Tối đa 6 từ khóa, đã bỏ dấu + chữ thường. */
    private static List<String> tachTuKhoa(String keyword) {
        if (keyword == null || keyword.isBlank()) return List.of();
        return Arrays.stream(boDau(keyword).split("\\s+")).filter(t -> !t.isEmpty()).limit(6).toList();
    }

    /** Bo dau tieng Viet + chu thuong de tim "dien thoai" ra "Điện thoại". */
    static String boDau(String s) {
        if (s == null) return "";
        var n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return n.replace('đ', 'd').replace('Đ', 'D').toLowerCase(Locale.ROOT);
    }

    /** "8GB" -> 8192, "1TB" -> 1048576 để sắp xếp tăng dần đúng thứ tự. */
    private static long dungLuongRaMB(String s) {
        var m = java.util.regex.Pattern.compile("(\\d+)\\s*(TB|GB|MB)?", java.util.regex.Pattern.CASE_INSENSITIVE).matcher(s);
        if (!m.find()) return Long.MAX_VALUE;
        long so = Long.parseLong(m.group(1));
        var dv = m.group(2) == null ? "GB" : m.group(2).toUpperCase(Locale.ROOT);
        return switch (dv) {
            case "TB" -> so * 1024 * 1024;
            case "GB" -> so * 1024;
            default -> so;
        };
    }

    public long demSanPhamDangBan() {
        return sanPhamRepository.countByTrangThai(TrangThaiSanPham.DANG_BAN);
    }
}