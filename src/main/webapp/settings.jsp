<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%
    request.setAttribute("active", "settings");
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
    <title>系统设置 · 在线选课系统</title>
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.ico?v=20261215ui425" type="image/x-icon"/>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/app.css?v=20261218ui481">
</head>
<body>
<div class="admin-shell">
<%@ include file="_sidebar.jsp" %>
<div class="admin-main">
    <div class="admin-topbar">
        <div class="crumb">系统管理 <span>/</span> <b>系统设置</b></div>
        <div class="admin-top-right">
            <jsp:include page="_bell.jsp"/>
            <jsp:include page="_admin_user.jsp"/>
        </div>
    </div>
    <div class="container">
        <div class="page-head">
            <div>
                <h1 class="page-title">系统设置</h1>
                <p class="page-desc">配置选课开关、选课起止时间与选课约束；保存后立即作用于学生选课校验与各类统计口径</p>
            </div>
            <div class="page-meta">
                <span class="meta-label">最近更新</span>
                <span class="meta-value">
                    <c:out value="${empty setting.updatedBy ? '系统初始化' : setting.updatedBy}"/>
                    <c:if test="${not empty setting.updateTime}"> · ${setting.updateTime}</c:if>
                </span>
            </div>
        </div>

        <c:if test="${not empty flash}">
            <div class="alert ${flashOk ? 'alert-ok' : 'alert-err'}"><c:out value="${flash}"/></div>
        </c:if>

        <div class="card">
            <div class="card-head">
                <h2 class="card-title">选课参数</h2>
                <span class="card-note">配置存放于 system_setting 表，不改动任何原有业务表</span>
            </div>
            <div class="card-pad">
                <form method="post" action="${pageContext.request.contextPath}/teacher/settings" autocomplete="off">
                    <div class="course-form-grid">
                        <div class="form-group">
                            <label for="electiveOpen">选课通道</label>
                            <select id="electiveOpen" name="electiveOpen" class="form-control">
                                <option value="1" ${setting.electiveOpen ? 'selected' : ''}>开放选课</option>
                                <option value="0" ${!setting.electiveOpen ? 'selected' : ''}>关闭选课</option>
                            </select>
                            <div class="field-note">「开放选课」时，学生只能在选课开始时间至选课截止时间之间选课或退选；「关闭选课」时，任何时间都不能选课</div>
                        </div>
                        <div class="form-group">
                            <label for="termStart">选课开始时间</label>
                            <input type="date" id="termStart" name="termStart" class="form-control"
                                   value="<c:out value='${setting.termStart}'/>" required>
                            <div class="field-note">选课开放的第一天（含当天）；此日期之前学生不能选课或退选</div>
                        </div>
                        <div class="form-group">
                            <label for="termEnd">选课截止时间</label>
                            <input type="date" id="termEnd" name="termEnd" class="form-control"
                                   value="<c:out value='${setting.termEnd}'/>" required>
                            <div class="field-note">选课开放的最后一天（含当天）；需同时满足「已开启选课通道」且「当天在选课起止时间内」，学生才能提交选课</div>
                        </div>
                        <div class="form-group">
                            <label for="minCredits">最低修读学分</label>
                            <input type="number" id="minCredits" name="minCredits" class="form-control"
                                   value="${setting.minCredits}" min="0" max="40" required>
                            <div class="field-note">低于该值的学生进入「学分预警」名单</div>
                        </div>
                        <div class="form-group">
                            <label for="maxCredits">每学期学分上限</label>
                            <input type="number" id="maxCredits" name="maxCredits" class="form-control"
                                   value="${setting.maxCredits}" min="1" max="40" required>
                        </div>
                        <div class="form-group">
                            <label for="maxCourses">每学期最多选课门数</label>
                            <input type="number" id="maxCourses" name="maxCourses" class="form-control"
                                   value="${setting.maxCourses}" min="1" max="12" required>
                        </div>
                    </div>
                    <div class="setting-scope-note">
                        <span class="setting-scope-label">生效范围</span>
                        <span class="setting-scope-text">学生选课 / 退选校验、学分预警、数据总览（系统内置，不可修改）</span>
                    </div>
                    <div style="margin-top:18px;display:flex;gap:10px;">
                        <button type="submit" class="btn btn-primary">保存设置</button>
                        <button type="submit" class="btn btn-ghost" name="action" value="reset"
                                onclick="return confirm('确定恢复为系统默认设置吗？当前配置将被覆盖。');">恢复默认值</button>
                    </div>
                </form>
            </div>
        </div>

        <p class="dash-foot">说明：学生选课时会依次检查选课通道开关、选课起止时间、课程名额、上课时间冲突以及学分和门数上限；修改设置会记入操作日志。</p>
    </div>
</div>
</div>
<script src="${pageContext.request.contextPath}/assets/js/toast.js?v=20261216ui453"></script>
</body>
</html>
