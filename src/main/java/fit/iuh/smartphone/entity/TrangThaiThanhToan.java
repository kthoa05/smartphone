package fit.iuh.smartphone.entity;

public enum TrangThaiThanhToan {
    CHO_THANH_TOAN("Chờ thanh toán"),
    DANG_XU_LY("Đang xử lý"),
    DA_THANH_TOAN("Đã thanh toán"),
    THAT_BAI("Thất bại"),
    DA_HUY("Đã hủy");

    private final String description;

    TrangThaiThanhToan(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
