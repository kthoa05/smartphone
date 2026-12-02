/*
 * Chuyen che do sang / toi. Lua chon luu o localStorage "atm-theme" (light | dark);
 * chua chon thi theo cai dat cua may. Class "dark" da duoc gan som trong <head> (tranh chop sang),
 * file nay chi gan su kien cho nut [data-theme-toggle] va doi icon.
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
        } catch (e) { /* trinh duyet chan localStorage: van doi duoc trong trang hien tai */ }
        capNhatNut();
        // Bieu do (Chart.js) doc mau luc ve -> trang admin tai lai de ve dung mau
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

    // Chua tu chon -> di theo may khi nguoi dung doi che do cua he dieu hanh
    if (window.matchMedia) {
        window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', function (e) {
            var daChon = null;
            try { daChon = localStorage.getItem(KHOA); } catch (err) { /* bo qua */ }
            if (!daChon) {
                document.documentElement.classList.toggle('dark', e.matches);
                capNhatNut();
            }
        });
    }
})();
