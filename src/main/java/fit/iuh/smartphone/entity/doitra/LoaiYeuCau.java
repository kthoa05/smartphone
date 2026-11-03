package fit.iuh.smartphone.entity.doitra;

/** yeu_cau_doi_tra.loai: doi hang / tra hang hoan tien. */
public enum LoaiYeuCau {
    DOI("Đổi hàng"),
    TRA("Trả hàng & hoàn tiền");

    private final String nhan;

    LoaiYeuCau(String nhan) {
        this.nhan = nhan;
    }

    public String getNhan() {
        return nhan;
    }
}
