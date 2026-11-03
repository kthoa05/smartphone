package fit.iuh.smartphone.service.khachhang.doitra;

import fit.iuh.smartphone.config.tep.DoiTraProperties;
import fit.iuh.smartphone.dto.khachhang.doitra.DieuKienDoiTra;
import fit.iuh.smartphone.dto.khachhang.doitra.DoiTraForm;
import fit.iuh.smartphone.dto.khachhang.doitra.DoiTraFormView;
import fit.iuh.smartphone.dto.khachhang.doitra.YeuCauChiTietView;
import fit.iuh.smartphone.entity.doitra.LoaiYeuCau;
import fit.iuh.smartphone.entity.doitra.TrangThaiYeuCau;
import fit.iuh.smartphone.entity.doitra.YeuCauDoiTra;
import fit.iuh.smartphone.entity.doitra.YeuCauHinhAnh;
import fit.iuh.smartphone.entity.donhang.ChiTietDonHang;
import fit.iuh.smartphone.entity.hethong.OutboxEvent;
import fit.iuh.smartphone.entity.sanpham.PhienBanSanPham;
import fit.iuh.smartphone.event.hethong.OutboxDaGhiEvent;
import fit.iuh.smartphone.event.hethong.TepDaLuuEvent;
import fit.iuh.smartphone.repository.doitra.YeuCauDoiTraRepository;
import fit.iuh.smartphone.repository.doitra.YeuCauHinhAnhRepository;
import fit.iuh.smartphone.repository.donhang.ChiTietDonHangRepository;
import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import fit.iuh.smartphone.repository.hethong.OutboxEventRepository;
import fit.iuh.smartphone.repository.sanpham.PhienBanSanPhamRepository;
import fit.iuh.smartphone.service.chung.LuuTepService;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.donhang.LichSuDonHangService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BindingResult;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Yeu cau doi / tra hang (dac ta 2.3.5): tung dong cua don DA_GIAO, trong N ngay ke tu ngay nhan hang.
 * Khach chi gui + theo doi; duyet / tu choi / nhan lai hang / hoan tat do Admin (dac ta 2.4.3).
 * Gui yeu cau KHONG tru ton: ton chi tru khi Admin duyet va tao don thay the.
 */
@Service
@RequiredArgsConstructor
public class DoiTraService {

    public static final int SO_YEU_CAU_MOI_TRANG = 10;

    public static final List<String> LY_DO_DOI = List.of(
            "Sản phẩm bị lỗi kỹ thuật (màn hình, camera, pin, nguồn...)",
            "Sản phẩm không đúng mô tả / giao sai phiên bản",
            "Hộp bị móp, thiếu phụ kiện",
            "Muốn đổi sang màu / dung lượng khác",
            "Khác");
    public static final List<String> LY_DO_TRA = List.of(
            "Sản phẩm bị lỗi kỹ thuật (màn hình, camera, pin, nguồn...)",
            "Sản phẩm không đúng mô tả / giao sai phiên bản",
            "Hộp bị móp, thiếu phụ kiện",
            "Không còn nhu cầu sử dụng",
            "Khác");

    private static final DateTimeFormatter NGAY_MA = DateTimeFormatter.ofPattern("yyMMdd");

    private final LichSuDonHangService lichSuDonHangService;
    private final DonHangRepository donHangRepository;
    private final ChiTietDonHangRepository chiTietRepository;
    private final PhienBanSanPhamRepository phienBanRepository;
    private final YeuCauDoiTraRepository yeuCauRepository;
    private final YeuCauHinhAnhRepository hinhAnhRepository;
    private final OutboxEventRepository outboxRepository;
    private final LuuTepService luuTepService;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;
    private final DoiTraProperties props;

    public static List<String> lyDo(LoaiYeuCau loai) {
        return loai == LoaiYeuCau.DOI ? LY_DO_DOI : LY_DO_TRA;
    }

    /** Du lieu form: don phai DA_GIAO va con han; nem NghiepVuException kem ly do neu khong. */
    @Transactional(readOnly = true)
    public DoiTraFormView layFormView(String maDonHang, Long khachHangId) {
        var don = lichSuDonHangService.layDon(maDonHang, khachHangId);
        var dk = DieuKienDoiTra.tinh(don, props.getSoNgayDoiTra(), LocalDateTime.now());
        if (!dk.daGiao()) {
            throw new NghiepVuException("Đơn chưa giao thành công nên chưa thể yêu cầu đổi / trả");
        }
        if (!dk.conHan()) {
            throw new NghiepVuException("Đơn đã quá thời hạn đổi / trả (" + props.getSoNgayDoiTra() + " ngày kể từ ngày nhận hàng)");
        }
        var cts = chiTietRepository.findByDonHangIdInOrderByIdAsc(List.of(don.getId()));
        var conLai = new LinkedHashMap<Long, Integer>();
        var phienBanDoi = new LinkedHashMap<Long, List<PhienBanSanPham>>();
        var giaThucTra = new LinkedHashMap<Long, BigDecimal>();
        for (var ct : cts) {
            var daYeuCau = yeuCauRepository.tongSoLuongDaYeuCau(ct.getId(), TrangThaiYeuCau.TU_CHOI);
            conLai.put(ct.getId(), (int) Math.max(0, ct.getSoLuong() - daYeuCau));
            phienBanDoi.put(ct.getId(), phienBanRepository.findBySanPhamIdOrderByGiaAsc(ct.getPhienBan().getSanPham().getId())
                    .stream().filter(pb -> pb.isDangBan() && pb.getSoLuongTon() > 0).toList());
            giaThucTra.put(ct.getId(), tienThucTra(ct, 1));
        }
        return new DoiTraFormView(don, dk, cts, lichSuDonHangService.layAnh(cts), conLai, phienBanDoi, giaThucTra);
    }

    /** Kiem tra form, ghi loi theo tung o. Chay TRUOC khi ghi tep. */
    public boolean kiemTra(DoiTraForm form, DoiTraFormView view, BindingResult br) {
        if (form.getLoai() == null) {
            br.rejectValue("loai", "required", "Vui lòng chọn đổi hàng hoặc trả hàng");
        }
        var ct = view.chiTiets().stream().filter(c -> c.getId().equals(form.getChiTietId())).findFirst().orElse(null);
        var conLai = ct == null ? 0 : view.conLai().get(ct.getId());
        if (ct == null) {
            br.rejectValue("chiTietId", "required", "Vui lòng chọn sản phẩm cần đổi / trả");
        } else if (conLai <= 0) {
            br.rejectValue("chiTietId", "het", "Sản phẩm này đã có yêu cầu đổi / trả cho toàn bộ số lượng đã mua");
        } else if (form.getSoLuong() == null || form.getSoLuong() < 1 || form.getSoLuong() > conLai) {
            br.rejectValue("soLuong", "range", "Số lượng từ 1 đến " + conLai);
        }

        if (form.getLoai() != null && (form.getLyDo() == null || !lyDo(form.getLoai()).contains(form.getLyDo()))) {
            br.rejectValue("lyDo", "required", "Vui lòng chọn lý do");
        }
        var moTa = form.getMoTa() == null ? "" : form.getMoTa().trim();
        if (moTa.length() < props.getMoTaToiThieu()) {
            br.rejectValue("moTa", "min", "Mô tả tình trạng tối thiểu " + props.getMoTaToiThieu()
                    + " ký tự (hiện tại: " + moTa.length() + ")");
        } else if (moTa.length() > props.getMoTaToiDa()) {
            br.rejectValue("moTa", "max", "Mô tả tối đa " + props.getMoTaToiDa() + " ký tự");
        }

        if (form.getLoai() == LoaiYeuCau.DOI && ct != null) {
            var pbMoi = view.phienBanDoi().get(ct.getId()).stream()
                    .filter(pb -> pb.getId().equals(form.getPhienBanMoiId())).findFirst().orElse(null);
            if (pbMoi == null) {
                br.rejectValue("phienBanMoiId", "required", "Vui lòng chọn phiên bản muốn đổi sang (còn hàng)");
            } else if (form.getSoLuong() != null && pbMoi.getSoLuongTon() < form.getSoLuong()) {
                br.rejectValue("phienBanMoiId", "ton", "Phiên bản này chỉ còn " + pbMoi.getSoLuongTon() + " sản phẩm");
            }
        }

        var anh = form.anhCoNoiDung();
        var loiAnh = anh.stream().map(f -> {
            var loi = luuTepService.kiemTra(f, props.getAnhToiDa(), props.getVideoToiDa());
            if (loi == null && luuTepService.nhanDien(f) == LuuTepService.LoaiTep.VIDEO_MP4) {
                return "Mục này chỉ nhận ảnh JPG/PNG: " + LuuTepService.tenHienThi(f);
            }
            return loi;
        }).filter(m -> m != null).toList();
        if (!loiAnh.isEmpty()) {
            br.rejectValue("anh", "invalid", String.join(" • ", loiAnh));
        } else if (anh.size() < props.getSoAnhToiThieu() || anh.size() > props.getSoAnhToiDa()) {
            br.rejectValue("anh", "count", "Cần từ " + props.getSoAnhToiThieu() + " đến " + props.getSoAnhToiDa() + " ảnh minh chứng");
        }
        if (form.coVideo()) {
            var loi = luuTepService.kiemTra(form.getVideo(), props.getAnhToiDa(), props.getVideoToiDa());
            if (loi == null && luuTepService.nhanDien(form.getVideo()) != LuuTepService.LoaiTep.VIDEO_MP4) {
                loi = "Video mở hàng phải là tệp MP4: " + LuuTepService.tenHienThi(form.getVideo());
            }
            if (loi != null) {
                br.rejectValue("video", "invalid", loi);
            }
        } else if (props.isBatBuocVideo()) {
            br.rejectValue("video", "required", "Video mở hàng / đồng kiểm là bắt buộc");
        }
        if (!form.isCamKet()) {
            br.rejectValue("camKet", "required", "Vui lòng xác nhận cam kết trước khi gửi");
        }
        return !br.hasErrors();
    }

    /**
     * Gui yeu cau (form da kiem tra). Khoa dong don de 2 yeu cau dong thoi cung 1 dong khong vuot so luong da mua.
     * Ghi tep -> insert yeu_cau_doi_tra + yeu_cau_hinh_anh + outbox; rollback thi xoa tep vua ghi.
     */
    @Transactional
    public YeuCauDoiTra guiYeuCau(String maDonHang, Long khachHangId, DoiTraForm form) {
        var donId = lichSuDonHangService.layDon(maDonHang, khachHangId).getId();
        donHangRepository.khoaTheoId(donId);
        var view = layFormView(maDonHang, khachHangId); // doc lai sau khi khoa: con han, con so luong
        var ct = view.chiTiets().stream().filter(c -> c.getId().equals(form.getChiTietId())).findFirst()
                .orElseThrow(() -> new NghiepVuException("Sản phẩm không thuộc đơn hàng này"));
        if (form.getSoLuong() > view.conLai().get(ct.getId())) {
            throw new NghiepVuException("Sản phẩm này đã có yêu cầu đổi / trả cho toàn bộ số lượng đã mua");
        }

        var now = LocalDateTime.now();
        var yc = new YeuCauDoiTra();
        yc.setMaYeuCau(sinhMa(now));
        yc.setLoai(form.getLoai());
        yc.setKhachHangId(khachHangId);
        yc.setChiTietDonHang(ct);
        yc.setSoLuong(form.getSoLuong());
        yc.setLyDo(form.getLyDo());
        yc.setMoTaTinhTrang(form.getMoTa().trim());
        yc.setNgayGui(now);
        if (form.getLoai() == LoaiYeuCau.DOI) {
            var pbMoi = view.phienBanDoi().get(ct.getId()).stream()
                    .filter(pb -> pb.getId().equals(form.getPhienBanMoiId())).findFirst()
                    .orElseThrow(() -> new NghiepVuException("Phiên bản muốn đổi không còn hàng"));
            yc.setPhienBanMoi(pbMoi);
            // > 0: khach tra them ; < 0: khach duoc hoan (dac ta 2.3.5)
            yc.setChenhLechGia(pbMoi.getGiaBan().multiply(BigDecimal.valueOf(form.getSoLuong()))
                    .subtract(tienThucTra(ct, form.getSoLuong())));
        }
        yc = yeuCauRepository.save(yc);

        var tep = new TepDaLuuEvent();
        eventPublisher.publishEvent(tep); // dang ky truoc khi ghi tep -> rollback se xoa
        var thuMuc = Path.of("doi-tra", yc.getMaYeuCau());
        var thuTu = 0;
        for (var f : form.anhCoNoiDung()) {
            var luu = luuTepService.luu(f, thuMuc);
            tep.urls().add(luu.getUrl());
            hinhAnhRepository.save(new YeuCauHinhAnh(yc.getId(), luu.getUrl(), thuTu++));
        }
        if (form.coVideo()) {
            var luu = luuTepService.luu(form.getVideo(), thuMuc);
            tep.urls().add(luu.getUrl());
            hinhAnhRepository.save(new YeuCauHinhAnh(yc.getId(), luu.getUrl(), thuTu));
        }
        ghiOutbox(yc, maDonHang, now);
        return yc;
    }

    @Transactional(readOnly = true)
    public Page<YeuCauDoiTra> danhSach(Long khachHangId, int trang) {
        return yeuCauRepository.findByKhachHangIdOrderByNgayGuiDesc(khachHangId,
                PageRequest.of(Math.max(trang, 0), SO_YEU_CAU_MOI_TRANG));
    }

    @Transactional(readOnly = true)
    public YeuCauChiTietView chiTiet(String maYeuCau, Long khachHangId) {
        var yc = yeuCauRepository.findByMaYeuCauAndKhachHangId(maYeuCau, khachHangId)
                .orElseThrow(() -> new NghiepVuException("Không tìm thấy yêu cầu " + maYeuCau));
        var ct = yc.getChiTietDonHang();
        var anh = lichSuDonHangService.layAnh(List.of(ct)).get(ct.getId());
        return new YeuCauChiTietView(yc, hinhAnhRepository.findByYeuCauIdOrderByThuTuAsc(yc.getId()), anh,
                tienThucTra(ct, yc.getSoLuong()));
    }

    /** Anh dai dien theo yeu cau (trang danh sach yeu cau). */
    @Transactional(readOnly = true)
    public Map<Long, String> anhTheoYeuCau(Collection<YeuCauDoiTra> ycs) {
        var anhCt = lichSuDonHangService.layAnh(ycs.stream().map(YeuCauDoiTra::getChiTietDonHang).toList());
        return ycs.stream().filter(y -> anhCt.containsKey(y.getChiTietDonHang().getId()))
                .collect(Collectors.toMap(YeuCauDoiTra::getId, y -> anhCt.get(y.getChiTietDonHang().getId())));
    }

    /** Tien khach thuc tra cho n san pham cua dong = thanh_tien (da tru voucher) chia deu theo so luong. */
    public static BigDecimal tienThucTra(ChiTietDonHang ct, int soLuong) {
        return ct.getThanhTien().multiply(BigDecimal.valueOf(soLuong))
                .divide(BigDecimal.valueOf(ct.getSoLuong()), 0, RoundingMode.HALF_UP);
    }

    /** Ma theo dinh dang seed: YC + yyMMdd + so thu tu 3 chu so trong ngay (vd YC261030001). */
    private String sinhMa(LocalDateTime now) {
        var tienTo = "YC" + now.format(NGAY_MA);
        var maLonNhat = yeuCauRepository.timMaLonNhat(tienTo);
        var stt = maLonNhat == null ? 1 : Integer.parseInt(maLonNhat.substring(tienTo.length())) + 1;
        return tienTo + String.format("%03d", stt);
    }

    private void ghiOutbox(YeuCauDoiTra yc, String maDonHang, LocalDateTime now) {
        var payload = new LinkedHashMap<String, Object>();
        payload.put("yeuCauId", yc.getId());
        payload.put("maYeuCau", yc.getMaYeuCau());
        payload.put("loai", yc.getLoai().name());
        payload.put("maDonHang", maDonHang);
        payload.put("khachHangId", yc.getKhachHangId());
        try {
            var suKien = outboxRepository.save(new OutboxEvent("YEU_CAU_DOI_TRA", yc.getId(), "RETURN_REQUESTED",
                    objectMapper.writeValueAsString(payload), now));
            eventPublisher.publishEvent(new OutboxDaGhiEvent(suKien.getId(), suKien.getEventType()));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Khong serialize duoc payload outbox", e);
        }
    }
}
