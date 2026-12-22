<%-- 后台侧边栏（教师端与管理员端共用）：被 courseList.jsp / addCourse.jsp 等静态包含 --%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%
    com.course.entity.User _su = (com.course.entity.User) session.getAttribute("loginUser");
    pageContext.setAttribute("_su", _su);
    String _sactive = (String) request.getAttribute("active");
    if (_sactive == null) _sactive = "";
    pageContext.setAttribute("_sactive", _sactive);
%>
<aside class="admin-sidebar">
    <a class="sb-brand" href="${pageContext.request.contextPath}/index.jsp">
        <img class="brand-mark" src="${pageContext.request.contextPath}/assets/img/logo-64.png?v=20261215ui422" alt=""/>
        <span>在线选课系统</span>
    </a>

    <c:choose>
        <%-- 管理员端：工作台为独立一级入口（无分组壳/折叠箭头），教务管理与系统管理为可折叠分组；与教师个人工作台区分 --%>
        <c:when test="${_su.admin}">
            <nav class="sb-nav sb-nav-standalone">
                <a href="${pageContext.request.contextPath}/teacher/stats"
                   class="${_sactive eq 'stats' ? 'active' : ''}">
                    <span class="sb-ico"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/><rect x="14" y="14" width="7" height="7" rx="1"/></svg></span>数据总览
                </a>
            </nav>

            <div class="sb-group" data-group="academic">
                <button type="button" class="sb-section sb-group-head" aria-expanded="true">
                    <span>教务管理</span>
                    <svg class="sb-caret" viewBox="0 0 12 12" aria-hidden="true"><path d="M2.5 4.5 6 8l3.5-3.5" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/></svg>
                </button>
                <nav class="sb-nav">
                    <a href="${pageContext.request.contextPath}/teacher/courses"
                       class="${_sactive eq 'courses' ? 'active' : ''}">
                        <span class="sb-ico"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M8.5 6h11.5M8.5 12h11.5M8.5 18h11.5"/><circle cx="4.3" cy="6" r="1" fill="currentColor" stroke="none"/><circle cx="4.3" cy="12" r="1" fill="currentColor" stroke="none"/><circle cx="4.3" cy="18" r="1" fill="currentColor" stroke="none"/></svg></span>课程管理
                    </a>
                    <a href="${pageContext.request.contextPath}/teacher/monitor"
                       class="${_sactive eq 'monitor' ? 'active' : ''}">
                        <span class="sb-ico"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M2 12s3.6-6.5 10-6.5S22 12 22 12s-3.6 6.5-10 6.5S2 12 2 12z"/><circle cx="12" cy="12" r="2.6"/></svg></span>选课监控
                    </a>
                    <a href="${pageContext.request.contextPath}/teacher/credit"
                       class="${_sactive eq 'credit' ? 'active' : ''}">
                        <span class="sb-ico"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3.5 21 19.5H3L12 3.5z"/><path d="M12 9.5v4.5"/><circle cx="12" cy="17" r=".7" fill="currentColor" stroke="none"/></svg></span>学分预警
                    </a>
                    <a href="${pageContext.request.contextPath}/notices"
                       class="${_sactive eq 'notices' ? 'active' : ''}">
                        <span class="sb-ico"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M4 10v4h3l7 4V6l-7 4H4z"/><path d="M17.5 9a4.5 4.5 0 0 1 0 6"/></svg></span>通知公告
                    </a>
                </nav>
            </div>

            <div class="sb-group" data-group="system">
                <button type="button" class="sb-section sb-group-head" aria-expanded="true">
                    <span>系统管理</span>
                    <svg class="sb-caret" viewBox="0 0 12 12" aria-hidden="true"><path d="M2.5 4.5 6 8l3.5-3.5" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/></svg>
                </button>
                <nav class="sb-nav">
                    <a href="${pageContext.request.contextPath}/teacher/users"
                       class="${_sactive eq 'users' ? 'active' : ''}">
                        <span class="sb-ico"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M16 19v-1.5a3.5 3.5 0 0 0-3.5-3.5h-5A3.5 3.5 0 0 0 4 17.5V19"/><circle cx="10" cy="7.5" r="3"/><path d="M19.5 19v-1.4a3.2 3.2 0 0 0-2.2-3"/><path d="M15.2 4.6a3 3 0 0 1 0 5.8"/></svg></span>账号管理
                    </a>
                    <a href="${pageContext.request.contextPath}/teacher/org"
                       class="${_sactive eq 'org' ? 'active' : ''}">
                        <span class="sb-ico"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="3" width="6" height="4" rx="1"/><rect x="3" y="17" width="6" height="4" rx="1"/><rect x="15" y="17" width="6" height="4" rx="1"/><path d="M12 7v5M6 17v-5h12v5"/></svg></span>组织架构
                    </a>
                    <a href="${pageContext.request.contextPath}/teacher/logs"
                       class="${_sactive eq 'logs' ? 'active' : ''}">
                        <span class="sb-ico"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="8.8"/><path d="M12 6.8V12l3.4 2"/></svg></span>操作日志
                    </a>
                    <a href="${pageContext.request.contextPath}/teacher/settings"
                       class="${_sactive eq 'settings' ? 'active' : ''}">
                        <span class="sb-ico"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M4 7h16M4 12h16M4 17h16"/><circle cx="9" cy="7" r="2" fill="#fff"/><circle cx="15" cy="12" r="2" fill="#fff"/><circle cx="9" cy="17" r="2" fill="#fff"/></svg></span>系统设置
                    </a>
                </nav>
            </div>
        </c:when>
        <c:otherwise>
            <div class="sb-group" data-group="work">
                <button type="button" class="sb-section sb-group-head" aria-expanded="true">
                    <span>工作台</span>
                    <svg class="sb-caret" viewBox="0 0 12 12" aria-hidden="true"><path d="M2.5 4.5 6 8l3.5-3.5" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/></svg>
                </button>
                <nav class="sb-nav">
                    <a href="${pageContext.request.contextPath}/teacher/stats"
                       class="${_sactive eq 'stats' ? 'active' : ''}">
                        <span class="sb-ico"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/><rect x="14" y="14" width="7" height="7" rx="1"/></svg></span>教学概览
                    </a>
                    <a href="${pageContext.request.contextPath}/messages"
                       class="${(_sactive eq 'messages' or _sactive eq 'notices') ? 'active' : ''}">
                        <span class="sb-ico"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M4 10v4h3l7 4V6l-7 4H4z"/><path d="M17.5 9a4.5 4.5 0 0 1 0 6"/></svg></span>通知公告
                    </a>
                </nav>
            </div>

            <div class="sb-group" data-group="teaching">
                <button type="button" class="sb-section sb-group-head" aria-expanded="true">
                    <span>教学管理</span>
                    <svg class="sb-caret" viewBox="0 0 12 12" aria-hidden="true"><path d="M2.5 4.5 6 8l3.5-3.5" fill="none" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"/></svg>
                </button>
                <nav class="sb-nav">
                    <a href="${pageContext.request.contextPath}/teacher/courses"
                       class="${_sactive eq 'courses' ? 'active' : ''}">
                        <span class="sb-ico"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M8.5 6h11.5M8.5 12h11.5M8.5 18h11.5"/><circle cx="4.3" cy="6" r="1" fill="currentColor" stroke="none"/><circle cx="4.3" cy="12" r="1" fill="currentColor" stroke="none"/><circle cx="4.3" cy="18" r="1" fill="currentColor" stroke="none"/></svg></span>课程列表
                    </a>
                    <a href="${pageContext.request.contextPath}/teacher/students"
                       class="${_sactive eq 'students' ? 'active' : ''}">
                        <span class="sb-ico"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M16 19v-1.5a3.5 3.5 0 0 0-3.5-3.5h-5A3.5 3.5 0 0 0 4 17.5V19"/><circle cx="10" cy="7.5" r="3"/><path d="M19.5 19v-1.4a3.2 3.2 0 0 0-2.2-3"/><path d="M15.2 4.6a3 3 0 0 1 0 5.8"/></svg></span>学生管理
                    </a>
                    <a href="${pageContext.request.contextPath}/teacher/credit"
                       class="${_sactive eq 'credit' ? 'active' : ''}">
                        <span class="sb-ico"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3.5 21 19.5H3L12 3.5z"/><path d="M12 9.5v4.5"/><circle cx="12" cy="17" r=".7" fill="currentColor" stroke="none"/></svg></span>学分预警
                    </a>
                </nav>
            </div>
</c:otherwise>
    </c:choose>

    <%-- 退出登录：管理员保留侧栏入口（组件不动）；教师已移入顶栏账号下拉 --%>
    <c:if test="${_su.admin}">
    <div class="sb-foot">
        <a href="${pageContext.request.contextPath}/logout" title="退出登录">
            <svg class="sb-logout-ico" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="M16 17l5-5-5-5"/><path d="M21 12H9"/></svg>退出登录 →
        </a>
    </div>
    </c:if>
</aside>
<script>
(function () {
    function ready(fn) {
        if (document.readyState !== 'loading') fn();
        else document.addEventListener('DOMContentLoaded', fn);
    }
    ready(function () {
        var KEY = 'adminSidebarCollapsed';
        var GROUPS_KEY = 'adminSidebarGroups';
        var bars = document.querySelectorAll('.admin-topbar');
        for (var i = 0; i < bars.length; i++) {
            if (bars[i].querySelector('.sb-toggle')) continue;
            var crumb = bars[i].querySelector('.crumb');
            var left = document.createElement('div');
            left.className = 'topbar-left';
            var btn = document.createElement('button');
            btn.type = 'button';
            btn.className = 'sb-toggle';
            btn.setAttribute('aria-label', '收起或展开侧栏');
            btn.title = '收起或展开侧栏';
            btn.innerHTML = '<svg class="ico-collapse" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"><path d="M4 6h16M4 12h16M4 18h16"/></svg><svg class="ico-expand" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M9 6l6 6-6 6"/></svg>';
            left.appendChild(btn);
            if (crumb) left.appendChild(crumb);
            bars[i].insertBefore(left, bars[i].firstChild);
        }
        function apply(collapsed) {
            var shells = document.querySelectorAll('.admin-shell');
            for (var j = 0; j < shells.length; j++) {
                if (collapsed) shells[j].classList.add('sidebar-collapsed');
                else shells[j].classList.remove('sidebar-collapsed');
            }
            var toggles = document.querySelectorAll('.sb-toggle');
            for (var k = 0; k < toggles.length; k++) {
                toggles[k].title = collapsed ? '展开侧栏' : '收起侧栏';
                toggles[k].setAttribute('aria-label', collapsed ? '展开侧栏' : '收起侧栏');
            }
        }
        var saved = false;
        try { saved = localStorage.getItem(KEY) === '1'; } catch (e) {}
        apply(saved);

        /* 分组折叠：首次进入只展开当前页所在分组；当前页不在任何分组（如教师「个人信息」已收进顶栏下拉）时全部展开；之后保留用户展开的多个分组，切换页面不回缩 */
        var groups = document.querySelectorAll('.sb-group');
        var activeGroup = null;
        for (var g = 0; g < groups.length; g++) {
            if (groups[g].querySelector('a.active')) { activeGroup = groups[g]; break; }
        }
        var savedGroups = null;
        try {
            var raw = localStorage.getItem(GROUPS_KEY);
            if (raw) { savedGroups = JSON.parse(raw); }
        } catch (e2) {}
        function setGroup(group, open) {
            if (open) group.classList.remove('collapsed');
            else group.classList.add('collapsed');
            var head = group.querySelector('.sb-group-head');
            if (head) head.setAttribute('aria-expanded', open ? 'true' : 'false');
        }
        function persist() {
            var obj = {};
            for (var n = 0; n < groups.length; n++) {
                obj[groups[n].getAttribute('data-group')] = !groups[n].classList.contains('collapsed');
            }
            try { localStorage.setItem(GROUPS_KEY, JSON.stringify(obj)); } catch (e3) {}
        }
        var hasSavedGroups = false;
        if (savedGroups) {
            for (var sk in savedGroups) {
                if (Object.prototype.hasOwnProperty.call(savedGroups, sk)) { hasSavedGroups = true; break; }
            }
        }
        for (var m = 0; m < groups.length; m++) {
            var key = groups[m].getAttribute('data-group');
            var open;
            if (hasSavedGroups) {
                open = savedGroups[key] === true;
                // 当前页所在分组必须保持展开，其余分组沿用之前的展开状态，不自动收起
                if (activeGroup && groups[m] === activeGroup) { open = true; }
            } else if (activeGroup) {
                open = groups[m] === activeGroup;
            } else {
                // 当前页不在左栏任何分组中（教师个人信息页）：默认全部展开，避免看起来像菜单缺项
                open = true;
            }
            setGroup(groups[m], open);
        }
        for (var n2 = 0; n2 < groups.length; n2++) {
            (function (group) {
                var head = group.querySelector('.sb-group-head');
                if (!head) return;
                head.addEventListener('click', function () {
                    var willOpen = group.classList.contains('collapsed');
                    setGroup(group, willOpen);
                    persist();
                });
            })(groups[n2]);
        }

        document.addEventListener('click', function (e) {
            var btn = e.target.closest ? e.target.closest('.sb-toggle') : null;
            if (!btn) return;
            var shell = btn.closest('.admin-shell');
            var collapsed = !shell.classList.contains('sidebar-collapsed');
            apply(collapsed);
            try { localStorage.setItem(KEY, collapsed ? '1' : '0'); } catch (e) {}
        });
    });
})();
</script>
