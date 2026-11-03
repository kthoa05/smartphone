package fit.iuh.smartphone.event.danhgia;

import fit.iuh.smartphone.entity.danhgia.DanhGiaMoRong;
import java.util.ArrayList;
import java.util.List;

/**
 * Phat ra TRONG transaction gui danh gia, TRUOC khi ghi tep, roi bo sung dan:
 * commit -> ghi moRongs vao Mongo ; rollback -> xoa cac tep da ghi (urlDaLuu) de khong de lai rac.
 */
public record DanhGiaDaGuiEvent(List<DanhGiaMoRong> moRongs, List<String> urlDaLuu) {

    public DanhGiaDaGuiEvent() {
        this(new ArrayList<>(), new ArrayList<>());
    }
}
