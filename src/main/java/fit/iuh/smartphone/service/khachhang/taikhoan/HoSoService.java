package fit.iuh.smartphone.service.khachhang.taikhoan;

import fit.iuh.smartphone.dto.khachhang.taikhoan.HoSoForm;
import fit.iuh.smartphone.dto.khachhang.taikhoan.HoSoView;
import fit.iuh.smartphone.entity.taikhoan.DiaChiGiaoHang;
import fit.iuh.smartphone.event.hethong.AuditEvent;
import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import fit.iuh.smartphone.repository.taikhoan.DiaChiGiaoHangRepository;
import fit.iuh.smartphone.repository.taikhoan.HangThanhVienRepository;
import fit.iuh.smartphone.repository.taikhoan.KhachHangRepository;
import fit.iuh.smartphone.repository.taikhoan.TaiKhoanRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Ho so tai khoan khach hang (dac ta 2.3.1): xem + sua ten, so dien thoai, dia chi giao hang mac dinh. */
@Service
@RequiredArgsConstructor
public class HoSoService {

    private final KhachHangRepository khachHangRepository;
    private final TaiKhoanRepository taiKhoanRepository;
    private final DiaChiGiaoHangRepository diaChiRepository;
    private final HangThanhVienRepository hangRepository;
    private final DonHangRepository donHangRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public HoSoView layHoSo(Long khachHangId) {
        var khach = khachHangRepository.findById(khachHangId)
                .orElseThrow(() -> new NghiepVuException("Không tìm thấy hồ sơ khách hàng"));
        var hang = khach.getHang();
        var hangTiep = hangRepository.findFirstByThuTuGreaterThanOrderByThuTuAsc(hang.getThuTu()).orElse(null);

        var phanTram = 100;
        var conThieu = BigDecimal.ZERO;
        if (hangTiep != null) {
            // Tien do tinh trong khoang [nguong hang hien tai, nguong hang tiep theo)
            var tu = hang.getTongTienToiThieu();
            var khoang = hangTiep.getTongTienToiThieu().subtract(tu);
            var daCo = khach.getTongTien12Thang().subtract(tu).max(BigDecimal.ZERO);
            phanTram = khoang.signum() <= 0 ? 100
                    : daCo.multiply(BigDecimal.valueOf(100)).divide(khoang, 0, RoundingMode.DOWN).min(BigDecimal.valueOf(100)).intValue();
            conThieu = hangTiep.getTongTienToiThieu().subtract(khach.getTongTien12Thang()).max(BigDecimal.ZERO);
        }
        return new HoSoView(khach, diaChiMacDinh(khachHangId), hangTiep, phanTram, conThieu,
                donHangRepository.countByKhachHangTaiKhoanId(khachHangId));
    }

    /** Form chinh sua dien san tu du lieu hien tai. */
    @Transactional(readOnly = true)
    public HoSoForm taoForm(Long khachHangId) {
        var tk = taiKhoanRepository.findById(khachHangId)
                .orElseThrow(() -> new NghiepVuException("Không tìm thấy tài khoản"));
        var form = new HoSoForm();
        form.setHoTen(tk.getHoTen());
        form.setSoDienThoai(tk.getSoDienThoai());
        var dc = diaChiMacDinh(khachHangId);
        if (dc != null) {
            form.setDiaChiCuThe(dc.getDiaChiCuThe());
            form.setPhuongXa(dc.getPhuongXa());
            form.setTinhThanh(dc.getTinhThanh());
        }
        return form;
    }

    /**
     * Luu ho so. Tra false neu khong co gi thay doi (khong ghi DB).
     * So dien thoai trung tai khoan khac -> NghiepVuException (dac ta: SDT la duy nhat).
     * Thanh cong -> ghi audit_log PROFILE_UPDATE (chi cac truong thay doi) sau khi commit.
     */
    @Transactional
    public boolean capNhat(Long khachHangId, HoSoForm form, String ip) {
        var tk = taiKhoanRepository.findById(khachHangId)
                .orElseThrow(() -> new NghiepVuException("Không tìm thấy tài khoản"));
        var hoTen = form.getHoTen().trim();
        var sdt = form.getSoDienThoai().trim();
        var diaChiCuThe = form.getDiaChiCuThe().trim();
        var phuongXa = form.getPhuongXa().trim();
        var tinhThanh = form.getTinhThanh().trim();

        var dc = diaChiMacDinh(khachHangId);
        var doiTaiKhoan = !hoTen.equals(tk.getHoTen()) || !sdt.equals(tk.getSoDienThoai());
        var doiDiaChi = dc == null
                || !Objects.equals(diaChiCuThe, dc.getDiaChiCuThe())
                || !Objects.equals(phuongXa, dc.getPhuongXa())
                || !Objects.equals(tinhThanh, dc.getTinhThanh());
        if (!doiTaiKhoan && !doiDiaChi) {
            return false;
        }

        if (!sdt.equals(tk.getSoDienThoai()) && taiKhoanRepository.existsBySoDienThoaiAndIdNot(sdt, khachHangId)) {
            throw new NghiepVuException("Số điện thoại đã được dùng cho tài khoản khác");
        }
        var truoc = new LinkedHashMap<String, Object>();
        var sau = new LinkedHashMap<String, Object>();
        ghiThayDoi(truoc, sau, "hoTen", tk.getHoTen(), hoTen);
        ghiThayDoi(truoc, sau, "soDienThoai", tk.getSoDienThoai(), sdt);
        if (doiDiaChi) {
            ghiThayDoi(truoc, sau, "diaChiMacDinh", dc == null ? null : diaChiDayDu(dc),
                    diaChiCuThe + ", " + phuongXa + ", " + tinhThanh);
        }

        tk.setHoTen(hoTen);
        tk.setSoDienThoai(sdt);

        if (doiDiaChi) {
            if (dc == null) {
                // Chua co dia chi mac dinh: tao moi, nguoi nhan = chu tai khoan
                dc = new DiaChiGiaoHang();
                dc.setKhachHangId(khachHangId);
                dc.setTenNguoiNhan(hoTen);
                dc.setSoDienThoai(sdt);
                dc.setLaMacDinh(true);
            }
            dc.setDiaChiCuThe(diaChiCuThe);
            dc.setPhuongXa(phuongXa);
            dc.setTinhThanh(tinhThanh);
            diaChiRepository.save(dc);
        }
        // Flush ngay de loi UNIQUE (SDT trung do ghi dong thoi) nem ra trong ham nay, khong de toi luc commit
        taiKhoanRepository.flush();
        eventPublisher.publishEvent(new AuditEvent(khachHangId, "CUSTOMER", "PROFILE_UPDATE", "TAI_KHOAN",
                khachHangId, truoc, sau, ip));
        return true;
    }

    /**
     * Doi mat khau: mat khau hien tai phai dung (BCrypt). Sai -> NghiepVuException (controller gan vao o mat khau hien tai).
     * Ghi audit_log PASSWORD_CHANGE sau commit, KHONG kem gia tri mat khau.
     */
    @Transactional
    public void doiMatKhau(Long khachHangId, String matKhauHienTai, String matKhauMoi, String ip) {
        var tk = taiKhoanRepository.findById(khachHangId)
                .orElseThrow(() -> new NghiepVuException("Không tìm thấy tài khoản"));
        if (!passwordEncoder.matches(matKhauHienTai, tk.getMatKhauHash())) {
            throw new NghiepVuException("Mật khẩu hiện tại không đúng");
        }
        tk.setMatKhauHash(passwordEncoder.encode(matKhauMoi));
        eventPublisher.publishEvent(new AuditEvent(khachHangId, "CUSTOMER", "PASSWORD_CHANGE", "TAI_KHOAN",
                khachHangId, Map.of(), Map.of(), ip));
    }

    private static void ghiThayDoi(Map<String, Object> truoc, Map<String, Object> sau, String truong,
                                   String cu, String moi) {
        if (!Objects.equals(cu, moi)) {
            truoc.put(truong, cu);
            sau.put(truong, moi);
        }
    }

    private static String diaChiDayDu(DiaChiGiaoHang dc) {
        return dc.getDiaChiCuThe() + ", " + dc.getPhuongXa() + ", " + dc.getTinhThanh();
    }

    private DiaChiGiaoHang diaChiMacDinh(Long khachHangId) {
        return diaChiRepository.findByKhachHangIdAndLaMacDinhTrue(khachHangId).orElse(null);
    }
}
