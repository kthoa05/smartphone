package fit.iuh.smartphone.service.khachhang.taikhoan;

import fit.iuh.smartphone.dto.khachhang.taikhoan.DiaChiForm;
import fit.iuh.smartphone.entity.taikhoan.DiaChiGiaoHang;
import fit.iuh.smartphone.event.hethong.AuditEvent;
import fit.iuh.smartphone.repository.taikhoan.DiaChiGiaoHangRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Sổ địa chỉ nhận hàng (đặc tả 2.3.1). Ghi MariaDB, audit_log (MongoDB) ghi sau commit qua AuditEvent.
 * Đơn hàng lưu bản sao địa chỉ nên xóa / sửa ở đây không ảnh hưởng đơn cũ.
 */
@Service
@RequiredArgsConstructor
public class DiaChiService {

    public static final int SO_DIA_CHI_TOI_DA = 10;

    private final DiaChiGiaoHangRepository diaChiRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public List<DiaChiGiaoHang> danhSach(Long khachHangId) {
        return diaChiRepository.findByKhachHangIdOrderByLaMacDinhDescIdAsc(khachHangId);
    }

    @Transactional(readOnly = true)
    public long dem(Long khachHangId) {
        return diaChiRepository.countByKhachHangId(khachHangId);
    }

    @Transactional(readOnly = true)
    public DiaChiGiaoHang lay(Long id, Long khachHangId) {
        return diaChiRepository.findByIdAndKhachHangId(id, khachHangId)
                .orElseThrow(() -> new NghiepVuException("Không tìm thấy địa chỉ"));
    }

    @Transactional(readOnly = true)
    public DiaChiForm taoForm(Long id, Long khachHangId) {
        var dc = lay(id, khachHangId);
        var form = new DiaChiForm();
        form.setTenNguoiNhan(dc.getTenNguoiNhan());
        form.setSoDienThoai(dc.getSoDienThoai());
        form.setTinhThanh(dc.getTinhThanh());
        form.setPhuongXa(dc.getPhuongXa());
        form.setDiaChiCuThe(dc.getDiaChiCuThe());
        form.setLoai(dc.getLoaiDiaChi());
        form.setMacDinh(dc.isLaMacDinh());
        return form;
    }

    /** Địa chỉ đầu tiên luôn là mặc định. */
    @Transactional
    public DiaChiGiaoHang them(Long khachHangId, DiaChiForm form, String ip) {
        var soDaLuu = diaChiRepository.countByKhachHangId(khachHangId);
        if (soDaLuu >= SO_DIA_CHI_TOI_DA) {
            throw new NghiepVuException("Bạn đã lưu tối đa " + SO_DIA_CHI_TOI_DA + " địa chỉ, vui lòng xóa bớt trước khi thêm mới");
        }
        var macDinh = form.isMacDinh() || soDaLuu == 0;
        if (macDinh) {
            diaChiRepository.boMacDinh(khachHangId);
        }
        var dc = new DiaChiGiaoHang();
        dc.setKhachHangId(khachHangId);
        ganThongTin(dc, form);
        dc.setLaMacDinh(macDinh);
        dc = diaChiRepository.saveAndFlush(dc);
        audit(khachHangId, "ADDRESS_CREATE", dc, ip);
        return dc;
    }

    /** Địa chỉ đang mặc định không thể tự bỏ mặc định: phải chọn địa chỉ khác làm mặc định. */
    @Transactional
    public void sua(Long id, Long khachHangId, DiaChiForm form, String ip) {
        var dc = lay(id, khachHangId);
        if (form.isMacDinh() && !dc.isLaMacDinh()) {
            diaChiRepository.boMacDinh(khachHangId);
            dc.setLaMacDinh(true);
        }
        ganThongTin(dc, form);
        diaChiRepository.saveAndFlush(dc);
        audit(khachHangId, "ADDRESS_UPDATE", dc, ip);
    }

    @Transactional
    public void datMacDinh(Long id, Long khachHangId, String ip) {
        var dc = lay(id, khachHangId);
        if (dc.isLaMacDinh()) {
            return;
        }
        diaChiRepository.boMacDinh(khachHangId);
        dc.setLaMacDinh(true);
        diaChiRepository.saveAndFlush(dc);
        audit(khachHangId, "ADDRESS_SET_DEFAULT", dc, ip);
    }

    @Transactional
    public void xoa(Long id, Long khachHangId, String ip) {
        var dc = lay(id, khachHangId);
        if (dc.isLaMacDinh()) {
            throw new NghiepVuException("Không thể xóa địa chỉ mặc định, vui lòng đặt địa chỉ khác làm mặc định trước");
        }
        diaChiRepository.delete(dc);
        audit(khachHangId, "ADDRESS_DELETE", dc, ip);
    }

    private static void ganThongTin(DiaChiGiaoHang dc, DiaChiForm form) {
        dc.setTenNguoiNhan(form.getTenNguoiNhan().trim());
        dc.setSoDienThoai(form.getSoDienThoai());
        dc.setTinhThanh(form.getTinhThanh().trim());
        dc.setPhuongXa(form.getPhuongXa().trim());
        dc.setDiaChiCuThe(form.getDiaChiCuThe().trim());
        dc.setLoaiDiaChi(form.getLoai());
    }

    /** Không ghi tên / số điện thoại / địa chỉ vào log. */
    private void audit(Long khachHangId, String action, DiaChiGiaoHang dc, String ip) {
        eventPublisher.publishEvent(new AuditEvent(khachHangId, "CUSTOMER", action, "DIA_CHI_GIAO_HANG", dc.getId(),
                null, Map.of("laMacDinh", dc.isLaMacDinh()), ip));
    }
}
