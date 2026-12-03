package fit.iuh.smartphone.service.khachhang.troly;

import fit.iuh.smartphone.dto.khachhang.dathang.DatHangForm;
import fit.iuh.smartphone.dto.khachhang.troly.DonNhapView;
import fit.iuh.smartphone.entity.donhang.NguonDat;
import fit.iuh.smartphone.entity.taikhoan.DiaChiGiaoHang;
import fit.iuh.smartphone.repository.taikhoan.DiaChiGiaoHangRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.dathang.DatHangService;
import fit.iuh.smartphone.service.khachhang.giohang.GioHangService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

/**
 * Đơn nháp đặt hàng qua chat, lưu Redis có hạn. Trợ lý chỉ tạo được nháp; đơn thật chỉ tạo khi khách bấm nút Xác nhận
 * trên giao diện (endpoint riêng có CSRF). Nháp chỉ giữ id và số lượng, giá tính lại từ MariaDB lúc hiện và lúc đặt.
 */
@Service
@RequiredArgsConstructor
public class DonNhapService {

    public static final int SO_LUONG_TOI_DA = 3;
    private static final String TIEN_TO = "chat:nhap:";
    private static final Duration HAN_NHAP = Duration.ofMinutes(15);
    private static final String HET_HAN = "Đơn nháp đã hết hạn, bạn nhờ trợ lý tạo lại nhé";

    /** Dữ liệu lưu trong Redis (JSON). ma: UUID mỗi lần tạo, để biết lượt chat vừa rồi có tạo nháp mới không. */
    private record Nhap(String ma, Long khachHangId, Long phienBanId, int soLuong) {
    }

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final GioHangService gioHangService;
    private final DatHangService datHangService;
    private final DiaChiGiaoHangRepository diaChiRepository;

    /** Kiểm tra và lưu nháp. Ném NghiepVuException kèm lý do nếu không tạo được. */
    public DonNhapView tao(String maHoiThoai, Long khachHangId, Long phienBanId, int soLuong) {
        if (soLuong < 1 || soLuong > SO_LUONG_TOI_DA) {
            throw new NghiepVuException("Đặt qua chat được từ 1 đến " + SO_LUONG_TOI_DA + " sản phẩm");
        }
        var nhap = new Nhap(UUID.randomUUID().toString(), khachHangId, phienBanId, soLuong);
        var view = taoView(nhap); // kiểm tra còn bán, đủ hàng, có địa chỉ mặc định; lỗi thì ném luôn, không lưu
        try {
            // SET chat:nhap:{maHoiThoai} TTL 15 phút; mỗi hội thoại chỉ 1 nháp, tạo mới thì ghi đè
            redis.opsForValue().set(TIEN_TO + maHoiThoai, objectMapper.writeValueAsString(nhap), HAN_NHAP);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Khong ghi duoc don nhap", e);
        }
        return view;
    }

    /** Mã của nháp hiện tại, để biết lượt chat này có tạo nháp mới không. */
    public String maHienTai(String maHoiThoai) {
        var nhap = doc(maHoiThoai);
        return nhap == null ? null : nhap.ma();
    }

    /** Nháp của đúng khách; không có hoặc không còn hợp lệ thì trả null. */
    public DonNhapView xem(String maHoiThoai, Long khachHangId) {
        var nhap = doc(maHoiThoai);
        if (nhap == null || !nhap.khachHangId().equals(khachHangId)) {
            return null;
        }
        try {
            return taoView(nhap);
        } catch (NghiepVuException e) {
            return null;
        }
    }

    /** Khách bấm Hủy trên thẻ: xóa nháp. */
    public void huy(String maHoiThoai) {
        redis.delete(TIEN_TO + maHoiThoai);
    }

    /** Khách bấm Xác nhận. Xóa nháp trước khi đặt để bấm 2 lần không tạo 2 đơn. Trả về mã đơn. */
    public String xacNhan(String maHoiThoai, Long khachHangId) {
        var nhap = doc(maHoiThoai);
        if (nhap == null || !nhap.khachHangId().equals(khachHangId)
                || redis.opsForValue().getAndDelete(TIEN_TO + maHoiThoai) == null) { // GETDEL: chỉ 1 request lấy được
            throw new NghiepVuException(HET_HAN);
        }
        // Đặt qua luồng đặt hàng bình thường (COD, địa chỉ mặc định): tính lại giá, trừ tồn, lịch sử, outbox
        var form = new DatHangForm();
        form.setDiaChiId(diaChiMacDinh(khachHangId).getId());
        return datHangService.datHang(khachHangId, form, Map.of(nhap.phienBanId(), nhap.soLuong()), NguonDat.CHATBOT)
                .getMaDonHang();
    }

    /** Tính thẻ xác nhận từ MariaDB (giá, phí ship, tổng) + địa chỉ mặc định. Không hợp lệ thì ném NghiepVuException. */
    private DonNhapView taoView(Nhap nhap) {
        var dongs = gioHangService.taoDong(Map.of(nhap.phienBanId(), nhap.soLuong()));
        if (dongs.isEmpty()) {
            throw new NghiepVuException("Không tìm thấy phiên bản sản phẩm này");
        }
        var dong = dongs.get(0);
        if (!dong.dangBan()) {
            throw new NghiepVuException("Sản phẩm này đã ngừng kinh doanh");
        }
        if (dong.soLuong() > dong.tonKho()) {
            throw new NghiepVuException("Phiên bản này không đủ hàng");
        }
        var diaChi = diaChiMacDinh(nhap.khachHangId());
        var tomTat = datHangService.tinhTomTat(datHangService.layKhach(nhap.khachHangId()), dongs, null);
        return new DonNhapView(dong.tenSanPham(), dong.nhanPhienBan(), dong.soLuong(), tomTat.tamTinh(),
                tomTat.phiVanChuyen(), tomTat.tongThanhToan(), diaChi.getTenNguoiNhan(),
                diaChi.getDiaChiCuThe() + ", " + diaChi.getPhuongXa() + ", " + diaChi.getTinhThanh());
    }

    /** Đặt qua chat luôn giao tới địa chỉ mặc định; chưa có thì báo khách thêm. */
    private DiaChiGiaoHang diaChiMacDinh(Long khachHangId) {
        return diaChiRepository.findByKhachHangIdAndLaMacDinhTrue(khachHangId)
                .orElseThrow(() -> new NghiepVuException("Bạn cần thêm địa chỉ mặc định trong tài khoản trước khi đặt qua chat"));
    }

    /** Đọc nháp từ Redis; không có / hết hạn / JSON hỏng thì trả null. */
    private Nhap doc(String maHoiThoai) {
        var json = redis.opsForValue().get(TIEN_TO + maHoiThoai);
        if (json == null) {
            return null;
        }
        try {
            return objectMapper.readValue(json, Nhap.class);
        } catch (JsonProcessingException e) {
            return null;
        }
    }
}
