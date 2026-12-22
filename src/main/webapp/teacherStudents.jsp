<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%
    request.setAttribute("active", "students");
    String msg = (String) session.getAttribute("msg");
    String msgType = (String) session.getAttribute("msgType");
    if (msg != null) { session.removeAttribute("msg"); }
    if (msgType != null) { session.removeAttribute("msgType"); }
    pageContext.setAttribute("flash", msg);
    pageContext.setAttribute("flashOk", !"err".equals(msgType));
    com.course.entity.User u = (com.course.entity.User) session.getAttribute("loginUser");
    pageContext.setAttribute("me", u);
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>学生管理 · 在线选课系统</title>
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.ico?v=20261215ui426" type="image/x-icon"/>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/app.css?v=20261218ui481">
</head>
<body>
<div class="admin-shell">
<%@ include file="_sidebar.jsp" %>
<div class="admin-main">
    <div class="admin-topbar">
        <div class="crumb">教学管理 <span>/</span> <b>学生管理</b></div>
        <div class="admin-top-right">
            <jsp:include page="_bell.jsp"/>
            <jsp:include page="_admin_user.jsp"/>
        </div>
    </div>

    <div class="container">
        <div class="page-head">
            <div>
                <h1 class="page-title">学生管理</h1>
                <p class="page-desc">仅展示选修了您所授课程的学生；可按班级、课程或关键字筛选，支持查看学业详情、重置学生密码和导出当前名单；新增、编辑、移除账号由管理员负责</p>
            </div>
            <div class="page-meta">
                <span class="meta-label">培养要求</span>
                <span class="meta-value">≥ ${minCredit} 学分</span>
            </div>
        </div>

        <c:if test="${not empty flash}">
            <div class="alert ${flashOk ? 'alert-ok' : 'alert-err'}"><c:out value="${flash}"/></div>
        </c:if>

        <div class="stats">
            <div class="stat"><div class="stat-label">所带学生</div><div class="stat-value">${totalStudents}<small>人</small></div></div>
            <div class="stat"><div class="stat-label">所带班级</div><div class="stat-value">${classCount}<small>个</small></div></div>
            <div class="stat"><div class="stat-label">所授课程</div><div class="stat-value">${courseCount}<small>门</small></div></div>
            <div class="stat"><div class="stat-label">当前筛选结果</div><div class="stat-value">${totalFiltered}<small>人</small></div></div>
        </div>

        <div class="card">
            <div class="card-head">
                <h2 class="card-title">所带学生名单</h2>
                <div class="card-actions">
                    <c:url var="exportUrl" value="/teacher/students/export">
                        <c:param name="kw" value="${kw}"/>
                        <c:param name="classId" value="${classFilter}"/>
                        <c:param name="courseId" value="${courseFilter}"/>
                        <c:param name="sort" value="${sort}"/>
                        <c:param name="dir" value="${dir}"/>
                    </c:url>
                    <a class="btn btn-ghost btn-mini" href="${exportUrl}" title="按当前筛选导出 Excel（.xlsx）；导出全部班级时可在表格「所属班级」列筛选某个班级">导出名单</a>
                </div>
            </div>

            <div class="card-pad" style="padding-bottom:0;">
                <form class="toolbar" method="get" action="${pageContext.request.contextPath}/teacher/students">
                    <input type="hidden" name="sort" value="${sort}">
                    <input type="hidden" name="dir" value="${dir}">
                    <input type="hidden" name="pageSize" value="${pageSize}">
                    <div class="toolbar-search">
                        <svg class="search-prefix" viewBox="0 0 24 24" aria-hidden="true"><circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4"/></svg>
                        <input type="search" name="kw" class="form-control" placeholder="搜索学号或姓名"
                               value="<c:out value='${kw}'/>" autocomplete="off">
                    </div>
                    <label class="toolbar-select">
                        <span>所带班级</span>
                        <select name="classId" onchange="this.form.submit()">
                            <option value="" ${empty classFilter ? 'selected' : ''}>全部班级</option>
                            <c:forEach var="cl" items="${classes}">
                                <option value="${cl.id}" ${classFilter eq cl.id ? 'selected' : ''}>
                                    <c:out value="${cl.name}"/><c:if test="${cl.userCount gt 0}">（${cl.userCount} 人）</c:if>
                                </option>
                            </c:forEach>
                        </select>
                    </label>
                    <label class="toolbar-select">
                        <span>本人课程</span>
                        <select name="courseId" onchange="this.form.submit()">
                            <option value="" ${empty courseFilter ? 'selected' : ''}>全部课程</option>
                            <c:forEach var="c" items="${myCourses}">
                                <option value="<c:out value='${c.courseId}'/>" ${courseFilter eq c.courseId ? 'selected' : ''}>
                                    <c:out value="${c.courseName}"/>（${c.courseId}）
                                </option>
                            </c:forEach>
                        </select>
                    </label>
                    <div class="toolbar-btns">
                        <button type="submit" class="btn btn-primary btn-mini">查询</button>
                        <a class="btn btn-ghost btn-mini" href="${pageContext.request.contextPath}/teacher/students">重置</a>
                    </div>
                    <span class="toolbar-count">筛选结果 <b>${totalFiltered}</b> 人</span>
                </form>
            </div>

            <div class="table-wrap">
                <table class="data stu-table">
                    <thead>
                    <tr>
                        <th style="width:16%;">
                            <c:url var="sortUsername" value="/teacher/students">
                                <c:param name="kw" value="${kw}"/><c:param name="classId" value="${classFilter}"/>
                                <c:param name="courseId" value="${courseFilter}"/><c:param name="sort" value="username"/>
                                <c:param name="dir" value="${sort eq 'username' and dir eq 'asc' ? 'desc' : 'asc'}"/>
                                <c:param name="pageSize" value="${pageSize}"/>
                            </c:url>
                            <a class="th-sort ${sort eq 'username' ? 'active' : ''}" href="${sortUsername}">学号 <span class="th-arrow">${sort eq 'username' ? (dir eq 'asc' ? '↑' : '↓') : '↕'}</span></a>
                        </th>
                        <th style="width:13.9%;">
                            <c:url var="sortRealname" value="/teacher/students">
                                <c:param name="kw" value="${kw}"/><c:param name="classId" value="${classFilter}"/>
                                <c:param name="courseId" value="${courseFilter}"/><c:param name="sort" value="realname"/>
                                <c:param name="dir" value="${sort eq 'realname' and dir eq 'asc' ? 'desc' : 'asc'}"/>
                                <c:param name="pageSize" value="${pageSize}"/>
                            </c:url>
                            <a class="th-sort ${sort eq 'realname' ? 'active' : ''}" href="${sortRealname}">姓名 <span class="th-arrow">${sort eq 'realname' ? (dir eq 'asc' ? '↑' : '↓') : '↕'}</span></a>
                        </th>
                        <th style="width:17.4%;">
                            <c:url var="sortClass" value="/teacher/students">
                                <c:param name="kw" value="${kw}"/><c:param name="classId" value="${classFilter}"/>
                                <c:param name="courseId" value="${courseFilter}"/><c:param name="sort" value="class"/>
                                <c:param name="dir" value="${sort eq 'class' and dir eq 'asc' ? 'desc' : 'asc'}"/>
                                <c:param name="pageSize" value="${pageSize}"/>
                            </c:url>
                            <a class="th-sort ${sort eq 'class' ? 'active' : ''}" href="${sortClass}">所属班级 <span class="th-arrow">${sort eq 'class' ? (dir eq 'asc' ? '↑' : '↓') : '↕'}</span></a>
                        </th>
                        <th style="width:18.5%;">选修本人课程</th>
                        <th style="width:19.7%;">
                            <c:url var="sortCredits" value="/teacher/students">
                                <c:param name="kw" value="${kw}"/><c:param name="classId" value="${classFilter}"/>
                                <c:param name="courseId" value="${courseFilter}"/><c:param name="sort" value="totalCredits"/>
                                <c:param name="dir" value="${sort eq 'totalCredits' and dir eq 'asc' ? 'desc' : 'asc'}"/>
                                <c:param name="pageSize" value="${pageSize}"/>
                            </c:url>
                            <a class="th-sort ${sort eq 'totalCredits' ? 'active' : ''}" href="${sortCredits}">学分概况 <span class="th-arrow">${sort eq 'totalCredits' ? (dir eq 'asc' ? '↑' : '↓') : '↕'}</span></a>
                        </th>
                        <th style="width:14.5%;" class="col-act">操作</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="item" items="${students}">
                        <tr>
                            <td class="num"><c:out value="${item.username}"/></td>
                            <td><c:out value="${item.realname}"/></td>
                            <td>
                                <c:choose>
                                    <c:when test="${empty item.className}"><span class="muted">未分配班级</span></c:when>
                                    <c:otherwise><span class="org-cell-text"><c:out value="${item.className}"/></span></c:otherwise>
                                </c:choose>
                            </td>
                            <td>
                                <div class="stu-course-tags">
                                    <c:forEach var="mc" items="${item.myCourseList}">
                                        <span class="badge stu-course-tag"
                                              data-course-id="<c:out value='${mc.courseId}'/>"
                                              data-course-name="${fn:escapeXml(mc.courseName)}"
                                              data-point="${mc.point}"><c:out value="${mc.courseName}"/><i>${mc.point}学分</i></span>
                                    </c:forEach>
                                    <c:if test="${empty item.myCourseList}"><span class="muted">暂无</span></c:if>
                                </div>
                            </td>
                            <td>
                                <span class="num-tabular"><b class="num">${item.totalCredits}</b> 学分 · ${item.totalCourses} 门</span>
                                <c:choose>
                                    <c:when test="${item.warning}"><span class="badge badge-full" style="margin-left:6px;">学分预警</span></c:when>
                                    <c:otherwise><span class="badge badge-ok" style="margin-left:6px;">达标</span></c:otherwise>
                                </c:choose>
                            </td>
                            <td class="col-act">
                                <button type="button" class="row-op btn-stu-view"
                                        data-username="${fn:escapeXml(item.username)}"
                                        data-realname="${fn:escapeXml(item.realname)}"
                                        data-class="${fn:escapeXml(empty item.className ? '未分配班级' : item.className)}"
                                        data-path="${fn:escapeXml(item.classPath)}"
                                        data-total-courses="${item.totalCourses}"
                                        data-total-credits="${item.totalCredits}"
                                        data-my-courses="${item.myCourses}"
                                        data-my-credits="${item.myCredits}"
                                        data-warning="${item.warning ? '1' : '0'}">查看详情</button>
                                <button type="button" class="row-op btn-stu-reset"
                                        data-username="${fn:escapeXml(item.username)}"
                                        data-realname="${fn:escapeXml(item.realname)}">重置密码</button>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty students}">
                        <tr>
                            <td colspan="6" class="muted center">
                                <c:choose>
                                    <c:when test="${totalStudents eq 0}">暂无所带学生：仅统计选修您所授课程的在读学生，请先确认本学期承担课程与选课情况</c:when>
                                    <c:otherwise>当前筛选条件下暂无匹配学生，可调整班级、课程或关键字后重试</c:otherwise>
                                </c:choose>
                            </td>
                        </tr>
                    </c:if>
                    </tbody>
                </table>
            </div>

            <div class="card-pad stu-pager-pad" style="padding-top:0;">
                <c:url var="pageBase" value="/teacher/students">
                    <c:param name="kw" value="${kw}"/><c:param name="classId" value="${classFilter}"/>
                    <c:param name="courseId" value="${courseFilter}"/><c:param name="sort" value="${sort}"/>
                    <c:param name="dir" value="${dir}"/><c:param name="pageSize" value="${pageSize}"/>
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
                    <form class="pg-size-form" method="get" action="${pageContext.request.contextPath}/teacher/students">
                        <input type="hidden" name="kw" value="<c:out value='${kw}'/>">
                        <input type="hidden" name="classId" value="${classFilter}">
                        <input type="hidden" name="courseId" value="<c:out value='${courseFilter}'/>">
                        <input type="hidden" name="sort" value="${sort}">
                        <input type="hidden" name="dir" value="${dir}">
                        <select name="pageSize" class="pg-size-select" aria-label="每页条数" onchange="this.form.submit()">
                            <option value="8" ${pageSize eq 8 ? 'selected' : ''}>8 条/页</option>
                            <option value="16" ${pageSize eq 16 ? 'selected' : ''}>16 条/页</option>
                            <option value="24" ${pageSize eq 24 ? 'selected' : ''}>24 条/页</option>
                            <option value="32" ${pageSize eq 32 ? 'selected' : ''}>32 条/页</option>
                        </select>
                    </form>
                </div>
            </div>
        </div>

        <p class="dash-foot">说明：这里只显示选修了您所授课程的在读学生，不含同班但未选您课程的学生；所属班级取自学生所在班级，总学分和已选门数是其全部已选课程的汇总，低于培养要求会标记「学分预警」。您可以查看详情、重置所带学生密码（重置后为初始密码 Gk123456）并按当前筛选导出名单；新增、编辑、移除账号由管理员在「账号管理」中处理，重置密码和导出操作会记入操作日志。</p>
    </div>
</div>
</div>

<!-- 学生详情弹窗：仅展示该生在本人课程范围内的信息 -->
<div id="stuMask" class="confirm-mask graph-mask" hidden>
    <div class="graph-box stu-box" role="dialog" aria-modal="true" aria-labelledby="stuTitle">
        <div class="graph-head">
            <div class="graph-head-main">
                <span class="graph-ico" aria-hidden="true">
                    <svg viewBox="0 0 20 20" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><circle cx="10" cy="6.6" r="3.1"/><path d="M4.2 16.4a5.8 5.8 0 0 1 11.6 0"/></svg>
                </span>
                <div>
                    <h3 class="confirm-title" id="stuTitle">学生详情</h3>
                    <p class="graph-sub" id="stuSub"></p>
                </div>
            </div>
            <button type="button" class="graph-close" id="stuClose" aria-label="关闭">&times;</button>
        </div>
        <div class="stu-body" id="stuBody"></div>
        <div class="graph-foot" id="stuFoot"></div>
    </div>
</div>

<!-- 重置学生密码确认弹窗 -->
<div id="stuResetMask" class="confirm-mask" hidden>
    <div class="confirm-box">
        <h3 class="confirm-title">重置学生密码</h3>
        <p class="confirm-text" id="stuResetText"></p>
        <div class="confirm-actions">
            <button type="button" class="btn btn-ghost" id="stuResetCancel">取消</button>
            <button type="button" class="btn btn-primary" id="stuResetOk">确认重置</button>
        </div>
    </div>
</div>
<form id="stuResetForm" method="post" action="${pageContext.request.contextPath}/teacher/students/reset" style="display:none;">
    <input type="hidden" name="username" id="stuResetUsername">
</form>

<script>
(function () {
    var mask = document.getElementById('stuMask');
    var body = document.getElementById('stuBody');
    var title = document.getElementById('stuTitle');
    var sub = document.getElementById('stuSub');
    var foot = document.getElementById('stuFoot');

    function el(tag, className, text) {
        var node = document.createElement(tag);
        if (className) { node.className = className; }
        if (text !== undefined && text !== null) { node.textContent = text; }
        return node;
    }

    function infoItem(label, value) {
        var item = el('div', 'stu-info-item');
        item.appendChild(el('span', 'stu-info-label', label));
        item.appendChild(el('span', 'stu-info-value', value));
        return item;
    }

    function openDetail(btn) {
        var tr = btn.closest('tr');
        var username = btn.getAttribute('data-username') || '';
        var realname = btn.getAttribute('data-realname') || '';
        var className = btn.getAttribute('data-class') || '未分配班级';
        var classPath = btn.getAttribute('data-path') || '未分配班级';
        var totalCourses = btn.getAttribute('data-total-courses') || '0';
        var totalCredits = btn.getAttribute('data-total-credits') || '0';
        var myCourses = btn.getAttribute('data-my-courses') || '0';
        var myCredits = btn.getAttribute('data-my-credits') || '0';
        var warning = btn.getAttribute('data-warning') === '1';
        var minCredit = '${minCredit}';

        title.textContent = '学生详情 · ' + realname;
        sub.textContent = '仅展示该生在本人所授课程范围内的选课与学业概况，数据实时取自选课记录。';

        body.innerHTML = '';

        var grid = el('div', 'stu-info-grid');
        grid.appendChild(infoItem('学号', username));
        grid.appendChild(infoItem('姓名', realname));
        grid.appendChild(infoItem('所属班级', className));
        grid.appendChild(infoItem('班级路径', classPath));
        body.appendChild(grid);

        var courseTitle = el('div', 'stu-section-title');
        courseTitle.appendChild(el('span', '', '选修本人课程'));
        courseTitle.appendChild(el('span', '', '共 ' + myCourses + ' 门 · 合计 ' + myCredits + ' 学分'));
        body.appendChild(courseTitle);

        var courseList = el('div', 'stu-course-list');
        var tags = tr ? tr.querySelectorAll('.stu-course-tag') : [];
        if (!tags.length) {
            courseList.appendChild(el('div', 'stu-empty-inline', '暂无本人课程选课记录'));
        } else {
            for (var i = 0; i < tags.length; i++) {
                var row = el('div', 'stu-course-row');
                row.appendChild(el('span', 'cid', tags[i].getAttribute('data-course-id') || ''));
                row.appendChild(el('span', 'cname', tags[i].getAttribute('data-course-name') || ''));
                row.appendChild(el('span', 'cpt', (tags[i].getAttribute('data-point') || '0') + ' 学分'));
                courseList.appendChild(row);
            }
        }
        body.appendChild(courseList);

        var sumTitle = el('div', 'stu-section-title');
        sumTitle.appendChild(el('span', '', '学业概况'));
        sumTitle.appendChild(el('span', '', '培养要求 ≥ ' + minCredit + ' 学分'));
        body.appendChild(sumTitle);

        var summary = el('div', 'stu-summary');
        var s1 = el('span');
        s1.appendChild(document.createTextNode('已选课程 '));
        s1.appendChild(el('b', '', totalCourses + ' 门'));
        summary.appendChild(s1);
        var s2 = el('span');
        s2.appendChild(document.createTextNode('总学分 '));
        s2.appendChild(el('b', '', totalCredits + ' 学分'));
        summary.appendChild(s2);
        var state = el('span', 'badge ' + (warning ? 'badge-full' : 'badge-ok'), warning ? '学分预警' : '达标');
        summary.appendChild(state);
        if (warning) {
            var gap = parseInt(minCredit, 10) - parseInt(totalCredits, 10);
            summary.appendChild(el('span', 'muted', '距培养要求还差 ' + (gap > 0 ? gap : 0) + ' 学分'));
        }
        body.appendChild(summary);

        foot.textContent = '数据来源：user / user_org / org_unit / course / elective 实时查询';
        mask.hidden = false;
    }

    var btns = document.querySelectorAll('.btn-stu-view');
    for (var i = 0; i < btns.length; i++) {
        btns[i].addEventListener('click', function () { openDetail(this); });
    }
    function close() { mask.hidden = true; }
    document.getElementById('stuClose').addEventListener('click', close);
    mask.addEventListener('click', function (e) { if (e.target === mask) { close(); } });
    document.addEventListener('keydown', function (e) {
        if (e.key === 'Escape' && !mask.hidden) { close(); }
    });

    // 重置所带学生密码
    var resetMask = document.getElementById('stuResetMask');
    var resetText = document.getElementById('stuResetText');
    var resetBtns = document.querySelectorAll('.btn-stu-reset');
    for (var r = 0; r < resetBtns.length; r++) {
        resetBtns[r].addEventListener('click', function () {
            var username = this.getAttribute('data-username');
            var realname = this.getAttribute('data-realname');
            resetText.textContent = '确认将学生 ' + realname + '（' + username + '）的密码重置为初始密码 Gk123456？重置后请提醒学生尽快修改密码。';
            document.getElementById('stuResetUsername').value = username;
            resetMask.hidden = false;
        });
    }
    function closeReset() { resetMask.hidden = true; }
    document.getElementById('stuResetCancel').addEventListener('click', closeReset);
    resetMask.addEventListener('click', function (e) { if (e.target === resetMask) { closeReset(); } });
    document.addEventListener('keydown', function (e) {
        if (e.key === 'Escape' && !resetMask.hidden) { closeReset(); }
    });
    document.getElementById('stuResetOk').addEventListener('click', function () {
        document.getElementById('stuResetForm').submit();
    });
})();
</script>
<script src="${pageContext.request.contextPath}/assets/js/toast.js?v=20261216ui453"></script>
</body>
</html>
