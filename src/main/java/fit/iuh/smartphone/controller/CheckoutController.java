package fit.iuh.smartphone.controller;

import fit.iuh.smartphone.dto.CreateCheckoutRequest;
import fit.iuh.smartphone.entity.KhachHang;
import fit.iuh.smartphone.entity.TaiKhoan;
import fit.iuh.smartphone.repository.*;
import fit.iuh.smartphone.service.CheckoutService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/checkout")
public class CheckoutController {

    @Autowired
    private CheckoutService checkoutService;

    @Autowired
    private PhienBanSanPhamRepository phienBanRepository;

    @Autowired
    private TaiKhoanRepository taiKhoanRepository;

    @Autowired
    private KhachHangRepository khachHangRepository;

    // Quick buy: Add single product to cart and go to checkout
    @PostMapping("/quick-buy/{sanPhamId}")
    public String quickBuy(
            @PathVariable Long sanPhamId,
            Authentication auth,
            HttpSession session) {

        if (auth == null || !auth.isAuthenticated()) {
            return "redirect:/login?redirect=/checkout";
        }

        try {
            // Find cheapest variant of product
            var phienBans = phienBanRepository.findBySanPhamIdOrderByGiaAsc(sanPhamId);
            if (phienBans.isEmpty()) {
                return "redirect:/?error=Sản phẩm không tồn tại";
            }
            var phienBan = phienBans.get(0);

            // Create cart item
            var cartItem = new java.util.LinkedHashMap<String, Object>();
            cartItem.put("phienBanId", phienBan.getId());
            cartItem.put("ten", phienBan.getSanPham().getTenSanPham());
            cartItem.put("mauSac", phienBan.getMauSac());
            cartItem.put("ram", phienBan.getRam());
            cartItem.put("dungLuong", phienBan.getDungLuong());
            cartItem.put("gia", phienBan.getGiaBan() != null ? phienBan.getGiaBan() : phienBan.getGia());
            cartItem.put("qty", 1);
            cartItem.put("anh", "/images/no-image.jpg");

            // Add to session cart
            var cartItems = new java.util.ArrayList<Map<String, Object>>();
            cartItems.add(cartItem);
            session.setAttribute("cartItems", cartItems);

            return "redirect:/checkout";
        } catch (Exception e) {
            return "redirect:/?error=" + e.getMessage();
        }
    }

    // Step 2: Display checkout form (customer info + delivery)
    @GetMapping
    public String checkoutForm(Authentication auth, Model model, HttpSession session) {
        if (auth == null || !auth.isAuthenticated()) {
            return "redirect:/login?redirect=/checkout";
        }

        var email = auth.getName();
        var taiKhoan = taiKhoanRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Tài khoản không tồn tại"));
        var khachHang = khachHangRepository.findByTaiKhoan(taiKhoan)
                .orElseThrow(() -> new RuntimeException("Khách hàng không tồn tại"));

        // Retrieve cart from session/Redis
        var cartKey = "cart:" + session.getId();
        var cartItems = (List<Map<String, Object>>) session.getAttribute("cartItems");
        if (cartItems == null || cartItems.isEmpty()) {
            return "redirect:/?error=Giỏ hàng trống";
        }

        // Calculate total
        var tongTien = cartItems.stream()
                .mapToLong(item -> {
                    var gia = Long.parseLong(item.get("gia").toString());
                    var qty = Integer.parseInt(item.get("qty").toString());
                    return gia * qty;
                })
                .sum();

        model.addAttribute("khachHang", khachHang);
        model.addAttribute("checkoutForm", new CreateCheckoutRequest());
        model.addAttribute("cartItems", cartItems);
        model.addAttribute("tongTien", tongTien);
        model.addAttribute("soSanPham", cartItems.size());

        return "checkout/index";
    }

    // Step 2: Save checkout form (create order)
    @PostMapping
    public String saveCheckout(
            @Valid @ModelAttribute CreateCheckoutRequest form,
            BindingResult bindingResult,
            Authentication auth,
            Model model,
            HttpSession session) {

        if (bindingResult.hasErrors()) {
            var cartItems = (List<Map<String, Object>>) session.getAttribute("cartItems");
            var tongTien = cartItems != null ? cartItems.stream()
                    .mapToLong(item -> {
                        var gia = Long.parseLong(item.get("gia").toString());
                        var qty = Integer.parseInt(item.get("qty").toString());
                        return gia * qty;
                    })
                    .sum() : 0;

            model.addAttribute("checkoutForm", form);
            model.addAttribute("cartItems", cartItems);
            model.addAttribute("tongTien", tongTien);
            model.addAttribute("soSanPham", cartItems != null ? cartItems.size() : 0);
            return "checkout/index";
        }

        if (auth == null || !auth.isAuthenticated()) {
            return "redirect:/login";
        }

        try {
            var email = auth.getName();
            var taiKhoan = taiKhoanRepository.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("Tài khoản không tồn tại"));
            var khachHang = khachHangRepository.findByTaiKhoan(taiKhoan)
                    .orElseThrow(() -> new RuntimeException("Khách hàng không tồn tại"));

            // Get cart items from session
            var cartItems = (List<Map<String, Object>>) session.getAttribute("cartItems");
            if (cartItems == null || cartItems.isEmpty()) {
                return "redirect:/?error=Giỏ hàng trống";
            }

            // Create order
            var donHang = checkoutService.createCheckout(form, khachHang, cartItems);

            // Redirect to payment method selection
            return "redirect:/checkout/payment?orderId=" + donHang.getId();

        } catch (Exception e) {
            model.addAttribute("error", "Lỗi: " + e.getMessage());
            return "checkout/index";
        }
    }

    // Step 3: Payment method selection
    @GetMapping("/payment")
    public String paymentMethod(
            @RequestParam Long orderId,
            Model model) {

        var donHang = checkoutService.getDonHangById(orderId);
        if (donHang == null) {
            return "redirect:/?error=Đơn hàng không tồn tại";
        }

        model.addAttribute("donHang", donHang);
        model.addAttribute("soTien", donHang.getTongSauShip());

        return "checkout/payment";
    }

    // Step 3: Select and update payment method
    @PostMapping("/payment")
    public String selectPaymentMethod(
            @RequestParam Long orderId,
            @RequestParam String hinhThuc) {

        try {
            checkoutService.updatePaymentMethod(orderId, hinhThuc);

            if ("COD".equals(hinhThuc)) {
                return "redirect:/checkout/confirm?orderId=" + orderId;
            } else if ("VNPAY".equals(hinhThuc)) {
                return "redirect:/checkout/vnpay-request?orderId=" + orderId;
            }
        } catch (Exception e) {
            return "redirect:/checkout/payment?orderId=" + orderId + "&error=" + e.getMessage();
        }

        return "redirect:/checkout/payment?orderId=" + orderId;
    }

    // Step 4: Confirm COD payment
    @GetMapping("/confirm")
    public String confirmCOD(@RequestParam Long orderId, Model model) {
        var donHang = checkoutService.getDonHangById(orderId);
        if (donHang == null) {
            return "redirect:/?error=Đơn hàng không tồn tại";
        }

        model.addAttribute("donHang", donHang);
        return "checkout/confirm";
    }

    @PostMapping("/confirm")
    public String confirmCODSubmit(
            @RequestParam Long orderId,
            HttpSession session) {

        try {
            checkoutService.confirmCOD(orderId);
            checkoutService.clearCart(session.getId());
            checkoutService.setOrderPendingExpire(orderId);

            return "redirect:/checkout/success?orderId=" + orderId;
        } catch (Exception e) {
            return "redirect:/checkout/confirm?orderId=" + orderId + "&error=" + e.getMessage();
        }
    }

    // Final: Success page
    @GetMapping("/success")
    public String successPage(@RequestParam Long orderId, Model model) {
        var donHang = checkoutService.getDonHangById(orderId);
        if (donHang == null) {
            return "redirect:/?error=Đơn hàng không tồn tại";
        }

        model.addAttribute("donHang", donHang);
        model.addAttribute("maDonHang", donHang.getMaDonHang());
        model.addAttribute("soTien", donHang.getTongSauShip());

        return "checkout/success";
    }
}
