package fit.iuh.smartphone.event.hethong;

import java.util.ArrayList;
import java.util.List;

/**
 * Danh sach tep upload da ghi xuong dia trong 1 transaction. Phat ra TRUOC khi ghi tep roi bo sung dan;
 * transaction rollback -> TepUploadListener xoa cac tep nay de khong de lai rac.
 */
public record TepDaLuuEvent(List<String> urls) {

    public TepDaLuuEvent() {
        this(new ArrayList<>());
    }
}
