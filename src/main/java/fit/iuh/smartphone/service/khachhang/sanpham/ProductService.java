package fit.iuh.smartphone.service.khachhang.sanpham;

import fit.iuh.smartphone.dto.khachhang.sanpham.SanPhamChiTietView.*;
import fit.iuh.smartphone.dto.khachhang.sanpham.SanPhamChiTietView;
import fit.iuh.smartphone.dto.khachhang.sanpham.SoSanhView.*;
import fit.iuh.smartphone.dto.khachhang.sanpham.SoSanhView;
import fit.iuh.smartphone.entity.danhgia.DanhGia;
import fit.iuh.smartphone.entity.donhang.ChiTietDonHang;
import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import fit.iuh.smartphone.entity.khuyenmai.KhuyenMai;
import fit.iuh.smartphone.entity.khuyenmai.LoaiGiam;
import fit.iuh.smartphone.entity.khuyenmai.TrangThaiKhuyenMai;
import fit.iuh.smartphone.entity.sanpham.PhanLoaiSanPham;
import fit.iuh.smartphone.entity.sanpham.PhienBanSanPham;
import fit.iuh.smartphone.entity.sanpham.SanPham;
import fit.iuh.smartphone.entity.sanpham.SanPhamNoiDung;
import fit.iuh.smartphone.entity.sanpham.TrangThaiSanPham;
import fit.iuh.smartphone.repository.danhgia.DanhGiaRepository;
import fit.iuh.smartphone.repository.donhang.ChiTietDonHangRepository;
import fit.iuh.smartphone.repository.khuyenmai.KhuyenMaiRepository;
import fit.iuh.smartphone.repository.sanpham.GiaCoBanProjection;
import fit.iuh.smartphone.repository.sanpham.PhienBanSanPhamRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamNoiDungRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamRepository;
import fit.iuh.smartphone.repository.taikhoan.KhachHangRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Trang chi tiết sản phẩm (/products/{id}), so sánh (/products/compare) và đánh giá.
 * MariaDB: sản phẩm, phiên bản (giá/tồn), đánh giá, đơn hàng. MongoDB: mô tả, hình ảnh, thông số kỹ thuật.
 */
@Service
@RequiredArgsConstructor
public class ProductService {

    private static final int GIOI_HAN_SO_SANH = 3;
    private static final int SO_DANH_GIA_MOI_TRANG = 10;
    private static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Pattern SO_DUNG_LUONG = Pattern.compile("(\\d+)\\s*(TB|GB)?", Pattern.CASE_INSENSITIVE);

    private final SanPhamRepository sanPhamRepository;
    private final PhienBanSanPhamRepository phienBanRepository;
    private final SanPhamNoiDungRepository noiDungRepository;
    private final DanhGiaRepository danhGiaRepository;
    private final ChiTietDonHangRepository chiTietDonHangRepository;
    private final KhachHangRepository khachHangRepository;
    private final KhuyenMaiRepository khuyenMaiRepository;

    // ---------- Định nghĩa các dòng thông số (nhóm, nhãn, đường dẫn trong thongSoKyThuat của Mongo) ----------

    private record DongDef(String nhom, String nhan, String[] duongDan) {
    }

    private static DongDef d(String nhom, String nhan, String... duongDan) {
        return new DongDef(nhom, nhan, duongDan);
    }

    private static final List<DongDef> DEFS = List.of(
            d("Màn hình & Hiển thị", "Kích thước", "manHinh", "kichThuoc"),
            d("Màn hình & Hiển thị", "Công nghệ màn hình", "manHinh", "loai"),
            d("Màn hình & Hiển thị", "Độ phân giải", "manHinh", "doPhanGiai"),
            d("Màn hình & Hiển thị", "Tần số quét", "manHinh", "tanSoQuet"),
            d("Vi xử lý & Hệ điều hành", "Chipset", "chip"),
            d("Vi xử lý & Hệ điều hành", "Hệ điều hành", "heDieuHanh"),
            d("Camera", "Camera chính", "camera", "chinh"),
            d("Camera", "Camera phụ", "camera", "phu"),
            d("Camera", "Camera trước", "camera", "truoc"),
            d("Pin & Sạc", "Dung lượng pin", "pin", "dungLuong"),
            d("Pin & Sạc", "Sạc", "pin", "sac"),
            d("Kết nối & Thiết kế", "Kết nối", "ketNoi"),
            d("Kết nối & Thiết kế", "Trọng lượng", "trongLuong"));

    private static final Map<String, String> ICON = Map.of(
            "Tổng quan", "info",
            "Màn hình & Hiển thị", "smartphone",
            "Vi xử lý & Hệ điều hành", "memory",
            "Camera", "photo_camera",
            "Pin & Sạc", "battery_charging_full",
            "Kết nối & Thiết kế", "settings_input_antenna");

    /** Đọc 1 giá trị lồng nhau trong thongSoKyThuat; list -> nối bằng ", "; không có -> null. */
    private static String giaTri(Map<String, Object> goc, String[] duongDan) {
        Object cur = goc;
        for (String k : duongDan) {
            if (!(cur instanceof Map<?, ?> m)) {
                return null;
            }
            cur = m.get(k);
        }
        if (cur == null) {
            return null;
        }
        if (cur instanceof Collection<?> c) {
            var s = c.stream().map(String::valueOf).collect(Collectors.joining(", "));
            return s.isBlank() ? null : s;
        }
        var s = String.valueOf(cur).trim();
        return s.isEmpty() ? null : s;
    }

    private static List<NhomThongSo> nhomThongSo(Map<String, Object> ts) {
        if (ts == null) {
            return List.of();
        }
        var theoNhom = new LinkedHashMap<String, List<DongThongSo>>();
        for (var def : DEFS) {
            var v = giaTri(ts, def.duongDan());
            if (v != null) {
                theoNhom.computeIfAbsent(def.nhom(), k -> new ArrayList<>()).add(new DongThongSo(def.nhan(), v));
            }
        }
        return theoNhom.entrySet().stream()
                .map(e -> new NhomThongSo(e.getKey(), ICON.getOrDefault(e.getKey(), "info"), e.getValue()))
                .toList();
    }

    private static String nhanPhanLoai(PhanLoaiSanPham p) {
        if (p == null) {
            return "Phụ kiện";
        }
        return switch (p) {
            case FLAGSHIP -> "Flagship";
            case MID_RANGE -> "Tầm trung";
            case ENTRY_LEVEL -> "Phổ thông";
        };
    }

    // ================= CHI TIẾT SẢN PHẨM =================

    @Transactional(readOnly = true)
    public SanPhamChiTietView chiTiet(Long id, Integer sao, Long khachHangId) {
        var sp = sanPhamRepository.findByIdAndTrangThai(id, TrangThaiSanPham.DANG_BAN)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));
        // Danh mục ẩn: không cho vào trang chi tiết bằng URL trực tiếp.
        var dm = sp.getDanhMuc();
        var visited = new HashSet<Integer>();
        for (var current = dm; current != null; current = current.getDanhMucCha()) {
            if (!visited.add(current.getId()) || !current.isHienThi()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Danh mục sản phẩm đang bị ẩn");
            }
        }
        var nd = noiDungRepository.findBySanPhamId(id).orElse(null);

        // --- Phiên bản + giá Edu dự kiến ---
        var edu = voucherEdu();
        var phienBans = phienBanRepository.findBySanPhamIdOrderByGiaAsc(id).stream()
                .filter(PhienBanSanPham::isDangBan)
                .map(pb -> new PhienBanView(pb.getId(), pb.getSku(), pb.getMauSac(), pb.getRam(), pb.getDungLuong(),
                        pb.getGia(), pb.getGiaBan(), giaEdu(edu, id, pb.getGiaBan()), pb.getSoLuongTon()))
                .toList();
        if (phienBans.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Sản phẩm chưa có phiên bản đang bán");
        }
        var macDinh = phienBans.stream().filter(p -> p.ton() > 0)
                .min(Comparator.comparing(PhienBanView::giaBan))
                .or(() -> phienBans.stream().findFirst())
                .map(PhienBanView::id).orElse(null);

        // --- Đánh giá ---
        var dem = new HashMap<Integer, Long>();
        danhGiaRepository.demTheoSao(id).forEach(r -> dem.put(r.getSao(), r.getSoLuong()));
        long tong = dem.values().stream().mapToLong(Long::longValue).sum();
        var thanhSao = new ArrayList<SaoThanh>();
        for (int s = 5; s >= 1; s--) {
            long n = dem.getOrDefault(s, 0L);
            thanhSao.add(new SaoThanh(s, (int) n, tong == 0 ? 0 : (int) Math.round(n * 100.0 / tong)));
        }

        Integer saoLoc = (sao != null && sao >= 1 && sao <= 5) ? sao : null;
        var dgs = danhGiaRepository.timTheoSanPham(id, saoLoc, PageRequest.of(0, SO_DANH_GIA_MOI_TRANG));
        var nhanMap = chiTietDonHangRepository.findAllById(dgs.stream().map(DanhGia::getChiTietDonHangId).toList())
                .stream().collect(Collectors.toMap(ChiTietDonHang::getId, ChiTietDonHang::getNhanPhienBan));
        var danhGiaViews = dgs.stream().map(dg -> {
            var ten = dg.getKhachHang().getTaiKhoan().getHoTen();
            return new DanhGiaView(rutGonTen(ten), chuCai(ten), dg.getSoSao(), dg.getBinhLuan(),
                    dg.getNgayTao() == null ? "" : NGAY.format(dg.getNgayTao()),
                    nhanMap.getOrDefault(dg.getChiTietDonHangId(), ""));
        }).toList();

        boolean coTheDanhGia = khachHangId != null && !chiTietDonHangRepository
                .timDongChoDanhGia(khachHangId, id, TrangThaiDonHang.DA_GIAO).isEmpty();

        // --- So sánh nhanh với 2 sản phẩm cùng phân khúc khác hãng ---
        var soSanhNhanh = soSanhNhanh(sp, nd);
        var idsSoSanh = soSanhNhanh.stream().map(c -> String.valueOf(c.id())).collect(Collectors.joining(","));

        return new SanPhamChiTietView(
                sp.getId(), sp.getMaSanPham(), sp.getTenSanPham(), sp.getThuongHieu().getTenThuongHieu(),
                nhanPhanLoai(sp.getPhanLoai()), nd != null ? nd.getMoTa() : null,
                nd != null && nd.getHinhAnh() != null ? nd.getHinhAnh() : List.of(),
                phienBans, macDinh, sp.getDiemDanhGiaTb(), sp.getSoDanhGia(),
                nhomThongSo(nd != null ? nd.getThongSoKyThuat() : null),
                new TomTatDanhGia(tong, thanhSao), danhGiaViews, saoLoc, coTheDanhGia,
                edu != null ? edu.getMaKhuyenMai() : null, soSanhNhanh, idsSoSanh);
    }

    private List<CotSoSanhNhanh> soSanhNhanh(SanPham sp, SanPhamNoiDung ndHienTai) {
        var ungVien = sanPhamRepository
                .findByTrangThaiAndDanhMucIdAndIdNot(TrangThaiSanPham.DANG_BAN, sp.getDanhMuc().getId(), sp.getId())
                .stream()
                .filter(u -> Objects.equals(u.getPhanLoai(), sp.getPhanLoai()))
                .filter(u -> u.getThuongHieu().getId() != null
                        && !u.getThuongHieu().getId().equals(sp.getThuongHieu().getId()))
                .toList();

        var idsGia = Stream.concat(Stream.of(sp.getId()), ungVien.stream().map(SanPham::getId)).distinct().toList();
        var gia = new HashMap<Long, GiaCoBanProjection>();
        phienBanRepository.timGiaCoBan(idsGia).forEach(g -> gia.put(g.getSanPhamId(), g));
        var giaHienTai = gia.get(sp.getId()) != null ? gia.get(sp.getId()).getGiaBanMin() : null;

        // Chọn tối đa 2 sản phẩm có giá gần nhất, mỗi thương hiệu 1 sản phẩm.
        var chon = new ArrayList<SanPham>();
        var daLayHang = new HashSet<Integer>();
        ungVien.stream()
                .filter(u -> gia.get(u.getId()) != null && gia.get(u.getId()).getGiaBanMin() != null)
                .sorted(Comparator.comparing(u -> khoangCach(gia.get(u.getId()).getGiaBanMin(), giaHienTai)))
                .forEach(u -> {
                    if (chon.size() < GIOI_HAN_SO_SANH - 1 && daLayHang.add(u.getThuongHieu().getId())) {
                        chon.add(u);
                    }
                });

        var nds = noiDungRepository.findBySanPhamIdIn(chon.stream().map(SanPham::getId).toList()).stream()
                .collect(Collectors.toMap(SanPhamNoiDung::getSanPhamId, Function.identity(), (a, b) -> a));

        var cots = new ArrayList<CotSoSanhNhanh>();
        cots.add(cotNhanh(sp, ndHienTai, gia.get(sp.getId()), true));
        chon.forEach(u -> cots.add(cotNhanh(u, nds.get(u.getId()), gia.get(u.getId()), false)));
        return cots;
    }

    private static BigDecimal khoangCach(BigDecimal a, BigDecimal b) {
        return b == null ? BigDecimal.ZERO : a.subtract(b).abs();
    }

    private static CotSoSanhNhanh cotNhanh(SanPham sp, SanPhamNoiDung nd, GiaCoBanProjection g, boolean hienTai) {
        Map<String, Object> ts = nd != null ? nd.getThongSoKyThuat() : null;
        var manHinh = Stream.of(giaTri(ts, new String[]{"manHinh", "kichThuoc"}), giaTri(ts, new String[]{"manHinh", "loai"}))
                .filter(Objects::nonNull).collect(Collectors.joining(" • "));
        return new CotSoSanhNhanh(sp.getId(), sp.getTenSanPham(), sp.getThuongHieu().getTenThuongHieu(),
                nd != null ? nd.anhDaiDien() : null, g != null ? g.getGiaBanMin() : null,
                giaTri(ts, new String[]{"chip"}), manHinh.isEmpty() ? null : manHinh,
                giaTri(ts, new String[]{"camera", "chinh"}), giaTri(ts, new String[]{"pin", "dungLuong"}), hienTai);
    }

    // ---------- Giá Edu dự kiến (từ voucher chi_cho_sinh_vien đang chạy) ----------

    private KhuyenMai voucherEdu() {
        return khuyenMaiRepository.timDangChay(TrangThaiKhuyenMai.DANG_CHAY, LocalDateTime.now()).stream()
                .filter(KhuyenMai::isChiChoSinhVien)
                .findFirst().orElse(null);
    }

    private static BigDecimal giaEdu(KhuyenMai km, Long sanPhamId, BigDecimal giaBan) {
        if (km == null) {
            return null;
        }
        if (!km.getSanPhamIds().isEmpty() && !km.getSanPhamIds().contains(sanPhamId)) {
            return null;
        }
        if (km.getDonToiThieu() != null && giaBan.compareTo(km.getDonToiThieu()) < 0) {
            return null;
        }
        var giam = km.getLoaiGiam() == LoaiGiam.PHAN_TRAM
                ? giaBan.multiply(km.getGiaTriGiam()).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
                : km.getGiaTriGiam();
        if (km.getGiamToiDa() != null) {
            giam = giam.min(km.getGiamToiDa());
        }
        return giaBan.subtract(giam.min(giaBan)).setScale(0, RoundingMode.HALF_UP);
    }

    // ---------- Tên khách hiển thị ở phần đánh giá ----------

    /** "Trần Quang Huy" -> "Trần Quang H." (khong lo ten day du). */
    private static String rutGonTen(String hoTen) {
        if (hoTen == null || hoTen.isBlank()) {
            return "Khách hàng";
        }
        var parts = hoTen.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0];
        }
        var sb = new StringBuilder();
        for (int i = 0; i < parts.length - 1; i++) {
            sb.append(parts[i]).append(' ');
        }
        return sb.append(parts[parts.length - 1].charAt(0)).append('.').toString();
    }

    private static String chuCai(String hoTen) {
        if (hoTen == null || hoTen.isBlank()) {
            return "K";
        }
        var parts = hoTen.trim().split("\\s+");
        var dau = parts[0].substring(0, 1);
        var cuoi = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (dau + cuoi).toUpperCase();
    }

    // ================= GỬI ĐÁNH GIÁ =================

    /**
     * Khách đã NHẬN HÀNG (đơn DA_GIAO) mới được đánh giá, mỗi dòng đơn 1 lần. Cập nhật lại điểm trung bình
     * và số đánh giá của sản phẩm ngay trong cùng giao dịch.
     */
    @Transactional
    public void guiDanhGia(Long khachHangId, Long sanPhamId, int soSao, String binhLuan) {
        if (soSao < 1 || soSao > 5) {
            throw new NghiepVuException("Số sao phải từ 1 đến 5");
        }
        var noiDung = binhLuan == null ? "" : binhLuan.trim();
        if (noiDung.length() < 10) {
            throw new NghiepVuException("Nội dung đánh giá cần ít nhất 10 ký tự");
        }
        if (noiDung.length() > 2000) {
            throw new NghiepVuException("Nội dung đánh giá tối đa 2000 ký tự");
        }
        var dong = chiTietDonHangRepository.timDongChoDanhGia(khachHangId, sanPhamId, TrangThaiDonHang.DA_GIAO)
                .stream().findFirst()
                .orElseThrow(() -> new NghiepVuException(
                        "Bạn chỉ có thể đánh giá sản phẩm đã mua và đã nhận hàng (mỗi dòng đơn đánh giá 1 lần)"));

        var dg = new DanhGia();
        dg.setChiTietDonHangId(dong.getId());
        dg.setKhachHang(khachHangRepository.getReferenceById(khachHangId));
        dg.setSanPhamId(sanPhamId);
        dg.setSoSao(soSao);
        dg.setBinhLuan(noiDung);
        danhGiaRepository.saveAndFlush(dg);

        var sp = sanPhamRepository.findById(sanPhamId)
                .orElseThrow(() -> new NghiepVuException("Sản phẩm không tồn tại"));
        var tb = danhGiaRepository.diemTrungBinh(sanPhamId);
        sp.setDiemDanhGiaTb(BigDecimal.valueOf(tb == null ? 0 : tb).setScale(2, RoundingMode.HALF_UP));
        sp.setSoDanhGia((int) danhGiaRepository.countBySanPhamIdAndHienThiTrue(sanPhamId));
    }

    // ================= SO SÁNH =================

    @Transactional(readOnly = true)
    public SoSanhView soSanh(List<Long> ids) {
        var daChon = ids.size() > GIOI_HAN_SO_SANH ? ids.subList(0, GIOI_HAN_SO_SANH) : ids;
        var theoId = daChon.isEmpty() ? Map.<Long, SanPham>of()
                : sanPhamRepository.findByIdInAndTrangThai(daChon, TrangThaiSanPham.DANG_BAN).stream()
                .collect(Collectors.toMap(SanPham::getId, Function.identity()));
        var sx = daChon.stream().map(theoId::get).filter(Objects::nonNull).toList();
        var idsHopLe = sx.stream().map(SanPham::getId).toList();

        var gia = new HashMap<Long, GiaCoBanProjection>();
        var noiDung = new HashMap<Long, SanPhamNoiDung>();
        Map<Long, List<PhienBanSanPham>> pbTheoSp = Map.of();
        if (!idsHopLe.isEmpty()) {
            phienBanRepository.timGiaCoBan(idsHopLe).forEach(g -> gia.put(g.getSanPhamId(), g));
            noiDungRepository.findBySanPhamIdIn(idsHopLe).forEach(n -> noiDung.putIfAbsent(n.getSanPhamId(), n));
            pbTheoSp = phienBanRepository.findBySanPhamIdIn(idsHopLe).stream()
                    .filter(PhienBanSanPham::isDangBan)
                    .collect(Collectors.groupingBy(pb -> pb.getSanPham().getId()));
        }

        // --- Cột đầu bảng ---
        var cots = sx.stream().map(sp -> {
            var g = gia.get(sp.getId());
            var n = noiDung.get(sp.getId());
            var conLai = idsHopLe.stream().filter(i -> !i.equals(sp.getId())).map(String::valueOf)
                    .collect(Collectors.joining(","));
            return new CotSoSanh(sp.getId(), sp.getTenSanPham(), sp.getThuongHieu().getTenThuongHieu(),
                    nhanPhanLoai(sp.getPhanLoai()), n != null ? n.anhDaiDien() : null,
                    g != null ? g.getGiaMin() : null, g != null ? g.getGiaBanMin() : null,
                    g != null && g.getTongTon() != null && g.getTongTon() > 0, conLai);
        }).toList();

        // --- Các nhóm dòng so sánh ---
        var nhoms = new ArrayList<NhomSoSanh>();
        if (!sx.isEmpty()) {
            nhoms.add(new NhomSoSanh("Tổng quan", ICON.get("Tổng quan"), List.of(
                    dong("Thương hiệu", cots.stream().map(CotSoSanh::thuongHieu).toList()),
                    dong("Phân khúc", cots.stream().map(CotSoSanh::phanLoai).toList()),
                    dong("Đánh giá", sx.stream().map(sp -> sp.getSoDanhGia() == 0 ? "Chưa có đánh giá"
                                    : sp.getDiemDanhGiaTb().setScale(1, RoundingMode.HALF_UP) + " ★ (" + sp.getSoDanhGia() + ")")
                            .toList()))));
        }
        var theoNhom = new LinkedHashMap<String, List<DongSoSanh>>();
        for (var def : DEFS) {
            var vals = sx.stream().map(sp -> {
                var n = noiDung.get(sp.getId());
                var v = n != null ? giaTri(n.getThongSoKyThuat(), def.duongDan()) : null;
                return v == null ? "—" : v;
            }).toList();
            if (vals.stream().allMatch("—"::equals)) {
                continue;
            }
            theoNhom.computeIfAbsent(def.nhom(), k -> new ArrayList<>()).add(dong(def.nhan(), vals));
        }
        theoNhom.forEach((ten, dongs) -> nhoms.add(new NhomSoSanh(ten, ICON.getOrDefault(ten, "info"), dongs)));

        // --- Bảng giá theo dung lượng ---
        final var pbMap = pbTheoSp;
        var dungLuongs = pbMap.values().stream().flatMap(List::stream).map(ProductService::nhanDungLuong)
                .distinct().sorted(Comparator.comparingInt(ProductService::soGb)).toList();
        var bangGia = dungLuongs.stream().map(dl -> new DongGiaDungLuong(dl, sx.stream().map(sp -> {
            var nhom = pbMap.getOrDefault(sp.getId(), List.of()).stream()
                    .filter(pb -> dl.equals(nhanDungLuong(pb))).toList();
            if (nhom.isEmpty()) {
                return new OGia(null, false);
            }
            var min = nhom.stream().map(PhienBanSanPham::getGiaBan).min(Comparator.naturalOrder()).orElse(null);
            return new OGia(min, nhom.stream().anyMatch(pb -> pb.getSoLuongTon() > 0));
        }).toList())).toList();

        // --- Danh sách để thêm sản phẩm vào so sánh ---
        var luaChon = daChon.size() >= GIOI_HAN_SO_SANH ? List.<LuaChon>of()
                : sanPhamRepository.findByTrangThai(TrangThaiSanPham.DANG_BAN,
                        PageRequest.of(0, 200, Sort.by("tenSanPham"))).getContent().stream()
                .filter(sp -> !idsHopLe.contains(sp.getId()))
                .map(sp -> new LuaChon(sp.getId(), sp.getTenSanPham())).toList();

        return new SoSanhView(cots, nhoms, bangGia, luaChon,
                idsHopLe.stream().map(String::valueOf).collect(Collectors.joining(",")));
    }

    private static DongSoSanh dong(String nhan, List<String> giaTri) {
        return new DongSoSanh(nhan, giaTri, new HashSet<>(giaTri).size() <= 1);
    }

    private static String nhanDungLuong(PhienBanSanPham pb) {
        return pb.getDungLuong() == null || pb.getDungLuong().isBlank() ? "Mặc định" : pb.getDungLuong();
    }

    /** "256GB" -> 256, "1TB" -> 1024, không có số -> 0 (để sắp xếp dung lượng tăng dần). */
    private static int soGb(String s) {
        var m = SO_DUNG_LUONG.matcher(s);
        if (!m.find()) {
            return 0;
        }
        int n = Integer.parseInt(m.group(1));
        return "TB".equalsIgnoreCase(m.group(2)) ? n * 1024 : n;
    }
}