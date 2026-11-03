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
 * Don nhap dat hang qua chat, luu Redis co han. Tro ly chi tao duoc nhap; don that chi tao khi khach bam nut Xac nhan
 * tren giao dien (endpoint rieng co CSRF). Nhap chi giu id va so luong, gia tinh lai tu MariaDB luc hien va luc dat.
 */
@Service
@RequiredArgsConstructor
public class DonNhapService {

    public static final int SO_LUONG_TOI_DA = 3;
    private static final String TIEN_TO = "chat:nhap:";
    private static final Duration HAN_NHAP = Duration.ofMinutes(15);
    private static final String HET_HAN = "Đơn nháp đã hết hạn, bạn nhờ trợ lý tạo lại nhé";

    private record Nhap(String ma, Long khachHangId, Long phienBanId, int soLuong) {
    }

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final GioHangService gioHangService;
    private final DatHangService datHangService;
    private final DiaChiGiaoHangRepository diaChiRepository;

    /** Kiem tra va luu nhap. Nem NghiepVuException kem ly do neu khong tao duoc. */
    public DonNhapView tao(String maHoiThoai, Long khachHangId, Long phienBanId, int soLuong) {
        if (soLuong < 1 || soLuong > SO_LUONG_TOI_DA) {
            throw new NghiepVuException("Đặt qua chat được từ 1 đến " + SO_LUONG_TOI_DA + " sản phẩm");
        }
        var nhap = new Nhap(UUID.randomUUID().toString(), khachHangId, phienBanId, soLuong);
        var view = taoView(nhap);
        try {
            redis.opsForValue().set(TIEN_TO + maHoiThoai, objectMapper.writeValueAsString(nhap), HAN_NHAP);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Khong ghi duoc don nhap", e);
        }
        return view;
    }

    /** Ma cua nhap hien tai, de biet luot chat nay co tao nhap moi khong. */
    public String maHienTai(String maHoiThoai) {
        var nhap = doc(maHoiThoai);
        return nhap == null ? null : nhap.ma();
    }

    /** Nhap cua dung khach; khong co hoac khong con hop le thi tra null. */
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

    public void huy(String maHoiThoai) {
        redis.delete(TIEN_TO + maHoiThoai);
    }

    /** Khach bam Xac nhan. Xoa nhap truoc khi dat de bam 2 lan khong tao 2 don. Tra ve ma don. */
    public String xacNhan(String maHoiThoai, Long khachHangId) {
        var nhap = doc(maHoiThoai);
        if (nhap == null || !nhap.khachHangId().equals(khachHangId)
                || redis.opsForValue().getAndDelete(TIEN_TO + maHoiThoai) == null) {
            throw new NghiepVuException(HET_HAN);
        }
        var form = new DatHangForm();
        form.setDiaChiId(diaChiMacDinh(khachHangId).getId());
        return datHangService.datHang(khachHangId, form, Map.of(nhap.phienBanId(), nhap.soLuong()), NguonDat.CHATBOT)
                .getMaDonHang();
    }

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

    private DiaChiGiaoHang diaChiMacDinh(Long khachHangId) {
        return diaChiRepository.findByKhachHangIdAndLaMacDinhTrue(khachHangId)
                .orElseThrow(() -> new NghiepVuException("Bạn cần thêm địa chỉ mặc định trong tài khoản trước khi đặt qua chat"));
    }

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
