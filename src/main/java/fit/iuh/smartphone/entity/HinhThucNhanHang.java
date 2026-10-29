package fit.iuh.smartphone.entity;

public enum HinhThucNhanHang {
    GIAO_TAI_NOI("Giao tận nơi"),
    NHAN_TAI_CHUA_HANG("Nhận tại cửa hàng");

    private final String description;

    HinhThucNhanHang(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
