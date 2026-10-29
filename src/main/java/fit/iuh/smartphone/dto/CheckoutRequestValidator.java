package fit.iuh.smartphone.dto;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.apache.logging.log4j.util.Strings;

public class CheckoutRequestValidator implements ConstraintValidator<ValidCheckoutRequest, CreateCheckoutRequest> {

    @Override
    public boolean isValid(CreateCheckoutRequest value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }

        var valid = true;

        // Validate address if GIAO_TAI_NOI
        if ("GIAO_TAI_NOI".equals(value.getHinhThucNhan())) {
            if (Strings.isEmpty(value.getTinhThanh())) {
                addConstraintViolation(context, "tinhThanh", "Tỉnh/thành không được để trống");
                valid = false;
            }
            if (Strings.isEmpty(value.getQuanHuyen())) {
                addConstraintViolation(context, "quanHuyen", "Quận/huyện không được để trống");
                valid = false;
            }
            if (Strings.isEmpty(value.getPhuongXa())) {
                addConstraintViolation(context, "phuongXa", "Phường/xã không được để trống");
                valid = false;
            }
            if (Strings.isEmpty(value.getDiaChiChiTiet())) {
                addConstraintViolation(context, "diaChiChiTiet", "Địa chỉ chi tiết không được để trống");
                valid = false;
            }
        }

        // Validate store if NHAN_TAI_CHUA_HANG
        if ("NHAN_TAI_CHUA_HANG".equals(value.getHinhThucNhan())) {
            if (value.getCuaHangId() == null || value.getCuaHangId() <= 0) {
                addConstraintViolation(context, "cuaHangId", "Vui lòng chọn cửa hàng");
                valid = false;
            }
        }

        return valid;
    }

    private void addConstraintViolation(ConstraintValidatorContext context, String property, String message) {
        context.buildConstraintViolationWithTemplate(message)
                .addPropertyNode(property)
                .addConstraintViolation();
    }
}
