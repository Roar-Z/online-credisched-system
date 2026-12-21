/* 全局操作反馈：
   1) 将页面顶部 .alert 提示条转为顶部居中的轻量提示消息（自动消失），
      表单内的校验提示（位于 form 中或带 data-inline 属性）保持原位；
   2) 提交操作后重定向回原页面时，恢复刷新前的滚动位置（仅当页面带操作结果提示时）。 */
(function () {
    var SCROLL_KEY = 'wbFlashScroll';
    var pendingScrollY = 0;

    function saveScroll() {
        try {
            sessionStorage.setItem(SCROLL_KEY, JSON.stringify({
                path: location.pathname,
                y: window.pageYOffset || document.documentElement.scrollTop || 0
            }));
        } catch (e) { /* 隐私模式等不可用时忽略 */ }
    }
    window.addEventListener('pagehide', saveScroll);

    function takeScroll() {
        try {
            var raw = sessionStorage.getItem(SCROLL_KEY);
            if (!raw) { return 0; }
            sessionStorage.removeItem(SCROLL_KEY);
            var data = JSON.parse(raw);
            if (!data || data.path !== location.pathname) { return 0; }
            return typeof data.y === 'number' && data.y > 0 ? data.y : 0;
        } catch (e) {
            return 0;
        }
    }

    function restoreScroll(y) {
        pendingScrollY = y;
        window.scrollTo(0, y);
        requestAnimationFrame(function () { window.scrollTo(0, y); });
        setTimeout(function () { window.scrollTo(0, y); }, 80);
    }

    function init() {
        var savedY = takeScroll();
        var nodes = document.querySelectorAll('.alert.alert-ok, .alert.alert-err');
        if (!nodes.length) { return; }

        var wrap = null;
        function ensureWrap() {
            if (wrap) { return wrap; }
            wrap = document.createElement('div');
            wrap.className = 'ui-toast-wrap';
            wrap.setAttribute('role', 'status');
            wrap.setAttribute('aria-live', 'polite');
            document.body.appendChild(wrap);
            return wrap;
        }
        Array.prototype.slice.call(nodes).forEach(function (el) {
            if (el.closest && (el.closest('form') || el.hasAttribute('data-inline'))) { return; }
            var ok = el.classList.contains('alert-ok');
            var text = (el.textContent || '').replace(/\s+/g, ' ').trim();
            if (!text) { el.parentNode.removeChild(el); return; }
            el.parentNode.removeChild(el);

            var box = document.createElement('div');
            box.className = 'ui-toast ' + (ok ? 'ui-toast-ok' : 'ui-toast-err');
            var ico = document.createElement('span');
            ico.className = 'ui-toast-ico';
            ico.textContent = ok ? '✓' : '!';
            var msg = document.createElement('span');
            msg.className = 'ui-toast-msg';
            msg.textContent = text;
            box.appendChild(ico);
            box.appendChild(msg);
            ensureWrap().appendChild(box);

            var life = ok ? 3000 : 4500;
            setTimeout(function () {
                box.classList.add('is-leave');
                setTimeout(function () {
                    if (box.parentNode) { box.parentNode.removeChild(box); }
                    if (wrap && !wrap.children.length) {
                        wrap.parentNode.removeChild(wrap);
                        wrap = null;
                    }
                }, 220);
            }, life);
        });

        // 提示条移除后再恢复滚动，避免布局高度变化导致位置偏移
        if (savedY) { restoreScroll(savedY); }
    }
    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', init);
    } else {
        init();
    }
    // 页面资源加载完成后再次校准（滚动位置可能在 load 阶段被浏览器重置）
    window.addEventListener('load', function () {
        if (pendingScrollY > 0) { window.scrollTo(0, pendingScrollY); }
    });
})();
