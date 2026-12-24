<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    // 禁止浏览器缓存页面：改样式/代码后刷新即可看到最新，避免旧缓存导致"改了不刷新"
    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%
    com.course.entity.User u = (com.course.entity.User) session.getAttribute("loginUser");
    pageContext.setAttribute("me", u);
    String msg = (String) session.getAttribute("msg");
    String msgType = (String) session.getAttribute("msgType");
    if (msg != null) { session.removeAttribute("msg"); }
    if (msgType != null) { session.removeAttribute("msgType"); }
    pageContext.setAttribute("flash", msg);
    pageContext.setAttribute("flashOk", !"err".equals(msgType));
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>操作日志 · 在线选课系统</title>
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.ico?v=20261215ui425" type="image/x-icon"/>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/app.css?v=20261218ui481">
</head>
<body>

<div class="admin-shell">

<%@ include file="_sidebar.jsp" %>

<div class="admin-main">
    <div class="admin-topbar">
        <c:choose>
            <c:when test="${me.admin}">
                <div class="crumb">系统管理 <span>/</span> <b>操作日志</b></div>
            </c:when>
            <c:otherwise>
                <div class="crumb">教务管理 <span>/</span> 工作台 <span>/</span> <b>操作日志</b></div>
            </c:otherwise>
        </c:choose>
        <div class="admin-top-right">
            <jsp:include page="_bell.jsp"/>
            <jsp:include page="_admin_user.jsp"/>
        </div>
    </div>

    <div class="container">
        <div class="page-head">
            <div>
                <h1 class="page-title">操作日志</h1>
                <p class="page-desc">记录教师端与管理员端的敏感操作，追溯谁在何时做了什么</p>
            </div>
            <div class="page-meta">
                <span class="meta-label">记录方式</span>
                <span class="meta-value">自动记录 · 实时更新</span>
            </div>
        </div>

        <c:if test="${not empty flash}">
            <div class="alert ${flashOk ? 'alert-ok' : 'alert-err'}" style="margin-bottom:16px;"><c:out value="${flash}"/></div>
        </c:if>

        <div class="stats">
            <div class="stat"><div class="stat-label">日志总数</div><div class="stat-value">${summary.total}<small>条</small></div></div>
            <div class="stat"><div class="stat-label">今日操作</div><div class="stat-value">${summary.today}<small>次</small></div></div>
            <div class="stat"><div class="stat-label" title="含删除课程、公告、组织、模板及重置密码等敏感操作">高危操作</div><div class="stat-value">${summary.risky}<small>次</small></div></div>
            <div class="stat"><div class="stat-label">保留上限</div><div class="stat-value">150<small>条</small></div></div>
        </div>

        <div class="card">
            <div class="card-head log-head">
                <h2 class="card-title">敏感操作记录</h2>
                <div class="log-tools">
                    <form class="toolbar" method="get" action="${pageContext.request.contextPath}/teacher/logs">
                        <label class="toolbar-select">
                            <select name="action" class="form-control" onchange="this.form.submit()">
                                <option value="ALL" ${actionFilter eq 'ALL' ? 'selected' : ''}>全部操作</option>
                                <option value="ADD_COURSE" ${actionFilter eq 'ADD_COURSE' ? 'selected' : ''}>新增课程</option>
                                <option value="UPDATE_COURSE" ${actionFilter eq 'UPDATE_COURSE' ? 'selected' : ''}>编辑课程</option>
                                <option value="UPDATE_LIMIT" ${actionFilter eq 'UPDATE_LIMIT' ? 'selected' : ''}>调整名额</option>
                                <option value="DELETE_COURSE" ${actionFilter eq 'DELETE_COURSE' ? 'selected' : ''}>删除课程</option>
                                <option value="EXPORT_ROSTER" ${actionFilter eq 'EXPORT_ROSTER' ? 'selected' : ''}>导出名单</option>
                                <option value="ADD_ACCOUNT" ${actionFilter eq 'ADD_ACCOUNT' ? 'selected' : ''}>新增账号</option>
                                <option value="UPDATE_ACCOUNT" ${actionFilter eq 'UPDATE_ACCOUNT' ? 'selected' : ''}>编辑账号</option>
                                <option value="RESET_PASSWORD" ${actionFilter eq 'RESET_PASSWORD' ? 'selected' : ''}>重置密码</option>
                                <option value="DELETE_ACCOUNT" ${actionFilter eq 'DELETE_ACCOUNT' ? 'selected' : ''}>移除学生</option>
                                <option value="EXPORT_ALL" ${actionFilter eq 'EXPORT_ALL' ? 'selected' : ''}>导出汇总</option>
                                <option value="ADD_NOTICE" ${actionFilter eq 'ADD_NOTICE' ? 'selected' : ''}>发布公告</option>
                                <option value="UPDATE_NOTICE" ${actionFilter eq 'UPDATE_NOTICE' ? 'selected' : ''}>编辑公告</option>
                                <option value="DELETE_NOTICE" ${actionFilter eq 'DELETE_NOTICE' ? 'selected' : ''}>删除公告</option>
                                <option value="RECALL_NOTICE" ${actionFilter eq 'RECALL_NOTICE' ? 'selected' : ''}>撤回通知</option>
                                <option value="RESTORE_NOTICE" ${actionFilter eq 'RESTORE_NOTICE' ? 'selected' : ''}>重新发布通知</option>
                                <option value="UPDATE_SETTING" ${actionFilter eq 'UPDATE_SETTING' ? 'selected' : ''}>系统设置</option>
                                <option value="ADD_ORG" ${actionFilter eq 'ADD_ORG' ? 'selected' : ''}>新增组织</option>
                                <option value="UPDATE_ORG" ${actionFilter eq 'UPDATE_ORG' ? 'selected' : ''}>编辑组织</option>
                                <option value="DELETE_ORG" ${actionFilter eq 'DELETE_ORG' ? 'selected' : ''}>删除组织</option>
                                <option value="ADD_TEMPLATE" ${actionFilter eq 'ADD_TEMPLATE' ? 'selected' : ''}>新增模板</option>
                                <option value="UPDATE_TEMPLATE" ${actionFilter eq 'UPDATE_TEMPLATE' ? 'selected' : ''}>编辑模板</option>
                                <option value="DELETE_TEMPLATE" ${actionFilter eq 'DELETE_TEMPLATE' ? 'selected' : ''}>删除模板</option>
                                <option value="IMPORT_ACCOUNT" ${actionFilter eq 'IMPORT_ACCOUNT' ? 'selected' : ''}>导入账号</option>
                                <option value="BATCH_RESET" ${actionFilter eq 'BATCH_RESET' ? 'selected' : ''}>批量重置密码</option>
                                <option value="EXPORT_DATA" ${actionFilter eq 'EXPORT_DATA' ? 'selected' : ''}>导出数据</option>
                                <option value="CHANGE_PASSWORD" ${actionFilter eq 'CHANGE_PASSWORD' ? 'selected' : ''}>修改密码</option>
                                <option value="SEND_NOTICE" ${actionFilter eq 'SEND_NOTICE' ? 'selected' : ''}>发送班级通知</option>
                            </select>
                        </label>
                    </form>
                    <c:if test="${me.admin}">
                        <div class="toolbar-btns">
                            <button type="submit" form="logForm" name="op" value="deleteSelected" id="btnDeleteSelected" class="btn btn-ghost btn-mini" disabled>删除选中</button>
                            <button type="submit" form="logForm" name="op" value="deletePage" id="btnDeletePage" class="btn btn-ghost btn-mini">删除本页</button>
                            <button type="submit" form="logForm" name="op" value="clearAll" id="btnClearAll" class="btn btn-ghost btn-mini log-danger">清空全部</button>
                        </div>
                    </c:if>
                </div>
            </div>

            <div class="table-wrap">
                <c:if test="${me.admin}">
                    <form id="logForm" method="post" action="${pageContext.request.contextPath}/teacher/logs" autocomplete="off">
                        <input type="hidden" name="op" id="logOp" value="">
                        <input type="hidden" name="action" value="<c:out value='${actionFilter}'/>">
                        <input type="hidden" name="page" value="${page}">
                    </form>
                </c:if>
                <table class="data">
                    <thead>
                    <tr>
                        <c:if test="${me.admin}">
                            <th class="log-chk-col"><input type="checkbox" id="chkAll" title="全选本页" aria-label="全选本页日志"></th>
                        </c:if>
                        <th style="width:7%;">编号</th>
                        <th style="width:16%;">操作时间</th>
                        <th style="width:9%;">登录账号</th>
                        <th style="width:9%;">操作人</th>
                        <th style="width:12%;">操作类型</th>
                        <th style="width:10%;">目标对象</th>
                        <th style="width:21%;">操作详情</th>
                        <th style="width:11%;">来源 IP</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="log" items="${logs}">
                        <tr>
                            <c:if test="${me.admin}">
                                <td class="log-chk-col"><input type="checkbox" name="ids" value="${log.id}" class="log-chk" form="logForm" aria-label="选择日志 ${log.id}"></td>
                            </c:if>
                            <td class="num ld-id"><c:out value="${log.id}"/></td>
                            <td class="num ld-time"><c:out value="${log.operateTime}"/></td>
                            <td class="num ld-account"><c:out value="${log.username}"/></td>
                            <td class="ld-name"><c:out value="${log.realname}"/></td>
                            <td class="ld-action">
                                <c:choose>
                                    <c:when test="${log.action eq 'ADD_COURSE'}">
                                        <span class="badge log-add">新增课程</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'UPDATE_COURSE'}">
                                        <span class="badge log-edit">编辑课程</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'UPDATE_LIMIT'}">
                                        <span class="badge log-limit">调整名额</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'DELETE_COURSE'}">
                                        <span class="badge log-delete">删除课程</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'EXPORT_ROSTER'}">
                                        <span class="badge log-export">导出名单</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'ADD_ACCOUNT'}">
                                        <span class="badge log-add">新增账号</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'UPDATE_ACCOUNT'}">
                                        <span class="badge log-edit">编辑账号</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'RESET_PASSWORD'}">
                                        <span class="badge log-limit">重置密码</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'DELETE_ACCOUNT'}">
                                        <span class="badge log-delete">移除学生</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'EXPORT_ALL'}">
                                        <span class="badge log-export">导出汇总</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'ADD_NOTICE'}">
                                        <span class="badge log-add">发布公告</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'UPDATE_NOTICE'}">
                                        <span class="badge log-edit">编辑公告</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'DELETE_NOTICE'}">
                                        <span class="badge log-delete">删除公告</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'RECALL_NOTICE'}">
                                        <span class="badge log-limit">撤回通知</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'RESTORE_NOTICE'}">
                                        <span class="badge log-edit">重新发布通知</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'UPDATE_SETTING'}">
                                        <span class="badge log-edit">系统设置</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'ADD_ORG'}">
                                        <span class="badge log-add">新增组织</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'UPDATE_ORG'}">
                                        <span class="badge log-edit">编辑组织</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'DELETE_ORG'}">
                                        <span class="badge log-delete">删除组织</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'ADD_TEMPLATE'}">
                                        <span class="badge log-add">新增模板</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'UPDATE_TEMPLATE'}">
                                        <span class="badge log-edit">编辑模板</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'DELETE_TEMPLATE'}">
                                        <span class="badge log-delete">删除模板</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'IMPORT_ACCOUNT'}">
                                        <span class="badge log-add">导入账号</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'BATCH_RESET'}">
                                        <span class="badge log-limit">批量重置密码</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'EXPORT_DATA'}">
                                        <span class="badge log-export">导出数据</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'CHANGE_PASSWORD'}">
                                        <span class="badge log-limit">修改密码</span>
                                    </c:when>
                                    <c:when test="${log.action eq 'SEND_NOTICE'}">
                                        <span class="badge log-add">发送班级通知</span>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="badge badge-mute"><c:out value="${log.action}"/></span>
                                    </c:otherwise>
                                </c:choose>
                            </td>
                            <td class="num ld-target"><c:out value="${log.target}"/></td>
                            <td class="log-detail-cell" title="点击查看详情"><c:out value="${log.detail}"/></td>
                            <td class="num ld-ip"><c:out value="${log.ip}"/></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>

                <c:if test="${empty logs}">
                    <div class="empty">
                        <div class="empty-mark">—</div>
                        <p>当前筛选条件下暂无操作记录</p>
                    </div>
                </c:if>
            </div>

            <%-- 操作详情弹窗：点详情单元格展开该条日志全部字段 --%>
            <div class="pwd-mask" id="logDetailMask" hidden>
                <div class="pwd-box log-detail-box" role="dialog" aria-modal="true" aria-labelledby="logDetailTitle">
                    <div class="modal-head">
                        <h3 class="pwd-title" id="logDetailTitle">操作详情</h3>
                        <button type="button" class="modal-close" id="logDetailClose" aria-label="关闭">
                            <svg viewBox="0 0 16 16"><path d="M4 4l8 8M12 4l-8 8"/></svg>
                        </button>
                    </div>
                    <div class="modal-body">
                        <dl class="log-detail-list">
                            <dt>编号</dt><dd id="ldId"></dd>
                            <dt>操作时间</dt><dd id="ldTime"></dd>
                            <dt>登录账号</dt><dd id="ldAccount"></dd>
                            <dt>操作人</dt><dd id="ldName"></dd>
                            <dt>操作类型</dt><dd id="ldAction"></dd>
                            <dt>目标对象</dt><dd id="ldTarget"></dd>
                            <dt>来源 IP</dt><dd id="ldIp"></dd>
                        </dl>
                        <div class="log-detail-detail">
                            <div class="ldd-label">操作详情</div>
                            <div class="ldd-text" id="ldDetail"></div>
                        </div>
                    </div>
                    <div class="modal-foot">
                        <button type="button" class="btn btn-ghost" id="logDetailClose2">关闭</button>
                    </div>
                </div>
            </div>

            <div class="card-pad" style="padding-top:0;">
                <c:url var="pageBase" value="/teacher/logs">
                    <c:param name="action" value="${actionFilter}"/>
                </c:url>
                <div class="pager">
                    <span class="pg-total">共 ${totalFiltered} 条</span>
                    <div class="pg-nav" role="navigation" aria-label="分页">
                        <c:choose>
                            <c:when test="${page gt 1}">
                                <a class="pg-arrow" href="${pageBase}&page=${page - 1}" aria-label="上一页" title="上一页">‹</a>
                            </c:when>
                            <c:otherwise>
                                <span class="pg-arrow disabled" aria-disabled="true">‹</span>
                            </c:otherwise>
                        </c:choose>
                        <c:set var="tp" value="${totalPages}"/>
                        <%-- 主流分页：页数少时全显示；页数多时首尾常驻、展开当前页附近、中间用省略号折叠 --%>
                        <c:choose>
                            <c:when test="${tp le 7}">
                                <c:set var="winStart" value="2"/>
                                <c:set var="winEnd" value="${tp - 1}"/>
                            </c:when>
                            <c:when test="${page le 4}">
                                <c:set var="winStart" value="2"/>
                                <c:set var="winEnd" value="5"/>
                            </c:when>
                            <c:when test="${page ge tp - 3}">
                                <c:set var="winStart" value="${tp - 4}"/>
                                <c:set var="winEnd" value="${tp - 1}"/>
                            </c:when>
                            <c:otherwise>
                                <c:set var="winStart" value="${page - 1}"/>
                                <c:set var="winEnd" value="${page + 1}"/>
                            </c:otherwise>
                        </c:choose>
                        <c:choose>
                            <c:when test="${page eq 1}">
                                <span class="pg-num active" aria-current="page">1</span>
                            </c:when>
                            <c:otherwise>
                                <a class="pg-num" href="${pageBase}&page=1" aria-label="第 1 页">1</a>
                            </c:otherwise>
                        </c:choose>
                        <c:if test="${winStart gt 2}">
                            <span class="pg-num" aria-hidden="true">…</span>
                        </c:if>
                        <c:forEach var="i" begin="${winStart}" end="${winEnd}">
                            <c:choose>
                                <c:when test="${i eq page}">
                                    <span class="pg-num active" aria-current="page">${i}</span>
                                </c:when>
                                <c:otherwise>
                                    <a class="pg-num" href="${pageBase}&page=${i}" aria-label="第 ${i} 页">${i}</a>
                                </c:otherwise>
                            </c:choose>
                        </c:forEach>
                        <c:if test="${winEnd lt tp - 1}">
                            <span class="pg-num" aria-hidden="true">…</span>
                        </c:if>
                        <c:if test="${tp gt 1}">
                            <c:choose>
                                <c:when test="${page eq tp}">
                                    <span class="pg-num active" aria-current="page">${tp}</span>
                                </c:when>
                                <c:otherwise>
                                    <a class="pg-num" href="${pageBase}&page=${tp}" aria-label="第 ${tp} 页">${tp}</a>
                                </c:otherwise>
                            </c:choose>
                        </c:if>
                        <c:choose>
                            <c:when test="${page lt totalPages}">
                                <a class="pg-arrow" href="${pageBase}&page=${page + 1}" aria-label="下一页" title="下一页">›</a>
                            </c:when>
                            <c:otherwise>
                                <span class="pg-arrow disabled" aria-disabled="true">›</span>
                            </c:otherwise>
                        </c:choose>
                    </div>
                    <span class="pg-size">${pageSize}条/页</span>
                </div>
            </div>
        </div>

        <p class="dash-foot">说明：课程、账号、通知、公告、组织、设置、导出、密码重置、移除学生等操作成功后都会自动记入日志，最多保留最近 150 条，超出后自动清理最早的记录；管理员可按类型筛选，勾选多条删除、删除本页记录或清空全部。</p>
    </div>
</div>
</div>
<c:if test="${me.admin}">
<script>
(function () {
    var form = document.getElementById('logForm');
    var chkAll = document.getElementById('chkAll');
    var btnDel = document.getElementById('btnDeleteSelected');
    var btnPage = document.getElementById('btnDeletePage');
    var btnClear = document.getElementById('btnClearAll');
    if (!form || !chkAll || !btnDel) return;
    function boxes() {
        return Array.prototype.slice.call(document.querySelectorAll('.log-chk'));
    }
    function checkedCount() {
        return boxes().filter(function (b) { return b.checked; }).length;
    }
    function refresh() {
        var all = boxes(), n = checkedCount();
        chkAll.checked = all.length > 0 && n === all.length;
        chkAll.indeterminate = n > 0 && n < all.length;
        btnDel.disabled = n === 0;
        btnDel.textContent = n > 0 ? '删除选中 (' + n + ')' : '删除选中';
        if (btnPage) { btnPage.disabled = all.length === 0; }
    }
    chkAll.addEventListener('change', function () {
        boxes().forEach(function (b) { b.checked = chkAll.checked; });
        refresh();
    });
    document.addEventListener('change', function (e) {
        if (e.target && e.target.classList && e.target.classList.contains('log-chk')) refresh();
    });
    form.addEventListener('submit', function (e) {
        var op = e.submitter ? e.submitter.value : '';
        if (op === 'clearAll') {
            if (!confirm('确定清空全部操作日志吗？清空后不可恢复。')) { e.preventDefault(); return; }
        } else if (op === 'deleteSelected') {
            var n = checkedCount();
            if (n === 0) { e.preventDefault(); return; }
            if (!confirm('确定删除选中的 ' + n + ' 条操作日志吗？删除后不可恢复。')) { e.preventDefault(); return; }
        } else if (op === 'deletePage') {
            var m = boxes().length;
            if (m === 0) { e.preventDefault(); return; }
            if (!confirm('确定删除当前页的 ' + m + ' 条操作日志吗？删除后不可恢复。')) { e.preventDefault(); return; }
        } else if (op === '') {
            e.preventDefault(); return;
        }
        var opField = document.getElementById('logOp');
        if (opField) { opField.value = op; }
        if (btnDel && op !== 'deleteSelected') btnDel.disabled = true;
        if (btnPage && op !== 'deletePage') btnPage.disabled = true;
        if (btnClear && op !== 'clearAll') btnClear.disabled = true;
    });
    window.addEventListener('pageshow', refresh);
    refresh();
})();
</script>
</c:if>

<script>
/* 操作详情弹窗：点详情单元格读取同行各列文本填入弹窗，避免特殊字符转义问题 */
(function () {
    var mask = document.getElementById('logDetailMask');
    if (!mask) return;
    var cells = document.querySelectorAll('.log-detail-cell');
    function txt(tr, cls) {
        var el = tr.querySelector(cls);
        return el ? (el.textContent || '').trim() : '';
    }
    function openDetail(td) {
        var tr = td.closest('tr');
        if (!tr) return;
        function set(id, cls) {
            var el = document.getElementById(id);
            if (el) el.textContent = txt(tr, cls) || '—';
        }
        set('ldId', '.ld-id');
        set('ldTime', '.ld-time');
        set('ldAccount', '.ld-account');
        set('ldName', '.ld-name');
        set('ldAction', '.ld-action');
        set('ldTarget', '.ld-target');
        set('ldIp', '.ld-ip');
        set('ldDetail', '.log-detail-cell');
        mask.hidden = false;
        var closeBtn = document.getElementById('logDetailClose');
        if (closeBtn) closeBtn.focus();
    }
    function closeDetail() { mask.hidden = true; }
    cells.forEach(function (td) {
        td.setAttribute('tabindex', '0');
        td.setAttribute('role', 'button');
        td.addEventListener('click', function () { openDetail(td); });
        td.addEventListener('keydown', function (e) {
            if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); openDetail(td); }
        });
    });
    var close1 = document.getElementById('logDetailClose');
    var close2 = document.getElementById('logDetailClose2');
    if (close1) close1.addEventListener('click', closeDetail);
    if (close2) close2.addEventListener('click', closeDetail);
    mask.addEventListener('click', function (e) { if (e.target === mask) closeDetail(); });
    document.addEventListener('keydown', function (e) {
        if (e.key === 'Escape' && !mask.hidden) closeDetail();
    });
})();
</script>
<script src="${pageContext.request.contextPath}/assets/js/toast.js?v=20261216ui453"></script>
</body>
</html>
