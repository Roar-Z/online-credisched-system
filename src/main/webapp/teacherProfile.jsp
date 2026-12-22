<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    // 禁止浏览器缓存：个人数据随选课/退选实时变化，刷新即取最新
    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%
    com.course.entity.User u = (com.course.entity.User) session.getAttribute("loginUser");
    pageContext.setAttribute("me", u);
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>个人信息 · 在线选课系统</title>
    <link rel="icon" href="${pageContext.request.contextPath}/favicon.ico?v=20261215ui426" type="image/x-icon"/>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/app.css?v=20261218ui481">
</head>
<body>

<div class="admin-shell">

<%@ include file="_sidebar.jsp" %>

<div class="admin-main">
    <div class="admin-topbar" style="justify-content: flex-end;">
        <div class="admin-top-right">
            <jsp:include page="_bell.jsp"/>
            <jsp:include page="_admin_user.jsp"/>
        </div>
    </div>

    <div class="container">
        <div class="page-head">
            <div>
                <h1 class="page-title">个人信息</h1>
                <p class="page-desc">账号资料与本人教学数据；教学数据实时取自所选课程与选课记录，随选课、退选自动更新</p>
            </div>
        </div>

        <div class="tprof-grid">
            <section class="card">
                <div class="card-head">
                    <h2 class="card-title">基本资料</h2>
                    <span class="card-note">来源：账号信息</span>
                </div>
                <div class="card-pad tprof-pad">
                    <dl class="tprof-list">
                        <div><dt>姓名</dt><dd><c:out value="${me.realname}"/></dd></div>
                        <div><dt>工号</dt><dd class="num-tabular"><c:out value="${me.username}"/></dd></div>
                        <div><dt>角色</dt><dd><c:out value="${me.roleName}"/></dd></div>
                        <div><dt>所属院系</dt><dd><c:out value="${empty me.orgName ? '未分配' : me.orgName}"/></dd></div>
                    </dl>
                </div>
            </section>

            <section class="card">
                <div class="card-head">
                    <h2 class="card-title">教学概览</h2>
                    <span class="card-note">来源：本人承担课程与选课记录</span>
                </div>
                <div class="card-pad tprof-pad tprof-overview-pad">
                    <div class="tprof-overview">
                        <div class="tprof-ov-item">
                            <span class="tprof-ov-label">主讲课程</span>
                            <span class="tprof-ov-val"><b class="num-tabular">${courseCount}</b><i>门</i></span>
                        </div>
                        <div class="tprof-ov-item">
                            <span class="tprof-ov-label">开课学分</span>
                            <span class="tprof-ov-val"><b class="num-tabular">${credits}</b><i>学分</i></span>
                        </div>
                        <div class="tprof-ov-item">
                            <span class="tprof-ov-label">授课学生</span>
                            <span class="tprof-ov-val"><b class="num-tabular">${studentCount}</b><i>人</i></span>
                        </div>
                        <div class="tprof-ov-item">
                            <span class="tprof-ov-label">选课人次</span>
                            <span class="tprof-ov-val"><b class="num-tabular">${selections}</b><i>人次</i></span>
                        </div>
                    </div>
                    <div class="tprof-sub">
                        <div class="tprof-sub-head">
                            <span>承担课程</span>
                            <span>学分 · 已选 / 上限</span>
                        </div>
                        <c:choose>
                            <c:when test="${empty myCourses}">
                                <div class="tprof-empty">暂未承担课程</div>
                            </c:when>
                            <c:otherwise>
                                <c:forEach var="c" items="${myCourses}">
                                    <div class="tprof-course-row">
                                        <div class="tprof-course-main">
                                            <span class="tprof-course-name"><c:out value="${c.courseName}"/></span>
                                            <span class="tprof-course-id num-tabular"><c:out value="${c.courseId}"/></span>
                                        </div>
                                        <span class="tprof-course-meta num-tabular"><b>${c.point}</b> 学分 · 已选 <b>${c.selectedCount}</b> / ${c.limited}</span>
                                    </div>
                                </c:forEach>
                            </c:otherwise>
                        </c:choose>
                        <c:if test="${courseTotalPages gt 1}">
                            <div class="tprof-pager">
                                <span class="tprof-pager-info">共 ${courseCount} 门 · 第 ${coursePage} / ${courseTotalPages} 页</span>
                                <div class="tprof-pager-btns">
                                    <c:choose>
                                        <c:when test="${coursePage gt 1}">
                                            <a class="tprof-pg" href="${pageContext.request.contextPath}/teacher/profile?page=${coursePage - 1}" aria-label="上一页">‹</a>
                                        </c:when>
                                        <c:otherwise>
                                            <span class="tprof-pg is-disabled" aria-hidden="true">‹</span>
                                        </c:otherwise>
                                    </c:choose>
                                    <c:forEach var="p" begin="1" end="${courseTotalPages}">
                                        <c:choose>
                                            <c:when test="${p eq coursePage}">
                                                <span class="tprof-pg is-active" aria-current="page">${p}</span>
                                            </c:when>
                                            <c:otherwise>
                                                <a class="tprof-pg" href="${pageContext.request.contextPath}/teacher/profile?page=${p}">${p}</a>
                                            </c:otherwise>
                                        </c:choose>
                                    </c:forEach>
                                    <c:choose>
                                        <c:when test="${coursePage lt courseTotalPages}">
                                            <a class="tprof-pg" href="${pageContext.request.contextPath}/teacher/profile?page=${coursePage + 1}" aria-label="下一页">›</a>
                                        </c:when>
                                        <c:otherwise>
                                            <span class="tprof-pg is-disabled" aria-hidden="true">›</span>
                                        </c:otherwise>
                                    </c:choose>
                                </div>
                            </div>
                        </c:if>
                    </div>
                </div>
            </section>
        </div>

        <section class="card" style="margin-top:20px;">
            <div class="card-head">
                <h2 class="card-title">账号安全</h2>
                <span class="card-note">来源：登录会话与账号状态</span>
            </div>
            <div class="card-pad tprof-pad">
                <dl class="tprof-list">
                    <div><dt>账号状态</dt><dd><span class="sec-dot"></span>正常</dd></div>
                    <div><dt>最近登录</dt><dd class="num-tabular"><c:out value="${empty lastLogin ? '—' : lastLogin}"/></dd></div>
                </dl>
                <div class="tprof-actions">
                    <button type="button" class="btn btn-primary btn-mini" id="tprofPwdBtn">修改密码</button>
                </div>
            </div>
        </section>

        <p class="tprof-foot">
            口径说明：主讲课程、开课学分按教师为「<c:out value="${me.realname}"/>」的课程统计；授课学生按选课学生去重计，选课人次按选课记录条数计；近期选课或退选后数值立即更新，账号信息与最近登录取自当前登录会话。
        </p>
    </div>
</div>
</div>

<script>
(function () {
    // 「修改密码」复用顶栏账号下拉中的密码弹窗（同一套校验与接口），避免重复实现
    var btn = document.getElementById('tprofPwdBtn');
    if (!btn) { return; }
    btn.addEventListener('click', function () {
        var trigger = document.getElementById('staffOpenPwdBtn');
        if (trigger) { trigger.click(); }
    });
})();
</script>

</body>
</html>
