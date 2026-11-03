package fit.iuh.smartphone.entity.donhang;

/** Trang thai don hang (don_hang.trang_thai). Thu tu: CHO_XAC_NHAN -> DA_XAC_NHAN -> DANG_VAN_CHUYEN -> DA_GIAO. */
public enum TrangThaiDonHang {
    CHO_XAC_NHAN("Chờ xác nhận"),
    DA_XAC_NHAN("Đã xác nhận"),
    DANG_VAN_CHUYEN("Đang vận chuyển"),
    DA_GIAO("Đã giao"),
    DA_HUY("Đã hủy");

    private final String nhan;

    TrangThaiDonHang(String nhan) {
        this.nhan = nhan;
    }

    public String getNhan() {
        return nhan;
    }
}
