package fit.iuh.smartphone.entity.atpay;

/** giao_dich_at_pay.loai. Số tiền luôn dương; chiều tiền (vào / ra) do loại quyết định. */
public enum LoaiGiaoDichAtPay {
    CONG_TU_TRA_HANG("Cộng từ trả hàng", true),
    TRU_VAO_DON_HANG("Trừ vào đơn hàng", false),
    HOAN_TU_HUY_DON("Hoàn từ hủy đơn", true);

    private final String nhan;
    private final boolean tienVao;

    LoaiGiaoDichAtPay(String nhan, boolean tienVao) {
        this.nhan = nhan;
        this.tienVao = tienVao;
    }

    public String getNhan() {
        return nhan;
    }

    public boolean isTienVao() {
        return tienVao;
    }
}
