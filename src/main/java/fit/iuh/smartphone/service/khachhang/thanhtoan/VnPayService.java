package fit.iuh.smartphone.service.khachhang.thanhtoan;

import fit.iuh.smartphone.config.hethong.VnPayProperties;
import fit.iuh.smartphone.entity.donhang.ThanhToan;
import fit.iuh.smartphone.entity.donhang.TrangThaiDonHang;
import fit.iuh.smartphone.entity.donhang.TrangThaiGiaoDich;
import fit.iuh.smartphone.entity.donhang.TrangThaiThanhToan;
import fit.iuh.smartphone.repository.donhang.DonHangRepository;
import fit.iuh.smartphone.repository.donhang.ThanhToanRepository;
import fit.iuh.smartphone.service.chung.NghiepVuException;
import fit.iuh.smartphone.service.khachhang.dathang.DatHangService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * Thanh toan VNPay (API 2.1.0, dac ta 2.3.2). Moi lan khach bam thanh toan = 1 dong thanh_toan moi
 * (ma_tham_chieu = vnp_TxnRef = DH...T{lan}). Ket qua ghi nhan qua IPN (server-server);
 * Return URL goi cung ham (idempotent) de chay duoc tren localhost khi VNPay khong goi IPN vao may dev.
 */
@Service
@RequiredArgsConstructor
public class VnPayService {

    private static final Logger log = LoggerFactory.getLogger(VnPayService.class);
    private static final DateTimeFormatter VNP_DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    /** VNPay doc vnp_CreateDate / vnp_ExpireDate theo gio Viet Nam (GMT+7). */
    private static final ZoneId GIO_VN = ZoneId.of("Asia/Ho_Chi_Minh");

    private final VnPayProperties props;
    private final DonHangRepository donHangRepository;
    private final ThanhToanRepository thanhToanRepository;
    private final DatHangService datHangService;

    /** Ket qua xu ly IPN/Return. rspCode theo bang ma VNPay (00, 01, 02, 04, 97, 99). */
    public record KetQua(String rspCode, String message, String maDonHang, boolean thanhCong) {
    }

    /**
     * Tao 1 lan thanh toan moi cho don VNPay cua khach va tra ve URL chuyen sang cong.
     * Chi cho phep khi don chua thanh toan va con trong han 15 phut. So tien = phan con lai sau AT Pay.
     */
    @Transactional
    public String taoUrlThanhToan(String maDonHang, Long khachHangId, String ipKhach, String returnUrl) {
        var donId = donHangRepository.findByMaDonHangAndKhachHangTaiKhoanId(maDonHang, khachHangId)
                .orElseThrow(() -> new NghiepVuException("Không tìm thấy đơn hàng " + maDonHang)).getId();
        // Khoa don: tranh tao lan thanh toan dung luc job tu huy dang chay
        var don = donHangRepository.khoaTheoId(donId).orElseThrow();
        var now = LocalDateTime.now();
        if (!don.choPhepThanhToanVnPay(now)) {
            throw new NghiepVuException("Đơn " + maDonHang + " không thể thanh toán (đã thanh toán, đã hủy hoặc quá hạn)");
        }

        var lan = thanhToanRepository.countByDonHangId(don.getId()) + 1;
        var tt = new ThanhToan();
        tt.setDonHang(don);
        tt.setMaThanhToan("TT" + maDonHang.substring(2) + String.format("%02d", lan));
        tt.setMaThamChieu(maDonHang + "T" + lan);
        tt.setSoTien(don.getTienCanThu());
        tt.setTrangThai(TrangThaiGiaoDich.DANG_CHO);
        tt.setNgayTao(now);
        thanhToanRepository.save(tt);

        var params = new TreeMap<String, String>();
        params.put("vnp_Version", "2.1.0");
        params.put("vnp_Command", "pay");
        params.put("vnp_TmnCode", props.getTmnCode());
        params.put("vnp_Amount", tt.getSoTien().multiply(BigDecimal.valueOf(100)).toBigInteger().toString());
        params.put("vnp_CurrCode", "VND");
        params.put("vnp_TxnRef", tt.getMaThamChieu());
        params.put("vnp_OrderInfo", "Thanh toan don hang " + maDonHang);
        params.put("vnp_OrderType", "other");
        params.put("vnp_Locale", "vn");
        params.put("vnp_ReturnUrl", returnUrl);
        params.put("vnp_IpAddr", ipKhach);
        params.put("vnp_CreateDate", gioVn(now));
        // Cong VNPay tu chan thanh toan sau han -> khong co chuyen tra tien cho don da tu huy
        params.put("vnp_ExpireDate", gioVn(don.getHanThanhToan()));

        var query = kyVaTaoQuery(params);
        log.info("Tao lan thanh toan VNPay {} cho don {} ({})", tt.getMaThamChieu(), maDonHang, props.isMock() ? "gia lap" : "sandbox");
        return (props.isMock() ? "/checkout/vnpay-mock" : props.getPayUrl()) + "?" + query;
    }

    /** Xu ly ket qua tu VNPay (IPN hoac Return URL). Idempotent: goi lai nhieu lan khong ghi nhan 2 lan. */
    @Transactional
    public KetQua xuLyKetQua(Map<String, String> params) {
        if (!chuKyHopLe(params)) {
            log.warn("VNPay sai chu ky cho {}", params.get("vnp_TxnRef"));
            return new KetQua("97", "Invalid Checksum", null, false);
        }
        var maThamChieu = params.getOrDefault("vnp_TxnRef", "");
        var donHangId = thanhToanRepository.timDonHangId(maThamChieu).orElse(null);
        if (donHangId == null) {
            return new KetQua("01", "Order not found", null, false);
        }
        // Khoa don TRUOC khi doc thanh_toan: IPN, Return URL va job tu huy cung don se chay tuan tu
        var don = donHangRepository.khoaTheoId(donHangId).orElseThrow();
        var tt = thanhToanRepository.findByMaThamChieu(maThamChieu).orElseThrow();
        var maDon = don.getMaDonHang();
        BigDecimal soTien;
        try {
            soTien = new BigDecimal(params.getOrDefault("vnp_Amount", "0")).movePointLeft(2);
        } catch (NumberFormatException e) {
            return new KetQua("04", "Invalid amount", maDon, false);
        }
        if (soTien.compareTo(tt.getSoTien()) != 0) {
            return new KetQua("04", "Invalid amount", maDon, false);
        }
        if (tt.getTrangThai() != TrangThaiGiaoDich.DANG_CHO) {
            return new KetQua("02", "Order already confirmed", maDon, tt.getTrangThai() == TrangThaiGiaoDich.THANH_CONG);
        }

        var now = LocalDateTime.now();
        var thanhCong = "00".equals(params.get("vnp_ResponseCode")) && "00".equals(params.get("vnp_TransactionStatus"));
        tt.setMaGiaoDich(params.get("vnp_TransactionNo"));
        if (!thanhCong) {
            tt.setTrangThai(TrangThaiGiaoDich.THAT_BAI);
            log.info("VNPay that bai {} ma loi {}", tt.getMaThamChieu(), params.get("vnp_ResponseCode"));
            return new KetQua("00", "Confirm Success", maDon, false);
        }

        tt.setTrangThai(TrangThaiGiaoDich.THANH_CONG);
        tt.setNgayThanhToan(now);
        if (don.getTrangThai() == TrangThaiDonHang.DA_HUY) {
            // Hiem: tien ve sau khi don da huy. Ghi nhan giao dich de admin hoan tien.
            log.warn("VNPay thanh cong cho don da huy {} - can hoan tien giao dich {}", maDon, tt.getMaGiaoDich());
            datHangService.ghiOutbox(don, "PAYMENT_NEEDS_REFUND", now);
            return new KetQua("00", "Confirm Success", maDon, false);
        }
        don.setTrangThaiThanhToan(TrangThaiThanhToan.DA_THANH_TOAN);
        datHangService.ghiOutbox(don, "PAYMENT_SUCCEEDED", now);
        log.info("VNPay thanh cong {} don {}", tt.getMaThamChieu(), maDon);
        return new KetQua("00", "Confirm Success", maDon, true);
    }

    /**
     * CHI dung khi app.vnpay.mock=true: tao bo tham so ket qua giong VNPay tra ve (co chu ky)
     * de trang gia lap chuyen ve Return URL.
     */
    public String taoKetQuaGiaLap(Map<String, String> yeuCau, boolean thanhCong) {
        if (!props.isMock()) {
            throw new IllegalStateException("Cong VNPay gia lap chi bat khi app.vnpay.mock=true");
        }
        var params = new TreeMap<String, String>();
        params.put("vnp_TmnCode", props.getTmnCode());
        params.put("vnp_Amount", yeuCau.get("vnp_Amount"));
        params.put("vnp_TxnRef", yeuCau.get("vnp_TxnRef"));
        params.put("vnp_OrderInfo", yeuCau.get("vnp_OrderInfo"));
        params.put("vnp_BankCode", "NCB");
        params.put("vnp_CardType", "ATM");
        params.put("vnp_PayDate", gioVn(LocalDateTime.now()));
        params.put("vnp_ResponseCode", thanhCong ? "00" : "24"); // 24 = khach huy giao dich
        params.put("vnp_TransactionStatus", thanhCong ? "00" : "02");
        params.put("vnp_TransactionNo", String.valueOf(ThreadLocalRandom.current().nextInt(10_000_000, 99_999_999)));
        return kyVaTaoQuery(params);
    }

    public boolean laGiaLap() {
        return props.isMock();
    }

    /** Kiem tra chu ky cua yeu cau tu cong (hoac tu trang gia lap). So sanh hang so thoi gian. */
    public boolean chuKyHopLe(Map<String, String> params) {
        var chuKy = params.get("vnp_SecureHash");
        if (chuKy == null) {
            return false;
        }
        var data = new TreeMap<String, String>();
        params.forEach((k, v) -> {
            if (k.startsWith("vnp_") && !k.equals("vnp_SecureHash") && !k.equals("vnp_SecureHashType")
                    && v != null && !v.isEmpty()) {
                data.put(k, v);
            }
        });
        var tinhLai = hmacSha512(props.getHashSecret(), chuoiKy(data));
        return MessageDigest.isEqual(tinhLai.getBytes(StandardCharsets.US_ASCII),
                chuKy.toLowerCase().getBytes(StandardCharsets.US_ASCII));
    }

    private String kyVaTaoQuery(TreeMap<String, String> params) {
        var hashData = chuoiKy(params);
        return hashData + "&vnp_SecureHash=" + hmacSha512(props.getHashSecret(), hashData);
    }

    /** Gio may chu co the khong phai GMT+7 -> doi ve gio VN truoc khi gui VNPay. */
    private static String gioVn(LocalDateTime t) {
        return t.atZone(ZoneId.systemDefault()).withZoneSameInstant(GIO_VN).format(VNP_DATE);
    }

    /** Chuoi ky theo mau VNPay: key sap xep tang dan, value URL-encode US-ASCII, noi bang '&'. */
    static String chuoiKy(TreeMap<String, String> params) {
        return params.entrySet().stream()
                .filter(e -> e.getValue() != null && !e.getValue().isEmpty())
                .map(e -> e.getKey() + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.US_ASCII))
                .collect(Collectors.joining("&"));
    }

    static String hmacSha512(String key, String data) {
        try {
            var mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Khong tao duoc chu ky VNPay", e);
        }
    }
}
