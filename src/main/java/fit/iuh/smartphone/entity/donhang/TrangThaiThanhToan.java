package fit.iuh.smartphone.entity.donhang;

/** Trạng thái thanh toán của ĐƠN HÀNG (don_hang.trang_thai_thanh_toan). */
public enum TrangThaiThanhToan {
    CHUA_THANH_TOAN("Chưa thanh toán"),
    DA_THANH_TOAN("Đã thanh toán"),
    DA_HOAN_TIEN("Đã hoàn tiền"),
    HOAN_MOT_PHAN("Hoàn một phần");

    private final String nhan;

    TrangThaiThanhToan(String nhan) {
        this.nhan = nhan;
    }

    public String getNhan() {
        return nhan;
    }
}
