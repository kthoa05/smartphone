package fit.iuh.smartphone.event.danhgia;

import fit.iuh.smartphone.entity.danhgia.DanhGiaMoRong;
import java.util.ArrayList;
import java.util.List;

/**
 * Phát ra TRONG transaction gửi đánh giá, TRƯỚC khi ghi tệp, rồi bổ sung dần:
 * commit -> ghi moRongs vào Mongo ; rollback -> xóa các tệp đã ghi (urlDaLuu) để không để lại rác.
 */
public record DanhGiaDaGuiEvent(List<DanhGiaMoRong> moRongs, List<String> urlDaLuu) {

    public DanhGiaDaGuiEvent() {
        this(new ArrayList<>(), new ArrayList<>());
    }
}
