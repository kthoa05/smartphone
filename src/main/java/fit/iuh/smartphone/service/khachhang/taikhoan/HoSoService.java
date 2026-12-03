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
import fit.iuh.smartphone.service.khachhang.hangthanhvien.HangThanhVienService;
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

/** Hồ sơ tài khoản khách hàng (đặc tả 2.3.1): xem + sửa tên, số điện thoại, địa chỉ giao hàng mặc định. */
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
    private final HangThanhVienService hangThanhVienService;

    @Transactional
    public HoSoView layHoSo(Long khachHangId) {
        // Các trang tài khoản dùng hồ sơ để hiển thị hạng; tính lại trước khi đọc để badge luôn mới.
        hangThanhVienService.tinhLaiHang(khachHangId);
        var khach = khachHangRepository.findById(khachHangId)
                .orElseThrow(() -> new NghiepVuException("Không tìm thấy hồ sơ khách hàng"));
        var hang = khach.getHang();
        var hangTiep = hangRepository.findFirstByThuTuGreaterThanOrderByThuTuAsc(hang.getThuTu()).orElse(null);

        var phanTram = 100;
        var conThieu = BigDecimal.ZERO;
        if (hangTiep != null) {
            // Tiến độ tính trong khoảng [ngưỡng hạng hiện tại, ngưỡng hạng tiếp theo)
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

    /** Form chỉnh sửa điền sẵn từ dữ liệu hiện tại. */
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
     * Lưu hồ sơ. Trả false nếu không có gì thay đổi (không ghi DB).
     * Số điện thoại trùng tài khoản khác -> NghiepVuException (đặc tả: SĐT là duy nhất).
     * Thành công -> ghi audit_log PROFILE_UPDATE (chỉ các trường thay đổi) sau khi commit.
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
                // Chưa có địa chỉ mặc định: tạo mới, người nhận = chủ tài khoản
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
        // Flush ngay để lỗi UNIQUE (SĐT trùng do ghi đồng thời) ném ra trong hàm này, không để tới lúc commit
        taiKhoanRepository.flush();
        eventPublisher.publishEvent(new AuditEvent(khachHangId, "CUSTOMER", "PROFILE_UPDATE", "TAI_KHOAN",
                khachHangId, truoc, sau, ip));
        return true;
    }

    /**
     * Đổi mật khẩu: mật khẩu hiện tại phải đúng (BCrypt). Sai -> NghiepVuException (controller gắn vào ô mật khẩu hiện tại).
     * Ghi audit_log PASSWORD_CHANGE sau commit, KHÔNG kèm giá trị mật khẩu.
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
