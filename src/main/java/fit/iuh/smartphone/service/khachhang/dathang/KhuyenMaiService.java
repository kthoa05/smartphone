package fit.iuh.smartphone.service.khachhang.dathang;

import fit.iuh.smartphone.dto.khachhang.dathang.VoucherView;
import fit.iuh.smartphone.dto.khachhang.giohang.DongGioHang;
import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import fit.iuh.smartphone.entity.khuyenmai.KhuyenMai;
import fit.iuh.smartphone.entity.khuyenmai.LoaiGiam;
import fit.iuh.smartphone.entity.khuyenmai.TrangThaiKhuyenMai;
import fit.iuh.smartphone.entity.taikhoan.KhachHang;
import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import fit.iuh.smartphone.repository.khuyenmai.KhuyenMaiRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Kiem tra & tinh tien giam cua voucher (dac ta 2.3.2): con hieu luc, con luot, don toi thieu,
 * du hang thanh vien, dung doi tuong (sinh vien / don dau tien), so luot moi khach, san pham ap dung.
 */
@Service
@RequiredArgsConstructor
public class KhuyenMaiService {

    private final KhuyenMaiRepository khuyenMaiRepository;
    private final DonHangRepository donHangRepository;

    /** Ket qua ap ma: tien giam + phan bo xuong tung dong (phienBanId -> tien giam). */
    public record KetQuaGiam(KhuyenMai khuyenMai, BigDecimal tienGiam, Map<Long, BigDecimal> phanBo) {
    }

    /**
     * Ap ma cho gio hang cua khach. Nem NghiepVuException kem ly do neu ma khong hop le.
     * Chi doc DB, khong tru luot (tru luot luc tao don).
     */
    public KetQuaGiam apMa(String ma, KhachHang khach, List<DongGioHang> dongs, BigDecimal tamTinh) {
        var km = khuyenMaiRepository.findByMaKhuyenMaiIgnoreCase(ma.trim())
                .orElseThrow(() -> new NghiepVuException("Mã giảm giá không tồn tại"));
        var now = LocalDateTime.now();

        if (km.getTrangThai() != TrangThaiKhuyenMai.DANG_CHAY
                || now.isBefore(km.getNgayBatDau()) || now.isAfter(km.getNgayKetThuc())) {
            throw new NghiepVuException("Mã " + km.getMaKhuyenMai() + " đã hết hiệu lực hoặc chưa bắt đầu");
        }
        if (km.getSoLuotDaDung() >= km.getSoLuotToiDa()) {
            throw new NghiepVuException("Mã " + km.getMaKhuyenMai() + " đã hết lượt sử dụng");
        }
        if (tamTinh.compareTo(km.getDonToiThieu()) < 0) {
            throw new NghiepVuException("Đơn cần tối thiểu " + vnd(km.getDonToiThieu()) + " để dùng mã " + km.getMaKhuyenMai());
        }
        var hangToiThieu = km.getHangToiThieu();
        if (hangToiThieu != null && khach.getHang().getThuTu() < hangToiThieu.getThuTu()) {
            throw new NghiepVuException("Mã " + km.getMaKhuyenMai() + " chỉ dành cho thành viên từ hạng " + hangToiThieu.getTenHang());
        }
        if (km.isChiChoSinhVien() && !khach.isLaSinhVien()) {
            throw new NghiepVuException("Mã " + km.getMaKhuyenMai() + " chỉ dành cho học sinh - sinh viên đã xác minh");
        }
        var khachId = khach.getTaiKhoanId();
        if (km.isChiDonDauTien()
                && donHangRepository.countByKhachHangTaiKhoanIdAndTrangThaiNot(khachId, TrangThaiDonHang.DA_HUY) > 0) {
            throw new NghiepVuException("Mã " + km.getMaKhuyenMai() + " chỉ áp dụng cho đơn hàng đầu tiên");
        }
        var daDung = donHangRepository.countByKhachHangTaiKhoanIdAndKhuyenMaiIdAndTrangThaiNot(
                khachId, km.getId(), TrangThaiDonHang.DA_HUY);
        if (daDung >= km.getSoLuotMoiKhach()) {
            throw new NghiepVuException("Bạn đã dùng hết lượt của mã " + km.getMaKhuyenMai());
        }

        // Dong duoc ap dung: khuyen_mai_san_pham rong = toan bo san pham
        var dongApDung = dongs.stream()
                .filter(d -> km.getSanPhamIds().isEmpty() || km.getSanPhamIds().contains(d.sanPhamId()))
                .toList();
        var tienApDung = dongApDung.stream().map(DongGioHang::thanhTien).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (tienApDung.signum() == 0) {
            throw new NghiepVuException("Mã " + km.getMaKhuyenMai() + " không áp dụng cho sản phẩm trong giỏ");
        }

        var tienGiam = tinhTienGiam(km, tienApDung);
        return new KetQuaGiam(km, tienGiam, phanBo(dongApDung, tienApDung, tienGiam));
    }

    /** Voucher dang chay ma khach du dieu kien hang / sinh vien -> chip goi y. */
    public List<KhuyenMai> goiYChoKhach(KhachHang khach) {
        return voucherCuaKhach(khach).limit(6).toList();
    }

    /** Ma khach dung duoc cho don hien tai, giam nhieu nhat truoc. maDangDung = ma dang ap tren don (co the null). */
    public List<VoucherView> dsVoucher(KhachHang khach, List<DongGioHang> dongs, BigDecimal tamTinh, String maDangDung) {
        return voucherCuaKhach(khach)
                .map(km -> thuApMa(km, khach, dongs, tamTinh, maDangDung))
                .filter(VoucherView::hopLe)
                .sorted(Comparator.comparing(VoucherView::giam, Comparator.reverseOrder()))
                .toList();
    }

    private VoucherView thuApMa(KhuyenMai km, KhachHang khach, List<DongGioHang> dongs, BigDecimal tamTinh, String maDangDung) {
        var ma = km.getMaKhuyenMai();
        try {
            var giam = apMa(ma, khach, dongs, tamTinh).tienGiam();
            return new VoucherView(ma, km.getTenKhuyenMai(), km.getMoTa(), true, null, giam, ma.equalsIgnoreCase(maDangDung));
        } catch (NghiepVuException e) {
            return new VoucherView(ma, km.getTenKhuyenMai(), km.getMoTa(), false, e.getMessage(), BigDecimal.ZERO, false);
        }
    }

    /** Ma khach con dung duoc o trang Uu dai (chua gan voi don nao), sap het han truoc. */
    public List<KhuyenMai> voucherCuaTaiKhoan(KhachHang khach) {
        var khachId = khach.getTaiKhoanId();
        var coDon = donHangRepository.countByKhachHangTaiKhoanIdAndTrangThaiNot(khachId, TrangThaiDonHang.DA_HUY) > 0;
        return voucherCuaKhach(khach)
                .filter(km -> km.getSoLuotDaDung() < km.getSoLuotToiDa())
                .filter(km -> !km.isChiDonDauTien() || !coDon)
                .filter(km -> donHangRepository.countByKhachHangTaiKhoanIdAndKhuyenMaiIdAndTrangThaiNot(
                        khachId, km.getId(), TrangThaiDonHang.DA_HUY) < km.getSoLuotMoiKhach())
                .sorted(Comparator.comparing(KhuyenMai::getNgayKetThuc))
                .toList();
    }

    private Stream<KhuyenMai> voucherCuaKhach(KhachHang khach) {
        return khuyenMaiRepository.timDangChay(TrangThaiKhuyenMai.DANG_CHAY, LocalDateTime.now()).stream()
                .filter(km -> km.getHangToiThieu() == null || khach.getHang().getThuTu() >= km.getHangToiThieu().getThuTu())
                .filter(km -> !km.isChiChoSinhVien() || khach.isLaSinhVien());
    }

    private BigDecimal tinhTienGiam(KhuyenMai km, BigDecimal tienApDung) {
        BigDecimal giam;
        if (km.getLoaiGiam() == LoaiGiam.PHAN_TRAM) {
            giam = tienApDung.multiply(km.getGiaTriGiam()).divide(BigDecimal.valueOf(100), 0, RoundingMode.DOWN);
            if (km.getGiamToiDa() != null) {
                giam = giam.min(km.getGiamToiDa());
            }
        } else {
            giam = km.getGiaTriGiam().setScale(0, RoundingMode.DOWN);
        }
        return giam.min(tienApDung);
    }

    /**
     * Chia tien giam theo ty le thanh tien tung dong (giong seed), dong cuoi nhan phan du
     * de tong phan bo = tien giam. Dung khi tra hang (hoan theo gia da tru giam).
     */
    private Map<Long, BigDecimal> phanBo(List<DongGioHang> dongs, BigDecimal tong, BigDecimal tienGiam) {
        var ketQua = new LinkedHashMap<Long, BigDecimal>();
        var conLai = tienGiam;
        for (var i = 0; i < dongs.size(); i++) {
            var d = dongs.get(i);
            var phan = (i == dongs.size() - 1)
                    ? conLai
                    : tienGiam.multiply(d.thanhTien()).divide(tong, 0, RoundingMode.HALF_UP);
            ketQua.put(d.phienBanId(), phan);
            conLai = conLai.subtract(phan);
        }
        return ketQua;
    }

    private static String vnd(BigDecimal soTien) {
        return NumberFormat.getInstance(new Locale("vi", "VN")).format(soTien) + "đ";
    }
}
