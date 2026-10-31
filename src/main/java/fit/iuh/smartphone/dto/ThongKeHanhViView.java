package fit.iuh.smartphone.dto;

import java.util.List;

/** Trang hanh vi khach cua admin, tinh tren MongoDB user_event trong SO_NGAY gan nhat. */
public record ThongKeHanhViView(
        int soNgay,
        long soPhienXem,      // so phien co xem san pham
        long soPhienThemGio,
        long soPhienMua,
        List<MucXep> xemNhieu,
        List<MucXep> tuKhoa
) {
    public record MucXep(String ten, long soLan) {
    }

    public int tyLeThemGio() {
        return soPhienXem == 0 ? 0 : Math.round(soPhienThemGio * 100f / soPhienXem);
    }

    public int tyLeMua() {
        return soPhienXem == 0 ? 0 : Math.round(soPhienMua * 100f / soPhienXem);
    }
}
