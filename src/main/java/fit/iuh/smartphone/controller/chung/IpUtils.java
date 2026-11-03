package fit.iuh.smartphone.controller.chung;

import jakarta.servlet.http.HttpServletRequest;

/** Lay IP client (uu tien X-Forwarded-For khi chay sau proxy), chuan hoa IPv6 localhost. */
public final class IpUtils {

    private IpUtils() {
    }

    public static String ipKhach(HttpServletRequest request) {
        var forwarded = request.getHeader("X-Forwarded-For");
        var ip = forwarded != null && !forwarded.isBlank() ? forwarded.split(",")[0].trim() : request.getRemoteAddr();
        return "0:0:0:0:0:0:0:1".equals(ip) ? "127.0.0.1" : ip;
    }
}
