package fit.iuh.smartphone.entity.donhang;

/** don_hang.phuong_thuc_thanh_toan. */
public enum PhuongThucThanhToan {
    COD("Thanh toán khi nhận hàng (COD)"),
    VNPAY("VNPay");

    private final String nhan;

    PhuongThucThanhToan(String nhan) {
        this.nhan = nhan;
    }

    public String getNhan() {
        return nhan;
    }
}
