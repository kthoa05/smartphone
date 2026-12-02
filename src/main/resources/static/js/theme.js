/*
 * Chuyển chế độ sáng / tối. Lựa chọn lưu ở localStorage "atm-theme" (light | dark);
 * chưa chọn thì theo cài đặt của máy. Class "dark" đã được gắn sớm trong <head> (tránh chớp sáng),
 * file này chỉ gắn sự kiện cho nút [data-theme-toggle] và đổi icon.
 */
(function () {
    var KHOA = 'atm-theme';

    function dangToi() {
        return document.documentElement.classList.contains('dark');
    }

    function capNhatNut() {
        document.querySelectorAll('[data-theme-toggle]').forEach(function (btn) {
            var icon = btn.querySelector('.material-symbols-outlined');
            if (icon) {
                icon.textContent = dangToi() ? 'light_mode' : 'dark_mode';
            }
            var nhan = dangToi() ? 'Chuyển sang giao diện sáng' : 'Chuyển sang giao diện tối';
            btn.setAttribute('aria-label', nhan);
            btn.setAttribute('title', nhan);
            btn.setAttribute('aria-pressed', dangToi() ? 'true' : 'false');
        });
    }

    function datCheDo(toi) {
        document.documentElement.classList.toggle('dark', toi);
        try {
            localStorage.setItem(KHOA, toi ? 'dark' : 'light');
        } catch (e) { /* trình duyệt chặn localStorage: vẫn đổi được trong trang hiện tại */ }
        capNhatNut();
        // Biểu đồ (Chart.js) đọc màu lúc vẽ -> trang admin tải lại để vẽ đúng màu
        if (window.Chart && document.querySelector('canvas')) {
            location.reload();
        }
    }

    document.addEventListener('DOMContentLoaded', function () {
        capNhatNut();
        document.querySelectorAll('[data-theme-toggle]').forEach(function (btn) {
            btn.addEventListener('click', function () {
                datCheDo(!dangToi());
            });
        });
    });

    // Chưa tự chọn -> đi theo máy khi người dùng đổi chế độ của hệ điều hành
    if (window.matchMedia) {
        window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', function (e) {
            var daChon = null;
            try { daChon = localStorage.getItem(KHOA); } catch (err) { /* bỏ qua */ }
            if (!daChon) {
                document.documentElement.classList.toggle('dark', e.matches);
                capNhatNut();
            }
        });
    }
})();
