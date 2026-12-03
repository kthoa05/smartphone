package fit.iuh.smartphone.service.chung.email;

import fit.iuh.smartphone.repository.doitra.YeuCauDoiTraRepository;
import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import fit.iuh.smartphone.repository.hethong.OutboxEventRepository;
import fit.iuh.smartphone.repository.taikhoan.TaiKhoanRepository;
import jakarta.mail.MessagingException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.io.UnsupportedEncodingException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Gửi email từ bảng outbox_event. Người nhận đọc từ MariaDB, không lưu email trong payload.
 * Chỉ gửi sự kiện tạo từ mốc app.mail.gui-tu trở đi để không gửi lại dữ liệu seed / sự kiện cũ.
 */
@Service
public class GuiEmailService {

    /** Đơn COD vừa đặt. */
    private static final String DON_HANG_MOI = "ORDER_CREATED";
    /** Đơn VNPay vừa thanh toán thành công: lúc này mới gửi email xác nhận đơn. */
    private static final String THANH_TOAN_THANH_CONG = "PAYMENT_SUCCEEDED";
    /** Đơn bị hủy (khách hủy, admin hủy, hoặc tự hủy vì quá hạn thanh toán VNPay). */
    private static final String DON_HANG_HUY = "ORDER_CANCELLED";
    private static final String YEU_CAU_DOI_TRA = "RETURN_REQUESTED";
    private static final String DOI_TRA_DUOC_DUYET = "RETURN_APPROVED";
    private static final String DOI_TRA_BI_TU_CHOI = "RETURN_REJECTED";
    private static final String DOI_TRA_DA_NHAN_HANG = "RETURN_RECEIVED";
    private static final String DOI_TRA_HOAN_TAT = "RETURN_COMPLETED";
    private static final List<String> LOAI_CO_MAU = List.of(DON_HANG_MOI, THANH_TOAN_THANH_CONG, DON_HANG_HUY,
            YEU_CAU_DOI_TRA, DOI_TRA_DUOC_DUYET, DOI_TRA_BI_TU_CHOI, DOI_TRA_DA_NHAN_HANG, DOI_TRA_HOAN_TAT);
    private static final int SO_LAN_THU_TOI_DA = 5;
    private static final int SO_SU_KIEN_MOI_LUOT = 20;

    private final JavaMailSender mailSender;
    private final SpringTemplateEngine templateEngine;
    private final OutboxEventRepository outboxRepository;
    private final DonHangRepository donHangRepository;
    private final YeuCauDoiTraRepository yeuCauRepository;
    private final TaiKhoanRepository taiKhoanRepository;
    private final String nguoiGui;
    private final LocalDateTime guiTu;

    /** guiTu: chỉ gửi email cho sự kiện tạo sau mốc này, để không gửi hàng loạt mail cho dữ liệu seed cũ. */
    public GuiEmailService(JavaMailSender mailSender, SpringTemplateEngine templateEngine,
                           OutboxEventRepository outboxRepository, DonHangRepository donHangRepository,
                           YeuCauDoiTraRepository yeuCauRepository, TaiKhoanRepository taiKhoanRepository,
                           @Value("${spring.mail.username:}") String nguoiGui,
                           @Value("${app.mail.gui-tu:2026-10-31T00:00:00}") String guiTu) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
        this.outboxRepository = outboxRepository;
        this.donHangRepository = donHangRepository;
        this.yeuCauRepository = yeuCauRepository;
        this.taiKhoanRepository = taiKhoanRepository;
        this.nguoiGui = nguoiGui;
        this.guiTu = LocalDateTime.parse(guiTu);
    }

    /** Đã cấu hình tài khoản gửi mail (MAIL_USERNAME) chưa. Chưa thì không gửi gì. */
    public boolean daCauHinh() {
        return !nguoiGui.isBlank();
    }

    /** Loại sự kiện này có mẫu email không (đơn mới, các bước đổi/trả). */
    public boolean coMauEmail(String eventType) {
        return LOAI_CO_MAU.contains(eventType);
    }

    /**
     * Id các dòng outbox_event cần gửi: chưa xử lý (ngay_xu_ly IS NULL), có mẫu email, tạo sau mốc guiTu,
     * số lần thử chưa vượt giới hạn. Mỗi lượt lấy tối đa một số dòng nhất định.
     */
    @Transactional(readOnly = true)
    public List<Long> timSuKienCanGui() {
        return outboxRepository.timCanGui(LOAI_CO_MAU, guiTu, SO_LAN_THU_TOI_DA,
                PageRequest.of(0, SO_SU_KIEN_MOI_LUOT));
    }

    /** Gửi xong mới đánh dấu đã xử lý; lỗi thì ném ra để job ghi số lần thử. */
    @Transactional
    public void guiSuKien(Long suKienId) {
        var suKien = outboxRepository.khoaTheoId(suKienId).orElseThrow();
        if (suKien.getNgayXuLy() != null) {
            return;
        }
        switch (suKien.getEventType()) {
            case DON_HANG_MOI, THANH_TOAN_THANH_CONG -> guiXacNhanDon(suKien.getAggregateId());
            case DON_HANG_HUY -> guiHuyDon(suKien.getAggregateId());
            case YEU_CAU_DOI_TRA -> guiXacNhanDoiTra(suKien.getAggregateId());
            case DOI_TRA_DUOC_DUYET -> guiTienDoDoiTra(suKien.getAggregateId(), "DUYET", "đã được duyệt");
            case DOI_TRA_BI_TU_CHOI -> guiTienDoDoiTra(suKien.getAggregateId(), "TU_CHOI", "bị từ chối");
            case DOI_TRA_DA_NHAN_HANG -> guiTienDoDoiTra(suKien.getAggregateId(), "NHAN_HANG", "đã nhận lại sản phẩm");
            case DOI_TRA_HOAN_TAT -> guiTienDoDoiTra(suKien.getAggregateId(), "HOAN_TAT", "đã hoàn tất");
            default -> throw new IllegalStateException("Khong co mau email cho " + suKien.getEventType());
        }
        suKien.setNgayXuLy(LocalDateTime.now());
    }

    /** Gửi lỗi: tăng so_lan_thu của dòng outbox để lượt sau thử lại; vượt giới hạn thì thôi không thử nữa. */
    @Transactional
    public void ghiThatBai(Long suKienId) {
        outboxRepository.findById(suKienId).ifPresent(e -> e.setSoLanThu(e.getSoLanThu() + 1));
    }

    /** Email xác nhận đơn mới (mẫu templates/email/don-hang.html) gửi tới email của khách đặt đơn. */
    private void guiXacNhanDon(Long donHangId) {
        var don = donHangRepository.findById(donHangId).orElseThrow();
        gui(don.getKhachHang().getTaiKhoan().getEmail(), "AT Mobile - Xác nhận đơn hàng #" + don.getMaDonHang(),
                "email/don-hang", Map.of("don", don));
    }

    /** Email báo đơn đã hủy (mẫu templates/email/huy-don.html): lý do, tiền AT Pay đã hoàn, tiền VNPay sẽ hoàn nếu đã trả. */
    private void guiHuyDon(Long donHangId) {
        var don = donHangRepository.findById(donHangId).orElseThrow();
        gui(don.getKhachHang().getTaiKhoan().getEmail(), "AT Mobile - Đơn hàng #" + don.getMaDonHang() + " đã bị hủy",
                "email/huy-don", Map.of("don", don));
    }

    /** Email xác nhận đã nhận yêu cầu đổi/trả (mẫu templates/email/doi-tra.html). */
    private void guiXacNhanDoiTra(Long yeuCauId) {
        var yc = yeuCauRepository.findById(yeuCauId).orElseThrow();
        var email = taiKhoanRepository.findById(yc.getKhachHangId()).orElseThrow().getEmail();
        gui(email, "AT Mobile - Đã nhận yêu cầu #" + yc.getMaYeuCau(), "email/doi-tra", Map.of("yc", yc));
    }

    /** buoc: DUYET / TU_CHOI / NHAN_HANG / HOAN_TAT -> mẫu email/doi-tra-tien-do chọn nội dung theo bước. */
    private void guiTienDoDoiTra(Long yeuCauId, String buoc, String moTa) {
        var yc = yeuCauRepository.findById(yeuCauId).orElseThrow();
        var email = taiKhoanRepository.findById(yc.getKhachHangId()).orElseThrow().getEmail();
        gui(email, "AT Mobile - Yêu cầu #" + yc.getMaYeuCau() + " " + moTa, "email/doi-tra-tien-do",
                Map.of("yc", yc, "buoc", buoc));
    }

    /** Dựng nội dung HTML bằng Thymeleaf từ mẫu + dữ liệu, rồi gửi qua SMTP (JavaMailSender). Người gửi hiện tên "AT Mobile". */
    private void gui(String nguoiNhan, String tieuDe, String mau, Map<String, Object> duLieu) {
        var noiDung = templateEngine.process(mau, new Context(null, duLieu));
        var thu = mailSender.createMimeMessage();
        try {
            var helper = new MimeMessageHelper(thu, "UTF-8");
            helper.setFrom(nguoiGui, "AT Mobile");
            helper.setTo(nguoiNhan);
            helper.setSubject(tieuDe);
            helper.setText(noiDung, true);
        } catch (MessagingException | UnsupportedEncodingException e) {
            throw new IllegalStateException("Khong tao duoc email", e);
        }
        mailSender.send(thu);
    }
}
