package fit.iuh.smartphone.service;

import fit.iuh.smartphone.dto.CreateCheckoutRequest;
import fit.iuh.smartphone.entity.*;
import fit.iuh.smartphone.event.CheckoutCreatedEvent;
import fit.iuh.smartphone.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
public class CheckoutService {

    @Autowired
    private DonHangRepository donHangRepository;

    @Autowired
    private ChiTietDonHangRepository chiTietRepository;

    @Autowired
    private ThanhToanRepository thanhToanRepository;

    @Autowired
    private PhienBanSanPhamRepository phienBanRepository;

    @Autowired
    private DiaChiGiaoHangRepository diaChiRepository;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Transactional
    public DonHang createCheckout(CreateCheckoutRequest req, KhachHang khachHang, List<Map<String, Object>> cartItems) {
        // Generate order code: ĐH20261029001
        var maDonHang = generateOrderCode();

        // Create DonHang
        var donHang = new DonHang();
        donHang.setMaDonHang(maDonHang);
        donHang.setKhachHang(khachHang);
        donHang.setHinhThucNhan(HinhThucNhanHang.valueOf(req.getHinhThucNhan()));
        donHang.setTrangThai(TrangThaiDonHang.CHO_XAC_NHAN);

        // Set address info
        if ("GIAO_TAI_NOI".equals(req.getHinhThucNhan())) {
            // Create DiaChiGiaoHang record
            var diaChiGiao = new DiaChiGiaoHang();
            diaChiGiao.setKhachHangId(khachHang.getTaiKhoanId());
            diaChiGiao.setTenNguoiNhan(req.getTenNguoiNhan() != null ? req.getTenNguoiNhan() : req.getHoTen());
            diaChiGiao.setSoDienThoai(req.getSoDienThoai());
            diaChiGiao.setTinhThanh(req.getTinhThanh());
            diaChiGiao.setPhuongXa(req.getPhuongXa());
            diaChiGiao.setDiaChiCuThe(req.getDiaChiChiTiet());
            diaChiGiao.setLaMacDinh(false);
            diaChiGiao = diaChiRepository.save(diaChiGiao);

            donHang.setDiaChiGiaoHangId(diaChiGiao.getId());
        } else if ("NHAN_TAI_CHUA_HANG".equals(req.getHinhThucNhan())) {
            donHang.setCuaHangId(req.getCuaHangId());
        }

        // Optional receiver info
        if (req.getTenNguoiNhan() != null && !req.getTenNguoiNhan().isBlank()) {
            donHang.setTenNguoiNhan(req.getTenNguoiNhan());
            donHang.setSoDienThoaiNguoiNhan(req.getSoDienThoaiNguoiNhan());
        }

        // Note
        if (req.getGhiChu() != null && !req.getGhiChu().isBlank()) {
            donHang.setGhiChu(req.getGhiChu());
        }

        // VAT invoice (optional)
        if (req.getMaSoThue() != null && !req.getMaSoThue().isBlank()) {
            donHang.setMaSoThue(req.getMaSoThue());
            donHang.setTenCongTy(req.getTenCongTy());
            donHang.setDiaChiCongTy(req.getDiaChiCongTy());
        }

        // Calculate total from cart
        var tongTien = BigDecimal.ZERO;
        for (var item : cartItems) {
            var gia = new BigDecimal(item.get("gia").toString());
            var qty = Integer.parseInt(item.get("qty").toString());
            tongTien = tongTien.add(gia.multiply(BigDecimal.valueOf(qty)));
        }

        donHang.setTongTien(tongTien);
        donHang.setTienShip(BigDecimal.ZERO); // Free shipping in MVP
        donHang.setTongSauShip(tongTien);
        donHang.setTienGiamGia(BigDecimal.ZERO);

        // Save DonHang
        donHang = donHangRepository.save(donHang);

        // Create ChiTietDonHang
        for (var item : cartItems) {
            var phienBanId = Long.parseLong(item.get("phienBanId").toString());
            var phienBan = phienBanRepository.findById(phienBanId)
                    .orElseThrow(() -> new RuntimeException("Sản phẩm không tồn tại"));

            var chiTiet = new ChiTietDonHang();
            chiTiet.setDonHang(donHang);
            chiTiet.setPhienBanSanPham(phienBan);
            chiTiet.setSoLuong(Integer.parseInt(item.get("qty").toString()));
            chiTiet.setGiaMuaLuc(new BigDecimal(item.get("gia").toString()));
            chiTiet.setTienGiamGiaSP(BigDecimal.ZERO);

            chiTietRepository.save(chiTiet);
        }

        // Create ThanhToan (initial state: CHO_THANH_TOAN)
        var thanhToan = new ThanhToan();
        thanhToan.setDonHang(donHang);
        thanhToan.setHinhThuc(HinhThucThanhToan.COD); // Default, will be updated in next step
        thanhToan.setTrangThai(TrangThaiThanhToan.CHO_THANH_TOAN);
        thanhToan.setSoTien(donHang.getTongSauShip());

        thanhToanRepository.save(thanhToan);

        // Publish event for async logging
        eventPublisher.publishEvent(new CheckoutCreatedEvent(donHang.getId()));

        return donHang;
    }

    @Transactional
    public void confirmCOD(Long donHangId) {
        var donHang = donHangRepository.findById(donHangId)
                .orElseThrow(() -> new RuntimeException("Đơn hàng không tồn tại"));

        var thanhToan = thanhToanRepository.findByDonHang(donHang)
                .orElseThrow(() -> new RuntimeException("Thanh toán không tồn tại"));

        thanhToan.setHinhThuc(HinhThucThanhToan.COD);
        thanhToan.setTrangThai(TrangThaiThanhToan.CHO_THANH_TOAN);

        thanhToanRepository.save(thanhToan);
    }

    @Transactional
    public void updatePaymentMethod(Long donHangId, String hinhThuc) {
        var donHang = donHangRepository.findById(donHangId)
                .orElseThrow(() -> new RuntimeException("Đơn hàng không tồn tại"));

        var thanhToan = thanhToanRepository.findByDonHang(donHang)
                .orElseThrow(() -> new RuntimeException("Thanh toán không tồn tại"));

        thanhToan.setHinhThuc(HinhThucThanhToan.valueOf(hinhThuc));
        thanhToanRepository.save(thanhToan);
    }

    public void clearCart(String sessionId) {
        var cartKey = "cart:" + sessionId;
        redisTemplate.delete(cartKey);
    }

    public void setOrderPendingExpire(Long donHangId) {
        var key = "order:pending-expire:" + donHangId;
        redisTemplate.opsForValue().set(key, "true");
        redisTemplate.expire(key, java.time.Duration.ofHours(1));
    }

    public DonHang getDonHangById(Long donHangId) {
        return donHangRepository.findById(donHangId).orElse(null);
    }

    private String generateOrderCode() {
        var now = LocalDateTime.now();
        var formatter = DateTimeFormatter.ofPattern("yyyyMMdd");
        var dateStr = now.format(formatter);
        var timestamp = System.currentTimeMillis() % 1000;
        return "ĐH" + dateStr + String.format("%03d", timestamp / 10);
    }
}
