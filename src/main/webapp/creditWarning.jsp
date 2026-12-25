<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%
    // 禁止浏览器缓存页面：改样式/代码后刷新即可看到最新，避免旧缓存导致"改了不刷新"
    response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
    response.setHeader("Pragma", "no-cache");
    response.setDateHeader("Expires", 0);
%>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%
    request.setAttribute("active", "credit");
    com.course.entity.User u = (com.course.entity.User) session.getAttribute("loginUser");
    pageContext.setAttribute("me", u);
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>学分预警 · 在线选课系统</title>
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
                <div class="crumb">教务管理 <span>/</span> <b>学分预警</b></div>
            </c:when>
            <c:otherwise>
                <div class="crumb">教学管理 <span>/</span> <b>学分预警</b></div>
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
                <h1 class="page-title">学分预警</h1>
                <p class="page-desc">${me.admin ? '显示全部选课学生中总学分低于培养要求者，便于统一提醒补选' : '仅显示选过您课程的学生，总学分低于培养要求者需及时提醒补选'}</p>
            </div>
            <div class="page-meta">
                <span class="meta-label">培养要求</span>
                <span class="meta-value">≥ ${minCredit} 学分</span>
            </div>
        </div>

        <!-- 概览三格 -->
        <div class="stats">
            <div class="stat"><div class="stat-label">${me.admin ? '参与选课学生' : '相关学生'}</div><div class="stat-value">${relatedStudents}<small>人</small></div></div>
            <div class="stat"><div class="stat-label">学分预警</div><div class="stat-value">${warnings.size()}<small>人</small></div></div>
            <div class="stat"><div class="stat-label">培养要求</div><div class="stat-value">${minCredit}<small>学分</small></div></div>
        </div>

        <div class="card" style="margin-top:22px;">
            <div class="card-head">
                <h2 class="card-title">学分不足名单</h2>
                <span class="card-note">按总学分从低到高排序</span>
            </div>
            <div class="table-wrap">
                <table class="data">
                    <thead>
                    <tr>
                        <th style="width:9%;">学号</th>
                        <th style="width:7%;">姓名</th>
                        <th style="width:12%;">所属院系</th>
                        <th style="width:11%;">班级</th>
                        <th style="width:13%;">授课教师</th>
                        <th style="width:9%;">预警等级</th>
                        <th style="width:8%;">总学分</th>
                        <th style="width:8%;">已选门数</th>
                        <c:if test="${not me.admin}">
                            <th style="width:10%;">其中我的课程</th>
                        </c:if>
                        <th style="width:11%;">距要求</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="row" items="${warnings}">
                        <tr>
                            <td class="num"><c:out value="${row[0]}"/></td>
                            <td><c:out value="${row[1]}"/></td>
                            <td><c:out value="${empty row[5] ? '未分配' : row[5]}"/></td>
                            <td><c:out value="${empty row[6] ? '未分配' : row[6]}"/></td>
                            <td><c:out value="${empty row[7] ? '—' : row[7]}"/></td>
                            <td>
                                <c:choose>
                                    <c:when test="${minCredit - row[2] >= 6}">
                                        <span class="badge badge-full">高风险</span>
                                    </c:when>
                                    <c:when test="${minCredit - row[2] >= 3}">
                                        <span class="badge badge-mute">需关注</span>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="badge badge-ok">临界</span>
                                    </c:otherwise>
                                </c:choose>
                            </td>
                            <td><span class="seat-txt tight">${row[2]}</span></td>
                            <td class="num">${row[3]} 门</td>
                            <c:if test="${not me.admin}">
                                <td class="num">${row[4]} 门</td>
                            </c:if>
                            <td><span class="badge badge-full">差 ${minCredit - row[2]} 学分</span></td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty warnings}">
                        <tr><td colspan="${me.admin ? 9 : 10}" class="muted center">暂无学分不足的学生</td></tr>
                    </c:if>
                    </tbody>
                </table>
            </div>
        </div>

        <c:choose>
            <c:when test="${me.admin}">
                <p class="dash-foot">说明：统计范围为全校参与选课的本科生；总学分为全部已选课程的学分之和，低于 ${minCredit} 学分即标记为学分预警。</p>
            </c:when>
            <c:otherwise>
                <p class="dash-foot">说明：仅统计选修「<c:out value="${teacher}"/>」老师课程的学生；总学分为其全部已选课程的学分之和，低于 ${minCredit} 学分即标记为学分预警；名额可在「课程列表」中调整。</p>
            </c:otherwise>
        </c:choose>
    </div>
</div>
</div>

</body>
</html>
