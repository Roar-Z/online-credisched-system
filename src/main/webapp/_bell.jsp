<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ page import="com.course.dao.NoticeDao" %>
<%@ page import="com.course.entity.User" %>
<%--
  顶部通知图标按钮（铃铛 + 未读角标 + 下拉通知面板）：
  仅学生与教师显示，管理员端不展示已读未读，也不显示该按钮。
  面板数据由 /notices/bell 分页接口提供（每页 5 条），支持分页、单条删除与一键清空已读；
  删除 / 清空均写库，消息中心同步不再展示对应通知。
  由 _topbar.jsp（学生）与各教师端 .admin-top-right 动态引入。
--%>
<%
    User __bu = (User) session.getAttribute("loginUser");
    if (__bu != null && !__bu.isAdmin()) {
        NoticeDao __nd = new NoticeDao();
        int __unread = __nd.countUnread(__bu);
        pageContext.setAttribute("__unread", __unread);
        pageContext.setAttribute("__teacher", "1".equals(__bu.getRole()));
        pageContext.setAttribute("__ctx", request.getContextPath());
%>
<div class="nb-wrap" id="nbWrap">
    <button type="button" class="nb-btn" id="nbTrigger" aria-label="通知"
            aria-haspopup="true" aria-expanded="false" title="通知">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7"
             stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
            <path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9"/>
            <path d="M13.7 21a2 2 0 0 1-3.4 0"/>
        </svg>
        <c:if test="${__unread gt 0}">
            <span class="nb-badge">${__unread > 99 ? '99+' : __unread}</span>
        </c:if>
    </button>
    <div class="nb-panel" id="nbPanel" hidden>
        <div class="nb-head">
            <span class="nb-head-title">通知</span>
            <div class="nb-head-actions">
                <button type="button" class="nb-link" id="nbReadAll" hidden>全部已读</button>
                <button type="button" class="nb-link is-muted" id="nbClearRead" hidden>清空已读</button>
            </div>
        </div>
        <div class="nb-list" id="nbList">
            <div class="nb-loading">加载中…</div>
        </div>
        <div class="nb-pager" id="nbPager" hidden>
            <span class="nb-pager-total" id="nbPagerTotal"></span>
            <div class="nb-pager-nav" id="nbPagerNav"></div>
        </div>
        <div class="nb-foot">
            <a class="nb-foot-link" href="${__ctx}/messages">查看全部消息</a>
            <c:if test="${__teacher}">
                <a class="nb-foot-link is-accent" href="${__ctx}/messages?send=1">发通知</a>
            </c:if>
        </div>
    </div>
</div>
<!-- 通知详情弹窗：点铃铛里的通知就地查看全文，不跳转 -->
<div class="nb-detail-mask" id="nbDetailMask" hidden>
    <div class="nb-detail-box" role="dialog" aria-modal="true" aria-labelledby="nbDetailTitle">
        <div class="nb-detail-head">
            <h3 class="nb-detail-title" id="nbDetailTitle"></h3>
            <button type="button" class="nb-detail-x" id="nbDetailX" aria-label="关闭">&times;</button>
        </div>
        <div class="nb-detail-meta" id="nbDetailMeta"></div>
        <div class="nb-detail-body" id="nbDetailBody"></div>
        <div class="nb-detail-foot">
            <a class="nb-detail-all" href="${__ctx}/messages">查看全部消息</a>
            <button type="button" class="btn btn-primary btn-mini" id="nbDetailOk">知道了</button>
        </div>
    </div>
</div>
<!-- 删除 / 清空已读确认弹窗 -->
<div class="confirm-mask nb-confirm-mask" id="nbConfirmMask" hidden>
    <div class="confirm-box" role="alertdialog" aria-modal="true" aria-labelledby="nbConfirmTitle">
        <h3 class="confirm-title" id="nbConfirmTitle">删除通知</h3>
        <p class="confirm-text" id="nbConfirmText"></p>
        <div class="confirm-actions">
            <button type="button" class="btn btn-ghost btn-mini" id="nbConfirmCancel">取消</button>
            <button type="button" class="btn btn-danger btn-mini" id="nbConfirmOk">确认删除</button>
        </div>
    </div>
</div>
<script>
(function () {
    var wrap = document.getElementById('nbWrap');
    if (!wrap) { return; }
    var btn = document.getElementById('nbTrigger');
    var panel = document.getElementById('nbPanel');
    var ctx = '${__ctx}';
    var listEl = document.getElementById('nbList');
    var pagerEl = document.getElementById('nbPager');
    var pagerTotal = document.getElementById('nbPagerTotal');
    var pagerNav = document.getElementById('nbPagerNav');
    var readAllBtn = document.getElementById('nbReadAll');
    var clearReadBtn = document.getElementById('nbClearRead');
    var detailMask = document.getElementById('nbDetailMask');
    var dTitle = document.getElementById('nbDetailTitle');
    var dMeta = document.getElementById('nbDetailMeta');
    var dBody = document.getElementById('nbDetailBody');
    var confirmMask = document.getElementById('nbConfirmMask');
    var confirmTitle = document.getElementById('nbConfirmTitle');
    var confirmText = document.getElementById('nbConfirmText');
    var confirmOk = document.getElementById('nbConfirmOk');
    var confirmCancel = document.getElementById('nbConfirmCancel');

    var state = null;       // 分页接口返回的面板状态
    var currentPage = 1;
    var loading = false;
    var acting = false;
    var confirmFn = null;

    function toast(msg, isErr) {
        if (!msg) { return; }
        var old = document.querySelector('.nb-toast');
        if (old && old.parentNode) { old.parentNode.removeChild(old); }
        var box = document.createElement('div');
        box.className = 'nb-toast' + (isErr ? ' is-err' : '');
        box.setAttribute('role', 'status');
        box.textContent = msg;
        document.body.appendChild(box);
        setTimeout(function () {
            if (box.parentNode) { box.parentNode.removeChild(box); }
        }, isErr ? 3200 : 2400);
    }

    function fetchJson(url, opts) {
        opts = opts || {};
        opts.credentials = 'same-origin';
        return fetch(url, opts).then(function (r) { return r.json(); });
    }

    function setOpen(open) {
        panel.hidden = !open;
        btn.setAttribute('aria-expanded', open ? 'true' : 'false');
        if (open && !state && !loading) { load(1, true); }
    }

    // ---------- 加载与渲染 ----------
    function load(page) {
        if (loading) { return; }
        loading = true;
        if (!state) { showLoading(); }
        fetchJson(ctx + '/notices/bell?page=' + page).then(function (data) {
            loading = false;
            if (!data || data.code !== 200 || !data.data) {
                var m = (data && data.msg) ? data.msg : '通知加载失败，请稍后重试';
                if (!state) { showError(m); } else { toast(m, true); }
                if (data && data.code === 401) {
                    setTimeout(function () { window.location.href = ctx + '/login.jsp'; }, 1200);
                }
                return;
            }
            applyState(data, false);
        }).catch(function () {
            loading = false;
            if (!state) { showError('通知加载失败'); } else { toast('通知加载失败，请稍后重试', true); }
        });
    }

    function showLoading() {
        listEl.innerHTML = '';
        pagerEl.hidden = true;
        var d = document.createElement('div');
        d.className = 'nb-loading';
        d.textContent = '加载中…';
        listEl.appendChild(d);
    }

    function showError(msg) {
        listEl.innerHTML = '';
        pagerEl.hidden = true;
        var d = document.createElement('button');
        d.type = 'button';
        d.className = 'nb-empty nb-retry';
        d.textContent = msg + '，点击重试';
        d.addEventListener('click', function () { load(currentPage, true); });
        listEl.appendChild(d);
    }

    function applyState(data, keepScroll) {
        state = data.data || {};
        currentPage = state.page || 1;
        render(keepScroll);
        if (state.removedIds && state.removedIds.length) { syncPage(state.removedIds); }
        if (data.msg) { toast(data.msg, false); }
    }

    function render(keepScroll) {
        if (!state) { return; }
        var prevScroll = listEl.scrollTop;
        renderBadge();
        renderActions();
        renderList();
        renderPager();
        syncPageUnread();
        listEl.scrollTop = keepScroll ? prevScroll : 0;
    }

    function renderBadge() {
        var badge = btn.querySelector('.nb-badge');
        var n = state ? state.unread : 0;
        if (n > 0) {
            if (!badge) {
                badge = document.createElement('span');
                badge.className = 'nb-badge';
                btn.appendChild(badge);
            }
            badge.textContent = n > 99 ? '99+' : String(n);
        } else if (badge && badge.parentNode) {
            badge.parentNode.removeChild(badge);
        }
    }

    function renderActions() {
        readAllBtn.hidden = !(state.unread > 0);
        clearReadBtn.hidden = !(state.readCount > 0);
        clearReadBtn.title = state.readCount > 0 ? '清空全部已读通知（' + state.readCount + ' 条）' : '清空已读通知';
    }

    function renderList() {
        listEl.innerHTML = '';
        if (!state.items || !state.items.length) {
            var empty = document.createElement('div');
            empty.className = 'nb-empty';
            empty.textContent = '暂无通知';
            listEl.appendChild(empty);
            return;
        }
        state.items.forEach(function (n) {
            listEl.appendChild(createItem(n));
        });
    }

    function canRead(n) {
        return !n.own && !n.read && !n.expired && !n.recalled;
    }

    function metaText(n) {
        var parts = [];
        if (n.recalled) { parts.push('已撤回'); }
        else if (n.expired) { parts.push('已过期'); }
        if (n.pinned) { parts.push('置顶'); }
        if (n.own) { parts.push('我发布 · 面向 ' + (n.audienceLabel || '全体学生')); }
        if (n.publisher) { parts.push(n.publisher); }
        if (n.time) { parts.push(n.time); }
        return parts.join(' · ');
    }

    function createItem(n) {
        var el = document.createElement('div');
        var cls = 'nb-item';
        if (canRead(n)) { cls += ' is-unread'; }
        if (n.expired) { cls += ' is-expired'; }
        if (n.recalled) { cls += ' is-recalled'; }
        el.className = cls;
        el.setAttribute('role', 'button');
        el.setAttribute('tabindex', '0');
        el.setAttribute('data-id', String(n.id));

        var dot = document.createElement('span');
        dot.className = 'nb-item-dot';
        dot.setAttribute('aria-hidden', 'true');

        var main = document.createElement('span');
        main.className = 'nb-item-main';
        var title = document.createElement('span');
        title.className = 'nb-item-title';
        title.textContent = n.title || '';
        var meta = document.createElement('span');
        meta.className = 'nb-item-meta';
        meta.textContent = metaText(n);
        main.appendChild(title);
        main.appendChild(meta);

        var del = document.createElement('button');
        del.type = 'button';
        del.className = 'nb-item-del';
        del.title = '删除通知';
        del.setAttribute('aria-label', '删除通知');
        del.innerHTML = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" '
            + 'stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">'
            + '<path d="M3 6h18"/><path d="M8 6V4h8v2"/><path d="M19 6l-1 14H6L5 6"/>'
            + '<path d="M10 11v6M14 11v6"/></svg>';
        del.addEventListener('click', function (e) {
            e.stopPropagation();
            askDelete(n);
        });

        el.appendChild(dot);
        el.appendChild(main);
        el.appendChild(del);
        el.addEventListener('click', function () {
            openDetail(n);
            if (canRead(n)) { markRead(n); }
        });
        el.addEventListener('keydown', function (e) {
            if (e.key === 'Enter' || e.key === ' ') {
                e.preventDefault();
                el.click();
            }
        });
        return el;
    }

    function renderPager() {
        if (!state || state.total <= 0) {
            pagerEl.hidden = true;
            pagerNav.innerHTML = '';
            return;
        }
        pagerEl.hidden = false;
        pagerTotal.textContent = '共 ' + state.total + ' 条';
        pagerNav.innerHTML = '';
        pagerNav.appendChild(pageArrow('‹', '上一页', state.page - 1, state.page <= 1));
        var totalPages = state.totalPages;
        var start = 1;
        var end = totalPages;
        if (totalPages > 5) {
            start = Math.max(1, state.page - 2);
            end = Math.min(totalPages, start + 4);
            if (end - start < 4) { start = Math.max(1, end - 4); }
        }
        for (var p = start; p <= end; p++) {
            pagerNav.appendChild(pageNumber(p));
        }
        pagerNav.appendChild(pageArrow('›', '下一页', state.page + 1, state.page >= totalPages));
    }

    function pageArrow(text, label, target, disabled) {
        var b = document.createElement('button');
        b.type = 'button';
        b.className = 'nb-page-btn nb-page-arrow';
        b.textContent = text;
        b.setAttribute('aria-label', label);
        b.title = label;
        b.disabled = !!disabled;
        if (!disabled) {
            b.addEventListener('click', function () {
                if (target !== state.page) { load(target, true); }
            });
        }
        return b;
    }

    function pageNumber(p) {
        var b = document.createElement('button');
        b.type = 'button';
        b.className = 'nb-page-btn' + (p === state.page ? ' is-active' : '');
        b.textContent = String(p);
        b.setAttribute('aria-label', '第 ' + p + ' 页');
        if (p === state.page) {
            b.setAttribute('aria-current', 'page');
        } else {
            b.addEventListener('click', function () { load(p, true); });
        }
        return b;
    }

    // ---------- 已读标记 ----------
    function markRead(n) {
        if (!canRead(n) || n._busy) { return; }
        n._busy = true;
        fetchJson(ctx + '/notices/read?id=' + n.id + '&ajax=1&back=messages').then(function (res) {
            n._busy = false;
            if (!res || res.code !== 200) {
                throw new Error((res && res.msg) || '标记已读失败，请稍后重试');
            }
            n.read = true;
            if (state) {
                state.unread = Math.max(0, state.unread - 1);
                state.readCount = state.readCount + 1;
                render(true);
            }
        }).catch(function (err) {
            n._busy = false;
            toast((err && err.message) ? err.message : '标记已读失败，请稍后重试', true);
        });
    }

    readAllBtn.addEventListener('click', function () {
        if (acting) { return; }
        acting = true;
        fetchJson(ctx + '/notices/read?all=1&ajax=1&back=messages').then(function (res) {
            acting = false;
            if (!res || res.code !== 200) {
                throw new Error((res && res.msg) || '操作失败，请稍后重试');
            }
            load(currentPage, true);
            toast('已全部标为已读', false);
        }).catch(function (err) {
            acting = false;
            toast((err && err.message) ? err.message : '操作失败，请稍后重试', true);
        });
    });

    // ---------- 删除 / 清空已读 ----------
    function askDelete(n) {
        if (acting) { return; }
        if (n.own) {
            askConfirm('删除通知',
                '确认删除通知《' + (n.title || '') + '》？删除后学生将无法再查看，且不可恢复。',
                '确认删除', function () { postAction('delete', { id: n.id, page: currentPage }); });
        } else {
            askConfirm('删除通知',
                '确认删除通知《' + (n.title || '') + '》？删除后该通知将从你的通知中心和通知公告页移除（不影响其他账号），且不可恢复。',
                '确认删除', function () { postAction('delete', { id: n.id, page: currentPage }); });
        }
    }

    clearReadBtn.addEventListener('click', function () {
        if (!state || state.readCount <= 0 || acting) { return; }
        var cnt = state.readCount;
        askConfirm('清空已读通知',
            '确认清空全部已读通知（' + cnt + ' 条）？清空后这些通知将从你的通知中心和通知公告页移除，且不可恢复。',
            '确认清空', function () { postAction('clearRead', { page: 1 }); });
    });

    function postAction(action, params) {
        if (acting) { return; }
        acting = true;
        var body = 'action=' + encodeURIComponent(action);
        Object.keys(params || {}).forEach(function (k) {
            body += '&' + encodeURIComponent(k) + '=' + encodeURIComponent(params[k]);
        });
        fetchJson(ctx + '/notices/bell', {
            method: 'POST',
            headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
            body: body
        }).then(function (data) {
            acting = false;
            if (!data || data.code !== 200) {
                throw new Error((data && data.msg) || '操作失败，请稍后重试');
            }
            applyState(data, false);
        }).catch(function (err) {
            acting = false;
            toast((err && err.message) ? err.message : '操作失败，请稍后重试', true);
        });
    }

    // ---------- 同步页面上的通知卡片（消息中心 / 通知公告） ----------
    function syncPageUnread() {
        if (!state) { return; }
        var nodes = document.querySelectorAll('[data-notice-unread]');
        Array.prototype.forEach.call(nodes, function (el) {
            el.textContent = String(state.unread);
        });
    }

    function syncPage(removedIds) {
        if (!removedIds || !removedIds.length) { return; }
        var changed = false;
        removedIds.forEach(function (id) {
            var nodes = document.querySelectorAll('.notice-item[data-notice-id="' + id + '"]');
            Array.prototype.forEach.call(nodes, function (el) {
                var card = el.closest ? el.closest('.card') : null;
                if (el.parentNode) {
                    el.parentNode.removeChild(el);
                    changed = true;
                }
                if (card) { updateCardEmpty(card); }
            });
        });
        if (!changed) { return; }
        var sections = document.querySelectorAll('[data-notice-section]');
        Array.prototype.forEach.call(sections, function (card) {
            var cnt = card.querySelectorAll('.notice-item[data-notice-id]').length;
            var countEl = card.querySelector('.card-count');
            if (countEl) { countEl.textContent = cnt + ' 条'; }
            updateCardEmpty(card);
            if (cnt === 0) { hideSectionTools(card.getAttribute('data-notice-section')); }
        });
        var totalEl = document.querySelector('[data-notice-total]');
        if (totalEl) {
            totalEl.textContent = String(document.querySelectorAll('.notice-item[data-notice-id]').length);
        }
    }

    function updateCardEmpty(card) {
        if (card.querySelector('.notice-item[data-notice-id]')) { return; }
        if (card.querySelector('.notice-empty')) { return; }
        var empty = document.createElement('div');
        empty.className = 'notice-empty';
        empty.textContent = card.getAttribute('data-empty-text') || '暂无通知';
        card.appendChild(empty);
    }

    function hideSectionTools(section) {
        var ids = [];
        if (section === 'received') {
            ids = ['receivedDeletePicked', 'deleteAllRead', 'receivedPickAllLabel'];
        } else if (section === 'own') {
            ids = ['ownDeletePicked', 'ownPickAllLabel'];
        }
        ids.forEach(function (id) {
            var el = document.getElementById(id);
            if (el) {
                el.hidden = true;
                el.style.display = 'none';
            }
        });
    }

    // ---------- 详情弹窗 ----------
    function openDetail(n) {
        dTitle.textContent = n.title || '';
        dMeta.textContent = metaText(n);
        dBody.textContent = n.content || '';
        detailMask.hidden = false;
    }
    function closeDetail() { detailMask.hidden = true; }
    document.getElementById('nbDetailX').addEventListener('click', closeDetail);
    document.getElementById('nbDetailOk').addEventListener('click', closeDetail);
    detailMask.addEventListener('click', function (e) { if (e.target === detailMask) { closeDetail(); } });

    // ---------- 确认弹窗 ----------
    function askConfirm(title, text, okText, fn) {
        confirmTitle.textContent = title;
        confirmText.textContent = text;
        confirmOk.textContent = okText;
        confirmFn = fn;
        confirmMask.hidden = false;
        confirmOk.focus();
    }
    function closeConfirm() {
        confirmMask.hidden = true;
        confirmFn = null;
    }
    confirmCancel.addEventListener('click', closeConfirm);
    confirmOk.addEventListener('click', function () {
        var fn = confirmFn;
        closeConfirm();
        if (fn) { fn(); }
    });
    confirmMask.addEventListener('click', function (e) { if (e.target === confirmMask) { closeConfirm(); } });

    // ---------- 面板开关与全局事件 ----------
    btn.addEventListener('click', function (e) {
        e.stopPropagation();
        setOpen(panel.hidden);
    });
    document.addEventListener('click', function (e) {
        if (!wrap.contains(e.target)) {
            if ((detailMask && detailMask.contains(e.target)) || (confirmMask && confirmMask.contains(e.target))) {
                return;
            }
            setOpen(false);
        }
    });
    document.addEventListener('keydown', function (e) {
        if (e.key !== 'Escape') { return; }
        if (confirmMask && !confirmMask.hidden) { closeConfirm(); return; }
        if (detailMask && !detailMask.hidden) { closeDetail(); return; }
        setOpen(false);
    });
})();
</script>
<%
    }
%>
