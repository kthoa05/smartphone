package fit.iuh.smartphone.entity;

public enum HinhThucThanhToan {
    COD("Tiền mặt khi nhận"),
    VNPAY("VNPay");

    private final String description;

    HinhThucThanhToan(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
