package fit.iuh.smartphone.event;

import org.springframework.context.ApplicationEvent;

public class CheckoutCreatedEvent extends ApplicationEvent {
    private final Long donHangId;

    public CheckoutCreatedEvent(Long donHangId) {
        super(new Object());
        this.donHangId = donHangId;
    }

    public Long getDonHangId() {
        return donHangId;
    }
}
