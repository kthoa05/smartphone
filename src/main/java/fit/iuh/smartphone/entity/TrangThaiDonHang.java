package fit.iuh.smartphone.entity;

public enum TrangThaiDonHang {
    CHO_XAC_NHAN("Chờ xác nhận"),
    DANG_CHUAN_BI("Đang chuẩn bị"),
    DANG_GIAO("Đang giao"),
    DA_GIAO("Đã giao"),
    DA_HUY("Đã hủy");

    private final String description;

    TrangThaiDonHang(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
