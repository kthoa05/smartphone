package fit.iuh.smartphone.event.hethong;

import java.util.ArrayList;
import java.util.List;

/**
 * Danh sách tệp upload đã ghi xuống đĩa trong 1 transaction. Phát ra TRƯỚC khi ghi tệp rồi bổ sung dần;
 * transaction rollback -> TepUploadListener xóa các tệp này để không để lại rác.
 */
public record TepDaLuuEvent(List<String> urls) {

    public TepDaLuuEvent() {
        this(new ArrayList<>());
    }
}
