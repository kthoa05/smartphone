package fit.iuh.smartphone.service.khachhang.danhgia;

import fit.iuh.smartphone.config.tep.DanhGiaProperties;
import fit.iuh.smartphone.dto.khachhang.danhgia.DanhGiaForm;
import fit.iuh.smartphone.dto.khachhang.danhgia.DongDanhGiaView;
import fit.iuh.smartphone.entity.danhgia.DanhGia;
import fit.iuh.smartphone.entity.danhgia.DanhGiaMoRong;
import fit.iuh.smartphone.entity.donhang.ChiTietDonHang;
import fit.iuh.smartphone.entity.donhang.DonHang;
import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import fit.iuh.smartphone.event.danhgia.DanhGiaDaGuiEvent;
import fit.iuh.smartphone.repository.danhgia.DanhGiaMoRongRepository;
import fit.iuh.smartphone.repository.danhgia.DanhGiaRepository;
import fit.iuh.smartphone.repository.donhang.ChiTietDonHangRepository;
import fit.iuh.smartphone.repository.sanpham.SanPhamRepository;
import fit.iuh.smartphone.service.chung.LuuTepService;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.donhang.LichSuDonHangService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BindingResult;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Đánh giá sản phẩm (đặc tả 2.3.4): chỉ sản phẩm trong đơn DA_GIAO của chính khách, mỗi dòng đơn 1 lần,
 * không sửa sau khi gửi. Số sao + bình luận ở MariaDB (danh_gia); tag / ẩn danh / ảnh-video ở MongoDB.
 */
@Service
@RequiredArgsConstructor
public class DanhGiaService {

    private static final List<String> TAG_DIEN_THOAI = List.of("Đúng mô tả", "Chính hãng", "Đóng gói cẩn thận",
            "Giao hàng nhanh", "Pin tốt", "Camera đẹp", "Màn hình đẹp", "Đáng giá tiền");
    private static final List<String> TAG_PHU_KIEN = List.of("Đúng mô tả", "Chính hãng", "Đóng gói cẩn thận",
            "Giao hàng nhanh", "Sạc mát máy", "Nhỏ gọn tiện lợi", "Bền chắc");

    private final LichSuDonHangService lichSuDonHangService;
    private final ChiTietDonHangRepository chiTietRepository;
    private final DanhGiaRepository danhGiaRepository;
    private final DanhGiaMoRongRepository moRongRepository;
    private final SanPhamRepository sanPhamRepository;
    private final LuuTepService luuTepService;
    private final ApplicationEventPublisher eventPublisher;
    private final DanhGiaProperties props;

    /** Phụ kiện (phiên bản không có RAM) dùng bộ tag riêng. */
    public static List<String> tagGoiY(ChiTietDonHang ct) {
        return ct.getPhienBan().getRam() == null ? TAG_PHU_KIEN : TAG_DIEN_THOAI;
    }

    /** Đơn DA_GIAO của khách (ném lỗi nếu chưa giao / không phải đơn của mình). */
    @Transactional(readOnly = true)
    public DonHang layDonDaGiao(String maDonHang, Long khachHangId) {
        var don = lichSuDonHangService.layDon(maDonHang, khachHangId);
        if (don.getTrangThai() != TrangThaiDonHang.DA_GIAO) {
            throw new NghiepVuException("Chỉ đánh giá được sản phẩm trong đơn đã giao thành công");
        }
        return don;
    }

    /** Tất cả sản phẩm của đơn kèm đánh giá đã gửi (nếu có) + phần mở rộng Mongo. */
    @Transactional(readOnly = true)
    public List<DongDanhGiaView> layDong(DonHang don) {
        var cts = chiTietRepository.findByDonHangIdInOrderByIdAsc(List.of(don.getId()));
        var anh = lichSuDonHangService.layAnh(cts);
        var daGui = danhGiaRepository.findByChiTietDonHangIdIn(cts.stream().map(ChiTietDonHang::getId).toList()).stream()
                .collect(Collectors.toMap(DanhGia::getChiTietDonHangId, Function.identity()));
        var moRong = layMoRong(daGui.values().stream().map(DanhGia::getId).toList());
        return cts.stream().map(ct -> {
            var dg = daGui.get(ct.getId());
            return new DongDanhGiaView(ct, anh.get(ct.getId()), tagGoiY(ct), dg, dg == null ? null : moRong.get(dg.getId()));
        }).toList();
    }

    /**
     * Kiểm tra form, ghi lỗi vào BindingResult theo từng ô (dongs[i].soSao ...). Trả true nếu hợp lệ.
     * Chạy TRƯỚC khi ghi tệp để không lưu file khi form sai.
     */
    public boolean kiemTra(DanhGiaForm form, Map<Long, DongDanhGiaView> dongHopLe, BindingResult br) {
        var coDong = false;
        for (var i = 0; i < form.getDongs().size(); i++) {
            var d = form.getDongs().get(i);
            var p = "dongs[" + i + "].";
            var view = d.getChiTietId() == null ? null : dongHopLe.get(d.getChiTietId());
            if (view == null || view.daDanhGia() || d.trong()) {
                continue;
            }
            coDong = true;
            if (d.getSoSao() == null || d.getSoSao() < 1 || d.getSoSao() > 5) {
                br.rejectValue(p + "soSao", "required", "Vui lòng chọn số sao đánh giá cho sản phẩm này");
            }
            var bl = d.getBinhLuan() == null ? "" : d.getBinhLuan().trim();
            if (!bl.isEmpty() && bl.length() < props.getBinhLuanToiThieu()) {
                br.rejectValue(p + "binhLuan", "min", "Nhận xét phải có ít nhất " + props.getBinhLuanToiThieu()
                        + " ký tự (hiện tại: " + bl.length() + " ký tự)");
            } else if (bl.length() > props.getBinhLuanToiDa()) {
                br.rejectValue(p + "binhLuan", "max", "Nhận xét tối đa " + props.getBinhLuanToiDa() + " ký tự");
            }
            if (d.getTags() != null && !view.tagGoiY().containsAll(d.getTags())) {
                br.rejectValue(p + "tags", "invalid", "Đặc điểm đã chọn không hợp lệ");
            }
            var teps = d.tepCoNoiDung();
            var loiTep = teps.stream().map(f -> luuTepService.kiemTra(f, props.getAnhToiDa(), props.getVideoToiDa()))
                    .filter(m -> m != null).toList();
            if (!loiTep.isEmpty()) {
                br.rejectValue(p + "tepTin", "invalid", String.join(" • ", loiTep));
            } else {
                var soVideo = teps.stream().filter(f -> luuTepService.nhanDien(f) == LuuTepService.LoaiTep.VIDEO_MP4).count();
                if (teps.size() - soVideo > props.getSoAnhToiDa() || soVideo > props.getSoVideoToiDa()) {
                    br.rejectValue(p + "tepTin", "count", "Tối đa " + props.getSoAnhToiDa() + " ảnh và "
                            + props.getSoVideoToiDa() + " video cho mỗi sản phẩm");
                }
            }
        }
        if (!coDong) {
            br.reject("empty", "Vui lòng đánh giá ít nhất 1 sản phẩm");
        }
        return !br.hasErrors();
    }

    /**
     * Gửi đánh giá (form đã kiểm tra). Thứ tự: ghi tệp -> insert danh_gia + tính lại điểm TB (1 transaction).
     * Commit -> ghi Mongo; rollback (vd đánh giá trùng do bấm gửi 2 tab) -> xóa tệp vừa ghi.
     */
    @Transactional
    public List<Long> guiDanhGia(String maDonHang, Long khachHangId, DanhGiaForm form) {
        var don = layDonDaGiao(maDonHang, khachHangId);
        var dongHopLe = layDong(don).stream()
                .collect(Collectors.toMap(v -> v.chiTiet().getId(), Function.identity()));

        var event = new DanhGiaDaGuiEvent();
        eventPublisher.publishEvent(event); // đăng ký TRƯỚC khi ghi tệp để rollback luôn dọn được
        var now = LocalDateTime.now();
        var ids = new ArrayList<Long>();
        var sanPhamIds = new ArrayList<Long>();
        for (var d : form.getDongs()) {
            var view = d.getChiTietId() == null ? null : dongHopLe.get(d.getChiTietId());
            if (view == null || d.trong()) {
                continue;
            }
            if (view.daDanhGia()) {
                throw new NghiepVuException("Sản phẩm " + view.chiTiet().getTenSanPham() + " đã được đánh giá trước đó");
            }
            var media = new ArrayList<DanhGiaMoRong.TepDinhKem>();
            for (var tep : d.tepCoNoiDung()) {
                var luu = luuTepService.luu(tep);
                event.urlDaLuu().add(luu.getUrl());
                media.add(luu);
            }

            var dg = new DanhGia();
            dg.setChiTietDonHangId(view.chiTiet().getId());
            dg.setKhachHangId(khachHangId);
            dg.setSanPhamId(view.chiTiet().getPhienBan().getSanPham().getId());
            dg.setSoSao(d.getSoSao());
            var bl = d.getBinhLuan() == null ? "" : d.getBinhLuan().trim();
            dg.setBinhLuan(bl.isEmpty() ? null : bl);
            dg.setNgayTao(now);
            dg = danhGiaRepository.save(dg);
            ids.add(dg.getId());
            sanPhamIds.add(dg.getSanPhamId());

            var tags = d.getTags() == null ? List.<String>of() : d.getTags().stream().distinct().toList();
            if (!tags.isEmpty() || d.isAnDanh() || !media.isEmpty()) {
                var mr = new DanhGiaMoRong();
                mr.setDanhGiaId(dg.getId());
                mr.setTags(new ArrayList<>(tags));
                mr.setAnDanh(d.isAnDanh());
                mr.setMedia(media);
                mr.setNgayTao(Instant.now());
                event.moRongs().add(mr);
            }
        }
        if (ids.isEmpty()) {
            throw new NghiepVuException("Vui lòng đánh giá ít nhất 1 sản phẩm");
        }
        // Flush ngay: UNIQUE chi_tiet_don_hang_id (gửi trùng) ném lỗi trong hàm này -> rollback + xóa tệp
        danhGiaRepository.flush();
        sanPhamRepository.tinhLaiDiemDanhGia(sanPhamIds);
        return ids;
    }

    /** Đánh giá vừa gửi (trang "Cảm ơn"). Chỉ trả đánh giá của đúng khách. */
    @Transactional(readOnly = true)
    public List<DongDanhGiaView> layVuaGui(DonHang don, Collection<Long> danhGiaIds) {
        return layDong(don).stream().filter(v -> v.daDanhGia() && danhGiaIds.contains(v.daGui().getId())).toList();
    }

    private Map<Long, DanhGiaMoRong> layMoRong(Collection<Long> danhGiaIds) {
        if (danhGiaIds.isEmpty()) {
            return Map.of();
        }
        return moRongRepository.findByDanhGiaIdIn(danhGiaIds).stream()
                .collect(Collectors.toMap(DanhGiaMoRong::getDanhGiaId, Function.identity(), (a, b) -> a));
    }
}
