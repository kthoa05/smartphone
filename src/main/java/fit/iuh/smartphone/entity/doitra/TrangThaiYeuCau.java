package fit.iuh.smartphone.entity.doitra;

/** yeu_cau_doi_tra.trang_thai. CHO_DUYET -> DA_DUYET (-> da nhan lai hang) -> HOAN_TAT, hoac TU_CHOI. */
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
