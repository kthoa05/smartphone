package fit.iuh.smartphone.entity.doitra;

/** yeu_cau_doi_tra.trang_thai. CHO_DUYET -> DA_DUYET (-> đã nhận lại hàng) -> HOAN_TAT, hoặc TU_CHOI. */
public enum TrangThaiYeuCau {
    CHO_DUYET("Chờ xét duyệt"),
    DA_DUYET("Đã duyệt"),
    TU_CHOI("Bị từ chối"),
    HOAN_TAT("Hoàn tất");

    private final String nhan;

    TrangThaiYeuCau(String nhan) {
        this.nhan = nhan;
    }

    public String getNhan() {
        return nhan;
    }
}
