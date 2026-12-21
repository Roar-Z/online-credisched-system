<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%
    request.setAttribute("active", "courses");
    String msg = (String) session.getAttribute("msg");
    if (msg != null) { session.removeAttribute("msg"); }
    String msgType = (String) session.getAttribute("msgType");
    if (msgType != null) { session.removeAttribute("msgType"); }
    pageContext.setAttribute("flash", msg);
    pageContext.setAttribute("flashType", msgType);
    com.course.entity.User u = (com.course.entity.User) session.getAttribute("loginUser");
    pageContext.setAttribute("me", u);
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>课程管理 · 在线选课系统</title>
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.ico?v=20261215ui425" type="image/x-icon"/>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/app.css?v=20261218ui481">
</head>
<body>
<div class="admin-shell">
<%@ include file="_sidebar.jsp" %>
<div class="admin-main">
    <div class="admin-topbar">
        <div class="crumb">教务管理 <span>/</span> 课程管理 <span>/</span> <b>课程列表</b></div>
        <div class="admin-top-right">
            <jsp:include page="_bell.jsp"/>
            <jsp:include page="_admin_user.jsp"/>
        </div>
    </div>

    <div class="container">
        <div class="page-head">
            <div>
                <h1 class="page-title">课程管理</h1>
                <p class="page-desc">${me.admin ? '管理全部课程的开设与信息，可新增、编辑任意课程的全部内容，或调整名额、删除课程' : '默认显示本人承担的课程，可切换查看全部课程；仅本人承担的课程可编辑信息、导出名单、调整名额或删除，其他教师承担的课程仅可查看'}</p>
            </div>
            <div class="page-meta">
                <span class="meta-label">当前筛选结果</span>
                <span class="meta-value"><b class="num">${total}</b> 门课程</span>
            </div>
        </div>

        <c:if test="${not empty flash}">
            <div class="alert ${flashType eq 'err' ? 'alert-err' : 'alert-ok'}"><c:out value="${flash}"/></div>
        </c:if>

        <div class="stats">
            <div class="stat"><div class="stat-label">课程总数</div><div class="stat-value">${portal.courses}<small>门</small></div></div>
            <div class="stat"><div class="stat-label">选课总人次</div><div class="stat-value">${portal.selections}<small>人次</small></div></div>
            <div class="stat"><div class="stat-label">已满课程</div><div class="stat-value">${portal.full}<small>门</small></div></div>
            <div class="stat"><div class="stat-label">开放选课</div><div class="stat-value">${portal.open}<small>门</small></div></div>
        </div>

        <div class="card">
            <div class="card-head">
                <h2 class="card-title">${me.admin ? '全部课程' : (scope eq 'all' ? '全部课程' : '本人课程')}</h2>
                <div style="display:flex;align-items:center;gap:10px;">
                    <c:if test="${me.admin}">
                        <a href="${pageContext.request.contextPath}/teacher/stats#exports" class="btn btn-ghost btn-mini">导出数据</a>
                    </c:if>
                    <a href="${pageContext.request.contextPath}/teacher/add" class="btn btn-primary btn-mini">+ 添加课程</a>
                </div>
            </div>

            <div class="card-pad" style="padding-bottom:0;">
                <form class="toolbar" method="get" action="${pageContext.request.contextPath}/teacher/courses">
                    <input type="hidden" name="sort" value="${sort}">
                    <input type="hidden" name="dir" value="${dir}">
                    <div class="toolbar-search">
                        <svg class="search-prefix" viewBox="0 0 24 24" aria-hidden="true"><circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4"/></svg>
                        <input type="search" name="kw" class="form-control" placeholder="搜索课程编号、名称或教师"
                               value="<c:out value='${kw}'/>" autocomplete="off">
                    </div>
                    <c:if test="${not me.admin}">
                        <label class="toolbar-select">
                            <span>课程范围</span>
                            <select name="scope" onchange="this.form.submit()">
                                <option value="mine" ${scope eq 'mine' ? 'selected' : ''}>本人课程</option>
                                <option value="all" ${scope eq 'all' ? 'selected' : ''}>全部课程</option>
                            </select>
                        </label>
                    </c:if>
                    <label class="toolbar-select">
                        <span>开课院系</span>
                        <select name="org" onchange="this.form.submit()">
                            <option value="">全部院系</option>
                            <c:forEach var="o" items="${orgs}">
                                <option value="${o.id}" ${orgFilter eq o.id ? 'selected' : ''}><c:out value="${o.name}"/></option>
                            </c:forEach>
                        </select>
                    </label>
                    <div class="toolbar-btns">
                        <button type="submit" class="btn btn-primary btn-mini">查询</button>
                        <a class="btn btn-ghost btn-mini" href="${pageContext.request.contextPath}/teacher/courses">重置</a>
                    </div>
                    <span class="toolbar-count">共 <b>${total}</b> 门课程</span>
                </form>
            </div>

            <div class="table-wrap">
                <table class="data">
                    <thead>
                    <tr>
                        <th style="width:8%;">
                            <c:url var="sortId" value="/teacher/courses">
                                <c:param name="kw" value="${kw}"/><c:param name="org" value="${orgFilter}"/><c:param name="scope" value="${scope}"/>
                                <c:param name="sort" value="id"/><c:param name="dir" value="${sort eq 'id' and dir eq 'asc' ? 'desc' : 'asc'}"/>
                            </c:url>
                            <a class="th-sort ${sort eq 'id' ? 'active' : ''}" href="${sortId}">课程编号 <span class="th-arrow">${sort eq 'id' ? (dir eq 'asc' ? '↑' : '↓') : '↕'}</span></a>
                        </th>
                        <th style="width:12%;">
                            <c:url var="sortName" value="/teacher/courses">
                                <c:param name="kw" value="${kw}"/><c:param name="org" value="${orgFilter}"/><c:param name="scope" value="${scope}"/>
                                <c:param name="sort" value="name"/><c:param name="dir" value="${sort eq 'name' and dir eq 'asc' ? 'desc' : 'asc'}"/>
                            </c:url>
                            <a class="th-sort ${sort eq 'name' ? 'active' : ''}" href="${sortName}">课程名称 <span class="th-arrow">${sort eq 'name' ? (dir eq 'asc' ? '↑' : '↓') : '↕'}</span></a>
                        </th>
                        <th style="width:7%;">授课教师</th>
                        <th style="width:9%;">开课专业</th>
                        <th style="width:4.5%;">学分</th>
                        <th style="width:13%;">上课时间</th>
                        <th style="width:7.5%;">地点</th>
                        <th style="width:5.5%;">
                            <c:url var="sortSelected" value="/teacher/courses">
                                <c:param name="kw" value="${kw}"/><c:param name="org" value="${orgFilter}"/><c:param name="scope" value="${scope}"/>
                                <c:param name="sort" value="selected"/><c:param name="dir" value="${sort eq 'selected' and dir eq 'desc' ? 'asc' : 'desc'}"/>
                            </c:url>
                            <a class="th-sort ${sort eq 'selected' ? 'active' : ''}" href="${sortSelected}">已选 <span class="th-arrow">${sort eq 'selected' ? (dir eq 'asc' ? '↑' : '↓') : '↕'}</span></a>
                        </th>
                        <th style="width:5.5%;">
                            <c:url var="sortLimit" value="/teacher/courses">
                                <c:param name="kw" value="${kw}"/><c:param name="org" value="${orgFilter}"/><c:param name="scope" value="${scope}"/>
                                <c:param name="sort" value="limit"/><c:param name="dir" value="${sort eq 'limit' and dir eq 'asc' ? 'desc' : 'asc'}"/>
                            </c:url>
                            <a class="th-sort ${sort eq 'limit' ? 'active' : ''}" href="${sortLimit}">限选 <span class="th-arrow">${sort eq 'limit' ? (dir eq 'asc' ? '↑' : '↓') : '↕'}</span></a>
                        </th>
                        <th style="width:7%;">状态</th>
                        <th style="width:24%;">操作</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="c" items="${courses}">
                        <tr>
                            <td class="num"><c:out value="${c.courseId}"/></td>
                            <td><span class="course-name"><c:out value="${c.courseName}"/></span></td>
                            <td><c:out value="${c.teacher}"/></td>
                            <td><c:out value="${empty c.orgName ? '—' : c.orgName}"/></td>
                            <td class="num"><c:out value="${c.point}"/></td>
                            <td>
                                <div class="time-list">
                                    <c:forEach var="sc" items="${c.schedules}">
                                        <span><c:out value="${sc.text}"/></span>
                                    </c:forEach>
                                </div>
                            </td>
                            <td>
                                <div class="time-list">
                                    <c:forEach var="sc" items="${c.schedules}">
                                        <span><c:out value="${sc.location}"/></span>
                                    </c:forEach>
                                </div>
                            </td>
                            <td>
                                <span class="seat-txt num ${c.full ? 'full' : (c.tight ? 'tight' : '')}">${c.selectedCount}</span>
                            </td>
                            <td class="num">${c.limited}</td>
                            <td>
                                <c:choose>
                                    <c:when test="${c.full}"><span class="state state-full">已满</span></c:when>
                                    <c:otherwise><span class="state state-ok">选课中</span></c:otherwise>
                                </c:choose>
                            </td>
                            <td class="col-act">
                                <div class="ops-cell ops-row">
                                    <c:choose>
                                        <c:when test="${me.admin or c.teacher eq myName}">
                                            <a href="${pageContext.request.contextPath}/teacher/edit?courseId=<c:out value='${c.courseId}'/>"
                                               class="row-op" title="编辑课程的全部信息">编辑</a>
                                            <a href="${pageContext.request.contextPath}/teacher/export?courseId=<c:out value='${c.courseId}'/>"
                                               class="row-op" title="导出该课程的选课学生名单">导出名单</a>
                                            <button type="button" class="row-op btn-limit"
                                                    data-id="<c:out value='${c.courseId}'/>" data-name="${fn:escapeXml(c.courseName)}"
                                                    data-limited="${c.limited}">调整名额</button>
                                            <button type="button" class="row-op is-danger btn-delete"
                                                    data-id="<c:out value='${c.courseId}'/>" data-name="${fn:escapeXml(c.courseName)}">删除</button>
                                        </c:when>
                                        <c:otherwise>
                                            <span class="muted" title="非本人承担的课程仅可查看，不能编辑信息、导出名单、调整名额或删除；如需调整请联系授课教师或管理员">仅可查看</span>
                                        </c:otherwise>
                                    </c:choose>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty courses}">
                        <tr><td colspan="11" class="muted center">当前筛选条件下暂无课程</td></tr>
                    </c:if>
                    </tbody>
                </table>
            </div>

            <div class="card-pad" style="padding-top:0;">
                <c:url var="pageBase" value="/teacher/courses">
                    <c:param name="kw" value="${kw}"/><c:param name="org" value="${orgFilter}"/><c:param name="scope" value="${scope}"/>
                    <c:param name="sort" value="${sort}"/><c:param name="dir" value="${dir}"/>
                </c:url>
                <div class="pager">
                    <span class="pg-total">共 ${total} 条</span>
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

        <p class="dash-foot">说明：顶部统计卡展示的是全校整体数据，不随下方筛选变化；教师端默认显示本人承担的课程，可切换全部；列表中的已选人数实时统计，可按开课院系（含下属专业）筛选，默认每页 ${pageSize} 条。</p>
    </div>
</div>
</div>

<!-- 调整名额弹窗 -->
<div id="limitMask" class="confirm-mask" hidden>
    <div class="confirm-box">
        <h3 class="confirm-title">调整限选人数</h3>
        <p class="confirm-text" id="limitText"></p>
        <input type="number" id="limitInput" class="form-control confirm-input" min="1" placeholder="请输入新的限选人数">
        <div class="confirm-actions">
            <button type="button" class="btn btn-ghost" id="limitCancel">取消</button>
            <button type="button" class="btn btn-primary" id="limitOk">确认调整</button>
        </div>
    </div>
</div>
<form id="limitForm" method="post" action="${pageContext.request.contextPath}/teacher/limit" style="display:none;">
    <input type="hidden" name="courseId" id="limitCourseId">
    <input type="hidden" name="limited" id="limitValue">
</form>

<!-- 删除课程弹窗 -->
<div id="deleteMask" class="confirm-mask" hidden>
    <div class="confirm-box">
        <h3 class="confirm-title">删除课程</h3>
        <p class="confirm-text" id="deleteText"></p>
        <div class="confirm-actions">
            <button type="button" class="btn btn-ghost" id="deleteCancel">取消</button>
            <button type="button" class="btn btn-danger" id="deleteOk">确认删除</button>
        </div>
    </div>
</div>
<form id="deleteForm" method="post" action="${pageContext.request.contextPath}/teacher/delete" style="display:none;">
    <input type="hidden" name="courseId" id="deleteCourseId">
</form>

<script>
(function () {
    var limitMask = document.getElementById('limitMask');
    var deleteMask = document.getElementById('deleteMask');
    var limitText = document.getElementById('limitText');
    var deleteText = document.getElementById('deleteText');
    var limitInput = document.getElementById('limitInput');
    function close(mask) { mask.hidden = true; }

    var limitBtns = document.querySelectorAll('.btn-limit');
    for (var i = 0; i < limitBtns.length; i++) {
        limitBtns[i].addEventListener('click', function () {
            var name = this.getAttribute('data-name');
            var oldLimit = this.getAttribute('data-limited');
            limitText.textContent = '课程《' + name + '》当前限选 ' + oldLimit + ' 人，请输入新的限选人数。';
            limitInput.value = oldLimit;
            document.getElementById('limitCourseId').value = this.getAttribute('data-id');
            limitMask.hidden = false;
            limitInput.focus();
            limitInput.select();
        });
    }

    var deleteBtns = document.querySelectorAll('.btn-delete');
    for (var j = 0; j < deleteBtns.length; j++) {
        deleteBtns[j].addEventListener('click', function () {
            var name = this.getAttribute('data-name');
            deleteText.textContent = '确认删除课程《' + name + '》？该课程的选课记录会一并删除，且不可恢复。';
            document.getElementById('deleteCourseId').value = this.getAttribute('data-id');
            deleteMask.hidden = false;
        });
    }

    document.getElementById('limitCancel').addEventListener('click', function () { close(limitMask); });
    document.getElementById('deleteCancel').addEventListener('click', function () { close(deleteMask); });
    document.getElementById('limitOk').addEventListener('click', function () {
        var value = limitInput.value.trim();
        if (!/^[1-9]\d*$/.test(value)) { limitInput.focus(); return; }
        document.getElementById('limitValue').value = value;
        document.getElementById('limitForm').submit();
    });
    document.getElementById('deleteOk').addEventListener('click', function () {
        document.getElementById('deleteForm').submit();
    });
    [limitMask, deleteMask].forEach(function (mask) {
        mask.addEventListener('click', function (e) { if (e.target === mask) { close(mask); } });
    });
})();

// 筛选/排序/分页都是整页 GET 跳转，浏览器默认回到顶部。
// 跳转前记录滚动位置，新页面加载后恢复，保持视野不跳。
(function () {
    var KEY = 'courseListScrollY';
    function save() {
        try {
            sessionStorage.setItem(KEY, String(window.pageYOffset || document.documentElement.scrollTop || 0));
        } catch (e) { /* 隐私模式下存储不可用则跳过 */ }
    }
    function restore() {
        var y = null;
        try { y = sessionStorage.getItem(KEY); sessionStorage.removeItem(KEY); } catch (e) { return; }
        if (y === null || y === '') { return; }
        var top = parseInt(y, 10);
        if (!isNaN(top) && top > 0) { window.scrollTo(0, top); }
    }
    // 表单提交：下拉切换、查询、重置
    var form = document.querySelector('.toolbar');
    if (form) { form.addEventListener('submit', save); }
    // 排序表头、分页、重置链接
    var links = document.querySelectorAll('a.th-sort, a.pg-num, a.pg-arrow, .toolbar a');
    for (var i = 0; i < links.length; i++) { links[i].addEventListener('click', save); }
    // 首屏渲染完成后再恢复位置，避免表格撑高前滚不准
    if (document.readyState === 'complete') { restore(); }
    else { window.addEventListener('load', restore); }
})();
</script>
<script src="${pageContext.request.contextPath}/assets/js/toast.js?v=20261216ui453"></script>
</body>
</html>
