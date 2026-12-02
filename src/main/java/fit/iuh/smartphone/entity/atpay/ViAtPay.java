package fit.iuh.smartphone.entity.atpay;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Ví AT Pay (bảng vi_at_pay): số dư hoàn tiền trả hàng, không rút ra được, chỉ trừ vào đơn sau. */
@Entity
@Table(name = "vi_at_pay")
@Getter
@Setter
@NoArgsConstructor
public class ViAtPay {

    /** = khach_hang.tai_khoan_id. */
    @Id
    @Column(name = "khach_hang_id")
    private Long khachHangId;

    @Column(name = "so_du", nullable = false, precision = 15, scale = 0)
    private BigDecimal soDu = BigDecimal.ZERO;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime ngayCapNhat;
}
