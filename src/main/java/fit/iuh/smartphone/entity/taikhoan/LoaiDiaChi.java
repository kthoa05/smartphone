package fit.iuh.smartphone.entity.taikhoan;

/** dia_chi_giao_hang.loai_dia_chi. */
public enum LoaiDiaChi {
    NHA_RIENG("Nhà riêng", "home"),
    VAN_PHONG("Văn phòng", "domain"),
    KHAC("Khác", "push_pin");

    private final String nhan;
    private final String icon;

    LoaiDiaChi(String nhan, String icon) {
        this.nhan = nhan;
        this.icon = icon;
    }

    public String getNhan() {
        return nhan;
    }

    public String getIcon() {
        return icon;
    }
}
