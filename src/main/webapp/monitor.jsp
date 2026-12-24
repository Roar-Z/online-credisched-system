<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    // 禁止浏览器缓存页面：改样式/代码后刷新即可看到最新，避免旧缓存导致"改了不刷新"
    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="fn" uri="http://java.sun.com/jsp/jstl/functions" %>
<%
    request.setAttribute("active", "monitor");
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
    <title>选课监控 · 在线选课系统</title>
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
                <div class="crumb">教务管理 <span>/</span> <b>选课监控</b></div>
            </c:when>
            <c:otherwise>
                <div class="crumb">教务管理 <span>/</span> 工作台 <span>/</span> <b>选课监控</b></div>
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
                <h1 class="page-title">选课监控</h1>
                <p class="page-desc">选课期间实时盯紧两类课程：即将满员的、无人问津的，可直接处理</p>
            </div>
            <div class="page-meta">
                <span class="meta-label">数据口径</span>
                <span class="meta-value">全部课程 · 实时统计</span>
            </div>
        </div>

        <c:if test="${not empty flash}">
            <div class="alert ${flashType eq 'err' ? 'alert-err' : 'alert-ok'}"><c:out value="${flash}"/></div>
        </c:if>

        <!-- 概览四格 -->
        <div class="stats">
            <div class="stat"><div class="stat-label">在开课程</div><div class="stat-value">${totalCourses}<small>门</small></div></div>
            <div class="stat"><div class="stat-label">快满预警</div><div class="stat-value">${tight.size()}<small>门</small></div></div>
            <div class="stat"><div class="stat-label">零人选预警</div><div class="stat-value">${emptyList.size()}<small>门</small></div></div>
            <div class="stat"><div class="stat-label">名额使用率</div><div class="stat-value">${useRate}<small>%</small></div></div>
        </div>

        <!-- 快满预警 -->
        <div class="card" style="margin-top:22px;">
            <div class="card-head">
                <h2 class="card-title">快满预警</h2>
                <span class="card-note">剩余 ≤ 3 个且尚未满员，可及时扩容</span>
            </div>
            <div class="table-wrap">
                <table class="data">
                    <thead>
                    <tr>
                        <th style="width:11%;">课程编号</th>
                        <th style="width:19%;">课程名称</th>
                        <th style="width:11%;">授课教师</th>
                        <th style="width:11%;">选课率</th>
                        <th style="width:14%;">已选 / 名额</th>
                        <th style="width:10%;">剩余</th>
                        <th style="width:24%;">操作</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="c" items="${tight}">
                        <tr>
                            <td class="num"><c:out value="${c.courseId}"/></td>
                            <td><c:out value="${c.courseName}"/></td>
                            <td><c:out value="${c.teacher}"/></td>
                            <td class="num seat-txt tight">${c.selectRateText}%</td>
                            <td class="num">${c.selectedCount} / ${c.limited}</td>
                            <td><span class="seat-txt tight">${c.remain}</span></td>
                            <td>
                                <div class="ops-cell">
                                    <c:choose>
                                        <c:when test="${me.admin or c.teacher eq myName}">
                                            <a href="${pageContext.request.contextPath}/teacher/export?courseId=<c:out value='${c.courseId}'/>"
                                               class="row-op" title="导出该课程的选课学生名单">导出名单</a>
                                            <button type="button" class="row-op btn-limit"
                                                    data-id="<c:out value='${c.courseId}'/>" data-name="${fn:escapeXml(c.courseName)}"
                                                    data-limited="${c.limited}">调整名额</button>
                                        </c:when>
                                        <c:otherwise>
                                            <button type="button" class="row-op" disabled
                                                    title="仅授课教师可导出本人课程的学生名单">导出名单</button>
                                        </c:otherwise>
                                    </c:choose>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty tight}">
                        <tr><td colspan="7" class="muted center">暂无快满课程</td></tr>
                    </c:if>
                    </tbody>
                </table>
            </div>
        </div>

        <!-- 零人选预警 -->
        <div class="card" style="margin-top:22px;">
            <div class="card-head">
                <h2 class="card-title">零人选预警</h2>
                <span class="card-note">开课但暂无人选，可考虑调整名额或加强通知</span>
            </div>
            <div class="table-wrap">
                <table class="data">
                    <thead>
                    <tr>
                        <th style="width:9%;">课程编号</th>
                        <th style="width:16%;">课程名称</th>
                        <th style="width:9%;">授课教师</th>
                        <th style="width:5%;">学分</th>
                        <th style="width:14%;">上课时间</th>
                        <th style="width:11%;">上课地点</th>
                        <th style="width:9%;">选课率</th>
                        <th style="width:27%;">操作</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="c" items="${emptyList}">
                        <tr>
                            <td class="num"><c:out value="${c.courseId}"/></td>
                            <td><c:out value="${c.courseName}"/></td>
                            <td><c:out value="${c.teacher}"/></td>
                            <td class="num">${c.point}</td>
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
                            <td class="num">${c.selectRateText}%</td>
                            <td>
                                <div class="ops-cell">
                                    <c:choose>
                                        <c:when test="${me.admin or c.teacher eq myName}">
                                            <a href="${pageContext.request.contextPath}/teacher/export?courseId=<c:out value='${c.courseId}'/>"
                                               class="row-op" title="导出该课程的选课学生名单">导出名单</a>
                                            <button type="button" class="row-op btn-limit"
                                                    data-id="<c:out value='${c.courseId}'/>" data-name="${fn:escapeXml(c.courseName)}"
                                                    data-limited="${c.limited}">调整名额</button>
                                        </c:when>
                                        <c:otherwise>
                                            <button type="button" class="row-op" disabled
                                                    title="仅授课教师可导出本人课程的学生名单">导出名单</button>
                                        </c:otherwise>
                                    </c:choose>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty emptyList}">
                        <tr><td colspan="8" class="muted center">暂无零人选课程</td></tr>
                    </c:if>
                    </tbody>
                </table>
            </div>
        </div>

        <p class="dash-foot">说明：「快满」指剩余名额不超过 3 个且已选人数已过半；「无人选修」指课程已开设但暂时无人选择。可到「课程列表」调整名额或导出名单。</p>
    </div>
</div>
</div>

<!-- 调整名额弹窗：与课程列表一致，处理完回到本页 -->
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
    <input type="hidden" name="from" value="monitor">
</form>

<script>
    (function () {
        var mask = document.getElementById('limitMask');
        var text = document.getElementById('limitText');
        var input = document.getElementById('limitInput');
        var courseId = document.getElementById('limitCourseId');
        var limited = document.getElementById('limitValue');
        var form = document.getElementById('limitForm');

        var btns = document.querySelectorAll('.btn-limit');
        for (var i = 0; i < btns.length; i++) {
            btns[i].addEventListener('click', function () {
                var id = this.getAttribute('data-id');
                var name = this.getAttribute('data-name');
                var oldLimit = this.getAttribute('data-limited');
                text.textContent = '课程《' + name + '》当前限选 ' + oldLimit + ' 人，请输入新的限选人数。';
                input.value = oldLimit;
                courseId.value = id;
                mask.hidden = false;
                input.focus();
                input.select();
            });
        }

        document.getElementById('limitCancel').addEventListener('click', function () { mask.hidden = true; });
        document.getElementById('limitOk').addEventListener('click', function () {
            var v = input.value.trim();
            if (!v || parseInt(v, 10) <= 0) {
                alert('请输入正整数限选人数');
                return;
            }
            limited.value = v;
            form.submit();
        });
    })();
</script>

<script src="${pageContext.request.contextPath}/assets/js/toast.js?v=20261216ui453"></script>
</body>
</html>
